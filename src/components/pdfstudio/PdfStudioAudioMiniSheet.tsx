import React, { useEffect, useRef, useState } from 'react';
import { Flag, Mic, Pause, Pencil, Play, RotateCcw, RotateCw, Square, Trash2 } from 'lucide-react';
import {
  formatElapsedMmSs,
  stripDocumentExtension,
} from '../../types/studyDocs';
import {
  PDF_AUDIO_SPEED_CHOICES,
  audioSpeedLabel,
  cleanAudioTitle,
  cueKindLabel,
  type PdfAudioCue,
} from '../../utils/pdfAudioStudio';
import {
  PDF_READER_CHARCOAL_TOKENS,
  resolvePdfAnnotationUiTokens,
} from '../../theme/pdfReaderTheme';

export interface WebPdfAudioClip {
  id: string;
  documentId: string;
  displayName: string;
  durationSeconds: number;
  createdAtMs: number;
  objectUrl: string;
  mimeType: string;
  /** User-chosen name (Chunk 4H); null/absent means use `displayName`. */
  customTitle?: string | null;
  /** 0..1 peaks sampled while recording (Chunk 4H); absent for clips without audible samples. */
  waveform?: number[];
}

export const webAudioClipLabel = (clip: WebPdfAudioClip): string =>
  clip.customTitle && clip.customTitle.length > 0 ? clip.customTitle : clip.displayName;

/** Playback state of the currently loaded clip (Chunk 4H). */
export interface WebPdfAudioPlayback {
  clipId: string;
  positionMs: number;
  durationMs: number;
  paused: boolean;
  speed: number;
}

interface PdfStudioAudioMiniSheetProps {
  isOpen: boolean;
  documentTitle: string;
  isRecording: boolean;
  elapsedSeconds: number;
  clips: WebPdfAudioClip[];
  playingClipId: string | null;
  statusError: string | null;
  permissionDenied: boolean;
  onStartRecording: () => void;
  onStopRecording: () => void;
  onTogglePlayClip: (clip: WebPdfAudioClip) => void;
  onDeleteClip: (clipId: string) => void;
  onClose: () => void;
  // Chunk 4H: player
  playback: WebPdfAudioPlayback | null;
  onTogglePause: () => void;
  onStopPlayback: () => void;
  onSeek: (positionMs: number) => void;
  onSkip: (deltaMs: number) => void;
  onSetSpeed: (speed: number) => void;
  onRenameClip: (clipId: string, title: string | null) => void;
  // Chunk 4I: cues + follow mode
  cues: PdfAudioCue[];
  currentPage: number;
  followEnabled: boolean;
  followSuspended: boolean;
  onToggleFollow: () => void;
  onResumeFollow: () => void;
  onDropCue: () => void;
  onJumpToCue: (cue: PdfAudioCue) => void;
}

