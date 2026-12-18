export type ThemeMode = 'LIGHT' | 'DARK' | 'SYSTEM';

// [DEPRECATED 2026-12-02] Reason: Expanded 5-preset list to full 13 curated presets matching Android ThemePreferences.kt. Restore if: limiting Web to the original 5 presets is ever desired.
// export type ColorSchemePreset = 'NORDIC_SLATE' | 'WARM_PAPER' | 'FOREST_SAGE' | 'ROYAL_INDIGO' | 'OLED_OBSIDIAN';

export type ColorSchemePreset =
  | 'MINIMAL'
  | 'EYE_COMFORT'
  | 'WARM_PAPER'
  | 'SOLARIZED_INK'
  | 'STONE_LINEN'
  | 'FOREST_SAGE'
  | 'OCEAN_DUSK'
  | 'NORDIC_SLATE'
  | 'ROYAL_INDIGO'
  | 'TERRACOTTA_CLAY'
  | 'ROSEWOOD_QUILL'
  | 'MIDNIGHT_AMBER'
  | 'OLED_OBSIDIAN';

export const ALL_COLOR_SCHEME_PRESETS: ColorSchemePreset[] = [
  'MINIMAL',
  'EYE_COMFORT',
  'WARM_PAPER',
  'SOLARIZED_INK',
  'STONE_LINEN',
  'FOREST_SAGE',
  'OCEAN_DUSK',
  'NORDIC_SLATE',
  'ROYAL_INDIGO',
  'TERRACOTTA_CLAY',
  'ROSEWOOD_QUILL',
  'MIDNIGHT_AMBER',
  'OLED_OBSIDIAN',
];

export type ThemeCategory = 'ALL' | 'MINIMAL' | 'READING' | 'ACCENT';

export const THEME_CATEGORY_OPTIONS: { id: ThemeCategory; label: string }[] = [
  { id: 'ALL', label: 'All Themes' },
  { id: 'MINIMAL', label: 'Minimal' },
  { id: 'READING', label: 'Eye Protection' },
  { id: 'ACCENT', label: 'Calm Focus' },
];

export type AppearanceProfile = 'MINIMAL' | 'PROFESSIONAL' | 'ADVANCED' | 'COMFORTABLE';
export type AppFontChoice = 'INTER' | 'PLUS_JAKARTA' | 'SERIF' | 'MONO' | 'SYSTEM';
export type ContentDensity = 'COMPACT' | 'BALANCED' | 'COMFORTABLE';
export type CardSurfaceStyle = 'OUTLINED' | 'ELEVATED' | 'TONAL';
export type CornerRadiusPreset = 'SHARP' | 'BALANCED' | 'ROUNDED';
export type NavigationLayoutPreference = 'AUTO' | 'BOTTOM_BAR' | 'NAVIGATION_RAIL';
export type AnimationIntensity = 'STANDARD' | 'SUBTLE' | 'REDUCED';

export interface AppearanceSettings {
  profile: AppearanceProfile;
  fontChoice: AppFontChoice;
  density: ContentDensity;
  cardStyle: CardSurfaceStyle;
  cornerRadius: CornerRadiusPreset;
  navigationLayout: NavigationLayoutPreference;
  animationIntensity: AnimationIntensity;
  distractionFreeReading: boolean;
}

export interface DesignTokens {
  profile: AppearanceProfile;
  fontChoice: AppFontChoice;
  density: ContentDensity;
  cardStyle: CardSurfaceStyle;
  cornerRadius: CornerRadiusPreset;
  navigationLayout: NavigationLayoutPreference;
  animationIntensity: AnimationIntensity;
  distractionFreeReading: boolean;
  spacingXsPx: number;
  spacingSmPx: number;
  spacingMdPx: number;
  spacingLgPx: number;
  cardPaddingXPx: number;
  cardPaddingYPx: number;
  cardRadiusPx: number;
  controlRadiusPx: number;
  pillRadiusPx: number;
  dialogRadiusPx: number;
  cardBorderWidthPx: number;
  cardElevationLevel: number;
  fontWidthFactor: number;
  motionDurationFactor: number;
  motionMs: (standardMs: number) => number;
}

export type WindowSizeTier = 'MINI_NARROW' | 'COMPACT' | 'MEDIUM' | 'EXPANDED';

export interface AdaptiveWebMetrics {
  viewportWidthPx: number;
  viewportHeightPx: number;
  devicePixelRatio: number;
  windowTier: WindowSizeTier;
  fontScale: number;
  fontWidthFactor: number;
  effectiveTextScale: number;
  isMiniWindow: boolean;
  isCompactHeight: boolean;
  isHighTextScale: boolean;
  shouldCollapseRail: boolean;
  shouldStackTight: boolean;
  compactScaleFactor: number;
}

export function resolveAdaptiveWebMetrics(params: {
  viewportWidthPx: number;
  viewportHeightPx: number;
  fontScale: number;
  fontWidthFactor: number;
  devicePixelRatio?: number;
}): AdaptiveWebMetrics {
  const vw = Math.max(240, Math.round(params.viewportWidthPx || 1280));
  const vh = Math.max(240, Math.round(params.viewportHeightPx || 800));
  const dpr = Math.max(0.75, params.devicePixelRatio || 1);
  const fontScale = Math.max(0.75, Math.min(2.0, params.fontScale || 1));
  const fontWidthFactor = Math.max(0.9, Math.min(1.4, params.fontWidthFactor || 1));
  const effectiveTextScale = Math.round(fontScale * fontWidthFactor * 100) / 100;

  const windowTier: WindowSizeTier =
    vw <= 400
      ? 'MINI_NARROW'
      : vw < 768
      ? 'COMPACT'
      : vw < 1200
      ? 'MEDIUM'
      : 'EXPANDED';

  const isMiniWindow = vw <= 400;
  const isCompactHeight = vh <= 520;
  const isHighTextScale = effectiveTextScale >= 1.25;
  const shouldCollapseRail = vw < 1200 || (vw < 1360 && effectiveTextScale >= 1.22);
  const shouldStackTight = vw < 540 || effectiveTextScale >= 1.28;
  const compactScaleFactor = isMiniWindow || isCompactHeight ? 0.78 : vw < 640 ? 0.88 : 1.0;

  return {
    viewportWidthPx: vw,
    viewportHeightPx: vh,
    devicePixelRatio: dpr,
    windowTier,
    fontScale,
    fontWidthFactor,
    effectiveTextScale,
    isMiniWindow,
    isCompactHeight,
    isHighTextScale,
    shouldCollapseRail,
    shouldStackTight,
    compactScaleFactor,
  };
}

export const APPEARANCE_PROFILES: {
  id: AppearanceProfile;
  title: string;
  subtitle: string;
}[] = [
  {
    id: 'MINIMAL',
    title: 'Minimal',
    subtitle: 'Clean hairline surfaces, calm Inter typography, zero clutter',
  },
  {
    id: 'PROFESSIONAL',
    title: 'Professional',
    subtitle: 'Structured hierarchy, subtle elevation, balanced clarity',
  },
  {
    id: 'ADVANCED',
    title: 'Advanced',
    subtitle: 'High information density, compact spacing & side rail priority',
  },
  {
    id: 'COMFORTABLE',
    title: 'Comfortable',
    subtitle: 'Generous cushions, softer corners & relaxed reading rhythm',
  },
];

export const FONT_CHOICE_OPTIONS: {
  id: AppFontChoice;
  title: string;
  subtitle: string;
  cssFontFamily: string;
  cssHeadingFontFamily: string;
  fontWidthFactor: number;
}[] = [
  {
    id: 'INTER',
    title: 'Inter (Default)',
    subtitle: 'Crisp modern sans-serif engineered for screens',
    cssFontFamily: "'Inter', system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif",
    cssHeadingFontFamily: "'Inter', system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif",
    fontWidthFactor: 1.0,
  },
  {
    id: 'PLUS_JAKARTA',
    title: 'Plus Jakarta',
    subtitle: 'Warm geometric headings paired with Inter body',
    cssFontFamily: "'Inter', system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif",
    cssHeadingFontFamily: "'Plus Jakarta Sans', 'Inter', system-ui, -apple-system, 'Segoe UI', sans-serif",
    fontWidthFactor: 1.08,
  },
  {
    id: 'SERIF',
    title: 'Editorial Serif',
    subtitle: 'Book-like serif rhythm for long-form reading',
    cssFontFamily: "Georgia, 'Times New Roman', Cambria, 'Liberation Serif', serif",
    cssHeadingFontFamily: "Georgia, 'Times New Roman', Cambria, 'Liberation Serif', serif",
    fontWidthFactor: 1.05,
  },
  {
    id: 'MONO',
    title: 'JetBrains Mono',
    subtitle: 'Technical tabular cadence for code & formulas',
    cssFontFamily: "'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace",
    cssHeadingFontFamily: "'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace",
    fontWidthFactor: 1.18,
  },
  {
    id: 'SYSTEM',
    title: 'System Default',
    subtitle: 'Device native sans-serif typeface',
    cssFontFamily: "system-ui, -apple-system, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif",
    cssHeadingFontFamily: "system-ui, -apple-system, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif",
    fontWidthFactor: 1.0,
  },
];

