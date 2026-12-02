import React, { useMemo, useState } from 'react';
import {
  Check,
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
  CARD_STYLE_OPTIONS,
  contrastOnHex,
  CORNER_RADIUS_OPTIONS,
  DENSITY_OPTIONS,
  FONT_CHOICE_OPTIONS,
  FONT_SCALE_OPTIONS,
  NAV_LAYOUT_OPTIONS,
  PRESET_METADATA,
  resolvePalette,
  THEME_CATEGORY_OPTIONS,
  type ThemeCategory,
  type ThemeMode,
} from '../theme/colors';
import { useTheme } from '../theme/ThemeProvider';

interface ThemePaletteModalProps {
  isOpen: boolean;
  onClose: () => void;
}

export const ThemePaletteModal: React.FC<ThemePaletteModalProps> = ({ isOpen, onClose }) => {
  const {
    themeMode,
    setThemeMode,
    preset,
    setPreset,
    fontScaleMode,
    setFontScaleMode,
    colors,
    isDark,
    appearance,
    tokens,
    applyProfile,
    resetAppearance,
    setFontChoice,
    setContentDensity,
    setCardStyle,
    setCornerRadius,
    setNavigationLayout,
    setAnimationIntensity,
    setDistractionFreeReading,
  } = useTheme();

  const [activeTab, setActiveTab] = useState<'THEMES' | 'STYLE'>('THEMES');
  const [selectedCategory, setSelectedCategory] = useState<ThemeCategory>('ALL');

  const filteredPresets = useMemo(() => {
    if (selectedCategory === 'ALL') return PRESET_METADATA;
    return PRESET_METADATA.filter((item) => item.category === selectedCategory);
  }, [selectedCategory]);

  const activeProfileMeta = useMemo(
    () => APPEARANCE_PROFILES.find((p) => p.id === appearance.profile) ?? APPEARANCE_PROFILES[0],
    [appearance.profile]
  );

  const activePresetMeta = useMemo(
    () => PRESET_METADATA.find((p) => p.id === preset) ?? PRESET_METADATA[0],
    [preset]
  );

  if (!isOpen) return null;

  const modes: { id: ThemeMode; label: string; icon: React.ReactNode }[] = [
    { id: 'SYSTEM', label: 'System', icon: <Monitor className="w-4 h-4" /> },
    { id: 'LIGHT', label: 'Light', icon: <Sun className="w-4 h-4" /> },
    { id: 'DARK', label: 'Dark', icon: <Moon className="w-4 h-4" /> },
  ];

  const accentFg = contrastOnHex(colors.teal);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
      onClick={onClose}
    >
      <div
        className="w-full max-w-xl max-h-[90dvh] flex flex-col shadow-2xl overflow-hidden"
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
              <h3 className="text-sm sm:text-base font-bold truncate" style={{ color: colors.inkBold }}>
                Appearance &amp; Studio
              </h3>
              <p className="text-[0.6875rem] truncate" style={{ color: colors.muted }}>
                {activeProfileMeta.title} • {activePresetMeta.name} • {isDark ? 'Dark' : 'Light'}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-1 flex-shrink-0">
            <button
              type="button"
              onClick={resetAppearance}
              className="min-h-[44px] px-2.5 rounded-lg text-xs font-semibold flex items-center gap-1 transition"
              style={{ color: colors.tealDark }}
              title="Reset to Minimal Default"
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

        {/* Scrollable Body */}
        <div className="p-4 sm:p-5 space-y-4 overflow-y-auto flex-1">
          {activeTab === 'THEMES' ? (
            <>
              {/* 1. Appearance Profiles */}
              <div className="space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <span
                    className="text-[0.6875rem] font-bold uppercase tracking-wider"
                    style={{ color: colors.muted }}
                  >
                    Appearance Profile
                  </span>
                  <span className="text-[0.6875rem] truncate" style={{ color: colors.inkMuted }}>
                    {activeProfileMeta.subtitle}
                  </span>
                </div>
                <div className="es-scroll-row gap-2 pb-1">
                  {APPEARANCE_PROFILES.map((prof) => {
                    const selected = appearance.profile === prof.id;
                    return (
                      <button
                        key={prof.id}
                        type="button"
                        onClick={() => applyProfile(prof.id)}
                        className="min-h-[48px] px-3.5 py-2 text-left transition flex flex-col justify-center"
                        style={{
                          backgroundColor: selected ? colors.teal : colors.surfaceVariant,
                          color: selected ? accentFg : colors.inkBold,
                          border: `1px solid ${selected ? colors.teal : colors.border}`,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                      >
                        <span className="text-xs font-bold whitespace-nowrap">{prof.title}</span>
                        {prof.id === 'MINIMAL' && (
                          <span
                            className="text-[0.625rem] whitespace-nowrap"
                            style={{ color: selected ? accentFg : colors.inkMuted, opacity: 0.85 }}
                          >
                            Default
                          </span>
                        )}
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
                  Theme Mode ({isDark ? 'Dark Active' : 'Light Active'})
                </span>
                <div
                  className="grid grid-cols-3 gap-1.5 p-1"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  {modes.map((m) => {
                    const active = themeMode === m.id;
                    return (
                      <button
                        key={m.id}
                        type="button"
                        onClick={() => setThemeMode(m.id)}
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

              {/* 3. Category Filter + 13 Color Themes */}
              <div className="space-y-2.5 pt-2" style={{ borderTop: `1px solid ${colors.borderLight}` }}>
                <div className="flex items-center justify-between">
                  <span
                    className="text-[0.6875rem] font-bold uppercase tracking-wider"
                    style={{ color: colors.muted }}
                  >
                    Color Themes ({filteredPresets.length})
                  </span>
                  <span className="text-[0.6875rem]" style={{ color: colors.muted }}>
                    Applies instantly
                  </span>
                </div>

                <div className="es-scroll-row gap-2 pb-1">
                  {THEME_CATEGORY_OPTIONS.map((cat) => {
                    const selected = selectedCategory === cat.id;
                    return (
                      <button
                        key={cat.id}
                        type="button"
                        onClick={() => setSelectedCategory(cat.id)}
                        className="min-h-[40px] px-3 py-1.5 text-xs whitespace-nowrap transition"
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

                <div className="space-y-2 max-h-[300px] overflow-y-auto pr-0.5">
                  {filteredPresets.map((item) => {
                    const selected = preset === item.id;
                    const preview = resolvePalette(item.id, isDark);
                    const barColors = [preview.bg, preview.surface, preview.teal, preview.navyBanner];
                    return (
                      <button
                        key={item.id}
                        type="button"
                        onClick={() => setPreset(item.id)}
                        className="w-full flex items-center justify-between gap-3 p-3 min-h-[56px] text-left transition"
                        style={{
                          backgroundColor: selected ? colors.tealLight : colors.surfaceVariant,
                          border: `${selected ? 1.5 : 1}px solid ${selected ? colors.teal : colors.border}`,
                          borderRadius: `${tokens.cardRadiusPx}px`,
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
                <div className="flex flex-wrap gap-2">
                  {FONT_CHOICE_OPTIONS.map((opt) => {
                    const selected = appearance.fontChoice === opt.id;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        onClick={() => setFontChoice(opt.id)}
                        title={opt.subtitle}
                        className="min-h-[44px] px-3 py-2 text-xs transition"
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
                  Text Scale
                </span>
                <div className="es-scroll-row gap-2 pb-1">
                  {FONT_SCALE_OPTIONS.map((opt) => {
                    const selected = fontScaleMode === opt.mode;
                    const shortLabel = opt.label.split(' (')[0];
                    return (
                      <button
                        key={opt.mode}
                        type="button"
                        onClick={() => setFontScaleMode(opt.mode)}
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
                <div className="grid grid-cols-3 gap-2">
                  {DENSITY_OPTIONS.map((opt) => {
                    const selected = appearance.density === opt.id;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        onClick={() => setContentDensity(opt.id)}
                        className="min-h-[44px] px-3 py-2 text-xs transition"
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
                    const selected = appearance.cardStyle === opt.id;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        onClick={() => setCardStyle(opt.id)}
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
                    const selected = appearance.cornerRadius === opt.id;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        onClick={() => setCornerRadius(opt.id)}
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
                    const selected = appearance.navigationLayout === opt.id;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        onClick={() => setNavigationLayout(opt.id)}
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
                    const selected = appearance.animationIntensity === opt.id;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        onClick={() => setAnimationIntensity(opt.id)}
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
                aria-checked={appearance.distractionFreeReading}
                onClick={() => setDistractionFreeReading(!appearance.distractionFreeReading)}
                className="w-full flex items-center justify-between gap-3 px-3.5 py-3 text-left transition"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  border: `1px solid ${appearance.distractionFreeReading ? colors.teal : colors.border}`,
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
                    backgroundColor: appearance.distractionFreeReading ? colors.teal : colors.surface,
                    color: appearance.distractionFreeReading ? accentFg : colors.muted,
                    border: `1px solid ${appearance.distractionFreeReading ? colors.teal : colors.border}`,
                    borderRadius: `${tokens.pillRadiusPx}px`,
                  }}
                >
                  {appearance.distractionFreeReading ? 'On' : 'Off'}
                </span>
              </button>
            </div>
          )}
        </div>

        {/* Footer */}
        <div
          className="px-4 sm:px-5 py-3 flex justify-end flex-shrink-0"
          style={{ borderTop: `1px solid ${colors.border}`, backgroundColor: colors.surfaceVariant }}
        >
          <button
            type="button"
            onClick={onClose}
            className="w-full sm:w-auto px-6 py-2.5 min-h-[48px] text-xs font-bold"
            style={{
              backgroundColor: colors.primaryButtonBg,
              color: colors.primaryButtonText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
};

export default ThemePaletteModal;
