import React from 'react';
import {
  Brain,
  Calculator,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Clock,
  Eye,
  Flame,
  HeartPulse,
  LayoutGrid,
  Lightbulb,
  SlidersHorizontal,
  Sparkles,
  Volume2,
  VolumeX,
  Zap,
} from 'lucide-react';
import { useTheme } from '../../theme/ThemeProvider';
import {
  BRAIN_LAB_ACTIVITIES,
  BRAIN_LAB_PILLARS,
  type BrainLabActivityId,
  type BrainLabActivityMeta,
  type BrainLabPillar,
  type BrainLabPillarMeta,
  type BrainLabSettings,
  type BrainLabStats,
} from '../../types/phase5';
import { formatMmSs } from '../../utils/studyPlannerEngine';
import {
  IosGreenSwitch,
  IosHairlineDivider,
  IosInsetGroupCard,
  IosSegmentedControl,
  IosSheetHeader,
  IosSheetModal,
} from '../IosPrimitives';

type PillarFilter = BrainLabPillar | 'ALL';

const PILLAR_SHORT_LABELS: Record<PillarFilter, string> = {
  ALL: 'All',
  WORKING_MEMORY: 'Memory',
  CRITICAL_REASONING: 'Deduction',
  VISUAL_QUANT: 'Scan & Quant',
  CALM_RESET: 'Calm',
  LOGIC_GAMES: 'Sudoku & Logic',
};

function getActivityVisual(
  id: BrainLabActivityId,
  colors: ReturnType<typeof useTheme>['colors']
): { icon: React.ReactNode; tint: string } {
  switch (id) {
    case 'N_BACK':
      return { icon: <Brain className="w-4 h-4" />, tint: colors.teal };
    case 'CORSI_SPAN':
      return { icon: <LayoutGrid className="w-4 h-4" />, tint: colors.tealDark };
    case 'STROOP_SWITCH':
      return { icon: <Zap className="w-4 h-4" />, tint: colors.amber };
    case 'SYLLOGISM':
      return { icon: <Lightbulb className="w-4 h-4" />, tint: colors.amber };
    case 'CONSTRAINT_SEATING':
      return { icon: <LayoutGrid className="w-4 h-4" />, tint: colors.tealDark };
    case 'ARGUMENT_CRITIQUE':
      return { icon: <Sparkles className="w-4 h-4" />, tint: colors.red };
    case 'DATA_SUFFICIENCY':
      return { icon: <CheckCircle2 className="w-4 h-4" />, tint: colors.green };
    case 'SCHULTE_TRAIL':
      return { icon: <Eye className="w-4 h-4" />, tint: colors.teal };
    case 'MENTAL_QUANT':
      return { icon: <Flame className="w-4 h-4" />, tint: colors.red };
    case 'GUIDED_BREATHING':
      return { icon: <HeartPulse className="w-4 h-4" />, tint: colors.teal };
    case 'VISUAL_SOFT_RESET':
      return { icon: <Eye className="w-4 h-4" />, tint: colors.green };
    case 'ZEN_LOGIC_GRID':
      return { icon: <Sparkles className="w-4 h-4" />, tint: colors.tealDark };
    case 'SUDOKU_STUDIO':
      return { icon: <LayoutGrid className="w-4 h-4" />, tint: colors.teal };
    case 'FUTOSHIKI_GRID':
      return { icon: <Zap className="w-4 h-4" />, tint: colors.amber };
    case 'TAKUZU_BINARY':
      return { icon: <CheckCircle2 className="w-4 h-4" />, tint: colors.green };
    case 'CALCUDOKU_GRID':
      return { icon: <Calculator className="w-4 h-4" />, tint: colors.tealDark };
  }
}

interface BrainLabIosActiveNavBarProps {
  activeMeta: BrainLabActivityMeta;
  budgetActive: boolean;
  budgetSecondsLeft: number;
  audioEnabled: boolean;
  onBack: () => void;
  onToggleAudio: () => void;
  onOpenSettings: () => void;
}

