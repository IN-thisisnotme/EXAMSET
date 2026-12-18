package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Stage 4A Charcoal Reader Design System tokens.
 * Independent of the global ExamSet theme and decoupled from per-document PDF page appearance
 * (LIGHT, SEPIA, DARK, PAPER).
 */
@Immutable
data class PdfReaderCharcoalTokens(
    val background: Color = Color(0xFF14161A),
    val surfaceElevated: Color = Color(0xFF1B1F26),
    val surfaceSubtle: Color = Color(0xFF21262F),
    val border: Color = Color(0xFF282E38),
    val borderSubtle: Color = Color(0xFF232831),
    val textPrimary: Color = Color(0xFFF3F5F8),
    val textSecondary: Color = Color(0xFFA8B1BF),
    val accentAmber: Color = Color(0xFFF59E0B),
    val accentAmberBright: Color = Color(0xFFFFC244),
    val accentWarmYellow: Color = Color(0xFFFBBF24),
    val accentMutedContainer: Color = Color(0xFF2B2212),
    val onAccent: Color = Color(0xFF14161A),
    val disabled: Color = Color(0xFF6E7785),
    val danger: Color = Color(0xFFF87171),
    val dangerContainer: Color = Color(0xFF36171A),
    val success: Color = Color(0xFF34D399),
    val successContainer: Color = Color(0xFF132B21)
) {
    companion object {
        val Default = PdfReaderCharcoalTokens()
    }
}

@Immutable
data class PdfAnnotationUiTokens(
    val isDark: Boolean,
    val toolbarSurface: Color,
    val sheetSurface: Color,
    val tileSurface: Color,
    val iconHighlightSquare: Color,
    val border: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val amberAccent: Color,
    val amberMutedContainer: Color,
    val danger: Color,
    val trackInactive: Color
)

fun resolvePdfAnnotationUiTokens(isLight: Boolean): PdfAnnotationUiTokens = if (isLight) {
    PdfAnnotationUiTokens(
        isDark = false,
        toolbarSurface = Color(0xFFF8FAFC),
        sheetSurface = Color(0xFFFFFFFF),
        tileSurface = Color(0xFFF1F5F9),
        iconHighlightSquare = Color(0xFFE2E8F0),
        border = Color(0xFFCBD5E1),
        divider = Color(0xFFE2E8F0),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569),
        amberAccent = Color(0xFFF59E0B),
        amberMutedContainer = Color(0xFFFEF3C7),
        danger = Color(0xFFDC2626),
        trackInactive = Color(0xFFCBD5E1)
    )
} else {
    PdfAnnotationUiTokens(
        isDark = true,
        // [DEPRECATED 2026-12-12] Reason: Chunk 4C-2 specifies solid #171717 surface for the floating annotation toolbar. Restore if: reverting to #1E1F23 capsule surface.
        // toolbarSurface = Color(0xFF1E1F23),
        toolbarSurface = Color(0xFF171717),
        sheetSurface = Color(0xFF232428),
        tileSurface = Color(0xFF2C2D32),
        iconHighlightSquare = Color(0xFF27272A),
        border = Color(0xFF2D2E33),
        divider = Color(0xFF52545C),
        textPrimary = Color(0xFFF3F5F8),
        textSecondary = Color(0xFFA8B1BF),
        amberAccent = Color(0xFFFFC244),
        amberMutedContainer = Color(0xFF332A16),
        danger = Color(0xFFEF4444),
        trackInactive = Color(0xFF545861)
    )
}

val LocalPdfReaderTokens = staticCompositionLocalOf { PdfReaderCharcoalTokens.Default }

