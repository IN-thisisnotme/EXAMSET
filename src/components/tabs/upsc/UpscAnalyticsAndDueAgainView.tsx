import React, { useMemo, useState } from 'react';
import {
  BarChart3,
  Bookmark,
  Brain,
  CheckCircle2,
  Clock,
  FolderOpen,
  Play,
  TrendingUp,
} from 'lucide-react';
import {
  type UpscDueAgainItem,
  type UpscPrelimsAnalyticsSummary,
} from '../../../types/upsc';
import { useTheme } from '../../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../../theme/colors';

type DueAgainFilterMode = 'ALL' | 'MISTAKES' | 'BOOKMARKS';

interface UpscAnalyticsViewProps {
  summary: UpscPrelimsAnalyticsSummary;
  onOpenCreateModal: () => void;
  onInspectConceptInPyq: (concept: string) => void;
}

export const UpscAnalyticsView: React.FC<UpscAnalyticsViewProps> = ({
  summary,
  onOpenCreateModal,
  onInspectConceptInPyq,
}) => {
  const { colors, tokens } = useTheme();
  const [selectedConcept, setSelectedConcept] = useState<string | null>(null);

  const maxYearTotal = useMemo(
    () => Math.max(1, ...summary.yearlyTrends.map((t) => t.totalCount)),
    [summary.yearlyTrends]
  );

  if (summary.totalIndexedQuestions === 0) {
    return (
      <div
        data-testid="upsc-analytics-empty"
        className="text-center py-8 px-4 space-y-3"
        style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
      >
        <BarChart3 className="w-8 h-8 mx-auto" style={{ color: colors.teal }} />
        <h4 className="text-sm font-extrabold" style={{ color: colors.inkBold }}>
          No Prelims Analytics Data Yet
        </h4>
        <p className="text-xs max-w-md mx-auto" style={{ color: colors.muted }}>
          Import UPSC question papers or complete tests to see real Subject Weightage, Yearly PYQ Trends, Repeat-Concept Radar, and Second Thoughts telemetry.
        </p>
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
          Import or Create Set
        </button>
      </div>
    );
  }

  const st = summary.secondThoughtSummary;
  const activeConcept = summary.repeatConcepts.find((c) => c.concept === selectedConcept) || null;

  return (
    <div data-testid="upsc-analytics-view" className="space-y-4">
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
        {[
          { label: 'Indexed Distinct Qs', value: `${summary.totalIndexedQuestions}`, sub: 'Across imported sets' },
          { label: 'PYQ-Tagged Qs', value: `${summary.pyqQuestionsCount}`, sub: 'Year extracted from sets' },
          {
            label: '2nd Thought Net',
            value: st.netDeltaCount > 0 ? `+${st.netDeltaCount}` : `${st.netDeltaCount}`,
            sub: `${st.totalChanges} total changes`,
          },
        ].map((kpi) => (
          <div
            key={kpi.label}
            style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
          >
            <div className="text-[0.6875rem] font-bold uppercase tracking-wider" style={{ color: colors.muted }}>
              {kpi.label}
            </div>
            <div className="text-2xl font-black tabular-nums mt-0.5" style={{ color: colors.inkBold }}>
              {kpi.value}
            </div>
            <div className="text-[0.6875rem]" style={{ color: colors.tealDark }}>
              {kpi.sub}
            </div>
          </div>
        ))}
      </div>

      {/* Second Thoughts Scorecard */}
      <div
        data-testid="upsc-analytics-second-thoughts"
        className="space-y-2.5"
        style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
      >
        <div className="flex items-center gap-2 text-sm font-extrabold" style={{ color: colors.inkBold }}>
          <Brain className="w-4 h-4" style={{ color: colors.teal }} />
          <span>Second Thoughts Cumulative Telemetry</span>
        </div>
        {st.totalChanges === 0 ? (
          <p className="text-xs" style={{ color: colors.muted }}>
            Change an answer mid-exam in any test to measure how often second-guessing improves or hurts your net marks.
          </p>
        ) : (
          <div className="grid grid-cols-3 gap-2 text-center">
            <div className="p-2.5 rounded-lg" style={{ backgroundColor: colors.badgeSuccessBg, color: colors.badgeSuccessText }}>
              <div className="text-lg font-black">+{st.helpedCount}</div>
              <div className="text-[0.6875rem] font-bold">Helped</div>
            </div>
            <div className="p-2.5 rounded-lg" style={{ backgroundColor: colors.badgeDangerBg, color: colors.badgeDangerText }}>
              <div className="text-lg font-black">-{st.hurtCount}</div>
              <div className="text-[0.6875rem] font-bold">Hurt</div>
            </div>
            <div className="p-2.5 rounded-lg" style={{ backgroundColor: colors.surfaceVariant, color: colors.inkBold }}>
              <div className="text-lg font-black">{st.neutralCount}</div>
              <div className="text-[0.6875rem] font-bold">Neutral</div>
            </div>
          </div>
        )}
      </div>

      {/* Subject Weightage */}
      <div
        data-testid="upsc-analytics-subject-weightage"
        className="space-y-3"
        style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
      >
        <h4 className="text-sm font-extrabold" style={{ color: colors.inkBold }}>
          Subject Weightage &amp; Attempt Accuracy
        </h4>
        <div className="space-y-2.5">
          {summary.subjectWeightage.map((entry) => (
            <div key={entry.subjectId} className="space-y-1">
              <div className="flex items-center justify-between gap-2 text-xs">
                <span className="font-bold truncate" style={{ color: colors.inkBold }}>
                  {entry.subjectName}
                </span>
                <span className="font-semibold tabular-nums flex-shrink-0" style={{ color: colors.tealDark }}>
                  {entry.totalQuestions} Qs ({entry.sharePercent}%)
                  {entry.attemptedQuestions > 0 ? ` • ${entry.accuracyPercent}% acc` : ''}
                </span>
              </div>
              <div
                className="w-full h-2 overflow-hidden"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                <div
                  className="h-full"
                  style={{
                    width: `${Math.max(3, entry.sharePercent)}%`,
                    backgroundColor: entry.paperTarget === 'CSAT_PAPER_II' ? colors.amber : colors.teal,
                    borderRadius: `${tokens.pillRadiusPx}px`,
                  }}
                />
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Yearly PYQ Trends */}
      {summary.yearlyTrends.length > 0 && (
        <div
          data-testid="upsc-analytics-yearly-trends"
          className="space-y-2.5"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <div className="flex items-center gap-2 text-sm font-extrabold" style={{ color: colors.inkBold }}>
            <TrendingUp className="w-4 h-4" style={{ color: colors.teal }} />
            <span>Yearly PYQ Trends (GS Paper I &amp; CSAT Paper II)</span>
          </div>
          <div className="space-y-2">
            {summary.yearlyTrends.map((trend) => (
              <div key={trend.year} className="flex items-center gap-3 text-xs">
                <span className="w-11 font-bold tabular-nums" style={{ color: colors.inkBold }}>
                  {trend.year}
                </span>
                <div
                  className="flex-1 h-2.5 flex overflow-hidden"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderRadius: `${tokens.pillRadiusPx}px`,
                  }}
                >
                  {trend.gsCount > 0 && (
                    <div
                      style={{
                        width: `${(trend.gsCount / maxYearTotal) * 100}%`,
                        backgroundColor: colors.teal,
                      }}
                    />
                  )}
                  {trend.csatCount > 0 && (
                    <div
                      style={{
                        width: `${(trend.csatCount / maxYearTotal) * 100}%`,
                        backgroundColor: colors.amber,
                      }}
                    />
                  )}
                </div>
                <span className="text-[0.6875rem] tabular-nums" style={{ color: colors.muted }}>
                  {trend.totalCount} (GS {trend.gsCount} / CSAT {trend.csatCount})
                </span>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Repeat-Concept Radar */}
      <div
        data-testid="upsc-analytics-repeat-concepts"
        className="space-y-2.5"
        style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
      >
        <h4 className="text-sm font-extrabold" style={{ color: colors.inkBold }}>
          Repeat-Concept Radar
        </h4>
        {summary.repeatConcepts.length === 0 ? (
          <p className="text-xs" style={{ color: colors.muted }}>
            No concept keywords repeat across two or more distinct imported questions yet.
          </p>
        ) : (
          <>
            <div className="flex flex-wrap gap-1.5">
              {summary.repeatConcepts.map((c) => {
                const active = selectedConcept === c.concept;
                return (
                  <button
                    key={c.concept}
                    type="button"
                    onClick={() => setSelectedConcept(active ? null : c.concept)}
                    className="min-h-[40px] px-3 py-1 text-xs font-bold border transition"
                    style={{
                      backgroundColor: active ? colors.teal : colors.surfaceVariant,
                      color: active ? colors.onAccentText : colors.inkBold,
                      borderColor: active ? colors.teal : colors.border,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    {c.concept} ({c.frequency})
                  </button>
                );
              })}
            </div>
            {activeConcept && (
              <div
                className="p-3 border space-y-2 text-xs"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.teal,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <div className="font-bold" style={{ color: colors.inkBold }}>
                  “{activeConcept.concept}” appears in {activeConcept.frequency} distinct questions
                </div>
                {activeConcept.sampleQuestionPreview && (
                  <div style={{ color: colors.muted }}>
                    Sample: {activeConcept.sampleQuestionPreview}...
                  </div>
                )}
                <button
                  type="button"
                  onClick={() => onInspectConceptInPyq(activeConcept.concept)}
                  className="min-h-[40px] px-3 py-1.5 font-bold border"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.tealDark,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  Search in PYQ Browser
                </button>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
};

interface UpscDueAgainViewProps {
  queue: UpscDueAgainItem[];
  onDrillDueAgain: (items: UpscDueAgainItem[]) => void;
  onToggleMistakeResolved: (questionKey: string) => void;
  onToggleBookmark: (questionKey: string) => void;
  onOpenPaper: (paperId: string) => void;
  onOpenBuilder: () => void;
}

export const UpscDueAgainView: React.FC<UpscDueAgainViewProps> = ({
  queue,
  onDrillDueAgain,
  onToggleMistakeResolved,
  onToggleBookmark,
  onOpenPaper,
  onOpenBuilder,
}) => {
  const { colors, tokens } = useTheme();
  const [filterMode, setFilterMode] = useState<DueAgainFilterMode>('ALL');

  const mistakeCount = useMemo(() => queue.filter((i) => i.isUnresolvedMistake).length, [queue]);
  const bookmarkCount = useMemo(() => queue.filter((i) => i.isBookmarked).length, [queue]);

  const filteredQueue = useMemo(() => {
    if (filterMode === 'MISTAKES') return queue.filter((i) => i.isUnresolvedMistake);
    if (filterMode === 'BOOKMARKS') return queue.filter((i) => i.isBookmarked);
    return queue;
  }, [queue, filterMode]);

  return (
    <div data-testid="upsc-due-again-view" className="space-y-3">
      <div
        className="space-y-3"
        style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h4 className="text-sm font-extrabold" style={{ color: colors.inkBold }}>
              Due Again Revision Queue
            </h4>
            <p className="text-xs" style={{ color: colors.muted }}>
              {queue.length} queued items ({mistakeCount} unresolved mistakes, {bookmarkCount} bookmarked)
            </p>
          </div>
          {filteredQueue.length > 0 && (
            <button
              type="button"
              data-testid="upsc-due-again-drill-btn"
              onClick={() => onDrillDueAgain(filteredQueue)}
              className="min-h-[44px] px-4 py-2 text-xs font-bold flex items-center gap-1.5"
              style={{
                backgroundColor: colors.teal,
                color: colors.onAccentText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Play className="w-4 h-4" />
              <span>Drill Due Again ({Math.min(25, filteredQueue.length)})</span>
            </button>
          )}
        </div>

        <div className="es-scroll-row gap-1.5">
          {(
            [
              { id: 'ALL', label: `All (${queue.length})` },
              { id: 'MISTAKES', label: `Mistakes (${mistakeCount})` },
              { id: 'BOOKMARKS', label: `Bookmarked (${bookmarkCount})` },
            ] as { id: DueAgainFilterMode; label: string }[]
          ).map((f) => {
            const active = filterMode === f.id;
            return (
              <button
                key={f.id}
                type="button"
                data-testid={`upsc-due-filter-${f.id.toLowerCase()}`}
                onClick={() => setFilterMode(f.id)}
                className="min-h-[40px] px-3 py-1.5 text-xs font-bold border"
                style={{
                  backgroundColor: active ? colors.teal : colors.surfaceVariant,
                  color: active ? colors.onAccentText : colors.inkBold,
                  borderColor: active ? colors.teal : colors.border,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                {f.label}
              </button>
            );
          })}
        </div>
      </div>

      {filteredQueue.length === 0 ? (
        <div
          className="text-center py-8 px-4 space-y-2.5"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <Clock className="w-8 h-8 mx-auto" style={{ color: colors.teal }} />
          <div className="text-sm font-bold" style={{ color: colors.inkBold }}>
            {queue.length === 0 ? 'Due Again Queue is Clear' : 'No Questions Match This Filter'}
          </div>
          <p className="text-xs max-w-md mx-auto" style={{ color: colors.muted }}>
            Questions answered incorrectly during exams or bookmarked across Prelims sets automatically stay here until resolved or unbookmarked.
          </p>
          <button
            type="button"
            onClick={onOpenBuilder}
            className="min-h-[44px] px-4 py-2 text-xs font-bold border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Open Custom Test Builder
          </button>
        </div>
      ) : (
        <div className="space-y-2.5">
          {filteredQueue.slice(0, 60).map((item) => {
            const reasonBadge =
              item.reason === 'BOTH'
                ? { bg: colors.badgeDangerBg, fg: colors.badgeDangerText, label: 'Mistake + Bookmark' }
                : item.reason === 'UNRESOLVED_MISTAKE'
                ? { bg: colors.badgeWarningBg, fg: colors.badgeWarningText, label: 'Unresolved Mistake' }
                : { bg: colors.tealLight, fg: colors.tealDark, label: 'Bookmarked' };

            return (
              <div
                key={item.questionKey}
                data-testid={`upsc-due-item-${item.questionKey}`}
                className="space-y-2.5"
                style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
              >
                <div className="flex flex-wrap items-center justify-between gap-2 text-[0.6875rem] font-bold">
                  <div className="flex flex-wrap items-center gap-1.5">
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
                  <span
                    className="px-2.5 py-0.5"
                    style={{
                      backgroundColor: reasonBadge.bg,
                      color: reasonBadge.fg,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    {reasonBadge.label}
                  </span>
                </div>

                <div className="text-xs sm:text-sm font-semibold whitespace-pre-wrap" style={{ color: colors.inkBold }}>
                  {item.question.question}
                </div>

                <div className="flex flex-wrap items-center gap-2 pt-1">
                  {item.isUnresolvedMistake && (
                    <button
                      type="button"
                      data-testid={`upsc-due-resolve-${item.questionKey}`}
                      onClick={() => onToggleMistakeResolved(item.questionKey)}
                      className="min-h-[44px] px-3 py-1.5 text-xs font-bold border flex items-center gap-1.5"
                      style={{
                        backgroundColor: colors.surfaceVariant,
                        borderColor: colors.teal,
                        color: colors.tealDark,
                        borderRadius: `${tokens.controlRadiusPx}px`,
                      }}
                    >
                      <CheckCircle2 className="w-3.5 h-3.5" />
                      <span>I understand this now</span>
                    </button>
                  )}
                  <button
                    type="button"
                    data-testid={`upsc-due-bookmark-${item.questionKey}`}
                    onClick={() => onToggleBookmark(item.questionKey)}
                    className="min-h-[44px] px-3 py-1.5 text-xs font-bold border flex items-center gap-1.5"
                    style={{
                      backgroundColor: item.isBookmarked ? colors.amberLight : colors.surfaceVariant,
                      borderColor: item.isBookmarked ? colors.amber : colors.border,
                      color: item.isBookmarked ? colors.amber : colors.inkBold,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    <Bookmark className="w-3.5 h-3.5" />
                    <span>{item.isBookmarked ? 'Remove Bookmark' : 'Bookmark'}</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => onOpenPaper(item.paperId)}
                    className="min-h-[44px] px-3 py-1.5 text-xs font-bold border flex items-center gap-1.5"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.border,
                      color: colors.inkBold,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    <FolderOpen className="w-3.5 h-3.5" />
                    <span>Open Paper</span>
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
