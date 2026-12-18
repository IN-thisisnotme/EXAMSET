import test from 'node:test';
import assert from 'node:assert/strict';

import {
  ANNOTATION_SCHEMA_VERSION,
  clonePageAnnotationsPayload,
  createEmptyPageAnnotations,
  isPageAnnotationsEmpty,
  mapPenFamilyToInkPenFamily,
  type StudyDocumentRecord,
  createDefaultDocumentViewerPrefs,
} from '../src/types/studyDocs';
import {
  migrateMasksArray,
  migratePageAnnotations,
  migratePageAnnotationsJson,
  serializePageAnnotations,
} from '../src/utils/annotationSchemaMigrator';
import { StudyDocsIdbStore } from '../src/data/studyDocsIdbStore';
import {
  applyVaultRestoreToState,
  buildVaultArchive,
  inspectVaultArchiveText,
  type WorkspaceBackupState,
} from '../src/utils/vaultArchiveEngine';
import {
  buildAndroidZipVaultArchive,
  inspectAndroidZipBytes,
} from '../src/utils/androidZipVaultBridge';
import { EMPTY_BRAIN_LAB_STATS, DEFAULT_BRAIN_LAB_SETTINGS, DEFAULT_POMODORO_CONFIG } from '../src/types/phase5';
import { DEFAULT_DICTATION_CONFIG } from '../src/types/phase4';

test('Chunk 4E legacy v0/v1 annotation JSON upgrades cleanly and idempotently to schemaVersion=2', () => {
  const legacyV1Json = JSON.stringify({
    highlights: [
      {
        id: 'hl_1',
        kind: 'BOX',
        colorHex: '#FACC15',
        opacity: 0.34,
        rect: { x: 0.1, y: 0.2, width: 0.5, height: 0.04 },
        createdAt: 1000,
      },
    ],
    inkStrokes: [
      {
        id: 'ink_1',
        colorHex: '#0F766E',
        strokeWidthNorm: 0.004,
        points: [
          { x: 0.2, y: 0.3 },
          { x: 0.6, y: 0.45 },
        ],
        createdAt: 2000,
      },
    ],
    textNotes: [
      {
        id: 'note_1',
        position: { x: 0.4, y: 0.7 },
        text: 'Article 32',
        colorHex: '#FEF08A',
        createdAt: 3000,
      },
    ],
    shapes: [],
  });

  const first = migratePageAnnotationsJson(legacyV1Json);
  assert.equal(first.didMigrate, true);
  assert.equal(first.sourceVersion, 0);
  assert.equal(first.quarantinedEntries, 0);
  assert.equal(first.payload.schemaVersion, ANNOTATION_SCHEMA_VERSION);
  assert.equal(first.payload.inkStrokes[0].penFamily, 'BALLPOINT');
  assert.equal(first.payload.inkStrokes[0].lineStyle, 'SOLID');
  assert.equal(first.payload.inkStrokes[0].opacity, 1);
  assert.equal(first.payload.textNotes[0].anchorType, 'POINT');

  const wire = JSON.stringify(serializePageAnnotations(first.payload));
  const second = migratePageAnnotationsJson(wire);
  assert.equal(second.didMigrate, false);
  assert.equal(second.sourceVersion, 2);
  assert.deepEqual(second.payload, first.payload);
});

test('Chunk 4E quarantines corrupt entries & malformed JSON safely and clamps out-of-range coordinates', () => {
  const mixed = {
    schemaVersion: 1,
    highlights: [
      'corrupt-string',
      { id: 'hl_no_geom' },
      { id: 'hl_ok', kind: 'BOX', rect: { x: -0.4, y: 1.5, width: 0.2, height: 0.05 }, createdAt: 10 },
    ],
    inkStrokes: [
      { id: 'ink_empty', points: [] },
      {
        id: 'ink_ok',
        colorHex: '#1E293B',
        strokeWidthNorm: 0.005,
        points: [
          { x: 1.4, y: -0.2 },
          { x: 0.5, y: 0.5 },
        ],
        pressures: [1.7, -0.3, 0.8],
        timestampsMs: [500, 200],
        createdAt: 20,
      },
    ],
    textNotes: [{ id: 'bad_note', text: 'no pos' }],
  };

  const res = migratePageAnnotations(mixed);
  assert.equal(res.didMigrate, true);
  assert.equal(res.quarantinedEntries, 4);
  assert.equal(res.payload.highlights.length, 1);
  assert.equal(res.payload.highlights[0].rect?.x, 0);
  assert.equal(res.payload.highlights[0].rect?.y, 1);

  assert.equal(res.payload.inkStrokes.length, 1);
  assert.equal(res.payload.inkStrokes[0].points[0].x, 1);
  assert.equal(res.payload.inkStrokes[0].points[0].y, 0);
  assert.deepEqual(res.payload.inkStrokes[0].pressures, [1, 0]);
  assert.deepEqual(res.payload.inkStrokes[0].timestampsMs, [500, 500]);

  const garbage = migratePageAnnotationsJson('{broken');
  assert.equal(garbage.didMigrate, true);
  assert.equal(garbage.quarantinedEntries, 1);
  assert.equal(isPageAnnotationsEmpty(garbage.payload), true);

  const maskRes = migrateMasksArray([
    'invalid',
    { id: 'm_ok', rect: { x: 0.1, y: 0.2, width: 0.3, height: 0.1 }, label: 'Answer', isRevealed: false },
  ]);
  assert.equal(maskRes.quarantinedEntries, 1);
  assert.equal(maskRes.masks.length, 1);
});

