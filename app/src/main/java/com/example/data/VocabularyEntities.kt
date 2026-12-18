package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.FlashcardSrsState
import com.example.model.SrsRating
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyEntryFolderLink
import com.example.model.VocabularyExample
import com.example.model.VocabularyFolder
import com.example.model.VocabularyFolderPathHelper
import com.example.model.VocabularyGlossaryDetails
import org.json.JSONArray
import org.json.JSONObject

@Entity(
    tableName = "vocab_decks",
    indices = [
        Index(value = ["language", "levelCode"], name = "index_vocab_decks_language_level")
    ]
)
data class VocabDeckEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val language: String,
    val languageVariant: String,
    val translationLanguage: String,
    val levelCode: String,
    val customLevelLabel: String,
    val domain: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "vocab_entries",
    foreignKeys = [
        ForeignKey(
            entity = VocabDeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["deckId"], name = "index_vocab_entries_deckId"),
        Index(value = ["language", "levelCode"], name = "index_vocab_entries_language_level"),
        Index(value = ["normalizedWordKey"], name = "index_vocab_entries_wordKey"),
        Index(value = ["canonicalSpellingKey"], name = "index_vocab_entries_spellingKey")
    ]
)
data class VocabEntryEntity(
    @PrimaryKey
    val id: String,
    val deckId: String,
    val language: String,
    val languageVariant: String,
    val translationLanguage: String,
    val levelCode: String,
    val customLevelLabel: String,
    val word: String,
    val normalizedWordKey: String,
    val canonicalSpellingKey: String,
    val pronunciation: String,
    val partOfSpeech: String,
    val meaning: String,
    val translation: String,
    val examplesJson: String,
    val synonymsJson: String,
    val antonymsJson: String,
    val collocationsJson: String,
    val usageNote: String,
    val glossaryDetailsJson: String,
    val isBookmarked: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "vocab_folders",
    indices = [
        Index(value = ["language", "parentId"], name = "index_vocab_folders_lang_parent"),
        Index(value = ["language", "canonicalPathKey"], unique = true, name = "index_vocab_folders_lang_canonical")
    ]
)
data class VocabFolderEntity(
    @PrimaryKey
    val id: String,
    val language: String,
    val parentId: String?,
    val name: String,
    val canonicalPathKey: String,
    val aliasesJson: String,
    val description: String,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "vocab_entry_folders",
    primaryKeys = ["entryId", "folderId"],
    foreignKeys = [
        ForeignKey(
            entity = VocabEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = VocabFolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["entryId"], name = "index_vocab_entry_folders_entryId"),
        Index(value = ["folderId"], name = "index_vocab_entry_folders_folderId")
    ]
)
data class VocabEntryFolderCrossRef(
    val entryId: String,
    val folderId: String,
    val isPrimary: Boolean,
    val folderNote: String,
    val assignedAt: Long
)

@Entity(
    tableName = "vocab_srs",
    primaryKeys = ["deckId", "entryId"],
    indices = [
        Index(value = ["dueAtMillis"], name = "index_vocab_srs_dueAt"),
        Index(value = ["entryId"], name = "index_vocab_srs_entryId")
    ]
)
data class VocabSrsEntity(
    val deckId: String,
    val entryId: String,
    val repetitions: Int,
    val easeFactor: Float,
    val intervalDays: Int,
    val dueAtMillis: Long,
    val lastReviewedAtMillis: Long,
    val lapses: Int,
    val lastRating: String,
    val reviewCount: Int,
    val correctCount: Int
)

