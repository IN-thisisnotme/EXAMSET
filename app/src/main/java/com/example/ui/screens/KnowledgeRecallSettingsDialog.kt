package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.ExamTheme

@Composable
internal fun ActiveRecallSettingsDialog(
    recallMode: Boolean,
    maskMode: RecallMaskMode,
    typeFilter: RecallTypeFilter,
    showTypeBadges: Boolean,
    showOptionsBeforeReveal: Boolean,
    isDeckMode: Boolean,
    totalItems: Int,
    incorrectCount: Int,
    skippedCount: Int,
    mcqCount: Int,
    conceptCount: Int,
    oneLinerCount: Int,
    qaCount: Int,
    onToggleRecallMode: (Boolean) -> Unit,
    onSelectMaskMode: (RecallMaskMode) -> Unit,
    onSelectTypeFilter: (RecallTypeFilter) -> Unit,
    onToggleShowTypeBadges: (Boolean) -> Unit,
    onToggleShowOptionsBeforeReveal: (Boolean) -> Unit,
    onToggleDeckMode: (Boolean) -> Unit,
    onRevealAll: () -> Unit,
    onHideAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = ExamTheme.adaptive.dialogMaxWidthDp)
                .heightIn(max = 720.dp)
                .testTag("active_recall_settings_dialog"),
            shape = RoundedCornerShape(tokens.dialogRadius),
            color = colors.surface,
            border = BorderStroke(tokens.cardBorderWidth.coerceAtLeast(1.dp), colors.border),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(shape = RoundedCornerShape(10.dp), color = colors.tealLight) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = colors.tealDark,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Active Recall Studio Setup",
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "Choose question types, masking rules & drill mode",
                                fontSize = 11.5.sp,
                                color = colors.inkMuted
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(tokens.minTouchTarget)) {
                        Icon(Icons.Default.Close, contentDescription = "Close setup", tint = colors.inkMuted)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(tokens.spacingMd)
                ) {
                    // Section 1: Master Active Recall Switch
                    Surface(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        color = if (recallMode) colors.tealLight.copy(alpha = 0.45f) else colors.surfaceVariant,
                        border = BorderStroke(1.dp, if (recallMode) colors.teal else colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Enable Active Recall Masking",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                                Text(
                                    text = "Conceals target answers so you actively retrieve knowledge before verifying.",
                                    fontSize = 11.sp,
                                    color = colors.inkMuted
                                )
                            }
                            Switch(
                                checked = recallMode,
                                onCheckedChange = onToggleRecallMode,
                                colors = SwitchDefaults.colors(checkedTrackColor = colors.teal)
                            )
                        }
                    }

                    // Section 2: What Should Active Recall Hide / Prompt?
                    Column(verticalArrangement = Arrangement.spacedBy(tokens.spacingXs)) {
                        Text(
                            text = "RECALL MASKING STRATEGY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = colors.inkMuted
                        )
                        RecallMaskMode.entries.forEach { mode ->
                            val selected = maskMode == mode
                            Surface(
                                onClick = { onSelectMaskMode(mode) },
                                shape = RoundedCornerShape(tokens.cardRadius),
                                color = if (selected) colors.tealLight.copy(alpha = 0.55f) else tokens.cardContainerColor(colors),
                                border = tokens.cardBorderStroke(colors, highlighted = selected),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = tokens.minTouchTarget)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (selected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (selected) colors.teal else colors.inkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) colors.tealDark else colors.inkBold
                                        )
                                        Text(
                                            text = mode.subtitle,
                                            fontSize = 11.sp,
                                            color = colors.inkMuted,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Section 3: Filter by Question Type / Remediation Status
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "QUESTION & CONTENT TYPE FILTER",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = colors.inkMuted
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val typeOptions = buildList {
                                add(RecallTypeFilter.ALL to totalItems)
                                if (incorrectCount > 0) add(RecallTypeFilter.INCORRECT to incorrectCount)
                                if (skippedCount > 0) add(RecallTypeFilter.SKIPPED to skippedCount)
                                if (mcqCount > 0) add(RecallTypeFilter.MCQ to mcqCount)
                                if (conceptCount > 0) add(RecallTypeFilter.CONCEPTS to conceptCount)
                                if (oneLinerCount > 0) add(RecallTypeFilter.ONE_LINERS to oneLinerCount)
                                if (qaCount > 0) add(RecallTypeFilter.QA_CARDS to qaCount)
                            }
                            typeOptions.forEach { (option, count) ->
                                val isSel = typeFilter == option
                                FilterChip(
                                    selected = isSel,
                                    onClick = { onSelectTypeFilter(option) },
                                    modifier = Modifier.heightIn(min = tokens.minTouchTarget),
                                    shape = RoundedCornerShape(tokens.pillRadius),
                                    label = {
                                        Text(
                                            text = "${option.label} ($count)",
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.tealLight,
                                        selectedLabelColor = colors.tealDark
                                    )
                                )
                            }
                        }
                    }

                    // Section 4: Card Display & Drill Preferences
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "CARD PRESENTATION & VISIBILITY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = colors.inkMuted
                        )
                        Surface(
                            shape = RoundedCornerShape(tokens.cardRadius),
                            color = tokens.cardContainerColor(colors),
                            border = tokens.cardBorderStroke(colors),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Show Question Type & Status Tags", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                                        Text("Displays MCQ/Formula/Concept type & Incorrect/Skipped tags", fontSize = 10.5.sp, color = colors.inkMuted)
                                    }
                                    Switch(
                                        checked = showTypeBadges,
                                        onCheckedChange = onToggleShowTypeBadges,
                                        colors = SwitchDefaults.colors(checkedTrackColor = colors.teal)
                                    )
                                }
                                HorizontalDivider(color = colors.border.copy(alpha = 0.5f))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Show MCQ Choices Before Reveal", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                                        Text("Inspect & test options (A–D) before revealing the key", fontSize = 10.5.sp, color = colors.inkMuted)
                                    }
                                    Switch(
                                        checked = showOptionsBeforeReveal,
                                        onCheckedChange = onToggleShowOptionsBeforeReveal,
                                        colors = SwitchDefaults.colors(checkedTrackColor = colors.teal)
                                    )
                                }
                                HorizontalDivider(color = colors.border.copy(alpha = 0.5f))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Focused Flashcard Deck Mode", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                                        Text("Study one question at a time with Got It & Prev/Next controls", fontSize = 10.5.sp, color = colors.inkMuted)
                                    }
                                    Switch(
                                        checked = isDeckMode,
                                        onCheckedChange = onToggleDeckMode,
                                        colors = SwitchDefaults.colors(checkedTrackColor = colors.teal)
                                    )
                                }
                            }
                        }
                    }

                    // Quick Batch Reveal / Reset
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onHideAll()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = tokens.minTouchTarget)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Reset Recall", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                onRevealAll()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = tokens.minTouchTarget)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Reveal All", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = tokens.minTouchTarget)
                ) {
                    Text("Done & Apply", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
