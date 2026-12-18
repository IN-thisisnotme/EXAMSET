import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import {
  ALL_COLOR_SCHEME_PRESETS,
  type AdaptiveWebMetrics,
  type AnimationIntensity,
  type AppFontChoice,
  type AppFontScaleMode,
  type AppearanceProfile,
  type AppearanceSettings,
  type CardSurfaceStyle,
  type ColorSchemePreset,
  type ContentDensity,
  type CornerRadiusPreset,
  type DesignTokens,
  type ExamColorPalette,
  FONT_CHOICE_OPTIONS,
  FONT_SCALE_OPTIONS,
  isAppearanceCustomized,
  type NavigationLayoutPreference,
  resolveAdaptiveWebMetrics,
  resolveAppearanceDefaults,
  resolveDesignTokens,
  resolvePalette,
  sanitizeAppearance,
  sanitizeProfileOverrides,
  type ThemeMode,
} from './colors';
import { PDF_READER_CHARCOAL_PALETTE } from './pdfReaderTheme';

export { isAppearanceCustomized, sanitizeAppearance, sanitizeProfileOverrides };

interface ThemeContextValue {
  themeMode: ThemeMode;
  setThemeMode: (mode: ThemeMode) => void;
  preset: ColorSchemePreset;
  setPreset: (preset: ColorSchemePreset) => void;
  fontScaleMode: AppFontScaleMode;
  setFontScaleMode: (mode: AppFontScaleMode) => void;
  fontScale: number;
  browserBaselinePx: number;
  effectiveRootPx: number;
  isDark: boolean;
  colors: ExamColorPalette;
  appearance: AppearanceSettings;
  tokens: DesignTokens;
  adaptiveMetrics: AdaptiveWebMetrics;
  customizedProfiles: AppearanceProfile[];
  profileOverrides: Partial<Record<AppearanceProfile, AppearanceSettings>>;
  getSavedSettingsForProfile: (profile: AppearanceProfile) => AppearanceSettings;
  applyProfile: (profile: AppearanceProfile, resetToDefaults?: boolean) => void;
  updateAppearance: (updater: Partial<AppearanceSettings>) => void;
  resetAppearance: () => void;
  resetProfileToDefaults: (profile: AppearanceProfile) => void;
  applyStudioSelection: (selection: {
    themeMode: ThemeMode;
    preset: ColorSchemePreset;
    appearance: AppearanceSettings;
    fontScaleMode: AppFontScaleMode;
    profileSnapshots?: Partial<Record<AppearanceProfile, AppearanceSettings>>;
  }) => void;
  restoreAppearanceState: (state: {
    themeMode: ThemeMode;
    preset: ColorSchemePreset;
    fontScaleMode: AppFontScaleMode;
    appearance?: AppearanceSettings;
    profileOverrides?: Partial<Record<AppearanceProfile, AppearanceSettings>>;
  }) => void;
  setFontChoice: (font: AppFontChoice) => void;
  setContentDensity: (density: ContentDensity) => void;
  setCardStyle: (cardStyle: CardSurfaceStyle) => void;
  setCornerRadius: (cornerRadius: CornerRadiusPreset) => void;
  setNavigationLayout: (navLayout: NavigationLayoutPreference) => void;
  setAnimationIntensity: (intensity: AnimationIntensity) => void;
  setDistractionFreeReading: (enabled: boolean) => void;
  /**
   * Scales consistently via root-relative rem units so Tailwind typography classes
   * and custom component font sizes stay in sync across browser, OS, and app scale modes
   * without double-multiplying.
   */
  scalePx: (basePx: number) => string;
  /** Numeric pixel equivalent under current active root font size. */
  rawScaledPx: (basePx: number) => number;
}

const THEME_MODE_KEY = 'examset_theme_mode_v2';
const COLOR_PRESET_KEY = 'examset_color_preset_v2';
const FONT_SCALE_KEY = 'examset_font_scale_v2';
const APPEARANCE_KEY = 'examset_appearance_v1';
const PROFILE_OVERRIDES_KEY = 'examset_profile_overrides_v1';

function loadProfileOverrides(): Partial<Record<AppearanceProfile, AppearanceSettings>> {
  try {
    const raw = localStorage.getItem(PROFILE_OVERRIDES_KEY);
    if (!raw) return {};
    return sanitizeProfileOverrides(JSON.parse(raw));
  } catch {
    return {};
  }
}

