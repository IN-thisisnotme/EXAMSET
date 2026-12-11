import React, { useEffect, useState } from 'react';
import { ArrowDown, ArrowUp, Sliders, X, RotateCcw } from 'lucide-react';
import {
  createDefaultBottomQuickActionConfig,
  formatBytesHuman,
  type BottomQuickActionConfig,
  type ImportPolicyPreset,
  type ImportQuotaState,
  type QuickActionId,
  type ReadingAppearance,
  type ReadingMode,
  type TabLayoutMode,
  type WorkspaceVisibility,
} from '../../types/studyDocs';
import { getPresetLimitBytes, getRemainingMonthlyBytes } from '../../utils/pdfImportPolicy';
import { ALL_QUICK_ACTION_IDS, PDF_QUICK_ACTION_META } from './PdfStudioToolbars';
import { useTheme } from '../../theme/ThemeProvider';

interface PdfStudioSettingsModalProps {
  isOpen: boolean;
  quotaState: ImportQuotaState;
  defaultAppearance: ReadingAppearance;
  defaultReadingMode: ReadingMode;
  tabLayoutMode?: TabLayoutMode;
  restorePreviousWorkspace?: boolean;
  workspaceVisibility?: WorkspaceVisibility;
  quickActionConfig?: BottomQuickActionConfig;
  onSaveQuota: (next: ImportQuotaState) => void;
  onResetMonthlyQuota: () => void;
  onChangeDefaultAppearance: (appearance: ReadingAppearance) => void;
  onChangeDefaultReadingMode: (mode: ReadingMode) => void;
  onChangeTabLayoutMode?: (mode: TabLayoutMode) => void;
  onChangeRestorePreviousWorkspace?: (restore: boolean) => void;
  onChangeWorkspaceVisibility?: (visibility: WorkspaceVisibility) => void;
  onUpdateQuickActionConfig?: (next: BottomQuickActionConfig) => void;
  onResetToolbars?: () => void;
  onClose: () => void;
}

const PRESET_CARDS: Array<{
  id: ImportPolicyPreset;
  title: string;
  subtitle: string;
}> = [
  { id: 'STANDARD', title: 'Standard (100 MB)', subtitle: 'Fast balanced limit for lecture handouts & booklets.' },
  { id: 'LARGE', title: 'Large Books (500 MB)', subtitle: 'Multi-hundred-page standard textbooks & PYQ volumes.' },
  { id: 'ADVANCED', title: 'Advanced (1.5 GB)', subtitle: 'Unlocks huge scanned archives; gated by free storage.' },
  { id: 'CUSTOM', title: 'Custom Cap', subtitle: 'Set your exact per-file cap between 10 MB and 2,048 MB.' },
];