export const BrainLabIosActiveNavBar: React.FC<BrainLabIosActiveNavBarProps> = ({
  activeMeta,
  budgetActive,
  budgetSecondsLeft,
  audioEnabled,
  onBack,
  onToggleAudio,
  onOpenSettings,
}) => {
  const { colors } = useTheme();

  return (
    <div
      className="rounded-[16px] border px-2 py-1.5 flex items-center justify-between gap-2"
      style={{
        backgroundColor: colors.surfaceElevated || colors.surface,
        borderColor: colors.border,
      }}
    >
      <button
        type="button"
        onClick={onBack}
        className="min-h-[44px] px-2 rounded-[10px] flex items-center gap-0.5 text-[15px] font-medium transition hover:opacity-80 focus-visible:outline-none focus-visible:ring-2"
        style={{ color: colors.tealDark }}
        aria-label="Back to Brain Lab Hub"
      >
        <ChevronLeft className="w-5 h-5" />
        <span>Lab</span>
      </button>

      <div className="min-w-0 flex-1 text-center px-1">
        <h2 className="text-[15px] font-semibold truncate" style={{ color: colors.inkBold }}>
          {activeMeta.title}
        </h2>
        <p className="text-[11px] truncate" style={{ color: colors.inkMuted }}>
          {activeMeta.examTransfer}
        </p>
      </div>

      <div className="flex items-center gap-1 flex-shrink-0">
        {budgetActive && (
          <span
            className="px-2.5 py-1 rounded-full text-[11px] font-semibold tabular-nums"
            style={{ backgroundColor: colors.amberLight, color: colors.amber }}
          >
            {formatMmSs(budgetSecondsLeft)}
          </span>
        )}
        <button
          type="button"
          onClick={onToggleAudio}
          className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-full focus-visible:outline-none focus-visible:ring-2"
          title="Toggle subtle drill chimes"
          aria-label="Toggle subtle drill chimes"
        >
          <span
            className="w-8 h-8 rounded-full flex items-center justify-center border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: audioEnabled ? colors.tealDark : colors.inkMuted,
            }}
          >
            {audioEnabled ? <Volume2 className="w-4 h-4" /> : <VolumeX className="w-4 h-4" />}
          </span>
        </button>
        <button
          type="button"
          onClick={onOpenSettings}
          className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-full focus-visible:outline-none focus-visible:ring-2"
          title="Brain Lab Preferences"
          aria-label="Open Brain Lab Preferences"
        >
          <span
            className="w-8 h-8 rounded-full flex items-center justify-center border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
            }}
          >
            <SlidersHorizontal className="w-4 h-4" />
          </span>
        </button>
      </div>
    </div>
  );
};

interface BrainLabIosHubViewProps {
  stats: BrainLabStats;
  settings: BrainLabSettings;
  selectedPillar: PillarFilter;
  budgetActive: boolean;
  budgetSecondsLeft: number;
  statBadgeForActivity: (id: BrainLabActivityId) => string;
  onSelectPillar: (next: PillarFilter) => void;
  onToggleBudget: () => void;
  onToggleAudio: () => void;
  onOpenSettings: () => void;
  onLaunchActivity: (id: BrainLabActivityId) => void;
}

