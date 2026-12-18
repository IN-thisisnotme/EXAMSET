import React, { useEffect, useMemo, useState } from 'react';
import {
  CalendarClock,
  CheckCircle2,
  CheckSquare,
  ChevronRight,
  Download,
  FolderInput,
  FilePlus2,
  Folder,
  FolderOpen,
  FolderPlus,
  BookMarked,
  Layers,
  Play,
  Search,
  Sliders,
  Square,
  Trash2,
  X,
} from 'lucide-react';
import {
  ExamCountdownTarget,
  FolderItem,
  PaperCategory,
  QuestionPaper,
  AttemptRecord,
} from '../../types/exam';
import { StudyNoteRecord } from '../../types/phase4';
import { DailyStudyAnalytics, PomodoroConfig } from '../../types/phase5';
import { ActiveTab } from '../../types/navigation';
import { type ExamMode } from '../../types/upsc';
import { DEFAULT_DASHBOARD_PREFERENCES, DashboardPreferences } from '../../data/examStore';
import { DashboardWorkspacePanel } from './DashboardWorkspacePanel';
import { useTheme } from '../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../theme/colors';
import { ExamNumberGenerator } from '../../utils/examNumberGenerator';
import { PaperLanguageDetector } from '../../utils/paperLanguageDetector';
import { StudyDateUtils } from '../../utils/studyPlannerEngine';
import { useRouteScrollMemory } from '../../hooks/useRouteScrollMemory';
import {
  captureAndSaveRouteScroll,
  markRouteBack,
  markRouteForward,
} from '../../utils/routeScrollMemory';
import { IosSegmentedControl } from '../IosPrimitives';
import { CreateFolderSheet, IosConfirmAlert, MoveToFolderSheet } from './FolderManagerSheets';

interface FolderManagerTabProps {
  currentPaper: QuestionPaper | null;
  papers: QuestionPaper[];
  folders: FolderItem[];
  countdowns: ExamCountdownTarget[];
  onSelectPaper: (paper: QuestionPaper) => void;
  onNavigateToMaster: () => void;
  onNavigateToStudentPortal: () => void;
  onOpenCreateModal: (folderId?: string) => void;
  onOpenBatchImportModal: (folderId?: string) => void;
  onOpenEditMetadata: (paper: QuestionPaper) => void;
  onOpenCountdownsModal: () => void;
  onCreateFolder: (name: string, color: string, parentId: string | null) => void;
  onDeleteFolder: (folderId: string) => void;
  onMovePapersToFolder: (paperIds: string[], targetFolderId: string) => void;
  onDeletePapers: (paperIds: string[]) => void;
  onTogglePaperCompleted: (paperId: string) => void;
  studyNotes?: StudyNoteRecord[];
  attempts?: AttemptRecord[];
  dailyAnalytics?: Record<string, DailyStudyAnalytics>;
  pomodoroConfig?: PomodoroConfig;
  totalVocabWords?: number;
  dashboardPrefs?: DashboardPreferences;
  onSaveDashboardPrefs?: (prefs: DashboardPreferences) => void;
  onResetDashboardPrefs?: () => void;
  onNavigateTab?: (tab: ActiveTab) => void;
  onOpenKnowledgeNote?: (noteId: string) => void;
  registerBackHandler?: (handler: (() => boolean) | null) => void;
  examMode?: ExamMode;
  upscTargetYear?: number;
  onOpenUpscStudio?: () => void;
}

