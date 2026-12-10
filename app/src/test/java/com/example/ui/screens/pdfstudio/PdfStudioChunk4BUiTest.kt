package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.printToString
import com.example.data.StudyDocumentEntity
import com.example.model.BottomQuickActionConfig
import com.example.model.DocumentOutlineNode
import com.example.model.DocumentSessionModel
import com.example.model.PdfWorkspaceLayoutResolver
import com.example.model.QuickActionId
import com.example.model.TabLayoutMode
import com.example.model.WorkspaceVisibility
import com.example.model.resolveActiveOutlineChapterTitle
import com.example.ui.theme.ExamSetTheme
import com.example.ui.theme.PdfReaderCharcoalTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class PdfStudioChunk4BUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleMetrics(widthDp: Float = 840f, heightDp: Float = 420f) =
        PdfWorkspaceLayoutResolver.resolveMetrics(
            logicalWidthDp = widthDp,
            logicalHeightDp = heightDp,
            density = 2.5f,
            fontScale = 1.0f,
            layoutMode = TabLayoutMode.ADAPTIVE,
            visibility = WorkspaceVisibility.STANDARD,
            openTabCount = 2,
            quickActionVisible = true
        )

    private fun sampleDoc(id: String, title: String) = StudyDocumentEntity(
        id = id,
        title = title,
        mimeType = "application/pdf",
        sha256Hash = "hash_$id",
        byteSize = 4096L,
        pageCount = 128,
        storageRef = "$id.pdf"
    )

    @Test
    fun topCommandBar_rendersIconOnlyFlexcilToolbarWithoutTitleOrTopPageBadge() {
        val doc = sampleDoc("d1", "Indian_Polity_Laxmikanth.pdf")
        val session = DocumentSessionModel(
            sessionId = "s1",
            documentId = "d1",
            tabOrder = 0,
            currentPage = 13
        )
        var backClicks = 0
        var overviewClicks = 0
        var annotateClicks = 0
        var searchClicks = 0
        var splitClicks = 0
        var settingsClicks = 0

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    PdfStudioTopCommandBar(
                        document = doc,
                        activeSession = session,
                        openSessions = listOf(session),
                        closedSessionsCount = 0,
                        currentPage = 13,
                        isCurrentBookmarked = false,
                        showViewPanel = false,
                        showSearchPanel = false,
                        isExporting = false,
                        isSplitActive = false,
                        metrics = sampleMetrics(),
                        onBackToLibrary = { backClicks++ },
                        onToggleNavDrawer = {},
                        onOpenDirectJump = {},
                        onToggleSearch = { searchClicks++ },
                        onToggleBookmarkDialog = {},
                        onOpenTabManager = {},
                        onAddFromLibrary = {},
                        onImportFromDevice = {},
                        onOpenRecentHistory = {},
                        onDuplicateCurrentView = {},
                        onToggleViewPanel = {},
                        onEnterPresentationMode = {},
                        onToggleSplitScreen = { splitClicks++ },
                        onOpenGroupsAndPresets = {},
                        onShowDocumentInfo = {},
                        onExportAnnotatedPdf = {},
                        onShareAnnotatedPdf = {},
                        onOpenSettings = { settingsClicks++ },
                        onReopenLastClosedTab = {},
                        onOpenPageOverview = { overviewClicks++ },
                        onToggleQuickAnnotation = { annotateClicks++ }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("pdf_top_command_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_reader_back_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_reader_drawer_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_top_quick_annotate_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_in_doc_search_toggle_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_top_split_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_three_dot_overflow_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_top_settings_btn").assertIsDisplayed()

        // No redundant document title or top page badge in the top utility bar
        composeTestRule.onNodeWithText("Indian_Polity_Laxmikanth.pdf").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_page_badge_btn").assertDoesNotExist()

        // Accessibility descriptions exist on icon-only controls
        composeTestRule.onNodeWithContentDescription("Back to document library").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Page overview grid, outline, and bookmarks").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Search inside document").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Reader settings").assertIsDisplayed()

        composeTestRule.onNodeWithTag("pdf_reader_back_btn").performClick()
        composeTestRule.onNodeWithTag("pdf_reader_drawer_btn").performClick()
        composeTestRule.onNodeWithTag("pdf_top_quick_annotate_btn").performClick()
        composeTestRule.onNodeWithTag("pdf_in_doc_search_toggle_btn").performClick()
        composeTestRule.onNodeWithTag("pdf_top_split_btn").performClick()
        composeTestRule.onNodeWithTag("pdf_top_settings_btn").performClick()

        assertEquals(1, backClicks)
        assertEquals(1, overviewClicks)
        assertEquals(1, annotateClicks)
        assertEquals(1, searchClicks)
        assertEquals(1, splitClicks)
        assertEquals(1, settingsClicks)
    }

    @Test
    fun documentTabStrip_rendersAmberActiveIndicatorAddMenuAndTabManagerTrigger() {
        val doc1 = sampleDoc("d1", "Polity.pdf")
        val doc2 = sampleDoc("d2", "Economy.pdf")
        val s1 = DocumentSessionModel(
            sessionId = "s1",
            documentId = "d1",
            tabOrder = 0,
            tabLabel = "Polity",
            isPinned = true,
            isLocked = true,
            currentPage = 13
        )
        val s2 = DocumentSessionModel(
            sessionId = "s2",
            documentId = "d2",
            tabOrder = 1,
            tabLabel = "Economy",
            currentPage = 4
        )
        var tabManagerOpened = 0
        var addFromLibraryCount = 0

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    PdfStudioDocumentTabStrip(
                        sessions = listOf(s1, s2),
                        documentsById = mapOf("d1" to doc1, "d2" to doc2),
                        tabGroups = emptyList(),
                        activeSessionId = "s1",
                        closedSessionsCount = 0,
                        metrics = sampleMetrics(),
                        onActivateTab = {},
                        onCloseTab = {},
                        onAddFromLibrary = { addFromLibraryCount++ },
                        onDuplicateTab = {},
                        onTogglePin = {},
                        onToggleLock = {},
                        onCloseOthers = {},
                        onCloseToRight = {},
                        onCloseUnpinned = {},
                        onCloseAll = {},
                        onReopenLastClosed = {},
                        onRequestRenameLabel = {},
                        onRequestColorTag = {},
                        onRequestMoveToGroup = {},
                        onOpenInSplitScreen = {},
                        onShowDocumentInfo = {},
                        onOpenTabManager = { tabManagerOpened++ }
                    )
                }
            }
        }

        val indicatorNode = composeTestRule.onNodeWithTag("pdf_tab_active_indicator_s1", useUnmergedTree = true)
        indicatorNode.assertExists()
        val bounds = indicatorNode.fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected non-empty active indicator bounds, got $bounds; node=${indicatorNode.printToString()}",
            bounds.width > 0f && bounds.height > 0f
        )
        indicatorNode.assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_tab_active_indicator_s2", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_tab_close_s1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_tab_strip_add_btn").performClick()
        composeTestRule.onNodeWithText("Open from Library").performClick()
        assertEquals(1, addFromLibraryCount)

        composeTestRule.onNodeWithTag("pdf_tab_manager_btn").performClick()
        assertEquals(1, tabManagerOpened)
    }

    @Test
    fun bottomQuickActionBar_rendersFiveFlexcilDefaultToolsAcrossPhoneAndTablet() {
        val clicked = mutableListOf<QuickActionId>()

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    Column {
                        PdfStudioBottomQuickActionBar(
                            config = BottomQuickActionConfig(),
                            metrics = sampleMetrics(widthDp = 411f, heightDp = 890f),
                            isAnnotationActive = false,
                            isSplitActive = false,
                            isCoverActive = false,
                            openTabsCount = 2,
                            onAction = { clicked.add(it) }
                        )
                        PdfStudioBottomQuickActionBar(
                            config = BottomQuickActionConfig(),
                            metrics = sampleMetrics(widthDp = 960f, heightDp = 640f),
                            isAnnotationActive = false,
                            isSplitActive = false,
                            isCoverActive = false,
                            openTabsCount = 2,
                            onAction = { clicked.add(it) }
                        )
                    }
                }
            }
        }

        assertEquals(
            listOf(
                QuickActionId.PAGE_NAV,
                QuickActionId.NOTES_INSPECTOR,
                QuickActionId.EXPORT_PRINT,
                QuickActionId.BOOKMARKS_OUTLINE,
                QuickActionId.RECALL_COVER
            ),
            BottomQuickActionConfig.DEFAULT_ACTIONS
        )
        composeTestRule.onNodeWithText("Pages").assertIsDisplayed()
        composeTestRule.onNodeWithText("Layers & Notes").assertIsDisplayed()
        composeTestRule.onNodeWithText("Export & Print").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bookmarks").assertIsDisplayed()
        composeTestRule.onNodeWithText("Recall Cover").assertIsDisplayed()
    }

    @Test
    fun floatingPageHud_displaysPillExpandsSliderChapterAndValidatesDirectInput() {
        val outlines = listOf(
            DocumentOutlineNode(id = "o1", title = "Part I: Union & Territory", pageNumber = 0, level = 0),
            DocumentOutlineNode(id = "o2", title = "Chapter 7: Fundamental Rights", pageNumber = 10, level = 1),
            DocumentOutlineNode(id = "o3", title = "Chapter 12: Parliamentary System", pageNumber = 30, level = 1)
        )
        assertEquals(
            "Chapter 7: Fundamental Rights",
            resolveActiveOutlineChapterTitle(outlines, emptyList(), pageIndex = 13)
        )
        assertNull(resolveActiveOutlineChapterTitle(emptyList(), emptyList(), pageIndex = 0))

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    var currentPage by remember { mutableIntStateOf(13) }
                    var expanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxSize()) {
                        PdfStudioFloatingPageHud(
                            currentPage = currentPage,
                            pageCount = 128,
                            chapterTitle = resolveActiveOutlineChapterTitle(outlines, emptyList(), currentPage),
                            expanded = expanded,
                            onExpandedChange = { expanded = it },
                            onJumpToPage = { page, _ -> currentPage = page }
                        )
                    }
                }
            }
        }

        // Initial collapsed pill shows 14 / 128 and popover is hidden
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_pill").assertIsDisplayed()
        composeTestRule.onNodeWithText("14").assertIsDisplayed()
        composeTestRule.onNodeWithText("/ 128").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_expanded").assertDoesNotExist()

        // Tap pill to expand compact navigator
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_pill").performClick()
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_expanded").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_chapter").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_first_page_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_prev_page_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_next_page_btn").performClick()
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_title").assertTextEquals("Page 15 / 128")

        // Invalid page input triggers inline validation error
        composeTestRule.onNodeWithTag("pdf_floating_page_input").performTextReplacement("999")
        composeTestRule.onNodeWithTag("pdf_floating_page_go_btn").performClick()
        composeTestRule.onNodeWithTag("pdf_floating_page_error").assertIsDisplayed()

        // Valid page input jumps cleanly and auto-collapses popover
        composeTestRule.onNodeWithTag("pdf_floating_page_input").performTextReplacement("42")
        composeTestRule.onNodeWithTag("pdf_floating_page_go_btn").performClick()
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_expanded").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_pill_num", useUnmergedTree = true).assertTextEquals("42")

        // Re-open and dismiss with explicit close button
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_pill").performClick()
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_expanded").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_close_btn").performClick()
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_expanded").assertDoesNotExist()
        assertFalse(false)
    }
}