fun VocabularyDeck.toEntity(): VocabDeckEntity = VocabDeckEntity(
    id = id,
    title = title.trim(),
    language = language.trim().ifBlank { "English" },
    languageVariant = languageVariant.trim(),
    translationLanguage = translationLanguage.trim(),
    levelCode = levelCode,
    customLevelLabel = customLevelLabel.trim(),
    domain = domain.trim().ifBlank { "General" },
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun VocabularyEntry.toEntity(deckId: String, fallbackLanguage: String): VocabEntryEntity {
    val resolvedLanguage = language.trim().ifBlank { fallbackLanguage.trim().ifBlank { "English" } }
    return VocabEntryEntity(
        id = id,
        deckId = deckId,
        language = resolvedLanguage,
        languageVariant = languageVariant.trim(),
        translationLanguage = translationLanguage.trim(),
        levelCode = levelCode,
        customLevelLabel = customLevelLabel.trim(),
        word = word.trim(),
        normalizedWordKey = VocabularyEntry.normalizeVocabularyWordKey(word),
        canonicalSpellingKey = VocabularyEntry.canonicalSpellingMatchKey(word),
        pronunciation = pronunciation.trim(),
        partOfSpeech = partOfSpeech.trim(),
        meaning = meaning.trim(),
        translation = translation.trim(),
        examplesJson = JSONArray().apply { examples.forEach { put(it.toJson()) } }.toString(),
        synonymsJson = JSONArray().apply { synonyms.forEach { put(it) } }.toString(),
        antonymsJson = JSONArray().apply { antonyms.forEach { put(it) } }.toString(),
        collocationsJson = JSONArray().apply { collocations.forEach { put(it) } }.toString(),
        usageNote = usageNote.trim(),
        glossaryDetailsJson = if (glossaryDetails.isEmpty()) "" else glossaryDetails.toJson().toString(),
        isBookmarked = isBookmarked,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun VocabEntryEntity.toDomainModel(folderIds: List<String> = emptyList()): VocabularyEntry {
    val examples = runCatching {
        val arr = JSONArray(examplesJson)
        buildList {
            for (i in 0 until arr.length()) {
                VocabularyExample.fromJson(arr.optJSONObject(i))?.let { add(it) }
            }
        }
    }.getOrDefault(emptyList())

    fun parseStringJsonArray(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i, "").trim()
                    if (s.isNotBlank()) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    val glossary = if (glossaryDetailsJson.isBlank()) {
        VocabularyGlossaryDetails()
    } else {
        runCatching { VocabularyGlossaryDetails.fromJson(JSONObject(glossaryDetailsJson)) }
            .getOrDefault(VocabularyGlossaryDetails())
    }

    return VocabularyEntry(
        id = id,
        word = word,
        pronunciation = pronunciation,
        partOfSpeech = partOfSpeech,
        levelCode = levelCode,
        customLevelLabel = customLevelLabel,
        language = language,
        languageVariant = languageVariant,
        meaning = meaning,
        translation = translation,
        translationLanguage = translationLanguage,
        examples = examples,
        synonyms = parseStringJsonArray(synonymsJson),
        antonyms = parseStringJsonArray(antonymsJson),
        collocations = parseStringJsonArray(collocationsJson),
        usageNote = usageNote,
        isBookmarked = isBookmarked,
        folderIds = folderIds.distinct(),
        glossaryDetails = glossary,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun VocabularyFolder.toEntity(): VocabFolderEntity = VocabFolderEntity(
    id = id,
    language = language.trim().ifBlank { "English" },
    parentId = parentId?.takeIf { it.isNotBlank() },
    name = name.trim(),
    canonicalPathKey = canonicalPathKey.trim().ifBlank {
        VocabularyFolderPathHelper.canonicalSegmentKey(name)
    },
    aliasesJson = if (aliases.isEmpty()) "[]" else JSONArray().apply {
        aliases.forEach { put(it.trim()) }
    }.toString(),
    description = description.trim(),
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun VocabFolderEntity.toDomainModel(): VocabularyFolder {
    val aliases = runCatching {
        val arr = JSONArray(aliasesJson)
        buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotBlank()) add(s)
            }
        }
    }.getOrDefault(emptyList())
    return VocabularyFolder(
        id = id,
        language = language,
        parentId = parentId,
        name = name,
        canonicalPathKey = canonicalPathKey,
        aliases = aliases,
        description = description,
        sortOrder = sortOrder,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun VocabularyEntryFolderLink.toEntity(): VocabEntryFolderCrossRef = VocabEntryFolderCrossRef(
    entryId = entryId,
    folderId = folderId,
    isPrimary = isPrimary,
    folderNote = folderNote.trim(),
    assignedAt = assignedAt
)

fun VocabEntryFolderCrossRef.toDomainModel(): VocabularyEntryFolderLink = VocabularyEntryFolderLink(
    entryId = entryId,
    folderId = folderId,
    isPrimary = isPrimary,
    folderNote = folderNote,
    assignedAt = assignedAt
)

fun FlashcardSrsState.toVocabEntity(deckId: String, entryId: String): VocabSrsEntity = VocabSrsEntity(
    deckId = deckId,
    entryId = entryId,
    repetitions = repetitions,
    easeFactor = easeFactor,
    intervalDays = intervalDays,
    dueAtMillis = dueAtMillis,
    lastReviewedAtMillis = lastReviewedAtMillis,
    lapses = lapses,
    lastRating = lastRating?.name ?: "",
    reviewCount = reviewCount,
    correctCount = correctCount
)

fun VocabSrsEntity.toDomainModel(): FlashcardSrsState = FlashcardSrsState(
    blockIndex = 0,
    repetitions = repetitions,
    easeFactor = easeFactor,
    intervalDays = intervalDays,
    dueAtMillis = dueAtMillis,
    lastReviewedAtMillis = lastReviewedAtMillis,
    lapses = lapses,
    lastRating = SrsRating.entries.firstOrNull { it.name == lastRating },
    reviewCount = reviewCount,
    correctCount = correctCount
)
