import { useCallback, useEffect, useRef, useState } from 'react';
import type {
  WebPdfAudioClip,
  WebPdfAudioPlayback,
} from '../components/pdfstudio/PdfStudioAudioMiniSheet';
import {
  PDF_AUDIO_FOLLOW_GUARD_MS,
  buildWaveform,
  clampAudioPosition,
  followTargetPage,
  sanitizeAudioSpeed,
  shouldAddPageCue,
  sortCues,
  type PdfAudioCue,
} from '../utils/pdfAudioStudio';

/*
 * Chunks 4H + 4I (Web): voice-note recording, playback (seek, speeds, waveform, rename) and
 * audio <-> PDF sync (auto page cues, manual cues, Follow Mode).
 * Clips live in memory for the session, as before; nothing is uploaded.
 */

const SPEED_STORAGE_KEY = 'examset.pdfStudio.audioSpeed';
const AMPLITUDE_SAMPLE_MS = 100;

function readStoredSpeed(): number {
  try {
    const raw = window.localStorage.getItem(SPEED_STORAGE_KEY);
    return raw === null ? 1 : sanitizeAudioSpeed(Number(raw));
  } catch {
    return 1;
  }
}

function storeSpeed(speed: number): void {
  try {
    window.localStorage.setItem(SPEED_STORAGE_KEY, String(speed));
  } catch {
    // Storage can be blocked; the speed simply is not remembered.
  }
}

/**
 * MediaRecorder WebM files have no duration header (`duration === Infinity`) and seeking can
 * land on 0. Seeking far past the end makes the browser compute the real duration.
 */
function primeAudioDuration(audio: HTMLAudioElement): Promise<void> {
  return new Promise<void>((resolve) => {
    let done = false;
    const finish = () => {
      if (done) return;
      done = true;
      window.clearTimeout(timer);
      resolve();
    };
    const timer = window.setTimeout(finish, 2500);
    audio.addEventListener('error', finish, { once: true });
    audio.addEventListener(
      'loadedmetadata',
      () => {
        if (audio.duration === Infinity) {
          audio.addEventListener(
            'timeupdate',
            () => {
              audio.currentTime = 0;
              finish();
            },
            { once: true }
          );
          audio.currentTime = 1e101;
        } else {
          finish();
        }
      },
      { once: true }
    );
    audio.load();
  });
}

interface UsePdfAudioStudioArgs {
  activeDocId: string | null;
  /** Zero-based page currently shown in the reader. */
  currentPage: number;
  goToPage: (page: number, opts?: { recordJumpHistory?: boolean }) => void;
}

