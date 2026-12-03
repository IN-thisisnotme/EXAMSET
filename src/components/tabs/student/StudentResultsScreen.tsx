import React from 'react';
import { Activity, Award, BarChart2, Clock, Eye, History, RotateCcw, Zap } from 'lucide-react';
import { useTheme } from '../../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../../theme/colors';
import {
  AttemptRecord,
  MsqScoringPolicy,
  QuestionItem,
  QuestionPaper,
} from '../../../types/exam';
import { AnswerKeyMatcher } from '../../../utils/answerKeyMatcher';
import { shouldStackOptions } from '../../../utils/questionFormatter';
import { QuestionPacingAnalyzer } from '../../../utils/psychometricEngine';
import { StructuredQuestionView } from '../../StructuredQuestionView';
import { LatexText } from '../../LatexText';
import { DisplayOption, formatClock, ResultsSubTab, ReviewFilter } from './StudentPortalTypes';

export interface StudentResultsScreenProps {
  currentPaper: QuestionPaper;
  lastSubmittedRecord: AttemptRecord;
  activeSubsetNums: number[] | null;
  activeQuestions: QuestionItem[];
  answers: Record<number, string>;
  markedForReview: Record<number, boolean>;
  questionTimes: Record<number, number>;
  posMarks: number;
  negMarks: number;
  unkMarks: number;
  msqPolicy: MsqScoringPolicy;
  pacingSummary: ReturnType<typeof QuestionPacingAnalyzer.analyzePacing>;
  paperAttemptsCount: number;
  resultsSubTab: ResultsSubTab;
  onChangeResultsSubTab: (tab: ResultsSubTab) => void;
  reviewFilter: ReviewFilter;
  onChangeReviewFilter: (filter: ReviewFilter) => void;
  getDisplayOptionOrder: (q: QuestionItem) => DisplayOption[];
  onStartNewTest: (subsetNums?: number[] | null) => void;
  onReturnToOverview: () => void;
  onOpenHistoryModal: () => void;
  onOpenPsychometricModal: () => void;
}

