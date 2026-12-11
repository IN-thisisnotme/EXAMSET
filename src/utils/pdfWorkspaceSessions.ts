import {
  type BottomQuickActionConfig,
  createDefaultBottomQuickActionConfig,
  type DocumentSession,
  type PdfWorkspacePolicyPrefs,
  type SplitDirection,
  stripDocumentExtension,
  type StudyDocumentRecord,
  type TabGroup,
  type WorkspacePreset,
} from '../types/studyDocs';

export interface WorkspaceTransitionResult {
  openSessions: DocumentSession[];
  closedSessions: DocumentSession[];
  activeSessionId: string | null;
  secondarySplitSessionId: string | null;
  splitDirection: SplitDirection;
  protectedPendingIds: string[];
}

export function normalizeOrderedSessions(list: DocumentSession[]): DocumentSession[] {
  const sorted = [...list].sort((a, b) => {
    if (a.isPinned !== b.isPinned) return a.isPinned ? -1 : 1;
    if (a.tabOrder !== b.tabOrder) return a.tabOrder - b.tabOrder;
    return b.lastActiveAt - a.lastActiveAt;
  });
  return sorted.map((s, idx) => ({ ...s, tabOrder: idx, isClosed: false }));
}

export function createSessionFromDocument(params: {
  doc: StudyDocumentRecord;
  tabOrder: number;
  duplicateView?: boolean;
  existingSameDocCount?: number;
  startPageOverride?: number;
  now?: number;
}): DocumentSession {
  const now = params.now ?? Date.now();
  const safePage = Math.max(
    0,
    Math.min(
      Math.max(0, params.doc.pageCount - 1),
      params.startPageOverride ?? params.doc.lastOpenedPage ?? 0
    )
  );
  const prefs = params.doc.viewerPrefs;
  const baseName = params.doc.title.replace(/\.[^.]+$/, '') || params.doc.title;
  const tabLabel =
    params.duplicateView && (params.existingSameDocCount ?? 0) > 0
      ? `${baseName} (View ${(params.existingSameDocCount ?? 0) + 1})`
      : '';

  return {
    sessionId: `sess_${now}_${Math.random().toString(36).slice(2, 8)}`,
    documentId: params.doc.id,
    tabOrder: params.tabOrder,
    tabLabel,
    colorTagHex: '',
    isPinned: false,
    isLocked: false,
    groupId: null,
    currentPage: safePage,
    scrollOffset: params.startPageOverride === undefined ? params.doc.readingScrollOffset || 0 : 0,
    zoomMode: prefs?.zoomMode || 'FIT_WIDTH',
    zoomScale: prefs?.zoomScale || 1.0,
    readingMode: prefs?.readingMode || 'CONTINUOUS',
    readingAppearance: prefs?.readingAppearance || 'LIGHT',
    brightness: prefs?.brightness ?? 1.0,
    contrast: prefs?.contrast ?? 1.0,
    viewRotationByPage: { ...(prefs?.pageRotations || {}) },
    sidebarOpen: false,
    searchQuery: '',
    hasPendingEdits: false,
    lastActiveAt: now,
    isClosed: false,
  };
}

export const MEANINGFUL_SCROLL_DELTA_PX = 12;

export function isMeaningfulScrollDelta(
  prevPx: number,
  nextPx: number,
  thresholdPx: number = MEANINGFUL_SCROLL_DELTA_PX
): boolean {
  if (!Number.isFinite(prevPx) || !Number.isFinite(nextPx)) return false;
  return Math.abs(nextPx - prevPx) >= Math.max(1, thresholdPx);
}

export interface VisiblePageIntersection {
  pageIndex: number;
  intersectionRatio: number;
  centerDistancePx?: number;
}

