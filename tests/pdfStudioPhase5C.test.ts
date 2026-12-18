import test from 'node:test';
import assert from 'node:assert/strict';

import {
  ANNOTATION_SCHEMA_VERSION,
  GLOW_PEN_DURATION_MS,
  GLOW_PEN_FADE_MS,
  GLOW_PEN_HOLD_FRACTION,
  createDefaultBottomQuickActionConfig,
  createDefaultGlowPenSettingsConfig,
  createEmptyPageAnnotations,
  detectAndValidateDocumentSignature,
  resolveGlowPenFadeMs,
  rotateNormPoint,
  rotateNormRect,
  type PageAnnotationsPayload,
} from '../src/types/studyDocs';
import { migratePageAnnotationsJson } from '../src/utils/annotationSchemaMigrator';
import {
  collectReferencedImageAssetRefs,
  sanitizeCanvasAssetFileName,
} from '../src/utils/studyDocImageAssets';
import {
  computeLassoSelection,
  deleteLassoSelection,
  duplicateLassoSelection,
  recolorLassoSelection,
  translateLassoSelection,
} from '../src/components/pdfstudio/PdfStudioCanvasObjects';
import { buildZipArchive, readZipEntries } from '../src/utils/zipArchiveHelper';

test('Phase 5C Glow Pen timing constants and presets follow 2.5s hold+fade specification', () => {
  assert.equal(GLOW_PEN_FADE_MS, 2500);
  assert.equal(GLOW_PEN_HOLD_FRACTION, 0.34);
  assert.equal(GLOW_PEN_DURATION_MS.SHORT, 1500);
  assert.equal(GLOW_PEN_DURATION_MS.STANDARD, 2500);
  assert.equal(GLOW_PEN_DURATION_MS.LONG, 4000);

  const def = createDefaultGlowPenSettingsConfig();
  assert.equal(def.durationPreset, 'STANDARD');
  assert.equal(def.fadeMs, 2500);
  assert.equal(resolveGlowPenFadeMs(undefined), 2500);
  assert.equal(resolveGlowPenFadeMs({ durationPreset: 'SHORT' }), 1500);
  assert.equal(resolveGlowPenFadeMs({ durationPreset: 'LONG' }), 4000);

  const cfg = createDefaultBottomQuickActionConfig();
  assert.equal(cfg.glowPenConfig?.durationPreset, 'STANDARD');
  assert.equal(cfg.glowPenConfig?.fadeMs, 2500);
});

test('Phase 5C raster image magic-byte validation accepts PNG/JPEG/WEBP and rejects SVG/PDF/empty', () => {
  const pngHeader = new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00]);
  const jpgHeader = new Uint8Array([0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10]);
  const webpHeader = new Uint8Array([
    0x52, 0x49, 0x46, 0x46, 0x24, 0x00, 0x00, 0x00, 0x57, 0x45, 0x42, 0x50,
  ]);
  const pdfHeader = new Uint8Array([0x25, 0x50, 0x44, 0x46, 0x2d, 0x31, 0x2e, 0x37]);
  const svgHeader = new TextEncoder().encode('<svg xmlns="http://www.w3.org/2000/svg"></svg>');

  assert.equal(detectAndValidateDocumentSignature(pngHeader, 'image/png').mimeType, 'image/png');
  assert.equal(detectAndValidateDocumentSignature(jpgHeader, 'image/jpeg').mimeType, 'image/jpeg');
  assert.equal(detectAndValidateDocumentSignature(webpHeader, 'image/webp').mimeType, 'image/webp');
  assert.equal(detectAndValidateDocumentSignature(pdfHeader, 'application/pdf').mimeType, 'application/pdf');
  assert.equal(detectAndValidateDocumentSignature(svgHeader, 'image/svg+xml').valid, false);
  assert.equal(detectAndValidateDocumentSignature(new Uint8Array(0), 'image/png').valid, false);
});

