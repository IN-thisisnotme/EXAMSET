package com.example.util

import com.example.data.ExamSetPreferences
import com.example.model.VocabMeaningDisplayMode
import com.example.model.VocabularyEntry
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class RecentVocabularyLookupItem(
    val language: String,
    val deckId: String,
    val entryId: String,
    val wordKey: String,
    val word: String,
    val partOfSpeech: String = "",
    val levelCode: String = "",
    val customLevelLabel: String = "",
    val meaning: String = "",
    val translation: String = "",
    val translationLanguage: String = "",
    val viewedAtMillis: Long = 0L
) {
    fun resolveDisplayMeaning(mode: VocabMeaningDisplayMode): String {
        val m = meaning.trim()
        val t = translation.trim()
        return when (mode) {
            VocabMeaningDisplayMode.TARGET_MEANING -> m.ifBlank { t }
            VocabMeaningDisplayMode.CONFIGURED_TRANSLATION -> t.ifBlank { m }
            VocabMeaningDisplayMode.BILINGUAL -> when {
                t.isNotBlank() && m.isNotBlank() && !t.equals(m, ignoreCase = true) -> "$t — $m"
                m.isNotBlank() -> m
                else -> t
            }
        }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("language", language)
        put("deckId", deckId)
        put("entryId", entryId)
        put("wordKey", wordKey)
        put("word", word)
        put("partOfSpeech", partOfSpeech)
        put("levelCode", levelCode)
        put("customLevelLabel", customLevelLabel)
        put("meaning", meaning)
        if (translation.isNotBlank()) put("translation", translation)
        if (translationLanguage.isNotBlank()) put("translationLanguage", translationLanguage)
        put("viewedAtMillis", viewedAtMillis)
    }

    companion object {
        fun fromJson(obj: JSONObject?): RecentVocabularyLookupItem? {
            if (obj == null) return null
            val deckId = obj.optString("deckId", "").trim()
            val entryId = obj.optString("entryId", "").trim()
            val word = obj.optString("word", "").trim()
            if (deckId.isBlank() || entryId.isBlank() || word.isBlank()) return null
            val lang = obj.optString("language", "English").trim().ifBlank { "English" }
            val wordKey = obj.optString("wordKey", "").trim().ifBlank {
                VocabularyEntry.normalizeVocabularyWordKey(word)
            }
            return RecentVocabularyLookupItem(
                language = lang,
                deckId = deckId,
                entryId = entryId,
                wordKey = wordKey,
                word = word,
                partOfSpeech = obj.optString("partOfSpeech", "").trim(),
                levelCode = obj.optString("levelCode", "").trim(),
                customLevelLabel = obj.optString("customLevelLabel", "").trim(),
                meaning = obj.optString("meaning", "").trim(),
                translation = obj.optString("translation", "").trim(),
                translationLanguage = obj.optString("translationLanguage", "").trim(),
                viewedAtMillis = obj.optLong("viewedAtMillis", 0L)
            )
        }
    }
}

/**
 * Persists recently opened Vocabulary Hub words per language (capped at [MAX_LOOKUPS_PER_LANGUAGE]).
 */
object VocabularyRecentLookupStore {

    const val MAX_LOOKUPS_PER_LANGUAGE = 30

    fun loadAll(prefs: ExamSetPreferences): Map<String, List<RecentVocabularyLookupItem>> {
        return parseJson(prefs.getRecentVocabLookupsJson())
    }

