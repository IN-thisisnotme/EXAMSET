import test from 'node:test';
import assert from 'node:assert/strict';

import {
  DEFAULT_QUICK_ACTIONS,
  createDefaultBottomQuickActionConfig,
  parseDirectPageInput,
  resolveActiveOutlineChapterTitle,
  type DocumentOutlineNode,
} from '../src/types/studyDocs';
import {
  getPdfWorkspacePolicyPrefs,
  savePdfWorkspacePolicyPrefs,
} from '../src/utils/pdfImportPolicy';
import { resolveWebPdfReaderBackAction } from '../src/theme/pdfReaderTheme';

test('Chunk 4B default quick actions expose 5 Flexcil tools including EXPORT_PRINT and survive policy persistence', () => {
  assert.deepEqual(DEFAULT_QUICK_ACTIONS, [
    'PAGE_NAV',
    'NOTES_INSPECTOR',
    'EXPORT_PRINT',
    'BOOKMARKS_OUTLINE',
    'RECALL_COVER',
  ]);
  const config = createDefaultBottomQuickActionConfig();
  assert.deepEqual(config.actions, DEFAULT_QUICK_ACTIONS);

  savePdfWorkspacePolicyPrefs({
    tabLayoutMode: 'ADAPTIVE',
    visibility: 'STANDARD',
    restorePreviousWorkspace: true,
    quickActionConfig: config,
    activeSessionId: 's1',
    secondarySplitSessionId: null,
    splitDirection: 'NONE',
    splitRatio: 0.5,
  });

  const reloaded = getPdfWorkspacePolicyPrefs();
  assert.deepEqual(reloaded.quickActionConfig.actions, DEFAULT_QUICK_ACTIONS);
});

test('Chunk 4B resolveActiveOutlineChapterTitle resolves deepest matching chapter before or on pageIndex', () => {
  const embedded: DocumentOutlineNode[] = [
    {
      id: 'p1',
      title: 'Part I: Constitutional Framework',
      pageNumber: 0,
      level: 0,
      isCustom: false,
      children: [
        {
          id: 'c3',
          title: 'Chapter 3: Salient Features',
          pageNumber: 9,
          level: 1,
          isCustom: false,
          children: [],
        },
        {
          id: 'c7',
          title: 'Chapter 7: Fundamental Rights',
          pageNumber: 20,
          level: 1,
          isCustom: false,
          children: [],
        },
      ],
    },
  ];
  const custom: DocumentOutlineNode[] = [
    {
      id: 'cust1',
      title: 'Revision Anchor: Article 21',
      pageNumber: 24,
      level: 2,
      isCustom: true,
      children: [],
    },
  ];

  assert.equal(resolveActiveOutlineChapterTitle([], [], 5), null);
  assert.equal(
    resolveActiveOutlineChapterTitle(embedded, [], 13),
    'Chapter 3: Salient Features'
  );
  assert.equal(
    resolveActiveOutlineChapterTitle(embedded, custom, 24),
    'Revision Anchor: Article 21'
  );
  assert.equal(
    resolveActiveOutlineChapterTitle(embedded, custom, 21),
    'Chapter 7: Fundamental Rights'
  );
});

test('Chunk 4B FloatingPageHud direct input parser and back priority handle CLOSE_PAGE_HUD cleanly', () => {
  const valid = parseDirectPageInput('14', 128);
  assert.equal(valid.valid, true);
  if (valid.valid) {
    assert.equal(valid.pageIndex, 13);
  }

  const invalid = parseDirectPageInput('999', 128);
  assert.equal(invalid.valid, false);

  assert.equal(
    resolveWebPdfReaderBackAction({
      isPresentationMode: false,
      showJumpModal: false,
      showSettingsModal: false,
      showTabManagerModal: false,
      showPresetsModal: false,
      showHierarchicalBookmarkEditor: false,
      showBookmarkImportModal: false,
      hasOcrBridge: false,
      hasPendingExternalUri: false,
      hasTabMetadataModal: false,
      hasPendingNarrowSplitWarning: false,
      hasMissingPresetRecovery: false,
      showNavDrawer: false,
      showFloatingPageHud: true,
      showSearchPanel: true,
      showViewPanel: false,
      showLayerPanel: false,
      showCoverPanel: false,
      workspaceVisibility: 'STANDARD',
    }),
    'CLOSE_PAGE_HUD'
  );
});
