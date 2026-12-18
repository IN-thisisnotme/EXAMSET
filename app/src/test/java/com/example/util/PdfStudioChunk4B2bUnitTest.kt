package com.example.util

import com.example.model.BottomQuickActionConfig
import com.example.model.PdfAnnotationInteractionMode
import com.example.model.QuickActionId
import com.example.model.ReaderModeCycleStage
import com.example.model.WorkspaceVisibility
import com.example.model.migrateLegacyQuickActions
import com.example.model.nextReaderModeCycleStep
import com.example.model.resolveReaderModeCycleStage
import com.example.model.stripDocumentExtension
import com.example.model.toggleHideDrawnAnnotations
import com.example.ui.screens.pdfstudio.PdfReaderBackAction
import com.example.ui.screens.pdfstudio.resolvePdfReaderBackAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfStudioChunk4B2bUnitTest {

    @Test
    fun defaultQuickActions_containExactlyFourNonDuplicateTools() {
        val defaults = BottomQuickActionConfig.DEFAULT_ACTIONS
        assertEquals(
            listOf(
                QuickActionId.PAGE_NAV,
                QuickActionId.NOTES_INSPECTOR,
                QuickActionId.EXPORT_PRINT,
                QuickActionId.MORE
            ),
            defaults
        )
        assertEquals(4, defaults.distinct().size)
    }

    @Test
    fun migrateLegacyQuickActions_upgradesOldFiveItemDefaultButPreservesCustomConfigs() {
        val migrated = migrateLegacyQuickActions(BottomQuickActionConfig.LEGACY_FIVE_DEFAULT_ACTIONS)
        assertEquals(BottomQuickActionConfig.DEFAULT_ACTIONS, migrated)

        val custom = listOf(QuickActionId.SEARCH, QuickActionId.SPLIT_SCREEN, QuickActionId.TAB_MANAGER)
        assertEquals(custom, migrateLegacyQuickActions(custom))
        assertEquals(BottomQuickActionConfig.DEFAULT_ACTIONS, migrateLegacyQuickActions(emptyList()))
    }

    @Test
    fun readingModeCycle_loopsStandardFullScreenCleanViewAndBackCleanly() {
        // Stage 1: Standard -> Full-Screen
        assertEquals(
            ReaderModeCycleStage.STANDARD,
            resolveReaderModeCycleStage(
                tabBarHidden = false,
                interactionMode = PdfAnnotationInteractionMode.READING_ANNOTATION
            )
        )
        val step2 = nextReaderModeCycleStep(
            tabBarHidden = false,
            interactionMode = PdfAnnotationInteractionMode.READING_ANNOTATION
        )
        assertEquals(ReaderModeCycleStage.FULL_SCREEN, step2.stage)
        assertTrue(step2.tabBarHidden)
        assertEquals(PdfAnnotationInteractionMode.READING_ANNOTATION, step2.interactionMode)

        // Stage 2: Full-Screen -> Clean View
        val step3 = nextReaderModeCycleStep(
            tabBarHidden = step2.tabBarHidden,
            interactionMode = step2.interactionMode
        )
        assertEquals(ReaderModeCycleStage.CLEAN_VIEW, step3.stage)
        assertTrue(step3.tabBarHidden)
        assertEquals(PdfAnnotationInteractionMode.READING_ONLY_LOCKED, step3.interactionMode)

        // Stage 3: Clean View -> Standard
        val backToStart = nextReaderModeCycleStep(
            tabBarHidden = step3.tabBarHidden,
            interactionMode = step3.interactionMode
        )
        assertEquals(ReaderModeCycleStage.STANDARD, backToStart.stage)
        assertFalse(backToStart.tabBarHidden)
        assertEquals(PdfAnnotationInteractionMode.READING_ANNOTATION, backToStart.interactionMode)
    }

    @Test
    fun toggleHideDrawnAnnotations_hidesAndRestoresLastNonHiddenMode() {
        val hiddenFromLocked = toggleHideDrawnAnnotations(
            currentMode = PdfAnnotationInteractionMode.READING_ONLY_LOCKED,
            restoreMode = PdfAnnotationInteractionMode.READING_ANNOTATION
        )
        assertEquals(PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS, hiddenFromLocked)

        val restoredToLocked = toggleHideDrawnAnnotations(
            currentMode = PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS,
            restoreMode = PdfAnnotationInteractionMode.READING_ONLY_LOCKED
        )
        assertEquals(PdfAnnotationInteractionMode.READING_ONLY_LOCKED, restoredToLocked)

        // Safety: even if restoreMode was accidentally READING_HIDE_ANNOTATIONS, fallback cleanly
        val safeRestore = toggleHideDrawnAnnotations(
            currentMode = PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS,
            restoreMode = PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS
        )
        assertEquals(PdfAnnotationInteractionMode.READING_ANNOTATION, safeRestore)
    }

    @Test
    fun stripDocumentExtension_removesKnownDocumentAndImageExtensionsForTabs() {
        assertEquals("Indian_Polity_Laxmikanth", stripDocumentExtension("Indian_Polity_Laxmikanth.pdf"))
        assertEquals("Scanned_Notes", stripDocumentExtension("Scanned_Notes.PNG"))
        assertEquals("Diagram_2.1", stripDocumentExtension("Diagram_2.1.jpeg"))
        assertEquals("Chapter_7", stripDocumentExtension("Chapter_7.webp"))
        assertEquals("Custom Label v2", stripDocumentExtension("Custom Label v2"))
    }

    @Test
    fun backPriority_closesMoreDrawerBeforeSecondarySheetsOrCollapsedHud() {
        val action = resolvePdfReaderBackAction(
            isPresentationMode = false,
            isDrawerOpen = true,
            isExpandedRailOpen = false,
            showSearchPanel = true,
            showViewPanel = false,
            showLayerPanel = false,
            showCoverPanel = false,
            workspaceVisibility = WorkspaceVisibility.STANDARD,
            showFloatingPageHud = true,
            showMoreDrawer = true,
            showAudioSheet = false,
            isChromeCollapsed = true
        )
        assertEquals(PdfReaderBackAction.CLOSE_MORE_DRAWER, action)
    }
}