export function usePdfAudioStudio({ activeDocId, currentPage, goToPage }: UsePdfAudioStudioArgs) {
  const [clipsByDoc, setClipsByDoc] = useState<Record<string, WebPdfAudioClip[]>>({});
  const clipsByDocRef = useRef<Record<string, WebPdfAudioClip[]>>(clipsByDoc);
  clipsByDocRef.current = clipsByDoc;
  const [cuesByClip, setCuesByClip] = useState<Record<string, PdfAudioCue[]>>({});
  const [isRecording, setIsRecording] = useState(false);
  const [elapsedSec, setElapsedSec] = useState(0);
  const [statusError, setStatusError] = useState<string | null>(null);
  const [permissionDenied, setPermissionDenied] = useState(false);
  const [playback, setPlayback] = useState<WebPdfAudioPlayback | null>(null);
  const [followByDoc, setFollowByDoc] = useState<Record<string, boolean>>({});
  const [followSuspended, setFollowSuspended] = useState(false);

  const speedRef = useRef<number>(readStoredSpeed());
  const currentPageRef = useRef(currentPage);
  currentPageRef.current = currentPage;
  const goToPageRef = useRef(goToPage);
  goToPageRef.current = goToPage;

  const recorderRef = useRef<MediaRecorder | null>(null);
  const streamRef = useRef<MediaStream | null>(null);
  const chunksRef = useRef<BlobPart[]>([]);
  const startMsRef = useRef(0);
  const timerRef = useRef<number | null>(null);
  const recordingDocIdRef = useRef<string | null>(null);
  const pendingClipIdRef = useRef('');
  const pendingCuesRef = useRef<PdfAudioCue[]>([]);
  const samplesRef = useRef<number[]>([]);
  const analyserTimerRef = useRef<number | null>(null);
  const audioCtxRef = useRef<AudioContext | null>(null);

  const audioRef = useRef<HTMLAudioElement | null>(null);
  const playTokenRef = useRef(0);
  const followGuardUntilRef = useRef(0);

  // ---- Playback -------------------------------------------------------------------------

  const stopPlayback = useCallback(() => {
    playTokenRef.current += 1;
    const el = audioRef.current;
    audioRef.current = null;
    setPlayback(null);
    setFollowSuspended(false);
    if (el) {
      el.onended = null;
      el.onpause = null;
      el.onplay = null;
      el.ontimeupdate = null;
      el.onerror = null;
      try {
        el.pause();
        el.removeAttribute('src');
        el.load();
      } catch {
        // Ignore cleanup errors.
      }
    }
  }, []);

  const stopRecording = useCallback(() => {
    if (timerRef.current !== null) {
      window.clearInterval(timerRef.current);
      timerRef.current = null;
    }
    if (analyserTimerRef.current !== null) {
      window.clearInterval(analyserTimerRef.current);
      analyserTimerRef.current = null;
    }
    const ctx = audioCtxRef.current;
    audioCtxRef.current = null;
    if (ctx) void ctx.close().catch(() => undefined);
    const rec = recorderRef.current;
    recorderRef.current = null;
    if (rec && rec.state !== 'inactive') {
      try {
        rec.stop();
      } catch {
        // Ignore stop errors on a torn-down stream.
      }
    }
    streamRef.current?.getTracks().forEach((t) => {
      try {
        t.stop();
      } catch {
        // Ignore track stop failures.
      }
    });
    streamRef.current = null;
    setIsRecording(false);
    setElapsedSec(0);
  }, []);

  const pushCue = useCallback((kind: PdfAudioCue['kind'], page: number) => {
    const offsetMs = Math.max(0, Date.now() - startMsRef.current);
    pendingCuesRef.current = [
      ...pendingCuesRef.current,
      {
        id: `cue_${offsetMs}_${Math.random().toString(36).slice(2, 7)}`,
        clipId: pendingClipIdRef.current,
        offsetMs,
        page,
        kind,
      },
    ];
  }, []);

  const startRecording = useCallback(async () => {
    if (!activeDocId || isRecording) return;
    if (
      typeof navigator === 'undefined' ||
      !navigator.mediaDevices?.getUserMedia ||
      typeof MediaRecorder === 'undefined'
    ) {
      setStatusError('Voice recording is not supported in this browser environment.');
      return;
    }
    stopPlayback();
    setStatusError(null);
    setPermissionDenied(false);
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const preferredMime = MediaRecorder.isTypeSupported?.('audio/webm;codecs=opus')
        ? 'audio/webm;codecs=opus'
        : MediaRecorder.isTypeSupported?.('audio/webm')
        ? 'audio/webm'
        : '';
      const recorder = preferredMime
        ? new MediaRecorder(stream, { mimeType: preferredMime })
        : new MediaRecorder(stream);
      const targetDocId = activeDocId;
      const clipId = `clip_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`;
      recordingDocIdRef.current = targetDocId;
      pendingClipIdRef.current = clipId;
      pendingCuesRef.current = [];
      samplesRef.current = [];
      chunksRef.current = [];
      startMsRef.current = Date.now();
      // Initial cue at 0:00 so Follow Mode knows the starting page.
      pushCue('PAGE_CHANGE', currentPageRef.current);

      recorder.ondataavailable = (ev) => {
        if (ev.data && ev.data.size > 0) chunksRef.current.push(ev.data);
      };
      recorder.onstop = () => {
        const chunks = chunksRef.current;
        chunksRef.current = [];
        const samples = samplesRef.current;
        samplesRef.current = [];
        const cues = pendingCuesRef.current;
        pendingCuesRef.current = [];
        if (chunks.length === 0) return;
        const mimeType = recorder.mimeType || preferredMime || 'audio/webm';
        const blob = new Blob(chunks, { type: mimeType });
        if (blob.size <= 0) return;
        const objectUrl = URL.createObjectURL(blob);
        const now = Date.now();
        const dur = Math.max(1, Math.round((now - startMsRef.current) / 1000));
        const stamp = new Date(now).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
        const waveform = buildWaveform(samples);
        const nextClip: WebPdfAudioClip = {
          id: clipId,
          documentId: targetDocId,
          displayName: `Voice Note • ${stamp}`,
          durationSeconds: dur,
          createdAtMs: now,
          objectUrl,
          mimeType,
          waveform: waveform.length > 0 ? waveform : undefined,
        };
        setClipsByDoc((prev) => ({
          ...prev,
          [targetDocId]: [nextClip, ...(prev[targetDocId] ?? [])],
        }));
        setCuesByClip((prev) => ({ ...prev, [clipId]: sortCues(cues) }));
      };
      streamRef.current = stream;
      recorderRef.current = recorder;
      recorder.start(300);

      // Waveform sampling; failure only means no waveform is shown.
      try {
        const Ctx: typeof AudioContext | undefined =
          window.AudioContext ??
          (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
        if (Ctx) {
          const ctx = new Ctx();
          const analyser = ctx.createAnalyser();
          analyser.fftSize = 1024;
          ctx.createMediaStreamSource(stream).connect(analyser);
          audioCtxRef.current = ctx;
          const buf = new Uint8Array(analyser.fftSize);
          analyserTimerRef.current = window.setInterval(() => {
            analyser.getByteTimeDomainData(buf);
            let peak = 0;
            for (let i = 0; i < buf.length; i++) {
              const d = Math.abs(buf[i] - 128);
              if (d > peak) peak = d;
            }
            samplesRef.current.push(peak);
          }, AMPLITUDE_SAMPLE_MS);
        }
      } catch {
        // No waveform for this clip.
      }

      setElapsedSec(0);
      setIsRecording(true);
      if (timerRef.current !== null) window.clearInterval(timerRef.current);
      timerRef.current = window.setInterval(() => {
        setElapsedSec(Math.max(0, Math.floor((Date.now() - startMsRef.current) / 1000)));
      }, 350);
    } catch (err) {
      const name = err instanceof Error ? err.name : '';
      if (name === 'NotAllowedError' || name === 'PermissionDeniedError') {
        setPermissionDenied(true);
      } else {
        setStatusError(
          err instanceof Error && err.message
            ? err.message
            : 'Could not access microphone for recording.'
        );
      }
      stopRecording();
    }
  }, [activeDocId, isRecording, pushCue, stopPlayback, stopRecording]);

  const startPlayback = useCallback(
    async (clip: WebPdfAudioClip, startMs = 0) => {
      stopPlayback();
      const token = playTokenRef.current;
      const fail = (err: unknown) => {
        if (token !== playTokenRef.current) return;
        setStatusError(err instanceof Error ? err.message : 'Unable to play recorded voice clip.');
        stopPlayback();
      };
      try {
        const audio = new Audio();
        audio.preload = 'metadata';
        audio.src = clip.objectUrl;
        audioRef.current = audio;
        const fallbackMs = clip.durationSeconds * 1000;
        const durationOf = () =>
          Number.isFinite(audio.duration) && audio.duration > 0 ? audio.duration * 1000 : fallbackMs;
        let ready = false;
        setPlayback({
          clipId: clip.id,
          positionMs: startMs,
          durationMs: fallbackMs,
          paused: false,
          speed: speedRef.current,
        });
        audio.ontimeupdate = () => {
          if (!ready || audioRef.current !== audio) return;
          setPlayback((p) =>
            p && p.clipId === clip.id
              ? { ...p, positionMs: audio.currentTime * 1000, durationMs: durationOf() }
              : p
          );
        };
        audio.onpause = () => {
          if (!ready || audioRef.current !== audio || audio.ended) return;
          setPlayback((p) => (p && p.clipId === clip.id ? { ...p, paused: true } : p));
        };
        audio.onplay = () => {
          if (!ready || audioRef.current !== audio) return;
          setPlayback((p) => (p && p.clipId === clip.id ? { ...p, paused: false } : p));
        };
        audio.onended = () => {
          if (audioRef.current === audio) stopPlayback();
        };
        audio.onerror = () => fail(new Error('Unable to play recorded voice clip.'));
        await primeAudioDuration(audio);
        if (token !== playTokenRef.current) return;
        ready = true;
        audio.playbackRate = speedRef.current;
        if (startMs > 0) audio.currentTime = startMs / 1000;
        setPlayback((p) =>
          p && p.clipId === clip.id ? { ...p, durationMs: durationOf(), positionMs: startMs } : p
        );
        await audio.play();
      } catch (err) {
        fail(err);
      }
    },
    [stopPlayback]
  );

  const togglePlayClip = useCallback(
    (clip: WebPdfAudioClip) => {
      const el = audioRef.current;
      if (playback && playback.clipId === clip.id && el) {
        if (el.paused) void el.play().catch(() => undefined);
        else el.pause();
        return;
      }
      if (isRecording) stopRecording();
      void startPlayback(clip);
    },
    [isRecording, playback, startPlayback, stopRecording]
  );

  const togglePause = useCallback(() => {
    const el = audioRef.current;
    if (!el) return;
    if (el.paused) void el.play().catch(() => undefined);
    else el.pause();
  }, []);

  const seekTo = useCallback(
    (positionMs: number) => {
      const el = audioRef.current;
      if (!el || !playback) return;
      const clamped = clampAudioPosition(positionMs, playback.durationMs);
      el.currentTime = clamped / 1000;
      setPlayback((p) => (p ? { ...p, positionMs: clamped } : p));
      // An explicit seek means "take me there": follow again from the new position.
      setFollowSuspended(false);
    },
    [playback]
  );

  const skipBy = useCallback(
    (deltaMs: number) => {
      const el = audioRef.current;
      if (!el || !playback) return;
      seekTo(el.currentTime * 1000 + deltaMs);
    },
    [playback, seekTo]
  );

  const setSpeed = useCallback((speed: number) => {
    const safe = sanitizeAudioSpeed(speed);
    speedRef.current = safe;
    storeSpeed(safe);
    if (audioRef.current) audioRef.current.playbackRate = safe;
    setPlayback((p) => (p ? { ...p, speed: safe } : p));
  }, []);

  // ---- Clips ----------------------------------------------------------------------------

  const renameClip = useCallback((docId: string, clipId: string, title: string | null) => {
    setClipsByDoc((prev) => ({
      ...prev,
      [docId]: (prev[docId] ?? []).map((c) => (c.id === clipId ? { ...c, customTitle: title } : c)),
    }));
  }, []);

  const deleteClip = useCallback(
    (docId: string, clipId: string) => {
      if (playback?.clipId === clipId) stopPlayback();
      const removed = (clipsByDocRef.current[docId] ?? []).find((c) => c.id === clipId);
      if (removed) URL.revokeObjectURL(removed.objectUrl);
      setClipsByDoc((prev) => ({
        ...prev,
        [docId]: (prev[docId] ?? []).filter((c) => c.id !== clipId),
      }));
      setCuesByClip((prev) => {
        if (!(clipId in prev)) return prev;
        const next = { ...prev };
        delete next[clipId];
        return next;
      });
    },
    [playback?.clipId, stopPlayback]
  );

  // ---- Cues + Follow Mode (4I) ------------------------------------------------------------

  const dropCue = useCallback(() => {
    if (!isRecording) return;
    pushCue('MANUAL', currentPageRef.current);
  }, [isRecording, pushCue]);

  // Auto cue on every page change while recording (de-duplicated against the last page).
  useEffect(() => {
    if (!isRecording || recordingDocIdRef.current !== activeDocId) return;
    if (shouldAddPageCue(pendingCuesRef.current, currentPage)) {
      pushCue('PAGE_CHANGE', currentPage);
    }
  }, [currentPage, isRecording, activeDocId, pushCue]);

  const followEnabled = activeDocId ? followByDoc[activeDocId] === true : false;
  const loadedCues = playback ? cuesByClip[playback.clipId] ?? [] : [];

  const toggleFollow = useCallback(() => {
    if (!activeDocId) return;
    setFollowSuspended(false);
    setFollowByDoc((prev) => ({ ...prev, [activeDocId]: !prev[activeDocId] }));
  }, [activeDocId]);

  const resumeFollow = useCallback(() => setFollowSuspended(false), []);

  // While playing with Follow on, show the page the recording was on at this moment.
  const positionMs = playback?.positionMs ?? 0;
  const isPlayingNow = playback !== null && !playback.paused;
  useEffect(() => {
    if (!isPlayingNow) return;
    const target = followTargetPage({
      followEnabled,
      suspended: followSuspended,
      cues: loadedCues,
      positionMs,
      currentPage: currentPageRef.current,
    });
    if (target === null) return;
    followGuardUntilRef.current = Date.now() + PDF_AUDIO_FOLLOW_GUARD_MS;
    goToPageRef.current(target, { recordJumpHistory: false });
    // loadedCues identity changes only when cues change.
  }, [positionMs, isPlayingNow, followEnabled, followSuspended, loadedCues]);

  // A page change that Follow Mode did not make pauses following until "Resume follow".
  useEffect(() => {
    if (!isPlayingNow || !followEnabled || followSuspended) return;
    if (Date.now() < followGuardUntilRef.current) return;
    setFollowSuspended(true);
    // Only a page change should suspend; other dependencies must not re-trigger it.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [currentPage]);

  const jumpToCue = useCallback(
    (cue: PdfAudioCue) => {
      seekTo(cue.offsetMs);
      if (cue.page >= 0) {
        followGuardUntilRef.current = Date.now() + PDF_AUDIO_FOLLOW_GUARD_MS;
        goToPageRef.current(cue.page, { recordJumpHistory: false });
      }
    },
    [seekTo]
  );

  // ---- Lifecycle ----------------------------------------------------------------------------

  useEffect(() => {
    if (isRecording && recordingDocIdRef.current !== activeDocId) stopRecording();
    stopPlayback();
  }, [activeDocId, isRecording, stopPlayback, stopRecording]);

  useEffect(() => {
    return () => {
      stopRecording();
      stopPlayback();
      Object.values(clipsByDocRef.current).forEach((clips: WebPdfAudioClip[]) =>
        clips.forEach((c) => URL.revokeObjectURL(c.objectUrl))
      );
    };
  }, [stopPlayback, stopRecording]);

  const activeClips = activeDocId ? clipsByDoc[activeDocId] ?? [] : [];

  return {
    activeClips,
    isRecording,
    elapsedSec,
    statusError,
    permissionDenied,
    playback,
    cues: loadedCues,
    followEnabled,
    followSuspended,
    startRecording,
    stopRecording,
    togglePlayClip,
    togglePause,
    stopPlayback,
    seekTo,
    skipBy,
    setSpeed,
    renameClip,
    deleteClip,
    dropCue,
    toggleFollow,
    resumeFollow,
    jumpToCue,
  };
}