const ThemeContext = createContext<ThemeContextValue | null>(null);

function measureBrowserDefaultFontPx(): number {
  if (typeof window === 'undefined' || typeof document === 'undefined') return 16;
  try {
    const probe = document.createElement('div');
    probe.style.cssText = 'font-size: medium; position: absolute; visibility: hidden; pointer-events: none;';
    document.body?.appendChild(probe);
    const computed = window.getComputedStyle(probe).fontSize;
    document.body?.removeChild(probe);
    const parsed = parseFloat(computed);
    if (Number.isFinite(parsed) && parsed >= 10 && parsed <= 36) {
      return Math.round(parsed * 100) / 100;
    }
  } catch {
    // ignore DOM probe error
  }
  return 16;
}

function loadSavedAppearance(): AppearanceSettings {
  const fallback = resolveAppearanceDefaults('MINIMAL');
  try {
    const raw = localStorage.getItem(APPEARANCE_KEY);
    if (!raw) return fallback;
    const parsed = JSON.parse(raw) as Partial<AppearanceSettings> | null;
    if (!parsed || typeof parsed !== 'object') return fallback;
    const profile: AppearanceProfile =
      parsed.profile === 'MINIMAL' ||
      parsed.profile === 'PROFESSIONAL' ||
      parsed.profile === 'ADVANCED' ||
      parsed.profile === 'COMFORTABLE'
        ? parsed.profile
        : 'MINIMAL';
    const base = resolveAppearanceDefaults(profile);
    return {
      profile,
      fontChoice:
        parsed.fontChoice === 'INTER' ||
        parsed.fontChoice === 'PLUS_JAKARTA' ||
        parsed.fontChoice === 'SERIF' ||
        parsed.fontChoice === 'MONO' ||
        parsed.fontChoice === 'SYSTEM'
          ? parsed.fontChoice
          : base.fontChoice,
      density:
        parsed.density === 'COMPACT' ||
        parsed.density === 'BALANCED' ||
        parsed.density === 'COMFORTABLE'
          ? parsed.density
          : base.density,
      cardStyle:
        parsed.cardStyle === 'OUTLINED' ||
        parsed.cardStyle === 'ELEVATED' ||
        parsed.cardStyle === 'TONAL'
          ? parsed.cardStyle
          : base.cardStyle,
      cornerRadius:
        parsed.cornerRadius === 'SHARP' ||
        parsed.cornerRadius === 'BALANCED' ||
        parsed.cornerRadius === 'ROUNDED'
          ? parsed.cornerRadius
          : base.cornerRadius,
      navigationLayout:
        parsed.navigationLayout === 'AUTO' ||
        parsed.navigationLayout === 'BOTTOM_BAR' ||
        parsed.navigationLayout === 'NAVIGATION_RAIL'
          ? parsed.navigationLayout
          : base.navigationLayout,
      animationIntensity:
        parsed.animationIntensity === 'STANDARD' ||
        parsed.animationIntensity === 'SUBTLE' ||
        parsed.animationIntensity === 'REDUCED'
          ? parsed.animationIntensity
          : base.animationIntensity,
      distractionFreeReading:
        typeof parsed.distractionFreeReading === 'boolean'
          ? parsed.distractionFreeReading
          : base.distractionFreeReading,
    };
  } catch {
    return fallback;
  }
}

