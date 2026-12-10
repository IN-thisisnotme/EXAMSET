package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.StudyDocumentEntity
import com.example.model.DocumentSessionModel
import com.example.model.SplitDirection
import com.example.model.TabGroupModel
import com.example.model.WorkspacePresetModel
import com.example.ui.coordinators.MissingPresetDocEntry
import com.example.ui.coordinators.MissingPresetRecoveryState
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
class PdfStudioChunk2EUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun workspacePresetsDialog_createsPresetAndTabGroupCleanly() {
        var savedPresetName: String? = null
        var openedPresetId: String? = null
        var createdGroupName: String? = null

        val sessions = listOf(
            DocumentSessionModel(sessionId = "s1", documentId = "d1", tabLabel = "Polity.pdf", currentPage = 5),
            DocumentSessionModel(sessionId = "s2", documentId = "d2", tabLabel = "Economy.pdf", currentPage = 12)
        )
        val presets = listOf(
            WorkspacePresetModel(
                id = "preset_1",
                name = "GS Prelims",
                description = "Daily revision set",
                tabs = sessions,
                splitDirection = SplitDirection.VERTICAL,
                splitRatio = 0.5f
            )
        )
        val groups = listOf(
            TabGroupModel(id = "grp_1", name = "Optional", colorHex = "#0F766E")
        )

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfStudioWorkspacePresetsDialog(
                    openSessions = sessions,
                    tabGroups = groups,
                    workspacePresets = presets,
                    splitDirection = SplitDirection.VERTICAL,
                    onDismiss = {},
                    onSaveWorkspacePreset = { name, _ -> savedPresetName = name },
                    onOpenWorkspacePreset = { openedPresetId = it },
                    onDeleteWorkspacePreset = {},
                    onCreateTabGroup = { name, _ -> createdGroupName = name },
                    onRenameTabGroup = { _, _ -> },
                    onToggleTabGroupCollapsed = {},
                    onDeleteTabGroup = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("pdf_workspace_presets_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_preset_name_input").performTextInput("CSAT Mock Pair")
        composeTestRule.onNodeWithTag("pdf_preset_save_btn").performClick()
        assertEquals("CSAT Mock Pair", savedPresetName)

        composeTestRule.onNodeWithTag("pdf_preset_open_btn_preset_1").performClick()
        assertEquals("preset_1", openedPresetId)

        // Switch to Tab Groups section and create a group
        composeTestRule.onNodeWithTag("pdf_section_groups_tab").performClick()
        composeTestRule.onNodeWithTag("pdf_group_name_input").performTextInput("Current Affairs")
        composeTestRule.onNodeWithTag("pdf_group_create_btn").performClick()
        assertEquals("Current Affairs", createdGroupName)
    }

    @Test
    fun missingPresetRelinkDialog_relinksMissingDocumentFromLibrary() {
        var relinkedOldId: String? = null
        var relinkedNewDocId: String? = null

        val candidate = StudyDocumentEntity(
            id = "lib_doc_replacement",
            title = "Spectrum Modern History.pdf",
            mimeType = "application/pdf",
            sha256Hash = "hash_rep",
            byteSize = 1024L,
            pageCount = 45,
            storageRef = "rep.pdf"
        )
        val recovery = MissingPresetRecoveryState(
            presetId = "preset_gs",
            presetName = "GS History",
            missingEntries = listOf(
                MissingPresetDocEntry(
                    missingDocumentId = "old_doc_missing",
                    missingTitle = "Old History PDF",
                    sessionTemplate = DocumentSessionModel(
                        sessionId = "t1",
                        documentId = "old_doc_missing",
                        currentPage = 10
                    )
                )
            )
        )

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfStudioMissingPresetRelinkDialog(
                    recoveryState = recovery,
                    libraryDocuments = listOf(candidate),
                    onRelinkWithExistingDocument = { oldId, doc ->
                        relinkedOldId = oldId
                        relinkedNewDocId = doc.id
                    },
                    onImportReplacementDocument = {},
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("pdf_missing_preset_relink_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_relink_pick_btn_old_doc_missing").performClick()
        composeTestRule.onNodeWithTag("pdf_relink_candidate_lib_doc_replacement").performClick()

        assertEquals("old_doc_missing", relinkedOldId)
        assertEquals("lib_doc_replacement", relinkedNewDocId)
    }

    @Test
    fun splitControlBarNotesPaneAndNarrowWarning_behaveCorrectly() {
        var swapCount = 0
        var stackedChosen = false

        val docA = StudyDocumentEntity(
            id = "da",
            title = "Polity.pdf",
            mimeType = "application/pdf",
            sha256Hash = "ha",
            byteSize = 1000L,
            pageCount = 30,
            storageRef = "a.pdf"
        )
        val docB = StudyDocumentEntity(
            id = "db",
            title = "Notes.pdf",
            mimeType = "application/pdf",
            sha256Hash = "hb",
            byteSize = 1000L,
            pageCount = 15,
            storageRef = "b.pdf"
        )
        val sA = DocumentSessionModel(sessionId = "sa", documentId = "da", tabLabel = "Polity")
        val sB = DocumentSessionModel(sessionId = "sb", documentId = "db", tabLabel = "Notes")

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                var notes by remember { mutableStateOf("") }
                var showWarning by remember { mutableStateOf(true) }
                Column {
                    PdfStudioSplitControlBar(
                        splitDirection = SplitDirection.VERTICAL,
                        canSplitSideBySide = true,
                        openSessions = listOf(sA, sB),
                        activeSessionId = "sa",
                        secondarySession = sB,
                        documentsById = mapOf("da" to docA, "db" to docB),
                        isNotesMode = false,
                        onToggleDirection = {},
                        onSwapPanes = { swapCount++ },
                        onSelectSecondarySession = {},
                        onDuplicatePrimaryIntoSplit = {},
                        onSelectNotesMode = {},
                        onExitSplit = {}
                    )
                    PdfStudioQuickNotesSplitPane(
                        notesText = notes,
                        primaryTitle = "Polity",
                        primaryCurrentPage = 7,
                        hasOtherPdfTabs = true,
                        onNotesChange = { notes = it },
                        onSwitchBackToPdf = {}
                    )
                    if (showWarning) {
                        PdfStudioSplitNarrowWarningDialog(
                            logicalWidthDp = 390,
                            onUseTopBottom = {
                                stackedChosen = true
                                showWarning = false
                            },
                            onProceedSideBySideAnyway = {},
                            onDismiss = { showWarning = false }
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("pdf_split_narrow_warning_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_split_use_stacked_btn").performClick()
        assertTrue(stackedChosen)

        composeTestRule.onNodeWithTag("pdf_split_swap_btn").performClick()
        assertEquals(1, swapCount)

        composeTestRule.onNodeWithTag("pdf_split_notes_insert_ref_btn").performClick()
        composeTestRule.onNodeWithText("[Polity p.8] ").assertIsDisplayed()
    }
}
