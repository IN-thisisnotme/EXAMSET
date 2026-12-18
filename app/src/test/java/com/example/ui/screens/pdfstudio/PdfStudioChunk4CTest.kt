package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.model.BottomQuickActionConfig
import com.example.model.DEFAULT_PEN_PRESETS
import com.example.model.DocumentViewerPrefs
import com.example.model.FloatingToolbarOrientation
import com.example.model.HighlightKind
import com.example.model.PenFamily
import com.example.model.ShapeKind
import com.example.model.StudioTool
import com.example.model.StudyDocumentJsonCodec
import com.example.model.clampFloatingCapsulePx
import com.example.model.resolveEdgeSmartPopoverPlacement
import com.example.ui.theme.ExamSetTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class PdfStudioChunk4CTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun clampFloatingCapsulePx_clampsAllCoordinatesWithinStageMargin() {
        val topLeft = clampFloatingCapsulePx(
            xNorm = -0.5f,
            yNorm = -0.25f,
            stageWidthPx = 400f,
            stageHeightPx = 800f,
            capsuleWidthPx = 40f,
            capsuleHeightPx = 300f,
            marginPx = 8f
        )
        assertEquals(8f, topLeft.leftPx, 0.01f)
        assertEquals(8f, topLeft.topPx, 0.01f)
        assertEquals(0f, topLeft.xNorm, 0.001f)
        assertEquals(0f, topLeft.yNorm, 0.001f)

        val nonFiniteY = clampFloatingCapsulePx(
            xNorm = 2.0f,
            yNorm = Float.POSITIVE_INFINITY,
            stageWidthPx = 400f,
            stageHeightPx = 800f,
            capsuleWidthPx = 40f,
            capsuleHeightPx = 300f,
            marginPx = 8f
        )
        assertEquals(352f, nonFiniteY.leftPx, 0.01f)
        assertEquals(225.8f, nonFiniteY.topPx, 0.05f)
        assertEquals(1f, nonFiniteY.xNorm, 0.001f)
        assertEquals(0.45f, nonFiniteY.yNorm, 0.001f)

        val bottomRight = clampFloatingCapsulePx(
            xNorm = 2.0f,
            yNorm = 2.5f,
            stageWidthPx = 400f,
            stageHeightPx = 800f,
            capsuleWidthPx = 40f,
            capsuleHeightPx = 300f,
            marginPx = 8f
        )
        assertEquals(352f, bottomRight.leftPx, 0.01f)
        assertEquals(492f, bottomRight.topPx, 0.01f)
        assertEquals(1f, bottomRight.xNorm, 0.001f)
        assertEquals(1f, bottomRight.yNorm, 0.001f)

        val verticalToggleBottom = clampFloatingCapsulePx(
            xNorm = 0.5f,
            yNorm = 1.0f,
            stageWidthPx = 400f,
            stageHeightPx = 800f,
            capsuleWidthPx = 42f,
            capsuleHeightPx = 300f,
            marginPx = 8f,
            maxBottomVisibleHeightPx = 33f
        )
        assertEquals(759f, verticalToggleBottom.topPx, 0.01f)
        assertEquals(1f, verticalToggleBottom.yNorm, 0.001f)
    }

    @Test
    fun resolveEdgeSmartPopoverPlacement_flipsTowardsAvailableViewportSpace() {
        val nearRightBottom = resolveEdgeSmartPopoverPlacement(
            capsuleLeftPx = 350f,
            capsuleTopPx = 560f,
            capsuleWidthPx = 38f,
            capsuleHeightPx = 180f,
            stageWidthPx = 400f,
            stageHeightPx = 800f,
            orientation = FloatingToolbarOrientation.VERTICAL
        )
        assertTrue(nearRightBottom.openOnLeadingSide)
        assertTrue(nearRightBottom.alignCrossEnd)

        val horizontalNearTopLeft = resolveEdgeSmartPopoverPlacement(
            capsuleLeftPx = 20f,
            capsuleTopPx = 16f,
            capsuleWidthPx = 240f,
            capsuleHeightPx = 40f,
            stageWidthPx = 800f,
            stageHeightPx = 400f,
            orientation = FloatingToolbarOrientation.HORIZONTAL
        )
        assertFalse(horizontalNearTopLeft.openOnLeadingSide)
        assertFalse(horizontalNearTopLeft.alignCrossEnd)
    }

    @Test
    fun quickActionConfig_persistsOrientationMemoryAndMigratesLegacyDockedLeft() {
        val legacyLeftJson = """{"visible":true,"floatingToolbarLeft":true,"actions":["PAGE_NAV"]}"""
        val migrated = StudyDocumentJsonCodec.parseQuickActionConfig(legacyLeftJson)
        assertEquals(0.04f, migrated.floatingToolbarXNorm, 0.001f)
        assertEquals(FloatingToolbarOrientation.VERTICAL, migrated.floatingToolbarOrientation)

        val portraitUpdated = migrated.withUpdatedCapsuleLayout(
            xNorm = 0.15f,
            yNorm = 0.25f,
            orientation = FloatingToolbarOrientation.VERTICAL,
            isLandscape = false
        )
        val bothUpdated = portraitUpdated.withUpdatedCapsuleLayout(
            xNorm = 0.62f,
            yNorm = 0.88f,
            orientation = FloatingToolbarOrientation.HORIZONTAL,
            isLandscape = true
        )

        val encoded = StudyDocumentJsonCodec.encodeQuickActionConfig(bothUpdated)
        val decoded = StudyDocumentJsonCodec.parseQuickActionConfig(encoded)

        val portraitMem = decoded.resolveCapsuleLayout(isLandscape = false)
        assertEquals(0.15f, portraitMem.xNorm, 0.001f)
        assertEquals(0.25f, portraitMem.yNorm, 0.001f)
        assertEquals(FloatingToolbarOrientation.VERTICAL, portraitMem.orientation)

        val landscapeMem = decoded.resolveCapsuleLayout(isLandscape = true)
        assertEquals(0.62f, landscapeMem.xNorm, 0.001f)
        assertEquals(0.88f, landscapeMem.yNorm, 0.001f)
        assertEquals(FloatingToolbarOrientation.HORIZONTAL, landscapeMem.orientation)

        val nudged = decoded.nudgeCapsule(dxNorm = -0.10f, dyNorm = 0.05f, isLandscape = false)
        assertEquals(0.05f, nudged.resolveCapsuleLayout(false).xNorm, 0.001f)
        assertEquals(0.30f, nudged.resolveCapsuleLayout(false).yNorm, 0.001f)
    }

    @Test
    fun floatingCapsuleUi_managesPenPresetsConfigSheetAndAccessibilityPositionMenu() {
        var latestConfig = BottomQuickActionConfig()
        var activeColorObserved = "#1E293B"
        var activeToolObserved = StudioTool.HIGHLIGHT

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                var cfg by remember { mutableStateOf(BottomQuickActionConfig()) }
                var tool by remember { mutableStateOf(StudioTool.HIGHLIGHT) }
                var hl by remember { mutableStateOf(HighlightKind.BOX) }
                var colorHex by remember { mutableStateOf("#1E293B") }
                var strokeW by remember { mutableFloatStateOf(0.0028f) }

                Box(modifier = Modifier.fillMaxSize()) {
                    PdfStudioFloatingAnnotationToolbar(
                        activeTool = tool,
                        shapeVariant = ShapeKind.RECT,
                        highlightVariant = hl,
                        activeColorHex = colorHex,
                        strokeWidthNorm = strokeW,
                        canUndo = false,
                        canRedo = false,
                        viewerPrefs = DocumentViewerPrefs(),
                        showLayerPanel = false,
                        showCoverPanel = false,
                        isCollapsed = false,
                        onToggleCollapsed = {},
                        onSelectTool = {
                            tool = it
                            activeToolObserved = it
                        },
                        onSelectShapeVariant = {},
                        onSelectHighlightVariant = { hl = it },
                        onSelectColorHex = {
                            colorHex = it
                            activeColorObserved = it
                        },
                        onSelectStrokeWidth = { strokeW = it },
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

        // First tap selects ballpoint; second tap on active preset opens Pen Config sheet
        composeTestRule.onNodeWithTag("pdf_pen_preset_pen_ballpoint").performClick()
        assertEquals(StudioTool.INK, activeToolObserved)
        composeTestRule.onNodeWithTag("pdf_pen_preset_pen_ballpoint").performClick()
        composeTestRule.onNodeWithTag("pdf_pen_config_sheet").assertIsDisplayed()

        // Change color in Pen Config sheet (scroll body above the pinned footer)
        composeTestRule.onNodeWithTag("pdf_pen_config_sheet").performTouchInput {
            swipeUp(startY = centerY, endY = top + 120f)
        }
        composeTestRule.onNodeWithTag("pdf_color_crimson").assertIsDisplayed().performClick()
        assertEquals("#DC2626", activeColorObserved)

        // Add custom preset then delete it
        composeTestRule.onNodeWithTag("pdf_add_pen_preset_btn").performClick()
        assertEquals(DEFAULT_PEN_PRESETS.size + 1, latestConfig.floatingCapsulePenPresets.size)
        composeTestRule.onNodeWithTag("pdf_pen_config_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_pen_config_delete_btn").performClick()
        assertEquals(DEFAULT_PEN_PRESETS.size, latestConfig.floatingCapsulePenPresets.size)

        // Legacy drag handle & collapse toggle are retired; long-press on top Pencil opens Position & Theme menu
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_drag_handle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_toggle_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_pencil_btn").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pdf_floating_capsule_a11y_menu").assertIsDisplayed()
        val beforeX = latestConfig.floatingToolbarXNorm
        composeTestRule.onNodeWithTag("pdf_capsule_nudge_left").performClick()
        assertTrue(latestConfig.floatingToolbarXNorm < beforeX)

        composeTestRule.onNodeWithTag("pdf_capsule_a11y_flip_btn").performClick()
        assertEquals(FloatingToolbarOrientation.HORIZONTAL, latestConfig.floatingToolbarOrientation)

        composeTestRule.onNodeWithTag("pdf_capsule_reset_pos_btn").performClick()
        assertEquals(0.94f, latestConfig.floatingToolbarXNorm, 0.001f)
        assertEquals(0.45f, latestConfig.floatingToolbarYNorm, 0.001f)
        assertEquals(FloatingToolbarOrientation.VERTICAL, latestConfig.floatingToolbarOrientation)
    }

    @Test
    fun penFamily_mapsCleanlyToStudioToolAndHighlightKind() {
        assertEquals(StudioTool.INK, PenFamily.BALLPOINT.mappedStudioTool())
        assertEquals(StudioTool.INK, PenFamily.FOUNTAIN.mappedStudioTool())
        assertEquals(StudioTool.HIGHLIGHT, PenFamily.HIGHLIGHTER_STRAIGHT.mappedStudioTool())
        assertEquals(HighlightKind.FREEHAND, PenFamily.HIGHLIGHTER_STRAIGHT.mappedHighlightKind())
        assertEquals(StudioTool.HIGHLIGHT, PenFamily.HIGHLIGHTER_ROUND.mappedStudioTool())
        assertEquals(HighlightKind.FREEHAND, PenFamily.HIGHLIGHTER_ROUND.mappedHighlightKind())
        assertEquals(StudioTool.MASK_TAPE, PenFamily.MASK_TAPE.mappedStudioTool())
        assertNotNull(DEFAULT_PEN_PRESETS.firstOrNull { it.family == PenFamily.MASK_TAPE })
    }
}
