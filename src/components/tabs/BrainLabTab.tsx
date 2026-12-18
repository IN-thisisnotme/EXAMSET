import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  BRAIN_LAB_ACTIVITIES,
  type BrainLabActivityId,
  type BrainLabPillar,
  type BrainLabSettings,
  type BrainLabStats,
} from '../../types/phase5';
import { playSubtleChime } from '../../utils/brainLabEngines';
import {
  hasAnyInProgressLogicSession,
  loadLogicGamesSavedStore,
  updateLogicGamesSavedStore,
} from '../../utils/logicGamesPersistence';
import { IosInsetGroupCard } from '../IosPrimitives';
import {
  BrainLabIosActiveNavBar,
  BrainLabIosHubView,
  BrainLabIosPreferencesSheet,
  type LogicGameMenuPrefs,
} from '../brainlab/BrainLabIosChrome';
import { CorsiSpanDrill, NBackDrill, StroopSwitchDrill } from '../brainlab/MemoryDrills';
import {
  ArgumentCritiqueDrill,
  DataSufficiencyDrill,
  SeatingGridDrill,
  SyllogismDrill,
} from '../brainlab/ReasoningDrills';
import {
  GuidedBreathingDrill,
  MentalQuantDrill,
  SchulteTrailDrill,
  VisualSoftResetDrill,
  ZenLogicGridDrill,
} from '../brainlab/QuantAndCalmDrills';
import { IosSudokuGameView } from '../brainlab/IosSudokuGameView';
import {
  IosCalcudokuGameView,
  IosFutoshikiGameView,
  IosTakuzuGameView,
} from '../brainlab/IosRelatedLogicGamesView';

interface BrainLabTabProps {
  stats: BrainLabStats;
  settings: BrainLabSettings;
  onSaveStats: (next: BrainLabStats) => void;
  onSaveSettings: (next: BrainLabSettings) => void;
  onRecordStudySeconds: (secs: number) => void;
  onNotify: (msg: string) => void;
}

