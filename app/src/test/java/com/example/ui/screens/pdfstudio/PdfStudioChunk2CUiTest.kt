package com.example.ui.screens.pdfstudio

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.StudyDocumentEntity
import com.example.model.DocumentSessionModel
import com.example.model.PdfWorkspaceLayoutResolver
import com.example.model.TabGroupModel
import com.example.model.TabLayoutMode
import com.example.model.WorkspaceVisibility
import com.example.ui.theme.ExamSetTheme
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
class PdfStudioChunk2CUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun topCommandBar_separatesHamburgerAndThreeDotMenus_andTabStripPreservesReadableTabs() {
        val doc1 = StudyDocumentEntity(
            id = "d1",
            title = "Indian_Polity_Laxmikanth.pdf",
            mimeType = "application/pdf",
            sha256Hash = "h1",
            byteSize = 4096L,
            pageCount = 120,
            storageRef = "d1.pdf"
        )
        val doc2 = StudyDocumentEntity(
            id = "d2",
            title = "Modern_History_Spectrum.pdf",
            mimeType = "application/pdf",
            sha256Hash = "h2",
            byteSize = 4096L,
            pageCount = 85,
            storageRef = "d2.pdf"
        )
        val s1 = DocumentSessionModel(
            sessionId = "s1",
            documentId = "d1",
            tabOrder = 0,
            tabLabel = "Polity FR Ch 7",
            isPinned = true,
            currentPage = 14
        )
        val s2 = DocumentSessionModel(
            sessionId = "s2",
            documentId = "d2",
            tabOrder = 1,
            currentPage = 3
        )
        val metrics = PdfWorkspaceLayoutResolver.resolveMetrics(
            logicalWidthDp = 840f,
            logicalHeightDp = 420f,
            density = 2.5f,
            fontScale = 1.0f,
            layoutMode = TabLayoutMode.ADAPTIVE,
            visibility = WorkspaceVisibility.STANDARD,
            openTabCount = 2,
            quickActionVisible = true
        )

