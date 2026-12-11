import test from 'node:test';
import assert from 'node:assert/strict';

import {
  DEFAULT_QUICK_ACTIONS,
  LEGACY_FIVE_DEFAULT_QUICK_ACTIONS,
  migrateLegacyQuickActions,
  nextReaderModeCycleStep,
  normalizeDocumentViewerPrefs,
  resolveReaderModeCycleStage,
  toggleHideDrawnAnnotations,
  type QuickActionId,
} from '../src/types/studyDocs';
import {
  createDefaultPdfWorkspacePolicyPrefs,
  getPdfWorkspacePolicyPrefs,
  savePdfWorkspacePolicyPrefs,
} from '../src/utils/pdfImportPolicy';
import { resolveTabDisplayTitle } from '../src/utils/pdfWorkspaceSessions';
import { resolveWebPdfReaderBackAction } from '../src/theme/pdfReaderTheme';

test('Chunk 4B-2b slim 4+4 defaults and legacy 5-item auto-migration preserve custom configs', () => {
  assert.deepEqual(DEFAULT_QUICK_ACTIONS, [
    'PAGE_NAV',
    'NOTES_INSPECTOR',
    'EXPORT_PRINT',
    'MORE',
  ]);

  assert.deepEqual(migrateLegacyQuickActions(LEGACY_FIVE_DEFAULT_QUICK_ACTIONS), DEFAULT_QUICK_ACTIONS);

  const custom: QuickActionId[] = ['SEARCH', 'SPLIT_SCREEN', 'TAB_MANAGER'];
  assert.deepEqual(migrateLegacyQuickActions(custom), custom);
  assert.deepEqual(migrateLegacyQuickActions([]), DEFAULT_QUICK_ACTIONS);

  const memoryStorage = new Map<string, string>();
  const origWindow = (globalThis as Record<string, unknown>).window;
  (globalThis as Record<string, unknown>).window = {
    localStorage: {
      getItem: (k: string) => memoryStorage.get(k) ?? null,
      setItem: (k: string, v: string) => {
        memoryStorage.set(k, v);
      },
    },
  };
  try {
    const base = createDefaultPdfWorkspacePolicyPrefs();
    savePdfWorkspacePolicyPrefs({
      ...base,
      quickActionConfig: {
        ...base.quickActionConfig,
        actions: [...LEGACY_FIVE_DEFAULT_QUICK_ACTIONS],
      },
    });
    const migratedPrefs = getPdfWorkspacePolicyPrefs();
    assert.deepEqual(migratedPrefs.quickActionConfig.actions, DEFAULT_QUICK_ACTIONS);
  } finally {
    (globalThis as Record<string, unknown>).window = origWindow;
  }
});

test('Chunk 4B-2b reading mode 3-step cycle loops Standard -> Full-Screen -> Clean View -> Standard', () => {
  assert.equal(resolveReaderModeCycleStage(false, 'READING_ANNOTATION'), 'STANDARD');

  const step2 = nextReaderModeCycleStep(false, 'READING_ANNOTATION');
  assert.equal(step2.stage, 'FULL_SCREEN');
  assert.equal(step2.tabBarHidden, true);
  assert.equal(step2.interactionMode, 'READING_ANNOTATION');

  const step3 = nextReaderModeCycleStep(step2.tabBarHidden, step2.interactionMode);
  assert.equal(step3.stage, 'CLEAN_VIEW');
  assert.equal(step3.tabBarHidden, true);
  assert.equal(step3.interactionMode, 'READING_ONLY_LOCKED');

  const backToStart = nextReaderModeCycleStep(step3.tabBarHidden, step3.interactionMode);
  assert.equal(backToStart.stage, 'STANDARD');
  assert.equal(backToStart.tabBarHidden, false);
  assert.equal(backToStart.interactionMode, 'READING_ANNOTATION');
});

test('Chunk 4B-2b hide drawn notes toggles non-destructively and restores previous mode', () => {
  const hidden = toggleHideDrawnAnnotations('READING_ONLY_LOCKED', 'READING_ANNOTATION');
  assert.equal(hidden, 'READING_HIDE_ANNOTATIONS');

  const restoredLocked = toggleHideDrawnAnnotations('READING_HIDE_ANNOTATIONS', 'READING_ONLY_LOCKED');
  assert.equal(restoredLocked, 'READING_ONLY_LOCKED');

  const restoredFallback = toggleHideDrawnAnnotations('READING_HIDE_ANNOTATIONS', 'READING_HIDE_ANNOTATIONS');
  assert.equal(restoredFallback, 'READING_ANNOTATION');
});

test('Chunk 4B-2b extensionless tab display title and More Drawer back priority work cleanly', () => {
  assert.equal(
    resolveTabDisplayTitle(
      {
        sessionId: 's1',
        documentId: 'd1',
        tabOrder: 0,
        tabLabel: '',
        colorTagHex: '',
        isPinned: false,
        isLocked: false,
        groupId: null,
        currentPage: 0,
        scrollOffset: 0,
        zoomMode: 'FIT_WIDTH',
        zoomScale: 1,
        readingMode: 'CONTINUOUS',
        readingAppearance: 'LIGHT',
        brightness: 1,
        contrast: 1,
        viewRotationByPage: {},
        sidebarOpen: false,
        searchQuery: '',
        hasPendingEdits: false,
        lastActiveAt: 1,
        isClosed: false,
      },
      {
        id: 'd1',
        title: 'Laxmikanth_Polity.pdf',
        mimeType: 'application/pdf',
        sha256Hash: 'h',
        byteSize: 1,
        pageCount: 10,
        storageRef: 'r',
        importedAt: 1,
        createdAt: 1,
        updatedAt: 1,
        lastOpenedPage: 0,
        readingScrollOffset: 0,
        bookmarks: [],
        viewerPrefs: normalizeDocumentViewerPrefs({}),
      }
    ),
    'Laxmikanth_Polity'
  );

  assert.equal(
    resolveWebPdfReaderBackAction({
      isPresentationMode: false,
      showMoreDrawer: true,
      showAudioSheet: false,
      showTabSwitcher: false,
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
      showNavDrawer: true,
      showFloatingPageHud: true,
      showSearchPanel: true,
      showViewPanel: false,
      showLayerPanel: false,
      showCoverPanel: false,
      isChromeCollapsed: true,
      workspaceVisibility: 'STANDARD',
    }),
    'CLOSE_MORE_DRAWER'
  );
});