export const StudentResultsScreen: React.FC<StudentResultsScreenProps> = ({
  currentPaper,
  lastSubmittedRecord,
  activeSubsetNums,
  activeQuestions,
  answers,
  markedForReview,
  questionTimes,
  posMarks,
  negMarks,
  unkMarks,
  msqPolicy,
  pacingSummary,
  paperAttemptsCount,
  resultsSubTab,
  onChangeResultsSubTab,
  reviewFilter,
  onChangeReviewFilter,
  getDisplayOptionOrder,
  onStartNewTest,
  onReturnToOverview,
  onOpenHistoryModal,
  onOpenPsychometricModal,
}) => {
  const { colors, tokens } = useTheme();

  const filteredReview = activeQuestions.filter((q) => {
    const res = AnswerKeyMatcher.scoreQuestion(
      q,
      answers[q.num],
      posMarks,
      negMarks,
      unkMarks,
      msqPolicy
    );
    if (reviewFilter === 'correct') return res.status === 'CORRECT' || res.status === 'NEUTRALIZED';
    if (reviewFilter === 'partial') return res.status === 'PARTIAL';
    if (reviewFilter === 'incorrect') return res.status === 'INCORRECT';
    if (reviewFilter === 'unanswered') return res.status === 'UNANSWERED';
    if (reviewFilter === 'marked') return Boolean(markedForReview[q.num]);
    return true;
  });

  const wrongNums = activeQuestions
    .filter((q) => {
      const s = AnswerKeyMatcher.scoreQuestion(
        q,
        answers[q.num],
        posMarks,
        negMarks,
        unkMarks,
        msqPolicy
      ).status;
      return s === 'INCORRECT' || s === 'PARTIAL';
    })
    .map((q) => q.num);
  const skipNums = activeQuestions.filter((q) => !answers[q.num]).map((q) => q.num);

  return (
    <div className="space-y-6">
      {/* Hero Scorecard */}
      <div
        className="p-6 sm:p-8 flex flex-col lg:flex-row lg:items-center justify-between gap-6"
        style={{
          background: colors.heroGradient,
          color: colors.navyBannerText,
          boxShadow: tokens.cardElevationLevel > 0 ? colors.cardShadow : 'none',
          borderRadius: `${tokens.cardRadiusPx}px`,
        }}
      >
        <div className="space-y-1.5 min-w-0 flex-1">
          <div className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/15 text-xs font-bold">
            <Award className="w-3.5 h-3.5" />
            <span>{activeSubsetNums ? 'Targeted Practice Completed' : 'Assessment Recorded'}</span>
          </div>
          <h2 className="text-2xl font-black es-clamp-2" title={currentPaper.metadata.title}>
            {currentPaper.metadata.title}
          </h2>
          <p className="es-scroll-x text-xs opacity-85">
            Time: {formatClock(lastSubmittedRecord.timeSpentSeconds)} • {activeQuestions.length} Items • Policy: +{posMarks} / -{negMarks}
          </p>
        </div>

        <div className="es-scroll-row min-w-0 max-w-full gap-3">
          <div className="px-4 py-2.5 rounded-xl bg-white/10 text-center min-w-[110px]">
            <div className="text-2xl font-black text-emerald-300">
              {lastSubmittedRecord.score.toFixed(2)}{' '}
              <span className="text-xs font-normal opacity-80">/ {lastSubmittedRecord.maxScore}</span>
            </div>
            <div className="text-[0.6875rem] opacity-80">Net Score</div>
          </div>
          <div className="px-4 py-2.5 rounded-xl bg-white/10 text-center min-w-[95px]">
            <div className="text-2xl font-black text-sky-300">
              {lastSubmittedRecord.accuracyPercent}%
            </div>
            <div className="text-[0.6875rem] opacity-80">Accuracy</div>
          </div>
          <button
            onClick={() => onStartNewTest(null)}
            className="flex items-center gap-1.5 px-4 py-2.5 rounded-xl text-xs font-bold bg-white/20 hover:bg-white/30 transition"
          >
            <RotateCcw className="w-4 h-4" />
            Retake Full
          </button>
          <button
            onClick={onReturnToOverview}
            className="px-3.5 py-2.5 rounded-xl text-xs font-bold bg-white/10 hover:bg-white/20 transition"
          >
            Portal Home
          </button>
        </div>
      </div>

      {/* Summary Tiles + Retry Action Strip */}
      <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
        {[
          { label: 'Correct', val: lastSubmittedRecord.correctCount, color: colors.green },
          { label: 'Partial MSQ', val: lastSubmittedRecord.partialCount, color: colors.amber },
          { label: 'Incorrect', val: lastSubmittedRecord.incorrectCount, color: colors.red },
          { label: 'Unanswered', val: lastSubmittedRecord.unansweredCount, color: colors.muted },
          { label: 'Avg Speed', val: `${pacingSummary.avgTimePerQuestion}s/Q`, color: colors.teal },
        ].map((tile, i) => (
          <div
            key={i}
            className="p-4 text-center"
            style={resolveCardSurfaceCss(colors, tokens)}
          >
            <div className="text-2xl font-black" style={{ color: tile.color }}>
              {tile.val}
            </div>
            <div className="text-[0.6875rem] font-semibold mt-0.5" style={{ color: colors.muted }}>
              {tile.label}
            </div>
          </div>
        ))}
      </div>

      <div className="es-scroll-row min-w-0 max-w-full justify-between gap-2">
        <div className="es-scroll-row min-w-0 gap-2">
          {wrongNums.length > 0 && (
            <button
              onClick={() => onStartNewTest(wrongNums)}
              className="px-3.5 py-2 rounded-xl text-xs font-bold border"
              style={{
                backgroundColor: colors.badgeDangerBg,
                color: colors.badgeDangerText,
                borderColor: colors.border,
              }}
            >
              Retry Wrong &amp; Partial ({wrongNums.length} Qs)
            </button>
          )}
          {skipNums.length > 0 && (
            <button
              onClick={() => onStartNewTest(skipNums)}
              className="px-3.5 py-2 rounded-xl text-xs font-bold border"
              style={{
                backgroundColor: colors.badgeWarningBg,
                color: colors.badgeWarningText,
                borderColor: colors.border,
              }}
            >
              Retry Unanswered ({skipNums.length} Qs)
            </button>
          )}
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={onOpenHistoryModal}
            className="flex items-center gap-1.5 px-3 py-2 rounded-xl text-xs font-bold border"
            style={{ backgroundColor: colors.surface, color: colors.inkBold, borderColor: colors.border }}
          >
            <History className="w-3.5 h-3.5" />
            History ({paperAttemptsCount})
          </button>
          <button
            onClick={onOpenPsychometricModal}
            className="flex items-center gap-1.5 px-3 py-2 rounded-xl text-xs font-bold border"
            style={{ backgroundColor: colors.surface, color: colors.inkBold, borderColor: colors.border }}
          >
            <Activity className="w-3.5 h-3.5" />
            Psychometric Dashboard
          </button>
        </div>
      </div>

      {/* Sub-Tabs: Solutions Review vs Diagnostics & Pacing */}
      <div
        className="p-5 space-y-5"
        style={resolveCardSurfaceCss(colors, tokens)}
      >
        <div
          className="es-scroll-row min-w-0 max-w-full justify-between gap-3 border-b pb-3"
          style={{ borderColor: colors.border }}
        >
          <div className="flex items-center gap-2">
            <button
              onClick={() => onChangeResultsSubTab('solutions')}
              className="flex items-center gap-1.5 px-3.5 py-2 min-h-[44px] text-xs font-bold"
              style={
                resultsSubTab === 'solutions'
                  ? {
                      backgroundColor: colors.primaryButtonBg,
                      color: colors.primaryButtonText,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }
                  : {
                      backgroundColor: colors.surfaceVariant,
                      color: colors.ink,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }
              }
            >
              <Eye className="w-4 h-4" />
              Solutions &amp; Official Key Review
            </button>
            <button
              onClick={() => onChangeResultsSubTab('diagnostics')}
              className="flex items-center gap-1.5 px-3.5 py-2 min-h-[44px] text-xs font-bold"
              style={
                resultsSubTab === 'diagnostics'
                  ? {
                      backgroundColor: colors.primaryButtonBg,
                      color: colors.primaryButtonText,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }
                  : {
                      backgroundColor: colors.surfaceVariant,
                      color: colors.ink,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }
              }
            >
              <BarChart2 className="w-4 h-4" />
              Diagnostics &amp; Pacing Telemetry
            </button>
          </div>

          {resultsSubTab === 'solutions' && (
            <div className="es-scroll-row min-w-0 max-w-full gap-1.5">
              {(
                [
                  { id: 'all', label: `All (${activeQuestions.length})` },
                  { id: 'correct', label: `Correct (${lastSubmittedRecord.correctCount})` },
                  { id: 'partial', label: `Partial (${lastSubmittedRecord.partialCount})` },
                  { id: 'incorrect', label: `Wrong (${lastSubmittedRecord.incorrectCount})` },
                  { id: 'unanswered', label: `Skipped (${lastSubmittedRecord.unansweredCount})` },
                  {
                    id: 'marked',
                    label: `Flagged (${Object.values(markedForReview).filter(Boolean).length})`,
                  },
                ] as { id: ReviewFilter; label: string }[]
              ).map((f) => (
                <button
                  key={f.id}
                  onClick={() => onChangeReviewFilter(f.id)}
                  className="px-2.5 py-1.5 min-h-[44px] text-[0.6875rem] font-bold border"
                  style={
                    reviewFilter === f.id
                      ? {
                          backgroundColor: colors.teal,
                          color: colors.onAccentText,
                          borderColor: colors.teal,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                        }
                      : {
                          backgroundColor: colors.surfaceVariant,
                          color: colors.ink,
                          borderColor: colors.border,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                        }
                  }
                >
                  {f.label}
                </button>
              ))}
            </div>
          )}
        </div>

        {resultsSubTab === 'solutions' ? (
          <div className="space-y-4">
            {filteredReview.map((q) => {
              const userRaw = answers[q.num];
              const grade = AnswerKeyMatcher.scoreQuestion(
                q,
                userRaw,
                posMarks,
                negMarks,
                unkMarks,
                msqPolicy
              );
              const opts = getDisplayOptionOrder(q);
              const stacked = shouldStackOptions(q.questionType, q.options);
              const timeSpentQ = questionTimes[q.num] ?? 0;

              const statusBadge =
                grade.status === 'CORRECT' || grade.status === 'NEUTRALIZED'
                  ? {
                      bg: colors.badgeSuccessBg,
                      fg: colors.badgeSuccessText,
                      label: `${grade.status} (+${grade.marks})`,
                    }
                  : grade.status === 'PARTIAL'
                  ? {
                      bg: colors.badgeWarningBg,
                      fg: colors.badgeWarningText,
                      label: `PARTIAL (+${grade.marks})`,
                    }
                  : grade.status === 'INCORRECT'
                  ? {
                      bg: colors.badgeDangerBg,
                      fg: colors.badgeDangerText,
                      label: `INCORRECT (${grade.marks})`,
                    }
                  : {
                      bg: colors.surfaceVariant,
                      fg: colors.muted,
                      label: `UNANSWERED (${grade.marks})`,
                    };

              return (
                <div
                  key={q.id}
                  data-scroll-anchor={`student-review-q-${q.num}`}
                  className="p-4 space-y-3"
                  style={resolveCardSurfaceCss(colors, tokens)}
                >
                  <div className="es-scroll-row min-w-0 max-w-full justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <span
                        className="px-2.5 py-0.5 rounded text-xs font-bold"
                        style={{ backgroundColor: colors.navyBanner, color: colors.navyBannerText }}
                      >
                        Q.{q.num}
                      </span>
                      <span
                        className="text-[0.6875rem] font-mono flex items-center gap-1"
                        style={{ color: colors.muted }}
                      >
                        <Clock className="w-3 h-3" />
                        {timeSpentQ}s spent
                      </span>
                    </div>

                    <span
                      className="px-2.5 py-0.5 rounded-full text-xs font-bold"
                      style={{ backgroundColor: statusBadge.bg, color: statusBadge.fg }}
                    >
                      {statusBadge.label}
                    </span>
                  </div>

                  <StructuredQuestionView
                    questionText={q.question}
                    formula={q.formula}
                    diagramLabel={q.diagramLabel}
                    diagramUrl={q.diagramUrl}
                    isVerified={q.isVerified}
                    isNeutralized={q.isNeutralized}
                  />

                  <div className={stacked ? 'flex flex-col gap-2' : 'grid grid-cols-1 sm:grid-cols-2 gap-2'}>
                    {opts.map((opt) => {
                      const isOfficial = AnswerKeyMatcher.containsOption(q.correctAnswer, opt.originalKey);
                      const isChosen = AnswerKeyMatcher.containsOption(userRaw, opt.originalKey);

                      let bg = colors.surface;
                      let border = colors.border;
                      if (isOfficial) {
                        bg = colors.greenLight;
                        border = colors.green;
                      } else if (isChosen) {
                        bg = colors.redLight;
                        border = colors.red;
                      }

                      return (
                        <div
                          key={opt.originalKey}
                          className="p-2.5 rounded-lg border flex items-start justify-between gap-2 text-xs"
                          style={{ backgroundColor: bg, borderColor: border }}
                        >
                          <div className="flex items-start gap-2 min-w-0 flex-1">
                            <span className="font-bold">({opt.originalKey})</span>
                            <div className="min-w-0 flex-1">
                              <LatexText text={opt.text} />
                            </div>
                          </div>
                          <div className="flex items-center gap-1 flex-shrink-0">
                            {isOfficial && (
                              <span
                                className="px-1.5 py-0.5 rounded text-[0.625rem] font-bold"
                                style={{
                                  backgroundColor: colors.badgeSuccessBg,
                                  color: colors.badgeSuccessText,
                                }}
                              >
                                Key
                              </span>
                            )}
                            {isChosen && (
                              <span
                                className="px-1.5 py-0.5 rounded text-[0.625rem] font-bold"
                                style={{
                                  backgroundColor: isOfficial
                                    ? colors.badgeSuccessBg
                                    : colors.badgeDangerBg,
                                  color: isOfficial
                                    ? colors.badgeSuccessText
                                    : colors.badgeDangerText,
                                }}
                              >
                                Yours
                              </span>
                            )}
                          </div>
                        </div>
                      );
                    })}
                  </div>

                  {q.explanation && (
                    <div
                      className="p-3 rounded-lg border text-xs"
                      style={{ backgroundColor: colors.blueLight, borderColor: colors.border }}
                    >
                      <div className="font-bold mb-1" style={{ color: colors.tealDark }}>
                        Detailed Explanation:
                      </div>
                      <LatexText text={q.explanation} />
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        ) : (
          /* Diagnostics & Pacing Telemetry Sub-Tab */
          <div className="space-y-5">
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
              {[
                { label: 'Avg Correct Time', value: `${pacingSummary.avgTimeCorrect}s`, color: colors.green },
                { label: 'Avg Wrong Time', value: `${pacingSummary.avgTimeIncorrect}s`, color: colors.red },
                { label: 'Fast & Accurate', value: `${pacingSummary.quadrantCounts.FAST_ACCURATE}`, color: colors.teal },
                { label: 'Slow & Wrong', value: `${pacingSummary.quadrantCounts.SLOW_WRONG}`, color: colors.amber },
              ].map((stat, i) => (
                <div
                  key={i}
                  className="p-3.5 rounded-xl border text-center"
                  style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
                >
                  <div className="text-xl font-black" style={{ color: stat.color }}>
                    {stat.value}
                  </div>
                  <div className="text-[0.6875rem] font-semibold mt-0.5" style={{ color: colors.muted }}>
                    {stat.label}
                  </div>
                </div>
              ))}
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div
                className="p-4 rounded-xl border space-y-2.5"
                style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
              >
                <h4
                  className="text-xs font-bold uppercase tracking-wider flex items-center gap-1.5"
                  style={{ color: colors.inkBold }}
                >
                  <Clock className="w-4 h-4" style={{ color: colors.amber }} />
                  Slowest Questions (Time Sinks)
                </h4>
                {pacingSummary.slowestQuestions.length === 0 ? (
                  <p className="text-xs" style={{ color: colors.muted }}>
                    No active question time recorded.
                  </p>
                ) : (
                  pacingSummary.slowestQuestions.map((item) => (
                    <div
                      key={item.qNum}
                      className="px-3 py-2 rounded-lg border flex items-center justify-between text-xs"
                      style={{ backgroundColor: colors.surface, borderColor: colors.borderLight }}
                    >
                      <span className="font-bold">
                        Q.{item.qNum}{' '}
                        <span className="font-normal capitalize" style={{ color: colors.muted }}>
                          ({item.questionType})
                        </span>
                      </span>
                      <span className="font-mono font-bold">
                        {item.timeSeconds}s • {item.status}
                      </span>
                    </div>
                  ))
                )}
              </div>

              <div
                className="p-4 rounded-xl border space-y-2.5"
                style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
              >
                <h4
                  className="text-xs font-bold uppercase tracking-wider flex items-center gap-1.5"
                  style={{ color: colors.inkBold }}
                >
                  <Zap className="w-4 h-4" style={{ color: colors.green }} />
                  Fastest Accurate Hits
                </h4>
                {pacingSummary.fastestCorrect.length === 0 ? (
                  <p className="text-xs" style={{ color: colors.muted }}>
                    No quick correct answers logged.
                  </p>
                ) : (
                  pacingSummary.fastestCorrect.map((item) => (
                    <div
                      key={item.qNum}
                      className="px-3 py-2 rounded-lg border flex items-center justify-between text-xs"
                      style={{ backgroundColor: colors.surface, borderColor: colors.borderLight }}
                    >
                      <span className="font-bold">Q.{item.qNum}</span>
                      <span className="font-mono font-bold" style={{ color: colors.green }}>
                        {item.timeSeconds}s (+{item.marks})
                      </span>
                    </div>
                  ))
                )}
              </div>
            </div>

            {/* Question-Type Weak-Area Table */}
            <div className="overflow-x-auto" style={resolveCardSurfaceCss(colors, tokens)}>
              <table className="w-full text-xs text-left border-collapse">
                <thead>
                  <tr style={{ backgroundColor: colors.surfaceVariant, color: colors.inkBold }}>
                    <th className="px-3 py-2 border-b" style={{ borderColor: colors.border }}>
                      Question Pattern
                    </th>
                    <th className="px-3 py-2 border-b" style={{ borderColor: colors.border }}>
                      Count
                    </th>
                    <th className="px-3 py-2 border-b" style={{ borderColor: colors.border }}>
                      Correct / Wrong / Skip
                    </th>
                    <th className="px-3 py-2 border-b" style={{ borderColor: colors.border }}>
                      Accuracy
                    </th>
                    <th className="px-3 py-2 border-b" style={{ borderColor: colors.border }}>
                      Avg Pacing
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {pacingSummary.typeBreakdown.map((row) => (
                    <tr
                      key={row.typeLabel}
                      className="border-b last:border-b-0"
                      style={{ borderColor: colors.borderLight }}
                    >
                      <td className="px-3 py-2 font-bold capitalize">{row.typeLabel}</td>
                      <td className="px-3 py-2">{row.total}</td>
                      <td className="px-3 py-2 font-mono">
                        {row.correct} / {row.incorrect} / {row.unanswered}
                      </td>
                      <td className="px-3 py-2 font-bold">{row.accuracyPercent}%</td>
                      <td className="px-3 py-2 font-mono">{row.avgTimeSeconds}s</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
