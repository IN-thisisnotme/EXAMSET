package com.example.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.core.graphics.toColorInt
import com.example.data.ColorSchemePreset

// ---------------------------------------------------------------------------
// Nordic Slate Palette (Base Classic)
// ---------------------------------------------------------------------------
val ExamNavy = Color(0xFF17324D)
val ExamNavyDark = Color(0xFF0F2133)
val ExamTeal = Color(0xFF177E89)
val ExamTealDark = Color(0xFF12656D)
val ExamTealLight = Color(0xFFEAF6F6)
val ExamBlueLight = Color(0xFFF3F7FA)

val ExamInk = Color(0xFF0F172A)
val ExamPureBlack = Color(0xFF000000)
val ExamMuted = Color(0xFF64748B)
val ExamBorder = Color(0xFFD5E1E7)
val ExamBorderLight = Color(0xFFE2E8F0)
val ExamWhite = Color(0xFFFFFFFF)
val ExamBackground = Color(0xFFF8FAFC)
val ExamSurfaceVariant = Color(0xFFF1F5F9)

val ExamGreen = Color(0xFF247A55)
val ExamGreenLight = Color(0xFFEEF8F2)
val ExamAmber = Color(0xFFD97706)
val ExamAmberLight = Color(0xFFFFF8E8)
val ExamRed = Color(0xFFDC2626)
val ExamRedLight = Color(0xFFFEE2E2)

val DarkExamBackground = Color(0xFF0F172A)
val DarkExamSurface = Color(0xFF1E293B)
val DarkExamSurfaceElevated = Color(0xFF273549)
val DarkExamSurfaceVariant = Color(0xFF28364A)
val DarkExamBorder = Color(0xFF334155)
val DarkExamBorderLight = Color(0xFF2E3E52)

val DarkExamInk = Color(0xFFCBD5E1)
val DarkExamInkBold = Color(0xFFF8FAFC)
val DarkExamMuted = Color(0xFF94A3B8)

val DarkExamNavyBanner = Color(0xFF1E3A5F)
val DarkExamNavyBannerText = Color(0xFFF8FAFC)
val DarkExamTeal = Color(0xFF38BDF8)
// [DEPRECATED 2026-12-01] Reason: 0xFF0284C7 had low dark-surface contrast; raised to accessible sky tone while keeping tealDark brighter in dark presets.
// val DarkExamTealDark = Color(0xFF0284C7)
val DarkExamTealDark = Color(0xFF7DD3FC)
val DarkExamTealLight = Color(0xFF162B3F)
val DarkExamBlueLight = Color(0xFF132235)

val DarkExamGreen = Color(0xFF34D399)
val DarkExamGreenLight = Color(0xFF132F23)
val DarkExamAmber = Color(0xFFFBBF24)
val DarkExamAmberLight = Color(0xFF38230D)
val DarkExamRed = Color(0xFFF87171)
val DarkExamRedLight = Color(0xFF381414)

@Immutable
data class ExamColorPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceVariant: Color,
    val border: Color,
    val borderLight: Color,
    val ink: Color,
    val inkBold: Color,
    val muted: Color,
    val navyBanner: Color,
    val navyBannerText: Color,
    val teal: Color,
    val tealDark: Color,
    val tealLight: Color,
    val blueLight: Color,
    val green: Color,
    val greenLight: Color,
    val amber: Color,
    val amberLight: Color,
    val red: Color,
    val redLight: Color,
    val printPaperBg: Color,
    val printPaperBorder: Color,
    val printPaperText: Color,
    val primaryButtonBg: Color,
    val primaryButtonText: Color,
    val secondaryButtonBg: Color,
    val secondaryButtonText: Color,
    val badgeSuccessBg: Color,
    val badgeSuccessText: Color,
    val badgeWarningBg: Color,
    val badgeWarningText: Color,
    val badgeDangerBg: Color,
    val badgeDangerText: Color
) {
    val inkMuted: Color get() = muted
    val yellow: Color get() = amber
    val yellowLight: Color get() = amberLight
    val accentPrimary: Color get() = teal
    val accentMutedBg: Color get() = tealLight
    val infoBadgeBg: Color get() = blueLight
    val infoBadgeText: Color get() = tealDark
}

// ---------------------------------------------------------------------------
// 1. Nordic Slate Palette (Default Balanced)
// ---------------------------------------------------------------------------
val NordicSlateLightPalette = ExamColorPalette(
    isDark = false,
    background = ExamBackground,
    surface = ExamWhite,
    surfaceElevated = ExamWhite,
    surfaceVariant = ExamSurfaceVariant,
    border = ExamBorder,
    borderLight = ExamBorderLight,
    ink = ExamInk,
    inkBold = ExamPureBlack,
    muted = ExamMuted,
    navyBanner = ExamNavy,
    navyBannerText = ExamWhite,
    teal = ExamTeal,
    tealDark = ExamTealDark,
    tealLight = ExamTealLight,
    blueLight = ExamBlueLight,
    green = ExamGreen,
    greenLight = ExamGreenLight,
    amber = ExamAmber,
    amberLight = ExamAmberLight,
    red = ExamRed,
    redLight = ExamRedLight,
    printPaperBg = ExamWhite,
    printPaperBorder = Color(0xFF334155),
    printPaperText = ExamPureBlack,
    primaryButtonBg = ExamNavy,
    primaryButtonText = ExamWhite,
    secondaryButtonBg = ExamSurfaceVariant,
    secondaryButtonText = ExamInk,
    badgeSuccessBg = ExamGreenLight,
    badgeSuccessText = ExamGreen,
    badgeWarningBg = ExamAmberLight,
    badgeWarningText = Color(0xFFB45309),
    badgeDangerBg = ExamRedLight,
    badgeDangerText = Color(0xFFB91C1C)
)

val NordicSlateDarkPalette = ExamColorPalette(
    isDark = true,
    background = DarkExamBackground,
    surface = DarkExamSurface,
    surfaceElevated = DarkExamSurfaceElevated,
    surfaceVariant = DarkExamSurfaceVariant,
    border = DarkExamBorder,
    borderLight = DarkExamBorderLight,
    ink = DarkExamInk,
    inkBold = DarkExamInkBold,
    muted = DarkExamMuted,
    navyBanner = DarkExamNavyBanner,
    navyBannerText = DarkExamNavyBannerText,
    teal = DarkExamTeal,
    tealDark = DarkExamTealDark,
    tealLight = DarkExamTealLight,
    blueLight = DarkExamBlueLight,
    green = DarkExamGreen,
    greenLight = DarkExamGreenLight,
    amber = DarkExamAmber,
    amberLight = DarkExamAmberLight,
    red = DarkExamRed,
    redLight = DarkExamRedLight,
    printPaperBg = Color(0xFF1A2330),
    printPaperBorder = Color(0xFF475569),
    printPaperText = Color(0xFFF1F5F9),
    primaryButtonBg = DarkExamTeal,
    primaryButtonText = Color(0xFF0F172A),
    secondaryButtonBg = DarkExamSurfaceElevated,
    secondaryButtonText = DarkExamInkBold,
    badgeSuccessBg = Color(0xFF064E3B),
    badgeSuccessText = Color(0xFF6EE7B7),
    badgeWarningBg = Color(0xFF451A03),
    badgeWarningText = Color(0xFFFCD34D),
    badgeDangerBg = Color(0xFF450A0A),
    badgeDangerText = Color(0xFFFCA5A5)
)

