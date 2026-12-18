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
  VocabMeaningDisplayMode,
  VocabularyCategorizationExclusion,
  VocabularyDeck,
  VocabularyEntryFolderLink,
  VocabularyFolder,
} from '../types/phase4';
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
import { type WorkspaceBackupState } from '../utils/vaultArchiveEngine';
import { formatLeadDuration } from '../utils/countdownAlertEngine';
import { type ActiveTab } from '../types/navigation';
import { useAutoBackupGuard } from './useAutoBackupGuard';
import { useCountdownAlertMonitor } from './useCountdownAlertMonitor';
import { useVocabActions } from './useVocabActions';
import {
  createDefaultUpscProfileState,
  type ExamMode,
  type SecondThoughtEntry,
  type UpscPaperTarget,
  type UpscProfileState,
} from '../types/upsc';
import {
  type StoredAnnotationAsset,
  type StoredDocumentBlob,
} from '../data/studyDocsIdbStore';
import {
  detectAndValidateDocumentSignature,
  type StudyDocumentRecord,
} from '../types/studyDocs';
import { sanitizeCanvasAssetFileName } from '../utils/canvasAssetUtils';

export interface PendingPortalLaunchConfig {
  paperId: string;
  timed: boolean;
  durationMinutes: number;
  shuffleOptions: boolean;
  triggeredAt: number;
}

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
    preset,
    fontScaleMode,
    appearance,
    profileOverrides,
    restoreAppearanceState,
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
  const [vocabMeaningModes, setVocabMeaningModes] = useState<
    Record<string, VocabMeaningDisplayMode>
  >(() => ExamStore.loadVocabMeaningDisplayModes());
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
  const [examMode, setExamMode] = useState<ExamMode>(() => ExamStore.loadExamMode());
  const [upscProfileState, setUpscProfileState] = useState<UpscProfileState>(() =>
    ExamStore.loadUpscProfileState()
  );
  const [studyDocuments, setStudyDocuments] = useState<StudyDocumentRecord[]>([]);
  const [pendingPortalLaunch, setPendingPortalLaunch] = useState<PendingPortalLaunchConfig | null>(
    null
  );

  useEffect(() => {
    let active = true;
    void (async () => {
      try {
        const { StudyDocsIdbStore } = await import('../data/studyDocsIdbStoreAsync');
        if (!active) return;
        const docs = await StudyDocsIdbStore.listDocuments();
        if (active) setStudyDocuments(docs);
      } catch {
        // Ignore IDB list or chunk load failures
      }
    })();
    return () => {
      active = false;
    };
  }, []);

  const vocabIdbHydratedRef = useRef(false);
  useEffect(() => {
    let active = true;
    void (async () => {
      try {
        const hydrated = await ExamStore.hydrateVocabState();
        if (!active) return;
        vocabIdbHydratedRef.current = true;
        if (hydrated.fromIdb) {
          let updatedDecks = hydrated.decks;
          let updatedFolders = hydrated.folders;
          let updatedLinks = hydrated.links;
          let consolidatedFoldersCount = 0;
          try {
            const { VocabularyCategorizationEngine } = await import(
              '../utils/vocabularyCategorizationEngine'
            );
            if (!active) return;
            const subChildMigration =
              VocabularyCategorizationEngine.migrateSubChildFoldersToTags({
                decks: hydrated.decks,
                folders: hydrated.folders,
                links: hydrated.links,
              });
            updatedDecks = subChildMigration.updatedDecks;
            updatedFolders = subChildMigration.updatedFolders;
            updatedLinks = subChildMigration.updatedLinks;
            consolidatedFoldersCount = subChildMigration.consolidatedFoldersCount;
          } catch {
            if (!active) return;
          }
          setVocabDecks(updatedDecks);
          setVocabFolders(updatedFolders);
          setVocabEntryFolderLinks(updatedLinks);
          setVocabSrs(hydrated.srsByDeck);
          setVocabCategorizationExclusions(hydrated.categorizationExclusions);
          if (consolidatedFoldersCount > 0) {
            ExamStore.replaceVocabSnapshot(
              updatedDecks,
              updatedFolders,
              updatedLinks,
              hydrated.srsByDeck,
              hydrated.categorizationExclusions
            );
          }
        }
      } catch {
        // Ignore IDB vocab hydration failures cleanly
      }
    })();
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
        setUpscProfileState(hydrated.upscProfileState);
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
    let active = true;
    void (async () => {
      try {
        const { VocabularyCategorizationEngine } = await import(
          '../utils/vocabularyCategorizationEngine'
        );
        if (!active) return;
        const migration = VocabularyCategorizationEngine.migrateSubChildFoldersToTags({
          decks: vocabDecks,
          folders: vocabFolders,
          links: vocabEntryFolderLinks,
        });
        if (active && migration.consolidatedFoldersCount > 0) {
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
      } catch {
        // Ignore chunk load failure; sub-child migration stays safe
      }
    })();
    return () => {
      active = false;
    };
  }, [vocabFolders, vocabDecks, vocabEntryFolderLinks, vocabSrs, vocabCategorizationExclusions]);

  useEffect(() => {
    if (!workspaceIdbHydratedRef.current && currentPaper === null) {
      return;
    }
    ExamStore.setActivePaper(currentPaper);
  }, [currentPaper]);

  useEffect(() => {
    let cancelled = false;
    void (async () => {
      try {
        const { CloudSyncEngine } = await import('../utils/cloudSyncEngine');
        if (cancelled) return;
        const res = await CloudSyncEngine.handleOAuthCallbackIfPresent();
        if (!cancelled && res) {
          showToast(res.message);
          navigateTab('backup_vault', false);
        }
      } catch {
        // Ignore cloud sync chunk load or OAuth check failures on boot
      }
    })();
    return () => {
      cancelled = true;
    };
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

  const handleChangeVocabMeaningMode = (language: string, mode: VocabMeaningDisplayMode) => {
    const key = (language || '').trim().toLowerCase() || 'english';
    const next = { ...vocabMeaningModes, [key]: mode };
    setVocabMeaningModes(next);
    ExamStore.saveVocabMeaningDisplayModes(next);
    showToast('Dictionary meaning mode updated');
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

  const handleChangeExamMode = (mode: ExamMode) => {
    const safeMode: ExamMode = mode === 'UPSC_CSE' ? 'UPSC_CSE' : 'STANDARD';
    setExamMode(safeMode);
    ExamStore.saveExamMode(safeMode);
    showToast(
      safeMode === 'UPSC_CSE' ? 'Switched to UPSC CSE Mode' : 'Switched to Standard ExamSet Mode'
    );
  };

  const handleToggleExamMode = () => {
    handleChangeExamMode(examMode === 'UPSC_CSE' ? 'STANDARD' : 'UPSC_CSE');
  };

  const handleSaveUpscProfileState = (next: UpscProfileState) => {
    const normalized: UpscProfileState = {
      ...createDefaultUpscProfileState(),
      ...next,
      updatedAt: Date.now(),
    };
    setUpscProfileState(normalized);
    ExamStore.saveUpscProfileState(normalized);
  };

  const handleSaveWorkspaceModeSettings = (
    mode: ExamMode,
    targetYear: number,
    preferredPaper: UpscPaperTarget
  ) => {
    const safeMode: ExamMode = mode === 'UPSC_CSE' ? 'UPSC_CSE' : 'STANDARD';
    const clampedYear = Math.min(2040, Math.max(2024, Math.round(targetYear || 2026)));
    setExamMode(safeMode);
    ExamStore.saveExamMode(safeMode);
    const updatedProfile: UpscProfileState = {
      ...upscProfileState,
      targetYear: clampedYear,
      preferredPaper,
      updatedAt: Date.now(),
    };
    setUpscProfileState(updatedProfile);
    ExamStore.saveUpscProfileState(updatedProfile);
    showToast(
      safeMode === 'UPSC_CSE'
        ? `UPSC CSE Mode active • Target Prelims ${clampedYear}`
        : 'Standard ExamSet Mode active'
    );
  };

  const handleToggleUpscBookmark = (questionKey: string) => {
    if (!questionKey) return;
    const exists = upscProfileState.bookmarkedQuestionKeys.includes(questionKey);
    const nextKeys = exists
      ? upscProfileState.bookmarkedQuestionKeys.filter((k) => k !== questionKey)
      : [...upscProfileState.bookmarkedQuestionKeys, questionKey];
    handleSaveUpscProfileState({
      ...upscProfileState,
      bookmarkedQuestionKeys: nextKeys,
    });
    showToast(exists ? 'Removed from UPSC bookmarks' : 'Question bookmarked in UPSC Studio');
  };

  const handleToggleUpscMistakeResolved = (questionKey: string) => {
    if (!questionKey) return;
    const exists = upscProfileState.resolvedMistakeKeys.includes(questionKey);
    const nextKeys = exists
      ? upscProfileState.resolvedMistakeKeys.filter((k) => k !== questionKey)
      : [...upscProfileState.resolvedMistakeKeys, questionKey];
    handleSaveUpscProfileState({
      ...upscProfileState,
      resolvedMistakeKeys: nextKeys,
    });
    showToast(exists ? 'Returned to mistakes queue' : 'Marked as understood');
  };

  const handleRecordUpscSecondThoughts = useCallback(
    (attemptKey: string, entries: SecondThoughtEntry[]) => {
      if (!attemptKey || entries.length === 0) return;
      setUpscProfileState((prev) => {
        const next: UpscProfileState = {
          ...prev,
          secondThoughtsByAttemptKey: {
            ...(prev.secondThoughtsByAttemptKey || {}),
            [attemptKey]: entries,
          },
          updatedAt: Date.now(),
        };
        ExamStore.saveUpscProfileState(next);
        return next;
      });
    },
    []
  );

  const handleLaunchUpscCustomPaper = (
    paper: QuestionPaper,
    config: { timed: boolean; durationMinutes: number; shuffleOptions: boolean }
  ) => {
    const normalized = normalizePaperMetadata(paper);
    const nextList = ExamStore.upsertPaper(normalized);
    setPapers(nextList);
    setCurrentPaper(normalized);
    ExamStore.setActivePaper(normalized);
    setPendingPortalLaunch({
      paperId: normalized.metadata.id,
      timed: config.timed,
      durationMinutes: config.durationMinutes,
      shuffleOptions: config.shuffleOptions,
      triggeredAt: Date.now(),
    });
    navigateTab('student_portal');
    showToast(`Ready: "${normalized.metadata.title}" (${normalized.questions.length} Qs)`);
  };

  const consumePendingPortalLaunch = useCallback(() => {
    setPendingPortalLaunch(null);
  }, []);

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
      appearance,
      profileOverrides,
      examMode,
      upscProfileState,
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
      appearance,
      profileOverrides,
      examMode,
      upscProfileState,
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

  const preloadBackupAndRestoreEngines = async () => {
    try {
      await Promise.allSettled([
        import('../data/studyDocsIdbStoreAsync'),
        import('../utils/vocabularyCategorizationEngine'),
        import('../utils/vocabularyEngineAsync'),
      ]);
    } catch {
      // Failed optional preload must never interrupt backup or restore
    }
  };

  const handleCreateSnapshot = async (
    label: string,
    kind: 'manual' | 'pre_restore',
    rawJson: string
  ) => {
    await preloadBackupAndRestoreEngines();
    let manifest: BackupManifest;
    try {
      const parsed = JSON.parse(rawJson) as { manifest?: BackupManifest };
      if (parsed.manifest) {
        manifest = parsed.manifest;
      } else {
        const { buildVaultArchive } = await import('../utils/vaultArchiveEngine');
        manifest = buildVaultArchive(workspaceBackupState, 'ExamSet Browser Vault').document.manifest;
      }
    } catch {
      try {
        const { buildVaultArchive } = await import('../utils/vaultArchiveEngine');
        manifest = buildVaultArchive(workspaceBackupState, 'ExamSet Browser Vault').document.manifest;
      } catch {
        showToast('Unable to load backup archive engine. Please try again.');
        return;
      }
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
    await preloadBackupAndRestoreEngines();

    let archiveEngine: typeof import('../utils/vaultArchiveEngine');
    try {
      archiveEngine = await import('../utils/vaultArchiveEngine');
    } catch {
      showToast('Unable to load restore archive engine. Please try again.');
      return;
    }
    const { applyVaultRestoreToState, buildVaultArchive } = archiveEngine;

    let docsStoreMod: typeof import('../data/studyDocsIdbStoreAsync') | null = null;
    try {
      docsStoreMod = await import('../data/studyDocsIdbStoreAsync');
    } catch {
      docsStoreMod = null;
    }

    const existingDocs = docsStoreMod
      ? await docsStoreMod.StudyDocsIdbStore.listDocuments().catch(() => [])
      : [];
    const existingDocAnns = docsStoreMod
      ? await docsStoreMod.StudyDocsIdbStore.getAllAnnotations().catch(() => [])
      : [];
    const preRestoreState: WorkspaceBackupState = {
      ...workspaceBackupState,
      studyDocuments: existingDocs,
      studyDocAnnotations: existingDocAnns,
    };

    if (mode === 'FULL_REPLACE') {
      try {
        const preArchive = buildVaultArchive(preRestoreState, 'Pre-Replace Safety Guard');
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
      preRestoreState,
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

    let nextVocabDecks = merged.vocabDecks;
    let nextVocabFolders = merged.vocabFolders || [];
    let nextVocabLinks = merged.vocabEntryFolderLinks || [];
    try {
      const { VocabularyCategorizationEngine } = await import(
        '../utils/vocabularyCategorizationEngine'
      );
      const restoredVocabMigration = VocabularyCategorizationEngine.migrateSubChildFoldersToTags({
        decks: merged.vocabDecks,
        folders: merged.vocabFolders || [],
        links: merged.vocabEntryFolderLinks || [],
      });
      nextVocabDecks = restoredVocabMigration.updatedDecks;
      nextVocabFolders = restoredVocabMigration.updatedFolders;
      nextVocabLinks = restoredVocabMigration.updatedLinks;
    } catch {
      // Keep restored vocabulary snapshot intact even if categorization chunk fails to load
    }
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
      restoreAppearanceState({
        themeMode: merged.themeMode,
        preset: merged.colorPreset,
        fontScaleMode: merged.fontScaleMode,
        appearance: merged.appearance,
        profileOverrides: merged.profileOverrides,
      });
    } else if (merged.profileOverrides !== undefined) {
      restoreAppearanceState({
        themeMode,
        preset,
        fontScaleMode,
        appearance,
        profileOverrides: merged.profileOverrides,
      });
    }

    if (mode === 'FULL_REPLACE' && merged.examMode) {
      setExamMode(merged.examMode);
      ExamStore.saveExamMode(merged.examMode);
    }
    if (merged.upscProfileState) {
      setUpscProfileState(merged.upscProfileState);
      ExamStore.saveUpscProfileState(merged.upscProfileState);
    }

    // Restore Study Documents & Annotations safely into IndexedDB without leaving orphans
    try {
      if (docsStoreMod) {
        const { StudyDocsIdbStore, computeSha256Hex } = docsStoreMod;
        const incomingDocs = merged.studyDocuments || [];
        const incomingAnns = merged.studyDocAnnotations || [];
        if (preview.extractedDocBlobs) {
          const blobMap = new Map<string, StoredDocumentBlob>();
          const survivingDocs = [];
          for (const doc of incomingDocs) {
            const rawBin = preview.extractedDocBlobs[doc.storageRef];
            if (rawBin && rawBin.byteLength > 0) {
              const sig = detectAndValidateDocumentSignature(rawBin);
              if (!sig.valid || !sig.mimeType) continue;
              const sha = await computeSha256Hex(rawBin);
              if (doc.sha256Hash && sha.toLowerCase() !== doc.sha256Hash.toLowerCase()) continue;
              blobMap.set(doc.storageRef, {
                storageRef: doc.storageRef,
                mimeType: sig.mimeType,
                sha256Hash: sha,
                bytes: new Uint8Array(rawBin),
              });
              survivingDocs.push({ ...doc, sha256Hash: sha, mimeType: sig.mimeType });
            } else {
              const localBlob = await StudyDocsIdbStore.getDocumentBlob(doc.storageRef);
              if (localBlob) {
                blobMap.set(doc.storageRef, localBlob);
                survivingDocs.push(doc);
              }
            }
          }
          const survivingIds = new Set(survivingDocs.map((d) => d.id));
          const survivingAnns = incomingAnns.filter((a) => survivingIds.has(a.documentId));
          if (mode === 'FULL_REPLACE') {
            await StudyDocsIdbStore.replaceAllDocumentsForVault(
              survivingDocs,
              survivingAnns,
              blobMap
            );
            const restoredAssets: StoredAnnotationAsset[] = [];
            if (preview.extractedDocAssets) {
              for (const [rawRef, rawBin] of Object.entries(preview.extractedDocAssets)) {
                const cleanRef = sanitizeCanvasAssetFileName(rawRef);
                if (!cleanRef || !rawBin || rawBin.byteLength === 0) continue;
                const sig = detectAndValidateDocumentSignature(rawBin);
                if (
                  sig.valid &&
                  (sig.mimeType === 'image/png' ||
                    sig.mimeType === 'image/jpeg' ||
                    sig.mimeType === 'image/webp')
                ) {
                  restoredAssets.push({
                    assetRef: cleanRef,
                    mimeType: sig.mimeType,
                    bytes: new Uint8Array(rawBin),
                    widthPx: 0,
                    heightPx: 0,
                    createdAt: Date.now(),
                  });
                }
              }
            }
            await StudyDocsIdbStore.replaceAnnotationAssetsForVault(restoredAssets);
            await StudyDocsIdbStore.sweepOrphanAnnotationAssets();
          } else {
            for (const doc of survivingDocs) {
              await StudyDocsIdbStore.putDocumentWithBlob(doc, blobMap.get(doc.storageRef));
            }
            for (const ann of survivingAnns) {
              await StudyDocsIdbStore.upsertPageAnnotation(ann);
            }
            if (preview.extractedDocAssets) {
              const restoredAssets: StoredAnnotationAsset[] = [];
              for (const [rawRef, rawBin] of Object.entries(preview.extractedDocAssets)) {
                const cleanRef = sanitizeCanvasAssetFileName(rawRef);
                if (!cleanRef || !rawBin || rawBin.byteLength === 0) continue;
                const sig = detectAndValidateDocumentSignature(rawBin);
                if (
                  sig.valid &&
                  (sig.mimeType === 'image/png' ||
                    sig.mimeType === 'image/jpeg' ||
                    sig.mimeType === 'image/webp')
                ) {
                  restoredAssets.push({
                    assetRef: cleanRef,
                    mimeType: sig.mimeType,
                    bytes: new Uint8Array(rawBin),
                    widthPx: 0,
                    heightPx: 0,
                    createdAt: Date.now(),
                  });
                }
              }
              if (restoredAssets.length > 0) {
                await StudyDocsIdbStore.putAnnotationAssets(restoredAssets);
              }
            }
            await StudyDocsIdbStore.sweepOrphanAnnotationAssets();
          }
        } else if (incomingDocs.length > 0 || incomingAnns.length > 0) {
          // Metadata-only JSON vault: only attach annotations/metadata for docs whose binaries already exist in IDB
          const existingById = new Map(existingDocs.map((d) => [d.id, d]));
          const existingBySha = new Map(
            existingDocs.filter((d) => d.sha256Hash).map((d) => [d.sha256Hash, d])
          );
          const targetIdRemap = new Map<string, string>();
          for (const doc of incomingDocs) {
            const localMatch =
              existingById.get(doc.id) ??
              (doc.sha256Hash ? existingBySha.get(doc.sha256Hash) : undefined);
            if (localMatch) {
              targetIdRemap.set(doc.id, localMatch.id);
              await StudyDocsIdbStore.putDocumentWithBlob({
                ...doc,
                id: localMatch.id,
                storageRef: localMatch.storageRef,
                sha256Hash: localMatch.sha256Hash,
              });
            }
          }
          for (const ann of incomingAnns) {
            const resolvedId =
              targetIdRemap.get(ann.documentId) ??
              (existingById.has(ann.documentId) ? ann.documentId : undefined);
            if (resolvedId) {
              await StudyDocsIdbStore.upsertPageAnnotation({
                ...ann,
                id: `${resolvedId}:${ann.pageNumber}`,
                documentId: resolvedId,
              });
            }
          }
        }
        void StudyDocsIdbStore.listDocuments()
          .then((docs) => setStudyDocuments(docs))
          .catch(() => {});
      }
    } catch (docErr) {
      console.warn('StudyDocs restore partial error', docErr);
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
    const prevDeck = vocabDecks.find((d) => d.id === updated.id);
    const next = vocabDecks.map((d) => (d.id === updated.id ? updated : d));
    vocabActions.handleUpdateVocabDecks(next);
    onUpdateAuditedVocabDeckModal(updated);
    showToast(`Updated audited deck "${updated.title}"`);
    void (async () => {
      try {
        const { VocabularyEngine } = await import('../utils/vocabularyEngineAsync');
        const { nextWotdStates, nextRecentLookups } =
          VocabularyEngine.syncWotdAndRecentAfterDeckUpdate(
            prevDeck,
            updated,
            wotdStates,
            recentVocabLookups
          );
        if (nextWotdStates) handleSaveWotdStates(nextWotdStates);
        if (nextRecentLookups) handleSaveRecentVocabLookups(nextRecentLookups);
      } catch {
        // Non-blocking: audited deck already persisted above
      }
    })();
  };

  const totalVocabWords = useMemo(
    () => vocabDecks.reduce((sum, d) => sum + d.entries.length, 0),
    [vocabDecks]
  );

  const openTodoCount = useMemo(
    () => studyTodos.filter((t) => !t.isCompleted).length,
    [studyTodos]
  );

  const refreshStudyDocuments = useCallback(async () => {
    try {
      const { StudyDocsIdbStore } = await import('../data/studyDocsIdbStoreAsync');
      const docs = await StudyDocsIdbStore.listDocuments();
      setStudyDocuments(docs);
    } catch {
      // ignore chunk load or idb read failure
    }
  }, []);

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
    vocabMeaningModes,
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
    examMode,
    upscProfileState,
    studyDocuments,
    refreshStudyDocuments,
    pendingPortalLaunch,
    consumePendingPortalLaunch,
    vocabActions,
    totalVocabWords,
    openTodoCount,
    handleChangeExamMode,
    handleToggleExamMode,
    handleSaveUpscProfileState,
    handleSaveWorkspaceModeSettings,
    handleToggleUpscBookmark,
    handleToggleUpscMistakeResolved,
    handleRecordUpscSecondThoughts,
    handleLaunchUpscCustomPaper,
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
    handleChangeVocabMeaningMode,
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