test('Chunk 4E unknown top-level future extension fields survive serialize/deserialize round-trip', () => {
  const futurePayload = {
    schemaVersion: 3,
    highlights: [],
    inkStrokes: [],
    textNotes: [],
    shapes: [],
    textMarkups: [
      {
        id: 'tm_1',
        kind: 'SQUIGGLY',
        colorHex: '#EF4444',
        opacity: 0.85,
        quads: [
          {
            p1: { x: 0.1, y: 0.2 },
            p2: { x: 0.6, y: 0.2 },
            p3: { x: 0.6, y: 0.24 },
            p4: { x: 0.1, y: 0.24 },
          },
        ],
        strokeWidthNorm: 0.004,
        createdAt: 4000,
      },
    ],
    canvasObjects: [
      {
        id: 'co_1',
        kind: 'CALLOUT',
        rect: { x: 0.15, y: 0.5, width: 0.35, height: 0.1 },
        colorHex: '#0F766E',
        fillColorHex: '#CCFBF1',
        strokeWidthNorm: 0.003,
        opacity: 0.95,
        lineStyle: 'SOLID',
        text: 'Recall point',
        createdAt: 5000,
      },
    ],
    futureLayerIndex: { version: 9, pinned: true },
    futureTags: ['exam', 'pyq'],
  };

  const migrated = migratePageAnnotations(futurePayload);
  assert.equal(migrated.didMigrate, false);
  assert.equal(isPageAnnotationsEmpty(migrated.payload), false);
  assert.deepEqual(migrated.payload.unknownExtensions, {
    futureLayerIndex: { version: 9, pinned: true },
    futureTags: ['exam', 'pyq'],
  });

  const wireObj = serializePageAnnotations(migrated.payload);
  assert.equal(wireObj.schemaVersion, 2);
  assert.deepEqual(wireObj.futureLayerIndex, { version: 9, pinned: true });
  assert.deepEqual(wireObj.futureTags, ['exam', 'pyq']);

  const cloned = clonePageAnnotationsPayload(migrated.payload);
  assert.equal(cloned.textMarkups?.length, 1);
  assert.equal(cloned.canvasObjects?.length, 1);
  assert.deepEqual(cloned.unknownExtensions, migrated.payload.unknownExtensions);
  assert.equal(mapPenFamilyToInkPenFamily('FOUNTAIN'), 'FOUNTAIN');
  assert.equal(mapPenFamilyToInkPenFamily('HIGHLIGHTER_ROUND'), 'ROUND_MARKER');
});

