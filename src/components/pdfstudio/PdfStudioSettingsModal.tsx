import React, { useEffect, useState } from 'react';
import { ArrowDown, ArrowUp, Check, RotateCcw } from 'lucide-react';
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
import { getPresetLimitBytes } from '../../utils/pdfImportPolicy';
import { ALL_QUICK_ACTION_IDS, PDF_QUICK_ACTION_META } from './PdfStudioToolbars';
import { useTheme } from '../../theme/ThemeProvider';
import {
  PDF_READER_CHARCOAL_TOKENS,
  resolvePdfAnnotationUiTokens,
  type PdfAnnotationUiTokens,
} from '../../theme/pdfReaderTheme';

const IOS_SWITCH_GREEN = '#34C759';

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
  { id: 'STANDARD', title: 'Standard (100 MB)', subtitle: 'Fast limit for lecture handouts & booklets.' },
  { id: 'LARGE', title: 'Large Books (500 MB)', subtitle: 'Standard textbooks & PYQ volumes.' },
  { id: 'ADVANCED', title: 'Advanced (1.5 GB)', subtitle: 'Scanned archives; gated by free storage.' },
  { id: 'CUSTOM', title: 'Custom Cap', subtitle: 'Exact limit between 10 MB and 2,048 MB.' },
];

const IosSectionLabel: React.FC<{ label: string; tokens: PdfAnnotationUiTokens }> = ({
  label,
  tokens,
}) => (
  <h4
    className="px-1.5 text-[11px] font-semibold uppercase tracking-[0.06em]"
    style={{ color: tokens.textSecondary }}
  >
    {label}
  </h4>
);

const IosGroupCard: React.FC<{
  tokens: PdfAnnotationUiTokens;
  children: React.ReactNode;
  testId?: string;
}> = ({ tokens, children, testId }) => (
  <div
    data-testid={testId}
    className="overflow-hidden rounded-[14px]"
    style={{
      backgroundColor: tokens.tileSurface,
      border: `1px solid ${tokens.isDark ? 'rgba(255,255,255,0.06)' : 'rgba(15,23,42,0.06)'}`,
    }}
  >
    {children}
  </div>
);

const IosHairline: React.FC<{ tokens: PdfAnnotationUiTokens }> = ({ tokens }) => (
  <div
    className="w-full"
    style={{
      height: '1px',
      backgroundColor: tokens.divider,
      opacity: tokens.isDark ? 0.45 : 0.65,
    }}
  />
);

const IosToggleSwitch: React.FC<{
  checked: boolean;
  onToggle: (next: boolean) => void;
  label: string;
  subtitle?: string;
  disabled?: boolean;
  testId?: string;
  tokens: PdfAnnotationUiTokens;
}> = ({ checked, onToggle, label, subtitle, disabled = false, testId, tokens }) => (
  <button
    type="button"
    role="switch"
    aria-checked={checked}
    disabled={disabled}
    data-testid={testId}
    onClick={() => onToggle(!checked)}
    className="w-full min-h-[48px] px-3.5 py-2 flex items-center justify-between gap-3 text-left transition disabled:opacity-50"
  >
    <span className="min-w-0 flex-1">
      <span className="block text-[13.5px] font-medium" style={{ color: tokens.textPrimary }}>
        {label}
      </span>
      {subtitle && (
        <span className="block text-[11px]" style={{ color: tokens.textSecondary }}>
          {subtitle}
        </span>
      )}
    </span>
    <span
      className="relative inline-flex h-[28px] w-[48px] shrink-0 items-center rounded-full p-[2px] transition-colors duration-200"
      style={{
        backgroundColor: checked ? IOS_SWITCH_GREEN : tokens.trackInactive,
      }}
    >
      <span
        className="inline-block h-[24px] w-[24px] rounded-full bg-white shadow transition-transform duration-200"
        style={{
          transform: checked ? 'translateX(20px)' : 'translateX(0px)',
        }}
      />
    </span>
  </button>
);