// ---------------------------------------------------------------------------
// 0. Minimal Palette (Default Light & Dark - Community-Style Eye-Safe Minimal)
// ---------------------------------------------------------------------------
val MinimalLightPalette = ExamColorPalette(
    isDark = false,
    background = Color(0xFFF6F7F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFECEEF2),
    border = Color(0xFFDDE1E7),
    borderLight = Color(0xFFEAEDF1),
    ink = Color(0xFF24292F),
    inkBold = Color(0xFF111418),
    muted = Color(0xFF636C76),
    navyBanner = Color(0xFF1F242B),
    navyBannerText = Color(0xFFF6F8FA),
    teal = Color(0xFF3B5B75),
    tealDark = Color(0xFF2B4559),
    tealLight = Color(0xFFEAF0F5),
    blueLight = Color(0xFFF1F5F8),
    green = Color(0xFF247A55),
    greenLight = Color(0xFFEEF8F2),
    amber = Color(0xFFB45309),
    amberLight = Color(0xFFFFF8E8),
    red = Color(0xFFC53030),
    redLight = Color(0xFFFDECEC),
    printPaperBg = Color(0xFFFFFFFF),
    printPaperBorder = Color(0xFF3B434E),
    printPaperText = Color(0xFF111418),
    primaryButtonBg = Color(0xFF1F242B),
    primaryButtonText = Color(0xFFFFFFFF),
    secondaryButtonBg = Color(0xFFECEEF2),
    secondaryButtonText = Color(0xFF24292F),
    badgeSuccessBg = Color(0xFFEEF8F2),
    badgeSuccessText = Color(0xFF247A55),
    badgeWarningBg = Color(0xFFFFF8E8),
    badgeWarningText = Color(0xFFB45309),
    badgeDangerBg = Color(0xFFFDECEC),
    badgeDangerText = Color(0xFFC53030)
)

val MinimalDarkPalette = ExamColorPalette(
    isDark = true,
    background = Color(0xFF131519),
    surface = Color(0xFF1B1E24),
    surfaceElevated = Color(0xFF23272F),
    surfaceVariant = Color(0xFF20242C),
    border = Color(0xFF2F343F),
    borderLight = Color(0xFF272B35),
    ink = Color(0xFFD5D9E0),
    inkBold = Color(0xFFF1F3F6),
    muted = Color(0xFF9198A3),
    navyBanner = Color(0xFF1D222B),
    navyBannerText = Color(0xFFF1F3F6),
    teal = Color(0xFF638FB3),
    tealDark = Color(0xFF93BBE0),
    tealLight = Color(0xFF202B36),
    blueLight = Color(0xFF1A232C),
    green = Color(0xFF34A877),
    greenLight = Color(0xFF132D22),
    amber = Color(0xFFD49B35),
    amberLight = Color(0xFF2E220D),
    red = Color(0xFFE06666),
    redLight = Color(0xFF321616),
    printPaperBg = Color(0xFF1B1E24),
    printPaperBorder = Color(0xFF3F4654),
    printPaperText = Color(0xFFF1F3F6),
    primaryButtonBg = Color(0xFF4F7696),
    primaryButtonText = Color(0xFFF8FAFC),
    secondaryButtonBg = Color(0xFF252932),
    secondaryButtonText = Color(0xFFE5E7EB),
    badgeSuccessBg = Color(0xFF132D22),
    badgeSuccessText = Color(0xFF6EE7B7),
    badgeWarningBg = Color(0xFF2E220D),
    badgeWarningText = Color(0xFFFCD34D),
    badgeDangerBg = Color(0xFF321616),
    badgeDangerText = Color(0xFFFCA5A5)
)

// Default aliases point to Minimal for both Light & Dark modes
val LightExamColorPalette = MinimalLightPalette
val DarkExamColorPalette = MinimalDarkPalette

// ---------------------------------------------------------------------------
// 0b. Eye Shield Palette (Blue-Light Reduced Warm Cream & Soft Olive-Sepia)
// ---------------------------------------------------------------------------
val EyeComfortLightPalette = ExamColorPalette(
    isDark = false,
    background = Color(0xFFF5EFE2),
    surface = Color(0xFFFAF6EC),
    surfaceElevated = Color(0xFFFFFCF4),
    surfaceVariant = Color(0xFFEDE4D2),
    border = Color(0xFFD9CEB8),
    borderLight = Color(0xFFE6DEC9),
    ink = Color(0xFF2E2A22),
    inkBold = Color(0xFF1F1C16),
    muted = Color(0xFF6E6759),
    navyBanner = Color(0xFF363125),
    navyBannerText = Color(0xFFFAF6EC),
    teal = Color(0xFF5A6E43),
    tealDark = Color(0xFF475734),
    tealLight = Color(0xFFE7ECDC),
    blueLight = Color(0xFFEDF0E4),
    green = Color(0xFF3B7A4A),
    greenLight = Color(0xFFE7F2E7),
    amber = Color(0xFFA66B1F),
    amberLight = Color(0xFFF7EBD2),
    red = Color(0xFFB5423A),
    redLight = Color(0xFFF8E3E1),
    printPaperBg = Color(0xFFFAF6EC),
    printPaperBorder = Color(0xFF4C4536),
    printPaperText = Color(0xFF1F1C16),
    primaryButtonBg = Color(0xFF5A6E43),
    primaryButtonText = Color(0xFFFAF6EC),
    secondaryButtonBg = Color(0xFFEDE4D2),
    secondaryButtonText = Color(0xFF2E2A22),
    badgeSuccessBg = Color(0xFFE7F2E7),
    badgeSuccessText = Color(0xFF2F693D),
    badgeWarningBg = Color(0xFFF7EBD2),
    badgeWarningText = Color(0xFF8C5612),
    badgeDangerBg = Color(0xFFF8E3E1),
    badgeDangerText = Color(0xFF9E332B)
)

val EyeComfortDarkPalette = ExamColorPalette(
    isDark = true,
    background = Color(0xFF181612),
    surface = Color(0xFF221F19),
    surfaceElevated = Color(0xFF2B2720),
    surfaceVariant = Color(0xFF26221C),
    border = Color(0xFF3C362C),
    borderLight = Color(0xFF312C24),
    ink = Color(0xFFD9D1C1),
    inkBold = Color(0xFFF2ECE0),
    muted = Color(0xFF9D9484),
    navyBanner = Color(0xFF2A261E),
    navyBannerText = Color(0xFFF2ECE0),
    teal = Color(0xFF7B9460),
    tealDark = Color(0xFFA7BF8A),
    tealLight = Color(0xFF2B3122),
    blueLight = Color(0xFF24291D),
    green = Color(0xFF5FA872),
    greenLight = Color(0xFF1B2E20),
    amber = Color(0xFFD49E48),
    amberLight = Color(0xFF342812),
    red = Color(0xFFD97268),
    redLight = Color(0xFF361D1A),
    printPaperBg = Color(0xFF221F19),
    printPaperBorder = Color(0xFF4D4538),
    printPaperText = Color(0xFFF2ECE0),
    primaryButtonBg = Color(0xFF576B40),
    primaryButtonText = Color(0xFFF7F4EC),
    secondaryButtonBg = Color(0xFF2B2720),
    secondaryButtonText = Color(0xFFF2ECE0),
    badgeSuccessBg = Color(0xFF1B2E20),
    badgeSuccessText = Color(0xFF8FD1A0),
    badgeWarningBg = Color(0xFF342812),
    badgeWarningText = Color(0xFFE8C27A),
    badgeDangerBg = Color(0xFF361D1A),
    badgeDangerText = Color(0xFFEDA098)
)

