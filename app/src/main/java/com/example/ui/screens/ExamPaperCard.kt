package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaperEntity
import com.example.data.effectiveCategory
import com.example.model.PaperCategory
import com.example.ui.theme.ExamTheme
import com.example.util.ExamNumberGenerator
import com.example.util.FolderPathHelper
import com.example.util.PaperLanguageDetector
import java.util.Locale

/**
 * Clean Examination Test Set Card:
 * - Title, set number, subject tag
 * - Specs: questions count, marks, duration (e.g. "100 Questions • 100 Marks • 120 Mins")
 * - Status chips (Completed / In Progress / Not Attempted)
 * - Prominent Test Action Button (Start Test / Resume / Review Analysis)
 * - Zero commercial clutter (100% unlocked for direct testing)
 */
@Composable
fun PaperExamCard(
    paper: PaperEntity,
    isActive: Boolean,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    isCompleted: Boolean,
    isInProgress: Boolean,
    attemptScore: Double? = null,
    detectedLanguages: List<String>? = null,
    onOpenMaster: () -> Unit,
    onTakeTest: () -> Unit,
    onAssignFolder: () -> Unit,
    onChangeCategory: (PaperCategory) -> Unit = {},
    onExport: () -> Unit = {},
    onDelete: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    val effectiveCategory = remember(paper.manualCategory, paper.title, paper.subject, paper.topic, paper.setNumber, paper.questionCount) {
        paper.effectiveCategory()
    }
    val durationMins = if (paper.durationMinutes > 0) paper.durationMinutes else if (paper.questionCount > 0) paper.questionCount else 60
    val totalMarksVal = if (paper.questionCount > 0) paper.questionCount * paper.positiveMarks else 100.0
    val totalMarksLabel = if (totalMarksVal % 1.0 == 0.0) totalMarksVal.toInt().toString() else String.format(Locale.US, "%.2f", totalMarksVal)

    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) colors.teal.copy(alpha = 0.06f) else tokens.cardContainerColor(colors)
        ),
        border = tokens.cardBorderStroke(colors, highlighted = isSelected || isActive, highlightColor = colors.teal),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelectionMode) Modifier.clickable { onToggleSelect() } else Modifier
            )
    ) {
        Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
            // Row 1: Compact primary identifiers + trailing action icons (prevents badge clipping)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSelectionMode) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { onToggleSelect() },
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.teal,
                                uncheckedColor = colors.inkMuted
                            ),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Set Number Pill
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = colors.surfaceVariant,
                        border = BorderStroke(0.6.dp, colors.border)
                    ) {
                        Text(
                            text = ExamNumberGenerator.formatSetDisplayLabel(paper.setNumber),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    // Category Pill (Tap to reclassify Mock / PYQ / Sectional)
                    Box {
                        val (catBg, catFg, catText) = when (effectiveCategory) {
                            PaperCategory.PYQ -> Triple(colors.badgeWarningBg, colors.badgeWarningText, "PYQ")
                            PaperCategory.SECTIONAL -> Triple(colors.badgeSuccessBg, colors.badgeSuccessText, "SECTIONAL")
                            PaperCategory.STUDY_NOTES -> Triple(colors.tealLight, colors.tealDark, "NOTES")
                            else -> Triple(colors.infoBadgeBg, colors.infoBadgeText, "MOCK")
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = catBg,
                            modifier = Modifier.clickable(enabled = !isSelectionMode) { showCategoryMenu = true }
                        ) {
                            Text(
                                text = catText,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = catFg,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        DropdownMenu(expanded = showCategoryMenu, onDismissRequest = { showCategoryMenu = false }) {
                            listOf(
                                PaperCategory.MOCK_TEST,
                                PaperCategory.PYQ,
                                PaperCategory.SECTIONAL,
                                PaperCategory.STUDY_NOTES,
                                PaperCategory.AUTO
                            ).forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.label, fontSize = 12.5.sp) },
                                    onClick = {
                                        showCategoryMenu = false
                                        onChangeCategory(cat)
                                    }
                                )
                            }
                        }
                    }
                }

                if (!isSelectionMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onExport,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "Share Paper",
                                tint = colors.teal,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete Paper",
                                tint = colors.red,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Dedicated full-width scrollable badge strip for subject & attempt status (eliminates clipping)
            if (paper.subject.isNotBlank() || isCompleted || isInProgress) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (paper.subject.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = colors.infoBadgeBg,
                            border = BorderStroke(0.5.dp, colors.teal.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = FolderPathHelper.formatDisplayPath(paper.subject).substringAfterLast(">").trim(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.infoBadgeText,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (isCompleted) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = colors.badgeSuccessBg,
                            border = BorderStroke(0.6.dp, colors.green.copy(alpha = 0.6f))
                        ) {
                            val scoreStr = attemptScore?.let { String.format(Locale.US, "%.2f", it) }
                            Text(
                                text = if (scoreStr != null) "✓ Completed ($scoreStr pts)" else "✓ Completed",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.badgeSuccessText,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (isInProgress) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = colors.badgeWarningBg,
                            border = BorderStroke(0.6.dp, colors.amber.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "⏳ In Progress",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.badgeWarningText,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Row 2: Title
            Text(
                text = paper.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Row 3: Exam Specifications (Horizontally scrollable single line)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${paper.questionCount} Questions",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.inkMuted,
                    maxLines = 1,
                    softWrap = false
                )
                Text("•", fontSize = 11.sp, color = colors.border, maxLines = 1, softWrap = false)
                Text(
                    text = "$totalMarksLabel Marks",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.inkMuted,
                    maxLines = 1,
                    softWrap = false
                )
                Text("•", fontSize = 11.sp, color = colors.border, maxLines = 1, softWrap = false)
                Text(
                    text = "$durationMins Mins",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.inkMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            val resolvedLanguages = remember(detectedLanguages, paper.id, paper.updatedAt, paper.title) {
                detectedLanguages ?: PaperLanguageDetector.detectLanguagesCached(
                    paperId = paper.id,
                    updatedAt = paper.updatedAt,
                    rawText = paper.rawText,
                    title = paper.title
                )
            }
            Text(
                text = PaperLanguageDetector.formatAvailableLabel(resolvedLanguages),
                fontSize = 11.sp,
                color = colors.inkMuted.copy(alpha = 0.85f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Row 4: Primary Action Button (Start / Resume / Review)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val primaryBtnContainer = when {
                    isCompleted -> colors.green
                    isInProgress -> colors.amber
                    else -> colors.primaryButtonBg
                }
                // [DEPRECATED 2026-12-01] Reason: Fixed Color.White text failed contrast against bright dark-mode green (#34D399) and amber (#FBBF24). Replaced with luminance-aware contrastOn(). Restore if: fixed white button text is preferred.
                // val primaryBtnContent = if (isCompleted || isInProgress) Color.White else colors.primaryButtonText
                val primaryBtnContent = if (isCompleted || isInProgress) {
                    com.example.ui.theme.contrastOn(primaryBtnContainer, darkContent = Color(0xFF0F172A), lightContent = Color.White)
                } else {
                    colors.primaryButtonText
                }
                Button(
                    onClick = onTakeTest,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryBtnContainer,
                        contentColor = primaryBtnContent
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isCompleted -> "Review Analysis"
                            isInProgress -> "Resume Test"
                            else -> "Start Test"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onOpenMaster,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, colors.border),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Master",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                IconButton(
                    onClick = onAssignFolder,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DriveFileMove,
                        contentDescription = "Move to Folder",
                        tint = colors.inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Delete Question Set?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = { Text("Are you sure you want to permanently delete \"${paper.title}\"? All questions and past attempts will be removed.", fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.red, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkBold)
                }
            }
        )
    }
}

/**
 * Batch selection toolbar displayed when multiple test sets are selected.
 */
@Composable
fun BatchSelectionToolbar(
    selectedCount: Int,
    totalCount: Int,
    onSelectAll: () -> Unit,
    onAssignCategory: (PaperCategory) -> Unit = {},
    onExportClick: () -> Unit,
    onMoveClick: () -> Unit
) {
    val colors = ExamTheme.colors
    var showBatchCategoryMenu by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.tealLight,
        border = BorderStroke(1.dp, colors.teal),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedCount == 0) "Tap sets to select" else "$selectedCount selected",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.tealDark,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onSelectAll,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (selectedCount == totalCount && totalCount > 0) "Deselect All" else "Select All",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.tealDark
                    )
                }
            }

            if (selectedCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        OutlinedButton(
                            onClick = { showBatchCategoryMenu = true },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.tealDark),
                            border = BorderStroke(1.dp, colors.teal),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Label, contentDescription = "Set Category", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Type", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        DropdownMenu(expanded = showBatchCategoryMenu, onDismissRequest = { showBatchCategoryMenu = false }) {
                            listOf(
                                PaperCategory.MOCK_TEST,
                                PaperCategory.PYQ,
                                PaperCategory.SECTIONAL,
                                PaperCategory.STUDY_NOTES,
                                PaperCategory.AUTO
                            ).forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text("Mark as ${cat.label}", fontSize = 12.5.sp) },
                                    onClick = {
                                        showBatchCategoryMenu = false
                                        onAssignCategory(cat)
                                    }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onExportClick,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.tealDark),
                        border = BorderStroke(1.dp, colors.teal),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export ($selectedCount)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = onMoveClick,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.teal,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Move", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