export const BrainLabIosHubView: React.FC<BrainLabIosHubViewProps> = ({
  stats,
  settings,
  selectedPillar,
  budgetActive,
  budgetSecondsLeft,
  statBadgeForActivity,
  onSelectPillar,
  onToggleBudget,
  onToggleAudio,
  onOpenSettings,
  onLaunchActivity,
}) => {
  const { colors } = useTheme();

  const pillarOptions: Array<{ id: PillarFilter; label: string }> = [
    { id: 'ALL', label: `All (${BRAIN_LAB_ACTIVITIES.length})` },
    ...BRAIN_LAB_PILLARS.map((p) => ({ id: p.id, label: PILLAR_SHORT_LABELS[p.id] })),
  ];

  const groupedPillars: Array<{ meta: BrainLabPillarMeta; items: BrainLabActivityMeta[] }> =
    selectedPillar === 'ALL'
      ? BRAIN_LAB_PILLARS.map((meta) => ({
          meta,
          items: BRAIN_LAB_ACTIVITIES.filter((a) => a.pillar === meta.id),
        }))
      : BRAIN_LAB_PILLARS.filter((p) => p.id === selectedPillar).map((meta) => ({
          meta,
          items: BRAIN_LAB_ACTIVITIES.filter((a) => a.pillar === meta.id),
        }));

  return (
    <div className="max-w-[760px] mx-auto space-y-5">
      {/* Native iOS Large Title Header */}
      <div className="flex items-start justify-between gap-3 px-1">
        <div className="min-w-0">
          <h2
            className="text-[28px] leading-tight font-bold tracking-tight"
            style={{ color: colors.inkBold }}
          >
            Brain &amp; Calm Lab
          </h2>
          <p className="text-[13px] mt-0.5" style={{ color: colors.inkMuted }}>
            {BRAIN_LAB_ACTIVITIES.length} offline exam-transfer drills, logic puzzles &amp; calm resets
          </p>
        </div>

        <div className="flex items-center gap-1 flex-shrink-0">
          <button
            type="button"
            onClick={onToggleAudio}
            className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-full focus-visible:outline-none focus-visible:ring-2"
            title="Toggle Drill Sound Chimes"
            aria-label="Toggle Drill Sound Chimes"
          >
            <span
              className="w-9 h-9 rounded-full flex items-center justify-center border"
              style={{
                backgroundColor: colors.surfaceElevated || colors.surface,
                borderColor: colors.border,
                color: settings.audioEnabled ? colors.tealDark : colors.inkMuted,
              }}
            >
              {settings.audioEnabled ? <Volume2 className="w-4 h-4" /> : <VolumeX className="w-4 h-4" />}
            </span>
          </button>

          <button
            type="button"
            onClick={onOpenSettings}
            className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-full focus-visible:outline-none focus-visible:ring-2"
            title="Brain Lab Preferences"
            aria-label="Open Brain Lab Preferences"
          >
            <span
              className="w-9 h-9 rounded-full flex items-center justify-center border"
              style={{
                backgroundColor: colors.surfaceElevated || colors.surface,
                borderColor: colors.border,
                color: colors.inkBold,
              }}
            >
              <SlidersHorizontal className="w-4 h-4" />
            </span>
          </button>
        </div>
      </div>

      {/* Section 1: Break Budget & Personal Summary */}
      <div className="space-y-1.5">
        <div
          className="px-2 text-[11px] font-semibold uppercase tracking-wider"
          style={{ color: colors.inkMuted }}
        >
          Focus Budget &amp; Summary
        </div>
        <IosInsetGroupCard>
          <div className="min-h-[56px] px-3.5 py-2.5 flex items-center justify-between gap-3">
            <div className="flex items-center gap-3 min-w-0">
              <span
                className="w-8 h-8 rounded-[8px] flex items-center justify-center flex-shrink-0"
                style={{
                  backgroundColor: budgetActive ? colors.amberLight : colors.tealLight,
                  color: budgetActive ? colors.amber : colors.tealDark,
                }}
              >
                <Clock className="w-4 h-4" />
              </span>
              <div className="min-w-0">
                <div className="text-[14px] font-semibold truncate" style={{ color: colors.inkBold }}>
                  Quick {settings.preferredBudgetMinutes}m Warmup Budget
                </div>
                <div
                  className="text-[12px] truncate"
                  style={{ color: budgetActive ? colors.tealDark : colors.inkMuted }}
                >
                  {budgetActive
                    ? `Active · ${formatMmSs(budgetSecondsLeft)} remaining`
                    : 'Time-boxed break so drills never replace study'}
                </div>
              </div>
            </div>
            <IosGreenSwitch
              checked={budgetActive}
              onChange={() => onToggleBudget()}
              ariaLabel="Toggle Quick Break Budget"
            />
          </div>

          <IosHairlineDivider insetLeft />

          <div className="px-3.5 py-2.5 overflow-x-auto">
            <div className="flex items-center justify-between gap-4 min-w-max">
              <IosStatTile label="Streak" value={`${stats.bestReasoningStreak}`} color={colors.amber} />
              <span className="h-6 w-[1px]" style={{ backgroundColor: colors.border, opacity: 0.6 }} />
              <IosStatTile label="Sudoku" value={`${stats.sudokuSolved ?? 0}`} color={colors.tealDark} />
              <span className="h-6 w-[1px]" style={{ backgroundColor: colors.border, opacity: 0.6 }} />
              <IosStatTile label="Logic Grids" value={`${stats.relatedLogicSolved ?? 0}`} color={colors.green} />
              <span className="h-6 w-[1px]" style={{ backgroundColor: colors.border, opacity: 0.6 }} />
              <IosStatTile label="Cognitive" value={`${Math.round(stats.totalCognitiveSeconds / 60)}m`} color={colors.inkBold} />
              <span className="h-6 w-[1px]" style={{ backgroundColor: colors.border, opacity: 0.6 }} />
              <IosStatTile label="Calm" value={`${Math.round(stats.totalCalmSeconds / 60)}m`} color={colors.teal} />
            </div>
          </div>
        </IosInsetGroupCard>
      </div>

      {/* Section 2: Apple-HIG Segmented Pillar Control */}
      <div className="overflow-x-auto pb-0.5">
        <IosSegmentedControl
          options={pillarOptions}
          value={selectedPillar}
          onChange={onSelectPillar}
          ariaLabel="Brain & Calm Lab Pillar Filter"
        />
      </div>

      {/* Section 3: Grouped Disclosure Sections */}
      <div className="space-y-5">
        {groupedPillars.map(({ meta, items }) => (
          <div key={meta.id} className="space-y-1.5">
            <div className="px-2 flex items-center justify-between gap-2">
              <span
                className="text-[11px] font-semibold uppercase tracking-wider"
                style={{ color: colors.inkMuted }}
              >
                {meta.badge} · {meta.title}
              </span>
              <span className="text-[11px] font-medium" style={{ color: colors.inkMuted }}>
                {items.length} {items.length === 1 ? 'mode' : 'modes'}
              </span>
            </div>

            <IosInsetGroupCard>
              {items.map((act, idx) => {
                const { icon, tint } = getActivityVisual(act.id, colors);
                return (
                  <React.Fragment key={act.id}>
                    {idx > 0 && <IosHairlineDivider insetLeft />}
                    <button
                      type="button"
                      onClick={() => onLaunchActivity(act.id)}
                      className="w-full min-h-[60px] px-3.5 py-3 flex items-center gap-3 text-left transition hover:bg-black/[0.025] dark:hover:bg-white/[0.03] focus-visible:outline-none focus-visible:ring-2"
                    >
                      <span
                        className="w-8 h-8 rounded-[8px] flex items-center justify-center flex-shrink-0"
                        style={{
                          backgroundColor: `${tint}1F`,
                          color: tint,
                        }}
                      >
                        {icon}
                      </span>

                      <div className="min-w-0 flex-1 space-y-0.5">
                        <div className="text-[14.5px] font-semibold truncate" style={{ color: colors.inkBold }}>
                          {act.title}
                        </div>
                        <div className="text-[12px] line-clamp-2" style={{ color: colors.inkMuted }}>
                          {act.shortSummary}
                        </div>
                        <div className="text-[11px] line-clamp-1" style={{ color: colors.ink }}>
                          Transfer: {act.examTransfer}
                        </div>
                      </div>

                      <div className="flex items-center gap-2 flex-shrink-0">
                        <div className="text-right">
                          <div
                            className="text-[11px] font-semibold whitespace-nowrap"
                            style={{ color: colors.tealDark }}
                          >
                            {statBadgeForActivity(act.id)}
                          </div>
                          <div className="text-[10.5px] font-medium" style={{ color: colors.inkMuted }}>
                            ~{act.defaultBudgetMinutes}m
                          </div>
                        </div>
                        <ChevronRight className="w-4 h-4 opacity-55" style={{ color: colors.inkMuted }} />
                      </div>
                    </button>
                  </React.Fragment>
                );
              })}
            </IosInsetGroupCard>

            <p className="px-2 text-[11px]" style={{ color: colors.inkMuted }}>
              {meta.subtitle}
            </p>
          </div>
        ))}
      </div>
    </div>
  );
};