export const DENSITY_OPTIONS: { id: ContentDensity; title: string }[] = [
  { id: 'COMPACT', title: 'Compact' },
  { id: 'BALANCED', title: 'Balanced' },
  { id: 'COMFORTABLE', title: 'Comfortable' },
];

export const CARD_STYLE_OPTIONS: { id: CardSurfaceStyle; title: string }[] = [
  { id: 'OUTLINED', title: 'Crisp Hairline' },
  { id: 'ELEVATED', title: 'Subtle Shadow' },
  { id: 'TONAL', title: 'Soft Tonal' },
];

export const CORNER_RADIUS_OPTIONS: { id: CornerRadiusPreset; title: string }[] = [
  { id: 'SHARP', title: 'Crisp (8px)' },
  { id: 'BALANCED', title: 'Balanced (12px)' },
  { id: 'ROUNDED', title: 'Soft (16px)' },
];

export const NAV_LAYOUT_OPTIONS: {
  id: NavigationLayoutPreference;
  title: string;
  subtitle: string;
}[] = [
  { id: 'AUTO', title: 'Adaptive', subtitle: 'Bottom bar on phones, Rail on landscape & desktop' },
  { id: 'BOTTOM_BAR', title: 'Bottom Bar', subtitle: 'Always prefer bottom navigation bar' },
  { id: 'NAVIGATION_RAIL', title: 'Side Rail', subtitle: 'Always prefer compact side navigation rail' },
];

export const ANIMATION_INTENSITY_OPTIONS: { id: AnimationIntensity; title: string }[] = [
  { id: 'STANDARD', title: 'Smooth' },
  { id: 'SUBTLE', title: 'Subtle' },
  { id: 'REDUCED', title: 'Reduced Motion' },
];

export function resolveAppearanceDefaults(profile: AppearanceProfile): AppearanceSettings {
  switch (profile) {
    case 'PROFESSIONAL':
      return {
        profile: 'PROFESSIONAL',
        fontChoice: 'PLUS_JAKARTA',
        density: 'BALANCED',
        cardStyle: 'ELEVATED',
        cornerRadius: 'SHARP',
        navigationLayout: 'AUTO',
        animationIntensity: 'STANDARD',
        distractionFreeReading: false,
      };
    case 'ADVANCED':
      return {
        profile: 'ADVANCED',
        fontChoice: 'INTER',
        density: 'COMPACT',
        cardStyle: 'OUTLINED',
        cornerRadius: 'SHARP',
        navigationLayout: 'AUTO',
        animationIntensity: 'REDUCED',
        distractionFreeReading: false,
      };
    case 'COMFORTABLE':
      return {
        profile: 'COMFORTABLE',
        fontChoice: 'INTER',
        density: 'COMFORTABLE',
        cardStyle: 'TONAL',
        cornerRadius: 'ROUNDED',
        navigationLayout: 'AUTO',
        animationIntensity: 'STANDARD',
        distractionFreeReading: true,
      };
    case 'MINIMAL':
    default:
      return {
        profile: 'MINIMAL',
        fontChoice: 'INTER',
        density: 'BALANCED',
        cardStyle: 'OUTLINED',
        cornerRadius: 'BALANCED',
        navigationLayout: 'AUTO',
        animationIntensity: 'SUBTLE',
        distractionFreeReading: false,
      };
  }
}

export const ALL_APPEARANCE_PROFILES: AppearanceProfile[] = [
  'MINIMAL',
  'PROFESSIONAL',
  'ADVANCED',
  'COMFORTABLE',
];

export function isAppearanceCustomized(settings: AppearanceSettings): boolean {
  const base = resolveAppearanceDefaults(settings.profile);
  return (
    settings.fontChoice !== base.fontChoice ||
    settings.density !== base.density ||
    settings.cardStyle !== base.cardStyle ||
    settings.cornerRadius !== base.cornerRadius ||
    settings.navigationLayout !== base.navigationLayout ||
    settings.animationIntensity !== base.animationIntensity ||
    settings.distractionFreeReading !== base.distractionFreeReading
  );
}

export function sanitizeAppearance(
  raw: Partial<AppearanceSettings> | null | undefined,
  forcedProfile?: AppearanceProfile
): AppearanceSettings {
  const profile: AppearanceProfile =
    forcedProfile ??
    (raw?.profile === 'MINIMAL' ||
    raw?.profile === 'PROFESSIONAL' ||
    raw?.profile === 'ADVANCED' ||
    raw?.profile === 'COMFORTABLE'
      ? raw.profile
      : 'MINIMAL');
  const base = resolveAppearanceDefaults(profile);
  return {
    profile,
    fontChoice:
      raw?.fontChoice === 'INTER' ||
      raw?.fontChoice === 'PLUS_JAKARTA' ||
      raw?.fontChoice === 'SERIF' ||
      raw?.fontChoice === 'MONO' ||
      raw?.fontChoice === 'SYSTEM'
        ? raw.fontChoice
        : base.fontChoice,
    density:
      raw?.density === 'COMPACT' ||
      raw?.density === 'BALANCED' ||
      raw?.density === 'COMFORTABLE'
        ? raw.density
        : base.density,
    cardStyle:
      raw?.cardStyle === 'OUTLINED' ||
      raw?.cardStyle === 'ELEVATED' ||
      raw?.cardStyle === 'TONAL'
        ? raw.cardStyle
        : base.cardStyle,
    cornerRadius:
      raw?.cornerRadius === 'SHARP' ||
      raw?.cornerRadius === 'BALANCED' ||
      raw?.cornerRadius === 'ROUNDED'
        ? raw.cornerRadius
        : base.cornerRadius,
    navigationLayout:
      raw?.navigationLayout === 'AUTO' ||
      raw?.navigationLayout === 'BOTTOM_BAR' ||
      raw?.navigationLayout === 'NAVIGATION_RAIL'
        ? raw.navigationLayout
        : base.navigationLayout,
    animationIntensity:
      raw?.animationIntensity === 'STANDARD' ||
      raw?.animationIntensity === 'SUBTLE' ||
      raw?.animationIntensity === 'REDUCED'
        ? raw.animationIntensity
        : base.animationIntensity,
    distractionFreeReading:
      typeof raw?.distractionFreeReading === 'boolean'
        ? raw.distractionFreeReading
        : base.distractionFreeReading,
  };
}

export function sanitizeProfileOverrides(
  raw: unknown,
  activeAppearance?: AppearanceSettings | null
): Partial<Record<AppearanceProfile, AppearanceSettings>> {
  const out: Partial<Record<AppearanceProfile, AppearanceSettings>> = {};
  if (raw && typeof raw === 'object' && !Array.isArray(raw)) {
    const rec = raw as Partial<Record<AppearanceProfile, Partial<AppearanceSettings>>>;
    for (const p of ALL_APPEARANCE_PROFILES) {
      if (rec[p] && typeof rec[p] === 'object') {
        const sanitized = sanitizeAppearance(rec[p], p);
        if (isAppearanceCustomized(sanitized)) {
          out[p] = sanitized;
        }
      }
    }
  }
  if (activeAppearance) {
    const sanitizedActive = sanitizeAppearance(activeAppearance);
    if (isAppearanceCustomized(sanitizedActive)) {
      out[sanitizedActive.profile] = sanitizedActive;
    }
  }
  return out;
}

