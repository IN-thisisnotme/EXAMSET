package com.example.ui.screens

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.data.DashboardPreferences
import com.example.model.McqQuestion
import com.example.model.PaperMetadata
import com.example.model.QuestionOptions
import com.example.model.QuestionPaper
import com.example.ui.ExamTimerMode
import com.example.ui.components.ImmersiveSystemBarsEffect
import com.example.ui.components.IosActionSheetDialog
import com.example.ui.components.IosActionSheetOption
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
class HomeShellChunk4B2aTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun samplePaper(): QuestionPaper = QuestionPaper(
        id = 701L,
        metadata = PaperMetadata(
            title = "Polity Mock Test",
            subject = "General Studies",
            topic = "Parliament",
            setNumber = "01"
        ),
        questions = listOf(
            McqQuestion(
                num = 1,
                question = "Under which Article can the President summon a joint sitting of both Houses?",
                options = QuestionOptions(
                    a = "Article 108",
                    b = "Article 110",
                    c = "Article 112",
                    d = "Article 123"
                ),
                correctAnswer = "A"
            )
        ),
        rawText = "1. Sample question"
    )

    @Test
    fun compactBottomNavStringsAndAccessibilityDescriptionsMatchChunk4B2aSpec() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Sets", context.getString(R.string.nav_sets_tab_label))
        assertEquals("Review", context.getString(R.string.nav_review_tab_label))
        assertEquals("Test", context.getString(R.string.nav_test_tab_label))
        assertEquals("Library", context.getString(R.string.nav_library_tab_label))
        assertEquals("More", context.getString(R.string.nav_more_tab_label))
        assertEquals("Back", context.getString(R.string.cd_topbar_back))
        assertEquals("Search", context.getString(R.string.cd_topbar_search))
        assertEquals("Settings", context.getString(R.string.cd_topbar_settings))
        assertEquals("Back from Side Panel", context.getString(R.string.cd_drawer_back))
    }

    @Test
    fun sidePanelDrawerProvidesAccessibleBackReturnAndPaperActions() {
        var closedCount = 0
        var editCount = 0
        var shareCount = 0

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                HomeStudioDrawerSheet(
                    savedPapersCount = 3,
                    foldersCount = 2,
                    colorSchemeTitle = "Teal Ink",
                    fontScaleShortTitle = "System",
                    selectedTab = 0,
                    pendingTodoCount = 0,
                    dueSuggestionsCount = 0,
                    showStudyPlanner = false,
                    showBrainLab = false,
                    showVoicePractice = false,
                    showAppGuide = false,
                    onCloseDrawer = { closedCount++ },
                    onToggleThemeMode = {},
                    onOpenThemePalette = {},
                    onOpenFontSize = {},
                    onOpenOmrScanner = {},
                    onSelectTab = {},
                    onOpenHistoricalAnalytics = {},
                    onOpenPsychometrics = {},
                    onOpenStudyPlanner = {},
                    onOpenBrainLab = {},
                    onOpenVoicePractice = {},
                    onOpenAppGuide = {},
                    hasActivePaper = true,
                    onEditActivePaperDetails = { editCount++ },
                    onShareActivePaper = { shareCount++ }
                )
            }
        }

        composeTestRule.waitForIdle()

        val backNode = composeTestRule.onNodeWithTag("drawer_back_button")
        backNode.assertIsDisplayed()
        val backBounds = backNode.fetchSemanticsNode().boundsInRoot
        with(composeTestRule.density) {
            assertTrue(
                "Drawer back button touch target must be >= 48dp",
                backBounds.width.toDp() >= 47.dp && backBounds.height.toDp() >= 47.dp
            )
        }
        backNode.performClick()
        assertEquals(1, closedCount)

        composeTestRule.onNodeWithTag("drawer_edit_paper_details")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithTag("drawer_share_active_paper")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, editCount)
        assertEquals(1, shareCount)
    }

    @Test
    fun activeExamViewStartsFullscreenWithShortEdgesCutoutMode() {
        val paper = samplePaper()
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                ActiveExamView(
                    paper = paper,
                    activeQuestions = paper.questions,
                    answers = emptyMap(),
                    timeSpentSeconds = 5L,
                    timeRemainingSeconds = 600L,
                    timerMode = ExamTimerMode.COUNTDOWN,
                    retryQuestionNumbers = null,
                    onSelectAnswer = { _, _ -> },
                    onSubmitExam = {},
                    onExitToOverview = {},
                    onSwitchToFull = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Exit Fullscreen").assertIsDisplayed()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            assertEquals(
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES,
                composeTestRule.activity.window.attributes.layoutInDisplayCutoutMode
            )
        }
    }

    @Test
    fun immersiveSystemBarsEffectConfiguresShortEdgesWithoutCrash() {
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = true) {
                ImmersiveSystemBarsEffect(enabled = true, lightSystemBars = false)
            }
        }

        composeTestRule.waitForIdle()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            assertEquals(
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES,
                composeTestRule.activity.window.attributes.layoutInDisplayCutoutMode
            )
        }
    }

    @Test
    fun sidePanelDrawerExposesIosInsetQuickAccessAndModeSwitch() {
        var countdownsClicks = 0
        var examModeToggles = 0

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                HomeStudioDrawerSheet(
                    savedPapersCount = 4,
                    foldersCount = 2,
                    colorSchemeTitle = "Teal Ink",
                    fontScaleShortTitle = "System",
                    selectedTab = 0,
                    pendingTodoCount = 1,
                    dueSuggestionsCount = 0,
                    showStudyPlanner = false,
                    showBrainLab = false,
                    showVoicePractice = false,
                    showAppGuide = false,
                    onCloseDrawer = {},
                    onToggleExamMode = { examModeToggles++ },
                    onToggleThemeMode = {},
                    onOpenThemePalette = {},
                    onOpenFontSize = {},
                    onOpenOmrScanner = {},
                    onSelectTab = {},
                    onOpenHistoricalAnalytics = {},
                    onOpenPsychometrics = {},
                    onOpenStudyPlanner = {},
                    onOpenBrainLab = {},
                    onOpenVoicePractice = {},
                    onOpenAppGuide = {},
                    onOpenCountdowns = { countdownsClicks++ }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_exam_mode_toggle")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithTag("drawer_countdowns")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithTag("drawer_dark_mode")
            .performScrollTo()
            .assertIsDisplayed()

        assertEquals(1, examModeToggles)
        assertEquals(1, countdownsClicks)
    }

    @Test
    fun dashboardCustomizeSheetDisplaysIosControlsAndFiresCallbacks() {
        var savedCount = 0
        var resetCount = 0
        var dismissCount = 0

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                DashboardCustomizeDialog(
                    currentPrefs = DashboardPreferences(),
                    onSave = { savedCount++ },
                    onReset = { resetCount++ },
                    onDismiss = { dismissCount++ }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dashboard_customize_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Customize Dashboard").assertIsDisplayed()
        composeTestRule.onNodeWithText("Continue Working").assertIsDisplayed()
        composeTestRule.onNodeWithText("Done").performClick()
        assertEquals(1, savedCount)
        assertEquals(1, dismissCount)

        composeTestRule.onNodeWithText("Reset Defaults").performScrollTo().performClick()
        assertEquals(1, resetCount)
        assertEquals(2, dismissCount)
    }

    @Test
    fun iosActionSheetDialogRendersDestructiveAndCancelActions() {
        var deleteConfirmed = 0
        var dismissed = 0

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                IosActionSheetDialog(
                    title = "Delete Question Set?",
                    message = "All questions and past attempts will be removed.",
                    actions = listOf(
                        IosActionSheetOption(
                            label = "Delete Question Set",
                            isDestructive = true,
                            testTag = "confirm_delete_paper_action",
                            onClick = { deleteConfirmed++ }
                        )
                    ),
                    cancelLabel = "Cancel",
                    onDismiss = { dismissed++ }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Delete Question Set?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_delete_paper_action")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithText("Cancel").performClick()

        assertEquals(1, deleteConfirmed)
        assertEquals(1, dismissed)
    }
}
