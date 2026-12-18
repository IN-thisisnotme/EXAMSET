import {
  ActiveExamSession,
  AttemptRecord,
  ExamCountdownTarget,
  FolderItem,
  QuestionPaper,
} from '../types/exam';
import {
  DEFAULT_DICTATION_CONFIG,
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
  buildVocabMemoryIndex,
  getCachedVocabIndex,
  isVocabIdbHydrated,
  VocabIdbStore,
  type VocabHydratedState,
} from './vocabIdbStore';
import {
  hasIndexedDbSupport,
  WorkspaceIdbStore,
  type WorkspaceStoreKey,
} from './workspaceIdbStore';
import {
  DEFAULT_BRAIN_LAB_SETTINGS,
  DEFAULT_POMODORO_CONFIG,
  EMPTY_BRAIN_LAB_STATS,
  type AutoBackupSchedule,
  type BrainLabSettings,
  type BrainLabStats,
  type DailyStudyAnalytics,
  type PomodoroConfig,
  type StudyTodoItem,
  type VaultSnapshotRecord,
} from '../types/phase5';
import { ExamNumberGenerator } from '../utils/examNumberGenerator';
import { StudyDateUtils } from '../utils/studyDateUtils';
import { normalizeMarkingSchemeId } from '../utils/rationalMath';
import {
  createDefaultUpscProfileState,
  type ExamMode,
  type UpscProfileState,
} from '../types/upsc';

const KEYS = {
  ACTIVE_PAPER: 'examset_active_paper',
  ACTIVE_PAPER_ID: 'examset_active_paper_id',
  PAPERS_LIBRARY: 'examset_papers_library',
  FOLDERS: 'examset_folders_library',
  ATTEMPTS: 'examset_attempts_v2',
  SESSIONS: 'examset_active_sessions_v1',
  COUNTDOWNS: 'examset_countdowns_v1',
  DEFAULT_COUNTDOWN_LEAD_MINUTES: 'examset_default_countdown_lead_mins_v1',
  FIRED_COUNTDOWN_ALERTS: 'examset_fired_countdown_alerts_v1',
  // Phase 4 Storage Keys
  STUDY_NOTES: 'examset_study_notes_v1',
  KNOWLEDGE_COURSES: 'examset_knowledge_courses_v1',
  VOCAB_DECKS: 'examset_vocab_decks_v1',
  VOCAB_SRS: 'examset_vocab_srs_v1',
  VOCAB_FOLDERS: 'examset_vocab_folders_v1',
  VOCAB_ENTRY_LINKS: 'examset_vocab_entry_links_v1',
  VOCAB_CATEGORIZATION_EXCLUSIONS: 'examset_vocab_categorization_exclusions_v1',
  VOCAB_VARIANT: 'examset_vocab_variant_v1',
  VOCAB_MEANING_MODES: 'examset_vocab_meaning_modes_v1',
  HEADWORD_INBOX: 'examset_headword_inbox_v1',
  HEADWORD_DISMISSED: 'examset_headword_dismissed_v1',
  WOTD_STATES: 'examset_wotd_states_v1',
  RECENT_VOCAB_LOOKUPS: 'examset_recent_vocab_lookups_v1',
  PROMPT_PRESETS: 'examset_prompt_presets_v1',
  DICTATION_CONFIG: 'examset_dictation_config_v1',
  // Phase 5 Storage Keys
  STUDY_TODOS: 'examset_study_todos_v1',
  POMODORO_CONFIG: 'examset_pomodoro_config_v1',
  DAILY_ANALYTICS: 'examset_daily_analytics_v1',
  BRAIN_LAB_SETTINGS: 'examset_brain_lab_settings_v1',
  BRAIN_LAB_STATS: 'examset_brain_lab_stats_v1',
  LOGIC_GAMES_SESSIONS: 'examset_logic_games_sessions_v1',
  VAULT_SNAPSHOTS: 'examset_vault_snapshots_v1',
  DISMISSED_TIPS: 'examset_dismissed_tips_v1',
  AUTO_BACKUP_SCHEDULE: 'examset_auto_backup_schedule_v1',
  LAST_AUTO_BACKUP_AT: 'examset_last_auto_backup_at_v1',
  LEGACY_SAMPLES_CLEANED: 'examset_legacy_samples_cleaned_v1',
  DASHBOARD_PREFS: 'examset_dashboard_prefs_v1',
  EXAM_MODE: 'examset_exam_mode_v1',
  UPSC_PROFILE_STATE: 'examset_upsc_profile_state_v1',
};

export interface DashboardPreferences {
  showContinueWorking: boolean;
  showStudyOverview: boolean;
  showQuickActions: boolean;
  showRecentSets: boolean;
  showRecentActivity: boolean;
}

export const DEFAULT_DASHBOARD_PREFERENCES: DashboardPreferences = {
  showContinueWorking: true,
  showStudyOverview: true,
  showQuickActions: true,
  showRecentSets: true,
  showRecentActivity: true,
};

const LEGACY_SAMPLE_FOLDER_IDS = new Set(['f-science', 'f-upsc', 'f-ssc']);
const LEGACY_STARTER_NOTE_IDS = new Set(['note-starter-physics', 'note-starter-flashcards']);
const LEGACY_STARTER_VOCAB_DECK_IDS = new Set(['vocab-starter-editorial-b2']);

export const DEFAULT_ROOT_FOLDER: FolderItem = {
  id: 'default',
  name: 'My Question Papers',
  color: '#177E89',
  parentId: null,
  createdAt: 1700000000000,
};

function safeReadJson<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

function safeWriteJson(key: string, val: unknown): boolean {
  try {
    localStorage.setItem(key, JSON.stringify(val));
    return true;
  } catch (err) {
    console.warn('localStorage write failed for', key, err);
    return false;
  }
}

const SNAPSHOT_BLOB_DB = 'examset_vault_blobs_v1';
const SNAPSHOT_BLOB_STORE = 'snapshot_blobs';

function openSnapshotBlobDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    if (typeof indexedDB === 'undefined') {
      reject(new Error('IndexedDB unavailable'));
      return;
    }
    const req = indexedDB.open(SNAPSHOT_BLOB_DB, 1);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(SNAPSHOT_BLOB_STORE)) {
        db.createObjectStore(SNAPSHOT_BLOB_STORE);
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error || new Error('Failed to open snapshot blob store'));
  });
}

async function putSnapshotBlobInIdb(id: string, rawJson: string): Promise<void> {
  const db = await openSnapshotBlobDb();
  try {
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction(SNAPSHOT_BLOB_STORE, 'readwrite');
      tx.objectStore(SNAPSHOT_BLOB_STORE).put(rawJson, id);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error || new Error('Failed to write snapshot blob'));
    });
  } finally {
    db.close();
  }
}

async function getSnapshotBlobFromIdb(id: string): Promise<string | null> {
  const db = await openSnapshotBlobDb();
  try {
    return await new Promise<string | null>((resolve, reject) => {
      const tx = db.transaction(SNAPSHOT_BLOB_STORE, 'readonly');
      const req = tx.objectStore(SNAPSHOT_BLOB_STORE).get(id);
      req.onsuccess = () => resolve(typeof req.result === 'string' ? req.result : null);
      req.onerror = () => reject(req.error || new Error('Failed to read snapshot blob'));
    });
  } finally {
    db.close();
  }
}

async function deleteSnapshotBlobsInIdb(ids: string[]): Promise<void> {
  if (ids.length === 0) return;
  const db = await openSnapshotBlobDb();
  try {
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction(SNAPSHOT_BLOB_STORE, 'readwrite');
      const store = tx.objectStore(SNAPSHOT_BLOB_STORE);
      ids.forEach((id) => store.delete(id));
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error || new Error('Failed to delete snapshot blobs'));
    });
  } finally {
    db.close();
  }
}

