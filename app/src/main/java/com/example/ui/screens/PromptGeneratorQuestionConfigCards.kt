package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SingleLineEllipsizedPlaceholder
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamDesignTokens
import com.example.util.PaperLanguageDetector
import kotlin.math.round

@Composable
internal fun QuestionVolumeAndFormatCard(
    qState: QuestionPromptState,
    countInt: Int,
    colors: ExamColorPalette,
    tokens: ExamDesignTokens,
    haptic: HapticFeedback
) {
    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = tokens.cardBorderStroke(colors),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingMd)
        ) {
            Text(
                text = "QUESTION VOLUME & PATTERN",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkMuted,
                letterSpacing = 0.5.sp
            )

            // Question Count Selector & Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val presetCounts = listOf(5, 10, 25, 50, 100, 180)
                val isPreset = countInt in presetCounts

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Question Count",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isPreset) "Preset" else "Custom",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isPreset) colors.teal else colors.muted
                        )
                        Surface(
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = colors.tealLight,
                            border = BorderStroke(0.6.dp, colors.teal.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "$countInt MCQs",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.teal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    presetCounts.forEach { cnt ->
                        val isSelected = countInt == cnt
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                qState.questionCount = cnt.toFloat()
                            },
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = if (isSelected) colors.teal else colors.surfaceVariant,
                            border = BorderStroke(0.6.dp, if (isSelected) colors.teal else colors.border),
                            modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "$cnt Qs",
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Slider(
                    value = qState.questionCount,
                    onValueChange = { newVal ->
                        val snapped = round(newVal / 5f) * 5f
                        qState.questionCount = snapped.coerceIn(5f, 200f)
                    },
                    valueRange = 5f..200f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.teal,
                        activeTrackColor = colors.teal,
                        inactiveTrackColor = colors.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.5f), thickness = 0.6.dp)

            // Difficulty Level Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Difficulty Level",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold
                    )
                    Text(
                        text = qState.difficulty,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.teal
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Easy", "Moderate", "Hard", "Extreme", "Mixed").forEach { diff ->
                        val label = when (diff) {
                            "Easy" -> "Easy"
                            "Moderate" -> "Moderate"
                            "Hard" -> "Hard"
                            "Extreme" -> "Extreme (Olympiad)"
                            else -> "Mixed Difficulty"
                        }
                        val isSelected = qState.difficulty == diff
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                qState.difficulty = diff
                            },
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = if (isSelected) colors.teal else colors.surfaceVariant,
                            border = BorderStroke(0.6.dp, if (isSelected) colors.teal else colors.border),
                            modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) Color.White else colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.5f), thickness = 0.6.dp)

            // Question Format & Pattern Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Question Format & Pattern",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold,
                        softWrap = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = qState.questionType,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.teal,
                        textAlign = TextAlign.End,
                        softWrap = true,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        "Mixed Formats",
                        "Conceptual & Theory",
                        "Numerical & Calculation",
                        "Assertion-Reason & Statement-Based",
                        "Case Study & Passage-Based",
                        "Multiple-Select (MSQ)",
                        "Mixed Objective (MCQ + MSQ)"
                    ).forEach { qType ->
                        val isSelected = qState.questionType == qType
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                qState.questionType = qType
                            },
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = if (isSelected) colors.teal else colors.surfaceVariant,
                            border = BorderStroke(0.6.dp, if (isSelected) colors.teal else colors.border),
                            modifier = Modifier
                                .heightIn(min = tokens.minTouchTarget)
                                .testTag("prompt_pattern_${qType.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = qType,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) Color.White else colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.5f), thickness = 0.6.dp)

            // Option Count per Question (4 vs 5 Options - balanced side-by-side cards)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Option Count per Question",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold
                    )
                    Text(
                        text = if (qState.optionCount == 5) "5 Options (A–E)" else "4 Options (A–D)",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.teal
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs)
                ) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            qState.optionCount = 4
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = tokens.minTouchTarget),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = if (qState.optionCount == 4) colors.tealLight else colors.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(
                            if (qState.optionCount == 4) 1.5.dp else 0.6.dp,
                            if (qState.optionCount == 4) colors.teal else colors.border
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "4 Options (A–D)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (qState.optionCount == 4) colors.teal else colors.inkBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Standard MCQs (University, STEM, Civil Service)",
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                color = if (qState.optionCount == 4) colors.tealDark else colors.inkMuted
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            qState.optionCount = 5
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = tokens.minTouchTarget),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = if (qState.optionCount == 5) colors.tealLight else colors.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(
                            if (qState.optionCount == 5) 1.5.dp else 0.6.dp,
                            if (qState.optionCount == 5) colors.teal else colors.border
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "5 Options (A–E)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (qState.optionCount == 5) colors.teal else colors.inkBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Extended MCQs (Medical, Licensing, Banking)",
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                color = if (qState.optionCount == 5) colors.tealDark else colors.inkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun QuestionLanguageConfigCard(
    qState: QuestionPromptState,
    effectiveExplanationLanguage: String,
    colors: ExamColorPalette,
    tokens: ExamDesignTokens,
    fieldColors: TextFieldColors,
    haptic: HapticFeedback
) {
    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = tokens.cardBorderStroke(colors),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
        ) {
            Text(
                text = "LANGUAGE SETTINGS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkMuted,
                letterSpacing = 0.5.sp
            )

            // Question Language
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Question Language",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "Any language supported",
                        fontSize = 10.5.sp,
                        color = colors.teal,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "Type any language or select from presets below (universal (A)–(${if (qState.optionCount == 5) "E" else "D"}) labels preserved)",
                    fontSize = 10.5.sp,
                    color = colors.muted,
                    lineHeight = 14.sp
                )

                OutlinedTextField(
                    value = qState.questionLanguage,
                    onValueChange = { qState.questionLanguage = it },
                    placeholder = { SingleLineEllipsizedPlaceholder("e.g. English, Spanish, French, Hindi, Japanese...", color = colors.muted) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    textStyle = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = colors.inkBold),
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = fieldColors
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs)
                ) {
                    PaperLanguageDetector.PRESET_LANGUAGES.forEach { lang ->
                        val isSelected = qState.questionLanguage.trim().equals(lang, ignoreCase = true)
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                qState.questionLanguage = lang
                            },
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = if (isSelected) colors.teal else colors.surfaceVariant,
                            border = BorderStroke(0.6.dp, if (isSelected) colors.teal else colors.border),
                            modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = lang,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else colors.inkBold
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.5f), thickness = 0.6.dp)

            // Explanation Language
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val activeQLang = qState.questionLanguage.trim().ifBlank { "English" }
                val bilingualPresetName = if (activeQLang.equals("English", ignoreCase = true)) {
                    if (qState.customExplanationLanguage.isNotBlank()) "Bilingual (Eng & ${qState.customExplanationLanguage.trim()})"
                    else "Bilingual (Dual)"
                } else {
                    "Bilingual (Eng & $activeQLang)"
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Explanation Language",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "Active: $effectiveExplanationLanguage",
                        fontSize = 11.sp,
                        color = colors.teal,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val explanationOptions = listOf(
                        "Same as Question" to "Same as Question",
                        "English" to "English",
                        "Bilingual" to bilingualPresetName,
                        "Custom" to "Custom..."
                    )

                    explanationOptions.forEach { (key, displayLabel) ->
                        val isSelected = qState.explanationChoice == key
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                qState.explanationChoice = key
                            },
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = if (isSelected) colors.teal else colors.surfaceVariant,
                            border = BorderStroke(0.6.dp, if (isSelected) colors.teal else colors.border),
                            modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = displayLabel,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                if (qState.explanationChoice == "Custom" || (qState.explanationChoice == "Bilingual" && activeQLang.equals("English", ignoreCase = true))) {
                    OutlinedTextField(
                        value = qState.customExplanationLanguage,
                        onValueChange = { qState.customExplanationLanguage = it },
                        placeholder = {
                            Text(
                                if (qState.explanationChoice == "Bilingual") {
                                    "Second language for bilingual explanations (e.g. Spanish, French, Hindi)..."
                                } else {
                                    "Type custom explanation language (e.g. Spanish, French, Japanese)..."
                                },
                                fontSize = 11.5.sp,
                                color = colors.muted
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.inkBold),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        colors = fieldColors
                    )
                }
            }
        }
    }
}

