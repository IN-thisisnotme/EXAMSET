package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material3.IconButton
// [DEPRECATED 2026-12-16] Reason: Replaced Material3 ModalBottomSheet wrapper with shared IosBottomSheetDialog. Restore if: reverting More drawer to M3 ModalBottomSheet.
// import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
// [DEPRECATED 2026-12-16] Reason: No longer needed when using IosBottomSheetDialog. Restore if: reverting More drawer to M3 ModalBottomSheet.
// import androidx.compose.material3.rememberModalBottomSheetState
import com.example.ui.components.IosBottomSheetDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.WorkspaceVisibility
import com.example.ui.theme.PdfAnnotationUiTokens
import com.example.ui.theme.resolvePdfAnnotationUiTokens

private val IosMoreSwitchGreen = Color(0xFF34C759)

/**
 * Chunk 4B-2b / 4B-2e Native iOS More Drawer (`≡<`):
 * - 28dp rounded top corners, centered 36x5 grabber, centered title, circular close pill.
 * - Inset grouped cards with 0.6dp hairlines, compact icon-first rows, and `#34C759` switch.
 * - Segmented control for Workspace Visibility.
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
    val uiTokens = remember { resolvePdfAnnotationUiTokens(isLight = false) }
    // [DEPRECATED 2026-12-16] Reason: Replaced M3 ModalBottomSheet with edge-to-edge IosBottomSheetDialog. Restore if: reverting More drawer to ModalBottomSheet.
    // val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, ...) { ... }
    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "pdf_more_drawer",
        immersiveSystemBars = true,
        // [DEPRECATED 2026-12-16] Reason: Default 0.88f left larger top gap than other tall studio menus; aligned to 0.94f (capped below topSafeInset + 12.dp). Restore if: 0.88f detent is preferred.
        maxHeightFraction = 0.94f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(uiTokens.sheetSurface)
        ) {
            // iOS Sheet Grabber + Centered Title + Circular Close Pill
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .size(width = 36.dp, height = 5.dp)
                        .clip(CircleShape)
                        .background(uiTokens.textSecondary.copy(alpha = 0.38f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Reader Tools",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = uiTokens.textPrimary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(48.dp)
                            .testTag("pdf_more_drawer_close_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(uiTokens.tileSurface)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close reader tools drawer",
                                tint = uiTokens.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Group 1: Core Reader
                MoreSectionHeader("READER", uiTokens)
                MoreGroupCard(uiTokens) {
                    MoreDrawerRow(
                        icon = Icons.Default.Settings,
                        title = "Reader Settings",
                        testTag = "pdf_more_settings_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onOpenSettings()
                        }
                    )
                    MoreHairline(uiTokens)
                    MoreDrawerRow(
                        icon = Icons.Default.Splitscreen,
                        title = if (isSplitActive) "Exit Split View" else "Split View",
                        active = isSplitActive,
                        testTag = "pdf_more_split_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onToggleSplitScreen()
                        }
                    )
                    MoreHairline(uiTokens)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .clickable(onClick = onToggleHideDrawnAnnotations)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("pdf_more_hide_notes_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = if (hideDrawnAnnotations) uiTokens.amberAccent else uiTokens.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "Hide Drawn Notes",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = uiTokens.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = hideDrawnAnnotations,
                            onCheckedChange = { onToggleHideDrawnAnnotations() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = IosMoreSwitchGreen,
                                checkedBorderColor = Color.Transparent,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = uiTokens.trackInactive,
                                uncheckedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.testTag("pdf_more_hide_notes_switch")
                        )
                    }
                    MoreHairline(uiTokens)
                    MoreDrawerRow(
                        icon = Icons.Default.Info,
                        title = "Doc Info",
                        testTag = "pdf_more_doc_info_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onShowDocumentInfo()
                        }
                    )
                }

                // Group 2: Study & Reading
                MoreSectionHeader("STUDY", uiTokens)
                MoreGroupCard(uiTokens) {
                    MoreDrawerRow(
                        icon = Icons.Default.Search,
                        title = "Search Document",
                        testTag = "pdf_more_search_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onToggleSearch()
                        }
                    )
                    MoreHairline(uiTokens)
                    MoreDrawerRow(
                        icon = Icons.Default.Tune,
                        title = "View Modes & Appearance",
                        testTag = "pdf_more_view_panel_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onToggleViewPanel()
                        }
                    )
                    MoreHairline(uiTokens)
                    MoreDrawerRow(
                        icon = Icons.Default.ViewAgenda,
                        title = if (isCoverActive) "Disable Recall Cover" else "Recall Cover Sheet",
                        active = isCoverActive,
                        testTag = "pdf_more_recall_cover_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onToggleCoverSheet()
                        }
                    )
                    MoreHairline(uiTokens)
                    MoreDrawerRow(
                        icon = if (isCurrentBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        title = if (isCurrentBookmarked) "Manage Bookmark" else "Bookmark Page ${currentPage + 1}",
                        active = isCurrentBookmarked,
                        testTag = "pdf_more_bookmark_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onToggleBookmark()
                        }
                    )
                }

                // Group 3: Tabs & Presentation
                MoreSectionHeader("TABS & VIEW", uiTokens)
                MoreGroupCard(uiTokens) {
                    MoreDrawerRow(
                        icon = if (tabBarHidden) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                        title = if (tabBarHidden) "Show Tab Bar" else "Hide Tab Bar",
                        testTag = "pdf_more_toggle_tab_bar_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onToggleTabBarHidden()
                        }
                    )
                    MoreHairline(uiTokens)
                    MoreDrawerRow(
                        icon = Icons.Default.Tab,
                        title = "Tabs ($openTabsCount)",
                        testTag = "pdf_more_tab_switcher_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onOpenTabSwitcher()
                        }
                    )
                    MoreHairline(uiTokens)
                    MoreDrawerRow(
                        icon = Icons.Default.Tab,
                        title = "Tab Manager",
                        testTag = "pdf_more_tab_manager_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onOpenTabManager()
                        }
                    )
                    MoreHairline(uiTokens)
                    MoreDrawerRow(
                        icon = Icons.Default.ContentCopy,
                        title = "Duplicate View",
                        testTag = "pdf_more_duplicate_view_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onDuplicateCurrentView()
                        }
                    )
                    if (closedSessionsCount > 0) {
                        MoreHairline(uiTokens)
                        MoreDrawerRow(
                            icon = Icons.Default.Restore,
                            title = "Reopen Closed ($closedSessionsCount)",
                            testTag = "pdf_more_reopen_closed_row",
                            uiTokens = uiTokens,
                            onClick = {
                                onDismiss()
                                onReopenLastClosedTab()
                            }
                        )
                    }
                    MoreHairline(uiTokens)
                    MoreDrawerRow(
                        icon = Icons.Default.History,
                        title = "Recent History",
                        testTag = "pdf_more_history_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onOpenRecentHistory()
                        }
                    )
                    MoreHairline(uiTokens)
                    MoreDrawerRow(
                        icon = Icons.Default.Workspaces,
                        title = "Tab Groups & Presets",
                        testTag = "pdf_more_groups_presets_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onOpenGroupsAndPresets()
                        }
                    )
                    MoreHairline(uiTokens)
                    MoreDrawerRow(
                        icon = Icons.Default.Fullscreen,
                        title = "Presentation Mode",
                        testTag = "pdf_more_presentation_row",
                        uiTokens = uiTokens,
                        onClick = {
                            onDismiss()
                            onEnterPresentationMode()
                        }
                    )
                }

                // Group 4: Workspace Visibility Segmented Control
                MoreSectionHeader("VISIBILITY", uiTokens)
                MoreGroupCard(uiTokens) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(uiTokens.sheetSurface)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        WorkspaceVisibility.entries.forEach { vis ->
                            val selected = workspaceVisibility == vis
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) uiTokens.tileSurface else Color.Transparent)
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                0.6.dp,
                                                uiTokens.border.copy(alpha = 0.55f),
                                                RoundedCornerShape(8.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { onSetWorkspaceVisibility(vis) }
                                    .padding(horizontal = 4.dp)
                                    .testTag("pdf_more_visibility_${vis.wireName.lowercase()}")
                            ) {
                                Text(
                                    text = vis.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) uiTokens.amberAccent else uiTokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun MoreSectionHeader(title: String, uiTokens: PdfAnnotationUiTokens) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        color = uiTokens.textSecondary,
        modifier = Modifier.padding(horizontal = 6.dp)
    )
}

@Composable
private fun MoreGroupCard(
    uiTokens: PdfAnnotationUiTokens,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(uiTokens.tileSurface),
        content = content
    )
}

@Composable
private fun MoreHairline(uiTokens: PdfAnnotationUiTokens) {
    HorizontalDivider(
        thickness = 0.6.dp,
        color = uiTokens.divider.copy(alpha = 0.45f)
    )
}

@Composable
private fun MoreDrawerRow(
    icon: ImageVector,
    title: String,
    testTag: String,
    uiTokens: PdfAnnotationUiTokens,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .background(if (active) uiTokens.amberMutedContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) uiTokens.amberAccent else uiTokens.textSecondary,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = title,
            fontSize = 13.5.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) uiTokens.amberAccent else uiTokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = uiTokens.textSecondary.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp)
        )
    }
}
