package com.example.util

import com.example.model.FlashcardSrsState
import com.example.model.SrsRating
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyEntryFolderLink
import com.example.model.VocabularyFolder
import com.example.model.VocabularyGlossaryDetails
import com.example.model.VocabularyLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM JUnit tests covering vocabulary hierarchy compilation, plural-folding folder resolution,
 * prompt context injection, queue stats, discard exclusion lock + explicit recheck permission,
 * and sub-categorization refinement without Android framework JSON/Room stubs.
 */
class VocabularyCategorizationLogicTest {

    private fun entry(
        id: String,
        word: String,
        pos: String = "Noun",
        level: String = VocabularyLevel.BEGINNER.code,
        meaning: String = "Meaning of $word",
        categoryLabel: String = "",
        domain: String = ""
    ) = VocabularyEntry(
        id = id,
        word = word,
        partOfSpeech = pos,
        levelCode = level,
        language = "English",
        meaning = meaning,
        glossaryDetails = VocabularyGlossaryDetails(categoryLabel = categoryLabel, domain = domain),
        createdAt = 1_700_000_000_000L,
        updatedAt = 1_700_000_000_000L
    )

    @Test
    fun compileVocabularyFolderTree_tracksDirectVsCumulativeCountsAndSubfolders() {
        val apple = entry("e-apple", "Apple", categoryLabel = "Fruit")
        val banana = entry("e-banana", "Banana", categoryLabel = "Fruit")
        val lemon = entry("e-lemon", "Lemon", categoryLabel = "Citrus Fruit")
        val carrot = entry("e-carrot", "Carrot", categoryLabel = "Vegetable")
        val deck = VocabularyDeck(
            id = "deck-a1",
            title = "A1 Core",
            language = "English",
            levelCode = VocabularyLevel.BEGINNER.code,
            entries = listOf(apple, banana, lemon, carrot)
        )

        val (_, folders1) = VocabularyEngine.ensureFolderPath("English", "Food & Drink > Fruits", emptyList())!!
        val (citrusFolder, folders2) = VocabularyEngine.ensureFolderPath("English", "Food & Drink > Fruits > Citrus", folders1)!!
        val (_, folders3) = VocabularyEngine.ensureFolderPath("English", "Food & Drink > Vegetables", folders2)!!

        val foodId = folders3.first { it.name == "Food & Drink" }.id
        val fruitsId = folders3.first { it.name == "Fruits" }.id
        val vegId = folders3.first { it.name == "Vegetables" }.id

        val links = listOf(
            VocabularyEntryFolderLink(entryId = apple.id, folderId = fruitsId),
            VocabularyEntryFolderLink(entryId = banana.id, folderId = fruitsId),
            VocabularyEntryFolderLink(entryId = lemon.id, folderId = citrusFolder.id),
            VocabularyEntryFolderLink(entryId = carrot.id, folderId = vegId)
        )

        val srs = mapOf(
            "deck-a1" to mapOf(
                apple.id to FlashcardSrsState(
                    blockIndex = 0,
                    repetitions = 4,
                    easeFactor = 2.6f,
                    intervalDays = 30,
                    dueAtMillis = 9_999_999_999_999L,
                    lastReviewedAtMillis = 1_700_000_000_000L,
                    lastRating = SrsRating.EASY,
                    reviewCount = 4,
                    correctCount = 4
                )
            )
        )

        val tree = VocabularyEngine.compileVocabularyFolderTree(
            language = "English",
            decks = listOf(deck),
            folders = folders3,
            links = links,
            srsByDeck = srs,
            nowMillis = 1_700_000_500_000L
        )

        val foodNode = tree.nodeById.getValue(foodId)
        val fruitsNode = tree.nodeById.getValue(fruitsId)
        val citrusNode = tree.nodeById.getValue(citrusFolder.id)

        assertEquals(0, foodNode.directUniqueWords)
        assertEquals(4, foodNode.cumulativeUniqueWords)
        assertEquals(2, fruitsNode.directUniqueWords)
        assertEquals(3, fruitsNode.cumulativeUniqueWords)
        assertEquals(1, citrusNode.directUniqueWords)
        assertEquals(1, fruitsNode.masteredCount)
        assertEquals(2, fruitsNode.dueCount)
        assertEquals(0, tree.unlinkedUniqueWords)

        val directCompiled = VocabularyEngine.compileCustomFolderVocabularyDeck(
            language = "English",
            folderId = fruitsId,
            decks = listOf(deck),
            folders = folders3,
            links = links,
            srsByDeck = srs,
            includeSubfolders = false
        )
        assertEquals(listOf("Apple", "Banana"), directCompiled.virtualDeck.entries.map { it.word })

        val treeCompiled = VocabularyEngine.compileCustomFolderVocabularyDeck(
            language = "English",
            folderId = fruitsId,
            decks = listOf(deck),
            folders = folders3,
            links = links,
            srsByDeck = srs,
            includeSubfolders = true
        )
        assertEquals(listOf("Apple", "Banana", "Lemon"), treeCompiled.virtualDeck.entries.map { it.word })
    }

