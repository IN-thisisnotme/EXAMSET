package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.RecallMaskMode
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.MonospaceFontFamily
import com.example.ui.theme.TabularIndexTextStyle
import com.example.util.LatexHelper
import com.example.util.RichTextHelper
import com.example.util.StudyNoteBlock
import com.example.util.StudyNoteCardSection
import com.example.util.StudyNoteParser

@Composable
fun KnowledgeBlockItemView(
    block: StudyNoteBlock,
    isStarred: Boolean,
    isMastered: Boolean,
    isHiddenRecall: Boolean,
    recallMode: Boolean = false,
    maskMode: RecallMaskMode = RecallMaskMode.ANSWER_AND_EXPLANATION,
    flipPair: Boolean,
    showTypeBadges: Boolean = true,
    showOptionsBeforeReveal: Boolean = true,
    selectedSelfOption: String? = null,
    onSelectSelfOption: ((String) -> Unit)? = null,
    isExpanded: Boolean,
    onReveal: () -> Unit,
    onHide: (() -> Unit)? = null,
    onToggleExpand: (() -> Unit)? = null,
    onToggleStar: (() -> Unit)?,
    onToggleMastered: (() -> Unit)?
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val headingFontFamily = MaterialTheme.typography.titleMedium.fontFamily ?: FontFamily.Default
    val bodyFontFamily = MaterialTheme.typography.bodyMedium.fontFamily ?: FontFamily.Default
    val readableAccent = if (colors.isDark) colors.inkBold else colors.tealDark
    val lineBoost = if (tokens.distractionFreeReading) 2.5f else 0f

    when (block) {
        is StudyNoteBlock.Heading -> {
            val trimmedHeading = block.text.trim()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = tokens.spacingSm, bottom = 2.dp)
                    .testTag("knowledge_block_${block.blockIndex}")
            ) {
                Text(
                    text = trimmedHeading,
                    fontFamily = headingFontFamily,
                    fontSize = if (block.level <= 2) 17.sp else 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBold,
                    lineHeight = (23f + lineBoost).sp
                )
                if (block.level <= 2) {
                    Spacer(modifier = Modifier.height(5.dp))
                    HorizontalDivider(
                        color = colors.teal.copy(alpha = 0.35f),
                        thickness = 1.dp
                    )
                }
            }
        }

        is StudyNoteBlock.OneLiner -> {
            val effectiveFlip = flipPair || (recallMode && maskMode == RecallMaskMode.REVERSE_PROMPT)
            val lead = if (effectiveFlip && block.leadTerm.isNotBlank()) block.detail else block.leadTerm
            val body = if (effectiveFlip && block.leadTerm.isNotBlank()) block.leadTerm else block.detail

            Card(
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        isMastered -> colors.greenLight.copy(alpha = 0.35f)
                        isStarred -> colors.amberLight.copy(alpha = 0.45f)
                        else -> tokens.cardContainerColor(colors)
                    }
                ),
                border = when {
                    isMastered -> BorderStroke(1.2.dp, colors.green.copy(alpha = 0.55f))
                    isStarred -> BorderStroke(1.2.dp, colors.amber)
                    else -> tokens.cardBorderStroke(colors)
                },
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("knowledge_block_${block.blockIndex}")
            ) {
                Row(
                    modifier = Modifier.padding(
                        start = tokens.cardPaddingHorizontal,
                        top = tokens.cardPaddingVertical,
                        bottom = tokens.cardPaddingVertical,
                        end = 4.dp
                    ),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(tokens.pillRadius),
                        color = if (colors.isDark) colors.surfaceVariant else colors.navyBanner.copy(alpha = 0.1f),
                        border = if (colors.isDark) BorderStroke(0.6.dp, colors.border) else null,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = block.displayIndex,
                            style = TabularIndexTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = if (colors.isDark) colors.inkBold else colors.navyBanner,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (showTypeBadges) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = colors.surfaceVariant,
                                modifier = Modifier.padding(bottom = 3.dp)
                            ) {
                                Text(
                                    text = if (effectiveFlip) "One-Liner • Clue First" else "One-Liner Fact",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkMuted,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (lead.isNotBlank()) {
                            LatexText(
                                text = lead,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        if (isHiddenRecall) {
                            Surface(
                                onClick = onReveal,
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = colors.tealLight,
                                border = BorderStroke(0.9.dp, colors.teal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = tokens.minTouchTarget)
                                    .padding(top = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Visibility, contentDescription = null, tint = readableAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (effectiveFlip) "Tap to reveal key term / concept" else "Tap to reveal answer / fact detail",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = readableAccent
                                    )
                                }
                            }
                        } else {
                            LatexText(
                                text = body,
                                fontSize = 13.5.sp,
                                color = colors.ink,
                                lineHeight = (19.5f + lineBoost).sp
                            )
                        }
                    }
                    if (onToggleStar != null || onToggleMastered != null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (onToggleStar != null) {
                                IconButton(onClick = onToggleStar, modifier = Modifier.size(tokens.minTouchTarget)) {
                                    Icon(
                                        imageVector = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = if (isStarred) "Unstar fact" else "Star fact",
                                        tint = if (isStarred) colors.amber else colors.inkMuted
                                    )
                                }
                            }
                            if (onToggleMastered != null) {
                                IconButton(onClick = onToggleMastered, modifier = Modifier.size(tokens.minTouchTarget)) {
                                    Icon(
                                        imageVector = if (isMastered) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = if (isMastered) "Mark unmastered" else "Mark mastered",
                                        tint = if (isMastered) colors.green else colors.inkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        is StudyNoteBlock.MultiLinerCard -> {
            val effectiveFlip = flipPair || (recallMode && maskMode == RecallMaskMode.REVERSE_PROMPT)
            val isIncorrectStatus = block.statusTag.contains("Incorrect", ignoreCase = true)
            val isSkippedStatus = block.statusTag.contains("Skipped", ignoreCase = true)
            val statusColor = when {
                isIncorrectStatus -> colors.red
                isSkippedStatus -> colors.amber
                else -> readableAccent
            }
            val statusBg = when {
                isIncorrectStatus -> colors.redLight
                isSkippedStatus -> colors.amberLight
                else -> colors.tealLight
            }

            Card(
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        isMastered -> colors.greenLight.copy(alpha = 0.25f)
                        isStarred -> colors.amberLight.copy(alpha = 0.30f)
                        else -> tokens.cardContainerColor(colors)
                    }
                ),
                border = when {
                    isMastered -> BorderStroke(1.2.dp, colors.green.copy(alpha = 0.55f))
                    isStarred -> BorderStroke(1.2.dp, colors.amber)
                    else -> tokens.cardBorderStroke(colors)
                },
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("knowledge_block_${block.blockIndex}")
            ) {
                Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
                    // Card Header: Compact top index + metadata strip, followed by full-width title aligned with body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (onToggleExpand != null) Modifier.clickable { onToggleExpand() } else Modifier)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(tokens.pillRadius),
                                color = if (block.isQuestionCard) colors.navyBanner else colors.surfaceVariant,
                                border = if (block.isQuestionCard) null else BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = block.displayIndex,
                                    style = TabularIndexTextStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold),
                                    color = if (block.isQuestionCard) colors.navyBannerText else colors.inkBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            if (showTypeBadges) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val displayType = block.questionType.ifBlank { block.badge.ifBlank { "Concept Card" } }
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = colors.blueLight,
                                        border = BorderStroke(0.6.dp, colors.teal.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = displayType,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = readableAccent,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (block.statusTag.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = statusBg,
                                            border = BorderStroke(0.6.dp, statusColor.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = block.statusTag,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (!block.isQuestionCard && block.nestedBullets.isNotEmpty()) {
                                        Surface(shape = RoundedCornerShape(5.dp), color = colors.surfaceVariant) {
                                            Text(
                                                text = "${block.nestedBullets.size} sub-points",
                                                style = TabularIndexTextStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                                                color = colors.inkMuted,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (!block.isQuestionCard && block.optionsList.isEmpty()) {
                                        // [DEPRECATED 2026-11-30] Reason: Inline concatenation summed both paragraphs/nestedBullets and richSections (2x inflation) and hid counts < 120 words. Restore if: reverting to raw count heuristic.
                                        // val answerWordCount = remember(block) { ... }
                                        val answerWordCount = remember(block) {
                                            StudyNoteParser.countAnswerWords(block)
                                        }
                                        if (answerWordCount > 0) {
                                            Surface(shape = RoundedCornerShape(5.dp), color = colors.surfaceVariant) {
                                                Text(
                                                    text = "~$answerWordCount words",
                                                    style = TabularIndexTextStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                                                    color = colors.inkMuted,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            if (onToggleExpand != null) {
                                IconButton(onClick = onToggleExpand, modifier = Modifier.size(tokens.minTouchTarget)) {
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (isExpanded) "Collapse card" else "Expand card",
                                        tint = colors.inkMuted
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(7.dp))

                        if (!effectiveFlip) {
                            LatexText(
                                text = block.title,
                                fontSize = 15.5.sp,
                                fontWeight = if (block.isQuestionCard) FontWeight.SemiBold else FontWeight.Bold,
                                color = colors.inkBold,
                                lineHeight = (22.5f + lineBoost).sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            val reverseClue = when {
                                block.correctAnswer.isNotBlank() && block.keyTakeaway.isNotBlank() ->
                                    "Answer: ${block.correctAnswer}\nTakeaway: ${block.keyTakeaway.take(320)}${if (block.keyTakeaway.length > 320) "…" else ""}"
                                block.correctAnswer.isNotBlank() -> "Answer: ${block.correctAnswer}"
                                block.paragraphs.isNotEmpty() -> block.paragraphs.first()
                                block.nestedBullets.isNotEmpty() -> block.nestedBullets.joinToString("\n• ", prefix = "• ") { it.second }
                                else -> "Clue: Recall the concept title"
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.blueLight.copy(alpha = 0.65f),
                                border = BorderStroke(0.7.dp, colors.teal.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "CLUE / KEY ANSWER",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = readableAccent,
                                        letterSpacing = 0.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    LatexText(
                                        text = reverseClue,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkBold,
                                        lineHeight = 19.sp
                                    )
                                }
                            }
                        }
                    }

                    if (isExpanded) {
                        val correctLetter = Regex("""^\(?([A-E])\)?""").find(block.correctAnswer.trim().uppercase())?.groupValues?.get(1)
                        val hideOptionsNow = isHiddenRecall && (
                            effectiveFlip ||
                                maskMode == RecallMaskMode.PURE_FREE_RECALL ||
                                !showOptionsBeforeReveal
                            )

                        if (block.optionsList.isNotEmpty() && !hideOptionsNow) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                block.optionsList.forEach { (optKey, optText) ->
                                    val isCorrectOpt = correctLetter != null && optKey.equals(correctLetter, ignoreCase = true)
                                    val isSelfPicked = selectedSelfOption.equals(optKey, ignoreCase = true)
                                    val isCandidateWrong = block.candidateAnswer.equals(optKey, ignoreCase = true) && !isCorrectOpt

                                    val optBg = when {
                                        !isHiddenRecall && isCorrectOpt -> colors.greenLight.copy(alpha = 0.7f)
                                        !isHiddenRecall && (isSelfPicked || isCandidateWrong) -> colors.redLight.copy(alpha = 0.65f)
                                        isHiddenRecall && isSelfPicked -> colors.tealLight
                                        else -> colors.surfaceVariant.copy(alpha = 0.55f)
                                    }
                                    val optBorder = when {
                                        !isHiddenRecall && isCorrectOpt -> colors.green
                                        !isHiddenRecall && (isSelfPicked || isCandidateWrong) -> colors.red
                                        isHiddenRecall && isSelfPicked -> colors.teal
                                        else -> colors.border
                                    }
                                    val optTextColor = when {
                                        !isHiddenRecall && isCorrectOpt -> colors.green
                                        !isHiddenRecall && (isSelfPicked || isCandidateWrong) -> colors.red
                                        else -> colors.inkBold
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = optBg,
                                        border = BorderStroke(if (isSelfPicked || (!isHiddenRecall && isCorrectOpt)) 1.1.dp else 0.7.dp, optBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isHiddenRecall && onSelectSelfOption != null) {
                                                    Modifier.clickable { onSelectSelfOption(optKey) }
                                                } else Modifier
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(5.dp),
                                                color = optBorder.copy(alpha = 0.18f)
                                            ) {
                                                Text(
                                                    text = optKey,
                                                    style = TabularIndexTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                                                    color = optTextColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            LatexText(
                                                text = optText,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (!isHiddenRecall && isCorrectOpt) FontWeight.Bold else FontWeight.Normal,
                                                color = optTextColor,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (!isHiddenRecall && isCorrectOpt) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(5.dp),
                                                    color = colors.green.copy(alpha = 0.16f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(Icons.Default.Check, contentDescription = "Correct option", tint = colors.green, modifier = Modifier.size(13.dp))
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            text = "Correct",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = colors.green,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val optionsHighlightedCorrect = block.optionsList.isNotEmpty() &&
                            !hideOptionsNow &&
                            correctLetter != null &&
                            block.optionsList.any { it.first.equals(correctLetter, ignoreCase = true) }

                        if (isHiddenRecall && maskMode == RecallMaskMode.EXPLANATION_ONLY && block.correctAnswer.isNotBlank() && !optionsHighlightedCorrect) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.greenLight.copy(alpha = 0.65f),
                                border = BorderStroke(0.9.dp, colors.green.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Correct Answer: ${block.correctAnswer}",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.green
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        if (isHiddenRecall) {
                            val revealHint = when {
                                effectiveFlip -> "Tap to reveal full question stem & context"
                                maskMode == RecallMaskMode.EXPLANATION_ONLY -> "Tap to reveal formula, reasoning & key takeaway"
                                maskMode == RecallMaskMode.PURE_FREE_RECALL && block.optionsList.isNotEmpty() ->
                                    "Tap to reveal options, correct answer & explanation"
                                block.isQuestionCard -> buildString {
                                    append("Tap to reveal ")
                                    val parts = mutableListOf<String>()
                                    if (block.correctAnswer.isNotBlank()) parts.add("answer")
                                    if (block.formula.isNotBlank()) parts.add("formula")
                                    if (block.keyTakeaway.isNotBlank() || block.nestedBullets.isNotEmpty()) parts.add("explanation")
                                    append(if (parts.isEmpty()) "solution" else parts.joinToString(", "))
                                }
                                else -> "Tap to reveal explanation, formula & ${block.nestedBullets.size.coerceAtLeast(1)} points"
                            }
                            Surface(
                                onClick = onReveal,
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = colors.tealLight.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, colors.teal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = tokens.minTouchTarget)
                                    .testTag("reveal_card_${block.blockIndex}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = readableAccent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = revealHint,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = readableAccent
                                    )
                                }
                            }
                        } else {
                            if (effectiveFlip) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfaceVariant,
                                    border = BorderStroke(0.7.dp, colors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = if (block.isQuestionCard) "QUESTION PROMPT" else "CONCEPT TERM",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colors.inkMuted
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        LatexText(
                                            text = block.title,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkBold
                                        )
                                    }
                                }
                            }

                            if (block.correctAnswer.isNotBlank() && !optionsHighlightedCorrect) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.greenLight.copy(alpha = 0.7f),
                                    border = BorderStroke(0.9.dp, colors.green.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        LatexText(
                                            text = "Correct Answer: ${block.correctAnswer}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.green
                                        )
                                    }
                                }
                            }

                            if (block.richSections.isNotEmpty()) {
                                block.richSections.forEachIndexed { sIdx, sec ->
                                    when (sec) {
                                        is StudyNoteCardSection.Subheading -> {
                                            SubheadingBanner(
                                                label = sec.text,
                                                colors = colors,
                                                topPadding = if (sIdx == 0) 2.dp else 10.dp
                                            )
                                        }
                                        is StudyNoteCardSection.Paragraph -> {
                                            HierarchyParagraphView(
                                                text = sec.text,
                                                colors = colors,
                                                topPadding = if (sIdx == 0) 3.dp else 8.dp
                                            )
                                        }
                                        is StudyNoteCardSection.Bullet -> {
                                            HierarchyBulletRow(
                                                level = sec.level,
                                                text = sec.text,
                                                colors = colors
                                            )
                                        }
                                        is StudyNoteCardSection.Formula -> {
                                            Spacer(modifier = Modifier.height(7.dp))
                                            CardFormulaBox(formula = sec.text, colors = colors, showBadge = true)
                                        }
                                        is StudyNoteCardSection.Table -> {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            MarkdownTableBox(headers = sec.headers, rows = sec.rows, colors = colors)
                                        }
                                        is StudyNoteCardSection.Callout -> {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            SemanticCalloutCard(label = sec.label, body = sec.body, colors = colors)
                                        }
                                    }
                                }
                            } else {
                                block.paragraphs.forEachIndexed { pIdx, para ->
                                    HierarchyParagraphView(
                                        text = para,
                                        colors = colors,
                                        topPadding = if (pIdx == 0) 3.dp else 8.dp
                                    )
                                }

                                if (block.formula.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(7.dp))
                                    CardFormulaBox(formula = block.formula, colors = colors, showBadge = true)
                                }

                                if (block.nestedBullets.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        block.nestedBullets.forEach { (level, bulletText) ->
                                            HierarchyBulletRow(level = level, text = bulletText, colors = colors)
                                        }
                                    }
                                }
                            }

                            // Always render keyTakeaway when present (including Branch 6 cards with richSections)
                            if (block.keyTakeaway.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = colors.surfaceVariant.copy(alpha = 0.65f),
                                    border = BorderStroke(0.7.dp, colors.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "KEY TAKEAWAY & SOLUTION",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = readableAccent,
                                            letterSpacing = 0.4.sp
                                        )
                                        val cleanTakeawayLines = block.keyTakeaway
                                            .replace(Regex("""\s+-\s+\(([A-Ea-e])\)"""), "\n($1)")
                                            .lines()
                                            .map { it.trim() }
                                            .filter { it.isNotBlank() }
                                        cleanTakeawayLines.forEach { line ->
                                            val lineColon = remember(line) {
                                                StudyNoteParser.extractColonHeadingOrLead(line, requireKnownForInlineBody = false)
                                            }
                                            if (lineColon != null && !lineColon.label.contains("$")) {
                                                if (lineColon.isStandaloneHeading) {
                                                    Text(
                                                        text = "${lineColon.label.trim().removeSuffix(":")}:",
                                                        fontFamily = headingFontFamily,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.inkBold,
                                                        lineHeight = 20.sp
                                                    )
                                                } else {
                                                    val annotated = remember(
                                                        lineColon,
                                                        colors.inkBold,
                                                        colors.ink,
                                                        colors.surfaceVariant,
                                                        headingFontFamily,
                                                        bodyFontFamily
                                                    ) {
                                                        buildColonLeadAnnotatedString(
                                                            label = lineColon.label,
                                                            body = lineColon.body,
                                                            labelColor = colors.inkBold,
                                                            labelFontFamily = headingFontFamily,
                                                            bodyFontFamily = bodyFontFamily,
                                                            labelFontWeight = FontWeight.Bold,
                                                            labelFontSize = 13.5.sp,
                                                            bodyColor = colors.ink,
                                                            bodyFontSize = 12.5.sp,
                                                            codeBg = colors.surfaceVariant
                                                        )
                                                    }
                                                    Text(text = annotated, lineHeight = 19.sp)
                                                }
                                            } else {
                                                LatexText(
                                                    text = line,
                                                    fontSize = 12.5.sp,
                                                    color = colors.ink,
                                                    lineHeight = 18.5.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (onToggleStar != null || onToggleMastered != null || (recallMode && !isHiddenRecall && onHide != null)) {
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = colors.border.copy(alpha = 0.45f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (recallMode && !isHiddenRecall && onHide != null) {
                                    TextButton(onClick = onHide, modifier = Modifier.heightIn(min = tokens.minTouchTarget)) {
                                        Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Hide Answer", fontSize = 11.5.sp, color = colors.inkMuted, maxLines = 1, softWrap = false)
                                    }
                                }

                                if (onToggleStar != null) {
                                    TextButton(onClick = onToggleStar, modifier = Modifier.heightIn(min = tokens.minTouchTarget)) {
                                        Icon(
                                            imageVector = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = null,
                                            tint = if (isStarred) colors.amber else colors.inkMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isStarred) "Starred" else "Star",
                                            fontSize = 11.5.sp,
                                            color = if (isStarred) colors.amber else colors.inkMuted,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                if (onToggleMastered != null) {
                                    TextButton(onClick = onToggleMastered, modifier = Modifier.heightIn(min = tokens.minTouchTarget)) {
                                        Icon(
                                            imageVector = if (isMastered) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isMastered) colors.green else colors.inkMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isMastered) "Mastered" else "Mark Mastered",
                                            fontSize = 11.5.sp,
                                            color = if (isMastered) colors.green else colors.inkMuted,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        is StudyNoteBlock.Callout -> {
            SemanticCalloutCard(
                label = block.label,
                body = block.body,
                colors = colors,
                modifier = Modifier.testTag("knowledge_block_${block.blockIndex}")
            )
        }

        is StudyNoteBlock.Table -> {
            MarkdownTableBox(
                headers = block.headers,
                rows = block.rows,
                colors = colors,
                modifier = Modifier.testTag("knowledge_block_${block.blockIndex}")
            )
        }

        is StudyNoteBlock.Paragraph -> {
            Card(
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                border = tokens.cardBorderStroke(colors),
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("knowledge_block_${block.blockIndex}")
            ) {
                Box(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
                    HierarchyParagraphView(
                        text = block.text,
                        colors = colors,
                        topPadding = 0.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun SubheadingBanner(
    label: String,
    colors: ExamColorPalette,
    topPadding: androidx.compose.ui.unit.Dp = 10.dp
) {
    val headingFontFamily = MaterialTheme.typography.titleMedium.fontFamily ?: FontFamily.Default
    val cleanLabel = label.trim().removeSuffix(":")
    Text(
        text = "$cleanLabel:",
        fontFamily = headingFontFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = colors.inkBold,
        lineHeight = 22.5.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding, bottom = 3.dp)
    )
}

@Composable
private fun HierarchyParagraphView(
    text: String,
    colors: ExamColorPalette,
    topPadding: androidx.compose.ui.unit.Dp
) {
    val trimmedPara = text.trim()
    val isDisplayMathPara = (trimmedPara.startsWith("$$") && trimmedPara.endsWith("$$")) ||
        (trimmedPara.startsWith("\\[") && trimmedPara.endsWith("\\]"))
    if (isDisplayMathPara) {
        Spacer(modifier = Modifier.height(topPadding))
        CardFormulaBox(formula = trimmedPara, colors = colors, showBadge = false)
        return
    }

    val lines = remember(text) {
        text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }
    if (lines.isEmpty()) return

    val tokens = ExamTheme.tokens
    val headingFontFamily = MaterialTheme.typography.titleMedium.fontFamily ?: FontFamily.Default
    val bodyFontFamily = MaterialTheme.typography.bodyMedium.fontFamily ?: FontFamily.Default
    val lineBoost = if (tokens.distractionFreeReading) 2.5f else 0f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding),
        verticalArrangement = Arrangement.spacedBy(tokens.spacingXs)
    ) {
        lines.forEach { line ->
            val colonSplit = remember(line) {
                StudyNoteParser.extractColonHeadingOrLead(line, requireKnownForInlineBody = false)
            }
            if (colonSplit != null && colonSplit.isStandaloneHeading) {
                SubheadingBanner(
                    label = colonSplit.label,
                    colors = colors,
                    topPadding = 2.dp
                )
            } else if (colonSplit != null && !colonSplit.label.contains("$")) {
                val styledInline = remember(
                    colonSplit,
                    colors.inkBold,
                    colors.ink,
                    colors.surfaceVariant,
                    headingFontFamily,
                    bodyFontFamily
                ) {
                    buildColonLeadAnnotatedString(
                        label = colonSplit.label,
                        body = colonSplit.body,
                        labelColor = colors.inkBold,
                        labelFontFamily = headingFontFamily,
                        bodyFontFamily = bodyFontFamily,
                        labelFontWeight = FontWeight.Bold,
                        labelFontSize = 15.sp,
                        bodyColor = colors.ink,
                        bodyFontSize = 13.5.sp,
                        codeBg = colors.surfaceVariant
                    )
                }
                Text(
                    text = styledInline,
                    lineHeight = (22f + lineBoost).sp
                )
            } else {
                LatexText(
                    text = line,
                    fontSize = 13.5.sp,
                    color = colors.ink,
                    lineHeight = (21f + lineBoost).sp
                )
            }
        }
    }
}

@Composable
private fun HierarchyBulletRow(
    level: Int,
    text: String,
    colors: ExamColorPalette
) {
    val headingFontFamily = MaterialTheme.typography.titleMedium.fontFamily ?: FontFamily.Default
    val bodyFontFamily = MaterialTheme.typography.bodyMedium.fontFamily ?: FontFamily.Default
    val indentDp = ((level - 1).coerceIn(0, 2) * 14).dp
    val bulletLead = remember(text) {
        val t = text.trim()
        val split = StudyNoteParser.extractColonHeadingOrLead(t, requireKnownForInlineBody = false)
        if (split != null && !split.label.contains("$")) split else null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = indentDp, top = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = if (level <= 1) "•" else "◦",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = colors.teal,
            modifier = Modifier.padding(end = 7.dp, top = 2.dp)
        )
        if (bulletLead != null && bulletLead.isStandaloneHeading) {
            Text(
                text = "${bulletLead.label.trim().removeSuffix(":")}:",
                fontFamily = headingFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkBold,
                lineHeight = 20.5.sp,
                modifier = Modifier.weight(1f)
            )
        } else if (bulletLead != null && bulletLead.body.isNotBlank()) {
            val annotated = remember(
                bulletLead,
                colors.inkBold,
                colors.ink,
                colors.surfaceVariant,
                headingFontFamily,
                bodyFontFamily
            ) {
                buildColonLeadAnnotatedString(
                    label = bulletLead.label,
                    body = bulletLead.body,
                    labelColor = colors.inkBold,
                    labelFontFamily = headingFontFamily,
                    bodyFontFamily = bodyFontFamily,
                    labelFontWeight = FontWeight.Bold,
                    labelFontSize = 14.5.sp,
                    bodyColor = colors.ink,
                    bodyFontSize = 13.sp,
                    codeBg = colors.surfaceVariant
                )
            }
            Text(
                text = annotated,
                lineHeight = 20.5.sp,
                modifier = Modifier.weight(1f)
            )
        } else {
            LatexText(
                text = text,
                fontSize = 13.sp,
                color = colors.ink,
                lineHeight = 19.5.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private fun buildColonLeadAnnotatedString(
    label: String,
    body: String,
    labelColor: Color,
    labelFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    labelFontWeight: FontWeight,
    bodyColor: Color,
    bodyFontSize: TextUnit,
    codeBg: Color,
    labelFontSize: TextUnit = bodyFontSize
): AnnotatedString {
    val bodyClean = runCatching { LatexHelper.normalizeLatexAndMarkdown(body) }.getOrDefault(body)
    val bodyAnnotated = runCatching {
        if (LatexHelper.hasLatex(bodyClean)) {
            LatexHelper.buildLatexAnnotatedString(
                text = bodyClean,
                baseColor = bodyColor,
                baseFontSize = bodyFontSize,
                isBold = false,
                codeFontFamily = MonospaceFontFamily,
                codeBackground = codeBg
            )
        } else {
            RichTextHelper.buildRichText(
                text = bodyClean,
                baseColor = bodyColor,
                baseFontSize = bodyFontSize,
                isBold = false,
                codeFontFamily = MonospaceFontFamily,
                codeBackground = codeBg
            )
        }
    }.getOrElse {
        RichTextHelper.buildRichText(
            text = bodyClean,
            baseColor = bodyColor,
            baseFontSize = bodyFontSize,
            isBold = false,
            codeFontFamily = MonospaceFontFamily,
            codeBackground = codeBg
        )
    }

    return buildAnnotatedString {
        val labelStart = length
        append("${label.trim().removeSuffix(":")}:")
        addStyle(
            style = SpanStyle(
                color = labelColor,
                fontFamily = labelFontFamily,
                fontWeight = labelFontWeight,
                fontSize = labelFontSize
            ),
            start = labelStart,
            end = length
        )
        append(" ")
        pushStyle(SpanStyle(fontFamily = bodyFontFamily))
        append(bodyAnnotated)
        pop()
    }
}

private enum class CalloutTone { AMBER, RED, TEAL }

private fun classifyCalloutTone(label: String): CalloutTone {
    val lower = label.lowercase()
    return when {
        listOf("trap", "pitfall", "mistake", "warning").any { it in lower } -> CalloutTone.RED
        listOf("tip", "trick", "mnemonic", "memory hook", "hint", "recap").any { it in lower } -> CalloutTone.AMBER
        else -> CalloutTone.TEAL
    }
}

@Composable
private fun SemanticCalloutCard(
    label: String,
    body: String,
    colors: ExamColorPalette,
    modifier: Modifier = Modifier
) {
    val tokens = ExamTheme.tokens
    val tone = remember(label) { classifyCalloutTone(label) }
    val containerColor = when (tone) {
        CalloutTone.AMBER -> colors.amberLight.copy(alpha = 0.85f)
        CalloutTone.RED -> colors.redLight.copy(alpha = 0.78f)
        CalloutTone.TEAL -> colors.blueLight.copy(alpha = 0.82f)
    }
    val accentColor = when (tone) {
        CalloutTone.AMBER -> colors.amber
        CalloutTone.RED -> colors.red
        CalloutTone.TEAL -> colors.teal
    }
    val labelColor = when (tone) {
        CalloutTone.AMBER -> colors.badgeWarningText
        CalloutTone.RED -> colors.badgeDangerText
        CalloutTone.TEAL -> if (colors.isDark) colors.inkBold else colors.tealDark
    }
    val icon = when (tone) {
        CalloutTone.AMBER -> Icons.Default.Lightbulb
        CalloutTone.RED -> Icons.Default.Warning
        CalloutTone.TEAL -> Icons.Default.AutoAwesome
    }

    Surface(
        shape = RoundedCornerShape(tokens.controlRadius),
        color = containerColor,
        border = BorderStroke(0.9.dp, accentColor.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )
            Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = label.trim().removeSuffix(":").uppercase(),
                        fontFamily = MaterialTheme.typography.titleMedium.fontFamily ?: FontFamily.Default,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = labelColor,
                        letterSpacing = 0.4.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LatexText(
                    text = body,
                    fontSize = 13.sp,
                    color = colors.inkBold,
                    lineHeight = if (tokens.distractionFreeReading) 22.sp else 19.5.sp
                )
            }
        }
    }
}

@Composable
private fun CardFormulaBox(
    formula: String,
    colors: ExamColorPalette,
    showBadge: Boolean
) {
    val tokens = ExamTheme.tokens
    val formulaInk = if (colors.isDark) colors.inkBold else colors.tealDark
    Surface(
        shape = RoundedCornerShape(tokens.controlRadius),
        color = colors.blueLight,
        border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            if (showBadge) {
                Text(
                    text = "FORMULA",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = formulaInk,
                    letterSpacing = 0.4.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            if (MathFormulaParser.has2DMath(formula)) {
                MathFormulaView(formula = formula, color = formulaInk, fontSize = 14.sp)
            } else {
                LatexText(text = formula, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = formulaInk)
            }
        }
    }
}

@Composable
private fun MarkdownTableBox(
    headers: List<String>,
    rows: List<List<String>>,
    colors: ExamColorPalette,
    modifier: Modifier = Modifier
) {
    val tokens = ExamTheme.tokens
    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = tokens.cardBorderStroke(colors),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(8.dp)
        ) {
            val headerFontFamily = MaterialTheme.typography.titleMedium.fontFamily ?: FontFamily.Default
            Row(modifier = Modifier.background(colors.surfaceVariant)) {
                headers.forEach { hdr ->
                    Text(
                        text = hdr,
                        fontFamily = headerFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        modifier = Modifier
                            .width(140.dp)
                            .padding(8.dp)
                    )
                }
            }
            rows.forEachIndexed { rIdx, row ->
                Row(
                    modifier = Modifier.background(
                        if (rIdx % 2 == 1) colors.background else colors.surface
                    )
                ) {
                    headers.indices.forEach { cIdx ->
                        LatexText(
                            text = row.getOrNull(cIdx).orEmpty(),
                            fontSize = 12.sp,
                            color = colors.ink,
                            modifier = Modifier
                                .width(140.dp)
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}
