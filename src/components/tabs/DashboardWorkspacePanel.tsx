import React, { useMemo, useState } from 'react';
import {
  Activity,
  BookMarked,
  CheckCircle2,
  Clock,
  Eye,
  FilePlus2,
  Globe,
  Layers,
  Play,
  RotateCcw,
  SlidersHorizontal,
  X,
} from 'lucide-react';
import { AttemptRecord, QuestionPaper } from '../../types/exam';
import { DailyStudyAnalytics, PomodoroConfig } from '../../types/phase5';
import { DashboardPreferences } from '../../data/examStore';
import { useTheme } from '../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../theme/colors';
import { StudyDateUtils } from '../../utils/studyPlannerEngine';
import { ActiveTab } from '../../types/navigation';

interface DashboardWorkspacePanelProps {
  papers: QuestionPaper[];
  currentPaper: QuestionPaper | null;
  attempts: AttemptRecord[];
  dailyAnalytics: Record<string, DailyStudyAnalytics>;
  pomodoroConfig: PomodoroConfig;
  studyNotesCount: number;
  totalVocabWords: number;
  prefs: DashboardPreferences;
  onSavePrefs: (prefs: DashboardPreferences) => void;
  onResetPrefs: () => void;
  onSelectPaper: (paper: QuestionPaper) => void;
  onNavigateTab: (tab: ActiveTab) => void;
  onOpenCreateModal: () => void;
  onOpenBatchImportModal: () => void;
}

function formatDurationShort(totalSeconds: number): string {
  const h = Math.floor(totalSeconds / 3600);
  const m = Math.floor((totalSeconds % 3600) / 60);
  if (h > 0) return `${h}h ${m}m`;
  if (m > 0) return `${m}m`;
  return `${totalSeconds}s`;
}

