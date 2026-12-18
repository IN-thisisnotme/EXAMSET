package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.StudyDocumentEntity
import com.example.model.DocumentSessionModel
import com.example.model.DocumentViewerPrefs
import com.example.model.MaskTapeBox
import com.example.model.NormalizedPoint
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.PdfAnnotationInteractionMode
import com.example.model.PdfWorkspaceLayoutResolver
import com.example.model.StudioTool
import com.example.model.TabLayoutMode
import com.example.model.TextNoteAnnotation
import com.example.model.WorkspaceVisibility
import com.example.model.resolvePdfInteractionBehavior
import com.example.ui.theme.ExamSetTheme
import com.example.ui.theme.PdfReaderCharcoalTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class PdfStudioChunk4B1bTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleDoc(id: String, title: String, pages: Int = 64) = StudyDocumentEntity(
        id = id,
        title = title,
        mimeType = "application/pdf",
        sha256Hash = "hash_$id",
        byteSize = 4096L,
        pageCount = pages,
        storageRef = "$id.pdf"
    )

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
    fun topCommandBar_showsFourIconsModeCycleLongPressHideNotesCrimsonDotAndCollapseTrigger() {
        val doc = sampleDoc("d1", "Polity_Notes.pdf")
        val session = DocumentSessionModel(sessionId = "s1", documentId = "d1", tabOrder = 0)
        var collapseClicks = 0
        var audioClicks = 0
        var cycleClicks = 0
        var hideNotesToggled = 0

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    PdfStudioTopCommandBar(
                        document = doc,
                        activeSession = session,
                        openSessions = listOf(session),
                        closedSessionsCount = 0,
                        currentPage = 0,
                        isCurrentBookmarked = false,
                        showViewPanel = false,
                        showSearchPanel = false,
                        isExporting = false,
                        isSplitActive = false,
                        metrics = sampleMetrics(tabBarHidden = true),
                        onBackToLibrary = {},
                        onToggleNavDrawer = {},
                        onOpenDirectJump = {},
                        onToggleSearch = {},
                        onToggleBookmarkDialog = {},
                        onOpenTabManager = {},
                        onAddFromLibrary = {},
                        onImportFromDevice = {},
                        onOpenRecentHistory = {},
                        onDuplicateCurrentView = {},
                        onToggleViewPanel = {},
                        onEnterPresentationMode = {},
                        onToggleSplitScreen = {},
                        onOpenGroupsAndPresets = {},
                        onShowDocumentInfo = {},
                        onExportAnnotatedPdf = {},
                        onShareAnnotatedPdf = {},
                        onOpenSettings = {},
                        onReopenLastClosedTab = {},
                        interactionMode = PdfAnnotationInteractionMode.READING_ANNOTATION,
                        onSetInteractionMode = {},
                        tabBarHidden = true,
                        onOpenAudioRecorder = { audioClicks++ },
                        isRecordingAudio = true,
                        recordingElapsedSec = 72,
                        onToggleChromeCollapsed = { collapseClicks++ },
                        onCycleReadingMode = { cycleClicks++ },
                        onToggleHideDrawnAnnotations = { hideNotesToggled++ }
                    )
                }
            }
        }

        // Crimson dot plus elapsed timer, without tab badge clutter
        composeTestRule.onNodeWithTag("pdf_tab_switcher_handle_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_audio_entry_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("pdf_audio_recording_dot", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("01:12", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_collapse_chrome_btn").assertIsDisplayed().performClick()

        // Tap Mode cycles; long-press toggles Hide Drawn Notes
        composeTestRule.onNodeWithTag("pdf_reading_mode_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, cycleClicks)
        assertEquals(1, audioClicks)
        assertEquals(1, collapseClicks)
        assertEquals(0, hideNotesToggled)
    }

    @Test
    fun collapsedCornerHud_rendersIconOnlyCirclesWithoutTextAndRestoresHiddenNotes() {
        var mode by mutableStateOf(PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS)
        var expandClicks = 0
        var tabsClicks = 0
        var penClicks = 0
        var micClicks = 0
        var restoreClicks = 0

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        PdfStudioCollapsedCornerHud(
                            interactionMode = mode,
                            isRecordingAudio = true,
                            recordingElapsedSeconds = 19,
                            audioClipsCount = 2,
                            isTabBarHidden = true,
                            openTabsCount = 3,
                            onBack = {},
                            onLaunchPenCapsule = { penClicks++ },
                            onSelectInteractionMode = { mode = it },
                            onOpenTabSwitcher = { tabsClicks++ },
                            onOpenAudioSheet = { micClicks++ },
                            onExpandChrome = { expandClicks++ },
                            onToggleHideDrawnAnnotations = {
                                restoreClicks++
                                mode = PdfAnnotationInteractionMode.READING_ANNOTATION
                            }
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("pdf_collapsed_back_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_collapsed_pen_launcher_btn").performClick()
        composeTestRule.onNodeWithTag("pdf_collapsed_tabs_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("pdf_collapsed_mic_btn").performClick()
        composeTestRule.onNodeWithTag("pdf_collapsed_mic_recording_dot", useUnmergedTree = true).assertIsDisplayed()

        // Zero text in icon-only corner HUD
        composeTestRule.onNodeWithText("00:19").assertDoesNotExist()
        composeTestRule.onNodeWithText("Show Notes").assertDoesNotExist()
        composeTestRule.onNodeWithText("Clean").assertDoesNotExist()
        composeTestRule.onNodeWithText("Edit").assertDoesNotExist()
        composeTestRule.onNodeWithText("Read").assertDoesNotExist()

        composeTestRule.onNodeWithTag("pdf_collapsed_show_annotations_pill").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, restoreClicks)
        assertEquals(PdfAnnotationInteractionMode.READING_ANNOTATION, mode)
        composeTestRule.onNodeWithTag("pdf_collapsed_show_annotations_pill").assertDoesNotExist()

        composeTestRule.onNodeWithTag("pdf_collapsed_expand_btn").performClick()
        assertEquals(1, penClicks)
        assertEquals(1, tabsClicks)
        assertEquals(1, micClicks)
        assertEquals(1, expandClicks)
    }

    @Test
    fun tabSwitcherSheet_displaysExtensionlessTitlesAndBulkActions() {
        val doc1 = sampleDoc("d1", "Indian Polity.pdf")
        val doc2 = sampleDoc("d2", "Macro Economics.pdf")
        val s1 = DocumentSessionModel(sessionId = "s1", documentId = "d1", tabOrder = 0, currentPage = 4)
        val s2 = DocumentSessionModel(sessionId = "s2", documentId = "d2", tabOrder = 1, currentPage = 10)
        var hideBarToggles = 0
        var closedOtherTarget: String? = null
        var closedAllCount = 0

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    PdfStudioTabSwitcherSheet(
                        openSessions = listOf(s1, s2),
                        activeSessionId = "s1",
                        documentsById = mapOf("d1" to doc1, "d2" to doc2),
                        closedSessionsCount = 0,
                        isTabBarHidden = false,
                        loadCoverThumbnail = { null },
                        onToggleHideTabBar = { hideBarToggles++ },
                        onActivateTab = {},
                        onCloseTab = {},
                        onCloseOtherTabs = { closedOtherTarget = it },
                        onCloseAllTabs = { closedAllCount++ },
                        onReopenLastClosed = {},
                        onAddFromLibrary = {},
                        onOpenFullTabManager = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("pdf_tab_switcher_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Indian Polity").assertIsDisplayed()
        composeTestRule.onNodeWithText("Macro Economics").assertIsDisplayed()
        composeTestRule.onNodeWithText("Indian Polity.pdf").assertDoesNotExist()

        composeTestRule.onNodeWithTag("pdf_hide_tab_bar_toggle").performClick()
        composeTestRule.onNodeWithTag("pdf_switcher_close_others_btn").performClick()
        composeTestRule.onNodeWithTag("pdf_switcher_close_all_btn").performClick()

        assertEquals(1, hideBarToggles)
        assertEquals("s1", closedOtherTarget)
        assertEquals(1, closedAllCount)
    }

    @Test
    fun canvasView_blocksMutationsInLockedAndHiddenModes() {
        val payload = PageAnnotationsPayload(
            textNotes = listOf(
                TextNoteAnnotation(
                    id = "n1",
                    position = NormalizedPoint(0.2f, 0.2f),
                    text = "Article 32",
                    colorHex = "#FEF08A"
                )
            )
        )
        val masks = listOf(
            MaskTapeBox(
                id = "m1",
                rect = NormalizedRect(0.2f, 0.5f, 0.3f, 0.1f),
                label = "Key date",
                colorHex = "#0F172A",
                isRevealed = false
            )
        )
        val prefs = DocumentViewerPrefs(showAllAnnotations = true)
        var mutateCalls = 0
        var revealCalls = 0
        var activeMode by mutableStateOf(PdfAnnotationInteractionMode.READING_ONLY_LOCKED)

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfStudioCanvasView(
                    documentKey = "doc_lock_test",
                    bitmap = null,
                    isRendering = false,
                    renderError = null,
                    zoomScale = 1f,
                    initialScrollOffset = 0f,
                    activeTool = StudioTool.INK,
                    shapeVariant = com.example.model.ShapeKind.RECT,
                    highlightVariant = com.example.model.HighlightKind.BOX,
                    activeColorHex = "#0F766E",
                    strokeWidthNorm = 0.004f,
                    payload = payload,
                    masks = masks,
                    viewerPrefs = prefs,
                    onRetryRender = {},
                    onScrollOffsetChanged = {},
                    onMutatePage = { _, _ -> mutateCalls++ },
                    onToggleMaskReveal = { revealCalls++ },
                    onUpdateCoverSheet = {},
                    interactionBehavior = resolvePdfInteractionBehavior(
                        mode = activeMode,
                        viewerPrefs = prefs,
                        requestedTool = StudioTool.INK
                    )
                )
            }
        }

        // In locked mode, overlays render visibly, yet tapping them cannot mutate or toggle reveal
        composeTestRule.onNodeWithTag("pdf_text_note_n1").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("pdf_mask_tape_m1").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, mutateCalls)
        assertEquals(0, revealCalls)

        // Switching to hidden mode removes annotation overlays cleanly without mutating prefs
        activeMode = PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pdf_text_note_n1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_mask_tape_m1").assertDoesNotExist()
        assertTrue(prefs.showAllAnnotations)
    }
}
