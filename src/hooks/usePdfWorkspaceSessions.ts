import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  type BottomQuickActionConfig,
  createDefaultBottomQuickActionConfig,
  cyclePdfInteractionMode,
  type DocumentSession,
  nextReaderModeCycleStep,
  type PdfAnnotationInteractionMode,
  type PdfWorkspacePolicyPrefs,
  type SplitDirection,
  type StudyDocumentRecord,
  type TabGroup,
  type TabLayoutMode,
  toggleHideDrawnAnnotations,
  type WorkspacePreset,
  type WorkspaceVisibility,
} from '../types/studyDocs';
import { StudyDocsIdbStore } from '../data/studyDocsIdbStore';
import {
  getPdfWorkspacePolicyPrefs,
  savePdfWorkspacePolicyPrefs,
} from '../utils/pdfImportPolicy';
import {
  applyPresetResolution,
  clampSessionForContinuity,
  closeSessionsTransition,
  duplicateTabSessionTransition,
  normalizeOrderedSessions,
  normalizeRestoredSessionsWithDocs,
  openOrActivateTabTransition,
  resolveActiveWorkspaceDocIds,
} from '../utils/pdfWorkspaceSessions';

export interface PendingWebTabClosePrompt {
  targetSessionIds: string[];
  message: string;
}

export interface MissingWebPresetRecovery {
  presetId: string;
  presetName: string;
  missingTemplates: DocumentSession[];
}

