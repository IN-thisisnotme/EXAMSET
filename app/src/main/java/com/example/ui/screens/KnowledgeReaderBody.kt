package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StudyNoteEntity
import com.example.model.FlashcardSrsState
import com.example.model.FlashcardSrsStatus
import com.example.ui.components.IosInsetGroupCard
import com.example.ui.components.KnowledgeBlockItemView
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.util.SpacedRepetitionEngine
import com.example.util.StudyNoteBlock

@Composable
internal fun KnowledgeReaderListBody(
    modifier: Modifier = Modifier,
    colors: ExamColorPalette,
    note: StudyNoteEntity,
    readerListState: LazyListState,
    hasLinkedBanner: Boolean,
    linkedPaperTitle: String?,
    hasStudyFirstDeckBanner: Boolean,
    studyUnits: List<StudyNoteBlock>,
    visibleBlocks: List<StudyNoteBlock>,
    srsMap: Map<Int, FlashcardSrsState>,
    bookmarked: Set<Int>,
    mastered: Set<Int>,
    recallMode: Boolean,
    maskMode: RecallMaskMode,
    flipPair: Boolean,
    showTypeBadges: Boolean,
    showOptionsBeforeReveal: Boolean,
    revealedIndices: Set<Int>,
    selfSelectedOptions: Map<Int, String>,
    expandAllMultiLiners: Boolean,
    expandedCardOverrides: Map<Int, Boolean>,
    onOpenLinkedPaper: ((Long) -> Unit)?,
    onStartStudyFirstDeck: () -> Unit,
    onResetFilters: () -> Unit,
    onSelectSelfOption: (Int, String) -> Unit,
    onRevealBlock: (Int) -> Unit,
    onHideBlock: (Int) -> Unit,
    onToggleExpandBlock: (Int, Boolean) -> Unit,
    onToggleBookmark: (Int) -> Unit,
    onToggleMastered: (Int) -> Unit
) {
    LazyColumn(
        state = readerListState,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Linked Question Set Banner scrolls cleanly with content instead of pinning at top
        val linkedId = note.linkedPaperId
        if (hasLinkedBanner && linkedId != null) {
            item(key = "linked_paper_banner") {
                Surface(
                    onClick = { onOpenLinkedPaper?.invoke(linkedId) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (colors.isDark) colors.surfaceElevated else colors.surface,
                    border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.teal.copy(alpha = if (colors.isDark) 0.2f else 0.12f))
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, tint = colors.teal, modifier = Modifier.size(17.dp))
                        }
                        Text(
                            text = "Linked Question Set: $linkedPaperTitle",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.inkBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Open Set",
                            fontSize = 14.sp,
                            color = colors.teal,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.muted.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Study-First Guide Banner for Flashcards Decks: Learn clearly first, then launch SM-2 Deck
        if (hasStudyFirstDeckBanner) {
            item(key = "study_first_deck_prompt") {
                val nowMillis = System.currentTimeMillis()
                val dueCount = studyUnits.count { unit ->
                    val st = srsMap[unit.blockIndex]
                    st != null && st.reviewCount > 0 && SpacedRepetitionEngine.statusOf(st, nowMillis) == FlashcardSrsStatus.DUE
                }
                IosInsetGroupCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Study Mode First • ${studyUnits.size} Cards",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                            Text(
                                text = if (dueCount > 0) "$dueCount due for SM-2 recall. Read clearly here first, then start Deck when ready."
                                else "Review questions & answers clearly here first, then launch Deck or Active Recall.",
                                fontSize = 12.5.sp,
                                color = colors.inkMuted,
                                lineHeight = 17.sp
                            )
                        }
                        Button(
                            onClick = {
                                // [DEPRECATED 2026-12-01] Reason: Setting only isDeckMode = true opened Browse Deck without srs_rating_dock despite the Study-First SM-2 banner copy. Restore if: Start Deck should open passive Browse Deck mode.
                                onStartStudyFirstDeck()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("study_first_start_deck_button")
                        ) {
                            Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Start Deck", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (visibleBlocks.isEmpty()) {
            item(key = "reader_empty_filtered") {
                val tokens = ExamTheme.tokens
                IosInsetGroupCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No matching items for the selected filters.",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.inkMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = onResetFilters,
                            modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                        ) {
                            Text("Show All Items", fontSize = 15.sp, color = colors.teal)
                        }
                    }
                }
            }
        } else {
            items(visibleBlocks, key = { "block_${it.blockIndex}" }) { block ->
                val isStarred = block.blockIndex in bookmarked
                val isMastered = block.blockIndex in mastered
                val isHiddenRecall = recallMode &&
                    ((block is StudyNoteBlock.OneLiner && block.hasRecallTarget) || block is StudyNoteBlock.MultiLinerCard) &&
                    block.blockIndex !in revealedIndices
                val isExpanded = expandedCardOverrides[block.blockIndex] ?: expandAllMultiLiners

                KnowledgeBlockItemView(
                    block = block,
                    isStarred = isStarred,
                    isMastered = isMastered,
                    isHiddenRecall = isHiddenRecall,
                    recallMode = recallMode,
                    maskMode = maskMode,
                    flipPair = flipPair,
                    showTypeBadges = showTypeBadges,
                    showOptionsBeforeReveal = showOptionsBeforeReveal,
                    selectedSelfOption = selfSelectedOptions[block.blockIndex],
                    onSelectSelfOption = { chosen ->
                        onSelectSelfOption(block.blockIndex, chosen)
                    },
                    isExpanded = isExpanded,
                    onReveal = { onRevealBlock(block.blockIndex) },
                    onHide = { onHideBlock(block.blockIndex) },
                    onToggleExpand = {
                        onToggleExpandBlock(block.blockIndex, !isExpanded)
                    },
                    onToggleStar = { onToggleBookmark(block.blockIndex) },
                    onToggleMastered = { onToggleMastered(block.blockIndex) }
                )
            }
        }
        item(key = "reader_bottom_spacer") { Spacer(modifier = Modifier.height(36.dp)) }
    }
}
