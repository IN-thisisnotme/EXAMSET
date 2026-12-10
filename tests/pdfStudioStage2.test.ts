import test from 'node:test';
import assert from 'node:assert/strict';

import {
  resolveWebPdfWorkspaceMetrics,
  createDefaultBottomQuickActionConfig,
  type DocumentSession,
  type TabGroup,
  type WorkspacePreset,
} from '../src/types/studyDocs';
import {
  createDefaultPdfWorkspacePolicyPrefs,
  getPdfWorkspacePolicyPrefs,
  savePdfWorkspacePolicyPrefs,
} from '../src/utils/pdfImportPolicy';
import { StudyDocsIdbStore } from '../src/data/studyDocsIdbStore';
import { PageRenderLruCache } from '../src/utils/pageRenderCache';
import {
  applyPresetResolution,
  closeSessionsTransition,
  duplicateTabSessionTransition,
  filterWorkspaceTabs,
  openOrActivateTabTransition,
  resolveActiveWorkspaceDocIds,
  resolveTabDisplayTitle,
  serializeWorkspacePolicyWithDefaults,
} from '../src/utils/pdfWorkspaceSessions';

test('Web PDF workspace metrics resolve compact phone portrait, landscape, expanded desktop, and font-scale reflow cleanly', () => {
  const portrait = resolveWebPdfWorkspaceMetrics({
    logicalWidthPx: 390,
    logicalHeightPx: 844,
    rootFontScale: 1.0,
    layoutMode: 'ADAPTIVE',
    visibility: 'STANDARD',
    openTabCount: 4,
    quickActionVisible: true,
  });
  assert.equal(portrait.isLandscape, false);
  assert.equal(portrait.isCompactPhonePortrait, true);
  assert.equal(portrait.isExpandedDesktop, false);
  assert.equal(portrait.showPersistentTabStrip, false);
  assert.equal(portrait.showCompactActiveTabChip, true);
  assert.equal(portrait.canSplitSideBySide, false);
  assert.equal(portrait.canSplitTopBottom, true);
  assert.equal(portrait.reserveBottomBarSpace, true);

  const landscape = resolveWebPdfWorkspaceMetrics({
    logicalWidthPx: 844,
    logicalHeightPx: 390,
    rootFontScale: 1.0,
    layoutMode: 'ADAPTIVE',
    visibility: 'STANDARD',
    openTabCount: 4,
    quickActionVisible: true,
  });
  assert.equal(landscape.isLandscape, true);
  assert.equal(landscape.showPersistentTabStrip, true);
  assert.equal(landscape.canSplitSideBySide, true);
  assert.equal(landscape.canSplitTopBottom, false);

  const scaled = resolveWebPdfWorkspaceMetrics({
    logicalWidthPx: 700,
    logicalHeightPx: 420,
    rootFontScale: 1.4,
    layoutMode: 'ADAPTIVE',
    visibility: 'STANDARD',
    openTabCount: 5,
    quickActionVisible: false,
  });
  assert.ok(scaled.effectiveMinReadableTabWidthPx >= 150);
  assert.equal(scaled.reserveBottomBarSpace, false);

  const forcedStrip = resolveWebPdfWorkspaceMetrics({
    logicalWidthPx: 390,
    logicalHeightPx: 844,
    rootFontScale: 1.0,
    layoutMode: 'ALWAYS_COMPACT_TABS',
    visibility: 'STANDARD',
    openTabCount: 8,
    quickActionVisible: true,
  });
  assert.equal(forcedStrip.showPersistentTabStrip, true);

  const distractionFree = resolveWebPdfWorkspaceMetrics({
    logicalWidthPx: 1200,
    logicalHeightPx: 800,
    rootFontScale: 1.0,
    layoutMode: 'ALWAYS_COMPACT_TABS',
    visibility: 'DISTRACTION_FREE',
    openTabCount: 3,
    quickActionVisible: true,
  });
  assert.equal(distractionFree.showPersistentTabStrip, false);
  assert.equal(distractionFree.showCompactActiveTabChip, false);
  assert.equal(distractionFree.reserveBottomBarSpace, false);
});

