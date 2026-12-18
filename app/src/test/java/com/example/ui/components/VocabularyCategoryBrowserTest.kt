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
    fun vocabularyTopicFolderSection_omitsTagFilterStripAndMeets48DpTouchTargets() {
        val sampleTags = (1..15).map { idx -> "tag$idx" to (20 - idx) }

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
                    onOpenTagFilter = {},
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

        // #Tags filter strip is retired even when tagsWithCounts is provided
        composeTestRule.onNodeWithTag("vocab_topic_tags_strip").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vocab_topic_tag_chip_tag1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vocab_topic_tags_toggle_button").assertDoesNotExist()

        // Primary topic actions remain displayed with >= 48dp touch targets
        composeTestRule.onNodeWithTag("vocab_ai_categorize_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("vocab_new_topic_folder_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }
}
