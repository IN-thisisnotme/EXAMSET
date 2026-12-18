import test from 'node:test';
import assert from 'node:assert/strict';

import {
  PDF_AUDIO_SPEED_CHOICES,
  audioPageAt,
  audioSpeedLabel,
  buildWaveform,
  clampAudioPosition,
  cleanAudioTitle,
  followTargetPage,
  sanitizeAudioSpeed,
  shouldAddPageCue,
  sortCues,
  type PdfAudioCue,
} from '../src/utils/pdfAudioStudio';

const cue = (offsetMs: number, page: number, kind: PdfAudioCue['kind'] = 'PAGE_CHANGE'): PdfAudioCue => ({
  id: `c-${offsetMs}`,
  clipId: 'c1',
  offsetMs,
  page,
  kind,
});

// ---- 4H (mirrors PdfAudioPlaybackMathTest.kt) ----

test('position is clamped to the clip', () => {
  assert.equal(clampAudioPosition(-5_000, 20_000), 0);
  assert.equal(clampAudioPosition(25_000, 20_000), 20_000);
  assert.equal(clampAudioPosition(100, -1), 0);
  assert.equal(clampAudioPosition(Number.NaN, 20_000), 0);
});

test('unknown speed falls back to normal; labels match Android', () => {
  assert.deepEqual([...PDF_AUDIO_SPEED_CHOICES], [0.75, 1, 1.25, 1.5, 1.75, 2]);
  assert.equal(sanitizeAudioSpeed(1.5), 1.5);
  assert.equal(sanitizeAudioSpeed(9), 1);
  assert.equal(audioSpeedLabel(1), '1×');
  assert.equal(audioSpeedLabel(0.75), '0.75×');
});

test('waveform keeps bucket peaks relative to the loudest sample', () => {
  assert.deepEqual(buildWaveform([10, 50, 100, 20], 2), [0.5, 1]);
  assert.equal(buildWaveform(Array.from({ length: 1000 }, (_, i) => i + 1)).length, 64);
  assert.equal(buildWaveform([1, 2, 3]).length, 3);
});

test('silence or no samples gives no waveform', () => {
  assert.deepEqual(buildWaveform([]), []);
  assert.deepEqual(buildWaveform([0, 0, 0]), []);
});

test('titles are trimmed, bounded and blank means default', () => {
  assert.equal(cleanAudioTitle('  Lecture 1\npart  '), 'Lecture 1 part');
  assert.equal(cleanAudioTitle('a'.repeat(200))?.length, 80);
  assert.equal(cleanAudioTitle('   '), null);
});

// ---- 4I (mirrors PdfAudioCueMathTest.kt, page-at / dedupe parts) ----

test('audioPageAt returns the last cue at or before the position', () => {
  const cues = [cue(0, 2), cue(5_000, 3), cue(9_000, 7)];
  assert.equal(audioPageAt(cues, 0), 2);
  assert.equal(audioPageAt(cues, 4_999), 2);
  assert.equal(audioPageAt(cues, 5_000), 3);
  assert.equal(audioPageAt(cues, 60_000), 7);
});

test('audioPageAt is null before the first cue and ignores pages below zero', () => {
  assert.equal(audioPageAt([cue(2_000, 4)], 1_000), null);
  assert.equal(audioPageAt([cue(0, -1)], 500), null);
  assert.equal(audioPageAt([], 500), null);
});

test('page cue is skipped when the page did not change', () => {
  assert.equal(shouldAddPageCue([], 0), true);
  assert.equal(shouldAddPageCue([cue(0, 3)], 3), false);
  assert.equal(shouldAddPageCue([cue(0, 3)], 4), true);
  assert.equal(shouldAddPageCue([], -1), false);
  // a page-less manual cue does not count as "the last page"
  assert.equal(shouldAddPageCue([cue(0, 3), cue(1_000, -1, 'MANUAL')], 3), false);
});

test('sortCues orders by time and keeps insertion order for ties', () => {
  const a = { ...cue(5_000, 1), id: 'a' };
  const b = { ...cue(1_000, 2), id: 'b' };
  const c = { ...cue(5_000, 3), id: 'c' };
  assert.deepEqual(sortCues([a, b, c]).map((x) => x.id), ['b', 'a', 'c']);
});

test('follow mode only moves the page when enabled, not suspended and the page differs', () => {
  const cues = [cue(0, 2), cue(5_000, 3)];
  const base = { followEnabled: true, suspended: false, cues, positionMs: 6_000, currentPage: 2 };
  assert.equal(followTargetPage(base), 3);
  assert.equal(followTargetPage({ ...base, currentPage: 3 }), null);
  assert.equal(followTargetPage({ ...base, followEnabled: false }), null);
  assert.equal(followTargetPage({ ...base, suspended: true }), null);
  assert.equal(followTargetPage({ ...base, cues: [] }), null);
});