    fun parseJson(raw: String?): Map<String, List<RecentVocabularyLookupItem>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val rawKey = keys.next()
                    val langKey = rawKey.trim().lowercase(Locale.ROOT)
                    if (langKey.isBlank()) continue
                    val arr = root.optJSONArray(rawKey) ?: root.optJSONArray(langKey)
                    val parsed = buildList {
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                RecentVocabularyLookupItem.fromJson(arr.optJSONObject(i))?.let { add(it) }
                            }
                        }
                    }.take(MAX_LOOKUPS_PER_LANGUAGE)
                    if (parsed.isNotEmpty()) {
                        put(langKey, parsed)
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun toJsonString(map: Map<String, List<RecentVocabularyLookupItem>>): String {
        val root = JSONObject()
        map.forEach { (langKey, items) ->
            val normKey = langKey.trim().lowercase(Locale.ROOT)
            if (normKey.isNotBlank() && items.isNotEmpty()) {
                val arr = JSONArray()
                items.take(MAX_LOOKUPS_PER_LANGUAGE).forEach { arr.put(it.toJson()) }
                root.put(normKey, arr)
            }
        }
        return root.toString()
    }

    fun recordLookup(
        currentMap: Map<String, List<RecentVocabularyLookupItem>>,
        language: String,
        deckId: String,
        entry: VocabularyEntry,
        viewedAtMillis: Long = System.currentTimeMillis()
    ): Map<String, List<RecentVocabularyLookupItem>> {
        val cleanLang = language.trim().ifBlank { entry.language.trim().ifBlank { "English" } }
        val langKey = cleanLang.lowercase(Locale.ROOT)
        val cleanDeckId = deckId.trim()
        val cleanEntryId = entry.id.trim()
        val cleanWord = entry.word.trim()
        if (cleanDeckId.isBlank() || cleanEntryId.isBlank() || cleanWord.isBlank()) {
            return currentMap
        }
        val wordKey = entry.normalizedWordKey()
        val nextItem = RecentVocabularyLookupItem(
            language = cleanLang,
            deckId = cleanDeckId,
            entryId = cleanEntryId,
            wordKey = wordKey,
            word = cleanWord,
            partOfSpeech = entry.partOfSpeech.trim(),
            levelCode = entry.levelCode.trim(),
            customLevelLabel = entry.customLevelLabel.trim(),
            meaning = entry.meaning.trim(),
            translation = entry.translation.trim(),
            translationLanguage = entry.translationLanguage.trim(),
            viewedAtMillis = viewedAtMillis
        )
        val existing = currentMap[langKey].orEmpty()
        val deduped = buildList {
            add(nextItem)
            existing.forEach { prev ->
                val sameEntry = prev.entryId == cleanEntryId
                val sameWordKey = wordKey.isNotBlank() && prev.wordKey == wordKey
                if (!sameEntry && !sameWordKey) {
                    add(prev)
                }
            }
        }.take(MAX_LOOKUPS_PER_LANGUAGE)

        return currentMap.toMutableMap().apply {
            put(langKey, deduped)
        }.toMap()
    }

    fun recordAndPersist(
        prefs: ExamSetPreferences,
        currentMap: Map<String, List<RecentVocabularyLookupItem>>,
        language: String,
        deckId: String,
        entry: VocabularyEntry,
        viewedAtMillis: Long = System.currentTimeMillis()
    ): Map<String, List<RecentVocabularyLookupItem>> {
        val updated = recordLookup(
            currentMap = currentMap,
            language = language,
            deckId = deckId,
            entry = entry,
            viewedAtMillis = viewedAtMillis
        )
        prefs.saveRecentVocabLookupsJson(toJsonString(updated))
        return updated
    }

    fun clearLanguage(
        prefs: ExamSetPreferences,
        currentMap: Map<String, List<RecentVocabularyLookupItem>>,
        language: String
    ): Map<String, List<RecentVocabularyLookupItem>> {
        val langKey = language.trim().lowercase(Locale.ROOT)
        if (langKey.isBlank() || !currentMap.containsKey(langKey)) return currentMap
        val updated = currentMap.toMutableMap().apply { remove(langKey) }.toMap()
        prefs.saveRecentVocabLookupsJson(toJsonString(updated))
        return updated
    }

    fun syncRenamedEntriesAndPersist(
        prefs: ExamSetPreferences,
        currentMap: Map<String, List<RecentVocabularyLookupItem>>,
        updatedEntriesById: Map<String, VocabularyEntry>
    ): Map<String, List<RecentVocabularyLookupItem>> {
        if (updatedEntriesById.isEmpty() || currentMap.isEmpty()) return currentMap
        var anyTouched = false
        val updated = currentMap.mapValues { (_, list) ->
            var listTouched = false
            val nextList = list.map { item ->
                val fresh = updatedEntriesById[item.entryId] ?: return@map item
                val freshKey = fresh.normalizedWordKey()
                if (fresh.word.trim() != item.word.trim() ||
                    freshKey != item.wordKey ||
                    fresh.meaning.trim() != item.meaning.trim() ||
                    fresh.translation.trim() != item.translation.trim()
                ) {
                    listTouched = true
                    item.copy(
                        wordKey = freshKey,
                        word = fresh.word.trim(),
                        partOfSpeech = fresh.partOfSpeech.trim(),
                        levelCode = fresh.levelCode.trim(),
                        customLevelLabel = fresh.customLevelLabel.trim(),
                        meaning = fresh.meaning.trim(),
                        translation = fresh.translation.trim(),
                        translationLanguage = fresh.translationLanguage.trim()
                    )
                } else {
                    item
                }
            }
            if (listTouched) {
                anyTouched = true
                nextList
            } else {
                list
            }
        }
        if (anyTouched) {
            prefs.saveRecentVocabLookupsJson(toJsonString(updated))
        }
        return updated
    }
}