// ---------------------------------------------------------------------------
// 2. Warm Paper Palette (Gentle Parchment / Eye Comfort)
// ---------------------------------------------------------------------------
val WarmPaperLightPalette = ExamColorPalette(
    isDark = false,
    background = Color(0xFFFAF7F2),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFDF9),
    surfaceVariant = Color(0xFFF3EDE2),
    border = Color(0xFFE4D8C5),
    borderLight = Color(0xFFECE3D4),
    ink = Color(0xFF2C241B),
    inkBold = Color(0xFF1B150E),
    muted = Color(0xFF7C6F5E),
    navyBanner = Color(0xFF382A1C),
    navyBannerText = Color(0xFFFAF7F2),
    teal = Color(0xFFB45309), // Terracotta/Amber accent
    tealDark = Color(0xFF92400E),
    tealLight = Color(0xFFFEF3C7),
    blueLight = Color(0xFFFFFBEB),
    green = Color(0xFF15803D),
    greenLight = Color(0xFFDCFCE7),
    amber = Color(0xFFD97706),
    amberLight = Color(0xFFFEF3C7),
    red = Color(0xFFB91C1C),
    redLight = Color(0xFFFEE2E2),
    printPaperBg = Color(0xFFFFFDF9),
    printPaperBorder = Color(0xFF44392E),
    printPaperText = Color(0xFF1B150E),
    primaryButtonBg = Color(0xFFB45309),
    primaryButtonText = Color(0xFFFFFFFF),
    secondaryButtonBg = Color(0xFFF3EDE2),
    secondaryButtonText = Color(0xFF2C241B),
    badgeSuccessBg = Color(0xFFDCFCE7),
    badgeSuccessText = Color(0xFF15803D),
    badgeWarningBg = Color(0xFFFEF3C7),
    badgeWarningText = Color(0xFF92400E),
    badgeDangerBg = Color(0xFFFEE2E2),
    badgeDangerText = Color(0xFFB91C1C)
)

val WarmPaperDarkPalette = ExamColorPalette(
    isDark = true,
    background = Color(0xFF1A1612), // Warm dark espresso
    surface = Color(0xFF241F1A),
    surfaceElevated = Color(0xFF2E2721),
    surfaceVariant = Color(0xFF2A231C),
    border = Color(0xFF42372C),
    borderLight = Color(0xFF382E24),
    ink = Color(0xFFDED3C4),
    inkBold = Color(0xFFFDF8F0),
    muted = Color(0xFFA09280),
    navyBanner = Color(0xFF332617),
    navyBannerText = Color(0xFFFDF8F0),
    teal = Color(0xFFC98738),
    tealDark = Color(0xFFE7AD62),
    tealLight = Color(0xFF382711),
    blueLight = Color(0xFF291E10),
    green = Color(0xFF4ADE80),
    greenLight = Color(0xFF15331C),
    amber = Color(0xFFFBBF24),
    amberLight = Color(0xFF3B250B),
    red = Color(0xFFF87171),
    redLight = Color(0xFF3D1212),
    printPaperBg = Color(0xFF231E18),
    printPaperBorder = Color(0xFF554637),
    printPaperText = Color(0xFFFDF8F0),
    primaryButtonBg = Color(0xFF945D1E),
    primaryButtonText = Color(0xFFFDF8F0),
    secondaryButtonBg = Color(0xFF2E2721),
    secondaryButtonText = Color(0xFFFDF8F0),
    badgeSuccessBg = Color(0xFF0F3B1E),
    badgeSuccessText = Color(0xFF86EFAC),
    badgeWarningBg = Color(0xFF3D2307),
    badgeWarningText = Color(0xFFFDE68A),
    badgeDangerBg = Color(0xFF3D1111),
    badgeDangerText = Color(0xFFFCA5A5)
)

// ---------------------------------------------------------------------------
// 3. Forest Sage Palette (Calm Botanical Emerald & Eucalyptus)
// ---------------------------------------------------------------------------
val ForestSageLightPalette = ExamColorPalette(
    isDark = false,
    background = Color(0xFFF4F7F5),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE8EFEA),
    border = Color(0xFFC8D7CE),
    borderLight = Color(0xFFD8E4DC),
    ink = Color(0xFF15261C),
    inkBold = Color(0xFF0A170E),
    muted = Color(0xFF576E60),
    navyBanner = Color(0xFF173824),
    navyBannerText = Color(0xFFFFFFFF),
    teal = Color(0xFF15803D), // Sage green
    tealDark = Color(0xFF166534),
    tealLight = Color(0xFFE2F4E9),
    blueLight = Color(0xFFEDF7F1),
    green = Color(0xFF16A34A),
    greenLight = Color(0xFFDCFCE7),
    amber = Color(0xFFD97706),
    amberLight = Color(0xFFFFFBEB),
    red = Color(0xFFDC2626),
    redLight = Color(0xFFFEE2E2),
    printPaperBg = Color(0xFFFFFFFF),
    printPaperBorder = Color(0xFF334A3C),
    printPaperText = Color(0xFF0A170E),
    primaryButtonBg = Color(0xFF15803D),
    primaryButtonText = Color(0xFFFFFFFF),
    secondaryButtonBg = Color(0xFFE8EFEA),
    secondaryButtonText = Color(0xFF15261C),
    badgeSuccessBg = Color(0xFFDCFCE7),
    badgeSuccessText = Color(0xFF15803D),
    badgeWarningBg = Color(0xFFFEF3C7),
    badgeWarningText = Color(0xFFB45309),
    badgeDangerBg = Color(0xFFFEE2E2),
    badgeDangerText = Color(0xFFB91C1C)
)

val ForestSageDarkPalette = ExamColorPalette(
    isDark = true,
    background = Color(0xFF0C1610), // Deep evergreen forest night
    surface = Color(0xFF14241B),
    surfaceElevated = Color(0xFF1B3125),
    surfaceVariant = Color(0xFF172C20),
    border = Color(0xFF264433),
    borderLight = Color(0xFF203B2C),
    ink = Color(0xFFC8DBD0),
    inkBold = Color(0xFFF0FDF4),
    muted = Color(0xFF81A08E),
    navyBanner = Color(0xFF123420),
    navyBannerText = Color(0xFFF0FDF4),
    teal = Color(0xFF48A86C), // Accessible eucalyptus leaf
    // [DEPRECATED 2026-12-01] Reason: 0xFF2F7248 rendered ~2.1:1 on Forest Sage dark cards/badges. Raised for >=4.5:1 dark readability.
    // tealDark = Color(0xFF2F7248),
    tealDark = Color(0xFF78D19A),
    tealLight = Color(0xFF133621),
    blueLight = Color(0xFF0F2B1A),
    green = Color(0xFF34D399),
    greenLight = Color(0xFF0E301F),
    amber = Color(0xFFFBBF24),
    amberLight = Color(0xFF382309),
    red = Color(0xFFF87171),
    redLight = Color(0xFF381212),
    printPaperBg = Color(0xFF16261D),
    printPaperBorder = Color(0xFF3B5B47),
    printPaperText = Color(0xFFF0FDF4),
    primaryButtonBg = Color(0xFF2D7549),
    primaryButtonText = Color(0xFFF0FDF4),
    secondaryButtonBg = Color(0xFF1B3125),
    secondaryButtonText = Color(0xFFF0FDF4),
    badgeSuccessBg = Color(0xFF0E3A20),
    badgeSuccessText = Color(0xFF86EFAC),
    badgeWarningBg = Color(0xFF3D2307),
    badgeWarningText = Color(0xFFFDE68A),
    badgeDangerBg = Color(0xFF3D1111),
    badgeDangerText = Color(0xFFFCA5A5)
)

