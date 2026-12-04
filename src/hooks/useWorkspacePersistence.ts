import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  AttemptRecord,
  ExamCountdownTarget,
  FolderItem,
  QuestionPaper,
} from '../types/exam';
import {
  DictationConfig,
  FlashcardSrsState,
  HeadwordQueueItem,
  KnowledgeCoursesMap,
  LanguageWordOfTheDayState,
  PromptPreset,
  RecentVocabularyLookupItem,
  StudyNoteRecord,
  VocabularyCategorizationExclusion,
  VocabularyDeck,
  VocabularyEntryFolderLink,
  VocabularyFolder,
} from '../types/phase4';
import { VocabularyCategorizationEngine } from '../utils/vocabularyCategorizationEngine';
import {
  type AutoBackupSchedule,
  type BackupManifest,
  type BrainLabSettings,
  type BrainLabStats,
  type DailyStudyAnalytics,
  type PomodoroConfig,
  type RestoreMode,
  type RestorePreview,
  type StudyTodoItem,
  type StudyDueSuggestion,
  type VaultSnapshotRecord,
} from '../types/phase5';
import { useTheme } from '../theme/ThemeProvider';
import {
  DEFAULT_ROOT_FOLDER,
  type DashboardPreferences,
  ExamStore,
  normalizePaperMetadata,
} from '../data/examStore';
import {
  applyVaultRestoreToState,
  buildVaultArchive,
  type WorkspaceBackupState,
} from '../utils/vaultArchiveEngine';
import { CloudSyncEngine } from '../utils/cloudSyncEngine';
import { formatLeadDuration } from '../utils/countdownAlertEngine';
import { type ActiveTab } from '../types/navigation';
import { useAutoBackupGuard } from './useAutoBackupGuard';
import { useCountdownAlertMonitor } from './useCountdownAlertMonitor';
import { useVocabActions } from './useVocabActions';

interface UseWorkspacePersistenceOptions {
  showToast: (message: string) => void;
  navigateTab: (nextTab: ActiveTab, pushHistory?: boolean) => void;
  onCreatedPaperClose: () => void;
  onBatchImportedClose: () => void;
  onSavedStudyNoteClose: () => void;
  onOpenKnowledgeNote: (noteId: string) => void;
  onOpenHeadwordInboxModal: () => void;
  onUpdateAuditedVocabDeckModal: (updated: VocabularyDeck) => void;
}