export const DashboardWorkspacePanel: React.FC<DashboardWorkspacePanelProps> = ({
  papers,
  currentPaper,
  attempts,
  dailyAnalytics,
  pomodoroConfig,
  studyNotesCount,
  totalVocabWords,
  prefs,
  onSavePrefs,
  onResetPrefs,
  onSelectPaper,
  onNavigateTab,
  onOpenCreateModal,
  onOpenBatchImportModal,
}) => {
  const { colors, tokens, appearance } = useTheme();
  const profile = appearance.profile;
  const [showCustomize, setShowCustomize] = useState<boolean>(false);

  const continuePaper = useMemo(() => {
    if (currentPaper) {
      return papers.find((p) => p.metadata.id === currentPaper.metadata.id) || currentPaper;
    }
    const pending = papers.filter((p) => !p.metadata.isCompleted);
    return pending[0] || papers[0] || null;
  }, [currentPaper, papers]);

  const recentSets = useMemo(
    () =>
      [...papers]
        .sort(
          (a, b) =>
            (b.metadata.updatedAt || b.metadata.createdAt) -
            (a.metadata.updatedAt || a.metadata.createdAt)
        )
        .slice(0, 6),
    [papers]
  );

  const recentAttempts = useMemo(
    () => [...attempts].sort((a, b) => b.submittedAt - a.submittedAt).slice(0, 3),
    [attempts]
  );

  const completedCount = useMemo(
    () => papers.filter((p) => p.metadata.isCompleted).length,
    [papers]
  );

  const todayStr = StudyDateUtils.todayDateStr();
  const todayStats = dailyAnalytics[todayStr];
  const todaySeconds = todayStats?.studyTimeSeconds || 0;
  const dailyGoalSeconds = Math.max(5, pomodoroConfig.dailyFocusGoalMinutes || 60) * 60;
  const goalPct = Math.min(100, Math.round((todaySeconds / dailyGoalSeconds) * 100));

  const useHighlightBanner = profile === 'PROFESSIONAL';

  return (
    <div className="space-y-4">
      {/* Header Strip with Customize Trigger */}
      <div className="flex items-center justify-between gap-2">
        <div>
          <h4 className="text-xs font-black uppercase tracking-wider" style={{ color: colors.muted }}>
            Workspace Dashboard
          </h4>
        </div>
        <button
          type="button"
          onClick={() => setShowCustomize(true)}
          className="min-h-[44px] flex items-center gap-1.5 px-3 py-1.5 text-xs font-bold border transition"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
            color: colors.inkBold,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <SlidersHorizontal className="w-3.5 h-3.5" style={{ color: colors.teal }} />
          <span>Customize</span>
        </button>
      </div>

      {/* Continue Working Spotlight */}
      {prefs.showContinueWorking && continuePaper && (
        <div
          className="flex flex-col sm:flex-row sm:items-center justify-between gap-3"
          style={
            useHighlightBanner
              ? {
                  ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
                  backgroundColor: colors.navyBanner,
                  borderColor: colors.navyBanner,
                  color: colors.navyBannerText,
                }
              : resolveCardSurfaceCss(colors, tokens, { selected: true, includePadding: true })
          }
        >
          <div className="min-w-0 flex-1 space-y-1">
            <div
              className="text-[0.65rem] font-black uppercase tracking-wider"
              style={{ color: useHighlightBanner ? colors.navyBannerText : colors.tealDark }}
            >
              Continue Working
            </div>
            <div
              className="text-sm sm:text-base font-bold truncate"
              style={{ color: useHighlightBanner ? colors.navyBannerText : colors.inkBold }}
            >
              {continuePaper.metadata.title}
            </div>
            <div
              className="text-xs"
              style={{ color: useHighlightBanner ? colors.navyBannerText : colors.muted }}
            >
              Set {continuePaper.metadata.setNumber} • {continuePaper.questions.length} Qs •{' '}
              {continuePaper.metadata.subject}
            </div>
          </div>
          <div className="flex items-center gap-2 flex-shrink-0">
            <button
              type="button"
              onClick={() => {
                onSelectPaper(continuePaper);
                onNavigateTab('master');
              }}
              className="min-h-[44px] flex items-center gap-1.5 px-3 py-2 text-xs font-bold border"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Eye className="w-3.5 h-3.5" />
              <span>Inspect</span>
            </button>
            <button
              type="button"
              onClick={() => {
                onSelectPaper(continuePaper);
                onNavigateTab('student_portal');
              }}
              className="min-h-[44px] flex items-center gap-1.5 px-4 py-2 text-xs font-bold"
              style={{
                backgroundColor: useHighlightBanner ? colors.teal : colors.primaryButtonBg,
                color: useHighlightBanner ? colors.onAccentText : colors.primaryButtonText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Play className="w-3.5 h-3.5" />
              <span>{continuePaper.metadata.isCompleted ? 'Review' : 'Practice'}</span>
            </button>
          </div>
        </div>
      )}

      {/* Study Overview */}
      {prefs.showStudyOverview && (
        <div
          className="space-y-3"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <Clock className="w-4 h-4" style={{ color: colors.teal }} />
              <span className="text-sm font-bold" style={{ color: colors.inkBold }}>
                Study Overview
              </span>
            </div>
            <button
              type="button"
              onClick={() => onNavigateTab('study_planner')}
              className="min-h-[44px] px-2.5 text-xs font-bold"
              style={{ color: colors.teal }}
            >
              Open Planner →
            </button>
          </div>
          <div
            className={`grid gap-2 ${
              profile === 'MINIMAL'
                ? 'grid-cols-3'
                : 'grid-cols-2 sm:grid-cols-4'
            }`}
          >
            <div
              className="p-2.5 border"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <div className="text-[0.65rem] font-semibold" style={{ color: colors.muted }}>
                Today
              </div>
              <div className="text-base font-black" style={{ color: colors.inkBold }}>
                {formatDurationShort(todaySeconds)}
              </div>
              <div className="text-[0.65rem]" style={{ color: colors.muted }}>
                Goal {pomodoroConfig.dailyFocusGoalMinutes || 60}m
              </div>
            </div>
            <div
              className="p-2.5 border"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <div className="text-[0.65rem] font-semibold" style={{ color: colors.muted }}>
                Question Sets
              </div>
              <div className="text-base font-black" style={{ color: colors.inkBold }}>
                {papers.length}
              </div>
              <div className="text-[0.65rem]" style={{ color: colors.muted }}>
                {completedCount} completed
              </div>
            </div>
            <div
              className="p-2.5 border"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <div className="text-[0.65rem] font-semibold" style={{ color: colors.muted }}>
                Study & Vocab
              </div>
              <div className="text-base font-black" style={{ color: colors.inkBold }}>
                {studyNotesCount}
              </div>
              <div className="text-[0.65rem]" style={{ color: colors.muted }}>
                {totalVocabWords} vocab words
              </div>
            </div>
            {profile !== 'MINIMAL' && (
              <div
                className="p-2.5 border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <div className="text-[0.65rem] font-semibold" style={{ color: colors.muted }}>
                  Submissions
                </div>
                <div className="text-base font-black" style={{ color: colors.inkBold }}>
                  {attempts.length}
                </div>
                <div className="text-[0.65rem]" style={{ color: colors.muted }}>
                  Recorded attempts
                </div>
              </div>
            )}
          </div>
          <div className="space-y-1">
            <div className="flex justify-between text-[0.6875rem] font-semibold">
              <span style={{ color: colors.muted }}>Daily Study Target</span>
              <span style={{ color: goalPct >= 100 ? colors.green : colors.teal }}>{goalPct}%</span>
            </div>
            <div className="h-1.5 w-full rounded-full overflow-hidden" style={{ backgroundColor: colors.surfaceVariant }}>
              <div
                className="h-full rounded-full transition-all"
                style={{
                  width: `${goalPct}%`,
                  backgroundColor: goalPct >= 100 ? colors.green : colors.teal,
                }}
              />
            </div>
          </div>
        </div>
      )}

      {/* Quick Actions (single-level horizontal scroll) */}
      {prefs.showQuickActions && (
        <div className="es-scroll-row min-w-0 max-w-full gap-2">
          {[
            {
              label: 'New Set',
              icon: <FilePlus2 className="w-4 h-4" style={{ color: colors.teal }} />,
              onClick: onOpenCreateModal,
            },
            {
              label: 'Batch Import',
              icon: <Layers className="w-4 h-4" style={{ color: colors.tealDark }} />,
              onClick: onOpenBatchImportModal,
            },
            {
              label: `Knowledge (${studyNotesCount})`,
              icon: <BookMarked className="w-4 h-4" style={{ color: colors.teal }} />,
              onClick: () => onNavigateTab('knowledge_studio'),
            },
            {
              label: `Vocabulary (${totalVocabWords})`,
              icon: <Globe className="w-4 h-4" style={{ color: colors.amber }} />,
              onClick: () => onNavigateTab('vocabulary_hub'),
            },
          ].map((act) => (
            <button
              key={act.label}
              type="button"
              onClick={act.onClick}
              className="min-h-[44px] flex items-center gap-2 px-3.5 py-2 text-xs font-bold border flex-shrink-0 transition"
              style={{
                backgroundColor: tokens.cardStyle === 'TONAL' ? colors.surfaceVariant : colors.surface,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              {act.icon}
              <span>{act.label}</span>
            </button>
          ))}
        </div>
      )}

      {/* Recent Question Sets (single-level horizontal scroll) */}
      {prefs.showRecentSets && recentSets.length > 0 && (
        <div className="space-y-2">
          <div className="text-xs font-black uppercase tracking-wider" style={{ color: colors.muted }}>
            Recent Question Sets
          </div>
          <div className="es-scroll-row min-w-0 max-w-full gap-3 pb-1">
            {recentSets.map((p) => (
              <div
                key={p.metadata.id}
                className="w-60 flex-shrink-0 flex flex-col justify-between gap-2.5"
                style={resolveCardSurfaceCss(colors, tokens, {
                  selected: currentPaper?.metadata.id === p.metadata.id,
                  includePadding: true,
                })}
              >
                <div className="space-y-1">
                  <div className="flex items-center justify-between gap-2">
                    <span
                      className="text-[0.625rem] px-2 py-0.5 rounded-full font-bold"
                      style={{
                        backgroundColor: p.metadata.isCompleted ? colors.badgeSuccessBg : colors.tealLight,
                        color: p.metadata.isCompleted ? colors.badgeSuccessText : colors.tealDark,
                      }}
                    >
                      {p.metadata.isCompleted ? 'Completed' : `Set ${p.metadata.setNumber}`}
                    </span>
                    <span className="text-[0.6875rem] font-semibold" style={{ color: colors.muted }}>
                      {p.questions.length} Qs
                    </span>
                  </div>
                  <div className="text-xs font-bold line-clamp-2" style={{ color: colors.inkBold }}>
                    {p.metadata.title}
                  </div>
                  <div className="text-[0.6875rem] truncate" style={{ color: colors.muted }}>
                    {p.metadata.subject}
                  </div>
                </div>
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => {
                      onSelectPaper(p);
                      onNavigateTab('master');
                    }}
                    className="flex-1 min-h-[44px] text-xs font-bold border"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.border,
                      color: colors.inkBold,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    Inspect
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      onSelectPaper(p);
                      onNavigateTab('student_portal');
                    }}
                    className="flex-1 min-h-[44px] text-xs font-bold"
                    style={{
                      backgroundColor: colors.primaryButtonBg,
                      color: colors.primaryButtonText,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    {p.metadata.isCompleted ? 'Review' : 'Practice'}
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Recent Activity */}
      {prefs.showRecentActivity && recentAttempts.length > 0 && (
        <div
          className="space-y-2.5"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <div className="flex items-center gap-2">
            <Activity className="w-4 h-4" style={{ color: colors.teal }} />
            <span className="text-sm font-bold" style={{ color: colors.inkBold }}>
              Recent Activity
            </span>
          </div>
          <div className="divide-y" style={{ borderColor: colors.border }}>
            {recentAttempts.map((att) => {
              const matchedPaper = papers.find((p) => p.metadata.id === att.paperId);
              return (
                <div
                  key={att.id}
                  onClick={() => {
                    if (matchedPaper) {
                      onSelectPaper(matchedPaper);
                      onNavigateTab('student_portal');
                    }
                  }}
                  className={`py-2.5 flex items-center justify-between gap-2 ${
                    matchedPaper ? 'cursor-pointer' : ''
                  }`}
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <CheckCircle2 className="w-4 h-4 flex-shrink-0" style={{ color: colors.green }} />
                    <div className="min-w-0">
                      <div className="text-xs font-bold truncate" style={{ color: colors.inkBold }}>
                        {att.paperTitle}
                      </div>
                      <div className="text-[0.6875rem]" style={{ color: colors.muted }}>
                        {att.correctCount} correct • {att.accuracyPercent.toFixed(0)}% accuracy •{' '}
                        {new Date(att.submittedAt).toLocaleDateString()}
                      </div>
                    </div>
                  </div>
                  <span
                    className="px-2.5 py-1 text-xs font-bold rounded-full flex-shrink-0"
                    style={{ backgroundColor: colors.tealLight, color: colors.tealDark }}
                  >
                    {att.score.toFixed(1)}/{att.maxScore}
                  </span>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* Customize Dashboard Modal */}
      {showCustomize && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.58)' }}
          onClick={() => setShowCustomize(false)}
        >
          <div
            className="w-full max-w-md shadow-2xl p-5 space-y-3"
            style={{
              backgroundColor: colors.surface,
              border: `1px solid ${colors.border}`,
              borderRadius: `${tokens.dialogRadiusPx}px`,
              color: colors.ink,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between">
              <h3 className="text-base font-bold" style={{ color: colors.inkBold }}>
                Customize Dashboard
              </h3>
              <button
                type="button"
                onClick={() => setShowCustomize(false)}
                className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg"
                style={{ color: colors.muted }}
                aria-label="Close"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <div className="space-y-2 text-xs">
              {(
                [
                  ['showContinueWorking', 'Continue Working'],
                  ['showStudyOverview', 'Study Overview'],
                  ['showQuickActions', 'Quick Actions'],
                  ['showRecentSets', 'Recent Question Sets'],
                  ['showRecentActivity', 'Recent Activity'],
                ] as const
              ).map(([key, label]) => (
                <label
                  key={key}
                  className="flex items-center justify-between min-h-[44px] px-3 py-2 border cursor-pointer"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <span className="font-bold" style={{ color: colors.inkBold }}>
                    {label}
                  </span>
                  <input
                    type="checkbox"
                    checked={prefs[key]}
                    onChange={(e) => onSavePrefs({ ...prefs, [key]: e.target.checked })}
                    className="w-4 h-4 accent-teal-600"
                  />
                </label>
              ))}
            </div>
            <div className="flex items-center justify-between pt-2">
              <button
                type="button"
                onClick={() => {
                  onResetPrefs();
                  setShowCustomize(false);
                }}
                className="min-h-[44px] flex items-center gap-1.5 px-3 text-xs font-bold"
                style={{ color: colors.muted }}
              >
                <RotateCcw className="w-3.5 h-3.5" />
                <span>Reset Defaults</span>
              </button>
              <button
                type="button"
                onClick={() => setShowCustomize(false)}
                className="min-h-[44px] px-4 text-xs font-bold"
                style={{
                  backgroundColor: colors.primaryButtonBg,
                  color: colors.primaryButtonText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Done
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
