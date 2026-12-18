package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.IosBottomSheetDialog
import com.example.ui.components.IosCheckmarkRow
import com.example.ui.components.IosGreenSwitch
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosInsetGroupCard
import com.example.ui.components.IosSheetHeader
import com.example.ui.theme.ExamTheme

/**
 * Active Recall setup — native iOS bottom sheet (grabber, centered title, Done, inset grouped
 * sections, green switches, checkmark selection rows). Behaviour and callbacks are unchanged.
 */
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
    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "active_recall_settings_dialog",
        maxHeightFraction = 0.92f
    ) {
        IosSheetHeader(
            title = "Active Recall Setup",
            onClose = onDismiss,
            doneLabel = "Done",
            onDone = onDismiss
        )
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Master switch
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IosInsetGroupCard {
                    RecallSwitchRow(
                        title = "Enable Active Recall Masking",
                        checked = recallMode,
                        onCheckedChange = onToggleRecallMode
                    )
                }
                RecallSectionFooter("Conceals target answers so you actively retrieve knowledge before verifying.")
            }

            // Masking strategy
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RecallSectionHeader("RECALL MASKING STRATEGY")
                IosInsetGroupCard {
                    val modes = RecallMaskMode.entries
                    modes.forEachIndexed { index, mode ->
                        IosCheckmarkRow(
                            title = mode.title,
                            subtitle = mode.subtitle,
                            selected = maskMode == mode,
                            onClick = { onSelectMaskMode(mode) }
                        )
                        if (index < modes.lastIndex) IosHairlineDivider(startIndent = 14.dp)
                    }
                }
            }

            // Type filter
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RecallSectionHeader("QUESTION & CONTENT TYPE FILTER")
                val typeOptions = buildList {
                    add(RecallTypeFilter.ALL to totalItems)
                    if (incorrectCount > 0) add(RecallTypeFilter.INCORRECT to incorrectCount)
                    if (skippedCount > 0) add(RecallTypeFilter.SKIPPED to skippedCount)
                    if (mcqCount > 0) add(RecallTypeFilter.MCQ to mcqCount)
                    if (conceptCount > 0) add(RecallTypeFilter.CONCEPTS to conceptCount)
                    if (oneLinerCount > 0) add(RecallTypeFilter.ONE_LINERS to oneLinerCount)
                    if (qaCount > 0) add(RecallTypeFilter.QA_CARDS to qaCount)
                }
                IosInsetGroupCard {
                    typeOptions.forEachIndexed { index, (option, count) ->
                        IosCheckmarkRow(
                            title = "${option.label} ($count)",
                            selected = typeFilter == option,
                            onClick = { onSelectTypeFilter(option) }
                        )
                        if (index < typeOptions.lastIndex) IosHairlineDivider(startIndent = 14.dp)
                    }
                }
            }

            // Presentation switches
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RecallSectionHeader("CARD PRESENTATION & VISIBILITY")
                IosInsetGroupCard {
                    RecallSwitchRow(
                        title = "Show Question Type & Status Tags",
                        subtitle = "Displays MCQ/Formula/Concept type & Incorrect/Skipped tags",
                        checked = showTypeBadges,
                        onCheckedChange = onToggleShowTypeBadges
                    )
                    IosHairlineDivider(startIndent = 14.dp)
                    RecallSwitchRow(
                        title = "Show MCQ Choices Before Reveal",
                        subtitle = "Inspect & test options (A–D) before revealing the key",
                        checked = showOptionsBeforeReveal,
                        onCheckedChange = onToggleShowOptionsBeforeReveal
                    )
                    IosHairlineDivider(startIndent = 14.dp)
                    RecallSwitchRow(
                        title = "Focused Flashcard Deck Mode",
                        subtitle = "Study one question at a time with Got It & Prev/Next controls",
                        checked = isDeckMode,
                        onCheckedChange = onToggleDeckMode
                    )
                }
            }

            // Batch actions
            IosInsetGroupCard {
                RecallActionRow(
                    label = "Reset Recall",
                    icon = Icons.Default.Refresh,
                    onClick = {
                        onHideAll()
                        onDismiss()
                    }
                )
                IosHairlineDivider(startIndent = 14.dp)
                RecallActionRow(
                    label = "Reveal All",
                    icon = Icons.Default.Visibility,
                    onClick = {
                        onRevealAll()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun RecallSectionHeader(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        color = ExamTheme.colors.inkMuted,
        modifier = Modifier.padding(start = 16.dp)
    )
}

@Composable
private fun RecallSectionFooter(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = ExamTheme.colors.inkMuted,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun RecallSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    val colors = ExamTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, fontSize = 16.sp, color = colors.inkBold)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, fontSize = 12.sp, lineHeight = 16.sp, color = colors.inkMuted)
            }
        }
        IosGreenSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun RecallActionRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val colors = ExamTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = colors.teal, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = label, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = colors.teal, maxLines = 1)
    }
}
