package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.model.DocumentViewerPrefs
import com.example.model.MaskTapeBox
import com.example.model.NormalizedPoint
import com.example.model.PageAnnotationsPayload
import com.example.model.StudioTool
import com.example.model.TextNoteAnnotation
import com.example.ui.theme.ExamSetTheme
import com.example.util.DocumentPasswordRequiredException
import com.example.util.SessionPasswordVault
import com.example.util.StudyDocDiagnosticKind
import com.example.util.StudyDocRenderDiagnostic
import com.example.util.StudyDocRenderErrorReason
import com.example.util.StudyDocumentDiagnostics
import com.example.util.StudyDocumentRenderException
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import java.io.FileNotFoundException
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
class PdfStudioChunk4B1cTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun diagnostics_classifyAllFailureModesAndRedactSecrets() {
        val secret = "SecretExamPass99"

        val locked = StudyDocumentDiagnostics.classifyThrowable(
            throwable = DocumentPasswordRequiredException("Encrypted PDF"),
            pageNumber = 2,
            passwordSupplied = false,
            apiLevel = 35
        )
        assertEquals(StudyDocDiagnosticKind.PASSWORD_REQUIRED, locked.kind)
        assertTrue(locked.isUnlockable)
        assertEquals(2, locked.pageNumber)

        val badPw = StudyDocumentDiagnostics.classifyThrowable(
            throwable = DocumentPasswordRequiredException("Bad password", isBadPassword = true),
            pageNumber = 1,
            passwordSupplied = true,
            apiLevel = 35
        )
        assertEquals(StudyDocDiagnosticKind.BAD_PASSWORD, badPw.kind)
        assertTrue(badPw.isUnlockable)

        val unsupportedPreApi35 = StudyDocumentDiagnostics.classifyThrowable(
            throwable = DocumentPasswordRequiredException("Encrypted PDF"),
            pageNumber = 0,
            passwordSupplied = true,
            apiLevel = 34
        )
        assertEquals(StudyDocDiagnosticKind.UNSUPPORTED_ENCRYPTION, unsupportedPreApi35.kind)
        assertFalse(unsupportedPreApi35.isUnlockable)

        val malformed = StudyDocumentDiagnostics.classifyThrowable(
            throwable = StudyDocumentRenderException(
                StudyDocRenderErrorReason.CORRUPTED,
                "Malformed xref password=$secret"
            ),
            pageNumber = 0
        )
        assertEquals(StudyDocDiagnosticKind.MALFORMED_PDF, malformed.kind)
        assertFalse(malformed.message.contains(secret))

        val missing = StudyDocumentDiagnostics.classifyThrowable(
            throwable = FileNotFoundException("ENOENT: document binary missing"),
            pageNumber = 4
        )
        assertEquals(StudyDocDiagnosticKind.MISSING_FILE, missing.kind)

        val zeroPages = StudyDocumentDiagnostics.classifyThrowable(
            throwable = StudyDocumentRenderException(StudyDocRenderErrorReason.ZERO_PAGES, "Zero pages")
        )
        assertEquals(StudyDocDiagnosticKind.ZERO_PAGES, zeroPages.kind)

        val unsupportedFormat = StudyDocumentDiagnostics.classifyThrowable(
            throwable = StudyDocumentRenderException(StudyDocRenderErrorReason.UNSUPPORTED, "Unsupported MIME")
        )
        assertEquals(StudyDocDiagnosticKind.UNSUPPORTED_FORMAT, unsupportedFormat.kind)

        val crash = StudyDocumentDiagnostics.classifyThrowable(
            throwable = IllegalStateException("Unexpected native surface failure"),
            pageNumber = 3
        )
        assertEquals(StudyDocDiagnosticKind.RENDERER_CRASH, crash.kind)

