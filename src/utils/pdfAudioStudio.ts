/*
 * Chunks 4H + 4I (Web): pure helpers for audio study playback and audio <-> PDF sync.
 * Mirrors Android `PdfAudioPlaybackMath` and `PdfAudioCueMath` so both platforms agree on
 * speeds, waveform bucketing, title cleaning, page-at-position and cue de-duplication.
 * No DOM or React imports, so it can be unit tested in Node.
 */

export const PDF_AUDIO_SPEED_CHOICES: readonly number[] = [0.75, 1, 1.25, 1.5, 1.75, 2];
export const PDF_AUDIO_SKIP_MS = 10_000;
export const PDF_AUDIO_WAVEFORM_BUCKETS = 64;
export const PDF_AUDIO_MAX_TITLE_LENGTH = 80;
/** After Follow Mode moves the page itself, page changes inside this window are not "manual". */
export const PDF_AUDIO_FOLLOW_GUARD_MS = 1200;

export function clampAudioPosition(positionMs: number, durationMs: number): number {
  const max = Number.isFinite(durationMs) ? Math.max(0, durationMs) : 0;
  const pos = Number.isFinite(positionMs) ? positionMs : 0;
  return Math.min(Math.max(pos, 0), max);
}

/** Returns `speed` when it is one of the offered choices, otherwise normal speed. */
export function sanitizeAudioSpeed(speed: number): number {
  return PDF_AUDIO_SPEED_CHOICES.includes(speed) ? speed : 1;
}

export function audioSpeedLabel(speed: number): string {
  return `${speed}×`;
}

/**
 * Reduces raw amplitude samples to at most `buckets` peaks in 0..1, relative to the loudest
 * sample. Returns an empty list when nothing audible was measured, so no fake shape is drawn.
 */
export function buildWaveform(
  samples: readonly number[],
  buckets: number = PDF_AUDIO_WAVEFORM_BUCKETS
): number[] {
  if (samples.length === 0 || buckets <= 0) return [];
  let peak = 0;
  for (const s of samples) if (s > peak) peak = s;
  if (peak <= 0) return [];
  const count = Math.min(buckets, samples.length);
  const out: number[] = [];
  for (let i = 0; i < count; i++) {
    const from = Math.floor((i * samples.length) / count);
    const to = Math.floor(((i + 1) * samples.length) / count);
    let max = 0;
    for (let j = from; j < to; j++) if (samples[j] > max) max = samples[j];
    out.push(max / peak);
  }
  return out;
}

/** Trimmed single-line title, or null to fall back to the default clip name. */
export function cleanAudioTitle(raw: string): string | null {
  const t = raw.replace(/\r?\n/g, ' ').trim().slice(0, PDF_AUDIO_MAX_TITLE_LENGTH).trim();
  return t.length > 0 ? t : null;
}

export type PdfAudioCueKind = 'PAGE_CHANGE' | 'MANUAL';

export interface PdfAudioCue {
  id: string;
  clipId: string;
  offsetMs: number;
  /** Zero-based page, or -1 when the cue is not tied to a page. */
  page: number;
  kind: PdfAudioCueKind;
}

/** Page the recording was on at `positionMs`: the last cue at or before that time. */
export function audioPageAt(cues: readonly PdfAudioCue[], positionMs: number): number | null {
  let best: PdfAudioCue | null = null;
  for (const cue of cues) {
    if (cue.page < 0 || cue.offsetMs > positionMs) continue;
    if (best === null || cue.offsetMs >= best.offsetMs) best = cue;
  }
  return best ? best.page : null;
}

/** True when a new page-change cue adds information (page differs from the last cue's page). */
export function shouldAddPageCue(existing: readonly PdfAudioCue[], page: number): boolean {
  if (page < 0) return false;
  for (let i = existing.length - 1; i >= 0; i--) {
    if (existing[i].page >= 0) return existing[i].page !== page;
  }
  return true;
}

export function cueKindLabel(kind: PdfAudioCueKind): string {
  return kind === 'PAGE_CHANGE' ? 'Page' : 'Cue';
}

/** Cues sorted by time (stable), without mutating the input. */
export function sortCues(cues: readonly PdfAudioCue[]): PdfAudioCue[] {
  return cues
    .map((c, i) => [c, i] as const)
    .sort((a, b) => a[0].offsetMs - b[0].offsetMs || a[1] - b[1])
    .map(([c]) => c);
}

/**
 * Follow Mode decision for one playback tick: the page to show, or null when nothing should
 * change (follow off, suspended by a manual page change, no cue yet, or already on that page).
 */
export function followTargetPage(args: {
  followEnabled: boolean;
  suspended: boolean;
  cues: readonly PdfAudioCue[];
  positionMs: number;
  currentPage: number;
}): number | null {
  if (!args.followEnabled || args.suspended) return null;
  const page = audioPageAt(args.cues, args.positionMs);
  return page === null || page === args.currentPage ? null : page;
}
