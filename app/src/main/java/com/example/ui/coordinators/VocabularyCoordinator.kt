package com.example.ui.coordinators

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.ExamSetPreferences
import com.example.data.VocabularyRepository
import com.example.model.FlashcardSrsState
import com.example.model.HeadwordFilterResult
import com.example.model.HeadwordQueueItem
import com.example.model.SrsRating
import com.example.model.VocabularyCategorizationExclusion
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyEntryFolderLink
import com.example.model.VocabularyFolder
import com.example.model.VocabularyFolderPathHelper
import com.example.model.VocabularyGlossaryDetails
import com.example.model.VocabularyLanguageVariants
import com.example.model.VocabularyLevel
import com.example.util.CategorizationApplyOutcome
import com.example.util.CategorizedAssignmentPreview
import com.example.util.MicroFolderConsolidationOutcome
import com.example.util.SpacedRepetitionEngine
import com.example.util.TrustedTimeManager
import com.example.util.UncategorizableDecisionPreview
import com.example.util.VocabularyAuditFinding
import com.example.util.VocabularyCategorizationEngine
import com.example.util.VocabularyDailyReminderWorker
import com.example.util.VocabularyDuplicateAction
import com.example.util.VocabularyEngine
import com.example.util.VocabularyImportAnalysis
import com.example.util.VocabularyMergeDecision
import com.example.util.VocabularySmartRouteTargetChoice
import com.example.util.WordOfTheDayService
import com.example.util.WordOfTheDayUiState
import com.example.util.RecentVocabularyLookupItem
import com.example.util.VocabularyRecentLookupStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Manages Vocabulary Hub decks, 2-level semantic Topic folders, #tags, SRS progress,
 * Headword Inbox Stage-1/2 queue, Word of the Day, and AI categorization plans.
 */