export function resolveDesignTokens(settings: AppearanceSettings): DesignTokens {
  const sp =
    settings.density === 'COMPACT'
      ? { xs: 4, sm: 8, md: 12, lg: 16, padX: 12, padY: 10 }
      : settings.density === 'COMFORTABLE'
      ? { xs: 8, sm: 12, md: 20, lg: 26, padX: 20, padY: 18 }
      : { xs: 6, sm: 10, md: 16, lg: 22, padX: 16, padY: 14 };

  const cr =
    settings.cornerRadius === 'SHARP'
      ? { card: 8, ctrl: 8, pill: 6, dlg: 16 }
      : settings.cornerRadius === 'ROUNDED'
      ? { card: 16, ctrl: 12, pill: 10, dlg: 24 }
      : { card: 12, ctrl: 10, pill: 8, dlg: 20 };

  const borderAndElev =
    settings.cardStyle === 'ELEVATED'
      ? { borderW: 0.75, elev: 2 }
      : settings.cardStyle === 'TONAL'
      ? { borderW: 0, elev: 0 }
      : { borderW: 1, elev: 0 };

  const factor =
    settings.animationIntensity === 'REDUCED'
      ? 0
      : settings.animationIntensity === 'SUBTLE'
      ? 0.65
      : 1;

  const fontWidthFactor =
    FONT_CHOICE_OPTIONS.find((f) => f.id === settings.fontChoice)?.fontWidthFactor ?? 1.0;

  return {
    profile: settings.profile,
    fontChoice: settings.fontChoice,
    density: settings.density,
    cardStyle: settings.cardStyle,
    cornerRadius: settings.cornerRadius,
    navigationLayout: settings.navigationLayout,
    animationIntensity: settings.animationIntensity,
    distractionFreeReading: settings.distractionFreeReading,
    spacingXsPx: sp.xs,
    spacingSmPx: sp.sm,
    spacingMdPx: sp.md,
    spacingLgPx: sp.lg,
    cardPaddingXPx: sp.padX,
    cardPaddingYPx: sp.padY,
    cardRadiusPx: cr.card,
    controlRadiusPx: cr.ctrl,
    pillRadiusPx: cr.pill,
    dialogRadiusPx: cr.dlg,
    cardBorderWidthPx: borderAndElev.borderW,
    cardElevationLevel: borderAndElev.elev,
    fontWidthFactor,
    motionDurationFactor: factor,
    motionMs: (standardMs: number) => {
      if (settings.animationIntensity === 'REDUCED') return 0;
      if (settings.animationIntensity === 'SUBTLE') return Math.max(80, Math.round(standardMs * 0.65));
      return standardMs;
    },
  };
}

export function resolveCardSurfaceCss(
  colors: ExamColorPalette,
  tokens: DesignTokens,
  options?: { selected?: boolean; highlightColor?: string; includePadding?: boolean }
): {
  backgroundColor: string;
  borderColor: string;
  borderWidth: string;
  borderStyle: 'solid';
  borderRadius: string;
  boxShadow: string;
  padding?: string;
} {
  const isSelected = Boolean(options?.selected);
  const highlight = options?.highlightColor || colors.teal;
  const backgroundColor = isSelected
    ? colors.tealLight
    : tokens.cardStyle === 'TONAL'
    ? colors.surfaceVariant
    : tokens.cardStyle === 'ELEVATED'
    ? colors.surfaceElevated
    : colors.surface;
  const borderWidthPx = isSelected ? Math.max(1.5, tokens.cardBorderWidthPx) : tokens.cardBorderWidthPx;
  const borderColor = isSelected ? highlight : borderWidthPx > 0 ? colors.border : 'transparent';
  const boxShadow = tokens.cardElevationLevel > 0 ? colors.cardShadow : 'none';
  return {
    backgroundColor,
    borderColor,
    borderWidth: `${borderWidthPx}px`,
    borderStyle: 'solid',
    borderRadius: `${tokens.cardRadiusPx}px`,
    boxShadow,
    ...(options?.includePadding
      ? { padding: `${tokens.cardPaddingYPx}px ${tokens.cardPaddingXPx}px` }
      : {}),
  };
}

/**
 * Native iOS grouped-card surface: 16px radius, hairline (0.5px) border, no shadow.
 * Keeps the user's card-style background (outlined / tonal / elevated) and selection highlight.
 */
export function resolveIosCardCss(
  colors: ExamColorPalette,
  tokens: DesignTokens,
  options?: { selected?: boolean; highlightColor?: string; includePadding?: boolean }
): ReturnType<typeof resolveCardSurfaceCss> {
  const base = resolveCardSurfaceCss(colors, tokens, options);
  const isSelected = Boolean(options?.selected);
  return {
    ...base,
    borderColor: isSelected ? base.borderColor : colors.border,
    borderWidth: isSelected ? '1px' : '0.5px',
    borderRadius: '16px',
    boxShadow: 'none',
  };
}

export type AppFontScaleMode =
  | 'COMPACT'
  | 'STANDARD_FIXED'
  | 'LARGE'
  | 'EXTRA_LARGE'
  | 'FOLLOW_SYSTEM';

export interface FontScaleOption {
  mode: AppFontScaleMode;
  label: string;
  multiplier: number;
  description: string;
}

export const FONT_SCALE_OPTIONS: FontScaleOption[] = [
  {
    mode: 'COMPACT',
    label: 'Compact (88% Fixed)',
    multiplier: 0.88,
    description: 'High information density; fits more questions & options per viewport',
  },
  {
    mode: 'STANDARD_FIXED',
    label: 'Standard (100% Fixed)',
    multiplier: 1.0,
    description: '16px app baseline; shields exam tables & formulas from OS overrides',
  },
  {
    mode: 'LARGE',
    label: 'Large (115% Fixed)',
    multiplier: 1.15,
    description: 'Comfortable long-session reading with balanced card wrapping',
  },
  {
    mode: 'EXTRA_LARGE',
    label: 'Extra Large (125% Fixed)',
    multiplier: 1.25,
    description: 'High-visibility scaling across cards, options, and navigation',
  },
  {
    mode: 'FOLLOW_SYSTEM',
    label: 'Follow Device & Browser (Dynamic)',
    multiplier: 1.0,
    description: 'Adapts directly to OS display scaling and browser root font preferences',
  },
];

export interface ExamColorPalette {
  bg: string;
  surface: string;
  surfaceElevated: string;
  surfaceVariant: string;
  border: string;
  borderLight: string;
  ink: string;
  inkBold: string;
  inkMuted: string;
  muted: string;
  navyBanner: string;
  navyBannerText: string;
  teal: string;
  tealDark: string;
  tealLight: string;
  blueLight: string;
  green: string;
  greenDark: string;
  greenLight: string;
  amber: string;
  amberLight: string;
  red: string;
  redLight: string;
  primaryButtonBg: string;
  primaryButtonText: string;
  badgeSuccessBg: string;
  badgeSuccessText: string;
  badgeWarningBg: string;
  badgeWarningText: string;
  badgeDangerBg: string;
  badgeDangerText: string;
  purple: string;
  purpleLight: string;
  onAccentText: string;
  heroGradient: string;
  cardShadow: string;
}

export interface PresetMetadataItem {
  id: ColorSchemePreset;
  name: string;
  subtitle: string;
  category: Exclude<ThemeCategory, 'ALL'>;
  styleTag: string;
  swatches: [string, string, string, string];
}

export const PRESET_METADATA: PresetMetadataItem[] = [
  {
    id: 'MINIMAL',
    name: 'Minimal',
    subtitle: 'Clean monochrome slate & matte graphite with calm steel accents',
    category: 'MINIMAL',
    styleTag: 'Default',
    swatches: ['#F6F7F9', '#FFFFFF', '#3B5B75', '#1F242B'],
  },
  {
    id: 'EYE_COMFORT',
    name: 'Eye Shield',
    subtitle: 'Blue-light reduced warm cream & soft olive-sepia for long sessions',
    category: 'READING',
    styleTag: 'Eye Care',
    swatches: ['#F5EFE2', '#FAF6EC', '#5A6E43', '#363125'],
  },
  {
    id: 'WARM_PAPER',
    name: 'Warm Paper',
    subtitle: 'Gentle sepia parchment & muted ochre for low-glare reading',
    category: 'READING',
    styleTag: 'Parchment',
    swatches: ['#FAF7F2', '#FFFFFF', '#B45309', '#382A1C'],
  },
  {
    id: 'SOLARIZED_INK',
    name: 'Solarized Ink',
    subtitle: 'Precision cream & muted cyan-slate engineered for eye comfort',
    category: 'READING',
    styleTag: 'Eye Care',
    swatches: ['#FDF6E3', '#FFFFFCF2'.slice(0, 7), '#1D70AA', '#073642'],
  },
  {
    id: 'STONE_LINEN',
    name: 'Stone Linen',
    subtitle: 'Soft architectural greige & muted espresso neutral tones',
    category: 'MINIMAL',
    styleTag: 'Soft Matte',
    swatches: ['#F6F4F0', '#FDFCFA', '#57534E', '#292524'],
  },
  {
    id: 'FOREST_SAGE',
    name: 'Forest Sage',
    subtitle: 'Soothing botanical eucalyptus & soft moss green',
    category: 'READING',
    styleTag: 'Botanical',
    swatches: ['#F4F7F5', '#FFFFFF', '#15803D', '#173824'],
  },
  {
    id: 'OCEAN_DUSK',
    name: 'Ocean Dusk',
    subtitle: 'Calm coastal mist & muted deep marine slate',
    category: 'ACCENT',
    styleTag: 'Coastal',
    swatches: ['#F2F8F9', '#FFFFFF', '#0E7490', '#11323F'],
  },
  {
    id: 'NORDIC_SLATE',
    name: 'Nordic Slate',
    subtitle: 'Balanced cool slate & classic ocean cyan contrast',
    category: 'ACCENT',
    styleTag: 'Classic',
    swatches: ['#F8FAFC', '#FFFFFF', '#177E89', '#17324D'],
  },
  {
    id: 'ROYAL_INDIGO',
    name: 'Royal Indigo',
    subtitle: 'Academic deep navy & restrained slate-indigo accents',
    category: 'ACCENT',
    styleTag: 'Academic',
    swatches: ['#F6F7FB', '#FFFFFF', '#4F46E5', '#1E1B4B'],
  },
  {
    id: 'TERRACOTTA_CLAY',
    name: 'Terracotta Clay',
    subtitle: 'Warm limestone canvas with muted burnt sienna tones',
    category: 'READING',
    styleTag: 'Warm Earth',
    swatches: ['#FAF6F3', '#FFFFFF', '#B84A27', '#3D231A'],
  },
  {
    id: 'ROSEWOOD_QUILL',
    name: 'Rosewood Quill',
    subtitle: 'Soft ivory paired with calm muted burgundy & plum ink',
    category: 'ACCENT',
    styleTag: 'Editorial',
    swatches: ['#FBF7F8', '#FFFFFF', '#9D3558', '#381928'],
  },
  {
    id: 'MIDNIGHT_AMBER',
    name: 'Midnight Gold',
    subtitle: 'Low-glare warm slate with restrained antique brass contrast',
    category: 'ACCENT',
    styleTag: 'Studio',
    swatches: ['#F7F7F5', '#FFFFFF', '#9A6700', '#1E242E'],
  },
  {
    id: 'OLED_OBSIDIAN',
    name: 'OLED Obsidian',
    subtitle: 'Pure pitch-black background with softened titanium surfaces',
    category: 'MINIMAL',
    styleTag: 'AMOLED',
    swatches: ['#000000', '#101010', '#4BA2CC', '#121212'],
  },
];