// ---------------------------------------------------------------------------
// 4. Royal Indigo Palette (Academic Deep Navy & Violet)
// ---------------------------------------------------------------------------
val RoyalIndigoLightPalette = ExamColorPalette(
    isDark = false,
    background = Color(0xFFF6F7FB),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFECEFF9),
    border = Color(0xFFCED5EC),
    borderLight = Color(0xFFDDE3F4),
    ink = Color(0xFF141930),
    inkBold = Color(0xFF080D21),
    muted = Color(0xFF5A6484),
    navyBanner = Color(0xFF1E1B4B), // Deep indigo-navy
    navyBannerText = Color(0xFFFFFFFF),
    teal = Color(0xFF4F46E5), // Rich indigo
    tealDark = Color(0xFF4338CA),
    tealLight = Color(0xFFEEF2FF),
    blueLight = Color(0xFFF5F7FF),
    green = Color(0xFF16A34A),
    greenLight = Color(0xFFDCFCE7),
    amber = Color(0xFFD97706),
    amberLight = Color(0xFFFEF3C7),
    red = Color(0xFFDC2626),
    redLight = Color(0xFFFEE2E2),
    printPaperBg = Color(0xFFFFFFFF),
    printPaperBorder = Color(0xFF313959),
    printPaperText = Color(0xFF080D21),
    primaryButtonBg = Color(0xFF4F46E5),
    primaryButtonText = Color(0xFFFFFFFF),
    secondaryButtonBg = Color(0xFFECEFF9),
    secondaryButtonText = Color(0xFF141930),
    badgeSuccessBg = Color(0xFFDCFCE7),
    badgeSuccessText = Color(0xFF15803D),
    badgeWarningBg = Color(0xFFFEF3C7),
    badgeWarningText = Color(0xFFB45309),
    badgeDangerBg = Color(0xFFFEE2E2),
    badgeDangerText = Color(0xFFB91C1C)
)

val RoyalIndigoDarkPalette = ExamColorPalette(
    isDark = true,
    background = Color(0xFF0A0C1A), // Midnight indigo
    surface = Color(0xFF13172E),
    surfaceElevated = Color(0xFF1B2142),
    surfaceVariant = Color(0xFF171C38),
    border = Color(0xFF28325B),
    borderLight = Color(0xFF222B4D),
    ink = Color(0xFFC7CFEE),
    inkBold = Color(0xFFF5F7FF),
    muted = Color(0xFF838EB8),
    navyBanner = Color(0xFF191F44),
    navyBannerText = Color(0xFFF5F7FF),
    teal = Color(0xFF727EE6), // Accessible Linear indigo
    tealDark = Color(0xFFA2ABF7),
    tealLight = Color(0xFF1E234D),
    blueLight = Color(0xFF16193A),
    green = Color(0xFF34D399),
    greenLight = Color(0xFF0F2F1F),
    amber = Color(0xFFFBBF24),
    amberLight = Color(0xFF372208),
    red = Color(0xFFF87171),
    redLight = Color(0xFF381212),
    printPaperBg = Color(0xFF151933),
    printPaperBorder = Color(0xFF384478),
    printPaperText = Color(0xFFF5F7FF),
    primaryButtonBg = Color(0xFF525EC7),
    primaryButtonText = Color(0xFFF5F7FF),
    secondaryButtonBg = Color(0xFF1B2142),
    secondaryButtonText = Color(0xFFF5F7FF),
    badgeSuccessBg = Color(0xFF0E3821),
    badgeSuccessText = Color(0xFF86EFAC),
    badgeWarningBg = Color(0xFF3B2308),
    badgeWarningText = Color(0xFFFDE68A),
    badgeDangerBg = Color(0xFF3B1111),
    badgeDangerText = Color(0xFFFCA5A5)
)

// ---------------------------------------------------------------------------
// 5. OLED Obsidian Palette (True Pitch Black & Titanium)
// ---------------------------------------------------------------------------
val OledObsidianLightPalette = ExamColorPalette(
    isDark = false,
    background = Color(0xFFF9FAFB),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF3F4F6),
    border = Color(0xFFD1D5DB),
    borderLight = Color(0xFFE5E7EB),
    ink = Color(0xFF111827),
    inkBold = Color(0xFF030712),
    muted = Color(0xFF6B7280),
    navyBanner = Color(0xFF111827),
    navyBannerText = Color(0xFFFFFFFF),
    teal = Color(0xFF2563EB), // Electric cobalt
    tealDark = Color(0xFF1D4ED8),
    tealLight = Color(0xFFEFF6FF),
    blueLight = Color(0xFFF8FAFC),
    green = Color(0xFF16A34A),
    greenLight = Color(0xFFDCFCE7),
    amber = Color(0xFFD97706),
    amberLight = Color(0xFFFEF3C7),
    red = Color(0xFFDC2626),
    redLight = Color(0xFFFEE2E2),
    printPaperBg = Color(0xFFFFFFFF),
    printPaperBorder = Color(0xFF374151),
    printPaperText = Color(0xFF030712),
    primaryButtonBg = Color(0xFF111827),
    primaryButtonText = Color(0xFFFFFFFF),
    secondaryButtonBg = Color(0xFFF3F4F6),
    secondaryButtonText = Color(0xFF111827),
    badgeSuccessBg = Color(0xFFDCFCE7),
    badgeSuccessText = Color(0xFF15803D),
    badgeWarningBg = Color(0xFFFEF3C7),
    badgeWarningText = Color(0xFFB45309),
    badgeDangerBg = Color(0xFFFEE2E2),
    badgeDangerText = Color(0xFFB91C1C)
)

val OledObsidianDarkPalette = ExamColorPalette(
    isDark = true,
    background = Color(0xFF000000), // True AMOLED pitch black
    surface = Color(0xFF101010),
    surfaceElevated = Color(0xFF181818),
    surfaceVariant = Color(0xFF141414),
    border = Color(0xFF2C2C2C),
    borderLight = Color(0xFF222222),
    ink = Color(0xFFE4E4E4),
    inkBold = Color(0xFFFFFFFF),
    muted = Color(0xFFA1A1AA),
    navyBanner = Color(0xFF121212),
    navyBannerText = Color(0xFFFFFFFF),
    teal = Color(0xFF4BA2CC),
    tealDark = Color(0xFF83C9EB),
    tealLight = Color(0xFF142433),
    blueLight = Color(0xFF0F1822),
    green = Color(0xFF34D399),
    greenLight = Color(0xFF0D281C),
    amber = Color(0xFFFBBF24),
    amberLight = Color(0xFF2E1C06),
    red = Color(0xFFF87171),
    redLight = Color(0xFF2E0C0C),
    printPaperBg = Color(0xFF121212),
    printPaperBorder = Color(0xFF3F3F46),
    printPaperText = Color(0xFFF4F4F5),
    primaryButtonBg = Color(0xFF2A7396),
    primaryButtonText = Color(0xFFFFFFFF),
    secondaryButtonBg = Color(0xFF181818),
    secondaryButtonText = Color(0xFFFFFFFF),
    badgeSuccessBg = Color(0xFF09311E),
    badgeSuccessText = Color(0xFF86EFAC),
    badgeWarningBg = Color(0xFF321A04),
    badgeWarningText = Color(0xFFFDE68A),
    badgeDangerBg = Color(0xFF320B0B),
    badgeDangerText = Color(0xFFFCA5A5)
)