export function resolveDominantVisiblePage(
  items: VisiblePageIntersection[],
  currentPage: number
): number {
  const safeCurrent = Math.max(0, Math.floor(currentPage || 0));
  const candidates = items.filter(
    (item) => Number.isInteger(item.pageIndex) && item.pageIndex >= 0 && item.intersectionRatio > 0
  );
  if (candidates.length === 0) return safeCurrent;

  const sorted = [...candidates].sort((a, b) => {
    const ratioDiff = b.intersectionRatio - a.intersectionRatio;
    if (Math.abs(ratioDiff) > 0.005) return ratioDiff;
    const distA = a.centerDistancePx ?? Number.POSITIVE_INFINITY;
    const distB = b.centerDistancePx ?? Number.POSITIVE_INFINITY;
    if (Math.abs(distA - distB) > 1) return distA - distB;
    return a.pageIndex - b.pageIndex;
  });

  const best = sorted[0];
  const currentEntry = candidates.find((item) => item.pageIndex === safeCurrent);
  if (
    currentEntry &&
    best.pageIndex !== safeCurrent &&
    currentEntry.intersectionRatio >= 0.25 &&
    best.intersectionRatio <= currentEntry.intersectionRatio + 0.08
  ) {
    return safeCurrent;
  }
  return best.pageIndex;
}

export function clampSessionForContinuity(
  session: DocumentSession,
  pageCount?: number
): DocumentSession {
  const rawPage = Number.isFinite(session.currentPage) ? Math.floor(session.currentPage) : 0;
  const maxPage =
    typeof pageCount === 'number' && Number.isFinite(pageCount) && pageCount > 0
      ? Math.max(0, Math.floor(pageCount) - 1)
      : Number.MAX_SAFE_INTEGER;
  const clampedPage = Math.max(0, Math.min(maxPage, rawPage));
  const safeOffset = Number.isFinite(session.scrollOffset)
    ? Math.max(0, Math.round(session.scrollOffset))
    : 0;
  return {
    ...session,
    currentPage: clampedPage,
    scrollOffset: safeOffset,
    sidebarOpen: false,
  };
}

export function normalizeRestoredSessionsWithDocs(
  sessions: DocumentSession[],
  documentsById: Map<string, StudyDocumentRecord>
): DocumentSession[] {
  return normalizeOrderedSessions(sessions).map((sess) =>
    clampSessionForContinuity(sess, documentsById.get(sess.documentId)?.pageCount)
  );
}

export function openOrActivateTabTransition(params: {
  openSessions: DocumentSession[];
  doc: StudyDocumentRecord;
  duplicateView?: boolean;
  startPageOverride?: number;
  now?: number;
}): {
  openSessions: DocumentSession[];
  activatedSession: DocumentSession;
  createdNew: boolean;
} {
  const now = params.now ?? Date.now();
  const sameDocSessions = params.openSessions.filter((s) => s.documentId === params.doc.id);
  if (!params.duplicateView && sameDocSessions.length > 0) {
    const target = clampSessionForContinuity(sameDocSessions[0], params.doc.pageCount);
    const safePage =
      params.startPageOverride !== undefined
        ? Math.max(0, Math.min(Math.max(0, params.doc.pageCount - 1), params.startPageOverride))
        : target.currentPage;
    const activated: DocumentSession = {
      ...target,
      currentPage: safePage,
      scrollOffset: params.startPageOverride !== undefined ? 0 : target.scrollOffset,
      sidebarOpen: false,
      lastActiveAt: now,
    };
    return {
      openSessions: params.openSessions.map((s) =>
        s.sessionId === activated.sessionId ? activated : s
      ),
      activatedSession: activated,
      createdNew: false,
    };
  }

  const created = createSessionFromDocument({
    doc: params.doc,
    tabOrder: params.openSessions.length,
    duplicateView: params.duplicateView,
    existingSameDocCount: sameDocSessions.length,
    startPageOverride: params.startPageOverride,
    now,
  });
  return {
    openSessions: normalizeOrderedSessions([...params.openSessions, created]),
    activatedSession: created,
    createdNew: true,
  };
}

