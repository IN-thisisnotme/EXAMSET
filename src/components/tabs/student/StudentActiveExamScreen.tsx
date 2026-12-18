import React, { useMemo } from 'react';
import { ArrowLeft, ArrowRight, Bookmark, Check, Clock, Grid, Star, X } from 'lucide-react';
import { useTheme } from '../../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../../theme/colors';
import { ExamInterfaceMode, ExamTimerMode, QuestionItem, QuestionPaper } from '../../../types/exam';
import { AnswerKeyMatcher } from '../../../utils/answerKeyMatcher';
import { shouldStackOptions } from '../../../utils/questionFormatter';
import { buildUpscQuestionKey } from '../../../utils/upscWorkspaceEngine';
import { StructuredQuestionView } from '../../StructuredQuestionView';
import { LatexText } from '../../LatexText';
import { DisplayOption, formatClock } from './StudentPortalTypes';

export interface StudentActiveExamScreenProps {
  currentPaper: QuestionPaper;
  activeQuestions: QuestionItem[];
  currentIndex: number;
  currentQuestion: QuestionItem | undefined;
  answers: Record<number, string>;
  markedForReview: Record<number, boolean>;
  visited: Record<number, boolean>;
  interfaceMode: ExamInterfaceMode;
  timerMode: ExamTimerMode;
  timeLeftSeconds: number;
  elapsedSeconds: number;
  targetDurationSeconds: number;
  countdownOverlay: number;
  localFontBias: number;
  paletteOpen: boolean;
  showSubmitModal: boolean;
  posMarks: number;
  negMarks: number;
  bookmarkedQuestionKeys?: string[];
  onToggleUpscBookmark?: (questionKey: string) => void;
  getDisplayOptionOrder: (q: QuestionItem) => DisplayOption[];
  onSkipCountdown: () => void;
  onChangeLocalFontBias: (updater: (prev: number) => number) => void;
  onToggleInterfaceMode: () => void;
  onTogglePaletteOpen: (open?: boolean) => void;
  onPauseToOverview: () => void;
  onOpenSubmitModal: () => void;
  onCloseSubmitModal: () => void;
  onSelectIndex: (idx: number) => void;
  onToggleMarkForReview: (qNum: number) => void;
  onSelectChoice: (q: QuestionItem, originalKey: string) => void;
  onClearResponse: (qNum: number) => void;
  onMarkAndNext: () => void;
  onSaveAndNext: () => void;
  onFinalSubmit: () => void;
}

