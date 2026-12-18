package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.model.FolderItem
import com.example.ui.theme.ExamSetTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Chunk 4B-2e Part 6 (Android): folder CRUD / tree dialogs converted to native iOS sheets and alerts.
 * Verifies that test tags and callbacks survived the conversion from stock Material AlertDialog.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class FolderManagerPart6Test {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val parent = FolderItem(id = "f1", name = "Polity", color = "#0284C7")
    private val child = FolderItem(id = "f2", name = "Parliament", color = "#16A34A", parentId = "f1")

    @Test
    fun createFolderSheetIgnoresDoneWhenNameIsBlank() {
        var created: String? = null
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                CreateFolderDialog(
                    parentFolderForNew = null,
                    newFolderName = "   ",
                    onNewFolderNameChange = {},
                    newFolderColor = "#0284C7",
                    onNewFolderColorChange = {},
                    onCreate = { created = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("create_folder_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_folder_done").performClick()
        assertEquals(null, created)
    }

    @Test
    fun createFolderSheetSubmitsTrimmedNameFromDonePill() {
        var created: String? = null
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                CreateFolderDialog(
                    parentFolderForNew = parent,
                    newFolderName = "  Prelims  ",
                    onNewFolderNameChange = {},
                    newFolderColor = "#0284C7",
                    onNewFolderColorChange = {},
                    onCreate = { created = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("New Sub-Folder").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_folder_done").performClick()
        assertEquals("Prelims", created)
    }

    @Test
    fun deleteFolderAlertConfirmsAndCancels() {
        var deleted = 0
        var dismissed = 0
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                DeleteFolderConfirmDialog(
                    target = parent,
                    onConfirmDelete = { deleted++ },
                    onDismiss = { dismissed++ }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Delete Folder?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_folder_confirm").performClick()
        composeTestRule.onNodeWithTag("delete_folder_cancel").performClick()
        assertEquals(1, deleted)
        assertEquals(1, dismissed)
    }

    @Test
    fun renameFolderAlertSubmitsTrimmedName() {
        var renamed: String? = null
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                RenameFolderDialog(
                    target = parent,
                    renameFolderName = "  Polity & Governance ",
                    onRenameFolderNameChange = {},
                    onConfirmRename = { renamed = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("rename_folder_confirm").performClick()
        assertEquals("Polity & Governance", renamed)
    }

    @Test
    fun recolorFolderSheetAppliesSelection() {
        var applied = 0
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                RecolorFolderDialog(
                    target = parent,
                    recolorFolderHex = "#16A34A",
                    onRecolorFolderHexChange = {},
                    onApplyColor = { applied++ },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recolor_folder_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("recolor_folder_apply").performClick()
        assertEquals(1, applied)
    }

    @Test
    fun assignFolderSheetPicksGeneralAndNestedFolder() {
        val picks = mutableListOf<Pair<String?, String>>()
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                AssignFolderTreeDialog(
                    targetPaper = null,
                    batchCount = 3,
                    folders = listOf(parent, child),
                    onAssign = { id, path -> picks += id to path },
                    onCreateNewFolder = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assign_folder_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Move 3 Sets").assertIsDisplayed()
        composeTestRule.onNodeWithText("General (No Folder)").performClick()
        composeTestRule.onNodeWithText("Parliament").performClick()
        assertEquals(null, picks[0].first)
        assertEquals("f2", picks[1].first)
    }

    @Test
    fun reparentFolderSheetMovesToChosenParent() {
        var target: String? = "unset"
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                ReparentFolderDialog(
                    folderToReparent = child,
                    folders = listOf(parent, child),
                    descendantIds = emptySet(),
                    onReparent = { target = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Top Level").performClick()
        composeTestRule.onNodeWithTag("reparent_folder_confirm").performClick()
        assertEquals(null, target)
    }

    @Test
    fun duplicateFolderSheetSubmitsDefaultCopyName() {
        var captured: Triple<String, Boolean, Boolean>? = null
        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                DuplicateFolderDialog(
                    folder = parent,
                    hasSubfolders = true,
                    onDuplicate = { n, p, s -> captured = Triple(n, p, s) },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("duplicate_folder_confirm").performClick()
        assertEquals(Triple("Polity (Copy)", true, true), captured)
    }
}