test('Web PDF workspace policy preferences sanitize and persist safely', () => {
  const defaults = createDefaultPdfWorkspacePolicyPrefs();
  assert.equal(defaults.tabLayoutMode, 'ADAPTIVE');
  assert.equal(defaults.visibility, 'STANDARD');
  assert.equal(defaults.restorePreviousWorkspace, true);

  const customQuick = {
    ...createDefaultBottomQuickActionConfig(),
    visible: false,
    floatingToolbarLeft: true,
    autoHideImmersiveMs: 4800,
  };
  savePdfWorkspacePolicyPrefs({
    tabLayoutMode: 'USE_TAB_MANAGER',
    visibility: 'IMMERSIVE',
    restorePreviousWorkspace: false,
    quickActionConfig: customQuick,
    activeSessionId: 'tab-a',
    secondarySplitSessionId: 'tab-b',
    splitDirection: 'VERTICAL',
    splitRatio: 0.99, // clamped to 0.78
  });

  const loaded = getPdfWorkspacePolicyPrefs();
  assert.equal(loaded.tabLayoutMode, 'USE_TAB_MANAGER');
  assert.equal(loaded.visibility, 'IMMERSIVE');
  assert.equal(loaded.restorePreviousWorkspace, false);
  assert.equal(loaded.quickActionConfig.visible, false);
  assert.equal(loaded.quickActionConfig.floatingToolbarLeft, true);
  assert.equal(loaded.activeSessionId, 'tab-a');
  assert.equal(loaded.secondarySplitSessionId, 'tab-b');
  assert.equal(loaded.splitDirection, 'VERTICAL');
  assert.equal(loaded.splitRatio, 0.75);
});

test('StudyDocsIdbStore v3 manages open/closed sessions, detaches tab groups safely, and cascades document deletion', async () => {
  StudyDocsIdbStore.clearHeadlessStateForTests();

  const importRes = await StudyDocsIdbStore.importDocumentBytes({
    bytes: new Uint8Array([0x25, 0x50, 0x44, 0x46, 0x2d, 0x31, 0x2e, 0x35]),
    fileName: 'Laxmikanth.pdf',
    declaredMimeType: 'application/pdf',
    pageCount: 120,
  });
  assert.equal(importRes.status, 'IMPORTED');
  const doc = importRes.record;

  const group: TabGroup = {
    id: 'grp-gs2',
    name: 'GS Paper 2',
    colorHex: '#0F766E',
    sortOrder: 0,
    isCollapsed: false,
    createdAt: 1000,
    updatedAt: 1000,
  };
  await StudyDocsIdbStore.upsertTabGroup(group);

  const s1: DocumentSession = {
    sessionId: 'sess-web-1',
    documentId: doc.id,
    tabOrder: 0,
    tabLabel: 'Polity Ch 1',
    colorTagHex: '#0F766E',
    isPinned: true,
    isLocked: false,
    groupId: group.id,
    currentPage: 10,
    scrollOffset: 150,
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
    lastActiveAt: 2000,
    isClosed: false,
  };
  const s2: DocumentSession = {
    ...s1,
    sessionId: 'sess-web-2',
    tabOrder: 1,
    tabLabel: 'Polity Appendix',
    isPinned: false,
    isClosed: true,
    lastActiveAt: 1900,
  };
  await StudyDocsIdbStore.upsertSessions([s1, s2]);

  const preset: WorkspacePreset = {
    id: 'preset-web-1',
    name: 'Polity Morning',
    description: 'Core Polity tabs',
    tabs: [s1],
    activeSessionId: s1.sessionId,
    splitDirection: 'NONE',
    splitRatio: 0.5,
    createdAt: 1000,
    updatedAt: 2000,
  };
  await StudyDocsIdbStore.upsertWorkspacePreset(preset);

  const openList = await StudyDocsIdbStore.listOpenSessions();
  const closedList = await StudyDocsIdbStore.listClosedSessions();
  assert.equal(openList.length, 1);
  assert.equal(openList[0].sessionId, 'sess-web-1');
  assert.equal(closedList.length, 1);
  assert.equal(closedList[0].sessionId, 'sess-web-2');

  // Deleting group detaches sessions without deleting sessions or source PDF
  await StudyDocsIdbStore.deleteTabGroupAndDetachSessions(group.id);
  const groupsAfter = await StudyDocsIdbStore.listTabGroups();
  assert.equal(groupsAfter.length, 0);
  const openAfterDetach = await StudyDocsIdbStore.listOpenSessions();
  assert.equal(openAfterDetach[0].groupId, null);
  assert.ok(await StudyDocsIdbStore.getDocumentById(doc.id));

  // Deleting source PDF cascades to its sessions
  await StudyDocsIdbStore.deleteDocumentCascade(doc.id);
  assert.equal((await StudyDocsIdbStore.listOpenSessions()).length, 0);
  assert.equal((await StudyDocsIdbStore.listClosedSessions()).length, 0);
  assert.equal((await StudyDocsIdbStore.listWorkspacePresets()).length, 1);
});

