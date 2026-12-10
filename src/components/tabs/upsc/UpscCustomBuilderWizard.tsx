import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  ArrowRight,
  CheckCircle2,
  FilePlus2,
  Play,
  Shuffle,
  Sliders,
  Timer,
  Upload,
} from 'lucide-react';
import { AttemptRecord, QuestionPaper } from '../../../types/exam';
import {
  UPSC_CUSTOM_GOALS,
  UPSC_PRELIMS_SUBJECTS,
  type UpscCustomGoalId,
  type UpscPaperTarget,
  type UpscProfileState,
} from '../../../types/upsc';
import {
  assembleCustomUpscPaper,
  buildCustomUpscCandidatePool,
  type UpscCustomTestConfig,
} from '../../../utils/upscWorkspaceEngine';
import { useTheme } from '../../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../../theme/colors';

interface UpscCustomBuilderWizardProps {
  papers: QuestionPaper[];
  attempts: AttemptRecord[];
  profileState: UpscProfileState;
  initialSubjectId?: string;
  initialPaperTarget?: UpscPaperTarget;
  onLaunchTest: (
    paper: QuestionPaper,
    config: { timed: boolean; durationMinutes: number; shuffleOptions: boolean }
  ) => void;
  onOpenCreateModal: () => void;
  onOpenBatchImportModal: () => void;
}

