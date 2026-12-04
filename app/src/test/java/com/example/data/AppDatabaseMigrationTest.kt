package com.example.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [34])
class AppDatabaseMigrationTest {

    private lateinit var context: Context
    private val testDbName = "migration_test.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val dbFile = context.getDatabasePath(testDbName)
        if (dbFile.exists()) {
            dbFile.delete()
        }
    }

    @After
    fun tearDown() {
        val dbFile = context.getDatabasePath(testDbName)
        if (dbFile.exists()) {
            dbFile.delete()
        }
    }

    private fun createRawDatabase(version: Int, onCreate: (SupportSQLiteDatabase) -> Unit): SupportSQLiteDatabase {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(testDbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    onCreate(db)
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        return helper.writableDatabase
    }

    @Test
    fun testSequentialMigration1To5_producesExactRoomSchemaAndPassesValidation() {
        // Step 1: Create a raw v1 database with historical 11-column question_papers (no setNumber)
        val rawDb = createRawDatabase(1) { db ->
            db.execSQL(
                "CREATE TABLE `question_papers` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`subject` TEXT NOT NULL, " +
                    "`topic` TEXT NOT NULL, " +
                    "`exam` TEXT NOT NULL, " +
                    "`questionCount` INTEGER NOT NULL, " +
                    "`answerKeyCount` INTEGER NOT NULL, " +
                    "`explanationCount` INTEGER NOT NULL, " +
                    "`rawText` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL" +
                ")"
            )
            // Insert seed records
            db.execSQL(
                "INSERT INTO `question_papers` (" +
                    "`id`, `title`, `subject`, `topic`, `exam`, `questionCount`, `answerKeyCount`, `explanationCount`, `rawText`, `createdAt`, `updatedAt`" +
                ") VALUES (" +
                    "101, 'Biology Test 1', 'Biology', 'Genetics', 'NEET', 50, 50, 50, 'Q1: What is DNA?', 1000, 2000" +
                ")"
            )
            db.execSQL(
                "INSERT INTO `question_papers` (" +
                    "`id`, `title`, `subject`, `topic`, `exam`, `questionCount`, `answerKeyCount`, `explanationCount`, `rawText`, `createdAt`, `updatedAt`" +
                ") VALUES (" +
                    "102, 'Physics Test 1', 'Physics', 'Mechanics', 'JEE', 30, 30, 30, 'Q1: Force formula?', 3000, 4000" +
                ")"
            )
        }

        // Step 2: Run migrations sequentially: 1->2 ... 10->11, 11->12
        MIGRATION_1_2.migrate(rawDb)
        MIGRATION_2_3.migrate(rawDb)
        MIGRATION_3_4.migrate(rawDb)
        MIGRATION_4_5.migrate(rawDb)
        MIGRATION_5_6.migrate(rawDb)
        MIGRATION_6_7.migrate(rawDb)
        MIGRATION_7_8.migrate(rawDb)
        MIGRATION_8_9.migrate(rawDb)
        MIGRATION_9_10.migrate(rawDb)
        MIGRATION_10_11.migrate(rawDb)
        MIGRATION_11_12.migrate(rawDb)
        MIGRATION_12_13.migrate(rawDb)

        val indexCursor = rawDb.query(
            "SELECT name FROM sqlite_master WHERE type = 'index' AND name IN (" +
                "'index_test_attempts_paperId', " +
                "'index_test_attempts_paperId_createdAt', " +
                "'index_question_papers_folderId', " +
                "'index_question_papers_bookletNumber'" +
            ")"
        )
        val foundIndices = mutableSetOf<String>()
        try {
            while (indexCursor.moveToNext()) {
                foundIndices.add(indexCursor.getString(0))
            }
        } finally {
            indexCursor.close()
        }
        assertEquals(
            setOf(
                "index_test_attempts_paperId",
                "index_test_attempts_paperId_createdAt",
                "index_question_papers_folderId",
                "index_question_papers_bookletNumber"
            ),
            foundIndices
        )
        rawDb.close()

        // Step 3: Open migrated database with Room at Version 13 (triggers RoomOpenDelegate.onValidateSchema)
        val roomDb = Room.databaseBuilder(context, AppDatabase::class.java, testDbName)
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
                MIGRATION_12_13
            )
            .build()

        runBlocking {
            val dao = roomDb.paperDao()
            val paper101 = dao.getPaperById(101)
            assertNotNull("Paper 101 must be preserved", paper101)
            assertEquals("Biology Test 1", paper101?.title)
            assertEquals("Set A", paper101?.setNumber) // Migrated default value
            assertEquals("NEET", paper101?.exam)
            assertEquals(1000L, paper101?.createdAt)
            assertEquals(2000L, paper101?.updatedAt)
            assertNull("folderId default null", paper101?.folderId)
            assertEquals("", paper101?.rollNumber)
            assertEquals("", paper101?.bookletNumber)
            assertEquals("", paper101?.manualCategory)
            assertEquals(60, paper101?.durationMinutes)
            assertEquals(4.0, paper101?.positiveMarks ?: 0.0, 0.001)
            assertEquals(1.0, paper101?.negativeMarks ?: 0.0, 0.001)
            assertEquals(0.0, paper101?.unattendedMarks ?: -1.0, 0.001)

            val paper102 = dao.getPaperById(102)
            assertNotNull("Paper 102 must be preserved", paper102)
            assertEquals("Set A", paper102?.setNumber)

            // Verify test_attempts table accepts queries
            val attempts = dao.getAttemptsForPaper(101)
            assertNotNull(attempts)

            // Verify daily_study_analytics table accepts queries
            val analytics = dao.getDailyAnalytics("2026-10-11")
            assertNull("Analytics row should not exist initially", analytics)

            // Verify study_notes table accepts v9 Knowledge Sets fields
            val noteDao = roomDb.studyNoteDao()
            val insertedNoteId = noteDao.insertStudyNote(
                StudyNoteEntity(
                    folderId = null,
                    title = "Polity One-Liners",
                    subject = "Polity",
                    course = "UPSC CSE",
                    sourceAi = "Gemini",
                    rawContent = "1. **Article 356** -> President's Rule",
                    collectionType = "MULTI_LINER",
                    customLabel = "Constitutional Codex",
                    linkedPaperId = 101L,
                    formatRuleJson = "{\"collectionType\":\"MULTI_LINER\"}",
                    masteredBlocksJson = "[0,1]",
                    syncUid = "sync-polity-1"
                )
            )
            val savedNote = noteDao.getStudyNoteById(insertedNoteId)
            assertNotNull("StudyNoteEntity must be queryable after migration", savedNote)
            assertEquals("Polity One-Liners", savedNote?.title)
            assertEquals("UPSC CSE", savedNote?.course)
            assertEquals("MULTI_LINER", savedNote?.collectionType)
            assertEquals("Constitutional Codex", savedNote?.customLabel)
            assertEquals(101L, savedNote?.linkedPaperId)
            assertEquals("sync-polity-1", savedNote?.syncUid)
            assertEquals(setOf(0, 1), savedNote?.getMasteredIndices())

            // Verify backup_snapshots table created in v9 accepts inserts & queries
            val snapshotDao = roomDb.backupSnapshotDao()
            val snapId = snapshotDao.insertSnapshot(
                BackupSnapshotEntity(
                    provider = "LOCAL_VAULT",
                    fileName = "examset_test.examset.zip",
                    localPath = "/tmp/examset_test.examset.zip",
                    checksumSha256 = "abc123",
                    papersCount = 2,
                    notesCount = 1,
                    foldersCount = 0,
                    attemptsCount = 0,
                    sizeBytes = 2048L,
                    status = "VERIFIED",
                    details = "Verified snapshot"
                )
            )
            val latest = snapshotDao.getLatestSnapshot()
            assertNotNull("BackupSnapshotEntity must be queryable after migration", latest)
            assertEquals(snapId, latest?.id)
            assertEquals("examset_test.examset.zip", latest?.fileName)
        }

        roomDb.close()
    }

    @Test
    fun testUnsupportedSchemaAtVersion1_throwsExceptionAndRollsBack() {
        // Create an incompatible schema (missing rawText and explanationCount)
        val rawDb = createRawDatabase(1) { db ->
            db.execSQL(
                "CREATE TABLE `question_papers` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`subject` TEXT NOT NULL" +
                ")"
            )
        }

        try {
            MIGRATION_1_2.migrate(rawDb)
            fail("Expected IllegalStateException for unsupported schema missing required columns")
        } catch (e: IllegalStateException) {
            assertTrue(
                "Exception message should mention missing required columns",
                e.message?.contains("missing required columns") == true
            )
        } finally {
            rawDb.close()
        }
    }

    @Test
    fun testCascadeDeleteOfAttemptsWhenPaperDeleted() {
        val roomDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        runBlocking {
            val dao = roomDb.paperDao()
            val paperId = dao.insertPaper(
                PaperEntity(
                    id = 1,
                    title = "Chemistry Exam",
                    subject = "Chemistry",
                    topic = "Organic",
                    setNumber = "Set A",
                    exam = "NEET",
                    questionCount = 10,
                    answerKeyCount = 10,
                    explanationCount = 10,
                    rawText = "Raw test content",
                    createdAt = 1000,
                    updatedAt = 1000
                )
            )

            val attemptId = dao.insertAttempt(
                AttemptEntity(
                    id = 10,
                    paperId = paperId,
                    answersJson = "{\"1\":\"A\"}",
                    isSubmitted = false,
                    score = 0.0,
                    correctCount = 0,
                    incorrectCount = 0,
                    unansweredCount = 10,
                    totalQuestions = 10,
                    timeSpentSeconds = 60,
                    createdAt = 1000
                )
            )

            assertNotNull(dao.getAttemptById(attemptId))

            // Delete paper with attempts atomically
            dao.deleteByIdWithAttempts(paperId)

            assertNull("Paper must be deleted", dao.getPaperById(paperId))
            assertNull("Associated attempt must be deleted", dao.getAttemptById(attemptId))
        }
        roomDb.close()
    }

    @Test
    fun testRecordTestStartEvent_incrementsOnlyTestsStarted() {
        val roomDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        runBlocking {
            val dao = roomDb.paperDao()
            val date = "2026-10-11"

            dao.recordTestStartEvent(date, now = 10000L)
            var analytics = dao.getDailyAnalytics(date)
            assertNotNull(analytics)
            assertEquals(1, analytics?.testsStartedCount)
            assertEquals(0, analytics?.testsCompletedCount)
            assertEquals(0, analytics?.questionsAttemptedCount)
            assertEquals(0L, analytics?.totalTestTimeSeconds)

            // Second test start event
            dao.recordTestStartEvent(date, now = 11000L)
            analytics = dao.getDailyAnalytics(date)
            assertEquals(2, analytics?.testsStartedCount)
            assertEquals(0, analytics?.testsCompletedCount)
        }
        roomDb.close()
    }

    @Test
    fun testAddStudyTimeEvent_accumulatesTimeWithoutResetting() {
        val roomDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        runBlocking {
            val dao = roomDb.paperDao()
            val date = "2026-10-11"

            dao.addStudyTimeEvent(date, additionalSeconds = 120L, now = 1000L)
            var analytics = dao.getDailyAnalytics(date)
            assertNotNull(analytics)
            assertEquals(120L, analytics?.totalTestTimeSeconds)

            dao.addStudyTimeEvent(date, additionalSeconds = 300L, now = 2000L)
            analytics = dao.getDailyAnalytics(date)
            assertEquals(420L, analytics?.totalTestTimeSeconds)
        }
        roomDb.close()
    }

    @Test
    fun testSubmitAttemptWithAnalytics_handlesNonexistentAttemptWithoutAlteringAnalytics() {
        val roomDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        runBlocking {
            val dao = roomDb.paperDao()
            val date = "2026-10-11"

            val success = dao.submitAttemptWithAnalytics(
                attemptId = 99999L,
                answersJson = "{\"1\":\"A\"}",
                score = 80.0,
                correctCount = 4,
                incorrectCount = 1,
                unansweredCount = 0,
                timeSpentSeconds = 300L,
                submittedAt = 1000L,
                dateString = date,
                additionalStudyTimeSeconds = 300L,
                answeredQuestionsCount = 5,
                now = 1000L
            )

            assertFalse("Submission of nonexistent attempt must return false", success)
            val analytics = dao.getDailyAnalytics(date)
            assertNull("Analytics must not be created or modified for nonexistent attempt", analytics)
        }
        roomDb.close()
    }

    @Test
    fun testSubmitAttemptWithAnalytics_idempotentAndPreventsDuplicateCounting() {
        val roomDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        runBlocking {
            val dao = roomDb.paperDao()
            val date = "2026-10-11"

            val paperId = dao.insertPaper(
                PaperEntity(
                    id = 1,
                    title = "Mock Exam",
                    subject = "Math",
                    topic = "Algebra",
                    setNumber = "Set A",
                    exam = "JEE",
                    questionCount = 10,
                    answerKeyCount = 10,
                    explanationCount = 10,
                    rawText = "Algebra equations",
                    createdAt = 1000,
                    updatedAt = 1000
                )
            )

            val attemptId = dao.insertAttempt(
                AttemptEntity(
                    id = 1,
                    paperId = paperId,
                    answersJson = "{}",
                    isSubmitted = false,
                    score = 0.0,
                    correctCount = 0,
                    incorrectCount = 0,
                    unansweredCount = 10,
                    totalQuestions = 10,
                    timeSpentSeconds = 0,
                    createdAt = 1000
                )
            )

            // First submission: should succeed and record analytics
            val firstSubmit = dao.submitAttemptWithAnalytics(
                attemptId = attemptId,
                answersJson = "{\"1\":\"A\",\"2\":\"B\"}",
                score = 20.0,
                correctCount = 2,
                incorrectCount = 0,
                unansweredCount = 8,
                timeSpentSeconds = 150L,
                submittedAt = 2000L,
                dateString = date,
                additionalStudyTimeSeconds = 150L,
                answeredQuestionsCount = 2,
                now = 2000L
            )
            assertTrue("First submission must succeed", firstSubmit)

            var analytics = dao.getDailyAnalytics(date)
            assertNotNull(analytics)
            assertEquals(1, analytics?.testsCompletedCount)
            assertEquals(2, analytics?.questionsAttemptedCount)
            assertEquals(2, analytics?.correctAnswersCount)
            assertEquals(150L, analytics?.totalTestTimeSeconds)

            // Second submission of the same attempt: must be rejected and not double-count
            val secondSubmit = dao.submitAttemptWithAnalytics(
                attemptId = attemptId,
                answersJson = "{\"1\":\"A\",\"2\":\"B\"}",
                score = 20.0,
                correctCount = 2,
                incorrectCount = 0,
                unansweredCount = 8,
                timeSpentSeconds = 150L,
                submittedAt = 2500L,
                dateString = date,
                additionalStudyTimeSeconds = 150L,
                answeredQuestionsCount = 2,
                now = 2500L
            )
            assertFalse("Second submission must be rejected as already submitted", secondSubmit)

            // Re-fetch analytics: counts and time must remain exactly as after first submission
            analytics = dao.getDailyAnalytics(date)
            assertNotNull(analytics)
            assertEquals("testsCompletedCount must not double count", 1, analytics?.testsCompletedCount)
            assertEquals("questionsAttemptedCount must not double count", 2, analytics?.questionsAttemptedCount)
            assertEquals("correctAnswersCount must not double count", 2, analytics?.correctAnswersCount)
            assertEquals("totalTestTimeSeconds must not double count", 150L, analytics?.totalTestTimeSeconds)
        }
        roomDb.close()
    }

    @Test
    fun testMigration12To13_vocabularySchemaIndicesUniqueAndCascade() {
        val rawDb = createRawDatabase(12) { db ->
            db.execSQL(
                "CREATE TABLE `question_papers` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`subject` TEXT NOT NULL, " +
                    "`topic` TEXT NOT NULL, " +
                    "`setNumber` TEXT NOT NULL, " +
                    "`exam` TEXT NOT NULL, " +
                    "`questionCount` INTEGER NOT NULL, " +
                    "`answerKeyCount` INTEGER NOT NULL, " +
                    "`explanationCount` INTEGER NOT NULL, " +
                    "`rawText` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, " +
                    "`folderId` TEXT, " +
                    "`rollNumber` TEXT NOT NULL, " +
                    "`bookletNumber` TEXT NOT NULL, " +
                    "`durationMinutes` INTEGER NOT NULL, " +
                    "`positiveMarks` REAL NOT NULL, " +
                    "`negativeMarks` REAL NOT NULL, " +
                    "`manualCategory` TEXT NOT NULL, " +
                    "`unattendedMarks` REAL NOT NULL" +
                ")"
            )
            db.execSQL(
                "CREATE TABLE `test_attempts` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`paperId` INTEGER NOT NULL, " +
                    "`answersJson` TEXT NOT NULL, " +
                    "`isSubmitted` INTEGER NOT NULL, " +
                    "`score` REAL NOT NULL, " +
                    "`correctCount` INTEGER NOT NULL, " +
                    "`incorrectCount` INTEGER NOT NULL, " +
                    "`unansweredCount` INTEGER NOT NULL, " +
                    "`totalQuestions` INTEGER NOT NULL, " +
                    "`timeSpentSeconds` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`submittedAt` INTEGER, " +
                    "FOREIGN KEY(`paperId`) REFERENCES `question_papers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
                ")"
            )
            db.execSQL(
                "CREATE TABLE `daily_study_analytics` (" +
                    "`dateString` TEXT NOT NULL, " +
                    "`totalTestTimeSeconds` INTEGER NOT NULL, " +
                    "`testsCompletedCount` INTEGER NOT NULL, " +
                    "`testsStartedCount` INTEGER NOT NULL, " +
                    "`questionsAttemptedCount` INTEGER NOT NULL, " +
                    "`correctAnswersCount` INTEGER NOT NULL, " +
                    "`dailyGoalSeconds` INTEGER NOT NULL, " +
                    "`lastUpdatedTimestamp` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`dateString`)" +
                ")"
            )
            db.execSQL(
                "CREATE TABLE `study_notes` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`folderId` TEXT, " +
                    "`title` TEXT NOT NULL, " +
                    "`subject` TEXT NOT NULL, " +
                    "`course` TEXT NOT NULL, " +
                    "`sourceAi` TEXT NOT NULL, " +
                    "`rawContent` TEXT NOT NULL, " +
                    "`bookmarkedLinesJson` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, " +
                    "`collectionType` TEXT NOT NULL, " +
                    "`customLabel` TEXT NOT NULL, " +
                    "`linkedPaperId` INTEGER, " +
                    "`formatRuleJson` TEXT NOT NULL, " +
                    "`masteredBlocksJson` TEXT NOT NULL, " +
                    "`syncUid` TEXT NOT NULL" +
                ")"
            )
            db.execSQL(
                "CREATE TABLE `backup_snapshots` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`provider` TEXT NOT NULL, " +
                    "`fileName` TEXT NOT NULL, " +
                    "`localPath` TEXT NOT NULL, " +
                    "`remoteFileId` TEXT NOT NULL, " +
                    "`checksumSha256` TEXT NOT NULL, " +
                    "`papersCount` INTEGER NOT NULL, " +
                    "`notesCount` INTEGER NOT NULL, " +
                    "`foldersCount` INTEGER NOT NULL, " +
                    "`attemptsCount` INTEGER NOT NULL, " +
                    "`sizeBytes` INTEGER NOT NULL, " +
                    "`status` TEXT NOT NULL, " +
                    "`details` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL" +
                ")"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_test_attempts_paperId` ON `test_attempts` (`paperId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_test_attempts_paperId_createdAt` ON `test_attempts` (`paperId`, `createdAt`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_question_papers_folderId` ON `question_papers` (`folderId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_question_papers_bookletNumber` ON `question_papers` (`bookletNumber`)")
        }

        MIGRATION_12_13.migrate(rawDb)

        val expectedVocabIndices = setOf(
            "index_vocab_decks_language_level",
            "index_vocab_entries_deckId",
            "index_vocab_entries_language_level",
            "index_vocab_entries_wordKey",
            "index_vocab_entries_spellingKey",
            "index_vocab_folders_lang_parent",
            "index_vocab_folders_lang_canonical",
            "index_vocab_entry_folders_entryId",
            "index_vocab_entry_folders_folderId",
            "index_vocab_srs_dueAt",
            "index_vocab_srs_entryId"
        )
        val indexCursor = rawDb.query(
            "SELECT name FROM sqlite_master WHERE type = 'index' AND name LIKE 'index_vocab_%'"
        )
        val foundVocabIndices = mutableSetOf<String>()
        try {
            while (indexCursor.moveToNext()) {
                foundVocabIndices.add(indexCursor.getString(0))
            }
        } finally {
            indexCursor.close()
        }
        assertEquals(expectedVocabIndices, foundVocabIndices)
        rawDb.close()

        val roomDb = Room.databaseBuilder(context, AppDatabase::class.java, testDbName)
            .addMigrations(MIGRATION_12_13)
            .build()

        runBlocking {
            val vocabDao = roomDb.vocabularyDao()
            val deck = VocabDeckEntity(
                id = "deck-en-1",
                title = "GRE High Frequency",
                language = "English",
                languageVariant = "US",
                translationLanguage = "Hindi",
                levelCode = "C1",
                customLevelLabel = "",
                domain = "Academic",
                createdAt = 1000L,
                updatedAt = 1000L
            )
            vocabDao.insertDecks(listOf(deck))

            val entry = VocabEntryEntity(
                id = "entry-1",
                deckId = deck.id,
                language = "English",
                languageVariant = "US",
                translationLanguage = "Hindi",
                levelCode = "C1",
                customLevelLabel = "",
                word = "Ephemeral",
                normalizedWordKey = "ephemeral",
                canonicalSpellingKey = "ephemeral",
                pronunciation = "/ɪˈfɛmərəl/",
                partOfSpeech = "adjective",
                meaning = "Lasting for a very short time",
                translation = "क्षणिक",
                examplesJson = "[]",
                synonymsJson = "[]",
                antonymsJson = "[]",
                collocationsJson = "[]",
                usageNote = "",
                glossaryDetailsJson = "",
                isBookmarked = false,
                createdAt = 1000L,
                updatedAt = 1000L
            )
            vocabDao.insertEntries(listOf(entry))

            val folder = VocabFolderEntity(
                id = "folder-1",
                language = "English",
                parentId = null,
                name = "Literary",
                canonicalPathKey = "literary",
                aliasesJson = "[]",
                description = "Literary vocabulary",
                sortOrder = 0,
                createdAt = 1000L,
                updatedAt = 1000L
            )
            vocabDao.insertFolder(folder)
            vocabDao.insertEntryFolderLink(
                VocabEntryFolderCrossRef(
                    entryId = entry.id,
                    folderId = folder.id,
                    isPrimary = true,
                    folderNote = "",
                    assignedAt = 1000L
                )
            )
            vocabDao.upsertSrsState(
                VocabSrsEntity(
                    deckId = deck.id,
                    entryId = entry.id,
                    repetitions = 1,
                    easeFactor = 2.5f,
                    intervalDays = 1,
                    dueAtMillis = 2000L,
                    lastReviewedAtMillis = 1000L,
                    lapses = 0,
                    lastRating = "GOOD",
                    reviewCount = 1,
                    correctCount = 1
                )
            )

            assertEquals(1, vocabDao.getDeckCount())
            assertEquals(1, vocabDao.getEntryCount())
            assertEquals(1, vocabDao.getAllFoldersOnce().size)
            assertEquals(1, vocabDao.getAllEntryFolderLinksOnce().size)
            assertEquals(1, vocabDao.getAllSrsOnce().size)

            // Deleting deck cascades to vocab_entries and vocab_entry_folders via FK constraints
            vocabDao.deleteDeckById(deck.id)
            assertEquals(0, vocabDao.getDeckCount())
            assertEquals(0, vocabDao.getEntryCount())
            assertEquals(0, vocabDao.getAllEntryFolderLinksOnce().size)
        }
        roomDb.close()
    }
}