val PdfReaderCharcoalExamPalette = ExamColorPalette(
    isDark = true,
    background = PdfReaderCharcoalTokens.Default.background,
    surface = PdfReaderCharcoalTokens.Default.surfaceElevated,
    surfaceElevated = PdfReaderCharcoalTokens.Default.surfaceElevated,
    surfaceVariant = PdfReaderCharcoalTokens.Default.surfaceSubtle,
    border = PdfReaderCharcoalTokens.Default.border,
    borderLight = PdfReaderCharcoalTokens.Default.borderSubtle,
    ink = PdfReaderCharcoalTokens.Default.textPrimary,
    inkBold = PdfReaderCharcoalTokens.Default.textPrimary,
    muted = PdfReaderCharcoalTokens.Default.textSecondary,
    navyBanner = PdfReaderCharcoalTokens.Default.surfaceElevated,
    navyBannerText = PdfReaderCharcoalTokens.Default.textPrimary,
    teal = PdfReaderCharcoalTokens.Default.accentAmber,
    tealDark = PdfReaderCharcoalTokens.Default.accentWarmYellow,
    tealLight = PdfReaderCharcoalTokens.Default.accentMutedContainer,
    blueLight = PdfReaderCharcoalTokens.Default.surfaceSubtle,
    green = PdfReaderCharcoalTokens.Default.success,
    greenLight = PdfReaderCharcoalTokens.Default.successContainer,
    amber = PdfReaderCharcoalTokens.Default.accentWarmYellow,
    amberLight = PdfReaderCharcoalTokens.Default.accentMutedContainer,
    red = PdfReaderCharcoalTokens.Default.danger,
    redLight = PdfReaderCharcoalTokens.Default.dangerContainer,
    printPaperBg = PdfReaderCharcoalTokens.Default.surfaceElevated,
    printPaperBorder = PdfReaderCharcoalTokens.Default.border,
    printPaperText = PdfReaderCharcoalTokens.Default.textPrimary,
    primaryButtonBg = PdfReaderCharcoalTokens.Default.accentAmber,
    primaryButtonText = PdfReaderCharcoalTokens.Default.onAccent,
    secondaryButtonBg = PdfReaderCharcoalTokens.Default.surfaceSubtle,
    secondaryButtonText = PdfReaderCharcoalTokens.Default.textPrimary,
    badgeSuccessBg = PdfReaderCharcoalTokens.Default.successContainer,
    badgeSuccessText = PdfReaderCharcoalTokens.Default.success,
    badgeWarningBg = PdfReaderCharcoalTokens.Default.accentMutedContainer,
    badgeWarningText = PdfReaderCharcoalTokens.Default.accentWarmYellow,
    badgeDangerBg = PdfReaderCharcoalTokens.Default.dangerContainer,
    badgeDangerText = PdfReaderCharcoalTokens.Default.danger
)

val PdfReaderCharcoalMaterialScheme: ColorScheme = darkColorScheme(
    primary = PdfReaderCharcoalTokens.Default.accentAmber,
    onPrimary = PdfReaderCharcoalTokens.Default.onAccent,
    primaryContainer = PdfReaderCharcoalTokens.Default.accentMutedContainer,
    onPrimaryContainer = PdfReaderCharcoalTokens.Default.accentWarmYellow,
    secondary = PdfReaderCharcoalTokens.Default.accentWarmYellow,
    onSecondary = PdfReaderCharcoalTokens.Default.onAccent,
    secondaryContainer = PdfReaderCharcoalTokens.Default.surfaceSubtle,
    onSecondaryContainer = PdfReaderCharcoalTokens.Default.textPrimary,
    tertiary = PdfReaderCharcoalTokens.Default.success,
    onTertiary = PdfReaderCharcoalTokens.Default.onAccent,
    tertiaryContainer = PdfReaderCharcoalTokens.Default.successContainer,
    onTertiaryContainer = PdfReaderCharcoalTokens.Default.success,
    background = PdfReaderCharcoalTokens.Default.background,
    onBackground = PdfReaderCharcoalTokens.Default.textPrimary,
    surface = PdfReaderCharcoalTokens.Default.surfaceElevated,
    onSurface = PdfReaderCharcoalTokens.Default.textPrimary,
    surfaceVariant = PdfReaderCharcoalTokens.Default.surfaceSubtle,
    onSurfaceVariant = PdfReaderCharcoalTokens.Default.textSecondary,
    surfaceContainerLowest = PdfReaderCharcoalTokens.Default.background,
    surfaceContainerLow = PdfReaderCharcoalTokens.Default.background,
    surfaceContainer = PdfReaderCharcoalTokens.Default.surfaceElevated,
    surfaceContainerHigh = PdfReaderCharcoalTokens.Default.surfaceSubtle,
    surfaceContainerHighest = PdfReaderCharcoalTokens.Default.border,
    outline = PdfReaderCharcoalTokens.Default.border,
    outlineVariant = PdfReaderCharcoalTokens.Default.borderSubtle,
    inverseSurface = PdfReaderCharcoalTokens.Default.textPrimary,
    inverseOnSurface = PdfReaderCharcoalTokens.Default.background,
    inversePrimary = PdfReaderCharcoalTokens.Default.accentAmber,
    error = PdfReaderCharcoalTokens.Default.danger,
    onError = PdfReaderCharcoalTokens.Default.onAccent,
    errorContainer = PdfReaderCharcoalTokens.Default.dangerContainer,
    onErrorContainer = PdfReaderCharcoalTokens.Default.danger
)

@Composable
fun PdfReaderCharcoalTheme(
    restoreGlobalDarkThemeOnDispose: Boolean = ExamTheme.colors.isDark,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(view, restoreGlobalDarkThemeOnDispose) {
            val window = (view.context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            controller?.apply {
                // Dark charcoal background (#14161A) always requires light system-bar icons.
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
            onDispose {
                controller?.apply {
                    isAppearanceLightStatusBars = !restoreGlobalDarkThemeOnDispose
                    isAppearanceLightNavigationBars = !restoreGlobalDarkThemeOnDispose
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalExamColors provides PdfReaderCharcoalExamPalette,
        LocalPdfReaderTokens provides PdfReaderCharcoalTokens.Default
    ) {
        MaterialTheme(
            colorScheme = PdfReaderCharcoalMaterialScheme,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            content = content
        )
    }
}
