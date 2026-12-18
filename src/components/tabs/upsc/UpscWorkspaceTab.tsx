import React, { useEffect, useMemo, useState } from 'react';
import {
  Archive,
  BarChart3,
  Bookmark,
  BookOpen,
  CalendarClock,
  ChevronDown,
  ChevronUp,
  Clock,
  FilePlus2,
  FolderOpen,
  Layers,
  Play,
  Search,
  Settings,
  Sliders,
  Sparkles,
  Upload,
  X,
} from 'lucide-react';
import { AttemptRecord, QuestionItem, QuestionPaper } from '../../../types/exam';
import { StudyNoteRecord } from '../../../types/phase4';
import { StudyDocumentRecord } from '../../../types/studyDocs';
import { ActiveTab } from '../../../types/navigation';
import {
  UPSC_PRELIMS_SUBJECTS,
  type UpscPaperTarget,
  type UpscProfileState,
} from '../../../types/upsc';
import {
  assembleCustomUpscPaper,
  assembleDueAgainUpscPaper,
  buildDueAgainQueue,
  buildUpscQuestionKey,
  classifyPaperTarget,
  computePrelimsAnalytics,
  computePrelimsCountdown,
  extractPyqItems,
  findRelatedSameConceptQuestions,
  type UpscPyqItem,
} from '../../../utils/upscWorkspaceEngine';
import { useTheme } from '../../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../../theme/colors';
import { UpscCustomBuilderWizard } from './UpscCustomBuilderWizard';
import { UpscSyllabusModulesView } from './UpscSyllabusModulesView';
import { UpscAnalyticsView, UpscDueAgainView } from './UpscAnalyticsAndDueAgainView';

type UpscWorkspaceSection =
  | 'OVERVIEW'
  | 'PYQ'
  | 'TEST_SERIES'
  | 'BUILDER'
  | 'DUE_AGAIN'
  | 'ANALYTICS'
  | 'SYLLABUS';

interface UpscWorkspaceTabProps {
  papers: QuestionPaper[];
  currentPaper: QuestionPaper | null;
  attempts: AttemptRecord[];
  studyNotes: StudyNoteRecord[];
  studyDocuments: StudyDocumentRecord[];
  upscProfileState: UpscProfileState;
  onToggleBookmark: (questionKey: string) => void;
  onToggleMistakeResolved?: (questionKey: string) => void;
  onSelectPaper: (paper: QuestionPaper) => void;
  onLaunchCustomTest: (
    paper: QuestionPaper,
    config: { timed: boolean; durationMinutes: number; shuffleOptions: boolean }
  ) => void;
  onOpenCreateModal: () => void;
  onOpenBatchImportModal: () => void;
  onNavigateTab: (tab: ActiveTab) => void;
  onOpenKnowledgeNote: (noteId: string) => void;
  onOpenStudyDocument: (docId: string) => void;
  onOpenAppearanceSettings: () => void;
  registerBackHandler?: (handler: (() => boolean) | null) => void;
}

