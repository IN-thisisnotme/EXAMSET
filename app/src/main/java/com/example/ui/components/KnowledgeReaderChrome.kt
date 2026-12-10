package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.TabularIndexTextStyle

object KnowledgeChromeTokens {
    val PillHeight: Dp = 36.dp
    val PillRadius: Dp = 10.dp
    val CompactTopBarHeight: Dp = 48.dp
    val JumpChipVisualWidth: Dp = 34.dp
    val JumpChipVisualHeight: Dp = 40.dp
    val JumpChipTouchHeight: Dp = 48.dp
    val JumpChipSpacing: Dp = 6.dp
}

/**
 * Unified jump-strip chip: 34.dp x 40.dp visual pill centered inside a 48.dp-tall
 * accessible touch target with 6.dp horizontal spacing across Knowledge Studio,
 * Master View, and Student CBT strips.
 */
@Composable
fun ReaderJumpChip(
    label: String,
    isFocused: Boolean,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    borderWidth: Dp = if (isFocused) 1.5.dp else 0.8.dp,
    cornerRadius: Dp = 7.dp,
    badgeDotColor: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = KnowledgeChromeTokens.JumpChipTouchHeight)
            .widthIn(min = KnowledgeChromeTokens.JumpChipVisualWidth)
            .clickable(onClick = onClick)
    ) {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            modifier = Modifier
                .height(KnowledgeChromeTokens.JumpChipVisualHeight)
                .widthIn(min = KnowledgeChromeTokens.JumpChipVisualWidth)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 6.dp)
            ) {
                Text(
                    text = label,
                    style = TabularIndexTextStyle.copy(
                        fontSize = 11.5.sp,
                        fontWeight = if (isFocused) FontWeight.ExtraBold else FontWeight.Bold
                    ),
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false
                )
                if (badgeDotColor != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .size(6.dp)
                            .background(badgeDotColor, CircleShape)
                            .border(0.5.dp, Color.White, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
fun PortraitKnowledgeStudioBar(
    colors: ExamColorPalette,
    recallMode: Boolean,
    isDeckMode: Boolean,
    filtersExpanded: Boolean,
    activeFilterCount: Int,
    hasActiveTypeFilter: Boolean,
    onToggleRecall: () -> Unit,
    onSelectListMode: () -> Unit,
    onSelectDeckMode: () -> Unit,
    onToggleFilters: () -> Unit,
    onOpenSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ExamTheme.tokens
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = tokens.spacingSm, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onToggleRecall,
            shape = RoundedCornerShape(tokens.pillRadius),
            color = if (recallMode) colors.teal else colors.surfaceVariant,
            border = BorderStroke(1.dp, if (recallMode) colors.teal else colors.border),
            modifier = Modifier
                .heightIn(min = KnowledgeChromeTokens.PillHeight)
                .testTag("active_recall_toggle_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (recallMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = null,
                    tint = if (recallMode) Color.White else colors.teal,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (recallMode) "Recall ON" else "Recall",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (recallMode) Color.White else colors.inkBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // List | Deck Segmented Switcher
        // [DEPRECATED 2026-12-01] Reason: Outer 36.dp container with 2.dp padding constrained inner pills to 30.dp (< 36.dp minimum pill height). Expanded outer track to 40.dp so List and Deck pills sit at 36.dp cleanly. Restore if: compact 30.dp inner pills are desired.
        Surface(
            shape = RoundedCornerShape(tokens.pillRadius),
            color = colors.surfaceVariant,
            border = BorderStroke(0.9.dp, colors.border),
            modifier = Modifier.height(40.dp)
        ) {
            Row(
                modifier = Modifier.padding(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onSelectListMode,
                    shape = RoundedCornerShape(tokens.pillRadius),
                    color = if (!isDeckMode) colors.surface else Color.Transparent,
                    modifier = Modifier
                        .height(KnowledgeChromeTokens.PillHeight)
                        .testTag("reader_mode_list")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewAgenda,
                            contentDescription = "List View",
                            tint = if (!isDeckMode) colors.teal else colors.inkMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "List",
                            fontSize = 11.5.sp,
                            fontWeight = if (!isDeckMode) FontWeight.Bold else FontWeight.Medium,
                            color = if (!isDeckMode) colors.inkBold else colors.inkMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Surface(
                    onClick = onSelectDeckMode,
                    shape = RoundedCornerShape(tokens.pillRadius),
                    color = if (isDeckMode) colors.surface else Color.Transparent,
                    modifier = Modifier
                        .height(KnowledgeChromeTokens.PillHeight)
                        .testTag("reader_mode_deck")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Style,
                            contentDescription = "Flashcard Deck View",
                            tint = if (isDeckMode) colors.teal else colors.inkMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Deck",
                            fontSize = 11.5.sp,
                            fontWeight = if (isDeckMode) FontWeight.Bold else FontWeight.Medium,
                            color = if (isDeckMode) colors.inkBold else colors.inkMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Collapsible Filters Pill with active count badge
        val filterHighlighted = filtersExpanded || activeFilterCount > 0
        Surface(
            onClick = onToggleFilters,
            shape = RoundedCornerShape(tokens.pillRadius),
            color = if (filterHighlighted) colors.tealLight else colors.surfaceVariant,
            border = BorderStroke(1.dp, if (filterHighlighted) colors.teal.copy(alpha = 0.55f) else colors.border),
            modifier = Modifier
                .height(KnowledgeChromeTokens.PillHeight)
                .testTag("reader_filters_toggle_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = "Toggle Filters",
                    tint = if (filterHighlighted) colors.tealDark else colors.inkMuted,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (activeFilterCount > 0) "Filters ($activeFilterCount)" else "Filters",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (filterHighlighted) colors.tealDark else colors.inkBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Recall Setup Button
        Surface(
            onClick = onOpenSetup,
            shape = RoundedCornerShape(tokens.pillRadius),
            color = if (hasActiveTypeFilter || recallMode) colors.blueLight else colors.surfaceVariant,
            border = BorderStroke(1.dp, if (hasActiveTypeFilter || recallMode) colors.teal.copy(alpha = 0.5f) else colors.border),
            modifier = Modifier
                .height(KnowledgeChromeTokens.PillHeight)
                .testTag("recall_setup_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Recall Setup & Filters",
                    tint = colors.tealDark,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Setup",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.tealDark,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun ReaderCollapsibleFilterRow(
    visible: Boolean,
    colors: ExamColorPalette,
    flipPair: Boolean,
    starredOnly: Boolean,
    starredCount: Int,
    hideMastered: Boolean,
    typeFilterLabel: String,
    isTypeFiltered: Boolean,
    onToggleFlipPair: () -> Unit,
    onToggleStarredOnly: () -> Unit,
    onToggleHideMastered: () -> Unit,
    onOpenTypeSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ExamTheme.tokens
    val animMs = tokens.motionDurationMs(200)
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(animMs)) + fadeIn(tween(animMs)),
        exit = shrinkVertically(tween(animMs)) + fadeOut(tween(animMs)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = tokens.spacingSm, vertical = 2.dp)
                .testTag("reader_collapsible_filter_row"),
            horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = flipPair,
                onClick = onToggleFlipPair,
                modifier = Modifier.heightIn(min = tokens.minTouchTarget),
                shape = RoundedCornerShape(tokens.pillRadius),
                leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text("Flip Prompt", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.blueLight,
                    selectedLabelColor = colors.tealDark
                )
            )
            FilterChip(
                selected = starredOnly,
                onClick = onToggleStarredOnly,
                modifier = Modifier.heightIn(min = tokens.minTouchTarget),
                shape = RoundedCornerShape(tokens.pillRadius),
                leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text("Starred ($starredCount)", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                // [DEPRECATED 2026-12-01] Reason: Replaced amber-on-amberLight with high-contrast badgeWarningBg/badgeWarningText. Restore if: theme token mapping reverts.
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.badgeWarningBg,
                    selectedLabelColor = colors.badgeWarningText
                )
            )
            FilterChip(
                selected = hideMastered,
                onClick = onToggleHideMastered,
                modifier = Modifier.heightIn(min = tokens.minTouchTarget),
                shape = RoundedCornerShape(tokens.pillRadius),
                leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text("Hide Mastered", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.greenLight,
                    selectedLabelColor = colors.green
                )
            )
            FilterChip(
                selected = isTypeFiltered,
                onClick = onOpenTypeSetup,
                modifier = Modifier.heightIn(min = tokens.minTouchTarget),
                shape = RoundedCornerShape(tokens.pillRadius),
                leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = {
                    Text(
                        text = if (!isTypeFiltered) "Type: All" else "Type: $typeFilterLabel",
                        fontSize = 11.sp,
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

/**
 * Single-row 48.dp Landscape Top Bar collapsing Reader navigation, Recall, List/Deck,
 * Filters, Index rail toggle, Search, and Overflow menu onto one clean strip.
 */
@Composable
fun CompactLandscapeReaderTopBar(
    colors: ExamColorPalette,
    title: String,
    recallMode: Boolean,
    isDeckMode: Boolean,
    filtersExpanded: Boolean,
    activeFilterCount: Int,
    indexStripVisible: Boolean,
    hasIndexUnits: Boolean,
    activeUnitPos: Int,
    totalUnits: Int,
    showSearchBar: Boolean,
    hasSearchQuery: Boolean,
    onDismiss: () -> Unit,
    onToggleRecall: () -> Unit,
    onToggleDeckMode: () -> Unit,
    onToggleFilters: () -> Unit,
    onToggleIndex: () -> Unit,
    onToggleSearch: () -> Unit,
    overflowMenuSlot: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ExamTheme.tokens
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(KnowledgeChromeTokens.CompactTopBarHeight)
            .padding(horizontal = 4.dp)
            .testTag("compact_landscape_reader_topbar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(onClick = onDismiss, modifier = Modifier.size(tokens.minTouchTarget)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.inkBold)
        }
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = colors.inkBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onToggleRecall,
                shape = RoundedCornerShape(tokens.pillRadius),
                color = if (recallMode) colors.teal else colors.surfaceVariant,
                border = BorderStroke(1.dp, if (recallMode) colors.teal else colors.border),
                modifier = Modifier
                    .height(KnowledgeChromeTokens.PillHeight)
                    .testTag("active_recall_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (recallMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = if (recallMode) Color.White else colors.teal,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (recallMode) "Recall ON" else "Recall",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (recallMode) Color.White else colors.inkBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Surface(
                onClick = onToggleDeckMode,
                shape = RoundedCornerShape(tokens.pillRadius),
                color = if (isDeckMode) colors.tealLight else colors.surfaceVariant,
                border = BorderStroke(1.dp, if (isDeckMode) colors.teal else colors.border),
                modifier = Modifier
                    .height(KnowledgeChromeTokens.PillHeight)
                    .testTag(if (isDeckMode) "reader_mode_list" else "reader_mode_deck")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isDeckMode) Icons.Default.ViewAgenda else Icons.Default.Style,
                        contentDescription = if (isDeckMode) "List View" else "Flashcard Deck View",
                        tint = colors.tealDark,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isDeckMode) "List" else "Deck",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.tealDark,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            val filterActive = filtersExpanded || activeFilterCount > 0
            Surface(
                onClick = onToggleFilters,
                shape = RoundedCornerShape(tokens.pillRadius),
                color = if (filterActive) colors.tealLight else colors.surfaceVariant,
                border = BorderStroke(1.dp, if (filterActive) colors.teal else colors.border),
                modifier = Modifier
                    .height(KnowledgeChromeTokens.PillHeight)
                    .testTag("reader_filters_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "Filters",
                        tint = if (filterActive) colors.tealDark else colors.inkMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (activeFilterCount > 0) "Filters ($activeFilterCount)" else "Filters",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (filterActive) colors.tealDark else colors.inkBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (hasIndexUnits) {
                Surface(
                    onClick = onToggleIndex,
                    shape = RoundedCornerShape(tokens.pillRadius),
                    color = if (indexStripVisible) colors.teal else colors.navyBanner,
                    modifier = Modifier
                        .height(KnowledgeChromeTokens.PillHeight)
                        .testTag("reader_navigator_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = "Index",
                            tint = Color.White,
                            modifier = Modifier.size(13.5.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Index ($activeUnitPos/$totalUnits)",
                            style = TabularIndexTextStyle.copy(fontSize = 11.sp),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        IconButton(
            onClick = onToggleSearch,
            modifier = Modifier
                .size(tokens.minTouchTarget)
                .testTag("reader_search_button")
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = if (showSearchBar) "Hide Search" else "Search Notes",
                tint = if (showSearchBar || hasSearchQuery) colors.teal else colors.inkMuted
            )
        }

        overflowMenuSlot()
    }
}
