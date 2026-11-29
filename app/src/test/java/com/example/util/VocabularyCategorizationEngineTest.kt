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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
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

        // Generate 115 folders to verify priority digest cap (<= 100 listed + summary footer)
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

        // Relative "Citrus" path auto-prepends parent; "Food & Drink > Fruits" stays direct parent link
        val aiOutput = """
            {
              "items": [
                {"entryId":"e-orange","word":"Orange","status":"CATEGORIZED","folderPaths":["Citrus"],"categoryLabel":"Citrus Fruit"},
                {"entryId":"e-strawberry","word":"Strawberry","status":"CATEGORIZED","folderPaths":["Food & Drink > Fruits > Berries"],"categoryLabel":"Berry"},
                {"entryId":"e-apple","word":"Apple","status":"CATEGORIZED","folderPaths":["Food & Drink > Fruits"],"categoryLabel":"Pome Fruit"}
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
        assertEquals("Food & Drink > Fruits > Citrus", parsed.categorizedItems[0].resolvedPaths.first().displayPath)

        val applied = VocabularyCategorizationEngine.applyCategorizationPlan(
            language = "English",
            decks = listOf(deck),
            folders = folders1,
            links = initialLinks,
            exclusions = emptyList(),
            acceptedAssignments = parsed.categorizedItems,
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
            srsByDeck = emptyMap()
        )
        val fruitsAfter = treeAfter.nodeById.getValue(fruitsFolder.id)
        assertEquals(1, fruitsAfter.directUniqueWords)
        assertEquals(setOf(apple.id), fruitsAfter.directEntryIds)
        assertEquals(3, fruitsAfter.cumulativeUniqueWords)
        assertEquals(2, fruitsAfter.childCount)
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