export function duplicateTabSessionTransition(params: {
  openSessions: DocumentSession[];
  sourceSessionId: string;
  docTitle?: string;
  now?: number;
}): { openSessions: DocumentSession[]; duplicated: DocumentSession | null } {
  const src = params.openSessions.find((s) => s.sessionId === params.sourceSessionId);
  if (!src) return { openSessions: params.openSessions, duplicated: null };
  const now = params.now ?? Date.now();
  const baseLabel =
    src.tabLabel || (params.docTitle ? params.docTitle.replace(/\.[^.]+$/, '') : 'View');
  const dup: DocumentSession = {
    ...src,
    sessionId: `sess_${now}_${Math.random().toString(36).slice(2, 8)}`,
    tabLabel: `${baseLabel} (View)`,
    isPinned: false,
    isLocked: false,
    hasPendingEdits: false,
    sidebarOpen: false,
    viewRotationByPage: { ...src.viewRotationByPage },
    lastActiveAt: now,
    isClosed: false,
  };
  const inserted: DocumentSession[] = [];
  for (const s of params.openSessions) {
    inserted.push(s);
    if (s.sessionId === params.sourceSessionId) {
      inserted.push(dup);
    }
  }
  return {
    openSessions: normalizeOrderedSessions(inserted),
    duplicated: dup,
  };
}

export function closeSessionsTransition(params: {
  openSessions: DocumentSession[];
  closedSessions: DocumentSession[];
  activeSessionId: string | null;
  secondarySplitSessionId: string | null;
  splitDirection: SplitDirection;
  targetIds: Set<string>;
  force?: boolean;
  now?: number;
}): WorkspaceTransitionResult {
  const now = params.now ?? Date.now();
  const protectedPendingIds: string[] = [];
  const allowedCloseSet = new Set<string>();

  for (const s of params.openSessions) {
    if (!params.targetIds.has(s.sessionId)) continue;
    if (!params.force && (s.isLocked || s.hasPendingEdits)) {
      protectedPendingIds.push(s.sessionId);
    } else {
      allowedCloseSet.add(s.sessionId);
    }
  }

  if (allowedCloseSet.size === 0) {
    return {
      openSessions: params.openSessions,
      closedSessions: params.closedSessions,
      activeSessionId: params.activeSessionId,
      secondarySplitSessionId: params.secondarySplitSessionId,
      splitDirection: params.splitDirection,
      protectedPendingIds,
    };
  }

  const closing = params.openSessions
    .filter((s) => allowedCloseSet.has(s.sessionId))
    .map((s, idx) => ({ ...s, isPinned: false, isClosed: true, lastActiveAt: now - idx }));

  const remaining = normalizeOrderedSessions(
    params.openSessions.filter((s) => !allowedCloseSet.has(s.sessionId))
  );

  let nextActive = params.activeSessionId;
  if (nextActive && allowedCloseSet.has(nextActive)) {
    const oldIdx = Math.max(
      0,
      params.openSessions.findIndex((s) => s.sessionId === nextActive)
    );
    const fallback = remaining[Math.min(oldIdx, Math.max(0, remaining.length - 1))];
    nextActive = fallback ? fallback.sessionId : null;
  }

  let nextSecondary = params.secondarySplitSessionId;
  let nextSplitDir = params.splitDirection;
  if (nextSecondary && allowedCloseSet.has(nextSecondary)) {
    nextSecondary = null;
    nextSplitDir = 'NONE';
  }

  const dedupClosed = [...closing, ...params.closedSessions].filter(
    (s, idx, arr) => arr.findIndex((x) => x.sessionId === s.sessionId) === idx
  );

  return {
    openSessions: remaining,
    closedSessions: dedupClosed.slice(0, 20),
    activeSessionId: nextActive,
    secondarySplitSessionId: nextSecondary,
    splitDirection: nextSplitDir,
    protectedPendingIds,
  };
}

