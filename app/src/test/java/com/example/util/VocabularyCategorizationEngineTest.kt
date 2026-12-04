package com.example.util

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.ExamSetPreferences
import com.example.data.ThemePreferences
import com.example.data.VocabularyRepository
import com.example.model.FlashcardSrsState
import com.example.model.RestoreMode
import com.example.model.SrsRating
import com.example.model.VocabularyCategorizationExclusion
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyEntryFolderLink
import com.example.model.VocabularyFolder
import com.example.model.VocabularyGlossaryDetails
import com.example.model.VocabularyLevel
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VocabularyCategorizationEngineTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var appPrefs: ExamSetPreferences
    private lateinit var themePrefs: ThemePreferences
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        appPrefs = ExamSetPreferences(context)
        themePrefs = ThemePreferences(context)
        appPrefs.saveVocabCategorizationExclusions(emptyList())
        appPrefs.saveVocabularyFolders(emptyList())
        appPrefs.saveVocabularyEntryFolderLinks(emptyList())
        tempDir = File(context.cacheDir, "vocab_cat_test_${System.currentTimeMillis()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        db.close()
        tempDir.deleteRecursively()
    }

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

        // Attempting 3rd-level path creation clamps at max depth 2 ("Food & Drink > Fruits")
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

        // "Food & Drink > Fruits > Berries" clamps cleanly onto existing "Food & Drink > Fruits" (deduped)
        assertEquals(2, resolved.size)
        assertFalse(resolved[0].willCreateNew)
        assertEquals("Food & Drink > Fruits", resolved[0].displayPath)
        assertTrue(resolved[1].willCreateNew)
        assertEquals("Food & Drink > Vegetables", resolved[1].displayPath)

        // Generate 115 2-level folders to verify priority digest cap (<= 100 listed + summary footer)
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
            srsByDeck = emptyMap()
        )
        val prompt = VocabularyCategorizationEngine.buildCategorizationPrompt(
            language = "English",
            batchEntries = listOf(entry("e1", "Mango")),
            existingFoldersTree = manyTree.allNodesOrdered
        )
        assertTrue(prompt.contains("priority branches out of ${manyTree.allNodesOrdered.size} total folders"))
    }

    @Test
    fun parseCategorizationResponse_matchesMultiSignalAndSalvagesTruncatedJson() {
        val e1 = entry("id-1", "Apple")
        val e2 = entry("id-2", "Café")
        val e3 = entry("id-3", "Psycho-pathic", pos = "Adjective")
        val e4 = entry("id-4", "Mango")
        val e5 = entry("id-5", "Although", pos = "Conjunction")
        val batch = listOf(e1, e2, e3, e4, e5)

        val (_, existingFolders) = VocabularyEngine.ensureFolderPath("English", "Food & Drink > Fruits", emptyList())!!

        // Truncated JSON missing closing wrapper array/object brackets after item 4
        val truncatedRaw = """
            ```json
            {"items":[
              {"index":1,"entryId":"id-1","word":"Apple","status":"CATEGORIZED","folderPaths":["Food & Drink > Fruit"],"categoryLabel":"Fruit","domain":"Food"},
              {"entryId":"wrong-id","word":"cafe","status":"CATEGORIZED","folderPaths":["Food & Drink > Places"],"categoryLabel":"Venue"},
              {"word":"psychopathic","status":"CATEGORIZED","folderPaths":["Psychology > Traits"],"categoryLabel":"Trait"},
              {"index":4,"entryId":"stale-id","word":"Mango","status":"CATEGORIZED","folderPaths":["Food & Drink > Fruits"]},
              {"index":5,"entryId":"id-5","word":"Although","status":"UNCATEGORIZABLE","folderPaths":[
        """.trimIndent()

        val preview = VocabularyCategorizationEngine.parseCategorizationResponse(
            rawResponse = truncatedRaw,
            batchEntries = batch,
            language = "English",
            existingFolders = existingFolders
        )

        assertTrue(preview.wasTruncatedSalvage)
        assertEquals(4, preview.totalRawObjectsParsed)
        assertEquals(4, preview.categorizedItems.size)
        assertEquals(listOf("id-1", "id-2", "id-3", "id-4"), preview.categorizedItems.map { it.entry.id })
        assertEquals("entryId", preview.categorizedItems[0].matchSource)
        assertEquals("Food & Drink > Fruits", preview.categorizedItems[0].resolvedPaths.first().displayPath)
        assertFalse(preview.categorizedItems[0].resolvedPaths.first().willCreateNew)
        assertEquals("wordKey", preview.categorizedItems[1].matchSource)
        assertEquals("canonicalSpelling", preview.categorizedItems[2].matchSource)
        assertEquals("index", preview.categorizedItems[3].matchSource)
        assertEquals(listOf("id-5"), preview.missingBatchEntries.map { it.id })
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

        val aiResponse1 = JSONObject().apply {
            put("items", JSONArray().apply {
                put(JSONObject().apply {
                    put("entryId", apple.id)
                    put("word", "Apple")
                    put("status", "CATEGORIZED")
                    put("folderPaths", JSONArray().put("Food & Drink > Fruits"))
                    put("categoryLabel", "Fruit")
                    put("domain", "Food")
                })
                put(JSONObject().apply {
                    put("entryId", although.id)
                    put("word", "Although")
                    put("status", "UNCATEGORIZABLE")
                    put("folderPaths", JSONArray())
                    put("reason", "Grammatical conjunction")
                })
            })
        }.toString()

        val parsed1 = VocabularyCategorizationEngine.parseCategorizationResponse(
            rawResponse = aiResponse1,
            batchEntries = batch1.batchEntries,
            language = "English",
            existingFolders = emptyList()
        )
        assertEquals(1, parsed1.categorizedItems.size)
        assertEquals(1, parsed1.discardedItems.size)

        val applied1 = VocabularyCategorizationEngine.applyCategorizationPlan(
            language = "English",
            decks = listOf(deck),
            folders = emptyList(),
            links = emptyList(),
            exclusions = emptyList(),
            acceptedAssignments = parsed1.categorizedItems,
            acceptedDiscards = parsed1.discardedItems,
            nowMillis = 1_700_001_000_000L
        )

        // Deck level/count and SM-2 SRS remain completely untouched when a word is discarded
        assertEquals(3, applied1.updatedDecks.first().entries.size)
        assertEquals(6, initialSrs.getValue("deck-1").getValue(although.id).intervalDays)
        assertEquals(1, applied1.updatedExclusions.size)
        assertEquals(0, applied1.updatedExclusions.first().recheckCount)

        // Future batch skips discarded word automatically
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

        // Explicit recheck permission unlocks "Although" into batch3 and increments recheckCount if discarded again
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

        val parsedReDiscard = VocabularyCategorizationEngine.parseCategorizationResponse(
            rawResponse = """{"items":[{"entryId":"${although.id}","word":"Although","status":"UNCATEGORIZABLE","folderPaths":[],"reason":"Still grammatical"}]}""",
            batchEntries = batch3.batchEntries,
            language = "English",
            existingFolders = applied1.updatedFolders,
            existingExclusions = applied1.updatedExclusions
        )
        val appliedReDiscard = VocabularyCategorizationEngine.applyCategorizationPlan(
            language = "English",
            decks = applied1.updatedDecks,
            folders = applied1.updatedFolders,
            links = applied1.updatedLinks,
            exclusions = applied1.updatedExclusions,
            acceptedAssignments = emptyList(),
            acceptedDiscards = parsedReDiscard.discardedItems,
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

        // Relative "Fruits" path auto-prepends parent; 3rd-level "Vegetables > Root Veg" caps at "Food & Drink > Vegetables" and emits #Root Veg
        val aiOutput = """
            {
              "items": [
                {"entryId":"e-orange","word":"Orange","status":"CATEGORIZED","folderPaths":["Fruits"],"categoryLabel":"Fruit"},
                {"entryId":"e-carrot","word":"Carrot","status":"CATEGORIZED","folderPaths":["Food & Drink > Vegetables > Root Veg"],"categoryLabel":"Vegetable"},
                {"entryId":"e-snack","word":"Snack","status":"CATEGORIZED","folderPaths":["Food & Drink"],"categoryLabel":"Snack"}
              ]
            }
        """.trimIndent()

        val parsed = VocabularyCategorizationEngine.parseCategorizationResponse(
            rawResponse = aiOutput,
            batchEntries = subBatch.batchEntries,
            language = "English",
            existingFolders = folders1,
            subcategorizeParent = subBatch.parentNode
        )
        assertEquals(3, parsed.categorizedItems.size)
        assertEquals("Food & Drink > Fruits", parsed.categorizedItems[0].resolvedPaths.first().displayPath)
        assertEquals("Food & Drink > Vegetables", parsed.categorizedItems[1].resolvedPaths.first().displayPath)
        assertTrue(parsed.categorizedItems[1].tags.contains("Root Veg"))

        val applied = VocabularyCategorizationEngine.applyCategorizationPlan(
            language = "English",
            decks = listOf(deck),
            folders = folders1,
            links = initialLinks,
            exclusions = emptyList(),
            acceptedAssignments = parsed.categorizedItems,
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
            srsByDeck = emptyMap()
        )
        val foodAfter = treeAfter.nodeById.getValue(foodFolder.id)
        assertEquals(1, foodAfter.directUniqueWords)
        assertEquals(setOf(snack.id), foodAfter.directEntryIds)
        assertEquals(3, foodAfter.cumulativeUniqueWords)
        assertEquals(2, foodAfter.childCount)

        // Sub-categorizing a depth-1 child folder is blocked (no child-of-child)
        val fruitsNodeId = applied.updatedFolders.first { it.name == "Fruits" }.id
        val blockedChildBatch = VocabularyCategorizationEngine.buildSubcategorizationBatch(
            language = "English",
            parentFolderId = fruitsNodeId,
            decks = applied.updatedDecks,
            folders = applied.updatedFolders,
            links = applied.updatedLinks,
            batchSize = 25
        )
        assertNull(blockedChildBatch)
    }

    @Test
    fun migrateSubChildFoldersToTags_flattensLegacyDepth2PlusFoldersIntoDepth1AncestorAndPreservesTagsAndSrs() {
        val lemon = entry("e-lemon", "Lemon", categoryLabel = "Citrus")
        val deck = VocabularyDeck(
            id = "deck-legacy",
            title = "A1 Legacy",
            language = "English",
            levelCode = VocabularyLevel.BEGINNER.code,
            entries = listOf(lemon.copy(folderIds = listOf("f-meyer")))
        )
        val legacyFolders = listOf(
            VocabularyFolder(id = "f-food", language = "English", parentId = null, name = "Food & Drink", canonicalPathKey = "food & drink"),
            VocabularyFolder(id = "f-fruits", language = "English", parentId = "f-food", name = "Fruits", canonicalPathKey = "food & drink > fruit"),
            VocabularyFolder(id = "f-citrus", language = "English", parentId = "f-fruits", name = "Citrus", canonicalPathKey = "food & drink > fruit > citru"),
            VocabularyFolder(id = "f-meyer", language = "English", parentId = "f-citrus", name = "Meyer Lemon", canonicalPathKey = "food & drink > fruit > citru > meyer lemon")
        )
        val legacyLinks = listOf(
            VocabularyEntryFolderLink(entryId = lemon.id, folderId = "f-meyer", isPrimary = true, folderNote = "Sour yellow fruit")
        )

        val outcome = VocabularyCategorizationEngine.migrateSubChildFoldersToTags(
            decks = listOf(deck),
            folders = legacyFolders,
            links = legacyLinks,
            nowMillis = 1_700_009_000_000L
        )

        assertEquals(2, outcome.consolidatedFoldersCount)
        assertEquals(listOf("f-food", "f-fruits"), outcome.updatedFolders.map { it.id })
        assertEquals(1, outcome.updatedLinks.size)
        assertEquals("f-fruits", outcome.updatedLinks.first().folderId)
        assertEquals("Sour yellow fruit", outcome.updatedLinks.first().folderNote)
        val migratedEntry = outcome.updatedDecks.first().entries.first()
        assertEquals(listOf("f-fruits"), migratedEntry.folderIds)
        assertTrue(migratedEntry.glossaryDetails.vocabTags().containsAll(listOf("Citrus", "Meyer Lemon")))

        // Idempotent second run produces zero further changes
        val secondRun = VocabularyCategorizationEngine.migrateSubChildFoldersToTags(
            decks = outcome.updatedDecks,
            folders = outcome.updatedFolders,
            links = outcome.updatedLinks
        )
        assertEquals(0, secondRun.consolidatedFoldersCount)
    }

    @Test
    fun vaultBackupAndWebVaultRoundTrip_preserveFoldersLinksAndExclusions() = runBlocking {
        val apple = entry("e-apple", "Apple", categoryLabel = "Fruit")
        val whereas = entry("e-whereas", "Whereas", pos = "Conjunction")
        val deck = VocabularyDeck(
            id = "deck-vault",
            title = "A1 Vault Set",
            language = "English",
            levelCode = VocabularyLevel.BEGINNER.code,
            entries = listOf(apple, whereas)
        )
        val (fruitsFolder, folders) = VocabularyEngine.ensureFolderPath("English", "Food & Drink > Fruits", emptyList())!!
        val links = listOf(VocabularyEntryFolderLink(entryId = apple.id, folderId = fruitsFolder.id))
        val exclusions = listOf(
            VocabularyCategorizationExclusion(
                id = "ex-1",
                entryId = whereas.id,
                language = "English",
                wordKey = "whereas",
                word = "Whereas",
                reason = "Grammatical conjunction",
                discardedAt = 1_700_000_123_000L,
                recheckCount = 2
            )
        )

        VocabularyRepository.replaceSnapshot(
            db = db,
            appPrefs = appPrefs,
            decks = listOf(deck),
            folders = folders,
            links = links,
            srsByDeck = emptyMap(),
            mirrorToPrefs = true
        )
        appPrefs.saveVocabCategorizationExclusions(exclusions)

        // 1. Export Web v5 vault JSON and inspect presence of vocabulary folders, links, and exclusions
        val webJson = WebVaultExportBuilder.createWebVaultJson(context, db, appPrefs, themePrefs, nowMillis = 1_700_010_000_000L)
        val webFile = File(tempDir, "export.examset.json").apply { writeText(webJson, Charsets.UTF_8) }
        val webPreview = WebVaultJsonAdapter.inspectWebVaultJson(webFile, webJson, "export.examset.json")
        assertTrue(webPreview.checksumVerified)

        // 2. Export Android ZIP vault, clear local DB/prefs, and restore cleanly
        val zipFile = File(tempDir, "backup.examset.zip")
        VaultArchiveEngine.createVaultArchive(context, db, appPrefs, themePrefs, zipFile)
        val zipPreview = VaultArchiveEngine.inspectLocalFile(zipFile, "backup.examset.zip")
        assertTrue(zipPreview.checksumVerified)

        VocabularyRepository.replaceSnapshot(db, appPrefs, emptyList(), emptyList(), emptyList(), emptyMap(), mirrorToPrefs = true)
        appPrefs.saveVocabCategorizationExclusions(emptyList())

        VaultArchiveEngine.restoreFromPreview(context, db, appPrefs, themePrefs, zipPreview, RestoreMode.FULL_REPLACE)

        val restoredSnapshot = VocabularyRepository.loadSnapshot(db, appPrefs)
        val restoredExclusions = appPrefs.getVocabCategorizationExclusions()
        assertEquals(2, restoredSnapshot.folders.size)
        assertEquals(1, restoredSnapshot.links.size)
        assertEquals(1, restoredExclusions.size)
        assertEquals("whereas", restoredExclusions.first().wordKey)
        assertEquals(2, restoredExclusions.first().recheckCount)

        // 3. Clear again and verify Web JSON v5 restore brings folders, links, and exclusions back
        VocabularyRepository.replaceSnapshot(db, appPrefs, emptyList(), emptyList(), emptyList(), emptyMap(), mirrorToPrefs = true)
        appPrefs.saveVocabCategorizationExclusions(emptyList())

        VaultArchiveEngine.restoreFromPreview(context, db, appPrefs, themePrefs, webPreview, RestoreMode.FULL_REPLACE)
        val webRestoredSnapshot = VocabularyRepository.loadSnapshot(db, appPrefs)
        val webRestoredExclusions = appPrefs.getVocabCategorizationExclusions()
        assertEquals(2, webRestoredSnapshot.folders.size)
        assertEquals(1, webRestoredSnapshot.links.size)
        assertEquals(1, webRestoredExclusions.size)
        assertEquals("whereas", webRestoredExclusions.first().wordKey)
        assertEquals(2, webRestoredExclusions.first().recheckCount)
    }
}