export interface LogicGameMenuPrefs {
  guidedMode: boolean;
  highlightSelectedNumber: boolean;
  showTimer: boolean;
}

interface BrainLabIosPreferencesSheetProps {
  isOpen: boolean;
  settings: BrainLabSettings;
  logicPrefs?: LogicGameMenuPrefs;
  onClose: () => void;
  onSaveSettings: (next: BrainLabSettings) => void;
  onUpdateLogicPrefs?: (patch: Partial<LogicGameMenuPrefs>) => void;
}

export const BrainLabIosPreferencesSheet: React.FC<BrainLabIosPreferencesSheetProps> = ({
  isOpen,
  settings,
  logicPrefs,
  onClose,
  onSaveSettings,
  onUpdateLogicPrefs,
}) => {
  const { colors } = useTheme();
  const budgetOptions: Array<{ id: `${number}`; label: string }> = [2, 3, 5, 7, 10].map((m) => ({
    id: `${m}` as `${number}`,
    label: `${m}m`,
  }));

  return (
    <IosSheetModal isOpen={isOpen} onClose={onClose} title="Preferences" testId="brain-lab-preferences-sheet">
      <IosSheetHeader title="Preferences" onClose={onClose} doneLabel="Done" onDone={onClose} />
      <div className="p-4 space-y-5 overflow-y-auto">
        <div className="space-y-1.5">
          <div className="px-2 text-[11px] font-semibold uppercase tracking-wider" style={{ color: colors.inkMuted }}>
            Audio &amp; Study Logging
          </div>
          <IosInsetGroupCard>
            <div className="min-h-[56px] px-3.5 py-2.5 flex items-center justify-between gap-3">
              <div className="flex items-center gap-3 min-w-0">
                <span
                  className="w-8 h-8 rounded-[8px] flex items-center justify-center flex-shrink-0"
                  style={{ backgroundColor: colors.tealLight, color: colors.tealDark }}
                >
                  {settings.audioEnabled ? <Volume2 className="w-4 h-4" /> : <VolumeX className="w-4 h-4" />}
                </span>
                <div className="min-w-0">
                  <div className="text-[14px] font-semibold" style={{ color: colors.inkBold }}>
                    Drill Audio Chimes
                  </div>
                  <div className="text-[12px]" style={{ color: colors.inkMuted }}>
                    Muted by default for quiet study halls.
                  </div>
                </div>
              </div>
              <IosGreenSwitch
                checked={settings.audioEnabled}
                onChange={(checked) => onSaveSettings({ ...settings, audioEnabled: checked })}
                ariaLabel="Toggle Drill Audio Chimes"
              />
            </div>

            <IosHairlineDivider insetLeft />

            <div className="min-h-[56px] px-3.5 py-2.5 flex items-center justify-between gap-3">
              <div className="flex items-center gap-3 min-w-0">
                <span
                  className="w-8 h-8 rounded-[8px] flex items-center justify-center flex-shrink-0"
                  style={{ backgroundColor: colors.amberLight, color: colors.amber }}
                >
                  <Clock className="w-4 h-4" />
                </span>
                <div className="min-w-0">
                  <div className="text-[14px] font-semibold" style={{ color: colors.inkBold }}>
                    Count Calm Resets in Study Time
                  </div>
                  <div className="text-[12px]" style={{ color: colors.inkMuted }}>
                    Cognitive drills always log; toggle to include Calm/Zen.
                  </div>
                </div>
              </div>
              <IosGreenSwitch
                checked={settings.countCalmInDailyStudyTime}
                onChange={(checked) => onSaveSettings({ ...settings, countCalmInDailyStudyTime: checked })}
                ariaLabel="Count Calm Resets in Study Time"
              />
            </div>
          </IosInsetGroupCard>
        </div>

        {logicPrefs && onUpdateLogicPrefs && (
          <div className="space-y-1.5">
            <div className="px-2 text-[11px] font-semibold uppercase tracking-wider" style={{ color: colors.inkMuted }}>
              Grid Games &amp; Sudoku
            </div>
            <IosInsetGroupCard>
              <div className="min-h-[56px] px-3.5 py-2.5 flex items-center justify-between gap-3">
                <div className="flex items-center gap-3 min-w-0">
                  <span
                    className="w-8 h-8 rounded-[8px] flex items-center justify-center flex-shrink-0"
                    style={{ backgroundColor: colors.amberLight, color: colors.amber }}
                  >
                    <Lightbulb className="w-4 h-4" />
                  </span>
                  <div className="min-w-0">
                    <div className="text-[14px] font-semibold" style={{ color: colors.inkBold }}>
                      Guided Mode
                    </div>
                    <div className="text-[12px]" style={{ color: colors.inkMuted }}>
                      Highlight duplicates and rule conflicts while learning (Sudoku, Futoshiki, Takuzu, Calcudoku).
                    </div>
                  </div>
                </div>
                <IosGreenSwitch
                  checked={logicPrefs.guidedMode}
                  onChange={(checked) => onUpdateLogicPrefs({ guidedMode: checked })}
                  ariaLabel="Toggle Guided Mode for grid games"
                />
              </div>

              <IosHairlineDivider insetLeft />

              <div className="min-h-[56px] px-3.5 py-2.5 flex items-center justify-between gap-3">
                <div className="flex items-center gap-3 min-w-0">
                  <span
                    className="w-8 h-8 rounded-[8px] flex items-center justify-center flex-shrink-0"
                    style={{ backgroundColor: colors.tealLight, color: colors.tealDark }}
                  >
                    <Eye className="w-4 h-4" />
                  </span>
                  <div className="min-w-0">
                    <div className="text-[14px] font-semibold" style={{ color: colors.inkBold }}>
                      Highlight Selected Number
                    </div>
                    <div className="text-[12px]" style={{ color: colors.inkMuted }}>
                      Highlight matching digits across the Sudoku grid.
                    </div>
                  </div>
                </div>
                <IosGreenSwitch
                  checked={logicPrefs.highlightSelectedNumber}
                  onChange={(checked) => onUpdateLogicPrefs({ highlightSelectedNumber: checked })}
                  ariaLabel="Highlight Selected Number"
                />
              </div>

              <IosHairlineDivider insetLeft />

              <div className="min-h-[56px] px-3.5 py-2.5 flex items-center justify-between gap-3">
                <div className="flex items-center gap-3 min-w-0">
                  <span
                    className="w-8 h-8 rounded-[8px] flex items-center justify-center flex-shrink-0"
                    style={{ backgroundColor: colors.surfaceVariant, color: colors.inkBold }}
                  >
                    <Clock className="w-4 h-4" />
                  </span>
                  <div className="min-w-0">
                    <div className="text-[14px] font-semibold" style={{ color: colors.inkBold }}>
                      Elapsed Timer
                    </div>
                    <div className="text-[12px]" style={{ color: colors.inkMuted }}>
                      Show elapsed timer in the Sudoku header.
                    </div>
                  </div>
                </div>
                <IosGreenSwitch
                  checked={logicPrefs.showTimer}
                  onChange={(checked) => onUpdateLogicPrefs({ showTimer: checked })}
                  ariaLabel="Elapsed Timer"
                />
              </div>
            </IosInsetGroupCard>
          </div>
        )}

        <div className="space-y-1.5">
          <div className="px-2 text-[11px] font-semibold uppercase tracking-wider" style={{ color: colors.inkMuted }}>
            Quick Break Budget Duration
          </div>
          <IosInsetGroupCard className="p-3.5 space-y-2">
            <div className="text-[13.5px] font-semibold" style={{ color: colors.inkBold }}>
              Default Break Length
            </div>
            <div className="overflow-x-auto">
              <IosSegmentedControl
                options={budgetOptions}
                value={`${settings.preferredBudgetMinutes}` as `${number}`}
                onChange={(next) =>
                  onSaveSettings({ ...settings, preferredBudgetMinutes: Number(next) })
                }
                ariaLabel="Break Budget Minutes"
              />
            </div>
          </IosInsetGroupCard>
        </div>
      </div>
    </IosSheetModal>
  );
};

const IosStatTile: React.FC<{ label: string; value: string; color: string }> = ({
  label,
  value,
  color,
}) => {
  const { colors } = useTheme();
  return (
    <div className="text-center min-w-[52px]">
      <div className="text-[15px] font-bold tabular-nums" style={{ color }}>
        {value}
      </div>
      <div className="text-[10.5px] font-medium" style={{ color: colors.inkMuted }}>
        {label}
      </div>
    </div>
  );
};
