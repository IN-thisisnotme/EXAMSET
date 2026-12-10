import test from 'node:test';
import assert from 'node:assert/strict';

import {
  MEANINGFUL_SCROLL_DELTA_PX,
  applyPresetResolution,
  clampSessionForContinuity,
  isMeaningfulScrollDelta,
  openOrActivateTabTransition,
  resolveDominantVisiblePage,
} from '../src/utils/pdfWorkspaceSessions';
import { resolveWebPdfReaderBackAction } from '../src/theme/pdfReaderTheme';
import type { DocumentSession, StudyDocumentRecord, WorkspacePreset } from '../src/types/studyDocs';
import { normalizeDocumentViewerPrefs } from '../src/types/studyDocs';

function makeDoc(id: string, pageCount: number, lastOpenedPage = 0, readingScrollOffset = 0): StudyDocumentRecord {
  return {
    id,
    title: `${id}.pdf`,
    mimeType: 'application/pdf',
    sha256Hash: `sha_${id}`,
    byteSize: 2048,
    pageCount,
    storageRef: `${id}.pdf`,
    linkedSubject: 'GS-II',
    linkedTopic: 'Polity',
    linkedPaperId: null,
    lastOpenedPage,
    readingScrollOffset,
    bookmarks: [],
    viewerPrefs: normalizeDocumentViewerPrefs(),
    createdAt: 1000,
    updatedAt: 1000,
  };
}

function makeSession(overrides: Partial<DocumentSession>): DocumentSession {
  return {
    sessionId: 'sess_1',
    documentId: 'doc_1',
    tabOrder: 0,
    tabLabel: '',
    colorTagHex: '',
    isPinned: false,
    isLocked: false,
    groupId: null,
    currentPage: 0,
    scrollOffset: 0,
    zoomMode: 'FIT_WIDTH',
    zoomScale: 1.0,
    readingMode: 'CONTINUOUS',
    readingAppearance: 'LIGHT',
    brightness: 1.0,
    contrast: 1.0,
    viewRotationByPage: {},
    sidebarOpen: false,
    searchQuery: '',
    hasPendingEdits: false,
    lastActiveAt: 1000,
    isClosed: false,
    ...overrides,
  };
}

test('Chunk 4B-1a clampSessionForContinuity clamps page/offset and suppresses sidebarOpen', () => {
  const clampedHigh = clampSessionForContinuity(
    makeSession({ currentPage: 250, scrollOffset: -45, sidebarOpen: true }),
    40
  );
  assert.equal(clampedHigh.currentPage, 39);
  assert.equal(clampedHigh.scrollOffset, 0);
  assert.equal(clampedHigh.sidebarOpen, false);

  const clampedLow = clampSessionForContinuity(
    makeSession({ currentPage: -3, scrollOffset: Number.NaN, sidebarOpen: true }),
    10
  );
  assert.equal(clampedLow.currentPage, 0);
  assert.equal(clampedLow.scrollOffset, 0);
  assert.equal(clampedLow.sidebarOpen, false);
});

test('Chunk 4B-1a openOrActivateTabTransition and applyPresetResolution never auto-open sidebar and preserve clamped progress', () => {
  const doc = makeDoc('doc_polity', 50, 12, 620);
  const existing = makeSession({
    sessionId: 's_polity',
    documentId: 'doc_polity',
    currentPage: 88,
    scrollOffset: 940,
    sidebarOpen: true,
  });

  const reactivated = openOrActivateTabTransition({
    openSessions: [existing],
    doc,
    now: 2000,
  });
  assert.equal(reactivated.activatedSession.currentPage, 49);
  assert.equal(reactivated.activatedSession.scrollOffset, 940);
  assert.equal(reactivated.activatedSession.sidebarOpen, false);

  const jumped = openOrActivateTabTransition({
    openSessions: [existing],
    doc,
    startPageOverride: 15,
    now: 3000,
  });
  assert.equal(jumped.activatedSession.currentPage, 15);
  assert.equal(jumped.activatedSession.scrollOffset, 0);
  assert.equal(jumped.activatedSession.sidebarOpen, false);

  const preset: WorkspacePreset = {
    id: 'p1',
    name: 'GS Prep',
    description: '',
    tabs: [existing],
    activeSessionId: 's_polity',
    splitDirection: 'NONE',
    splitRatio: 0.5,
    createdAt: 1000,
    updatedAt: 1000,
  };
  const resolved = applyPresetResolution({ preset, documents: [doc], now: 4000 });
  assert.equal(resolved.restoredSessions.length, 1);
  assert.equal(resolved.restoredSessions[0].currentPage, 49);
  assert.equal(resolved.restoredSessions[0].sidebarOpen, false);
});

test('Chunk 4B-1a resolveDominantVisiblePage enforces hysteresis and center-distance tie-break', () => {
  // Within 0.08 hysteresis while current ratio >= 0.25 -> keeps page 3
  assert.equal(
    resolveDominantVisiblePage(
      [
        { pageIndex: 3, intersectionRatio: 0.48, centerDistancePx: 40 },
        { pageIndex: 4, intersectionRatio: 0.53, centerDistancePx: 25 },
      ],
      3
    ),
    3
  );

  // Exceeds 0.08 hysteresis -> transitions to page 4
  assert.equal(
    resolveDominantVisiblePage(
      [
        { pageIndex: 3, intersectionRatio: 0.41, centerDistancePx: 90 },
        { pageIndex: 4, intersectionRatio: 0.59, centerDistancePx: 15 },
      ],
      3
    ),
    4
  );

  // Near-equal ratio when current page is absent -> picks closest to viewport center
  assert.equal(
    resolveDominantVisiblePage(
      [
        { pageIndex: 6, intersectionRatio: 0.45, centerDistancePx: 95 },
        { pageIndex: 7, intersectionRatio: 0.452, centerDistancePx: 18 },
      ],
      2
    ),
    7
  );
});

test('Chunk 4B-1a meaningful scroll threshold and back priority work deterministically', () => {
  assert.equal(MEANINGFUL_SCROLL_DELTA_PX, 12);
  assert.equal(isMeaningfulScrollDelta(100, 111), false);
  assert.equal(isMeaningfulScrollDelta(100, 112), true);
  assert.equal(isMeaningfulScrollDelta(100, 85), true);
  assert.equal(isMeaningfulScrollDelta(Number.NaN, 120), false);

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
      showNavDrawer: true,
      showFloatingPageHud: true,
      showSearchPanel: true,
      showViewPanel: false,
      showLayerPanel: false,
      showCoverPanel: false,
      workspaceVisibility: 'STANDARD',
    }),
    'CLOSE_DRAWER'
  );
});
