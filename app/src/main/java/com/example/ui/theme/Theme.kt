package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.AnimationIntensity
import com.example.data.AppFontChoice
import com.example.data.AppearanceProfile
import com.example.data.AppearanceSettings
import com.example.data.CardSurfaceStyle
import com.example.data.ColorSchemePreset
import com.example.data.ContentDensity
import com.example.data.CornerRadiusPreset
import com.example.data.NavigationLayoutPreference

@Immutable
data class ExamDesignTokens(
    val profile: AppearanceProfile = AppearanceProfile.MINIMAL,
    val fontChoice: AppFontChoice = AppFontChoice.INTER,
    val density: ContentDensity = ContentDensity.BALANCED,
    val cardStyle: CardSurfaceStyle = CardSurfaceStyle.OUTLINED,
    val cornerRadius: CornerRadiusPreset = CornerRadiusPreset.BALANCED,
    val navigationLayout: NavigationLayoutPreference = NavigationLayoutPreference.AUTO,
    val animationIntensity: AnimationIntensity = AnimationIntensity.SUBTLE,
    val distractionFreeReading: Boolean = false,
    val spacingXs: Dp = 6.dp,
    val spacingSm: Dp = 10.dp,
    val spacingMd: Dp = 16.dp,
    val spacingLg: Dp = 22.dp,
    val cardPaddingHorizontal: Dp = 16.dp,
    val cardPaddingVertical: Dp = 14.dp,
    val cardRadius: Dp = 12.dp,
    val controlRadius: Dp = 10.dp,
    val pillRadius: Dp = 8.dp,
    val dialogRadius: Dp = 20.dp,
    val cardBorderWidth: Dp = 1.dp,
    val cardElevation: Dp = 0.dp,
    val minTouchTarget: Dp = 48.dp
) {
    fun motionDurationMs(standardMs: Int): Int = when (animationIntensity) {
        AnimationIntensity.STANDARD -> standardMs
        AnimationIntensity.SUBTLE -> (standardMs * 0.65f).toInt().coerceAtLeast(80)
        AnimationIntensity.REDUCED -> 0
    }

    fun cardContainerColor(colors: ExamColorPalette): Color = when (cardStyle) {
        CardSurfaceStyle.TONAL -> colors.surfaceVariant
        CardSurfaceStyle.ELEVATED -> colors.surfaceElevated
        CardSurfaceStyle.OUTLINED -> colors.surface
    }

    fun cardBorderStroke(
        colors: ExamColorPalette,
        highlighted: Boolean = false,
        highlightColor: Color = colors.teal
    ): BorderStroke? = when {
        highlighted -> BorderStroke(1.5.dp, highlightColor)
        cardBorderWidth > 0.dp -> BorderStroke(cardBorderWidth, colors.border)
        else -> null
    }

    fun cardShadowElevation(colors: ExamColorPalette): Dp =
        if (colors.isDark) 0.dp else cardElevation
}

private data class DensitySpacing(
    val xs: Dp,
    val sm: Dp,
    val md: Dp,
    val lg: Dp,
    val padH: Dp,
    val padV: Dp
)

private data class CornerRadii(
    val card: Dp,
    val ctrl: Dp,
    val pill: Dp,
    val dlg: Dp
)