class VocabularyCoordinator(
    private val application: Application,
    private val scope: CoroutineScope,
    private val db: AppDatabase,
    private val appPreferences: ExamSetPreferences,
    private val promptPresetCoordinator: PromptPresetCoordinator,
    private val onStatusMessage: (String) -> Unit
) {
    private val _vocabularyDecks = MutableStateFlow(appPreferences.getVocabularyDecks())
    val vocabularyDecks: StateFlow<List<VocabularyDeck>> = _vocabularyDecks.asStateFlow()

    private val _vocabularyFolders = MutableStateFlow(appPreferences.getVocabularyFolders())
    val vocabularyFolders: StateFlow<List<VocabularyFolder>> = _vocabularyFolders.asStateFlow()

    private val _vocabularyEntryFolderLinks = MutableStateFlow(appPreferences.getVocabularyEntryFolderLinks())
    val vocabularyEntryFolderLinks: StateFlow<List<VocabularyEntryFolderLink>> = _vocabularyEntryFolderLinks.asStateFlow()

    private val _vocabularySrsByDeck = MutableStateFlow(appPreferences.getAllVocabularySrsMaps())
    val vocabularySrsByDeck: StateFlow<Map<String, Map<String, FlashcardSrsState>>> = _vocabularySrsByDeck.asStateFlow()

    private val _vocabCategorizationExclusions = MutableStateFlow(appPreferences.getVocabCategorizationExclusions())
    val vocabCategorizationExclusions: StateFlow<List<VocabularyCategorizationExclusion>> =
        _vocabCategorizationExclusions.asStateFlow()

    private val _approvedCategorizationRecheckIds = MutableStateFlow<Set<String>>(emptySet())
    val approvedCategorizationRecheckIds: StateFlow<Set<String>> =
        _approvedCategorizationRecheckIds.asStateFlow()

    private val _preferredEnglishVariant = MutableStateFlow(appPreferences.getPreferredEnglishVariant())
    val preferredEnglishVariant: StateFlow<String> = _preferredEnglishVariant.asStateFlow()

    private val _vocabMeaningDisplayModesByLang = MutableStateFlow(appPreferences.getAllVocabMeaningDisplayModesByLang())
    val vocabMeaningDisplayModesByLang: StateFlow<Map<String, com.example.model.VocabMeaningDisplayMode>> =
        _vocabMeaningDisplayModesByLang.asStateFlow()

    private val _vocabularyReminderEnabled = MutableStateFlow(appPreferences.isVocabularyReminderEnabled())
    val vocabularyReminderEnabled: StateFlow<Boolean> = _vocabularyReminderEnabled.asStateFlow()

    private val _headwordInbox = MutableStateFlow(appPreferences.getHeadwordInbox())
    val headwordInbox: StateFlow<List<HeadwordQueueItem>> = _headwordInbox.asStateFlow()

    private val _dismissedWordKeys = MutableStateFlow(appPreferences.getDismissedWordKeys())
    val dismissedWordKeys: StateFlow<Set<String>> = _dismissedWordKeys.asStateFlow()
    private val dismissedScopeByWordKey = mutableMapOf<String, Pair<String, String>>()

    private var activeWotdLanguage: String? = null
    private val _wordOfTheDayState = MutableStateFlow<WordOfTheDayUiState>(
        WordOfTheDayUiState.Hidden(language = "", currentUniqueWords = 0)
    )
    val wordOfTheDayState: StateFlow<WordOfTheDayUiState> = _wordOfTheDayState.asStateFlow()

    private val _recentVocabLookupsByLang = MutableStateFlow(
        VocabularyRecentLookupStore.loadAll(appPreferences)
    )
    val recentVocabLookupsByLang: StateFlow<Map<String, List<RecentVocabularyLookupItem>>> =
        _recentVocabLookupsByLang.asStateFlow()

    fun setVocabularyReminderEnabled(enabled: Boolean) {
        appPreferences.setVocabularyReminderEnabled(enabled)
        _vocabularyReminderEnabled.value = enabled
        VocabularyDailyReminderWorker.syncSchedule(application, enabled)
        onStatusMessage(
            if (enabled) {
                "Daily vocabulary & Word of the Day reminder enabled"
            } else {
                "Daily vocabulary reminder turned off"
            }
        )
    }

    fun setVocabMeaningDisplayMode(language: String, mode: com.example.model.VocabMeaningDisplayMode) {
        val langKey = language.trim().lowercase(java.util.Locale.ROOT).ifBlank { "english" }
        appPreferences.setVocabMeaningDisplayMode(langKey, mode)
        _vocabMeaningDisplayModesByLang.value = _vocabMeaningDisplayModesByLang.value.toMutableMap().apply {
            put(langKey, mode)
        }.toMap()
        onStatusMessage("Dictionary meaning mode updated")
    }

    fun setPreferredEnglishVariant(variant: String) {
        val norm = VocabularyLanguageVariants.normalizeVariant("English", variant)
        if (_preferredEnglishVariant.value == norm) return
        appPreferences.setPreferredEnglishVariant(norm)
        _preferredEnglishVariant.value = norm
        val vocabPromptState = promptPresetCoordinator.vocabularyPromptState
        if (VocabularyLanguageVariants.isEnglish(vocabPromptState.language)) {
            vocabPromptState.languageVariant = norm
            appPreferences.saveVocabularyPromptDraft(vocabPromptState.toConfig())
        }
        refreshActiveWordOfTheDay()
    }

    fun loadWordOfTheDayForLanguage(language: String?, cycleNext: Boolean = false) {
        val cleanLang = language?.trim()?.ifBlank { null }?.takeUnless { it.equals("All", ignoreCase = true) }
        activeWotdLanguage = cleanLang
        _wordOfTheDayState.value = WordOfTheDayService.resolveForLanguage(
            prefs = appPreferences,
            decks = _vocabularyDecks.value,
            language = cleanLang,
            preferredEnglishVariant = _preferredEnglishVariant.value,
            cycleNext = cycleNext
        )
    }

    fun refreshActiveWordOfTheDay() {
        val lang = activeWotdLanguage
        if (lang == null) {
            _wordOfTheDayState.value = WordOfTheDayUiState.Hidden(language = "", currentUniqueWords = 0)
            return
        }
        _wordOfTheDayState.value = WordOfTheDayService.resolveForLanguage(
            prefs = appPreferences,
            decks = _vocabularyDecks.value,
            language = lang,
            preferredEnglishVariant = _preferredEnglishVariant.value,
            cycleNext = false
        )
    }

    fun recordRecentVocabularyLookup(language: String, deckId: String, entry: VocabularyEntry) {
        _recentVocabLookupsByLang.value = VocabularyRecentLookupStore.recordAndPersist(
            prefs = appPreferences,
            currentMap = _recentVocabLookupsByLang.value,
            language = language,
            deckId = deckId,
            entry = entry
        )
    }

    fun clearRecentVocabularyLookups(language: String) {
        _recentVocabLookupsByLang.value = VocabularyRecentLookupStore.clearLanguage(
            prefs = appPreferences,
            currentMap = _recentVocabLookupsByLang.value,
            language = language
        )
    }

    fun existingVocabularyWordsForLanguage(language: String): List<String> {
        val clean = language.trim().lowercase().ifBlank { "english" }
        return _vocabularyDecks.value
            .filter { it.language.trim().lowercase() == clean }
            .flatMap { it.entries }
            .map { it.word.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }

    fun existingVocabularyAndQueuedWordsForLanguage(language: String): List<String> {
        val clean = language.trim().lowercase().ifBlank { "english" }
        val deckWords = existingVocabularyWordsForLanguage(language)
        val inboxWords = _headwordInbox.value
            .filter { it.language.trim().lowercase() == clean }
            .map { it.word.trim() }
            .filter { it.isNotBlank() }
        val dismissed = _dismissedWordKeys.value.filter { rawKey ->
            val norm = VocabularyEntry.normalizeVocabularyWordKey(rawKey)
            val scope = dismissedScopeByWordKey[norm]
            scope == null || scope.first == clean
        }
        return (deckWords + inboxWords + dismissed)
            .distinctBy { VocabularyEntry.normalizeVocabularyWordKey(it) }
            .sortedBy { it.lowercase() }
    }

    fun existingVocabularyAndQueuedWords(
        language: String,
        levelCode: String,
        customLevelLabel: String = ""
    ): List<String> {
        val targetLevel = VocabularyLevel.fromCode(levelCode)
        if (targetLevel == VocabularyLevel.MIXED) {
            return existingVocabularyAndQueuedWordsForLanguage(language)
        }
        val cleanLang = language.trim().lowercase().ifBlank { "english" }
        val cleanCustom = customLevelLabel.trim()

        val deckWords = _vocabularyDecks.value
            .filter { it.language.trim().lowercase() == cleanLang }
            .flatMap { deck ->
                deck.entries.filter { entry ->
                    val effectiveLevel = VocabularyLevel.fromCode(entry.levelCode.ifBlank { deck.levelCode })
                    if (effectiveLevel != targetLevel) return@filter false
                    if (targetLevel == VocabularyLevel.CUSTOM && cleanCustom.isNotBlank()) {
                        val effectiveCustom = entry.customLevelLabel.ifBlank { deck.customLevelLabel }.trim()
                        effectiveCustom.equals(cleanCustom, ignoreCase = true)
                    } else {
                        true
                    }
                }
            }
            .map { it.word.trim() }
            .filter { it.isNotBlank() }

        val inboxWords = _headwordInbox.value
            .filter { item ->
                if (item.language.trim().lowercase() != cleanLang) return@filter false
                if (item.resolvedLevel() != targetLevel) return@filter false
                if (targetLevel == VocabularyLevel.CUSTOM && cleanCustom.isNotBlank()) {
                    item.customLevelLabel.trim().equals(cleanCustom, ignoreCase = true)
                } else {
                    true
                }
            }
            .map { it.word.trim() }
            .filter { it.isNotBlank() }

        val scopedDismissed = _dismissedWordKeys.value.filter { rawKey ->
            val norm = VocabularyEntry.normalizeVocabularyWordKey(rawKey)
            val scope = dismissedScopeByWordKey[norm]
            scope != null && scope.first == cleanLang && scope.second == targetLevel.code
        }

        return (deckWords + inboxWords + scopedDismissed)
            .distinctBy {
                VocabularyEntry.canonicalSpellingMatchKey(it)
                    .ifBlank { VocabularyEntry.normalizeVocabularyWordKey(it) }
            }
            .sortedBy { it.lowercase() }
    }

    private fun persistVocabDecksSnapshotAsync(decks: List<VocabularyDeck>) {
        val validIds = decks.asSequence().flatMap { it.entries.asSequence() }.map { it.id }.toSet()
        val prunedLinks = _vocabularyEntryFolderLinks.value.filter { it.entryId in validIds }
        if (prunedLinks.size != _vocabularyEntryFolderLinks.value.size) {
            _vocabularyEntryFolderLinks.value = prunedLinks
        }
        scope.launch(Dispatchers.IO) {
            VocabularyRepository.saveDecksSnapshot(db, appPreferences, decks)
        }
    }

    fun persistFullVocabStateAsync(
        decks: List<VocabularyDeck> = _vocabularyDecks.value,
        folders: List<VocabularyFolder> = _vocabularyFolders.value,
        links: List<VocabularyEntryFolderLink> = _vocabularyEntryFolderLinks.value,
        srsByDeck: Map<String, Map<String, FlashcardSrsState>> = _vocabularySrsByDeck.value
    ) {
        scope.launch(Dispatchers.IO) {
            VocabularyRepository.replaceSnapshot(
                db = db,
                appPrefs = appPreferences,
                decks = decks,
                folders = folders,
                links = links,
                srsByDeck = srsByDeck,
                mirrorToPrefs = false
            )
        }
    }

    suspend fun migrateAndLoadFromRoomOnStartup() {
        val migratedVocab = runCatching {
            VocabularyRepository.loadSnapshot(db, appPreferences)
        }.getOrNull() ?: return
        val subChildMigration = VocabularyCategorizationEngine.migrateSubChildFoldersToTags(
            decks = migratedVocab.decks,
            folders = migratedVocab.folders,
            links = migratedVocab.links
        )
        if (subChildMigration.consolidatedFoldersCount > 0) {
            runCatching {
                VocabularyRepository.replaceSnapshot(
                    db = db,
                    appPrefs = appPreferences,
                    decks = subChildMigration.updatedDecks,
                    folders = subChildMigration.updatedFolders,
                    links = subChildMigration.updatedLinks,
                    srsByDeck = migratedVocab.srsByDeck,
                    mirrorToPrefs = false
                )
            }
        }
        withContext(Dispatchers.Main) {
            _vocabularyDecks.value = subChildMigration.updatedDecks
            _vocabularyFolders.value = subChildMigration.updatedFolders
            _vocabularyEntryFolderLinks.value = subChildMigration.updatedLinks
            _vocabularySrsByDeck.value = migratedVocab.srsByDeck
            _vocabCategorizationExclusions.value = appPreferences.getVocabCategorizationExclusions()
            refreshActiveWordOfTheDay()
        }
    }

    fun applyRestoredSnapshot(
        decks: List<VocabularyDeck>,
        folders: List<VocabularyFolder>,
        links: List<VocabularyEntryFolderLink>,
        srsByDeck: Map<String, Map<String, FlashcardSrsState>>,
        preferredVariant: String,
        reminderEnabled: Boolean
    ) {
        val restoredSubChildMigration = VocabularyCategorizationEngine.migrateSubChildFoldersToTags(
            decks = decks,
            folders = folders,
            links = links
        )
        if (restoredSubChildMigration.consolidatedFoldersCount > 0) {
            persistFullVocabStateAsync(
                decks = restoredSubChildMigration.updatedDecks,
                folders = restoredSubChildMigration.updatedFolders,
                links = restoredSubChildMigration.updatedLinks,
                srsByDeck = srsByDeck
            )
        }
        _vocabularyDecks.value = restoredSubChildMigration.updatedDecks
        _vocabularyFolders.value = restoredSubChildMigration.updatedFolders
        _vocabularyEntryFolderLinks.value = restoredSubChildMigration.updatedLinks
        _vocabularySrsByDeck.value = srsByDeck
        _vocabCategorizationExclusions.value = appPreferences.getVocabCategorizationExclusions()
        _approvedCategorizationRecheckIds.value = emptySet()
        _preferredEnglishVariant.value = preferredVariant
        _vocabularyReminderEnabled.value = reminderEnabled
        _headwordInbox.value = appPreferences.getHeadwordInbox()
        _dismissedWordKeys.value = appPreferences.getDismissedWordKeys()
        VocabularyDailyReminderWorker.syncSchedule(application, reminderEnabled)
        refreshActiveWordOfTheDay()
    }

    fun commitVocabularyImport(
        targetDeckId: String?,
        title: String,
        language: String,
        translationLanguage: String,
        levelCode: String,
        customLevelLabel: String,
        domain: String,
        analysis: VocabularyImportAnalysis,
        decisions: Map<String, VocabularyMergeDecision>,
        languageVariant: String = ""
    ): VocabularyDeck {
        val now = System.currentTimeMillis()
        val decksMutable = _vocabularyDecks.value.toMutableList()
        val cleanLang = language.trim().ifBlank { "English" }
        val safeLevel = VocabularyLevel.fromCode(levelCode)
            .takeUnless { it == VocabularyLevel.MIXED }
            ?: VocabularyLevel.INTERMEDIATE
        val safeCustom = if (safeLevel == VocabularyLevel.CUSTOM) customLevelLabel.trim() else ""
        val resolvedVariant = languageVariant.trim().ifBlank {
            if (VocabularyLanguageVariants.isEnglish(cleanLang)) _preferredEnglishVariant.value else ""
        }

        val resolvedTargetId: String
        var targetIndex = if (targetDeckId != null) {
            decksMutable.indexOfFirst { it.id == targetDeckId }
        } else {
            decksMutable.indexOfFirst { deck ->
                deck.language.trim().equals(cleanLang, ignoreCase = true) &&
                    deck.resolvedLevel() == safeLevel &&
                    (safeLevel != VocabularyLevel.CUSTOM || deck.customLevelLabel.trim().equals(safeCustom, ignoreCase = true))
            }
        }
        if (targetIndex < 0) {
            val newDeck = VocabularyDeck(
                title = title.trim().ifBlank { "$cleanLang • ${safeLevel.displayTitle(safeCustom)}" },
                language = cleanLang,
                languageVariant = resolvedVariant,
                translationLanguage = translationLanguage.trim(),
                levelCode = safeLevel.code,
                customLevelLabel = safeCustom,
                domain = domain.trim().ifBlank { "General" },
                entries = emptyList(),
                createdAt = now,
                updatedAt = now
            )
            decksMutable.add(0, newDeck)
            targetIndex = 0
            resolvedTargetId = newDeck.id
        } else {
            resolvedTargetId = decksMutable[targetIndex].id
        }

        val newEntriesToAdd = analysis.uniqueNewEntries.toMutableList()

        analysis.duplicateItems.forEach { dup ->
            val decision = decisions[dup.id] ?: VocabularyMergeDecision(action = VocabularyDuplicateAction.SKIP)
            when (decision.action) {
                VocabularyDuplicateAction.SKIP -> Unit
                VocabularyDuplicateAction.KEEP_SEPARATE -> {
                    newEntriesToAdd.add(dup.incoming.copy(id = UUID.randomUUID().toString(), createdAt = now, updatedAt = now))
                }
                VocabularyDuplicateAction.MERGE_SEGMENTS,
                VocabularyDuplicateAction.REPLACE_EXISTING -> {
                    if (dup.isIntraBatch) {
                        val batchIdx = newEntriesToAdd.indexOfFirst { it.id == dup.existing.id }
                        if (batchIdx >= 0) {
                            newEntriesToAdd[batchIdx] = VocabularyEngine.mergeVocabularyEntry(
                                existing = newEntriesToAdd[batchIdx],
                                incoming = dup.incoming,
                                decision = decision
                            )
                        }
                    } else {
                        val hostIdx = decksMutable.indexOfFirst { it.id == dup.existingDeckId }
                        if (hostIdx >= 0) {
                            val hostDeck = decksMutable[hostIdx]
                            val updatedEntries = hostDeck.entries.map { existingEntry ->
                                if (existingEntry.id == dup.existing.id) {
                                    VocabularyEngine.mergeVocabularyEntry(existingEntry, dup.incoming, decision)
                                } else existingEntry
                            }
                            decksMutable[hostIdx] = hostDeck.copy(entries = updatedEntries, updatedAt = now)
                        }
                    }
                }
            }
        }

        val finalTargetIdx = decksMutable.indexOfFirst { it.id == resolvedTargetId }
        val updatedTargetDeck = decksMutable[finalTargetIdx].let { deck ->
            val combined = (deck.entries + newEntriesToAdd).sortedWith(
                compareBy<VocabularyEntry>(
                    { it.word.trim().lowercase() },
                    { it.partOfSpeech.trim().lowercase() }
                )
            )
            deck.copy(entries = combined, updatedAt = now)
        }
        decksMutable[finalTargetIdx] = updatedTargetDeck

        val finalDecks = decksMutable.toList()
        _vocabularyDecks.value = finalDecks
        persistVocabDecksSnapshotAsync(finalDecks)
        graduateHeadwordsForEntries(newEntriesToAdd + analysis.duplicateItems.map { it.incoming }, cleanLang)
        refreshActiveWordOfTheDay()
        onStatusMessage("Saved \"${updatedTargetDeck.title}\" (${updatedTargetDeck.entries.size} words)")
        return updatedTargetDeck
    }

    fun commitSmartRoutedVocabularyImport(
        targets: List<VocabularySmartRouteTargetChoice>,
        entryBucketById: Map<String, String>,
        analysis: VocabularyImportAnalysis,
        decisions: Map<String, VocabularyMergeDecision>
    ): List<VocabularyDeck> {
        if (targets.isEmpty()) return emptyList()
        val now = System.currentTimeMillis()
        val decksMutable = _vocabularyDecks.value.toMutableList()
        val deckIdByBucketKey = mutableMapOf<String, String>()
        val addedEntriesByDeckId = mutableMapOf<String, MutableList<VocabularyEntry>>()

        val targetByBucketKey = targets.associateBy { it.bucketKey }
        targets.forEach { target ->
            val cleanLang = target.language.trim().ifBlank { "English" }
            val safeLevel = VocabularyLevel.fromCode(target.levelCode)
                .takeUnless { it == VocabularyLevel.MIXED }
                ?: VocabularyLevel.INTERMEDIATE
            val safeCustom = if (safeLevel == VocabularyLevel.CUSTOM) target.customLevelLabel.trim() else ""

            val explicitIdx = target.targetDeckId?.let { id -> decksMutable.indexOfFirst { it.id == id } } ?: -1
            val existingIdx = if (explicitIdx >= 0) {
                explicitIdx
            } else {
                decksMutable.indexOfFirst { deck ->
                    deck.language.trim().equals(cleanLang, ignoreCase = true) &&
                        deck.resolvedLevel() == safeLevel &&
                        (safeLevel != VocabularyLevel.CUSTOM || deck.customLevelLabel.trim().equals(safeCustom, ignoreCase = true))
                }
            }
            val resolvedId = if (existingIdx >= 0) {
                val existingDeck = decksMutable[existingIdx]
                val cleanTrans = target.translationLanguage.trim()
                if (existingDeck.translationLanguage.isBlank() && cleanTrans.isNotBlank()) {
                    decksMutable[existingIdx] = existingDeck.copy(
                        translationLanguage = cleanTrans,
                        updatedAt = now
                    )
                }
                existingDeck.id
            } else {
                val newDeck = VocabularyDeck(
                    title = target.customTitle.trim().ifBlank { "$cleanLang • ${safeLevel.displayTitle(safeCustom)}" },
                    language = cleanLang,
                    languageVariant = target.languageVariant.trim(),
                    translationLanguage = target.translationLanguage.trim(),
                    levelCode = safeLevel.code,
                    customLevelLabel = safeCustom,
                    domain = target.domain.trim().ifBlank { "General" },
                    entries = emptyList(),
                    createdAt = now,
                    updatedAt = now
                )
                decksMutable.add(0, newDeck)
                newDeck.id
            }
            deckIdByBucketKey[target.bucketKey] = resolvedId
            addedEntriesByDeckId.getOrPut(resolvedId) { mutableListOf() }
        }

        val fallbackDeckId = deckIdByBucketKey.values.first()

        analysis.uniqueNewEntries.forEach { entry ->
            val bucketKey = entryBucketById[entry.id]
            val targetId = (bucketKey?.let { deckIdByBucketKey[it] }) ?: fallbackDeckId
            val targetChoice = bucketKey?.let { targetByBucketKey[it] }
            val stampedEntry = if (targetChoice != null) {
                entry.copy(
                    language = targetChoice.language.trim().ifBlank { entry.language },
                    languageVariant = targetChoice.languageVariant.trim().ifBlank { entry.languageVariant },
                    translationLanguage = targetChoice.translationLanguage.trim().ifBlank { entry.translationLanguage }
                )
            } else entry
            addedEntriesByDeckId.getOrPut(targetId) { mutableListOf() }.add(stampedEntry)
        }

        analysis.duplicateItems.forEach { dup ->
            val decision = decisions[dup.id] ?: VocabularyMergeDecision(action = VocabularyDuplicateAction.SKIP)
            when (decision.action) {
                VocabularyDuplicateAction.SKIP -> Unit
                VocabularyDuplicateAction.KEEP_SEPARATE -> {
                    val bucketKey = entryBucketById[dup.incoming.id]
                    val targetId = (bucketKey?.let { deckIdByBucketKey[it] }) ?: fallbackDeckId
                    addedEntriesByDeckId.getOrPut(targetId) { mutableListOf() }.add(
                        dup.incoming.copy(id = UUID.randomUUID().toString(), createdAt = now, updatedAt = now)
                    )
                }
                VocabularyDuplicateAction.MERGE_SEGMENTS,
                VocabularyDuplicateAction.REPLACE_EXISTING -> {
                    if (dup.isIntraBatch) {
                        var updatedInBatch = false
                        addedEntriesByDeckId.values.forEach { bucketList ->
                            val idx = bucketList.indexOfFirst { it.id == dup.existing.id }
                            if (idx >= 0) {
                                bucketList[idx] = VocabularyEngine.mergeVocabularyEntry(bucketList[idx], dup.incoming, decision)
                                updatedInBatch = true
                            }
                        }
                        if (!updatedInBatch) {
                            val hostIdx = decksMutable.indexOfFirst { it.id == dup.existingDeckId }
                            if (hostIdx >= 0) {
                                val hostDeck = decksMutable[hostIdx]
                                val updatedEntries = hostDeck.entries.map { existingEntry ->
                                    if (existingEntry.id == dup.existing.id) {
                                        VocabularyEngine.mergeVocabularyEntry(existingEntry, dup.incoming, decision)
                                    } else existingEntry
                                }
                                decksMutable[hostIdx] = hostDeck.copy(entries = updatedEntries, updatedAt = now)
                            }
                        }
                    } else {
                        val hostIdx = decksMutable.indexOfFirst { it.id == dup.existingDeckId }
                        if (hostIdx >= 0) {
                            val hostDeck = decksMutable[hostIdx]
                            val updatedEntries = hostDeck.entries.map { existingEntry ->
                                if (existingEntry.id == dup.existing.id) {
                                    VocabularyEngine.mergeVocabularyEntry(existingEntry, dup.incoming, decision)
                                } else existingEntry
                            }
                            decksMutable[hostIdx] = hostDeck.copy(entries = updatedEntries, updatedAt = now)
                        }
                    }
                }
            }
        }

        val touchedDecks = mutableListOf<VocabularyDeck>()
        val targetDeckIds = deckIdByBucketKey.values.toSet()
        for (i in decksMutable.indices) {
            val deck = decksMutable[i]
            val incomingList = addedEntriesByDeckId[deck.id].orEmpty()
            if (deck.id in targetDeckIds || incomingList.isNotEmpty()) {
                val combined = (deck.entries + incomingList).sortedWith(
                    compareBy<VocabularyEntry>(
                        { it.word.trim().lowercase() },
                        { it.partOfSpeech.trim().lowercase() }
                    )
                )
                val updated = deck.copy(entries = combined, updatedAt = now)
                decksMutable[i] = updated
                if (deck.id in targetDeckIds) touchedDecks.add(updated)
            }
        }

        val finalDecks = decksMutable.toList()
        _vocabularyDecks.value = finalDecks
        persistVocabDecksSnapshotAsync(finalDecks)
        val routedEntries = addedEntriesByDeckId.values.flatten() + analysis.duplicateItems.map { it.incoming }
        graduateHeadwordsForEntries(routedEntries, fallbackLanguage = "")
        refreshActiveWordOfTheDay()
        val totalAdded = addedEntriesByDeckId.values.sumOf { it.size }
        onStatusMessage("Routed $totalAdded word(s) across ${touchedDecks.size} set(s)")
        return touchedDecks
    }

    fun renameVocabularyDeck(
        deckId: String,
        newTitle: String,
        language: String,
        translationLanguage: String,
        levelCode: String,
        customLevelLabel: String,
        languageVariant: String = ""
    ) {
        val cleanTitle = newTitle.trim()
        if (cleanTitle.isBlank()) return
        val now = System.currentTimeMillis()
        val updated = _vocabularyDecks.value.map { deck ->
            if (deck.id == deckId) {
                val cleanLang = language.trim().ifBlank { deck.language }
                deck.copy(
                    title = cleanTitle,
                    language = cleanLang,
                    languageVariant = languageVariant.trim(),
                    translationLanguage = translationLanguage.trim(),
                    levelCode = levelCode,
                    customLevelLabel = customLevelLabel.trim(),
                    updatedAt = now
                )
            } else deck
        }
        _vocabularyDecks.value = updated
        persistVocabDecksSnapshotAsync(updated)
        refreshActiveWordOfTheDay()
    }

    fun deleteVocabularyDeck(deckId: String) {
        val updated = _vocabularyDecks.value.filterNot { it.id == deckId }
        val validIds = updated.asSequence().flatMap { it.entries.asSequence() }.map { it.id }.toSet()
        val updatedLinks = _vocabularyEntryFolderLinks.value.filter { it.entryId in validIds }
        val updatedSrs = _vocabularySrsByDeck.value.toMutableMap().apply { remove(deckId) }.toMap()
        _vocabularyDecks.value = updated
        _vocabularyEntryFolderLinks.value = updatedLinks
        _vocabularySrsByDeck.value = updatedSrs
        persistFullVocabStateAsync(
            decks = updated,
            links = updatedLinks,
            srsByDeck = updatedSrs
        )
        refreshActiveWordOfTheDay()
    }

    fun toggleVocabularyEntryBookmark(deckId: String, entryId: String) {
        var nextBookmarked: Boolean? = null
        val now = System.currentTimeMillis()
        val updated = _vocabularyDecks.value.map { deck ->
            if (deck.id != deckId) deck else deck.copy(
                entries = deck.entries.map { e ->
                    if (e.id == entryId) {
                        val toggled = !e.isBookmarked
                        nextBookmarked = toggled
                        e.copy(isBookmarked = toggled, updatedAt = now)
                    } else e
                },
                updatedAt = now
            )
        }
        val targetBookmarked = nextBookmarked ?: return
        _vocabularyDecks.value = updated
        scope.launch(Dispatchers.IO) {
            VocabularyRepository.toggleEntryBookmark(db, appPreferences, entryId, targetBookmarked, now)
        }
    }

    fun deleteVocabularyEntry(deckId: String, entryId: String) {
        val now = System.currentTimeMillis()
        val updated = _vocabularyDecks.value.mapNotNull { deck ->
            if (deck.id != deckId) {
                deck
            } else {
                val remaining = deck.entries.filterNot { it.id == entryId }
                if (remaining.isEmpty()) null else deck.copy(entries = remaining, updatedAt = now)
            }
        }
        val updatedLinks = _vocabularyEntryFolderLinks.value.filterNot { it.entryId == entryId }
        _vocabularyDecks.value = updated
        _vocabularyEntryFolderLinks.value = updatedLinks
        val deckStillExists = updated.any { it.id == deckId }
        val allSrs = _vocabularySrsByDeck.value.toMutableMap()
        var srsChanged = false
        if (!deckStillExists) {
            if (allSrs.remove(deckId) != null) srsChanged = true
        } else {
            val deckSrs = allSrs[deckId]?.toMutableMap()
            if (deckSrs != null && deckSrs.remove(entryId) != null) {
                if (deckSrs.isEmpty()) allSrs.remove(deckId) else allSrs[deckId] = deckSrs
                srsChanged = true
            }
        }
        if (srsChanged) {
            _vocabularySrsByDeck.value = allSrs.toMap()
        }
        scope.launch(Dispatchers.IO) {
            VocabularyRepository.saveDecksSnapshot(db, appPreferences, updated)
            if (!deckStillExists) {
                VocabularyRepository.deleteSrsForDeck(db, deckId)
            } else if (srsChanged) {
                VocabularyRepository.deleteSrsForEntry(db, deckId, entryId)
            }
        }
        refreshActiveWordOfTheDay()
    }

    fun rateVocabularyEntry(deckId: String, entryId: String, rating: SrsRating) {
        val now = TrustedTimeManager.getTrustedTimeMillis()
        val allSrs = _vocabularySrsByDeck.value.toMutableMap()
        val deckSrs = (allSrs[deckId] ?: emptyMap()).toMutableMap()
        val nextState = SpacedRepetitionEngine.computeNextState(
            current = deckSrs[entryId],
            blockIndex = 0,
            rating = rating,
            nowMillis = now
        )
        deckSrs[entryId] = nextState
        allSrs[deckId] = deckSrs
        _vocabularySrsByDeck.value = allSrs.toMap()
        scope.launch(Dispatchers.IO) {
            VocabularyRepository.upsertSrsState(db, appPreferences, deckId, entryId, nextState)
        }
    }

    fun resetVocabularyDeckSrs(deckId: String) {
        val allSrs = _vocabularySrsByDeck.value.toMutableMap()
        allSrs.remove(deckId)
        _vocabularySrsByDeck.value = allSrs.toMap()
        scope.launch(Dispatchers.IO) {
            VocabularyRepository.deleteSrsForDeck(db, deckId)
        }
    }

    fun resetVocabularyLevelSrs(
        language: String,
        levelCode: String,
        customLevelLabel: String = ""
    ) {
        val cleanLang = language.trim().ifBlank { "English" }
        val targetLevel = VocabularyLevel.fromCode(levelCode)
            .takeUnless { it == VocabularyLevel.MIXED }
            ?: VocabularyLevel.INTERMEDIATE
        val cleanCustom = if (targetLevel == VocabularyLevel.CUSTOM) customLevelLabel.trim() else ""

        val allSrs = _vocabularySrsByDeck.value.mapValues { it.value.toMutableMap() }.toMutableMap()
        var changed = false
        _vocabularyDecks.value
            .filter { it.language.trim().ifBlank { "English" }.equals(cleanLang, ignoreCase = true) }
            .forEach { deck ->
                val deckSrs = allSrs[deck.id] ?: return@forEach
                val matchingIds = deck.entries.filter { entry ->
                    val (entryLvl, entryCustom) = VocabularyEngine.resolveEffectiveEntryLevel(entry, deck)
                    if (targetLevel == VocabularyLevel.CUSTOM) {
                        entryLvl == VocabularyLevel.CUSTOM && entryCustom.equals(cleanCustom, ignoreCase = true)
                    } else {
                        entryLvl == targetLevel
                    }
                }.map { it.id }
                matchingIds.forEach { id ->
                    if (deckSrs.remove(id) != null) changed = true
                }
                if (deckSrs.isEmpty()) allSrs.remove(deck.id) else allSrs[deck.id] = deckSrs
            }
        if (changed) {
            val snapshotSrs = allSrs.mapValues { it.value.toMap() }
            _vocabularySrsByDeck.value = snapshotSrs
            persistFullVocabStateAsync(srsByDeck = snapshotSrs)
        }
        onStatusMessage("Reset spaced repetition progress for $cleanLang • ${targetLevel.displayTitle(cleanCustom)}")
    }

    fun deleteVocabularyLevelFolder(
        language: String,
        levelCode: String,
        customLevelLabel: String = ""
    ) {
        val cleanLang = language.trim().ifBlank { "English" }
        val targetLevel = VocabularyLevel.fromCode(levelCode)
            .takeUnless { it == VocabularyLevel.MIXED }
            ?: VocabularyLevel.INTERMEDIATE
        val cleanCustom = if (targetLevel == VocabularyLevel.CUSTOM) customLevelLabel.trim() else ""
        val now = System.currentTimeMillis()
        val allSrs = _vocabularySrsByDeck.value.mapValues { it.value.toMutableMap() }.toMutableMap()
        var removedCount = 0

        val updatedDecks = _vocabularyDecks.value.mapNotNull { deck ->
            if (!deck.language.trim().ifBlank { "English" }.equals(cleanLang, ignoreCase = true)) {
                deck
            } else {
                val removedIds = mutableListOf<String>()
                val kept = deck.entries.filter { entry ->
                    val (entryLvl, entryCustom) = VocabularyEngine.resolveEffectiveEntryLevel(entry, deck)
                    val matches = if (targetLevel == VocabularyLevel.CUSTOM) {
                        entryLvl == VocabularyLevel.CUSTOM && entryCustom.equals(cleanCustom, ignoreCase = true)
                    } else {
                        entryLvl == targetLevel
                    }
                    if (matches) {
                        removedIds.add(entry.id)
                        false
                    } else {
                        true
                    }
                }
                if (removedIds.isEmpty()) {
                    deck
                } else {
                    removedCount += removedIds.size
                    val deckSrs = allSrs[deck.id]
                    if (deckSrs != null) {
                        removedIds.forEach { deckSrs.remove(it) }
                        if (deckSrs.isEmpty()) allSrs.remove(deck.id) else allSrs[deck.id] = deckSrs
                    }
                    if (kept.isEmpty()) null else deck.copy(entries = kept, updatedAt = now)
                }
            }
        }

        if (removedCount > 0) {
            val validIds = updatedDecks.asSequence().flatMap { it.entries.asSequence() }.map { it.id }.toSet()
            val updatedLinks = _vocabularyEntryFolderLinks.value.filter { it.entryId in validIds }
            val snapshotSrs = allSrs.mapValues { it.value.toMap() }
            _vocabularyDecks.value = updatedDecks
            _vocabularyEntryFolderLinks.value = updatedLinks
            _vocabularySrsByDeck.value = snapshotSrs
            persistFullVocabStateAsync(
                decks = updatedDecks,
                links = updatedLinks,
                srsByDeck = snapshotSrs
            )
            refreshActiveWordOfTheDay()
            onStatusMessage("Removed $removedCount word(s) from $cleanLang • ${targetLevel.displayTitle(cleanCustom)}")
        }
    }

    fun upsertVocabularyFolderPath(
        language: String,
        rawPath: String,
        description: String = "",
        parentFolderId: String? = null
    ): VocabularyFolder? {
        val cleanLang = language.trim().ifBlank { "English" }
        val cleanInput = rawPath.trim()
        if (cleanInput.isBlank()) return null
        val fullPath = if (parentFolderId != null) {
            val tree = VocabularyEngine.compileVocabularyFolderTree(
                language = cleanLang,
                decks = _vocabularyDecks.value,
                folders = _vocabularyFolders.value,
                links = _vocabularyEntryFolderLinks.value,
                srsByDeck = _vocabularySrsByDeck.value
            )
            val parentNode = tree.nodeById[parentFolderId]
            if (parentNode != null && parentNode.depth + 1 >= VocabularyFolderPathHelper.MAX_FOLDER_DEPTH) {
                onStatusMessage("Topic folders allow max ${VocabularyFolderPathHelper.MAX_FOLDER_DEPTH} levels (Parent > Child). Use #tags for finer distinctions.")
                return null
            }
            if (parentNode != null) {
                "${parentNode.breadcrumbDisplay} > $cleanInput"
            } else {
                cleanInput
            }
        } else {
            cleanInput
        }
        val res = VocabularyEngine.ensureFolderPath(
            language = cleanLang,
            rawPath = fullPath,
            existingFolders = _vocabularyFolders.value,
            description = description
        ) ?: return null

        val (targetFolder, updatedFolders) = res
        _vocabularyFolders.value = updatedFolders
        val currentLinks = _vocabularyEntryFolderLinks.value
        scope.launch(Dispatchers.IO) {
            VocabularyRepository.saveFoldersAndLinks(db, appPreferences, updatedFolders, currentLinks)
        }
        onStatusMessage("Saved folder \"${targetFolder.name}\"")
        return targetFolder
    }

    fun renameVocabularyFolder(
        folderId: String,
        newName: String,
        description: String = ""
    ) {
        val updatedFolders = VocabularyEngine.renameFolderAndRebuildPaths(
            folderId = folderId,
            newName = newName,
            newDescription = description,
            folders = _vocabularyFolders.value
        )
        if (updatedFolders == _vocabularyFolders.value) return
        _vocabularyFolders.value = updatedFolders
        val currentLinks = _vocabularyEntryFolderLinks.value
        scope.launch(Dispatchers.IO) {
            VocabularyRepository.saveFoldersAndLinks(db, appPreferences, updatedFolders, currentLinks)
        }
        onStatusMessage("Updated folder \"${newName.trim()}\"")
    }

    fun deleteVocabularyFolder(folderId: String) {
        val currentFolders = _vocabularyFolders.value
        val target = currentFolders.firstOrNull { it.id == folderId } ?: return
        val idsToDelete = VocabularyEngine.collectFolderSubtreeIds(folderId, currentFolders)
        val remainingFolders = currentFolders.filterNot { it.id in idsToDelete }
        val remainingLinks = _vocabularyEntryFolderLinks.value.filterNot { it.folderId in idsToDelete }
        val now = System.currentTimeMillis()
        val updatedDecks = _vocabularyDecks.value.map { deck ->
            var touched = false
            val nextEntries = deck.entries.map { entry ->
                val filteredFolderIds = entry.folderIds.filterNot { it in idsToDelete }
                if (filteredFolderIds.size != entry.folderIds.size) {
                    touched = true
                    entry.copy(folderIds = filteredFolderIds, updatedAt = now)
                } else entry
            }
            if (touched) deck.copy(entries = nextEntries, updatedAt = now) else deck
        }
        _vocabularyFolders.value = remainingFolders
        _vocabularyEntryFolderLinks.value = remainingLinks
        _vocabularyDecks.value = updatedDecks
        persistFullVocabStateAsync(
            decks = updatedDecks,
            folders = remainingFolders,
            links = remainingLinks
        )
        onStatusMessage("Removed folder \"${target.name}\" (all A1–C2 cards & SRS preserved)")
    }

    fun unlinkVocabularyEntryFromFolder(entryId: String, folderId: String) {
        val currentLinks = _vocabularyEntryFolderLinks.value
        val nextLinks = currentLinks.filterNot { it.entryId == entryId && it.folderId == folderId }
        if (nextLinks.size == currentLinks.size) return
        val now = System.currentTimeMillis()
        val remainingFolderIds = nextLinks.filter { it.entryId == entryId }.map { it.folderId }
        val updatedDecks = _vocabularyDecks.value.map { deck ->
            var touched = false
            val nextEntries = deck.entries.map { e ->
                if (e.id == entryId) {
                    touched = true
                    e.copy(folderIds = remainingFolderIds, updatedAt = now)
                } else e
            }
            if (touched) deck.copy(entries = nextEntries, updatedAt = now) else deck
        }
        _vocabularyEntryFolderLinks.value = nextLinks
        _vocabularyDecks.value = updatedDecks
        persistFullVocabStateAsync(decks = updatedDecks, links = nextLinks)
        onStatusMessage("Unlinked word from folder (A1–C2 card kept)")
    }

    fun assignVocabularyEntryFoldersAndGlossary(
        deckId: String,
        entryId: String,
        selectedFolderIds: List<String>,
        folderNotesByFolderId: Map<String, String>,
        glossaryDetails: VocabularyGlossaryDetails
    ) {
        val now = System.currentTimeMillis()
        val validFolderIds = _vocabularyFolders.value.map { it.id }.toSet()
        val cleanSelected = selectedFolderIds.distinct().filter { it in validFolderIds }
        val otherLinks = _vocabularyEntryFolderLinks.value.filterNot { it.entryId == entryId }
        val oldLinksForEntry = _vocabularyEntryFolderLinks.value
            .filter { it.entryId == entryId }
            .associateBy { it.folderId }
        val newEntryLinks = cleanSelected.mapIndexed { idx, fId ->
            val old = oldLinksForEntry[fId]
            VocabularyEntryFolderLink(
                entryId = entryId,
                folderId = fId,
                isPrimary = idx == 0,
                folderNote = folderNotesByFolderId[fId]?.trim().orEmpty(),
                assignedAt = old?.assignedAt ?: now
            )
        }
        val nextLinks = otherLinks + newEntryLinks
        val updatedDecks = _vocabularyDecks.value.map { deck ->
            val hasEntry = deck.id == deckId || deck.entries.any { it.id == entryId }
            if (!hasEntry) deck else {
                var changed = false
                val nextEntries = deck.entries.map { e ->
                    if (e.id == entryId) {
                        changed = true
                        e.copy(
                            folderIds = cleanSelected,
                            glossaryDetails = glossaryDetails,
                            updatedAt = now
                        )
                    } else e
                }
                if (changed) deck.copy(entries = nextEntries, updatedAt = now) else deck
            }
        }
        _vocabularyEntryFolderLinks.value = nextLinks
        _vocabularyDecks.value = updatedDecks
        persistFullVocabStateAsync(decks = updatedDecks, links = nextLinks)
        onStatusMessage("Updated folders & glossary details")
    }

    fun unlockCategorizationRecheck(entryIds: Set<String>) {
        if (entryIds.isEmpty()) return
        _approvedCategorizationRecheckIds.value = _approvedCategorizationRecheckIds.value + entryIds
    }

    fun consumeCategorizationRecheck(entryIds: Set<String> = emptySet()) {
        if (entryIds.isEmpty()) {
            _approvedCategorizationRecheckIds.value = emptySet()
        } else {
            _approvedCategorizationRecheckIds.value = _approvedCategorizationRecheckIds.value - entryIds
        }
    }

    fun applyVocabularyCategorizationPlan(
        language: String,
        acceptedAssignments: List<CategorizedAssignmentPreview>,
        acceptedDiscards: List<UncategorizableDecisionPreview>,
        subcategorizeParentFolderId: String? = null
    ): CategorizationApplyOutcome {
        val approvedIds = _approvedCategorizationRecheckIds.value
        val outcome = VocabularyCategorizationEngine.applyCategorizationPlan(
            language = language,
            decks = _vocabularyDecks.value,
            folders = _vocabularyFolders.value,
            links = _vocabularyEntryFolderLinks.value,
            exclusions = _vocabCategorizationExclusions.value,
            acceptedAssignments = acceptedAssignments,
            acceptedDiscards = acceptedDiscards,
            subcategorizeParentFolderId = subcategorizeParentFolderId,
            recheckApprovedEntryIds = approvedIds
        )
        _vocabularyDecks.value = outcome.updatedDecks
        _vocabularyFolders.value = outcome.updatedFolders
        _vocabularyEntryFolderLinks.value = outcome.updatedLinks
        _vocabCategorizationExclusions.value = outcome.updatedExclusions
        val processedIds = (acceptedAssignments.map { it.entry.id } + acceptedDiscards.map { it.entry.id }).toSet()
        if (processedIds.isNotEmpty() && approvedIds.isNotEmpty()) {
            _approvedCategorizationRecheckIds.value = approvedIds - processedIds
        }
        persistFullVocabStateAsync(
            decks = outcome.updatedDecks,
            folders = outcome.updatedFolders,
            links = outcome.updatedLinks
        )
        appPreferences.saveVocabCategorizationExclusions(outcome.updatedExclusions)
        val summaryParts = buildList {
            if (outcome.categorizedWordsCount > 0) add("categorized ${outcome.categorizedWordsCount} word(s)")
            if (outcome.foldersCreatedCount > 0) add("created ${outcome.foldersCreatedCount} folder(s)")
            if (outcome.tagsAttachedCount > 0) add("attached ${outcome.tagsAttachedCount} tag(s)")
            if (outcome.movedFromParentCount > 0) add("refined ${outcome.movedFromParentCount} from parent")
            if (outcome.discardedWordsCount > 0) add("locked ${outcome.discardedWordsCount} discarded")
        }
        if (summaryParts.isNotEmpty()) {
            onStatusMessage("Topic Organizer: ${summaryParts.joinToString(", ")}")
        }
        return outcome
    }

    fun consolidateSmallVocabularySubfolders(
        language: String,
        minWords: Int = VocabularyFolderPathHelper.MIN_SUBFOLDER_WORDS_THRESHOLD
    ): MicroFolderConsolidationOutcome {
        val outcome = VocabularyCategorizationEngine.consolidateMicroFoldersToTags(
            language = language,
            decks = _vocabularyDecks.value,
            folders = _vocabularyFolders.value,
            links = _vocabularyEntryFolderLinks.value,
            minWords = minWords
        )
        if (outcome.consolidatedFoldersCount == 0) {
            onStatusMessage("No micro sub-folders under $minWords words to consolidate")
            return outcome
        }
        _vocabularyDecks.value = outcome.updatedDecks
        _vocabularyFolders.value = outcome.updatedFolders
        _vocabularyEntryFolderLinks.value = outcome.updatedLinks
        persistFullVocabStateAsync(
            decks = outcome.updatedDecks,
            folders = outcome.updatedFolders,
            links = outcome.updatedLinks
        )
        onStatusMessage(
            "Consolidated ${outcome.consolidatedFoldersCount} sub-folder(s) into #tags (${outcome.taggedEntriesCount} word(s) tagged)"
        )
        return outcome
    }

    fun removeVocabularyEntryTag(deckId: String, entryId: String, tag: String) {
        val cleanTag = VocabularyGlossaryDetails.normalizeTag(tag)
        if (cleanTag.isBlank()) return
        val now = System.currentTimeMillis()
        var removedCount = 0
        val updatedDecks = _vocabularyDecks.value.map { deck ->
            val canTouchDeck = deck.id == deckId || deck.entries.any { it.id == entryId }
            if (!canTouchDeck) {
                deck
            } else {
                var deckChanged = false
                val nextEntries = deck.entries.map { e ->
                    if (e.id != entryId) {
                        e
                    } else {
                        val nextGlossary = e.glossaryDetails.removingTag(cleanTag)
                        if (nextGlossary != e.glossaryDetails) {
                            deckChanged = true
                            removedCount++
                            e.copy(glossaryDetails = nextGlossary, updatedAt = now)
                        } else {
                            e
                        }
                    }
                }
                if (deckChanged) deck.copy(entries = nextEntries, updatedAt = now) else deck
            }
        }
        if (removedCount == 0) return
        _vocabularyDecks.value = updatedDecks
        persistVocabDecksSnapshotAsync(updatedDecks)
        refreshActiveWordOfTheDay()
        onStatusMessage("Removed #$cleanTag tag (word & SRS preserved)")
    }

    fun removeCategorizationExclusion(exclusionId: String) {
        val next = _vocabCategorizationExclusions.value.filterNot { it.id == exclusionId }
        if (next.size == _vocabCategorizationExclusions.value.size) return
        _vocabCategorizationExclusions.value = next
        appPreferences.saveVocabCategorizationExclusions(next)
        onStatusMessage("Removed word from discard exclusion lock")
    }

    fun clearLanguageCategorizationExclusions(language: String) {
        val cleanLang = language.trim().ifBlank { "English" }
        val next = _vocabCategorizationExclusions.value.filterNot {
            it.language.trim().ifBlank { "English" }.equals(cleanLang, ignoreCase = true)
        }
        if (next.size == _vocabCategorizationExclusions.value.size) return
        _vocabCategorizationExclusions.value = next
        appPreferences.saveVocabCategorizationExclusions(next)
        onStatusMessage("Cleared discarded word locks for $cleanLang")
    }

    fun resetVocabularyLanguageSrs(language: String) {
        val cleanLang = language.trim().ifBlank { "English" }
        val langDeckIds = _vocabularyDecks.value
            .filter { it.language.trim().ifBlank { "English" }.equals(cleanLang, ignoreCase = true) }
            .map { it.id }
            .toSet()
        if (langDeckIds.isEmpty()) return
        val allSrs = _vocabularySrsByDeck.value.toMutableMap()
        langDeckIds.forEach { allSrs.remove(it) }
        val snapshotSrs = allSrs.toMap()
        _vocabularySrsByDeck.value = snapshotSrs
        scope.launch(Dispatchers.IO) {
            langDeckIds.forEach { VocabularyRepository.deleteSrsForDeck(db, it) }
        }
        onStatusMessage("Reset spaced repetition progress for $cleanLang")
    }

    fun applyVocabularyAuditFixes(deckId: String, findings: List<VocabularyAuditFinding>) {
        if (findings.isEmpty()) return
        val map = findings.associate { it.entryId to deckId }
        applyMixedVocabularyAuditFixes(map, findings)
    }

    fun applyMixedVocabularyAuditFixes(
        originDeckIdByEntryId: Map<String, String>,
        findings: List<VocabularyAuditFinding>
    ) {
        if (findings.isEmpty()) return
        val findingsByDeck = findings.groupBy { finding ->
            originDeckIdByEntryId[finding.entryId] ?: ""
        }.filterKeys { it.isNotBlank() }
        if (findingsByDeck.isEmpty()) return

        // [DEPRECATED 2026-12-05] Reason: Direct entry map lacked intra-deck duplicate collision guards, A-Z re-sorting, and WOTD/Recent lookup sync on word renames. Restore if: reverting to legacy non-renaming audit.
        val now = System.currentTimeMillis()
        var appliedCount = 0
        var skippedWordCollisionCount = 0
        val renames = mutableMapOf<String, Pair<String, String>>() // oldWordKey -> (newWordKey, newWord)
        val updatedEntriesById = mutableMapOf<String, VocabularyEntry>()

        val updatedDecks = _vocabularyDecks.value.map { deck ->
            val deckFindings = findingsByDeck[deck.id] ?: return@map deck
            val findingByEntryId = deckFindings.associateBy { it.entryId }
            val claimedWordKeys = deck.entries
                .asSequence()
                .filter { findingByEntryId[it.id]?.suggestedWord.isNullOrBlank() }
                .map { it.normalizedWordKey() to it.id }
                .filter { it.first.isNotBlank() }
                .toMap()
                .toMutableMap()

            var anyWordRenamed = false
            val nextEntries = deck.entries.map { entry ->
                val f = findingByEntryId[entry.id] ?: return@map entry
                val requestedWord = f.suggestedWord?.trim().orEmpty()
                val requestedKey = if (requestedWord.isNotBlank()) {
                    VocabularyEntry.normalizeVocabularyWordKey(requestedWord)
                } else ""
                val oldKey = entry.normalizedWordKey()

                val canRename = requestedWord.isNotBlank() &&
                    requestedWord != entry.word.trim() &&
                    requestedKey.isNotBlank() &&
                    (claimedWordKeys[requestedKey] == null || claimedWordKeys[requestedKey] == entry.id)

                if (requestedWord.isNotBlank() && requestedWord != entry.word.trim() && !canRename) {
                    skippedWordCollisionCount++
                }
                if (canRename) {
                    claimedWordKeys.remove(oldKey)
                    claimedWordKeys[requestedKey] = entry.id
                    anyWordRenamed = true
                } else if (oldKey.isNotBlank()) {
                    claimedWordKeys[oldKey] = entry.id
                }

                val patched = VocabularyEngine.applyAuditFinding(
                    entry = entry,
                    finding = f,
                    allowWordRename = canRename
                ).copy(updatedAt = now)

                if (canRename && oldKey.isNotBlank()) {
                    renames[oldKey] = patched.normalizedWordKey() to patched.word.trim()
                }
                updatedEntriesById[patched.id] = patched
                appliedCount++
                patched
            }

            val finalEntries = if (anyWordRenamed) {
                deck.copy(entries = nextEntries).sortedEntriesAscending()
            } else {
                nextEntries
            }
            deck.copy(entries = finalEntries, updatedAt = now)
        }

        _vocabularyDecks.value = updatedDecks
        persistVocabDecksSnapshotAsync(updatedDecks)

        if (updatedEntriesById.isNotEmpty()) {
            _recentVocabLookupsByLang.value = VocabularyRecentLookupStore.syncRenamedEntriesAndPersist(
                prefs = appPreferences,
                currentMap = _recentVocabLookupsByLang.value,
                updatedEntriesById = updatedEntriesById
            )
        }
        if (renames.isNotEmpty()) {
            WordOfTheDayService.syncAfterWordRenames(appPreferences, renames)
        }
        refreshActiveWordOfTheDay()

        val summary = buildString {
            append("Applied $appliedCount vocabulary audit fix(es)")
            if (skippedWordCollisionCount > 0) {
                append(" ($skippedWordCollisionCount duplicate rename skipped)")
            }
        }
        onStatusMessage(summary)
    }

    fun importHeadwordsJson(
        rawJson: String,
        defaultLanguage: String = "English",
        requiredLevelCode: String? = null,
        requiredCustomLevelLabel: String = ""
    ): HeadwordFilterResult {
        val parsed = VocabularyEngine.parseHeadwordsJson(rawJson, defaultLanguage)
        val filterResult = VocabularyEngine.filterNewHeadwords(
            incoming = parsed,
            existingDecks = _vocabularyDecks.value,
            existingQueue = _headwordInbox.value,
            dismissedKeys = _dismissedWordKeys.value,
            requiredLevelCode = requiredLevelCode,
            requiredCustomLevelLabel = requiredCustomLevelLabel
        )
        if (filterResult.addedItems.isNotEmpty()) {
            val updatedQueue = _headwordInbox.value + filterResult.addedItems
            _headwordInbox.value = updatedQueue
            appPreferences.saveHeadwordInbox(updatedQueue)
        }
        val skippedTotal = filterResult.skippedAlreadyInDeckCount +
            filterResult.skippedAlreadyInQueueCount +
            filterResult.skippedDismissedCount +
            filterResult.skippedOffLevelCount
        val msg = if (filterResult.addedItems.isNotEmpty()) {
            "Added ${filterResult.addedItems.size} headword(s) to inbox" +
                if (skippedTotal > 0) " (Skipped $skippedTotal duplicate/off-level/dismissed)" else ""
        } else {
            "No new headwords added" +
                if (skippedTotal > 0) " (Skipped $skippedTotal duplicate/off-level/dismissed)" else ""
        }
        onStatusMessage(msg)
        return filterResult
    }

    fun addQuickHeadwordsToInbox(
        rawInput: String,
        defaultLanguage: String = "English",
        defaultLevelCode: String = "B2"
    ): HeadwordFilterResult {
        val parsed = VocabularyEngine.parseQuickCaptureHeadwords(
            rawInput = rawInput,
            defaultLanguage = defaultLanguage,
            defaultLevelCode = defaultLevelCode
        )
        val filterResult = VocabularyEngine.filterNewHeadwords(
            incoming = parsed,
            existingDecks = _vocabularyDecks.value,
            existingQueue = _headwordInbox.value,
            dismissedKeys = _dismissedWordKeys.value
        )
        if (filterResult.addedItems.isNotEmpty()) {
            val updatedQueue = _headwordInbox.value + filterResult.addedItems
            _headwordInbox.value = updatedQueue
            appPreferences.saveHeadwordInbox(updatedQueue)
        }
        val skippedTotal = filterResult.skippedAlreadyInDeckCount +
            filterResult.skippedAlreadyInQueueCount +
            filterResult.skippedDismissedCount
        onStatusMessage(
            if (filterResult.addedItems.isNotEmpty()) {
                "Stored ${filterResult.addedItems.size} headword(s) silently in inbox" +
                    if (skippedTotal > 0) " (Skipped $skippedTotal duplicate/saved/ignored)" else ""
            } else {
                "No new headwords stored" +
                    if (skippedTotal > 0) " (Skipped $skippedTotal duplicate/saved/ignored)" else ""
            }
        )
        return filterResult
    }

    fun dismissHeadword(queueItemId: String) {
        val item = _headwordInbox.value.firstOrNull { it.id == queueItemId } ?: return
        val norm = item.normalizedWordKey()
        dismissedScopeByWordKey[norm] = item.language.trim().lowercase().ifBlank { "english" } to item.resolvedLevel().code
        val updatedQueue = _headwordInbox.value.filterNot { it.id == queueItemId }
        _headwordInbox.value = updatedQueue
        appPreferences.saveHeadwordInbox(updatedQueue)

        val updatedDismissed = _dismissedWordKeys.value + norm
        _dismissedWordKeys.value = updatedDismissed
        appPreferences.saveDismissedWordKeys(updatedDismissed)

        onStatusMessage("Dismissed '${item.word}' (will not be suggested again)")
    }

    fun removeHeadwordFromInbox(queueItemId: String) {
        val updatedQueue = _headwordInbox.value.filterNot { it.id == queueItemId }
        _headwordInbox.value = updatedQueue
        appPreferences.saveHeadwordInbox(updatedQueue)
        onStatusMessage("Removed headword from inbox")
    }

    fun clearHeadwordInbox() {
        _headwordInbox.value = emptyList()
        appPreferences.saveHeadwordInbox(emptyList())
        onStatusMessage("Headword inbox cleared")
    }

    fun generateEnrichmentPromptForBatch(
        language: String,
        maxCount: Int = 15,
        translationLanguage: String = promptPresetCoordinator.vocabularyPromptState.translationLanguage,
        levelCodeFilter: String? = null,
        categoryFilter: String? = null
    ): String {
        val cleanLevel = levelCodeFilter?.trim()?.takeIf {
            it.isNotBlank() && !it.equals("All", ignoreCase = true)
        }
        val cleanCategory = categoryFilter?.trim()?.takeIf {
            it.isNotBlank() && !it.equals("All", ignoreCase = true)
        }
        val langItems = _headwordInbox.value.filter { item ->
            val matchLang = item.language.equals(language, ignoreCase = true)
            val matchLevel = cleanLevel == null || item.resolvedLevel().code.equals(cleanLevel, ignoreCase = true)
            val matchCat = cleanCategory == null || item.domain.equals(cleanCategory, ignoreCase = true)
            matchLang && matchLevel && matchCat
        }
        val batch = langItems.take(maxCount)
        return VocabularyEngine.buildStage2EnrichmentPrompt(
            items = batch,
            targetLanguage = language,
            nativeExplanationLanguage = translationLanguage,
            preferredVariant = _preferredEnglishVariant.value
        )
    }

    fun importEnrichedStage2CardsFromInbox(
        rawInput: String,
        defaultLanguage: String = "English"
    ): Int {
        val cleanLang = defaultLanguage.trim().ifBlank { "English" }
        val parsed = VocabularyEngine.parseVocabularyInput(
            rawInput = rawInput,
            preferredEnglishVariant = _preferredEnglishVariant.value
        )
        if (parsed.entries.isEmpty()) {
            onStatusMessage(
                parsed.warnings.firstOrNull()
                    ?: "No complete vocabulary cards found. Ensure meanings are included."
            )
            return 0
        }

        val stampedEntries = parsed.entries.map { entry ->
            val resolvedLang = entry.language.trim().ifBlank { cleanLang }
            val resolvedVariant = entry.languageVariant.trim().ifBlank {
                if (VocabularyLanguageVariants.isEnglish(resolvedLang)) _preferredEnglishVariant.value else ""
            }
            entry.copy(language = resolvedLang, languageVariant = resolvedVariant)
        }
        val stampedParse = parsed.copy(entries = stampedEntries)
        val buckets = VocabularyEngine.buildSmartRoutingPlan(
            parseResult = stampedParse,
            allDecks = _vocabularyDecks.value,
            preferredEnglishVariant = _preferredEnglishVariant.value
        )
        val targets = buckets.map { bucket ->
            VocabularySmartRouteTargetChoice(
                bucketKey = bucket.bucketKey,
                targetDeckId = bucket.recommendedDeckId,
                customTitle = bucket.defaultNewTitle,
                language = bucket.language,
                languageVariant = bucket.languageVariant,
                translationLanguage = bucket.translationLanguage,
                levelCode = bucket.levelCode,
                customLevelLabel = bucket.customLevelLabel
            )
        }
        val routeAnalysis = VocabularyEngine.analyzeSmartRoutedImport(
            parseResult = stampedParse,
            buckets = buckets,
            choices = targets.associateBy { it.bucketKey },
            allDecks = _vocabularyDecks.value,
            checkAcrossSameLanguage = true
        )
        val autoMergeDecisions = routeAnalysis.analysis.duplicateItems.associate { dup ->
            dup.id to VocabularyMergeDecision(
                action = VocabularyDuplicateAction.MERGE_SEGMENTS,
                mergeExamples = true,
                mergeTranslation = true,
                mergeSynonymsAndCollocations = true,
                mergeMeaningAndNote = true,
                mergeLevelAndMeta = true
            )
        }
        commitSmartRoutedVocabularyImport(
            targets = targets,
            entryBucketById = routeAnalysis.entryBucketById,
            analysis = routeAnalysis.analysis,
            decisions = autoMergeDecisions
        )
        val graduatedCount = stampedEntries.size
        onStatusMessage("Enriched & graduated $graduatedCount word(s) into Vocabulary Hub")
        return graduatedCount
    }

    private fun graduateHeadwordsForEntries(
        entries: List<VocabularyEntry>,
        fallbackLanguage: String
    ) {
        if (_headwordInbox.value.isEmpty() || entries.isEmpty()) return
        val completedPairs = entries.mapNotNull { entry ->
            val key = entry.normalizedWordKey()
            if (key.isBlank() || (entry.meaning.isBlank() && entry.translation.isBlank())) {
                null
            } else {
                val langKey = entry.language.trim().ifBlank { fallbackLanguage.trim().ifBlank { "English" } }
                    .lowercase()
                langKey to key
            }
        }.toSet()
        if (completedPairs.isEmpty()) return

        val remaining = _headwordInbox.value.filterNot { item ->
            val itemKey = item.normalizedWordKey()
            val itemLang = item.language.trim().ifBlank { "English" }.lowercase()
            (itemLang to itemKey) in completedPairs
        }
        if (remaining.size != _headwordInbox.value.size) {
            _headwordInbox.value = remaining
            appPreferences.saveHeadwordInbox(remaining)
        }
    }

    fun promoteEnrichedEntryToDeck(entry: VocabularyEntry, queueItemId: String? = null) {
        val (targetDeck, updatedDecks) = VocabularyEngine.findOrCreateTargetDeck(
            currentDecks = _vocabularyDecks.value,
            language = entry.language,
            levelCode = entry.levelCode,
            customLevelLabel = entry.customLevelLabel,
            variant = entry.languageVariant
        )
        val withEntry = targetDeck.copy(
            entries = (targetDeck.entries + entry).sortedWith(
                compareBy<VocabularyEntry>(
                    { it.word.trim().lowercase() },
                    { it.partOfSpeech.trim().lowercase() }
                )
            ),
            updatedAt = TrustedTimeManager.getTrustedTimeMillis()
        )
        val finalDecks = updatedDecks.map { if (it.id == withEntry.id) withEntry else it }
        _vocabularyDecks.value = finalDecks
        persistVocabDecksSnapshotAsync(finalDecks)

        if (!queueItemId.isNullOrBlank()) {
            removeHeadwordFromInbox(queueItemId)
        } else {
            graduateHeadwordsForEntries(listOf(entry), entry.language)
        }
        refreshActiveWordOfTheDay()
    }
}