function IosSegmentedControl<T extends string | number>({
  options,
  value,
  onChange,
  tokens,
  testIdPrefix,
}: {
  options: Array<{ id: T; label: string; testId?: string }>;
  value: T;
  onChange: (next: T) => void;
  tokens: PdfAnnotationUiTokens;
  testIdPrefix?: string;
}) {
  return (
    <div
      className="grid gap-[3px] rounded-[10px] p-[3px]"
      style={{
        backgroundColor: tokens.sheetSurface,
        gridTemplateColumns: `repeat(${options.length}, minmax(0, 1fr))`,
      }}
    >
      {options.map((opt) => {
        const active = opt.id === value;
        return (
          <button
            key={String(opt.id)}
            type="button"
            data-testid={opt.testId ?? (testIdPrefix ? `${testIdPrefix}-${String(opt.id).toLowerCase()}` : undefined)}
            onClick={() => onChange(opt.id)}
            className="min-h-[44px] rounded-[8px] px-1.5 text-[11.5px] transition truncate"
            style={{
              backgroundColor: active ? tokens.tileSurface : 'transparent',
              color: active ? tokens.amberAccent : tokens.textSecondary,
              fontWeight: active ? 600 : 500,
              border: active ? `1px solid ${tokens.border}` : '1px solid transparent',
            }}
          >
            {opt.label}
          </button>
        );
      })}
    </div>
  );
}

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
  onChangeDefaultAppearance,
  onChangeDefaultReadingMode,
  onChangeTabLayoutMode,
  onChangeRestorePreviousWorkspace,
  onChangeWorkspaceVisibility,
  onUpdateQuickActionConfig,
  onResetToolbars,
  onClose,
}) => {
  const { isDark, colors } = useTheme();
  const isLightIos = !isDark && colors.bg !== PDF_READER_CHARCOAL_TOKENS.background;
  const uiTokens = resolvePdfAnnotationUiTokens(isLightIos);

  const [preset, setPreset] = useState<ImportPolicyPreset>(quotaState.policyPreset);
  const [customMb, setCustomMb] = useState<string>(
    String(Math.round(quotaState.customPerFileLimitBytes / (1024 * 1024)))
  );

  useEffect(() => {
    if (!isOpen) return;
    setPreset(quotaState.policyPreset);
    setCustomMb(String(Math.round(quotaState.customPerFileLimitBytes / (1024 * 1024))));
  }, [isOpen, quotaState]);

  useEffect(() => {
    if (!isOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        onClose();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  const activeQuickConfig = quickActionConfig ?? createDefaultBottomQuickActionConfig();
  const parsedCustomMb = Number.parseInt(customMb, 10);
  const isCustomValid =
    preset !== 'CUSTOM' || (!Number.isNaN(parsedCustomMb) && parsedCustomMb >= 10 && parsedCustomMb <= 2048);
  const canSave = isCustomValid;

  const customBytes = Math.min(2048, Math.max(10, parsedCustomMb || 250)) * 1024 * 1024;
  const effectiveCap = getPresetLimitBytes(preset, customBytes);

  const handleSave = () => {
    if (!canSave) return;
    onSaveQuota({
      policyPreset: preset,
      customPerFileLimitBytes: customBytes,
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
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center sm:p-4 backdrop-blur-[2px]"
      style={{ backgroundColor: 'rgba(0, 0, 0, 0.56)' }}
      role="dialog"
      aria-modal="true"
      aria-label="Reader Settings"
      onClick={onClose}
    >
      <div
        className="flex max-h-[90dvh] w-full max-w-[560px] flex-col overflow-hidden rounded-t-[28px] sm:rounded-[26px] shadow-2xl"
        style={{
          backgroundColor: uiTokens.sheetSurface,
          color: uiTokens.textPrimary,
          border: `1px solid ${uiTokens.border}`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {/* iOS Grabber + Centered Header Bar */}
        <div className="shrink-0">
          <div className="flex justify-center pt-2">
            <div
              className="h-[5px] w-9 rounded-full"
              style={{
                backgroundColor: uiTokens.textSecondary,
                opacity: 0.38,
              }}
            />
          </div>
          <div className="grid grid-cols-3 items-center px-3 py-1.5">
            <div className="flex justify-start">
              <button
                type="button"
                onClick={onClose}
                className="min-h-[44px] rounded-xl px-2.5 text-[15px] font-medium transition hover:opacity-80"
                style={{ color: uiTokens.textSecondary }}
              >
                Cancel
              </button>
            </div>
            <h3
              className="text-center text-[16px] font-semibold truncate"
              style={{ color: uiTokens.textPrimary }}
            >
              Reader Settings
            </h3>
            <div className="flex justify-end">
              <button
                type="button"
                disabled={!canSave}
                onClick={handleSave}
                className="min-h-[44px] rounded-xl px-3 text-[15.5px] font-semibold transition hover:opacity-85 disabled:opacity-40"
                style={{ color: uiTokens.amberAccent }}
              >
                Save
              </button>
            </div>
          </div>
          <IosHairline tokens={uiTokens} />
        </div>

        {/* Scrollable iOS Inset Grouped Content */}
        <div className="flex-1 overflow-y-auto px-4 py-4 space-y-4">
          {/* Import Policy */}
          <div className="space-y-1.5">
            <IosSectionLabel label="Import Policy" tokens={uiTokens} />
            <IosGroupCard tokens={uiTokens}>
              {PRESET_CARDS.map((card, idx) => {
                const selected = preset === card.id;
                return (
                  <React.Fragment key={card.id}>
                    {idx > 0 && <IosHairline tokens={uiTokens} />}
                    <button
                      type="button"
                      onClick={() => setPreset(card.id)}
                      className="w-full min-h-[48px] px-3.5 py-2.5 flex items-center justify-between gap-3 text-left transition"
                    >
                      <span className="min-w-0 flex-1">
                        <span
                          className="block text-[13.5px]"
                          style={{
                            color: uiTokens.textPrimary,
                            fontWeight: selected ? 600 : 500,
                          }}
                        >
                          {card.title}
                        </span>
                        <span className="block text-[11px]" style={{ color: uiTokens.textSecondary }}>
                          {card.subtitle}
                        </span>
                      </span>
                      {selected && (
                        <Check
                          className="w-[18px] h-[18px] shrink-0"
                          style={{ color: uiTokens.amberAccent }}
                        />
                      )}
                    </button>
                  </React.Fragment>
                );
              })}

              {preset === 'CUSTOM' && (
                <>
                  <IosHairline tokens={uiTokens} />
                  <div className="flex flex-wrap items-center gap-3 px-3.5 py-3">
                    <label className="text-[12.5px] font-medium" style={{ color: uiTokens.textPrimary }}>
                      Custom Cap (MB)
                    </label>
                    <input
                      type="number"
                      min={10}
                      max={2048}
                      value={customMb}
                      onChange={(e) => setCustomMb(e.target.value)}
                      className="w-28 rounded-[10px] px-2.5 py-1.5 text-sm font-semibold outline-none"
                      style={{
                        backgroundColor: uiTokens.sheetSurface,
                        border: `1px solid ${isCustomValid ? uiTokens.border : uiTokens.danger}`,
                        color: uiTokens.textPrimary,
                      }}
                    />
                    <span className="text-[11.5px]" style={{ color: uiTokens.textSecondary }}>
                      {isCustomValid ? `(${formatBytesHuman(effectiveCap)})` : '10 – 2,048 MB'}
                    </span>
                  </div>
                </>
              )}
            </IosGroupCard>
          </div>

          {/* [DEPRECATED 2026-12-13] Reason: Monthly Budget section removed per Krishna's decision. */}

          {/* Reader Defaults */}
          <div className="space-y-1.5">
            <IosSectionLabel label="Reader Defaults" tokens={uiTokens} />
            <IosGroupCard tokens={uiTokens}>
              <div className="px-3.5 py-3 space-y-2">
                <div className="text-[12.5px] font-medium" style={{ color: uiTokens.textSecondary }}>
                  Reading Mode
                </div>
                <IosSegmentedControl<ReadingMode>
                  value={defaultReadingMode}
                  onChange={onChangeDefaultReadingMode}
                  tokens={uiTokens}
                  options={[
                    { id: 'CONTINUOUS', label: 'Continuous' },
                    { id: 'SINGLE_PAGE', label: 'Single' },
                    { id: 'TWO_PAGE', label: '2-Page' },
                  ]}
                />
              </div>

              <IosHairline tokens={uiTokens} />

              <div className="px-3.5 py-3 space-y-2">
                <div className="text-[12.5px] font-medium" style={{ color: uiTokens.textSecondary }}>
                  Paper Appearance
                </div>
                <IosSegmentedControl<ReadingAppearance>
                  value={defaultAppearance}
                  onChange={onChangeDefaultAppearance}
                  tokens={uiTokens}
                  options={[
                    { id: 'LIGHT', label: 'Light' },
                    { id: 'DARK', label: 'Dark' },
                    { id: 'SEPIA', label: 'Sepia' },
                    { id: 'PAPER', label: 'Paper' },
                  ]}
                />
              </div>
            </IosGroupCard>
          </div>

          {/* Tabs & Workspace */}
          {(onChangeTabLayoutMode || onChangeRestorePreviousWorkspace || onChangeWorkspaceVisibility) && (
            <div className="space-y-1.5" data-testid="pdf-settings-workspace-section">
              <IosSectionLabel label="Tabs & Workspace" tokens={uiTokens} />
              <IosGroupCard tokens={uiTokens}>
                {onChangeTabLayoutMode && (
                  <>
                    {(
                      [
                        { id: 'ADAPTIVE' as const, label: 'Adaptive Hybrid' },
                        { id: 'ALWAYS_COMPACT_TABS' as const, label: 'Compact Tab Strip' },
                        { id: 'USE_TAB_MANAGER' as const, label: 'Tab Manager Chip' },
                      ]
                    ).map((mode, idx) => {
                      const active = tabLayoutMode === mode.id;
                      return (
                        <React.Fragment key={mode.id}>
                          {idx > 0 && <IosHairline tokens={uiTokens} />}
                          <button
                            type="button"
                            onClick={() => onChangeTabLayoutMode(mode.id)}
                            className="w-full min-h-[48px] px-3.5 py-2.5 flex items-center justify-between gap-2 text-left transition"
                          >
                            <span
                              className="text-[13px]"
                              style={{
                                color: uiTokens.textPrimary,
                                fontWeight: active ? 600 : 400,
                              }}
                            >
                              {mode.label}
                            </span>
                            {active && (
                              <Check
                                className="w-[18px] h-[18px] shrink-0"
                                style={{ color: uiTokens.amberAccent }}
                              />
                            )}
                          </button>
                        </React.Fragment>
                      );
                    })}
                    {(onChangeRestorePreviousWorkspace || onChangeWorkspaceVisibility) && (
                      <IosHairline tokens={uiTokens} />
                    )}
                  </>
                )}

                {onChangeRestorePreviousWorkspace && (
                  <>
                    <IosToggleSwitch
                      label="Restore Tabs on Launch"
                      subtitle="Reopen tabs, zoom & page positions"
                      checked={restorePreviousWorkspace}
                      onToggle={onChangeRestorePreviousWorkspace}
                      tokens={uiTokens}
                    />
                    {onChangeWorkspaceVisibility && <IosHairline tokens={uiTokens} />}
                  </>
                )}

                {onChangeWorkspaceVisibility && (
                  <div className="px-3.5 py-3 space-y-2">
                    <div className="text-[12.5px] font-medium" style={{ color: uiTokens.textSecondary }}>
                      Chrome Visibility
                    </div>
                    <IosSegmentedControl<WorkspaceVisibility>
                      value={workspaceVisibility}
                      onChange={onChangeWorkspaceVisibility}
                      tokens={uiTokens}
                      options={[
                        { id: 'STANDARD', label: 'Standard' },
                        { id: 'IMMERSIVE', label: 'Immersive' },
                        { id: 'DISTRACTION_FREE', label: 'Focus' },
                      ]}
                    />
                  </div>
                )}
              </IosGroupCard>
            </div>
          )}

          {/* Toolbar & Floating Capsule */}
          {onUpdateQuickActionConfig && (
            <div className="space-y-1.5">
              <IosSectionLabel label="Toolbar & Capsule" tokens={uiTokens} />
              <IosGroupCard tokens={uiTokens}>
                <div className="px-3.5 py-3 space-y-2">
                  <div className="text-[12.5px] font-medium" style={{ color: uiTokens.textSecondary }}>
                    Auto-Hide Delay
                  </div>
                  <IosSegmentedControl<number>
                    value={activeQuickConfig.autoHideImmersiveMs}
                    onChange={(ms) =>
                      onUpdateQuickActionConfig({
                        ...activeQuickConfig,
                        autoHideImmersiveMs: ms,
                      })
                    }
                    tokens={uiTokens}
                    options={[
                      { id: 2000, label: '2.0s' },
                      { id: 3500, label: '3.5s' },
                      { id: 5000, label: '5.0s' },
                      { id: 8000, label: '8.0s' },
                    ]}
                  />
                </div>

                <IosHairline tokens={uiTokens} />
                <IosToggleSwitch
                  label="Bottom Dock Bar"
                  subtitle="Zero reserved space when off"
                  checked={activeQuickConfig.visible}
                  testId="pdf-settings-quickbar-visible-toggle"
                  onToggle={(next) =>
                    onUpdateQuickActionConfig({
                      ...activeQuickConfig,
                      visible: next,
                    })
                  }
                  tokens={uiTokens}
                />

                <IosHairline tokens={uiTokens} />
                <IosToggleSwitch
                  label="Compact Dock on Phones"
                  checked={activeQuickConfig.compactOnPhone}
                  onToggle={(next) =>
                    onUpdateQuickActionConfig({
                      ...activeQuickConfig,
                      compactOnPhone: next,
                    })
                  }
                  tokens={uiTokens}
                />

                <IosHairline tokens={uiTokens} />
                {/* [DEPRECATED 2026-12-11] Legacy Left/Right Edge dock buttons retired in Chunk 4C; replaced with Vertical/Horizontal capsule orientation + Reset Position. */}
                <div className="px-3.5 py-3 space-y-2">
                  <div className="text-[12.5px] font-medium" style={{ color: uiTokens.textSecondary }}>
                    Capsule Axis
                  </div>
                  <IosSegmentedControl<'VERTICAL' | 'HORIZONTAL'>
                    value={activeQuickConfig.floatingToolbarOrientation ?? 'VERTICAL'}
                    onChange={(orient) =>
                      onUpdateQuickActionConfig({
                        ...activeQuickConfig,
                        floatingToolbarOrientation: orient,
                        portraitLayout: activeQuickConfig.portraitLayout
                          ? { ...activeQuickConfig.portraitLayout, orientation: orient }
                          : null,
                        landscapeLayout: activeQuickConfig.landscapeLayout
                          ? { ...activeQuickConfig.landscapeLayout, orientation: orient }
                          : null,
                      })
                    }
                    tokens={uiTokens}
                    options={[
                      {
                        id: 'VERTICAL',
                        label: 'Vertical',
                        testId: 'pdf-settings-capsule-orient-vertical',
                      },
                      {
                        id: 'HORIZONTAL',
                        label: 'Horizontal',
                        testId: 'pdf-settings-capsule-orient-horizontal',
                      },
                    ]}
                  />
                </div>

                <IosHairline tokens={uiTokens} />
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
                  className="w-full min-h-[48px] px-3.5 py-2.5 text-left text-[13px] font-semibold transition hover:opacity-85"
                  style={{ color: uiTokens.amberAccent }}
                >
                  Reset Capsule Position
                </button>
              </IosGroupCard>
            </div>
          )}

          {/* Quick Action Buttons */}
          {onUpdateQuickActionConfig && (
            <div className="space-y-1.5">
              <IosSectionLabel label={`Dock Actions (${activeQuickConfig.actions.length})`} tokens={uiTokens} />
              <IosGroupCard tokens={uiTokens}>
                {orderedQuickIds.map((actionId, idx) => {
                  const enabledIdx = activeQuickConfig.actions.indexOf(actionId);
                  const isEnabled = enabledIdx >= 0;
                  const meta = PDF_QUICK_ACTION_META[actionId];
                  const disableToggle = isEnabled && activeQuickConfig.actions.length <= 1;
                  return (
                    <React.Fragment key={actionId}>
                      {idx > 0 && <IosHairline tokens={uiTokens} />}
                      <div className="flex items-center gap-2 min-h-[48px] px-3.5 py-1">
                        <button
                          type="button"
                          role="switch"
                          aria-checked={isEnabled}
                          aria-label={`Toggle ${meta.label}`}
                          disabled={disableToggle}
                          onClick={() => handleToggleQuickAction(actionId)}
                          className="relative inline-flex h-[26px] w-[44px] shrink-0 items-center rounded-full p-[2px] transition-colors duration-200 disabled:opacity-50"
                          style={{
                            backgroundColor: isEnabled ? IOS_SWITCH_GREEN : uiTokens.trackInactive,
                          }}
                        >
                          <span
                            className="inline-block h-[22px] w-[22px] rounded-full bg-white shadow transition-transform duration-200"
                            style={{
                              transform: isEnabled ? 'translateX(18px)' : 'translateX(0px)',
                            }}
                          />
                        </button>

                        <span
                          className="min-w-0 flex-1 truncate text-[13px]"
                          style={{
                            color: isEnabled ? uiTokens.textPrimary : uiTokens.textSecondary,
                            fontWeight: isEnabled ? 600 : 400,
                          }}
                        >
                          {meta.label}
                        </span>

                        {isEnabled && (
                          <div className="flex items-center shrink-0">
                            <button
                              type="button"
                              disabled={enabledIdx === 0}
                              onClick={() => handleMoveQuickAction(actionId, -1)}
                              aria-label={`Move ${meta.label} up`}
                              className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg transition hover:bg-white/5 disabled:opacity-30"
                              style={{ color: uiTokens.textPrimary }}
                            >
                              <ArrowUp className="w-4 h-4" />
                            </button>
                            <button
                              type="button"
                              disabled={enabledIdx === activeQuickConfig.actions.length - 1}
                              onClick={() => handleMoveQuickAction(actionId, 1)}
                              aria-label={`Move ${meta.label} down`}
                              className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg transition hover:bg-white/5 disabled:opacity-30"
                              style={{ color: uiTokens.textPrimary }}
                            >
                              <ArrowDown className="w-4 h-4" />
                            </button>
                          </div>
                        )}
                      </div>
                    </React.Fragment>
                  );
                })}
              </IosGroupCard>
            </div>
          )}

          {/* Reset Toolbars */}
          {onResetToolbars && (
            <IosGroupCard tokens={uiTokens}>
              <button
                type="button"
                data-testid="pdf-reset-toolbars-btn"
                onClick={onResetToolbars}
                className="w-full min-h-[48px] px-3.5 py-2.5 flex items-center justify-center gap-2 text-[13.5px] font-semibold transition hover:opacity-85"
                style={{ color: uiTokens.danger }}
              >
                <RotateCcw className="h-4 w-4" />
                <span>Reset Toolbars to Default</span>
              </button>
            </IosGroupCard>
          )}
        </div>
      </div>
    </div>
  );
};
