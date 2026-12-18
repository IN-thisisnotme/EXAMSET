package com.example.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.model.FlashcardSrsState
import com.example.model.RestoreMode
import com.example.model.SrsRating
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyEntryFolderLink
import com.example.model.VocabularyExample
import com.example.model.VocabularyFolder
import com.example.model.VocabularyFolderPathHelper
import com.example.model.VocabularyGlossaryDetails
import com.example.util.VaultArchiveEngine
import com.example.util.WebVaultJsonAdapter
import kotlinx.coroutines.runBlocking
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
@Config(manifest = Config.NONE, sdk = [36])
class VocabularyRepositoryTest {

    private lateinit var context: Context
    private lateinit var tempDir: File
    private lateinit var appPrefs: ExamSetPreferences
    private lateinit var themePrefs: ThemePreferences
    private val dbName = "vocab_repo_test.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getDatabasePath(dbName).delete()
        context.getSharedPreferences("examset_app_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("examset_theme_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        appPrefs = ExamSetPreferences(context)
        themePrefs = ThemePreferences(context)
        tempDir = File(context.cacheDir, "vocab_repo_test_${System.currentTimeMillis()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        context.getDatabasePath(dbName).delete()
        tempDir.deleteRecursively()
    }

    @Test
    fun testMigration12To13_createsAllVocabTablesAndPreservesExistingTables() {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(12) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE `question_papers` (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`title` TEXT NOT NULL, `subject` TEXT NOT NULL, `topic` TEXT NOT NULL, " +
                            "`setNumber` TEXT NOT NULL, `exam` TEXT NOT NULL, `questionCount` INTEGER NOT NULL, " +
                            "`answerKeyCount` INTEGER NOT NULL, `explanationCount` INTEGER NOT NULL, " +
                            "`rawText` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                            "`folderId` TEXT, `rollNumber` TEXT NOT NULL, `bookletNumber` TEXT NOT NULL, " +
                            "`durationMinutes` INTEGER NOT NULL, `positiveMarks` REAL NOT NULL, " +
                            "`negativeMarks` REAL NOT NULL, `unattendedMarks` REAL NOT NULL, `manualCategory` TEXT NOT NULL)"
                    )
                    db.execSQL(
                        "CREATE TABLE `test_attempts` (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `paperId` INTEGER NOT NULL, " +
                            "`answersJson` TEXT NOT NULL, `isSubmitted` INTEGER NOT NULL, `score` REAL NOT NULL, " +
                            "`correctCount` INTEGER NOT NULL, `incorrectCount` INTEGER NOT NULL, " +
                            "`unansweredCount` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, " +
                            "`timeSpentSeconds` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `submittedAt` INTEGER, " +
                            "FOREIGN KEY(`paperId`) REFERENCES `question_papers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                    )
                    db.execSQL(
                        "CREATE TABLE `daily_study_analytics` (" +
                            "`dateString` TEXT NOT NULL PRIMARY KEY, `totalTestTimeSeconds` INTEGER NOT NULL, " +
                            "`testsCompletedCount` INTEGER NOT NULL, `testsStartedCount` INTEGER NOT NULL, " +
                            "`questionsAttemptedCount` INTEGER NOT NULL, `correctAnswersCount` INTEGER NOT NULL, " +
                            "`dailyGoalSeconds` INTEGER NOT NULL, `lastUpdatedTimestamp` INTEGER NOT NULL)"
                    )
                    db.execSQL(
                        "CREATE TABLE `study_notes` (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `folderId` TEXT, " +
                            "`title` TEXT NOT NULL, `subject` TEXT NOT NULL, `course` TEXT NOT NULL, " +
                            "`sourceAi` TEXT NOT NULL, `rawContent` TEXT NOT NULL, `bookmarkedLinesJson` TEXT NOT NULL, " +
                            "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `collectionType` TEXT NOT NULL, " +
                            "`customLabel` TEXT NOT NULL, `linkedPaperId` INTEGER, `formatRuleJson` TEXT NOT NULL, " +
                            "`masteredBlocksJson` TEXT NOT NULL, `syncUid` TEXT NOT NULL)"
                    )
                    db.execSQL(
                        "CREATE TABLE `backup_snapshots` (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `provider` TEXT NOT NULL, " +
                            "`fileName` TEXT NOT NULL, `localPath` TEXT NOT NULL, `remoteFileId` TEXT NOT NULL, " +
                            "`checksumSha256` TEXT NOT NULL, `papersCount` INTEGER NOT NULL, `notesCount` INTEGER NOT NULL, " +
                            "`foldersCount` INTEGER NOT NULL, `attemptsCount` INTEGER NOT NULL, `sizeBytes` INTEGER NOT NULL, " +
                            "`status` TEXT NOT NULL, `details` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                    )
                    db.execSQL("CREATE INDEX `index_test_attempts_paperId` ON `test_attempts` (`paperId`)")
                    db.execSQL("CREATE INDEX `index_test_attempts_paperId_createdAt` ON `test_attempts` (`paperId`, `createdAt`)")
                    db.execSQL("CREATE INDEX `index_question_papers_folderId` ON `question_papers` (`folderId`)")
                    db.execSQL("CREATE INDEX `index_question_papers_bookletNumber` ON `question_papers` (`bookletNumber`)")
                    db.execSQL(
                        "INSERT INTO `question_papers` VALUES " +
                            "(1, 'Existing Paper', 'English', 'Grammar', '01', 'Exam', 10, 10, 10, 'Q1: Test', 1000, 1000, NULL, 'R1', 'B1', 60, 4.0, 1.0, 0.0, '')"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase.close()

        val roomDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17)
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val existingPaper = roomDb.paperDao().getPaperById(1L)
            assertNotNull("Existing v12 papers must survive 12->14 migration", existingPaper)
            assertEquals("Existing Paper", existingPaper?.title)
            assertEquals("CUSTOM", existingPaper?.markingScheme)
            assertEquals(0, roomDb.vocabularyDao().getDeckCount())
        }
        roomDb.close()
    }

    @Test
    fun testPrefsToRoomMigration_linkedProjectionCascade_andO1Mutations() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val existingEntry = VocabularyEntry(
            id = "entry_psych_1",
            word = "Psychometrician",
            partOfSpeech = "noun",
            levelCode = "C1",
            language = "English",
            meaning = "A specialist trained in psychological measurement and testing.",
            examples = listOf(VocabularyExample(context = "Career", sentence = "The psychometrician validated the aptitude battery.")),
            synonyms = listOf("testing specialist"),
            glossaryDetails = VocabularyGlossaryDetails(
                categoryLabel = "Healthcare & Testing Specialist",
                domain = "Psychology",
                attributes = mapOf("Setting" to "Clinic / Research Lab", "Credentials" to "MSc / PhD"),
                relatedTerms = listOf("Psychologist", "Clinician")
            )
        )
        val existingA1Entry = VocabularyEntry(
            id = "entry_apple_a1",
            word = "Apple",
            partOfSpeech = "noun",
            levelCode = "A1",
            language = "English",
            meaning = "A round fruit with crisp flesh."
        )
        val deckC1 = VocabularyDeck(
            id = "deck_en_c1",
            title = "English • C1",
            language = "English",
            levelCode = "C1",
            entries = listOf(existingEntry, existingA1Entry)
        )
        appPrefs.saveVocabularyDecks(listOf(deckC1))
        appPrefs.saveAllVocabularySrsMaps(
            mapOf(
                "deck_en_c1" to mapOf(
                    "entry_psych_1" to FlashcardSrsState(blockIndex = 0, repetitions = 2, reviewCount = 4, lastRating = SrsRating.GOOD)
                )
            )
        )

        runBlocking {
            val firstLoad = VocabularyRepository.loadSnapshot(db, appPrefs)
            assertEquals(1, firstLoad.decks.size)
            assertEquals(2, firstLoad.decks.first().entries.size)
            assertEquals(4, firstLoad.srsByDeck["deck_en_c1"]?.get("entry_psych_1")?.reviewCount)
            assertEquals(
                "Clinic / Research Lab",
                firstLoad.decks.first().entries.first { it.id == "entry_psych_1" }.glossaryDetails.attributes["Setting"]
            )

            // Create nested folders & link existing A1/C1 entries via linked projection (no duplicate entries)
            val rootFolder = VocabularyFolder(
                id = "fld_prof",
                language = "English",
                parentId = null,
                name = "Profession",
                canonicalPathKey = VocabularyFolderPathHelper.canonicalSegmentKey("Professions")
            )
            val leafFolder = VocabularyFolder(
                id = "fld_prof_health",
                language = "English",
                parentId = "fld_prof",
                name = "Healthcare",
                canonicalPathKey = VocabularyFolderPathHelper.buildCanonicalPathKey(listOf("Profession", "Healthcare"))
            )
            assertEquals("profession", rootFolder.canonicalPathKey)
            assertEquals("profession > healthcare", leafFolder.canonicalPathKey)

            val link = VocabularyEntryFolderLink(
                entryId = "entry_psych_1",
                folderId = "fld_prof_health",
                isPrimary = true,
                folderNote = "Licensed assessment specialist"
            )
            VocabularyRepository.saveFoldersAndLinks(db, appPrefs, listOf(rootFolder, leafFolder), listOf(link))

            // Verify O(1) SRS & bookmark updates persist in Room
            val nextSrs = FlashcardSrsState(blockIndex = 0, repetitions = 3, reviewCount = 5, lastRating = SrsRating.EASY)
            VocabularyRepository.upsertSrsState(db, appPrefs, "deck_en_c1", "entry_psych_1", nextSrs)
            VocabularyRepository.toggleEntryBookmark(db, appPrefs, "entry_psych_1", true, 9_999L)

            val reloaded = VocabularyRepository.loadSnapshot(db, appPrefs)
            assertEquals(2, reloaded.folders.size)
            assertEquals(1, reloaded.links.size)
            val psych = reloaded.decks.first().entries.first { it.id == "entry_psych_1" }
            assertTrue(psych.isBookmarked)
            assertEquals(listOf("fld_prof_health"), psych.folderIds)
            assertEquals(5, reloaded.srsByDeck["deck_en_c1"]?.get("entry_psych_1")?.reviewCount)

            // Cascade delete check: removing entry_psych_1 keeps entry_apple_a1 and removes orphan cross-ref
            VocabularyRepository.saveDecksSnapshot(
                db,
                appPrefs,
                listOf(deckC1.copy(entries = listOf(existingA1Entry)))
            )
            val afterDelete = VocabularyRepository.loadSnapshot(db, appPrefs)
            assertEquals(1, afterDelete.decks.first().entries.size)
            assertEquals("Apple", afterDelete.decks.first().entries.first().word)
            assertEquals(2, afterDelete.folders.size)
            assertTrue("Cross-ref link must be cleaned when entry removed", afterDelete.links.isEmpty())
        }
        db.close()
    }

    @Test
    fun testVaultZipAndWebJsonRoundTrip_preservesFoldersLinksAndGlossaryDetails() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val rootFolder = VocabularyFolder(
            id = "fld_fruit",
            language = "English",
            parentId = null,
            name = "Fruit",
            canonicalPathKey = "fruit"
        )
        val entryApple = VocabularyEntry(
            id = "w_apple",
            word = "Apple",
            partOfSpeech = "noun",
            levelCode = "A1",
            language = "English",
            meaning = "Edible pome fruit.",
            folderIds = listOf("fld_fruit"),
            glossaryDetails = VocabularyGlossaryDetails(
                categoryLabel = "Fruit",
                domain = "Botany & Food",
                attributes = mapOf("Taste" to "Sweet / Crisp"),
                relatedTerms = listOf("Pear", "Orchard")
            )
        )
        val deck = VocabularyDeck(
            id = "deck_en_a1",
            title = "English • A1",
            language = "English",
            levelCode = "A1",
            entries = listOf(entryApple)
        )
        val links = listOf(VocabularyEntryFolderLink(entryId = "w_apple", folderId = "fld_fruit"))
        val srs = mapOf("deck_en_a1" to mapOf("w_apple" to FlashcardSrsState(blockIndex = 0, reviewCount = 2)))

        runBlocking {
            VocabularyRepository.replaceSnapshot(db, appPrefs, listOf(deck), listOf(rootFolder), links, srs, mirrorToPrefs = true)

            val zipFile = File(tempDir, "vocab_folders.examset.zip")
            VaultArchiveEngine.createVaultArchive(context, db, appPrefs, themePrefs, zipFile)
            val zipPreview = VaultArchiveEngine.inspectLocalFile(zipFile)
            assertTrue(zipPreview.checksumVerified)

            val webJson = WebVaultJsonAdapter.createWebVaultJson(context, db, appPrefs, themePrefs, 1_700_000_000_000L)
            val webFile = File(tempDir, "vocab_folders.examset.json").apply { writeText(webJson, Charsets.UTF_8) }
            val webPreview = VaultArchiveEngine.inspectLocalFile(webFile)
            assertTrue("Web vault SHA-256 verification must pass with folders & links", webPreview.checksumVerified)

            // Wipe and restore from ZIP
            VocabularyRepository.replaceSnapshot(db, appPrefs, emptyList(), emptyList(), emptyList(), emptyMap(), mirrorToPrefs = true)
            VaultArchiveEngine.restoreFromPreview(context, db, appPrefs, themePrefs, zipPreview, RestoreMode.FULL_REPLACE)
            val afterZip = VocabularyRepository.loadSnapshot(db, appPrefs)
            assertEquals(1, afterZip.folders.size)
            assertEquals("Fruit", afterZip.folders.first().name)
            assertEquals(1, afterZip.links.size)
            assertEquals("Sweet / Crisp", afterZip.decks.first().entries.first().glossaryDetails.attributes["Taste"])

            // Wipe and restore from Web JSON
            VocabularyRepository.replaceSnapshot(db, appPrefs, emptyList(), emptyList(), emptyList(), emptyMap(), mirrorToPrefs = true)
            VaultArchiveEngine.restoreFromPreview(context, db, appPrefs, themePrefs, webPreview, RestoreMode.FULL_REPLACE)
            val afterWeb = VocabularyRepository.loadSnapshot(db, appPrefs)
            assertEquals(1, afterWeb.folders.size)
            assertEquals("Fruit", afterWeb.folders.first().name)
            assertEquals(1, afterWeb.links.size)
            assertFalse(afterWeb.decks.first().entries.first().glossaryDetails.isEmpty())
            assertEquals(2, afterWeb.srsByDeck["deck_en_a1"]?.get("w_apple")?.reviewCount)
        }
        db.close()
    }
}
