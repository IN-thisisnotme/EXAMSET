package com.example.util

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.ExamSetPreferences
import com.example.data.PaperEntity
import com.example.data.StudyNoteEntity
import com.example.data.ThemePreferences
import com.example.data.VocabularyRepository
import com.example.model.ExamCountdownTarget
import com.example.model.FlashcardSrsState
import com.example.model.KnowledgeCollectionType
import com.example.model.KnowledgeFormatRule
import com.example.model.KnowledgeTransformAction
import com.example.model.McqQuestion
import com.example.model.MsqScoringPolicy
import com.example.model.QuestionOptions
import com.example.model.RestoreMode
import com.example.model.SrsRating
import com.example.model.VocabularyCategorizationExclusion
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyEntryFolderLink
import com.example.model.VocabularyFolder
import com.example.model.VocabularyFolderPathHelper
import com.example.model.VocabularyGlossaryDetails
import com.example.model.VocabularyLevel
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CrossPlatformGoldenParityTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var appPrefs: ExamSetPreferences
    private lateinit var themePrefs: ThemePreferences
    private lateinit var tempDir: File
    private lateinit var golden: JSONObject

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        appPrefs = ExamSetPreferences(context)
        themePrefs = ThemePreferences(context)
        appPrefs.saveCustomFolders(emptyList())
        appPrefs.saveVocabularyFolders(emptyList())
        appPrefs.saveVocabularyEntryFolderLinks(emptyList())
        appPrefs.saveVocabCategorizationExclusions(emptyList())
        tempDir = File(context.cacheDir, "golden_parity_${System.currentTimeMillis()}").apply { mkdirs() }

        val fixtureText = javaClass.classLoader
            ?.getResourceAsStream("golden/examset_golden_v1.json")
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: error("Missing golden/examset_golden_v1.json test resource")
        golden = JSONObject(fixtureText)
    }

    @After
    fun tearDown() {
        db.close()
        tempDir.deleteRecursively()
    }

    private fun parseOptions(obj: JSONObject): QuestionOptions = QuestionOptions(
        a = obj.getString("a"),
        b = obj.getString("b"),
        c = obj.getString("c"),
        d = obj.getString("d")
    )

    @Test
    fun golden_answerKeyMatcher_parity() {
        val cases = golden.getJSONObject("answerKeyCases")

        val singleJson = cases.getJSONObject("singleChoice")
        val singleQ = McqQuestion(
            num = singleJson.getInt("num"),
            question = singleJson.getString("question"),
            options = parseOptions(singleJson.getJSONObject("options")),
            correctAnswer = singleJson.getString("correctAnswer"),
            questionType = singleJson.getString("questionType")
        )
        assertEquals(singleJson.getBoolean("expectedIsMultiSelect"), AnswerKeyMatcher.isMultiSelect(singleQ))

        val singleEvals = singleJson.getJSONArray("evaluations")
        for (i in 0 until singleEvals.length()) {
            val ev = singleEvals.getJSONObject(i)
            val result = AnswerKeyMatcher.scoreQuestion(
                question = singleQ.copy(isNeutralized = ev.getBoolean("neutralized")),
                userAnswer = ev.getString("userAnswer"),
                positiveMarks = singleJson.getDouble("positiveMarks"),
                negativeMarks = singleJson.getDouble("negativeMarks"),
                unattendedMarks = singleJson.getDouble("unattendedMarks"),
                msqPolicy = MsqScoringPolicy.fromCode(ev.getString("policy"))
            )
            assertEquals(ev.getString("expectedStatus"), result.status.name)
            assertEquals(ev.getDouble("expectedMarks"), result.marks, 0.001)
        }

        val upscJson = cases.getJSONObject("upscStatementSingleChoice")
        val upscQ = McqQuestion(
            num = upscJson.getInt("num"),
            question = upscJson.getString("question"),
            options = parseOptions(upscJson.getJSONObject("options")),
            correctAnswer = upscJson.getString("correctAnswer"),
            questionType = upscJson.getString("questionType")
        )
        assertEquals(upscJson.getBoolean("expectedIsMultiSelect"), AnswerKeyMatcher.isMultiSelect(upscQ))

        val msqJson = cases.getJSONObject("multiSelect")
        val msqQ = McqQuestion(
            num = msqJson.getInt("num"),
            question = msqJson.getString("question"),
            options = parseOptions(msqJson.getJSONObject("options")),
            correctAnswer = msqJson.getString("correctAnswer"),
            questionType = msqJson.getString("questionType")
        )
        assertEquals(msqJson.getBoolean("expectedIsMultiSelect"), AnswerKeyMatcher.isMultiSelect(msqQ))
        assertEquals(
            msqJson.getString("expectedNormalizedKey"),
            AnswerKeyMatcher.normalizeKey("d, a, c")
        )

        val msqEvals = msqJson.getJSONArray("evaluations")
        for (i in 0 until msqEvals.length()) {
            val ev = msqEvals.getJSONObject(i)
            val result = AnswerKeyMatcher.scoreQuestion(
                question = msqQ,
                userAnswer = ev.getString("userAnswer"),
                positiveMarks = msqJson.getDouble("positiveMarks"),
                negativeMarks = msqJson.getDouble("negativeMarks"),
                unattendedMarks = msqJson.getDouble("unattendedMarks"),
                msqPolicy = MsqScoringPolicy.fromCode(ev.getString("policy"))
            )
            assertEquals(ev.getString("expectedStatus"), result.status.name)
            assertEquals(ev.getDouble("expectedMarks"), result.marks, 0.001)
        }
    }

    @Test
    fun golden_spacedRepetition_parity() {
        val srs = golden.getJSONObject("srsCases")
        val t0 = srs.getLong("baseNowMillis")
        val dayMs = srs.getLong("dayMillis")
        assertEquals(dayMs, SpacedRepetitionEngine.DAY_MILLIS)

        val chain = srs.getJSONArray("goodChain")
        var state: FlashcardSrsState? = null
        for (i in 0 until chain.length()) {
            val step = chain.getJSONObject(i)
            val at = t0 + step.getLong("atOffsetDays") * dayMs
            state = SpacedRepetitionEngine.computeNextState(
                current = state,
                blockIndex = 1,
                rating = SrsRating.valueOf(step.getString("rating")),
                nowMillis = at
            )
            assertEquals(step.getInt("expectedReps"), state.repetitions)
            assertEquals(step.getInt("expectedIntervalDays"), state.intervalDays)
            assertEquals(step.getDouble("expectedEase").toFloat(), state.easeFactor, 0.001f)
            assertEquals(step.getBoolean("expectedMastered"), SpacedRepetitionEngine.isMasteredBySrs(state))
        }

        val againJson = srs.getJSONObject("againFromLowEase")
        val init = againJson.getJSONObject("initial")
        val exp = againJson.getJSONObject("expected")
        val lowEase = FlashcardSrsState(
            blockIndex = init.getInt("blockIndex"),
            repetitions = init.getInt("repetitions"),
            easeFactor = init.getDouble("easeFactor").toFloat(),
            intervalDays = init.getInt("intervalDays"),
            dueAtMillis = t0,
            lapses = init.getInt("lapses"),
            reviewCount = init.getInt("reviewCount"),
            correctCount = init.getInt("correctCount")
        )
        val afterAgain = SpacedRepetitionEngine.computeNextState(lowEase, init.getInt("blockIndex"), SrsRating.AGAIN, t0)
        assertEquals(exp.getInt("repetitions"), afterAgain.repetitions)
        assertEquals(exp.getInt("intervalDays"), afterAgain.intervalDays)
        assertEquals(exp.getInt("lapses"), afterAgain.lapses)
        assertEquals(exp.getDouble("easeFactor").toFloat(), afterAgain.easeFactor, 0.001f)
        assertEquals(t0 + exp.getLong("dueAtOffsetMillis"), afterAgain.dueAtMillis)
        assertEquals(exp.getInt("reviewCount"), afterAgain.reviewCount)
        assertEquals(exp.getInt("correctCount"), afterAgain.correctCount)

        val hardExp = srs.getJSONObject("hardInitial")
        val hardState = SpacedRepetitionEngine.computeNextState(null, 0, SrsRating.HARD, t0)
        assertEquals(hardExp.getInt("expectedReps"), hardState.repetitions)
        assertEquals(hardExp.getInt("expectedIntervalDays"), hardState.intervalDays)
        assertEquals(hardExp.getDouble("expectedEase").toFloat(), hardState.easeFactor, 0.001f)

        val easyExp = srs.getJSONObject("easyInitial")
        val easyState = SpacedRepetitionEngine.computeNextState(null, 0, SrsRating.EASY, t0)
        assertEquals(easyExp.getInt("expectedReps"), easyState.repetitions)
        assertEquals(easyExp.getInt("expectedIntervalDays"), easyState.intervalDays)
        assertEquals(easyExp.getDouble("expectedEase").toFloat(), easyState.easeFactor, 0.001f)

        val fmtSamples = srs.getJSONArray("formatIntervalSamples")
        for (i in 0 until fmtSamples.length()) {
            val item = fmtSamples.getJSONObject(i)
            assertEquals(
                item.getString("expected"),
                SpacedRepetitionEngine.formatInterval(
                    item.getInt("intervalDays"),
                    SrsRating.valueOf(item.getString("rating"))
                )
            )
        }
    }

    @Test
    fun golden_studyNoteParser_parity() {
        val sn = golden.getJSONObject("studyNoteCases")
        val blocks = StudyNoteParser.parseBlocks(
            sn.getString("markdownSample"),
            KnowledgeFormatRule(collectionType = KnowledgeCollectionType.ONE_LINERS)
        )
        val headings = blocks.filterIsInstance<StudyNoteBlock.Heading>()
        assertTrue(headings.isNotEmpty())
        assertEquals(sn.getString("expectedHeadingText"), headings.first().text)
        assertEquals(sn.getInt("expectedHeadingLevel"), headings.first().level)
        assertEquals(sn.getInt("expectedOneLinerCount"), blocks.filterIsInstance<StudyNoteBlock.OneLiner>().size)
        assertEquals(sn.getInt("expectedCalloutCount"), blocks.filterIsInstance<StudyNoteBlock.Callout>().size)
        assertEquals(sn.getInt("expectedTableCount"), blocks.filterIsInstance<StudyNoteBlock.Table>().size)

        val fixed = StudyNoteParser.applyTransform(
            sn.getString("backwardsRaw"),
            KnowledgeTransformAction.FIX_BACKWARDS_CHATGPT
        )
        assertTrue(fixed.contains(sn.getString("expectedBackwardsSubstring")))
    }

    @Test
    fun golden_vocabConsolidation_parity() {
        val vc = golden.getJSONObject("vocabConsolidationCases")
        assertEquals(vc.getInt("minWordsThreshold"), VocabularyFolderPathHelper.MIN_SUBFOLDER_WORDS_THRESHOLD)
        val lang = vc.getString("language")

        val (keptFolder, f1) = VocabularyEngine.ensureFolderPath(lang, vc.getString("keptFolderPath"), emptyList())!!
        val (microFolder, f2) = VocabularyEngine.ensureFolderPath(lang, vc.getString("microFolderPath"), f1)!!
        val (rootOnlyFolder, folders) = VocabularyEngine.ensureFolderPath(lang, vc.getString("rootOnlyFolderPath"), f2)!!

        val entries = mutableListOf<VocabularyEntry>()
        val links = mutableListOf<VocabularyEntryFolderLink>()

        val keptPrefix = vc.getString("keptWordPrefix")
        for (i in 0 until vc.getInt("keptWordCount")) {
            val id = "gk-$i"
            entries.add(
                VocabularyEntry(
                    id = id,
                    word = "$keptPrefix$i",
                    partOfSpeech = "Noun",
                    levelCode = VocabularyLevel.BEGINNER.code,
                    language = lang,
                    meaning = "Meaning $i"
                )
            )
            links.add(VocabularyEntryFolderLink(entryId = id, folderId = keptFolder.id))
        }

        val microWords = vc.getJSONArray("microWords")
        for (i in 0 until microWords.length()) {
            val w = microWords.getJSONObject(i)
            val tagsJson = w.getJSONArray("existingTags")
            val tags = (0 until tagsJson.length()).map { tagsJson.getString(it) }
            val id = w.getString("id")
            entries.add(
                VocabularyEntry(
                    id = id,
                    word = w.getString("word"),
                    partOfSpeech = "Verb",
                    levelCode = VocabularyLevel.BEGINNER.code,
                    language = lang,
                    meaning = "Meaning of ${w.getString("word")}",
                    glossaryDetails = VocabularyGlossaryDetails().withTags(tags)
                )
            )
            links.add(VocabularyEntryFolderLink(entryId = id, folderId = microFolder.id))
        }

        val rootOnlyJson = vc.getJSONObject("rootOnlyWord")
        entries.add(
            VocabularyEntry(
                id = rootOnlyJson.getString("id"),
                word = rootOnlyJson.getString("word"),
                partOfSpeech = "Noun",
                levelCode = VocabularyLevel.UPPER_INTERMEDIATE.code,
                language = lang,
                meaning = "State of being alone"
            )
        )
        links.add(VocabularyEntryFolderLink(entryId = rootOnlyJson.getString("id"), folderId = rootOnlyFolder.id))

        val deck = VocabularyDeck(
            id = "deck-golden",
            title = "Golden English",
            language = lang,
            levelCode = VocabularyLevel.BEGINNER.code,
            entries = entries
        )

        val outcome = VocabularyCategorizationEngine.consolidateMicroFoldersToTags(
            language = lang,
            decks = listOf(deck),
            folders = folders,
            links = links,
            nowMillis = 1_700_020_000_000L
        )

        assertEquals(vc.getInt("expectedConsolidatedFoldersCount"), outcome.consolidatedFoldersCount)
        assertEquals(vc.getInt("expectedTaggedEntriesCount"), outcome.taggedEntriesCount)

        val expectedNames = vc.getJSONArray("expectedRemainingFolderNames").let { arr ->
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        }
        assertEquals(expectedNames, outcome.updatedFolders.map { it.name }.toSet())

        val whisper = outcome.updatedDecks.first().entries.first { it.id == "gw-whisper" }
        val expectedTags = vc.getJSONArray("expectedWhisperTags").let { arr ->
            (0 until arr.length()).map { arr.getString(it) }
        }
        assertEquals(expectedTags, whisper.glossaryDetails.vocabTags())
    }

    @Test
    fun golden_webVaultV5RoundTripAndTamperDetection_parity() = runBlocking {
        val vault = golden.getJSONObject("vaultContractCase")
        val nowMillis = vault.getLong("nowMillis")
        val courseName = vault.getString("courseName")
        val courseSubjects = vault.getJSONArray("courseSubjects").let { arr ->
            (0 until arr.length()).map { arr.getString(it) }
        }
        appPrefs.saveKnowledgeCoursesMap(mapOf(courseName to courseSubjects))

        val paperJson = vault.getJSONObject("paper")
        db.paperDao().insertPaper(
            PaperEntity(
                title = paperJson.getString("title"),
                subject = paperJson.getString("subject"),
                topic = paperJson.getString("topic"),
                setNumber = paperJson.getString("setNumber"),
                exam = paperJson.getString("exam"),
                questionCount = 1,
                answerKeyCount = 1,
                explanationCount = 1,
                rawText = paperJson.getString("rawText")
            )
        )

        val noteJson = vault.getJSONObject("studyNote")
        db.studyNoteDao().insertStudyNote(
            StudyNoteEntity(
                syncUid = noteJson.getString("syncUid"),
                title = noteJson.getString("title"),
                subject = noteJson.getString("subject"),
                course = courseName,
                rawContent = noteJson.getString("rawContent"),
                bookmarkedLinesJson = noteJson.getJSONArray("bookmarkedIndices").toString(),
                masteredBlocksJson = noteJson.getJSONArray("masteredIndices").toString()
            )
        )

        val cdJson = vault.getJSONObject("countdown")
        appPrefs.saveExamCountdowns(
            listOf(
                ExamCountdownTarget(
                    id = cdJson.getString("id"),
                    title = cdJson.getString("title"),
                    targetDateStr = cdJson.getString("targetDateStr"),
                    targetTimeStr = cdJson.getString("targetTimeStr"),
                    timezoneMode = cdJson.getString("timezoneMode"),
                    alertEnabled = cdJson.getBoolean("alertEnabled"),
                    alertLeadMinutes = cdJson.getInt("alertLeadMinutes"),
                    alertMessage = cdJson.getString("alertMessage"),
                    vibrateOnAlert = cdJson.getBoolean("vibrateOnAlert"),
                    alertSoundEnabled = cdJson.getBoolean("alertSoundEnabled"),
                    alertAtZero = cdJson.getBoolean("alertAtZero")
                )
            )
        )

        val (_, vocabFolders) = VocabularyEngine.ensureFolderPath("English", "Polity > Parliament", emptyList())!!
        val exclusion = VocabularyCategorizationExclusion(
            id = "golden-ex-1",
            entryId = "w-unused",
            language = "English",
            wordKey = "whereas",
            word = "Whereas",
            reason = "Conjunction",
            discardedAt = 1_700_000_000_000L,
            recheckCount = 1
        )
        appPrefs.saveVocabCategorizationExclusions(listOf(exclusion))
        VocabularyRepository.replaceSnapshot(db, appPrefs, emptyList(), vocabFolders, emptyList(), emptyMap(), mirrorToPrefs = true)

        val rawJson = WebVaultJsonAdapter.createWebVaultJson(context, db, appPrefs, themePrefs, nowMillis)
        val outFile = File(tempDir, "golden.examset.json").apply { writeText(rawJson, Charsets.UTF_8) }
        val preview = VaultArchiveEngine.inspectLocalFile(outFile)
        assertTrue(preview.isWebVaultJson)
        assertTrue(preview.checksumVerified)
        assertEquals(1, preview.manifest.counts.papersCount)
        assertEquals(1, preview.manifest.counts.notesCount)
        assertEquals(1, preview.manifest.counts.knowledgeCoursesCount)

        // Restore into clean state
        db.paperDao().deleteAllPapers()
        db.studyNoteDao().deleteAllStudyNotes()
        appPrefs.saveExamCountdowns(emptyList())
        appPrefs.saveKnowledgeCoursesMap(emptyMap())
        VaultArchiveEngine.restoreFromPreview(context, db, appPrefs, themePrefs, preview, RestoreMode.FULL_REPLACE)

        assertEquals(1, db.paperDao().getAllPapersOnce().size)
        val restoredNote = db.studyNoteDao().getStudyNoteBySyncUid(noteJson.getString("syncUid"))
        assertEquals(setOf(0), restoredNote?.getMasteredIndices())
        assertEquals(courseSubjects, appPrefs.getKnowledgeCoursesMap()[courseName])
        assertEquals("Carry admit card", appPrefs.getExamCountdowns().first().alertMessage)

        // Tamper -> fails SHA-256 checksum
        val tampered = rawJson.replace("Carry admit card", "TAMPERED message")
        val tamperedFile = File(tempDir, "golden_tampered.examset.json").apply { writeText(tampered, Charsets.UTF_8) }
        assertFalse(VaultArchiveEngine.inspectLocalFile(tamperedFile).checksumVerified)
    }
}
