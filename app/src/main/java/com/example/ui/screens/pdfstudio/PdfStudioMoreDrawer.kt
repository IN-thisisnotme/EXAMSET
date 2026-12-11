package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.WorkspaceVisibility
import com.example.ui.theme.LocalPdfReaderTokens

/**
 * Chunk 4B-2b More Drawer (`≡<`) housing all reader utilities displaced from the top command bar
 * so the primary top/bottom chrome stays strictly 4 + 4 icons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PdfStudioMoreDrawer(
    currentPage: Int,
    openTabsCount: Int,
    closedSessionsCount: Int,
    isSplitActive: Boolean,
    hideDrawnAnnotations: Boolean,
    isCoverActive: Boolean,
    isCurrentBookmarked: Boolean,
    tabBarHidden: Boolean,
    workspaceVisibility: WorkspaceVisibility,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleSplitScreen: () -> Unit,
    onToggleHideDrawnAnnotations: () -> Unit,
    onShowDocumentInfo: () -> Unit,
    onToggleSearch: () -> Unit,
    onToggleViewPanel: () -> Unit,
    onToggleCoverSheet: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleTabBarHidden: () -> Unit,
    onOpenTabSwitcher: () -> Unit,
    onOpenTabManager: () -> Unit,
    onDuplicateCurrentView: () -> Unit,
    onReopenLastClosedTab: () -> Unit,
    onOpenRecentHistory: () -> Unit,
    onOpenGroupsAndPresets: () -> Unit,
    onEnterPresentationMode: () -> Unit,
    onSetWorkspaceVisibility: (WorkspaceVisibility) -> Unit
) {
    val tokens = LocalPdfReaderTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surfaceElevated,
        contentColor = tokens.textPrimary,
        modifier = Modifier.testTag("pdf_more_drawer")
    ) {
        SyncPdfDialogSystemBars(enabled = true)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Reader Tools & Workspace",
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.textPrimary
            )

            // Primary 4 core actions from ROADMAP 4B-2b Spec
            MoreDrawerRow(
                icon = Icons.Default.Settings,
                title = "Reader Settings",
                subtitle = "Toolbar layout, reading defaults, and focus options",
                testTag = "pdf_more_settings_row",
                onClick = {
                    onDismiss()
                    onOpenSettings()
                }
            )
            MoreDrawerRow(
                icon = Icons.Default.Splitscreen,
                title = if (isSplitActive) "Exit Split View" else "Split View",
                subtitle = if (isSplitActive) "Return to single-document reader" else "Compare two tabs or side-by-side notes",
                active = isSplitActive,
                testTag = "pdf_more_split_row",
                onClick = {
                    onDismiss()
                    onToggleSplitScreen()
                }
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (hideDrawnAnnotations) tokens.accentMutedContainer else tokens.surfaceSubtle,
                border = BorderStroke(1.dp, if (hideDrawnAnnotations) tokens.accentAmber else tokens.border),
                onClick = onToggleHideDrawnAnnotations,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("pdf_more_hide_notes_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VisibilityOff,
                        contentDescription = null,
                        tint = if (hideDrawnAnnotations) tokens.accentWarmYellow else tokens.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hide Drawn Notes",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Temporarily hide saved highlights, ink, notes & masks",
                            fontSize = 11.5.sp,
                            color = tokens.textSecondary
                        )
                    }
                    Switch(
                        checked = hideDrawnAnnotations,
                        onCheckedChange = { onToggleHideDrawnAnnotations() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = tokens.onAccent,
                            checkedTrackColor = tokens.accentAmber
                        ),
                        modifier = Modifier.testTag("pdf_more_hide_notes_switch")
                    )
                }
            }
            MoreDrawerRow(
                icon = Icons.Default.Info,
                title = "Doc Info",
                subtitle = "Page count, storage details, and document metadata",
                testTag = "pdf_more_doc_info_row",
                onClick = {
                    onDismiss()
                    onShowDocumentInfo()
                }
            )

            HorizontalDivider(color = tokens.border)

            // Search, Appearance, Recall Cover & Page Bookmark
            MoreDrawerRow(
                icon = Icons.Default.Search,
                title = "Search Document",
                subtitle = "Find keywords inside the current PDF",
                testTag = "pdf_more_search_row",
                onClick = {
                    onDismiss()
                    onToggleSearch()
                }
            )
            MoreDrawerRow(
                icon = Icons.Default.Tune,
                title = "View Modes & Appearance",
                subtitle = "Continuous/Single page, zoom, paper tint, brightness",
                testTag = "pdf_more_view_panel_row",
                onClick = {
                    onDismiss()
                    onToggleViewPanel()
                }
            )
            MoreDrawerRow(
                icon = Icons.Default.ViewAgenda,
                title = if (isCoverActive) "Disable Recall Cover Sheet" else "Enable Recall Cover Sheet",
                subtitle = "Mask part of the page for active recall practice",
                active = isCoverActive,
                testTag = "pdf_more_recall_cover_row",
                onClick = {
                    onDismiss()
                    onToggleCoverSheet()
                }
            )
            MoreDrawerRow(
                icon = if (isCurrentBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                title = if (isCurrentBookmarked) "Manage Page Bookmark" else "Bookmark Page ${currentPage + 1}",
                subtitle = "Save or edit a named bookmark on page ${currentPage + 1}",
                active = isCurrentBookmarked,
                testTag = "pdf_more_bookmark_row",
                onClick = {
                    onDismiss()
                    onToggleBookmark()
                }
            )

            HorizontalDivider(color = tokens.border)

            // Tabs & Workspace
            MoreDrawerRow(
                icon = if (tabBarHidden) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                title = if (tabBarHidden) "Show Tab Bar" else "Hide Tab Bar",
                subtitle = "Toggle the compact document tab strip",
                testTag = "pdf_more_toggle_tab_bar_row",
                onClick = {
                    onDismiss()
                    onToggleTabBarHidden()
                }
            )
            MoreDrawerRow(
                icon = Icons.Default.Tab,
                title = "Tab Switcher ($openTabsCount open)",
                subtitle = "Visual thumbnails of open study documents",
                testTag = "pdf_more_tab_switcher_row",
                onClick = {
                    onDismiss()
                    onOpenTabSwitcher()
                }
            )
            MoreDrawerRow(
                icon = Icons.Default.Tab,
                title = "Tab Manager",
                subtitle = "Reorder, pin, color-tag, and batch close open tabs",
                testTag = "pdf_more_tab_manager_row",
                onClick = {
                    onDismiss()
                    onOpenTabManager()
                }
            )
            MoreDrawerRow(
                icon = Icons.Default.ContentCopy,
                title = "Duplicate Current View",
                subtitle = "Open another tab for side-by-side comparison",
                testTag = "pdf_more_duplicate_view_row",
                onClick = {
                    onDismiss()
                    onDuplicateCurrentView()
                }
            )
            if (closedSessionsCount > 0) {
                MoreDrawerRow(
                    icon = Icons.Default.Restore,
                    title = "Reopen Last Closed ($closedSessionsCount)",
                    subtitle = "Restore recently closed document tab",
                    testTag = "pdf_more_reopen_closed_row",
                    onClick = {
                        onDismiss()
                        onReopenLastClosedTab()
                    }
                )
            }
            MoreDrawerRow(
                icon = Icons.Default.History,
                title = "Recent History",
                subtitle = "Jump back across recent pages",
                testTag = "pdf_more_history_row",
                onClick = {
                    onDismiss()
                    onOpenRecentHistory()
                }
            )
            MoreDrawerRow(
                icon = Icons.Default.Workspaces,
                title = "Tab Groups & Presets",
                subtitle = "Organize multi-document study sessions",
                testTag = "pdf_more_groups_presets_row",
                onClick = {
                    onDismiss()
                    onOpenGroupsAndPresets()
                }
            )
            MoreDrawerRow(
                icon = Icons.Default.Fullscreen,
                title = "Presentation Mode",
                subtitle = "Full-canvas slide viewer with step controls",
                testTag = "pdf_more_presentation_row",
                onClick = {
                    onDismiss()
                    onEnterPresentationMode()
                }
            )

            Text(
                text = "Workspace Visibility",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorkspaceVisibility.entries.forEach { vis ->
                    val selected = workspaceVisibility == vis
                    Surface(
                        onClick = { onSetWorkspaceVisibility(vis) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) tokens.accentMutedContainer else tokens.surfaceSubtle,
                        border = BorderStroke(1.dp, if (selected) tokens.accentAmber else tokens.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pdf_more_visibility_${vis.wireName.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = vis.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (selected) tokens.accentWarmYellow else tokens.textPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MoreDrawerRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val tokens = LocalPdfReaderTokens.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) tokens.accentMutedContainer else tokens.surfaceSubtle,
        border = BorderStroke(1.dp, if (active) tokens.accentAmber else tokens.border),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) tokens.accentWarmYellow else tokens.textPrimary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) tokens.accentWarmYellow else tokens.textPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = tokens.textSecondary
                )
            }
        }
    }
}
