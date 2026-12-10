import React from 'react';
import {
  Activity,
  Grid,
  History,
  List,
  PauseCircle,
  Play,
  Shuffle,
  Sliders,
  Target,
  Timer,
} from 'lucide-react';
import { useTheme } from '../../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../../theme/colors';
import {
  ActiveExamSession,
  AttemptRecord,
  ExamInterfaceMode,
  ExamTimerMode,
  MsqScoringPolicy,
  QuestionPaper,
} from '../../../types/exam';
import { AnswerKeyMatcher } from '../../../utils/answerKeyMatcher';
import { formatClock } from './StudentPortalTypes';

export interface StudentOverviewScreenProps {
  currentPaper: QuestionPaper;
  paperAttempts: AttemptRecord[];
  savedSession: ActiveExamSession | null;
  posMarks: number;
  negMarks: number;
  unkMarks: number;
  msqPolicy: MsqScoringPolicy;
  interfaceMode: ExamInterfaceMode;
  onChangeInterfaceMode: (mode: ExamInterfaceMode) => void;
  timerMode: ExamTimerMode;
  onChangeTimerMode: (mode: ExamTimerMode) => void;
  customMinutes: number;
  onChangeCustomMinutes: (minutes: number) => void;
  shuffleOptions: boolean;
  onChangeShuffleOptions: (shuffle: boolean) => void;
  latestAttempt: AttemptRecord | null;
  wrongOrPartialNumsFromLatest: number[];
  unattemptedNumsFromLatest: number[];
  onOpenHistoryModal: () => void;
  onOpenPsychometricModal: () => void;
  onDiscardSavedSession: () => void;
  onResumeSession: () => void;
  onStartNewTest: (subsetNums?: number[] | null) => void;
}

