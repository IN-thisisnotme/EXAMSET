package com.example.ui.components

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import com.example.model.McqQuestion
import com.example.model.PaperMetadata
import com.example.model.QuestionOptions
import com.example.model.QuestionPaper
import com.example.ui.MainViewModel
import com.example.ui.theme.ExamSetTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class OverlayInsetStabilityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun enableEdgeToEdgeForHost(view: View) {
        var ctx: Context? = view.context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) {
                WindowCompat.setDecorFitsSystemWindows(ctx.window, false)
                break
            }
            ctx = ctx.baseContext
        }
    }

    @Test
    fun editMetadataDialog_preservesStatusAndNavClearanceAcrossZeroInsetFrames() {
        var capturedView: View? = null
        var expectedTopDp = 0.dp
        var expectedBottomDp = 0.dp

        composeTestRule.setContent {
            val view = LocalView.current
            val density = LocalDensity.current
            capturedView = view
            expectedTopDp = with(density) { 40.toDp() }
            expectedBottomDp = with(density) { 60.toDp() }

            ExamSetTheme(darkTheme = true) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("edit_metadata_root")
                ) {
                    EditMetadataDialog(
                        initialMetadata = PaperMetadata(
                            title = "GS Mock 01",
                            subject = "Polity",
                            topic = "Parliament"
                        ),
                        onSave = { _, _, _, _, _, _, _ -> },
                        onDismiss = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val hostView = requireNotNull(capturedView)
        val nonZeroInsets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 40, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 60))
            .setVisible(WindowInsetsCompat.Type.systemBars(), true)
            .build()

        composeTestRule.runOnUiThread {
            enableEdgeToEdgeForHost(hostView)
        }
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(hostView, nonZeroInsets)
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onNodeWithTag("edit_metadata_root").getBoundsInRoot()
        val closeBounds = composeTestRule.onNodeWithTag("close_metadata_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .getBoundsInRoot()
        val saveBounds = composeTestRule.onNodeWithTag("save_metadata_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .getBoundsInRoot()

        assertTrue(
            "Metadata close button top (${closeBounds.top}) overlapped status bar ($expectedTopDp)",
            closeBounds.top >= expectedTopDp - 0.5.dp
        )
        assertTrue(
            "Metadata save button bottom (${saveBounds.bottom}) overlapped navigation bar (${rootBounds.bottom - expectedBottomDp})",
            saveBounds.bottom <= rootBounds.bottom - expectedBottomDp + 0.5.dp
        )

        val zeroInsets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.NONE)
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.NONE)
            .build()
        composeTestRule.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(hostView, zeroInsets)
        }
        composeTestRule.waitForIdle()

        val closeAfterZero = composeTestRule.onNodeWithTag("close_metadata_button").getBoundsInRoot()
        val saveAfterZero = composeTestRule.onNodeWithTag("save_metadata_button").getBoundsInRoot()
        assertTrue(
            "Metadata close button top collapsed into status bar after 0-inset frame: ${closeAfterZero.top}",
            closeAfterZero.top >= expectedTopDp - 0.5.dp
        )
        assertTrue(
            "Metadata save button bottom collapsed into nav bar after 0-inset frame: ${saveAfterZero.bottom}",
            saveAfterZero.bottom <= rootBounds.bottom - expectedBottomDp + 0.5.dp
        )
    }

    @Test
    fun psychometricDialog_preservesStatusAndNavClearanceAnd48DpTargetsAcrossZeroInsetFrames() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MainViewModel(app)
        val samplePaper = QuestionPaper(
            metadata = PaperMetadata(
                title = "CTT Calibration Set",
                subject = "Economics"
            ),
            questions = listOf(
                McqQuestion(
                    num = 1,
                    question = "Which institution conducts monetary policy in India?",
                    options = QuestionOptions(a = "RBI", b = "SEBI", c = "NITI Aayog", d = "IRDAI"),
                    correctAnswer = "A"
                )
            )
        )

        var capturedView: View? = null
        var expectedTopDp = 0.dp
        var expectedBottomDp = 0.dp

        composeTestRule.setContent {
            val view = LocalView.current
            val density = LocalDensity.current
            capturedView = view
            expectedTopDp = with(density) { 40.toDp() }
            expectedBottomDp = with(density) { 60.toDp() }

            ExamSetTheme(darkTheme = true) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("psychometric_root")
                ) {
                    PsychometricAnalysisDialog(
                        paper = samplePaper,
                        viewModel = viewModel,
                        onDismiss = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val hostView = requireNotNull(capturedView)
        val nonZeroInsets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 40, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 60))
            .setVisible(WindowInsetsCompat.Type.systemBars(), true)
            .build()

        composeTestRule.runOnUiThread {
            enableEdgeToEdgeForHost(hostView)
        }
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(hostView, nonZeroInsets)
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onNodeWithTag("psychometric_root").getBoundsInRoot()
        val closeBounds = composeTestRule.onNodeWithTag("psychometrics_close_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .getBoundsInRoot()
        val shareBounds = composeTestRule.onNodeWithText("Share")
            .assertIsDisplayed()
            .getBoundsInRoot()

        assertTrue(
            "Psychometric close button top (${closeBounds.top}) overlapped status bar ($expectedTopDp)",
            closeBounds.top >= expectedTopDp - 0.5.dp
        )
        assertTrue(
            "Psychometric bottom dock Share (${shareBounds.bottom}) overlapped navigation bar (${rootBounds.bottom - expectedBottomDp})",
            shareBounds.bottom <= rootBounds.bottom - expectedBottomDp + 0.5.dp
        )

        val zeroInsets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.NONE)
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.NONE)
            .build()
        composeTestRule.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(hostView, zeroInsets)
        }
        composeTestRule.waitForIdle()

        val closeAfterZero = composeTestRule.onNodeWithTag("psychometrics_close_button").getBoundsInRoot()
        val shareAfterZero = composeTestRule.onNodeWithText("Share").getBoundsInRoot()
        assertTrue(
            "Psychometric close button collapsed into status bar after 0-inset frame: ${closeAfterZero.top}",
            closeAfterZero.top >= expectedTopDp - 0.5.dp
        )
        assertTrue(
            "Psychometric bottom dock collapsed into nav bar after 0-inset frame: ${shareAfterZero.bottom}",
            shareAfterZero.bottom <= rootBounds.bottom - expectedBottomDp + 0.5.dp
        )
    }
}
