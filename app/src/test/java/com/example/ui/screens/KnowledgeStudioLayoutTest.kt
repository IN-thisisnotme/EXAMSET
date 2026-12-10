package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.data.StudyNoteEntity
import com.example.model.KnowledgeCollectionType
import com.example.model.KnowledgeFormatRule
import com.example.model.McqQuestion
import com.example.model.QuestionOptions
import com.example.ui.components.ExamPaletteSideSheet
import com.example.ui.components.ExamSetOverlayHost
import com.example.ui.components.KnowledgeNavigatorSideSheet
import com.example.ui.components.rememberStableSafeDrawingBottomDp
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamSetTheme
import com.example.util.StudyNoteParser
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KnowledgeStudioLayoutTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleLongAnswerNote() = StudyNoteEntity(
        id = 101L,
        title = "Disaster Management & Governance",
        subject = "GS3",
        collectionType = KnowledgeCollectionType.LONG_ANSWER.code,
        formatRuleJson = KnowledgeFormatRule(collectionType = KnowledgeCollectionType.LONG_ANSWER).toJson(),
        rawContent = """
            ##Governance
            Q1: Explain the institutional framework under the Disaster Management Act, 2005.
            A: Introduction: Statutory multi-tier disaster governance structure in India.
            - NDMA: Chaired by the Prime Minister at the national level.
            - SDMA: Chaired by the Chief Minister at the state level.

            Q2: Discuss the Sendai Framework priorities for disaster risk reduction.
            A: Understanding disaster risk, strengthening governance, investing in resilience, and Build Back Better.
        """.trimIndent()
    )

    @Test
    @Config(qualifiers = "w412dp-h915dp")
    fun portraitReader_filtersCollapsedByDefault_studioBarAndJumpChipTouchTargetAndOverflowMenu() {
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = true) {
                KnowledgeStudioReaderScreen(
                    note = sampleLongAnswerNote(),
                    onToggleBookmark = { _, _ -> },
                    onToggleMastered = { _, _ -> },
                    onEdit = {},
                    onGenerateMcqDraft = {},
                    onOpenFontSize = {},
                    onOpenThemePalette = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Filter row starts collapsed to reclaim vertical reading space
        composeTestRule.onNodeWithTag("reader_collapsible_filter_row").assertDoesNotExist()
        composeTestRule.onNodeWithTag("reader_filters_toggle_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(36.dp)
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("reader_collapsible_filter_row").assertIsDisplayed()
        composeTestRule.onNodeWithText("Flip Prompt").assertIsDisplayed()
        composeTestRule.onNodeWithText("Starred (0)").assertIsDisplayed()

        // Portrait Studio Bar pills render cleanly with >= 36.dp height and positive width
        listOf(
            "active_recall_toggle_button",
            "reader_mode_list",
            "reader_mode_deck",
            "recall_setup_button"
        ).forEach { tag ->
            val node = composeTestRule.onNodeWithTag(tag)
            node.assertIsDisplayed().assertHeightIsAtLeast(36.dp)
            assertTrue("Expected positive width for $tag", node.getBoundsInRoot().width > 0.dp)
        }

        // Jump chip meets 48.dp accessible tap target height
        composeTestRule.onNodeWithTag("reader_jump_chip_1")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Overflow menu exposes Appearance & Typography, Recall Setup, Dictate, Navigator, Draft MCQ, Print A4 PDF
        composeTestRule.onNodeWithTag("reader_more_menu_button")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Appearance & Typography").assertIsDisplayed()
        composeTestRule.onNodeWithText("Recall Setup").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dictate").assertIsDisplayed()
        composeTestRule.onNodeWithText("Navigator & Index (2)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Draft MCQ Quiz").assertIsDisplayed()
        composeTestRule.onNodeWithText("Print A4 PDF").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w915dp-h412dp")
    fun landscapeReaderAndDeck_compactTopBarAndRestoredDeckHeight() {
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                KnowledgeStudioReaderScreen(
                    note = sampleLongAnswerNote(),
                    onToggleBookmark = { _, _ -> },
                    onToggleMastered = { _, _ -> },
                    onEdit = {},
                    onGenerateMcqDraft = {},
                    onOpenFontSize = {},
                    onOpenThemePalette = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val compactTopBar = composeTestRule.onNodeWithTag("compact_landscape_reader_topbar")
        compactTopBar.assertIsDisplayed()
        val topBarBounds = compactTopBar.getBoundsInRoot()
        assertTrue(
            "Expected compact landscape top bar height <= 56dp, got ${topBarBounds.height}",
            topBarBounds.height <= 56.dp
        )

        // Switch to Deck mode in landscape
        composeTestRule.onNodeWithTag("reader_mode_deck")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        // Duplicate top Deck banner is removed in compact landscape; controls move into pinned 48dp dock
        composeTestRule.onNodeWithTag("browse_deck_top_banner").assertDoesNotExist()
        val dock = composeTestRule.onNodeWithTag("deck_browse_dock")
        dock.assertIsDisplayed()
        val dockBounds = dock.getBoundsInRoot()
        assertTrue(
            "Expected compact landscape deck dock <= 56dp, got ${dockBounds.height}",
            dockBounds.height <= 56.dp
        )

        val pager = composeTestRule.onNodeWithTag("browse_deck_pager")
        pager.assertIsDisplayed()
        val pagerBounds = pager.getBoundsInRoot()
        assertTrue(
            "Expected restored deck pager height >= 260dp in 412dp landscape, got ${pagerBounds.height}",
            pagerBounds.height >= 260.dp
        )
    }

    @Test
    @Config(qualifiers = "w412dp-h915dp")
    fun overlayHost_hostsNavigatorAndExamPaletteSideSheetsWithinRootBoundsAndDismissesOnClose() {
        val sampleNote = sampleLongAnswerNote()
        val blocks = StudyNoteParser.parseBlocks(
            sampleNote.rawContent,
            KnowledgeFormatRule(collectionType = KnowledgeCollectionType.LONG_ANSWER)
        )
        val sampleQuestions = listOf(
            McqQuestion(
                num = 1,
                question = "Under DM Act 2005, who chairs NDMA?",
                options = QuestionOptions(a = "Prime Minister", b = "Home Minister", c = "Cabinet Secretary", d = "President"),
                correctAnswer = "A"
            ),
            McqQuestion(
                num = 2,
                question = "Sendai Framework spans which period?",
                options = QuestionOptions(a = "2005-2015", b = "2015-2030", c = "2020-2040", d = "2010-2025"),
                correctAnswer = "B"
            )
        )

        var navigatorOpen by mutableStateOf(true)
        var paletteOpen by mutableStateOf(false)

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = true) {
                ExamSetOverlayHost {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("overlay_host_root_box")
                    ) {
                        KnowledgeNavigatorSideSheet(
                            isOpen = navigatorOpen,
                            onDismiss = { navigatorOpen = false },
                            noteTitle = sampleNote.title,
                            badgeLabel = "LONG ANSWER",
                            allBlocks = blocks,
                            bookmarkedIndices = emptySet(),
                            masteredIndices = emptySet(),
                            onJumpToBlock = {},
                            onScrollToTop = {}
                        )
                        ExamPaletteSideSheet(
                            isOpen = paletteOpen,
                            onDismiss = { paletteOpen = false },
                            questions = sampleQuestions,
                            currentQuestionNum = 1,
                            paperTitle = "GS3 Mock",
                            onQuestionClick = { _, _ -> },
                            onScrollToTop = {},
                            onScrollToAnswerKey = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onNodeWithTag("overlay_host_root_box").getBoundsInRoot()

        // 1. Navigator Side Sheet renders footer unclipped inside root bounds and dismisses via close button
        composeTestRule.onNodeWithTag("knowledge_navigator_side_sheet").assertIsDisplayed()
        val topOfNotesNode = composeTestRule.onNodeWithText("Top of Notes").assertIsDisplayed()
        composeTestRule.onNodeWithText("2 shown").assertIsDisplayed()
        assertTrue(
            "Top of Notes footer clipped past root bottom",
            topOfNotesNode.getBoundsInRoot().bottom <= rootBounds.bottom
        )

        composeTestRule.onNodeWithTag("knowledge_navigator_close_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("knowledge_navigator_side_sheet").assertDoesNotExist()

        // 2. Exam Palette Side Sheet renders Top & Answer Key footer unclipped inside root bounds
        composeTestRule.runOnIdle { paletteOpen = true }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("exam_palette_side_sheet_panel").assertIsDisplayed()
        val paletteTopNode = composeTestRule.onNodeWithText("Top").assertIsDisplayed()
        val answerKeyNode = composeTestRule.onNodeWithText("Answer Key").assertIsDisplayed()
        assertTrue(
            "Exam palette Top footer clipped past root bottom",
            paletteTopNode.getBoundsInRoot().bottom <= rootBounds.bottom
        )
        assertTrue(
            "Exam palette Answer Key footer clipped past root bottom",
            answerKeyNode.getBoundsInRoot().bottom <= rootBounds.bottom
        )

        composeTestRule.onNodeWithTag("side_palette_close_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exam_palette_side_sheet_panel").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w412dp-h915dp")
    fun stableSafeDrawingInsets_preserveNonZeroFloorAcrossZeroInsetFramesAndKeepSideSheetBelowStatusBar() {
        val sampleNote = sampleLongAnswerNote()
        val blocks = StudyNoteParser.parseBlocks(
            sampleNote.rawContent,
            KnowledgeFormatRule(collectionType = KnowledgeCollectionType.LONG_ANSWER)
        )
        var capturedHostView: View? = null
        var expectedTopDp = 0.dp
        var expectedBottomDp = 0.dp
        var reportedTopDp = 0.dp
        var reportedBottomDp = 0.dp

        composeTestRule.setContent {
            val view = LocalView.current
            val density = LocalDensity.current
            capturedHostView = view
            expectedTopDp = with(density) { 40.toDp() }
            expectedBottomDp = with(density) { 60.toDp() }

            ExamSetTheme(darkTheme = true) {
                ExamSetOverlayHost {
                    reportedTopDp = rememberStableSafeDrawingTopDp()
                    reportedBottomDp = rememberStableSafeDrawingBottomDp()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("inset_floor_root_box")
                    ) {
                        KnowledgeNavigatorSideSheet(
                            isOpen = true,
                            onDismiss = {},
                            noteTitle = sampleNote.title,
                            badgeLabel = "LONG ANSWER",
                            allBlocks = blocks,
                            bookmarkedIndices = emptySet(),
                            masteredIndices = emptySet(),
                            onJumpToBlock = {},
                            onScrollToTop = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        val hostView = requireNotNull(capturedHostView)
        val nonZeroInsets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 40, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 60))
            .setVisible(WindowInsetsCompat.Type.systemBars(), true)
            .build()

        composeTestRule.runOnUiThread {
            var ctx: Context? = hostView.context
            while (ctx is ContextWrapper) {
                if (ctx is Activity) {
                    WindowCompat.setDecorFitsSystemWindows(ctx.window, false)
                    break
                }
                ctx = ctx.baseContext
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(hostView, nonZeroInsets)
        }
        composeTestRule.waitForIdle()

        assertTrue(
            "Expected top safe inset >= $expectedTopDp, got $reportedTopDp",
            reportedTopDp >= expectedTopDp - 0.5.dp
        )
        assertTrue(
            "Expected bottom safe inset >= $expectedBottomDp, got $reportedBottomDp",
            reportedBottomDp >= expectedBottomDp - 0.5.dp
        )

        val rootBounds = composeTestRule.onNodeWithTag("inset_floor_root_box").getBoundsInRoot()
        val sheetPanelBounds = composeTestRule.onNodeWithTag("knowledge_navigator_sheet_panel")
            .assertIsDisplayed()
            .getBoundsInRoot()
        assertTrue(
            "Side sheet top (${sheetPanelBounds.top}) overlapped status bar ($expectedTopDp)",
            sheetPanelBounds.top >= expectedTopDp - 0.5.dp
        )
        assertTrue(
            "Side sheet bottom (${sheetPanelBounds.bottom}) overlapped navigation bar (root ${rootBounds.bottom} - $expectedBottomDp)",
            sheetPanelBounds.bottom <= rootBounds.bottom - expectedBottomDp + 0.5.dp
        )

        // Dispatch transient 0-inset frame and confirm per-orientation non-zero floor holds
        val zeroInsets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.NONE)
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.NONE)
            .build()
        composeTestRule.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(hostView, zeroInsets)
        }
        composeTestRule.waitForIdle()

        assertTrue(
            "Expected top floor >= $expectedTopDp after 0-inset dispatch, got $reportedTopDp",
            reportedTopDp >= expectedTopDp - 0.5.dp
        )
        assertTrue(
            "Expected bottom floor >= $expectedBottomDp after 0-inset dispatch, got $reportedBottomDp",
            reportedBottomDp >= expectedBottomDp - 0.5.dp
        )
        val sheetBoundsAfterZero = composeTestRule.onNodeWithTag("knowledge_navigator_sheet_panel")
            .assertIsDisplayed()
            .getBoundsInRoot()
        assertTrue(
            "Side sheet top collapsed into status bar after 0-inset frame: ${sheetBoundsAfterZero.top}",
            sheetBoundsAfterZero.top >= expectedTopDp - 0.5.dp
        )
    }
}
