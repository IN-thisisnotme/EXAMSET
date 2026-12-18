import test from 'node:test';
import assert from 'node:assert/strict';

import {
  getEffectiveLayerVisibility,
  normalizeDocumentViewerPrefs,
  createDefaultDocumentViewerPrefs,
  normalizeStudyDocBookmarks,
  upsertStudyDocBookmark,
  removeStudyDocBookmark,
  getStudyDocProgressPercent,
} from '../src/types/studyDocs';
import {
  PageRenderLruCache,
  makePageRenderCacheKey,
  StudyDocRenderError,
} from '../src/utils/pageRenderCache';
import {
  assemblePdfTextLines,
  buildTextSnippet,
  selectPositionedTextInRect,
} from '../src/utils/pdfRendererAdapter';
import { buildPdfFromRenderedJpegPages } from '../src/utils/studyDocPdfExporter';

test('normalizeDocumentViewerPrefs upgrades legacy inkAndNotes and preserves 5 independent layer toggles + cover sheet clamp', () => {
  const legacy = normalizeDocumentViewerPrefs({
    showAllAnnotations: false,
    layerVisibility: {
      highlights: true,
      inkAndNotes: false,
      masks: true,
    } as never,
    coverSheet: {
      enabled: true,
      orientation: 'VERTICAL',
      fraction: 0.99,
      opacity: 0.2,
    },
  });

  assert.equal(legacy.showAllAnnotations, false);
  assert.equal(legacy.layerVisibility.highlights, true);
  assert.equal(legacy.layerVisibility.ink, false);
  assert.equal(legacy.layerVisibility.textNotes, false);
  assert.equal(legacy.layerVisibility.shapes, false);
  assert.equal(legacy.layerVisibility.masks, true);
  assert.equal(legacy.coverSheet.orientation, 'VERTICAL');
  assert.equal(legacy.coverSheet.fraction, 0.9);
  assert.equal(legacy.coverSheet.opacity, 0.75);

  // Master toggle hides everything without erasing individual layer toggles
  const hiddenEff = getEffectiveLayerVisibility(legacy);
  assert.deepEqual(hiddenEff, {
    highlights: false,
    ink: false,
    textNotes: false,
    shapes: false,
    masks: false,
  });

  // Turning master toggle back on reveals preserved layer flags
  const restoredEff = getEffectiveLayerVisibility({ ...legacy, showAllAnnotations: true });
  assert.deepEqual(restoredEff, {
    highlights: true,
    ink: false,
    textNotes: false,
    shapes: false,
    masks: true,
  });

  const defaults = createDefaultDocumentViewerPrefs();
  assert.equal(defaults.showAllAnnotations, true);
  assert.equal(defaults.layerVisibility.shapes, true);
});

test('PageRenderLruCache enforces MB budget eviction, calls onEvict safely, and invalidates by docId', () => {
  const evictedKeys: string[] = [];
  // Budget = 4000 bytes; each 20x10 RGBA surface is 800 bytes => max 5 items
  const cache = new PageRenderLruCache<{ width: number; height: number }>(4000, (_v, k) => {
    evictedKeys.push(k);
  });

  for (let p = 0; p < 5; p++) {
    const key = makePageRenderCacheKey('docA', p, 100);
    assert.equal(cache.set(key, { width: 20, height: 10 }), true);
  }
  assert.equal(cache.size, 5);
  assert.equal(cache.currentBytes, 4000);

  // Touch page 0 so page 1 becomes least recently used
  assert.ok(cache.get(makePageRenderCacheKey('docA', 0, 100)));

  // Adding 6th item should evict page 1
  const k5 = makePageRenderCacheKey('docA', 5, 100);
  assert.equal(cache.set(k5, { width: 20, height: 10 }), true);
  assert.equal(cache.size, 5);
  assert.equal(cache.get(makePageRenderCacheKey('docA', 1, 100)), undefined);
  assert.ok(evictedKeys.includes(makePageRenderCacheKey('docA', 1, 100)));

  // Surface exceeding total budget returns false without wiping existing cache
  assert.equal(cache.set('docA:huge:100', { width: 100, height: 100 }), false);
  assert.equal(cache.size, 5);

  // Document-scoped invalidation removes only docA keys
  cache.set(makePageRenderCacheKey('docB', 0, 100), { width: 20, height: 10 });
  const removed = cache.invalidateDocument('docA');
  assert.ok(removed >= 4);
  assert.equal(cache.size, 1);
  assert.ok(cache.get(makePageRenderCacheKey('docB', 0, 100)));
});