export const StudentOverviewScreen: React.FC<StudentOverviewScreenProps> = ({
  currentPaper,
  paperAttempts,
  savedSession,
  posMarks,
  negMarks,
  unkMarks,
  msqPolicy,
  interfaceMode,
  onChangeInterfaceMode,
  timerMode,
  onChangeTimerMode,
  customMinutes,
  onChangeCustomMinutes,
  shuffleOptions,
  onChangeShuffleOptions,
  latestAttempt,
  wrongOrPartialNumsFromLatest,
  unattemptedNumsFromLatest,
  onOpenHistoryModal,
  onOpenPsychometricModal,
  onDiscardSavedSession,
  onResumeSession,
  onStartNewTest,
}) => {
  const { colors, tokens } = useTheme();
  const msqCount = currentPaper.questions.filter((q) => AnswerKeyMatcher.isMultiSelect(q)).length;
  const optECount = currentPaper.questions.filter((q) => Boolean(q.options.e?.trim())).length;

  return (
    <div
      className="max-w-4xl mx-auto overflow-hidden"
      style={resolveCardSurfaceCss(colors, tokens)}
    >
      {/* Banner Header */}
      <div
        className="p-6 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4"
        style={{ backgroundColor: colors.navyBanner, color: colors.navyBannerText }}
      >
        <div>
          <div className="es-scroll-row min-w-0 max-w-full gap-2">
            <span className="text-[0.6875rem] font-bold uppercase tracking-wider px-2.5 py-0.5 rounded-full bg-white/15">
              CBT &amp; Continuous Test Portal
            </span>
            <span className="text-[0.6875rem] font-mono px-2 py-0.5 rounded bg-white/10">
              Set {currentPaper.metadata.setNumber || '01'}
            </span>
            {msqCount > 0 && (
              <span className="text-[0.6875rem] font-bold px-2 py-0.5 rounded bg-amber-400/20 text-amber-200">
                {msqCount} MSQ
              </span>
            )}
            {optECount > 0 && (
              <span className="text-[0.6875rem] font-bold px-2 py-0.5 rounded bg-teal-400/20 text-teal-100">
                5 Options (A–E)
              </span>
            )}
          </div>
          <h2 className="text-xl sm:text-2xl font-black mt-2 es-clamp-2" title={currentPaper.metadata.title}>
            {currentPaper.metadata.title}
          </h2>
          <p className="es-scroll-x text-xs opacity-85 mt-1">
            {currentPaper.metadata.subject}
            {currentPaper.metadata.topic ? ` • ${currentPaper.metadata.topic}` : ''} • Roll:{' '}
            {currentPaper.metadata.rollNumber || '0000000001'} • Booklet:{' '}
            {currentPaper.metadata.bookletNumber || '0000001'}
          </p>
        </div>

        <div className="es-scroll-row min-w-0 max-w-full gap-2">
          <button
            onClick={onOpenHistoryModal}
            className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] text-xs font-bold bg-white/15 hover:bg-white/25 transition"
            style={{ borderRadius: `${tokens.controlRadiusPx}px` }}
          >
            <History className="w-3.5 h-3.5" />
            <span>Attempts ({paperAttempts.length})</span>
          </button>
          <button
            onClick={onOpenPsychometricModal}
            className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] text-xs font-bold bg-white/15 hover:bg-white/25 transition"
            style={{ borderRadius: `${tokens.controlRadiusPx}px` }}
          >
            <Activity className="w-3.5 h-3.5" />
            <span>Psychometrics (CTT)</span>
          </button>
        </div>
      </div>

      <div className="p-6 space-y-6">
        {/* Resume Banner */}
        {savedSession && (
          <div
            className="p-4 rounded-xl border flex flex-col sm:flex-row sm:items-center justify-between gap-3"
            style={{ backgroundColor: colors.tealLight, borderColor: colors.teal }}
          >
            <div className="space-y-0.5">
              <div className="text-xs font-bold flex items-center gap-1.5" style={{ color: colors.tealDark }}>
                <PauseCircle className="w-4 h-4" />
                Paused Examination Session Found
              </div>
              <p className="text-[0.6875rem]" style={{ color: colors.ink }}>
                {Object.keys(savedSession.answers || {}).length} of {currentPaper.questions.length} answered • Elapsed{' '}
                {formatClock(savedSession.elapsedSeconds)}
              </p>
            </div>
            <div className="flex items-center gap-2">
              <button
                onClick={onDiscardSavedSession}
                className="px-3 py-1.5 rounded-lg text-xs font-semibold border"
                style={{ backgroundColor: colors.surface, color: colors.red, borderColor: colors.border }}
              >
                Discard
              </button>
              <button
                onClick={onResumeSession}
                className="flex items-center gap-1.5 px-4 py-1.5 rounded-lg text-xs font-bold"
                style={{ backgroundColor: colors.teal, color: colors.onAccentText }}
              >
                <Play className="w-3.5 h-3.5" />
                Resume Session
              </button>
            </div>
          </div>
        )}

        {/* Marking Scheme Grid */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-center">
          <div
            className="p-3 rounded-xl border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
          >
            <div className="text-lg font-black" style={{ color: colors.inkBold }}>
              {currentPaper.questions.length}
            </div>
            <div className="text-[0.6875rem]" style={{ color: colors.muted }}>
              Total Questions
            </div>
          </div>
          <div
            className="p-3 rounded-xl border"
            style={{ backgroundColor: colors.badgeSuccessBg, borderColor: colors.border }}
          >
            <div className="text-lg font-black" style={{ color: colors.badgeSuccessText }}>
              +{posMarks}
            </div>
            <div className="text-[0.6875rem]" style={{ color: colors.badgeSuccessText }}>
              Correct Mark
            </div>
          </div>
          <div
            className="p-3 rounded-xl border"
            style={{ backgroundColor: colors.badgeDangerBg, borderColor: colors.border }}
          >
            <div className="text-lg font-black" style={{ color: colors.badgeDangerText }}>
              -{negMarks}
            </div>
            <div className="text-[0.6875rem]" style={{ color: colors.badgeDangerText }}>
              Negative Penalty
            </div>
          </div>
          <div
            className="p-3 rounded-xl border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
          >
            <div className="text-xs font-black mt-1" style={{ color: colors.inkBold }}>
              {msqPolicy === 'PARTIAL_STRICT' ? 'MSQ Partial' : 'MSQ All/Nothing'}
            </div>
            <div className="text-[0.6875rem] mt-0.5" style={{ color: colors.muted }}>
              Skip: {unkMarks > 0 ? `-${unkMarks}` : '0'}
            </div>
          </div>
        </div>

        {/* Configuration Controls */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {/* Interface Mode */}
          <div
            className="p-4 space-y-3"
            style={resolveCardSurfaceCss(colors, tokens)}
          >
            <div
              className="text-xs font-bold uppercase tracking-wider flex items-center gap-1.5"
              style={{ color: colors.muted }}
            >
              <Sliders className="w-3.5 h-3.5" />
              Exam Interface Mode
            </div>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => onChangeInterfaceMode('TCS_ION_CBT')}
                className="p-3 min-h-[44px] text-left transition"
                style={{
                  ...resolveCardSurfaceCss(colors, tokens, { selected: interfaceMode === 'TCS_ION_CBT' }),
                  color: interfaceMode === 'TCS_ION_CBT' ? colors.inkBold : colors.ink,
                }}
              >
                <div className="flex items-center gap-1.5 text-xs font-bold">
                  <Grid className="w-3.5 h-3.5" />
                  Standard CBT Mode
                </div>
                <div className="text-[0.625rem] mt-1" style={{ color: colors.muted }}>
                  1 question/screen, 5-state palette &amp; shortcuts
                </div>
              </button>

              <button
                type="button"
                onClick={() => onChangeInterfaceMode('SCROLLABLE_PAPER')}
                className="p-3 min-h-[44px] text-left transition"
                style={{
                  ...resolveCardSurfaceCss(colors, tokens, { selected: interfaceMode === 'SCROLLABLE_PAPER' }),
                  color: interfaceMode === 'SCROLLABLE_PAPER' ? colors.inkBold : colors.ink,
                }}
              >
                <div className="flex items-center gap-1.5 text-xs font-bold">
                  <List className="w-3.5 h-3.5" />
                  Scrollable Paper
                </div>
                <div className="text-[0.625rem] mt-1" style={{ color: colors.muted }}>
                  Full paper flow with inline answers
                </div>
              </button>
            </div>

            <label
              className="flex items-center justify-between pt-2 border-t cursor-pointer text-xs"
              style={{ borderColor: colors.borderLight }}
            >
              <span className="flex items-center gap-1.5 font-semibold" style={{ color: colors.inkBold }}>
                <Shuffle className="w-3.5 h-3.5" style={{ color: colors.teal }} />
                Shuffle Options Deterministically
              </span>
              <input
                type="checkbox"
                checked={shuffleOptions}
                onChange={(e) => onChangeShuffleOptions(e.target.checked)}
              />
            </label>
          </div>

          {/* Timer Mode */}
          <div
            className="p-4 space-y-3"
            style={resolveCardSurfaceCss(colors, tokens)}
          >
            <div
              className="text-xs font-bold uppercase tracking-wider flex items-center gap-1.5"
              style={{ color: colors.muted }}
            >
              <Timer className="w-3.5 h-3.5" />
              Clock &amp; Timing Mode
            </div>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => onChangeTimerMode('COUNTDOWN')}
                className="p-3 min-h-[44px] text-left transition"
                style={{
                  ...resolveCardSurfaceCss(colors, tokens, { selected: timerMode === 'COUNTDOWN' }),
                  color: timerMode === 'COUNTDOWN' ? colors.inkBold : colors.ink,
                }}
              >
                <div className="text-xs font-bold">Timed Countdown</div>
                <div className="text-[0.625rem] mt-1" style={{ color: colors.muted }}>
                  Auto-submits when clock hits zero
                </div>
              </button>

              <button
                type="button"
                onClick={() => onChangeTimerMode('OPEN_STOPWATCH')}
                className="p-3 min-h-[44px] text-left transition"
                style={{
                  ...resolveCardSurfaceCss(colors, tokens, { selected: timerMode === 'OPEN_STOPWATCH' }),
                  color: timerMode === 'OPEN_STOPWATCH' ? colors.inkBold : colors.ink,
                }}
              >
                <div className="text-xs font-bold">Open Stopwatch</div>
                <div className="text-[0.625rem] mt-1" style={{ color: colors.muted }}>
                  Counts up; alerts past target time
                </div>
              </button>
            </div>

            <div
              className="flex items-center justify-between gap-2 pt-2 border-t text-xs"
              style={{ borderColor: colors.borderLight }}
            >
              <span className="font-semibold" style={{ color: colors.ink }}>
                {timerMode === 'COUNTDOWN' ? 'Duration (Minutes):' : 'Soft Target (Minutes):'}
              </span>
              <div className="es-scroll-row min-w-0 gap-1.5">
                {[15, 30, 60, 120].map((m) => (
                  <button
                    key={m}
                    type="button"
                    onClick={() => onChangeCustomMinutes(m)}
                    className="px-2.5 py-1 min-h-[44px] border text-[0.6875rem] font-bold"
                    style={
                      customMinutes === m
                        ? {
                            backgroundColor: colors.teal,
                            color: colors.onAccentText,
                            borderColor: colors.teal,
                            borderRadius: `${tokens.pillRadiusPx}px`,
                          }
                        : {
                            backgroundColor: colors.surface,
                            color: colors.ink,
                            borderColor: colors.border,
                            borderRadius: `${tokens.pillRadiusPx}px`,
                          }
                    }
                  >
                    {m}m
                  </button>
                ))}
                <input
                  type="number"
                  min={1}
                  max={360}
                  value={customMinutes}
                  onChange={(e) => onChangeCustomMinutes(Math.max(1, Number(e.target.value) || 1))}
                  className="w-16 px-2 py-1 min-h-[44px] border text-xs font-bold text-center"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                />
              </div>
            </div>
          </div>
        </div>

        {/* Targeted Practice Shortcuts if prior attempt exists */}
        {latestAttempt &&
          (wrongOrPartialNumsFromLatest.length > 0 || unattemptedNumsFromLatest.length > 0) && (
            <div
              className="p-3.5 rounded-xl border es-scroll-row min-w-0 max-w-full justify-between gap-2"
              style={{ backgroundColor: colors.blueLight, borderColor: colors.border }}
            >
              <div
                className="flex items-center gap-2 text-xs font-semibold flex-shrink-0"
                style={{ color: colors.inkBold }}
              >
                <Target className="w-4 h-4" style={{ color: colors.teal }} />
                <span>Targeted Retry Drills (from last attempt):</span>
              </div>
              <div className="es-scroll-row min-w-0 gap-2">
                {wrongOrPartialNumsFromLatest.length > 0 && (
                  <button
                    onClick={() => onStartNewTest(wrongOrPartialNumsFromLatest)}
                    className="px-3 py-1.5 rounded-lg text-xs font-bold border"
                    style={{
                      backgroundColor: colors.badgeDangerBg,
                      color: colors.badgeDangerText,
                      borderColor: colors.border,
                    }}
                  >
                    Retry Wrong / Partial ({wrongOrPartialNumsFromLatest.length})
                  </button>
                )}
                {unattemptedNumsFromLatest.length > 0 && (
                  <button
                    onClick={() => onStartNewTest(unattemptedNumsFromLatest)}
                    className="px-3 py-1.5 rounded-lg text-xs font-bold border"
                    style={{
                      backgroundColor: colors.badgeWarningBg,
                      color: colors.badgeWarningText,
                      borderColor: colors.border,
                    }}
                  >
                    Retry Unattempted ({unattemptedNumsFromLatest.length})
                  </button>
                )}
              </div>
            </div>
          )}

        {/* Primary Start Action */}
        <div
          className="flex flex-col sm:flex-row items-center justify-between gap-3 pt-2 border-t"
          style={{ borderColor: colors.borderLight }}
        >
          <div className="text-[0.6875rem]" style={{ color: colors.muted }}>
            Desktop shortcuts in CBT: Keys <kbd className="px-1 border rounded">1–5</kbd> /{' '}
            <kbd className="px-1 border rounded">A–E</kbd> select,{' '}
            <kbd className="px-1 border rounded">←</kbd>/<kbd className="px-1 border rounded">→</kbd> navigate,{' '}
            <kbd className="px-1 border rounded">M</kbd> flag, <kbd className="px-1 border rounded">Backspace</kbd> clear.
          </div>
          <button
            onClick={() => onStartNewTest(null)}
            className="flex items-center gap-2 px-7 py-3 min-h-[44px] font-bold text-sm shadow-md transition hover:opacity-95"
            style={{
              backgroundColor: colors.primaryButtonBg,
              color: colors.primaryButtonText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <Play className="w-4 h-4" />
            <span>Start Full Assessment ({currentPaper.questions.length} Qs)</span>
          </button>
        </div>
      </div>
    </div>
  );
};
