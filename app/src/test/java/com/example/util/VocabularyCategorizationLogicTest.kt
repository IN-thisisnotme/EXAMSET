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
import org.junit.Assert.assertNull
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
        val snack = entry("e-snack", "Snack", categoryLabel = "General Food")
        val apple = entry("e-apple", "Apple", categoryLabel = "Fruit")
        val banana = entry("e-banana", "Banana", categoryLabel = "Fruit")
        val carrot = entry("e-carrot", "Carrot", categoryLabel = "Vegetable")
        val deck = VocabularyDeck(
            id = "deck-a1",
            title = "A1 Core",
            language = "English",
            levelCode = VocabularyLevel.BEGINNER.code,
            entries = listOf(snack, apple, banana, carrot)
        )

        val (foodFolder, folders1) = VocabularyEngine.ensureFolderPath("English", "Food & Drink", emptyList())!!
        val (fruitsFolder, folders2) = VocabularyEngine.ensureFolderPath("English", "Food & Drink > Fruits", folders1)!!
        val (vegFolder, folders3) = VocabularyEngine.ensureFolderPath("English", "Food & Drink > Vegetables", folders2)!!

        val (clampedLeaf, clampedFolders) = VocabularyEngine.ensureFolderPath("English", "Food & Drink > Fruits > Citrus", folders3)!!
        assertEquals(fruitsFolder.id, clampedLeaf.id)
        assertEquals(folders3.size, clampedFolders.size)

        val links = listOf(
            VocabularyEntryFolderLink(entryId = snack.id, folderId = foodFolder.id),
            VocabularyEntryFolderLink(entryId = apple.id, folderId = fruitsFolder.id),
            VocabularyEntryFolderLink(entryId = banana.id, folderId = fruitsFolder.id),
            VocabularyEntryFolderLink(entryId = carrot.id, folderId = vegFolder.id)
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
            folders = clampedFolders,
            links = links,
            srsByDeck = srs,
            nowMillis = 1_700_000_500_000L
        )

        val foodNode = tree.nodeById.getValue(foodFolder.id)
        val fruitsNode = tree.nodeById.getValue(fruitsFolder.id)

        assertEquals(1, foodNode.directUniqueWords)
        assertEquals(4, foodNode.cumulativeUniqueWords)
        assertEquals(2, fruitsNode.directUniqueWords)
        assertEquals(2, fruitsNode.cumulativeUniqueWords)
        assertEquals(1, foodNode.masteredCount)
        assertEquals(3, foodNode.dueCount)
        assertEquals(0, tree.unlinkedUniqueWords)

        val directCompiled = VocabularyEngine.compileCustomFolderVocabularyDeck(
            language = "English",
            folderId = foodFolder.id,
            decks = listOf(deck),
            folders = clampedFolders,
            links = links,
            srsByDeck = srs,
            includeSubfolders = false
        )
        assertEquals(listOf("Snack"), directCompiled.virtualDeck.entries.map { it.word })

        val treeCompiled = VocabularyEngine.compileCustomFolderVocabularyDeck(
            language = "English",
            folderId = foodFolder.id,
            decks = listOf(deck),
            folders = clampedFolders,
            links = links,
            srsByDeck = srs,
            includeSubfolders = true
        )
        assertEquals(listOf("Apple", "Banana", "Carrot", "Snack"), treeCompiled.virtualDeck.entries.map { it.word })
    }

    @Test
    fun resolveFolderPathsPreview_foldsPluralToExistingFolderAndUsesContextDigestOver100() {
        val (_, initialFolders) = VocabularyEngine.ensureFolderPath("English", "Food & Drink > Fruits", emptyList())!!
        val resolved = VocabularyCategorizationEngine.resolveFolderPathsPreview(
            rawPaths = listOf("Food & Drink > Fruit", "Misc", "Food & Drink > Fruits > Berries", "Food & Drink > Vegetables"),
            language = "English",
            existingFolders = initialFolders
        )

        assertEquals(2, resolved.size)
        assertFalse(resolved[0].willCreateNew)
        assertEquals("Food & Drink > Fruits", resolved[0].displayPath)
        assertTrue(resolved[1].willCreateNew)
        assertEquals("Food & Drink > Vegetables", resolved[1].displayPath)

        val overflowTags = VocabularyCategorizationEngine.extractOverflowSubChildTags(
            listOf("Food & Drink > Fruits > Berries > Wild")
        )
        assertEquals(listOf("Berries", "Wild"), overflowTags)

        var manyFolders = emptyList<VocabularyFolder>()
        for (i in 1..115) {
            val res = VocabularyEngine.ensureFolderPath(
                "English",
                "Domain${i / 10} > Topic$i",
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
        val carrot = entry("e-carrot", "Carrot")
        val snack = entry("e-snack", "Snack")
        val deck = VocabularyDeck(
            id = "deck-food",
            title = "A1 Food",
            language = "English",
            levelCode = VocabularyLevel.BEGINNER.code,
            entries = listOf(orange, carrot, snack)
        )
        val (foodFolder, folders1) = VocabularyEngine.ensureFolderPath("English", "Food & Drink", emptyList())!!
        val initialLinks = listOf(
            VocabularyEntryFolderLink(entryId = orange.id, folderId = foodFolder.id),
            VocabularyEntryFolderLink(entryId = carrot.id, folderId = foodFolder.id),
            VocabularyEntryFolderLink(entryId = snack.id, folderId = foodFolder.id)
        )

        val subBatch = VocabularyCategorizationEngine.buildSubcategorizationBatch(
            language = "English",
            parentFolderId = foodFolder.id,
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
        assertTrue(prompt.contains("Food & Drink >"))

        val orangePaths = VocabularyCategorizationEngine.resolveFolderPathsPreview(
            rawPaths = listOf("Fruits"),
            language = "English",
            existingFolders = folders1,
            subcategorizeParent = subBatch.parentNode
        )
        assertEquals("Food & Drink > Fruits", orangePaths.first().displayPath)

        val carrotPaths = VocabularyCategorizationEngine.resolveFolderPathsPreview(
            rawPaths = listOf("Food & Drink > Vegetables > Root Veg"),
            language = "English",
            existingFolders = folders1,
            subcategorizeParent = subBatch.parentNode
        )
        assertEquals("Food & Drink > Vegetables", carrotPaths.first().displayPath)
        val carrotOverflowTags = VocabularyCategorizationEngine.extractOverflowSubChildTags(
            rawPaths = listOf("Food & Drink > Vegetables > Root Veg"),
            subcategorizeParent = subBatch.parentNode
        )

        val snackParentPaths = VocabularyCategorizationEngine.resolveFolderPathsPreview(
            rawPaths = listOf("Food & Drink"),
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
                CategorizedAssignmentPreview(entry = orange, resolvedPaths = orangePaths, categoryLabel = "Fruit", moveFromParent = true),
                CategorizedAssignmentPreview(entry = carrot, resolvedPaths = carrotPaths, categoryLabel = "Vegetable", tags = carrotOverflowTags, moveFromParent = true),
                CategorizedAssignmentPreview(entry = snack, resolvedPaths = snackParentPaths, categoryLabel = "Snack", moveFromParent = true)
            ),
            acceptedDiscards = emptyList(),
            subcategorizeParentFolderId = foodFolder.id,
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
        val foodAfter = treeAfter.nodeById.getValue(foodFolder.id)
        assertEquals(1, foodAfter.directUniqueWords)
        assertEquals(setOf(snack.id), foodAfter.directEntryIds)
        assertEquals(3, foodAfter.cumulativeUniqueWords)
        assertEquals(2, foodAfter.childCount)
        val carrotUpdated = applied.updatedDecks.first().entries.first { it.id == carrot.id }
        assertTrue(carrotUpdated.glossaryDetails.vocabTags().contains("Root Veg"))

        // Sub-categorizing a depth-1 child folder is blocked (no child-of-child)
        val fruitsNodeId = applied.updatedFolders.first { it.name == "Fruits" }.id
        assertNull(
            VocabularyCategorizationEngine.buildSubcategorizationBatch(
                language = "English",
                parentFolderId = fruitsNodeId,
                decks = applied.updatedDecks,
                folders = applied.updatedFolders,
                links = applied.updatedLinks,
                batchSize = 25
            )
        )
    }

    @Test
    fun migrateSubChildFoldersToTags_flattensDepth2PlusToDepth1AndPreservesTags() {
        val lemon = entry("e-lemon", "Lemon")
        val deck = VocabularyDeck(
            id = "deck-legacy",
            title = "A1 Legacy",
            language = "English",
            levelCode = VocabularyLevel.BEGINNER.code,
            entries = listOf(lemon.copy(folderIds = listOf("f-citrus")))
        )
        val folders = listOf(
            VocabularyFolder(id = "f-food", language = "English", parentId = null, name = "Food & Drink", canonicalPathKey = "food & drink"),
            VocabularyFolder(id = "f-fruits", language = "English", parentId = "f-food", name = "Fruits", canonicalPathKey = "food & drink > fruit"),
            VocabularyFolder(id = "f-citrus", language = "English", parentId = "f-fruits", name = "Citrus", canonicalPathKey = "food & drink > fruit > citru")
        )
        val links = listOf(
            VocabularyEntryFolderLink(entryId = lemon.id, folderId = "f-citrus", isPrimary = true)
        )

        val migrated = VocabularyCategorizationEngine.migrateSubChildFoldersToTags(
            decks = listOf(deck),
            folders = folders,
            links = links
        )
        assertEquals(1, migrated.consolidatedFoldersCount)
        assertEquals(listOf("f-food", "f-fruits"), migrated.updatedFolders.map { it.id })
        assertEquals("f-fruits", migrated.updatedLinks.first().folderId)
        assertTrue(migrated.updatedDecks.first().entries.first().glossaryDetails.vocabTags().contains("Citrus"))
    }
}
