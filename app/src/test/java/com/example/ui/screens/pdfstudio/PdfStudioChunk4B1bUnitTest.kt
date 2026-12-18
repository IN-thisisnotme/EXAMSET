package com.example.ui.screens.pdfstudio

import com.example.model.DocumentViewerPrefs
import com.example.model.LayerVisibilityPrefs
import com.example.model.PdfAnnotationInteractionMode
import com.example.model.PdfWorkspaceLayoutResolver
import com.example.model.StudioTool
import com.example.model.TabLayoutMode
import com.example.model.WorkspaceVisibility
import com.example.model.formatElapsedMmSs
import com.example.model.resolvePdfInteractionBehavior
import com.example.model.stripDocumentExtension
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfStudioChunk4B1bUnitTest {

    private fun sampleMetrics(
        widthDp: Float = 900f,
        heightDp: Float = 540f,
        tabBarHidden: Boolean = false
    ) = PdfWorkspaceLayoutResolver.resolveMetrics(
        logicalWidthDp = widthDp,
        logicalHeightDp = heightDp,
        density = 2.5f,
        fontScale = 1.0f,
        layoutMode = TabLayoutMode.ALWAYS_COMPACT_TABS,
        visibility = WorkspaceVisibility.STANDARD,
        openTabCount = 3,
        quickActionVisible = true,
        tabBarHidden = tabBarHidden
    )

    @Test
    fun readingInteractionModes_resolveNonDestructively() {
        val savedPrefs = DocumentViewerPrefs(
            showAllAnnotations = true,
            layerVisibility = LayerVisibilityPrefs(
                highlights = true,
                ink = true,
                textNotes = true,
                shapes = true,
                masks = true
            )
        )

        val annotateBehavior = resolvePdfInteractionBehavior(
            mode = PdfAnnotationInteractionMode.READING_ANNOTATION,
            viewerPrefs = savedPrefs,
            requestedTool = StudioTool.INK
        )
        assertTrue(annotateBehavior.renderAnnotations)
        assertTrue(annotateBehavior.annotationsEditable)
        assertTrue(annotateBehavior.showFloatingAnnotationCapsule)
        assertEquals(StudioTool.INK, annotateBehavior.effectiveCanvasTool(StudioTool.INK))
        assertTrue(annotateBehavior.effectiveVisibility.highlights)

        val lockedBehavior = resolvePdfInteractionBehavior(
            mode = PdfAnnotationInteractionMode.READING_ONLY_LOCKED,
            viewerPrefs = savedPrefs,
            requestedTool = StudioTool.INK
        )
        assertTrue(lockedBehavior.renderAnnotations)
        assertFalse(lockedBehavior.annotationsEditable)
        assertFalse(lockedBehavior.showFloatingAnnotationCapsule)
        assertEquals(StudioTool.PAN_ZOOM, lockedBehavior.effectiveCanvasTool(StudioTool.INK))
        assertTrue(lockedBehavior.effectiveVisibility.ink)

        val hiddenBehavior = resolvePdfInteractionBehavior(
            mode = PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS,
            viewerPrefs = savedPrefs,
            requestedTool = StudioTool.HIGHLIGHT
        )
        assertFalse(hiddenBehavior.renderAnnotations)
        assertFalse(hiddenBehavior.annotationsEditable)
        assertFalse(hiddenBehavior.showFloatingAnnotationCapsule)
        assertEquals(StudioTool.PAN_ZOOM, hiddenBehavior.effectiveCanvasTool(StudioTool.HIGHLIGHT))
        assertFalse(hiddenBehavior.effectiveVisibility.highlights)
        assertFalse(hiddenBehavior.effectiveVisibility.ink)
        assertFalse(hiddenBehavior.effectiveVisibility.masks)

        // Non-destructive guarantee: saved viewerPrefs flags remain unchanged
        assertTrue(savedPrefs.showAllAnnotations)
        assertTrue(savedPrefs.layerVisibility.masks)
    }

    @Test
    fun helpers_stripExtensionFormatTimerHideTabBarAndResolveBackPriority() {
        assertEquals("Indian_Polity", stripDocumentExtension("Indian_Polity.pdf"))
        assertEquals("Diagram.01", stripDocumentExtension("Diagram.01.png"))
        assertEquals("Notes.v2", stripDocumentExtension("Notes.v2"))
        assertEquals("Spectrum", stripDocumentExtension("  Spectrum.webp "))

        assertEquals("00:00", formatElapsedMmSs(0))
        assertEquals("00:00", formatElapsedMmSs(-12))
        assertEquals("01:05", formatElapsedMmSs(65))
        assertEquals("1:01:05", formatElapsedMmSs(3665))

        val hiddenMetrics = sampleMetrics(tabBarHidden = true)
        assertFalse(hiddenMetrics.showPersistentTabStrip)
        assertFalse(hiddenMetrics.showCompactActiveTabChip)
        assertTrue(hiddenMetrics.reserveBottomBarSpace)

        assertEquals(
            PdfReaderBackAction.CLOSE_AUDIO_SHEET,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = false,
                isExpandedRailOpen = false,
                showSearchPanel = false,
                showViewPanel = false,
                showLayerPanel = false,
                showCoverPanel = false,
                workspaceVisibility = WorkspaceVisibility.STANDARD,
                showAudioSheet = true,
                showTabSwitcherSheet = true,
                isChromeCollapsed = true
            )
        )
        assertEquals(
            PdfReaderBackAction.CLOSE_TAB_SWITCHER,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = false,
                isExpandedRailOpen = false,
                showSearchPanel = false,
                showViewPanel = false,
                showLayerPanel = false,
                showCoverPanel = false,
                workspaceVisibility = WorkspaceVisibility.STANDARD,
                showTabSwitcherSheet = true,
                isChromeCollapsed = true
            )
        )
        assertEquals(
            PdfReaderBackAction.EXPAND_COLLAPSED_CHROME,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = false,
                isExpandedRailOpen = false,
                showSearchPanel = false,
                showViewPanel = false,
                showLayerPanel = false,
                showCoverPanel = false,
                workspaceVisibility = WorkspaceVisibility.IMMERSIVE,
                isChromeCollapsed = true
            )
        )
    }
}
