package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppFontScaleMode
import com.example.data.StudyDocumentEntity
import com.example.model.ContinuousVisibleItemGeometry
import com.example.model.WorkspaceVisibility
import com.example.model.clampPageAndScrollOffset
import com.example.model.resolveDominantContinuousPage
import com.example.ui.theme.ExamSetTheme
import com.example.ui.theme.PdfReaderCharcoalTheme
import com.example.ui.theme.resolveTypography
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
class PdfStudioChunk4B1aTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleDoc(id: String, title: String, pages: Int = 128) = StudyDocumentEntity(
        id = id,
        title = title,
        mimeType = "application/pdf",
        sha256Hash = "hash_$id",
        byteSize = 4096L,
        pageCount = pages,
        storageRef = "$id.pdf"
    )

    @Test
    fun clampPageAndScrollOffset_clampsOutOfRangeAndNegativeValues() {
        assertEquals(0 to 0f, clampPageAndScrollOffset(page = -4, scrollOffset = -20f, pageCount = 20))
        assertEquals(19 to 140f, clampPageAndScrollOffset(page = 999, scrollOffset = 140f, pageCount = 20))
        assertEquals(0 to 0f, clampPageAndScrollOffset(page = 3, scrollOffset = Float.NaN, pageCount = 0))
        assertEquals(0 to 0f, clampPageAndScrollOffset(page = 2, scrollOffset = Float.POSITIVE_INFINITY, pageCount = 1))
    }

    @Test
    fun resolveDominantContinuousPage_appliesHysteresisWithoutBoundaryFlicker() {
        val nearBoundaryItems = listOf(
            ContinuousVisibleItemGeometry(pageIndex = 4, offsetPx = -500, sizePx = 1000), // 0..500 visible (0.50)
            ContinuousVisibleItemGeometry(pageIndex = 5, offsetPx = 500, sizePx = 1000)   // 500..1000 visible (0.50)
        )
        // Small lead / exact tie keeps currentPage = 4 cleanly
        assertEquals(
            4,
            resolveDominantContinuousPage(
                visibleItems = nearBoundaryItems,
                viewportStartPx = 20,
                viewportEndPx = 1020,
                currentPage = 4
            )
        )

        // Slight lead (54% vs 46%, delta = 0.08 boundary, < 0.08 keeps 4)
        assertEquals(
            4,
            resolveDominantContinuousPage(
                visibleItems = listOf(
                    ContinuousVisibleItemGeometry(pageIndex = 4, offsetPx = -530, sizePx = 1000),
                    ContinuousVisibleItemGeometry(pageIndex = 5, offsetPx = 470, sizePx = 1000)
                ),
                viewportStartPx = 0,
                viewportEndPx = 1000,
                currentPage = 4
            )
        )

        // Meaningful lead (70% vs 30%) switches cleanly to page 5
        assertEquals(
            5,
            resolveDominantContinuousPage(
                visibleItems = listOf(
                    ContinuousVisibleItemGeometry(pageIndex = 4, offsetPx = -700, sizePx = 1000),
                    ContinuousVisibleItemGeometry(pageIndex = 5, offsetPx = 300, sizePx = 1000)
                ),
                viewportStartPx = 0,
                viewportEndPx = 1000,
                currentPage = 4
            )
        )
    }

    @Test
    fun floatingPageHud_autoFadesWhenPillVisibleFalseAndUses48dpAccessibleHitArea() {
        var pillVisibleState by mutableStateOf(false)
        var expandedState by mutableStateOf(false)

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        PdfStudioFloatingPageHud(
                            currentPage = 13,
                            pageCount = 128,
                            chapterTitle = null,
                            expanded = expandedState,
                            pillVisible = pillVisibleState,
                            onExpandedChange = { expandedState = it },
                            onJumpToPage = { _, _ -> }
                        )
                    }
                }
            }
        }

        // Hidden by default when idle on open
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_pill").assertDoesNotExist()

        // Revealed on meaningful scroll / jump
        pillVisibleState = true
        composeTestRule.waitForIdle()
        val pillNode = composeTestRule.onNodeWithTag("pdf_floating_page_hud_pill")
        pillNode.assertIsDisplayed()

        val bounds = pillNode.fetchSemanticsNode().boundsInRoot
        val minTouchPx = with(composeTestRule.density) { 47.dp.toPx() }
        assertTrue(
            "Expected >= 48dp touch height on HUD pill container, got ${bounds.height}px (min=$minTouchPx)",
            bounds.height >= minTouchPx && bounds.width >= minTouchPx
        )

        // Expanding keeps HUD interactive even if pillVisible flips back to false
        pillNode.performClick()
        composeTestRule.waitForIdle()
        pillVisibleState = false
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_expanded").assertIsDisplayed()
    }

    @Test
    fun navDrawerContent_resetsTabPerSessionAndDismissesViaBackPriority() {
        val doc1 = sampleDoc("d1", "Polity.pdf")
        val doc2 = sampleDoc("d2", "Economy.pdf")
        var currentSessionKey by mutableStateOf("sess_1")
        var currentDoc by mutableStateOf(doc1)

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    PdfStudioNavDrawerContent(
                        document = currentDoc,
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
                        onCloseDrawer = {},
                        sessionKey = currentSessionKey
                    )
                }
            }
        }

        // Switch to Outline in session 1
        composeTestRule.onNodeWithTag("pdf_nav_tab_OUTLINE").performClick()
        composeTestRule.onNodeWithTag("pdf_nav_tab_OUTLINE").assertIsSelected()

        // Switching to session 2 scopes drawer state cleanly back to Pages
        currentSessionKey = "sess_2"
        currentDoc = doc2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pdf_nav_tab_PAGES").assertIsSelected()

        assertEquals(
            PdfReaderBackAction.CLOSE_DRAWER,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = true,
                isExpandedRailOpen = true,
                showSearchPanel = true,
                showViewPanel = false,
                showLayerPanel = false,
                showCoverPanel = false,
                workspaceVisibility = WorkspaceVisibility.STANDARD,
                showFloatingPageHud = true
            )
        )
        assertEquals(
            PdfReaderBackAction.CLOSE_PAGE_HUD,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = false,
                isExpandedRailOpen = false,
                showSearchPanel = true,
                showViewPanel = false,
                showLayerPanel = false,
                showCoverPanel = false,
                workspaceVisibility = WorkspaceVisibility.STANDARD,
                showFloatingPageHud = true
            )
        )
    }

    @Test
    fun navDrawerContent_topInsetClearsStatusZoneAndCloseButtonIs48dpAndClickable() {
        val doc = sampleDoc("d_top", "Polity_Notes.pdf", pages = 42)
        var closeClicks = 0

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
                        topContentInset = 28.dp,
                        sessionKey = "sess_top"
                    )
                }
            }
        }

        val closeBtn = composeTestRule.onNodeWithTag("pdf_drawer_close_btn")
        closeBtn.assertIsDisplayed()
        val bounds = closeBtn.fetchSemanticsNode().boundsInRoot
        val minTopPx = with(composeTestRule.density) { 27.dp.toPx() }
        val minTouchPx = with(composeTestRule.density) { 47.dp.toPx() }
        assertTrue(
            "Expected close button below 28dp top safe inset, got top=${bounds.top}px (min=$minTopPx)",
            bounds.top >= minTopPx
        )
        assertTrue(
            "Expected >= 48dp close button hit target, got ${bounds.width}x${bounds.height}px",
            bounds.width >= minTouchPx && bounds.height >= minTouchPx
        )

        closeBtn.performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, closeClicks)
    }

    @Test
    fun appFontScaleAndTypographyDefaults_remainUnchangedByReaderContinuity() {
        assertEquals(1.0f, AppFontScaleMode.STANDARD_FIXED.scaleFactor)
        assertEquals(0.88f, AppFontScaleMode.COMPACT.scaleFactor)
        assertEquals(1.15f, AppFontScaleMode.LARGE.scaleFactor)
        assertEquals(1.25f, AppFontScaleMode.EXTRA_LARGE.scaleFactor)

        val typo = resolveTypography()
        assertEquals(15.5.sp, typo.bodyLarge.fontSize)
        assertEquals(14.sp, typo.bodyMedium.fontSize)
    }
}