export function resolveActiveWorkspaceDocIds(params: {
  openSessions: DocumentSession[];
  activeSessionId: string | null;
  secondarySplitSessionId: string | null;
  splitDirection: SplitDirection;
}): Set<string> {
  const ids = new Set<string>();
  for (const s of params.openSessions) {
    if (
      s.sessionId === params.activeSessionId ||
      (params.splitDirection !== 'NONE' && s.sessionId === params.secondarySplitSessionId)
    ) {
      ids.add(s.documentId);
    }
  }
  return ids;
}

export function buildDefaultQuickActionsCopy(): BottomQuickActionConfig {
  return createDefaultBottomQuickActionConfig();
}

export function applyPresetResolution(params: {
  preset: WorkspacePreset;
  documents: StudyDocumentRecord[];
  now?: number;
}): {
  restoredSessions: DocumentSession[];
  activeSessionId: string | null;
  splitDirection: SplitDirection;
  secondarySplitSessionId: string | null;
  missingTemplates: DocumentSession[];
} {
  const docsById = new Map(params.documents.map((d) => [d.id, d]));
  const docSet = new Set(docsById.keys());
  const now = params.now ?? Date.now();
  const valid = params.preset.tabs
    .filter((t) => docSet.has(t.documentId))
    .map((t, idx) =>
      clampSessionForContinuity(
        { ...t, tabOrder: idx, isClosed: false, lastActiveAt: now },
        docsById.get(t.documentId)?.pageCount
      )
    );
  const restored = normalizeOrderedSessions(valid);
  const missingTemplates = params.preset.tabs.filter((t) => !docSet.has(t.documentId));

  const activeSessionId =
    params.preset.activeSessionId && restored.some((t) => t.sessionId === params.preset.activeSessionId)
      ? params.preset.activeSessionId
      : restored[0]?.sessionId ?? null;

  const canRestoreSplit =
    params.preset.splitDirection !== 'NONE' && restored.length >= 2 && activeSessionId !== null;
  const secondarySplitSessionId = canRestoreSplit
    ? restored.find((t) => t.sessionId !== activeSessionId)?.sessionId ?? null
    : null;

  return {
    restoredSessions: restored,
    activeSessionId,
    splitDirection: canRestoreSplit && secondarySplitSessionId ? params.preset.splitDirection : 'NONE',
    secondarySplitSessionId,
    missingTemplates,
  };
}

export function serializeWorkspacePolicyWithDefaults(
  prefs: PdfWorkspacePolicyPrefs
): PdfWorkspacePolicyPrefs {
  return {
    ...prefs,
    splitRatio: Math.min(0.75, Math.max(0.25, prefs.splitRatio || 0.5)),
  };
}

export function resolveTabDisplayTitle(
  session: DocumentSession,
  doc?: StudyDocumentRecord | null
): string {
  const custom = session.tabLabel.trim();
  if (custom.length > 0) return stripDocumentExtension(custom);
  return stripDocumentExtension(doc?.title || 'Document');
}

export function filterWorkspaceTabs(params: {
  sessions: DocumentSession[];
  documentsById: Map<string, StudyDocumentRecord>;
  groupsById: Map<string, TabGroup>;
  query: string;
  groupIdFilter?: string | null;
}): DocumentSession[] {
  const q = params.query.trim().toLowerCase();
  const grpFilter = params.groupIdFilter ?? null;
  return params.sessions.filter((sess) => {
    if (grpFilter !== null) {
      if (grpFilter === '__UNGROUPED__' && sess.groupId !== null) return false;
      if (grpFilter !== '__UNGROUPED__' && sess.groupId !== grpFilter) return false;
    }
    if (!q) return true;
    const doc = params.documentsById.get(sess.documentId);
    const grp = sess.groupId ? params.groupsById.get(sess.groupId) : undefined;
    return (
      sess.tabLabel.toLowerCase().includes(q) ||
      (doc?.title.toLowerCase().includes(q) ?? false) ||
      (doc?.linkedSubject.toLowerCase().includes(q) ?? false) ||
      (grp?.name.toLowerCase().includes(q) ?? false)
    );
  });
}

export type { TabGroup };