export const StudentActiveExamScreen: React.FC<StudentActiveExamScreenProps> = ({
  currentPaper,
  activeQuestions,
  currentIndex,
  currentQuestion,
  answers,
  markedForReview,
  visited,
  interfaceMode,
  timerMode,
  timeLeftSeconds,
  elapsedSeconds,
  targetDurationSeconds,
  countdownOverlay,
  localFontBias,
  paletteOpen,
  showSubmitModal,
  posMarks,
  negMarks,
  bookmarkedQuestionKeys,
  onToggleUpscBookmark,
  getDisplayOptionOrder,
  onSkipCountdown,
  onChangeLocalFontBias,
  onToggleInterfaceMode,
  onTogglePaletteOpen,
  onPauseToOverview,
  onOpenSubmitModal,
  onCloseSubmitModal,
  onSelectIndex,
  onToggleMarkForReview,
  onSelectChoice,
  onClearResponse,
  onMarkAndNext,
  onSaveAndNext,
  onFinalSubmit,
}) => {
  const { colors, tokens, isDark, scalePx } = useTheme();
  const readableAccent = isDark ? colors.inkBold : colors.tealDark;
  const bookmarkKeySet = useMemo(
    () => new Set(bookmarkedQuestionKeys || []),
    [bookmarkedQuestionKeys]
  );

  const answeredCount = Object.keys(answers).length;
  const markedCount = Object.values(markedForReview).filter(Boolean).length;
  const isOverTime =
    timerMode === 'OPEN_STOPWATCH' &&
    targetDurationSeconds > 0 &&
    elapsedSeconds > targetDurationSeconds;
  const displayClockText =
    timerMode === 'COUNTDOWN' ? formatClock(timeLeftSeconds) : formatClock(elapsedSeconds);
  const lowTimeWarning = timerMode === 'COUNTDOWN' && timeLeftSeconds > 0 && timeLeftSeconds < 300;

  const paletteStates = activeQuestions.map((q) => {
    const hasAns = Boolean(answers[q.num]);
    const isMarked = Boolean(markedForReview[q.num]);
    const isVisited = Boolean(visited[q.num]);
    if (hasAns && isMarked) return 'ANSWERED_MARKED';
    if (isMarked) return 'MARKED';
    if (hasAns) return 'ANSWERED';
    if (isVisited) return 'NOT_ANSWERED';
    return 'NOT_VISITED';
  });

  const renderPaletteCard = (isMobileDrawer: boolean = false) => (
    <div
      className={
        isMobileDrawer
          ? 'w-full max-w-sm h-[100dvh] border-l shadow-2xl flex flex-col overflow-hidden'
          : 'p-4 space-y-3'
      }
      style={
        isMobileDrawer
          ? { backgroundColor: colors.surface, borderColor: colors.border }
          : resolveCardSurfaceCss(colors, tokens)
      }
      onClick={isMobileDrawer ? (e) => e.stopPropagation() : undefined}
    >
      <div
        className={
          isMobileDrawer
            ? 'px-4 py-3.5 pt-[max(0.875rem,env(safe-area-inset-top))] border-b flex items-center justify-between gap-2 flex-shrink-0'
            : 'flex items-center justify-between'
        }
        style={isMobileDrawer ? { borderColor: colors.border } : undefined}
      >
        <div className="min-w-0">
          <h4 className="text-xs font-bold uppercase tracking-wider" style={{ color: colors.inkBold }}>
            Question Palette
          </h4>
          <p className="text-[0.625rem] font-mono truncate" style={{ color: colors.muted }}>
            Roll {currentPaper.metadata.rollNumber || '0000000001'} • Set{' '}
            {currentPaper.metadata.setNumber || '01'}
          </p>
        </div>
        {isMobileDrawer && (
          <button
            type="button"
            onClick={() => onTogglePaletteOpen(false)}
            className="min-w-[40px] min-h-[40px] flex items-center justify-center rounded-lg border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
            }}
            aria-label="Close Question Palette"
          >
            <X className="w-4 h-4" />
          </button>
        )}
      </div>

      <div className={isMobileDrawer ? 'flex-1 overflow-y-auto p-4 space-y-3' : 'space-y-3'}>
        <div className="grid grid-cols-2 gap-1.5 text-[0.625rem]" style={{ color: colors.ink }}>
          <div className="flex items-center gap-1.5">
            <span className="w-3 h-3 rounded-sm bg-emerald-600 inline-block" />
            <span>Answered ({paletteStates.filter((s) => s === 'ANSWERED').length})</span>
          </div>
          <div className="flex items-center gap-1.5">
            <span className="w-3 h-3 rounded-sm bg-rose-500 inline-block" />
            <span>Not Answered ({paletteStates.filter((s) => s === 'NOT_ANSWERED').length})</span>
          </div>
          <div className="flex items-center gap-1.5">
            <span className="w-3 h-3 rounded-full bg-purple-600 inline-block" />
            <span>Marked ({paletteStates.filter((s) => s === 'MARKED').length})</span>
          </div>
          <div className="flex items-center gap-1.5">
            <span className="w-3 h-3 rounded-full bg-purple-600 ring-2 ring-emerald-400 inline-block" />
            <span>
              Ans &amp; Marked ({paletteStates.filter((s) => s === 'ANSWERED_MARKED').length})
            </span>
          </div>
          <div className="flex items-center gap-1.5 col-span-2">
            <span
              className="w-3 h-3 rounded-sm border inline-block"
              style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
            />
            <span>Not Visited ({paletteStates.filter((s) => s === 'NOT_VISITED').length})</span>
          </div>
        </div>

        <div
          className={`grid grid-cols-4 sm:grid-cols-5 gap-1.5 ${
            isMobileDrawer ? '' : 'max-h-[380px] overflow-y-auto pr-1'
          }`}
        >
          {activeQuestions.map((q, idx) => {
            const st = paletteStates[idx];
            const isCur = idx === currentIndex;
            let bg = colors.surfaceVariant;
            let fg = colors.inkBold;
            let border = colors.border;
            let rounded = 'rounded-lg';

            if (st === 'ANSWERED') {
              bg = '#059669';
              fg = '#FFFFFF';
              border = '#047857';
            } else if (st === 'NOT_ANSWERED') {
              bg = '#E11D48';
              fg = '#FFFFFF';
              border = '#BE123C';
            } else if (st === 'MARKED') {
              bg = '#7C3AED';
              fg = '#FFFFFF';
              border = '#6D28D9';
              rounded = 'rounded-full';
            } else if (st === 'ANSWERED_MARKED') {
              bg = '#7C3AED';
              fg = '#FFFFFF';
              border = '#10B981';
              rounded = 'rounded-full';
            }

            return (
              <button
                key={q.id}
                type="button"
                onClick={() => {
                  onSelectIndex(idx);
                  onTogglePaletteOpen(false);
                }}
                className={`min-h-[42px] border text-xs font-bold flex items-center justify-center relative transition ${rounded} ${
                  isCur ? 'ring-2 ring-offset-1 ring-sky-500' : ''
                }`}
                style={{ backgroundColor: bg, color: fg, borderColor: border }}
              >
                {q.num}
                {st === 'ANSWERED_MARKED' && (
                  <span className="absolute -bottom-0.5 -right-0.5 w-2.5 h-2.5 rounded-full bg-emerald-400 border border-white" />
                )}
              </button>
            );
          })}
        </div>
      </div>

      {isMobileDrawer && (
        <div
          className="px-4 pt-2.5 pb-[max(0.75rem,env(safe-area-inset-bottom))] border-t flex items-center justify-between gap-2 text-xs flex-shrink-0"
          style={{ borderColor: colors.border, backgroundColor: colors.surfaceVariant }}
        >
          <span className="text-[0.6875rem] font-semibold" style={{ color: colors.muted }}>
            {answeredCount}/{activeQuestions.length} Answered
          </span>
          <button
            type="button"
            onClick={() => onTogglePaletteOpen(false)}
            className="px-3 py-1.5 border font-bold text-xs min-h-[44px]"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: readableAccent,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Back to Question
          </button>
        </div>
      )}
    </div>
  );

  return (
    <div
      data-testid="student-active-exam-screen"
      className="flex-1 min-h-0 h-full overflow-y-auto overscroll-contain p-2.5 sm:p-4 lg:p-5 pt-[max(0.625rem,env(safe-area-inset-top))] pb-[max(1rem,env(safe-area-inset-bottom))] space-y-4 relative es-stage-fade-in"
    >
      {/* 3-2-1 Readiness Overlay */}
      {countdownOverlay > 0 && (
        <div
          className="fixed inset-0 z-50 flex flex-col items-center justify-center p-6 backdrop-blur-md"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.88)', color: '#FFFFFF' }}
        >
          <div className="text-xs uppercase tracking-widest opacity-80 font-bold">
            Preparing Examination Session
          </div>
          <div className="text-7xl font-black my-4">{countdownOverlay}</div>
          <p className="text-xs opacity-80 mb-6 text-center max-w-sm">
            {currentPaper.metadata.title} • {activeQuestions.length} Questions
          </p>
          <button
            onClick={onSkipCountdown}
            className="px-5 py-2 rounded-xl text-xs font-bold bg-white text-slate-900 hover:opacity-90"
          >
            Skip Countdown &amp; Start Now
          </button>
        </div>
      )}

      {/* Active Top Control Bar */}
      <div
        className="px-3 sm:px-4 py-3 rounded-xl shadow flex flex-col sm:flex-row sm:items-center justify-between gap-2.5 sm:gap-3"
        style={{ backgroundColor: colors.navyBanner, color: colors.navyBannerText }}
      >
        <div className="min-w-0 flex-1">
          <h3 className="font-bold text-sm es-scroll-x" title={currentPaper.metadata.title}>
            {currentPaper.metadata.title}
          </h3>
          <p className="text-[0.6875rem] opacity-80 tabular-nums es-scroll-x">
            {interfaceMode === 'TCS_ION_CBT'
              ? `Q.${currentQuestion?.num} (${currentIndex + 1}/${activeQuestions.length})`
              : `${activeQuestions.length} Questions`}{' '}
            • Answered {answeredCount}/{activeQuestions.length}
          </p>
        </div>

        <div className="es-scroll-row min-w-0 max-w-full gap-2">
          <div className="flex items-center rounded-lg bg-white/10 border border-white/15 overflow-hidden text-[0.6875rem] font-bold">
            <button
              onClick={() => onChangeLocalFontBias((b) => Math.max(-2, b - 1))}
              className="px-2 py-1 hover:bg-white/15"
              title="Decrease question font size"
            >
              A-
            </button>
            <button
              onClick={() => onChangeLocalFontBias(() => 0)}
              className="px-2 py-1 hover:bg-white/15 border-x border-white/15"
              title="Reset font size"
            >
              A
            </button>
            <button
              onClick={() => onChangeLocalFontBias((b) => Math.min(5, b + 1))}
              className="px-2 py-1 hover:bg-white/15"
              title="Increase question font size"
            >
              A+
            </button>
          </div>

          <button
            onClick={onToggleInterfaceMode}
            className="px-2.5 py-1.5 rounded-lg bg-white/10 hover:bg-white/20 text-[0.6875rem] font-bold"
          >
            {interfaceMode === 'TCS_ION_CBT' ? 'Paper Mode' : 'CBT Mode'}
          </button>

          <div
            className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg border font-mono text-xs font-bold ${
              lowTimeWarning || isOverTime
                ? 'bg-rose-600 border-rose-400 animate-pulse'
                : 'bg-white/10 border-white/20'
            }`}
          >
            <Clock className="w-3.5 h-3.5" />
            <span>{displayClockText}</span>
            {isOverTime && <span className="text-[0.625rem] uppercase">Over</span>}
          </div>

          {interfaceMode === 'TCS_ION_CBT' && (
            <button
              onClick={() => onTogglePaletteOpen()}
              className="lg:hidden flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-white/15 text-xs font-bold"
            >
              <Grid className="w-3.5 h-3.5" />
              Palette
            </button>
          )}

          <button
            onClick={onPauseToOverview}
            className="px-2.5 py-1.5 rounded-lg bg-white/10 hover:bg-white/20 text-xs font-semibold"
            title="Pause & return to lobby (progress preserved)"
          >
            Pause
          </button>

          <button
            onClick={onOpenSubmitModal}
            className="px-3.5 py-1.5 rounded-lg text-xs font-bold bg-emerald-600 hover:bg-emerald-500 text-white shadow"
          >
            Finish &amp; Submit
          </button>
        </div>
      </div>

      {/* Mode A: TCS iON CBT Single Question View */}
      {interfaceMode === 'TCS_ION_CBT' && currentQuestion && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 lg:gap-5">
          <div
            className="lg:col-span-8 min-w-0 p-4 sm:p-6 flex flex-col justify-between min-h-[280px] lg:min-h-[460px] space-y-4 sm:space-y-5"
            style={resolveCardSurfaceCss(colors, tokens)}
          >
            <div className="space-y-4">
              <div
                className="es-scroll-row min-w-0 max-w-full justify-between gap-2 pb-3 border-b"
                style={{ borderColor: colors.borderLight }}
              >
                <div className="flex items-center gap-2">
                  <span
                    className="px-2.5 py-1 rounded-md text-xs font-bold"
                    style={{ backgroundColor: colors.tealLight, color: readableAccent }}
                  >
                    Question {currentQuestion.num}
                  </span>
                  {AnswerKeyMatcher.isMultiSelect(currentQuestion) && (
                    <span
                      className="px-2 py-0.5 rounded-full text-[0.625rem] font-bold"
                      style={{
                        backgroundColor: colors.badgeWarningBg,
                        color: colors.badgeWarningText,
                      }}
                    >
                      MSQ (Select all that apply)
                    </span>
                  )}
                  <span className="text-[0.6875rem] font-mono" style={{ color: colors.muted }}>
                    +{posMarks} / -{negMarks}
                  </span>
                </div>

                <div className="flex items-center gap-2 flex-shrink-0">
                  {onToggleUpscBookmark && (() => {
                    const qKey = buildUpscQuestionKey(currentQuestion.question);
                    const isSaved = bookmarkKeySet.has(qKey);
                    return (
                      <button
                        type="button"
                        data-testid="upsc-bookmark-active-cbt"
                        onClick={() => onToggleUpscBookmark(qKey)}
                        className="flex items-center gap-1.5 px-3 py-1 rounded-lg text-xs font-bold border min-h-[36px]"
                        style={
                          isSaved
                            ? {
                                backgroundColor: colors.badgeWarningBg,
                                color: colors.badgeWarningText,
                                borderColor: colors.amber,
                              }
                            : {
                                backgroundColor: colors.surfaceVariant,
                                color: colors.ink,
                                borderColor: colors.border,
                              }
                        }
                        aria-label={isSaved ? 'Remove UPSC Bookmark' : 'Bookmark in UPSC Studio'}
                      >
                        <Star className={`w-3.5 h-3.5 ${isSaved ? 'fill-current' : ''}`} />
                        <span>{isSaved ? 'Saved' : 'Save'}</span>
                      </button>
                    );
                  })()}
                  <button
                    type="button"
                    onClick={() => onToggleMarkForReview(currentQuestion.num)}
                    className="flex items-center gap-1.5 px-3 py-1 rounded-lg text-xs font-bold border min-h-[36px]"
                    style={
                      markedForReview[currentQuestion.num]
                        ? {
                            backgroundColor: colors.purpleLight,
                            color: colors.purple,
                            borderColor: colors.purple,
                          }
                        : {
                            backgroundColor: colors.surfaceVariant,
                            color: colors.ink,
                            borderColor: colors.border,
                          }
                    }
                  >
                    <Bookmark className="w-3.5 h-3.5" />
                    {markedForReview[currentQuestion.num] ? 'Marked for Review' : 'Mark for Review'}
                  </button>
                </div>
              </div>

              <div style={{ fontSize: scalePx(15 + localFontBias) }}>
                <StructuredQuestionView
                  questionText={currentQuestion.question}
                  formula={currentQuestion.formula}
                  diagramLabel={currentQuestion.diagramLabel}
                  diagramUrl={currentQuestion.diagramUrl}
                  isVerified={currentQuestion.isVerified}
                  isNeutralized={currentQuestion.isNeutralized}
                />
              </div>

              {(() => {
                const isMsq = AnswerKeyMatcher.isMultiSelect(currentQuestion);
                const opts = getDisplayOptionOrder(currentQuestion);
                const stacked = shouldStackOptions(
                  currentQuestion.questionType,
                  currentQuestion.options
                );
                const rawAns = answers[currentQuestion.num];

                return (
                  <div
                    className={
                      stacked ? 'flex flex-col gap-2.5' : 'grid grid-cols-1 sm:grid-cols-2 gap-2.5'
                    }
                  >
                    {opts.map((opt) => {
                      const isSel = AnswerKeyMatcher.containsOption(rawAns, opt.originalKey);
                      return (
                        <button
                          key={opt.originalKey}
                          type="button"
                          onClick={() => onSelectChoice(currentQuestion, opt.originalKey)}
                          className="w-full p-3.5 rounded-xl border text-left flex items-start justify-between gap-3 transition"
                          style={{
                            backgroundColor: isSel ? colors.tealLight : colors.surfaceVariant,
                            borderColor: isSel ? colors.teal : colors.border,
                            fontSize: scalePx(13.5 + localFontBias),
                          }}
                        >
                          <div className="flex items-start gap-2.5 min-w-0 flex-1">
                            <span
                              className={`w-7 h-7 flex items-center justify-center font-bold text-xs flex-shrink-0 ${
                                isMsq ? 'rounded-md' : 'rounded-full'
                              }`}
                              style={{
                                backgroundColor: isSel ? colors.teal : colors.surface,
                                color: isSel ? colors.onAccentText : colors.inkBold,
                                border: `1px solid ${isSel ? colors.teal : colors.border}`,
                              }}
                            >
                              {opt.displayLabel}
                            </span>
                            <div className="min-w-0 flex-1 leading-relaxed" style={{ color: colors.inkBold }}>
                              <LatexText text={opt.text} />
                            </div>
                          </div>

                          <div
                            className={`w-4 h-4 mt-1 flex items-center justify-center border flex-shrink-0 ${
                              isMsq ? 'rounded' : 'rounded-full'
                            }`}
                            style={{
                              borderColor: isSel ? colors.teal : colors.border,
                              backgroundColor: isSel ? colors.teal : 'transparent',
                              color: colors.onAccentText,
                            }}
                          >
                            {isSel && <Check className="w-2.5 h-2.5 stroke-[3]" />}
                          </div>
                        </button>
                      );
                    })}
                  </div>
                );
              })()}
            </div>

            <div
              className="pt-4 border-t es-scroll-row min-w-0 max-w-full justify-between gap-2"
              style={{ borderColor: colors.borderLight }}
            >
              <div className="flex items-center gap-2">
                <button
                  onClick={() => onClearResponse(currentQuestion.num)}
                  disabled={!answers[currentQuestion.num]}
                  className="px-3 py-2 rounded-lg text-xs font-semibold border disabled:opacity-40"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    color: colors.ink,
                    borderColor: colors.border,
                  }}
                >
                  Clear Response
                </button>
                <button
                  onClick={onMarkAndNext}
                  className="px-3 py-2 rounded-lg text-xs font-bold border"
                  style={{
                    backgroundColor: colors.purpleLight,
                    color: colors.purple,
                    borderColor: colors.purple,
                  }}
                >
                  Mark &amp; Next
                </button>
              </div>

              <div className="flex items-center gap-2">
                <button
                  onClick={() => onSelectIndex(Math.max(0, currentIndex - 1))}
                  disabled={currentIndex === 0}
                  className="flex items-center gap-1 px-3.5 py-2 rounded-lg text-xs font-bold border disabled:opacity-40"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    color: colors.inkBold,
                    borderColor: colors.border,
                  }}
                >
                  <ArrowLeft className="w-3.5 h-3.5" />
                  Prev
                </button>
                <button
                  onClick={onSaveAndNext}
                  className="flex items-center gap-1 px-4 py-2 rounded-lg text-xs font-bold"
                  style={{
                    backgroundColor: colors.primaryButtonBg,
                    color: colors.primaryButtonText,
                  }}
                >
                  <span>
                    {currentIndex === activeQuestions.length - 1 ? 'Review & Finish' : 'Save & Next'}
                  </span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>
          </div>

          <div className="hidden lg:block lg:col-span-4">{renderPaletteCard(false)}</div>

          {paletteOpen && (
            <div
              className="fixed inset-0 z-50 flex justify-end bg-black/50 lg:hidden"
              onClick={() => onTogglePaletteOpen(false)}
            >
              {renderPaletteCard(true)}
            </div>
          )}
        </div>
      )}

      {/* Mode B: Continuous Scrollable Paper */}
      {interfaceMode === 'SCROLLABLE_PAPER' && (
        <div className="space-y-4">
          {activeQuestions.map((q, idx) => {
            const isMsq = AnswerKeyMatcher.isMultiSelect(q);
            const opts = getDisplayOptionOrder(q);
            const stacked = shouldStackOptions(q.questionType, q.options);
            const rawAns = answers[q.num];

            return (
              <div
                key={q.id}
                data-scroll-anchor={`student-active-q-${q.num}`}
                onClick={() => onSelectIndex(idx)}
                className="p-5 space-y-3"
                style={resolveCardSurfaceCss(colors, tokens)}
              >
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <span
                      className="px-2.5 py-0.5 rounded text-xs font-bold"
                      style={{ backgroundColor: colors.navyBanner, color: colors.navyBannerText }}
                    >
                      Q.{q.num}
                    </span>
                    {isMsq && (
                      <span
                        className="px-2 py-0.5 rounded-full text-[0.625rem] font-bold"
                        style={{
                          backgroundColor: colors.badgeWarningBg,
                          color: colors.badgeWarningText,
                        }}
                      >
                        MSQ
                      </span>
                    )}
                  </div>
                  <div className="flex items-center gap-2">
                    {rawAns && (
                      <button
                        type="button"
                        onClick={() => onClearResponse(q.num)}
                        className="text-[0.6875rem] font-semibold"
                        style={{ color: colors.muted }}
                      >
                        Clear
                      </button>
                    )}
                    {onToggleUpscBookmark && (() => {
                      const qKey = buildUpscQuestionKey(q.question);
                      const isSaved = bookmarkKeySet.has(qKey);
                      return (
                        <button
                          type="button"
                          data-testid={`upsc-bookmark-active-scroll-${q.num}`}
                          onClick={(e) => {
                            e.stopPropagation();
                            onToggleUpscBookmark(qKey);
                          }}
                          className="p-1.5 rounded min-w-[36px] min-h-[36px] flex items-center justify-center"
                          style={{ color: isSaved ? colors.amber : colors.muted }}
                          title={isSaved ? 'Remove UPSC Bookmark' : 'Bookmark in UPSC Studio'}
                          aria-label={isSaved ? 'Remove UPSC Bookmark' : 'Bookmark in UPSC Studio'}
                        >
                          <Star className={`w-4 h-4 ${isSaved ? 'fill-current' : ''}`} />
                        </button>
                      );
                    })()}
                    <button
                      type="button"
                      onClick={() => onToggleMarkForReview(q.num)}
                      className="p-1.5 rounded min-w-[36px] min-h-[36px] flex items-center justify-center"
                      style={{ color: markedForReview[q.num] ? colors.purple : colors.muted }}
                      title="Mark for review"
                    >
                      <Bookmark className="w-4 h-4" />
                    </button>
                  </div>
                </div>

                <div style={{ fontSize: scalePx(14 + localFontBias) }}>
                  <StructuredQuestionView
                    questionText={q.question}
                    formula={q.formula}
                    diagramLabel={q.diagramLabel}
                    diagramUrl={q.diagramUrl}
                    isVerified={q.isVerified}
                    isNeutralized={q.isNeutralized}
                  />
                </div>

                <div className={stacked ? 'flex flex-col gap-2' : 'grid grid-cols-1 sm:grid-cols-2 gap-2'}>
                  {opts.map((opt) => {
                    const isSel = AnswerKeyMatcher.containsOption(rawAns, opt.originalKey);
                    return (
                      <button
                        key={opt.originalKey}
                        type="button"
                        onClick={() => onSelectChoice(q, opt.originalKey)}
                        className="p-3 rounded-xl border text-left flex items-start gap-2.5 text-xs transition"
                        style={{
                          backgroundColor: isSel ? colors.tealLight : colors.surfaceVariant,
                          borderColor: isSel ? colors.teal : colors.border,
                        }}
                      >
                        <span
                          className={`w-6 h-6 flex items-center justify-center font-bold flex-shrink-0 ${
                            isMsq ? 'rounded' : 'rounded-full'
                          }`}
                          style={{
                            backgroundColor: isSel ? colors.teal : colors.surface,
                            color: isSel ? colors.onAccentText : colors.inkBold,
                            border: `1px solid ${colors.border}`,
                          }}
                        >
                          {opt.displayLabel}
                        </span>
                        <div className="min-w-0 flex-1" style={{ color: colors.inkBold }}>
                          <LatexText text={opt.text} />
                        </div>
                      </button>
                    );
                  })}
                </div>
              </div>
            );
          })}

          <div className="flex justify-end pt-2">
            <button
              onClick={onOpenSubmitModal}
              className="px-6 py-3 rounded-xl text-sm font-bold bg-emerald-600 hover:bg-emerald-500 text-white shadow"
            >
              Finish &amp; Evaluate All Responses ({answeredCount}/{activeQuestions.length})
            </button>
          </div>
        </div>
      )}

      {/* Submit Confirmation Modal */}
      {showSubmitModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 backdrop-blur-sm"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.58)' }}
        >
          <div
            className="w-full max-w-md p-6 shadow-2xl border space-y-4"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.ink,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
          >
            <h3 className="text-lg font-bold" style={{ color: colors.inkBold }}>
              Confirm Final Submission
            </h3>
            <div
              className="p-4 border space-y-2 text-xs"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                borderRadius: `${tokens.cardRadiusPx}px`,
              }}
            >
              <div className="flex justify-between">
                <span>Total Questions:</span>
                <strong>{activeQuestions.length}</strong>
              </div>
              <div className="flex justify-between" style={{ color: colors.green }}>
                <span>Answered:</span>
                <strong>{answeredCount}</strong>
              </div>
              <div className="flex justify-between" style={{ color: colors.muted }}>
                <span>Unanswered:</span>
                <strong>{activeQuestions.length - answeredCount}</strong>
              </div>
              <div className="flex justify-between" style={{ color: colors.purple }}>
                <span>Marked for Review:</span>
                <strong>{markedCount}</strong>
              </div>
            </div>
            <div className="flex justify-end gap-2">
              <button
                onClick={onCloseSubmitModal}
                className="px-4 py-2 min-h-[44px] text-xs font-semibold border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  color: colors.ink,
                  borderColor: colors.border,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Resume Exam
              </button>
              <button
                onClick={onFinalSubmit}
                className="px-5 py-2 min-h-[44px] text-xs font-bold bg-emerald-600 hover:bg-emerald-500 text-white shadow"
                style={{ borderRadius: `${tokens.controlRadiusPx}px` }}
              >
                Submit &amp; View Results
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