export function useWorkspacePersistence({
  showToast,
  navigateTab,
  onCreatedPaperClose,
  onBatchImportedClose,
  onSavedStudyNoteClose,
  onOpenKnowledgeNote,
  onOpenHeadwordInboxModal,
  onUpdateAuditedVocabDeckModal,
}: UseWorkspacePersistenceOptions) {
  const {
    themeMode,
    setThemeMode,
    preset,
    setPreset,
    fontScaleMode,
    setFontScaleMode,
  } = useTheme();

  const [papers, setPapers] = useState<QuestionPaper[]>(() => {
    ExamStore.cleanLegacySamplesOnce();
    return ExamStore.loadPapers();
  });
  const [currentPaper, setCurrentPaper] = useState<QuestionPaper | null>(() =>
    ExamStore.getActivePaper()
  );
  const [folders, setFolders] = useState<FolderItem[]>(() =>
    ExamStore.loadFolders(ExamStore.loadPapers())
  );
  const [countdowns, setCountdowns] = useState<ExamCountdownTarget[]>(() =>
    ExamStore.loadCountdowns()
  );
  const [defaultCountdownLeadMinutes, setDefaultCountdownLeadMinutes] = useState<number>(() =>
    ExamStore.loadDefaultCountdownLeadMinutes()
  );
  const [attempts, setAttempts] = useState<AttemptRecord[]>(() => ExamStore.loadAttempts());

  // Phase 4 Persistent State (Clean start matching Android)
  const [studyNotes, setStudyNotes] = useState<StudyNoteRecord[]>(() =>
    ExamStore.loadStudyNotes()
  );
  const [knowledgeCourses, setKnowledgeCourses] = useState<KnowledgeCoursesMap>(() =>
    ExamStore.loadKnowledgeCoursesMap()
  );
  const [vocabDecks, setVocabDecks] = useState<VocabularyDeck[]>(() =>
    ExamStore.loadVocabDecks()
  );
  const [vocabFolders, setVocabFolders] = useState<VocabularyFolder[]>(() =>
    ExamStore.loadVocabFolders()
  );
  const [vocabEntryFolderLinks, setVocabEntryFolderLinks] = useState<VocabularyEntryFolderLink[]>(() =>
    ExamStore.loadVocabEntryFolderLinks()
  );
  const [vocabSrs, setVocabSrs] = useState<Record<string, Record<string, FlashcardSrsState>>>(() =>
    ExamStore.loadVocabSrs()
  );
  const [vocabCategorizationExclusions, setVocabCategorizationExclusions] = useState<
    VocabularyCategorizationExclusion[]
  >(() => ExamStore.loadVocabCategorizationExclusions());
  const [approvedCategorizationRecheckIds, setApprovedCategorizationRecheckIds] = useState<
    Set<string>
  >(() => new Set());
  const [englishVariant, setEnglishVariant] = useState<string>(() =>
    ExamStore.loadEnglishVariant()
  );
  const [headwordInbox, setHeadwordInbox] = useState<HeadwordQueueItem[]>(() =>
    ExamStore.loadHeadwordInbox()
  );
  const [dismissedHeadwords, setDismissedHeadwords] = useState<string[]>(() =>
    ExamStore.loadDismissedHeadwords()
  );
  const [wotdStates, setWotdStates] = useState<Record<string, LanguageWordOfTheDayState>>(() =>
    ExamStore.loadWotdStates()
  );
  const [recentVocabLookups, setRecentVocabLookups] = useState<
    Record<string, RecentVocabularyLookupItem[]>
  >(() => ExamStore.loadRecentVocabLookups());
  const [promptPresets, setPromptPresets] = useState<PromptPreset[]>(() =>
    ExamStore.loadPromptPresets()
  );
  const [dictationConfig, setDictationConfig] = useState<DictationConfig>(() =>
    ExamStore.loadDictationConfig()
  );

  // Phase 5 Persistent State
  const [studyTodos, setStudyTodos] = useState<StudyTodoItem[]>(() => ExamStore.loadStudyTodos());
  const [pomodoroConfig, setPomodoroConfig] = useState<PomodoroConfig>(() =>
    ExamStore.loadPomodoroConfig()
  );
  const [dailyAnalytics, setDailyAnalytics] = useState<Record<string, DailyStudyAnalytics>>(() =>
    ExamStore.loadDailyAnalytics()
  );
  const [brainLabSettings, setBrainLabSettings] = useState<BrainLabSettings>(() =>
    ExamStore.loadBrainLabSettings()
  );
  const [brainLabStats, setBrainLabStats] = useState<BrainLabStats>(() =>
    ExamStore.loadBrainLabStats()
  );
  const [dashboardPrefs, setDashboardPrefs] = useState<DashboardPreferences>(() =>
    ExamStore.loadDashboardPreferences()
  );
  const [vaultSnapshots, setVaultSnapshots] = useState<VaultSnapshotRecord[]>(() =>
    ExamStore.loadVaultSnapshots()
  );
  const [autoBackupSchedule, setAutoBackupSchedule] = useState<AutoBackupSchedule>(() =>
    ExamStore.loadAutoBackupSchedule()
  );
  const [lastAutoBackupAt, setLastAutoBackupAt] = useState<number>(() =>
    ExamStore.loadLastAutoBackupAt()
  );
  const [dismissedTips, setDismissedTips] = useState<string[]>(() => ExamStore.loadDismissedTips());

  const vocabIdbHydratedRef = useRef(false);
  useEffect(() => {
    let active = true;
    void ExamStore.hydrateVocabState().then((hydrated) => {
      if (!active) return;
      vocabIdbHydratedRef.current = true;
      if (hydrated.fromIdb) {
        const subChildMigration = VocabularyCategorizationEngine.migrateSubChildFoldersToTags({
          decks: hydrated.decks,
          folders: hydrated.folders,
          links: hydrated.links,
        });
        setVocabDecks(subChildMigration.updatedDecks);
        setVocabFolders(subChildMigration.updatedFolders);
        setVocabEntryFolderLinks(subChildMigration.updatedLinks);
        setVocabSrs(hydrated.srsByDeck);
        setVocabCategorizationExclusions(hydrated.categorizationExclusions);
        if (subChildMigration.consolidatedFoldersCount > 0) {
          ExamStore.replaceVocabSnapshot(
            subChildMigration.updatedDecks,
            subChildMigration.updatedFolders,
            subChildMigration.updatedLinks,
            hydrated.srsByDeck,
            hydrated.categorizationExclusions
          );
        }
      }
    });
    return () => {
      active = false;
    };
  }, []);

  const workspaceIdbHydratedRef = useRef(false);
  useEffect(() => {
    let active = true;
    void ExamStore.hydrateWorkspaceState().then((hydrated) => {
      if (!active) return;
      workspaceIdbHydratedRef.current = true;
      if (hydrated.fromIdb) {
        setPapers(hydrated.papers);
        setCurrentPaper((prev) => prev ?? ExamStore.getActivePaper());
        setFolders(hydrated.folders);
        setAttempts(hydrated.attempts);
        setCountdowns(hydrated.countdowns);
        setStudyNotes(hydrated.studyNotes);
        setKnowledgeCourses(hydrated.knowledgeCourses);
        setHeadwordInbox(hydrated.headwordInbox);
        setDismissedHeadwords(hydrated.dismissedHeadwords);
        setWotdStates(hydrated.wotdStates);
        setRecentVocabLookups(hydrated.recentVocabLookups);
        setPromptPresets(hydrated.promptPresets);
        setStudyTodos(hydrated.studyTodos);
        setDailyAnalytics(hydrated.dailyAnalytics);
        setVaultSnapshots(hydrated.vaultSnapshots);
      }
    });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    if (vocabFolders.length === 0) return;
    const byId = new Map(vocabFolders.map((f) => [f.id, f]));
    const hasSubChild = vocabFolders.some((f) => {
      if (!f.parentId) return false;
      const parent = byId.get(f.parentId);
      return Boolean(parent?.parentId);
    });
    if (!hasSubChild) return;
    const migration = VocabularyCategorizationEngine.migrateSubChildFoldersToTags({
      decks: vocabDecks,
      folders: vocabFolders,
      links: vocabEntryFolderLinks,
    });
    if (migration.consolidatedFoldersCount > 0) {
      setVocabDecks(migration.updatedDecks);
      setVocabFolders(migration.updatedFolders);
      setVocabEntryFolderLinks(migration.updatedLinks);
      ExamStore.replaceVocabSnapshot(
        migration.updatedDecks,
        migration.updatedFolders,
        migration.updatedLinks,
        vocabSrs,
        vocabCategorizationExclusions
      );
    }
  }, [vocabFolders, vocabDecks, vocabEntryFolderLinks, vocabSrs, vocabCategorizationExclusions]);

  useEffect(() => {
    if (!workspaceIdbHydratedRef.current && currentPaper === null) {
      return;
    }
    ExamStore.setActivePaper(currentPaper);
  }, [currentPaper]);

  useEffect(() => {
    void CloudSyncEngine.handleOAuthCallbackIfPresent().then((res) => {
      if (res) {
        showToast(res.message);
        navigateTab('backup_vault', false);
      }
    });
  }, [navigateTab, showToast]);

  const {
    activeCountdownAlert,
    dismissCountdownAlert,
    clearSnoozeTimerForId,
    handleSnoozeCountdownAlert,
  } = useCountdownAlertMonitor(countdowns, showToast);

  const handleSavePaper = (paper: QuestionPaper, silent: boolean = false) => {
    const normalized = normalizePaperMetadata(paper);
    const nextList = ExamStore.upsertPaper(normalized);
    setPapers(nextList);
    setCurrentPaper(normalized);
    if (!silent) {
      showToast(`Saved "${normalized.metadata.title}" (${normalized.questions.length} Qs)`);
    }
  };

  const handleSelectPaper = (paper: QuestionPaper) => {
    setCurrentPaper(paper);
    ExamStore.setActivePaper(paper);
    showToast(`Loaded "${paper.metadata.title}"`);
  };

  const handleCreatePaper = (paper: QuestionPaper) => {
    const normalized = normalizePaperMetadata(paper);
    const nextList = ExamStore.upsertPaper(normalized);
    setPapers(nextList);
    setCurrentPaper(normalized);
    onCreatedPaperClose();
    navigateTab('master');
    showToast(`Created "${normalized.metadata.title}" (${normalized.questions.length} Qs)`);
  };

  const handleBatchImport = (importedList: QuestionPaper[]) => {
    if (importedList.length === 0) return;
    let list = ExamStore.loadPapers();
    const normalizedItems = importedList.map(normalizePaperMetadata);
    for (const item of normalizedItems) {
      const idx = list.findIndex((p) => p.metadata.id === item.metadata.id);
      list = idx >= 0 ? list.map((p, i) => (i === idx ? item : p)) : [item, ...list];
    }
    ExamStore.savePapers(list);
    setPapers(list);
    setCurrentPaper(normalizedItems[0]);
    onBatchImportedClose();
    navigateTab('folders');
    showToast(`Imported ${normalizedItems.length} question paper(s) into Library`);
  };

  const handleCreateFolder = (name: string, color: string, parentId: string | null) => {
    const folder: FolderItem = {
      id: `folder-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      name,
      color,
      parentId,
      createdAt: Date.now(),
    };
    const next = [...folders, folder];
    setFolders(next);
    ExamStore.saveFolders(next);
    showToast(`Created folder "${name}"`);
  };

  const handleDeleteFolder = (folderId: string) => {
    if (folderId === 'default') return;
    const updatedPapers = papers.map((p) =>
      p.metadata.folderId === folderId
        ? { ...p, metadata: { ...p.metadata, folderId: 'default' } }
        : p
    );
    const nextFolders = folders.filter((f) => f.id !== folderId && f.parentId !== folderId);
    setPapers(updatedPapers);
    setFolders(nextFolders);
    ExamStore.savePapers(updatedPapers);
    ExamStore.saveFolders(nextFolders);
    if (currentPaper && currentPaper.metadata.folderId === folderId) {
      setCurrentPaper({
        ...currentPaper,
        metadata: { ...currentPaper.metadata, folderId: 'default' },
      });
    }
    showToast('Folder removed; papers moved to root folder');
  };

  const handleMovePapersToFolder = (paperIds: string[], targetFolderId: string) => {
    const idSet = new Set(paperIds);
    const next = papers.map((p) =>
      idSet.has(p.metadata.id)
        ? { ...p, metadata: { ...p.metadata, folderId: targetFolderId } }
        : p
    );
    setPapers(next);
    ExamStore.savePapers(next);
    if (currentPaper && idSet.has(currentPaper.metadata.id)) {
      setCurrentPaper({
        ...currentPaper,
        metadata: { ...currentPaper.metadata, folderId: targetFolderId },
      });
    }
    showToast(`Moved ${paperIds.length} paper(s)`);
  };

  const handleDeletePapers = (paperIds: string[]) => {
    const idSet = new Set(paperIds);
    const remaining = papers.filter((p) => !idSet.has(p.metadata.id));
    setPapers(remaining);
    ExamStore.savePapers(remaining);
    if (currentPaper && idSet.has(currentPaper.metadata.id)) {
      setCurrentPaper(remaining[0] || null);
    }
    showToast(`Deleted ${paperIds.length} paper(s)`);
  };

  const handleTogglePaperCompleted = (paperId: string) => {
    const next = papers.map((p) =>
      p.metadata.id === paperId
        ? {
            ...p,
            metadata: {
              ...p.metadata,
              isCompleted: !p.metadata.isCompleted,
              completedAt: !p.metadata.isCompleted ? Date.now() : null,
            },
          }
        : p
    );
    setPapers(next);
    ExamStore.savePapers(next);
    if (currentPaper) {
      const updatedActive = next.find((p) => p.metadata.id === currentPaper.metadata.id);
      if (updatedActive) setCurrentPaper(updatedActive);
    }
  };

  const handleSaveDefaultCountdownLeadMinutes = (minutes: number) => {
    const saved = ExamStore.saveDefaultCountdownLeadMinutes(minutes);
    setDefaultCountdownLeadMinutes(saved);
    showToast(`Default early alert set to ${formatLeadDuration(saved)} before target`);
  };

  const handleSaveCountdowns = (next: ExamCountdownTarget[]) => {
    const prevById = new Map(countdowns.map((c) => [c.id, c]));
    const nextIds = new Set(next.map((c) => c.id));
    for (const prev of countdowns) {
      const updated = next.find((c) => c.id === prev.id);
      if (!nextIds.has(prev.id) || (updated && JSON.stringify(updated) !== JSON.stringify(prev))) {
        ExamStore.clearFiredCountdownAlertsForId(prev.id);
        clearSnoozeTimerForId(prev.id);
      }
    }
    for (const item of next) {
      if (!prevById.has(item.id)) {
        ExamStore.clearFiredCountdownAlertsForId(item.id);
      }
    }
    setCountdowns(next);
    ExamStore.saveCountdowns(next);
  };

  const handleSaveAttempt = (record: AttemptRecord) => {
    const next = ExamStore.saveAttempt(record);
    setAttempts(next);
    const updatedAnalytics = ExamStore.recordTestAttemptAnalytics(record);
    setDailyAnalytics(updatedAnalytics);
    showToast(`Saved attempt score: ${record.score.toFixed(2)} / ${record.maxScore}`);
  };

  const handleDeleteAttempt = (attemptId: string) => {
    const next = ExamStore.deleteAttempt(attemptId);
    setAttempts(next);
  };

  // Phase 4 Handlers
  const ensureCourseRegisteredForNotes = useCallback((notesToCheck: StudyNoteRecord[]) => {
    setKnowledgeCourses((prev) => {
      let changed = false;
      const nextMap: KnowledgeCoursesMap = { ...prev };
      for (const note of notesToCheck) {
        const cTrim = (note.course || '').trim();
        const sTrim = note.subject.trim();
        if (!cTrim) continue;
        const existingKey =
          Object.keys(nextMap).find((k) => k.trim().toLowerCase() === cTrim.toLowerCase()) || cTrim;
        const existingSubs = nextMap[existingKey] || [];
        if (!nextMap[existingKey]) {
          nextMap[existingKey] = sTrim ? [sTrim] : [];
          changed = true;
        } else if (
          sTrim &&
          !existingSubs.some((s) => s.trim().toLowerCase() === sTrim.toLowerCase())
        ) {
          nextMap[existingKey] = [...existingSubs, sTrim].sort((a, b) => a.localeCompare(b));
          changed = true;
        }
      }
      if (!changed) return prev;
      ExamStore.saveKnowledgeCoursesMap(nextMap);
      return nextMap;
    });
  }, []);

  const handleSaveKnowledgeCourses = (nextMap: KnowledgeCoursesMap) => {
    setKnowledgeCourses(nextMap);
    ExamStore.saveKnowledgeCoursesMap(nextMap);
  };

  const handleSaveStudyNote = (note: StudyNoteRecord) => {
    const idx = studyNotes.findIndex((n) => n.id === note.id);
    const next = idx >= 0 ? studyNotes.map((n, i) => (i === idx ? note : n)) : [note, ...studyNotes];
    setStudyNotes(next);
    ExamStore.saveStudyNotes(next);
    ensureCourseRegisteredForNotes([note]);
    onSavedStudyNoteClose();
    showToast(`Saved Study Note "${note.title}"`);
  };

  const handleSaveStudyNotesBatch = (nextNotes: StudyNoteRecord[], toastMsg?: string) => {
    setStudyNotes(nextNotes);
    ExamStore.saveStudyNotes(nextNotes);
    ensureCourseRegisteredForNotes(nextNotes);
    if (toastMsg) showToast(toastMsg);
  };

  const handleDeleteStudyNote = (noteId: string) => {
    const next = studyNotes.filter((n) => n.id !== noteId);
    setStudyNotes(next);
    ExamStore.saveStudyNotes(next);
    showToast('Study note removed');
  };

  const vocabActions = useVocabActions({
    vocabDecks,
    setVocabDecks,
    vocabFolders,
    setVocabFolders,
    vocabEntryFolderLinks,
    setVocabEntryFolderLinks,
    vocabCategorizationExclusions,
    setVocabCategorizationExclusions,
    approvedCategorizationRecheckIds,
    setApprovedCategorizationRecheckIds,
    setVocabSrs,
    showToast,
  });

  const handleChangeEnglishVariant = (vr: string) => {
    setEnglishVariant(vr);
    ExamStore.saveEnglishVariant(vr);
    showToast(`Default English variant set to ${vr}`);
  };

  const handleSaveWotdStates = (next: Record<string, LanguageWordOfTheDayState>) => {
    setWotdStates(next);
    ExamStore.saveWotdStates(next);
  };

  const handleSaveRecentVocabLookups = (
    next: Record<string, RecentVocabularyLookupItem[]>
  ) => {
    setRecentVocabLookups(next);
    ExamStore.saveRecentVocabLookups(next);
  };

  const handleSavePromptPresets = (next: PromptPreset[]) => {
    setPromptPresets(next);
    ExamStore.savePromptPresets(next);
  };

  const handleSaveDictationConfig = (cfg: DictationConfig) => {
    setDictationConfig(cfg);
    ExamStore.saveDictationConfig(cfg);
  };

  // Phase 5 Handlers & Workspace Snapshot State
  const handleSaveTodos = (next: StudyTodoItem[]) => {
    setStudyTodos(next);
    ExamStore.saveStudyTodos(next);
  };

  const handleSavePomodoroConfig = (cfg: PomodoroConfig) => {
    setPomodoroConfig(cfg);
    ExamStore.savePomodoroConfig(cfg);
  };

  const handleRecordStudySeconds = (seconds: number) => {
    const next = ExamStore.recordStudyTimeSeconds(seconds);
    setDailyAnalytics(next);
  };

  const handleSaveBrainLabStats = (next: BrainLabStats) => {
    setBrainLabStats(next);
    ExamStore.saveBrainLabStats(next);
  };

  const handleSaveBrainLabSettings = (next: BrainLabSettings) => {
    setBrainLabSettings(next);
    ExamStore.saveBrainLabSettings(next);
  };

  const workspaceBackupState: WorkspaceBackupState = useMemo(
    () => ({
      papers,
      folders,
      attempts,
      activeSessions: ExamStore.getAllActiveSessions(),
      countdowns,
      studyNotes,
      knowledgeCourses,
      vocabDecks,
      vocabFolders,
      vocabEntryFolderLinks,
      vocabCategorizationExclusions,
      vocabSrs,
      englishVariant,
      headwordInbox,
      dismissedHeadwords,
      wotdStates,
      promptPresets,
      dictationConfig,
      studyTodos,
      pomodoroConfig,
      dailyAnalytics,
      brainLabStats,
      brainLabSettings,
      dismissedTips,
      themeMode,
      colorPreset: preset,
      fontScaleMode,
    }),
    [
      papers,
      folders,
      attempts,
      countdowns,
      studyNotes,
      knowledgeCourses,
      vocabDecks,
      vocabFolders,
      vocabEntryFolderLinks,
      vocabCategorizationExclusions,
      vocabSrs,
      englishVariant,
      headwordInbox,
      dismissedHeadwords,
      wotdStates,
      promptPresets,
      dictationConfig,
      studyTodos,
      pomodoroConfig,
      dailyAnalytics,
      brainLabStats,
      brainLabSettings,
      dismissedTips,
      themeMode,
      preset,
      fontScaleMode,
    ]
  );

  const handleChangeAutoBackupSchedule = (schedule: AutoBackupSchedule) => {
    setAutoBackupSchedule(schedule);
    ExamStore.saveAutoBackupSchedule(schedule);
    const labelMap: Record<AutoBackupSchedule, string> = {
      OFF: 'Manual Only',
      ON_CHANGE: 'On Workspace Change',
      EVERY_6H: 'Every 6 Hours',
      DAILY: 'Daily Backup',
    };
    showToast(`Auto-backup schedule set to ${labelMap[schedule]}`);
  };

  useAutoBackupGuard({
    autoBackupSchedule,
    lastAutoBackupAt,
    workspaceBackupState,
    onUpdateVaultSnapshots: setVaultSnapshots,
    onUpdateLastAutoBackupAt: setLastAutoBackupAt,
  });

  const handleCreateSnapshot = async (
    label: string,
    kind: 'manual' | 'pre_restore',
    rawJson: string
  ) => {
    let manifest: BackupManifest;
    try {
      const parsed = JSON.parse(rawJson) as { manifest?: BackupManifest };
      manifest =
        parsed.manifest ||
        buildVaultArchive(workspaceBackupState, 'ExamSet Browser Vault').document.manifest;
    } catch {
      manifest = buildVaultArchive(workspaceBackupState, 'ExamSet Browser Vault').document.manifest;
    }
    const snap: VaultSnapshotRecord = {
      id: `snap-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      label,
      kind,
      createdAt: Date.now(),
      manifest,
      rawJson,
      sizeBytes: rawJson.length,
    };
    const next = await ExamStore.addVaultSnapshotWithBlob(snap);
    setVaultSnapshots(next);
  };

  const handleDeleteSnapshot = async (snapshotId: string) => {
    const next = await ExamStore.deleteVaultSnapshotWithBlob(snapshotId);
    setVaultSnapshots(next);
    showToast('Deleted local vault snapshot');
  };

  const handleExecuteRestore = async (preview: RestorePreview, mode: RestoreMode) => {
    if (mode === 'FULL_REPLACE') {
      try {
        const preArchive = buildVaultArchive(workspaceBackupState, 'Pre-Replace Safety Guard');
        await handleCreateSnapshot('Auto Guard (Pre-Replace)', 'pre_restore', preArchive.rawJson);
      } catch (err) {
        showToast(
          err instanceof Error
            ? `Pre-restore snapshot skipped: ${err.message}`
            : 'Pre-restore snapshot skipped due to storage limit.'
        );
      }
    }

    const merged = applyVaultRestoreToState(
      workspaceBackupState,
      preview,
      mode,
      DEFAULT_ROOT_FOLDER
    );

    const safePapers = merged.papers;
    setPapers(safePapers);
    ExamStore.savePapers(safePapers);

    const activeMatch =
      (currentPaper ? safePapers.find((p) => p.metadata.id === currentPaper.metadata.id) : null) ||
      safePapers[0] ||
      null;
    setCurrentPaper(activeMatch);
    ExamStore.setActivePaper(activeMatch);

    setFolders(merged.folders);
    ExamStore.saveFolders(merged.folders);

    setAttempts(merged.attempts);
    ExamStore.saveAttempts(merged.attempts);
    ExamStore.saveAllActiveSessions(merged.activeSessions || {});

    setCountdowns(merged.countdowns);
    ExamStore.saveCountdowns(merged.countdowns);

    setStudyNotes(merged.studyNotes);
    ExamStore.saveStudyNotes(merged.studyNotes);

    const restoredCourses = merged.knowledgeCourses || {};
    setKnowledgeCourses(restoredCourses);
    ExamStore.saveKnowledgeCoursesMap(restoredCourses);

    const restoredVocabMigration = VocabularyCategorizationEngine.migrateSubChildFoldersToTags({
      decks: merged.vocabDecks,
      folders: merged.vocabFolders || [],
      links: merged.vocabEntryFolderLinks || [],
    });
    const nextVocabDecks = restoredVocabMigration.updatedDecks;
    const nextVocabFolders = restoredVocabMigration.updatedFolders;
    const nextVocabLinks = restoredVocabMigration.updatedLinks;
    const nextVocabExclusions = merged.vocabCategorizationExclusions || [];
    setVocabDecks(nextVocabDecks);
    setVocabFolders(nextVocabFolders);
    setVocabEntryFolderLinks(nextVocabLinks);
    setVocabCategorizationExclusions(nextVocabExclusions);
    setApprovedCategorizationRecheckIds(new Set());
    setVocabSrs(merged.vocabSrs);
    ExamStore.replaceVocabSnapshot(
      nextVocabDecks,
      nextVocabFolders,
      nextVocabLinks,
      merged.vocabSrs,
      nextVocabExclusions
    );

    setEnglishVariant(merged.englishVariant);
    ExamStore.saveEnglishVariant(merged.englishVariant);

    setHeadwordInbox(merged.headwordInbox);
    ExamStore.saveHeadwordInbox(merged.headwordInbox);

    setDismissedHeadwords(merged.dismissedHeadwords);
    ExamStore.saveDismissedHeadwords(merged.dismissedHeadwords);

    setWotdStates(merged.wotdStates);
    ExamStore.saveWotdStates(merged.wotdStates);

    setPromptPresets(merged.promptPresets);
    ExamStore.savePromptPresets(merged.promptPresets);

    setDictationConfig(merged.dictationConfig);
    ExamStore.saveDictationConfig(merged.dictationConfig);

    setStudyTodos(merged.studyTodos);
    ExamStore.saveStudyTodos(merged.studyTodos);

    setPomodoroConfig(merged.pomodoroConfig);
    ExamStore.savePomodoroConfig(merged.pomodoroConfig);

    setDailyAnalytics(merged.dailyAnalytics);
    ExamStore.saveDailyAnalytics(merged.dailyAnalytics);

    setBrainLabStats(merged.brainLabStats);
    ExamStore.saveBrainLabStats(merged.brainLabStats);

    setBrainLabSettings(merged.brainLabSettings);
    ExamStore.saveBrainLabSettings(merged.brainLabSettings);

    setDismissedTips(merged.dismissedTips);
    ExamStore.saveDismissedTips(merged.dismissedTips);

    if (mode === 'FULL_REPLACE') {
      setThemeMode(merged.themeMode);
      setPreset(merged.colorPreset);
      setFontScaleMode(merged.fontScaleMode);
    }

    showToast(
      mode === 'SMART_MERGE'
        ? `Smart Merged "${preview.sourceLabel}" cleanly`
        : `Clean Replaced library with "${preview.sourceLabel}"`
    );
  };

  const handleJumpToSuggestion = (sugg: StudyDueSuggestion) => {
    if (sugg.category === 'PAUSED_TEST' && sugg.paperId) {
      const target = papers.find((p) => p.metadata.id === sugg.paperId);
      if (target) {
        setCurrentPaper(target);
        navigateTab('student_portal');
      }
    } else if (sugg.category === 'FLASHCARDS') {
      if (sugg.noteId) {
        onOpenKnowledgeNote(sugg.noteId);
      } else {
        navigateTab('knowledge_studio');
      }
    } else if (sugg.category === 'VOCABULARY') {
      navigateTab('vocabulary_hub');
    } else if (sugg.category === 'HEADWORD_INBOX') {
      navigateTab('vocabulary_hub');
      onOpenHeadwordInboxModal();
    }
  };

  const handleJumpToTodoLink = (todo: StudyTodoItem) => {
    if (todo.linkedType === 'PAPER' && todo.linkedPaperId) {
      const p = papers.find((x) => x.metadata.id === todo.linkedPaperId);
      if (p) {
        setCurrentPaper(p);
        navigateTab('student_portal');
      }
    } else if (todo.linkedType === 'NOTE') {
      if (todo.linkedNoteId) {
        onOpenKnowledgeNote(todo.linkedNoteId);
      } else {
        navigateTab('knowledge_studio');
      }
    } else if (todo.linkedType === 'VOCAB_DECK') {
      navigateTab('vocabulary_hub');
    }
  };

  const handleSaveDashboardPrefs = (nextPrefs: DashboardPreferences) => {
    setDashboardPrefs(nextPrefs);
    ExamStore.saveDashboardPreferences(nextPrefs);
  };

  const handleResetDashboardPrefs = () => {
    const reset = ExamStore.resetDashboardPreferences();
    setDashboardPrefs(reset);
  };

  const handleSaveHeadwordInbox = (items: HeadwordQueueItem[]) => {
    setHeadwordInbox(items);
    ExamStore.saveHeadwordInbox(items);
  };

  const handleDismissHeadwordKey = (compositeKey: string, itemId: string) => {
    const nextInbox = headwordInbox.filter((x) => x.id !== itemId);
    const nextDismissed = Array.from(new Set([...dismissedHeadwords, compositeKey]));
    setHeadwordInbox(nextInbox);
    setDismissedHeadwords(nextDismissed);
    ExamStore.saveHeadwordInbox(nextInbox);
    ExamStore.saveDismissedHeadwords(nextDismissed);
  };

  const handleUpdateAuditedVocabDeck = (updated: VocabularyDeck) => {
    const next = vocabDecks.map((d) => (d.id === updated.id ? updated : d));
    vocabActions.handleUpdateVocabDecks(next);
    onUpdateAuditedVocabDeckModal(updated);
    showToast(`Updated audited deck "${updated.title}"`);
  };

  const totalVocabWords = useMemo(
    () => vocabDecks.reduce((sum, d) => sum + d.entries.length, 0),
    [vocabDecks]
  );

  const openTodoCount = useMemo(
    () => studyTodos.filter((t) => !t.isCompleted).length,
    [studyTodos]
  );

  return {
    papers,
    currentPaper,
    folders,
    countdowns,
    defaultCountdownLeadMinutes,
    activeCountdownAlert,
    dismissCountdownAlert,
    handleSnoozeCountdownAlert,
    attempts,
    studyNotes,
    knowledgeCourses,
    vocabDecks,
    vocabFolders,
    vocabEntryFolderLinks,
    vocabSrs,
    vocabCategorizationExclusions,
    approvedCategorizationRecheckIds,
    englishVariant,
    headwordInbox,
    dismissedHeadwords,
    wotdStates,
    recentVocabLookups,
    promptPresets,
    dictationConfig,
    studyTodos,
    pomodoroConfig,
    dailyAnalytics,
    brainLabSettings,
    brainLabStats,
    dashboardPrefs,
    vaultSnapshots,
    autoBackupSchedule,
    lastAutoBackupAt,
    workspaceBackupState,
    vocabActions,
    totalVocabWords,
    openTodoCount,
    handleSavePaper,
    handleSelectPaper,
    handleCreatePaper,
    handleBatchImport,
    handleCreateFolder,
    handleDeleteFolder,
    handleMovePapersToFolder,
    handleDeletePapers,
    handleTogglePaperCompleted,
    handleSaveDefaultCountdownLeadMinutes,
    handleSaveCountdowns,
    handleSaveAttempt,
    handleDeleteAttempt,
    handleSaveKnowledgeCourses,
    handleSaveStudyNote,
    handleSaveStudyNotesBatch,
    handleDeleteStudyNote,
    handleChangeEnglishVariant,
    handleSaveWotdStates,
    handleSaveRecentVocabLookups,
    handleSavePromptPresets,
    handleSaveDictationConfig,
    handleSaveTodos,
    handleSavePomodoroConfig,
    handleRecordStudySeconds,
    handleSaveBrainLabStats,
    handleSaveBrainLabSettings,
    handleChangeAutoBackupSchedule,
    handleCreateSnapshot,
    handleDeleteSnapshot,
    handleExecuteRestore,
    handleJumpToSuggestion,
    handleJumpToTodoLink,
    handleSaveDashboardPrefs,
    handleResetDashboardPrefs,
    handleSaveHeadwordInbox,
    handleDismissHeadwordKey,
    handleUpdateAuditedVocabDeck,
  };
}