function pruneVaultSnapshotList(snapshots: VaultSnapshotRecord[]): {
  kept: VaultSnapshotRecord[];
  evictedIds: string[];
} {
  const sorted = [...snapshots].sort((a, b) => b.createdAt - a.createdAt);
  const manuals = sorted.filter((s) => s.kind === 'manual').slice(0, 10);
  const autoRestores = sorted.filter((s) => s.kind === 'pre_restore').slice(0, 5);
  const kept = [...manuals, ...autoRestores].sort((a, b) => b.createdAt - a.createdAt);
  const keptIds = new Set(kept.map((s) => s.id));
  const evictedIds = sorted.filter((s) => !keptIds.has(s.id)).map((s) => s.id);
  return { kept, evictedIds };
}

export interface WorkspaceHydratedState {
  fromIdb: boolean;
  papers: QuestionPaper[];
  folders: FolderItem[];
  attempts: AttemptRecord[];
  sessions: Record<string, ActiveExamSession>;
  countdowns: ExamCountdownTarget[];
  studyNotes: StudyNoteRecord[];
  knowledgeCourses: KnowledgeCoursesMap;
  headwordInbox: HeadwordQueueItem[];
  dismissedHeadwords: string[];
  wotdStates: Record<string, LanguageWordOfTheDayState>;
  recentVocabLookups: Record<string, RecentVocabularyLookupItem[]>;
  promptPresets: PromptPreset[];
  studyTodos: StudyTodoItem[];
  dailyAnalytics: Record<string, DailyStudyAnalytics>;
  vaultSnapshots: VaultSnapshotRecord[];
  upscProfileState: UpscProfileState;
}

function normalizePaperEntry(p: QuestionPaper): QuestionPaper {
  return {
    ...p,
    metadata: {
      ...p.metadata,
      folderId: p.metadata.folderId || 'default',
      rollNumber: p.metadata.rollNumber || '0000000001',
      bookletNumber: p.metadata.bookletNumber || '0000001',
      positiveMarks: p.metadata.positiveMarks ?? 2.0,
      negativeMarks: p.metadata.negativeMarks ?? 0.66,
      unattendedMarks: p.metadata.unattendedMarks ?? 0.0,
      markingScheme: normalizeMarkingSchemeId(p.metadata.markingScheme),
      msqScoringPolicy: p.metadata.msqScoringPolicy || 'ALL_OR_NOTHING',
    },
  };
}

export function normalizePaperMetadata(paper: QuestionPaper): QuestionPaper {
  const now = Date.now();
  return {
    ...paper,
    metadata: {
      ...paper.metadata,
      id: paper.metadata.id || `paper-${now}`,
      title: paper.metadata.title?.trim() || 'Untitled Examination Paper',
      subject: paper.metadata.subject?.trim() || 'General Assessment',
      topic: paper.metadata.topic || '',
      setNumber: ExamNumberGenerator.normalizeSetCode(paper.metadata.setNumber),
      targetExam: paper.metadata.targetExam || 'Standard Assessment',
      rollNumber: ExamNumberGenerator.normalizeRollNumber(paper.metadata.rollNumber),
      bookletNumber: ExamNumberGenerator.normalizeBookletNumber(paper.metadata.bookletNumber),
      durationMinutes: paper.metadata.durationMinutes ?? Math.max(15, paper.questions.length * 2),
      positiveMarks: paper.metadata.positiveMarks ?? 2.0,
      negativeMarks: paper.metadata.negativeMarks ?? 0.66,
      unattendedMarks: paper.metadata.unattendedMarks ?? 0.0,
      markingScheme: normalizeMarkingSchemeId(paper.metadata.markingScheme),
      msqScoringPolicy: paper.metadata.msqScoringPolicy || 'ALL_OR_NOTHING',
      folderId: paper.metadata.folderId || 'default',
      createdAt: paper.metadata.createdAt || now,
      updatedAt: now,
    },
  };
}

