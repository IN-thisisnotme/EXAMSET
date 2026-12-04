import React, { Suspense, useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react';
import {
  Archive,
  Bell,
  BookMarked,
  Brain,
  CalendarCheck,
  CheckCircle2,
  Eye,
  FileText,
  Folder,
  Globe,
  Mic,
  Printer,
  Share2,
  Sparkles,
} from 'lucide-react';
import {
  AttemptRecord,
  ExamCountdownTarget,
  FolderItem,
  QuestionPaper,
} from './types/exam';
import {
  DictationConfig,
  FlashcardSrsState,
  HeadwordQueueItem,
  KnowledgeCollectionType,
  KnowledgeCoursesMap,
  LanguageWordOfTheDayState,
  PromptPreset,
  StudyNoteRecord,
  VocabularyCategorizationExclusion,
  VocabularyDeck,
  VocabularyEntryFolderLink,
  VocabularyFolder,
} from './types/phase4';
import { VocabularyCategorizationEngine } from './utils/vocabularyCategorizationEngine';
import {
  type AutoBackupSchedule,
  type BackupManifest,
  type BrainLabSettings,
  type BrainLabStats,
  type DailyStudyAnalytics,
  type GuideDestination,
  type PomodoroConfig,
  type RestoreMode,
  type RestorePreview,
  type StudyTodoItem,
  type StudyDueSuggestion,
  type VaultSnapshotRecord,
} from './types/phase5';
import { ThemeProvider, useTheme } from './theme/ThemeProvider';
import {
  DEFAULT_ROOT_FOLDER,
  type DashboardPreferences,
  ExamStore,
  normalizePaperMetadata,
} from './data/examStore';
// [DEPRECATED 2026-11-28] Reason: Web starts with a clean empty workspace matching Android without auto-seeding starter notes or vocab decks. Restore if: Starter seed packs are ever explicitly re-enabled.
// import { STARTER_STUDY_NOTES, STARTER_VOCAB_DECKS } from './data/phase4Seeds';
import { applyVaultRestoreToState, buildVaultArchive, type WorkspaceBackupState } from './utils/vaultArchiveEngine';
import { CloudSyncEngine } from './utils/cloudSyncEngine';
import { formatLeadDuration } from './utils/countdownAlertEngine';
import { useRouteScrollMemory } from './hooks/useRouteScrollMemory';
import {
  markRouteBack,
  markRouteForward,
  markRouteTabRestore,
} from './utils/routeScrollMemory';
import { type ActiveTab } from './types/navigation';
import { useAutoBackupGuard } from './hooks/useAutoBackupGuard';
import { useCountdownAlertMonitor } from './hooks/useCountdownAlertMonitor';
import { useVocabActions } from './hooks/useVocabActions';
import {
  AppTopHeader,
  DesktopNavigationRail,
  MobileBottomNav,
  type NavItemConfig,
} from './components/AppNavigationChrome';
import { AppModalsHost } from './components/AppModalsHost';

export type { ActiveTab } from './types/navigation';
export { DEFAULT_PAPER } from './data/defaultPaper';

const CreatorTab = React.lazy(() => import('./components/tabs/CreatorTab'));
const MasterViewTab = React.lazy(() => import('./components/tabs/MasterViewTab'));
const PrintGeneratorTab = React.lazy(() => import('./components/tabs/PrintGeneratorTab'));
const StudentPortalTab = React.lazy(() => import('./components/tabs/StudentPortalTab'));
const FolderManagerTab = React.lazy(() => import('./components/tabs/FolderManagerTab'));
const KnowledgeStudioTab = React.lazy(() => import('./components/tabs/KnowledgeStudioTab'));
const NotebookDictationTab = React.lazy(() => import('./components/tabs/NotebookDictationTab'));
const VocabularyHubTab = React.lazy(() => import('./components/tabs/VocabularyHubTab'));
const PromptGeneratorTab = React.lazy(() => import('./components/tabs/PromptGeneratorTab'));
const ShareSystemTab = React.lazy(() => import('./components/tabs/ShareSystemTab'));
const StudyPlannerTab = React.lazy(() => import('./components/tabs/StudyPlannerTab'));
const BrainLabTab = React.lazy(() => import('./components/tabs/BrainLabTab'));
const BackupVaultTab = React.lazy(() => import('./components/tabs/BackupVaultTab'));

const SIMPLE_SCROLL_TABS = new Set<ActiveTab>([
  'creator',
  'print',
  'dictation',
  'prompt_generator',
  'study_planner',
  'brain_lab',
  'backup_vault',
  'share',
]);

const TabMountNotifier: React.FC<{
  tab: ActiveTab;
  onMounted: (tab: ActiveTab) => void;
}> = ({ tab, onMounted }) => {
  useLayoutEffect(() => {
    onMounted(tab);
  }, [tab, onMounted]);
  return null;
};

interface WorkspaceErrorBoundaryProps {
  resetKey: string;
  onRecoverToVault: () => void;
  children: React.ReactNode;
}

interface WorkspaceErrorBoundaryState {
  hasError: boolean;
  errorMessage: string;
}

class WorkspaceErrorBoundary extends React.Component<
  WorkspaceErrorBoundaryProps,
  WorkspaceErrorBoundaryState
> {
  constructor(props: WorkspaceErrorBoundaryProps) {
    super(props);
    this.state = { hasError: false, errorMessage: '' };
  }

  static getDerivedStateFromError(error: Error): WorkspaceErrorBoundaryState {
    return {
      hasError: true,
      errorMessage: error?.message || 'Unexpected workspace rendering error',
    };
  }

  componentDidUpdate(prevProps: WorkspaceErrorBoundaryProps) {
    if (prevProps.resetKey !== this.props.resetKey && this.state.hasError) {
      this.setState({ hasError: false, errorMessage: '' });
    }
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="p-6 rounded-xl border border-red-300 bg-red-50/70 text-slate-900 space-y-3">
          <div className="text-sm font-black text-red-700">
            Workspace Module Recovery
          </div>
          <p className="text-xs text-slate-700 break-words">
            {this.state.errorMessage}
          </p>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => this.setState({ hasError: false, errorMessage: '' })}
              className="min-h-[44px] px-4 py-2 rounded-lg bg-slate-900 text-white text-xs font-bold"
            >
              Retry View
            </button>
            <button
              type="button"
              onClick={() => {
                this.setState({ hasError: false, errorMessage: '' });
                this.props.onRecoverToVault();
              }}
              className="min-h-[44px] px-4 py-2 rounded-lg border border-slate-300 bg-white text-slate-900 text-xs font-bold"
            >
              Open Backup Vault
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}

const ExamSetWorkspace: React.FC = () => {
  const {
    themeMode,
    setThemeMode,
    preset,
    setPreset,
    fontScaleMode,
    setFontScaleMode,
    colors,
    tokens,
    appearance,
    adaptiveMetrics,
  } = useTheme();
  const [activeTab, setActiveTab] = useState<ActiveTab>('creator');
  const [tabHistory, setTabHistory] = useState<ActiveTab[]>([]);
  const [tabHasSubBack, setTabHasSubBack] = useState<boolean>(false);
  const tabBackHandlerRef = useRef<(() => boolean) | null>(null);
  const studyNoteRequestCloseRef = useRef<(() => void) | null>(null);
  const hasPushedTrapRef = useRef<boolean>(false);

  const registerTabBackHandler = useCallback((handler: (() => boolean) | null) => {
    tabBackHandlerRef.current = handler;
    setTabHasSubBack(Boolean(handler));
  }, []);

  const registerStudyNoteCloseRequest = useCallback((fn: (() => void) | null) => {
    studyNoteRequestCloseRef.current = fn;
  }, []);

  const [loadedTabs, setLoadedTabs] = useState<Set<ActiveTab>>(() => new Set(['creator']));
  const markTabLoaded = useCallback((tab: ActiveTab) => {
    setLoadedTabs((prev) => {
      if (prev.has(tab)) return prev;
      const next = new Set(prev);
      next.add(tab);
      return next;
    });
  }, []);

  useRouteScrollMemory({
    routeKey: `tab:${activeTab}`,
    enabled: SIMPLE_SCROLL_TABS.has(activeTab),
    contentReady: !SIMPLE_SCROLL_TABS.has(activeTab) || loadedTabs.has(activeTab),
  });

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
  const [requestedStudyNoteId, setRequestedStudyNoteId] = useState<string | null>(null);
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
  const [promptPresets, setPromptPresets] = useState<PromptPreset[]>(() =>
    ExamStore.loadPromptPresets()
  );
  const [dictationConfig, setDictationConfig] = useState<DictationConfig>(() =>
    ExamStore.loadDictationConfig()
  );
  const [dictationTargetNoteId, setDictationTargetNoteId] = useState<string | null>(null);

  const [notification, setNotification] = useState<string | null>(null);
  const [mobileMenuOpen, setMobileMenuOpen] = useState<boolean>(false);

  // Modal States
  const [showThemeModal, setShowThemeModal] = useState<boolean>(false);
  const [themeModalInitialTab, setThemeModalInitialTab] = useState<'THEMES' | 'STYLE'>('THEMES');
  // [DEPRECATED 2026-12-03] Reason: Unified font scaling into ThemePaletteModal(initialTab='STYLE'). Restore if: standalone FontScaleModal is re-enabled.
  // const [showFontModal, setShowFontModal] = useState<boolean>(false);
  const [showCreateModal, setShowCreateModal] = useState<boolean>(false);
  const [createDefaultFolderId, setCreateDefaultFolderId] = useState<string>('default');
  const [createInitialText, setCreateInitialText] = useState<string>('');
  const [showBatchImportModal, setShowBatchImportModal] = useState<boolean>(false);
  const [editingMetadataPaper, setEditingMetadataPaper] = useState<QuestionPaper | null>(null);
  const [showAuditModal, setShowAuditModal] = useState<boolean>(false);
  const [showCountdownsModal, setShowCountdownsModal] = useState<boolean>(false);

  // Phase 4 Modal States
  const [showStudyNoteModal, setShowStudyNoteModal] = useState<boolean>(false);
  const [editingStudyNote, setEditingStudyNote] = useState<StudyNoteRecord | null>(null);
  const [studyNotePrefill, setStudyNotePrefill] = useState<{
    collectionType?: KnowledgeCollectionType;
    course?: string;
    subject?: string;
    topic?: string;
  } | null>(null);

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
  const [railExpanded, setRailExpanded] = useState<boolean>(true);
  const [dismissedTips, setDismissedTips] = useState<string[]>(() => ExamStore.loadDismissedTips());
  const [showAppGuideModal, setShowAppGuideModal] = useState<boolean>(false);

  const [showVocabImportModal, setShowVocabImportModal] = useState<boolean>(false);
  const [vocabImportDefaultLang, setVocabImportDefaultLang] = useState<string>('English');
  const [auditVocabDeck, setAuditVocabDeck] = useState<VocabularyDeck | null>(null);
  const [showHeadwordInboxModal, setShowHeadwordInboxModal] = useState<boolean>(false);

  const showToast = useCallback((message: string) => {
    setNotification(message);
    setTimeout(() => {
      setNotification((cur) => (cur === message ? null : cur));
    }, 3200);
  }, []);

  const navigateTab = useCallback((nextTab: ActiveTab, pushHistory: boolean = true) => {
    setMobileMenuOpen(false);
    setActiveTab((prev) => {
      if (prev === nextTab) return prev;
      if (pushHistory) {
        setTabHistory((hist) => [...hist.slice(-19), prev]);
      }
      if (SIMPLE_SCROLL_TABS.has(nextTab)) {
        markRouteTabRestore(`tab:${nextTab}`);
      }
      return nextTab;
    });
  }, []);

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
    setShowCreateModal(false);
    setCreateInitialText('');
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
    setShowBatchImportModal(false);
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
    setShowStudyNoteModal(false);
    setEditingStudyNote(null);
    setStudyNotePrefill(null);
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
        markRouteForward(`knowledge:NOTE:${sugg.noteId}:READER`);
        setRequestedStudyNoteId(sugg.noteId);
      }
      navigateTab('knowledge_studio');
    } else if (sugg.category === 'VOCABULARY') {
      navigateTab('vocabulary_hub');
    } else if (sugg.category === 'HEADWORD_INBOX') {
      navigateTab('vocabulary_hub');
      setShowHeadwordInboxModal(true);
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
        markRouteForward(`knowledge:NOTE:${todo.linkedNoteId}:READER`);
        setRequestedStudyNoteId(todo.linkedNoteId);
      }
      navigateTab('knowledge_studio');
    } else if (todo.linkedType === 'VOCAB_DECK') {
      navigateTab('vocabulary_hub');
    }
  };

  const handleGuideNavigate = (dest: GuideDestination) => {
    switch (dest) {
      case 'CREATOR':
        navigateTab('creator');
        break;
      case 'MASTER_VIEW':
        navigateTab('master');
        break;
      case 'PRINT_OMR':
        navigateTab('print');
        break;
      case 'STUDENT_TEST':
        navigateTab('student_portal');
        break;
      case 'FOLDERS':
        navigateTab('folders');
        break;
      case 'KNOWLEDGE_STUDIO':
        navigateTab('knowledge_studio');
        break;
      case 'DICTATION_LAB':
        navigateTab('dictation');
        break;
      case 'VOCABULARY_HUB':
        navigateTab('vocabulary_hub');
        break;
      case 'HEADWORD_INBOX':
        navigateTab('vocabulary_hub');
        setShowHeadwordInboxModal(true);
        break;
      case 'AI_PROMPT_STUDIO':
        navigateTab('prompt_generator');
        break;
      case 'STUDY_PLANNER':
        navigateTab('study_planner');
        break;
      case 'BRAIN_LAB':
        navigateTab('brain_lab');
        break;
      case 'BACKUP_VAULT':
        navigateTab('backup_vault');
        break;
      case 'COUNTDOWNS':
        setShowCountdownsModal(true);
        break;
    }
  };

  const hasOpenGlobalModal = Boolean(
    showAppGuideModal ||
      showHeadwordInboxModal ||
      auditVocabDeck ||
      showVocabImportModal ||
      showStudyNoteModal ||
      showCountdownsModal ||
      showAuditModal ||
      editingMetadataPaper ||
      showBatchImportModal ||
      showCreateModal ||
      showThemeModal ||
      mobileMenuOpen
  );

  const canGoBackInApp = hasOpenGlobalModal || tabHasSubBack || tabHistory.length > 0;

  const closeTopGlobalModal = useCallback((): boolean => {
    if (showAppGuideModal) {
      setShowAppGuideModal(false);
      return true;
    }
    if (showHeadwordInboxModal) {
      setShowHeadwordInboxModal(false);
      return true;
    }
    if (auditVocabDeck) {
      setAuditVocabDeck(null);
      return true;
    }
    if (showVocabImportModal) {
      setShowVocabImportModal(false);
      return true;
    }
    if (showStudyNoteModal) {
      if (studyNoteRequestCloseRef.current) {
        studyNoteRequestCloseRef.current();
      } else {
        setShowStudyNoteModal(false);
        setEditingStudyNote(null);
        setStudyNotePrefill(null);
      }
      return true;
    }
    if (showCountdownsModal) {
      setShowCountdownsModal(false);
      return true;
    }
    if (showAuditModal) {
      setShowAuditModal(false);
      return true;
    }
    if (editingMetadataPaper) {
      setEditingMetadataPaper(null);
      return true;
    }
    if (showBatchImportModal) {
      setShowBatchImportModal(false);
      return true;
    }
    if (showCreateModal) {
      setShowCreateModal(false);
      setCreateInitialText('');
      return true;
    }
    if (showThemeModal) {
      setShowThemeModal(false);
      return true;
    }
    if (mobileMenuOpen) {
      setMobileMenuOpen(false);
      return true;
    }
    return false;
  }, [
    showAppGuideModal,
    showHeadwordInboxModal,
    auditVocabDeck,
    showVocabImportModal,
    showStudyNoteModal,
    showCountdownsModal,
    showAuditModal,
    editingMetadataPaper,
    showBatchImportModal,
    showCreateModal,
    showThemeModal,
    mobileMenuOpen,
  ]);

  const handleBackStep = useCallback(
    (allowTabPop: boolean = true): boolean => {
      if (closeTopGlobalModal()) return true;
      if (tabBackHandlerRef.current && tabBackHandlerRef.current()) {
        return true;
      }
      if (allowTabPop && tabHistory.length > 0) {
        const prevTab = tabHistory[tabHistory.length - 1];
        if (SIMPLE_SCROLL_TABS.has(prevTab)) {
          markRouteBack(`tab:${prevTab}`);
        }
        setTabHistory((hist) => hist.slice(0, -1));
        setActiveTab(prevTab);
        return true;
      }
      return false;
    },
    [closeTopGlobalModal, tabHistory]
  );

  const handleBackStepRef = useRef(handleBackStep);
  handleBackStepRef.current = handleBackStep;
  const canGoBackRef = useRef(canGoBackInApp);
  canGoBackRef.current = canGoBackInApp;

  useEffect(() => {
    if (typeof window === 'undefined') return;
    if (canGoBackInApp && !hasPushedTrapRef.current) {
      try {
        if (!window.location.search.includes('code=')) {
          window.history.pushState({ examsetTrap: true }, '');
          hasPushedTrapRef.current = true;
        }
      } catch {
        // Ignore restricted history API contexts
      }
    }
  }, [canGoBackInApp]);

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const onPopState = () => {
      hasPushedTrapRef.current = false;
      if (canGoBackRef.current) {
        handleBackStepRef.current(true);
      }
    };
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key !== 'Escape' || e.defaultPrevented) return;
      if (hasOpenGlobalModal || tabBackHandlerRef.current) {
        if (handleBackStepRef.current(false)) {
          e.preventDefault();
        }
      }
    };
    window.addEventListener('popstate', onPopState);
    window.addEventListener('keydown', onKeyDown);
    return () => {
      window.removeEventListener('popstate', onPopState);
      window.removeEventListener('keydown', onKeyDown);
    };
  }, [hasOpenGlobalModal]);

  const totalVocabWords = useMemo(
    () => vocabDecks.reduce((sum, d) => sum + d.entries.length, 0),
    [vocabDecks]
  );

  const openTodoCount = useMemo(
    () => studyTodos.filter((t) => !t.isCompleted).length,
    [studyTodos]
  );

  const navItems: NavItemConfig[] = useMemo(
    () => [
      { id: 'creator', label: 'Exam Workbench', shortLabel: 'Workbench', icon: <FileText className="w-4 h-4 flex-shrink-0" />, group: 'exam' },
      { id: 'master', label: 'Master View', shortLabel: 'Master', icon: <Eye className="w-4 h-4 flex-shrink-0" />, badge: currentPaper ? `${currentPaper.questions.length}` : undefined, group: 'exam' },
      { id: 'print', label: 'Print & OMR Studio', shortLabel: 'Print/OMR', icon: <Printer className="w-4 h-4 flex-shrink-0" />, group: 'exam' },
      { id: 'student_portal', label: 'Student Test Portal', shortLabel: 'Test', icon: <CheckCircle2 className="w-4 h-4 flex-shrink-0" />, group: 'exam' },
      { id: 'folders', label: 'Library & Folders', shortLabel: 'Library', icon: <Folder className="w-4 h-4 flex-shrink-0" />, badge: papers.length > 0 ? `${papers.length}` : undefined, group: 'exam' },
      { id: 'knowledge_studio', label: 'Knowledge Studio', shortLabel: 'Knowledge', icon: <BookMarked className="w-4 h-4 flex-shrink-0" />, badge: studyNotes.length > 0 ? `${studyNotes.length}` : undefined, group: 'study' },
      { id: 'dictation', label: 'Dictation Lab', shortLabel: 'Dictation', icon: <Mic className="w-4 h-4 flex-shrink-0" />, group: 'study' },
      { id: 'vocabulary_hub', label: 'Vocabulary Hub', shortLabel: 'Vocab', icon: <Globe className="w-4 h-4 flex-shrink-0" />, badge: totalVocabWords > 0 ? `${totalVocabWords}` : undefined, group: 'study' },
      { id: 'prompt_generator', label: 'AI Prompt Studio', shortLabel: 'Prompts', icon: <Sparkles className="w-4 h-4 flex-shrink-0" />, group: 'study' },
      { id: 'study_planner', label: 'Study Planner', shortLabel: 'Planner', icon: <CalendarCheck className="w-4 h-4 flex-shrink-0" />, badge: openTodoCount > 0 ? `${openTodoCount}` : undefined, group: 'focus' },
      { id: 'brain_lab', label: 'Brain & Calm Lab', shortLabel: 'Brain Lab', icon: <Brain className="w-4 h-4 flex-shrink-0" />, group: 'focus' },
      { id: 'backup_vault', label: 'Backup Vault', shortLabel: 'Vault', icon: <Archive className="w-4 h-4 flex-shrink-0" />, badge: vaultSnapshots.length > 0 ? `${vaultSnapshots.length}` : undefined, group: 'focus' },
      { id: 'share', label: 'Share & Export', shortLabel: 'Share', icon: <Share2 className="w-4 h-4 flex-shrink-0" />, group: 'focus' },
    ],
    [currentPaper, papers.length, studyNotes.length, totalVocabWords, openTodoCount, vaultSnapshots.length]
  );

  return (
    <div
      className="min-h-[100dvh] flex flex-col font-sans transition-colors duration-200 overflow-x-hidden"
      style={{ backgroundColor: colors.bg, color: colors.ink }}
    >
      {notification && (
        <div
          className="fixed bottom-20 md:bottom-5 right-3 sm:right-5 left-3 sm:left-auto z-50 flex items-center gap-2 px-4 py-2.5 rounded-xl shadow-2xl border max-w-md"
          style={{
            backgroundColor: colors.navyBanner,
            color: colors.navyBannerText,
            borderColor: colors.teal,
          }}
        >
          <Bell className="w-4 h-4 text-emerald-300 flex-shrink-0" />
          <span className="text-sm font-semibold truncate">{notification}</span>
        </div>
      )}

      <AppTopHeader
        currentPaper={currentPaper}
        activeTab={activeTab}
        navItems={navItems}
        canGoBackInApp={canGoBackInApp}
        railExpanded={railExpanded}
        mobileMenuOpen={mobileMenuOpen}
        onBackStep={() => handleBackStep(true)}
        onToggleRailExpanded={() => setRailExpanded((v) => !v)}
        onNavigateTab={navigateTab}
        onOpenAppGuide={() => setShowAppGuideModal(true)}
        onOpenThemeModal={() => {
          setThemeModalInitialTab('THEMES');
          setShowThemeModal(true);
        }}
        onOpenFontModal={() => {
          setThemeModalInitialTab('STYLE');
          setShowThemeModal(true);
        }}
        onOpenCountdowns={() => setShowCountdownsModal(true)}
        onToggleMobileMenu={() => setMobileMenuOpen((o) => !o)}
      />

      <div
        className={`flex-1 max-w-[1600px] w-full mx-auto flex gap-4 lg:gap-5 px-2.5 sm:px-5 lg:px-6 pt-3 sm:pt-5 ${
          appearance.navigationLayout === 'BOTTOM_BAR'
            ? 'pb-24'
            : appearance.navigationLayout === 'NAVIGATION_RAIL'
            ? 'pb-6'
            : 'pb-24 md:pb-6'
        }`}
      >
        <DesktopNavigationRail
          activeTab={activeTab}
          navItems={navItems}
          railExpanded={railExpanded}
          onNavigateTab={navigateTab}
          onOpenCountdowns={() => setShowCountdownsModal(true)}
        />

        <main className="flex-1 min-w-0 es-main-container">
          <section
            className="min-h-[calc(100dvh-10rem)] transition-colors min-w-0"
            style={{
              backgroundColor:
                tokens.cardStyle === 'TONAL' ? colors.surfaceVariant : colors.surface,
              borderColor: colors.border,
              borderStyle: 'solid',
              borderWidth: `${tokens.cardBorderWidthPx}px`,
              borderRadius: `${tokens.cardRadiusPx}px`,
              padding: 'var(--es-card-pad-y) var(--es-card-pad-x)',
              boxShadow: tokens.cardElevationLevel > 0 ? colors.cardShadow : 'none',
            }}
          >
            <WorkspaceErrorBoundary
              resetKey={`${activeTab}:${currentPaper?.metadata.id || 'none'}`}
              onRecoverToVault={() => navigateTab('backup_vault')}
            >
              <Suspense
                fallback={
                  <div className="py-12 text-center text-xs font-semibold" style={{ color: colors.muted }}>
                    Loading workspace module...
                  </div>
                }
              >
              {activeTab === 'creator' && (
                <CreatorTab
                  currentPaper={currentPaper}
                  onSavePaper={handleSavePaper}
                  onNavigateToMaster={() => navigateTab('master')}
                  onNavigateToStudentPortal={() => navigateTab('student_portal')}
                  onNavigateToPrint={() => navigateTab('print')}
                  onOpenCreateModal={() => {
                    setCreateDefaultFolderId(currentPaper?.metadata.folderId || 'default');
                    setCreateInitialText('');
                    setShowCreateModal(true);
                  }}
                  onOpenBatchImportModal={() => setShowBatchImportModal(true)}
                  onNavigateToVault={() => navigateTab('backup_vault')}
                  onOpenEditMetadata={() => currentPaper && setEditingMetadataPaper(currentPaper)}
                  onOpenAuditModal={() => currentPaper && setShowAuditModal(true)}
                />
              )}

              {activeTab === 'master' && (
                <MasterViewTab
                  currentPaper={currentPaper}
                  onUpdatePaper={handleSavePaper}
                  onOpenCreateModal={() => {
                    setCreateDefaultFolderId('default');
                    setCreateInitialText('');
                    setShowCreateModal(true);
                  }}
                  onOpenBatchImportModal={() => setShowBatchImportModal(true)}
                  onNavigateToVault={() => navigateTab('backup_vault')}
                  onOpenEditMetadata={() => currentPaper && setEditingMetadataPaper(currentPaper)}
                  onOpenAuditModal={() => currentPaper && setShowAuditModal(true)}
                  registerBackHandler={registerTabBackHandler}
                />
              )}

              {activeTab === 'print' && (
                <PrintGeneratorTab
                  currentPaper={currentPaper}
                  allPapers={papers}
                  onOpenCreateModal={() => {
                    setCreateDefaultFolderId('default');
                    setCreateInitialText('');
                    setShowCreateModal(true);
                  }}
                  onOpenBatchImportModal={() => setShowBatchImportModal(true)}
                  onNavigateToVault={() => navigateTab('backup_vault')}
                />
              )}

              {activeTab === 'student_portal' && (
                <StudentPortalTab
                  currentPaper={currentPaper}
                  attempts={attempts}
                  onSaveAttempt={handleSaveAttempt}
                  onDeleteAttempt={handleDeleteAttempt}
                  onOpenCreateModal={() => {
                    setCreateDefaultFolderId('default');
                    setCreateInitialText('');
                    setShowCreateModal(true);
                  }}
                  onOpenBatchImportModal={() => setShowBatchImportModal(true)}
                  onNavigateToVault={() => navigateTab('backup_vault')}
                  registerBackHandler={registerTabBackHandler}
                />
              )}

              {activeTab === 'folders' && (
                <FolderManagerTab
                  currentPaper={currentPaper}
                  papers={papers}
                  folders={folders}
                  countdowns={countdowns}
                  onSelectPaper={handleSelectPaper}
                  onNavigateToMaster={() => navigateTab('master')}
                  onNavigateToStudentPortal={() => navigateTab('student_portal')}
                  onOpenCreateModal={(folderId) => {
                    setCreateDefaultFolderId(folderId || 'default');
                    setCreateInitialText('');
                    setShowCreateModal(true);
                  }}
                  onOpenBatchImportModal={() => setShowBatchImportModal(true)}
                  onOpenEditMetadata={(paper) => setEditingMetadataPaper(paper)}
                  onOpenCountdownsModal={() => setShowCountdownsModal(true)}
                  onCreateFolder={handleCreateFolder}
                  onDeleteFolder={handleDeleteFolder}
                  onMovePapersToFolder={handleMovePapersToFolder}
                  onDeletePapers={handleDeletePapers}
                  onTogglePaperCompleted={handleTogglePaperCompleted}
                  studyNotes={studyNotes}
                  attempts={attempts}
                  dailyAnalytics={dailyAnalytics}
                  pomodoroConfig={pomodoroConfig}
                  totalVocabWords={totalVocabWords}
                  dashboardPrefs={dashboardPrefs}
                  onSaveDashboardPrefs={(nextPrefs) => {
                    setDashboardPrefs(nextPrefs);
                    ExamStore.saveDashboardPreferences(nextPrefs);
                  }}
                  onResetDashboardPrefs={() => {
                    const reset = ExamStore.resetDashboardPreferences();
                    setDashboardPrefs(reset);
                  }}
                  onNavigateTab={navigateTab}
                  onOpenKnowledgeNote={(noteId) => {
                    markRouteForward(`knowledge:NOTE:${noteId}:READER`);
                    setRequestedStudyNoteId(noteId);
                    navigateTab('knowledge_studio');
                  }}
                  registerBackHandler={registerTabBackHandler}
                />
              )}

              {activeTab === 'knowledge_studio' && (
                <KnowledgeStudioTab
                  notes={studyNotes}
                  papers={papers}
                  attempts={attempts}
                  folders={folders}
                  registeredCoursesMap={knowledgeCourses}
                  initialSelectedNoteId={requestedStudyNoteId}
                  onClearInitialSelectedNoteId={() => setRequestedStudyNoteId(null)}
                  onSaveCoursesMap={handleSaveKnowledgeCourses}
                  onSaveNote={handleSaveStudyNote}
                  onSaveNotesBatch={handleSaveStudyNotesBatch}
                  onDeleteNote={handleDeleteStudyNote}
                  onOpenEditor={(note, prefill) => {
                    setEditingStudyNote(note || null);
                    setStudyNotePrefill(prefill || null);
                    setShowStudyNoteModal(true);
                  }}
                  onSendNoteToDictation={(noteId) => {
                    setDictationTargetNoteId(noteId);
                    navigateTab('dictation');
                  }}
                  onNotify={showToast}
                  registerBackHandler={registerTabBackHandler}
                  onOpenThemeModal={() => {
                    setThemeModalInitialTab('STYLE');
                    setShowThemeModal(true);
                  }}
                  onOpenFontModal={() => {
                    setThemeModalInitialTab('STYLE');
                    setShowThemeModal(true);
                  }}
                />
              )}

              {activeTab === 'dictation' && (
                <NotebookDictationTab
                  studyNotes={studyNotes}
                  initialNoteId={dictationTargetNoteId}
                  dictationConfig={dictationConfig}
                  onSaveConfig={handleSaveDictationConfig}
                />
              )}

              {activeTab === 'vocabulary_hub' && (
                <VocabularyHubTab
                  decks={vocabDecks}
                  srsByDeck={vocabSrs}
                  vocabFolders={vocabFolders}
                  vocabEntryFolderLinks={vocabEntryFolderLinks}
                  categorizationExclusions={vocabCategorizationExclusions}
                  approvedRecheckEntryIds={approvedCategorizationRecheckIds}
                  englishVariant={englishVariant}
                  headwordInbox={headwordInbox}
                  wotdStates={wotdStates}
                  onChangeEnglishVariant={handleChangeEnglishVariant}
                  onUpdateDecks={vocabActions.handleUpdateVocabDecks}
                  onUpdateSrs={vocabActions.handleUpdateVocabSrs}
                  onUpsertFolderPath={vocabActions.handleUpsertVocabFolderPath}
                  onRenameFolder={vocabActions.handleRenameVocabFolder}
                  onDeleteFolder={vocabActions.handleDeleteVocabFolder}
                  onUnlinkEntryFromFolder={vocabActions.handleUnlinkEntryFromVocabFolder}
                  onAssignEntryToFolder={vocabActions.handleAssignEntryToFolder}
                  onUnlockCategorizationRecheck={vocabActions.handleUnlockCategorizationRecheck}
                  onConsumeCategorizationRecheck={vocabActions.handleConsumeCategorizationRecheck}
                  onApplyCategorizationPlan={vocabActions.handleApplyVocabCategorizationPlan}
                  onConsolidateSmallSubfolders={vocabActions.handleConsolidateSmallVocabSubfolders}
                  onRemoveEntryTag={vocabActions.handleRemoveVocabEntryTag}
                  onRemoveCategorizationExclusion={vocabActions.handleRemoveCategorizationExclusion}
                  onClearLanguageCategorizationExclusions={vocabActions.handleClearLanguageCategorizationExclusions}
                  onSaveWotdStates={handleSaveWotdStates}
                  onOpenImportModal={(lang) => {
                    setVocabImportDefaultLang(lang || 'English');
                    setShowVocabImportModal(true);
                  }}
                  onOpenHeadwordInbox={() => setShowHeadwordInboxModal(true)}
                  onOpenAuditModal={(deck) => setAuditVocabDeck(deck)}
                  registerBackHandler={registerTabBackHandler}
                />
              )}

              {activeTab === 'prompt_generator' && (
                <PromptGeneratorTab
                  presets={promptPresets}
                  onSavePresets={handleSavePromptPresets}
                  vocabDecks={vocabDecks}
                  folders={folders}
                  defaultEnglishVariant={englishVariant}
                  onNavigateToCreator={() => navigateTab('creator')}
                  onNavigateToKnowledge={() => navigateTab('knowledge_studio')}
                  onSendToCreator={(promptText) => {
                    setCreateDefaultFolderId(currentPaper?.metadata.folderId || 'default');
                    setCreateInitialText(promptText);
                    setShowCreateModal(true);
                  }}
                  onCreateStudyNoteFromPrompt={(collectionType, subject, topic) => {
                    setEditingStudyNote(null);
                    setStudyNotePrefill({ collectionType, subject, topic });
                    navigateTab('knowledge_studio');
                    setShowStudyNoteModal(true);
                  }}
                  onOpenVocabImport={() => {
                    navigateTab('vocabulary_hub');
                    setShowVocabImportModal(true);
                  }}
                  onOpenHeadwordInbox={() => {
                    navigateTab('vocabulary_hub');
                    setShowHeadwordInboxModal(true);
                  }}
                />
              )}

              {activeTab === 'study_planner' && (
                <StudyPlannerTab
                  papers={papers}
                  studyNotes={studyNotes}
                  vocabDecks={vocabDecks}
                  vocabSrs={vocabSrs}
                  headwordInbox={headwordInbox}
                  activeSessions={ExamStore.getAllActiveSessions()}
                  countdowns={countdowns}
                  todos={studyTodos}
                  pomodoroConfig={pomodoroConfig}
                  dailyAnalytics={dailyAnalytics}
                  onSaveTodos={handleSaveTodos}
                  onSavePomodoroConfig={handleSavePomodoroConfig}
                  onRecordFocusSeconds={handleRecordStudySeconds}
                  onOpenCountdownsModal={() => setShowCountdownsModal(true)}
                  onJumpToSuggestion={handleJumpToSuggestion}
                  onJumpToTodoLink={handleJumpToTodoLink}
                  onNotify={showToast}
                />
              )}

              {activeTab === 'brain_lab' && (
                <BrainLabTab
                  stats={brainLabStats}
                  settings={brainLabSettings}
                  onSaveStats={handleSaveBrainLabStats}
                  onSaveSettings={handleSaveBrainLabSettings}
                  onRecordStudySeconds={handleRecordStudySeconds}
                  onNotify={showToast}
                />
              )}

              {activeTab === 'backup_vault' && (
                <BackupVaultTab
                  workspaceState={workspaceBackupState}
                  snapshots={vaultSnapshots}
                  autoBackupSchedule={autoBackupSchedule}
                  lastAutoBackupAt={lastAutoBackupAt}
                  onChangeAutoBackupSchedule={handleChangeAutoBackupSchedule}
                  onCreateSnapshot={handleCreateSnapshot}
                  onDeleteSnapshot={handleDeleteSnapshot}
                  onExecuteRestore={handleExecuteRestore}
                  onImportPromptPresets={handleSavePromptPresets}
                  onNotify={showToast}
                />
              )}

              {activeTab === 'share' && (
                <ShareSystemTab
                  currentPaper={currentPaper}
                  allPapers={papers}
                  onImportPaper={(paper) => {
                    handleSavePaper(paper);
                    navigateTab('master');
                  }}
                  onImportPapers={handleBatchImport}
                  onOpenBatchImport={() => setShowBatchImportModal(true)}
                  onOpenCreateModal={() => {
                    setCreateDefaultFolderId('default');
                    setCreateInitialText('');
                    setShowCreateModal(true);
                  }}
                />
              )}
              <TabMountNotifier tab={activeTab} onMounted={markTabLoaded} />
            </Suspense>
            </WorkspaceErrorBoundary>
          </section>
        </main>
      </div>

      <MobileBottomNav
        activeTab={activeTab}
        mobileMenuOpen={mobileMenuOpen}
        onNavigateTab={navigateTab}
        onToggleMobileMenu={() => setMobileMenuOpen((o) => !o)}
      />

      {!tokens.distractionFreeReading && appearance.navigationLayout !== 'BOTTOM_BAR' && (
        <footer
          className="hidden md:block border-t py-3 px-4 text-center text-xs"
          style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.muted }}
        >
          ExamSet Suite • A4 OMR • SM-2 &amp; Dictation • Vocabulary Hub • Study Planner &amp; Focus • Brain Lab • Cloud &amp; Disk Backup Vault
        </footer>
      )}

      <AppModalsHost
        papers={papers}
        currentPaper={currentPaper}
        folders={folders}
        countdowns={countdowns}
        defaultCountdownLeadMinutes={defaultCountdownLeadMinutes}
        activeCountdownAlert={activeCountdownAlert}
        studyNotes={studyNotes}
        knowledgeCourses={knowledgeCourses}
        vocabDecks={vocabDecks}
        englishVariant={englishVariant}
        headwordInbox={headwordInbox}
        dismissedHeadwords={dismissedHeadwords}
        showThemeModal={showThemeModal}
        themeModalInitialTab={themeModalInitialTab}
        onCloseThemeModal={() => setShowThemeModal(false)}
        showCreateModal={showCreateModal}
        createDefaultFolderId={createDefaultFolderId}
        createInitialText={createInitialText}
        onCreatePaper={handleCreatePaper}
        onCloseCreateModal={() => {
          setShowCreateModal(false);
          setCreateInitialText('');
        }}
        showBatchImportModal={showBatchImportModal}
        onImportBatch={handleBatchImport}
        onCloseBatchImportModal={() => setShowBatchImportModal(false)}
        editingMetadataPaper={editingMetadataPaper}
        onSaveMetadata={(updated) => {
          handleSavePaper(updated);
          setEditingMetadataPaper(null);
        }}
        onCloseEditMetadata={() => setEditingMetadataPaper(null)}
        showAuditModal={showAuditModal}
        onUpdateAuditedPaper={(updated) => handleSavePaper(updated)}
        onCloseAuditModal={() => setShowAuditModal(false)}
        showCountdownsModal={showCountdownsModal}
        onSaveDefaultLeadMinutes={handleSaveDefaultCountdownLeadMinutes}
        onSaveCountdowns={handleSaveCountdowns}
        onCloseCountdownsModal={() => setShowCountdownsModal(false)}
        onSnoozeCountdownAlert={handleSnoozeCountdownAlert}
        onDismissCountdownAlert={dismissCountdownAlert}
        showStudyNoteModal={showStudyNoteModal}
        editingStudyNote={editingStudyNote}
        studyNotePrefill={studyNotePrefill}
        onSaveStudyNote={handleSaveStudyNote}
        onRegisterStudyNoteCloseRequest={registerStudyNoteCloseRequest}
        onCloseStudyNoteModal={() => {
          setShowStudyNoteModal(false);
          setEditingStudyNote(null);
          setStudyNotePrefill(null);
        }}
        showVocabImportModal={showVocabImportModal}
        vocabImportDefaultLang={vocabImportDefaultLang}
        onCompleteVocabImport={(updatedDecks, msg) => {
          vocabActions.handleUpdateVocabDecks(updatedDecks);
          setShowVocabImportModal(false);
          showToast(msg);
        }}
        onCloseVocabImportModal={() => setShowVocabImportModal(false)}
        auditVocabDeck={auditVocabDeck}
        onUpdateAuditedVocabDeck={(updated) => {
          const next = vocabDecks.map((d) => (d.id === updated.id ? updated : d));
          vocabActions.handleUpdateVocabDecks(next);
          setAuditVocabDeck(updated);
          showToast(`Updated audited deck "${updated.title}"`);
        }}
        onCloseVocabAuditModal={() => setAuditVocabDeck(null)}
        showHeadwordInboxModal={showHeadwordInboxModal}
        onSaveHeadwordInbox={(items) => {
          setHeadwordInbox(items);
          ExamStore.saveHeadwordInbox(items);
        }}
        onDismissHeadwordKey={(compositeKey, itemId) => {
          const nextInbox = headwordInbox.filter((x) => x.id !== itemId);
          const nextDismissed = Array.from(new Set([...dismissedHeadwords, compositeKey]));
          setHeadwordInbox(nextInbox);
          setDismissedHeadwords(nextDismissed);
          ExamStore.saveHeadwordInbox(nextInbox);
          ExamStore.saveDismissedHeadwords(nextDismissed);
        }}
        onCloseHeadwordInboxModal={() => setShowHeadwordInboxModal(false)}
        showAppGuideModal={showAppGuideModal}
        onCloseAppGuideModal={() => setShowAppGuideModal(false)}
        onNavigateDestination={handleGuideNavigate}
      />
    </div>
  );
};

export const App: React.FC = () => (
  <ThemeProvider>
    <ExamSetWorkspace />
  </ThemeProvider>
);

export default App;