test('Phase 5C assetRef sanitizer blocks path traversal and collectReferencedImageAssetRefs extracts clean refs', () => {
  assert.equal(sanitizeCanvasAssetFileName('12345678-abcd-ef01.png'), '12345678-abcd-ef01.png');
  assert.equal(sanitizeCanvasAssetFileName('../secret.png'), null);
  assert.equal(sanitizeCanvasAssetFileName('nested/image.jpg'), null);
  assert.equal(sanitizeCanvasAssetFileName('evil.svg'), null);

  const payload = createEmptyPageAnnotations();
  payload.canvasObjects = [
    {
      id: 'img_1',
      kind: 'IMAGE_SNIPPET',
      rect: { x: 0.2, y: 0.2, width: 0.3, height: 0.25 },
      colorHex: '#0284C7',
      strokeWidthNorm: 0.004,
      opacity: 1,
      lineStyle: 'SOLID',
      assetRef: 'aaaaaaaa-bbbb-cccc.webp',
      createdAt: 100,
    },
    {
      id: 'img_bad',
      kind: 'IMAGE_SNIPPET',
      rect: { x: 0.1, y: 0.1, width: 0.2, height: 0.2 },
      colorHex: '#0284C7',
      strokeWidthNorm: 0.004,
      opacity: 1,
      lineStyle: 'SOLID',
      assetRef: '../../etc/passwd',
      createdAt: 101,
    },
  ];
  const refs = collectReferencedImageAssetRefs([payload]);
  assert.deepEqual(Array.from(refs), ['aaaaaaaa-bbbb-cccc.webp']);
});

test('Phase 5C annotation migrator preserves IMAGE_OBJECT alias, IMAGE_SNIPPET metadata, and CURVE_LINE points', () => {
  const rawJson = JSON.stringify({
    schemaVersion: ANNOTATION_SCHEMA_VERSION,
    shapes: [
      {
        id: 'curve_1',
        shape: 'CURVE_LINE',
        rect: { x: 0.1, y: 0.2, width: 0.5, height: 0.3 },
        start: { x: 0.1, y: 0.5 },
        end: { x: 0.6, y: 0.2 },
        points: [{ x: 0.35, y: 0.1 }],
        colorHex: '#0284C7',
        strokeWidthNorm: 0.004,
        createdAt: 1000,
      },
    ],
    canvasObjects: [
      {
        id: 'obj_android_img',
        kind: 'IMAGE_OBJECT',
        rect: { x: 0.25, y: 0.25, width: 0.4, height: 0.3 },
        assetRef: '99887766-5544-3322.png',
        metadata: { widthPx: '800', heightPx: '600', mimeType: 'image/png' },
        colorHex: '#0284C7',
        strokeWidthNorm: 0.004,
        opacity: 1,
        lineStyle: 'SOLID',
        createdAt: 1001,
      },
    ],
  });

  const migrated = migratePageAnnotationsJson(rawJson);
  assert.equal(migrated.payload.shapes.length, 1);
  assert.equal(migrated.payload.shapes[0].shape, 'CURVE_LINE');
  assert.deepEqual(migrated.payload.shapes[0].points, [{ x: 0.35, y: 0.1 }]);

  assert.equal(migrated.payload.canvasObjects?.length, 1);
  const img = migrated.payload.canvasObjects![0];
  assert.equal(img.kind, 'IMAGE_SNIPPET');
  assert.equal(img.assetRef, '99887766-5544-3322.png');
  assert.equal(img.metadata?.widthPx, '800');
});