// ---------------------------------------------------------------------------
// 6. Stone Linen Palette (Architectural Greige & Warm Espresso)
// ---------------------------------------------------------------------------
val StoneLinenLightPalette = ExamColorPalette(
    isDark = false,
    background = Color(0xFFF6F4F0),
    surface = Color(0xFFFDFCFA),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFECE8E0),
    border = Color(0xFFDAD4C8),
    borderLight = Color(0xFFE7E2D8),
    ink = Color(0xFF292524),
    inkBold = Color(0xFF1C1917),
    muted = Color(0xFF78716C),
    navyBanner = Color(0xFF292524),
    navyBannerText = Color(0xFFFAF8F5),
    teal = Color(0xFF57534E),
    tealDark = Color(0xFF44403C),
    tealLight = Color(0xFFEEECE6),
    blueLight = Color(0xFFF3F1EC),
    green = Color(0xFF15803D),
    greenLight = Color(0xFFDCFCE7),
    amber = Color(0xFFB45309),
    amberLight = Color(0xFFFEF3C7),
    red = Color(0xFFB91C1C),
    redLight = Color(0xFFFEE2E2),
    printPaperBg = Color(0xFFFDFCFA),
    printPaperBorder = Color(0xFF44403C),
    printPaperText = Color(0xFF1C1917),
    primaryButtonBg = Color(0xFF292524),
    primaryButtonText = Color(0xFFFAF8F5),
    secondaryButtonBg = Color(0xFFECE8E0),
    secondaryButtonText = Color(0xFF292524),
    badgeSuccessBg = Color(0xFFDCFCE7),
    badgeSuccessText = Color(0xFF15803D),
    badgeWarningBg = Color(0xFFFEF3C7),
    badgeWarningText = Color(0xFFB45309),
    badgeDangerBg = Color(0xFFFEE2E2),
    badgeDangerText = Color(0xFFB91C1C)
)

val StoneLinenDarkPalette = ExamColorPalette(
    isDark = true,
    background = Color(0xFF161513),
    surface = Color(0xFF201E1B),
    surfaceElevated = Color(0xFF2A2723),
    surfaceVariant = Color(0xFF262320),
    border = Color(0xFF3A352F),
    borderLight = Color(0xFF2F2B26),
    ink = Color(0xFFD6D3CD),
    inkBold = Color(0xFFF5F3EE),
    muted = Color(0xFFA8A29E),
    navyBanner = Color(0xFF26231F),
    navyBannerText = Color(0xFFF5F3EE),
    teal = Color(0xFF9E968F),
    tealDark = Color(0xFFC4BDB7),
    tealLight = Color(0xFF2D2A25),
    blueLight = Color(0xFF24211D),
    green = Color(0xFF4ADE80),
    greenLight = Color(0xFF14311E),
    amber = Color(0xFFFBBF24),
    amberLight = Color(0xFF36240B),
    red = Color(0xFFF87171),
    redLight = Color(0xFF361414),
    printPaperBg = Color(0xFF201E1B),
    printPaperBorder = Color(0xFF57534E),
    printPaperText = Color(0xFFF5F3EE),
    primaryButtonBg = Color(0xFF78716C),
    primaryButtonText = Color(0xFFFAF8F5),
    secondaryButtonBg = Color(0xFF2A2723),
    secondaryButtonText = Color(0xFFF5F3EE),
    badgeSuccessBg = Color(0xFF113820),
    badgeSuccessText = Color(0xFF86EFAC),
    badgeWarningBg = Color(0xFF3D2408),
    badgeWarningText = Color(0xFFFDE68A),
    badgeDangerBg = Color(0xFF3D1111),
    badgeDangerText = Color(0xFFFCA5A5)
)

// ---------------------------------------------------------------------------
// 7. Solarized Ink Palette (Classic Reading Cream & Precision Cyan-Slate)
// ---------------------------------------------------------------------------
val SolarizedInkLightPalette = ExamColorPalette(
    isDark = false,
    background = Color(0xFFFDF6E3),
    surface = Color(0xFFFFFCF2),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEEE8D5),
    border = Color(0xFFDAD1B8),
    borderLight = Color(0xFFE8E1CA),
    ink = Color(0xFF073642),
    inkBold = Color(0xFF002B36),
    muted = Color(0xFF586E75),
    navyBanner = Color(0xFF073642),
    navyBannerText = Color(0xFFFDF6E3),
    teal = Color(0xFF1D70AA),
    tealDark = Color(0xFF165A8A),
    tealLight = Color(0xFFE3F0F6),
    blueLight = Color(0xFFEDF5F8),
    green = Color(0xFF2B8A3E),
    greenLight = Color(0xFFE6F4E8),
    amber = Color(0xFFB58900),
    amberLight = Color(0xFFFAF0CE),
    red = Color(0xFFCB4B16),
    redLight = Color(0xFFFCE8DF),
    printPaperBg = Color(0xFFFFFCF2),
    printPaperBorder = Color(0xFF073642),
    printPaperText = Color(0xFF002B36),
    primaryButtonBg = Color(0xFF073642),
    primaryButtonText = Color(0xFFFDF6E3),
    secondaryButtonBg = Color(0xFFEEE8D5),
    secondaryButtonText = Color(0xFF073642),
    badgeSuccessBg = Color(0xFFE6F4E8),
    badgeSuccessText = Color(0xFF216D31),
    badgeWarningBg = Color(0xFFFAF0CE),
    badgeWarningText = Color(0xFF8A6700),
    badgeDangerBg = Color(0xFFFCE8DF),
    badgeDangerText = Color(0xFFA3370C)
)

val SolarizedInkDarkPalette = ExamColorPalette(
    isDark = true,
    background = Color(0xFF002B36),
    surface = Color(0xFF073642),
    surfaceElevated = Color(0xFF0C4352),
    surfaceVariant = Color(0xFF093B48),
    border = Color(0xFF1A5260),
    borderLight = Color(0xFF124452),
    ink = Color(0xFFCBD5D6),
    inkBold = Color(0xFFFDF6E3),
    muted = Color(0xFF93A1A1),
    navyBanner = Color(0xFF093E4D),
    navyBannerText = Color(0xFFFDF6E3),
    teal = Color(0xFF339FC7),
    tealDark = Color(0xFF73C7E6),
    tealLight = Color(0xFF0C4859),
    blueLight = Color(0xFF093E4E),
    green = Color(0xFF40C057),
    greenLight = Color(0xFF093E2B),
    amber = Color(0xFFEAB308),
    amberLight = Color(0xFF392B09),
    red = Color(0xFFF87171),
    redLight = Color(0xFF3D1919),
    printPaperBg = Color(0xFF073642),
    printPaperBorder = Color(0xFF286475),
    printPaperText = Color(0xFFFDF6E3),
    primaryButtonBg = Color(0xFF187294),
    primaryButtonText = Color(0xFFFDF6E3),
    secondaryButtonBg = Color(0xFF0C4352),
    secondaryButtonText = Color(0xFFFDF6E3),
    badgeSuccessBg = Color(0xFF0B462D),
    badgeSuccessText = Color(0xFF86EFAC),
    badgeWarningBg = Color(0xFF3E2D07),
    badgeWarningText = Color(0xFFFDE68A),
    badgeDangerBg = Color(0xFF421818),
    badgeDangerText = Color(0xFFFCA5A5)
)