test('Chunk 2B session transitions handle 15 tabs, duplicate view isolation, protected closes, and active split doc resolution', () => {
  const makeDoc = (i: number) => ({
    id: `web_doc_${i}`,
    title: `Subject_${i}.pdf`,
    mimeType: 'application/pdf' as const,
    sha256Hash: `sha_${i}`,
    byteSize: 2048,
    pageCount: 50,
    storageRef: `ref_${i}`,
    importedAt: 1000 + i,
    updatedAt: 1000 + i,
    lastOpenedPage: i,
    readingScrollOffset: 0,
    linkedSubject: 'GS',
    bookmarks: [],
    viewerPrefs: {
      readingMode: 'CONTINUOUS' as const,
      zoomMode: 'FIT_WIDTH' as const,
      zoomScale: 1.0,
      readingAppearance: 'LIGHT' as const,
      brightness: 1.0,
      contrast: 1.0,
      showAllAnnotations: true,
      highestPageReached: i,
      pageRotations: {},
      customOutline: [],
      readingRuler: { enabled: false, yNorm: 0.42, heightNorm: 0.08, opacity: 0.24 },
      layerVisibility: { highlights: true, ink: true, textNotes: true, shapes: true, masks: true },
      coverSheet: { enabled: false, yNorm: 0.55, heightNorm: 0.22, opacity: 0.9 },
    },
  });

  const docs = Array.from({ length: 15 }, (_, i) => makeDoc(i));
  let open: DocumentSession[] = [];
  let activeId: string | null = null;

  for (const d of docs) {
    const res = openOrActivateTabTransition({ openSessions: open, doc: d });
    open = res.openSessions;
    activeId = res.activatedSession.sessionId;
  }
  assert.equal(open.length, 15);

  // Re-opening existing doc activates without duplication
  const existingRes = openOrActivateTabTransition({ openSessions: open, doc: docs[3] });
  assert.equal(existingRes.createdNew, false);
  assert.equal(existingRes.openSessions.length, 15);

  // Duplicate view isolates state for same PDF
  const srcId = existingRes.activatedSession.sessionId;
  const dupRes = duplicateTabSessionTransition({
    openSessions: existingRes.openSessions,
    sourceSessionId: srcId,
    docTitle: docs[3].title,
  });
  assert.ok(dupRes.duplicated);
  assert.equal(dupRes.openSessions.length, 16);
  const isolated = dupRes.openSessions.map((s) =>
    s.sessionId === dupRes.duplicated!.sessionId
      ? { ...s, currentPage: 33, zoomScale: 1.8, readingMode: 'TWO_PAGE' as const, isLocked: true }
      : s
  );
  const origTab = isolated.find((s) => s.sessionId === srcId)!;
  const dupTab = isolated.find((s) => s.sessionId === dupRes.duplicated!.sessionId)!;
  assert.equal(origTab.currentPage, 3);
  assert.equal(dupTab.currentPage, 33);
  assert.equal(dupTab.readingMode, 'TWO_PAGE');

  // Protected close triggers pending prompt unless forced
  const closeBlocked = closeSessionsTransition({
    openSessions: isolated,
    closedSessions: [],
    activeSessionId: dupTab.sessionId,
    secondarySplitSessionId: origTab.sessionId,
    splitDirection: 'VERTICAL',
    targetIds: new Set([dupTab.sessionId]),
    force: false,
  });
  assert.deepEqual(closeBlocked.protectedPendingIds, [dupTab.sessionId]);
  assert.equal(closeBlocked.openSessions.length, 16);

  // Active workspace doc IDs include both active primary & secondary split pane
  const splitTarget = isolated.find((s) => s.documentId === 'web_doc_5')!;
  const docIds = resolveActiveWorkspaceDocIds({
    openSessions: isolated,
    activeSessionId: isolated[0].sessionId,
    secondarySplitSessionId: splitTarget.sessionId,
    splitDirection: 'HORIZONTAL',
  });
  assert.deepEqual([...docIds].sort(), ['web_doc_0', 'web_doc_5']);

  void activeId;
});

