import React, { useEffect, useMemo, useState } from 'react';
import {
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Eye,
  Monitor,
  Moon,
  Palette,
  RotateCcw,
  Sun,
  X,
} from 'lucide-react';
import {
  ANIMATION_INTENSITY_OPTIONS,
  APPEARANCE_PROFILES,
  type AppFontScaleMode,
  type AppearanceProfile,
  type AppearanceSettings,
  CARD_STYLE_OPTIONS,
  type ColorSchemePreset,
  contrastOnHex,
  CORNER_RADIUS_OPTIONS,
  DENSITY_OPTIONS,
  FONT_CHOICE_OPTIONS,
  FONT_SCALE_OPTIONS,
  NAV_LAYOUT_OPTIONS,
  PRESET_METADATA,
  resolveAppearanceDefaults,
  resolveCardSurfaceCss,
  resolveDesignTokens,
  resolvePalette,
  THEME_CATEGORY_OPTIONS,
  type ThemeCategory,
  type ThemeMode,
} from '../theme/colors';
import { isAppearanceCustomized, useTheme } from '../theme/ThemeProvider';
import {
  createDefaultUpscProfileState,
  type ExamMode,
  type UpscPaperTarget,
  type UpscProfileState,
} from '../types/upsc';

interface ThemePaletteModalProps {
  isOpen: boolean;
  onClose: () => void;
  initialTab?: 'THEMES' | 'STYLE';
  examMode?: ExamMode;
  upscProfileState?: UpscProfileState;
  onSaveWorkspaceModeSettings?: (
    mode: ExamMode,
    targetYear: number,
    preferredPaper: UpscPaperTarget
  ) => void;
}