test('Chunk 4E IDB store, JSON Vault, and Android ZIP Vault upgrade legacy annotations losslessly to v2', async () => {
  await StudyDocsIdbStore.clearHeadlessStateForTests();

  const doc: StudyDocumentRecord = {
    id: 'doc_v1',
    title: 'Polity Notes',
    mimeType: 'application/pdf',
    sha256Hash: 'abc123',
    byteSize: 1024,
    pageCount: 2,
    storageRef: 'doc_v1.pdf',
    linkedSubject: 'Polity',
    lastOpenedPage: 0,
    bookmarks: [],
    readingScrollOffset: 0,
    viewerPrefs: createDefaultDocumentViewerPrefs(),
    createdAt: 100,
    updatedAt: 200,
  };

  // Seed legacy unversioned annotation record into IDB store
  await StudyDocsIdbStore.upsertPageAnnotation({
    id: 'doc_v1:0',
    documentId: 'doc_v1',
    pageNumber: 0,
    annotations: {
      highlights: [],
      inkStrokes: [
        {
          id: 'ink_legacy',
          colorHex: '#1E293B',
          strokeWidthNorm: 0.004,
          points: [{ x: 0.25, y: 0.25 }],
          createdAt: 1234,
        },
      ],
      textNotes: [],
      shapes: [],
    },
    masks: [],
    updatedAt: 500,
  });

  const loaded = await StudyDocsIdbStore.getAnnotationsForDocument('doc_v1');
  assert.equal(loaded.length, 1);
  assert.equal(loaded[0].annotations.schemaVersion, 2);
  assert.equal(loaded[0].annotations.inkStrokes[0].penFamily, 'BALLPOINT');

  const emptyState: WorkspaceBackupState = {
    papers: [],
    folders: [{ id: 'default', name: 'All Question Sets', color: '#0284C7', parentId: null, createdAt: 0 }],
    attempts: [],
    countdowns: [],
    studyNotes: [],
    vocabDecks: [],
    vocabSrs: {},
    englishVariant: 'UK',
    headwordInbox: [],
    dismissedHeadwords: [],
    wotdStates: {},
    promptPresets: [],
    dictationConfig: DEFAULT_DICTATION_CONFIG,
    studyTodos: [],
    pomodoroConfig: DEFAULT_POMODORO_CONFIG,
    dailyAnalytics: {},
    brainLabStats: EMPTY_BRAIN_LAB_STATS,
    brainLabSettings: DEFAULT_BRAIN_LAB_SETTINGS,
    dismissedTips: [],
    themeMode: 'LIGHT',
    colorPreset: 'MINIMAL',
    fontScaleMode: 'STANDARD_FIXED',
    studyDocuments: [doc],
    studyDocAnnotations: [
      {
        id: 'doc_v1:0',
        documentId: 'doc_v1',
        pageNumber: 0,
        annotations: {
          ...createEmptyPageAnnotations(),
          textMarkups: [
            {
              id: 'tm_vault',
              kind: 'UNDERLINE',
              colorHex: '#2563EB',
              opacity: 0.9,
              quads: [],
              rect: { x: 0.1, y: 0.2, width: 0.3, height: 0.02 },
              strokeWidthNorm: 0.004,
              createdAt: 99,
            },
          ],
          unknownExtensions: { crossPlatformExt: { flag: true } },
        },
        masks: [],
        updatedAt: 888,
      },
    ],
    studyDocBlobsByRef: { 'doc_v1.pdf': new Uint8Array([0x25, 0x50, 0x44, 0x46, 0x2d]) },
  };

  // JSON Vault round-trip preserves unknownExtensions and v2 textMarkups
  const { rawJson } = buildVaultArchive(emptyState, 'Test Device', 1000);
  const previewJson = inspectVaultArchiveText(rawJson, 'test.examset.json');
  assert.equal(previewJson.checksumVerified, true);
  const restoredJson = applyVaultRestoreToState(
    emptyState,
    previewJson,
    'FULL_REPLACE',
    emptyState.folders[0]
  );
  assert.equal(restoredJson.studyDocAnnotations?.[0].annotations.schemaVersion, 2);
  assert.equal(restoredJson.studyDocAnnotations?.[0].annotations.textMarkups?.length, 1);
  assert.deepEqual(restoredJson.studyDocAnnotations?.[0].annotations.unknownExtensions, {
    crossPlatformExt: { flag: true },
  });

  // Android ZIP Vault round-trip preserves v2 textMarkups and unknownExtensions
  const { bytes: zipBytes } = await buildAndroidZipVaultArchive(emptyState, 'Test Device', 1000);
  const zipPreview = await inspectAndroidZipBytes(zipBytes, 'test.examset.zip');
  assert.equal(zipPreview.checksumVerified, true);
  const restoredZip = applyVaultRestoreToState(
    emptyState,
    zipPreview,
    'FULL_REPLACE',
    emptyState.folders[0]
  );
  assert.equal(restoredZip.studyDocAnnotations?.[0].annotations.textMarkups?.[0].kind, 'UNDERLINE');
  assert.deepEqual(restoredZip.studyDocAnnotations?.[0].annotations.unknownExtensions, {
    crossPlatformExt: { flag: true },
  });
});