    @Test
    fun resolveFolderPathsPreview_foldsPluralToExistingFolderAndUsesContextDigestOver100() {
        val (_, initialFolders) = VocabularyEngine.ensureFolderPath("English", "Food & Drink > Fruits", emptyList())!!
        val resolved = VocabularyCategorizationEngine.resolveFolderPathsPreview(
            rawPaths = listOf("Food & Drink > Fruit", "Misc", "Food & Drink > Fruits > Berries"),
            language = "English",
            existingFolders = initialFolders
        )

        assertEquals(2, resolved.size)
        assertFalse(resolved[0].willCreateNew)
        assertEquals("Food & Drink > Fruits", resolved[0].displayPath)
        assertTrue(resolved[1].willCreateNew)
        assertEquals("Food & Drink > Fruits > Berries", resolved[1].displayPath)

        var manyFolders = emptyList<VocabularyFolder>()
        for (i in 1..115) {
            val res = VocabularyEngine.ensureFolderPath(
                "English",
                "Domain${i / 10} > Topic${i / 4} > Leaf$i",
                manyFolders
            )!!
            manyFolders = res.second
        }
        val manyTree = VocabularyEngine.compileVocabularyFolderTree(
            language = "English",
            decks = emptyList(),
            folders = manyFolders,
            links = emptyList(),
            srsByDeck = emptyMap(),
            nowMillis = 1_700_000_000_000L
        )
        val prompt = VocabularyCategorizationEngine.buildCategorizationPrompt(
            language = "English",
            batchEntries = listOf(entry("e1", "Mango")),
            existingFoldersTree = manyTree.allNodesOrdered
        )
        assertTrue(prompt.contains("priority branches out of ${manyTree.allNodesOrdered.size} total folders"))
    }

    @Test
    fun discardExclusionLock_skipsInFutureBatchesUnlessExplicitRecheckPermissionGranted() {
        val apple = entry("e-apple", "Apple")
        val although = entry("e-although", "Although", pos = "Conjunction")
        val mango = entry("e-mango", "Mango")
        val deck = VocabularyDeck(
            id = "deck-1",
            title = "A1 Foundation",
            language = "English",
            levelCode = VocabularyLevel.BEGINNER.code,
            entries = listOf(apple, although, mango)
        )
        val initialSrs = mapOf(
            "deck-1" to mapOf(
                although.id to FlashcardSrsState(
                    blockIndex = 1,
                    repetitions = 2,
                    easeFactor = 2.5f,
                    intervalDays = 6,
                    dueAtMillis = 1_800_000_000_000L,
                    lastReviewedAtMillis = 1_700_000_000_000L,
                    lastRating = SrsRating.GOOD,
                    reviewCount = 2,
                    correctCount = 2
                )
            )
        )

        val batch1 = VocabularyCategorizationEngine.buildCategorizationBatch(
            language = "English",
            decks = listOf(deck),
            folders = emptyList(),
            links = emptyList(),
            exclusions = emptyList(),
            batchSize = 25
        )
        assertEquals(3, batch1.batchEntries.size)

        val resolvedPaths = VocabularyCategorizationEngine.resolveFolderPathsPreview(
            rawPaths = listOf("Food & Drink > Fruits"),
            language = "English",
            existingFolders = emptyList()
        )
        val applied1 = VocabularyCategorizationEngine.applyCategorizationPlan(
            language = "English",
            decks = listOf(deck),
            folders = emptyList(),
            links = emptyList(),
            exclusions = emptyList(),
            acceptedAssignments = listOf(
                CategorizedAssignmentPreview(
                    entry = apple,
                    resolvedPaths = resolvedPaths,
                    categoryLabel = "Fruit",
                    domain = "Food",
                    moveFromParent = false
                )
            ),
            acceptedDiscards = listOf(
                UncategorizableDecisionPreview(
                    entry = although,
                    reason = "Grammatical conjunction"
                )
            ),
            nowMillis = 1_700_001_000_000L
        )

        assertEquals(3, applied1.updatedDecks.first().entries.size)
        assertEquals(6, initialSrs.getValue("deck-1").getValue(although.id).intervalDays)
        assertEquals(1, applied1.updatedExclusions.size)
        assertEquals(0, applied1.updatedExclusions.first().recheckCount)

        val batch2 = VocabularyCategorizationEngine.buildCategorizationBatch(
            language = "English",
            decks = applied1.updatedDecks,
            folders = applied1.updatedFolders,
            links = applied1.updatedLinks,
            exclusions = applied1.updatedExclusions,
            batchSize = 25
        )
        assertEquals(listOf(mango.id), batch2.batchEntries.map { it.id })
        assertEquals(1, batch2.skippedExcludedCount)
        assertEquals(1, batch2.stats.categorizedWords)
        assertEquals(1, batch2.stats.excludedWords)
        assertEquals(1, batch2.stats.remainingEligibleWords)

        val approvedIds = setOf(although.id)
        val batch3 = VocabularyCategorizationEngine.buildCategorizationBatch(
            language = "English",
            decks = applied1.updatedDecks,
            folders = applied1.updatedFolders,
            links = applied1.updatedLinks,
            exclusions = applied1.updatedExclusions,
            batchSize = 25,
            recheckApprovedEntryIds = approvedIds
        )
        assertEquals(listOf(although.id, mango.id), batch3.batchEntries.map { it.id })
        assertEquals(setOf(although.id), batch3.approvedRecheckUsedIds)

        val appliedReDiscard = VocabularyCategorizationEngine.applyCategorizationPlan(
            language = "English",
            decks = applied1.updatedDecks,
            folders = applied1.updatedFolders,
            links = applied1.updatedLinks,
            exclusions = applied1.updatedExclusions,
            acceptedAssignments = emptyList(),
            acceptedDiscards = listOf(
                UncategorizableDecisionPreview(
                    entry = although,
                    reason = "Still grammatical",
                    wasPreviouslyExcluded = true
                )
            ),
            recheckApprovedEntryIds = approvedIds,
            nowMillis = 1_700_002_000_000L
        )
        assertEquals(1, appliedReDiscard.updatedExclusions.first().recheckCount)
    }