export const ThemePaletteModal: React.FC<ThemePaletteModalProps> = ({
  isOpen,
  onClose,
  initialTab = 'THEMES',
  examMode = 'STANDARD',
  upscProfileState,
  onSaveWorkspaceModeSettings,
}) => {
  const effectiveUpsc = upscProfileState ?? createDefaultUpscProfileState();
  const {
    themeMode,
    preset,
    fontScaleMode,
    browserBaselinePx,
    colors,
    appearance,
    tokens,
    getSavedSettingsForProfile,
    applyStudioSelection,
  } = useTheme();

  const [draftThemeMode, setDraftThemeMode] = useState<ThemeMode>(themeMode);
  const [draftPreset, setDraftPreset] = useState<ColorSchemePreset>(preset);
  const [draftFontScaleMode, setDraftFontScaleMode] = useState<AppFontScaleMode>(fontScaleMode);
  const [draftAppearance, setDraftAppearance] = useState<AppearanceSettings>(appearance);
  const [draftExamMode, setDraftExamMode] = useState<ExamMode>(examMode);
  const [draftUpscYear, setDraftUpscYear] = useState<number>(effectiveUpsc.targetYear);
  const [draftUpscPaper, setDraftUpscPaper] = useState<UpscPaperTarget>(
    effectiveUpsc.preferredPaper
  );
  const [draftSnapshots, setDraftSnapshots] = useState<
    Record<AppearanceProfile, AppearanceSettings>
  >(() => ({
    MINIMAL: appearance.profile === 'MINIMAL' ? appearance : getSavedSettingsForProfile('MINIMAL'),
    PROFESSIONAL:
      appearance.profile === 'PROFESSIONAL' ? appearance : getSavedSettingsForProfile('PROFESSIONAL'),
    ADVANCED: appearance.profile === 'ADVANCED' ? appearance : getSavedSettingsForProfile('ADVANCED'),
    COMFORTABLE:
      appearance.profile === 'COMFORTABLE' ? appearance : getSavedSettingsForProfile('COMFORTABLE'),
  }));

  const [activeTab, setActiveTab] = useState<'THEMES' | 'STYLE'>(initialTab);
  const [selectedCategory, setSelectedCategory] = useState<ThemeCategory>('ALL');
  const [previewExpanded, setPreviewExpanded] = useState<boolean>(true);

  useEffect(() => {
    if (!isOpen) return;
    setActiveTab(initialTab);
    setDraftThemeMode(themeMode);
    setDraftPreset(preset);
    setDraftFontScaleMode(fontScaleMode);
    setDraftAppearance(appearance);
    setDraftExamMode(examMode);
    setDraftUpscYear(effectiveUpsc.targetYear);
    setDraftUpscPaper(effectiveUpsc.preferredPaper);
    setDraftSnapshots({
      MINIMAL: appearance.profile === 'MINIMAL' ? appearance : getSavedSettingsForProfile('MINIMAL'),
      PROFESSIONAL:
        appearance.profile === 'PROFESSIONAL'
          ? appearance
          : getSavedSettingsForProfile('PROFESSIONAL'),
      ADVANCED:
        appearance.profile === 'ADVANCED' ? appearance : getSavedSettingsForProfile('ADVANCED'),
      COMFORTABLE:
        appearance.profile === 'COMFORTABLE'
          ? appearance
          : getSavedSettingsForProfile('COMFORTABLE'),
    });
  }, [
    isOpen,
    initialTab,
    themeMode,
    preset,
    fontScaleMode,
    appearance,
    examMode,
    effectiveUpsc.targetYear,
    effectiveUpsc.preferredPaper,
    getSavedSettingsForProfile,
  ]);

  useEffect(() => {
    if (!isOpen || typeof window === 'undefined') return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        onClose();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [isOpen, onClose]);

  const systemDark = useMemo(() => {
    if (typeof window !== 'undefined' && window.matchMedia) {
      return window.matchMedia('(prefers-color-scheme: dark)').matches;
    }
    return false;
  }, []);

  const draftIsDark =
    draftThemeMode === 'DARK' || (draftThemeMode === 'SYSTEM' && systemDark);
  const previewPalette = useMemo(
    () => resolvePalette(draftPreset, draftIsDark),
    [draftPreset, draftIsDark]
  );
  const previewTokens = useMemo(
    () => resolveDesignTokens(draftAppearance),
    [draftAppearance]
  );
  const previewFontMeta = useMemo(
    () =>
      FONT_CHOICE_OPTIONS.find((f) => f.id === draftAppearance.fontChoice) ??
      FONT_CHOICE_OPTIONS[0],
    [draftAppearance.fontChoice]
  );
  const previewScaleRatio = useMemo(() => {
    if (draftFontScaleMode === 'FOLLOW_SYSTEM') {
      return Math.min(1.5, Math.max(0.8, browserBaselinePx / 16));
    }
    return FONT_SCALE_OPTIONS.find((o) => o.mode === draftFontScaleMode)?.multiplier ?? 1.0;
  }, [draftFontScaleMode, browserBaselinePx]);

  const filteredPresets = useMemo(() => {
    if (selectedCategory === 'ALL') return PRESET_METADATA;
    return PRESET_METADATA.filter((item) => item.category === selectedCategory);
  }, [selectedCategory]);

  const activeProfileMeta = useMemo(
    () => APPEARANCE_PROFILES.find((p) => p.id === draftAppearance.profile) ?? APPEARANCE_PROFILES[0],
    [draftAppearance.profile]
  );

  const activePresetMeta = useMemo(
    () => PRESET_METADATA.find((p) => p.id === draftPreset) ?? PRESET_METADATA[0],
    [draftPreset]
  );

  if (!isOpen) return null;

  const updateDraftAppearance = (patch: Partial<AppearanceSettings>) => {
    setDraftAppearance((prev) => {
      const next = { ...prev, ...patch };
      setDraftSnapshots((snaps) => ({ ...snaps, [next.profile]: next }));
      return next;
    });
  };

  const switchDraftProfile = (profile: AppearanceProfile) => {
    setDraftSnapshots((snaps) => {
      const updated = { ...snaps, [draftAppearance.profile]: draftAppearance };
      const target = updated[profile] ?? resolveAppearanceDefaults(profile);
      setDraftAppearance(target);
      return updated;
    });
  };

  const resetCurrentDraftProfile = () => {
    const defaults = resolveAppearanceDefaults(draftAppearance.profile);
    setDraftAppearance(defaults);
    setDraftSnapshots((snaps) => ({ ...snaps, [defaults.profile]: defaults }));
  };

  const handleApply = () => {
    applyStudioSelection({
      themeMode: draftThemeMode,
      preset: draftPreset,
      appearance: draftAppearance,
      fontScaleMode: draftFontScaleMode,
      profileSnapshots: draftSnapshots,
    });
    if (
      onSaveWorkspaceModeSettings &&
      (draftExamMode !== examMode ||
        draftUpscYear !== effectiveUpsc.targetYear ||
        draftUpscPaper !== effectiveUpsc.preferredPaper)
    ) {
      onSaveWorkspaceModeSettings(draftExamMode, draftUpscYear, draftUpscPaper);
    }
    onClose();
  };

  const modes: { id: ThemeMode; label: string; icon: React.ReactNode }[] = [
    { id: 'SYSTEM', label: 'System', icon: <Monitor className="w-4 h-4" /> },
    { id: 'LIGHT', label: 'Light', icon: <Sun className="w-4 h-4" /> },
    { id: 'DARK', label: 'Dark', icon: <Moon className="w-4 h-4" /> },
  ];

  const accentFg = contrastOnHex(colors.teal);
  const previewPrimaryFg = contrastOnHex(previewPalette.primaryButtonBg);
  const previewNavLabel =
    NAV_LAYOUT_OPTIONS.find((n) => n.id === draftAppearance.navigationLayout)?.title ?? 'Adaptive';

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="appearance-studio-title"
        className="w-full max-w-xl max-h-[92dvh] flex flex-col shadow-2xl overflow-hidden"
        style={{
          backgroundColor: colors.surface,
          border: `1px solid ${colors.border}`,
          color: colors.ink,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div
          className="px-4 sm:px-5 py-3.5 flex items-center justify-between gap-2 flex-shrink-0"
          style={{ borderBottom: `1px solid ${colors.border}` }}
        >
          <div className="flex items-center gap-2.5 min-w-0">
            <div
              className="w-10 h-10 rounded-full flex items-center justify-center flex-shrink-0 border"
              style={{
                backgroundColor: colors.tealLight,
                color: colors.tealDark,
                borderColor: colors.borderLight,
              }}
            >
              <Palette className="w-4 h-4" />
            </div>
            <div className="min-w-0">
              <h3 id="appearance-studio-title" className="text-sm sm:text-base font-bold truncate" style={{ color: colors.inkBold }}>
                Appearance Studio
              </h3>
              <p className="text-[0.6875rem] truncate" style={{ color: colors.muted }}>
                {activeProfileMeta.title}
                {isAppearanceCustomized(draftAppearance) ? ' (Custom)' : ''} • {activePresetMeta.name} •{' '}
                {draftIsDark ? 'Dark' : 'Light'}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-1 flex-shrink-0">
            <button
              type="button"
              onClick={resetCurrentDraftProfile}
              className="min-h-[44px] px-2.5 rounded-lg text-xs font-semibold flex items-center gap-1 transition"
              style={{ color: colors.tealDark }}
              title="Restore active profile defaults"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              <span>Reset</span>
            </button>
            <button
              type="button"
              onClick={onClose}
              className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg transition"
              style={{ color: colors.muted }}
              aria-label="Close appearance settings"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* 2-Tab Switcher */}
        <div className="px-4 sm:px-5 pt-3 flex-shrink-0">
          <div
            role="tablist"
            aria-label="Appearance studio sections"
            className="grid grid-cols-2 gap-1 p-1"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            {(
              [
                { id: 'THEMES', label: 'Profiles & Theme' },
                { id: 'STYLE', label: 'Style & Layout' },
              ] as const
            ).map((tab) => {
              const selected = activeTab === tab.id;
              return (
                <button
                  key={tab.id}
                  type="button"
                  role="tab"
                  aria-selected={selected}
                  onClick={() => setActiveTab(tab.id)}
                  className="min-h-[44px] px-3 text-xs transition"
                  style={{
                    backgroundColor: selected ? colors.surface : 'transparent',
                    color: selected ? colors.inkBold : colors.inkMuted,
                    fontWeight: selected ? 700 : 500,
                    border: selected ? `1px solid ${colors.border}` : '1px solid transparent',
                    borderRadius: `${Math.max(6, tokens.controlRadiusPx - 2)}px`,
                  }}
                >
                  {tab.label}
                </button>
              );
            })}
          </div>
        </div>

        {/* Unified Scrollable Workspace Body (no nested vertical clip traps) */}
        <div className="p-4 sm:p-5 space-y-4 overflow-y-auto flex-1">
          {/* Live Studio Preview */}
          <div
            className="overflow-hidden border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              borderRadius: `${tokens.cardRadiusPx}px`,
            }}
          >
            <button
              type="button"
              aria-expanded={previewExpanded}
              onClick={() => setPreviewExpanded((prev) => !prev)}
              className="w-full min-h-[44px] px-3 py-2 flex items-center justify-between gap-2 text-left"
            >
              <div className="flex items-center gap-2 min-w-0">
                <Eye className="w-4 h-4 flex-shrink-0" style={{ color: colors.tealDark }} />
                <span className="text-xs font-bold truncate" style={{ color: colors.inkBold }}>
                  Live Studio Preview
                </span>
                <span
                  className="text-[0.625rem] font-medium px-1.5 py-0.5 border truncate"
                  style={{
                    backgroundColor: colors.surface,
                    color: colors.inkMuted,
                    borderColor: colors.border,
                    borderRadius: `${tokens.pillRadiusPx}px`,
                  }}
                >
                  {activeProfileMeta.title} • {previewTokens.density}
                </span>
              </div>
              {previewExpanded ? (
                <ChevronUp className="w-4 h-4 flex-shrink-0" style={{ color: colors.muted }} />
              ) : (
                <ChevronDown className="w-4 h-4 flex-shrink-0" style={{ color: colors.muted }} />
              )}
            </button>

            {previewExpanded && (
              <div
                className="mx-2.5 mb-2.5 p-2.5 space-y-2"
                style={{
                  backgroundColor: previewPalette.bg,
                  borderRadius: `${previewTokens.cardRadiusPx}px`,
                  fontFamily: previewFontMeta.cssFontFamily,
                  fontSize: `${Math.round(14 * previewScaleRatio * 10) / 10}px`,
                  lineHeight: previewTokens.distractionFreeReading ? 1.7 : 1.5,
                }}
              >
                <div className="flex items-center justify-between gap-2">
                  <span
                    className="text-[0.6875em] font-bold px-2 py-0.5"
                    style={{
                      backgroundColor: previewPalette.navyBanner,
                      color: previewPalette.navyBannerText,
                      borderRadius: `${previewTokens.pillRadiusPx}px`,
                    }}
                  >
                    ExamSet Studio
                  </span>
                  <span
                    className="text-[0.6875em] font-semibold px-2 py-0.5 border"
                    style={{
                      backgroundColor: previewPalette.tealLight,
                      color: previewPalette.tealDark,
                      borderColor: previewPalette.border,
                      borderRadius: `${previewTokens.pillRadiusPx}px`,
                    }}
                  >
                    {previewNavLabel}
                  </span>
                </div>

                <div
                  style={{
                    backgroundColor:
                      draftAppearance.cardStyle === 'TONAL'
                        ? previewPalette.surfaceVariant
                        : previewPalette.surface,
                    border:
                      previewTokens.cardBorderWidthPx > 0
                        ? `${previewTokens.cardBorderWidthPx}px solid ${previewPalette.border}`
                        : 'none',
                    boxShadow:
                      previewTokens.cardElevationLevel > 0 ? previewPalette.cardShadow : 'none',
                    borderRadius: `${previewTokens.cardRadiusPx}px`,
                    padding: `${Math.max(8, previewTokens.cardPaddingYPx - 2)}px ${Math.max(
                      10,
                      previewTokens.cardPaddingXPx - 2
                    )}px`,
                  }}
                >
                  <div className="flex items-center justify-between gap-2 mb-1">
                    <span
                      className="text-[0.75em] font-bold"
                      style={{ color: previewPalette.tealDark }}
                    >
                      Q1 • Constitutional Polity
                    </span>
                    <span
                      className="text-[0.65em] font-semibold px-1.5 py-0.5"
                      style={{
                        backgroundColor: previewPalette.badgeSuccessBg,
                        color: previewPalette.badgeSuccessText,
                        borderRadius: `${previewTokens.pillRadiusPx}px`,
                      }}
                    >
                      Active
                    </span>
                  </div>
                  <div
                    className="text-[0.92em] font-semibold mb-2"
                    style={{ color: previewPalette.inkBold }}
                  >
                    Which Article provides for the Finance Commission?
                  </div>
                  <div className="flex items-center gap-2">
                    <div
                      className="flex-1 flex items-center gap-1.5 px-2.5 py-1.5 border text-[0.78em] font-semibold truncate"
                      style={{
                        backgroundColor: previewPalette.tealLight,
                        borderColor: previewPalette.teal,
                        color: previewPalette.inkBold,
                        borderRadius: `${previewTokens.controlRadiusPx}px`,
                      }}
                    >
                      <CheckCircle2 className="w-3.5 h-3.5 flex-shrink-0" style={{ color: previewPalette.tealDark }} />
                      <span className="truncate">B. Article 280</span>
                    </div>
                    <span
                      className="px-3 py-1.5 text-[0.78em] font-bold flex-shrink-0"
                      style={{
                        backgroundColor: previewPalette.primaryButtonBg,
                        color: previewPrimaryFg,
                        borderRadius: `${previewTokens.controlRadiusPx}px`,
                      }}
                    >
                      Resume
                    </span>
                  </div>
                </div>
              </div>
            )}
          </div>

          {activeTab === 'THEMES' ? (
            <>
              {/* 0. Workspace Exam Mode Switcher */}
              {onSaveWorkspaceModeSettings && (
                <div
                  className="p-3.5 space-y-2.5 border"
                  style={{
                    backgroundColor:
                      draftExamMode === 'UPSC_CSE' ? colors.tealLight : colors.surfaceVariant,
                    borderColor: draftExamMode === 'UPSC_CSE' ? colors.teal : colors.border,
                    borderRadius: `${tokens.cardRadiusPx}px`,
                  }}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span
                      className="text-[0.6875rem] font-bold uppercase tracking-wider"
                      style={{ color: colors.inkBold }}
                    >
                      Workspace Mode
                    </span>
                    <span
                      className="text-[0.65rem] font-semibold px-2 py-0.5 border"
                      style={{
                        backgroundColor: colors.surface,
                        color: draftExamMode === 'UPSC_CSE' ? colors.tealDark : colors.inkMuted,
                        borderColor: colors.border,
                        borderRadius: `${tokens.pillRadiusPx}px`,
                      }}
                    >
                      {draftExamMode === 'UPSC_CSE' ? `UPSC Prelims ${draftUpscYear}` : 'Standard'}
                    </span>
                  </div>
                  <div className="grid grid-cols-2 gap-1.5">
                    {(
                      [
                        {
                          id: 'STANDARD' as const,
                          title: 'Standard ExamSet',
                          sub: 'Clean general workspace',
                        },
                        {
                          id: 'UPSC_CSE' as const,
                          title: 'UPSC CSE Mode',
                          sub: 'Prelims GS I & CSAT II',
                        },
                      ]
                    ).map((opt) => {
                      const active = draftExamMode === opt.id;
                      return (
                        <button
                          key={opt.id}
                          type="button"
                          aria-pressed={active}
                          onClick={() => setDraftExamMode(opt.id)}
                          className="min-h-[48px] px-3 py-2 text-left border transition flex flex-col justify-center"
                          style={{
                            backgroundColor: active ? colors.teal : colors.surface,
                            color: active ? accentFg : colors.inkBold,
                            borderColor: active ? colors.teal : colors.border,
                            borderRadius: `${tokens.controlRadiusPx}px`,
                          }}
                        >
                          <span className="text-xs font-bold leading-tight">{opt.title}</span>
                          <span
                            className="text-[0.625rem] leading-tight mt-0.5"
                            style={{ color: active ? accentFg : colors.inkMuted, opacity: 0.9 }}
                          >
                            {opt.sub}
                          </span>
                        </button>
                      );
                    })}
                  </div>

                  {draftExamMode === 'UPSC_CSE' && (
                    <div className="space-y-2 pt-1">
                      <div className="space-y-1">
                        <span className="text-[0.625rem] font-bold uppercase tracking-wider" style={{ color: colors.inkMuted }}>
                          Prelims Target Year
                        </span>
                        <div className="es-scroll-row gap-1.5 pb-0.5">
                          {[2025, 2026, 2027, 2028, 2029, 2030].map((yr) => {
                            const selected = draftUpscYear === yr;
                            return (
                              <button
                                key={yr}
                                type="button"
                                aria-pressed={selected}
                                onClick={() => setDraftUpscYear(yr)}
                                className="min-h-[40px] px-3 py-1 text-xs font-bold tabular-nums border"
                                style={{
                                  backgroundColor: selected ? colors.teal : colors.surface,
                                  color: selected ? accentFg : colors.inkBold,
                                  borderColor: selected ? colors.teal : colors.border,
                                  borderRadius: `${tokens.pillRadiusPx}px`,
                                }}
                              >
                                {yr}
                              </button>
                            );
                          })}
                        </div>
                      </div>
                      <div className="space-y-1">
                        <span className="text-[0.625rem] font-bold uppercase tracking-wider" style={{ color: colors.inkMuted }}>
                          Preferred Prelims Paper
                        </span>
                        <div className="grid grid-cols-2 gap-1.5">
                          {(
                            [
                              { id: 'GS_PAPER_I' as const, label: 'GS Paper I (+2, −2/3)' },
                              { id: 'CSAT_PAPER_II' as const, label: 'CSAT II (+2.5, −5/6)' },
                            ]
                          ).map((p) => {
                            const selected = draftUpscPaper === p.id;
                            return (
                              <button
                                key={p.id}
                                type="button"
                                aria-pressed={selected}
                                onClick={() => setDraftUpscPaper(p.id)}
                                className="min-h-[40px] px-2.5 py-1.5 text-[0.7rem] font-bold border text-center"
                                style={{
                                  backgroundColor: selected ? colors.navyBanner : colors.surface,
                                  color: selected ? colors.navyBannerText : colors.inkBold,
                                  borderColor: selected ? colors.navyBanner : colors.border,
                                  borderRadius: `${tokens.controlRadiusPx}px`,
                                }}
                              >
                                {p.label}
                              </button>
                            );
                          })}
                        </div>
                      </div>
                    </div>
                  )}
                </div>
              )}

              {/* 1. Interface Profiles */}
              <div className="space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <span
                    className="text-[0.6875rem] font-bold uppercase tracking-wider"
                    style={{ color: colors.muted }}
                  >
                    Interface Profile
                  </span>
                  <span className="text-[0.6875rem] truncate" style={{ color: colors.inkMuted }}>
                    {activeProfileMeta.subtitle}
                  </span>
                </div>
                <div className="es-scroll-row gap-2 pb-1">
                  {APPEARANCE_PROFILES.map((prof) => {
                    const selected = draftAppearance.profile === prof.id;
                    const snap = draftSnapshots[prof.id] ?? resolveAppearanceDefaults(prof.id);
                    const badge = isAppearanceCustomized(snap)
                      ? 'Custom'
                      : prof.id === 'MINIMAL'
                      ? 'Default'
                      : 'Preset';
                    return (
                      <button
                        key={prof.id}
                        type="button"
                        aria-pressed={selected}
                        onClick={() => switchDraftProfile(prof.id)}
                        className="min-h-[48px] px-3.5 py-2 text-left transition flex flex-col justify-center"
                        style={{
                          backgroundColor: selected ? colors.teal : colors.surfaceVariant,
                          color: selected ? accentFg : colors.inkBold,
                          border: `1px solid ${selected ? colors.teal : colors.border}`,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                      >
                        <span className="text-xs font-bold whitespace-nowrap">{prof.title}</span>
                        <span
                          className="text-[0.625rem] whitespace-nowrap"
                          style={{ color: selected ? accentFg : colors.inkMuted, opacity: 0.88 }}
                        >
                          {badge}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* 2. Theme Mode */}
              <div className="space-y-2">
                <span
                  className="block text-[0.6875rem] font-bold uppercase tracking-wider"
                  style={{ color: colors.muted }}
                >
                  Theme Mode ({draftIsDark ? 'Dark' : 'Light'})
                </span>
                <div
                  className="es-adaptive-cols-3 p-1"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  {modes.map((m) => {
                    const active = draftThemeMode === m.id;
                    return (
                      <button
                        key={m.id}
                        type="button"
                        aria-pressed={active}
                        onClick={() => setDraftThemeMode(m.id)}
                        className="flex items-center justify-center gap-1.5 py-2 px-3 min-h-[44px] text-xs transition"
                        style={{
                          backgroundColor: active ? colors.surface : 'transparent',
                          color: active ? colors.inkBold : colors.inkMuted,
                          fontWeight: active ? 700 : 500,
                          border: active ? `1px solid ${colors.border}` : '1px solid transparent',
                          borderRadius: `${Math.max(6, tokens.controlRadiusPx - 2)}px`,
                        }}
                      >
                        <span style={{ color: active ? colors.teal : colors.inkMuted }}>{m.icon}</span>
                        <span>{m.label}</span>
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* 3. Category Filter + Color Palettes */}
              <div className="space-y-2.5 pt-2" style={{ borderTop: `1px solid ${colors.borderLight}` }}>
                <div className="flex items-center justify-between">
                  <span
                    className="text-[0.6875rem] font-bold uppercase tracking-wider"
                    style={{ color: colors.muted }}
                  >
                    Color Palettes ({filteredPresets.length})
                  </span>
                  <span className="text-[0.6875rem]" style={{ color: colors.muted }}>
                    Previewed live above
                  </span>
                </div>

                <div className="es-scroll-row gap-2 pb-1">
                  {THEME_CATEGORY_OPTIONS.map((cat) => {
                    const selected = selectedCategory === cat.id;
                    return (
                      <button
                        key={cat.id}
                        type="button"
                        aria-pressed={selected}
                        onClick={() => setSelectedCategory(cat.id)}
                        className="min-h-[44px] px-3 py-1.5 text-xs whitespace-nowrap transition"
                        style={{
                          backgroundColor: selected ? colors.teal : colors.surfaceVariant,
                          color: selected ? accentFg : colors.ink,
                          fontWeight: selected ? 700 : 500,
                          border: `1px solid ${selected ? colors.teal : colors.border}`,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                        }}
                      >
                        {cat.label}
                      </button>
                    );
                  })}
                </div>

                <div className="space-y-2">
                  {filteredPresets.map((item) => {
                    const selected = draftPreset === item.id;
                    const preview = resolvePalette(item.id, draftIsDark);
                    const barColors = [preview.bg, preview.surface, preview.teal, preview.navyBanner];
                    return (
                      <button
                        key={item.id}
                        type="button"
                        aria-pressed={selected}
                        onClick={() => setDraftPreset(item.id)}
                        className="w-full flex items-center justify-between gap-3 p-3 min-h-[56px] text-left transition"
                        style={{
                          ...resolveCardSurfaceCss(colors, tokens, {
                            selected,
                            highlightColor: selected ? colors.teal : undefined,
                          }),
                          transitionDuration: `${tokens.motionMs(160)}ms`,
                        }}
                      >
                        <div className="flex items-center gap-3 min-w-0 flex-1">
                          <div
                            className="flex overflow-hidden shrink-0 border"
                            style={{
                              borderColor: colors.border,
                              borderRadius: `${tokens.pillRadiusPx}px`,
                            }}
                          >
                            {barColors.map((hex, idx) => (
                              <span
                                key={idx}
                                className="w-3 h-7 block"
                                style={{ backgroundColor: hex }}
                              />
                            ))}
                          </div>
                          <div className="min-w-0 flex-1">
                            <div className="flex items-center gap-1.5 flex-wrap">
                              <span
                                className="text-xs font-bold"
                                style={{ color: selected ? colors.inkBold : colors.ink }}
                              >
                                {item.name}
                              </span>
                              {item.styleTag && (
                                <span
                                  className="text-[0.625rem] font-semibold px-1.5 py-0.5 border"
                                  style={{
                                    backgroundColor:
                                      item.id === 'MINIMAL' || item.id === 'EYE_COMFORT'
                                        ? colors.tealLight
                                        : colors.surface,
                                    color:
                                      item.id === 'MINIMAL' || item.id === 'EYE_COMFORT'
                                        ? colors.tealDark
                                        : colors.inkMuted,
                                    borderColor: colors.border,
                                    borderRadius: `${Math.max(4, tokens.pillRadiusPx - 2)}px`,
                                  }}
                                >
                                  {item.styleTag}
                                </span>
                              )}
                            </div>
                            <div className="text-[0.6875rem] leading-snug mt-0.5" style={{ color: colors.muted }}>
                              {item.subtitle}
                            </div>
                          </div>
                        </div>

                        {selected && (
                          <div
                            className="w-6 h-6 rounded-full flex items-center justify-center flex-shrink-0"
                            style={{ backgroundColor: colors.teal, color: accentFg }}
                          >
                            <Check className="w-3.5 h-3.5" />
                          </div>
                        )}
                      </button>
                    );
                  })}
                </div>
              </div>
            </>
          ) : (
            <div className="space-y-4">
              {/* Typeface */}
              <div className="space-y-1.5">
                <span
                  className="block text-[0.6875rem] font-bold uppercase tracking-wider"
                  style={{ color: colors.muted }}
                >
                  Typeface (Default: Inter)
                </span>
                <div className="es-scroll-row gap-2 pb-1">
                  {FONT_CHOICE_OPTIONS.map((opt) => {
                    const selected = draftAppearance.fontChoice === opt.id;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        aria-pressed={selected}
                        onClick={() => updateDraftAppearance({ fontChoice: opt.id })}
                        title={opt.subtitle}
                        className="min-h-[44px] px-3 py-2 text-xs whitespace-nowrap transition"
                        style={{
                          backgroundColor: selected ? colors.teal : colors.surfaceVariant,
                          color: selected ? accentFg : colors.inkBold,
                          fontWeight: selected ? 700 : 500,
                          border: `1px solid ${selected ? colors.teal : colors.border}`,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                          fontFamily: opt.cssFontFamily,
                        }}
                      >
                        {opt.title}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Text Scale */}
              <div className="space-y-1.5">
                <span
                  className="block text-[0.6875rem] font-bold uppercase tracking-wider"
                  style={{ color: colors.muted }}
                >
                  Text Scaling &amp; Accessibility
                </span>
                <div className="es-scroll-row gap-2 pb-1">
                  {FONT_SCALE_OPTIONS.map((opt) => {
                    const selected = draftFontScaleMode === opt.mode;
                    const shortLabel = opt.label.split(' (')[0];
                    return (
                      <button
                        key={opt.mode}
                        type="button"
                        aria-pressed={selected}
                        onClick={() => setDraftFontScaleMode(opt.mode)}
                        title={opt.description}
                        className="min-h-[44px] px-3 py-2 text-xs whitespace-nowrap transition"
                        style={{
                          backgroundColor: selected ? colors.teal : colors.surfaceVariant,
                          color: selected ? accentFg : colors.inkBold,
                          fontWeight: selected ? 700 : 500,
                          border: `1px solid ${selected ? colors.teal : colors.border}`,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                        }}
                      >
                        {shortLabel}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Content Density */}
              <div className="space-y-1.5">
                <span
                  className="block text-[0.6875rem] font-bold uppercase tracking-wider"
                  style={{ color: colors.muted }}
                >
                  Content Density
                </span>
                <div className="es-scroll-row gap-2 pb-1">
                  {DENSITY_OPTIONS.map((opt) => {
                    const selected = draftAppearance.density === opt.id;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        aria-pressed={selected}
                        onClick={() => updateDraftAppearance({ density: opt.id })}
                        className="min-h-[44px] px-3 py-2 text-xs whitespace-nowrap transition"
                        style={{
                          backgroundColor: selected ? colors.teal : colors.surfaceVariant,
                          color: selected ? accentFg : colors.inkBold,
                          fontWeight: selected ? 700 : 500,
                          border: `1px solid ${selected ? colors.teal : colors.border}`,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                        }}
                      >
                        {opt.title}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Card Surface Style */}
              <div className="space-y-1.5">
                <span
                  className="block text-[0.6875rem] font-bold uppercase tracking-wider"
                  style={{ color: colors.muted }}
                >
                  Card Surface Style
                </span>
                <div className="es-scroll-row gap-2 pb-1">
                  {CARD_STYLE_OPTIONS.map((opt) => {
                    const selected = draftAppearance.cardStyle === opt.id;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        aria-pressed={selected}
                        onClick={() => updateDraftAppearance({ cardStyle: opt.id })}
                        className="min-h-[44px] px-3 py-2 text-xs whitespace-nowrap transition"
                        style={{
                          backgroundColor: selected ? colors.teal : colors.surfaceVariant,
                          color: selected ? accentFg : colors.inkBold,
                          fontWeight: selected ? 700 : 500,
                          border: `1px solid ${selected ? colors.teal : colors.border}`,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                        }}
                      >
                        {opt.title}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Corner Radius */}
              <div className="space-y-1.5">
                <span
                  className="block text-[0.6875rem] font-bold uppercase tracking-wider"
                  style={{ color: colors.muted }}
                >
                  Corner Radius
                </span>
                <div className="es-scroll-row gap-2 pb-1">
                  {CORNER_RADIUS_OPTIONS.map((opt) => {
                    const selected = draftAppearance.cornerRadius === opt.id;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        aria-pressed={selected}
                        onClick={() => updateDraftAppearance({ cornerRadius: opt.id })}
                        className="min-h-[44px] px-3 py-2 text-xs whitespace-nowrap transition"
                        style={{
                          backgroundColor: selected ? colors.teal : colors.surfaceVariant,
                          color: selected ? accentFg : colors.inkBold,
                          fontWeight: selected ? 700 : 500,
                          border: `1px solid ${selected ? colors.teal : colors.border}`,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                        }}
                      >
                        {opt.title}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Navigation Layout */}
              <div className="space-y-1.5">
                <span
                  className="block text-[0.6875rem] font-bold uppercase tracking-wider"
                  style={{ color: colors.muted }}
                >
                  Navigation Layout
                </span>
                <div className="es-scroll-row gap-2 pb-1">
                  {NAV_LAYOUT_OPTIONS.map((opt) => {
                    const selected = draftAppearance.navigationLayout === opt.id;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        aria-pressed={selected}
                        onClick={() => updateDraftAppearance({ navigationLayout: opt.id })}
                        title={opt.subtitle}
                        className="min-h-[44px] px-3 py-2 text-xs whitespace-nowrap transition"
                        style={{
                          backgroundColor: selected ? colors.teal : colors.surfaceVariant,
                          color: selected ? accentFg : colors.inkBold,
                          fontWeight: selected ? 700 : 500,
                          border: `1px solid ${selected ? colors.teal : colors.border}`,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                        }}
                      >
                        {opt.title}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Animation Intensity */}
              <div className="space-y-1.5">
                <span
                  className="block text-[0.6875rem] font-bold uppercase tracking-wider"
                  style={{ color: colors.muted }}
                >
                  Animation Intensity
                </span>
                <div className="es-scroll-row gap-2 pb-1">
                  {ANIMATION_INTENSITY_OPTIONS.map((opt) => {
                    const selected = draftAppearance.animationIntensity === opt.id;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        aria-pressed={selected}
                        onClick={() => updateDraftAppearance({ animationIntensity: opt.id })}
                        className="min-h-[44px] px-3 py-2 text-xs whitespace-nowrap transition"
                        style={{
                          backgroundColor: selected ? colors.teal : colors.surfaceVariant,
                          color: selected ? accentFg : colors.inkBold,
                          fontWeight: selected ? 700 : 500,
                          border: `1px solid ${selected ? colors.teal : colors.border}`,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                        }}
                      >
                        {opt.title}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Distraction-Free Reading Toggle */}
              <button
                type="button"
                role="switch"
                aria-checked={draftAppearance.distractionFreeReading}
                onClick={() =>
                  updateDraftAppearance({
                    distractionFreeReading: !draftAppearance.distractionFreeReading,
                  })
                }
                className="w-full min-h-[48px] flex items-center justify-between gap-3 px-3.5 py-3 text-left transition"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  border: `1px solid ${draftAppearance.distractionFreeReading ? colors.teal : colors.border}`,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <div className="min-w-0">
                  <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
                    Distraction-Free Reading
                  </div>
                  <div className="text-[0.6875rem] leading-snug" style={{ color: colors.muted }}>
                    Generous line spacing &amp; calm study chrome across tests and notes
                  </div>
                </div>
                <span
                  className="px-2.5 py-1 text-[0.6875rem] font-bold flex-shrink-0"
                  style={{
                    backgroundColor: draftAppearance.distractionFreeReading ? colors.teal : colors.surface,
                    color: draftAppearance.distractionFreeReading ? accentFg : colors.muted,
                    border: `1px solid ${draftAppearance.distractionFreeReading ? colors.teal : colors.border}`,
                    borderRadius: `${tokens.pillRadiusPx}px`,
                  }}
                >
                  {draftAppearance.distractionFreeReading ? 'On' : 'Off'}
                </span>
              </button>
            </div>
          )}
        </div>

        {/* Footer: Cancel + Apply */}
        <div
          className="px-4 sm:px-5 py-3 flex items-center justify-end gap-2.5 flex-shrink-0"
          style={{ borderTop: `1px solid ${colors.border}`, backgroundColor: colors.surfaceVariant }}
        >
          <button
            type="button"
            onClick={onClose}
            className="flex-1 sm:flex-none px-5 py-2.5 min-h-[48px] text-xs font-semibold border"
            style={{
              backgroundColor: colors.surface,
              color: colors.inkBold,
              borderColor: colors.border,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={handleApply}
            className="flex-1 sm:flex-none px-6 py-2.5 min-h-[48px] text-xs font-bold"
            style={{
              backgroundColor: colors.primaryButtonBg,
              color: colors.primaryButtonText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Apply
          </button>
        </div>
      </div>
    </div>
  );
};

export default ThemePaletteModal;