// ---------------------------------------------------------------------------
// 8. Ocean Dusk Palette (Coastal Sea-Glass & Deep Marine)
// ---------------------------------------------------------------------------
val OceanDuskLightPalette = ExamColorPalette(
    isDark = false,
    background = Color(0xFFF2F8F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE4F0F2),
    border = Color(0xFFC2DCE0),
    borderLight = Color(0xFFD7EAEB),
    ink = Color(0xFF0F2933),
    inkBold = Color(0xFF081B22),
    muted = Color(0xFF4B6B76),
    navyBanner = Color(0xFF11323F),
    navyBannerText = Color(0xFFFFFFFF),
    teal = Color(0xFF0E7490),
    tealDark = Color(0xFF155E75),
    tealLight = Color(0xFFE0F2FE),
    blueLight = Color(0xFFECF8FA),
    green = Color(0xFF15803D),
    greenLight = Color(0xFFDCFCE7),
    amber = Color(0xFFD97706),
    amberLight = Color(0xFFFEF3C7),
    red = Color(0xFFDC2626),
    redLight = Color(0xFFFEE2E2),
    printPaperBg = Color(0xFFFFFFFF),
    printPaperBorder = Color(0xFF164E63),
    printPaperText = Color(0xFF081B22),
    primaryButtonBg = Color(0xFF0E7490),
    primaryButtonText = Color(0xFFFFFFFF),
    secondaryButtonBg = Color(0xFFE4F0F2),
    secondaryButtonText = Color(0xFF0F2933),
    badgeSuccessBg = Color(0xFFDCFCE7),
    badgeSuccessText = Color(0xFF15803D),
    badgeWarningBg = Color(0xFFFEF3C7),
    badgeWarningText = Color(0xFFB45309),
    badgeDangerBg = Color(0xFFFEE2E2),
    badgeDangerText = Color(0xFFB91C1C)
)

val OceanDuskDarkPalette = ExamColorPalette(
    isDark = true,
    background = Color(0xFF08141A),
    surface = Color(0xFF10222B),
    surfaceElevated = Color(0xFF162E3A),
    surfaceVariant = Color(0xFF132833),
    border = Color(0xFF214252),
    borderLight = Color(0xFF1A3644),
    ink = Color(0xFFCBE2EC),
    inkBold = Color(0xFFF0F9FF),
    muted = Color(0xFF7FA6B8),
    navyBanner = Color(0xFF113240),
    navyBannerText = Color(0xFFF0F9FF),
    teal = Color(0xFF24A4C4),
    tealDark = Color(0xFF6ED0E8),
    tealLight = Color(0xFF113444),
    blueLight = Color(0xFF0D2A37),
    green = Color(0xFF34D399),
    greenLight = Color(0xFF0D3122),
    amber = Color(0xFFFBBF24),
    amberLight = Color(0xFF362209),
    red = Color(0xFFF87171),
    redLight = Color(0xFF381313),
    printPaperBg = Color(0xFF10222B),
    printPaperBorder = Color(0xFF2B5569),
    printPaperText = Color(0xFFF0F9FF),
    primaryButtonBg = Color(0xFF0B7591),
    primaryButtonText = Color(0xFFF0F9FF),
    secondaryButtonBg = Color(0xFF162E3A),
    secondaryButtonText = Color(0xFFF0F9FF),
    badgeSuccessBg = Color(0xFF0B3A26),
    badgeSuccessText = Color(0xFF6EE7B7),
    badgeWarningBg = Color(0xFF3C2507),
    badgeWarningText = Color(0xFFFDE68A),
    badgeDangerBg = Color(0xFF3D1111),
    badgeDangerText = Color(0xFFFCA5A5)
)

// ---------------------------------------------------------------------------
// 9. Terracotta Clay Palette (Warm Limestone & Burnt Sienna)
// ---------------------------------------------------------------------------
val TerracottaClayLightPalette = ExamColorPalette(
    isDark = false,
    background = Color(0xFFFAF6F3),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFCFA),
    surfaceVariant = Color(0xFFF3EAE3),
    border = Color(0xFFE3D3C7),
    borderLight = Color(0xFFEDE2D9),
    ink = Color(0xFF2C1E18),
    inkBold = Color(0xFF1A100C),
    muted = Color(0xFF7D6559),
    navyBanner = Color(0xFF3D231A),
    navyBannerText = Color(0xFFFAF6F3),
    teal = Color(0xFFB84A27),
    tealDark = Color(0xFF963A1D),
    tealLight = Color(0xFFFBEAE4),
    blueLight = Color(0xFFFDF3EF),
    green = Color(0xFF15803D),
    greenLight = Color(0xFFDCFCE7),
    amber = Color(0xFFD97706),
    amberLight = Color(0xFFFEF3C7),
    red = Color(0xFFB91C1C),
    redLight = Color(0xFFFEE2E2),
    printPaperBg = Color(0xFFFFFFFF),
    printPaperBorder = Color(0xFF54352A),
    printPaperText = Color(0xFF1A100C),
    primaryButtonBg = Color(0xFFB84A27),
    primaryButtonText = Color(0xFFFFFFFF),
    secondaryButtonBg = Color(0xFFF3EAE3),
    secondaryButtonText = Color(0xFF2C1E18),
    badgeSuccessBg = Color(0xFFDCFCE7),
    badgeSuccessText = Color(0xFF15803D),
    badgeWarningBg = Color(0xFFFEF3C7),
    badgeWarningText = Color(0xFF92400E),
    badgeDangerBg = Color(0xFFFEE2E2),
    badgeDangerText = Color(0xFFB91C1C)
)

val TerracottaClayDarkPalette = ExamColorPalette(
    isDark = true,
    background = Color(0xFF17110F),
    surface = Color(0xFF221916),
    surfaceElevated = Color(0xFF2C201C),
    surfaceVariant = Color(0xFF271D19),
    border = Color(0xFF423029),
    borderLight = Color(0xFF362721),
    ink = Color(0xFFE3D3CB),
    inkBold = Color(0xFFFAF2EE),
    muted = Color(0xFFA89086),
    navyBanner = Color(0xFF331F18),
    navyBannerText = Color(0xFFFAF2EE),
    teal = Color(0xFFDC6D48),
    tealDark = Color(0xFFF29A7D),
    tealLight = Color(0xFF3A2018),
    blueLight = Color(0xFF2E1A14),
    green = Color(0xFF4ADE80),
    greenLight = Color(0xFF14321D),
    amber = Color(0xFFFBBF24),
    amberLight = Color(0xFF39230A),
    red = Color(0xFFF87171),
    redLight = Color(0xFF3B1212),
    printPaperBg = Color(0xFF221916),
    printPaperBorder = Color(0xFF5A4037),
    printPaperText = Color(0xFFFAF2EE),
    primaryButtonBg = Color(0xFFAE4421),
    primaryButtonText = Color(0xFFFAF2EE),
    secondaryButtonBg = Color(0xFF2C201C),
    secondaryButtonText = Color(0xFFFAF2EE),
    badgeSuccessBg = Color(0xFF0F381E),
    badgeSuccessText = Color(0xFF86EFAC),
    badgeWarningBg = Color(0xFF3E2307),
    badgeWarningText = Color(0xFFFDE68A),
    badgeDangerBg = Color(0xFF3E1212),
    badgeDangerText = Color(0xFFFCA5A5)
)