export const PdfStudioSettingsModal: React.FC<PdfStudioSettingsModalProps> = ({
  isOpen,
  quotaState,
  defaultAppearance,
  defaultReadingMode,
  tabLayoutMode = 'ADAPTIVE',
  restorePreviousWorkspace = true,
  workspaceVisibility = 'STANDARD',
  quickActionConfig,
  onSaveQuota,
  onResetMonthlyQuota,
  onChangeDefaultAppearance,
  onChangeDefaultReadingMode,
  onChangeTabLayoutMode,
  onChangeRestorePreviousWorkspace,
  onChangeWorkspaceVisibility,
  onUpdateQuickActionConfig,
  onResetToolbars,
  onClose,
}) => {
  const { colors, tokens } = useTheme();
  const [preset, setPreset] = useState<ImportPolicyPreset>(quotaState.policyPreset);
  const [customMb, setCustomMb] = useState<string>(
    String(Math.round(quotaState.customPerFileLimitBytes / (1024 * 1024)))
  );
  const [monthlyEnabled, setMonthlyEnabled] = useState<boolean>(quotaState.monthlyBudgetEnabled);
  const [monthlyMb, setMonthlyMb] = useState<string>(
    String(Math.round(quotaState.monthlyBudgetBytes / (1024 * 1024)))
  );
  const [monthlyLock, setMonthlyLock] = useState<boolean>(quotaState.monthlyLockEnabled);

  useEffect(() => {
    if (!isOpen) return;
    setPreset(quotaState.policyPreset);
    setCustomMb(String(Math.round(quotaState.customPerFileLimitBytes / (1024 * 1024))));
    setMonthlyEnabled(quotaState.monthlyBudgetEnabled);
    setMonthlyMb(String(Math.round(quotaState.monthlyBudgetBytes / (1024 * 1024))));
    setMonthlyLock(quotaState.monthlyLockEnabled);
  }, [isOpen, quotaState]);

  if (!isOpen) return null;

  const activeQuickConfig = quickActionConfig ?? createDefaultBottomQuickActionConfig();
  const customBytes = Math.min(2048, Math.max(10, Number.parseInt(customMb, 10) || 250)) * 1024 * 1024;
  const budgetBytes = Math.max(50, Number.parseInt(monthlyMb, 10) || 1024) * 1024 * 1024;
  const effectiveCap = getPresetLimitBytes(preset, customBytes);
  const remaining = getRemainingMonthlyBytes({
    ...quotaState,
    monthlyBudgetEnabled: monthlyEnabled,
    monthlyBudgetBytes: budgetBytes,
  });

  const handleSave = () => {
    onSaveQuota({
      ...quotaState,
      policyPreset: preset,
      customPerFileLimitBytes: customBytes,
      monthlyBudgetEnabled: monthlyEnabled,
      monthlyBudgetBytes: budgetBytes,
      monthlyLockEnabled: monthlyLock,
    });
    onClose();
  };

  const orderedQuickIds: QuickActionId[] = [
    ...activeQuickConfig.actions,
    ...ALL_QUICK_ACTION_IDS.filter((id) => !activeQuickConfig.actions.includes(id)),
  ];

  const handleToggleQuickAction = (actionId: QuickActionId) => {
    if (!onUpdateQuickActionConfig) return;
    const exists = activeQuickConfig.actions.includes(actionId);
    if (exists && activeQuickConfig.actions.length <= 1) return;
    const nextActions = exists
      ? activeQuickConfig.actions.filter((id) => id !== actionId)
      : [...activeQuickConfig.actions, actionId];
    onUpdateQuickActionConfig({ ...activeQuickConfig, actions: nextActions });
  };

  const handleMoveQuickAction = (actionId: QuickActionId, delta: -1 | 1) => {
    if (!onUpdateQuickActionConfig) return;
    const idx = activeQuickConfig.actions.indexOf(actionId);
    if (idx < 0) return;
    const targetIdx = idx + delta;
    if (targetIdx < 0 || targetIdx >= activeQuickConfig.actions.length) return;
    const next = [...activeQuickConfig.actions];
    const [removed] = next.splice(idx, 1);
    next.splice(targetIdx, 0, removed);
    onUpdateQuickActionConfig({ ...activeQuickConfig, actions: next });
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 backdrop-blur-xs"
      style={{ backgroundColor: 'rgba(10, 12, 16, 0.68)' }}
      role="dialog"
      aria-modal="true"
      aria-label="PDF Studio Settings"
    >
      <div
        className="max-h-[90vh] w-full max-w-xl overflow-y-auto border p-5 shadow-2xl"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          color: colors.ink,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
      >
        <div
          className="flex items-center justify-between border-b pb-3"
          style={{ borderColor: colors.border }}
        >
          <div className="flex items-center gap-2">
            <Sliders className="h-5 w-5" style={{ color: colors.teal }} />
            <h3 className="text-base font-bold" style={{ color: colors.inkBold }}>
              PDF Studio Settings
            </h3>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close settings"
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl"
            style={{ color: colors.inkMuted }}
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="mt-4 space-y-5">
          <div>
            <h4 className="text-xs font-bold uppercase tracking-wider" style={{ color: colors.inkMuted }}>
              Per-File Import Policy
            </h4>
            <div className="mt-2 grid grid-cols-1 gap-2 sm:grid-cols-2">
              {PRESET_CARDS.map((card) => {
                const selected = preset === card.id;
                return (
                  <button
                    key={card.id}
                    type="button"
                    onClick={() => setPreset(card.id)}
                    className="rounded-xl border p-3 text-left transition"
                    style={{
                      backgroundColor: selected ? colors.tealLight : colors.surfaceVariant,
                      borderColor: selected ? colors.teal : colors.border,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
                      {card.title}
                    </div>
                    <div className="mt-0.5 text-[11px]" style={{ color: colors.inkMuted }}>
                      {card.subtitle}
                    </div>
                  </button>
                );
              })}
            </div>

            {preset === 'CUSTOM' && (
              <div className="mt-3 flex items-center gap-3">
                <label className="text-xs font-semibold" style={{ color: colors.ink }}>
                  Custom Cap (MB):
                </label>
                <input
                  type="number"
                  min={10}
                  max={2048}
                  value={customMb}
                  onChange={(e) => setCustomMb(e.target.value)}
                  className="w-28 rounded-lg border px-2.5 py-1.5 text-sm font-semibold"
                  style={{
                    backgroundColor: colors.bg,
                    borderColor: colors.border,
                    color: colors.inkBold,
                  }}
                />
                <span className="text-xs" style={{ color: colors.inkMuted }}>
                  ({formatBytesHuman(effectiveCap)})
                </span>
              </div>
            )}
          </div>

          <div
            className="rounded-xl border p-3.5"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
            }}
          >
            <div className="flex items-center justify-between gap-2">
              <div>
                <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
                  Monthly Import Budget ({quotaState.periodKey})
                </div>
                <div className="text-[11px]" style={{ color: colors.inkMuted }}>
                  Used: {formatBytesHuman(quotaState.monthlyUsedBytes)}
                  {remaining !== null ? ` • Remaining: ${formatBytesHuman(remaining)}` : ''}
                </div>
              </div>
              <label className="flex items-center gap-2 text-xs font-semibold" style={{ color: colors.inkBold }}>
                <input
                  type="checkbox"
                  checked={monthlyEnabled}
                  onChange={(e) => setMonthlyEnabled(e.target.checked)}
                />
                Enable
              </label>
            </div>

            {monthlyEnabled && (
              <div className="mt-3 space-y-2">
                <div className="flex flex-wrap items-center gap-3">
                  <label className="text-xs" style={{ color: colors.inkMuted }}>
                    Monthly Allowance (MB):
                  </label>
                  <input
                    type="number"
                    min={50}
                    max={50000}
                    value={monthlyMb}
                    onChange={(e) => setMonthlyMb(e.target.value)}
                    className="w-28 rounded-lg border px-2.5 py-1 text-xs font-semibold"
                    style={{
                      backgroundColor: colors.bg,
                      borderColor: colors.border,
                      color: colors.inkBold,
                    }}
                  />
                  <button
                    type="button"
                    onClick={onResetMonthlyQuota}
                    className="inline-flex items-center gap-1 rounded-lg border px-2.5 py-1 text-xs font-semibold"
                    style={{
                      backgroundColor: colors.surface,
                      borderColor: colors.border,
                      color: colors.inkBold,
                    }}
                  >
                    <RotateCcw className="h-3.5 w-3.5" />
                    Reset Used
                  </button>
                </div>
                <label className="flex items-center gap-2 text-xs" style={{ color: colors.ink }}>
                  <input
                    type="checkbox"
                    checked={monthlyLock}
                    onChange={(e) => setMonthlyLock(e.target.checked)}
                  />
                  Lock imports when monthly allowance is exhausted (allows manual override sheet)
                </label>
              </div>
            )}
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <h4 className="text-xs font-bold uppercase tracking-wider" style={{ color: colors.inkMuted }}>
                Default Reading Mode
              </h4>
              <div className="mt-2 flex flex-wrap gap-1.5">
                {(['CONTINUOUS', 'SINGLE_PAGE', 'TWO_PAGE'] as ReadingMode[]).map((m) => (
                  <button
                    key={m}
                    type="button"
                    onClick={() => onChangeDefaultReadingMode(m)}
                    className="rounded-lg px-2.5 py-1.5 text-xs font-semibold border"
                    style={
                      defaultReadingMode === m
                        ? {
                            backgroundColor: colors.teal,
                            borderColor: colors.teal,
                            color: colors.onAccentText,
                          }
                        : {
                            backgroundColor: colors.surfaceVariant,
                            borderColor: colors.border,
                            color: colors.inkBold,
                          }
                    }
                  >
                    {m === 'CONTINUOUS' ? 'Continuous' : m === 'SINGLE_PAGE' ? 'Single Page' : 'Two-Page'}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <h4 className="text-xs font-bold uppercase tracking-wider" style={{ color: colors.inkMuted }}>
                Default Appearance
              </h4>
              <div className="mt-2 flex flex-wrap gap-1.5">
                {(['LIGHT', 'DARK', 'SEPIA', 'PAPER'] as ReadingAppearance[]).map((ap) => (
                  <button
                    key={ap}
                    type="button"
                    onClick={() => onChangeDefaultAppearance(ap)}
                    className="rounded-lg px-2.5 py-1.5 text-xs font-semibold border"
                    style={
                      defaultAppearance === ap
                        ? {
                            backgroundColor: colors.teal,
                            borderColor: colors.teal,
                            color: colors.onAccentText,
                          }
                        : {
                            backgroundColor: colors.surfaceVariant,
                            borderColor: colors.border,
                            color: colors.inkBold,
                          }
                    }
                  >
                    {ap[0] + ap.slice(1).toLowerCase()}
                  </button>
                ))}
              </div>
            </div>
          </div>

          {/* Chunk 2D: Workspace Tabs, Visibility & Customizable Toolbars */}
          {(onChangeTabLayoutMode || onUpdateQuickActionConfig || onChangeWorkspaceVisibility) && (
            <div
              data-testid="pdf-settings-workspace-section"
              className="rounded-xl border p-3.5 space-y-4"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
              }}
            >
              <div className="flex items-center justify-between gap-2">
                <h4 className="text-xs font-bold uppercase tracking-wider" style={{ color: colors.inkMuted }}>
                  Workspace &amp; Toolbars
                </h4>
                {onResetToolbars && (
                  <button
                    type="button"
                    data-testid="pdf-reset-toolbars-btn"
                    onClick={onResetToolbars}
                    className="inline-flex items-center gap-1 rounded-lg border px-2.5 py-1 text-[11px] font-bold"
                    style={{
                      backgroundColor: colors.surface,
                      borderColor: colors.border,
                      color: colors.inkBold,
                    }}
                  >
                    <RotateCcw className="h-3 w-3" />
                    <span>Reset Toolbars to Default</span>
                  </button>
                )}
              </div>

              {onChangeTabLayoutMode && (
                <div>
                  <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
                    Tab Strip Layout Mode
                  </div>
                  <div className="mt-1.5 flex flex-wrap gap-1.5">
                    {(
                      [
                        { id: 'ADAPTIVE' as const, label: 'Adaptive Hybrid' },
                        { id: 'ALWAYS_COMPACT_TABS' as const, label: 'Always Compact Strip' },
                        { id: 'USE_TAB_MANAGER' as const, label: 'Tab Manager Chip' },
                      ]
                    ).map((mode) => (
                      <button
                        key={mode.id}
                        type="button"
                        onClick={() => onChangeTabLayoutMode(mode.id)}
                        className="rounded-lg px-2.5 py-1.5 text-xs font-semibold border"
                        style={
                          tabLayoutMode === mode.id
                            ? {
                                backgroundColor: colors.teal,
                                borderColor: colors.teal,
                                color: colors.onAccentText,
                              }
                            : {
                                backgroundColor: colors.surface,
                                borderColor: colors.border,
                                color: colors.inkBold,
                              }
                        }
                      >
                        {mode.label}
                      </button>
                    ))}
                  </div>
                </div>
              )}

              {onChangeRestorePreviousWorkspace && (
                <label className="flex items-center justify-between gap-2 text-xs font-semibold" style={{ color: colors.inkBold }}>
                  <span>Restore open tabs &amp; reading sessions on launch</span>
                  <input
                    type="checkbox"
                    checked={restorePreviousWorkspace}
                    onChange={(e) => onChangeRestorePreviousWorkspace(e.target.checked)}
                  />
                </label>
              )}

              {onChangeWorkspaceVisibility && (
                <div>
                  <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
                    Screen Visibility Mode
                  </div>
                  <div className="mt-1.5 flex flex-wrap gap-1.5">
                    {(
                      [
                        { id: 'STANDARD' as const, label: 'Standard' },
                        { id: 'IMMERSIVE' as const, label: 'Immersive' },
                        { id: 'DISTRACTION_FREE' as const, label: 'Distraction-Free' },
                      ]
                    ).map((vis) => (
                      <button
                        key={vis.id}
                        type="button"
                        onClick={() => onChangeWorkspaceVisibility(vis.id)}
                        className="rounded-lg px-2.5 py-1.5 text-xs font-semibold border"
                        style={
                          workspaceVisibility === vis.id
                            ? {
                                backgroundColor: colors.teal,
                                borderColor: colors.teal,
                                color: colors.onAccentText,
                              }
                            : {
                                backgroundColor: colors.surface,
                                borderColor: colors.border,
                                color: colors.inkBold,
                              }
                        }
                      >
                        {vis.label}
                      </button>
                    ))}
                  </div>
                </div>
              )}

              {onUpdateQuickActionConfig && (
                <div className="space-y-3 border-t pt-3" style={{ borderColor: colors.border }}>
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-xs font-bold" style={{ color: colors.inkBold }}>
                      Immersive Auto-Hide Delay
                    </span>
                    <div className="flex gap-1">
                      {[2000, 3500, 5000, 8000].map((ms) => (
                        <button
                          key={ms}
                          type="button"
                          onClick={() =>
                            onUpdateQuickActionConfig({
                              ...activeQuickConfig,
                              autoHideImmersiveMs: ms,
                            })
                          }
                          className="rounded-lg px-2 py-1 text-[11px] font-bold border"
                          style={
                            activeQuickConfig.autoHideImmersiveMs === ms
                              ? {
                                  backgroundColor: colors.teal,
                                  borderColor: colors.teal,
                                  color: colors.onAccentText,
                                }
                              : {
                                  backgroundColor: colors.surface,
                                  borderColor: colors.border,
                                  color: colors.inkBold,
                                }
                          }
                        >
                          {(ms / 1000).toFixed(1)}s
                        </button>
                      ))}
                    </div>
                  </div>

                  {/* [DEPRECATED 2026-12-11] Legacy Left/Right Edge dock buttons retired in Chunk 4C; replaced with Vertical/Horizontal capsule orientation + Reset Position. */}
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-xs font-bold" style={{ color: colors.inkBold }}>
                      Floating Capsule Orientation
                    </span>
                    <div className="flex flex-wrap items-center gap-1.5">
                      {(
                        [
                          { id: 'VERTICAL' as const, label: 'Vertical' },
                          { id: 'HORIZONTAL' as const, label: 'Horizontal' },
                        ]
                      ).map((orient) => {
                        const selected = (activeQuickConfig.floatingToolbarOrientation ?? 'VERTICAL') === orient.id;
                        return (
                          <button
                            key={orient.id}
                            type="button"
                            data-testid={`pdf-settings-capsule-orient-${orient.id.toLowerCase()}`}
                            onClick={() =>
                              onUpdateQuickActionConfig({
                                ...activeQuickConfig,
                                floatingToolbarOrientation: orient.id,
                                portraitLayout: activeQuickConfig.portraitLayout
                                  ? { ...activeQuickConfig.portraitLayout, orientation: orient.id }
                                  : null,
                                landscapeLayout: activeQuickConfig.landscapeLayout
                                  ? { ...activeQuickConfig.landscapeLayout, orientation: orient.id }
                                  : null,
                              })
                            }
                            className="rounded-lg px-2.5 py-1 text-[11px] font-bold border"
                            style={
                              selected
                                ? {
                                    backgroundColor: colors.teal,
                                    borderColor: colors.teal,
                                    color: colors.onAccentText,
                                  }
                                : {
                                    backgroundColor: colors.surface,
                                    borderColor: colors.border,
                                    color: colors.inkBold,
                                  }
                            }
                          >
                            {orient.label}
                          </button>
                        );
                      })}
                      <button
                        type="button"
                        data-testid="pdf-settings-capsule-reset-btn"
                        onClick={() =>
                          onUpdateQuickActionConfig({
                            ...activeQuickConfig,
                            floatingToolbarXNorm: 0.94,
                            floatingToolbarYNorm: 0.45,
                            floatingToolbarOrientation: 'VERTICAL',
                            portraitLayout: null,
                            landscapeLayout: null,
                          })
                        }
                        className="rounded-lg px-2.5 py-1 text-[11px] font-bold border"
                        style={{
                          backgroundColor: colors.surface,
                          borderColor: colors.border,
                          color: colors.inkBold,
                        }}
                      >
                        Reset Position
                      </button>
                    </div>
                  </div>

                  <label className="flex items-center justify-between gap-2 text-xs font-semibold" style={{ color: colors.inkBold }}>
                    <span>Show Bottom Quick-Action Bar (zero space reserved when hidden)</span>
                    <input
                      type="checkbox"
                      data-testid="pdf-settings-quickbar-visible-toggle"
                      checked={activeQuickConfig.visible}
                      onChange={(e) =>
                        onUpdateQuickActionConfig({
                          ...activeQuickConfig,
                          visible: e.target.checked,
                        })
                      }
                    />
                  </label>

                  <label className="flex items-center justify-between gap-2 text-xs font-semibold" style={{ color: colors.inkBold }}>
                    <span>Compact icon-only Quick-Action Bar on phones</span>
                    <input
                      type="checkbox"
                      checked={activeQuickConfig.compactOnPhone}
                      onChange={(e) =>
                        onUpdateQuickActionConfig({
                          ...activeQuickConfig,
                          compactOnPhone: e.target.checked,
                        })
                      }
                    />
                  </label>

                  <div>
                    <div className="text-[11px] font-bold mb-1.5" style={{ color: colors.inkMuted }}>
                      Quick-Action Buttons ({activeQuickConfig.actions.length} enabled — toggle &amp; reorder)
                    </div>
                    <div className="max-h-48 overflow-y-auto space-y-1 pr-1">
                      {orderedQuickIds.map((actionId) => {
                        const enabledIdx = activeQuickConfig.actions.indexOf(actionId);
                        const isEnabled = enabledIdx >= 0;
                        const meta = PDF_QUICK_ACTION_META[actionId];
                        return (
                          <div
                            key={actionId}
                            className="flex items-center justify-between gap-2 rounded-lg border px-2.5 py-1.5 text-xs"
                            style={{
                              backgroundColor: colors.surface,
                              borderColor: colors.border,
                            }}
                          >
                            <label className="flex items-center gap-2 min-w-0 flex-1 cursor-pointer">
                              <input
                                type="checkbox"
                                checked={isEnabled}
                                disabled={isEnabled && activeQuickConfig.actions.length <= 1}
                                onChange={() => handleToggleQuickAction(actionId)}
                              />
                              <span className="font-bold truncate" style={{ color: colors.inkBold }}>
                                {meta.label}
                              </span>
                              <span className="text-[10px] truncate hidden sm:inline" style={{ color: colors.inkMuted }}>
                                — {meta.description}
                              </span>
                            </label>
                            {isEnabled && (
                              <div className="flex items-center gap-1 shrink-0">
                                <button
                                  type="button"
                                  disabled={enabledIdx === 0}
                                  onClick={() => handleMoveQuickAction(actionId, -1)}
                                  aria-label={`Move ${meta.label} up`}
                                  className="min-w-[28px] min-h-[28px] flex items-center justify-center rounded border disabled:opacity-30"
                                  style={{ borderColor: colors.border, color: colors.inkBold }}
                                >
                                  <ArrowUp className="w-3.5 h-3.5" />
                                </button>
                                <button
                                  type="button"
                                  disabled={enabledIdx === activeQuickConfig.actions.length - 1}
                                  onClick={() => handleMoveQuickAction(actionId, 1)}
                                  aria-label={`Move ${meta.label} down`}
                                  className="min-w-[28px] min-h-[28px] flex items-center justify-center rounded border disabled:opacity-30"
                                  style={{ borderColor: colors.border, color: colors.inkBold }}
                                >
                                  <ArrowDown className="w-3.5 h-3.5" />
                                </button>
                              </div>
                            )}
                          </div>
                        );
                      })}
                    </div>
                  </div>
                </div>
              )}
            </div>
          )}
        </div>

        <div
          className="mt-6 flex items-center justify-end gap-2 border-t pt-3"
          style={{ borderColor: colors.border }}
        >
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] rounded-xl px-4 text-xs font-semibold"
            style={{ color: colors.inkMuted }}
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={handleSave}
            className="min-h-[44px] rounded-xl px-5 text-xs font-bold"
            style={{ backgroundColor: colors.teal, color: colors.onAccentText }}
          >
            Save Policy
          </button>
        </div>
      </div>
    </div>
  );
};