export const ThemeProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [themeMode, setThemeModeState] = useState<ThemeMode>(() => {
    try {
      const saved = localStorage.getItem(THEME_MODE_KEY) as ThemeMode | null;
      if (saved === 'LIGHT' || saved === 'DARK' || saved === 'SYSTEM') return saved;
    } catch {
      // ignore storage errors
    }
    return 'LIGHT';
  });

  const [preset, setPresetState] = useState<ColorSchemePreset>(() => {
    try {
      const saved = localStorage.getItem(COLOR_PRESET_KEY) as ColorSchemePreset | null;
      if (saved && ALL_COLOR_SCHEME_PRESETS.includes(saved)) {
        return saved;
      }
    } catch {
      // ignore
    }
    return 'MINIMAL';
  });

  const [fontScaleMode, setFontScaleModeState] = useState<AppFontScaleMode>(() => {
    try {
      const saved = localStorage.getItem(FONT_SCALE_KEY) as AppFontScaleMode | null;
      if (FONT_SCALE_OPTIONS.some((o) => o.mode === saved)) return saved!;
    } catch {
      // ignore
    }
    return 'STANDARD_FIXED';
  });

  const [profileOverrides, setProfileOverrides] = useState<
    Partial<Record<AppearanceProfile, AppearanceSettings>>
  >(() => loadProfileOverrides());

  const [appearance, setAppearanceState] = useState<AppearanceSettings>(() => loadSavedAppearance());

  const [systemPrefersDark, setSystemPrefersDark] = useState<boolean>(() => {
    if (typeof window !== 'undefined' && window.matchMedia) {
      return window.matchMedia('(prefers-color-scheme: dark)').matches;
    }
    return false;
  });

  const [browserBaselinePx, setBrowserBaselinePx] = useState<number>(() =>
    measureBrowserDefaultFontPx()
  );

  const [viewportMetrics, setViewportMetrics] = useState<{
    width: number;
    height: number;
    dpr: number;
  }>(() => {
    if (typeof window === 'undefined') {
      return { width: 1280, height: 800, dpr: 1 };
    }
    return {
      width: window.innerWidth,
      height: window.innerHeight,
      dpr: window.devicePixelRatio || 1,
    };
  });

  useEffect(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return;
    const mql = window.matchMedia('(prefers-color-scheme: dark)');
    const listener = (e: MediaQueryListEvent) => setSystemPrefersDark(e.matches);
    mql.addEventListener('change', listener);
    return () => mql.removeEventListener('change', listener);
  }, []);

  useEffect(() => {
    if (typeof window === 'undefined') return;
    let rafId = 0;
    const updateMetrics = () => {
      if (rafId) window.cancelAnimationFrame(rafId);
      rafId = window.requestAnimationFrame(() => {
        setBrowserBaselinePx(measureBrowserDefaultFontPx());
        setViewportMetrics({
          width: window.innerWidth,
          height: window.innerHeight,
          dpr: window.devicePixelRatio || 1,
        });
      });
    };
    updateMetrics();
    window.addEventListener('resize', updateMetrics, { passive: true });
    window.addEventListener('focus', updateMetrics, { passive: true });
    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
      window.removeEventListener('resize', updateMetrics);
      window.removeEventListener('focus', updateMetrics);
    };
  }, []);

  // Enable Shift-free mouse wheel horizontal scrolling on Linux/desktop overflow strips when scrollable
  useEffect(() => {
    if (typeof document === 'undefined' || typeof window === 'undefined') return;
    const finePointer =
      typeof window.matchMedia === 'function' &&
      window.matchMedia('(hover: hover) and (pointer: fine)').matches;
    if (!finePointer) return;

    const handleWheel = (e: WheelEvent) => {
      if (e.ctrlKey || e.shiftKey) return;
      if (Math.abs(e.deltaY) <= Math.abs(e.deltaX) || e.deltaY === 0) return;
      const target = e.target as HTMLElement | null;
      const scroller = target?.closest?.('.es-scroll-x, .es-scroll-row') as HTMLElement | null;
      if (!scroller) return;
      if (scroller.scrollWidth <= scroller.clientWidth + 2) return;

      const atStart = scroller.scrollLeft <= 1;
      const atEnd = scroller.scrollLeft + scroller.clientWidth >= scroller.scrollWidth - 1;
      if ((e.deltaY > 0 && !atEnd) || (e.deltaY < 0 && !atStart)) {
        scroller.scrollLeft += e.deltaY;
        e.preventDefault();
      }
    };

    document.addEventListener('wheel', handleWheel, { passive: false });
    return () => document.removeEventListener('wheel', handleWheel);
  }, []);

  const setThemeMode = useCallback((mode: ThemeMode) => {
    setThemeModeState(mode);
    try {
      localStorage.setItem(THEME_MODE_KEY, mode);
    } catch {
      // ignore
    }
  }, []);

  const setPreset = useCallback((p: ColorSchemePreset) => {
    setPresetState(p);
    try {
      localStorage.setItem(COLOR_PRESET_KEY, p);
    } catch {
      // ignore
    }
  }, []);

  const setFontScaleMode = useCallback((mode: AppFontScaleMode) => {
    setFontScaleModeState(mode);
    try {
      localStorage.setItem(FONT_SCALE_KEY, mode);
    } catch {
      // ignore
    }
  }, []);

  const persistAppearance = useCallback((next: AppearanceSettings) => {
    setAppearanceState(next);
    setProfileOverrides((prev) => {
      const updated = { ...prev };
      if (isAppearanceCustomized(next)) {
        updated[next.profile] = next;
      } else {
        delete updated[next.profile];
      }
      try {
        localStorage.setItem(APPEARANCE_KEY, JSON.stringify(next));
        localStorage.setItem(PROFILE_OVERRIDES_KEY, JSON.stringify(updated));
      } catch {
        // ignore
      }
      return updated;
    });
  }, []);

  const getSavedSettingsForProfile = useCallback(
    (profile: AppearanceProfile): AppearanceSettings =>
      profileOverrides[profile] ?? resolveAppearanceDefaults(profile),
    [profileOverrides]
  );

  const customizedProfiles = useMemo<AppearanceProfile[]>(
    () =>
      (['MINIMAL', 'PROFESSIONAL', 'ADVANCED', 'COMFORTABLE'] as AppearanceProfile[]).filter(
        (p) => Boolean(profileOverrides[p])
      ),
    [profileOverrides]
  );

  const applyProfile = useCallback(
    (profile: AppearanceProfile, resetToDefaults = false) => {
      // [DEPRECATED 2026-12-03] Reason: Unconditionally calling resolveAppearanceDefaults(profile) discarded per-profile customisations. Restore if: profile switching must always discard overrides.
      // persistAppearance(resolveAppearanceDefaults(profile));
      const target = resetToDefaults
        ? resolveAppearanceDefaults(profile)
        : profileOverrides[profile] ?? resolveAppearanceDefaults(profile);
      persistAppearance(target);
    },
    [persistAppearance, profileOverrides]
  );

  const resetProfileToDefaults = useCallback(
    (profile: AppearanceProfile) => {
      const defaults = resolveAppearanceDefaults(profile);
      setProfileOverrides((prev) => {
        const updated = { ...prev };
        delete updated[profile];
        try {
          localStorage.setItem(PROFILE_OVERRIDES_KEY, JSON.stringify(updated));
        } catch {
          // ignore
        }
        return updated;
      });
      if (appearance.profile === profile) {
        persistAppearance(defaults);
      }
    },
    [appearance.profile, persistAppearance]
  );

  const updateAppearance = useCallback(
    (updater: Partial<AppearanceSettings>) => {
      setAppearanceState((prev) => {
        const next = { ...prev, ...updater };
        setProfileOverrides((prevOverrides) => {
          const updated = { ...prevOverrides };
          if (isAppearanceCustomized(next)) {
            updated[next.profile] = next;
          } else {
            delete updated[next.profile];
          }
          try {
            localStorage.setItem(APPEARANCE_KEY, JSON.stringify(next));
            localStorage.setItem(PROFILE_OVERRIDES_KEY, JSON.stringify(updated));
          } catch {
            // ignore
          }
          return updated;
        });
        return next;
      });
    },
    []
  );

  const resetAppearance = useCallback(() => {
    setPreset('MINIMAL');
    setThemeMode('SYSTEM');
    setFontScaleMode('STANDARD_FIXED');
    persistAppearance(resolveAppearanceDefaults('MINIMAL'));
  }, [persistAppearance, setFontScaleMode, setPreset, setThemeMode]);

  const applyStudioSelection = useCallback(
    (selection: {
      themeMode: ThemeMode;
      preset: ColorSchemePreset;
      appearance: AppearanceSettings;
      fontScaleMode: AppFontScaleMode;
      profileSnapshots?: Partial<Record<AppearanceProfile, AppearanceSettings>>;
    }) => {
      setThemeMode(selection.themeMode);
      setPreset(selection.preset);
      setFontScaleMode(selection.fontScaleMode);
      if (selection.profileSnapshots) {
        const sanitizedActive = sanitizeAppearance(selection.appearance);
        const nextOverrides = sanitizeProfileOverrides(
          selection.profileSnapshots,
          sanitizedActive
        );
        // Explicitly remove reset profiles from prev overrides if present in profileSnapshots
        const finalOverrides: Partial<Record<AppearanceProfile, AppearanceSettings>> = {
          ...profileOverrides,
        };
        (['MINIMAL', 'PROFESSIONAL', 'ADVANCED', 'COMFORTABLE'] as AppearanceProfile[]).forEach(
          (prof) => {
            if (selection.profileSnapshots?.[prof]) {
              if (nextOverrides[prof]) {
                finalOverrides[prof] = nextOverrides[prof];
              } else {
                delete finalOverrides[prof];
              }
            }
          }
        );
        if (isAppearanceCustomized(sanitizedActive)) {
          finalOverrides[sanitizedActive.profile] = sanitizedActive;
        } else {
          delete finalOverrides[sanitizedActive.profile];
        }
        setAppearanceState(sanitizedActive);
        setProfileOverrides(finalOverrides);
        try {
          localStorage.setItem(APPEARANCE_KEY, JSON.stringify(sanitizedActive));
          localStorage.setItem(PROFILE_OVERRIDES_KEY, JSON.stringify(finalOverrides));
        } catch {
          // ignore
        }
      } else {
        persistAppearance(selection.appearance);
      }
    },
    [persistAppearance, profileOverrides, setFontScaleMode, setPreset, setThemeMode]
  );

  const restoreAppearanceState = useCallback(
    (state: {
      themeMode: ThemeMode;
      preset: ColorSchemePreset;
      fontScaleMode: AppFontScaleMode;
      appearance?: AppearanceSettings;
      profileOverrides?: Partial<Record<AppearanceProfile, AppearanceSettings>>;
    }) => {
      setThemeMode(state.themeMode);
      setPreset(state.preset);
      setFontScaleMode(state.fontScaleMode);
      if (state.appearance !== undefined || state.profileOverrides !== undefined) {
        const nextAppearance = state.appearance
          ? sanitizeAppearance(state.appearance)
          : appearance;
        const nextOverrides = sanitizeProfileOverrides(state.profileOverrides, nextAppearance);
        setAppearanceState(nextAppearance);
        setProfileOverrides(nextOverrides);
        try {
          localStorage.setItem(APPEARANCE_KEY, JSON.stringify(nextAppearance));
          localStorage.setItem(PROFILE_OVERRIDES_KEY, JSON.stringify(nextOverrides));
        } catch {
          // ignore
        }
      }
    },
    [appearance, setFontScaleMode, setPreset, setThemeMode]
  );

  const setFontChoice = useCallback(
    (fontChoice: AppFontChoice) => updateAppearance({ fontChoice }),
    [updateAppearance]
  );
  const setContentDensity = useCallback(
    (density: ContentDensity) => updateAppearance({ density }),
    [updateAppearance]
  );
  const setCardStyle = useCallback(
    (cardStyle: CardSurfaceStyle) => updateAppearance({ cardStyle }),
    [updateAppearance]
  );
  const setCornerRadius = useCallback(
    (cornerRadius: CornerRadiusPreset) => updateAppearance({ cornerRadius }),
    [updateAppearance]
  );
  const setNavigationLayout = useCallback(
    (navigationLayout: NavigationLayoutPreference) => updateAppearance({ navigationLayout }),
    [updateAppearance]
  );
  const setAnimationIntensity = useCallback(
    (animationIntensity: AnimationIntensity) => updateAppearance({ animationIntensity }),
    [updateAppearance]
  );
  const setDistractionFreeReading = useCallback(
    (distractionFreeReading: boolean) => updateAppearance({ distractionFreeReading }),
    [updateAppearance]
  );

  const isDark = themeMode === 'DARK' || (themeMode === 'SYSTEM' && systemPrefersDark);
  const colors = useMemo(() => resolvePalette(preset, isDark), [preset, isDark]);
  const tokens = useMemo(() => resolveDesignTokens(appearance), [appearance]);
  const fontChoiceMeta = useMemo(
    () =>
      FONT_CHOICE_OPTIONS.find((f) => f.id === appearance.fontChoice) ?? FONT_CHOICE_OPTIONS[0],
    [appearance.fontChoice]
  );

  const fontScale = useMemo(() => {
    if (fontScaleMode === 'FOLLOW_SYSTEM') {
      const clamped = Math.min(1.5, Math.max(0.8, browserBaselinePx / 16));
      return Math.round(clamped * 100) / 100;
    }
    const opt = FONT_SCALE_OPTIONS.find((o) => o.mode === fontScaleMode);
    return opt?.multiplier ?? 1.0;
  }, [fontScaleMode, browserBaselinePx]);

  const effectiveRootPx = useMemo(
    () => Math.round(16 * fontScale * 100) / 100,
    [fontScale]
  );

  const adaptiveMetrics = useMemo(
    () =>
      resolveAdaptiveWebMetrics({
        viewportWidthPx: viewportMetrics.width,
        viewportHeightPx: viewportMetrics.height,
        fontScale,
        fontWidthFactor: tokens.fontWidthFactor,
        devicePixelRatio: viewportMetrics.dpr,
      }),
    [viewportMetrics, fontScale, tokens.fontWidthFactor]
  );

  useEffect(() => {
    if (typeof document === 'undefined') return;
    const root = document.documentElement;
    const scaleClamp = (px: number, minPx: number, maxPx: number) =>
      `clamp(${minPx}px, ${((px / 16) * adaptiveMetrics.compactScaleFactor).toFixed(4)}rem, ${maxPx}px)`;

    root.style.setProperty('--es-bg', colors.bg);
    root.style.setProperty('--es-surface', colors.surface);
    root.style.setProperty('--es-surface-variant', colors.surfaceVariant);
    root.style.setProperty('--es-border', colors.border);
    root.style.setProperty('--es-ink', colors.ink);
    root.style.setProperty('--es-ink-bold', colors.inkBold);
    root.style.setProperty('--es-muted', colors.muted);
    root.style.setProperty('--es-teal', colors.teal);
    root.style.setProperty('--es-banner', colors.navyBanner);
    root.style.setProperty('--es-font-scale', String(fontScale));
    root.style.setProperty('--es-font-width-factor', String(tokens.fontWidthFactor));
    root.style.setProperty('--es-effective-text-scale', String(adaptiveMetrics.effectiveTextScale));
    root.style.setProperty('--es-compact-scale', String(adaptiveMetrics.compactScaleFactor));

    // Stage 2E + Unified DPI/Resolution Adaptive Design Tokens
    root.style.setProperty('--es-font-sans', fontChoiceMeta.cssFontFamily);
    root.style.setProperty('--es-font-heading', fontChoiceMeta.cssHeadingFontFamily);
    root.style.setProperty(
      '--es-font-mono',
      "'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace"
    );
    root.style.setProperty('--es-radius-card', `${tokens.cardRadiusPx}px`);
    root.style.setProperty('--es-radius-ctrl', `${tokens.controlRadiusPx}px`);
    root.style.setProperty('--es-radius-pill', `${tokens.pillRadiusPx}px`);
    root.style.setProperty('--es-radius-dialog', `${tokens.dialogRadiusPx}px`);
    root.style.setProperty('--es-space-xs', scaleClamp(tokens.spacingXsPx, 3, 12));
    root.style.setProperty('--es-space-sm', scaleClamp(tokens.spacingSmPx, 6, 16));
    root.style.setProperty('--es-space-md', scaleClamp(tokens.spacingMdPx, 10, 26));
    root.style.setProperty('--es-space-lg', scaleClamp(tokens.spacingLgPx, 14, 34));
    root.style.setProperty('--es-card-pad-x', scaleClamp(tokens.cardPaddingXPx, 10, 28));
    root.style.setProperty('--es-card-pad-y', scaleClamp(tokens.cardPaddingYPx, 8, 24));
    root.style.setProperty('--es-card-border-w', `${tokens.cardBorderWidthPx}px`);
    root.style.setProperty(
      '--es-card-shadow',
      tokens.cardElevationLevel > 0 ? colors.cardShadow : 'none'
    );
    root.style.setProperty('--es-motion-ms', `${tokens.motionMs(200)}ms`);
    root.style.setProperty(
      '--es-line-height-study',
      tokens.distractionFreeReading ? '1.72' : '1.52'
    );
    root.style.colorScheme = isDark ? 'dark' : 'light';

    if (fontScaleMode === 'FOLLOW_SYSTEM') {
      const safeRatio = Math.min(1.5, Math.max(0.8, browserBaselinePx / 16));
      if (Math.abs(safeRatio - browserBaselinePx / 16) > 0.01) {
        root.style.fontSize = `${(16 * safeRatio).toFixed(2)}px`;
      } else {
        root.style.fontSize = '';
      }
    } else {
      root.style.fontSize = `${(16 * fontScale).toFixed(2)}px`;
    }
    root.setAttribute('data-font-scale', fontScaleMode);
    root.setAttribute('data-appearance-profile', tokens.profile);
    root.setAttribute('data-density', tokens.density);
    root.setAttribute('data-distraction-free', tokens.distractionFreeReading ? 'true' : 'false');
    root.setAttribute('data-motion', tokens.animationIntensity);
    root.setAttribute('data-window-tier', adaptiveMetrics.windowTier);
    root.setAttribute('data-mini-window', adaptiveMetrics.isMiniWindow ? 'true' : 'false');
    root.setAttribute('data-compact-height', adaptiveMetrics.isCompactHeight ? 'true' : 'false');
    root.setAttribute('data-high-text-scale', adaptiveMetrics.isHighTextScale ? 'true' : 'false');

    if (typeof document.head !== 'undefined') {
      let styleEl = document.getElementById('examset-global-theme-css') as HTMLStyleElement | null;
      if (!styleEl) {
        styleEl = document.createElement('style');
        styleEl.id = 'examset-global-theme-css';
        document.head.appendChild(styleEl);
      }
      styleEl.textContent = `
        html {
          -webkit-text-size-adjust: 100%;
          text-size-adjust: 100%;
          font-synthesis-weight: none;
        }
        body {
          background-color: var(--es-bg);
          color: var(--es-ink);
          font-family: var(--es-font-sans, 'Inter', system-ui, sans-serif);
          -webkit-font-smoothing: antialiased;
          -moz-osx-font-smoothing: grayscale;
        }
        input, textarea, select, button {
          font-family: inherit;
        }
        textarea {
          line-height: 1.55;
        }
        input::placeholder, textarea::placeholder {
          color: var(--es-muted);
          opacity: 0.78;
        }
        .es-clamp-2 {
          display: -webkit-box;
          -webkit-line-clamp: 2;
          -webkit-box-orient: vertical;
          overflow: hidden;
        }
        .es-scroll-x {
          overflow-x: auto;
          white-space: nowrap;
          scrollbar-width: none;
          -ms-overflow-style: none;
          -webkit-overflow-scrolling: touch;
        }
        .es-scroll-x::-webkit-scrollbar {
          display: none;
        }
        .es-scroll-row {
          display: flex;
          flex-wrap: nowrap;
          align-items: center;
          overflow-x: auto;
          white-space: nowrap;
          scrollbar-width: none;
          -ms-overflow-style: none;
          -webkit-overflow-scrolling: touch;
        }
        .es-scroll-row::-webkit-scrollbar {
          display: none;
        }
        .es-scroll-row > * {
          flex-shrink: 0;
        }
        @media (hover: hover) and (pointer: fine) {
          .es-scroll-x,
          .es-scroll-row {
            scrollbar-width: thin;
            scrollbar-color: var(--es-border) transparent;
            padding-bottom: 4px;
          }
          .es-scroll-x::-webkit-scrollbar,
          .es-scroll-row::-webkit-scrollbar {
            display: block;
            height: 6px;
          }
          .es-scroll-x::-webkit-scrollbar-track,
          .es-scroll-row::-webkit-scrollbar-track {
            background: transparent;
          }
          .es-scroll-x::-webkit-scrollbar-thumb,
          .es-scroll-row::-webkit-scrollbar-thumb {
            background-color: var(--es-border);
            border-radius: 999px;
          }
          .es-scroll-x::-webkit-scrollbar-thumb:hover,
          .es-scroll-row::-webkit-scrollbar-thumb:hover {
            background-color: var(--es-muted);
          }
        }
        ${
          tokens.animationIntensity === 'REDUCED'
            ? `
        *, *::before, *::after {
          transition-duration: 0.01ms !important;
          animation-duration: 0.01ms !important;
        }`
            : ''
        }
      `;
    }
  }, [
    colors,
    isDark,
    fontScale,
    fontScaleMode,
    browserBaselinePx,
    tokens,
    fontChoiceMeta,
    adaptiveMetrics,
  ]);

  const value = useMemo<ThemeContextValue>(
    () => ({
      themeMode,
      setThemeMode,
      preset,
      setPreset,
      fontScaleMode,
      setFontScaleMode,
      fontScale,
      browserBaselinePx,
      effectiveRootPx,
      isDark,
      colors,
      appearance,
      tokens,
      adaptiveMetrics,
      customizedProfiles,
      profileOverrides,
      getSavedSettingsForProfile,
      applyProfile,
      updateAppearance,
      resetAppearance,
      resetProfileToDefaults,
      applyStudioSelection,
      restoreAppearanceState,
      setFontChoice,
      setContentDensity,
      setCardStyle,
      setCornerRadius,
      setNavigationLayout,
      setAnimationIntensity,
      setDistractionFreeReading,
      scalePx: (basePx: number) => `${(basePx / 16).toFixed(4)}rem`,
      rawScaledPx: (basePx: number) => Math.round(basePx * fontScale * 100) / 100,
    }),
    [
      themeMode,
      setThemeMode,
      preset,
      setPreset,
      fontScaleMode,
      setFontScaleMode,
      fontScale,
      browserBaselinePx,
      effectiveRootPx,
      isDark,
      colors,
      appearance,
      tokens,
      adaptiveMetrics,
      customizedProfiles,
      profileOverrides,
      getSavedSettingsForProfile,
      applyProfile,
      updateAppearance,
      resetAppearance,
      resetProfileToDefaults,
      applyStudioSelection,
      restoreAppearanceState,
      setFontChoice,
      setContentDensity,
      setCardStyle,
      setCornerRadius,
      setNavigationLayout,
      setAnimationIntensity,
      setDistractionFreeReading,
    ]
  );

  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>;
};