@Composable
internal fun QuestionOutputFormatReasoningCard(
    qState: QuestionPromptState,
    countInt: Int,
    colors: ExamColorPalette,
    tokens: ExamDesignTokens,
    context: Context,
    haptic: HapticFeedback
) {
    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = tokens.cardBorderStroke(colors),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
        ) {
            Text(
                text = "OUTPUT FORMAT & REASONING",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkMuted,
                letterSpacing = 0.5.sp
            )

            // Target Output Format Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(tokens.controlRadius))
                    .border(tokens.cardBorderWidth.coerceAtLeast(0.8.dp), colors.border, RoundedCornerShape(tokens.controlRadius))
                    .padding(tokens.spacingSm),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingXs)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Target Output Format",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Surface(
                        shape = RoundedCornerShape(tokens.pillRadius),
                        color = colors.teal.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = qState.targetOutputFormat,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.teal,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Strict JSON", "Standard Text (Aiken)", "Markdown Table").forEach { fmt ->
                        val isSelected = qState.targetOutputFormat == fmt
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                qState.targetOutputFormat = fmt
                            },
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = if (isSelected) colors.teal else colors.surface,
                            border = BorderStroke(
                                if (isSelected) 1.2.dp else 0.6.dp,
                                if (isSelected) colors.teal else colors.border
                            ),
                            modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = fmt,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Format Specification & Sample Viewer
                Surface(
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = colors.surface.copy(alpha = 0.7f),
                    border = BorderStroke(0.6.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (qState.targetOutputFormat) {
                                    "Strict JSON" -> "JSON Schema (${qState.optionCount}-Option)"
                                    "Markdown Table" -> "Markdown Table (${qState.optionCount}-Option)"
                                    else -> "Structured Text (${qState.optionCount}-Option)"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.teal,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            val sampleText = buildQuestionFormatSample(
                                targetOutputFormat = qState.targetOutputFormat,
                                optionCount = qState.optionCount
                            )

                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("Sample Format", sampleText)
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "Copied sample ${qState.targetOutputFormat} format", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(tokens.pillRadius),
                                color = colors.surfaceVariant,
                                border = BorderStroke(0.6.dp, colors.teal.copy(alpha = 0.5f)),
                                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        tint = colors.teal,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Copy Sample",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.teal,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (qState.targetOutputFormat) {
                                "Strict JSON" -> "JSON array with num, question, options (${if (qState.optionCount == 5) "a, b, c, d, e" else "a, b, c, d"}), correctAnswer, and explanation. Strictly ${qState.optionCount} options."
                                "Markdown Table" -> "${if (qState.optionCount == 5) "9" else "8"}-column table with strictly ${qState.optionCount} options (${if (qState.optionCount == 5) "Option A through E" else "Option A through D"})."
                                else -> "Standard Aiken/Structured format with Q1.. (A)–(${if (qState.optionCount == 5) "E" else "D"}), Answer Key, and Detailed Explanations."
                            },
                            fontSize = 10.5.sp,
                            color = colors.inkMuted,
                            lineHeight = 14.5.sp
                        )
                    }
                }

                // Prompt Style / Length Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Prompt Style / Length",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs)) {
                        listOf("Concise", "Comprehensive").forEach { density ->
                            val isSelected = qState.promptDensity == density
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    qState.promptDensity = density
                                },
                                shape = RoundedCornerShape(tokens.pillRadius),
                                color = if (isSelected) colors.teal else colors.surface,
                                border = BorderStroke(0.6.dp, if (isSelected) colors.teal else colors.border),
                                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (density == "Concise") "Concise (Fast)" else "Detailed",
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else colors.inkBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Option Explanations Checkbox
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { qState.explainAllFourOptions = !qState.explainAllFourOptions }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = qState.explainAllFourOptions,
                    onCheckedChange = { qState.explainAllFourOptions = it },
                    colors = CheckboxDefaults.colors(checkedColor = colors.teal)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Explain All ${qState.optionCount} Options Individually",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "Explains why correct option is right and why each distractor is wrong",
                        fontSize = 10.5.sp,
                        color = colors.muted,
                        lineHeight = 14.sp
                    )
                }
            }

            // Formulas & Diagrams Checkbox
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { qState.includeFormulasAndDiagrams = !qState.includeFormulasAndDiagrams }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = qState.includeFormulasAndDiagrams,
                    onCheckedChange = { qState.includeFormulasAndDiagrams = it },
                    colors = CheckboxDefaults.colors(checkedColor = colors.teal)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Include Formulas & Diagram References",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "Formats equations and figures so the app renders them visually",
                        fontSize = 10.5.sp,
                        color = colors.muted,
                        lineHeight = 14.sp
                    )
                }
            }

            // AI Output Phasing (Chain-of-Thought)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AI Output Phasing (Chain-of-Thought)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (qState.promptPhasingStyle == "Reasoning-First") "Derive First" else "Standard",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (qState.promptPhasingStyle == "Reasoning-First") colors.green else colors.teal
                    )
                }

                if (qState.targetOutputFormat != "Standard Text (Aiken)") {
                    Text(
                        text = "JSON/Table apply Reasoning-First as derive-before-key verification; Aiken places Explanations before Answer Key.",
                        fontSize = 10.sp,
                        color = colors.muted
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs)
                ) {
                    val isReasoning = qState.promptPhasingStyle == "Reasoning-First"
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            qState.promptPhasingStyle = "Reasoning-First"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = tokens.minTouchTarget),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = if (isReasoning) colors.greenLight else colors.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            if (isReasoning) 1.5.dp else 0.6.dp,
                            if (isReasoning) colors.green else colors.border
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isReasoning) colors.green else colors.muted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Reasoning-First",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isReasoning) colors.green else colors.inkBold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Q → Explanations → Key\nLLM derives answers first to prevent wrong keys.",
                                fontSize = 10.sp,
                                lineHeight = 13.5.sp,
                                color = if (isReasoning) colors.green else colors.muted
                            )
                        }
                    }

                    val isStandard = qState.promptPhasingStyle == "Standard"
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            qState.promptPhasingStyle = "Standard"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = tokens.minTouchTarget),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = if (isStandard) colors.tealLight else colors.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            if (isStandard) 1.5.dp else 0.6.dp,
                            if (isStandard) colors.teal else colors.border
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = if (isStandard) colors.teal else colors.muted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Standard Key-First",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isStandard) colors.teal else colors.inkBold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Q → Key → Explanations\nClassic output sequence for standard workflows.",
                                fontSize = 10.sp,
                                lineHeight = 13.5.sp,
                                color = if (isStandard) colors.tealDark else colors.muted
                            )
                        }
                    }
                }
            }

            // Format & Quantity Truncation Guard Toggle
            Surface(
                shape = RoundedCornerShape(tokens.controlRadius),
                color = if (qState.enableQuantityCorrectionRule) colors.tealLight else colors.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(0.8.dp, if (qState.enableQuantityCorrectionRule) colors.teal else colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { qState.enableQuantityCorrectionRule = !qState.enableQuantityCorrectionRule }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (qState.enableQuantityCorrectionRule) colors.teal else colors.muted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Format & Quantity Truncation Guard",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (qState.enableQuantityCorrectionRule) colors.teal else colors.inkBold
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (qState.enableQuantityCorrectionRule) {
                                "ACTIVE: Enforces a strict 2–3 sentence explanation budget to prevent token cutoffs for 20–25+ question sets."
                            } else {
                                "DISABLED (Default): Unrestricted full stream. Generates all $countInt questions continuously without artificial limits."
                            },
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            color = if (qState.enableQuantityCorrectionRule) colors.tealDark else colors.muted
                        )
                    }

                    Switch(
                        checked = qState.enableQuantityCorrectionRule,
                        onCheckedChange = { qState.enableQuantityCorrectionRule = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.teal
                        )
                    )
                }
            }
        }
    }
}