// ---------------------------------------------------------------------------
// 10. Rosewood Quill Palette (Editorial Ivory & Muted Burgundy Ink)
// ---------------------------------------------------------------------------
val RosewoodQuillLightPalette = ExamColorPalette(
    isDark = false,
    background = Color(0xFFFBF7F8),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF4EAEF),
    border = Color(0xFFE4CFD8),
    borderLight = Color(0xFFEEE0E6),
    ink = Color(0xFF281620),
    inkBold = Color(0xFF170B12),
    muted = Color(0xFF7A5D6B),
    navyBanner = Color(0xFF381928),
    navyBannerText = Color(0xFFFBF7F8),
    teal = Color(0xFF9D3558),
    tealDark = Color(0xFF812846),
    tealLight = Color(0xFFFBE9EF),
    blueLight = Color(0xFFFDF2F6),
    green = Color(0xFF15803D),
    greenLight = Color(0xFFDCFCE7),
    amber = Color(0xFFD97706),
    amberLight = Color(0xFFFEF3C7),
    red = Color(0xFFBE123C),
    redLight = Color(0xFFFFE4E6),
    printPaperBg = Color(0xFFFFFFFF),
    printPaperBorder = Color(0xFF4F2B3D),
    printPaperText = Color(0xFF170B12),
    primaryButtonBg = Color(0xFF9D3558),
    primaryButtonText = Color(0xFFFFFFFF),
    secondaryButtonBg = Color(0xFFF4EAEF),
    secondaryButtonText = Color(0xFF281620),
    badgeSuccessBg = Color(0xFFDCFCE7),
    badgeSuccessText = Color(0xFF15803D),
    badgeWarningBg = Color(0xFFFEF3C7),
    badgeWarningText = Color(0xFFB45309),
    badgeDangerBg = Color(0xFFFFE4E6),
    badgeDangerText = Color(0xFFBE123C)
)

val RosewoodQuillDarkPalette = ExamColorPalette(
    isDark = true,
    background = Color(0xFF150D12),
    surface = Color(0xFF20141B),
    surfaceElevated = Color(0xFF2B1B24),
    surfaceVariant = Color(0xFF261820),
    border = Color(0xFF422937),
    borderLight = Color(0xFF35212C),
    ink = Color(0xFFE4D1DA),
    inkBold = Color(0xFFFCEEF2),
    muted = Color(0xFFA98B9A),
    navyBanner = Color(0xFF331827),
    navyBannerText = Color(0xFFFCEEF2),
    teal = Color(0xFFD6678A),
    tealDark = Color(0xFFED9BB5),
    tealLight = Color(0xFF3A1C2B),
    blueLight = Color(0xFF2E1622),
    green = Color(0xFF4ADE80),
    greenLight = Color(0xFF13311F),
    amber = Color(0xFFFBBF24),
    amberLight = Color(0xFF382209),
    red = Color(0xFFFB7185),
    redLight = Color(0xFF3B121B),
    printPaperBg = Color(0xFF20141B),
    printPaperBorder = Color(0xFF5B3A4C),
    printPaperText = Color(0xFFFCEEF2),
    primaryButtonBg = Color(0xFFA63B5D),
    primaryButtonText = Color(0xFFFCEEF2),
    secondaryButtonBg = Color(0xFF2B1B24),
    secondaryButtonText = Color(0xFFFCEEF2),
    badgeSuccessBg = Color(0xFF0E3820),
    badgeSuccessText = Color(0xFF86EFAC),
    badgeWarningBg = Color(0xFF3C2307),
    badgeWarningText = Color(0xFFFDE68A),
    badgeDangerBg = Color(0xFF40121E),
    badgeDangerText = Color(0xFFFDA4AF)
)

// ---------------------------------------------------------------------------
// 11. Midnight Gold Palette (Warm Slate & Refined Brass Studio)
// ---------------------------------------------------------------------------
val MidnightAmberLightPalette = ExamColorPalette(
    isDark = false,
    background = Color(0xFFF7F7F5),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEEEEEC),
    border = Color(0xFFD6D5D0),
    borderLight = Color(0xFFE6E5E0),
    ink = Color(0xFF1F242D),
    inkBold = Color(0xFF0F1318),
    muted = Color(0xFF636A75),
    navyBanner = Color(0xFF1E242E),
    navyBannerText = Color(0xFFFDFBF7),
    teal = Color(0xFF9A6700),
    tealDark = Color(0xFF7D5200),
    tealLight = Color(0xFFFEF5DF),
    blueLight = Color(0xFFF9F6EC),
    green = Color(0xFF15803D),
    greenLight = Color(0xFFDCFCE7),
    amber = Color(0xFFB45309),
    amberLight = Color(0xFFFEF3C7),
    red = Color(0xFFDC2626),
    redLight = Color(0xFFFEE2E2),
    printPaperBg = Color(0xFFFFFFFF),
    printPaperBorder = Color(0xFF333B47),
    printPaperText = Color(0xFF0F1318),
    primaryButtonBg = Color(0xFF1E242E),
    primaryButtonText = Color(0xFFFDFBF7),
    secondaryButtonBg = Color(0xFFEEEEEC),
    secondaryButtonText = Color(0xFF1F242D),
    badgeSuccessBg = Color(0xFFDCFCE7),
    badgeSuccessText = Color(0xFF15803D),
    badgeWarningBg = Color(0xFFFEF3C7),
    badgeWarningText = Color(0xFF92400E),
    badgeDangerBg = Color(0xFFFEE2E2),
    badgeDangerText = Color(0xFFB91C1C)
)

val MidnightAmberDarkPalette = ExamColorPalette(
    isDark = true,
    background = Color(0xFF111317),
    surface = Color(0xFF191C22),
    surfaceElevated = Color(0xFF22262E),
    surfaceVariant = Color(0xFF1E222A),
    border = Color(0xFF313744),
    borderLight = Color(0xFF272C36),
    ink = Color(0xFFD7DBE2),
    inkBold = Color(0xFFFAF9F5),
    muted = Color(0xFF959CA8),
    navyBanner = Color(0xFF1E232D),
    navyBannerText = Color(0xFFFAF9F5),
    teal = Color(0xFFC99422),
    tealDark = Color(0xFFE9BC58),
    tealLight = Color(0xFF2D2514),
    blueLight = Color(0xFF231E14),
    green = Color(0xFF34D399),
    greenLight = Color(0xFF112C20),
    amber = Color(0xFFFBBF24),
    amberLight = Color(0xFF362309),
    red = Color(0xFFF87171),
    redLight = Color(0xFF381313),
    printPaperBg = Color(0xFF191C22),
    printPaperBorder = Color(0xFF424A59),
    printPaperText = Color(0xFFFAF9F5),
    primaryButtonBg = Color(0xFF8B610B),
    primaryButtonText = Color(0xFFFAF9F5),
    secondaryButtonBg = Color(0xFF22262E),
    secondaryButtonText = Color(0xFFFAF9F5),
    badgeSuccessBg = Color(0xFF0D3723),
    badgeSuccessText = Color(0xFF6EE7B7),
    badgeWarningBg = Color(0xFF3B2407),
    badgeWarningText = Color(0xFFFDE68A),
    badgeDangerBg = Color(0xFF3B1212),
    badgeDangerText = Color(0xFFFCA5A5)
)