export const ExamStore = {
  cleanLegacySamplesOnce(): void {
    try {
      if (typeof localStorage === 'undefined') return;
      if (localStorage.getItem(KEYS.LEGACY_SAMPLES_CLEANED) === '1') return;

      const attempts = this.loadAttempts();
      const attemptedPaperIds = new Set(attempts.map((a) => a.paperId));

      const rawPapers = safeReadJson<QuestionPaper[]>(KEYS.PAPERS_LIBRARY, []);
      if (rawPapers.length > 0) {
        const filteredPapers = rawPapers.filter((p) => {
          const isLegacyId = p.metadata?.id === 'paper-default-01';
          const isLegacyTitle =
            p.metadata?.title === 'National Science & Technology Olympiad' ||
            p.metadata?.title === 'UPSC / SSC CGL Combined General Studies';
          const hasDryIce =
            Array.isArray(p.questions) &&
            p.questions.some((q) => (q.question || '').includes('commonly known as dry ice'));
          const untouched =
            !p.metadata?.updatedAt || p.metadata.updatedAt === p.metadata.createdAt;
          const hasAttempts = attemptedPaperIds.has(p.metadata?.id || '');
          if ((isLegacyId || (isLegacyTitle && hasDryIce)) && untouched && !hasAttempts) {
            return false;
          }
          return true;
        });
        if (filteredPapers.length !== rawPapers.length) {
          this.savePapers(filteredPapers);
          const activeId = localStorage.getItem(KEYS.ACTIVE_PAPER_ID);
          if (activeId && !filteredPapers.some((p) => p.metadata.id === activeId)) {
            this.setActivePaper(filteredPapers[0] || null);
          }
        }
      }

      const rawLegacyActive = safeReadJson<QuestionPaper | null>(KEYS.ACTIVE_PAPER, null);
      if (
        rawLegacyActive &&
        (rawLegacyActive.metadata?.id === 'paper-default-01' ||
          rawLegacyActive.metadata?.title === 'National Science & Technology Olympiad') &&
        (!rawLegacyActive.metadata?.updatedAt ||
          rawLegacyActive.metadata.updatedAt === rawLegacyActive.metadata.createdAt) &&
        !attemptedPaperIds.has(rawLegacyActive.metadata?.id || '')
      ) {
        localStorage.removeItem(KEYS.ACTIVE_PAPER);
        localStorage.removeItem(KEYS.ACTIVE_PAPER_ID);
      }

      const rawNotes = safeReadJson<StudyNoteRecord[] | null>(KEYS.STUDY_NOTES, null);
      if (Array.isArray(rawNotes) && rawNotes.length > 0) {
        const filteredNotes = rawNotes.filter((n) => {
          const isStarter = LEGACY_STARTER_NOTE_IDS.has(n.id);
          const untouched = !n.updatedAt || n.updatedAt === n.createdAt;
          const noSrs = !n.srsStates || Object.keys(n.srsStates).length === 0;
          return !(isStarter && untouched && noSrs);
        });
        if (filteredNotes.length !== rawNotes.length) {
          this.saveStudyNotes(filteredNotes);
        }
      }

      const rawDecks = safeReadJson<VocabularyDeck[] | null>(KEYS.VOCAB_DECKS, null);
      if (Array.isArray(rawDecks) && rawDecks.length > 0) {
        const vocabSrs = this.loadVocabSrs();
        const filteredDecks = rawDecks.filter((d) => {
          const isStarter = LEGACY_STARTER_VOCAB_DECK_IDS.has(d.id);
          const untouched = !d.updatedAt || d.updatedAt === d.createdAt;
          const hasSrs = vocabSrs[d.id] && Object.keys(vocabSrs[d.id]).length > 0;
          return !(isStarter && untouched && !hasSrs);
        });
        if (filteredDecks.length !== rawDecks.length) {
          this.saveVocabDecks(filteredDecks);
        }
      }

      localStorage.setItem(KEYS.LEGACY_SAMPLES_CLEANED, '1');
    } catch {
      // Best-effort cleanup
    }
  },

  async hydrateWorkspaceState(): Promise<WorkspaceHydratedState> {
    const readLegacy = (): Partial<Record<WorkspaceStoreKey, unknown>> => {
      const legacyPapers = (() => {
        const stored = safeReadJson<QuestionPaper[] | null>(KEYS.PAPERS_LIBRARY, null);
        if (Array.isArray(stored)) return stored.map(normalizePaperEntry);
        const legacyActive = safeReadJson<QuestionPaper | null>(KEYS.ACTIVE_PAPER, null);
        return legacyActive ? [normalizePaperMetadata(legacyActive)] : [];
      })();

      const rawFolders = safeReadJson<FolderItem[]>(KEYS.FOLDERS, []);
      const assignedFolderIds = new Set(legacyPapers.map((p) => p.metadata.folderId || 'default'));
      const cleanedFolders = rawFolders.filter(
        (f) => f.id === 'default' || !LEGACY_SAMPLE_FOLDER_IDS.has(f.id) || assignedFolderIds.has(f.id)
      );
      if (!cleanedFolders.some((f) => f.id === 'default')) {
        cleanedFolders.unshift(DEFAULT_ROOT_FOLDER);
      }

      return {
        papers: legacyPapers,
        folders: cleanedFolders,
        attempts: safeReadJson<AttemptRecord[]>(KEYS.ATTEMPTS, []),
        sessions: safeReadJson<Record<string, ActiveExamSession>>(KEYS.SESSIONS, {}),
        countdowns: safeReadJson<ExamCountdownTarget[]>(KEYS.COUNTDOWNS, []),
        study_notes: (safeReadJson<StudyNoteRecord[] | null>(KEYS.STUDY_NOTES, null) || []).map((n) =>
          this.normalizeStudyNote(n)
        ),
        knowledge_courses: this.normalizeKnowledgeCoursesMap(
          safeReadJson<unknown>(KEYS.KNOWLEDGE_COURSES, {})
        ),
        headword_inbox: safeReadJson<HeadwordQueueItem[]>(KEYS.HEADWORD_INBOX, []),
        headword_dismissed: safeReadJson<string[]>(KEYS.HEADWORD_DISMISSED, []),
        wotd_states: safeReadJson<Record<string, LanguageWordOfTheDayState>>(KEYS.WOTD_STATES, {}),
        recent_vocab_lookups: safeReadJson<Record<string, RecentVocabularyLookupItem[]>>(
          KEYS.RECENT_VOCAB_LOOKUPS,
          {}
        ),
        prompt_presets: safeReadJson<PromptPreset[]>(KEYS.PROMPT_PRESETS, []),
        study_todos: safeReadJson<StudyTodoItem[]>(KEYS.STUDY_TODOS, []),
        daily_analytics: safeReadJson<Record<string, DailyStudyAnalytics>>(KEYS.DAILY_ANALYTICS, {}),
        vault_snapshots: safeReadJson<VaultSnapshotRecord[]>(KEYS.VAULT_SNAPSHOTS, []),
        upsc_profile_state: safeReadJson<UpscProfileState>(
          KEYS.UPSC_PROFILE_STATE,
          createDefaultUpscProfileState()
        ),
      };
    };

    const reclaimLegacyLocalStorage = () => {
      if (typeof localStorage === 'undefined') return;
      const keysToReclaim = [
        KEYS.ACTIVE_PAPER,
        KEYS.PAPERS_LIBRARY,
        KEYS.FOLDERS,
        KEYS.ATTEMPTS,
        KEYS.SESSIONS,
        KEYS.COUNTDOWNS,
        KEYS.STUDY_NOTES,
        KEYS.KNOWLEDGE_COURSES,
        KEYS.HEADWORD_INBOX,
        KEYS.HEADWORD_DISMISSED,
        KEYS.WOTD_STATES,
        KEYS.RECENT_VOCAB_LOOKUPS,
        KEYS.PROMPT_PRESETS,
        KEYS.STUDY_TODOS,
        KEYS.DAILY_ANALYTICS,
        KEYS.VAULT_SNAPSHOTS,
        KEYS.UPSC_PROFILE_STATE,
      ];
      for (const k of keysToReclaim) {
        try {
          localStorage.removeItem(k);
        } catch {
          // ignore
        }
      }
    };

    const res = await WorkspaceIdbStore.hydrateWithMigration(readLegacy, reclaimLegacyLocalStorage);
    const papers = (Array.isArray(res.values.papers) ? (res.values.papers as QuestionPaper[]) : this.loadPapers()).map(
      normalizePaperEntry
    );
    const rawFolders = Array.isArray(res.values.folders)
      ? (res.values.folders as FolderItem[])
      : this.loadFolders(papers);
    const folders = rawFolders.some((f) => f.id === 'default')
      ? rawFolders
      : [DEFAULT_ROOT_FOLDER, ...rawFolders];
    const attempts = (
      Array.isArray(res.values.attempts) ? (res.values.attempts as AttemptRecord[]) : this.loadAttempts()
    ).sort((a, b) => b.submittedAt - a.submittedAt);
    const sessions =
      (res.values.sessions as Record<string, ActiveExamSession> | undefined) ||
      this.getAllActiveSessions();
    const countdowns = Array.isArray(res.values.countdowns)
      ? (res.values.countdowns as ExamCountdownTarget[])
      : this.loadCountdowns();
    const studyNotes = (
      Array.isArray(res.values.study_notes)
        ? (res.values.study_notes as StudyNoteRecord[])
        : this.loadStudyNotes()
    )
      .map((n) => this.normalizeStudyNote(n))
      .sort((a, b) => b.updatedAt - a.updatedAt);
    const knowledgeCourses = this.normalizeKnowledgeCoursesMap(
      res.values.knowledge_courses ?? this.loadKnowledgeCoursesMap()
    );
    const headwordInbox = Array.isArray(res.values.headword_inbox)
      ? (res.values.headword_inbox as HeadwordQueueItem[])
      : this.loadHeadwordInbox();
    const dismissedHeadwords = Array.isArray(res.values.headword_dismissed)
      ? (res.values.headword_dismissed as string[])
      : this.loadDismissedHeadwords();
    const wotdStates =
      (res.values.wotd_states as Record<string, LanguageWordOfTheDayState> | undefined) ||
      this.loadWotdStates();
    const recentVocabLookups =
      (res.values.recent_vocab_lookups as
        | Record<string, RecentVocabularyLookupItem[]>
        | undefined) || this.loadRecentVocabLookups();
    const promptPresets = Array.isArray(res.values.prompt_presets)
      ? (res.values.prompt_presets as PromptPreset[])
      : this.loadPromptPresets();
    const studyTodos = Array.isArray(res.values.study_todos)
      ? (res.values.study_todos as StudyTodoItem[])
      : this.loadStudyTodos();
    const dailyAnalytics =
      (res.values.daily_analytics as Record<string, DailyStudyAnalytics> | undefined) ||
      this.loadDailyAnalytics();
    const vaultSnapshots = (
      Array.isArray(res.values.vault_snapshots)
        ? (res.values.vault_snapshots as VaultSnapshotRecord[])
        : this.loadVaultSnapshots()
    ).sort((a, b) => b.createdAt - a.createdAt);
    const upscProfileRaw = res.values.upsc_profile_state as Partial<UpscProfileState> | undefined;
    const upscProfileState: UpscProfileState = upscProfileRaw
      ? { ...createDefaultUpscProfileState(), ...upscProfileRaw }
      : this.loadUpscProfileState();

    return {
      fromIdb: res.fromIdb,
      papers,
      folders,
      attempts,
      sessions,
      countdowns,
      studyNotes,
      knowledgeCourses,
      headwordInbox,
      dismissedHeadwords,
      wotdStates,
      recentVocabLookups,
      promptPresets,
      studyTodos,
      dailyAnalytics,
      vaultSnapshots,
      upscProfileState,
    };
  },

  loadPapers(_seedPaper?: QuestionPaper): QuestionPaper[] {
    const cached = WorkspaceIdbStore.getCached<QuestionPaper[]>('papers');
    if (cached.hit) {
      return cached.value.map(normalizePaperEntry);
    }

    const stored = safeReadJson<QuestionPaper[] | null>(KEYS.PAPERS_LIBRARY, null);
    if (Array.isArray(stored)) {
      return stored.map(normalizePaperEntry);
    }

    const legacyActive = safeReadJson<QuestionPaper | null>(KEYS.ACTIVE_PAPER, null);
    if (legacyActive) {
      const norm = normalizePaperMetadata(legacyActive);
      this.savePapers([norm]);
      return [norm];
    }
    return [];
  },

  savePapers(papers: QuestionPaper[]): void {
    WorkspaceIdbStore.setAndPersist('papers', papers, () =>
      safeWriteJson(KEYS.PAPERS_LIBRARY, papers)
    );
  },

  upsertPaper(paper: QuestionPaper): QuestionPaper[] {
    const normalized = normalizePaperMetadata(paper);
    const list = this.loadPapers();
    const idx = list.findIndex((p) => p.metadata.id === normalized.metadata.id);
    const next = idx >= 0 ? list.map((p, i) => (i === idx ? normalized : p)) : [normalized, ...list];
    this.savePapers(next);
    this.setActivePaper(normalized);
    return next;
  },

  setActivePaper(paper: QuestionPaper | null): void {
    if (!paper) {
      try {
        localStorage.removeItem(KEYS.ACTIVE_PAPER);
        localStorage.removeItem(KEYS.ACTIVE_PAPER_ID);
      } catch {
        // ignore
      }
      return;
    }
    if (!hasIndexedDbSupport()) {
      safeWriteJson(KEYS.ACTIVE_PAPER, paper);
    }
    try {
      localStorage.setItem(KEYS.ACTIVE_PAPER_ID, paper.metadata.id);
    } catch {
      // ignore
    }
  },

  getActivePaper(_seedPaper?: QuestionPaper): QuestionPaper | null {
    const library = this.loadPapers();
    if (library.length === 0) return null;
    const activeId = (() => {
      try {
        return localStorage.getItem(KEYS.ACTIVE_PAPER_ID);
      } catch {
        return null;
      }
    })();
    if (activeId) {
      const found = library.find((p) => p.metadata.id === activeId);
      if (found) return found;
    }
    return library[0] || null;
  },

  loadFolders(papers: QuestionPaper[]): FolderItem[] {
    const cached = WorkspaceIdbStore.getCached<FolderItem[]>('folders');
    const raw = cached.hit ? cached.value : safeReadJson<FolderItem[]>(KEYS.FOLDERS, []);
    const assignedFolderIds = new Set(papers.map((p) => p.metadata.folderId || 'default'));

    // Cleanup legacy empty boilerplate sample folders
    const cleaned = raw.filter(
      (f) => f.id === 'default' || !LEGACY_SAMPLE_FOLDER_IDS.has(f.id) || assignedFolderIds.has(f.id)
    );

    if (!cleaned.some((f) => f.id === 'default')) {
      cleaned.unshift(DEFAULT_ROOT_FOLDER);
    }

    if (cleaned.length !== raw.length) {
      this.saveFolders(cleaned);
    }
    return cleaned;
  },

  saveFolders(folders: FolderItem[]): void {
    const withDefault = folders.some((f) => f.id === 'default')
      ? folders
      : [DEFAULT_ROOT_FOLDER, ...folders];
    WorkspaceIdbStore.setAndPersist('folders', withDefault, () =>
      safeWriteJson(KEYS.FOLDERS, withDefault)
    );
  },

  loadAttempts(paperId?: string): AttemptRecord[] {
    const cached = WorkspaceIdbStore.getCached<AttemptRecord[]>('attempts');
    const all = cached.hit ? cached.value : safeReadJson<AttemptRecord[]>(KEYS.ATTEMPTS, []);
    const sorted = [...all].sort((a, b) => b.submittedAt - a.submittedAt);
    return paperId ? sorted.filter((a) => a.paperId === paperId) : sorted;
  },

  saveAttempt(record: AttemptRecord): AttemptRecord[] {
    const all = this.loadAttempts();
    const next = [record, ...all].slice(0, 150);
    this.saveAttempts(next);
    return next;
  },

  saveAttempts(attempts: AttemptRecord[]): boolean {
    const trimmed = attempts.slice(0, 500);
    if (hasIndexedDbSupport()) {
      WorkspaceIdbStore.setAndPersist('attempts', trimmed, () =>
        safeWriteJson(KEYS.ATTEMPTS, trimmed)
      );
      return true;
    }
    return safeWriteJson(KEYS.ATTEMPTS, trimmed);
  },

  deleteAttempt(attemptId: string): AttemptRecord[] {
    const next = this.loadAttempts().filter((a) => a.id !== attemptId);
    this.saveAttempts(next);
    return next;
  },

  getActiveSession(paperId: string): ActiveExamSession | null {
    const map = this.getAllActiveSessions();
    return map[paperId] || null;
  },

  getAllActiveSessions(): Record<string, ActiveExamSession> {
    const cached = WorkspaceIdbStore.getCached<Record<string, ActiveExamSession>>('sessions');
    if (cached.hit) return cached.value;
    return safeReadJson<Record<string, ActiveExamSession>>(KEYS.SESSIONS, {});
  },

  saveAllActiveSessions(sessions: Record<string, ActiveExamSession>): boolean {
    const safeSessions = sessions || {};
    if (hasIndexedDbSupport()) {
      WorkspaceIdbStore.setAndPersist('sessions', safeSessions, () =>
        safeWriteJson(KEYS.SESSIONS, safeSessions)
      );
      return true;
    }
    return safeWriteJson(KEYS.SESSIONS, safeSessions);
  },

  saveActiveSession(paperId: string, session: ActiveExamSession | null): void {
    const map = { ...this.getAllActiveSessions() };
    if (session === null) {
      delete map[paperId];
    } else {
      map[paperId] = session;
    }
    this.saveAllActiveSessions(map);
  },

  loadCountdowns(): ExamCountdownTarget[] {
    const cached = WorkspaceIdbStore.getCached<ExamCountdownTarget[]>('countdowns');
    if (cached.hit) return cached.value;
    return safeReadJson<ExamCountdownTarget[]>(KEYS.COUNTDOWNS, []);
  },

  saveCountdowns(items: ExamCountdownTarget[]): void {
    WorkspaceIdbStore.setAndPersist('countdowns', items, () =>
      safeWriteJson(KEYS.COUNTDOWNS, items)
    );
  },

  loadDefaultCountdownLeadMinutes(): number {
    try {
      const raw = localStorage.getItem(KEYS.DEFAULT_COUNTDOWN_LEAD_MINUTES);
      if (!raw) return 120;
      const parsed = Number(raw);
      if (!Number.isFinite(parsed)) return 120;
      return Math.max(1, Math.min(43200, Math.round(parsed)));
    } catch {
      return 120;
    }
  },

  saveDefaultCountdownLeadMinutes(minutes: number): number {
    const clamped = Math.max(1, Math.min(43200, Math.round(minutes || 120)));
    try {
      localStorage.setItem(KEYS.DEFAULT_COUNTDOWN_LEAD_MINUTES, String(clamped));
    } catch {
      // ignore storage failure
    }
    return clamped;
  },

  loadFiredCountdownAlerts(): string[] {
    return safeReadJson<string[]>(KEYS.FIRED_COUNTDOWN_ALERTS, []);
  },

  markFiredCountdownAlert(alertKey: string): string[] {
    const existing = safeReadJson<string[]>(KEYS.FIRED_COUNTDOWN_ALERTS, []);
    if (existing.includes(alertKey)) return existing;
    const next = [...existing, alertKey].slice(-200);
    safeWriteJson(KEYS.FIRED_COUNTDOWN_ALERTS, next);
    return next;
  },

  clearFiredCountdownAlertsForId(countdownId: string): string[] {
    if (!countdownId) return safeReadJson<string[]>(KEYS.FIRED_COUNTDOWN_ALERTS, []);
    const prefix = `${countdownId}|`;
    const existing = safeReadJson<string[]>(KEYS.FIRED_COUNTDOWN_ALERTS, []);
    const next = existing.filter((k) => !k.startsWith(prefix));
    if (next.length !== existing.length) {
      safeWriteJson(KEYS.FIRED_COUNTDOWN_ALERTS, next);
    }
    return next;
  },

  // --- Phase 4 Persistence Methods ---

  normalizeStudyNote(note: StudyNoteRecord): StudyNoteRecord {
    return {
      ...note,
      course: (note.course || '').trim(),
      subject: (note.subject || '').trim() || 'General Studies',
      bookmarkedIndices: Array.isArray(note.bookmarkedIndices) ? note.bookmarkedIndices : [],
      masteredIndices: Array.isArray(note.masteredIndices) ? note.masteredIndices : [],
      srsStates: note.srsStates || {},
    };
  },

  normalizeKnowledgeCoursesMap(raw: unknown): KnowledgeCoursesMap {
    const out: KnowledgeCoursesMap = {};
    if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return out;
    for (const [rawCourse, rawSubjects] of Object.entries(raw as Record<string, unknown>)) {
      const course = String(rawCourse || '').trim();
      if (!course) continue;
      const seenSub = new Set<string>();
      const subjects: string[] = [];
      if (Array.isArray(rawSubjects)) {
        for (const item of rawSubjects) {
          const sub = String(item || '').trim();
          const key = sub.toLowerCase();
          if (sub && !seenSub.has(key)) {
            seenSub.add(key);
            subjects.push(sub);
          }
        }
      }
      out[course] = subjects;
    }
    return out;
  },

  mergeKnowledgeCoursesMaps(
    base: KnowledgeCoursesMap,
    incoming: KnowledgeCoursesMap
  ): KnowledgeCoursesMap {
    const result: KnowledgeCoursesMap = {};
    const courseKeyMap = new Map<string, string>();
    const addEntry = (courseRaw: string, subjectsRaw: string[]) => {
      const cTrim = courseRaw.trim();
      if (!cTrim) return;
      const cKey = cTrim.toLowerCase();
      const canonicalCourse = courseKeyMap.get(cKey) || cTrim;
      courseKeyMap.set(cKey, canonicalCourse);
      const existingList = result[canonicalCourse] || [];
      const seenSub = new Set(existingList.map((s) => s.trim().toLowerCase()));
      const mergedList = [...existingList];
      for (const sRaw of subjectsRaw || []) {
        const sTrim = String(sRaw || '').trim();
        const sKey = sTrim.toLowerCase();
        if (sTrim && !seenSub.has(sKey)) {
          seenSub.add(sKey);
          mergedList.push(sTrim);
        }
      }
      result[canonicalCourse] = mergedList;
    };
    for (const [c, subs] of Object.entries(base || {})) addEntry(c, subs);
    for (const [c, subs] of Object.entries(incoming || {})) addEntry(c, subs);
    return result;
  },

  loadKnowledgeCoursesMap(): KnowledgeCoursesMap {
    const cached = WorkspaceIdbStore.getCached<KnowledgeCoursesMap>('knowledge_courses');
    if (cached.hit) return this.normalizeKnowledgeCoursesMap(cached.value);
    const stored = safeReadJson<unknown>(KEYS.KNOWLEDGE_COURSES, {});
    return this.normalizeKnowledgeCoursesMap(stored);
  },

  saveKnowledgeCoursesMap(map: KnowledgeCoursesMap): void {
    const normalized = this.normalizeKnowledgeCoursesMap(map);
    WorkspaceIdbStore.setAndPersist('knowledge_courses', normalized, () =>
      safeWriteJson(KEYS.KNOWLEDGE_COURSES, normalized)
    );
  },

  loadStudyNotes(_seedNotes: StudyNoteRecord[] = []): StudyNoteRecord[] {
    const cached = WorkspaceIdbStore.getCached<StudyNoteRecord[]>('study_notes');
    const stored = cached.hit
      ? cached.value
      : safeReadJson<StudyNoteRecord[] | null>(KEYS.STUDY_NOTES, null);
    if (stored && Array.isArray(stored) && stored.length > 0) {
      return [...stored].map((n) => this.normalizeStudyNote(n)).sort((a, b) => b.updatedAt - a.updatedAt);
    }
    return (stored || []).map((n) => this.normalizeStudyNote(n));
  },

  saveStudyNotes(notes: StudyNoteRecord[]): void {
    const normalized = notes.map((n) => this.normalizeStudyNote(n));
    WorkspaceIdbStore.setAndPersist('study_notes', normalized, () =>
      safeWriteJson(KEYS.STUDY_NOTES, normalized)
    );
  },

  async hydrateVocabState(): Promise<VocabHydratedState> {
    const legacyDecks = safeReadJson<VocabularyDeck[] | null>(KEYS.VOCAB_DECKS, null) || [];
    const legacyFolders = safeReadJson<VocabularyFolder[] | null>(KEYS.VOCAB_FOLDERS, null) || [];
    const legacyLinks = safeReadJson<VocabularyEntryFolderLink[] | null>(KEYS.VOCAB_ENTRY_LINKS, null) || [];
    const legacySrs = safeReadJson<Record<string, Record<string, FlashcardSrsState>>>(KEYS.VOCAB_SRS, {});
    const legacyExclusions =
      safeReadJson<VocabularyCategorizationExclusion[] | null>(KEYS.VOCAB_CATEGORIZATION_EXCLUSIONS, null) || [];
    const res = await VocabIdbStore.hydrateWithMigration(
      legacyDecks,
      legacyFolders,
      legacyLinks,
      legacySrs,
      legacyExclusions
    );
    if (res.fromIdb && typeof localStorage !== 'undefined') {
      for (const k of [
        KEYS.VOCAB_DECKS,
        KEYS.VOCAB_FOLDERS,
        KEYS.VOCAB_ENTRY_LINKS,
        KEYS.VOCAB_SRS,
        KEYS.VOCAB_CATEGORIZATION_EXCLUSIONS,
      ]) {
        try {
          localStorage.removeItem(k);
        } catch {
          // ignore
        }
      }
    }
    return res;
  },

  loadVocabDecks(_seedDecks: VocabularyDeck[] = []): VocabularyDeck[] {
    if (isVocabIdbHydrated()) {
      const idx = getCachedVocabIndex();
      if (idx) return idx.decks;
    }
    const stored = safeReadJson<VocabularyDeck[] | null>(KEYS.VOCAB_DECKS, null);
    if (stored && Array.isArray(stored) && stored.length > 0) {
      return stored;
    }
    return stored || [];
  },

  saveVocabDecks(decks: VocabularyDeck[]): void {
    const idx = getCachedVocabIndex();
    buildVocabMemoryIndex(
      decks,
      idx?.folders || this.loadVocabFolders(),
      idx?.links || this.loadVocabEntryFolderLinks(),
      idx?.srsByDeck || this.loadVocabSrs()
    );
    if (!hasIndexedDbSupport()) {
      safeWriteJson(KEYS.VOCAB_DECKS, decks);
      return;
    }
    void VocabIdbStore.saveDecks(decks).catch((err) => {
      console.warn('VocabIdbStore saveDecks failed:', err);
      safeWriteJson(KEYS.VOCAB_DECKS, decks);
    });
  },

  loadVocabFolders(): VocabularyFolder[] {
    if (isVocabIdbHydrated()) {
      const idx = getCachedVocabIndex();
      if (idx) return idx.folders;
    }
    return safeReadJson<VocabularyFolder[]>(KEYS.VOCAB_FOLDERS, []);
  },

  loadVocabEntryFolderLinks(): VocabularyEntryFolderLink[] {
    if (isVocabIdbHydrated()) {
      const idx = getCachedVocabIndex();
      if (idx) return idx.links;
    }
    return safeReadJson<VocabularyEntryFolderLink[]>(KEYS.VOCAB_ENTRY_LINKS, []);
  },

  saveVocabFolders(folders: VocabularyFolder[]): void {
    const idx = getCachedVocabIndex();
    this.saveVocabFoldersAndLinks(folders, idx?.links || this.loadVocabEntryFolderLinks());
  },

  saveVocabEntryFolderLinks(links: VocabularyEntryFolderLink[]): void {
    const idx = getCachedVocabIndex();
    this.saveVocabFoldersAndLinks(idx?.folders || this.loadVocabFolders(), links);
  },

  saveVocabFoldersAndLinks(
    folders: VocabularyFolder[],
    links: VocabularyEntryFolderLink[]
  ): void {
    const idx = getCachedVocabIndex();
    buildVocabMemoryIndex(
      idx?.decks || this.loadVocabDecks(),
      folders,
      links,
      idx?.srsByDeck || this.loadVocabSrs()
    );
    if (!hasIndexedDbSupport()) {
      safeWriteJson(KEYS.VOCAB_FOLDERS, folders);
      safeWriteJson(KEYS.VOCAB_ENTRY_LINKS, links);
      return;
    }
    void VocabIdbStore.saveFoldersAndLinks(folders, links).catch((err) => {
      console.warn('VocabIdbStore saveFoldersAndLinks failed:', err);
      safeWriteJson(KEYS.VOCAB_FOLDERS, folders);
      safeWriteJson(KEYS.VOCAB_ENTRY_LINKS, links);
    });
  },

  loadVocabSrs(): Record<string, Record<string, FlashcardSrsState>> {
    if (isVocabIdbHydrated()) {
      const idx = getCachedVocabIndex();
      if (idx) return idx.srsByDeck;
    }
    return safeReadJson<Record<string, Record<string, FlashcardSrsState>>>(KEYS.VOCAB_SRS, {});
  },

  saveVocabSrs(srsMap: Record<string, Record<string, FlashcardSrsState>>): void {
    const idx = getCachedVocabIndex();
    buildVocabMemoryIndex(
      idx?.decks || this.loadVocabDecks(),
      idx?.folders || this.loadVocabFolders(),
      idx?.links || this.loadVocabEntryFolderLinks(),
      srsMap
    );
    if (!hasIndexedDbSupport()) {
      safeWriteJson(KEYS.VOCAB_SRS, srsMap);
      return;
    }
    void VocabIdbStore.saveAllSrs(srsMap).catch((err) => {
      console.warn('VocabIdbStore saveAllSrs failed:', err);
      safeWriteJson(KEYS.VOCAB_SRS, srsMap);
    });
  },

  saveSingleVocabSrs(
    deckId: string,
    entryId: string,
    state: FlashcardSrsState,
    fullSrsMap: Record<string, Record<string, FlashcardSrsState>>
  ): void {
    const idx = getCachedVocabIndex();
    buildVocabMemoryIndex(
      idx?.decks || this.loadVocabDecks(),
      idx?.folders || this.loadVocabFolders(),
      idx?.links || this.loadVocabEntryFolderLinks(),
      fullSrsMap
    );
    if (!hasIndexedDbSupport()) {
      safeWriteJson(KEYS.VOCAB_SRS, fullSrsMap);
      return;
    }
    void VocabIdbStore.putSingleSrs(deckId, entryId, state).catch((err) => {
      console.warn('VocabIdbStore putSingleSrs failed:', err);
      safeWriteJson(KEYS.VOCAB_SRS, fullSrsMap);
    });
  },

  loadVocabCategorizationExclusions(): VocabularyCategorizationExclusion[] {
    if (isVocabIdbHydrated()) {
      const idx = getCachedVocabIndex();
      if (idx) return idx.categorizationExclusions;
    }
    return safeReadJson<VocabularyCategorizationExclusion[]>(
      KEYS.VOCAB_CATEGORIZATION_EXCLUSIONS,
      []
    );
  },

  saveVocabCategorizationExclusions(items: VocabularyCategorizationExclusion[]): void {
    const idx = getCachedVocabIndex();
    buildVocabMemoryIndex(
      idx?.decks || this.loadVocabDecks(),
      idx?.folders || this.loadVocabFolders(),
      idx?.links || this.loadVocabEntryFolderLinks(),
      idx?.srsByDeck || this.loadVocabSrs(),
      items
    );
    if (!hasIndexedDbSupport()) {
      safeWriteJson(KEYS.VOCAB_CATEGORIZATION_EXCLUSIONS, items);
      return;
    }
    void VocabIdbStore.saveCategorizationExclusions(items).catch((err) => {
      console.warn('VocabIdbStore saveCategorizationExclusions failed:', err);
      safeWriteJson(KEYS.VOCAB_CATEGORIZATION_EXCLUSIONS, items);
    });
  },

  replaceVocabSnapshot(
    decks: VocabularyDeck[],
    folders: VocabularyFolder[],
    links: VocabularyEntryFolderLink[],
    srsMap: Record<string, Record<string, FlashcardSrsState>>,
    categorizationExclusions?: VocabularyCategorizationExclusion[]
  ): void {
    const resolvedExclusions =
      categorizationExclusions ?? this.loadVocabCategorizationExclusions();
    buildVocabMemoryIndex(decks, folders, links, srsMap, resolvedExclusions);
    if (!hasIndexedDbSupport()) {
      safeWriteJson(KEYS.VOCAB_DECKS, decks);
      safeWriteJson(KEYS.VOCAB_FOLDERS, folders);
      safeWriteJson(KEYS.VOCAB_ENTRY_LINKS, links);
      safeWriteJson(KEYS.VOCAB_SRS, srsMap);
      safeWriteJson(KEYS.VOCAB_CATEGORIZATION_EXCLUSIONS, resolvedExclusions);
      return;
    }
    void VocabIdbStore.replaceSnapshotInDb(
      null,
      decks,
      folders,
      links,
      srsMap,
      true,
      resolvedExclusions
    ).catch((err) => {
      console.warn('VocabIdbStore replaceSnapshotInDb failed:', err);
      safeWriteJson(KEYS.VOCAB_DECKS, decks);
      safeWriteJson(KEYS.VOCAB_FOLDERS, folders);
      safeWriteJson(KEYS.VOCAB_ENTRY_LINKS, links);
      safeWriteJson(KEYS.VOCAB_SRS, srsMap);
      safeWriteJson(KEYS.VOCAB_CATEGORIZATION_EXCLUSIONS, resolvedExclusions);
    });
  },

  loadEnglishVariant(): string {
    try {
      return localStorage.getItem(KEYS.VOCAB_VARIANT) || 'UK';
    } catch {
      return 'UK';
    }
  },

  saveEnglishVariant(variant: string): void {
    try {
      localStorage.setItem(KEYS.VOCAB_VARIANT, variant);
    } catch {
      // ignore
    }
  },

  loadVocabMeaningDisplayModes(): Record<string, VocabMeaningDisplayMode> {
    const raw = safeReadJson<Record<string, string>>(KEYS.VOCAB_MEANING_MODES, {});
    const out: Record<string, VocabMeaningDisplayMode> = {};
    for (const [k, v] of Object.entries(raw || {})) {
      const cleanKey = (k || '').trim().toLowerCase();
      if (!cleanKey) continue;
      if (v === 'CONFIGURED_TRANSLATION' || v === 'BILINGUAL' || v === 'TARGET_MEANING') {
        out[cleanKey] = v;
      }
    }
    return out;
  },

  saveVocabMeaningDisplayModes(modes: Record<string, VocabMeaningDisplayMode>): void {
    safeWriteJson(KEYS.VOCAB_MEANING_MODES, modes);
  },

  loadHeadwordInbox(): HeadwordQueueItem[] {
    const cached = WorkspaceIdbStore.getCached<HeadwordQueueItem[]>('headword_inbox');
    if (cached.hit) return cached.value;
    return safeReadJson<HeadwordQueueItem[]>(KEYS.HEADWORD_INBOX, []);
  },

  saveHeadwordInbox(items: HeadwordQueueItem[]): void {
    WorkspaceIdbStore.setAndPersist('headword_inbox', items, () =>
      safeWriteJson(KEYS.HEADWORD_INBOX, items)
    );
  },

  loadDismissedHeadwords(): string[] {
    const cached = WorkspaceIdbStore.getCached<string[]>('headword_dismissed');
    if (cached.hit) return cached.value;
    return safeReadJson<string[]>(KEYS.HEADWORD_DISMISSED, []);
  },

  saveDismissedHeadwords(keys: string[]): void {
    const trimmed = keys.slice(-2000);
    WorkspaceIdbStore.setAndPersist('headword_dismissed', trimmed, () =>
      safeWriteJson(KEYS.HEADWORD_DISMISSED, trimmed)
    );
  },

  loadWotdStates(): Record<string, LanguageWordOfTheDayState> {
    const cached = WorkspaceIdbStore.getCached<Record<string, LanguageWordOfTheDayState>>('wotd_states');
    if (cached.hit) return cached.value;
    return safeReadJson<Record<string, LanguageWordOfTheDayState>>(KEYS.WOTD_STATES, {});
  },

  saveWotdStates(states: Record<string, LanguageWordOfTheDayState>): void {
    WorkspaceIdbStore.setAndPersist('wotd_states', states, () =>
      safeWriteJson(KEYS.WOTD_STATES, states)
    );
  },

  loadRecentVocabLookups(): Record<string, RecentVocabularyLookupItem[]> {
    const cached =
      WorkspaceIdbStore.getCached<Record<string, RecentVocabularyLookupItem[]>>(
        'recent_vocab_lookups'
      );
    if (cached.hit) return cached.value;
    return safeReadJson<Record<string, RecentVocabularyLookupItem[]>>(
      KEYS.RECENT_VOCAB_LOOKUPS,
      {}
    );
  },

  saveRecentVocabLookups(lookups: Record<string, RecentVocabularyLookupItem[]>): void {
    WorkspaceIdbStore.setAndPersist('recent_vocab_lookups', lookups, () =>
      safeWriteJson(KEYS.RECENT_VOCAB_LOOKUPS, lookups)
    );
  },

  loadPromptPresets(): PromptPreset[] {
    const cached = WorkspaceIdbStore.getCached<PromptPreset[]>('prompt_presets');
    if (cached.hit) return cached.value;
    return safeReadJson<PromptPreset[]>(KEYS.PROMPT_PRESETS, []);
  },

  savePromptPresets(presets: PromptPreset[]): void {
    WorkspaceIdbStore.setAndPersist('prompt_presets', presets, () =>
      safeWriteJson(KEYS.PROMPT_PRESETS, presets)
    );
  },

  loadDictationConfig(): DictationConfig {
    const raw = safeReadJson<Partial<DictationConfig> | null>(KEYS.DICTATION_CONFIG, null);
    return raw ? { ...DEFAULT_DICTATION_CONFIG, ...raw } : DEFAULT_DICTATION_CONFIG;
  },

  saveDictationConfig(cfg: DictationConfig): void {
    safeWriteJson(KEYS.DICTATION_CONFIG, cfg);
  },

  // --- Phase 5 Persistence Methods ---

  loadStudyTodos(): StudyTodoItem[] {
    const cached = WorkspaceIdbStore.getCached<StudyTodoItem[]>('study_todos');
    if (cached.hit) return cached.value;
    return safeReadJson<StudyTodoItem[]>(KEYS.STUDY_TODOS, []);
  },

  saveStudyTodos(todos: StudyTodoItem[]): void {
    WorkspaceIdbStore.setAndPersist('study_todos', todos, () =>
      safeWriteJson(KEYS.STUDY_TODOS, todos)
    );
  },

  loadPomodoroConfig(): PomodoroConfig {
    const raw = safeReadJson<Partial<PomodoroConfig> | null>(KEYS.POMODORO_CONFIG, null);
    return raw ? { ...DEFAULT_POMODORO_CONFIG, ...raw } : DEFAULT_POMODORO_CONFIG;
  },

  savePomodoroConfig(cfg: PomodoroConfig): void {
    safeWriteJson(KEYS.POMODORO_CONFIG, cfg);
  },

  loadDailyAnalytics(): Record<string, DailyStudyAnalytics> {
    const cached = WorkspaceIdbStore.getCached<Record<string, DailyStudyAnalytics>>('daily_analytics');
    if (cached.hit) return cached.value;
    return safeReadJson<Record<string, DailyStudyAnalytics>>(KEYS.DAILY_ANALYTICS, {});
  },

  saveDailyAnalytics(map: Record<string, DailyStudyAnalytics>): void {
    WorkspaceIdbStore.setAndPersist('daily_analytics', map, () =>
      safeWriteJson(KEYS.DAILY_ANALYTICS, map)
    );
  },

  recordStudyTimeSeconds(seconds: number, nowMs: number = Date.now()): Record<string, DailyStudyAnalytics> {
    const safeSecs = Math.max(0, Math.round(seconds));
    const map = this.loadDailyAnalytics();
    if (safeSecs <= 0) return map;
    const key = StudyDateUtils.todayDateStr(nowMs);
    const cur = map[key] || {
      dateStr: key,
      testsCompleted: 0,
      questionsAnswered: 0,
      correctAnswers: 0,
      studyTimeSeconds: 0,
      flashcardsReviewed: 0,
      vocabWordsReviewed: 0,
    };
    const next: Record<string, DailyStudyAnalytics> = {
      ...map,
      [key]: { ...cur, studyTimeSeconds: cur.studyTimeSeconds + safeSecs },
    };
    this.saveDailyAnalytics(next);
    return next;
  },

  recordTestAttemptAnalytics(record: AttemptRecord): Record<string, DailyStudyAnalytics> {
    const map = this.loadDailyAnalytics();
    const key = StudyDateUtils.todayDateStr(record.submittedAt || Date.now());
    const cur = map[key] || {
      dateStr: key,
      testsCompleted: 0,
      questionsAnswered: 0,
      correctAnswers: 0,
      studyTimeSeconds: 0,
      flashcardsReviewed: 0,
      vocabWordsReviewed: 0,
    };
    const answered = record.correctCount + record.partialCount + record.incorrectCount;
    const next: Record<string, DailyStudyAnalytics> = {
      ...map,
      [key]: {
        ...cur,
        testsCompleted: cur.testsCompleted + 1,
        questionsAnswered: cur.questionsAnswered + answered,
        correctAnswers: cur.correctAnswers + record.correctCount,
        studyTimeSeconds: cur.studyTimeSeconds + Math.max(0, Math.round(record.timeSpentSeconds || 0)),
      },
    };
    this.saveDailyAnalytics(next);
    return next;
  },

  loadBrainLabSettings(): BrainLabSettings {
    const raw = safeReadJson<Partial<BrainLabSettings> | null>(KEYS.BRAIN_LAB_SETTINGS, null);
    return raw ? { ...DEFAULT_BRAIN_LAB_SETTINGS, ...raw } : DEFAULT_BRAIN_LAB_SETTINGS;
  },

  saveBrainLabSettings(settings: BrainLabSettings): void {
    safeWriteJson(KEYS.BRAIN_LAB_SETTINGS, settings);
  },

  loadBrainLabStats(): BrainLabStats {
    const raw = safeReadJson<Partial<BrainLabStats> | null>(KEYS.BRAIN_LAB_STATS, null);
    return raw ? { ...EMPTY_BRAIN_LAB_STATS, ...raw } : EMPTY_BRAIN_LAB_STATS;
  },

  saveBrainLabStats(stats: BrainLabStats): void {
    safeWriteJson(KEYS.BRAIN_LAB_STATS, stats);
  },

  loadVaultSnapshots(): VaultSnapshotRecord[] {
    const cached = WorkspaceIdbStore.getCached<VaultSnapshotRecord[]>('vault_snapshots');
    const list = cached.hit
      ? cached.value
      : safeReadJson<VaultSnapshotRecord[]>(KEYS.VAULT_SNAPSHOTS, []);
    return [...list].sort((a, b) => b.createdAt - a.createdAt);
  },

  saveVaultSnapshots(snapshots: VaultSnapshotRecord[]): boolean {
    if (hasIndexedDbSupport()) {
      WorkspaceIdbStore.setAndPersist('vault_snapshots', snapshots, () =>
        safeWriteJson(KEYS.VAULT_SNAPSHOTS, snapshots)
      );
      return true;
    }
    return safeWriteJson(KEYS.VAULT_SNAPSHOTS, snapshots);
  },

  addVaultSnapshot(snap: VaultSnapshotRecord): VaultSnapshotRecord[] {
    const existing = this.loadVaultSnapshots();
    const { kept } = pruneVaultSnapshotList([snap, ...existing]);
    const ok = this.saveVaultSnapshots(kept);
    if (!ok) {
      throw new Error('Browser storage quota exceeded while saving snapshot metadata.');
    }
    return kept;
  },

  async addVaultSnapshotWithBlob(snap: VaultSnapshotRecord): Promise<VaultSnapshotRecord[]> {
    const sizeBytes = snap.sizeBytes ?? snap.rawJson.length;
    let storedSnap: VaultSnapshotRecord = {
      ...snap,
      sizeBytes,
    };

    if (snap.rawJson) {
      try {
        await putSnapshotBlobInIdb(snap.id, snap.rawJson);
        storedSnap = {
          ...snap,
          rawJson: '',
          blobStorage: 'idb',
          sizeBytes,
        };
      } catch {
        storedSnap = {
          ...snap,
          blobStorage: 'inline',
          sizeBytes,
        };
      }
    }

    const existing = this.loadVaultSnapshots();
    const { kept, evictedIds } = pruneVaultSnapshotList([storedSnap, ...existing]);
    let saved = this.saveVaultSnapshots(kept);
    if (!saved && storedSnap.blobStorage === 'inline') {
      // Retry keeping only the newest inline snapshots if localStorage is near the 5MB limit
      const compactKept = pruneVaultSnapshotList([
        storedSnap,
        ...existing.filter((s) => s.blobStorage === 'idb').slice(0, 4),
      ]).kept;
      saved = this.saveVaultSnapshots(compactKept);
      if (saved) {
        if (evictedIds.length > 0) {
          try {
            await deleteSnapshotBlobsInIdb(evictedIds);
          } catch {
            // Best-effort cleanup
          }
        }
        return compactKept;
      }
    }
    if (!saved) {
      if (storedSnap.blobStorage === 'idb') {
        try {
          await deleteSnapshotBlobsInIdb([storedSnap.id]);
        } catch {
          // ignore
        }
      }
      throw new Error(
        'Browser storage quota exceeded or IndexedDB unavailable (private browsing?). Export a vault file instead or delete older snapshots.'
      );
    }
    if (evictedIds.length > 0) {
      try {
        await deleteSnapshotBlobsInIdb(evictedIds);
      } catch {
        // Best-effort cleanup of evicted IndexedDB blobs
      }
    }
    return kept;
  },

  async resolveSnapshotRawJson(snap: VaultSnapshotRecord): Promise<string> {
    if (snap.rawJson && snap.rawJson.trim().length > 0) {
      return snap.rawJson;
    }
    try {
      const fromIdb = await getSnapshotBlobFromIdb(snap.id);
      if (fromIdb) return fromIdb;
    } catch {
      // Fall through to missing error below
    }
    throw new Error('Snapshot payload is unavailable in local browser storage.');
  },

  async deleteVaultSnapshotWithBlob(snapshotId: string): Promise<VaultSnapshotRecord[]> {
    const next = this.loadVaultSnapshots().filter((s) => s.id !== snapshotId);
    this.saveVaultSnapshots(next);
    try {
      await deleteSnapshotBlobsInIdb([snapshotId]);
    } catch {
      // Ignore IDB cleanup failures if IDB is unavailable
    }
    return next;
  },

  loadDismissedTips(): string[] {
    return safeReadJson<string[]>(KEYS.DISMISSED_TIPS, []);
  },

  saveDismissedTips(tips: string[]): void {
    safeWriteJson(KEYS.DISMISSED_TIPS, tips);
  },

  loadAutoBackupSchedule(): AutoBackupSchedule {
    const val = safeReadJson<string>(KEYS.AUTO_BACKUP_SCHEDULE, 'OFF');
    if (val === 'ON_CHANGE' || val === 'EVERY_6H' || val === 'DAILY' || val === 'OFF') {
      return val;
    }
    return 'OFF';
  },

  saveAutoBackupSchedule(schedule: AutoBackupSchedule): void {
    safeWriteJson(KEYS.AUTO_BACKUP_SCHEDULE, schedule);
  },

  loadLastAutoBackupAt(): number {
    return safeReadJson<number>(KEYS.LAST_AUTO_BACKUP_AT, 0);
  },

  saveLastAutoBackupAt(ts: number): void {
    safeWriteJson(KEYS.LAST_AUTO_BACKUP_AT, ts);
  },

  loadDashboardPreferences(): DashboardPreferences {
    const raw = safeReadJson<Partial<DashboardPreferences> | null>(KEYS.DASHBOARD_PREFS, null);
    return raw ? { ...DEFAULT_DASHBOARD_PREFERENCES, ...raw } : DEFAULT_DASHBOARD_PREFERENCES;
  },

  saveDashboardPreferences(prefs: DashboardPreferences): void {
    safeWriteJson(KEYS.DASHBOARD_PREFS, prefs);
  },

  resetDashboardPreferences(): DashboardPreferences {
    safeWriteJson(KEYS.DASHBOARD_PREFS, DEFAULT_DASHBOARD_PREFERENCES);
    return DEFAULT_DASHBOARD_PREFERENCES;
  },

  loadExamMode(): ExamMode {
    const raw = safeReadJson<string>(KEYS.EXAM_MODE, 'STANDARD');
    return raw === 'UPSC_CSE' ? 'UPSC_CSE' : 'STANDARD';
  },

  saveExamMode(mode: ExamMode): void {
    safeWriteJson(KEYS.EXAM_MODE, mode === 'UPSC_CSE' ? 'UPSC_CSE' : 'STANDARD');
  },

  loadUpscProfileState(): UpscProfileState {
    const cached = WorkspaceIdbStore.getCached<UpscProfileState>('upsc_profile_state');
    if (cached.hit && cached.value) return cached.value;
    const raw = safeReadJson<Partial<UpscProfileState> | null>(KEYS.UPSC_PROFILE_STATE, null);
    return raw ? { ...createDefaultUpscProfileState(), ...raw } : createDefaultUpscProfileState();
  },

  saveUpscProfileState(state: UpscProfileState): void {
    const next: UpscProfileState = {
      ...createDefaultUpscProfileState(),
      ...state,
      updatedAt: Date.now(),
    };
    WorkspaceIdbStore.setAndPersist('upsc_profile_state', next, () =>
      safeWriteJson(KEYS.UPSC_PROFILE_STATE, next)
    );
  },
};