fun resolveExamDesignTokens(settings: AppearanceSettings): ExamDesignTokens {
    val sp = when (settings.density) {
        ContentDensity.COMPACT -> DensitySpacing(4.dp, 8.dp, 12.dp, 16.dp, 12.dp, 10.dp)
        ContentDensity.BALANCED -> DensitySpacing(6.dp, 10.dp, 16.dp, 22.dp, 15.dp, 13.dp)
        ContentDensity.COMFORTABLE -> DensitySpacing(8.dp, 12.dp, 20.dp, 26.dp, 18.dp, 16.dp)
    }
    val cr = when (settings.cornerRadius) {
        CornerRadiusPreset.SHARP -> CornerRadii(8.dp, 8.dp, 6.dp, 16.dp)
        CornerRadiusPreset.BALANCED -> CornerRadii(12.dp, 10.dp, 8.dp, 20.dp)
        CornerRadiusPreset.ROUNDED -> CornerRadii(16.dp, 12.dp, 10.dp, 24.dp)
    }
    val (borderW, elev) = when (settings.cardStyle) {
        CardSurfaceStyle.OUTLINED -> 1.dp to 0.dp
        CardSurfaceStyle.ELEVATED -> 0.75.dp to 2.dp
        CardSurfaceStyle.TONAL -> 0.dp to 0.dp
    }
    return ExamDesignTokens(
        profile = settings.profile,
        fontChoice = settings.fontChoice,
        density = settings.density,
        cardStyle = settings.cardStyle,
        cornerRadius = settings.cornerRadius,
        navigationLayout = settings.navigationLayout,
        animationIntensity = settings.animationIntensity,
        distractionFreeReading = settings.distractionFreeReading,
        spacingXs = sp.xs,
        spacingSm = sp.sm,
        spacingMd = sp.md,
        spacingLg = sp.lg,
        cardPaddingHorizontal = sp.padH,
        cardPaddingVertical = sp.padV,
        cardRadius = cr.card,
        controlRadius = cr.ctrl,
        pillRadius = cr.pill,
        dialogRadius = cr.dlg,
        cardBorderWidth = borderW,
        cardElevation = elev
    )
}

fun resolveMaterialShapes(tokens: ExamDesignTokens): Shapes = Shapes(
    extraSmall = RoundedCornerShape(tokens.pillRadius),
    small = RoundedCornerShape(tokens.controlRadius),
    medium = RoundedCornerShape(tokens.cardRadius),
    large = RoundedCornerShape(tokens.dialogRadius),
    extraLarge = RoundedCornerShape(tokens.dialogRadius + 4.dp)
)

val LocalExamDesignTokens = staticCompositionLocalOf { resolveExamDesignTokens(AppearanceSettings.defaultsFor(AppearanceProfile.MINIMAL)) }

object ExamTheme {
    val colors: ExamColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalExamColors.current

    val tokens: ExamDesignTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalExamDesignTokens.current
}

@Composable
fun ExamSetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorSchemePreset: ColorSchemePreset = ColorSchemePreset.MINIMAL,
    appearanceSettings: AppearanceSettings = AppearanceSettings.defaultsFor(AppearanceProfile.MINIMAL),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = remember(colorSchemePreset, darkTheme, context) {
        resolveMaterialColorScheme(colorSchemePreset, darkTheme, context)
    }
    val examPalette = remember(colorSchemePreset, darkTheme, context) {
        resolveExamColorPalette(colorSchemePreset, darkTheme, context)
    }
    val designTokens = remember(appearanceSettings) { resolveExamDesignTokens(appearanceSettings) }
    val appTypography = remember(appearanceSettings.fontChoice, appearanceSettings.profile, appearanceSettings.distractionFreeReading) {
        resolveTypography(
            fontChoice = appearanceSettings.fontChoice,
            profile = appearanceSettings.profile,
            distractionFreeReading = appearanceSettings.distractionFreeReading
        )
    }
    val appShapes = remember(designTokens.cardRadius, designTokens.controlRadius, designTokens.pillRadius, designTokens.dialogRadius) {
        resolveMaterialShapes(designTokens)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        // [DEPRECATED 2026-12-03] Reason: Unkeyed SideEffect updated system bar flags on every unrelated font/token recomposition, causing a visual bar flash on font changes. Key strictly on (darkTheme, view). Restore if: per-frame window bar enforcement is needed.
        LaunchedEffect(darkTheme, view) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalExamColors provides examPalette,
        LocalExamDesignTokens provides designTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography,
            shapes = appShapes,
            content = content
        )
    }
}