// ---------------------------------------------------------------------------
// Dynamic Palette Resolvers
// ---------------------------------------------------------------------------
fun resolveExamColorPalette(
    preset: ColorSchemePreset,
    darkTheme: Boolean,
    context: Context
): ExamColorPalette {
    if (preset == ColorSchemePreset.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dynamicScheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        return ExamColorPalette(
            isDark = darkTheme,
            background = dynamicScheme.background,
            surface = dynamicScheme.surface,
            surfaceElevated = dynamicScheme.surfaceContainerHigh,
            surfaceVariant = dynamicScheme.surfaceVariant,
            border = dynamicScheme.outlineVariant,
            borderLight = dynamicScheme.outlineVariant.copy(alpha = 0.5f),
            ink = dynamicScheme.onSurface,
            inkBold = dynamicScheme.onSurface,
            muted = dynamicScheme.onSurfaceVariant,
            navyBanner = dynamicScheme.primaryContainer,
            navyBannerText = dynamicScheme.onPrimaryContainer,
            teal = dynamicScheme.primary,
            tealDark = dynamicScheme.secondary,
            tealLight = dynamicScheme.primaryContainer.copy(alpha = 0.35f),
            blueLight = dynamicScheme.secondaryContainer.copy(alpha = 0.25f),
            green = if (darkTheme) Color(0xFF34D399) else Color(0xFF16A34A),
            greenLight = if (darkTheme) Color(0xFF132F23) else Color(0xFFDCFCE7),
            amber = if (darkTheme) Color(0xFFFBBF24) else Color(0xFFD97706),
            amberLight = if (darkTheme) Color(0xFF38230D) else Color(0xFFFEF3C7),
            red = if (darkTheme) Color(0xFFF87171) else Color(0xFFDC2626),
            redLight = if (darkTheme) Color(0xFF381414) else Color(0xFFFEE2E2),
            printPaperBg = if (darkTheme) dynamicScheme.surfaceContainer else dynamicScheme.surface,
            printPaperBorder = dynamicScheme.outline,
            printPaperText = dynamicScheme.onSurface,
            primaryButtonBg = dynamicScheme.primary,
            primaryButtonText = dynamicScheme.onPrimary,
            secondaryButtonBg = dynamicScheme.surfaceVariant,
            secondaryButtonText = dynamicScheme.onSurfaceVariant,
            badgeSuccessBg = if (darkTheme) Color(0xFF064E3B) else Color(0xFFDCFCE7),
            badgeSuccessText = if (darkTheme) Color(0xFF6EE7B7) else Color(0xFF15803D),
            badgeWarningBg = if (darkTheme) Color(0xFF451A03) else Color(0xFFFEF3C7),
            badgeWarningText = if (darkTheme) Color(0xFFFCD34D) else Color(0xFFB45309),
            badgeDangerBg = if (darkTheme) Color(0xFF450A0A) else Color(0xFFFEE2E2),
            badgeDangerText = if (darkTheme) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
        )
    }

    return when (preset) {
        ColorSchemePreset.MINIMAL -> if (darkTheme) MinimalDarkPalette else MinimalLightPalette
        ColorSchemePreset.EYE_COMFORT -> if (darkTheme) EyeComfortDarkPalette else EyeComfortLightPalette
        ColorSchemePreset.STONE_LINEN -> if (darkTheme) StoneLinenDarkPalette else StoneLinenLightPalette
        ColorSchemePreset.NORDIC_SLATE -> if (darkTheme) NordicSlateDarkPalette else NordicSlateLightPalette
        ColorSchemePreset.WARM_PAPER -> if (darkTheme) WarmPaperDarkPalette else WarmPaperLightPalette
        ColorSchemePreset.SOLARIZED_INK -> if (darkTheme) SolarizedInkDarkPalette else SolarizedInkLightPalette
        ColorSchemePreset.FOREST_SAGE -> if (darkTheme) ForestSageDarkPalette else ForestSageLightPalette
        ColorSchemePreset.OCEAN_DUSK -> if (darkTheme) OceanDuskDarkPalette else OceanDuskLightPalette
        ColorSchemePreset.ROYAL_INDIGO -> if (darkTheme) RoyalIndigoDarkPalette else RoyalIndigoLightPalette
        ColorSchemePreset.TERRACOTTA_CLAY -> if (darkTheme) TerracottaClayDarkPalette else TerracottaClayLightPalette
        ColorSchemePreset.ROSEWOOD_QUILL -> if (darkTheme) RosewoodQuillDarkPalette else RosewoodQuillLightPalette
        ColorSchemePreset.MIDNIGHT_AMBER -> if (darkTheme) MidnightAmberDarkPalette else MidnightAmberLightPalette
        ColorSchemePreset.OLED_OBSIDIAN -> if (darkTheme) OledObsidianDarkPalette else OledObsidianLightPalette
        ColorSchemePreset.MATERIAL_YOU -> if (darkTheme) MinimalDarkPalette else MinimalLightPalette
    }
}

fun resolveMaterialColorScheme(
    preset: ColorSchemePreset,
    darkTheme: Boolean,
    context: Context
): ColorScheme {
    if (preset == ColorSchemePreset.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        return if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }

    val palette = resolveExamColorPalette(preset, darkTheme, context)
    return if (darkTheme) {
        val onAccent = contrastOn(palette.teal, darkContent = palette.background, lightContent = Color.White)
        val onSecondaryAccent = contrastOn(palette.tealDark, darkContent = palette.background, lightContent = Color.White)
        val onAccentContainer = if (palette.teal.luminance() > 0.35f) palette.tealDark else palette.inkBold
        darkColorScheme(
            primary = palette.teal,
            onPrimary = onAccent,
            primaryContainer = palette.tealLight,
            onPrimaryContainer = onAccentContainer,
            secondary = palette.tealDark,
            onSecondary = onSecondaryAccent,
            secondaryContainer = palette.blueLight,
            onSecondaryContainer = onAccentContainer,
            tertiary = palette.green,
            onTertiary = palette.background,
            tertiaryContainer = palette.greenLight,
            onTertiaryContainer = palette.green,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.inkBold,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            outlineVariant = palette.borderLight,
            inverseSurface = palette.surfaceElevated,
            inverseOnSurface = palette.inkBold,
            inversePrimary = palette.teal
        )
    } else {
        lightColorScheme(
            primary = palette.navyBanner,
            onPrimary = palette.navyBannerText,
            primaryContainer = palette.tealLight,
            onPrimaryContainer = palette.navyBanner,
            secondary = palette.teal,
            onSecondary = palette.navyBannerText,
            secondaryContainer = palette.tealLight,
            onSecondaryContainer = palette.tealDark,
            tertiary = palette.green,
            onTertiary = palette.navyBannerText,
            tertiaryContainer = palette.greenLight,
            onTertiaryContainer = palette.green,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            outlineVariant = palette.borderLight,
            inverseSurface = palette.navyBanner,
            inverseOnSurface = palette.navyBannerText,
            inversePrimary = palette.tealLight
        )
    }
}

val LocalExamColors = staticCompositionLocalOf { LightExamColorPalette }

fun contrastOn(
    background: Color,
    darkContent: Color = Color(0xFF0F172A),
    lightContent: Color = Color.White
): Color {
    val bgLum = background.luminance()
    val darkLum = darkContent.luminance()
    val lightLum = lightContent.luminance()
    val darkContrast = (kotlin.math.max(bgLum, darkLum) + 0.05f) / (kotlin.math.min(bgLum, darkLum) + 0.05f)
    val lightContrast = (kotlin.math.max(bgLum, lightLum) + 0.05f) / (kotlin.math.min(bgLum, lightLum) + 0.05f)
    return if (darkContrast >= lightContrast) darkContent else lightContent
}

fun parseHexColorSafe(hex: String, fallback: Color = Color(0xFF0284C7)): Color {
    return runCatching { Color(hex.trim().toColorInt()) }.getOrDefault(fallback)
}