export function contrastOnHex(
  bgHex: string,
  darkHex: string = '#0F172A',
  lightHex: string = '#FFFFFF'
): string {
  const clean = bgHex.replace('#', '');
  if (clean.length !== 6) return lightHex;
  const r = parseInt(clean.slice(0, 2), 16) / 255;
  const g = parseInt(clean.slice(2, 4), 16) / 255;
  const b = parseInt(clean.slice(4, 6), 16) / 255;
  const toLinear = (c: number) => (c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4));
  const lum = 0.2126 * toLinear(r) + 0.7152 * toLinear(g) + 0.0722 * toLinear(b);
  return lum > 0.34 ? darkHex : lightHex;
}

const LIGHT_PALETTES: Record<ColorSchemePreset, ExamColorPalette> = {
  MINIMAL: {
    bg: '#F6F7F9',
    surface: '#FFFFFF',
    surfaceElevated: '#FFFFFF',
    surfaceVariant: '#ECEEF2',
    border: '#DDE1E7',
    borderLight: '#EAEDF1',
    ink: '#24292F',
    inkBold: '#111418',
    inkMuted: '#4E5761',
    muted: '#636C76',
    navyBanner: '#1F242B',
    navyBannerText: '#F6F8FA',
    teal: '#3B5B75',
    tealDark: '#2B4559',
    tealLight: '#EAF0F5',
    blueLight: '#F1F5F8',
    green: '#247A55',
    greenDark: '#166534',
    greenLight: '#EEF8F2',
    amber: '#B45309',
    amberLight: '#FFF8E8',
    red: '#C53030',
    redLight: '#FDECEC',
    primaryButtonBg: '#1F242B',
    primaryButtonText: '#FFFFFF',
    badgeSuccessBg: '#EEF8F2',
    badgeSuccessText: '#247A55',
    badgeWarningBg: '#FFF8E8',
    badgeWarningText: '#B45309',
    badgeDangerBg: '#FDECEC',
    badgeDangerText: '#C53030',
    purple: '#6D28D9',
    purpleLight: '#F3E8FF',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #1F242B 0%, #2C3D4F 62%, #3B5B75 100%)',
    cardShadow: '0 6px 18px -6px rgba(17, 20, 24, 0.07), 0 2px 6px -2px rgba(17, 20, 24, 0.04)',
  },
  EYE_COMFORT: {
    bg: '#F5EFE2',
    surface: '#FAF6EC',
    surfaceElevated: '#FFFCF4',
    surfaceVariant: '#EDE4D2',
    border: '#D9CEB8',
    borderLight: '#E6DEC9',
    ink: '#2E2A22',
    inkBold: '#1F1C16',
    inkMuted: '#5C5649',
    muted: '#6E6759',
    navyBanner: '#363125',
    navyBannerText: '#FAF6EC',
    teal: '#5A6E43',
    tealDark: '#475734',
    tealLight: '#E7ECDC',
    blueLight: '#EDF0E4',
    green: '#3B7A4A',
    greenDark: '#2A5B36',
    greenLight: '#E7F2E7',
    amber: '#A66B1F',
    amberLight: '#F7EBD2',
    red: '#B5423A',
    redLight: '#F8E3E1',
    primaryButtonBg: '#5A6E43',
    primaryButtonText: '#FAF6EC',
    badgeSuccessBg: '#E7F2E7',
    badgeSuccessText: '#2F693D',
    badgeWarningBg: '#F7EBD2',
    badgeWarningText: '#8C5612',
    badgeDangerBg: '#F8E3E1',
    badgeDangerText: '#9E332B',
    purple: '#6D4C7D',
    purpleLight: '#EFE8F3',
    onAccentText: '#FAF6EC',
    heroGradient: 'linear-gradient(135deg, #363125 0%, #485435 60%, #5A6E43 100%)',
    cardShadow: '0 6px 18px -6px rgba(46, 42, 34, 0.08), 0 2px 6px -2px rgba(46, 42, 34, 0.04)',
  },
  WARM_PAPER: {
    bg: '#FAF7F2',
    surface: '#FFFFFF',
    surfaceElevated: '#FFFDF9',
    surfaceVariant: '#F3EDE2',
    border: '#E4D8C5',
    borderLight: '#ECE3D4',
    ink: '#2C241B',
    inkBold: '#1B150E',
    inkMuted: '#6E6254',
    muted: '#7C6F5E',
    navyBanner: '#382A1C',
    navyBannerText: '#FAF7F2',
    teal: '#B45309',
    tealDark: '#92400E',
    tealLight: '#FEF3C7',
    blueLight: '#FFFBEB',
    green: '#15803D',
    greenDark: '#14532D',
    greenLight: '#DCFCE7',
    amber: '#D97706',
    amberLight: '#FEF3C7',
    red: '#B91C1C',
    redLight: '#FEE2E2',
    primaryButtonBg: '#B45309',
    primaryButtonText: '#FFFFFF',
    badgeSuccessBg: '#DCFCE7',
    badgeSuccessText: '#15803D',
    badgeWarningBg: '#FEF3C7',
    badgeWarningText: '#92400E',
    badgeDangerBg: '#FEE2E2',
    badgeDangerText: '#B91C1C',
    purple: '#7C3AED',
    purpleLight: '#F3E8FF',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #382A1C 0%, #5C3D1E 60%, #92400E 100%)',
    cardShadow: '0 8px 24px -6px rgba(56, 42, 28, 0.09), 0 2px 6px -2px rgba(56, 42, 28, 0.04)',
  },
  SOLARIZED_INK: {
    bg: '#FDF6E3',
    surface: '#FFFCF2',
    surfaceElevated: '#FFFFFF',
    surfaceVariant: '#EEE8D5',
    border: '#DAD1B8',
    borderLight: '#E8E1CA',
    ink: '#073642',
    inkBold: '#002B36',
    inkMuted: '#4A5F66',
    muted: '#586E75',
    navyBanner: '#073642',
    navyBannerText: '#FDF6E3',
    teal: '#1D70AA',
    tealDark: '#165A8A',
    tealLight: '#E3F0F6',
    blueLight: '#EDF5F8',
    green: '#2B8A3E',
    greenDark: '#1E662C',
    greenLight: '#E6F4E8',
    amber: '#B58900',
    amberLight: '#FAF0CE',
    red: '#CB4B16',
    redLight: '#FCE8DF',
    primaryButtonBg: '#073642',
    primaryButtonText: '#FDF6E3',
    badgeSuccessBg: '#E6F4E8',
    badgeSuccessText: '#216D31',
    badgeWarningBg: '#FAF0CE',
    badgeWarningText: '#8A6700',
    badgeDangerBg: '#FCE8DF',
    badgeDangerText: '#A3370C',
    purple: '#6C71C4',
    purpleLight: '#ECECF9',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #002B36 0%, #073642 58%, #1D70AA 100%)',
    cardShadow: '0 6px 18px -6px rgba(0, 43, 54, 0.08), 0 2px 6px -2px rgba(0, 43, 54, 0.04)',
  },
  STONE_LINEN: {
    bg: '#F6F4F0',
    surface: '#FDFCFA',
    surfaceElevated: '#FFFFFF',
    surfaceVariant: '#ECE8E0',
    border: '#DAD4C8',
    borderLight: '#E7E2D8',
    ink: '#292524',
    inkBold: '#1C1917',
    inkMuted: '#57534E',
    muted: '#78716C',
    navyBanner: '#292524',
    navyBannerText: '#FAF8F5',
    teal: '#57534E',
    tealDark: '#44403C',
    tealLight: '#EEECE6',
    blueLight: '#F3F1EC',
    green: '#15803D',
    greenDark: '#14532D',
    greenLight: '#DCFCE7',
    amber: '#B45309',
    amberLight: '#FEF3C7',
    red: '#B91C1C',
    redLight: '#FEE2E2',
    primaryButtonBg: '#292524',
    primaryButtonText: '#FAF8F5',
    badgeSuccessBg: '#DCFCE7',
    badgeSuccessText: '#15803D',
    badgeWarningBg: '#FEF3C7',
    badgeWarningText: '#B45309',
    badgeDangerBg: '#FEE2E2',
    badgeDangerText: '#B91C1C',
    purple: '#6D28D9',
    purpleLight: '#F3E8FF',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #1C1917 0%, #292524 58%, #57534E 100%)',
    cardShadow: '0 6px 18px -6px rgba(41, 37, 36, 0.08), 0 2px 6px -2px rgba(41, 37, 36, 0.04)',
  },
  FOREST_SAGE: {
    bg: '#F4F7F5',
    surface: '#FFFFFF',
    surfaceElevated: '#FFFFFF',
    surfaceVariant: '#E8EFEA',
    border: '#C8D7CE',
    borderLight: '#D8E4DC',
    ink: '#15261C',
    inkBold: '#0A170E',
    inkMuted: '#4B6354',
    muted: '#576E60',
    navyBanner: '#173824',
    navyBannerText: '#FFFFFF',
    teal: '#15803D',
    tealDark: '#166534',
    tealLight: '#E2F4E9',
    blueLight: '#EDF7F1',
    green: '#16A34A',
    greenDark: '#14532D',
    greenLight: '#DCFCE7',
    amber: '#D97706',
    amberLight: '#FFFBEB',
    red: '#DC2626',
    redLight: '#FEE2E2',
    primaryButtonBg: '#15803D',
    primaryButtonText: '#FFFFFF',
    badgeSuccessBg: '#DCFCE7',
    badgeSuccessText: '#15803D',
    badgeWarningBg: '#FEF3C7',
    badgeWarningText: '#B45309',
    badgeDangerBg: '#FEE2E2',
    badgeDangerText: '#B91C1C',
    purple: '#6D28D9',
    purpleLight: '#F3E8FF',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #173824 0%, #165934 62%, #15803D 100%)',
    cardShadow: '0 8px 24px -6px rgba(23, 56, 36, 0.09), 0 2px 6px -2px rgba(23, 56, 36, 0.04)',
  },
  OCEAN_DUSK: {
    bg: '#F2F8F9',
    surface: '#FFFFFF',
    surfaceElevated: '#FFFFFF',
    surfaceVariant: '#E4F0F2',
    border: '#C2DCE0',
    borderLight: '#D7EAEB',
    ink: '#0F2933',
    inkBold: '#081B22',
    inkMuted: '#3E5B66',
    muted: '#4B6B76',
    navyBanner: '#11323F',
    navyBannerText: '#FFFFFF',
    teal: '#0E7490',
    tealDark: '#155E75',
    tealLight: '#E0F2FE',
    blueLight: '#ECF8FA',
    green: '#15803D',
    greenDark: '#14532D',
    greenLight: '#DCFCE7',
    amber: '#D97706',
    amberLight: '#FEF3C7',
    red: '#DC2626',
    redLight: '#FEE2E2',
    primaryButtonBg: '#0E7490',
    primaryButtonText: '#FFFFFF',
    badgeSuccessBg: '#DCFCE7',
    badgeSuccessText: '#15803D',
    badgeWarningBg: '#FEF3C7',
    badgeWarningText: '#B45309',
    badgeDangerBg: '#FEE2E2',
    badgeDangerText: '#B91C1C',
    purple: '#6D28D9',
    purpleLight: '#F3E8FF',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #081B22 0%, #11323F 55%, #0E7490 100%)',
    cardShadow: '0 8px 24px -6px rgba(15, 41, 51, 0.08), 0 2px 6px -2px rgba(15, 41, 51, 0.04)',
  },
  NORDIC_SLATE: {
    bg: '#F8FAFC',
    surface: '#FFFFFF',
    surfaceElevated: '#FFFFFF',
    surfaceVariant: '#F1F5F9',
    border: '#D5E1E7',
    borderLight: '#E2E8F0',
    ink: '#0F172A',
    inkBold: '#000000',
    inkMuted: '#475569',
    muted: '#64748B',
    navyBanner: '#17324D',
    navyBannerText: '#FFFFFF',
    teal: '#177E89',
    tealDark: '#12656D',
    tealLight: '#EAF6F6',
    blueLight: '#F3F7FA',
    green: '#247A55',
    greenDark: '#166534',
    greenLight: '#EEF8F2',
    amber: '#D97706',
    amberLight: '#FFF8E8',
    red: '#DC2626',
    redLight: '#FEE2E2',
    primaryButtonBg: '#17324D',
    primaryButtonText: '#FFFFFF',
    badgeSuccessBg: '#EEF8F2',
    badgeSuccessText: '#247A55',
    badgeWarningBg: '#FFF8E8',
    badgeWarningText: '#B45309',
    badgeDangerBg: '#FEE2E2',
    badgeDangerText: '#B91C1C',
    purple: '#6D28D9',
    purpleLight: '#F3E8FF',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #17324D 0%, #16546D 62%, #177E89 100%)',
    cardShadow: '0 8px 24px -6px rgba(15, 23, 42, 0.08), 0 2px 6px -2px rgba(15, 23, 42, 0.04)',
  },
  ROYAL_INDIGO: {
    bg: '#F6F7FB',
    surface: '#FFFFFF',
    surfaceElevated: '#FFFFFF',
    surfaceVariant: '#ECEFF9',
    border: '#CED5EC',
    borderLight: '#DDE3F4',
    ink: '#141930',
    inkBold: '#080D21',
    inkMuted: '#4C517B',
    muted: '#5A6484',
    navyBanner: '#1E1B4B',
    navyBannerText: '#FFFFFF',
    teal: '#4F46E5',
    tealDark: '#4338CA',
    tealLight: '#EEF2FF',
    blueLight: '#F5F7FF',
    green: '#16A34A',
    greenDark: '#14532D',
    greenLight: '#DCFCE7',
    amber: '#D97706',
    amberLight: '#FEF3C7',
    red: '#DC2626',
    redLight: '#FEE2E2',
    primaryButtonBg: '#4F46E5',
    primaryButtonText: '#FFFFFF',
    badgeSuccessBg: '#DCFCE7',
    badgeSuccessText: '#15803D',
    badgeWarningBg: '#FEF3C7',
    badgeWarningText: '#B45309',
    badgeDangerBg: '#FEE2E2',
    badgeDangerText: '#B91C1C',
    purple: '#7C3AED',
    purpleLight: '#F3E8FF',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #1E1B4B 0%, #312E81 58%, #4F46E5 100%)',
    cardShadow: '0 8px 24px -6px rgba(30, 27, 75, 0.09), 0 2px 6px -2px rgba(30, 27, 75, 0.04)',
  },
  TERRACOTTA_CLAY: {
    bg: '#FAF6F3',
    surface: '#FFFFFF',
    surfaceElevated: '#FFFCFA',
    surfaceVariant: '#F3EAE3',
    border: '#E3D3C7',
    borderLight: '#EDE2D9',
    ink: '#2C1E18',
    inkBold: '#1A100C',
    inkMuted: '#6B554B',
    muted: '#7D6559',
    navyBanner: '#3D231A',
    navyBannerText: '#FAF6F3',
    teal: '#B84A27',
    tealDark: '#963A1D',
    tealLight: '#FBEAE4',
    blueLight: '#FDF3EF',
    green: '#15803D',
    greenDark: '#14532D',
    greenLight: '#DCFCE7',
    amber: '#D97706',
    amberLight: '#FEF3C7',
    red: '#B91C1C',
    redLight: '#FEE2E2',
    primaryButtonBg: '#B84A27',
    primaryButtonText: '#FFFFFF',
    badgeSuccessBg: '#DCFCE7',
    badgeSuccessText: '#15803D',
    badgeWarningBg: '#FEF3C7',
    badgeWarningText: '#92400E',
    badgeDangerBg: '#FEE2E2',
    badgeDangerText: '#B91C1C',
    purple: '#7C3AED',
    purpleLight: '#F3E8FF',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #3D231A 0%, #6D3422 58%, #B84A27 100%)',
    cardShadow: '0 8px 24px -6px rgba(61, 35, 26, 0.08), 0 2px 6px -2px rgba(61, 35, 26, 0.04)',
  },
  ROSEWOOD_QUILL: {
    bg: '#FBF7F8',
    surface: '#FFFFFF',
    surfaceElevated: '#FFFFFF',
    surfaceVariant: '#F4EAEF',
    border: '#E4CFD8',
    borderLight: '#EEE0E6',
    ink: '#281620',
    inkBold: '#170B12',
    inkMuted: '#684B59',
    muted: '#7A5D6B',
    navyBanner: '#381928',
    navyBannerText: '#FBF7F8',
    teal: '#9D3558',
    tealDark: '#812846',
    tealLight: '#FBE9EF',
    blueLight: '#FDF2F6',
    green: '#15803D',
    greenDark: '#14532D',
    greenLight: '#DCFCE7',
    amber: '#D97706',
    amberLight: '#FEF3C7',
    red: '#BE123C',
    redLight: '#FFE4E6',
    primaryButtonBg: '#9D3558',
    primaryButtonText: '#FFFFFF',
    badgeSuccessBg: '#DCFCE7',
    badgeSuccessText: '#15803D',
    badgeWarningBg: '#FEF3C7',
    badgeWarningText: '#B45309',
    badgeDangerBg: '#FFE4E6',
    badgeDangerText: '#BE123C',
    purple: '#7C3AED',
    purpleLight: '#F3E8FF',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #381928 0%, #662441 58%, #9D3558 100%)',
    cardShadow: '0 8px 24px -6px rgba(56, 25, 40, 0.08), 0 2px 6px -2px rgba(56, 25, 40, 0.04)',
  },
  MIDNIGHT_AMBER: {
    bg: '#F7F7F5',
    surface: '#FFFFFF',
    surfaceElevated: '#FFFFFF',
    surfaceVariant: '#EEEEEC',
    border: '#D6D5D0',
    borderLight: '#E6E5E0',
    ink: '#1F242D',
    inkBold: '#0F1318',
    inkMuted: '#535A64',
    muted: '#636A75',
    navyBanner: '#1E242E',
    navyBannerText: '#FDFBF7',
    teal: '#9A6700',
    tealDark: '#7D5200',
    tealLight: '#FEF5DF',
    blueLight: '#F9F6EC',
    green: '#15803D',
    greenDark: '#14532D',
    greenLight: '#DCFCE7',
    amber: '#B45309',
    amberLight: '#FEF3C7',
    red: '#DC2626',
    redLight: '#FEE2E2',
    primaryButtonBg: '#1E242E',
    primaryButtonText: '#FDFBF7',
    badgeSuccessBg: '#DCFCE7',
    badgeSuccessText: '#15803D',
    badgeWarningBg: '#FEF3C7',
    badgeWarningText: '#92400E',
    badgeDangerBg: '#FEE2E2',
    badgeDangerText: '#B91C1C',
    purple: '#6D28D9',
    purpleLight: '#F3E8FF',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #1E242E 0%, #3E3929 58%, #9A6700 100%)',
    cardShadow: '0 8px 24px -6px rgba(30, 36, 46, 0.08), 0 2px 6px -2px rgba(30, 36, 46, 0.04)',
  },
  OLED_OBSIDIAN: {
    bg: '#F9FAFB',
    surface: '#FFFFFF',
    surfaceElevated: '#FFFFFF',
    surfaceVariant: '#F3F4F6',
    border: '#D1D5DB',
    borderLight: '#E5E7EB',
    ink: '#111827',
    inkBold: '#030712',
    inkMuted: '#4B5563',
    muted: '#6B7280',
    navyBanner: '#111827',
    navyBannerText: '#FFFFFF',
    teal: '#2563EB',
    tealDark: '#1D4ED8',
    tealLight: '#EFF6FF',
    blueLight: '#F8FAFC',
    green: '#16A34A',
    greenDark: '#14532D',
    greenLight: '#DCFCE7',
    amber: '#D97706',
    amberLight: '#FEF3C7',
    red: '#DC2626',
    redLight: '#FEE2E2',
    primaryButtonBg: '#111827',
    primaryButtonText: '#FFFFFF',
    badgeSuccessBg: '#DCFCE7',
    badgeSuccessText: '#15803D',
    badgeWarningBg: '#FEF3C7',
    badgeWarningText: '#B45309',
    badgeDangerBg: '#FEE2E2',
    badgeDangerText: '#B91C1C',
    purple: '#6D28D9',
    purpleLight: '#F3E8FF',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #111827 0%, #1E293B 60%, #1D4ED8 100%)',
    cardShadow: '0 8px 24px -6px rgba(17, 24, 39, 0.08), 0 2px 6px -2px rgba(17, 24, 39, 0.04)',
  },
};