export const UpscWorkspaceTab: React.FC<UpscWorkspaceTabProps> = ({
  papers,
  currentPaper,
  attempts,
  studyNotes,
  studyDocuments,
  upscProfileState,
  onToggleBookmark,
  onToggleMistakeResolved,
  onSelectPaper,
  onLaunchCustomTest,
  onOpenCreateModal,
  onOpenBatchImportModal,
  onNavigateTab,
  onOpenKnowledgeNote,
  onOpenStudyDocument,
  onOpenAppearanceSettings,
  registerBackHandler,
}) => {
  const { colors, tokens } = useTheme();
  const [section, setSection] = useState<UpscWorkspaceSection>('OVERVIEW');
  const [pyqPaperFilter, setPyqPaperFilter] = useState<'ALL' | UpscPaperTarget>('ALL');
  const [pyqYearFilter, setPyqYearFilter] = useState<number | 'ALL'>('ALL');
  const [pyqSubjectFilter, setPyqSubjectFilter] = useState<string>('ALL');
  const [pyqBookmarksOnly, setPyqBookmarksOnly] = useState<boolean>(false);
  const [pyqQuery, setPyqQuery] = useState<string>('');
  const [relatedSource, setRelatedSource] = useState<QuestionItem | null>(null);
  const [expandedSubjectIds, setExpandedSubjectIds] = useState<Record<string, boolean>>({});
  const [builderSeedSubject, setBuilderSeedSubject] = useState<string>('ALL');
  const [builderSeedPaper, setBuilderSeedPaper] = useState<UpscPaperTarget>(
    upscProfileState.preferredPaper
  );

  useEffect(() => {
    if (!registerBackHandler) return;
    const hasSubBack = Boolean(relatedSource || section !== 'OVERVIEW');
    if (!hasSubBack) {
      registerBackHandler(null);
      return;
    }
    registerBackHandler(() => {
      if (relatedSource) {
        setRelatedSource(null);
        return true;
      }
      if (section !== 'OVERVIEW') {
        setSection('OVERVIEW');
        return true;
      }
      return false;
    });
    return () => registerBackHandler(null);
  }, [registerBackHandler, relatedSource, section]);

  const countdown = useMemo(
    () => computePrelimsCountdown(upscProfileState.targetYear),
    [upscProfileState.targetYear]
  );

  const allItems = useMemo(
    () => extractPyqItems(papers, upscProfileState, false),
    [papers, upscProfileState]
  );

  const analyticsSummary = useMemo(
    () => computePrelimsAnalytics(papers, attempts, upscProfileState),
    [papers, attempts, upscProfileState]
  );

  const dueAgainQueue = useMemo(
    () => buildDueAgainQueue(papers, attempts, upscProfileState),
    [papers, attempts, upscProfileState]
  );

  const gsCount = useMemo(
    () => allItems.filter((i) => i.paperTarget === 'GS_PAPER_I').length,
    [allItems]
  );
  const csatCount = useMemo(
    () => allItems.filter((i) => i.paperTarget === 'CSAT_PAPER_II').length,
    [allItems]
  );

  const availableYears = useMemo(() => {
    const yrs = new Set<number>();
    allItems.forEach((i) => {
      if (i.year) yrs.add(i.year);
    });
    return Array.from(yrs).sort((a, b) => b - a);
  }, [allItems]);

  const filteredPyqItems = useMemo(() => {
    const q = pyqQuery.trim().toLowerCase();
    return allItems.filter((item) => {
      if (pyqPaperFilter !== 'ALL' && item.paperTarget !== pyqPaperFilter) return false;
      if (pyqYearFilter !== 'ALL' && item.year !== pyqYearFilter) return false;
      if (pyqSubjectFilter !== 'ALL' && item.subjectId !== pyqSubjectFilter) return false;
      if (pyqBookmarksOnly && !item.isBookmarked) return false;
      if (q) {
        const hay = `${item.paperTitle} ${item.subjectName} ${item.question.question} ${item.question.explanation || ''}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });
  }, [allItems, pyqPaperFilter, pyqYearFilter, pyqSubjectFilter, pyqBookmarksOnly, pyqQuery]);

  const relatedQuestions = useMemo(() => {
    if (!relatedSource) return [];
    return findRelatedSameConceptQuestions(relatedSource, papers, 6);
  }, [relatedSource, papers]);

  const subjectItemCounts = useMemo(() => {
    const counts: Record<string, number> = {};
    allItems.forEach((item) => {
      counts[item.subjectId] = (counts[item.subjectId] || 0) + 1;
    });
    return counts;
  }, [allItems]);

  const startSubjectDrill = (subId: string, paperTarget: UpscPaperTarget) => {
    const count = subjectItemCounts[subId] || 0;
    if (count > 0) {
      const assembled = assembleCustomUpscPaper(papers, attempts, upscProfileState, {
        paperTarget,
        goal: 'SUBJECT_DRILL',
        subjectId: subId,
        topic: 'ALL',
        questionCount: Math.min(25, count),
        timed: true,
        durationMinutes: Math.max(15, Math.min(45, count * 2)),
        shuffleOptions: false,
      });
      if (assembled.questions.length > 0) {
        onLaunchCustomTest(assembled, {
          timed: true,
          durationMinutes: assembled.metadata.durationMinutes ?? 30,
          shuffleOptions: false,
        });
        return;
      }
    }
    setBuilderSeedSubject(subId);
    setBuilderSeedPaper(paperTarget);
    setSection('BUILDER');
  };

  const paperTargetForId = (paperId: string) => papers.find((p) => p.metadata.id === paperId);

  const unresolvedAttemptCount = useMemo(() => {
    const paperMap = new Map(papers.map((p) => [p.metadata.id, p]));
    const resolvedSet = new Set(upscProfileState.resolvedMistakeKeys);
    const wrongKeys = new Set<string>();
    attempts.forEach((att) => {
      const p = paperMap.get(att.paperId);
      if (!p) return;
      p.questions.forEach((q) => {
        const ans = att.submittedAnswers?.[q.num];
        if (ans && ans.trim() && q.correctAnswer && ans.trim().toUpperCase() !== q.correctAnswer.trim().toUpperCase()) {
          const k = buildUpscQuestionKey(q.question);
          if (!resolvedSet.has(k)) wrongKeys.add(k);
        }
      });
    });
    return wrongKeys.size;
  }, [papers, attempts, upscProfileState.resolvedMistakeKeys]);

  return (
    <div className="space-y-4">
      {/* Prelims Countdown Hero Banner */}
      <div
        className="p-4 sm:p-5 border flex flex-col md:flex-row md:items-center justify-between gap-4"
        style={{
          backgroundColor: colors.navyBanner,
          color: colors.navyBannerText,
          borderColor: colors.teal,
          borderRadius: `${tokens.cardRadiusPx}px`,
        }}
      >
        <div className="space-y-1.5 min-w-0">
          <div className="flex flex-wrap items-center gap-2">
            <span
              className="text-[0.65rem] font-extrabold uppercase tracking-wider px-2.5 py-0.5"
              style={{
                backgroundColor: colors.teal,
                color: colors.onAccentText,
                borderRadius: `${tokens.pillRadiusPx}px`,
              }}
            >
              UPSC CSE Studio • Offline
            </span>
            <span className="text-xs font-semibold opacity-90 flex items-center gap-1">
              <CalendarClock className="w-3.5 h-3.5" />
              Prelims {countdown.targetYear}: {countdown.targetDateLabel}
            </span>
          </div>
          <h2 className="text-lg sm:text-xl font-black tracking-tight">
            {countdown.isPast
              ? `Prelims ${countdown.targetYear} Window Completed`
              : `${countdown.daysRemaining} Days Left for Prelims ${countdown.targetYear}`}
          </h2>
          <p className="text-xs opacity-85">
            GS Paper I (+2, −2/3) &amp; CSAT Paper II (+2.5, −5/6) • {allItems.length} questions indexed in your local library
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2 flex-shrink-0">
          <button
            type="button"
            onClick={() => onNavigateTab('folders')}
            className="min-h-[44px] px-3.5 py-2 text-xs font-bold flex items-center gap-1.5 border border-white/25 bg-white/10 hover:bg-white/15"
            style={{ borderRadius: `${tokens.controlRadiusPx}px` }}
          >
            <FolderOpen className="w-4 h-4" />
            <span>Library Folders</span>
          </button>
          <button
            type="button"
            onClick={onOpenAppearanceSettings}
            className="min-h-[44px] px-3.5 py-2 text-xs font-bold flex items-center gap-1.5 border border-white/25 bg-white/10 hover:bg-white/15"
            style={{ borderRadius: `${tokens.controlRadiusPx}px` }}
          >
            <Settings className="w-4 h-4" />
            <span>Mode &amp; Year</span>
          </button>
        </div>
      </div>

      {/* Section Navigation Pills */}
      <div className="es-scroll-row gap-1.5 pb-1">
        {(
          [
            { id: 'OVERVIEW' as const, label: 'Overview', icon: <Sparkles className="w-3.5 h-3.5" /> },
            { id: 'PYQ' as const, label: `Prelims PYQ (${allItems.length})`, icon: <Search className="w-3.5 h-3.5" /> },
            { id: 'TEST_SERIES' as const, label: '11-Subject Series', icon: <Layers className="w-3.5 h-3.5" /> },
            { id: 'BUILDER' as const, label: 'Custom Builder', icon: <Sliders className="w-3.5 h-3.5" /> },
            { id: 'DUE_AGAIN' as const, label: `Due Again (${dueAgainQueue.length})`, icon: <Clock className="w-3.5 h-3.5" /> },
            { id: 'ANALYTICS' as const, label: 'Analytics', icon: <BarChart3 className="w-3.5 h-3.5" /> },
            { id: 'SYLLABUS' as const, label: 'Syllabus Modules', icon: <BookOpen className="w-3.5 h-3.5" /> },
          ]
        ).map((tab) => {
          const active = section === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              data-testid={`upsc-section-${tab.id.toLowerCase()}`}
              onClick={() => setSection(tab.id)}
              className="min-h-[44px] px-3.5 py-2 text-xs font-bold flex items-center gap-1.5 whitespace-nowrap border transition"
              style={{
                backgroundColor: active ? colors.teal : colors.surfaceVariant,
                color: active ? colors.onAccentText : colors.inkBold,
                borderColor: active ? colors.teal : colors.border,
                borderRadius: `${tokens.pillRadiusPx}px`,
              }}
            >
              {tab.icon}
              <span>{tab.label}</span>
            </button>
          );
        })}
      </div>

      {/* 1. OVERVIEW */}
      {section === 'OVERVIEW' && (
        <div className="space-y-4">
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-3">
            {[
              { label: 'GS Paper I Qs', value: `${gsCount}`, sub: '+2, −2/3 exact' },
              { label: 'CSAT Paper II Qs', value: `${csatCount}`, sub: '+2.5, −5/6 exact' },
              {
                label: 'Bookmarked Qs',
                value: `${upscProfileState.bookmarkedQuestionKeys.length}`,
                sub: 'Tap to revise',
                action: () => setSection('DUE_AGAIN'),
              },
              {
                label: 'Mistakes Queue',
                value: `${unresolvedAttemptCount}`,
                sub: 'Unresolved errors',
                action: () => setSection('DUE_AGAIN'),
              },
            ].map((stat) => (
              <button
                key={stat.label}
                type="button"
                onClick={stat.action}
                className="text-left min-h-[84px] flex flex-col justify-between"
                style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
              >
                <div className="text-[0.7rem] font-bold uppercase tracking-wider" style={{ color: colors.muted }}>
                  {stat.label}
                </div>
                <div className="text-2xl font-black tabular-nums mt-1" style={{ color: colors.inkBold }}>
                  {stat.value}
                </div>
                <div className="text-[0.6875rem] mt-0.5" style={{ color: colors.tealDark }}>
                  {stat.sub}
                </div>
              </button>
            ))}
          </div>

          {currentPaper && (
            <div
              className="flex flex-wrap items-center justify-between gap-3"
              style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
            >
              <div className="min-w-0">
                <div className="text-[0.6875rem] font-bold uppercase tracking-wider" style={{ color: colors.tealDark }}>
                  Active Question Set (
                  {classifyPaperTarget(
                    currentPaper.metadata.title,
                    currentPaper.metadata.subject,
                    currentPaper.metadata.topic,
                    currentPaper.metadata.targetExam,
                    currentPaper.metadata.markingScheme
                  ) === 'CSAT_PAPER_II'
                    ? 'CSAT II'
                    : 'GS I'}
                  )
                </div>
                <div className="text-sm font-extrabold truncate" style={{ color: colors.inkBold }}>
                  {currentPaper.metadata.title} ({currentPaper.questions.length} Qs)
                </div>
              </div>
              <button
                type="button"
                onClick={() => onNavigateTab('student_portal')}
                className="min-h-[44px] px-4 py-2 text-xs font-bold flex items-center gap-1.5"
                style={{
                  backgroundColor: colors.teal,
                  color: colors.onAccentText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <Play className="w-4 h-4" />
                <span>Open Test Portal</span>
              </button>
            </div>
          )}

          {papers.length === 0 ? (
            <div
              className="text-center space-y-3 py-8 px-4"
              style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
            >
              <h3 className="text-base font-extrabold" style={{ color: colors.inkBold }}>
                Your UPSC CSE Workspace is Ready
              </h3>
              <p className="text-xs max-w-md mx-auto" style={{ color: colors.muted }}>
                ExamSet never injects pre-baked or copyrighted question dumps. Import your UPSC Prelims GS I / CSAT II sets, paste structured MCQs, or restore an existing Backup Vault.
              </p>
              <div className="flex flex-wrap items-center justify-center gap-2 pt-1">
                <button
                  type="button"
                  onClick={onOpenCreateModal}
                  className="min-h-[48px] px-4 py-2 text-xs font-bold flex items-center gap-1.5"
                  style={{
                    backgroundColor: colors.teal,
                    color: colors.onAccentText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <FilePlus2 className="w-4 h-4" />
                  <span>Create / Paste MCQ Set</span>
                </button>
                <button
                  type="button"
                  onClick={onOpenBatchImportModal}
                  className="min-h-[48px] px-4 py-2 text-xs font-bold border flex items-center gap-1.5"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Upload className="w-4 h-4" />
                  <span>Batch Import JSON / Text</span>
                </button>
                <button
                  type="button"
                  onClick={() => onNavigateTab('backup_vault')}
                  className="min-h-[48px] px-4 py-2 text-xs font-bold border flex items-center gap-1.5"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    color: colors.tealDark,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Archive className="w-4 h-4" />
                  <span>Restore Vault</span>
                </button>
              </div>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
              {[
                {
                  title: 'Build Custom Drill',
                  desc: '3-step What → Questions → Start builder with exact GS I & CSAT II fractions',
                  btn: 'Open Builder',
                  onClick: () => setSection('BUILDER'),
                },
                {
                  title: '11-Subject Test Series',
                  desc: 'Browse 8 GS Paper I subjects + 3 CSAT Paper II sections with topic counts',
                  btn: 'Browse Series',
                  onClick: () => setSection('TEST_SERIES'),
                },
                {
                  title: 'Prelims PYQ & Concept Links',
                  desc: 'Filter imported questions by year, subject, keyword & related concepts',
                  btn: 'Open PYQ Browser',
                  onClick: () => setSection('PYQ'),
                },
              ].map((card) => (
                <div
                  key={card.title}
                  className="flex flex-col justify-between gap-3"
                  style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
                >
                  <div>
                    <h4 className="text-sm font-extrabold" style={{ color: colors.inkBold }}>
                      {card.title}
                    </h4>
                    <p className="text-xs mt-1 leading-snug" style={{ color: colors.muted }}>
                      {card.desc}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={card.onClick}
                    className="min-h-[44px] px-3.5 py-2 text-xs font-bold border"
                    style={{
                      backgroundColor: colors.tealLight,
                      borderColor: colors.teal,
                      color: colors.tealDark,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    {card.btn}
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* 2. PRELIMS PYQ BROWSER */}
      {section === 'PYQ' && (
        <div className="space-y-3">
          <div
            className="space-y-3"
            style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
          >
            <div className="flex flex-wrap gap-2">
              <div className="relative flex-1 min-w-[200px]">
                <Search className="w-4 h-4 absolute left-3 top-3.5" style={{ color: colors.muted }} />
                <input
                  type="text"
                  value={pyqQuery}
                  onChange={(e) => setPyqQuery(e.target.value)}
                  placeholder="Search question text, explanation, or set title..."
                  className="w-full min-h-[44px] pl-9 pr-8 py-2 text-xs border"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                />
                {pyqQuery && (
                  <button
                    type="button"
                    onClick={() => setPyqQuery('')}
                    className="absolute right-1 top-1 min-w-[36px] min-h-[36px] flex items-center justify-center"
                    aria-label="Clear PYQ search"
                  >
                    <X className="w-3.5 h-3.5" style={{ color: colors.muted }} />
                  </button>
                )}
              </div>

              <select
                aria-label="Filter by UPSC paper"
                value={pyqPaperFilter}
                onChange={(e) => setPyqPaperFilter(e.target.value as 'ALL' | UpscPaperTarget)}
                className="min-h-[44px] px-3 py-2 text-xs font-semibold border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <option value="ALL">All Papers</option>
                <option value="GS_PAPER_I">GS Paper I</option>
                <option value="CSAT_PAPER_II">CSAT Paper II</option>
              </select>

              <select
                aria-label="Filter by UPSC subject"
                value={pyqSubjectFilter}
                onChange={(e) => setPyqSubjectFilter(e.target.value)}
                className="min-h-[44px] px-3 py-2 text-xs font-semibold border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <option value="ALL">All Subjects</option>
                {UPSC_PRELIMS_SUBJECTS.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name}
                  </option>
                ))}
              </select>

              <button
                type="button"
                aria-pressed={pyqBookmarksOnly}
                onClick={() => setPyqBookmarksOnly((v) => !v)}
                className="min-h-[44px] px-3 py-2 text-xs font-bold border flex items-center gap-1.5"
                style={{
                  backgroundColor: pyqBookmarksOnly ? colors.teal : colors.surfaceVariant,
                  color: pyqBookmarksOnly ? colors.onAccentText : colors.inkBold,
                  borderColor: pyqBookmarksOnly ? colors.teal : colors.border,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <Bookmark className="w-3.5 h-3.5" />
                <span>Bookmarked</span>
              </button>
            </div>

            {availableYears.length > 0 && (
              <div className="es-scroll-row gap-1.5">
                <button
                  type="button"
                  onClick={() => setPyqYearFilter('ALL')}
                  className="min-h-[38px] px-3 py-1 text-xs font-bold border"
                  style={{
                    backgroundColor: pyqYearFilter === 'ALL' ? colors.teal : colors.surfaceVariant,
                    color: pyqYearFilter === 'ALL' ? colors.onAccentText : colors.inkBold,
                    borderColor: pyqYearFilter === 'ALL' ? colors.teal : colors.border,
                    borderRadius: `${tokens.pillRadiusPx}px`,
                  }}
                >
                  All Years
                </button>
                {availableYears.map((yr) => (
                  <button
                    key={yr}
                    type="button"
                    onClick={() => setPyqYearFilter(yr)}
                    className="min-h-[38px] px-3 py-1 text-xs font-bold tabular-nums border"
                    style={{
                      backgroundColor: pyqYearFilter === yr ? colors.teal : colors.surfaceVariant,
                      color: pyqYearFilter === yr ? colors.onAccentText : colors.inkBold,
                      borderColor: pyqYearFilter === yr ? colors.teal : colors.border,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    {yr}
                  </button>
                ))}
              </div>
            )}
          </div>

          {filteredPyqItems.length === 0 ? (
            <div
              className="text-center py-8 px-4 space-y-2.5"
              style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
            >
              <div className="text-sm font-bold" style={{ color: colors.inkBold }}>
                {papers.length === 0
                  ? 'Import PYQ or UPSC Question Sets to Browse Here'
                  : 'No questions match your current filters'}
              </div>
              <div className="flex flex-wrap justify-center gap-2">
                <button
                  type="button"
                  onClick={onOpenCreateModal}
                  className="min-h-[44px] px-4 py-2 text-xs font-bold"
                  style={{
                    backgroundColor: colors.teal,
                    color: colors.onAccentText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  Create Set
                </button>
                <button
                  type="button"
                  onClick={onOpenBatchImportModal}
                  className="min-h-[44px] px-4 py-2 text-xs font-bold border"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  Import Sets
                </button>
              </div>
            </div>
          ) : (
            <div className="space-y-2.5">
              {filteredPyqItems.slice(0, 60).map((item: UpscPyqItem, idx: number) => (
                <div
                  key={`${item.paperId}_${item.question.id}_${idx}`}
                  className="space-y-2"
                  style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
                >
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex flex-wrap items-center gap-1.5 text-[0.6875rem] font-bold">
                      <span
                        className="px-2 py-0.5"
                        style={{
                          backgroundColor: colors.tealLight,
                          color: colors.tealDark,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                        }}
                      >
                        {item.subjectName}
                      </span>
                      {item.year && (
                        <span
                          className="px-2 py-0.5 border tabular-nums"
                          style={{
                            backgroundColor: colors.surfaceVariant,
                            borderColor: colors.border,
                            color: colors.inkBold,
                            borderRadius: `${tokens.pillRadiusPx}px`,
                          }}
                        >
                          {item.year}
                        </span>
                      )}
                      <span style={{ color: colors.muted }}>{item.paperTitle}</span>
                    </div>

                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => onToggleBookmark(item.questionKey)}
                        className="min-h-[40px] min-w-[40px] px-2.5 py-1 text-xs font-bold border flex items-center gap-1"
                        style={{
                          backgroundColor: item.isBookmarked ? colors.amberLight : colors.surfaceVariant,
                          borderColor: item.isBookmarked ? colors.amber : colors.border,
                          color: item.isBookmarked ? colors.amber : colors.inkBold,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                        aria-label={item.isBookmarked ? 'Remove UPSC bookmark' : 'Bookmark UPSC question'}
                      >
                        <Bookmark className="w-3.5 h-3.5" />
                        <span>{item.isBookmarked ? 'Saved' : 'Save'}</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => setRelatedSource(item.question)}
                        className="min-h-[40px] px-2.5 py-1 text-xs font-bold border"
                        style={{
                          backgroundColor: colors.surfaceVariant,
                          borderColor: colors.border,
                          color: colors.tealDark,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                      >
                        Related
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          const p = paperTargetForId(item.paperId);
                          if (p) {
                            onSelectPaper(p);
                            onNavigateTab('student_portal');
                          }
                        }}
                        className="min-h-[40px] px-2.5 py-1 text-xs font-bold"
                        style={{
                          backgroundColor: colors.teal,
                          color: colors.onAccentText,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                      >
                        Practice
                      </button>
                    </div>
                  </div>

                  <div className="text-xs sm:text-sm font-semibold whitespace-pre-wrap" style={{ color: colors.inkBold }}>
                    {item.question.question}
                  </div>
                </div>
              ))}
              {filteredPyqItems.length > 60 && (
                <p className="text-xs text-center py-2" style={{ color: colors.muted }}>
                  Showing first 60 of {filteredPyqItems.length} matching questions. Refine your search or year filter above.
                </p>
              )}
            </div>
          )}
        </div>
      )}

      {/* 3. 11-SUBJECT TEST SERIES ACCORDION */}
      {section === 'TEST_SERIES' && (
        <div className="space-y-4">
          {(
            [
              { target: 'GS_PAPER_I' as const, heading: 'General Studies Paper I (8 Subjects • +2, −2/3)' },
              { target: 'CSAT_PAPER_II' as const, heading: 'CSAT Paper II (3 Sections • +2.5, −5/6)' },
            ]
          ).map((group) => (
            <div key={group.target} className="space-y-2">
              <h4 className="text-xs font-extrabold uppercase tracking-wider px-1" style={{ color: colors.muted }}>
                {group.heading}
              </h4>
              {UPSC_PRELIMS_SUBJECTS.filter((s) => s.paper === group.target).map((sub) => {
                const expanded = Boolean(expandedSubjectIds[sub.id]);
                const qCount = subjectItemCounts[sub.id] || 0;
                return (
                  <div
                    key={sub.id}
                    style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
                    className="space-y-2.5"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <button
                        type="button"
                        aria-expanded={expanded}
                        onClick={() =>
                          setExpandedSubjectIds((prev) => ({ ...prev, [sub.id]: !prev[sub.id] }))
                        }
                        className="flex-1 min-h-[44px] flex items-center gap-2 text-left"
                      >
                        {expanded ? (
                          <ChevronUp className="w-4 h-4 flex-shrink-0" style={{ color: colors.teal }} />
                        ) : (
                          <ChevronDown className="w-4 h-4 flex-shrink-0" style={{ color: colors.muted }} />
                        )}
                        <div className="min-w-0">
                          <div className="text-sm font-extrabold" style={{ color: colors.inkBold }}>
                            {sub.name}
                          </div>
                          <div className="text-[0.7rem]" style={{ color: colors.muted }}>
                            {sub.topics.length} Syllabus Topics •{' '}
                            <span className="font-bold tabular-nums" style={{ color: colors.tealDark }}>
                              {qCount} Imported Qs
                            </span>
                          </div>
                        </div>
                      </button>

                      <button
                        type="button"
                        onClick={() => startSubjectDrill(sub.id, sub.paper)}
                        className="min-h-[44px] px-3.5 py-2 text-xs font-bold flex items-center gap-1.5"
                        style={{
                          backgroundColor: qCount > 0 ? colors.teal : colors.surfaceVariant,
                          color: qCount > 0 ? colors.onAccentText : colors.inkBold,
                          border: qCount > 0 ? 'none' : `1px solid ${colors.border}`,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                      >
                        <Play className="w-3.5 h-3.5" />
                        <span>{qCount > 0 ? 'Start Drill' : 'Configure'}</span>
                      </button>
                    </div>

                    {expanded && (
                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-1.5 pt-1 border-t" style={{ borderColor: colors.borderLight }}>
                        {sub.topics.map((topicName) => {
                          const topicWords = topicName
                            .toLowerCase()
                            .split(/[^a-z0-9]+/)
                            .filter((w) => w.length >= 4);
                          const topicMatches = allItems.filter(
                            (it) =>
                              it.subjectId === sub.id &&
                              topicWords.some((w) =>
                                `${it.paperTitle} ${it.question.question}`.toLowerCase().includes(w)
                              )
                          ).length;
                          return (
                            <div
                              key={topicName}
                              className="px-3 py-2 border flex items-center justify-between gap-2 text-xs"
                              style={{
                                backgroundColor: colors.surfaceVariant,
                                borderColor: colors.border,
                                borderRadius: `${tokens.controlRadiusPx}px`,
                              }}
                            >
                              <span className="font-medium truncate" style={{ color: colors.inkBold }}>
                                {topicName}
                              </span>
                              <span className="text-[0.6875rem] font-bold tabular-nums flex-shrink-0" style={{ color: colors.tealDark }}>
                                {topicMatches} Qs
                              </span>
                            </div>
                          );
                        })}
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          ))}
        </div>
      )}

      {/* 4. CUSTOM TEST BUILDER */}
      {section === 'BUILDER' && (
        <UpscCustomBuilderWizard
          key={`${builderSeedPaper}_${builderSeedSubject}`}
          papers={papers}
          attempts={attempts}
          profileState={upscProfileState}
          initialSubjectId={builderSeedSubject}
          initialPaperTarget={builderSeedPaper}
          onLaunchTest={onLaunchCustomTest}
          onOpenCreateModal={onOpenCreateModal}
          onOpenBatchImportModal={onOpenBatchImportModal}
        />
      )}

      {/* 5. DUE AGAIN QUEUE */}
      {section === 'DUE_AGAIN' && (
        <UpscDueAgainView
          queue={dueAgainQueue}
          onDrillDueAgain={(selectedItems) => {
            const paper = assembleDueAgainUpscPaper(
              selectedItems,
              upscProfileState.preferredPaper
            );
            if (paper.questions.length > 0) {
              onLaunchCustomTest(paper, {
                timed: true,
                durationMinutes: paper.metadata.durationMinutes ?? 30,
                shuffleOptions: false,
              });
            }
          }}
          onToggleMistakeResolved={(qKey) => onToggleMistakeResolved?.(qKey)}
          onToggleBookmark={onToggleBookmark}
          onOpenPaper={(paperId) => {
            const p = paperTargetForId(paperId);
            if (p) {
              onSelectPaper(p);
              onNavigateTab('student_portal');
            }
          }}
          onOpenBuilder={() => setSection('BUILDER')}
        />
      )}

      {/* 6. PRELIMS ANALYTICS */}
      {section === 'ANALYTICS' && (
        <UpscAnalyticsView
          summary={analyticsSummary}
          onOpenCreateModal={onOpenCreateModal}
          onInspectConceptInPyq={(concept) => {
            setPyqQuery(concept);
            setSection('PYQ');
          }}
        />
      )}

      {/* 7. SYLLABUS & STUDY MODULES */}
      {section === 'SYLLABUS' && (
        <UpscSyllabusModulesView
          papers={papers}
          studyNotes={studyNotes}
          studyDocuments={studyDocuments}
          onSelectPaper={onSelectPaper}
          onNavigateTab={onNavigateTab}
          onOpenKnowledgeNote={onOpenKnowledgeNote}
          onOpenStudyDocument={onOpenStudyDocument}
          onOpenCreateModal={onOpenCreateModal}
        />
      )}

      {/* Related Same-Concept Questions Modal */}
      {relatedSource && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
          onClick={() => setRelatedSource(null)}
        >
          <div
            role="dialog"
            aria-modal="true"
            aria-labelledby="related-concepts-title"
            className="w-full max-w-xl max-h-[85dvh] flex flex-col overflow-hidden border shadow-2xl"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div
              className="px-4 py-3 flex items-center justify-between border-b"
              style={{ borderColor: colors.border }}
            >
              <h3 id="related-concepts-title" className="text-sm font-extrabold" style={{ color: colors.inkBold }}>
                Related Same-Concept Questions ({relatedQuestions.length})
              </h3>
              <button
                type="button"
                onClick={() => setRelatedSource(null)}
                className="min-w-[44px] min-h-[44px] flex items-center justify-center"
                aria-label="Close related questions dialog"
              >
                <X className="w-4 h-4" style={{ color: colors.muted }} />
              </button>
            </div>
            <div className="p-4 overflow-y-auto space-y-2.5">
              {relatedQuestions.length === 0 ? (
                <p className="text-xs py-4 text-center" style={{ color: colors.muted }}>
                  No overlapping concept matches found across your other imported sets yet.
                </p>
              ) : (
                relatedQuestions.map((rel, i) => (
                  <div
                    key={`${rel.paperId}_${rel.questionKey}_${i}`}
                    className="p-3 border space-y-1.5"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.border,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    <div className="flex items-center justify-between text-[0.6875rem] font-bold">
                      <span style={{ color: colors.tealDark }}>{rel.subjectName}</span>
                      <span style={{ color: colors.muted }}>{rel.paperTitle}</span>
                    </div>
                    <div className="text-xs font-semibold whitespace-pre-wrap" style={{ color: colors.inkBold }}>
                      {rel.question.question}
                    </div>
                    <div className="text-[0.6875rem] font-bold" style={{ color: colors.green }}>
                      Answer Key: {rel.question.correctAnswer}
                    </div>
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default UpscWorkspaceTab;
