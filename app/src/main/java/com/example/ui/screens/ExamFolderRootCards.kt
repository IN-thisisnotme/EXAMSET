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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.PaperEntity
import com.example.data.effectiveCategory
import com.example.model.FolderItem
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.parseHexColorSafe
import com.example.util.PaperLanguageDetector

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
                shape = RoundedCornerShape(tokens.controlRadius),
                color = tokens.cardContainerColor(colors),
                border = tokens.cardBorderStroke(colors),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("quick_feature_${action.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = tint.copy(alpha = 0.14f),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(imageVector = icon, contentDescription = action.label, tint = tint, modifier = Modifier.size(15.dp))
                        }
                    }
                    Text(
                        text = action.label,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (count != null && count > 0) {
                        Surface(
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = tint.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "$count",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = tint,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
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
