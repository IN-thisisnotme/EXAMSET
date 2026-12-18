package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.model.BottomQuickActionConfig
import com.example.model.DocumentViewerPrefs
import com.example.model.HighlightKind
import com.example.model.ImportQuotaState
import com.example.model.PdfWorkspaceLayoutResolver
import com.example.model.QuickActionId
import com.example.model.ReadingAppearance
import com.example.model.ReadingMode
import com.example.model.ShapeKind
import com.example.model.StudioTool
import com.example.model.TabLayoutMode
import com.example.model.WorkspaceVisibility
import com.example.ui.theme.ExamSetTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class PdfStudioChunk2DUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun floatingAnnotationToolbar_flipsOrientationAndCollapsesCleanly() {
        var latestConfig = BottomQuickActionConfig()
        var collapsedObserved = false
        var selectedTool: StudioTool = StudioTool.INK

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                var isCollapsed by remember { mutableStateOf(false) }
                var tool by remember { mutableStateOf(StudioTool.INK) }
                var cfg by remember { mutableStateOf(BottomQuickActionConfig()) }
                Box(modifier = Modifier.fillMaxSize()) {
                    PdfStudioFloatingAnnotationToolbar(
                        activeTool = tool,
                        shapeVariant = ShapeKind.RECT,
                        highlightVariant = HighlightKind.BOX,
                        activeColorHex = "#FACC15",
                        strokeWidthNorm = 0.004f,
                        canUndo = false,
                        canRedo = false,
                        viewerPrefs = DocumentViewerPrefs(),
                        showLayerPanel = false,
                        showCoverPanel = false,
                        isCollapsed = isCollapsed,
                        onToggleCollapsed = {
                            isCollapsed = !isCollapsed
                            collapsedObserved = isCollapsed
                        },
                        onSelectTool = {
                            tool = it
                            selectedTool = it
                        },
                        onSelectShapeVariant = {},
                        onSelectHighlightVariant = {},
                        onSelectColorHex = {},
                        onSelectStrokeWidth = {},
                        onUndo = {},
                        onRedo = {},
                        onToggleShowAll = {},
                        onToggleLayerPanel = {},
                        onToggleCoverPanel = {},
                        quickActionConfig = cfg,
                        onUpdateQuickActionConfig = { updated ->
                            cfg = updated
                            latestConfig = updated
                        }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("pdf_floating_annotation_toolbar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_pen_preset_pen_highlighter_straight").performClick()
        assertEquals(StudioTool.HIGHLIGHT, selectedTool)

        // Legacy dock-side, collapse toggle, and drag handle buttons are retired; axis flip toggles Vertical <-> Horizontal
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_dock_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_toggle_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_drag_handle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_orientation_btn").performClick()
        assertEquals(
            com.example.model.FloatingToolbarOrientation.HORIZONTAL,
            latestConfig.floatingToolbarOrientation
        )

        // Tap top toggle -> switches Pen Mode -> Gesture Mode (PAN_ZOOM, hides pen presets + eraser while aux tools stay usable)
        composeTestRule.onNodeWithTag("pdf_toolbar_pen_scroll_region").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_tool_eraser").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_pencil_btn").performClick()
        composeTestRule.mainClock.advanceTimeBy(320L)
        composeTestRule.waitForIdle()
        assertEquals(StudioTool.PAN_ZOOM, selectedTool)
        assertTrue(latestConfig.penGestureMode)
        composeTestRule.onNodeWithTag("pdf_floating_annotation_toolbar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_toolbar_pen_scroll_region").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_tool_eraser").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_toolbar_aux_scroll_region").assertIsDisplayed()

        // Tap top toggle again -> restores Pen Mode
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_pencil_btn").performClick()
        composeTestRule.mainClock.advanceTimeBy(320L)
        composeTestRule.waitForIdle()
        assertFalse(collapsedObserved)
        assertFalse(latestConfig.penGestureMode)
        composeTestRule.onNodeWithTag("pdf_toolbar_pen_scroll_region").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_tool_eraser").assertIsDisplayed()
    }

    @Test
    fun bottomQuickActionBar_respectsPhoneCompactVsExpandedLabels() {
        val phoneMetrics = PdfWorkspaceLayoutResolver.resolveMetrics(
            logicalWidthDp = 411f,
            logicalHeightDp = 890f,
            density = 2.6f,
            fontScale = 1.0f,
            layoutMode = TabLayoutMode.ADAPTIVE,
            visibility = WorkspaceVisibility.STANDARD,
            openTabCount = 4,
            quickActionVisible = true
        )
        val tabletMetrics = PdfWorkspaceLayoutResolver.resolveMetrics(
            logicalWidthDp = 900f,
            logicalHeightDp = 700f,
            density = 2.0f,
            fontScale = 1.0f,
            layoutMode = TabLayoutMode.ADAPTIVE,
            visibility = WorkspaceVisibility.STANDARD,
            openTabCount = 4,
            quickActionVisible = true
        )
        val cfg = BottomQuickActionConfig(
            visible = true,
            compactOnPhone = true,
            actions = listOf(QuickActionId.LIBRARY, QuickActionId.SEARCH, QuickActionId.TAB_MANAGER)
        )
        var clickedAction: QuickActionId? = null

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                var useTablet by remember { mutableStateOf(false) }
                androidx.compose.foundation.layout.Column {
                    PdfStudioBottomQuickActionBar(
                        config = cfg,
                        metrics = if (useTablet) tabletMetrics else phoneMetrics,
                        isAnnotationActive = false,
                        isSplitActive = false,
                        isCoverActive = false,
                        openTabsCount = 4,
                        onAction = {
                            clickedAction = it
                            useTablet = true
                        }
                    )
                }
            }
        }

        // Chunk 4B-2b: Bottom dock stays icon-only across both phone and tablet
        composeTestRule.onNodeWithTag("pdf_bottom_quick_action_bar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tabs (4)").assertDoesNotExist()
        composeTestRule.onNodeWithText("Library").assertDoesNotExist()

        // Tap Tab Manager -> triggers action & remains icon-only even with tablet metrics
        composeTestRule.onNodeWithTag("pdf_quick_action_tab_manager").performClick()
        assertEquals(QuickActionId.TAB_MANAGER, clickedAction)
        composeTestRule.onNodeWithText("Tabs (4)").assertDoesNotExist()
    }

    @Test
    fun settingsDialog_reordersAndResetsToolbarPreferences() {
        var savedConfig: BottomQuickActionConfig? = null
        var resetCalled = false

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfStudioSettingsDialog(
                    quotaState = ImportQuotaState(),
                    defaultAppearance = ReadingAppearance.LIGHT,
                    defaultReadingMode = ReadingMode.CONTINUOUS,
                    onDismiss = {},
                    onSaveQuotaSettings = { _, _ -> },
                    onSetDefaultAppearance = {},
                    onSetDefaultReadingMode = {},
                    tabLayoutMode = TabLayoutMode.ADAPTIVE,
                    onSetTabLayoutMode = {},
                    restoreWorkspaceOnStartup = true,
                    onSetRestoreWorkspaceOnStartup = {},
                    workspaceVisibility = WorkspaceVisibility.STANDARD,
                    onSetWorkspaceVisibility = {},
                    quickActionConfig = BottomQuickActionConfig(),
                    onSaveQuickActionConfig = { savedConfig = it },
                    onResetToolbars = { resetCalled = true }
                )
            }
        }

        // Move 2nd action (NOTES_INSPECTOR) up to 1st place and save
        composeTestRule.onNodeWithTag("pdf_qa_up_notes_inspector").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pdf_save_settings_btn").performClick()

        val saved = savedConfig
        assertTrue(saved != null)
        assertEquals(QuickActionId.NOTES_INSPECTOR, saved!!.actions.first())

        // Verify reset callback also fires when clicked
        composeTestRule.onNodeWithTag("pdf_reset_toolbars_btn").performScrollTo().performClick()
        assertTrue(resetCalled)
    }
}
