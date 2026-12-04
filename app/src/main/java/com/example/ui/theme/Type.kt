package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Bundled clean Google Fonts matching Web (Plus Jakarta Sans headings, Inter body, JetBrains Mono code/indices)
val PlusJakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold)
)

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

// Canonical single monospace font across code, timers, prompts, and tabular indices
val MonospaceFontFamily = JetBrainsMonoFontFamily

// [DEPRECATED 2026-12-03] Reason: Consolidated multiple monospace families (roboto_mono + raw FontFamily.Monospace) onto JetBrainsMonoFontFamily for Web parity. Restore if: distinct Roboto Mono styling is required.
@Deprecated(
    message = "Use JetBrainsMonoFontFamily / MonospaceFontFamily for unified monospace typography.",
    replaceWith = ReplaceWith("MonospaceFontFamily")
)
val RobotoMonoFontFamily = JetBrainsMonoFontFamily

val EditorialSerifFontFamily = FontFamily.Serif
val SystemDefaultFontFamily = FontFamily.Default

// Compact tabular numeric style for index chips, badges, and counters
val TabularIndexTextStyle = TextStyle(
    fontFamily = MonospaceFontFamily,
    fontWeight = FontWeight.Bold,
    fontFeatureSettings = "tnum"
)

private data class TypographyCacheKey(
    val fontChoice: com.example.data.AppFontChoice,
    val comfortableLineBoost: Boolean,
    val distractionFreeReading: Boolean,
    val headlineScalePct: Int
)

private val typographyCache = mutableMapOf<TypographyCacheKey, Typography>()

fun resolveTypography(
    fontChoice: com.example.data.AppFontChoice = com.example.data.AppFontChoice.INTER,
    profile: com.example.data.AppearanceProfile = com.example.data.AppearanceProfile.MINIMAL,
    distractionFreeReading: Boolean = false,
    headlineScaleFactor: Float = 1.0f
): Typography {
    val comfortableLineBoost = distractionFreeReading || profile == com.example.data.AppearanceProfile.COMFORTABLE
    val safeHeadlineScale = headlineScaleFactor.coerceIn(0.82f, 1.0f)
    val cacheKey = TypographyCacheKey(
        fontChoice = fontChoice,
        comfortableLineBoost = comfortableLineBoost,
        distractionFreeReading = distractionFreeReading,
        headlineScalePct = (safeHeadlineScale * 100f).toInt()
    )
    synchronized(typographyCache) {
        typographyCache[cacheKey]?.let { return it }
    }
    val headingFamily = when (fontChoice) {
        com.example.data.AppFontChoice.INTER -> InterFontFamily
        com.example.data.AppFontChoice.PLUS_JAKARTA -> PlusJakartaFontFamily
        com.example.data.AppFontChoice.SERIF -> EditorialSerifFontFamily
        com.example.data.AppFontChoice.MONO -> JetBrainsMonoFontFamily
        com.example.data.AppFontChoice.SYSTEM -> SystemDefaultFontFamily
    }
    val bodyFamily = when (fontChoice) {
        com.example.data.AppFontChoice.INTER -> InterFontFamily
        com.example.data.AppFontChoice.PLUS_JAKARTA -> InterFontFamily
        com.example.data.AppFontChoice.SERIF -> EditorialSerifFontFamily
        com.example.data.AppFontChoice.MONO -> JetBrainsMonoFontFamily
        com.example.data.AppFontChoice.SYSTEM -> SystemDefaultFontFamily
    }
    val lineBoost = if (comfortableLineBoost) 2f else 0f
    val built = Typography(
        headlineLarge = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (27f * safeHeadlineScale).sp,
            lineHeight = ((33f * safeHeadlineScale) + lineBoost).sp,
            letterSpacing = (-0.3).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (23f * safeHeadlineScale).sp,
            lineHeight = ((29f * safeHeadlineScale) + lineBoost).sp,
            letterSpacing = (-0.2).sp
        ),
        titleLarge = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (19f * safeHeadlineScale).sp,
            lineHeight = ((25f * safeHeadlineScale) + lineBoost).sp,
            letterSpacing = (-0.15).sp
        ),
        titleMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.5.sp,
            lineHeight = (22f + lineBoost).sp,
            letterSpacing = (-0.05).sp
        ),
        titleSmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.5.sp,
            lineHeight = (20f + lineBoost).sp,
            letterSpacing = 0.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.5.sp,
            lineHeight = (23f + lineBoost).sp,
            letterSpacing = 0.05.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = (20f + lineBoost).sp,
            letterSpacing = 0.1.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.5.sp,
            lineHeight = (17.5f + lineBoost * 0.5f).sp,
            letterSpacing = 0.15.sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.2.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.3.sp
        )
    )
    synchronized(typographyCache) {
        typographyCache[cacheKey] = built
    }
    return built
}

// [DEPRECATED 2026-12-01] Reason: Default static Typography used Plus Jakarta display; replaced with dynamic Inter-default resolveTypography(). Retained as default fallback.
val Typography = resolveTypography()
