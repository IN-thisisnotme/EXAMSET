package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppFontScaleMode
import com.example.data.AppearanceSettings
import com.example.data.CardSurfaceStyle
import com.example.data.ColorSchemePreset
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.ui.theme.resolveExamColorPalette
import com.example.ui.theme.resolveExamDesignTokens
import com.example.ui.theme.resolveMaterialShapes
import com.example.ui.theme.resolveTypography

@Composable
fun AppearanceStudioPreview(
    draftPreset: ColorSchemePreset,
    draftIsDark: Boolean,
    draftAppearance: AppearanceSettings,
    draftFontScaleMode: AppFontScaleMode,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hostColors = ExamTheme.colors
    val hostTokens = ExamTheme.tokens
    val context = LocalContext.current
    val baseDensity = LocalDensity.current

    val previewPalette = remember(draftPreset, draftIsDark, context) {
        resolveExamColorPalette(draftPreset, draftIsDark, context)
    }
    val previewTokens = remember(draftAppearance) {
        resolveExamDesignTokens(draftAppearance)
    }
    val previewTypography = remember(
        draftAppearance.fontChoice,
        draftAppearance.profile,
        draftAppearance.distractionFreeReading
    ) {
        resolveTypography(
            fontChoice = draftAppearance.fontChoice,
            profile = draftAppearance.profile,
            distractionFreeReading = draftAppearance.distractionFreeReading
        )
    }
    val previewShapes = remember(
        previewTokens.cardRadius,
        previewTokens.controlRadius,
        previewTokens.pillRadius,
        previewTokens.dialogRadius
    ) {
        resolveMaterialShapes(previewTokens)
    }
    val previewFontScale = remember(draftFontScaleMode, baseDensity.fontScale) {
        when (draftFontScaleMode) {
            AppFontScaleMode.FOLLOW_SYSTEM -> baseDensity.fontScale.coerceIn(0.85f, 1.6f)
            else -> draftFontScaleMode.scaleFactor
        }
    }
    val previewDensity = remember(baseDensity.density, previewFontScale) {
        Density(density = baseDensity.density, fontScale = previewFontScale)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("appearance_live_preview"),
        shape = RoundedCornerShape(hostTokens.cardRadius),
        color = hostColors.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, hostColors.border)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggleExpanded)
                    .semantics(mergeDescendants = true) {
                        stateDescription = if (expanded) "Expanded" else "Collapsed"
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = hostColors.tealDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Live Studio Preview",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = hostColors.inkBold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Surface(
                        shape = RoundedCornerShape(hostTokens.pillRadius),
                        color = hostColors.surface,
                        border = BorderStroke(0.75.dp, hostColors.border)
                    ) {
                        Text(
                            text = "${draftAppearance.profile.title} • ${draftAppearance.density.title}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = hostColors.inkMuted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse preview" else "Expand preview",
                    tint = hostColors.inkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (expanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                        .clip(RoundedCornerShape(previewTokens.cardRadius))
                        .background(previewPalette.background)
                        .padding(previewTokens.spacingSm)
                ) {
                    CompositionLocalProvider(LocalDensity provides previewDensity) {
                        MaterialTheme(
                            typography = previewTypography,
                            shapes = previewShapes
                        ) {
                            PreviewWorkspaceSample(
                                palette = previewPalette,
                                tokens = previewTokens,
                                appearance = draftAppearance
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewWorkspaceSample(
    palette: ExamColorPalette,
    tokens: com.example.ui.theme.ExamDesignTokens,
    appearance: AppearanceSettings
) {
    val cardContainerColor = when (appearance.cardStyle) {
        CardSurfaceStyle.TONAL -> palette.surfaceVariant
        CardSurfaceStyle.ELEVATED -> palette.surfaceElevated
        CardSurfaceStyle.OUTLINED -> palette.surface
    }
    val cardBorder = if (tokens.cardBorderWidth > 0.dp) {
        BorderStroke(tokens.cardBorderWidth, palette.border)
    } else null

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(tokens.spacingXs)
    ) {
        // Mini navigation + workspace status strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(tokens.pillRadius),
                color = palette.navyBanner
            ) {
                Text(
                    text = "ExamSet Studio",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.navyBannerText,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    maxLines = 1
                )
            }
            Surface(
                shape = RoundedCornerShape(tokens.pillRadius),
                color = palette.tealLight,
                border = BorderStroke(0.75.dp, palette.border)
            ) {
                Text(
                    text = appearance.navigationLayout.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.tealDark,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    maxLines = 1
                )
            }
        }

        // Mini representative question card + CTA reflecting cardStyle, radius, font, density
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardRadius),
            color = cardContainerColor,
            shadowElevation = tokens.cardElevation,
            border = cardBorder
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = tokens.cardPaddingHorizontal,
                        vertical = tokens.cardPaddingVertical
                    ),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingXs)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Q1 • Constitutional Polity",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.tealDark,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(tokens.pillRadius),
                        color = palette.badgeSuccessBg
                    ) {
                        Text(
                            text = "Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.badgeSuccessText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                }

                Text(
                    text = "Which Article provides for the Finance Commission?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkBold,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = palette.tealLight,
                        border = BorderStroke(1.dp, palette.teal)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = palette.tealDark,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "B. Article 280",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkBold,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = palette.primaryButtonBg
                    ) {
                        Text(
                            text = "Resume",
                            style = MaterialTheme.typography.labelMedium,
                            color = contrastOn(palette.primaryButtonBg),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
