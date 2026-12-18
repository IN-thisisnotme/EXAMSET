package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.WorkspaceVisibility
import com.example.ui.theme.ExamTheme

/**
 * Stage 4A deterministic Back navigation priority order for the PDF Reader shell.
 * Prioritizes exiting presentation mode, closing navigation drawers/rails and open
 * in-reader panels, then restoring visibility mode before closing the active document.
 */
enum class PdfReaderBackAction {
    EXIT_PRESENTATION,
    CLOSE_AUDIO_SHEET,
    CLOSE_TAB_SWITCHER,
    CLOSE_MORE_DRAWER,
    CLOSE_DRAWER,
    CLOSE_EXPANDED_RAIL,
    CLOSE_PAGE_HUD,
    CLOSE_SEARCH_PANEL,
    CLOSE_VIEW_PANEL,
    CLOSE_LAYER_PANEL,
    CLOSE_COVER_PANEL,
    EXPAND_COLLAPSED_CHROME,
    RESET_VISIBILITY,
    CLOSE_DOCUMENT
}

internal fun resolvePdfReaderBackAction(
    isPresentationMode: Boolean,
    isDrawerOpen: Boolean,
    isExpandedRailOpen: Boolean,
    showSearchPanel: Boolean,
    showViewPanel: Boolean,
    showLayerPanel: Boolean,
    showCoverPanel: Boolean,
    workspaceVisibility: WorkspaceVisibility,
    showFloatingPageHud: Boolean = false,
    showTabSwitcherSheet: Boolean = false,
    showAudioSheet: Boolean = false,
    isChromeCollapsed: Boolean = false,
    showMoreDrawer: Boolean = false
): PdfReaderBackAction = when {
    isPresentationMode -> PdfReaderBackAction.EXIT_PRESENTATION
    showAudioSheet -> PdfReaderBackAction.CLOSE_AUDIO_SHEET
    showTabSwitcherSheet -> PdfReaderBackAction.CLOSE_TAB_SWITCHER
    showMoreDrawer -> PdfReaderBackAction.CLOSE_MORE_DRAWER
    isDrawerOpen -> PdfReaderBackAction.CLOSE_DRAWER
    isExpandedRailOpen -> PdfReaderBackAction.CLOSE_EXPANDED_RAIL
    showFloatingPageHud -> PdfReaderBackAction.CLOSE_PAGE_HUD
    showSearchPanel -> PdfReaderBackAction.CLOSE_SEARCH_PANEL
    showViewPanel -> PdfReaderBackAction.CLOSE_VIEW_PANEL
    showLayerPanel -> PdfReaderBackAction.CLOSE_LAYER_PANEL
    showCoverPanel -> PdfReaderBackAction.CLOSE_COVER_PANEL
    isChromeCollapsed -> PdfReaderBackAction.EXPAND_COLLAPSED_CHROME
    workspaceVisibility != WorkspaceVisibility.STANDARD -> PdfReaderBackAction.RESET_VISIBILITY
    else -> PdfReaderBackAction.CLOSE_DOCUMENT
}

/**
 * Stage 4A architectural layout slots for the independent full-bleed PDF Reader shell:
 * - [TopChromeSlot]
 * - [DocumentTabsSlot]
 * - [StageOverlayContainer]
 * - [FloatingPageHudSlot]
 * - [BottomDockSlot]
 */
@Composable
internal fun PdfReaderSlotHost(
    safeInsets: PaddingValues,
    topChromeVisible: Boolean,
    documentTabsVisible: Boolean,
    bottomDockVisible: Boolean,
    stageBackgroundColor: Color = ExamTheme.colors.background,
    topChromeContent: @Composable ColumnScope.() -> Unit,
    documentTabsContent: @Composable () -> Unit,
    stageContent: @Composable BoxScope.() -> Unit,
    floatingPageHudContent: @Composable BoxScope.() -> Unit,
    bottomDockContent: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    floatingHudAlignment: Alignment = Alignment.BottomCenter
) {
    val colors = ExamTheme.colors
    val layoutDirection = LocalLayoutDirection.current
    val startInset = safeInsets.calculateStartPadding(layoutDirection)
    val endInset = safeInsets.calculateEndPadding(layoutDirection)
    val topInset = safeInsets.calculateTopPadding()
    val bottomInset = safeInsets.calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(stageBackgroundColor)
            .testTag("pdf_reader_shell_root")
    ) {
        if (topChromeVisible) {
            TopChromeSlot(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .padding(start = startInset, top = topInset, end = endInset),
                content = topChromeContent
            )
            if (documentTabsVisible) {
                DocumentTabsSlot(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.background)
                        .padding(start = startInset, end = endInset),
                    content = documentTabsContent
                )
            }
        }

        StageOverlayContainer(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(
                    start = startInset,
                    end = endInset,
                    top = if (topChromeVisible) 0.dp else topInset,
                    bottom = if (bottomDockVisible) 0.dp else bottomInset
                ),
            floatingHudAlignment = floatingHudAlignment,
            floatingPageHudContent = floatingPageHudContent,
            content = stageContent
        )

        if (bottomDockVisible) {
            BottomDockSlot(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(start = startInset, end = endInset, bottom = bottomInset),
                content = bottomDockContent
            )
        }
    }
}

@Composable
internal fun TopChromeSlot(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.testTag("pdf_top_chrome_slot"),
        content = content
    )
}

@Composable
internal fun DocumentTabsSlot(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.testTag("pdf_document_tabs_slot")
    ) {
        content()
    }
}

@Composable
internal fun StageOverlayContainer(
    modifier: Modifier = Modifier,
    floatingHudAlignment: Alignment = Alignment.BottomCenter,
    floatingPageHudContent: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.testTag("pdf_stage_overlay_container")
    ) {
        content()
        FloatingPageHudSlot(
            modifier = Modifier
                .align(floatingHudAlignment)
                .then(
                    if (floatingHudAlignment == Alignment.BottomCenter) Modifier.fillMaxWidth() else Modifier
                ),
            contentAlignment = floatingHudAlignment,
            content = floatingPageHudContent
        )
    }
}

@Composable
internal fun FloatingPageHudSlot(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.BottomCenter,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.testTag("pdf_floating_page_hud_slot"),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
internal fun BottomDockSlot(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = ExamTheme.colors.surface,
        modifier = modifier.testTag("pdf_bottom_dock_slot")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}