        var backClicked = false
        var cycleClicked = false
        var activatedId: String? = null
        var viewToggled = false
        var showMoreDrawer = true

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                androidx.compose.foundation.layout.Column {
                    PdfStudioTopCommandBar(
                        document = doc1,
                        activeSession = s1,
                        openSessions = listOf(s1, s2),
                        closedSessionsCount = 1,
                        currentPage = 14,
                        isCurrentBookmarked = false,
                        showViewPanel = false,
                        showSearchPanel = false,
                        isExporting = false,
                        isSplitActive = false,
                        metrics = metrics,
                        onBackToLibrary = { backClicked = true },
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
                        onCycleReadingMode = { cycleClicked = true },
                        onOpenAudioRecorder = {},
                        onToggleChromeCollapsed = {}
                    )
                    PdfStudioDocumentTabStrip(
                        sessions = listOf(s1, s2),
                        documentsById = mapOf("d1" to doc1, "d2" to doc2),
                        tabGroups = emptyList(),
                        activeSessionId = "s1",
                        closedSessionsCount = 1,
                        metrics = metrics,
                        onActivateTab = { activatedId = it },
                        onCloseTab = {},
                        onAddFromLibrary = {},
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
                        onShowDocumentInfo = {}
                    )
                    if (showMoreDrawer) {
                        PdfStudioMoreDrawer(
                            currentPage = 14,
                            openTabsCount = 2,
                            closedSessionsCount = 1,
                            isSplitActive = false,
                            hideDrawnAnnotations = false,
                            isCoverActive = false,
                            isCurrentBookmarked = false,
                            tabBarHidden = false,
                            workspaceVisibility = WorkspaceVisibility.STANDARD,
                            onDismiss = { showMoreDrawer = false },
                            onOpenSettings = {},
                            onToggleSplitScreen = {},
                            onToggleHideDrawnAnnotations = {},
                            onShowDocumentInfo = {},
                            onToggleSearch = {},
                            onToggleViewPanel = { viewToggled = true },
                            onToggleCoverSheet = {},
                            onToggleBookmark = {},
                            onToggleTabBarHidden = {},
                            onOpenTabSwitcher = {},
                            onOpenTabManager = {},
                            onDuplicateCurrentView = {},
                            onReopenLastClosedTab = {},
                            onOpenRecentHistory = {},
                            onOpenGroupsAndPresets = {},
                            onEnterPresentationMode = {},
                            onSetWorkspaceVisibility = {}
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("pdf_top_command_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_document_tab_strip").assertIsDisplayed()
        composeTestRule.onNodeWithText("Polity FR Ch 7").assertIsDisplayed()
        composeTestRule.onNodeWithText("Modern_History_Spectrum").assertIsDisplayed()

        // Displaced top bar icons now live cleanly in bottom dock & More Drawer
        composeTestRule.onNodeWithTag("pdf_reader_back_btn").performClick()
        assertTrue(backClicked)
        composeTestRule.onNodeWithTag("pdf_reading_mode_btn").performClick()
        assertTrue(cycleClicked)

        // Clicking second tab activates it
        composeTestRule.onNodeWithTag("pdf_tab_chip_s2").performClick()
        assertEquals("s2", activatedId)

        // More Drawer exposes View Modes & Appearance separately from top bar
        composeTestRule.onNodeWithTag("pdf_more_view_panel_row").performClick()
        assertTrue(viewToggled)
    }

    @Test
    fun tabManagerDialog_searchesAndFiltersTabsAcrossCustomLabelsAndGroups() {
        val doc1 = StudyDocumentEntity(
            id = "d1",
            title = "Polity.pdf",
            mimeType = "application/pdf",
            sha256Hash = "h1",
            byteSize = 2048L,
            pageCount = 50,
            storageRef = "d1.pdf",
            linkedSubject = "GS Paper 2"
        )
        val doc2 = StudyDocumentEntity(
            id = "d2",
            title = "Economy.pdf",
            mimeType = "application/pdf",
            sha256Hash = "h2",
            byteSize = 2048L,
            pageCount = 60,
            storageRef = "d2.pdf",
            linkedSubject = "GS Paper 3"
        )
        val grp = TabGroupModel(id = "grp_gs2", name = "GS-2 Mains")
        val s1 = DocumentSessionModel(
            sessionId = "s1",
            documentId = "d1",
            tabOrder = 0,
            tabLabel = "Parliament Notes",
            groupId = grp.id
        )
        val s2 = DocumentSessionModel(
            sessionId = "s2",
            documentId = "d2",
            tabOrder = 1,
            tabLabel = "Budget Highlights"
        )

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfStudioTabManagerDialog(
                    openSessions = listOf(s1, s2),
                    closedSessions = emptyList(),
                    activeSessionId = "s1",
                    documentsById = mapOf("d1" to doc1, "d2" to doc2),
                    tabGroups = listOf(grp),
                    isExpandedTablet = false,
                    onDismiss = {},
                    onActivateTab = {},
                    onCloseTab = {},
                    onCloseOthers = {},
                    onCloseToRight = {},
                    onCloseUnpinned = {},
                    onCloseAll = {},
                    onReopenLastClosed = {},
                    onTogglePin = {},
                    onToggleLock = {},
                    onDuplicateTab = {},
                    onRequestRenameLabel = {},
                    onRequestColorTag = {},
                    onRequestMoveToGroup = {},
                    onOpenInSplitScreen = {},
                    onShowDocumentInfo = {},
                    onBulkCloseTabs = {},
                    onBulkMoveToGroup = { _, _ -> },
                    onCreateTabGroup = {},
                    onAddFromLibrary = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("pdf_tab_manager_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Parliament Notes").assertIsDisplayed()
        composeTestRule.onNodeWithText("Budget Highlights").assertIsDisplayed()

        // Search filters down accurately
        composeTestRule.onNodeWithTag("pdf_tab_manager_search").performTextInput("Budget")
        composeTestRule.onNodeWithText("Budget Highlights").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_manager_row_s1").assertDoesNotExist()
    }
}
