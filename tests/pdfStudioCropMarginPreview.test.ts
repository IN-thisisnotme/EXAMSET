import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import {
  CROP_MARGIN_FRACTION,
  createDefaultDocumentViewerPrefs,
  normalizeDocumentViewerPrefs,
} from '../src/types/studyDocs';

const read = (p: string) => fs.readFileSync(path.resolve(process.cwd(), p), 'utf8');

test('Chunk 4D-1 Crop Margin Preview defaults off and matches Android 7% margin', () => {
  assert.equal(createDefaultDocumentViewerPrefs().cropMarginPreview, false);
  assert.equal(normalizeDocumentViewerPrefs(null).cropMarginPreview, false);
  assert.equal(CROP_MARGIN_FRACTION, 0.07);
});

test('Chunk 4D-1 Crop Margin Preview survives a JSON round-trip and rejects non-boolean junk', () => {
  const on = normalizeDocumentViewerPrefs({ cropMarginPreview: true });
  assert.equal(on.cropMarginPreview, true);
  const again = normalizeDocumentViewerPrefs(JSON.parse(JSON.stringify(on)));
  assert.equal(again.cropMarginPreview, true);
  for (const junk of ['true', 1, {}, null]) {
    assert.equal(
      normalizeDocumentViewerPrefs({ cropMarginPreview: junk as unknown as boolean }).cropMarginPreview,
      false
    );
  }
});

test('Chunk 4D-1 Crop Margin Preview does not disturb other viewer prefs', () => {
  const base = createDefaultDocumentViewerPrefs();
  const toggled = normalizeDocumentViewerPrefs({ ...base, cropMarginPreview: true });
  assert.deepEqual({ ...toggled, cropMarginPreview: false }, normalizeDocumentViewerPrefs(base));
});

test('Chunk 4D-1 guide overlay is non-interactive, aria-hidden, and mounted only when enabled', () => {
  const guide = read('src/components/pdfstudio/PdfStudioCropMarginGuide.tsx');
  assert.match(guide, /pointer-events-none/);
  assert.match(guide, /aria-hidden="true"/);
  assert.match(guide, /dashed #F59E0B/);
  const canvas = read('src/components/pdfstudio/PdfStudioAnnotationCanvas.tsx');
  assert.match(canvas, /viewerPrefs\.cropMarginPreview && <PdfStudioCropMarginGuide \/>/);
});

test('Chunk 4D-1 More drawer exposes an accessible switch wired through PdfStudioTab and duplicate-view saves', () => {
  const drawer = read('src/components/pdfstudio/PdfStudioMoreDrawer.tsx');
  assert.match(drawer, /data-testid="pdf-more-crop-margin-row"/);
  assert.match(drawer, /role="switch"/);
  assert.match(drawer, /aria-checked=\{cropMarginPreview\}/);
  const tab = read('src/components/tabs/PdfStudioTab.tsx');
  assert.match(tab, /onToggleCropMarginPreview=/);
  assert.match(tab, /cropMarginPreview: nextPrefs\.cropMarginPreview/);
});