/**
 * Scopes descendant components (toolbars, strips, search panel, dialogs, split panes)
 * to the Stage 4A Charcoal Reader design system regardless of global ExamSet theme.
 */
export const PdfReaderThemeScope: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const outer = useTheme();
  const scoped = useMemo<ThemeContextValue>(
    () => ({
      ...outer,
      isDark: true,
      colors: PDF_READER_CHARCOAL_PALETTE,
    }),
    [outer]
  );
  return <ThemeContext.Provider value={scoped}>{children}</ThemeContext.Provider>;
};

export function useTheme(): ThemeContextValue {
  const ctx = useContext(ThemeContext);
  if (!ctx) {
    const colors = resolvePalette('MINIMAL', false);
    const appearance = resolveAppearanceDefaults('MINIMAL');
    const tokens = resolveDesignTokens(appearance);
    const adaptiveMetrics = resolveAdaptiveWebMetrics({
      viewportWidthPx: typeof window !== 'undefined' ? window.innerWidth : 1280,
      viewportHeightPx: typeof window !== 'undefined' ? window.innerHeight : 800,
      fontScale: 1.0,
      fontWidthFactor: tokens.fontWidthFactor,
      devicePixelRatio: typeof window !== 'undefined' ? window.devicePixelRatio || 1 : 1,
    });
    return {
      themeMode: 'LIGHT',
      setThemeMode: () => {},
      preset: 'MINIMAL',
      setPreset: () => {},
      fontScaleMode: 'STANDARD_FIXED',
      setFontScaleMode: () => {},
      fontScale: 1.0,
      browserBaselinePx: 16,
      effectiveRootPx: 16,
      isDark: false,
      colors,
      appearance,
      tokens,
      adaptiveMetrics,
      customizedProfiles: [],
      profileOverrides: {},
      getSavedSettingsForProfile: (p) => resolveAppearanceDefaults(p),
      applyProfile: () => {},
      updateAppearance: () => {},
      resetAppearance: () => {},
      resetProfileToDefaults: () => {},
      applyStudioSelection: () => {},
      restoreAppearanceState: () => {},
      setFontChoice: () => {},
      setContentDensity: () => {},
      setCardStyle: () => {},
      setCornerRadius: () => {},
      setNavigationLayout: () => {},
      setAnimationIntensity: () => {},
      setDistractionFreeReading: () => {},
      scalePx: (px) => `${(px / 16).toFixed(4)}rem`,
      rawScaledPx: (px) => px,
    };
  }
  return ctx;
}
