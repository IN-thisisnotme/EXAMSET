package com.example.ui.screens.pdfstudio

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.example.data.StudyDocumentEntity
import com.example.ui.theme.ExamSetTheme
import com.example.ui.theme.PdfReaderCharcoalTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class PdfStudioChunk4B2cInspectorSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var closeClicks = 0

    private val swipes = mutableListOf<Boolean>()

    private fun setInspector(asBottomSheet: Boolean, peek: Boolean = false, trackSwipes: Boolean = false) {
        val doc = StudyDocumentEntity(
            id = "d_sheet",
            title = "Polity.pdf",
            mimeType = "application/pdf",
            sha256Hash = "hash_sheet",
            byteSize = 4096L,
            pageCount = 42,
            storageRef = "d_sheet.pdf"
        )
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    PdfStudioNavDrawerContent(
                        document = doc,
                        currentPage = 0,
                        embeddedOutlines = emptyList(),
                        customOutlines = emptyList(),
                        namedBookmarks = emptyList(),
                        hierarchicalBookmarks = emptyList(),
                        readingHistory = emptyList(),
                        annotationsByPage = emptyMap(),
                        loadThumbnail = { _, _ -> null },
                        onJumpToPage = {},
                        onAddCustomOutline = { _, _, _, _ -> },
                        onRenameCustomOutline = { _, _ -> },
                        onDeleteCustomOutline = {},
                        onRemoveBookmark = {},
                        onCreateHierarchicalBookmark = { _, _ -> },
                        onEditHierarchicalBookmark = {},
                        onDeleteHierarchicalBookmark = { _, _ -> },
                        onExportBookmarksJson = {},
                        onExportBookmarksMarkdown = {},
                        onOpenBookmarkImport = {},
                        onClearHistory = {},
                        onOpenSearch = {},
                        onCloseDrawer = { closeClicks++ },
                        asBottomSheet = asBottomSheet,
                        peek = peek,
                        onSheetSwipe = if (trackSwipes) { up -> swipes.add(up) } else null
                    )
                }
            }
        }
    }

    @Test
    fun bottomSheet_showsGrabberAndFooterOnEveryTab() {
        setInspector(asBottomSheet = true)
        composeTestRule.onNodeWithTag("pdf_inspector_sheet_grabber").assertIsDisplayed()

        listOf("SEARCH", "PAGES", "OUTLINE", "BOOKMARKS", "NOTES").forEach { tab ->
            composeTestRule.onNodeWithTag("pdf_nav_tab_$tab").performClick()
            composeTestRule.onNodeWithTag("pdf_nav_tab_$tab").assertIsSelected()
            composeTestRule.onNodeWithTag("pdf_drawer_close_footer_btn").assertIsDisplayed()
        }

        composeTestRule.onNodeWithTag("pdf_drawer_close_footer_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, closeClicks)
    }

    @Test
    fun bottomSheet_swipeDownOnHeaderCloses() {
        setInspector(asBottomSheet = true)
        composeTestRule.onNodeWithTag("pdf_inspector_sheet_drag_area").performTouchInput {
            swipeDown(startY = top + 1f, endY = bottom + 300f)
        }
        composeTestRule.waitForIdle()
        assertEquals(1, closeClicks)
    }

    @Test
    fun sidebar_hasNoGrabberOrFooter() {
        setInspector(asBottomSheet = false)
        composeTestRule.onNodeWithTag("pdf_inspector_sheet_grabber").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_drawer_close_footer_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_drawer_close_btn").assertIsDisplayed()
    }

    @Test
    fun peek_keepsHeaderAndHidesTabsAndFooter() {
        setInspector(asBottomSheet = true, peek = true)
        composeTestRule.onNodeWithTag("pdf_inspector_sheet_grabber").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_nav_tab_PAGES").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_drawer_close_footer_btn").assertDoesNotExist()
    }

    @Test
    fun swipeIsReportedInsteadOfClosingWhenSheetHasHeights() {
        setInspector(asBottomSheet = true, trackSwipes = true)
        composeTestRule.onNodeWithTag("pdf_inspector_sheet_drag_area").performTouchInput {
            swipeDown(startY = top + 1f, endY = bottom + 300f)
        }
        composeTestRule.waitForIdle()
        assertEquals(listOf(false), swipes)
        assertEquals(0, closeClicks)
    }
}