export function usePdfWorkspaceSessions(params: {
  documents: StudyDocumentRecord[];
  onEvictInactiveDocs?: (activeDocIds: Set<string>) => void;
  onNotify?: (msg: string) => void;
}) {
  const { documents, onEvictInactiveDocs, onNotify } = params;
  const [policyPrefs, setPolicyPrefs] = useState<PdfWorkspacePolicyPrefs>(() =>
    getPdfWorkspacePolicyPrefs()
  );
  const [openSessions, setOpenSessions] = useState<DocumentSession[]>([]);
  const [closedSessions, setClosedSessions] = useState<DocumentSession[]>([]);
  const [tabGroups, setTabGroups] = useState<TabGroup[]>([]);
  const [workspacePresets, setWorkspacePresets] = useState<WorkspacePreset[]>([]);
  const [initialized, setInitialized] = useState<boolean>(false);
  const [pendingClosePrompt, setPendingClosePrompt] =
    useState<PendingWebTabClosePrompt | null>(null);
  const [missingPresetRecovery, setMissingPresetRecovery] =
    useState<MissingWebPresetRecovery | null>(null);

  const openSessionsRef = useRef<DocumentSession[]>(openSessions);
  openSessionsRef.current = openSessions;
  const closedSessionsRef = useRef<DocumentSession[]>(closedSessions);
  closedSessionsRef.current = closedSessions;
  const policyPrefsRef = useRef<PdfWorkspacePolicyPrefs>(policyPrefs);
  policyPrefsRef.current = policyPrefs;
  const documentsRef = useRef<StudyDocumentRecord[]>(documents);
  documentsRef.current = documents;

  const updatePolicy = useCallback(
    (updater: (cur: PdfWorkspacePolicyPrefs) => PdfWorkspacePolicyPrefs) => {
      setPolicyPrefs((cur) => {
        const next = updater(cur);
        savePdfWorkspacePolicyPrefs(next);
        policyPrefsRef.current = next;
        return next;
      });
    },
    []
  );

  // Restore sessions, groups, and presets on mount according to restorePreviousWorkspace setting
  useEffect(() => {
    let cancelled = false;
    const load = async () => {
      try {
        const prefs = getPdfWorkspacePolicyPrefs();
        const [groups, presets, closed] = await Promise.all([
          StudyDocsIdbStore.listTabGroups(),
          StudyDocsIdbStore.listWorkspacePresets(),
          StudyDocsIdbStore.listClosedSessions(20),
        ]);
        if (cancelled) return;
        setTabGroups(groups);
        setWorkspacePresets(presets);
        setClosedSessions(closed);

        if (!prefs.restorePreviousWorkspace) {
          const oldOpen = await StudyDocsIdbStore.listOpenSessions();
          await Promise.all(oldOpen.map((s) => StudyDocsIdbStore.deleteSession(s.sessionId)));
          if (cancelled) return;
          setOpenSessions([]);
          updatePolicy((c) => ({
            ...c,
            activeSessionId: null,
            secondarySplitSessionId: null,
            splitDirection: 'NONE',
          }));
          setInitialized(true);
          return;
        }

        const docsMap = new Map(documentsRef.current.map((d) => [d.id, d]));
        const storedOpen = normalizeRestoredSessionsWithDocs(
          await StudyDocsIdbStore.listOpenSessions(),
          docsMap
        );
        if (cancelled) return;
        openSessionsRef.current = storedOpen;
        setOpenSessions(storedOpen);
        const validActive =
          prefs.activeSessionId && storedOpen.some((s) => s.sessionId === prefs.activeSessionId)
            ? prefs.activeSessionId
            : storedOpen[0]?.sessionId ?? null;
        const validSecondary =
          prefs.secondarySplitSessionId &&
          storedOpen.some((s) => s.sessionId === prefs.secondarySplitSessionId)
            ? prefs.secondarySplitSessionId
            : null;
        updatePolicy((c) => ({
          ...c,
          activeSessionId: validActive,
          secondarySplitSessionId: validSecondary,
          splitDirection: validSecondary ? c.splitDirection : 'NONE',
        }));
        setInitialized(true);
      } catch {
        if (!cancelled) setInitialized(true);
      }
    };
    void load();
    return () => {
      cancelled = true;
    };
  }, [updatePolicy]);

  // Evict inactive background document bitmaps/canvases whenever active or split panes change
  useEffect(() => {
    if (!onEvictInactiveDocs) return;
    const activeIds = resolveActiveWorkspaceDocIds({
      openSessions,
      activeSessionId: policyPrefs.activeSessionId,
      secondarySplitSessionId: policyPrefs.secondarySplitSessionId,
      splitDirection: policyPrefs.splitDirection,
    });
    onEvictInactiveDocs(activeIds);
  }, [
    openSessions,
    policyPrefs.activeSessionId,
    policyPrefs.secondarySplitSessionId,
    policyPrefs.splitDirection,
    onEvictInactiveDocs,
  ]);

  const activeSession = useMemo(
    () => openSessions.find((s) => s.sessionId === policyPrefs.activeSessionId) ?? null,
    [openSessions, policyPrefs.activeSessionId]
  );

  const secondarySplitSession = useMemo(
    () =>
      policyPrefs.splitDirection === 'NONE'
        ? null
        : openSessions.find((s) => s.sessionId === policyPrefs.secondarySplitSessionId) ?? null,
    [openSessions, policyPrefs.splitDirection, policyPrefs.secondarySplitSessionId]
  );

  const openOrActivateDocument = useCallback(
    async (
      doc: StudyDocumentRecord,
      options?: { duplicateView?: boolean; startPageOverride?: number }
    ): Promise<DocumentSession> => {
      const res = openOrActivateTabTransition({
        openSessions: openSessionsRef.current,
        doc,
        duplicateView: options?.duplicateView,
        startPageOverride: options?.startPageOverride,
      });
      setOpenSessions(res.openSessions);
      updatePolicy((c) => ({ ...c, activeSessionId: res.activatedSession.sessionId }));
      await StudyDocsIdbStore.upsertSessions(res.openSessions);
      return res.activatedSession;
    },
    [updatePolicy]
  );

  const activateSession = useCallback(
    async (sessionId: string) => {
      const target = openSessionsRef.current.find((s) => s.sessionId === sessionId);
      if (!target) return;
      const updated = clampSessionForContinuity(
        { ...target, lastActiveAt: Date.now() },
        documentsRef.current.find((d) => d.id === target.documentId)?.pageCount
      );
      const next = openSessionsRef.current.map((s) => (s.sessionId === sessionId ? updated : s));
      openSessionsRef.current = next;
      setOpenSessions(next);
      updatePolicy((c) => ({ ...c, activeSessionId: sessionId }));
      await StudyDocsIdbStore.upsertSession(updated);
    },
    [updatePolicy]
  );

  const updateSessionById = useCallback(
    async (
      sessionId: string,
      updater: (cur: DocumentSession) => DocumentSession,
      persist = true
    ) => {
      const existing = openSessionsRef.current.find((s) => s.sessionId === sessionId);
      if (!existing) return;
      const nextItem = { ...updater(existing), lastActiveAt: Date.now() };
      const nextList = openSessionsRef.current.map((s) => (s.sessionId === sessionId ? nextItem : s));
      openSessionsRef.current = nextList;
      setOpenSessions(nextList);
      if (persist) {
        await StudyDocsIdbStore.upsertSession(nextItem);
      }
    },
    []
  );

  const updateActiveSession = useCallback(
    async (updater: (cur: DocumentSession) => DocumentSession, persist = true) => {
      const actId = policyPrefsRef.current.activeSessionId;
      if (!actId) return;
      await updateSessionById(actId, updater, persist);
    },
    [updateSessionById]
  );

  const flushSessionProgress = useCallback(
    async (sessionId: string, page: number, scrollOffset: number, pageCount?: number) => {
      const existing = openSessionsRef.current.find((s) => s.sessionId === sessionId);
      if (!existing) return;
      const maxPage =
        typeof pageCount === 'number' && Number.isFinite(pageCount) && pageCount > 0
          ? Math.max(0, Math.floor(pageCount) - 1)
          : Number.MAX_SAFE_INTEGER;
      const clampedPage = Math.max(0, Math.min(maxPage, Math.floor(page || 0)));
      const safeOffset = Number.isFinite(scrollOffset)
        ? Math.max(0, Math.round(scrollOffset))
        : 0;
      const nextItem: DocumentSession = {
        ...existing,
        currentPage: clampedPage,
        scrollOffset: safeOffset,
        lastActiveAt: Date.now(),
      };
      const nextList = openSessionsRef.current.map((s) =>
        s.sessionId === sessionId ? nextItem : s
      );
      openSessionsRef.current = nextList;
      setOpenSessions(nextList);
      await StudyDocsIdbStore.upsertSession(nextItem);
    },
    []
  );

  const duplicateSessionView = useCallback(
    async (sessionId: string) => {
      const src = openSessionsRef.current.find((s) => s.sessionId === sessionId);
      if (!src) return null;
      const docTitle = documents.find((d) => d.id === src.documentId)?.title;
      const res = duplicateTabSessionTransition({
        openSessions: openSessionsRef.current,
        sourceSessionId: sessionId,
        docTitle,
      });
      if (!res.duplicated) return null;
      setOpenSessions(res.openSessions);
      updatePolicy((c) => ({ ...c, activeSessionId: res.duplicated!.sessionId }));
      await StudyDocsIdbStore.upsertSessions(res.openSessions);
      return res.duplicated;
    },
    [documents, updatePolicy]
  );

  const applyCloseTargets = useCallback(
    async (targetIds: Set<string>, force = false) => {
      const res = closeSessionsTransition({
        openSessions: openSessionsRef.current,
        closedSessions: closedSessionsRef.current,
        activeSessionId: policyPrefsRef.current.activeSessionId,
        secondarySplitSessionId: policyPrefsRef.current.secondarySplitSessionId,
        splitDirection: policyPrefsRef.current.splitDirection,
        targetIds,
        force,
      });
      setOpenSessions(res.openSessions);
      setClosedSessions(res.closedSessions);
      updatePolicy((c) => ({
        ...c,
        activeSessionId: res.activeSessionId,
        secondarySplitSessionId: res.secondarySplitSessionId,
        splitDirection: res.splitDirection,
      }));
      await StudyDocsIdbStore.upsertSessions([...res.openSessions, ...res.closedSessions]);
      if (res.protectedPendingIds.length > 0 && !force) {
        setPendingClosePrompt({
          targetSessionIds: res.protectedPendingIds,
          message: `${res.protectedPendingIds.length} tab(s) are locked or have unsaved edits.`,
        });
      }
    },
    [updatePolicy]
  );

  const requestCloseSession = useCallback(
    (sessionId: string, force = false) => {
      void applyCloseTargets(new Set([sessionId]), force);
    },
    [applyCloseTargets]
  );

  const requestCloseBulkSessions = useCallback(
    (sessionIds: string[], force = false) => {
      if (sessionIds.length === 0) return;
      void applyCloseTargets(new Set(sessionIds), force);
    },
    [applyCloseTargets]
  );

  const confirmPendingClose = useCallback(() => {
    const pending = pendingClosePrompt;
    setPendingClosePrompt(null);
    if (!pending) return;
    void applyCloseTargets(new Set(pending.targetSessionIds), true);
  }, [pendingClosePrompt, applyCloseTargets]);

  const dismissPendingClose = useCallback(() => {
    setPendingClosePrompt(null);
  }, []);

  const closeOtherSessions = useCallback(
    (keepSessionId: string) => {
      const targets = new Set(
        openSessionsRef.current
          .filter((s) => s.sessionId !== keepSessionId && !s.isPinned && !s.isLocked)
          .map((s) => s.sessionId)
      );
      void applyCloseTargets(targets, false);
    },
    [applyCloseTargets]
  );

  const closeSessionsToRight = useCallback(
    (anchorSessionId: string) => {
      const idx = openSessionsRef.current.findIndex((s) => s.sessionId === anchorSessionId);
      if (idx < 0) return;
      const targets = new Set(
        openSessionsRef.current
          .slice(idx + 1)
          .filter((s) => !s.isPinned && !s.isLocked)
          .map((s) => s.sessionId)
      );
      void applyCloseTargets(targets, false);
    },
    [applyCloseTargets]
  );

  const closeUnpinnedSessions = useCallback(() => {
    const targets = new Set(
      openSessionsRef.current.filter((s) => !s.isPinned && !s.isLocked).map((s) => s.sessionId)
    );
    void applyCloseTargets(targets, false);
  }, [applyCloseTargets]);

  const closeAllSessions = useCallback(
    (includePinned = false) => {
      const targets = new Set(
        openSessionsRef.current
          .filter((s) => (includePinned || !s.isPinned) && !s.isLocked)
          .map((s) => s.sessionId)
      );
      void applyCloseTargets(targets, false);
    },
    [applyCloseTargets]
  );

  const reopenLastClosedSession = useCallback(async () => {
    const last = closedSessionsRef.current[0];
    if (!last) return null;
    const restored: DocumentSession = {
      ...last,
      isClosed: false,
      tabOrder: openSessionsRef.current.length,
      lastActiveAt: Date.now(),
    };
    const nextOpen = normalizeOrderedSessions([...openSessionsRef.current, restored]);
    setClosedSessions((prev) => prev.slice(1));
    setOpenSessions(nextOpen);
    updatePolicy((c) => ({ ...c, activeSessionId: restored.sessionId }));
    await StudyDocsIdbStore.upsertSession(restored);
    onNotify?.('Reopened closed tab');
    return restored;
  }, [onNotify, updatePolicy]);

  const togglePinSession = useCallback(async (sessionId: string) => {
    const next = normalizeOrderedSessions(
      openSessionsRef.current.map((s) =>
        s.sessionId === sessionId ? { ...s, isPinned: !s.isPinned } : s
      )
    );
    setOpenSessions(next);
    await StudyDocsIdbStore.upsertSessions(next);
  }, []);

  const toggleLockSession = useCallback(
    (sessionId: string) => void updateSessionById(sessionId, (s) => ({ ...s, isLocked: !s.isLocked })),
    [updateSessionById]
  );

  const renameTabLabel = useCallback(
    (sessionId: string, label: string) =>
      void updateSessionById(sessionId, (s) => ({ ...s, tabLabel: label.trim().slice(0, 60) })),
    [updateSessionById]
  );

  const setTabColorTag = useCallback(
    (sessionId: string, colorTagHex: string) =>
      void updateSessionById(sessionId, (s) => ({ ...s, colorTagHex: colorTagHex.trim() })),
    [updateSessionById]
  );

  const moveSessionsToGroup = useCallback(async (sessionIds: string[], groupId: string | null) => {
    const set = new Set(sessionIds);
    const next = openSessionsRef.current.map((s) =>
      set.has(s.sessionId) ? { ...s, groupId } : s
    );
    setOpenSessions(next);
    await StudyDocsIdbStore.upsertSessions(next);
  }, []);

  const createTabGroup = useCallback(async (name: string, colorHex = '#0F766E') => {
    const now = Date.now();
    const grp: TabGroup = {
      id: `grp_${now}_${Math.random().toString(36).slice(2, 7)}`,
      name: name.trim() || 'Study Group',
      colorHex,
      sortOrder: tabGroups.length,
      isCollapsed: false,
      createdAt: now,
      updatedAt: now,
    };
    await StudyDocsIdbStore.upsertTabGroup(grp);
    setTabGroups(await StudyDocsIdbStore.listTabGroups());
  }, [tabGroups.length]);

  const renameTabGroup = useCallback(async (groupId: string, newName: string) => {
    const existing = tabGroups.find((g) => g.id === groupId);
    if (!existing || !newName.trim()) return;
    await StudyDocsIdbStore.upsertTabGroup({
      ...existing,
      name: newName.trim(),
      updatedAt: Date.now(),
    });
    setTabGroups(await StudyDocsIdbStore.listTabGroups());
  }, [tabGroups]);

  const toggleTabGroupCollapsed = useCallback(async (groupId: string) => {
    const existing = tabGroups.find((g) => g.id === groupId);
    if (!existing) return;
    await StudyDocsIdbStore.upsertTabGroup({
      ...existing,
      isCollapsed: !existing.isCollapsed,
      updatedAt: Date.now(),
    });
    setTabGroups(await StudyDocsIdbStore.listTabGroups());
  }, [tabGroups]);

  const deleteTabGroup = useCallback(async (groupId: string) => {
    await StudyDocsIdbStore.deleteTabGroupAndDetachSessions(groupId);
    setOpenSessions((prev) => prev.map((s) => (s.groupId === groupId ? { ...s, groupId: null } : s)));
    setTabGroups(await StudyDocsIdbStore.listTabGroups());
    onNotify?.('Deleted tab group (PDFs preserved)');
  }, [onNotify]);

  const saveWorkspacePreset = useCallback(
    async (name: string, description = '') => {
      const now = Date.now();
      const preset: WorkspacePreset = {
        id: `preset_${now}_${Math.random().toString(36).slice(2, 7)}`,
        name: name.trim() || `Workspace ${workspacePresets.length + 1}`,
        description: description.trim(),
        tabs: openSessionsRef.current,
        activeSessionId: policyPrefsRef.current.activeSessionId,
        splitDirection: policyPrefsRef.current.splitDirection,
        splitRatio: policyPrefsRef.current.splitRatio,
        createdAt: now,
        updatedAt: now,
      };
      await StudyDocsIdbStore.upsertWorkspacePreset(preset);
      setWorkspacePresets(await StudyDocsIdbStore.listWorkspacePresets());
      onNotify?.(`Saved workspace "${preset.name}"`);
    },
    [onNotify, workspacePresets.length]
  );

  const openWorkspacePreset = useCallback(
    async (presetId: string) => {
      const preset = workspacePresets.find((p) => p.id === presetId);
      if (!preset) return;
      const resolved = applyPresetResolution({ preset, documents });
      if (resolved.restoredSessions.length > 0) {
        const oldOpen = openSessionsRef.current;
        await Promise.all(oldOpen.map((s) => StudyDocsIdbStore.deleteSession(s.sessionId)));
        await StudyDocsIdbStore.upsertSessions(resolved.restoredSessions);
        setOpenSessions(resolved.restoredSessions);
        updatePolicy((c) => ({
          ...c,
          activeSessionId: resolved.activeSessionId,
          splitDirection: resolved.splitDirection,
          secondarySplitSessionId: resolved.secondarySplitSessionId,
        }));
      }
      if (resolved.missingTemplates.length > 0) {
        setMissingPresetRecovery({
          presetId: preset.id,
          presetName: preset.name,
          missingTemplates: resolved.missingTemplates,
        });
      } else {
        setMissingPresetRecovery(null);
        onNotify?.(`Opened workspace "${preset.name}"`);
      }
    },
    [documents, onNotify, updatePolicy, workspacePresets]
  );

  const relinkMissingPresetDocument = useCallback(
    async (missingDocumentId: string, replacementDoc: StudyDocumentRecord) => {
      const rec = missingPresetRecovery;
      if (!rec) return;
      const tpl = rec.missingTemplates.find((m) => m.documentId === missingDocumentId);
      if (!tpl) return;
      const newSess: DocumentSession = clampSessionForContinuity(
        {
          ...tpl,
          sessionId: `sess_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`,
          documentId: replacementDoc.id,
          tabOrder: openSessionsRef.current.length,
          lastActiveAt: Date.now(),
          isClosed: false,
        },
        replacementDoc.pageCount
      );
      const nextOpen = normalizeOrderedSessions([...openSessionsRef.current, newSess]);
      setOpenSessions(nextOpen);
      updatePolicy((c) => ({ ...c, activeSessionId: newSess.sessionId }));
      await StudyDocsIdbStore.upsertSession(newSess);

      const remaining = rec.missingTemplates.filter((m) => m.documentId !== missingDocumentId);
      setMissingPresetRecovery(
        remaining.length === 0 ? null : { ...rec, missingTemplates: remaining }
      );
    },
    [missingPresetRecovery, updatePolicy]
  );

  const deleteWorkspacePreset = useCallback(
    async (presetId: string) => {
      await StudyDocsIdbStore.deleteWorkspacePreset(presetId);
      setWorkspacePresets(await StudyDocsIdbStore.listWorkspacePresets());
      onNotify?.('Deleted workspace preset (PDFs preserved)');
    },
    [onNotify]
  );

  const setTabLayoutMode = useCallback(
    (mode: TabLayoutMode) => updatePolicy((c) => ({ ...c, tabLayoutMode: mode })),
    [updatePolicy]
  );
  const setWorkspaceVisibility = useCallback(
    (visibility: WorkspaceVisibility) => updatePolicy((c) => ({ ...c, visibility })),
    [updatePolicy]
  );
  const setRestorePreviousWorkspace = useCallback(
    (restore: boolean) => updatePolicy((c) => ({ ...c, restorePreviousWorkspace: restore })),
    [updatePolicy]
  );
  const updateQuickActionConfig = useCallback(
    (quickActionConfig: BottomQuickActionConfig) =>
      updatePolicy((c) => ({ ...c, quickActionConfig })),
    [updatePolicy]
  );
  const resetToolbarCustomisation = useCallback(
    () =>
      updatePolicy((c) => ({ ...c, quickActionConfig: createDefaultBottomQuickActionConfig() })),
    [updatePolicy]
  );

  const setSplitScreen = useCallback(
    (direction: SplitDirection, secondarySessionId?: string | null, ratio?: number) => {
      if (direction === 'NONE') {
        updatePolicy((c) => ({
          ...c,
          splitDirection: 'NONE',
          secondarySplitSessionId: null,
        }));
        return;
      }
      updatePolicy((c) => ({
        ...c,
        splitDirection: direction,
        secondarySplitSessionId:
          secondarySessionId !== undefined
            ? secondarySessionId
            : c.secondarySplitSessionId ??
              openSessionsRef.current.find((s) => s.sessionId !== c.activeSessionId)?.sessionId ??
              null,
        splitRatio:
          ratio !== undefined ? Math.min(0.75, Math.max(0.25, ratio)) : c.splitRatio,
      }));
    },
    [updatePolicy]
  );

  const swapSplitPanes = useCallback(() => {
    updatePolicy((c) => {
      if (!c.activeSessionId || !c.secondarySplitSessionId) return c;
      return {
        ...c,
        activeSessionId: c.secondarySplitSessionId,
        secondarySplitSessionId: c.activeSessionId,
      };
    });
  }, [updatePolicy]);

  const switchToAdjacentTab = useCallback(
    (delta: number) => {
      const list = openSessionsRef.current;
      if (list.length <= 1) return;
      const curIdx = Math.max(
        0,
        list.findIndex((s) => s.sessionId === policyPrefsRef.current.activeSessionId)
      );
      const nextIdx = (curIdx + delta + list.length) % list.length;
      void activateSession(list[nextIdx].sessionId);
    },
    [activateSession]
  );

  const setTabBarHidden = useCallback(
    (hidden: boolean) => {
      updatePolicy((c) => ({ ...c, tabBarHidden: hidden }));
    },
    [updatePolicy]
  );

  const toggleTabBarHidden = useCallback(() => {
    updatePolicy((c) => ({ ...c, tabBarHidden: !c.tabBarHidden }));
  }, [updatePolicy]);

  const lastNonHiddenInteractionModeRef = useRef<PdfAnnotationInteractionMode>(
    policyPrefs.interactionMode && policyPrefs.interactionMode !== 'READING_HIDE_ANNOTATIONS'
      ? policyPrefs.interactionMode
      : 'READING_ANNOTATION'
  );

  const setInteractionMode = useCallback(
    (mode: PdfAnnotationInteractionMode) => {
      if (mode !== 'READING_HIDE_ANNOTATIONS') {
        lastNonHiddenInteractionModeRef.current = mode;
      }
      updatePolicy((c) => ({ ...c, interactionMode: mode }));
    },
    [updatePolicy]
  );

  const cycleInteractionMode = useCallback(() => {
    updatePolicy((c) => {
      const nextMode = cyclePdfInteractionMode(c.interactionMode ?? 'READING_ANNOTATION');
      if (nextMode !== 'READING_HIDE_ANNOTATIONS') {
        lastNonHiddenInteractionModeRef.current = nextMode;
      }
      return {
        ...c,
        interactionMode: nextMode,
      };
    });
  }, [updatePolicy]);

  const cycleReadingModeStage = useCallback(() => {
    updatePolicy((c) => {
      const step = nextReaderModeCycleStep(
        Boolean(c.tabBarHidden),
        c.interactionMode ?? 'READING_ANNOTATION'
      );
      lastNonHiddenInteractionModeRef.current = step.interactionMode;
      return {
        ...c,
        tabBarHidden: step.tabBarHidden,
        interactionMode: step.interactionMode,
      };
    });
  }, [updatePolicy]);

  const toggleHideDrawnAnnotationsMode = useCallback(() => {
    updatePolicy((c) => {
      const nextMode = toggleHideDrawnAnnotations(
        c.interactionMode ?? 'READING_ANNOTATION',
        lastNonHiddenInteractionModeRef.current
      );
      if (nextMode !== 'READING_HIDE_ANNOTATIONS') {
        lastNonHiddenInteractionModeRef.current = nextMode;
      }
      return {
        ...c,
        interactionMode: nextMode,
      };
    });
  }, [updatePolicy]);

  return {
    initialized,
    policyPrefs,
    openSessions,
    closedSessions,
    activeSession,
    secondarySplitSession,
    tabGroups,
    workspacePresets,
    pendingClosePrompt,
    missingPresetRecovery,
    openOrActivateDocument,
    activateSession,
    updateActiveSession,
    updateSessionById,
    flushSessionProgress,
    duplicateSessionView,
    requestCloseSession,
    requestCloseBulkSessions,
    confirmPendingClose,
    dismissPendingClose,
    closeOtherSessions,
    closeSessionsToRight,
    closeUnpinnedSessions,
    closeAllSessions,
    reopenLastClosedSession,
    togglePinSession,
    toggleLockSession,
    renameTabLabel,
    setTabColorTag,
    moveSessionsToGroup,
    createTabGroup,
    renameTabGroup,
    toggleTabGroupCollapsed,
    deleteTabGroup,
    saveWorkspacePreset,
    openWorkspacePreset,
    relinkMissingPresetDocument,
    dismissMissingPresetRecovery: () => setMissingPresetRecovery(null),
    deleteWorkspacePreset,
    setTabLayoutMode,
    setWorkspaceVisibility,
    setRestorePreviousWorkspace,
    updateQuickActionConfig,
    resetToolbarCustomisation,
    setSplitScreen,
    swapSplitPanes,
    switchToAdjacentTab,
    setTabBarHidden,
    toggleTabBarHidden,
    setInteractionMode,
    cycleInteractionMode,
    cycleReadingModeStage,
    toggleHideDrawnAnnotationsMode,
  };
}