export const BrainLabTab: React.FC<BrainLabTabProps> = ({
  stats,
  settings,
  onSaveStats,
  onSaveSettings,
  onRecordStudySeconds,
  onNotify,
}) => {
  const [selectedPillar, setSelectedPillar] = useState<BrainLabPillar | 'ALL'>('ALL');
  const [activeActivityId, setActiveActivityId] = useState<BrainLabActivityId | null>(null);
  const [showPreferences, setShowPreferences] = useState<boolean>(false);
  const [logicPrefs, setLogicPrefs] = useState<LogicGameMenuPrefs>(() => {
    const s = loadLogicGamesSavedStore();
    return {
      guidedMode: s.guidedMode,
      highlightSelectedNumber: s.sudoku.highlightSelectedNumber,
      showTimer: s.sudoku.showTimer,
    };
  });

  const handleUpdateLogicPrefs = (patch: Partial<LogicGameMenuPrefs>) => {
    setLogicPrefs((prev) => {
      const next = { ...prev, ...patch };
      updateLogicGamesSavedStore((cur) => ({
        ...cur,
        guidedMode: next.guidedMode,
        sudoku: {
          ...cur.sudoku,
          highlightSelectedNumber: next.highlightSelectedNumber,
          showTimer: next.showTimer,
        },
      }));
      return next;
    });
  };

  // Break Budget Timer (1..10 min) so cognitive drills don't turn into procrastination
  const [budgetActive, setBudgetActive] = useState<boolean>(false);
  const [budgetSecondsLeft, setBudgetSecondsLeft] = useState<number>(
    settings.preferredBudgetMinutes * 60
  );
  const budgetDeadlineRef = useRef<number>(0);

  useEffect(() => {
    if (!budgetActive) {
      setBudgetSecondsLeft(settings.preferredBudgetMinutes * 60);
      return;
    }
    const t = setInterval(() => {
      const rem = Math.max(0, Math.ceil((budgetDeadlineRef.current - Date.now()) / 1000));
      setBudgetSecondsLeft(rem);
      if (rem <= 0) {
        clearInterval(t);
        setBudgetActive(false);
        if (settings.audioEnabled) playSubtleChime(740, 220);
        onNotify('Break Budget Finished — Ready to return to focused study!');
      }
    }, 500);
    return () => clearInterval(t);
  }, [budgetActive, settings.preferredBudgetMinutes, settings.audioEnabled, onNotify]);

  const activeMeta = useMemo(
    () => BRAIN_LAB_ACTIVITIES.find((a) => a.id === activeActivityId) || null,
    [activeActivityId]
  );

  const toggleBreakBudget = () => {
    if (budgetActive) {
      setBudgetActive(false);
    } else {
      budgetDeadlineRef.current = Date.now() + settings.preferredBudgetMinutes * 60 * 1000;
      setBudgetActive(true);
      onNotify(`Started ${settings.preferredBudgetMinutes}-minute Break Budget`);
    }
  };

  const handleUpdateStats = (
    updater: (prev: BrainLabStats) => BrainLabStats,
    studySeconds: number = 0
  ) => {
    const isCalm = activeMeta ? !activeMeta.countsAsCognitiveStudy : false;
    const baseUpdated = updater(stats);
    const next: BrainLabStats = {
      ...baseUpdated,
      totalCognitiveSeconds:
        baseUpdated.totalCognitiveSeconds + (!isCalm && studySeconds > 0 ? studySeconds : 0),
      totalCalmSeconds:
        baseUpdated.totalCalmSeconds + (isCalm && studySeconds > 0 ? studySeconds : 0),
      lastUpdatedAtMillis: Date.now(),
    };
    onSaveStats(next);
    if (studySeconds > 0 && (!isCalm || settings.countCalmInDailyStudyTime)) {
      onRecordStudySeconds(studySeconds);
    }
  };

  const savedLogicStore = useMemo(() => {
    // Re-read whenever returning to hub (activeActivityId becomes null) or stats update
    if (activeActivityId !== null) return null;
    return loadLogicGamesSavedStore();
  }, [activeActivityId, stats.sudokuSolved, stats.relatedLogicSolved]);

  const statBadgeForActivity = (id: BrainLabActivityId): string => {
    switch (id) {
      case 'N_BACK':
        return stats.bestNBackAccuracy > 0
          ? `Best: ${stats.bestNBackTier}-Back (${stats.bestNBackAccuracy}%)`
          : 'Unstarted';
      case 'CORSI_SPAN':
        return stats.bestCorsiReverseSpan > 0
          ? `Rev Span: ${stats.bestCorsiReverseSpan} • Fwd: ${stats.bestCorsiForwardSpan}`
          : 'Span 4+';
      case 'STROOP_SWITCH':
        return stats.bestStroopAccuracy > 0
          ? `${stats.bestStroopAccuracy}% (${stats.bestStroopReactionMs}ms)`
          : '15 Trials';
      case 'SYLLOGISM':
        return `${stats.syllogismCorrect}/${stats.syllogismSolved} Solved`;
      case 'CONSTRAINT_SEATING':
        return `${stats.constraintSolved} Solved`;
      case 'ARGUMENT_CRITIQUE':
        return `${stats.argumentSolved} Critiqued`;
      case 'DATA_SUFFICIENCY':
        return `${stats.dataSufficiencySolved} Checked`;
      case 'SCHULTE_TRAIL':
        return stats.bestSchulte5x5Ms > 0
          ? `5×5 Best: ${(stats.bestSchulte5x5Ms / 1000).toFixed(1)}s`
          : '5×5 / 6×6';
      case 'MENTAL_QUANT':
        return stats.bestQuantBlitzScore > 0 ? `Best: ${stats.bestQuantBlitzScore} in 60s` : '60s Sprint';
      case 'GUIDED_BREATHING':
        return `${stats.calmSessionsCompleted} Calm Sessions`;
      case 'VISUAL_SOFT_RESET':
        return '60s Eye Break';
      case 'ZEN_LOGIC_GRID':
        return `${stats.zenGridsCompleted} Grids Done`;
      case 'SUDOKU_STUDIO': {
        const solvedText = `${stats.sudokuSolved ?? 0} Solved`;
        return savedLogicStore && hasAnyInProgressLogicSession(savedLogicStore, 'SUDOKU_STUDIO')
          ? `In progress · ${solvedText}`
          : solvedText;
      }
      case 'FUTOSHIKI_GRID':
      case 'TAKUZU_BINARY':
      case 'CALCUDOKU_GRID': {
        const solvedText = `${stats.relatedLogicSolved ?? 0} Logic Solved`;
        return savedLogicStore && hasAnyInProgressLogicSession(savedLogicStore, id)
          ? `In progress · ${solvedText}`
          : solvedText;
      }
    }
  };

  const renderActiveDrill = () => {
    if (!activeMeta) return null;
    const drillContent = (
      <>
        {activeMeta.id === 'N_BACK' && (
          <NBackDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
        )}
        {activeMeta.id === 'CORSI_SPAN' && (
          <CorsiSpanDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
        )}
        {activeMeta.id === 'STROOP_SWITCH' && (
          <StroopSwitchDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
        )}
        {activeMeta.id === 'SYLLOGISM' && (
          <SyllogismDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
        )}
        {activeMeta.id === 'CONSTRAINT_SEATING' && (
          <SeatingGridDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
        )}
        {activeMeta.id === 'ARGUMENT_CRITIQUE' && (
          <ArgumentCritiqueDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
        )}
        {activeMeta.id === 'DATA_SUFFICIENCY' && (
          <DataSufficiencyDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
        )}
        {activeMeta.id === 'SCHULTE_TRAIL' && (
          <SchulteTrailDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
        )}
        {activeMeta.id === 'MENTAL_QUANT' && (
          <MentalQuantDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
        )}
        {activeMeta.id === 'GUIDED_BREATHING' && (
          <GuidedBreathingDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
        )}
        {activeMeta.id === 'VISUAL_SOFT_RESET' && (
          <VisualSoftResetDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
        )}
        {activeMeta.id === 'ZEN_LOGIC_GRID' && (
          <ZenLogicGridDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
        )}
        {activeMeta.id === 'SUDOKU_STUDIO' && (
          <IosSudokuGameView
            stats={stats}
            settings={settings}
            guidedMode={logicPrefs.guidedMode}
            highlightSelectedNumber={logicPrefs.highlightSelectedNumber}
            showTimer={logicPrefs.showTimer}
            onUpdateStats={handleUpdateStats}
          />
        )}
        {activeMeta.id === 'FUTOSHIKI_GRID' && (
          <IosFutoshikiGameView
            stats={stats}
            settings={settings}
            guidedMode={logicPrefs.guidedMode}
            onUpdateStats={handleUpdateStats}
          />
        )}
        {activeMeta.id === 'TAKUZU_BINARY' && (
          <IosTakuzuGameView
            stats={stats}
            settings={settings}
            guidedMode={logicPrefs.guidedMode}
            onUpdateStats={handleUpdateStats}
          />
        )}
        {activeMeta.id === 'CALCUDOKU_GRID' && (
          <IosCalcudokuGameView
            stats={stats}
            settings={settings}
            guidedMode={logicPrefs.guidedMode}
            onUpdateStats={handleUpdateStats}
          />
        )}
      </>
    );

    if (activeMeta.pillar === 'LOGIC_GAMES') {
      return drillContent;
    }
    return <IosInsetGroupCard className="p-4">{drillContent}</IosInsetGroupCard>;
  };

  return (
    <>
      {activeMeta ? (
        <div className="max-w-[760px] mx-auto space-y-4">
          <BrainLabIosActiveNavBar
            activeMeta={activeMeta}
            budgetActive={budgetActive}
            budgetSecondsLeft={budgetSecondsLeft}
            audioEnabled={settings.audioEnabled}
            onBack={() => setActiveActivityId(null)}
            onToggleAudio={() =>
              onSaveSettings({ ...settings, audioEnabled: !settings.audioEnabled })
            }
            onOpenSettings={() => setShowPreferences(true)}
          />
          {renderActiveDrill()}
        </div>
      ) : (
        <BrainLabIosHubView
          stats={stats}
          settings={settings}
          selectedPillar={selectedPillar}
          budgetActive={budgetActive}
          budgetSecondsLeft={budgetSecondsLeft}
          statBadgeForActivity={statBadgeForActivity}
          onSelectPillar={setSelectedPillar}
          onToggleBudget={toggleBreakBudget}
          onToggleAudio={() =>
            onSaveSettings({ ...settings, audioEnabled: !settings.audioEnabled })
          }
          onOpenSettings={() => setShowPreferences(true)}
          onLaunchActivity={(id) => setActiveActivityId(id)}
        />
      )}

      <BrainLabIosPreferencesSheet
        isOpen={showPreferences}
        settings={settings}
        logicPrefs={logicPrefs}
        onClose={() => setShowPreferences(false)}
        onSaveSettings={onSaveSettings}
        onUpdateLogicPrefs={handleUpdateLogicPrefs}
      />
    </>
  );

  /*
  // [DEPRECATED 2026-12-15] Reason: Replaced legacy gradient hero bar, raw checkbox/select, and Launch card grid with native iOS chrome in BrainLabIosChrome.tsx. Restore if: reverting to legacy card hub.
  if (activeMeta) {
    return (
      <div className="space-y-5">
        <div
          className="es-scroll-row min-w-0 max-w-full justify-between gap-3"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <div className="flex items-center gap-3 flex-shrink-0">
            <button
              type="button"
              onClick={() => setActiveActivityId(null)}
              className="min-w-[44px] min-h-[44px] p-2 border flex items-center justify-center focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
                transitionDuration: `${tokens.motionMs(160)}ms`,
              }}
              aria-label="Back to Brain Lab Hub"
            >
              <ArrowLeft className="w-4 h-4" />
            </button>
            <div className="min-w-0">
              <h2 className="text-base font-black es-clamp-2" style={{ color: colors.inkBold }}>
                {activeMeta.title}
              </h2>
              <p className="text-[0.6875rem] break-words" style={{ color: colors.muted }}>
                Exam Transfer: {activeMeta.examTransfer}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2 flex-shrink-0">
            {budgetActive && (
              <span
                className="px-3 py-1 text-xs font-black tabular-nums"
                style={{
                  backgroundColor: colors.amberLight,
                  color: colors.amber,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                Budget: {formatMmSs(budgetSecondsLeft)}
              </span>
            )}
            <button
              type="button"
              onClick={() =>
                onSaveSettings({ ...settings, audioEnabled: !settings.audioEnabled })
              }
              className="min-w-[44px] min-h-[44px] p-2 border flex items-center justify-center focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: settings.audioEnabled ? colors.teal : colors.muted,
                borderRadius: `${tokens.controlRadiusPx}px`,
                transitionDuration: `${tokens.motionMs(160)}ms`,
              }}
              title="Toggle subtle drill chimes"
              aria-label="Toggle subtle drill chimes"
            >
              {settings.audioEnabled ? <Volume2 className="w-4 h-4" /> : <VolumeX className="w-4 h-4" />}
            </button>
          </div>
        </div>

        <div style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}>
          {activeMeta.id === 'N_BACK' && (
            <NBackDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'CORSI_SPAN' && (
            <CorsiSpanDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'STROOP_SWITCH' && (
            <StroopSwitchDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'SYLLOGISM' && (
            <SyllogismDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'CONSTRAINT_SEATING' && (
            <SeatingGridDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'ARGUMENT_CRITIQUE' && (
            <ArgumentCritiqueDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'DATA_SUFFICIENCY' && (
            <DataSufficiencyDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'SCHULTE_TRAIL' && (
            <SchulteTrailDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'MENTAL_QUANT' && (
            <MentalQuantDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'GUIDED_BREATHING' && (
            <GuidedBreathingDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'VISUAL_SOFT_RESET' && (
            <VisualSoftResetDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'ZEN_LOGIC_GRID' && (
            <ZenLogicGridDrill stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'SUDOKU_STUDIO' && (
            <IosSudokuGameView stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'FUTOSHIKI_GRID' && (
            <IosFutoshikiGameView stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'TAKUZU_BINARY' && (
            <IosTakuzuGameView stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
          {activeMeta.id === 'CALCUDOKU_GRID' && (
            <IosCalcudokuGameView stats={stats} settings={settings} onUpdateStats={handleUpdateStats} />
          )}
        </div>
      </div>
    );
  }

  // Hub View
  return (
    <div className="space-y-6">
      // Hub Banner
      <div
        className="es-hero-bar border p-4 sm:p-5"
        style={{
          background: colors.heroGradient,
          borderColor: colors.border,
          boxShadow: colors.cardShadow,
          borderRadius: `${tokens.cardRadiusPx}px`,
        }}
      >
        <div className="min-w-0">
          <div className="flex items-center gap-2">
            <Brain className="w-5 h-5 flex-shrink-0" style={{ color: colors.navyBannerText }} />
            <h2 className="font-black es-clamp-2" style={{ fontSize: scalePx(20), color: colors.navyBannerText }}>
              Brain &amp; Calm Lab
            </h2>
          </div>
          <p className="text-xs mt-1 leading-relaxed opacity-90" style={{ color: colors.navyBannerText }}>
            {BRAIN_LAB_ACTIVITIES.length} offline exam-transfer cognitive drills &amp; calm reset exercises with deterministic verification
          </p>
        </div>

        // Metrics + Sound + Break Budget Control
        <div className="es-wrap-actions">
          <div
            className="min-h-[44px] px-3 py-1.5 border text-xs font-bold flex items-center gap-1.5"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.amber,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <Flame className="w-3.5 h-3.5" />
            Reasoning Streak: {stats.bestReasoningStreak}
          </div>

          <button
            type="button"
            onClick={() => {
              if (budgetActive) {
                setBudgetActive(false);
              } else {
                budgetDeadlineRef.current = Date.now() + settings.preferredBudgetMinutes * 60 * 1000;
                setBudgetActive(true);
                onNotify(`Started ${settings.preferredBudgetMinutes}-minute Break Budget`);
              }
            }}
            className="min-h-[44px] px-3 py-1.5 border text-xs font-black flex items-center gap-1.5 focus-visible:outline-none focus-visible:ring-2"
            style={{
              borderRadius: `${tokens.controlRadiusPx}px`,
              transitionDuration: `${tokens.motionMs(160)}ms`,
              ...(budgetActive
                ? { backgroundColor: colors.amberLight, borderColor: colors.amber, color: colors.amber }
                : { backgroundColor: colors.teal, borderColor: colors.teal, color: colors.onAccentText }),
            }}
          >
            <Clock className="w-3.5 h-3.5" />
            {budgetActive
              ? `Budget: ${formatMmSs(budgetSecondsLeft)} (Stop)`
              : `Start ${settings.preferredBudgetMinutes}m Break Budget`}
          </button>

          <select
            value={settings.preferredBudgetMinutes}
            onChange={(e) =>
              onSaveSettings({ ...settings, preferredBudgetMinutes: Number(e.target.value) })
            }
            className="min-h-[44px] px-2.5 py-1.5 border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
            aria-label="Break Budget Minutes"
          >
            {[2, 3, 5, 7, 10].map((m) => (
              <option key={m} value={m}>
                {m} min
              </option>
            ))}
          </select>

          <button
            type="button"
            onClick={() => onSaveSettings({ ...settings, audioEnabled: !settings.audioEnabled })}
            className="min-w-[44px] min-h-[44px] p-2 border flex items-center justify-center focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: settings.audioEnabled ? colors.teal : colors.muted,
              borderRadius: `${tokens.controlRadiusPx}px`,
              transitionDuration: `${tokens.motionMs(160)}ms`,
            }}
            title="Toggle Drill Sound Chimes"
            aria-label="Toggle Drill Sound Chimes"
          >
            {settings.audioEnabled ? <Volume2 className="w-4 h-4" /> : <VolumeX className="w-4 h-4" />}
          </button>
        </div>
      </div>

      // Settings & Totals Strip
      <div className="es-scroll-row min-w-0 max-w-full justify-between gap-3 px-1 text-xs">
        <div className="es-scroll-row min-w-0 gap-1.5">
          <button
            type="button"
            onClick={() => setSelectedPillar('ALL')}
            className="min-h-[44px] px-3 py-1.5 font-bold border focus-visible:outline-none focus-visible:ring-2"
            style={{
              borderRadius: `${tokens.pillRadiusPx}px`,
              transitionDuration: `${tokens.motionMs(160)}ms`,
              ...(selectedPillar === 'ALL'
                ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText, borderColor: colors.primaryButtonBg }
                : { backgroundColor: colors.surfaceVariant, color: colors.ink, borderColor: colors.border }),
            }}
          >
            All ({BRAIN_LAB_ACTIVITIES.length})
          </button>
          {BRAIN_LAB_PILLARS.map((p) => {
            const sel = selectedPillar === p.id;
            return (
              <button
                key={p.id}
                type="button"
                onClick={() => setSelectedPillar(p.id)}
                className="min-h-[44px] px-3 py-1.5 font-bold border focus-visible:outline-none focus-visible:ring-2"
                style={{
                  borderRadius: `${tokens.pillRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(160)}ms`,
                  ...(sel
                    ? { backgroundColor: colors.tealLight, color: colors.tealDark, borderColor: colors.teal }
                    : { backgroundColor: colors.surfaceVariant, color: colors.ink, borderColor: colors.border }),
                }}
              >
                {p.title}
              </button>
            );
          })}
        </div>

        <label className="min-h-[44px] flex items-center gap-2 font-semibold cursor-pointer" style={{ color: colors.ink }}>
          <input
            type="checkbox"
            checked={settings.countCalmInDailyStudyTime}
            onChange={(e) =>
              onSaveSettings({ ...settings, countCalmInDailyStudyTime: e.target.checked })
            }
          />
          Count Calm resets in Study Time ({Math.round(stats.totalCognitiveSeconds / 60)}m Cog /{' '}
          {Math.round(stats.totalCalmSeconds / 60)}m Calm logged)
        </label>
      </div>

      // Activity Cards Grid
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3" style={{ gap: `${tokens.spacingMdPx}px` }}>
        {visibleActivities.map((act) => {
          const pillarMeta = BRAIN_LAB_PILLARS.find((p) => p.id === act.pillar)!;
          const isCalm = !act.countsAsCognitiveStudy;
          return (
            <div
              key={act.id}
              className="flex flex-col justify-between gap-3"
              style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
            >
              <div className="space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <span
                    className="text-[0.625rem] font-black px-2 py-0.5 uppercase"
                    style={{
                      backgroundColor: isCalm ? colors.tealLight : colors.surfaceVariant,
                      color: isCalm ? colors.tealDark : colors.teal,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    {pillarMeta.badge}
                  </span>
                  <span className="text-[0.6875rem] font-bold" style={{ color: colors.muted }}>
                    ~{act.defaultBudgetMinutes}m
                  </span>
                </div>

                <div className="flex items-center gap-2">
                  {act.pillar === 'WORKING_MEMORY' && <Zap className="w-4 h-4 flex-shrink-0" style={{ color: colors.teal }} />}
                  {act.pillar === 'CRITICAL_REASONING' && <Lightbulb className="w-4 h-4 flex-shrink-0" style={{ color: colors.amber }} />}
                  {act.pillar === 'VISUAL_QUANT' && <Flame className="w-4 h-4 flex-shrink-0" style={{ color: colors.red }} />}
                  {act.pillar === 'CALM_RESET' && <HeartPulse className="w-4 h-4 flex-shrink-0" style={{ color: colors.teal }} />}
                  {act.pillar === 'LOGIC_GAMES' && <LayoutGrid className="w-4 h-4 flex-shrink-0" style={{ color: colors.teal }} />}
                  <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
                    {act.title}
                  </h3>
                </div>

                <p
                  className="text-xs"
                  style={{ color: colors.ink, lineHeight: tokens.distractionFreeReading ? 1.7 : 1.55 }}
                >
                  {act.shortSummary}
                </p>

                <div
                  className="p-2 border text-[0.6875rem]"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.borderLight,
                    color: colors.muted,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <strong>Exam Transfer:</strong> {act.examTransfer}
                </div>
              </div>

              <div className="flex items-center justify-between pt-2 border-t" style={{ borderColor: colors.borderLight }}>
                <span className="text-[0.6875rem] font-bold" style={{ color: colors.teal }}>
                  {statBadgeForActivity(act.id)}
                </span>
                <button
                  type="button"
                  onClick={() => setActiveActivityId(act.id)}
                  className="min-h-[44px] px-3.5 py-1.5 text-xs font-black flex items-center gap-1.5 focus-visible:outline-none focus-visible:ring-2"
                  style={{
                    backgroundColor: colors.teal,
                    color: colors.onAccentText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                    transitionDuration: `${tokens.motionMs(160)}ms`,
                  }}
                >
                  <Play className="w-3.5 h-3.5" />
                  Launch
                </button>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
  */
};

export default BrainLabTab;