test('buildPdfFromRenderedJpegPages writes valid multi-page %PDF-1.4 structure and rejects empty pages', () => {
  assert.throws(() => buildPdfFromRenderedJpegPages([]), /zero rendered pages/);

  const fakeJpeg = new Uint8Array([0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10, 0x4a, 0x46, 0x49, 0x46, 0xff, 0xd9]);
  const pdfBytes = buildPdfFromRenderedJpegPages([
    { jpegBytes: fakeJpeg, widthPx: 800, heightPx: 1120 },
    { jpegBytes: fakeJpeg, widthPx: 1200, heightPx: 900 },
  ]);

  const ascii = new TextDecoder('latin1').decode(pdfBytes);
  assert.ok(ascii.startsWith('%PDF-1.4\n'));
  assert.ok(ascii.includes('/Count 2'));
  assert.ok(ascii.includes('/Subtype /Image'));
  assert.ok(ascii.includes('/Filter /DCTDecode'));
  assert.ok(ascii.includes('/Width 800'));
  assert.ok(ascii.includes('/Width 1200'));
  assert.ok(ascii.trimEnd().endsWith('%%EOF'));

  const err = new StudyDocRenderError('PASSWORD_PROTECTED', 'Locked PDF');
  assert.equal(err.code, 'PASSWORD_PROTECTED');
});

test('named study doc bookmarks upgrade legacy integer arrays and compute monotonic reading progress', () => {
  const upgraded = normalizeStudyDocBookmarks([0, 4, 2, -3]);
  assert.deepEqual(
    upgraded.map((b) => b.page),
    [0, 2, 4]
  );
  assert.equal(upgraded[1].label, 'Page 3');

  const withNamed = upsertStudyDocBookmark([0], 2, 'Fundamental Rights');
  assert.equal(withNamed.length, 2);
  assert.equal(withNamed.find((b) => b.page === 2)?.label, 'Fundamental Rights');

  const afterRemove = removeStudyDocBookmark(withNamed, 0);
  assert.equal(afterRemove.length, 1);
  assert.equal(afterRemove[0].page, 2);

  assert.equal(
    getStudyDocProgressPercent({
      pageCount: 10,
      lastOpenedPage: 1,
      viewerPrefs: { highestPageReached: 7 },
    }),
    80
  );
  assert.equal(getStudyDocProgressPercent({ pageCount: 0, lastOpenedPage: 0 }), 0);
});

test('PDF region text selection & search snippet builder extract MCQ lines cleanly', () => {
  const items = [
    { str: '1. Consider Article 32.', normX: 0.1, normY: 0.2, normWidth: 0.4, normHeight: 0.02, hasEOL: true },
    { str: '(A) Habeas Corpus', normX: 0.1, normY: 0.25, normWidth: 0.3, normHeight: 0.02, hasEOL: true },
    { str: 'Unrelated footer', normX: 0.1, normY: 0.9, normWidth: 0.2, normHeight: 0.02, hasEOL: true },
  ];
  const full = assemblePdfTextLines(items);
  assert.ok(full.includes('Article 32'));

  const cropped = selectPositionedTextInRect(items, { x: 0.05, y: 0.15, width: 0.6, height: 0.2 });
  assert.ok(cropped.includes('1. Consider Article 32.'));
  assert.ok(cropped.includes('(A) Habeas Corpus'));
  assert.ok(!cropped.includes('Unrelated footer'));

  const snippet = buildTextSnippet('This paragraph covers Constitutional Remedies in Part III of the Constitution.', 'Remedies', 60);
  assert.ok(snippet.includes('Remedies'));
});
