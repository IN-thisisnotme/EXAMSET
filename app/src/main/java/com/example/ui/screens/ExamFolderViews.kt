package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import com.example.ui.components.compositeRowKey
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TrendingDown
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AttemptEntity
import com.example.data.DailyStudyAnalyticsEntity
import com.example.data.DashboardPreferences
import com.example.data.PaperEntity
import com.example.data.effectiveCategory
import com.example.model.FolderItem
import com.example.model.PaperCategory
import com.example.ui.LibraryIndexState
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.parseHexColorSafe
import com.example.util.ExamNumberGenerator
import com.example.util.FolderPathHelper
import com.example.util.PaperLanguageDetector
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

enum class QuickFeatureAction(val label: String) {
    STUDY_NOTES("Knowledge Sets"),
    VOCABULARY("Vocabulary"),
    MOCK_TESTS("Mock Tests"),
    PYQS("PYPs"),
    ATTEMPTED("Attempted"),
    WEAK_AREAS("Weak Areas"),
    PRINTABLE_PDFS("PDFs / Print")
}

@Composable
fun SuggestedNextTestCard(
    paper: PaperEntity,
    isInProgress: Boolean,
    onStartOrResume: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val durationMins = if (paper.durationMinutes > 0) paper.durationMinutes else paper.questionCount.coerceAtLeast(30)
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colors.navyBanner),
        modifier = modifier
            .fillMaxWidth()
            .testTag("suggested_next_test_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isInProgress) "CONTINUE IN PROGRESS" else "SUGGESTED NEXT TEST",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = colors.navyBannerText.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = paper.title.ifBlank { "Practice Question Set" },
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.navyBannerText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${paper.questionCount} Qs • $durationMins Mins • ${paper.effectiveCategory().label}",
                    fontSize = 11.sp,
                    color = colors.navyBannerText.copy(alpha = 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onStartOrResume,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.teal,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("suggested_next_test_cta")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isInProgress) "Resume" else "Start",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun RootExamSeriesHorizontalCard(
    folder: FolderItem,
    totalSets: Int,
    completedSets: Int,
    notesCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val folderColor = parseHexColorSafe(folder.color)
    val progress = if (totalSets > 0) (completedSets.toFloat() / totalSets.toFloat()).coerceIn(0f, 1f) else 0f

    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = tokens.cardBorderStroke(colors),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        modifier = modifier
            .width(248.dp)
            .clickable { onClick() }
            .testTag("horizontal_series_card_${folder.id}")
    ) {
        Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = folderColor.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, folderColor.copy(alpha = 0.35f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = folderColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.name,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$completedSets / $totalSets Tests",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                if (notesCount > 0) {
                    Surface(shape = RoundedCornerShape(6.dp), color = colors.tealLight) {
                        Text(
                            text = "$notesCount Notes",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.tealDark,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(4.dp),
                color = colors.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .background(
                                if (progress >= 1f && totalSets > 0) colors.green else folderColor,
                                RoundedCornerShape(4.dp)
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun QuickFeatureStripRow(
    notesCount: Int,
    vocabWordCount: Int = 0,
    mockCount: Int,
    pyqCount: Int,
    attemptedCount: Int,
    weakCount: Int,
    onActionClick: (QuickFeatureAction) -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val itemsSpec: List<Triple<QuickFeatureAction, ImageVector, Pair<Color, Int?>>> = listOf(
        Triple(QuickFeatureAction.STUDY_NOTES, Icons.AutoMirrored.Filled.MenuBook, colors.teal to notesCount),
        Triple(QuickFeatureAction.VOCABULARY, Icons.Default.Translate, colors.tealDark to vocabWordCount),
        Triple(QuickFeatureAction.MOCK_TESTS, Icons.Default.Quiz, colors.primaryButtonBg to mockCount),
        Triple(QuickFeatureAction.PYQS, Icons.Default.History, colors.amber to pyqCount),
        Triple(QuickFeatureAction.ATTEMPTED, Icons.Default.CheckCircle, colors.green to attemptedCount),
        Triple(QuickFeatureAction.WEAK_AREAS, Icons.Default.TrendingDown, colors.red to weakCount),
        Triple(QuickFeatureAction.PRINTABLE_PDFS, Icons.Default.PictureAsPdf, colors.inkBold to null)
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm),
        contentPadding = PaddingValues(vertical = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(itemsSpec, key = { it.first.name }) { (action, icon, style) ->
            val (tint, count) = style
            Surface(
                onClick = { onActionClick(action) },
                shape = RoundedCornerShape(tokens.cardRadius),
                color = tokens.cardContainerColor(colors),
                border = tokens.cardBorderStroke(colors),
                modifier = Modifier
                    .widthIn(min = 92.dp, max = 148.dp)
                    .heightIn(min = 82.dp)
                    .testTag("quick_feature_${action.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = tint.copy(alpha = 0.13f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(imageVector = icon, contentDescription = action.label, tint = tint, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (count != null && count > 0) "${action.label} ($count)" else action.label,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold,
                        maxLines = 2,
                        softWrap = true,
                        lineHeight = 13.5.sp,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Root Examination Folder Card featuring:
 * - Emblem / Seal badge
 * - Examination folder name
 * - Total available tests recursive count
 * - Completed sets and monthly activity counters
 * - Horizontal progress bar (e.g. 24 / 60)
 * - Three-dots action dropdown menu (Rename, Duplicate, Recolor, Delete)
 */
@Composable
fun RootExamFolderCard(
    folder: FolderItem,
    totalAvailableSets: Int,
    completedSets: Int,
    monthAttemptedCount: Int,
    availableLanguages: List<String> = emptyList(),
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onRecolor: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    var showMenu by remember { mutableStateOf(false) }
    val progress = if (totalAvailableSets > 0) completedSets.toFloat() / totalAvailableSets.toFloat() else 0f
    val folderColor = parseHexColorSafe(folder.color)

    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = tokens.cardBorderStroke(colors),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
            // Row 1: Emblem Badge + Folder Title + Action Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Emblem / Seal Box
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = folderColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, folderColor.copy(alpha = 0.35f)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = folderColor,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val folderLangLabel = when {
                            availableLanguages.isNotEmpty() -> PaperLanguageDetector.formatAvailableLabel(availableLanguages)
                            totalAvailableSets == 0 -> "No test sets yet"
                            else -> "Available in English"
                        }
                        Text(
                            text = folderLangLabel,
                            fontSize = 11.5.sp,
                            color = colors.inkMuted
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Folder options",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Rename Folder") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                showMenu = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate Folder") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                showMenu = false
                                onDuplicate()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Change Color") },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .background(folderColor, CircleShape)
                                )
                            },
                            onClick = {
                                showMenu = false
                                onRecolor()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Folder", color = colors.red) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = colors.red, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Row 2: Badges / Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colors.primaryButtonBg,
                    contentColor = colors.primaryButtonText
                ) {
                    Text(
                        text = "$totalAvailableSets Total Tests",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                if (completedSets > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.badgeSuccessBg,
                        border = BorderStroke(0.7.dp, colors.green.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "$completedSets Completed",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.badgeSuccessText,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (monthAttemptedCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.surfaceVariant,
                        border = BorderStroke(0.5.dp, colors.border)
                    ) {
                        Text(
                            text = "$monthAttemptedCount this month",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Row 3: Horizontal Progress Bar & Numerical count completed / total available
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Completion Progress",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.inkMuted,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$completedSets / $totalAvailableSets",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (completedSets > 0 && completedSets == totalAvailableSets) colors.green else colors.inkBold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Horizontal Progress bar
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = colors.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = progress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(
                                if (progress >= 1f && totalAvailableSets > 0) colors.green else colors.teal,
                                RoundedCornerShape(4.dp)
                            )
                    )
                }
            }
        }
    }
}

/**
 * Compact subfolder list row matching reference screenshots:
 * e.g. "37 Subject Test                >"
 *      "8 Full Test       2 Completed  >"
 */
@Composable
fun SubfolderCompactRow(
    subfolder: FolderItem,
    totalSets: Int,
    completedSets: Int,
    onClick: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val subColor = parseHexColorSafe(subfolder.color)
    Surface(
        shape = RoundedCornerShape(tokens.controlRadius),
        color = tokens.cardContainerColor(colors),
        border = tokens.cardBorderStroke(colors),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(subColor, CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "$totalSets  ${subfolder.name}",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkBold,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (completedSets > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.badgeSuccessBg
                    ) {
                        Text(
                            text = "$completedSets Completed",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.badgeSuccessText,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open Folder",
                    tint = colors.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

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

/**
 * Renders the Root Examination Library (when activeFolderId == "all")
 */
fun LazyListScope.renderRootExaminationLibrary(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    isSelectionMode: Boolean,
    selectedPaperIds: Set<Long>,
    onToggleSelect: (Long) -> Unit,
    savedPapers: List<PaperEntity>,
    rootFolders: List<FolderItem>,
    libraryIndex: LibraryIndexState,
    totalNotesCount: Int,
    totalVocabWordsCount: Int = 0,
    dashboardPreferences: DashboardPreferences = DashboardPreferences(),
    recentPapers: List<PaperEntity> = emptyList(),
    recentSubmittedAttempts: List<AttemptEntity> = emptyList(),
    submittedAttemptsCount: Int = 0,
    todayAnalytics: DailyStudyAnalyticsEntity? = null,
    todayTestSecondsFlow: StateFlow<Long>? = null,
    dailyGoalMinutes: Int = 30,
    onOpenStudyAnalytics: () -> Unit = {},
    onOpenCustomizeDashboard: () -> Unit = {},
    showAllFoldersExpanded: Boolean,
    onToggleShowAllFolders: () -> Unit,
    onQuickFeatureClick: (QuickFeatureAction) -> Unit,
    folderSortOrder: FolderSortOrder,
    onSortOrderToggle: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onRenameFolder: (FolderItem) -> Unit,
    onDuplicateFolder: (FolderItem) -> Unit,
    onRecolorFolder: (FolderItem) -> Unit,
    onDeleteFolder: (FolderItem) -> Unit,
    onCreateNewFolder: () -> Unit,
    onOpenMaster: (PaperEntity) -> Unit,
    onTakeTest: (PaperEntity) -> Unit,
    onAssignFolder: (PaperEntity) -> Unit,
    onChangeCategory: (PaperEntity, PaperCategory) -> Unit,
    onExportPaper: (PaperEntity) -> Unit,
    onDeletePaper: (PaperEntity) -> Unit,
    currentPaperEntityId: Long?,
    onBatchCategory: (PaperCategory) -> Unit,
    onBatchExport: () -> Unit,
    onBatchMove: () -> Unit,
    onSelectAll: () -> Unit,
    columnsCount: Int = 1
) {
    // 1. Continue Working Spotlight Card
    if (searchQuery.isBlank() && dashboardPreferences.showContinueWorking && libraryIndex.suggestedNextPaper != null) {
        val suggested = libraryIndex.suggestedNextPaper
        item(key = "root_suggested_next") {
            ContinueWorkingWorkspaceCard(
                paper = suggested,
                isInProgress = suggested.id in libraryIndex.inProgressPaperIds,
                onStartOrResume = { onTakeTest(suggested) },
                onOpenMaster = { onOpenMaster(suggested) }
            )
        }
    }

    // 2. Compact Study Overview Card (live todayTestSeconds collected strictly inside leaf)
    if (searchQuery.isBlank() && dashboardPreferences.showStudyOverview && todayTestSecondsFlow != null) {
        item(key = "root_study_overview") {
            StudyOverviewWorkspaceCard(
                savedPapersCount = savedPapers.size,
                totalNotesCount = totalNotesCount,
                totalVocabWordsCount = totalVocabWordsCount,
                libraryIndex = libraryIndex,
                submittedAttemptsCount = submittedAttemptsCount,
                todayAnalytics = todayAnalytics,
                todayTestSecondsFlow = todayTestSecondsFlow,
                dailyGoalMinutes = dailyGoalMinutes,
                onOpenStudyAnalytics = onOpenStudyAnalytics,
                onOpenCustomizeDashboard = onOpenCustomizeDashboard
            )
        }
    }

    // Search Bar for Exams and Sets
    item(key = "root_search_bar") {
        val colors = ExamTheme.colors
        val tokens = ExamTheme.tokens
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { com.example.ui.components.SingleLineEllipsizedPlaceholder("Search exams, test sets, or subjects...", fontSizeSp = 13f) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = colors.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(tokens.controlRadius),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.navyBanner,
                unfocusedBorderColor = colors.border,
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag("dashboard_search_bar")
        )
    }

    // Quick Feature Access Strip
    if (searchQuery.isBlank() && dashboardPreferences.showQuickActions) {
        item(key = "root_quick_features") {
            QuickFeatureStripRow(
                notesCount = totalNotesCount,
                vocabWordCount = totalVocabWordsCount,
                mockCount = libraryIndex.mockPapers.size,
                pyqCount = libraryIndex.pyqPapers.size,
                attemptedCount = libraryIndex.attemptedPapers.size,
                weakCount = libraryIndex.weakAccuracyPapers.size,
                onActionClick = onQuickFeatureClick
            )
        }
    }

    // Batch selection toolbar when active
    if (isSelectionMode) {
        item(key = "root_batch_toolbar") {
            BatchSelectionToolbar(
                selectedCount = selectedPaperIds.size,
                totalCount = savedPapers.size,
                onSelectAll = onSelectAll,
                onAssignCategory = onBatchCategory,
                onExportClick = onBatchExport,
                onMoveClick = onBatchMove
            )
        }
    }

    // Root Folders: Horizontal Snapping Exam Series Carousel + Optional Expanded View All / 2-Column Grid
    val matchingRootFolders = rootFolders.filter { rf ->
        searchQuery.isBlank() || rf.name.contains(searchQuery, ignoreCase = true)
    }

    if (matchingRootFolders.isNotEmpty()) {
        val sortedRoots = when (folderSortOrder) {
            FolderSortOrder.DEFAULT -> matchingRootFolders
            FolderSortOrder.A_TO_Z -> matchingRootFolders.sortedBy { it.name.lowercase(Locale.getDefault()) }
            FolderSortOrder.MOST_SETS -> matchingRootFolders.sortedByDescending { libraryIndex.folderTotalCounts[it.id] ?: 0 }
        }

        item(key = "root_folders_header") {
            val colors = ExamTheme.colors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Exam Series (${sortedRoots.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onToggleShowAllFolders,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (showAllFoldersExpanded) "Carousel" else "View All",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.teal
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.surfaceVariant,
                        border = BorderStroke(0.6.dp, colors.border),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { onSortOrderToggle() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.SortByAlpha,
                                contentDescription = "Sort folders",
                                tint = colors.inkMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = folderSortOrder.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.inkBold
                            )
                        }
                    }
                }
            }
        }

        if (!showAllFoldersExpanded && searchQuery.isBlank() && columnsCount <= 1) {
            item(key = "root_horizontal_carousel") {
                val carouselState = rememberLazyListState()
                val snapFling = rememberSnapFlingBehavior(lazyListState = carouselState)
                LazyRow(
                    state = carouselState,
                    flingBehavior = snapFling,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(sortedRoots, key = { "hroot_${it.id}" }) { folder ->
                        RootExamSeriesHorizontalCard(
                            folder = folder,
                            totalSets = libraryIndex.folderTotalCounts[folder.id] ?: 0,
                            completedSets = libraryIndex.folderCompletedCounts[folder.id] ?: 0,
                            notesCount = libraryIndex.folderNotesCounts[folder.id] ?: 0,
                            onClick = { onOpenFolder(folder.id) }
                        )
                    }
                }
            }
        } else if (columnsCount > 1 && (showAllFoldersExpanded || searchQuery.isNotBlank() || columnsCount >= 2)) {
            val useGrid = showAllFoldersExpanded || searchQuery.isNotBlank()
            if (!useGrid) {
                item(key = "root_horizontal_carousel") {
                    val carouselState = rememberLazyListState()
                    val snapFling = rememberSnapFlingBehavior(lazyListState = carouselState)
                    LazyRow(
                        state = carouselState,
                        flingBehavior = snapFling,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(sortedRoots, key = { "hroot_${it.id}" }) { folder ->
                            RootExamSeriesHorizontalCard(
                                folder = folder,
                                totalSets = libraryIndex.folderTotalCounts[folder.id] ?: 0,
                                completedSets = libraryIndex.folderCompletedCounts[folder.id] ?: 0,
                                notesCount = libraryIndex.folderNotesCounts[folder.id] ?: 0,
                                onClick = { onOpenFolder(folder.id) }
                            )
                        }
                    }
                }
            } else {
                items(sortedRoots.chunked(columnsCount), key = { row -> compositeRowKey(row.map { "root_${it.id}" }) }) { rowFolders ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowFolders.forEach { folder ->
                            val totalSets = libraryIndex.folderTotalCounts[folder.id] ?: 0
                            val completedSets = libraryIndex.folderCompletedCounts[folder.id] ?: 0
                            val monthCount = libraryIndex.folderMonthlyCounts[folder.id] ?: 0
                            val folderLangs = libraryIndex.folderLanguages[folder.id].orEmpty()
                            Box(modifier = Modifier.weight(1f)) {
                                RootExamFolderCard(
                                    folder = folder,
                                    totalAvailableSets = totalSets,
                                    completedSets = completedSets,
                                    monthAttemptedCount = monthCount,
                                    availableLanguages = folderLangs,
                                    onClick = { onOpenFolder(folder.id) },
                                    onRename = { onRenameFolder(folder) },
                                    onDuplicate = { onDuplicateFolder(folder) },
                                    onRecolor = { onRecolorFolder(folder) },
                                    onDelete = { onDeleteFolder(folder) }
                                )
                            }
                        }
                        repeat(columnsCount - rowFolders.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            items(sortedRoots, key = { "root_${it.id}" }) { folder ->
                val totalSets = libraryIndex.folderTotalCounts[folder.id] ?: 0
                val completedSets = libraryIndex.folderCompletedCounts[folder.id] ?: 0
                val monthCount = libraryIndex.folderMonthlyCounts[folder.id] ?: 0
                val folderLangs = libraryIndex.folderLanguages[folder.id].orEmpty()
                RootExamFolderCard(
                    folder = folder,
                    totalAvailableSets = totalSets,
                    completedSets = completedSets,
                    monthAttemptedCount = monthCount,
                    availableLanguages = folderLangs,
                    onClick = { onOpenFolder(folder.id) },
                    onRename = { onRenameFolder(folder) },
                    onDuplicate = { onDuplicateFolder(folder) },
                    onRecolor = { onRecolorFolder(folder) },
                    onDelete = { onDeleteFolder(folder) }
                )
            }
        }
    }

    // Matching / Unassigned Papers Section
    val listedPapers = if (searchQuery.isNotBlank()) {
        savedPapers.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.subject.contains(searchQuery, ignoreCase = true) ||
                it.topic.contains(searchQuery, ignoreCase = true)
        }
    } else {
        savedPapers.filter { it.folderId == null }
    }

    if (listedPapers.isNotEmpty()) {
        item(key = "root_unassigned_header") {
            val colors = ExamTheme.colors
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (searchQuery.isNotBlank()) "Matching Test Sets (${listedPapers.size})" else "Unassigned Test Sets (${listedPapers.size})",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkBold
            )
        }

        if (columnsCount > 1) {
            items(listedPapers.chunked(columnsCount), key = { row -> compositeRowKey(row.map { "unassigned_${it.id}" }) }) { rowPapers ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowPapers.forEach { paper ->
                        val isCompleted = paper.id in libraryIndex.completedPaperIds
                        val isInProgress = paper.id in libraryIndex.inProgressPaperIds
                        val lastScore = libraryIndex.latestSubmittedAttemptByPaperId[paper.id]?.score
                        Box(modifier = Modifier.weight(1f)) {
                            PaperExamCard(
                                paper = paper,
                                isActive = paper.id == currentPaperEntityId,
                                isSelectionMode = isSelectionMode,
                                isSelected = paper.id in selectedPaperIds,
                                onToggleSelect = { onToggleSelect(paper.id) },
                                isCompleted = isCompleted,
                                isInProgress = isInProgress,
                                attemptScore = lastScore,
                                detectedLanguages = libraryIndex.paperLanguagesById[paper.id],
                                onOpenMaster = { onOpenMaster(paper) },
                                onTakeTest = { onTakeTest(paper) },
                                onAssignFolder = { onAssignFolder(paper) },
                                onChangeCategory = { cat -> onChangeCategory(paper, cat) },
                                onExport = { onExportPaper(paper) },
                                onDelete = { onDeletePaper(paper) }
                            )
                        }
                    }
                    repeat(columnsCount - rowPapers.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(listedPapers, key = { "unassigned_${it.id}" }) { paper ->
                val isCompleted = paper.id in libraryIndex.completedPaperIds
                val isInProgress = paper.id in libraryIndex.inProgressPaperIds
                val lastScore = libraryIndex.latestSubmittedAttemptByPaperId[paper.id]?.score

                PaperExamCard(
                    paper = paper,
                    isActive = paper.id == currentPaperEntityId,
                    isSelectionMode = isSelectionMode,
                    isSelected = paper.id in selectedPaperIds,
                    onToggleSelect = { onToggleSelect(paper.id) },
                    isCompleted = isCompleted,
                    isInProgress = isInProgress,
                    attemptScore = lastScore,
                    detectedLanguages = libraryIndex.paperLanguagesById[paper.id],
                    onOpenMaster = { onOpenMaster(paper) },
                    onTakeTest = { onTakeTest(paper) },
                    onAssignFolder = { onAssignFolder(paper) },
                    onChangeCategory = { cat -> onChangeCategory(paper, cat) },
                    onExport = { onExportPaper(paper) },
                    onDelete = { onDeletePaper(paper) }
                )
            }
        }
    }

    // Recent Question Sets Carousel
    if (searchQuery.isBlank() && dashboardPreferences.showRecentSets && recentPapers.isNotEmpty()) {
        item(key = "root_recent_sets") {
            RecentSetsWorkspaceRow(
                recentPapers = recentPapers,
                libraryIndex = libraryIndex,
                currentPaperEntityId = currentPaperEntityId,
                onOpenMaster = onOpenMaster,
                onTakeTest = onTakeTest
            )
        }
    }

    // Recent Activity Feed
    if (searchQuery.isBlank() && dashboardPreferences.showRecentActivity && recentSubmittedAttempts.isNotEmpty()) {
        item(key = "root_recent_activity") {
            val papersById = remember(savedPapers) { savedPapers.associateBy { it.id } }
            RecentActivityWorkspaceCard(
                recentAttempts = recentSubmittedAttempts,
                papersById = papersById,
                onReviewPaper = onTakeTest
            )
        }
    }

    if (matchingRootFolders.isEmpty() && listedPapers.isEmpty()) {
        item(key = "root_empty_state") {
            val colors = ExamTheme.colors
            val tokens = ExamTheme.tokens
            Card(
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                border = tokens.cardBorderStroke(colors),
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = tokens.spacingMd)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(tokens.spacingLg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = colors.teal.copy(alpha = 0.7f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) "No matching examinations found" else "No Examination Folders Yet",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) "Try searching for a different keyword" else "Create your first folder (e.g. 'Engineering > Mechanics', 'Coursework') to organize test sets & notes.",
                        fontSize = 12.sp,
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onCreateNewFolder,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryButtonBg,
                            contentColor = colors.primaryButtonText
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create Examination Folder", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Renders the inside of an examination folder or subfolder (activeFolderId != "all")
 */
fun LazyListScope.renderFolderDetailContents(
    breadcrumbPath: List<FolderItem>,
    onNavigateToFolder: (String) -> Unit,
    onShowQuickJump: () -> Unit,
    showQuickJumpDialog: Boolean,
    isSelectionMode: Boolean,
    selectedPaperIds: Set<Long>,
    onToggleSelect: (Long) -> Unit,
    visibleSubfolders: List<FolderItem>,
    libraryIndex: LibraryIndexState,
    sortedFilteredPapers: List<PaperEntity>,
    suggestedFolderPaper: PaperEntity?,
    currentPaperEntityId: Long?,
    onOpenMaster: (PaperEntity) -> Unit,
    onTakeTest: (PaperEntity) -> Unit,
    onAssignFolder: (PaperEntity) -> Unit,
    onChangeCategory: (PaperEntity, PaperCategory) -> Unit,
    onExportPaper: (PaperEntity) -> Unit,
    onDeletePaper: (PaperEntity) -> Unit,
    onAddSubFolder: () -> Unit,
    onCreateNewTestSet: () -> Unit,
    onBatchCategory: (PaperCategory) -> Unit,
    onBatchExport: () -> Unit,
    onBatchMove: () -> Unit,
    onSelectAll: () -> Unit,
    hideEmptyState: Boolean = false,
    columnsCount: Int = 1,
    showQuickJumpButton: Boolean = true
) {
    // Modern Breadcrumb Navigation Bar
    item(key = "folder_breadcrumbs") {
        val colors = ExamTheme.colors
        Card(
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant.copy(alpha = 0.5f)),
            border = BorderStroke(0.6.dp, colors.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clickable { onNavigateToFolder("all") }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Folder,
                                contentDescription = null,
                                tint = colors.inkMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "All Folders",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.ink
                            )
                        }
                    }
                    breadcrumbPath.forEachIndexed { index, crumb ->
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = colors.inkMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        val isLast = index == breadcrumbPath.lastIndex
                        val crumbColor = parseHexColorSafe(crumb.color)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isLast) crumbColor.copy(alpha = 0.15f) else Color.Transparent,
                            border = if (isLast) BorderStroke(0.8.dp, crumbColor) else null,
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clickable { onNavigateToFolder(crumb.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(crumbColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = crumb.name,
                                    fontSize = 11.sp,
                                    fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isLast) crumbColor else colors.inkBold
                                )
                            }
                        }
                    }
                }

                if (showQuickJumpButton) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (showQuickJumpDialog) colors.teal.copy(alpha = 0.18f) else colors.surface,
                        border = BorderStroke(0.7.dp, if (showQuickJumpDialog) colors.teal else colors.border),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clickable { onShowQuickJump() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = "Quick Jump Folder Tree",
                                tint = colors.teal,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Tree",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.teal
                            )
                        }
                    }
                }
            }
        }
    }

    // Folder-level Suggested Next Test banner
    if (suggestedFolderPaper != null) {
        item(key = "folder_suggested_next") {
            SuggestedNextTestCard(
                paper = suggestedFolderPaper,
                isInProgress = suggestedFolderPaper.id in libraryIndex.inProgressPaperIds,
                onStartOrResume = { onTakeTest(suggestedFolderPaper) }
            )
        }
    }

    // Batch selection toolbar when active
    if (isSelectionMode) {
        item(key = "detail_batch_toolbar") {
            BatchSelectionToolbar(
                selectedCount = selectedPaperIds.size,
                totalCount = sortedFilteredPapers.size,
                onSelectAll = onSelectAll,
                onAssignCategory = onBatchCategory,
                onExportClick = onBatchExport,
                onMoveClick = onBatchMove
            )
        }
    }

    // 1. Immediate Subfolders (Compact List Rows / Grid with O(1) counts)
    if (visibleSubfolders.isNotEmpty()) {
        if (columnsCount > 1) {
            items(visibleSubfolders.chunked(columnsCount), key = { row -> compositeRowKey(row.map { "sub_${it.id}" }) }) { rowSubs ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowSubs.forEach { sub ->
                        val subTotalCount = libraryIndex.folderTotalCounts[sub.id] ?: 0
                        val subCompletedCount = libraryIndex.folderCompletedCounts[sub.id] ?: 0
                        Box(modifier = Modifier.weight(1f)) {
                            SubfolderCompactRow(
                                subfolder = sub,
                                totalSets = subTotalCount,
                                completedSets = subCompletedCount,
                                onClick = { onNavigateToFolder(sub.id) }
                            )
                        }
                    }
                    repeat(columnsCount - rowSubs.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(visibleSubfolders, key = { "sub_${it.id}" }) { sub ->
                val subTotalCount = libraryIndex.folderTotalCounts[sub.id] ?: 0
                val subCompletedCount = libraryIndex.folderCompletedCounts[sub.id] ?: 0
                SubfolderCompactRow(
                    subfolder = sub,
                    totalSets = subTotalCount,
                    completedSets = subCompletedCount,
                    onClick = { onNavigateToFolder(sub.id) }
                )
            }
        }
    }

    // 2. Direct Test Sets Contained in This Folder
    if (sortedFilteredPapers.isNotEmpty()) {
        if (columnsCount > 1) {
            items(sortedFilteredPapers.chunked(columnsCount), key = { row -> compositeRowKey(row.map { "paper_${it.id}" }) }) { rowPapers ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowPapers.forEach { paper ->
                        val isCompleted = paper.id in libraryIndex.completedPaperIds
                        val isInProgress = paper.id in libraryIndex.inProgressPaperIds
                        val lastScore = libraryIndex.latestSubmittedAttemptByPaperId[paper.id]?.score
                        Box(modifier = Modifier.weight(1f)) {
                            PaperExamCard(
                                paper = paper,
                                isActive = paper.id == currentPaperEntityId,
                                isSelectionMode = isSelectionMode,
                                isSelected = paper.id in selectedPaperIds,
                                onToggleSelect = { onToggleSelect(paper.id) },
                                isCompleted = isCompleted,
                                isInProgress = isInProgress,
                                attemptScore = lastScore,
                                detectedLanguages = libraryIndex.paperLanguagesById[paper.id],
                                onOpenMaster = { onOpenMaster(paper) },
                                onTakeTest = { onTakeTest(paper) },
                                onAssignFolder = { onAssignFolder(paper) },
                                onChangeCategory = { cat -> onChangeCategory(paper, cat) },
                                onExport = { onExportPaper(paper) },
                                onDelete = { onDeletePaper(paper) }
                            )
                        }
                    }
                    repeat(columnsCount - rowPapers.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(sortedFilteredPapers, key = { "paper_${it.id}" }) { paper ->
                val isCompleted = paper.id in libraryIndex.completedPaperIds
                val isInProgress = paper.id in libraryIndex.inProgressPaperIds
                val lastScore = libraryIndex.latestSubmittedAttemptByPaperId[paper.id]?.score

                PaperExamCard(
                    paper = paper,
                    isActive = paper.id == currentPaperEntityId,
                    isSelectionMode = isSelectionMode,
                    isSelected = paper.id in selectedPaperIds,
                    onToggleSelect = { onToggleSelect(paper.id) },
                    isCompleted = isCompleted,
                    isInProgress = isInProgress,
                    attemptScore = lastScore,
                    detectedLanguages = libraryIndex.paperLanguagesById[paper.id],
                    onOpenMaster = { onOpenMaster(paper) },
                    onTakeTest = { onTakeTest(paper) },
                    onAssignFolder = { onAssignFolder(paper) },
                    onChangeCategory = { cat -> onChangeCategory(paper, cat) },
                    onExport = { onExportPaper(paper) },
                    onDelete = { onDeletePaper(paper) }
                )
            }
        }
    }

    // Empty State inside Folder
    if (!hideEmptyState && visibleSubfolders.isEmpty() && sortedFilteredPapers.isEmpty()) {
        item(key = "detail_empty_state") {
            val colors = ExamTheme.colors
            val tokens = ExamTheme.tokens
            Card(
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                border = tokens.cardBorderStroke(colors),
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = tokens.spacingSm)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(tokens.spacingLg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = colors.teal.copy(alpha = 0.7f),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "This folder has no tests or sub-folders yet",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Add sub-folders (like Subject Tests or Chapter Tests) or create new test sets here.",
                        fontSize = 12.sp,
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onAddSubFolder,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.surfaceVariant,
                                contentColor = colors.inkBold
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sub-Folder", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = onCreateNewTestSet,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryButtonBg,
                                contentColor = colors.primaryButtonText
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Test Set", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

fun buildRootLibraryItemKeys(
    compactHeight: Boolean,
    searchQuery: String,
    isSelectionMode: Boolean,
    savedPapers: List<PaperEntity>,
    rootFolders: List<FolderItem>,
    libraryIndex: LibraryIndexState,
    showAllFoldersExpanded: Boolean,
    folderSortOrder: FolderSortOrder,
    columnsCount: Int,
    dashboardPreferences: DashboardPreferences = DashboardPreferences(),
    hasTodayOverview: Boolean = true,
    hasRecentSets: Boolean = false,
    hasRecentActivity: Boolean = false
): List<String> = buildList {
    if (!compactHeight) add("top_spacer")
    add("folder_header")
    if (searchQuery.isBlank() && dashboardPreferences.showContinueWorking && libraryIndex.suggestedNextPaper != null) {
        add("root_suggested_next")
    }
    if (searchQuery.isBlank() && dashboardPreferences.showStudyOverview && hasTodayOverview) {
        add("root_study_overview")
    }
    add("root_search_bar")
    if (searchQuery.isBlank() && dashboardPreferences.showQuickActions) add("root_quick_features")
    if (isSelectionMode) add("root_batch_toolbar")

    val matchingRootFolders = rootFolders.filter { rf ->
        searchQuery.isBlank() || rf.name.contains(searchQuery, ignoreCase = true)
    }
    if (matchingRootFolders.isNotEmpty()) {
        val sortedRoots = when (folderSortOrder) {
            FolderSortOrder.DEFAULT -> matchingRootFolders
            FolderSortOrder.A_TO_Z -> matchingRootFolders.sortedBy { it.name.lowercase(Locale.getDefault()) }
            FolderSortOrder.MOST_SETS -> matchingRootFolders.sortedByDescending { libraryIndex.folderTotalCounts[it.id] ?: 0 }
        }
        add("root_folders_header")
        val showCarousel = !showAllFoldersExpanded && searchQuery.isBlank()
        if (showCarousel) {
            add("root_horizontal_carousel")
        } else if (columnsCount > 1) {
            sortedRoots.chunked(columnsCount).forEach { row ->
                add(compositeRowKey(row.map { "root_${it.id}" }))
            }
        } else {
            sortedRoots.forEach { add("root_${it.id}") }
        }
    }

    val listedPapers = if (searchQuery.isNotBlank()) {
        savedPapers.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.subject.contains(searchQuery, ignoreCase = true) ||
                it.topic.contains(searchQuery, ignoreCase = true)
        }
    } else {
        savedPapers.filter { it.folderId == null }
    }
    if (listedPapers.isNotEmpty()) {
        add("root_unassigned_header")
        if (columnsCount > 1) {
            listedPapers.chunked(columnsCount).forEach { row ->
                add(compositeRowKey(row.map { "unassigned_${it.id}" }))
            }
        } else {
            listedPapers.forEach { add("unassigned_${it.id}") }
        }
    }
    if (searchQuery.isBlank() && dashboardPreferences.showRecentSets && hasRecentSets) {
        add("root_recent_sets")
    }
    if (searchQuery.isBlank() && dashboardPreferences.showRecentActivity && hasRecentActivity) {
        add("root_recent_activity")
    }
    if (matchingRootFolders.isEmpty() && listedPapers.isEmpty()) {
        add("root_empty_state")
    }
    add("bottom_spacer")
}

fun buildFolderDetailItemKeys(
    compactHeight: Boolean,
    suggestedFolderPaper: PaperEntity?,
    isSelectionMode: Boolean,
    visibleSubfolders: List<FolderItem>,
    sortedFilteredPapers: List<PaperEntity>,
    hideEmptyState: Boolean,
    showStudyNotesSection: Boolean,
    columnsCount: Int
): List<String> = buildList {
    if (!compactHeight) add("top_spacer")
    add("folder_header")
    add("folder_breadcrumbs")
    if (suggestedFolderPaper != null) add("folder_suggested_next")
    if (isSelectionMode) add("detail_batch_toolbar")
    if (visibleSubfolders.isNotEmpty()) {
        if (columnsCount > 1) {
            visibleSubfolders.chunked(columnsCount).forEach { row ->
                add(compositeRowKey(row.map { "sub_${it.id}" }))
            }
        } else {
            visibleSubfolders.forEach { add("sub_${it.id}") }
        }
    }
    if (sortedFilteredPapers.isNotEmpty()) {
        if (columnsCount > 1) {
            sortedFilteredPapers.chunked(columnsCount).forEach { row ->
                add(compositeRowKey(row.map { "paper_${it.id}" }))
            }
        } else {
            sortedFilteredPapers.forEach { add("paper_${it.id}") }
        }
    }
    if (!hideEmptyState && visibleSubfolders.isEmpty() && sortedFilteredPapers.isEmpty()) {
        add("detail_empty_state")
    }
    if (showStudyNotesSection) {
        add("folder_study_notes_section")
    }
    add("bottom_spacer")
}