test('Chunk 2B Web PageRenderLruCache evicts inactive background documents while preserving active & split docs', () => {
  const cache = new PageRenderLruCache(1024 * 1024);
  for (let i = 0; i < 6; i++) {
    cache.set(`doc_${i}:0:480`, {
      canvas: { width: 100, height: 100 } as unknown as HTMLCanvasElement,
      width: 100,
      height: 100,
      approxBytes: 100 * 100 * 4,
    });
  }
  cache.evictInactiveDocuments(new Set(['doc_1', 'doc_4']), 0);
  assert.ok(cache.get('doc_1:0:480'));
  assert.ok(cache.get('doc_4:0:480'));
  assert.equal(cache.get('doc_0:0:480'), undefined);
  assert.equal(cache.get('doc_2:0:480'), undefined);
  assert.equal(cache.get('doc_3:0:480'), undefined);
  assert.equal(cache.get('doc_5:0:480'), undefined);
});

test('Chunk 2C Web tab display title, searchable group filtering, and bulk close protection work across 15+ tabs', () => {
  const makeDoc = (i: number) => ({
    id: `c2_doc_${i}`,
    title: `Book_${i}.pdf`,
    mimeType: 'application/pdf' as const,
    sha256Hash: `sha_${i}`,
    byteSize: 1024,
    pageCount: 20,
    storageRef: `ref_${i}`,
    importedAt: 1000 + i,
    updatedAt: 1000 + i,
    lastOpenedPage: 0,
    readingScrollOffset: 0,
    linkedSubject: i % 2 === 0 ? 'Polity' : 'Economy',
    bookmarks: [],
    viewerPrefs: {
      readingMode: 'CONTINUOUS' as const,
      zoomMode: 'FIT_WIDTH' as const,
      zoomScale: 1.0,
      readingAppearance: 'LIGHT' as const,
      brightness: 1.0,
      contrast: 1.0,
      showAllAnnotations: true,
      highestPageReached: 0,
      pageRotations: {},
      customOutline: [],
      readingRuler: { enabled: false, yNorm: 0.42, heightNorm: 0.08, opacity: 0.24 },
      layerVisibility: { highlights: true, ink: true, textNotes: true, shapes: true, masks: true },
      coverSheet: { enabled: false, yNorm: 0.55, heightNorm: 0.22, opacity: 0.9 },
    },
  });

  const docs = Array.from({ length: 15 }, (_, i) => makeDoc(i));
  const docsById = new Map(docs.map((d) => [d.id, d]));
  const grp: TabGroup = {
    id: 'grp-mains',
    name: 'Mains Prep',
    colorHex: '#0F766E',
    sortOrder: 0,
    isCollapsed: false,
    createdAt: 1000,
    updatedAt: 1000,
  };
  const groupsById = new Map([[grp.id, grp]]);

  let open: DocumentSession[] = [];
  for (const d of docs) {
    open = openOrActivateTabTransition({ openSessions: open, doc: d }).openSessions;
  }
  open = open.map((s, idx) =>
    idx === 2
      ? { ...s, tabLabel: 'Parliament Compare', groupId: grp.id, isLocked: true }
      : idx === 4
      ? { ...s, hasPendingEdits: true, groupId: grp.id }
      : s
  );

  assert.equal(resolveTabDisplayTitle(open[2], docsById.get(open[2].documentId)), 'Parliament Compare');
  assert.equal(resolveTabDisplayTitle(open[0], docsById.get(open[0].documentId)), 'Book_0.pdf');

  const byLabel = filterWorkspaceTabs({
    sessions: open,
    documentsById: docsById,
    groupsById,
    query: 'parliament',
  });
  assert.equal(byLabel.length, 1);
  assert.equal(byLabel[0].sessionId, open[2].sessionId);

  const byGroup = filterWorkspaceTabs({
    sessions: open,
    documentsById: docsById,
    groupsById,
    query: '',
    groupIdFilter: grp.id,
  });
  assert.equal(byGroup.length, 2);

  // Bulk close closes plain tab and prompts once for locked + dirty tabs
  const bulkRes = closeSessionsTransition({
    openSessions: open,
    closedSessions: [],
    activeSessionId: open[0].sessionId,
    secondarySplitSessionId: null,
    splitDirection: 'NONE',
    targetIds: new Set([open[2].sessionId, open[4].sessionId, open[5].sessionId]),
    force: false,
  });
  assert.equal(bulkRes.openSessions.length, 14);
  assert.deepEqual(bulkRes.protectedPendingIds.sort(), [open[2].sessionId, open[4].sessionId].sort());
});