export const UpscCustomBuilderWizard: React.FC<UpscCustomBuilderWizardProps> = ({
  papers,
  attempts,
  profileState,
  initialSubjectId = 'ALL',
  initialPaperTarget,
  onLaunchTest,
  onOpenCreateModal,
  onOpenBatchImportModal,
}) => {
  const { colors, tokens } = useTheme();
  const [step, setStep] = useState<1 | 2 | 3>(1);
  const [paperTarget, setPaperTarget] = useState<UpscPaperTarget>(
    initialPaperTarget ?? profileState.preferredPaper
  );
  const [goal, setGoal] = useState<UpscCustomGoalId>(
    initialSubjectId !== 'ALL' ? 'SUBJECT_DRILL' : 'QUICK_PRACTICE'
  );
  const [subjectId, setSubjectId] = useState<string>(initialSubjectId || 'ALL');
  const [topic, setTopic] = useState<string>('ALL');
  const [questionCount, setQuestionCount] = useState<number>(15);
  const [timed, setTimed] = useState<boolean>(true);
  const [durationMinutes, setDurationMinutes] = useState<number>(20);
  const [shuffleOptions, setShuffleOptions] = useState<boolean>(false);

  const availableSubjects = useMemo(
    () => UPSC_PRELIMS_SUBJECTS.filter((s) => s.paper === paperTarget),
    [paperTarget]
  );

  const selectedSubject = useMemo(
    () => availableSubjects.find((s) => s.id === subjectId) ?? null,
    [availableSubjects, subjectId]
  );

  const currentConfig: UpscCustomTestConfig = useMemo(
    () => ({
      paperTarget,
      goal,
      subjectId: availableSubjects.some((s) => s.id === subjectId) ? subjectId : 'ALL',
      topic,
      questionCount,
      timed,
      durationMinutes,
      shuffleOptions,
    }),
    [
      paperTarget,
      goal,
      availableSubjects,
      subjectId,
      topic,
      questionCount,
      timed,
      durationMinutes,
      shuffleOptions,
    ]
  );

  const candidatePool = useMemo(
    () => buildCustomUpscCandidatePool(papers, attempts, profileState, currentConfig),
    [papers, attempts, profileState, currentConfig]
  );

  const handleSelectPaperTarget = (next: UpscPaperTarget) => {
    setPaperTarget(next);
    setSubjectId('ALL');
    setTopic('ALL');
  };

  const handleSelectGoal = (nextGoal: UpscCustomGoalId) => {
    setGoal(nextGoal);
    const def = UPSC_CUSTOM_GOALS.find((g) => g.id === nextGoal);
    if (def) {
      setQuestionCount(def.defaultCount);
      setDurationMinutes(def.defaultDurationMinutes);
    }
  };

  const handleAssembleAndLaunch = () => {
    if (candidatePool.length === 0) return;
    const assembled = assembleCustomUpscPaper(
      papers,
      attempts,
      profileState,
      currentConfig,
      'default'
    );
    if (assembled.questions.length === 0) return;
    onLaunchTest(assembled, {
      timed: currentConfig.timed,
      durationMinutes: currentConfig.durationMinutes,
      shuffleOptions: currentConfig.shuffleOptions,
    });
  };

  const schemeLabel =
    paperTarget === 'CSAT_PAPER_II'
      ? 'CSAT Paper II (+2.5, −5/6 exact)'
      : 'GS Paper I (+2, −2/3 exact)';

  const selectedGoalMeta =
    UPSC_CUSTOM_GOALS.find((g) => g.id === goal) ?? UPSC_CUSTOM_GOALS[0];

  return (
    <div className="space-y-4">
      {/* 3-Step Indicator */}
      <div
        className="grid grid-cols-3 gap-1.5 p-1.5 border"
        style={{
          backgroundColor: colors.surfaceVariant,
          borderColor: colors.border,
          borderRadius: `${tokens.controlRadiusPx}px`,
        }}
      >
        {(
          [
            { id: 1 as const, label: '1. What' },
            { id: 2 as const, label: '2. Questions' },
            { id: 3 as const, label: '3. Start' },
          ]
        ).map((s) => {
          const active = step === s.id;
          return (
            <button
              key={s.id}
              type="button"
              onClick={() => setStep(s.id)}
              className="min-h-[44px] px-2.5 py-2 text-xs font-bold transition text-center"
              style={{
                backgroundColor: active ? colors.primaryButtonBg : 'transparent',
                color: active ? colors.primaryButtonText : colors.inkMuted,
                borderRadius: `${Math.max(6, tokens.controlRadiusPx - 2)}px`,
              }}
            >
              {s.label}
            </button>
          );
        })}
      </div>

      {/* Live Candidate Pool Banner */}
      <div
        className="flex flex-wrap items-center justify-between gap-2 px-3.5 py-2.5 border"
        style={{
          backgroundColor: candidatePool.length > 0 ? colors.tealLight : colors.amberLight,
          borderColor: candidatePool.length > 0 ? colors.teal : colors.amber,
          borderRadius: `${tokens.controlRadiusPx}px`,
        }}
      >
        <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
          Matching Question Pool:{' '}
          <span className="tabular-nums">{candidatePool.length} questions</span>
          <span className="font-medium ml-2" style={{ color: colors.inkMuted }}>
            • {schemeLabel}
          </span>
        </div>
        {candidatePool.length === 0 && (
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={onOpenCreateModal}
              className="min-h-[38px] px-2.5 py-1 text-xs font-bold flex items-center gap-1 border"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <FilePlus2 className="w-3.5 h-3.5" />
              Create Set
            </button>
            <button
              type="button"
              onClick={onOpenBatchImportModal}
              className="min-h-[38px] px-2.5 py-1 text-xs font-bold flex items-center gap-1 border"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.tealDark,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Upload className="w-3.5 h-3.5" />
              Import
            </button>
          </div>
        )}
      </div>

      {/* Step 1: What */}
      {step === 1 && (
        <div
          className="space-y-4"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <div className="space-y-2">
            <h4 className="text-xs font-bold uppercase tracking-wider" style={{ color: colors.muted }}>
              Select Prelims Paper & Marking Scheme
            </h4>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              {(
                [
                  {
                    id: 'GS_PAPER_I' as const,
                    title: 'General Studies Paper I',
                    sub: '+2 correct, −2/3 incorrect (exact rational)',
                  },
                  {
                    id: 'CSAT_PAPER_II' as const,
                    title: 'CSAT Paper II',
                    sub: '+2.5 correct, −5/6 incorrect (exact rational)',
                  },
                ]
              ).map((p) => {
                const selected = paperTarget === p.id;
                return (
                  <button
                    key={p.id}
                    type="button"
                    aria-pressed={selected}
                    onClick={() => handleSelectPaperTarget(p.id)}
                    className="min-h-[56px] p-3 text-left border transition"
                    style={{
                      backgroundColor: selected ? colors.tealLight : colors.surfaceVariant,
                      borderColor: selected ? colors.teal : colors.border,
                      color: colors.inkBold,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    <div className="text-sm font-bold">{p.title}</div>
                    <div className="text-xs mt-0.5" style={{ color: colors.inkMuted }}>
                      {p.sub}
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="space-y-2">
            <h4 className="text-xs font-bold uppercase tracking-wider" style={{ color: colors.muted }}>
              Select Practice Goal
            </h4>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-2">
              {UPSC_CUSTOM_GOALS.map((g) => {
                const selected = goal === g.id;
                return (
                  <button
                    key={g.id}
                    type="button"
                    aria-pressed={selected}
                    onClick={() => handleSelectGoal(g.id)}
                    className="min-h-[64px] p-3 text-left border transition flex flex-col justify-between"
                    style={{
                      backgroundColor: selected ? colors.teal : colors.surfaceVariant,
                      borderColor: selected ? colors.teal : colors.border,
                      color: selected ? colors.onAccentText : colors.inkBold,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    <div className="text-xs font-extrabold">{g.label}</div>
                    <div
                      className="text-[0.6875rem] mt-1 leading-snug"
                      style={{ color: selected ? colors.onAccentText : colors.inkMuted, opacity: 0.9 }}
                    >
                      {g.subtitle}
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="flex justify-end pt-1">
            <button
              type="button"
              onClick={() => setStep(2)}
              className="min-h-[48px] px-5 py-2.5 text-xs font-bold flex items-center gap-1.5"
              style={{
                backgroundColor: colors.primaryButtonBg,
                color: colors.primaryButtonText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <span>Next: Configure Questions</span>
              <ArrowRight className="w-4 h-4" />
            </button>
          </div>
        </div>
      )}

      {/* Step 2: Questions */}
      {step === 2 && (
        <div
          className="space-y-4"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <div className="space-y-2">
            <label
              htmlFor="upsc-builder-subject"
              className="block text-xs font-bold uppercase tracking-wider"
              style={{ color: colors.muted }}
            >
              Subject Filter
            </label>
            <select
              id="upsc-builder-subject"
              value={subjectId}
              onChange={(e) => {
                setSubjectId(e.target.value);
                setTopic('ALL');
              }}
              className="w-full min-h-[48px] px-3 py-2 text-xs font-semibold border"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <option value="ALL">All {paperTarget === 'CSAT_PAPER_II' ? 'CSAT' : 'GS Paper I'} Subjects</option>
              {availableSubjects.map((sub) => (
                <option key={sub.id} value={sub.id}>
                  {sub.name}
                </option>
              ))}
            </select>
          </div>

          {selectedSubject && (
            <div className="space-y-2">
              <label
                htmlFor="upsc-builder-topic"
                className="block text-xs font-bold uppercase tracking-wider"
                style={{ color: colors.muted }}
              >
                Topic Filter
              </label>
              <select
                id="upsc-builder-topic"
                value={topic}
                onChange={(e) => setTopic(e.target.value)}
                className="w-full min-h-[48px] px-3 py-2 text-xs font-semibold border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <option value="ALL">All Topics in {selectedSubject.name}</option>
                {selectedSubject.topics.map((t) => (
                  <option key={t} value={t}>
                    {t}
                  </option>
                ))}
              </select>
            </div>
          )}

          <div className="space-y-2">
            <span className="block text-xs font-bold uppercase tracking-wider" style={{ color: colors.muted }}>
              Question Count
            </span>
            <div className="flex flex-wrap gap-2">
              {[10, 15, 25, 50, 100].map((cnt) => {
                const selected = questionCount === cnt;
                return (
                  <button
                    key={cnt}
                    type="button"
                    aria-pressed={selected}
                    onClick={() => setQuestionCount(cnt)}
                    className="min-h-[44px] px-4 py-2 text-xs font-bold tabular-nums border"
                    style={{
                      backgroundColor: selected ? colors.teal : colors.surfaceVariant,
                      color: selected ? colors.onAccentText : colors.inkBold,
                      borderColor: selected ? colors.teal : colors.border,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    {cnt} Qs
                  </button>
                );
              })}
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <button
              type="button"
              role="switch"
              aria-checked={timed}
              onClick={() => setTimed((v) => !v)}
              className="min-h-[52px] px-3.5 py-2.5 border flex items-center justify-between gap-2 text-left"
              style={{
                backgroundColor: timed ? colors.tealLight : colors.surfaceVariant,
                borderColor: timed ? colors.teal : colors.border,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <div className="flex items-center gap-2">
                <Timer className="w-4 h-4" style={{ color: colors.teal }} />
                <div>
                  <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
                    {timed ? 'Timed Countdown' : 'Untimed Practice'}
                  </div>
                  <div className="text-[0.65rem]" style={{ color: colors.inkMuted }}>
                    {timed ? `${durationMinutes} min timer` : 'Stopwatch tracking only'}
                  </div>
                </div>
              </div>
              <span className="text-xs font-extrabold" style={{ color: colors.tealDark }}>
                {timed ? 'ON' : 'OFF'}
              </span>
            </button>

            <button
              type="button"
              role="switch"
              aria-checked={shuffleOptions}
              onClick={() => setShuffleOptions((v) => !v)}
              className="min-h-[52px] px-3.5 py-2.5 border flex items-center justify-between gap-2 text-left"
              style={{
                backgroundColor: shuffleOptions ? colors.tealLight : colors.surfaceVariant,
                borderColor: shuffleOptions ? colors.teal : colors.border,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <div className="flex items-center gap-2">
                <Shuffle className="w-4 h-4" style={{ color: colors.teal }} />
                <div>
                  <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
                    Shuffle Options
                  </div>
                  <div className="text-[0.65rem]" style={{ color: colors.inkMuted }}>
                    Randomize A/B/C/D choices
                  </div>
                </div>
              </div>
              <span className="text-xs font-extrabold" style={{ color: colors.tealDark }}>
                {shuffleOptions ? 'ON' : 'OFF'}
              </span>
            </button>
          </div>

          {timed && (
            <div className="space-y-1.5">
              <span className="block text-xs font-bold uppercase tracking-wider" style={{ color: colors.muted }}>
                Duration (Minutes)
              </span>
              <div className="flex flex-wrap gap-2">
                {[15, 20, 30, 60, 120].map((mins) => {
                  const selected = durationMinutes === mins;
                  return (
                    <button
                      key={mins}
                      type="button"
                      aria-pressed={selected}
                      onClick={() => setDurationMinutes(mins)}
                      className="min-h-[44px] px-3.5 py-1.5 text-xs font-bold tabular-nums border"
                      style={{
                        backgroundColor: selected ? colors.navyBanner : colors.surfaceVariant,
                        color: selected ? colors.navyBannerText : colors.inkBold,
                        borderColor: selected ? colors.navyBanner : colors.border,
                        borderRadius: `${tokens.pillRadiusPx}px`,
                      }}
                    >
                      {mins}m
                    </button>
                  );
                })}
              </div>
            </div>
          )}

          <div className="flex items-center justify-between gap-2 pt-2">
            <button
              type="button"
              onClick={() => setStep(1)}
              className="min-h-[48px] px-4 py-2 text-xs font-bold border flex items-center gap-1.5"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <ArrowLeft className="w-4 h-4" />
              <span>Back</span>
            </button>
            <button
              type="button"
              onClick={() => setStep(3)}
              className="min-h-[48px] px-5 py-2 text-xs font-bold flex items-center gap-1.5"
              style={{
                backgroundColor: colors.primaryButtonBg,
                color: colors.primaryButtonText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <span>Review &amp; Start</span>
              <ArrowRight className="w-4 h-4" />
            </button>
          </div>
        </div>
      )}

      {/* Step 3: Start */}
      {step === 3 && (
        <div
          className="space-y-4"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <div className="flex items-center gap-2">
            <Sliders className="w-4 h-4" style={{ color: colors.teal }} />
            <h4 className="text-sm font-extrabold" style={{ color: colors.inkBold }}>
              Confirm UPSC Custom Test
            </h4>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 text-xs">
            <div className="p-3 border" style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, borderRadius: `${tokens.controlRadiusPx}px` }}>
              <div style={{ color: colors.muted }}>Paper &amp; Exact Marking</div>
              <div className="font-bold mt-0.5" style={{ color: colors.inkBold }}>{schemeLabel}</div>
            </div>
            <div className="p-3 border" style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, borderRadius: `${tokens.controlRadiusPx}px` }}>
              <div style={{ color: colors.muted }}>Practice Goal</div>
              <div className="font-bold mt-0.5" style={{ color: colors.inkBold }}>{selectedGoalMeta.label}</div>
            </div>
            <div className="p-3 border" style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, borderRadius: `${tokens.controlRadiusPx}px` }}>
              <div style={{ color: colors.muted }}>Scope</div>
              <div className="font-bold mt-0.5" style={{ color: colors.inkBold }}>
                {selectedSubject ? selectedSubject.name : 'All Subjects'}
                {topic !== 'ALL' ? ` • ${topic}` : ''}
              </div>
            </div>
            <div className="p-3 border" style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, borderRadius: `${tokens.controlRadiusPx}px` }}>
              <div style={{ color: colors.muted }}>Questions &amp; Timing</div>
              <div className="font-bold mt-0.5 tabular-nums" style={{ color: colors.inkBold }}>
                {Math.min(questionCount, candidatePool.length)} / {questionCount} Qs •{' '}
                {timed ? `${durationMinutes} min` : 'Untimed'}
                {shuffleOptions ? ' • Shuffled' : ''}
              </div>
            </div>
          </div>

          <div className="flex items-center justify-between gap-2 pt-2">
            <button
              type="button"
              onClick={() => setStep(2)}
              className="min-h-[48px] px-4 py-2 text-xs font-bold border flex items-center gap-1.5"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <ArrowLeft className="w-4 h-4" />
              <span>Adjust Filters</span>
            </button>
            <button
              type="button"
              disabled={candidatePool.length === 0}
              onClick={handleAssembleAndLaunch}
              className="min-h-[48px] px-5 py-2.5 text-xs font-extrabold flex items-center gap-2 disabled:opacity-50"
              style={{
                backgroundColor: colors.teal,
                color: colors.onAccentText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              {candidatePool.length > 0 ? <Play className="w-4 h-4" /> : <CheckCircle2 className="w-4 h-4" />}
              <span>
                {candidatePool.length > 0
                  ? `Open Test (${Math.min(questionCount, candidatePool.length)} Qs)`
                  : 'No Matching Questions in Library'}
              </span>
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
