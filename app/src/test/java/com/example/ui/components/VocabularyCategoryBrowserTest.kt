package com.example.ui.components

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.model.CompiledVocabularyFolderTree
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.ExamSetTheme
import com.example.util.CategorizationQueueStats
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class VocabularyCategoryBrowserTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun vocabularyTopicFolderSection_tagsExpandSearchAndMeet48DpTouchTarget() {
        val sampleTags = (1..15).map { idx -> "tag$idx" to (20 - idx) }
        var openedTag = ""

        val emptyTree = CompiledVocabularyFolderTree(
            language = "English",
            roots = emptyList(),
            allNodesOrdered = emptyList(),
            nodeById = emptyMap(),
            childrenByParentId = emptyMap(),
            entryFolderIdsByEntryId = emptyMap(),
            folderNotesByEntryId = emptyMap(),
            unlinkedUniqueWords = 10
        )
        val queueStats = CategorizationQueueStats(
            language = "English",
            totalUniqueWords = 15,
            categorizedWords = 5,
            excludedWords = 0,
            remainingEligibleWords = 10
        )

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = true) {
                VocabularyTopicFolderSection(
                    language = "English",
                    folderTree = emptyTree,
                    queueStats = queueStats,
                    colors = ExamTheme.colors,
                    tagsWithCounts = sampleTags,
                    onOpenFolder = { _, _ -> },
                    onOpenTagFilter = { openedTag = it },
                    onOpenAiCategorize = {},
                    onOpenDiscardedManager = {},
                    onOpenAiSubcategorize = {},
                    onCreateFolderPath = { _, _, _ -> },
                    onRenameFolder = { _, _, _ -> },
                    onDeleteFolder = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // First 12 tags + "All Tags (15)" toggle are shown; #tag15 is hidden until expanded
        composeTestRule.onNodeWithTag("vocab_topic_tag_chip_tag1")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("vocab_topic_tag_chip_tag15").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vocab_topic_tags_toggle_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeTestRule.waitForIdle()

        // Expanding reveals search input and remaining #tags
        composeTestRule.onNodeWithTag("vocab_topic_tag_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vocab_topic_tag_chip_tag15").assertIsDisplayed()

        // Filtering narrows cleanly and clicking invokes onOpenTagFilter
        composeTestRule.onNodeWithTag("vocab_topic_tag_search_input").performTextInput("tag15")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vocab_topic_tag_chip_tag1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vocab_topic_tag_chip_tag15")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("tag15", openedTag)
        composeTestRule.onNodeWithText("Show fewer").assertIsDisplayed()
    }
}