        val sanitized = StudyDocumentDiagnostics.sanitizeNoSecrets("password=$secret leaked=$secret", secret)
        assertFalse(sanitized.contains(secret))
        assertTrue(sanitized.contains("[redacted]"))
    }

    @Test
    fun diagnostics_validateRenderedBitmapRejectsNullRecycledAndZeroDimensions() {
        var threwForNull = false
        try {
            StudyDocumentDiagnostics.validateRenderedBitmap(null, pageNumber = 0)
        } catch (e: StudyDocumentRenderException) {
            threwForNull = e.reason == StudyDocRenderErrorReason.RENDERER_CRASH
        }
        assertTrue(threwForNull)

        val recycled = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        recycled.recycle()
        var threwForRecycled = false
        try {
            StudyDocumentDiagnostics.validateRenderedBitmap(recycled, pageNumber = 1)
        } catch (e: StudyDocumentRenderException) {
            threwForRecycled = e.reason == StudyDocRenderErrorReason.RENDERER_CRASH
        }
        assertTrue(threwForRecycled)

        val valid = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        try {
            val validated = StudyDocumentDiagnostics.validateRenderedBitmap(valid, pageNumber = 0)
            assertEquals(32, validated.width)
            assertEquals(32, validated.height)
        } finally {
            valid.recycle()
        }
    }

    @Test
    fun sessionPasswordVault_isolatesDocumentsAndWipesMemory() {
        val vault = SessionPasswordVault()
        vault.put("doc_alpha", "alphaSecret1")
        vault.put("doc_beta", "betaSecret2")
        assertEquals(2, vault.size())
        assertTrue(vault.hasPassword("doc_alpha"))
        assertEquals("alphaSecret1", vault.getOrNull("doc_alpha"))

        vault.clearDocument("doc_alpha")
        assertFalse(vault.hasPassword("doc_alpha"))
        assertNull(vault.getOrNull("doc_alpha"))
        assertEquals("betaSecret2", vault.getOrNull("doc_beta"))

        vault.clearAll()
        assertEquals(0, vault.size())
        assertNull(vault.getOrNull("doc_beta"))
    }

    @Test
    fun diagnosticCard_showsUnlockAndRetryOnlyWhenAppropriate() {
        var retryClicks = 0
        var unlockClicks = 0
        var diag by mutableStateOf(
            StudyDocRenderDiagnostic(
                kind = StudyDocDiagnosticKind.BAD_PASSWORD,
                message = "Incorrect password for page 2.",
                pageNumber = 1
            )
        )

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfPageDiagnosticCard(
                    diagnostic = diag,
                    pageTagSuffix = "page_1",
                    onRetryRender = { retryClicks++ },
                    onUnlockDocument = { unlockClicks++ }
                )
            }
        }

        composeTestRule.onNodeWithTag("pdf_diagnostic_card_page_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_diagnostic_unlock_btn_page_1").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("pdf_diagnostic_retry_btn_page_1").assertIsDisplayed().performClick()
        assertEquals(1, unlockClicks)
        assertEquals(1, retryClicks)

        // Switching to a non-unlockable malformed PDF error removes Unlock while preserving Retry
        diag = StudyDocRenderDiagnostic(
            kind = StudyDocDiagnosticKind.MALFORMED_PDF,
            message = "Damaged page stream.",
            pageNumber = 1
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pdf_diagnostic_unlock_btn_page_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_diagnostic_retry_btn_page_1").assertIsDisplayed()
    }

    @Test
    fun canvasView_neverShowsSilentBlankWhiteWhenBitmapMissing_andPreservesAnnotations() {
        val payload = PageAnnotationsPayload(
            textNotes = listOf(
                TextNoteAnnotation(
                    id = "note_keep",
                    position = NormalizedPoint(0.25f, 0.25f),
                    text = "Keep annotation intact",
                    colorHex = "#FEF08A"
                )
            )
        )
        var retryClicks = 0
        var unlockClicks = 0

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfStudioCanvasView(
                    documentKey = "doc_corrupt_test",
                    bitmap = null,
                    isRendering = false,
                    renderError = null,
                    zoomScale = 1f,
                    initialScrollOffset = 0f,
                    activeTool = StudioTool.PAN_ZOOM,
                    shapeVariant = com.example.model.ShapeKind.RECT,
                    highlightVariant = com.example.model.HighlightKind.BOX,
                    activeColorHex = "#0F766E",
                    strokeWidthNorm = 0.004f,
                    payload = payload,
                    masks = emptyList<MaskTapeBox>(),
                    viewerPrefs = DocumentViewerPrefs(showAllAnnotations = true),
                    onRetryRender = { retryClicks++ },
                    onScrollOffsetChanged = {},
                    onMutatePage = { _, _ -> },
                    onToggleMaskReveal = {},
                    onUpdateCoverSheet = {},
                    renderDiagnostic = StudyDocRenderDiagnostic(
                        kind = StudyDocDiagnosticKind.PASSWORD_REQUIRED,
                        message = "Unlock required for active session.",
                        pageNumber = 0
                    ),
                    onUnlockDocument = { unlockClicks++ }
                )
            }
        }

        composeTestRule.onNodeWithTag("pdf_diagnostic_card_doc_corrupt_test").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_diagnostic_unlock_btn_doc_corrupt_test").performClick()
        composeTestRule.onNodeWithTag("pdf_diagnostic_retry_btn_doc_corrupt_test").performClick()
        composeTestRule.onNodeWithTag("pdf_text_note_note_keep").assertIsDisplayed()
        assertEquals(1, unlockClicks)
        assertEquals(1, retryClicks)
    }

    @Test
    fun passwordUnlockDialog_autoClearsInputOnSubmitRetryAndCancel() {
        var submittedPassword: String? = null
        var dismissedCount = 0
        var attemptNonce by mutableLongStateOf(0L)
        var isBadPassword by mutableStateOf(false)

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PdfPasswordUnlockDialog(
                        title = "Unlock PDF for Session",
                        documentName = "Polity_Encrypted.pdf",
                        message = if (isBadPassword) "Incorrect password." else "Enter password.",
                        isBadPassword = isBadPassword,
                        confirmLabel = "Unlock",
                        attemptNonce = attemptNonce,
                        syncSystemBarsForReader = false,
                        tagPrefix = "pdf_test_unlock",
                        onSubmitPassword = { submittedPassword = it },
                        onDismiss = { dismissedCount++ }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("pdf_test_unlock_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_test_unlock_submit_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("pdf_test_unlock_input").performTextInput("WrongPass1")
        composeTestRule.onNodeWithTag("pdf_test_unlock_submit_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("WrongPass1", submittedPassword)
        // Input field cleared immediately upon submit and submit disabled again
        composeTestRule.onNodeWithTag("pdf_test_unlock_submit_btn").assertIsNotEnabled()

        // Bad password attempt bump clears any typed input cleanly
        composeTestRule.onNodeWithTag("pdf_test_unlock_input").performTextInput("StaleRetryInput")
        isBadPassword = true
        attemptNonce = 1L
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Incorrect password.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_test_unlock_submit_btn").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("pdf_test_unlock_cancel_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, dismissedCount)
    }
}