    @Test
    fun subcategorization_prependsParentBreadcrumbAndMovesDirectLinksToChildFolders() {
        val orange = entry("e-orange", "Orange")
        val strawberry = entry("e-strawberry", "Strawberry")
        val apple = entry("e-apple", "Apple")
        val deck = VocabularyDeck(
            id = "deck-fruits",
            title = "A1 Fruits",
            language = "English",
            levelCode = VocabularyLevel.BEGINNER.code,
            entries = listOf(orange, strawberry, apple)
        )
        val (fruitsFolder, folders1) = VocabularyEngine.ensureFolderPath("English", "Food & Drink > Fruits", emptyList())!!
        val initialLinks = listOf(
            VocabularyEntryFolderLink(entryId = orange.id, folderId = fruitsFolder.id),
            VocabularyEntryFolderLink(entryId = strawberry.id, folderId = fruitsFolder.id),
            VocabularyEntryFolderLink(entryId = apple.id, folderId = fruitsFolder.id)
        )

        val subBatch = VocabularyCategorizationEngine.buildSubcategorizationBatch(
            language = "English",
            parentFolderId = fruitsFolder.id,
            decks = listOf(deck),
            folders = folders1,
            links = initialLinks,
            batchSize = 25
        )
        assertNotNull(subBatch)
        assertEquals(3, subBatch!!.batchEntries.size)

        val prompt = VocabularyCategorizationEngine.buildSubcategorizationPrompt(
            language = "English",
            parentNode = subBatch.parentNode,
            existingChildFolders = subBatch.existingChildFolders,
            batchEntries = subBatch.batchEntries
        )
        assertTrue(prompt.contains("Food & Drink > Fruits >"))

        val orangePaths = VocabularyCategorizationEngine.resolveFolderPathsPreview(
            rawPaths = listOf("Citrus"),
            language = "English",
            existingFolders = folders1,
            subcategorizeParent = subBatch.parentNode
        )
        assertEquals("Food & Drink > Fruits > Citrus", orangePaths.first().displayPath)

        val berryPaths = VocabularyCategorizationEngine.resolveFolderPathsPreview(
            rawPaths = listOf("Food & Drink > Fruits > Berries"),
            language = "English",
            existingFolders = folders1,
            subcategorizeParent = subBatch.parentNode
        )
        val appleParentPaths = VocabularyCategorizationEngine.resolveFolderPathsPreview(
            rawPaths = listOf("Food & Drink > Fruits"),
            language = "English",
            existingFolders = folders1,
            subcategorizeParent = subBatch.parentNode
        )

        val applied = VocabularyCategorizationEngine.applyCategorizationPlan(
            language = "English",
            decks = listOf(deck),
            folders = folders1,
            links = initialLinks,
            exclusions = emptyList(),
            acceptedAssignments = listOf(
                CategorizedAssignmentPreview(entry = orange, resolvedPaths = orangePaths, categoryLabel = "Citrus Fruit", moveFromParent = true),
                CategorizedAssignmentPreview(entry = strawberry, resolvedPaths = berryPaths, categoryLabel = "Berry", moveFromParent = true),
                CategorizedAssignmentPreview(entry = apple, resolvedPaths = appleParentPaths, categoryLabel = "Pome Fruit", moveFromParent = true)
            ),
            acceptedDiscards = emptyList(),
            subcategorizeParentFolderId = fruitsFolder.id,
            nowMillis = 1_700_005_000_000L
        )

        assertEquals(2, applied.movedFromParentCount)
        val treeAfter = VocabularyEngine.compileVocabularyFolderTree(
            language = "English",
            decks = applied.updatedDecks,
            folders = applied.updatedFolders,
            links = applied.updatedLinks,
            srsByDeck = emptyMap(),
            nowMillis = 1_700_005_000_000L
        )
        val fruitsAfter = treeAfter.nodeById.getValue(fruitsFolder.id)
        assertEquals(1, fruitsAfter.directUniqueWords)
        assertEquals(setOf(apple.id), fruitsAfter.directEntryIds)
        assertEquals(3, fruitsAfter.cumulativeUniqueWords)
        assertEquals(2, fruitsAfter.childCount)
    }
}