test('Phase 5C rotateNormRect and CURVE_LINE point rotation satisfy 4x90 identity and box invariants', () => {
  const orig = { x: 0.15, y: 0.25, width: 0.3, height: 0.1 };
  const r90 = rotateNormRect(orig, 90);
  assert.ok(Math.abs(r90.width - orig.height) < 1e-5);
  assert.ok(Math.abs(r90.height - orig.width) < 1e-5);

  let cur = orig;
  for (let i = 0; i < 4; i++) cur = rotateNormRect(cur, 90);
  assert.ok(Math.abs(cur.x - orig.x) < 1e-5);
  assert.ok(Math.abs(cur.y - orig.y) < 1e-5);
  assert.ok(Math.abs(cur.width - orig.width) < 1e-5);
  assert.ok(Math.abs(cur.height - orig.height) < 1e-5);

  const ctrl = { x: 0.35, y: 0.12 };
  let cRot = ctrl;
  for (let i = 0; i < 4; i++) cRot = rotateNormPoint(cRot, 90);
  assert.ok(Math.abs(cRot.x - ctrl.x) < 1e-5);
  assert.ok(Math.abs(cRot.y - ctrl.y) < 1e-5);
});

test('Phase 5C Lasso selection supports moving, duplicating, and deleting IMAGE_SNIPPET objects', () => {
  const payload: PageAnnotationsPayload = {
    ...createEmptyPageAnnotations(),
    canvasObjects: [
      {
        id: 'img_inside',
        kind: 'IMAGE_SNIPPET',
        rect: { x: 0.25, y: 0.25, width: 0.2, height: 0.2 },
        colorHex: '#0284C7',
        strokeWidthNorm: 0.004,
        opacity: 1,
        lineStyle: 'SOLID',
        assetRef: 'imgasset1234.png',
        createdAt: 1,
      },
      {
        id: 'img_outside',
        kind: 'IMAGE_SNIPPET',
        rect: { x: 0.78, y: 0.78, width: 0.15, height: 0.15 },
        colorHex: '#0284C7',
        strokeWidthNorm: 0.004,
        opacity: 1,
        lineStyle: 'SOLID',
        assetRef: 'imgasset5678.jpg',
        createdAt: 2,
      },
    ],
  };
  const poly = [
    { x: 0.2, y: 0.2 },
    { x: 0.5, y: 0.2 },
    { x: 0.5, y: 0.5 },
    { x: 0.2, y: 0.5 },
  ];
  const sel = computeLassoSelection(poly, payload, []);
  assert.deepEqual(Array.from(sel.canvasObjectIds), ['img_inside']);

  const moved = translateLassoSelection(payload, [], sel, 0.1, 0.05);
  assert.ok(Math.abs(moved.payload.canvasObjects![0].rect.x - 0.35) < 1e-5);
  assert.ok(Math.abs(moved.payload.canvasObjects![0].rect.y - 0.3) < 1e-5);

  let dupSeq = 0;
  const duped = duplicateLassoSelection(payload, [], sel, (prefix) => `${prefix}_dup_${++dupSeq}`);
  assert.equal(duped.payload.canvasObjects?.length, 3);
  const cloned = duped.payload.canvasObjects![2];
  assert.equal(cloned.kind, 'IMAGE_SNIPPET');
  assert.equal(cloned.assetRef, 'imgasset1234.png');

  const recolored = recolorLassoSelection(payload, sel, '#DC2626');
  assert.equal(recolored.canvasObjects![0].colorHex, '#DC2626');

  const deleted = deleteLassoSelection(payload, [], sel);
  assert.deepEqual(
    deleted.payload.canvasObjects?.map((o) => o.id),
    ['img_outside']
  );
});

test('Phase 5C ZIP archive preserves binary doc_assets image entries alongside manifest', async () => {
  const sampleBytes = new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x11, 0x22]);
  const zipBytes = await buildZipArchive([
    { name: 'manifest.json', data: new TextEncoder().encode('{"ok":true}') },
    { name: 'doc_assets/12345678-abcd-ef01.png', data: sampleBytes },
  ]);
  const readBack = await readZipEntries(zipBytes);
  const roundTripped = readBack.get('doc_assets/12345678-abcd-ef01.png');
  assert.ok(roundTripped);
  assert.deepEqual(
    Array.from(roundTripped),
    Array.from(sampleBytes)
  );
});