export const FolderManagerTab: React.FC<FolderManagerTabProps> = ({
  currentPaper,
  papers,
  folders,
  countdowns,
  onSelectPaper,
  onNavigateToMaster,
  onNavigateToStudentPortal,
  onOpenCreateModal,
  onOpenBatchImportModal,
  onOpenEditMetadata,
  onOpenCountdownsModal,
  onCreateFolder,
  onDeleteFolder,
  onMovePapersToFolder,
  onDeletePapers,
  onTogglePaperCompleted,
  studyNotes = [],
  attempts = [],
  dailyAnalytics = {},
  pomodoroConfig = {
    preset: 'CLASSIC_25_5',
    customFocusMinutes: 30,
    customBreakMinutes: 5,
    quietModeEnabled: false,
    chimeEnabled: true,
    browserNotifyEnabled: false,
    dailyFocusGoalMinutes: 120,
  },
  totalVocabWords = 0,
  dashboardPrefs = DEFAULT_DASHBOARD_PREFERENCES,
  onSaveDashboardPrefs = () => {},
  onResetDashboardPrefs = () => {},
  onNavigateTab = () => {},
  onOpenKnowledgeNote,
  registerBackHandler,
  examMode = 'STANDARD',
  upscTargetYear = 2026,
  onOpenUpscStudio,
}) => {
  const { colors, tokens } = useTheme();
  const [activeFolderId, setActiveFolderId] = useState<string>('default');
  const [searchQuery, setSearchQuery] = useState<string>('');
  const [stageFilter, setStageFilter] = useState<'ALL' | 'PENDING' | 'COMPLETED'>('ALL');
  const [categoryFilter, setCategoryFilter] = useState<PaperCategory | 'ALL'>('ALL');
  const [selectedIds, setSelectedIds] = useState<string[]>([]);
  const [isCreatingFolder, setIsCreatingFolder] = useState<boolean>(false);
  // [DEPRECATED 2026-12-18] Reason: inline subfolder bar + native <select> move control replaced by iOS sheets (4B-2e Part 6 Web). Restore if: inline bar is requested.
  const [isMoveSheetOpen, setIsMoveSheetOpen] = useState<boolean>(false);
  const [folderPendingDelete, setFolderPendingDelete] = useState<FolderItem | null>(null);
  const [isBulkDeleteConfirmOpen, setIsBulkDeleteConfirmOpen] = useState<boolean>(false);
  const [countdownNowMs, setCountdownNowMs] = useState<number>(() => Date.now());

  useEffect(() => {
    if (!countdowns.some((cd) => StudyDateUtils.hasExplicitCountdownTime(cd))) return;
    const timer = window.setInterval(() => setCountdownNowMs(Date.now()), 1000);
    return () => window.clearInterval(timer);
  }, [countdowns]);

  const folderById = useMemo(() => new Map(folders.map((f) => [f.id, f])), [folders]);

  const folderRouteKey = `folders:${activeFolderId}`;
  const folderFilterSignature = `${searchQuery.trim()}|${stageFilter}|${categoryFilter}`;

  useRouteScrollMemory({
    routeKey: folderRouteKey,
    filterSignature: folderFilterSignature,
  });

  const navigateFolder = (targetFolderId: string, isBack: boolean) => {
    if (targetFolderId === activeFolderId) return;
    captureAndSaveRouteScroll(folderRouteKey, folderFilterSignature);
    const nextKey = `folders:${targetFolderId}`;
    if (isBack) {
      markRouteBack(nextKey);
    } else {
      markRouteForward(nextKey);
    }
    setActiveFolderId(targetFolderId);
  };

  useEffect(() => {
    if (!registerBackHandler) return;
    const hasSubBack = Boolean(
      isCreatingFolder ||
      isMoveSheetOpen ||
      folderPendingDelete ||
      isBulkDeleteConfirmOpen ||
      searchQuery.trim() ||
      activeFolderId !== 'default'
    );
    if (!hasSubBack) {
      registerBackHandler(null);
      return;
    }
    registerBackHandler(() => {
      if (folderPendingDelete) {
        setFolderPendingDelete(null);
        return true;
      }
      if (isBulkDeleteConfirmOpen) {
        setIsBulkDeleteConfirmOpen(false);
        return true;
      }
      if (isMoveSheetOpen) {
        setIsMoveSheetOpen(false);
        return true;
      }
      if (isCreatingFolder) {
        setIsCreatingFolder(false);
        return true;
      }
      if (searchQuery.trim()) {
        setSearchQuery('');
        return true;
      }
      if (activeFolderId !== 'default') {
        const cur = folderById.get(activeFolderId);
        navigateFolder(cur?.parentId || 'default', true);
        return true;
      }
      return false;
    });
    return () => registerBackHandler(null);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [registerBackHandler, isCreatingFolder, isMoveSheetOpen, folderPendingDelete, isBulkDeleteConfirmOpen, searchQuery, activeFolderId, folderById, folderRouteKey, folderFilterSignature]);

  // Breadcrumb path for active folder
  const breadcrumbs = useMemo(() => {
    const chain: FolderItem[] = [];
    let cur = folderById.get(activeFolderId);
    const seen = new Set<string>();
    while (cur && !seen.has(cur.id)) {
      chain.unshift(cur);
      seen.add(cur.id);
      cur = cur.parentId ? folderById.get(cur.parentId) : undefined;
    }
    if (chain.length === 0 && folders[0]) chain.push(folders[0]);
    return chain;
  }, [activeFolderId, folderById, folders]);

  // Direct child folders under activeFolderId
  const childFolders = useMemo(() => {
    if (activeFolderId === 'default') {
      return folders.filter((f) => f.id !== 'default' && (!f.parentId || f.parentId === 'default'));
    }
    return folders.filter((f) => f.parentId === activeFolderId);
  }, [folders, activeFolderId]);

  const getDescendantFolderIds = (rootId: string): Set<string> => {
    const set = new Set<string>([rootId]);
    let added = true;
    while (added) {
      added = false;
      for (const f of folders) {
        if (f.parentId && set.has(f.parentId) && !set.has(f.id)) {
          set.add(f.id);
          added = true;
        }
      }
    }
    return set;
  };

  const countPapersRecursive = (folderId: string): number => {
    const ids = getDescendantFolderIds(folderId);
    return papers.filter((p) => ids.has(p.metadata.folderId || 'default')).length;
  };

  const filteredPapers = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return papers.filter((p) => {
      const fId = p.metadata.folderId || 'default';
      // When searching globally, search across all folders; otherwise scope to active folder unless in default root
      if (!q && activeFolderId !== 'default' && fId !== activeFolderId) return false;
      if (!q && activeFolderId === 'default' && fId !== 'default') {
        // Show root papers cleanly when clicking root folder; if child folders exist, users click into them
        return false;
      }

      if (stageFilter === 'COMPLETED' && !p.metadata.isCompleted) return false;
      if (stageFilter === 'PENDING' && p.metadata.isCompleted) return false;

      if (categoryFilter !== 'ALL' && p.metadata.manualCategory !== categoryFilter) return false;

      if (q) {
        const metaMatch =
          p.metadata.title.toLowerCase().includes(q) ||
          p.metadata.subject.toLowerCase().includes(q) ||
          p.metadata.targetExam.toLowerCase().includes(q) ||
          (p.metadata.rollNumber || '').includes(q);
        const contentMatch = p.questions.some(
          (item) =>
            item.question.toLowerCase().includes(q) ||
            item.options.a.toLowerCase().includes(q) ||
            item.options.b.toLowerCase().includes(q)
        );
        return metaMatch || contentMatch;
      }
      return true;
    });
  }, [papers, activeFolderId, searchQuery, stageFilter, categoryFilter]);

  const filteredFolderNotes = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return studyNotes.filter((n) => {
      const fId = n.folderId || 'default';
      if (!q && fId !== activeFolderId) return false;
      if (q) {
        return (
          n.title.toLowerCase().includes(q) ||
          n.subject.toLowerCase().includes(q) ||
          (n.course || '').toLowerCase().includes(q)
        );
      }
      return true;
    });
  }, [studyNotes, activeFolderId, searchQuery]);

  const pinnedCountdowns = useMemo(() => countdowns.filter((c) => c.isPinned), [countdowns]);

  const handleToggleSelect = (id: string) => {
    setSelectedIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const handleCreateSubfolder = (name: string, color: string) => {
    if (!name.trim()) return;
    onCreateFolder(name.trim(), color, activeFolderId);
    setIsCreatingFolder(false);
  };

  const handleExportSelectedBundle = () => {
    const chosen = papers.filter((p) => selectedIds.includes(p.metadata.id));
    const list = chosen.length > 0 ? chosen : filteredPapers;
    const blob = new Blob([JSON.stringify({ exportedAt: Date.now(), questionSets: list }, null, 2)], {
      type: 'application/json',
    });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `ExamSet_Bundle_${list.length}_Sets.json`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleExportCohortCsv = () => {
    const chosen = papers.filter((p) => selectedIds.includes(p.metadata.id));
    const list = chosen.length > 0 ? chosen : papers;
    const csv = ExamNumberGenerator.generateCohortManifestCsv(list);
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `ExamSet_Cohort_Manifest.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-5">
      {examMode === 'UPSC_CSE' && onOpenUpscStudio && (
        <div
          className="flex flex-wrap items-center justify-between gap-2 px-3.5 py-2.5 border"
          style={{
            backgroundColor: colors.tealLight,
            borderColor: colors.teal,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
            UPSC CSE Mode Active (Prelims {upscTargetYear}) — Viewing Library Folders
          </div>
          <button
            type="button"
            onClick={onOpenUpscStudio}
            className="min-h-[44px] px-3 py-1.5 text-xs font-extrabold"
            style={{
              backgroundColor: colors.teal,
              color: colors.onAccentText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Open UPSC CSE Studio
          </button>
        </div>
      )}
      {/* Pinned Countdowns Strip (single-level horizontal scroll inside flex container) */}
      <div
        className="flex flex-wrap sm:flex-nowrap items-center justify-between gap-3"
        style={{
          ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
          backgroundColor: colors.blueLight,
        }}
      >
        <div className="es-scroll-row min-w-0 flex-1 gap-2">
          <CalendarClock className="w-4 h-4 flex-shrink-0" style={{ color: colors.teal }} />
          {pinnedCountdowns.length === 0 ? (
            <span className="text-xs font-medium whitespace-nowrap" style={{ color: colors.muted }}>
              No pinned exam target countdowns yet.
            </span>
          ) : (
            pinnedCountdowns.map((cd) => {
              const days = StudyDateUtils.computeCountdownDaysRemaining(cd, countdownNowMs);
              const remMs = StudyDateUtils.computeCountdownRemainingMillis(cd, countdownNowMs);
              const isPast = remMs !== null && remMs < 0;
              const isUrgent = !isPast && days !== null && days <= 7;
              return (
                <span
                  key={cd.id}
                  className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-bold flex-shrink-0"
                  style={{ backgroundColor: colors.surface, border: `1px solid ${colors.border}`, color: colors.inkBold }}
                >
                  <span>{cd.title}</span>
                  <span style={{ color: isPast ? colors.muted : isUrgent ? colors.red : colors.teal }}>
                    {StudyDateUtils.formatCountdownShort(cd, countdownNowMs)}
                  </span>
                </span>
              );
            })
          )}
        </div>
        <button
          type="button"
          onClick={onOpenCountdownsModal}
          className="min-h-[44px] px-3 py-1.5 text-xs font-bold border flex-shrink-0"
          style={{
            borderColor: colors.border,
            backgroundColor: colors.surface,
            color: colors.teal,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          Manage Targets
        </button>
      </div>

      {/* Redesigned Workspace Dashboard (Root View) */}
      {activeFolderId === 'default' && !searchQuery.trim() && (
        <DashboardWorkspacePanel
          papers={papers}
          currentPaper={currentPaper}
          attempts={attempts}
          dailyAnalytics={dailyAnalytics}
          pomodoroConfig={pomodoroConfig}
          studyNotesCount={studyNotes.length}
          totalVocabWords={totalVocabWords}
          prefs={dashboardPrefs}
          onSavePrefs={onSaveDashboardPrefs}
          onResetPrefs={onResetDashboardPrefs}
          onSelectPaper={onSelectPaper}
          onNavigateTab={onNavigateTab}
          onOpenCreateModal={() => onOpenCreateModal(activeFolderId)}
          onOpenBatchImportModal={() => onOpenBatchImportModal(activeFolderId)}
        />
      )}

      {/* Header & Top Actions */}
      <div
        className="flex flex-col md:flex-row md:items-center justify-between gap-3"
        style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
      >
        <div>
          <h3 className="text-base font-bold flex items-center gap-2" style={{ color: colors.inkBold }}>
            <FolderOpen className="w-5 h-5" style={{ color: colors.teal }} />
            Folders & Question Bank Library ({papers.length} sets)
          </h3>
          <p className="text-xs mt-0.5" style={{ color: colors.muted }}>
            Organize nested subject folders, track mock completion, and run cohort exports
          </p>
        </div>

        <div className="es-scroll-row min-w-0 max-w-full gap-2">
          <button
            type="button"
            onClick={() => onOpenCreateModal(activeFolderId)}
            className="min-h-[44px] flex items-center gap-1.5 px-3.5 py-2 text-xs font-bold shadow-sm flex-shrink-0"
            style={{
              backgroundColor: colors.teal,
              color: colors.onAccentText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <FilePlus2 className="w-4 h-4" />
            New Question Set
          </button>
          <button
            type="button"
            onClick={() => onOpenBatchImportModal(activeFolderId)}
            className="min-h-[44px] flex items-center gap-1.5 px-3 py-2 text-xs font-bold border flex-shrink-0"
            style={{
              borderColor: colors.border,
              backgroundColor: colors.surface,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <Layers className="w-3.5 h-3.5" style={{ color: colors.teal }} />
            Batch Import
          </button>
          <button
            type="button"
            onClick={() => setIsCreatingFolder(true)}
            className="min-h-[44px] flex items-center gap-1.5 px-3 py-2 text-xs font-bold border flex-shrink-0"
            style={{
              borderColor: colors.border,
              backgroundColor: colors.surface,
              color: colors.ink,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <FolderPlus className="w-3.5 h-3.5" style={{ color: colors.teal }} />
            New Subfolder
          </button>
        </div>
      </div>

      {/* [DEPRECATED 2026-12-18] Inline Create Subfolder bar removed; see CreateFolderSheet below. */}

      {/* Breadcrumbs + Subfolders Grid */}
      <div className="space-y-3">
        <div className="es-scroll-row min-w-0 max-w-full gap-1 text-xs">
          {breadcrumbs.map((bc, idx) => (
            <React.Fragment key={bc.id}>
              {idx > 0 && <ChevronRight className="w-3.5 h-3.5" style={{ color: colors.muted }} />}
              <button
                type="button"
                onClick={() => navigateFolder(bc.id, true)}
                className="min-h-[44px] px-3 py-1.5 rounded-[10px] font-bold transition"
                style={{
                  backgroundColor: bc.id === activeFolderId ? colors.navyBanner : colors.surfaceVariant,
                  color: bc.id === activeFolderId ? colors.navyBannerText : colors.ink,
                }}
              >
                {bc.name} ({countPapersRecursive(bc.id)})
              </button>
            </React.Fragment>
          ))}
        </div>

        {childFolders.length > 0 && !searchQuery.trim() && (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
            {childFolders.map((f) => (
              <div
                key={f.id}
                data-scroll-anchor={`folder-${f.id}`}
                onClick={() => navigateFolder(f.id, false)}
                className="flex items-center justify-between gap-2 cursor-pointer transition hover:shadow-sm"
                style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
              >
                <div className="flex items-center gap-2.5 min-w-0">
                  <div
                    className="w-8 h-8 rounded-[10px] flex items-center justify-center text-white flex-shrink-0"
                    style={{ backgroundColor: f.color }}
                  >
                    <Folder className="w-4 h-4" />
                  </div>
                  <div className="min-w-0">
                    <div className="text-xs font-bold truncate" style={{ color: colors.inkBold }}>
                      {f.name}
                    </div>
                    <div className="text-[0.65625rem]" style={{ color: colors.muted }}>
                      {countPapersRecursive(f.id)} set(s)
                    </div>
                  </div>
                </div>
                {f.id !== 'default' && (
                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      setFolderPendingDelete(f);
                    }}
                    className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:opacity-80"
                    style={{ color: colors.red }}
                    aria-label="Delete folder"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                )}
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Search & Filters */}
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
        <div className="relative flex-1 max-w-md flex items-center">
          <Search className="w-4 h-4 absolute left-3 pointer-events-none" style={{ color: colors.muted }} />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Deep search title, subject, roll no., or inside questions..."
            className="w-full min-h-[44px] pl-9 pr-11 py-2 rounded-[12px] text-xs focus:outline-none"
            style={{ backgroundColor: colors.surfaceVariant, border: `1px solid ${colors.border}`, color: colors.inkBold }}
          />
          {searchQuery.trim().length > 0 && (
            <button
              type="button"
              onClick={() => setSearchQuery('')}
              aria-label="Clear library search"
              className="absolute right-0 min-w-[44px] min-h-[44px] flex items-center justify-center rounded-r-[12px]"
              style={{ color: colors.muted }}
            >
              <X className="w-4 h-4" />
            </button>
          )}
        </div>

        <div className="es-scroll-row min-w-0 max-w-full gap-2 text-xs">
          {/* [DEPRECATED 2026-12-13] Reason: Chunk 4B-2e Part 5 replaced separate stage filter buttons with shared iOS segmented control. Restore if: standalone stage buttons are preferred.
          {(['ALL', 'PENDING', 'COMPLETED'] as const).map(...)} */}
          <IosSegmentedControl
            ariaLabel="Filter question sets by stage"
            value={stageFilter}
            onChange={setStageFilter}
            options={[
              { id: 'ALL', label: 'All Stages' },
              { id: 'PENDING', label: 'Pending' },
              { id: 'COMPLETED', label: 'Completed' },
            ]}
          />
          <select
            value={categoryFilter}
            onChange={(e) => setCategoryFilter(e.target.value as PaperCategory | 'ALL')}
            aria-label="Filter question sets by category"
            className="min-h-[44px] px-3 py-1.5 rounded-[11px] font-semibold"
            style={{ backgroundColor: colors.surfaceVariant, border: `1px solid ${colors.border}`, color: colors.inkBold }}
          >
            <option value="ALL">All Categories</option>
            <option value="FULL_MOCK">Full Mock</option>
            <option value="SUBJECT_TEST">Subject Test</option>
            <option value="TOPIC_DRILL">Topic Drill</option>
            <option value="PYQ">PYQ</option>
            <option value="REVISION">Revision</option>
          </select>
        </div>
      </div>

      {/* Batch Toolbar (outer flex-wrap eliminates nested es-scroll-row inside es-scroll-row) */}
      {selectedIds.length > 0 && (
        <div
          className="p-3 flex flex-wrap items-center justify-between gap-2 text-xs"
          style={{
            backgroundColor: colors.tealLight,
            border: `1px solid ${colors.teal}`,
            borderRadius: `${tokens.cardRadiusPx}px`,
          }}
        >
          <span className="font-bold flex-shrink-0" style={{ color: colors.tealDark }}>
            {selectedIds.length} paper(s) selected
          </span>
          <div className="es-scroll-row min-w-0 max-w-full gap-2">
            {/* [DEPRECATED 2026-12-18] Native <select> + Move button replaced by MoveToFolderSheet (4B-2e Part 6 Web). */}
            <button
              type="button"
              onClick={() => setIsMoveSheetOpen(true)}
              data-testid="folder-bulk-move-btn"
              aria-label="Move selected papers to a folder"
              className="min-h-[44px] flex items-center gap-1.5 px-3 py-1 font-bold flex-shrink-0"
              style={{
                backgroundColor: colors.teal,
                color: colors.onAccentText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <FolderInput className="w-3.5 h-3.5" />
              Move to…
            </button>
            <button
              type="button"
              onClick={handleExportSelectedBundle}
              className="min-h-[44px] px-3 py-1 font-bold border flex-shrink-0"
              style={{
                borderColor: colors.border,
                backgroundColor: colors.surface,
                color: colors.ink,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Download className="w-3 h-3 inline mr-1" />
              Export Bundle
            </button>
            <button
              type="button"
              onClick={handleExportCohortCsv}
              className="min-h-[44px] px-3 py-1 font-bold border flex-shrink-0"
              style={{
                borderColor: colors.border,
                backgroundColor: colors.surface,
                color: colors.ink,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Cohort CSV
            </button>
            <button
              type="button"
              onClick={() => setIsBulkDeleteConfirmOpen(true)}
              data-testid="folder-bulk-delete-btn"
              className="min-h-[44px] px-3 py-1 font-bold text-white flex-shrink-0"
              style={{
                backgroundColor: colors.red,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Delete
            </button>
            <button
              type="button"
              onClick={() => setSelectedIds([])}
              className="min-h-[44px] px-2 font-semibold flex-shrink-0"
              style={{ color: colors.muted }}
            >
              Clear
            </button>
          </div>
        </div>
      )}

      {/* Papers List */}
      <div className="space-y-2.5">
        {filteredPapers.length === 0 ? (
          <div
            className="p-8 rounded-xl text-center space-y-2 border-2 border-dashed"
            style={{ borderColor: colors.border, backgroundColor: colors.surfaceVariant }}
          >
            <div className="text-sm font-bold" style={{ color: colors.inkBold }}>
              No question sets in this view
            </div>
            <p className="text-xs" style={{ color: colors.muted }}>
              Create a new question set or batch-import files into "{folderById.get(activeFolderId)?.name || 'Root'}".
            </p>
          </div>
        ) : (
          filteredPapers.map((p) => {
            const isActive = Boolean(currentPaper && p.metadata.id === currentPaper.metadata.id);
            const isChecked = selectedIds.includes(p.metadata.id);
            const langs = PaperLanguageDetector.detectLanguages(
              p.questions.slice(0, 5).map((q) => q.question).join('\n'),
              p.metadata.title
            );

            return (
              <div
                key={p.metadata.id}
                data-scroll-anchor={`paper-${p.metadata.id}`}
                className="flex flex-col md:flex-row md:items-center justify-between gap-3 transition"
                style={resolveCardSurfaceCss(colors, tokens, { selected: isActive, includePadding: true })}
              >
                <div className="flex items-start gap-3 min-w-0 flex-1">
                  <button
                    type="button"
                    onClick={() => handleToggleSelect(p.metadata.id)}
                    className="min-w-[44px] min-h-[44px] -ml-2 -mt-2 flex items-center justify-center rounded-lg flex-shrink-0"
                    style={{ color: isChecked ? colors.teal : colors.muted }}
                    aria-label="Select paper"
                  >
                    {isChecked ? <CheckSquare className="w-4 h-4" /> : <Square className="w-4 h-4" />}
                  </button>
                  <div className="min-w-0 flex-1 space-y-1">
                    <div className="es-scroll-row min-w-0 max-w-full gap-2">
                      <span className="text-sm font-bold" style={{ color: colors.inkBold }} title={p.metadata.title}>
                        {p.metadata.title}
                      </span>
                      {isActive && (
                        <span
                          className="px-2 py-0.5 rounded-full text-[0.625rem] font-bold"
                          style={{ backgroundColor: colors.teal, color: colors.onAccentText }}
                        >
                          Active
                        </span>
                      )}
                      {p.metadata.isCompleted && (
                        <span
                          className="px-2 py-0.5 rounded-full text-[0.625rem] font-bold"
                          style={{ backgroundColor: colors.badgeSuccessBg, color: colors.badgeSuccessText }}
                        >
                          ✓ Completed
                        </span>
                      )}
                      {p.metadata.manualCategory && (
                        <span
                          className="px-2 py-0.5 rounded text-[0.625rem] font-bold"
                          style={{ backgroundColor: colors.purpleLight, color: colors.purple }}
                        >
                          {p.metadata.manualCategory.replace('_', ' ')}
                        </span>
                      )}
                    </div>
                    <div className="text-xs es-scroll-row min-w-0 max-w-full gap-2" style={{ color: colors.inkMuted }}>
                      <span>{p.metadata.subject}</span>
                      <span>•</span>
                      <span>{p.questions.length} Qs</span>
                      <span>•</span>
                      <span className="font-mono">Set {p.metadata.setNumber}</span>
                      <span>•</span>
                      <span className="font-mono">Roll {p.metadata.rollNumber || '0000000001'}</span>
                      <span>•</span>
                      <span>{langs.join('/')}</span>
                    </div>
                  </div>
                </div>

                <div className="es-scroll-row min-w-0 max-w-full gap-1.5">
                  <button
                    type="button"
                    onClick={() => onTogglePaperCompleted(p.metadata.id)}
                    aria-label={p.metadata.isCompleted ? 'Mark Pending' : 'Mark Completed'}
                    className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-[10px] border text-xs"
                    title={p.metadata.isCompleted ? 'Mark Pending' : 'Mark Completed'}
                    style={{
                      borderColor: colors.border,
                      backgroundColor: p.metadata.isCompleted ? colors.greenLight : colors.surface,
                      color: p.metadata.isCompleted ? colors.green : colors.muted,
                    }}
                  >
                    <CheckCircle2 className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => onOpenEditMetadata(p)}
                    aria-label="Edit Metadata & Marking"
                    className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-[10px] border text-xs"
                    title="Edit Metadata & Marking"
                    style={{ borderColor: colors.border, backgroundColor: colors.surface, color: colors.ink }}
                  >
                    <Sliders className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      onSelectPaper(p);
                      onNavigateToMaster();
                    }}
                    className="min-h-[44px] px-3.5 py-1.5 rounded-[10px] text-xs font-bold border"
                    style={{ borderColor: colors.border, backgroundColor: colors.surface, color: colors.inkBold }}
                  >
                    Inspect
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      onSelectPaper(p);
                      onNavigateToStudentPortal();
                    }}
                    className="min-h-[44px] flex items-center gap-1 px-3.5 py-1.5 rounded-[10px] text-xs font-bold"
                    style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
                  >
                    <Play className="w-3 h-3" />
                    Practice
                  </button>
                </div>
              </div>
            );
          })
        )}
      </div>

      {/* Linked Knowledge Sets inside Active Folder */}
      {filteredFolderNotes.length > 0 && (
        <div
          className="p-4 rounded-xl border space-y-2.5"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
        >
          <div className="flex items-center justify-between gap-2">
            <h4 className="text-xs font-black uppercase tracking-wider flex items-center gap-1.5" style={{ color: colors.tealDark }}>
              <BookMarked className="w-3.5 h-3.5" />
              Knowledge Sets in This Folder ({filteredFolderNotes.length})
            </h4>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-2.5">
            {filteredFolderNotes.map((note) => (
              <div
                key={note.id}
                data-scroll-anchor={`folder-note-${note.id}`}
                onClick={() => onOpenKnowledgeNote?.(note.id)}
                className={`p-3 rounded-xl border flex items-center justify-between gap-2 transition ${
                  onOpenKnowledgeNote ? 'cursor-pointer hover:shadow-sm' : ''
                }`}
                style={{ backgroundColor: colors.surface, borderColor: colors.border }}
              >
                <div className="min-w-0 flex-1">
                  <div className="text-xs font-bold truncate" style={{ color: colors.inkBold }}>
                    {note.title}
                  </div>
                  <div className="text-[0.6875rem] truncate" style={{ color: colors.muted }}>
                    {(note.course || '').trim() ? `${note.course} › ` : ''}
                    {note.subject}
                  </div>
                </div>
                {onOpenKnowledgeNote && (
                  <span
                    className="px-2.5 py-1 rounded-lg text-[0.6875rem] font-bold flex-shrink-0"
                    style={{ backgroundColor: colors.tealLight, color: colors.tealDark }}
                  >
                    Study
                  </span>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      <CreateFolderSheet
        isOpen={isCreatingFolder}
        parentName={folderById.get(activeFolderId)?.name || 'Root'}
        onClose={() => setIsCreatingFolder(false)}
        onCreate={handleCreateSubfolder}
      />

      <MoveToFolderSheet
        isOpen={isMoveSheetOpen}
        folders={folders}
        itemCount={selectedIds.length}
        onClose={() => setIsMoveSheetOpen(false)}
        onMove={(targetId) => {
          onMovePapersToFolder(selectedIds, targetId);
          setSelectedIds([]);
        }}
      />

      {/* [DEPRECATED 2026-12-18] window.confirm prompts replaced by IosConfirmAlert (4B-2e Part 6 Web). */}
      <IosConfirmAlert
        isOpen={folderPendingDelete !== null}
        testId="folder-delete-alert"
        title={`Delete “${folderPendingDelete?.name ?? ''}”?`}
        message="Papers inside this folder will move to its parent folder."
        confirmLabel="Delete"
        onCancel={() => setFolderPendingDelete(null)}
        onConfirm={() => {
          const f = folderPendingDelete;
          setFolderPendingDelete(null);
          if (!f) return;
          onDeleteFolder(f.id);
          if (activeFolderId === f.id) navigateFolder(f.parentId || 'default', true);
        }}
      />

      <IosConfirmAlert
        isOpen={isBulkDeleteConfirmOpen}
        testId="folder-bulk-delete-alert"
        title={`Delete ${selectedIds.length} ${selectedIds.length === 1 ? 'paper' : 'papers'}?`}
        message="This removes the selected question sets from your library."
        confirmLabel="Delete"
        onCancel={() => setIsBulkDeleteConfirmOpen(false)}
        onConfirm={() => {
          setIsBulkDeleteConfirmOpen(false);
          onDeletePapers(selectedIds);
          setSelectedIds([]);
        }}
      />
    </div>
  );
};

export default FolderManagerTab;
