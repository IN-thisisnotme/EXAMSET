package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import com.example.data.StudyDocumentEntity
import com.example.model.BottomQuickActionConfig
import com.example.model.CanvasObjectAnnotation
import com.example.model.CanvasObjectKind
import com.example.model.DocumentViewerPrefs
import com.example.model.FLOATING_TOOLBAR_FIXED_CELL_DP
import com.example.model.FloatingToolbarOrientation
import com.example.model.GlowPenDurationPreset
import com.example.model.HighlightKind
import com.example.model.MaskTapeBox
import com.example.model.NormalizedPoint
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.PdfAnnotationInteractionMode
import com.example.model.ShapeKind
import com.example.model.StudioTool
import com.example.model.TextNoteAnnotation
import com.example.model.resolveFloatingToolbarPenRegionMaxDp
import com.example.model.resolvePdfInteractionBehavior
import com.example.ui.coordinators.PendingPasswordPdf
import com.example.ui.coordinators.PendingStudyDocDuplicate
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
class PdfStudioChunk4C2Test {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun dualPurposePencil_tapTogglesModeWithoutMoving_dragMovesToolbarWithoutSnappingBack() {
        var latestConfig = BottomQuickActionConfig(
            floatingToolbarXNorm = 0.85f,
            floatingToolbarYNorm = 0.30f
        )
        var latestTool = StudioTool.INK

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                var cfg by remember { mutableStateOf(latestConfig) }
                var tool by remember { mutableStateOf(StudioTool.INK) }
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
                            latestTool = it
                        },
                        onSelectShapeVariant = {},
                        onSelectHighlightVariant = { hl = it },
                        onSelectColorHex = { colorHex = it },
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

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pdf_toolbar_pen_scroll_region").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_toolbar_aux_scroll_region").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_mode_switch_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_drag_handle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_toggle_btn").assertDoesNotExist()

        // Touch-slop tap on toggle switches Pen -> Gesture Mode (PAN_ZOOM), hiding pen presets AND eraser without altering position
        val initialX = latestConfig.floatingToolbarXNorm
        val initialY = latestConfig.floatingToolbarYNorm
        composeTestRule.onNodeWithTag("pdf_tool_eraser").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_pencil_btn").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(320L)
        composeTestRule.waitForIdle()
        assertEquals(StudioTool.PAN_ZOOM, latestTool)
        assertTrue(latestConfig.penGestureMode)
        composeTestRule.onNodeWithTag("pdf_toolbar_pen_scroll_region").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_tool_eraser").assertDoesNotExist()
        assertEquals(initialX, latestConfig.floatingToolbarXNorm, 0.001f)
        assertEquals(initialY, latestConfig.floatingToolbarYNorm, 0.001f)

        // Clicking visible Gesture Mode tools (Sticky Note, Glow Pen) keeps Gesture Mode active without expanding Pen Mode
        composeTestRule.onNodeWithTag("pdf_tool_text_note").performClick()
        composeTestRule.mainClock.advanceTimeBy(260L)
        composeTestRule.waitForIdle()
        assertEquals(StudioTool.TEXT_NOTE, latestTool)
        assertTrue(latestConfig.penGestureMode)
        composeTestRule.onNodeWithTag("pdf_toolbar_pen_scroll_region").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_tool_eraser").assertDoesNotExist()

        composeTestRule.onNodeWithTag("pdf_tool_glow_pen").performClick()
        composeTestRule.mainClock.advanceTimeBy(260L)
        composeTestRule.waitForIdle()
        assertEquals(StudioTool.GLOW_PEN, latestTool)
        assertTrue(latestConfig.penGestureMode)
        composeTestRule.onNodeWithTag("pdf_toolbar_pen_scroll_region").assertDoesNotExist()

        // First tap while an auxiliary tool is active in Gesture Mode deselects tool back to PAN_ZOOM without switching to Pen Mode
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_pencil_btn").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(320L)
        composeTestRule.waitForIdle()
        assertEquals(StudioTool.PAN_ZOOM, latestTool)
        assertTrue(latestConfig.penGestureMode)
        composeTestRule.onNodeWithTag("pdf_toolbar_pen_scroll_region").assertDoesNotExist()

        // Second tap switches Gesture Mode -> Pen Mode, restoring pen presets and eraser
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_pencil_btn").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(320L)
        composeTestRule.waitForIdle()
        assertEquals(StudioTool.INK, latestTool)
        assertFalse(latestConfig.penGestureMode)
        composeTestRule.onNodeWithTag("pdf_toolbar_pen_scroll_region").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_tool_eraser").assertIsDisplayed()

        // Drag on toggle moves freely in 2D without snapping to edges or flipping orientation, keeping Pen Mode intact
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_pencil_btn").performTouchInput {
            swipeLeft(startX = centerX, endX = centerX - 180f, durationMillis = 120L)
        }
        composeTestRule.waitForIdle()
        assertTrue(latestConfig.floatingToolbarXNorm < initialX)
        assertTrue(latestConfig.floatingToolbarXNorm > 0.02f)
        assertEquals(FloatingToolbarOrientation.VERTICAL, latestConfig.floatingToolbarOrientation)
        assertEquals(StudioTool.INK, latestTool)

        // Dragging down moves freely, and dragging all the way down keeps the top toggle visible at bottom
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_pencil_btn").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 200f, durationMillis = 120L)
        }
        composeTestRule.waitForIdle()
        assertTrue(latestConfig.floatingToolbarYNorm > initialY)
        assertTrue(latestConfig.floatingToolbarYNorm < 0.98f)
        assertEquals(FloatingToolbarOrientation.VERTICAL, latestConfig.floatingToolbarOrientation)
        assertEquals(StudioTool.INK, latestTool)

        composeTestRule.onNodeWithTag("pdf_floating_toolbar_pencil_btn").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 2200f, durationMillis = 150L)
        }
        composeTestRule.waitForIdle()
        assertTrue(latestConfig.floatingToolbarYNorm >= 0.95f)
        assertEquals(FloatingToolbarOrientation.VERTICAL, latestConfig.floatingToolbarOrientation)
        composeTestRule.onNodeWithTag("pdf_floating_toolbar_pencil_btn").assertIsDisplayed()
    }

    @Test
    fun stickyNoteMarker_hasZeroTextLabels_andOpensCompactFloatingBox() {
        var openedEditor = false
        var savedNoteText = ""
        var deletedNote = false

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                var showStickySheet by remember { mutableStateOf(false) }

                Box(modifier = Modifier.fillMaxSize()) {
                    PdfCollapsibleYellowStickyNote(
                        text = "Revise Fundamental Rights",
                        isMinimized = true,
                        xPx = 40,
                        yPx = 40,
                        noteId = "n_4c2",
                        onOpenEditor = {
                            openedEditor = true
                            showStickySheet = true
                        },
                        onToggleMinimized = {}
                    )

                    if (showStickySheet) {
                        PdfFloatingStickyNoteBox(
                            isEditing = false,
                            initialText = "",
                            pageNumberOneBased = 3,
                            existingNotes = listOf(
                                TextNoteAnnotation(
                                    id = "n_4c2",
                                    position = NormalizedPoint(0.2f, 0.2f),
                                    text = "Existing page note"
                                )
                            ),
                            onCloseAndKeep = {
                                savedNoteText = it
                                showStickySheet = false
                            },
                            onDelete = {
                                deletedNote = true
                                showStickySheet = false
                            }
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        // Page marker shows zero "Note" or "Sticky Note" text cards over the page
        composeTestRule.onNodeWithTag("pdf_text_note_n_4c2").assertIsDisplayed()
        composeTestRule.onNodeWithText("Note").assertDoesNotExist()
        composeTestRule.onNodeWithText("Sticky Note").assertDoesNotExist()

        // Tapping page marker opens compact floating box; Left X closes and keeps trimmed content
        composeTestRule.onNodeWithTag("pdf_text_note_n_4c2").performClick()
        composeTestRule.waitForIdle()
        assertTrue(openedEditor)
        composeTestRule.onNodeWithTag("pdf_sticky_note_floating_box").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_sticky_note_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_sticky_note_body").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_text_note_input").performTextInput("  Article 21 summary  ")
        composeTestRule.onNodeWithTag("pdf_sticky_note_close_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Article 21 summary", savedNoteText)
        assertFalse(deletedNote)

        // Re-opening and tapping Right Trash deletes the note cleanly
        composeTestRule.onNodeWithTag("pdf_text_note_n_4c2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pdf_text_note_delete_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(deletedNote)
    }

    @Test
    fun textBoxBottomSheet_savesEditedContentCleanly() {
        var savedTextBox = ""

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                var open by remember { mutableStateOf(true) }
                Box(modifier = Modifier.fillMaxSize()) {
                    if (open) {
                        PdfCanvasTextBoxBottomSheet(
                            initialText = "",
                            isEditing = false,
                            onDismiss = { open = false },
                            onSave = {
                                savedTextBox = it
                                open = false
                            },
                            onDelete = null
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pdf_textbox_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_textbox_dialog_input").performTextInput("Key Constitutional Bench")
        composeTestRule.onNodeWithTag("pdf_textbox_save_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Key Constitutional Bench", savedTextBox)
    }

    @Test
    fun glowPenTrails_pruneCleanlyAtFadeMs_andCanvasNeverPersistsOnMutatePage() {
        val t0 = 1_000L
        val fadeMs = GlowPenDurationPreset.SHORT.durationMs // 1500ms
        val trail = PdfGlowTrailStroke(
            id = "glow_1",
            colorHex = "#FF2D55",
            strokeWidthNorm = 0.005f,
            points = listOf(
                PdfGlowTrailPoint(0.2f, 0.2f, t0),
                PdfGlowTrailPoint(0.4f, 0.4f, t0 + 900L)
            )
        )

        val midPruned = pruneExpiredGlowTrails(listOf(trail), nowMs = t0 + 1600L, fadeMs = fadeMs)
        assertEquals(1, midPruned.size)
        assertEquals(1, midPruned.first().points.size)
        assertEquals(t0 + 900L, midPruned.first().points.first().timeMs)

        val fullyExpired = pruneExpiredGlowTrails(listOf(trail), nowMs = t0 + 900L + fadeMs, fadeMs = fadeMs)
        assertTrue(fullyExpired.isEmpty())

        var mutateCount = 0
        val prefs = DocumentViewerPrefs()
        val testBitmap = Bitmap.createBitmap(400, 600, Bitmap.Config.ARGB_8888)
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PdfStudioCanvasView(
                        documentKey = "doc_glow_0",
                        bitmap = testBitmap,
                        isRendering = false,
                        renderError = null,
                        zoomScale = 1f,
                        initialScrollOffset = 0f,
                        activeTool = StudioTool.GLOW_PEN,
                        shapeVariant = ShapeKind.RECT,
                        highlightVariant = HighlightKind.BOX,
                        activeColorHex = "#FF2D55",
                        strokeWidthNorm = 0.005f,
                        payload = PageAnnotationsPayload(),
                        masks = emptyList<MaskTapeBox>(),
                        viewerPrefs = prefs,
                        onRetryRender = {},
                        onScrollOffsetChanged = {},
                        onMutatePage = { _, _ -> mutateCount++ },
                        onToggleMaskReveal = {},
                        onUpdateCoverSheet = {},
                        interactionBehavior = resolvePdfInteractionBehavior(
                            mode = PdfAnnotationInteractionMode.READING_ANNOTATION,
                            viewerPrefs = prefs,
                            requestedTool = StudioTool.GLOW_PEN
                        )
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        // Stop the clock so the fade loop cannot run to completion before the assertion.
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithTag("pdf_studio_canvas_stage").performTouchInput {
            swipeUp(startY = centerY + 60f, endY = centerY - 60f, durationMillis = 100L)
        }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithTag("pdf_glow_pen_layer").assertIsDisplayed()
        assertEquals(0, mutateCount)
    }

    @Test
    fun glowPenOverInsertedItems_drawsLaserAboveItemsWithoutSelectingOrRevealing() {
        var mutateCount = 0
        var maskRevealCount = 0
        val prefs = DocumentViewerPrefs()
        val testBitmap = Bitmap.createBitmap(400, 600, Bitmap.Config.ARGB_8888)
        val payloadWithItems = PageAnnotationsPayload(
            textNotes = listOf(
                TextNoteAnnotation(
                    id = "note_center",
                    position = NormalizedPoint(0.45f, 0.45f),
                    text = "Center note",
                    isMinimized = true
                )
            ),
            canvasObjects = listOf(
                CanvasObjectAnnotation(
                    id = "tb_center",
                    kind = CanvasObjectKind.TEXT_BOX,
                    rect = NormalizedRect(0.35f, 0.48f, 0.30f, 0.10f),
                    colorHex = "#0F172A",
                    fillColorHex = "#FFFFFF",
                    text = "Sample box"
                ),
                CanvasObjectAnnotation(
                    id = "stk_center",
                    kind = CanvasObjectKind.STICKER,
                    rect = NormalizedRect(0.42f, 0.40f, 0.14f, 0.06f),
                    colorHex = "#FACC15",
                    assetRef = "IMP"
                )
            )
        )
        val maskAtCenter = listOf(
            MaskTapeBox(
                id = "mask_center",
                rect = NormalizedRect(0.38f, 0.52f, 0.24f, 0.08f),
                label = "Hidden Answer",
                isRevealed = false
            )
        )

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PdfStudioCanvasView(
                        documentKey = "doc_glow_overlay",
                        bitmap = testBitmap,
                        isRendering = false,
                        renderError = null,
                        zoomScale = 1f,
                        initialScrollOffset = 0f,
                        activeTool = StudioTool.GLOW_PEN,
                        shapeVariant = ShapeKind.RECT,
                        highlightVariant = HighlightKind.BOX,
                        activeColorHex = "#FF2D55",
                        strokeWidthNorm = 0.005f,
                        payload = payloadWithItems,
                        masks = maskAtCenter,
                        viewerPrefs = prefs,
                        onRetryRender = {},
                        onScrollOffsetChanged = {},
                        onMutatePage = { _, _ -> mutateCount++ },
                        onToggleMaskReveal = { maskRevealCount++ },
                        onUpdateCoverSheet = {},
                        interactionBehavior = resolvePdfInteractionBehavior(
                            mode = PdfAnnotationInteractionMode.READING_ANNOTATION,
                            viewerPrefs = prefs,
                            requestedTool = StudioTool.GLOW_PEN
                        )
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        // Stop the clock so the fade loop cannot run to completion before the assertion.
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithTag("pdf_mask_tape_mask_center").performTouchInput {
            swipeUp(startY = centerY + 30f, endY = centerY - 30f, durationMillis = 100L)
        }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithTag("pdf_glow_pen_layer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_textbox_controls_tb_center").assertDoesNotExist()
        assertEquals(0, mutateCount)
        assertEquals(0, maskRevealCount)
    }

    @Test
    fun penRegionTokenScalesWithinBounds_andInReaderImportRetainsFlag() {
        val compactMax = resolveFloatingToolbarPenRegionMaxDp(stageMainAxisDp = 360f)
        val roomyMax = resolveFloatingToolbarPenRegionMaxDp(stageMainAxisDp = 960f)
        assertTrue(compactMax >= FLOATING_TOOLBAR_FIXED_CELL_DP)
        assertTrue(roomyMax > compactMax)

        val dummyUri = Uri.parse("content://examset.test/doc.pdf")
        val pendingPwd = PendingPasswordPdf(
            sourceUri = dummyUri,
            displayName = "reader_import.pdf",
            declaredMimeType = "application/pdf",
            linkedSubject = "",
            allowDuplicate = false,
            allowOneTimeOverride = false,
            message = "Enter password",
            openAfterImport = false
        )
        assertFalse(pendingPwd.openAfterImport)

        val pendingDup = PendingStudyDocDuplicate(
            sourceUri = dummyUri,
            displayName = "reader_import.pdf",
            declaredMimeType = "application/pdf",
            linkedSubject = "",
            existingDocument = StudyDocumentEntity(
                id = "doc_existing",
                title = "Existing PDF",
                mimeType = "application/pdf",
                sha256Hash = "abc",
                byteSize = 1024L,
                pageCount = 10,
                storageRef = "/tmp/existing.pdf"
            ),
            openAfterImport = false
        )
        assertFalse(pendingDup.openAfterImport)
    }

    @Test
    fun reanchorFloatingCapsuleNorm_keepsLeadingEdgeFixedWhenSizeChanges() {
        val stageW = 400f
        val stageH = 800f
        val margin = 8f
        val anchorLeft = 300f
        val anchorTop = 120f
        listOf(220f, 420f).forEach { capH ->
            val (nx, ny) = com.example.model.reanchorFloatingCapsuleNorm(
                anchorLeft, anchorTop, stageW, stageH, 48f, capH, margin
            )
            val c = com.example.model.clampFloatingCapsulePx(nx, ny, stageW, stageH, 48f, capH, margin)
            org.junit.Assert.assertEquals(anchorLeft, c.leftPx, 0.5f)
            org.junit.Assert.assertEquals(anchorTop, c.topPx, 0.5f)
        }
    }

    @Test
    fun highlighterFamilies_mapToFreehandOnly() {
        org.junit.Assert.assertEquals(
            com.example.model.HighlightKind.FREEHAND,
            com.example.model.PenFamily.HIGHLIGHTER_STRAIGHT.mappedHighlightKind()
        )
        org.junit.Assert.assertEquals(
            com.example.model.HighlightKind.FREEHAND,
            com.example.model.PenFamily.HIGHLIGHTER_ROUND.mappedHighlightKind()
        )
    }

    // [DEPRECATED 2026-12-15] Reason: Part A replaced non-uniform reach scaling (PEN_ICON_UNSELECTED_REACH_SCALE_X / PEN_ICON_UNSELECTED_SCALE_Y) with 28dp vector art inside 44dp hit targets, 6dp slide, and uniform 1.0->1.06 scaling. Restore if: non-uniform nib scaling returns.
    // @Test
    // fun penIconReachRule_unselectedStaysWithinHalfAndSelectedCrossesIt() { ... }
    @Test
    fun penIconUniformSelectionMotion_usesSlideAndUniformScale() {
        assertEquals(28f, PEN_ICON_VISUAL_SIZE_DP, 1e-4f)
        assertEquals(44f, PEN_ICON_HIT_TARGET_DP, 1e-4f)
        assertEquals(6f, PEN_ICON_SLIDE_DP, 1e-4f)
        assertEquals(1.0f, PEN_ICON_UNSELECTED_SCALE, 1e-4f)
        assertEquals(1.06f, PEN_ICON_SELECTED_SCALE, 1e-4f)
        assertEquals(170, PEN_ICON_ANIM_MS)
        assertTrue(PEN_ICON_SELECTED_SCALE > PEN_ICON_UNSELECTED_SCALE)
    }

    @Test
    fun highlightStrokeWidth_isSharedAndClamped() {
        org.junit.Assert.assertEquals(0.015f, highlightStrokeWidthNorm(0.0001f), 1e-6f)
        org.junit.Assert.assertEquals(0.055f, highlightStrokeWidthNorm(1f), 1e-6f)
        org.junit.Assert.assertEquals(0.036f, highlightStrokeWidthNorm(0.008f), 1e-6f)
    }

    @Test
    fun glowTrailAlpha_fadesLinearlyAfterHoldWithoutStepping() {
        val tLast = 1_000L
        val fadeMs = 1_000f
        val holdEndMs = (fadeMs * com.example.model.GLOW_PEN_HOLD_FRACTION).toLong() // 340ms
        val remMs = fadeMs - holdEndMs // 660ms

        assertEquals(1f, computeGlowTrailLinearAlpha(tLast, tLast + holdEndMs, fadeMs), 1e-5f)
        assertEquals(
            0.75f,
            computeGlowTrailLinearAlpha(tLast, tLast + holdEndMs + (remMs * 0.25f).toLong(), fadeMs),
            2e-3f
        )
        assertEquals(
            0.50f,
            computeGlowTrailLinearAlpha(tLast, tLast + holdEndMs + (remMs * 0.50f).toLong(), fadeMs),
            2e-3f
        )
        assertEquals(
            0.25f,
            computeGlowTrailLinearAlpha(tLast, tLast + holdEndMs + (remMs * 0.75f).toLong(), fadeMs),
            2e-3f
        )
        assertEquals(0f, computeGlowTrailLinearAlpha(tLast, tLast + 1_000L, fadeMs), 1e-5f)
    }

    @Test
    fun glowTrailTailAnchor_translatesLinearlyWithoutPopping() {
        val t0 = 1_000L
        val fadeMs = 1_500L
        val trail = PdfGlowTrailStroke(
            id = "glow_linear",
            colorHex = "#FF2D55",
            strokeWidthNorm = 0.005f,
            points = listOf(
                PdfGlowTrailPoint(0.2f, 0.2f, t0),
                PdfGlowTrailPoint(0.6f, 0.6f, t0 + 800L)
            )
        )

        // At t0 + fadeMs + 400ms (halfway through [t0..t0+800] expiration span), p0 is tailAnchor
        val pruned = pruneExpiredGlowTrails(listOf(trail), nowMs = t0 + fadeMs + 400L, fadeMs = fadeMs)
        assertEquals(1, pruned.size)
        assertEquals(1, pruned.first().points.size)
        val translated = resolveTranslatedGlowPoints(pruned.first(), nowMs = t0 + fadeMs + 400L, fadeMs = fadeMs.toFloat())
        assertEquals(2, translated.size)
        assertEquals(0.4f, translated.first().x, 1e-4f)
        assertEquals(0.4f, translated.first().y, 1e-4f)
        assertEquals(0.6f, translated.last().x, 1e-4f)
        assertEquals(0.6f, translated.last().y, 1e-4f)
    }
}
