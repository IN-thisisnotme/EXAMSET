import test from 'node:test';
import assert from 'node:assert/strict';

import {
  cyclePdfInteractionMode,
  formatElapsedMmSs,
  normalizeDocumentViewerPrefs,
  resolveWebPdfInteractionBehavior,
  resolveWebPdfWorkspaceMetrics,
  stripDocumentExtension,
} from '../src/types/studyDocs';
import { resolveWebPdfReaderBackAction } from '../src/theme/pdfReaderTheme';
import {
  createDefaultPdfWorkspacePolicyPrefs,
  getPdfWorkspacePolicyPrefs,
  savePdfWorkspacePolicyPrefs,
} from '../src/utils/pdfImportPolicy';

test('Chunk 4B-1b reading interaction modes resolve non-destructively', () => {
  const savedPrefs = normalizeDocumentViewerPrefs({
    showAllAnnotations: true,
    layerVisibility: {
      highlights: true,
      ink: true,
      textNotes: true,
      shapes: true,
      masks: true,
    },
  });

  assert.equal(cyclePdfInteractionMode('READING_ANNOTATION'), 'READING_ONLY_LOCKED');
  assert.equal(cyclePdfInteractionMode('READING_ONLY_LOCKED'), 'READING_HIDE_ANNOTATIONS');
  assert.equal(cyclePdfInteractionMode('READING_HIDE_ANNOTATIONS'), 'READING_ANNOTATION');

  const annotateBehavior = resolveWebPdfInteractionBehavior('READING_ANNOTATION', savedPrefs, 'INK');
  assert.equal(annotateBehavior.renderAnnotations, true);
  assert.equal(annotateBehavior.annotationsEditable, true);
  assert.equal(annotateBehavior.showFloatingAnnotationCapsule, true);
  assert.equal(annotateBehavior.effectiveCanvasTool, 'INK');
  assert.equal(annotateBehavior.effectiveVisibility.highlights, true);

  const lockedBehavior = resolveWebPdfInteractionBehavior('READING_ONLY_LOCKED', savedPrefs, 'INK');
  assert.equal(lockedBehavior.renderAnnotations, true);
  assert.equal(lockedBehavior.annotationsEditable, false);
  assert.equal(lockedBehavior.showFloatingAnnotationCapsule, false);
  assert.equal(lockedBehavior.effectiveCanvasTool, 'PAN_ZOOM');
  assert.equal(lockedBehavior.effectiveVisibility.ink, true);

  const hiddenBehavior = resolveWebPdfInteractionBehavior('READING_HIDE_ANNOTATIONS', savedPrefs, 'HIGHLIGHT');
  assert.equal(hiddenBehavior.renderAnnotations, false);
  assert.equal(hiddenBehavior.annotationsEditable, false);
  assert.equal(hiddenBehavior.showFloatingAnnotationCapsule, false);
  assert.equal(hiddenBehavior.effectiveCanvasTool, 'PAN_ZOOM');
  assert.deepEqual(hiddenBehavior.effectiveVisibility, {
    highlights: false,
    ink: false,
    textNotes: false,
    shapes: false,
    masks: false,
  });

  // Saved document viewerPrefs remain untouched across mode switches
  assert.equal(savedPrefs.showAllAnnotations, true);
  assert.equal(savedPrefs.layerVisibility.highlights, true);
  assert.equal(savedPrefs.layerVisibility.masks, true);
});

test('Chunk 4B-1b stripDocumentExtension and formatElapsedMmSs format cleanly', () => {
  assert.equal(stripDocumentExtension('Indian_Polity_Laxmikanth.pdf'), 'Indian_Polity_Laxmikanth');
  assert.equal(stripDocumentExtension('Diagram.01.png'), 'Diagram.01');
  assert.equal(stripDocumentExtension('Notes.JPEG'), 'Notes');
  assert.equal(stripDocumentExtension('PolityNotes.v2'), 'PolityNotes.v2');
  assert.equal(stripDocumentExtension('  Spectrum.webp  '), 'Spectrum');

  assert.equal(formatElapsedMmSs(0), '00:00');
  assert.equal(formatElapsedMmSs(-10), '00:00');
  assert.equal(formatElapsedMmSs(9), '00:09');
  assert.equal(formatElapsedMmSs(125), '02:05');
  assert.equal(formatElapsedMmSs(3665), '1:01:05');
});

test('Chunk 4B-1b tabBarHidden hides strip without closing tabs and persists workspace policy', () => {
  const expandedWithHiddenBar = resolveWebPdfWorkspaceMetrics({
    logicalWidthPx: 1280,
    logicalHeightPx: 800,
    layoutMode: 'ALWAYS_COMPACT_TABS',
    visibility: 'STANDARD',
    openTabCount: 4,
    quickActionVisible: true,
    tabBarHidden: true,
  });
  assert.equal(expandedWithHiddenBar.showPersistentTabStrip, false);
  assert.equal(expandedWithHiddenBar.showCompactActiveTabChip, false);
  assert.equal(expandedWithHiddenBar.reserveBottomBarSpace, true);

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
    assert.equal(base.tabBarHidden, false);
    assert.equal(base.interactionMode, 'READING_ANNOTATION');

    savePdfWorkspacePolicyPrefs({
      ...base,
      tabBarHidden: true,
      interactionMode: 'READING_HIDE_ANNOTATIONS',
    });
    const reloaded = getPdfWorkspacePolicyPrefs();
    assert.equal(reloaded.tabBarHidden, true);
    assert.equal(reloaded.interactionMode, 'READING_HIDE_ANNOTATIONS');
  } finally {
    (globalThis as Record<string, unknown>).window = origWindow;
  }
});

test('Chunk 4B-1b back priority handles audio sheet, tab switcher, and collapsed chrome deterministically', () => {
  const baseState = {
    isPresentationMode: false,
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
    showNavDrawer: false,
    showFloatingPageHud: false,
    showSearchPanel: false,
    showViewPanel: false,
    showLayerPanel: false,
    showCoverPanel: false,
    isChromeCollapsed: false,
    workspaceVisibility: 'STANDARD' as const,
  };

  assert.equal(
    resolveWebPdfReaderBackAction({
      ...baseState,
      showAudioSheet: true,
      showTabSwitcher: true,
      isChromeCollapsed: true,
    }),
    'CLOSE_AUDIO_SHEET'
  );

  assert.equal(
    resolveWebPdfReaderBackAction({
      ...baseState,
      showTabSwitcher: true,
      isChromeCollapsed: true,
    }),
    'CLOSE_TAB_SWITCHER'
  );

  assert.equal(
    resolveWebPdfReaderBackAction({
      ...baseState,
      isChromeCollapsed: true,
      workspaceVisibility: 'IMMERSIVE',
    }),
    'EXPAND_COLLAPSED_CHROME'
  );
});