test('Chunk 2D quick-action bar hides cleanly with zero reserved space, labels expand on desktop, and reorder/reset invariants hold', () => {
  const def = createDefaultBottomQuickActionConfig();
  assert.equal(def.visible, true);
  assert.equal(def.compactOnPhone, true);
  assert.equal(def.floatingToolbarLeft, false);
  assert.equal(def.floatingToolbarCollapsed, false);
  assert.equal(def.autoHideImmersiveMs, 3500);
  assert.equal(def.actions.length, 5);

  const phoneMetrics = resolveWebPdfWorkspaceMetrics({
    logicalWidthPx: 390,
    logicalHeightPx: 844,
    layoutMode: 'ADAPTIVE',
    visibility: 'STANDARD',
    openTabCount: 2,
    quickActionVisible: true,
  });
  assert.equal(phoneMetrics.showQuickActionLabels, false);
  assert.equal(phoneMetrics.reserveBottomBarSpace, true);

  const phoneHiddenMetrics = resolveWebPdfWorkspaceMetrics({
    logicalWidthPx: 390,
    logicalHeightPx: 844,
    layoutMode: 'ADAPTIVE',
    visibility: 'STANDARD',
    openTabCount: 2,
    quickActionVisible: false,
  });
  assert.equal(phoneHiddenMetrics.reserveBottomBarSpace, false);

  const immersiveMetrics = resolveWebPdfWorkspaceMetrics({
    logicalWidthPx: 1200,
    logicalHeightPx: 800,
    layoutMode: 'ADAPTIVE',
    visibility: 'IMMERSIVE',
    openTabCount: 2,
    quickActionVisible: true,
  });
  assert.equal(immersiveMetrics.showQuickActionLabels, true);
  assert.equal(immersiveMetrics.reserveBottomBarSpace, false);

  // Reordering and clamping auto-hide ms persists and resets cleanly
  const reordered = {
    ...def,
    actions: ['SPLIT_SCREEN', 'TAB_MANAGER', 'SEARCH'] as typeof def.actions,
    floatingToolbarLeft: true,
    floatingToolbarCollapsed: true,
    autoHideImmersiveMs: 5000,
  };
  savePdfWorkspacePolicyPrefs({
    ...createDefaultPdfWorkspacePolicyPrefs(),
    quickActionConfig: reordered,
  });
  const loaded = getPdfWorkspacePolicyPrefs();
  assert.deepEqual(loaded.quickActionConfig.actions, ['SPLIT_SCREEN', 'TAB_MANAGER', 'SEARCH']);
  assert.equal(loaded.quickActionConfig.floatingToolbarLeft, true);
  assert.equal(loaded.quickActionConfig.floatingToolbarCollapsed, true);
  assert.equal(loaded.quickActionConfig.autoHideImmersiveMs, 5000);

  // Reset restores defaults
  savePdfWorkspacePolicyPrefs({
    ...loaded,
    quickActionConfig: createDefaultBottomQuickActionConfig(),
  });
  const reset = getPdfWorkspacePolicyPrefs();
  assert.deepEqual(reset.quickActionConfig, def);
});

