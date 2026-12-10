package com.example.util

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ExamSetPreferences
import com.example.model.VocabMeaningDisplayMode
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.ui.screens.formatWotdDisplayDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VocabularyAuditAndMeaningTest {

    @Test
    fun meaningDisplayMode_resolvesTargetTranslationAndBilingualWithBlankFallbacks() {
        val entryWithTranslation = VocabularyEntry(
            id = "e1",
            word = "ephemeral",
            meaning = "Lasting for a very short time.",
            translation = "क्षणभंगुर",
            translationLanguage = "Hindi"
        )
        assertEquals(
            "Lasting for a very short time.",
            entryWithTranslation.resolveDisplayMeaning(VocabMeaningDisplayMode.TARGET_MEANING)
        )
        assertEquals(
            "क्षणभंगुर",
            entryWithTranslation.resolveDisplayMeaning(VocabMeaningDisplayMode.CONFIGURED_TRANSLATION)
        )
        assertEquals(
            "क्षणभंगुर — Lasting for a very short time.",
            entryWithTranslation.resolveDisplayMeaning(VocabMeaningDisplayMode.BILINGUAL)
        )

        val entryWithoutTranslation = VocabularyEntry(
            id = "e2",
            word = "lucid",
            meaning = "Expressed clearly; easy to understand.",
            translation = ""
        )
        assertEquals(
            "Expressed clearly; easy to understand.",
            entryWithoutTranslation.resolveDisplayMeaning(VocabMeaningDisplayMode.CONFIGURED_TRANSLATION)
        )
        assertEquals(
            "Expressed clearly; easy to understand.",
            entryWithoutTranslation.resolveDisplayMeaning(VocabMeaningDisplayMode.BILINGUAL)
        )

        val wotdItem = WordOfTheDayHistoryItem(
            utcDateKey = "2026-12-05",
            wordKey = "lucid",
            word = "lucid",
            meaning = "Clear and easy to understand.",
            translation = "स्पष्ट"
        )
        assertEquals(
            "स्पष्ट",
            wotdItem.resolveDisplayMeaning(VocabMeaningDisplayMode.CONFIGURED_TRANSLATION)
        )
        assertEquals(
            "स्पष्ट — Clear and easy to understand.",
            wotdItem.resolveDisplayMeaning(VocabMeaningDisplayMode.BILINGUAL)
        )

        val recentItem = RecentVocabularyLookupItem(
            language = "English",
            deckId = "d1",
            entryId = "e1",
            wordKey = "ephemeral",
            word = "ephemeral",
            meaning = "Lasting for a very short time.",
            translation = "क्षणभंगुर",
            translationLanguage = "Hindi"
        )
        assertEquals(
            "क्षणभंगुर",
            recentItem.resolveDisplayMeaning(VocabMeaningDisplayMode.CONFIGURED_TRANSLATION)
        )
        assertEquals(
            "क्षणभंगुर — Lasting for a very short time.",
            recentItem.resolveDisplayMeaning(VocabMeaningDisplayMode.BILINGUAL)
        )
    }

    @Test
    fun formatWotdDisplayDate_formatsIsoDateAsDdMmYyyy() {
        assertEquals("05.12.2026", formatWotdDisplayDate("2026-12-05"))
        assertEquals("01.01.2027", formatWotdDisplayDate("2027-01-01"))
        assertEquals("custom", formatWotdDisplayDate("custom"))
    }

    @Test
    fun canonicalSpellingMatchKey_collapsesHyphensForLatinCompounds() {
        assertEquals(
            VocabularyEntry.canonicalSpellingMatchKey("psychoacoustic"),
            VocabularyEntry.canonicalSpellingMatchKey("psycho-acoustic")
        )
    }

    @Test
    fun runLocalWordFormAudit_flagsClosedCompoundWhitespaceAndCanonicalDuplicates() {
        val deck = VocabularyDeck(
            id = "deck_1",
            title = "Acoustics & Psych",
            language = "English",
            entries = listOf(
                VocabularyEntry(id = "e_hyphen", word = "psycho-acoustic", meaning = "Relating to sound perception."),
                VocabularyEntry(id = "e_punct", word = "  resonance , ", meaning = "Quality of deep sound."),
                VocabularyEntry(id = "e_dup_1", word = "micro-climate", meaning = "Local atmospheric zone."),
                VocabularyEntry(id = "e_dup_2", word = "microclimate", meaning = "Local atmospheric zone."),
                VocabularyEntry(id = "e_clean", word = "timbre", meaning = "Tone quality of sound.")
            )
        )

        val report = VocabularyEngine.runLocalWordFormAudit(deck)
        val byId = report.findings.associateBy { it.entryId }

        val hyphenFinding = byId["e_hyphen"]
        assertNotNull(hyphenFinding)
        assertEquals(VocabularyAuditStatus.WORD_FORM_FIX, hyphenFinding?.status)
        assertEquals("psychoacoustic", hyphenFinding?.suggestedWord)

        val punctFinding = byId["e_punct"]
        assertNotNull(punctFinding)
        assertEquals(VocabularyAuditStatus.WORD_FORM_FIX, punctFinding?.status)
        assertEquals("resonance", punctFinding?.suggestedWord)

        val dupFinding = byId["e_dup_2"]
        assertNotNull(dupFinding)
        assertEquals(VocabularyAuditStatus.DUPLICATE_ALERT, dupFinding?.status)

        val cleanFinding = byId["e_clean"]
        assertNotNull(cleanFinding)
        assertEquals(VocabularyAuditStatus.VERIFIED, cleanFinding?.status)
    }

    @Test
    fun parseVocabularyAuditReport_and_applyAuditFinding_preserveEntryIdAndRenameConditionally() {
        val entry = VocabularyEntry(
            id = "entry-42",
            word = "psycho-acoustic",
            partOfSpeech = "Adjective",
            levelCode = "C1",
            meaning = "Relating to the perception of sound."
        )
        val deck = VocabularyDeck(
            id = "deck_2",
            title = "Lexicon",
            language = "English",
            entries = listOf(entry)
        )
        val rawAiJson = """
            [
              {
                "id": "entry-42",
                "originalWord": "psycho-acoustic",
                "status": "WORD_FORM_FIX",
                "suggestedWord": "psychoacoustic",
                "issueSummary": "Standard closed compound form."
              }
            ]
        """.trimIndent()

        val report = VocabularyEngine.parseVocabularyAuditReport(rawAiJson, deck)
        assertEquals(1, report.findings.size)
        val finding = report.findings.first()
        assertEquals("entry-42", finding.entryId)
        assertEquals(VocabularyAuditStatus.WORD_FORM_FIX, finding.status)
        assertEquals("psychoacoustic", finding.suggestedWord)
        assertTrue(finding.hasActionableChanges)

        val keptWord = VocabularyEngine.applyAuditFinding(entry, finding, allowWordRename = false)
        assertEquals("entry-42", keptWord.id)
        assertEquals("psycho-acoustic", keptWord.word)

        val renamedWord = VocabularyEngine.applyAuditFinding(entry, finding, allowWordRename = true)
        assertEquals("entry-42", renamedWord.id)
        assertEquals("psychoacoustic", renamedWord.word)
    }

    @Test
    fun syncAfterWordRenames_updatesPersistedWotdHistoryAndRecentLookups() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ExamSetPreferences(context)

        val oldKey = VocabularyEntry.normalizeVocabularyWordKey("psycho-acoustic")
        val renamedEntry = VocabularyEntry(
            id = "entry-sync-1",
            word = "psychoacoustic",
            meaning = "Relating to the perception of sound.",
            translation = "मनोध्वनिक",
            translationLanguage = "Hindi"
        )
        val newKey = renamedEntry.normalizedWordKey()

        val stateJson = """
            {
              "english": {
                "languageKey": "english",
                "activeUtcDateKey": "2026-12-05",
                "activeWordKey": "$oldKey",
                "seenWordKeysInCycle": ["$oldKey"],
                "cycleNumber": 1,
                "history": [
                  {
                    "utcDateKey": "2026-12-05",
                    "wordKey": "$oldKey",
                    "word": "psycho-acoustic",
                    "meaning": "Relating to the perception of sound."
                  }
                ]
              }
            }
        """.trimIndent()
        prefs.saveLanguageWordOfTheDayStatesJson(stateJson)

        WordOfTheDayService.syncAfterWordRenames(
            prefs = prefs,
            renames = mapOf(oldKey to (newKey to "psychoacoustic"))
        )
        val syncedWotd = WordOfTheDayService.parseStatesJson(prefs.getLanguageWordOfTheDayStatesJson())["english"]
        assertNotNull(syncedWotd)
        assertEquals(newKey, syncedWotd?.activeWordKey)
        assertEquals(listOf(newKey), syncedWotd?.seenWordKeysInCycle)
        assertEquals("psychoacoustic", syncedWotd?.history?.firstOrNull()?.word)

        val initialRecents = VocabularyRecentLookupStore.recordAndPersist(
            prefs = prefs,
            currentMap = emptyMap(),
            language = "English",
            deckId = "deck_1",
            entry = renamedEntry.copy(word = "psycho-acoustic"),
            viewedAtMillis = 1_700_000_000_000L
        )
        val syncedRecents = VocabularyRecentLookupStore.syncRenamedEntriesAndPersist(
            prefs = prefs,
            currentMap = initialRecents,
            updatedEntriesById = mapOf(renamedEntry.id to renamedEntry)
        )
        val item = syncedRecents["english"]?.firstOrNull()
        assertNotNull(item)
        assertEquals("psychoacoustic", item?.word)
        assertEquals(newKey, item?.wordKey)
    }
}