const DARK_PALETTES: Record<ColorSchemePreset, ExamColorPalette> = {
  MINIMAL: {
    bg: '#131519',
    surface: '#1B1E24',
    surfaceElevated: '#23272F',
    surfaceVariant: '#20242C',
    border: '#2F343F',
    borderLight: '#272B35',
    ink: '#D5D9E0',
    inkBold: '#F1F3F6',
    inkMuted: '#9198A3',
    muted: '#9198A3',
    navyBanner: '#1D222B',
    navyBannerText: '#F1F3F6',
    teal: '#638FB3',
    tealDark: '#93BBE0',
    tealLight: '#202B36',
    blueLight: '#1A232C',
    green: '#34A877',
    greenDark: '#6EE7B7',
    greenLight: '#132D22',
    amber: '#D49B35',
    amberLight: '#2E220D',
    red: '#E06666',
    redLight: '#321616',
    primaryButtonBg: '#4F7696',
    primaryButtonText: '#F8FAFC',
    badgeSuccessBg: '#132D22',
    badgeSuccessText: '#6EE7B7',
    badgeWarningBg: '#2E220D',
    badgeWarningText: '#FCD34D',
    badgeDangerBg: '#321616',
    badgeDangerText: '#FCA5A5',
    purple: '#A78BFA',
    purpleLight: '#2E1065',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #131519 0%, #1D222B 60%, #344B60 100%)',
    cardShadow: '0 10px 28px -6px rgba(0, 0, 0, 0.45), 0 2px 8px -2px rgba(0, 0, 0, 0.3)',
  },
  EYE_COMFORT: {
    bg: '#181612',
    surface: '#221F19',
    surfaceElevated: '#2B2720',
    surfaceVariant: '#26221C',
    border: '#3C362C',
    borderLight: '#312C24',
    ink: '#D9D1C1',
    inkBold: '#F2ECE0',
    inkMuted: '#9D9484',
    muted: '#9D9484',
    navyBanner: '#2A261E',
    navyBannerText: '#F2ECE0',
    teal: '#7B9460',
    tealDark: '#A7BF8A',
    tealLight: '#2B3122',
    blueLight: '#24291D',
    green: '#5FA872',
    greenDark: '#8FD1A0',
    greenLight: '#1B2E20',
    amber: '#D49E48',
    amberLight: '#342812',
    red: '#D97268',
    redLight: '#361D1A',
    primaryButtonBg: '#576B40',
    primaryButtonText: '#F7F4EC',
    badgeSuccessBg: '#1B2E20',
    badgeSuccessText: '#8FD1A0',
    badgeWarningBg: '#342812',
    badgeWarningText: '#E8C27A',
    badgeDangerBg: '#361D1A',
    badgeDangerText: '#EDA098',
    purple: '#C4B5FD',
    purpleLight: '#2E2333',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #181612 0%, #2A261E 58%, #475734 100%)',
    cardShadow: '0 10px 28px -6px rgba(0, 0, 0, 0.48), 0 2px 8px -2px rgba(0, 0, 0, 0.3)',
  },
  WARM_PAPER: {
    bg: '#1A1612',
    surface: '#241F1A',
    surfaceElevated: '#2E2721',
    surfaceVariant: '#2A231C',
    border: '#42372C',
    borderLight: '#382E24',
    ink: '#DED3C4',
    inkBold: '#FDF8F0',
    inkMuted: '#A09280',
    muted: '#A09280',
    navyBanner: '#332617',
    navyBannerText: '#FDF8F0',
    teal: '#C98738',
    // [DEPRECATED 2026-12-01] Reason: #D97706 had muted contrast on dark tealLight; raised to #E7AD62 matching Android WarmPaperDarkPalette. Restore if: darker amber accent is required.
    // tealDark: '#D97706',
    tealDark: '#E7AD62',
    tealLight: '#382711',
    blueLight: '#291E10',
    green: '#4ADE80',
    greenDark: '#86EFAC',
    greenLight: '#15331C',
    amber: '#FBBF24',
    amberLight: '#3B250B',
    red: '#F87171',
    redLight: '#3D1212',
    primaryButtonBg: '#945D1E',
    primaryButtonText: '#FDF8F0',
    badgeSuccessBg: '#0F3B1E',
    badgeSuccessText: '#86EFAC',
    badgeWarningBg: '#3D2307',
    badgeWarningText: '#FDE68A',
    badgeDangerBg: '#3D1111',
    badgeDangerText: '#FCA5A5',
    purple: '#C4B5FD',
    purpleLight: '#2E1065',
    onAccentText: '#14100C',
    heroGradient: 'linear-gradient(135deg, #241F1A 0%, #3E2C1B 60%, #634217 100%)',
    cardShadow: '0 10px 28px -6px rgba(0, 0, 0, 0.5), 0 2px 8px -2px rgba(0, 0, 0, 0.32)',
  },
  SOLARIZED_INK: {
    bg: '#002B36',
    surface: '#073642',
    surfaceElevated: '#0C4352',
    surfaceVariant: '#093B48',
    border: '#1A5260',
    borderLight: '#124452',
    ink: '#CBD5D6',
    inkBold: '#FDF6E3',
    inkMuted: '#93A1A1',
    muted: '#93A1A1',
    navyBanner: '#093E4D',
    navyBannerText: '#FDF6E3',
    teal: '#339FC7',
    tealDark: '#73C7E6',
    tealLight: '#0C4859',
    blueLight: '#093E4E',
    green: '#40C057',
    greenDark: '#86EFAC',
    greenLight: '#093E2B',
    amber: '#EAB308',
    amberLight: '#392B09',
    red: '#F87171',
    redLight: '#3D1919',
    primaryButtonBg: '#187294',
    primaryButtonText: '#FDF6E3',
    badgeSuccessBg: '#0B462D',
    badgeSuccessText: '#86EFAC',
    badgeWarningBg: '#3E2D07',
    badgeWarningText: '#FDE68A',
    badgeDangerBg: '#421818',
    badgeDangerText: '#FCA5A5',
    purple: '#A5B4FC',
    purpleLight: '#1E2452',
    onAccentText: '#002B36',
    heroGradient: 'linear-gradient(135deg, #002B36 0%, #093E4D 58%, #2082A6 100%)',
    cardShadow: '0 10px 28px -6px rgba(0, 0, 0, 0.52), 0 2px 8px -2px rgba(0, 0, 0, 0.34)',
  },
  STONE_LINEN: {
    bg: '#161513',
    surface: '#201E1B',
    surfaceElevated: '#2A2723',
    surfaceVariant: '#262320',
    border: '#3A352F',
    borderLight: '#2F2B26',
    ink: '#D6D3CD',
    inkBold: '#F5F3EE',
    inkMuted: '#A8A29E',
    muted: '#A8A29E',
    navyBanner: '#26231F',
    navyBannerText: '#F5F3EE',
    teal: '#9E968F',
    tealDark: '#C4BDB7',
    tealLight: '#2D2A25',
    blueLight: '#24211D',
    green: '#4ADE80',
    greenDark: '#86EFAC',
    greenLight: '#14311E',
    amber: '#FBBF24',
    amberLight: '#36240B',
    red: '#F87171',
    redLight: '#361414',
    primaryButtonBg: '#78716C',
    primaryButtonText: '#FAF8F5',
    badgeSuccessBg: '#113820',
    badgeSuccessText: '#86EFAC',
    badgeWarningBg: '#3D2408',
    badgeWarningText: '#FDE68A',
    badgeDangerBg: '#3D1111',
    badgeDangerText: '#FCA5A5',
    purple: '#C4B5FD',
    purpleLight: '#2E1065',
    onAccentText: '#161513',
    heroGradient: 'linear-gradient(135deg, #161513 0%, #26231F 58%, #44403C 100%)',
    cardShadow: '0 10px 28px -6px rgba(0, 0, 0, 0.5), 0 2px 8px -2px rgba(0, 0, 0, 0.32)',
  },
  FOREST_SAGE: {
    bg: '#0C1610',
    surface: '#14241B',
    surfaceElevated: '#1B3125',
    surfaceVariant: '#172C20',
    border: '#264433',
    borderLight: '#203B2C',
    ink: '#C8DBD0',
    inkBold: '#F0FDF4',
    inkMuted: '#81A08E',
    muted: '#81A08E',
    navyBanner: '#123420',
    navyBannerText: '#F0FDF4',
    teal: '#48A86C',
    // [DEPRECATED 2026-12-01] Reason: #2F7248 had low contrast on dark Forest Sage cards; raised to #78D19A matching Android ForestSageDarkPalette. Restore if: darker green accent is required.
    // tealDark: '#2F7248',
    tealDark: '#78D19A',
    tealLight: '#133621',
    blueLight: '#0F2B1A',
    green: '#34D399',
    greenDark: '#86EFAC',
    greenLight: '#0E301F',
    amber: '#FBBF24',
    amberLight: '#382309',
    red: '#F87171',
    redLight: '#381212',
    primaryButtonBg: '#2D7549',
    primaryButtonText: '#F0FDF4',
    badgeSuccessBg: '#0E3A20',
    badgeSuccessText: '#86EFAC',
    badgeWarningBg: '#3D2307',
    badgeWarningText: '#FDE68A',
    badgeDangerBg: '#3D1111',
    badgeDangerText: '#FCA5A5',
    purple: '#C4B5FD',
    purpleLight: '#2E1065',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #14241B 0%, #173B25 60%, #165B33 100%)',
    cardShadow: '0 10px 28px -6px rgba(0, 0, 0, 0.5), 0 2px 8px -2px rgba(0, 0, 0, 0.32)',
  },
  OCEAN_DUSK: {
    bg: '#08141A',
    surface: '#10222B',
    surfaceElevated: '#162E3A',
    surfaceVariant: '#132833',
    border: '#214252',
    borderLight: '#1A3644',
    ink: '#CBE2EC',
    inkBold: '#F0F9FF',
    inkMuted: '#7FA6B8',
    muted: '#7FA6B8',
    navyBanner: '#113240',
    navyBannerText: '#F0F9FF',
    teal: '#24A4C4',
    tealDark: '#6ED0E8',
    tealLight: '#113444',
    blueLight: '#0D2A37',
    green: '#34D399',
    greenDark: '#6EE7B7',
    greenLight: '#0D3122',
    amber: '#FBBF24',
    amberLight: '#362209',
    red: '#F87171',
    redLight: '#381313',
    primaryButtonBg: '#0B7591',
    primaryButtonText: '#F0F9FF',
    badgeSuccessBg: '#0B3A26',
    badgeSuccessText: '#6EE7B7',
    badgeWarningBg: '#3C2507',
    badgeWarningText: '#FDE68A',
    badgeDangerBg: '#3D1111',
    badgeDangerText: '#FCA5A5',
    purple: '#C4B5FD',
    purpleLight: '#2E1065',
    onAccentText: '#08141A',
    heroGradient: 'linear-gradient(135deg, #08141A 0%, #113240 58%, #0E84A1 100%)',
    cardShadow: '0 10px 28px -6px rgba(0, 0, 0, 0.52), 0 2px 8px -2px rgba(0, 0, 0, 0.34)',
  },
  NORDIC_SLATE: {
    bg: '#0F172A',
    surface: '#1E293B',
    surfaceElevated: '#273549',
    surfaceVariant: '#28364A',
    border: '#334155',
    borderLight: '#2E3E52',
    ink: '#CBD5E1',
    inkBold: '#F8FAFC',
    inkMuted: '#94A3B8',
    muted: '#94A3B8',
    navyBanner: '#1E3A5F',
    navyBannerText: '#F8FAFC',
    teal: '#38BDF8',
    // [DEPRECATED 2026-12-01] Reason: #0284C7 had low dark-surface foreground contrast (~3.2:1); raised to accessible sky tone. Restore if: darker tealDark accent is required.
    // tealDark: '#0284C7',
    tealDark: '#7DD3FC',
    tealLight: '#162B3F',
    blueLight: '#132235',
    green: '#34D399',
    greenDark: '#6EE7B7',
    greenLight: '#132F23',
    amber: '#FBBF24',
    amberLight: '#38230D',
    red: '#F87171',
    redLight: '#381414',
    primaryButtonBg: '#38BDF8',
    primaryButtonText: '#0F172A',
    badgeSuccessBg: '#064E3B',
    badgeSuccessText: '#6EE7B7',
    badgeWarningBg: '#451A03',
    badgeWarningText: '#FCD34D',
    badgeDangerBg: '#450A0A',
    badgeDangerText: '#FCA5A5',
    purple: '#A78BFA',
    purpleLight: '#2E1065',
    onAccentText: '#0F172A',
    heroGradient: 'linear-gradient(135deg, #0F172A 0%, #172E4E 60%, #0E4D6E 100%)',
    cardShadow: '0 10px 28px -6px rgba(0, 0, 0, 0.45), 0 2px 8px -2px rgba(0, 0, 0, 0.3)',
  },
  ROYAL_INDIGO: {
    bg: '#0A0C1A',
    surface: '#13172E',
    surfaceElevated: '#1B2142',
    surfaceVariant: '#171C38',
    border: '#28325B',
    borderLight: '#222B4D',
    ink: '#C7CFEE',
    inkBold: '#F5F7FF',
    inkMuted: '#838EB8',
    muted: '#838EB8',
    navyBanner: '#191F44',
    navyBannerText: '#F5F7FF',
    teal: '#727EE6',
    // [DEPRECATED 2026-12-01] Reason: #6366F1 had reduced contrast on dark surfaces; raised to #A2ABF7 matching Android RoyalIndigoDarkPalette. Restore if: darker indigo accent is required.
    // tealDark: '#6366F1',
    tealDark: '#A2ABF7',
    tealLight: '#1E234D',
    blueLight: '#16193A',
    green: '#34D399',
    greenDark: '#86EFAC',
    greenLight: '#0F2F1F',
    amber: '#FBBF24',
    amberLight: '#372208',
    red: '#F87171',
    redLight: '#381212',
    primaryButtonBg: '#525EC7',
    primaryButtonText: '#F5F7FF',
    badgeSuccessBg: '#0E3821',
    badgeSuccessText: '#86EFAC',
    badgeWarningBg: '#3B2308',
    badgeWarningText: '#FDE68A',
    badgeDangerBg: '#3B1111',
    badgeDangerText: '#FCA5A5',
    purple: '#C4B5FD',
    purpleLight: '#2E1065',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #13172E 0%, #1E1B4B 58%, #3730A3 100%)',
    cardShadow: '0 10px 28px -6px rgba(0, 0, 0, 0.52), 0 2px 8px -2px rgba(0, 0, 0, 0.35)',
  },
  TERRACOTTA_CLAY: {
    bg: '#17110F',
    surface: '#221916',
    surfaceElevated: '#2C201C',
    surfaceVariant: '#271D19',
    border: '#423029',
    borderLight: '#362721',
    ink: '#E3D3CB',
    inkBold: '#FAF2EE',
    inkMuted: '#A89086',
    muted: '#A89086',
    navyBanner: '#331F18',
    navyBannerText: '#FAF2EE',
    teal: '#DC6D48',
    tealDark: '#F29A7D',
    tealLight: '#3A2018',
    blueLight: '#2E1A14',
    green: '#4ADE80',
    greenDark: '#86EFAC',
    greenLight: '#14321D',
    amber: '#FBBF24',
    amberLight: '#39230A',
    red: '#F87171',
    redLight: '#3B1212',
    primaryButtonBg: '#AE4421',
    primaryButtonText: '#FAF2EE',
    badgeSuccessBg: '#0F381E',
    badgeSuccessText: '#86EFAC',
    badgeWarningBg: '#3E2307',
    badgeWarningText: '#FDE68A',
    badgeDangerBg: '#3E1212',
    badgeDangerText: '#FCA5A5',
    purple: '#C4B5FD',
    purpleLight: '#2E1065',
    onAccentText: '#FFFFFF',
    heroGradient: 'linear-gradient(135deg, #17110F 0%, #331F18 58%, #8E3B20 100%)',
    cardShadow: '0 10px 28px -6px rgba(0, 0, 0, 0.5), 0 2px 8px -2px rgba(0, 0, 0, 0.32)',
  },
  ROSEWOOD_QUILL: {
    bg: '#150D12',
    surface: '#20141B',
    surfaceElevated: '#2B1B24',
    surfaceVariant: '#261820',
    border: '#422937',
    borderLight: '#35212C',
    ink: '#E4D1DA',
    inkBold: '#FCEEF2',
    inkMuted: '#A98B9A',
    muted: '#A98B9A',
    navyBanner: '#331827',
    navyBannerText: '#FCEEF2',
    teal: '#D6678A',
    tealDark: '#ED9BB5',
    tealLight: '#3A1C2B',
    blueLight: '#2E1622',
    green: '#4ADE80',
    greenDark: '#86EFAC',
    greenLight: '#13311F',
    amber: '#FBBF24',
    amberLight: '#382209',
    red: '#FB7185',
    redLight: '#3B121B',
    primaryButtonBg: '#A63B5D',
    primaryButtonText: '#FCEEF2',
    badgeSuccessBg: '#0E3820',
    badgeSuccessText: '#86EFAC',
    badgeWarningBg: '#3C2307',
    badgeWarningText: '#FDE68A',
    badgeDangerBg: '#40121E',
    badgeDangerText: '#FDA4AF',
    purple: '#DDD6FE',
    purpleLight: '#2E1065',
    onAccentText: '#150D12',
    heroGradient: 'linear-gradient(135deg, #150D12 0%, #331827 58%, #8F3251 100%)',
    cardShadow: '0 10px 28px -6px rgba(0, 0, 0, 0.52), 0 2px 8px -2px rgba(0, 0, 0, 0.34)',
  },
  MIDNIGHT_AMBER: {
    bg: '#111317',
    surface: '#191C22',
    surfaceElevated: '#22262E',
    surfaceVariant: '#1E222A',
    border: '#313744',
    borderLight: '#272C36',
    ink: '#D7DBE2',
    inkBold: '#FAF9F5',
    inkMuted: '#959CA8',
    muted: '#959CA8',
    navyBanner: '#1E232D',
    navyBannerText: '#FAF9F5',
    teal: '#C99422',
    tealDark: '#E9BC58',
    tealLight: '#2D2514',
    blueLight: '#231E14',
    green: '#34D399',
    greenDark: '#6EE7B7',
    greenLight: '#112C20',
    amber: '#FBBF24',
    amberLight: '#362309',
    red: '#F87171',
    redLight: '#381313',
    primaryButtonBg: '#8B610B',
    primaryButtonText: '#FAF9F5',
    badgeSuccessBg: '#0D3723',
    badgeSuccessText: '#6EE7B7',
    badgeWarningBg: '#3B2407',
    badgeWarningText: '#FDE68A',
    badgeDangerBg: '#3B1212',
    badgeDangerText: '#FCA5A5',
    purple: '#C4B5FD',
    purpleLight: '#2E1065',
    onAccentText: '#111317',
    heroGradient: 'linear-gradient(135deg, #111317 0%, #1E232D 58%, #7D580E 100%)',
    cardShadow: '0 10px 28px -6px rgba(0, 0, 0, 0.52), 0 2px 8px -2px rgba(0, 0, 0, 0.34)',
  },
  OLED_OBSIDIAN: {
    bg: '#000000',
    surface: '#101010',
    surfaceElevated: '#181818',
    surfaceVariant: '#141414',
    border: '#2C2C2C',
    borderLight: '#222222',
    ink: '#E4E4E4',
    inkBold: '#FFFFFF',
    inkMuted: '#A1A1AA',
    muted: '#A1A1AA',
    navyBanner: '#121212',
    navyBannerText: '#FFFFFF',
    teal: '#4BA2CC',
    // [DEPRECATED 2026-12-01] Reason: #0284C7 had low contrast on pure OLED dark surfaces; raised to #83C9EB matching Android OledObsidianDarkPalette. Restore if: darker cyan accent is required.
    // tealDark: '#0284C7',
    tealDark: '#83C9EB',
    tealLight: '#142433',
    blueLight: '#0F1822',
    green: '#34D399',
    greenDark: '#86EFAC',
    greenLight: '#0D281C',
    amber: '#FBBF24',
    amberLight: '#2E1C06',
    red: '#F87171',
    redLight: '#2E0C0C',
    primaryButtonBg: '#2A7396',
    primaryButtonText: '#FFFFFF',
    badgeSuccessBg: '#09311E',
    badgeSuccessText: '#86EFAC',
    badgeWarningBg: '#321A04',
    badgeWarningText: '#FDE68A',
    badgeDangerBg: '#320B0B',
    badgeDangerText: '#FCA5A5',
    purple: '#C4B5FD',
    purpleLight: '#2E1065',
    onAccentText: '#000000',
    heroGradient: 'linear-gradient(135deg, #101010 0%, #182234 62%, #1D4ED8 100%)',
    cardShadow: '0 10px 28px -6px rgba(0, 0, 0, 0.65), 0 2px 8px -2px rgba(0, 0, 0, 0.45)',
  },
};

export function resolvePalette(preset: ColorSchemePreset, isDark: boolean): ExamColorPalette {
  const safePreset: ColorSchemePreset = ALL_COLOR_SCHEME_PRESETS.includes(preset)
    ? preset
    : 'MINIMAL';
  return isDark ? DARK_PALETTES[safePreset] : LIGHT_PALETTES[safePreset];
}
