package com.example.ui.screens

import com.example.ui.components.IosTextField
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StudyNoteEntity
import com.example.ui.components.CompactLandscapeReaderTopBar
import com.example.ui.components.KnowledgeChromeTokens
import com.example.ui.components.PortraitKnowledgeStudioBar
import com.example.ui.components.ReaderCollapsibleFilterRow
import com.example.ui.components.ReaderJumpChip
import com.example.ui.components.SingleLineEllipsizedPlaceholder
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamDesignTokens
import com.example.ui.theme.TabularIndexTextStyle
import com.example.ui.theme.contrastOn
import com.example.util.StudyNoteBlock

@Composable
internal fun KnowledgeReaderTopChrome(
    colors: ExamColorPalette,
    tokens: ExamDesignTokens,
    note: StudyNoteEntity,
    isCompactLandscape: Boolean,
    isPortraitStudioBarCollapsed: Boolean,
    recallMode: Boolean,
    maskMode: RecallMaskMode,
    isDeckMode: Boolean,
    filtersExpanded: Boolean,
    activeFilterCount: Int,
    typeFilter: RecallTypeFilter,
    flipPair: Boolean,
    starredOnly: Boolean,
    hideMastered: Boolean,
    showLandscapeIndexStrip: Boolean,
    showSearchBar: Boolean,
    searchQuery: String,
    showMoreMenu: Boolean,
    hasAppendAction: Boolean,
    hasAppearanceStudioAction: Boolean,
    studyUnits: List<StudyNoteBlock>,
    recallableVisibleUnits: List<StudyNoteBlock>,
    revealedVisibleCount: Int,
    totalStudyItems: Int,
    bookmarked: Set<Int>,
    mastered: Set<Int>,
    focusedBlockIndex: Int?,
    activeUnitPos: Int,
    indexRowState: LazyListState,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onOpenAppendSheet: () -> Unit,
    onOpenNavigatorSheet: () -> Unit,
    onOpenRecallSettings: () -> Unit,
    onOpenDictation: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onGenerateMcqDraft: () -> Unit,
    onPrintPdf: () -> Unit,
    onToggleMoreMenu: (Boolean) -> Unit,
    onToggleRecallMode: () -> Unit,
    onSetDeckMode: (Boolean) -> Unit,
    onToggleFiltersExpanded: () -> Unit,
    onToggleLandscapeIndexStrip: () -> Unit,
    onToggleFlipPair: () -> Unit,
    onToggleStarredOnly: () -> Unit,
    onToggleHideMastered: () -> Unit,
    onToggleSearchBar: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearchAndHide: () -> Unit,
    onJumpToBlock: (Int) -> Unit,
    onRevealAll: () -> Unit,
    onHideAll: () -> Unit
) {
    val readerMoreMenuSlot: @Composable () -> Unit = {
        Box {
            IconButton(
                onClick = { onToggleMoreMenu(true) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("reader_more_menu_button")
            ) {
                Icon(Icons.Default.MoreVert, contentDescription = "More Tools", tint = colors.inkMuted)
            }
            DropdownMenu(
                expanded = showMoreMenu,
                onDismissRequest = { onToggleMoreMenu(false) },
                shape = RoundedCornerShape(14.dp),
                containerColor = if (colors.isDark) colors.surfaceElevated else colors.surface,
                shadowElevation = 12.dp,
                border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.5f))
            ) {
                // [DEPRECATED 2026-12-03] Reason: Merged duplicate Typography & Theme overflow rows into single Appearance & Typography entry. Restore if: separate dialogs are re-introduced.
                if (hasAppearanceStudioAction) {
                    DropdownMenuItem(
                        text = { Text("Appearance & Typography") },
                        leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null, tint = colors.teal) },
                        onClick = {
                            onToggleMoreMenu(false)
                            onOpenAppearanceStudio()
                        }
                    )
                    HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                }
                DropdownMenuItem(
                    text = { Text("Recall Setup") },
                    leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, tint = colors.tealDark) },
                    onClick = {
                        onToggleMoreMenu(false)
                        onOpenRecallSettings()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Dictate") },
                    leadingIcon = { Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = colors.badgeWarningText) },
                    onClick = {
                        onToggleMoreMenu(false)
                        onOpenDictation()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Navigator & Index (${studyUnits.size})") },
                    leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null, tint = colors.teal) },
                    onClick = {
                        onToggleMoreMenu(false)
                        onOpenNavigatorSheet()
                    }
                )
                if (isCompactLandscape) {
                    if (hasAppendAction) {
                        DropdownMenuItem(
                            text = { Text("Append Items") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = colors.teal) },
                            onClick = {
                                onToggleMoreMenu(false)
                                onOpenAppendSheet()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Edit Knowledge Set") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = colors.inkBold) },
                        onClick = {
                            onToggleMoreMenu(false)
                            onEdit()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Draft MCQ Quiz") },
                    leadingIcon = { Icon(Icons.Default.Quiz, contentDescription = null, tint = colors.navyBanner) },
                    onClick = {
                        onToggleMoreMenu(false)
                        onGenerateMcqDraft()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Print A4 PDF") },
                    leadingIcon = { Icon(Icons.Default.Print, contentDescription = null, tint = colors.teal) },
                    onClick = {
                        onToggleMoreMenu(false)
                        onPrintPdf()
                    }
                )
            }
        }
    }

    Surface(
        color = colors.surface,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val strokeWidth = 0.6.dp.toPx()
                drawLine(
                    color = colors.border.copy(alpha = 0.55f),
                    start = Offset(0f, size.height - strokeWidth / 2f),
                    end = Offset(size.width, size.height - strokeWidth / 2f),
                    strokeWidth = strokeWidth
                )
            }
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (isCompactLandscape) 4.dp else 8.dp,
                vertical = if (isCompactLandscape) 0.dp else 4.dp
            )
        ) {
            if (isCompactLandscape) {
                CompactLandscapeReaderTopBar(
                    colors = colors,
                    title = note.title,
                    recallMode = recallMode,
                    isDeckMode = isDeckMode,
                    filtersExpanded = filtersExpanded,
                    activeFilterCount = activeFilterCount,
                    indexStripVisible = showLandscapeIndexStrip,
                    hasIndexUnits = studyUnits.isNotEmpty(),
                    activeUnitPos = activeUnitPos,
                    totalUnits = studyUnits.size,
                    showSearchBar = showSearchBar,
                    hasSearchQuery = searchQuery.isNotBlank(),
                    onDismiss = onDismiss,
                    onToggleRecall = onToggleRecallMode,
                    onToggleDeckMode = { onSetDeckMode(!isDeckMode) },
                    onToggleFilters = onToggleFiltersExpanded,
                    onToggleIndex = {
                        if (isDeckMode && recallMode) {
                            onOpenNavigatorSheet()
                        } else {
                            onToggleLandscapeIndexStrip()
                        }
                    },
                    onToggleSearch = onToggleSearchBar,
                    overflowMenuSlot = readerMoreMenuSlot
                )

                ReaderCollapsibleFilterRow(
                    visible = filtersExpanded,
                    colors = colors,
                    flipPair = flipPair,
                    starredOnly = starredOnly,
                    starredCount = bookmarked.size,
                    hideMastered = hideMastered,
                    typeFilterLabel = typeFilter.label,
                    isTypeFiltered = typeFilter != RecallTypeFilter.ALL,
                    onToggleFlipPair = onToggleFlipPair,
                    onToggleStarredOnly = onToggleStarredOnly,
                    onToggleHideMastered = onToggleHideMastered,
                    onOpenTypeSetup = onOpenRecallSettings
                )

                AnimatedVisibility(visible = showLandscapeIndexStrip && studyUnits.isNotEmpty() && (!isDeckMode || !recallMode)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KnowledgeChromeTokens.JumpChipSpacing)
                    ) {
                        Surface(
                            onClick = onOpenNavigatorSheet,
                            shape = RoundedCornerShape(KnowledgeChromeTokens.PillRadius),
                            color = colors.navyBanner,
                            modifier = Modifier.height(KnowledgeChromeTokens.PillHeight)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.GridView, contentDescription = "Open Full Navigator", tint = colors.navyBannerText, modifier = Modifier.size(13.5.dp))
                                Text("Grid", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.navyBannerText, maxLines = 1, softWrap = false)
                            }
                        }
                        LazyRow(
                            state = indexRowState,
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(KnowledgeChromeTokens.JumpChipSpacing),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            itemsIndexed(studyUnits, key = { idx, unit -> "jump_${unit.blockIndex}_$idx" }) { idx, unit ->
                                val isUnitMastered = unit.blockIndex in mastered
                                val isUnitStarred = unit.blockIndex in bookmarked
                                val isFocused = unit.blockIndex == (focusedBlockIndex ?: studyUnits.firstOrNull()?.blockIndex)
                                val chipBg = when {
                                    isFocused -> colors.teal
                                    isUnitMastered -> colors.greenLight
                                    isUnitStarred -> colors.amberLight
                                    else -> colors.surfaceVariant
                                }
                                val chipFg = when {
                                    isFocused -> Color.White
                                    isUnitMastered -> colors.green
                                    isUnitStarred -> colors.amber
                                    else -> colors.inkBold
                                }
                                ReaderJumpChip(
                                    label = "${idx + 1}",
                                    isFocused = isFocused,
                                    containerColor = chipBg,
                                    contentColor = chipFg,
                                    borderColor = if (isFocused) colors.teal else colors.border,
                                    onClick = { onJumpToBlock(unit.blockIndex) },
                                    modifier = Modifier.testTag("reader_jump_chip_${idx + 1}")
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Back", tint = colors.teal, modifier = Modifier.size(30.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.title,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${note.effectiveBadgeLabel()} • ${note.subject.ifBlank { "Knowledge Set" }}",
                                    fontSize = 11.sp,
                                    color = colors.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (totalStudyItems > 0 && !tokens.distractionFreeReading) {
                                    Surface(shape = RoundedCornerShape(tokens.pillRadius), color = colors.greenLight) {
                                        Text(
                                            text = "${mastered.size}/$totalStudyItems mastered",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.green,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleSearchBar,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = if (showSearchBar) "Hide Search" else "Search Notes",
                                tint = if (showSearchBar || searchQuery.isNotBlank()) colors.teal else colors.inkMuted
                            )
                        }
                        if (hasAppendAction) {
                            IconButton(
                                onClick = onOpenAppendSheet,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("reader_append_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                    contentDescription = "Append Items",
                                    tint = colors.teal
                                )
                            }
                        }
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_edit_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Knowledge Set", tint = colors.inkBold)
                        }
                        readerMoreMenuSlot()
                    }
                }

                AnimatedVisibility(visible = !isPortraitStudioBarCollapsed || isDeckMode || recallMode) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        PortraitKnowledgeStudioBar(
                            colors = colors,
                            recallMode = recallMode,
                            isDeckMode = isDeckMode,
                            filtersExpanded = filtersExpanded,
                            activeFilterCount = activeFilterCount,
                            hasActiveTypeFilter = typeFilter != RecallTypeFilter.ALL,
                            onToggleRecall = onToggleRecallMode,
                            onSelectListMode = { onSetDeckMode(false) },
                            onSelectDeckMode = { onSetDeckMode(true) },
                            onToggleFilters = onToggleFiltersExpanded,
                            onOpenSetup = onOpenRecallSettings
                        )

                        ReaderCollapsibleFilterRow(
                            visible = filtersExpanded,
                            colors = colors,
                            flipPair = flipPair,
                            starredOnly = starredOnly,
                            starredCount = bookmarked.size,
                            hideMastered = hideMastered,
                            typeFilterLabel = typeFilter.label,
                            isTypeFiltered = typeFilter != RecallTypeFilter.ALL,
                            onToggleFlipPair = onToggleFlipPair,
                            onToggleStarredOnly = onToggleStarredOnly,
                            onToggleHideMastered = onToggleHideMastered,
                            onOpenTypeSetup = onOpenRecallSettings
                        )
                    }
                }

                // Compact Bidirectional-Synced Jump Strip + Navigator Launcher (visible in List mode AND Browse Deck mode; hidden in distraction-free mode)
                if (studyUnits.isNotEmpty() && (!isDeckMode || !recallMode) && !tokens.distractionFreeReading) {
                    val navContentColor = contrastOn(colors.navyBanner, darkContent = colors.inkBold, lightContent = Color.White)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KnowledgeChromeTokens.JumpChipSpacing)
                    ) {
                        Surface(
                            onClick = onOpenNavigatorSheet,
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = colors.navyBanner,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reader_navigator_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GridView,
                                    contentDescription = "Open Navigator",
                                    tint = navContentColor,
                                    modifier = Modifier.size(13.5.dp)
                                )
                                Text(
                                    text = "Index ($activeUnitPos/${studyUnits.size})",
                                    style = TabularIndexTextStyle.copy(fontSize = 11.sp),
                                    color = navContentColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        LazyRow(
                            state = indexRowState,
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(KnowledgeChromeTokens.JumpChipSpacing),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            itemsIndexed(studyUnits, key = { idx, unit -> "jump_${unit.blockIndex}_$idx" }) { idx, unit ->
                                val isUnitMastered = unit.blockIndex in mastered
                                val isUnitStarred = unit.blockIndex in bookmarked
                                val isFocused = unit.blockIndex == (focusedBlockIndex ?: studyUnits.firstOrNull()?.blockIndex)
                                val chipBg = when {
                                    isFocused -> colors.teal
                                    isUnitMastered -> colors.greenLight
                                    isUnitStarred -> colors.amberLight
                                    else -> colors.surfaceVariant
                                }
                                val chipFg = when {
                                    isFocused -> Color.White
                                    isUnitMastered -> colors.green
                                    isUnitStarred -> colors.amber
                                    else -> colors.inkBold
                                }
                                ReaderJumpChip(
                                    label = "${idx + 1}",
                                    isFocused = isFocused,
                                    containerColor = chipBg,
                                    contentColor = chipFg,
                                    borderColor = if (isFocused) colors.teal else colors.border,
                                    onClick = { onJumpToBlock(unit.blockIndex) },
                                    modifier = Modifier.testTag("reader_jump_chip_${idx + 1}")
                                )
                            }
                        }
                    }
                }
            }

            // Active Recall Live Status & Progress Banner (compact 1-row + slim progress bar)
            AnimatedVisibility(visible = recallMode && recallableVisibleUnits.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.tealLight.copy(alpha = 0.55f),
                    border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${maskMode.shortLabel} • $revealedVisibleCount/${recallableVisibleUnits.size} revealed",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.tealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = onHideAll,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.heightIn(min = 30.dp)
                                ) {
                                    Text("Hide All", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.inkBold, maxLines = 1, softWrap = false)
                                }
                                TextButton(
                                    onClick = onRevealAll,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.heightIn(min = 30.dp)
                                ) {
                                    Text("Reveal All", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.tealDark, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        val frac = if (recallableVisibleUnits.isNotEmpty()) {
                            revealedVisibleCount.toFloat() / recallableVisibleUnits.size.toFloat()
                        } else 0f
                        LinearProgressIndicator(
                            progress = { frac.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = colors.teal,
                            trackColor = colors.surface
                        )
                    }
                }
            }

            // On-demand Collapsible Search Bar (reclaims ~64dp when closed!)
            AnimatedVisibility(visible = showSearchBar || searchQuery.isNotEmpty()) {
                IosTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = "Search questions, formulas, answers, or types...",
                    leading = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    trailing = {
                        IconButton(
                            onClick = onClearSearchAndHide,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close search", modifier = Modifier.size(16.dp))
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .heightIn(min = 44.dp)
                )
            }
        }
    }
}