export const PdfStudioAudioMiniSheet: React.FC<PdfStudioAudioMiniSheetProps> = ({
  isOpen,
  documentTitle,
  isRecording,
  elapsedSeconds,
  clips,
  playingClipId,
  statusError,
  permissionDenied,
  onStartRecording,
  onStopRecording,
  onTogglePlayClip,
  onDeleteClip,
  onClose,
  playback,
  onTogglePause,
  onStopPlayback,
  onSeek,
  onSkip,
  onSetSpeed,
  onRenameClip,
  cues,
  currentPage,
  followEnabled,
  followSuspended,
  onToggleFollow,
  onResumeFollow,
  onDropCue,
  onJumpToCue,
}) => {
  const tokens = PDF_READER_CHARCOAL_TOKENS;
  const uiTokens = resolvePdfAnnotationUiTokens(false);

  const [renamingId, setRenamingId] = useState<string | null>(null);
  const [renameDraft, setRenameDraft] = useState<string>('');
  const renameCommittedRef = useRef<boolean>(false);
  // While the seek thumb is dragged it shows the drag value; the seek happens on release.
  const [dragMs, setDragMs] = useState<number | null>(null);

  const commitRename = (clipId: string) => {
    if (renameCommittedRef.current) return;
    renameCommittedRef.current = true;
    onRenameClip(clipId, cleanAudioTitle(renameDraft));
    setRenamingId(null);
  };

  useEffect(() => {
    if (!isOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        if (renamingId) {
          renameCommittedRef.current = true;
          setRenamingId(null);
          return;
        }
        onClose();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [isOpen, onClose, renamingId]);

  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center sm:p-4 backdrop-blur-[2px]"
      style={{ backgroundColor: 'rgba(0, 0, 0, 0.56)' }}
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Voice notes"
        data-testid="pdf-audio-recorder-sheet"
        className="w-full max-w-[520px] max-h-[85dvh] flex flex-col overflow-hidden rounded-t-[28px] sm:rounded-[26px] shadow-2xl"
        style={{
          backgroundColor: uiTokens.sheetSurface,
          border: `1px solid ${uiTokens.border}`,
          color: uiTokens.textPrimary,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {/* iOS Header: Grabber + Left Mic Badge + Centered Title/Doc + Trailing Done */}
        <div className="shrink-0">
          <div className="flex justify-center pt-2">
            <div
              className="h-[5px] w-9 rounded-full"
              style={{ backgroundColor: uiTokens.textSecondary, opacity: 0.38 }}
            />
          </div>
          <div className="grid grid-cols-[44px_1fr_auto] items-center px-3 py-1.5 min-h-[52px]">
            <div
              className="w-[34px] h-[34px] rounded-full flex items-center justify-center ml-1"
              style={{
                backgroundColor: isRecording
                  ? tokens.dangerContainer
                  : uiTokens.amberMutedContainer,
              }}
            >
              <Mic
                className="w-[17px] h-[17px]"
                style={{ color: isRecording ? uiTokens.danger : uiTokens.amberAccent }}
              />
            </div>

            <div className="min-w-0 text-center px-2">
              <h3
                className="text-[15.5px] font-semibold truncate"
                style={{ color: uiTokens.textPrimary }}
              >
                Voice Notes
              </h3>
              <div
                className="text-[11px] truncate"
                style={{ color: uiTokens.textSecondary }}
              >
                {stripDocumentExtension(documentTitle)}
              </div>
            </div>

            <button
              type="button"
              data-testid="pdf-audio-sheet-close-btn"
              onClick={onClose}
              aria-label="Close voice notes sheet"
              className="min-w-[44px] min-h-[44px] px-2.5 flex items-center justify-end text-[15.5px] font-semibold transition hover:opacity-80"
              style={{ color: uiTokens.amberAccent }}
            >
              Done
            </button>
          </div>
          <div
            className="w-full"
            style={{ height: '1px', backgroundColor: uiTokens.divider, opacity: 0.45 }}
          />
        </div>

        {/* Sheet Body */}
        <div className="flex-1 overflow-y-auto p-4 space-y-3">
          {/* Inset Grouped Recorder Strip */}
          <div
            className="flex items-center justify-between gap-3 rounded-[14px] px-3.5 py-3"
            style={{
              backgroundColor: isRecording ? tokens.dangerContainer : uiTokens.tileSurface,
            }}
          >
            <div>
              <div
                className="text-[11.5px] font-semibold"
                style={{ color: isRecording ? uiTokens.danger : uiTokens.textSecondary }}
              >
                {isRecording ? 'Recording' : 'Ready'}
              </div>
              <div
                data-testid="pdf-audio-sheet-timer-text"
                className="text-[22px] font-bold tabular-nums leading-tight"
                style={{ color: isRecording ? uiTokens.danger : uiTokens.amberAccent }}
              >
                {formatElapsedMmSs(elapsedSeconds)}
              </div>
            </div>

            {isRecording ? (
              <button
                type="button"
                data-testid="pdf-audio-stop-record-btn"
                onClick={onStopRecording}
                className="min-h-[44px] px-4 rounded-xl flex items-center gap-1.5 text-xs font-semibold transition hover:opacity-90"
                style={{
                  backgroundColor: uiTokens.danger,
                  color: '#FFFFFF',
                }}
              >
                <Square className="w-3.5 h-3.5 fill-current" />
                <span>Stop</span>
              </button>
            ) : (
              <button
                type="button"
                data-testid="pdf-audio-start-record-btn"
                onClick={onStartRecording}
                className="min-h-[44px] px-4 rounded-xl flex items-center gap-1.5 text-xs font-semibold transition hover:opacity-90"
                style={{
                  backgroundColor: tokens.accentAmber,
                  color: tokens.onAccent,
                }}
              >
                <span
                  className="w-2.5 h-2.5 rounded-full"
                  style={{ backgroundColor: tokens.onAccent }}
                />
                <span>Record</span>
              </button>
            )}
          </div>

          {/* Chunk 4I: cue drop + Follow Mode (default OFF, per document) */}
          <div
            className="flex items-center justify-between gap-2 rounded-[14px] px-3 py-2"
            style={{ backgroundColor: uiTokens.tileSurface }}
          >
            <button
              type="button"
              role="switch"
              aria-checked={followEnabled}
              data-testid="pdf-audio-follow-toggle"
              onClick={onToggleFollow}
              className="min-h-[44px] flex items-center gap-2 text-[12.5px] font-medium"
              style={{ color: uiTokens.textPrimary }}
            >
              <span
                className="relative inline-block w-9 h-5 rounded-full transition-colors"
                style={{
                  backgroundColor: followEnabled ? uiTokens.amberAccent : uiTokens.textSecondary,
                  opacity: followEnabled ? 1 : 0.45,
                }}
              >
                <span
                  className="absolute top-0.5 w-4 h-4 rounded-full bg-white transition-all"
                  style={{ left: followEnabled ? '18px' : '2px' }}
                />
              </span>
              Follow playback
            </button>
            <button
              type="button"
              data-testid="pdf-audio-drop-cue-btn"
              onClick={onDropCue}
              disabled={!isRecording}
              title={isRecording ? `Drop a cue on page ${currentPage + 1}` : 'Start recording to drop cues'}
              className="min-h-[44px] px-3 rounded-xl flex items-center gap-1.5 text-xs font-semibold transition hover:opacity-90 disabled:opacity-40"
              style={{ backgroundColor: uiTokens.sheetSurface, color: uiTokens.amberAccent }}
            >
              <Flag className="w-3.5 h-3.5" />
              <span>Drop cue</span>
            </button>
          </div>
          {followEnabled && followSuspended && playback && (
            <button
              type="button"
              data-testid="pdf-audio-resume-follow-btn"
              onClick={onResumeFollow}
              className="w-full min-h-[40px] rounded-full text-[12px] font-semibold"
              style={{ backgroundColor: uiTokens.amberMutedContainer, color: uiTokens.amberAccent }}
            >
              Resume follow
            </button>
          )}

          {(permissionDenied || statusError) && (
            <div
              className="rounded-xl p-3 text-xs"
              style={{
                backgroundColor: tokens.dangerContainer,
                color: uiTokens.danger,
              }}
            >
              {permissionDenied
                ? 'Allow browser microphone access to record voice notes.'
                : statusError}
            </div>
          )}

          {/* Chunk 4H: player for the loaded clip */}
          {playback && (() => {
            const clip = clips.find((c) => c.id === playback.clipId);
            if (!clip) return null;
            const duration = Math.max(1, playback.durationMs);
            const shownMs = dragMs ?? Math.min(Math.max(playback.positionMs, 0), duration);
            const levels = clip.waveform ?? [];
            const played = shownMs / duration;
            return (
              <div
                data-testid="pdf-audio-player-card"
                className="rounded-[14px] px-3 py-2.5 space-y-2"
                style={{ backgroundColor: uiTokens.tileSurface }}
              >
                {levels.length > 0 && (
                  <div
                    role="img"
                    aria-label="Audio waveform, click to seek"
                    data-testid="pdf-audio-waveform"
                    className="flex items-center h-10 cursor-pointer"
                    onClick={(e) => {
                      const r = e.currentTarget.getBoundingClientRect();
                      const f = r.width > 0 ? (e.clientX - r.left) / r.width : 0;
                      onSeek(Math.min(Math.max(f, 0), 1) * duration);
                    }}
                  >
                    {levels.map((level, i) => (
                      <span
                        key={i}
                        className="flex-1 flex items-center justify-center h-full pointer-events-none"
                      >
                        <span
                          className="block w-[60%] rounded-full"
                          style={{
                            height: `${Math.max(level * 100, 5)}%`,
                            backgroundColor:
                              (i + 0.5) / levels.length <= played
                                ? uiTokens.amberAccent
                                : uiTokens.textSecondary,
                            opacity: (i + 0.5) / levels.length <= played ? 1 : 0.4,
                          }}
                        />
                      </span>
                    ))}
                  </div>
                )}
                <input
                  type="range"
                  data-testid="pdf-audio-seek-bar"
                  aria-label="Playback position"
                  min={0}
                  max={duration}
                  step={100}
                  value={shownMs}
                  onChange={(e) => setDragMs(Number(e.target.value))}
                  onPointerUp={() => {
                    if (dragMs !== null) onSeek(dragMs);
                    setDragMs(null);
                  }}
                  onKeyUp={() => {
                    if (dragMs !== null) onSeek(dragMs);
                    setDragMs(null);
                  }}
                  onBlur={() => setDragMs(null)}
                  className="w-full"
                  style={{ accentColor: uiTokens.amberAccent }}
                />
                <div className="flex items-center justify-between">
                  <span className="text-[12px] tabular-nums" style={{ color: uiTokens.textSecondary }}>
                    {formatElapsedMmSs(Math.floor(shownMs / 1000))}
                  </span>
                  <div className="flex items-center">
                    <button
                      type="button"
                      data-testid="pdf-audio-back10-btn"
                      aria-label="Back 10 seconds"
                      onClick={() => onSkip(-10_000)}
                      className="min-w-[44px] min-h-[44px] flex items-center justify-center"
                      style={{ color: uiTokens.textPrimary }}
                    >
                      <RotateCcw className="w-5 h-5" />
                    </button>
                    <button
                      type="button"
                      data-testid="pdf-audio-pause-btn"
                      aria-label={playback.paused ? 'Resume playback' : 'Pause playback'}
                      onClick={onTogglePause}
                      className="min-w-[44px] min-h-[44px] flex items-center justify-center"
                      style={{ color: uiTokens.amberAccent }}
                    >
                      {playback.paused ? <Play className="w-6 h-6" /> : <Pause className="w-6 h-6" />}
                    </button>
                    <button
                      type="button"
                      data-testid="pdf-audio-forward10-btn"
                      aria-label="Forward 10 seconds"
                      onClick={() => onSkip(10_000)}
                      className="min-w-[44px] min-h-[44px] flex items-center justify-center"
                      style={{ color: uiTokens.textPrimary }}
                    >
                      <RotateCw className="w-5 h-5" />
                    </button>
                    <button
                      type="button"
                      data-testid="pdf-audio-stop-play-btn"
                      aria-label="Stop playback"
                      onClick={onStopPlayback}
                      className="min-w-[44px] min-h-[44px] flex items-center justify-center"
                      style={{ color: uiTokens.textSecondary }}
                    >
                      <Square className="w-4 h-4 fill-current" />
                    </button>
                  </div>
                  <span className="text-[12px] tabular-nums" style={{ color: uiTokens.textSecondary }}>
                    {formatElapsedMmSs(Math.floor(duration / 1000))}
                  </span>
                </div>
                <div className="flex gap-1" role="group" aria-label="Playback speed">
                  {PDF_AUDIO_SPEED_CHOICES.map((speed) => {
                    const selected = playback.speed === speed;
                    return (
                      <button
                        key={speed}
                        type="button"
                        data-testid={`pdf-audio-speed-${speed}`}
                        aria-pressed={selected}
                        onClick={() => onSetSpeed(speed)}
                        className="flex-1 min-h-[40px] rounded-[10px] text-[11.5px]"
                        style={{
                          backgroundColor: selected ? uiTokens.amberMutedContainer : uiTokens.sheetSurface,
                          color: selected ? uiTokens.amberAccent : uiTokens.textSecondary,
                          fontWeight: selected ? 600 : 400,
                        }}
                      >
                        {audioSpeedLabel(speed)}
                      </button>
                    );
                  })}
                </div>
                {cues.length > 0 && (
                  <div className="max-h-36 overflow-y-auto" data-testid="pdf-audio-cue-list">
                    {cues.map((cue) => (
                      <button
                        key={cue.id}
                        type="button"
                        data-testid={`pdf-audio-cue-${cue.id}`}
                        onClick={() => onJumpToCue(cue)}
                        className="w-full min-h-[44px] flex items-center gap-2.5 text-left"
                      >
                        <span
                          className="text-[12px] font-semibold tabular-nums"
                          style={{ color: uiTokens.amberAccent }}
                        >
                          {formatElapsedMmSs(Math.floor(cue.offsetMs / 1000))}
                        </span>
                        <span className="text-[12px]" style={{ color: uiTokens.textPrimary }}>
                          {cueKindLabel(cue.kind)}
                          {cue.page >= 0 ? ` · p. ${cue.page + 1}` : ''}
                        </span>
                      </button>
                    ))}
                  </div>
                )}
              </div>
            );
          })()}

          {/* Inset Grouped Clips List */}
          {clips.length === 0 ? (
            <div
              className="rounded-[14px] py-5 px-4 text-center text-[13px]"
              style={{
                backgroundColor: uiTokens.tileSurface,
                color: uiTokens.textSecondary,
              }}
            >
              No voice clips yet
            </div>
          ) : (
            <div
              className="max-h-60 overflow-y-auto rounded-[14px]"
              style={{
                backgroundColor: uiTokens.tileSurface,
                border: '1px solid rgba(255,255,255,0.06)',
              }}
            >
              {clips.map((clip, idx) => {
                const isLoaded = playingClipId === clip.id;
                const isPlaying = isLoaded && !(playback?.paused ?? false);
                const label = webAudioClipLabel(clip);
                return (
                  <React.Fragment key={clip.id}>
                    {idx > 0 && (
                      <div style={{ height: '1px', backgroundColor: uiTokens.divider, opacity: 0.45 }} />
                    )}
                    <div
                      className="flex items-center gap-1.5 px-1.5 py-1 transition"
                      style={{
                        backgroundColor: isLoaded ? uiTokens.amberMutedContainer : 'transparent',
                      }}
                    >
                      <button
                        type="button"
                        data-testid={`pdf-audio-play-${clip.id}`}
                        onClick={() => onTogglePlayClip(clip)}
                        aria-label={isPlaying ? `Pause ${label}` : `Play ${label}`}
                        className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg"
                      >
                        <span
                          className="w-8 h-8 rounded-full flex items-center justify-center"
                          style={{
                            backgroundColor: uiTokens.sheetSurface,
                            color: uiTokens.amberAccent,
                          }}
                        >
                          {isPlaying ? <Pause className="w-4 h-4" /> : <Play className="w-4 h-4" />}
                        </span>
                      </button>

                      <div className="min-w-0 flex-1">
                        {renamingId === clip.id ? (
                          <input
                            autoFocus
                            data-testid={`pdf-audio-rename-input-${clip.id}`}
                            aria-label="Recording name"
                            value={renameDraft}
                            maxLength={80}
                            onChange={(e) => setRenameDraft(e.target.value)}
                            onFocus={(e) => e.currentTarget.select()}
                            onBlur={() => commitRename(clip.id)}
                            onKeyDown={(e) => {
                              if (e.key === 'Enter') {
                                e.preventDefault();
                                commitRename(clip.id);
                              }
                            }}
                            className="w-full rounded-md px-1.5 py-1 text-[13px] font-medium outline-none"
                            style={{
                              backgroundColor: uiTokens.sheetSurface,
                              color: uiTokens.textPrimary,
                              border: `1px solid ${uiTokens.amberAccent}`,
                            }}
                          />
                        ) : (
                          <button
                            type="button"
                            data-testid={`pdf-audio-rename-${clip.id}`}
                            aria-label={`Rename ${label}`}
                            onClick={() => {
                              renameCommittedRef.current = false;
                              setRenameDraft(label);
                              setRenamingId(clip.id);
                            }}
                            className="max-w-full flex items-center gap-1 text-left text-[13px] font-medium"
                            style={{ color: uiTokens.textPrimary }}
                          >
                            <span className="truncate">{label}</span>
                            <Pencil className="w-3 h-3 shrink-0 opacity-50" />
                          </button>
                        )}
                        <div
                          className="text-[11.5px] tabular-nums"
                          style={{ color: uiTokens.textSecondary }}
                        >
                          {formatElapsedMmSs(clip.durationSeconds)}
                        </div>
                      </div>

                      <button
                        type="button"
                        data-testid={`pdf-audio-delete-${clip.id}`}
                        onClick={() => onDeleteClip(clip.id)}
                        aria-label={`Delete ${label}`}
                        className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg transition hover:bg-white/5"
                        style={{ color: uiTokens.danger }}
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </React.Fragment>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