test('Chunk 2E workspace presets resolve partial matches, isolate missing PDFs for relink, preserve source docs on delete, clamp split ratios, and enforce narrow split thresholds', async () => {
  StudyDocsIdbStore.clearHeadlessStateForTests();

  const d1Res = await StudyDocsIdbStore.importDocumentBytes({
    bytes: new Uint8Array([0x25, 0x50, 0x44, 0x46, 0x2d, 0x31, 0x2e, 0x34]),
    fileName: 'GS_Polity.pdf',
    declaredMimeType: 'application/pdf',
    pageCount: 60,
  });
  const d2Res = await StudyDocsIdbStore.importDocumentBytes({
    bytes: new Uint8Array([0x25, 0x50, 0x44, 0x46, 0x2d, 0x31, 0x2e, 0x36]),
    fileName: 'Current_Affairs.pdf',
    declaredMimeType: 'application/pdf',
    pageCount: 40,
  });
  assert.equal(d1Res.status, 'IMPORTED');
  assert.equal(d2Res.status, 'IMPORTED');
  const d1 = d1Res.record;
  const d2 = d2Res.record;

  const baseSess: DocumentSession = {
    sessionId: 'sess-p1',
    documentId: d1.id,
    tabOrder: 0,
    tabLabel: 'Laxmikanth Ch 3',
    colorTagHex: '#0F766E',
    isPinned: true,
    isLocked: false,
    groupId: null,
    currentPage: 14,
    scrollOffset: 0,
    zoomMode: 'FIT_WIDTH',
    zoomScale: 1.15,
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
  };
  const movedSess: DocumentSession = {
    ...baseSess,
    sessionId: 'sess-missing',
    documentId: 'missing-doc-id',
    tabOrder: 1,
    tabLabel: 'Moved Economics PDF',
    isPinned: false,
    currentPage: 8,
  };

  const preset: WorkspacePreset = {
    id: 'preset-gs-mains',
    name: 'GS Mains Compare',
    description: 'Polity + Economics split',
    tabs: [baseSess, movedSess],
    activeSessionId: baseSess.sessionId,
    splitDirection: 'VERTICAL',
    splitRatio: 0.55,
    createdAt: 1000,
    updatedAt: 1000,
  };
  await StudyDocsIdbStore.upsertWorkspacePreset(preset);

  // Only d1 exists in library; d2 exists as candidate replacement
  const resolution = applyPresetResolution({
    preset,
    documents: [d1, d2],
  });
  assert.equal(resolution.restoredSessions.length, 1);
  assert.equal(resolution.restoredSessions[0].documentId, d1.id);
  assert.equal(resolution.activeSessionId, baseSess.sessionId);
  // Fewer than 2 restored tabs degrades split cleanly to NONE until relinked
  assert.equal(resolution.splitDirection, 'NONE');
  assert.equal(resolution.missingTemplates.length, 1);
  assert.equal(resolution.missingTemplates[0].documentId, 'missing-doc-id');

  // Deleting preset never deletes source documents
  await StudyDocsIdbStore.deleteWorkspacePreset(preset.id);
  assert.equal((await StudyDocsIdbStore.listWorkspacePresets()).length, 0);
  assert.ok(await StudyDocsIdbStore.getDocumentById(d1.id));
  assert.ok(await StudyDocsIdbStore.getDocumentById(d2.id));

  // Split ratio clamps strictly to 0.25..0.75
  const clampedLow = serializeWorkspacePolicyWithDefaults({
    ...createDefaultPdfWorkspacePolicyPrefs(),
    splitDirection: 'VERTICAL',
    splitRatio: 0.05,
  });
  assert.equal(clampedLow.splitRatio, 0.25);

  const clampedHigh = serializeWorkspacePolicyWithDefaults({
    ...createDefaultPdfWorkspacePolicyPrefs(),
    splitDirection: 'HORIZONTAL',
    splitRatio: 0.96,
  });
  assert.equal(clampedHigh.splitRatio, 0.75);

  // Narrow viewport (< 620px width) warns for side-by-side while permitting stacked top/bottom
  const narrowPhone = resolveWebPdfWorkspaceMetrics({
    logicalWidthPx: 412,
    logicalHeightPx: 915,
    layoutMode: 'ADAPTIVE',
    visibility: 'STANDARD',
    openTabCount: 2,
    quickActionVisible: true,
  });
  assert.equal(narrowPhone.canSplitSideBySide, false);
  assert.equal(narrowPhone.canSplitTopBottom, true);
});



