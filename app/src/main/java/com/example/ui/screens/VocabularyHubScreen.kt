package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.model.FlashcardSrsState
import com.example.model.FlashcardSrsStatus
import com.example.model.SrsRating
import com.example.model.VocabMeaningDisplayMode
import com.example.model.VocabularyCategorizationExclusion
import com.example.model.VocabularyCompiledSource
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyEntryFolderLink
import com.example.model.VocabularyFolder
import com.example.model.VocabularyFolderPathHelper
import com.example.model.VocabularyLanguageVariants
import com.example.model.VocabularyLevel
import com.example.model.VocabularyLevelFolderSummary
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.VocabularyCategorizationDialog
import com.example.ui.components.rememberStableSafeDrawingBottomDp
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamTheme
import com.example.util.CategorizationApplyOutcome
import com.example.util.CategorizedAssignmentPreview
import com.example.util.FeatureToggles
import com.example.util.MicroFolderConsolidationOutcome
import com.example.util.RecentVocabularyLookupItem
import com.example.util.SpacedRepetitionEngine
import com.example.util.TrustedTimeManager
import com.example.util.UncategorizableDecisionPreview
import com.example.util.VocabularyAuditFinding
import com.example.util.VocabularyCategorizationEngine
import com.example.util.VocabularyEngine
import com.example.util.VocabularyImportAnalysis
import com.example.util.VocabularyMergeDecision
import com.example.util.VocabularySmartRouteTargetChoice
import com.example.util.WordOfTheDayUiState
import com.example.util.rememberVocabularyTtsSpeaker
import org.json.JSONArray
import java.util.Locale

private sealed class VocabNavTier {
    data object LanguagesRoot : VocabNavTier()
    data class LanguageFolder(val language: String) : VocabNavTier()
    data class TopicsRoot(val language: String) : VocabNavTier()
    data class RecentWords(val language: String) : VocabNavTier()
    data class FavouriteWords(val language: String) : VocabNavTier()
    data class LevelFolder(
        val language: String,
        val levelCode: String,
        val customLevelLabel: String = ""
    ) : VocabNavTier()
    data class CustomCategoryFolder(
        val language: String,
        val folderId: String,
        val includeSubfolders: Boolean = true
    ) : VocabNavTier()
    data class MixedFolder(
        val language: String,
        val initialTab: Int = 0,
        val initialTagFilter: String = ""
    ) : VocabNavTier()
    data class AllDueReview(val initialTab: Int = 1) : VocabNavTier()
    data class WordDetail(
        val language: String,
        val deckId: String,
        val entryId: String,
        val sourceTitle: String = ""
    ) : VocabNavTier()
}

private val VocabNavTierSaver: Saver<VocabNavTier, Any> = listSaver(
    save = { tier ->
        when (tier) {
            VocabNavTier.LanguagesRoot -> listOf("root")
            is VocabNavTier.LanguageFolder -> listOf("lang", tier.language)
            is VocabNavTier.TopicsRoot -> listOf("topics", tier.language)
            is VocabNavTier.RecentWords -> listOf("recent", tier.language)
            is VocabNavTier.FavouriteWords -> listOf("favourites", tier.language)
            is VocabNavTier.LevelFolder -> listOf("level", tier.language, tier.levelCode, tier.customLevelLabel)
            is VocabNavTier.CustomCategoryFolder -> listOf("custom", tier.language, tier.folderId, tier.includeSubfolders)
            is VocabNavTier.MixedFolder -> listOf("mixed", tier.language, tier.initialTab, tier.initialTagFilter)
            is VocabNavTier.AllDueReview -> listOf("due", tier.initialTab)
            is VocabNavTier.WordDetail -> listOf("word", tier.language, tier.deckId, tier.entryId, tier.sourceTitle)
        }
    },
    restore = { raw ->
        when (raw.firstOrNull() as? String) {
            "lang" -> VocabNavTier.LanguageFolder(raw.getOrNull(1) as? String ?: "English")
            "topics" -> VocabNavTier.TopicsRoot(raw.getOrNull(1) as? String ?: "English")
            "recent" -> VocabNavTier.RecentWords(raw.getOrNull(1) as? String ?: "English")
            "favourites" -> VocabNavTier.FavouriteWords(raw.getOrNull(1) as? String ?: "English")
            "level" -> VocabNavTier.LevelFolder(
                language = raw.getOrNull(1) as? String ?: "English",
                levelCode = raw.getOrNull(2) as? String ?: VocabularyLevel.INTERMEDIATE.code,
                customLevelLabel = raw.getOrNull(3) as? String ?: ""
            )
            "custom" -> VocabNavTier.CustomCategoryFolder(
                language = raw.getOrNull(1) as? String ?: "English",
                folderId = raw.getOrNull(2) as? String ?: "",
                includeSubfolders = raw.getOrNull(3) as? Boolean ?: true
            )
            "mixed" -> VocabNavTier.MixedFolder(
                language = raw.getOrNull(1) as? String ?: "English",
                initialTab = (raw.getOrNull(2) as? Number)?.toInt() ?: 0,
                initialTagFilter = raw.getOrNull(3) as? String ?: ""
            )
            "due" -> VocabNavTier.AllDueReview(
                initialTab = (raw.getOrNull(1) as? Number)?.toInt() ?: 1
            )
            "word" -> VocabNavTier.WordDetail(
                language = raw.getOrNull(1) as? String ?: "English",
                deckId = raw.getOrNull(2) as? String ?: "",
                entryId = raw.getOrNull(3) as? String ?: "",
                sourceTitle = raw.getOrNull(4) as? String ?: ""
            )
            else -> VocabNavTier.LanguagesRoot
        }
    }
)

private fun encodeVocabTierJson(tier: VocabNavTier): String = JSONArray().apply {
    when (tier) {
        VocabNavTier.LanguagesRoot -> put("root")
        is VocabNavTier.LanguageFolder -> { put("lang"); put(tier.language) }
        is VocabNavTier.TopicsRoot -> { put("topics"); put(tier.language) }
        is VocabNavTier.RecentWords -> { put("recent"); put(tier.language) }
        is VocabNavTier.FavouriteWords -> { put("favourites"); put(tier.language) }
        is VocabNavTier.LevelFolder -> { put("level"); put(tier.language); put(tier.levelCode); put(tier.customLevelLabel) }
        is VocabNavTier.CustomCategoryFolder -> { put("custom"); put(tier.language); put(tier.folderId); put(tier.includeSubfolders) }
        is VocabNavTier.MixedFolder -> { put("mixed"); put(tier.language); put(tier.initialTab); put(tier.initialTagFilter) }
        is VocabNavTier.AllDueReview -> { put("due"); put(tier.initialTab) }
        is VocabNavTier.WordDetail -> { put("word"); put(tier.language); put(tier.deckId); put(tier.entryId); put(tier.sourceTitle) }
    }
}.toString()

private fun decodeVocabTierJson(raw: String): VocabNavTier? = runCatching {
    val arr = JSONArray(raw)
    when (arr.optString(0)) {
        "root" -> VocabNavTier.LanguagesRoot
        "lang" -> VocabNavTier.LanguageFolder(arr.optString(1, "English"))
        "topics" -> VocabNavTier.TopicsRoot(arr.optString(1, "English"))
        "recent" -> VocabNavTier.RecentWords(arr.optString(1, "English"))
        "favourites" -> VocabNavTier.FavouriteWords(arr.optString(1, "English"))
        "level" -> VocabNavTier.LevelFolder(
            language = arr.optString(1, "English"),
            levelCode = arr.optString(2, VocabularyLevel.INTERMEDIATE.code),
            customLevelLabel = arr.optString(3, "")
        )
        "custom" -> VocabNavTier.CustomCategoryFolder(
            language = arr.optString(1, "English"),
            folderId = arr.optString(2, ""),
            includeSubfolders = arr.optBoolean(3, true)
        )
        "mixed" -> VocabNavTier.MixedFolder(
            language = arr.optString(1, "English"),
            initialTab = arr.optInt(2, 0),
            initialTagFilter = arr.optString(3, "")
        )
        "due" -> VocabNavTier.AllDueReview(arr.optInt(1, 1))
        "word" -> VocabNavTier.WordDetail(
            language = arr.optString(1, "English"),
            deckId = arr.optString(2, ""),
            entryId = arr.optString(3, ""),
            sourceTitle = arr.optString(4, "")
        )
        else -> null
    }
}.getOrNull()

private val VocabNavBackStackSaver: Saver<List<VocabNavTier>, Any> = listSaver(
    save = { stack -> stack.map(::encodeVocabTierJson) },
    restore = { raw -> raw.mapNotNull { (it as? String)?.let(::decodeVocabTierJson) } }
)

/**
 * Dedicated full-screen Vocabulary Hub — organized into a clean folder hierarchy:
 * Tier 1: Language Folders (+ Global Word Search & Cross-Language Due Review)
 * Tier 2: Proficiency Level Folders (A1 -> C2 -> Custom) + Language-Specific Word of the Day
 *         + Topic Folders + Pinned "Mixed Vocabulary"
 * Tier 3: Words Directly (A-Z Word List & SM-2 Active Recall inside each Level, Topic Folder, or Mixed Compilation).
 */
@Composable
fun VocabularyHubDialog(
    decks: List<VocabularyDeck>,
    srsByDeck: Map<String, Map<String, FlashcardSrsState>>,
    vocabFolders: List<VocabularyFolder> = emptyList(),
    vocabEntryFolderLinks: List<VocabularyEntryFolderLink> = emptyList(),
    categorizationExclusions: List<VocabularyCategorizationExclusion> = emptyList(),
    approvedRecheckEntryIds: Set<String> = emptySet(),
    preferredEnglishVariant: String = VocabularyLanguageVariants.DEFAULT_ENGLISH_VARIANT,
    vocabMeaningDisplayModesByLang: Map<String, VocabMeaningDisplayMode> = emptyMap(),
    onChangeVocabMeaningDisplayMode: (String, VocabMeaningDisplayMode) -> Unit = { _, _ -> },
    wordOfTheDayState: WordOfTheDayUiState = WordOfTheDayUiState.Hidden("", 0),
    vocabularyReminderEnabled: Boolean = false,
    headwordInboxCount: Int = 0,
    headwordInboxCountsByLanguage: Map<String, Int> = emptyMap(),
    initialLanguageFilter: String? = null,
    initialDeckId: String? = null,
    onDismiss: () -> Unit,
    onOpenAiPromptBuilderForVocab: () -> Unit,
    onOpenHeadwordInbox: (languageFilter: String?) -> Unit = {},
    onChangeEnglishVariant: (String) -> Unit = {},
    onToggleVocabularyReminder: (Boolean) -> Unit = {},
    onActiveLanguageChanged: (String?) -> Unit = {},
    onCycleNextWordOfTheDay: (String) -> Unit = {},
    onCommitImport: (
        targetDeckId: String?,
        title: String,
        language: String,
        translationLanguage: String,
        levelCode: String,
        customLevelLabel: String,
        domain: String,
        analysis: VocabularyImportAnalysis,
        decisions: Map<String, VocabularyMergeDecision>,
        languageVariant: String
    ) -> Unit,
    onCommitSmartRoutedImport: ((
        targets: List<VocabularySmartRouteTargetChoice>,
        entryBucketById: Map<String, String>,
        analysis: VocabularyImportAnalysis,
        decisions: Map<String, VocabularyMergeDecision>
    ) -> Unit)? = null,
    onRenameDeck: (deckId: String, newTitle: String, language: String, translationLanguage: String, levelCode: String, customLevelLabel: String, languageVariant: String) -> Unit,
    onDeleteDeck: (deckId: String) -> Unit,
    onToggleEntryBookmark: (deckId: String, entryId: String) -> Unit,
    onDeleteEntry: (deckId: String, entryId: String) -> Unit,
    onRateEntry: (deckId: String, entryId: String, rating: SrsRating) -> Unit,
    onResetDeckSrs: (deckId: String) -> Unit,
    onResetLanguageSrs: (language: String) -> Unit = {},
    onResetLevelSrs: (language: String, levelCode: String, customLevelLabel: String) -> Unit = { _, _, _ -> },
    onDeleteLevelFolder: (language: String, levelCode: String, customLevelLabel: String) -> Unit = { _, _, _ -> },
    onApplyAuditFixes: (deckId: String, findings: List<VocabularyAuditFinding>) -> Unit,
    onApplyMixedAuditFixes: (originDeckIdByEntryId: Map<String, String>, findings: List<VocabularyAuditFinding>) -> Unit = { _, _ -> },
    onUpsertFolderPath: (language: String, rawPath: String, description: String, parentFolderId: String?) -> Unit = { _, _, _, _ -> },
    onRenameFolder: (folderId: String, newName: String, description: String) -> Unit = { _, _, _ -> },
    onDeleteFolder: (folderId: String) -> Unit = {},
    onUnlinkEntryFromFolder: (entryId: String, folderId: String) -> Unit = { _, _ -> },
    onUnlockCategorizationRecheck: (Set<String>) -> Unit = {},
    onApplyCategorizationPlan: (
        language: String,
        acceptedAssignments: List<CategorizedAssignmentPreview>,
        acceptedDiscards: List<UncategorizableDecisionPreview>,
        subcategorizeParentFolderId: String?
    ) -> CategorizationApplyOutcome = { _, _, _, _ ->
        CategorizationApplyOutcome(decks, vocabFolders, vocabEntryFolderLinks, categorizationExclusions, 0, 0, 0, 0)
    },
    onRemoveCategorizationExclusion: (exclusionId: String) -> Unit = {},
    onClearLanguageCategorizationExclusions: (language: String) -> Unit = {},
    onConsolidateSmallSubfolders: (language: String) -> MicroFolderConsolidationOutcome = { _ ->
        MicroFolderConsolidationOutcome(decks, vocabFolders, vocabEntryFolderLinks, 0, 0, 0)
    },
    onRemoveEntryTag: (deckId: String, entryId: String, tag: String) -> Unit = { _, _, _ -> },
    recentVocabLookupsByLang: Map<String, List<RecentVocabularyLookupItem>> = emptyMap(),
    onRecordRecentLookup: (language: String, deckId: String, entry: VocabularyEntry) -> Unit = { _, _, _ -> },
    onClearRecentLookups: (language: String) -> Unit = {},
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() }
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val ttsSpeaker = rememberVocabularyTtsSpeaker()

    fun resolveLevelTierForDeck(
        deck: VocabularyDeck?,
        fallbackLanguage: String = "English",
        entryId: String? = null,
        levelCodeHint: String = "",
        customHint: String = ""
    ): VocabNavTier {
        if (deck != null) {
            val lang = deck.language.trim().ifBlank { fallbackLanguage.ifBlank { "English" } }
            val entry = if (!entryId.isNullOrBlank()) {
                deck.entries.firstOrNull { it.id == entryId }
            } else {
                deck.entries.firstOrNull()
            }
            val (effLvl, effCustom) = if (entry != null) {
                VocabularyEngine.resolveEffectiveEntryLevel(entry, deck)
            } else {
                val safeLvl = VocabularyLevel.fromCode(deck.levelCode)
                    .takeUnless { it == VocabularyLevel.MIXED }
                    ?: VocabularyLevel.INTERMEDIATE
                safeLvl to if (safeLvl == VocabularyLevel.CUSTOM) deck.customLevelLabel.trim() else ""
            }
            return VocabNavTier.LevelFolder(lang, effLvl.code, effCustom)
        }
        val cleanLang = fallbackLanguage.trim().ifBlank { "English" }
        if (levelCodeHint.isNotBlank()) {
            val safeLvl = VocabularyLevel.fromCode(levelCodeHint)
                .takeUnless { it == VocabularyLevel.MIXED }
                ?: VocabularyLevel.INTERMEDIATE
            val cleanCustom = if (safeLvl == VocabularyLevel.CUSTOM) customHint.trim() else ""
            return VocabNavTier.LevelFolder(cleanLang, safeLvl.code, cleanCustom)
        }
        return VocabNavTier.LanguageFolder(cleanLang)
    }

    var navTier by rememberSaveable(initialDeckId, initialLanguageFilter, stateSaver = VocabNavTierSaver) {
        mutableStateOf<VocabNavTier>(
            when {
                !initialDeckId.isNullOrBlank() -> {
                    val host = decks.firstOrNull { it.id == initialDeckId }
                    if (host != null) {
                        resolveLevelTierForDeck(host)
                    } else {
                        VocabNavTier.LanguagesRoot
                    }
                }
                !initialLanguageFilter.isNullOrBlank() && !initialLanguageFilter.equals("All", ignoreCase = true) -> {
                    VocabNavTier.LanguageFolder(initialLanguageFilter.trim())
                }
                else -> VocabNavTier.LanguagesRoot
            }
        )
    }

    var wordOriginStack by rememberSaveable(initialDeckId, initialLanguageFilter, stateSaver = VocabNavBackStackSaver) {
        mutableStateOf<List<VocabNavTier>>(emptyList())
    }

    var hubSearchQuery by rememberSaveable { mutableStateOf("") }
    var importTargetDeck by remember { mutableStateOf<VocabularyDeck?>(null) }
    var importInitialLanguage by remember { mutableStateOf("English") }
    var importInitialLevelCode by remember { mutableStateOf(VocabularyLevel.INTERMEDIATE.code) }
    var importInitialCustomLabel by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }

    var auditTargetDeck by remember { mutableStateOf<VocabularyDeck?>(null) }
    var auditMixedSources by remember { mutableStateOf<Map<String, VocabularyCompiledSource>?>(null) }
    var pendingResetLevel by remember { mutableStateOf<VocabularyLevelFolderSummary?>(null) }
    var pendingDeleteLevel by remember { mutableStateOf<VocabularyLevelFolderSummary?>(null) }
    var showWotdHistoryForState by remember { mutableStateOf<WordOfTheDayUiState.Ready?>(null) }

    var catDialogLanguage by remember { mutableStateOf<String?>(null) }
    var catDialogInitialTab by remember { mutableIntStateOf(0) }
    var subcatParentFolderId by remember { mutableStateOf<String?>(null) }

    val activeLanguageForWotd = remember(navTier) {
        when (val tier = navTier) {
            VocabNavTier.LanguagesRoot -> null
            is VocabNavTier.AllDueReview -> null
            is VocabNavTier.LanguageFolder -> tier.language
            is VocabNavTier.TopicsRoot -> tier.language
            is VocabNavTier.RecentWords -> tier.language
            is VocabNavTier.FavouriteWords -> tier.language
            is VocabNavTier.LevelFolder -> tier.language
            is VocabNavTier.CustomCategoryFolder -> tier.language
            is VocabNavTier.MixedFolder -> tier.language
            is VocabNavTier.WordDetail -> tier.language
        }
    }

    LaunchedEffect(activeLanguageForWotd) {
        onActiveLanguageChanged(activeLanguageForWotd)
    }

    val openImportFromContext: (
        targetDeck: VocabularyDeck?,
        language: String,
        levelCode: String,
        customLabel: String
    ) -> Unit = { target, lang, lvlCode, customLvl ->
        importTargetDeck = target
        importInitialLanguage = lang.ifBlank { "English" }
        val safeLvl = VocabularyLevel.fromCode(lvlCode)
            .takeUnless { it == VocabularyLevel.MIXED }
            ?: VocabularyLevel.INTERMEDIATE
        importInitialLevelCode = safeLvl.code
        importInitialCustomLabel = if (safeLvl == VocabularyLevel.CUSTOM) customLvl else ""
        showImportDialog = true
    }

    val routeKeyForTier: (VocabNavTier) -> String = { tier ->
        when (tier) {
            VocabNavTier.LanguagesRoot -> "vocab:root"
            is VocabNavTier.LanguageFolder -> "vocab:lang:${tier.language}"
            is VocabNavTier.TopicsRoot -> "vocab:topics:${tier.language}"
            is VocabNavTier.RecentWords -> "vocab:recent:${tier.language}"
            is VocabNavTier.FavouriteWords -> "vocab:fav:${tier.language}"
            is VocabNavTier.LevelFolder -> "vocab:deck:level:${tier.language}:${tier.levelCode}:${tier.customLevelLabel}"
            is VocabNavTier.CustomCategoryFolder -> "vocab:deck:folder:${tier.language}:${tier.folderId}"
            is VocabNavTier.MixedFolder -> "vocab:deck:mixed:${tier.language}:${tier.initialTagFilter}"
            is VocabNavTier.AllDueReview -> "vocab:deck:all_due"
            is VocabNavTier.WordDetail -> "vocab:word:${tier.deckId}:${tier.entryId}"
        }
    }

    val navigateForwardToTier: (VocabNavTier) -> Unit = { target ->
        scrollMemory.markForward(routeKeyForTier(target))
        navTier = target
    }

    val openWordDetail: (language: String, deckId: String, entryId: String, sourceTitle: String) -> Unit = { lang, dId, eId, srcTitle ->
        wordOriginStack = wordOriginStack + navTier
        navigateForwardToTier(
            VocabNavTier.WordDetail(
                language = lang.ifBlank { "English" },
                deckId = dId,
                entryId = eId,
                sourceTitle = srcTitle
            )
        )
    }

    val openLinkedTierFromWordDetail: (VocabNavTier) -> Unit = { target ->
        wordOriginStack = wordOriginStack + navTier
        navigateForwardToTier(target)
    }

    val stepBackOneTier: () -> Unit = {
        val current = navTier
        if (current is VocabNavTier.WordDetail || wordOriginStack.lastOrNull() is VocabNavTier.WordDetail) {
            val popped = wordOriginStack.lastOrNull()
            if (popped != null) {
                wordOriginStack = wordOriginStack.dropLast(1)
                scrollMemory.markBack(routeKeyForTier(popped))
                navTier = popped
            } else if (current is VocabNavTier.WordDetail) {
                val host = decks.firstOrNull { it.id == current.deckId }
                val fallback = resolveLevelTierForDeck(
                    deck = host,
                    fallbackLanguage = current.language,
                    entryId = current.entryId
                )
                scrollMemory.markBack(routeKeyForTier(fallback))
                navTier = fallback
            }
        } else {
            navTier = when (current) {
                is VocabNavTier.MixedFolder -> {
                    scrollMemory.markBack("vocab:lang:${current.language}")
                    VocabNavTier.LanguageFolder(current.language)
                }
                is VocabNavTier.AllDueReview -> {
                    scrollMemory.markBack("vocab:root")
                    VocabNavTier.LanguagesRoot
                }
                is VocabNavTier.LevelFolder -> {
                    scrollMemory.markBack("vocab:lang:${current.language}")
                    VocabNavTier.LanguageFolder(current.language)
                }
                is VocabNavTier.CustomCategoryFolder -> {
                    val parentId = vocabFolders
                        .firstOrNull { it.id == current.folderId }
                        ?.parentId
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                    if (parentId != null) {
                        val parentTier = VocabNavTier.CustomCategoryFolder(current.language, parentId, includeSubfolders = true)
                        scrollMemory.markBack(routeKeyForTier(parentTier))
                        parentTier
                    } else {
                        scrollMemory.markBack("vocab:topics:${current.language}")
                        VocabNavTier.TopicsRoot(current.language)
                    }
                }
                is VocabNavTier.TopicsRoot -> {
                    scrollMemory.markBack("vocab:lang:${current.language}")
                    VocabNavTier.LanguageFolder(current.language)
                }
                is VocabNavTier.RecentWords -> {
                    scrollMemory.markBack("vocab:lang:${current.language}")
                    VocabNavTier.LanguageFolder(current.language)
                }
                is VocabNavTier.FavouriteWords -> {
                    scrollMemory.markBack("vocab:lang:${current.language}")
                    VocabNavTier.LanguageFolder(current.language)
                }
                is VocabNavTier.LanguageFolder -> {
                    scrollMemory.markBack("vocab:root")
                    VocabNavTier.LanguagesRoot
                }
                is VocabNavTier.WordDetail -> current
                VocabNavTier.LanguagesRoot -> {
                    onDismiss()
                    VocabNavTier.LanguagesRoot
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("vocabulary_hub_screen")
    ) {
        BackHandler {
            stepBackOneTier()
        }

        val stableTopInset = rememberStableSafeDrawingTopDp()
        val stableBottomInset = rememberStableSafeDrawingBottomDp()
        // [DEPRECATED 2026-12-01] Reason: Raw .statusBarsPadding()/.navigationBarsPadding() collapsed to 0dp on HyperOS full-screen overlays. Replaced with stable decorView inset floor. Restore if: reverting to raw statusBarsPadding.
        Surface(
            color = colors.background,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = stableTopInset, bottom = stableBottomInset)
        ) {
            when (val tier = navTier) {
                VocabNavTier.LanguagesRoot -> {
                    VocabularyLanguagesRootView(
                        decks = decks,
                        srsByDeck = srsByDeck,
                        preferredEnglishVariant = preferredEnglishVariant,
                        ttsSpeaker = ttsSpeaker,
                        reminderEnabled = vocabularyReminderEnabled,
                        headwordInboxCount = headwordInboxCount,
                        onToggleReminder = onToggleVocabularyReminder,
                        searchQuery = hubSearchQuery,
                        onSearchQueryChange = { hubSearchQuery = it },
                        onBack = onDismiss,
                        onOpenLanguageFolder = { lang ->
                            hubSearchQuery = ""
                            navigateForwardToTier(VocabNavTier.LanguageFolder(lang))
                        },
                        onOpenLevelFolder = { summary ->
                            hubSearchQuery = ""
                            navigateForwardToTier(
                                VocabNavTier.LevelFolder(
                                    language = summary.language,
                                    levelCode = summary.levelCode,
                                    customLevelLabel = summary.customLevelLabel
                                )
                            )
                        },
                        onOpenAllDueReview = {
                            navigateForwardToTier(VocabNavTier.AllDueReview(initialTab = 1))
                        },
                        onOpenWordHit = { deck, entry ->
                            val hitLang = deck.language.ifBlank { "English" }
                            onRecordRecentLookup(hitLang, deck.id, entry)
                            // [DEPRECATED 2026-12-04] Reason: Global Search hits now open dedicated Word Detail screen without clearing hubSearchQuery so Back restores search results. Restore if: opening level deck directly is desired.
                            openWordDetail(hitLang, deck.id, entry.id, deck.title)
                        },
                        onOpenImport = {
                            openImportFromContext(null, "English", VocabularyLevel.INTERMEDIATE.code, "")
                        },
                        onOpenHeadwordInbox = { onOpenHeadwordInbox(null) },
                        onOpenAiPromptBuilder = {
                            onDismiss()
                            onOpenAiPromptBuilderForVocab()
                        },
                        scrollMemory = scrollMemory
                    )
                }

                is VocabNavTier.LanguageFolder -> {
                    val langKey = tier.language.trim().lowercase(Locale.ROOT)
                    val activeMeaningMode = vocabMeaningDisplayModesByLang[langKey] ?: VocabMeaningDisplayMode.TARGET_MEANING
                    val langRecentLookups = remember(recentVocabLookupsByLang, tier.language) {
                        recentVocabLookupsByLang[langKey].orEmpty()
                    }
                    VocabularyLanguageFolderView(
                        language = tier.language,
                        decks = decks,
                        srsByDeck = srsByDeck,
                        vocabFolders = vocabFolders,
                        vocabEntryFolderLinks = vocabEntryFolderLinks,
                        categorizationExclusions = categorizationExclusions,
                        recentLookups = langRecentLookups,
                        preferredEnglishVariant = preferredEnglishVariant,
                        meaningDisplayMode = activeMeaningMode,
                        ttsSpeaker = ttsSpeaker,
                        wordOfTheDayState = wordOfTheDayState,
                        languageInboxCount = headwordInboxCountsByLanguage[langKey] ?: 0,
                        onBack = {
                            scrollMemory.markBack("vocab:root")
                            navTier = VocabNavTier.LanguagesRoot
                        },
                        onOpenHeadwordInbox = { onOpenHeadwordInbox(tier.language) },
                        onChangeEnglishVariant = onChangeEnglishVariant,
                        onChangeMeaningDisplayMode = { mode ->
                            onChangeVocabMeaningDisplayMode(tier.language, mode)
                        },
                        onCycleNextWordOfTheDay = { onCycleNextWordOfTheDay(tier.language) },
                        onOpenWotdHistory = { readyState -> showWotdHistoryForState = readyState },
                        onToggleWotdBookmark = { deckId, entryId ->
                            onToggleEntryBookmark(deckId, entryId)
                        },
                        onPracticeWotdInMixed = {
                            navigateForwardToTier(VocabNavTier.MixedFolder(tier.language, initialTab = 1))
                        },
                        onOpenWotdSourceLevel = { readyState ->
                            val host = decks.firstOrNull { it.id == readyState.sourceDeckId }
                            navigateForwardToTier(
                                resolveLevelTierForDeck(
                                    deck = host,
                                    fallbackLanguage = readyState.language,
                                    entryId = readyState.entry.id,
                                    levelCodeHint = readyState.entry.levelCode,
                                    customHint = readyState.entry.customLevelLabel
                                )
                            )
                        },
                        onOpenWotdEntry = { readyState ->
                            onRecordRecentLookup(readyState.language, readyState.sourceDeckId, readyState.entry)
                            val hostTitle = decks.firstOrNull { it.id == readyState.sourceDeckId }?.title.orEmpty()
                            openWordDetail(readyState.language, readyState.sourceDeckId, readyState.entry.id, hostTitle)
                        },
                        onRecordRecentLookup = { deckId, entry ->
                            onRecordRecentLookup(tier.language, deckId, entry)
                        },
                        onOpenRecentWords = {
                            navigateForwardToTier(VocabNavTier.RecentWords(tier.language))
                        },
                        onOpenFavouritesWords = {
                            navigateForwardToTier(VocabNavTier.FavouriteWords(tier.language))
                        },
                        onOpenTopicsHub = {
                            navigateForwardToTier(VocabNavTier.TopicsRoot(tier.language))
                        },
                        onOpenLevelFolder = { summary ->
                            navigateForwardToTier(
                                VocabNavTier.LevelFolder(
                                    language = tier.language,
                                    levelCode = summary.levelCode,
                                    customLevelLabel = summary.customLevelLabel
                                )
                            )
                        },
                        onAuditLevelFolder = { summary ->
                            val compiled = VocabularyEngine.compileLevelVocabularyDeck(
                                language = summary.language,
                                levelCode = summary.levelCode,
                                customLevelLabel = summary.customLevelLabel,
                                decks = decks,
                                srsByDeck = srsByDeck
                            )
                            auditMixedSources = compiled.sourceByEntryId
                            auditTargetDeck = compiled.virtualDeck
                        },
                        onResetLevelFolder = { summary ->
                            pendingResetLevel = summary
                        },
                        onDeleteLevelFolder = { summary ->
                            pendingDeleteLevel = summary
                        },
                        onOpenMixedFolder = {
                            navigateForwardToTier(VocabNavTier.MixedFolder(tier.language))
                        },
                        onOpenImport = {
                            openImportFromContext(null, tier.language, VocabularyLevel.INTERMEDIATE.code, "")
                        },
                        onOpenAiPromptBuilder = {
                            onDismiss()
                            onOpenAiPromptBuilderForVocab()
                        },
                        onOpenAiCategorize = {
                            subcatParentFolderId = null
                            catDialogInitialTab = 0
                            catDialogLanguage = tier.language
                        },
                        scrollMemory = scrollMemory
                    )
                }

                is VocabNavTier.TopicsRoot -> {
                    val nowMillis = TrustedTimeManager.getTrustedTimeMillis()
                    val folderTree = remember(tier.language, decks, vocabFolders, vocabEntryFolderLinks, srsByDeck, nowMillis) {
                        VocabularyEngine.compileVocabularyFolderTree(
                            language = tier.language,
                            decks = decks,
                            folders = vocabFolders,
                            links = vocabEntryFolderLinks,
                            srsByDeck = srsByDeck,
                            nowMillis = nowMillis
                        )
                    }
                    val queueStats = remember(tier.language, decks, vocabFolders, vocabEntryFolderLinks, categorizationExclusions) {
                        VocabularyCategorizationEngine.computeQueueStats(
                            language = tier.language,
                            decks = decks,
                            folders = vocabFolders,
                            links = vocabEntryFolderLinks,
                            exclusions = categorizationExclusions
                        )
                    }
                    val consolidationPreview = remember(tier.language, decks, vocabFolders, vocabEntryFolderLinks) {
                        VocabularyCategorizationEngine.previewMicroFolderConsolidation(
                            language = tier.language,
                            decks = decks,
                            folders = vocabFolders,
                            links = vocabEntryFolderLinks
                        )
                    }
                    // [DEPRECATED 2026-12-05] Reason: Unbounded #Tags filter strip removed from Topics Hub. Restore if: tag-chip filtering returns.
                    VocabularyTopicsHubScreen(
                        language = tier.language,
                        folderTree = folderTree,
                        queueStats = queueStats,
                        consolidationPreview = consolidationPreview,
                        tagsWithCounts = emptyList(),
                        onBack = {
                            scrollMemory.markBack("vocab:lang:${tier.language}")
                            navTier = VocabNavTier.LanguageFolder(tier.language)
                        },
                        onOpenFolder = { folderId, includeSubfolders ->
                            navigateForwardToTier(
                                VocabNavTier.CustomCategoryFolder(
                                    language = tier.language,
                                    folderId = folderId,
                                    includeSubfolders = includeSubfolders
                                )
                            )
                        },
                        onOpenTagFilter = {},
                        onConsolidateMicroFolders = {
                            onConsolidateSmallSubfolders(tier.language)
                        },
                        onOpenAiCategorize = {
                            subcatParentFolderId = null
                            catDialogInitialTab = 0
                            catDialogLanguage = tier.language
                        },
                        onOpenDiscardedManager = {
                            subcatParentFolderId = null
                            catDialogInitialTab = 1
                            catDialogLanguage = tier.language
                        },
                        onOpenAiSubcategorize = { folderId ->
                            subcatParentFolderId = folderId
                            catDialogInitialTab = 0
                            catDialogLanguage = tier.language
                        },
                        onCreateFolderPath = { rawPath, description, parentFolderId ->
                            onUpsertFolderPath(tier.language, rawPath, description, parentFolderId)
                        },
                        onRenameFolder = onRenameFolder,
                        onDeleteFolder = onDeleteFolder,
                        scrollMemory = scrollMemory
                    )
                }

                is VocabNavTier.RecentWords, is VocabNavTier.FavouriteWords -> {
                    val activeLang = when (tier) {
                        is VocabNavTier.RecentWords -> tier.language
                        is VocabNavTier.FavouriteWords -> tier.language
                        else -> "English"
                    }
                    val isFavMode = tier is VocabNavTier.FavouriteWords
                    val langRecentLookups = remember(recentVocabLookupsByLang, activeLang) {
                        recentVocabLookupsByLang[activeLang.trim().lowercase(Locale.ROOT)].orEmpty()
                    }
                    val folderTree = remember(activeLang, decks, vocabFolders, vocabEntryFolderLinks, srsByDeck) {
                        VocabularyEngine.compileVocabularyFolderTree(
                            language = activeLang,
                            decks = decks,
                            folders = vocabFolders,
                            links = vocabEntryFolderLinks,
                            srsByDeck = srsByDeck
                        )
                    }
                    val activeMeaningMode = vocabMeaningDisplayModesByLang[activeLang.trim().lowercase(Locale.ROOT)]
                        ?: VocabMeaningDisplayMode.TARGET_MEANING
                    VocabularyRecentAndFavouritesScreen(
                        language = activeLang,
                        isFavouritesMode = isFavMode,
                        decks = decks,
                        srsByDeck = srsByDeck,
                        recentItems = langRecentLookups,
                        categoryTree = folderTree,
                        preferredEnglishVariant = preferredEnglishVariant,
                        meaningDisplayMode = activeMeaningMode,
                        ttsSpeaker = ttsSpeaker,
                        onBack = {
                            scrollMemory.markBack("vocab:lang:$activeLang")
                            navTier = VocabNavTier.LanguageFolder(activeLang)
                        },
                        onSwitchMode = { toFav ->
                            val targetTier = if (toFav) VocabNavTier.FavouriteWords(activeLang) else VocabNavTier.RecentWords(activeLang)
                            navigateForwardToTier(targetTier)
                        },
                        onToggleBookmark = onToggleEntryBookmark,
                        onDeleteEntry = onDeleteEntry,
                        onClearRecent = { onClearRecentLookups(activeLang) },
                        onRecordRecentLookup = { deckId, entry ->
                            onRecordRecentLookup(activeLang, deckId, entry)
                        },
                        onOpenWordDetail = { deckId, entry, sourceTitle ->
                            openWordDetail(activeLang, deckId, entry.id, sourceTitle)
                        },
                        onPracticeInMixed = {
                            navigateForwardToTier(VocabNavTier.MixedFolder(activeLang, initialTab = 1))
                        },
                        scrollMemory = scrollMemory
                    )
                }

                is VocabNavTier.LevelFolder -> {
                    val compiledLevel = remember(tier.language, tier.levelCode, tier.customLevelLabel, decks, srsByDeck) {
                        VocabularyEngine.compileLevelVocabularyDeck(
                            language = tier.language,
                            levelCode = tier.levelCode,
                            customLevelLabel = tier.customLevelLabel,
                            decks = decks,
                            srsByDeck = srsByDeck
                        )
                    }
                    val folderTree = remember(tier.language, decks, vocabFolders, vocabEntryFolderLinks, srsByDeck) {
                        VocabularyEngine.compileVocabularyFolderTree(
                            language = tier.language,
                            decks = decks,
                            folders = vocabFolders,
                            links = vocabEntryFolderLinks,
                            srsByDeck = srsByDeck
                        )
                    }
                    val activeMeaningMode = vocabMeaningDisplayModesByLang[tier.language.trim().lowercase(Locale.ROOT)]
                        ?: VocabMeaningDisplayMode.TARGET_MEANING
                    VocabularyDeckDetailView(
                        deck = compiledLevel.virtualDeck,
                        srsMap = compiledLevel.srsByEntryId,
                        preferredEnglishVariant = preferredEnglishVariant,
                        meaningDisplayMode = activeMeaningMode,
                        ttsSpeaker = ttsSpeaker,
                        isMixedVirtualDeck = true,
                        showSourceBadges = false,
                        compiledSources = compiledLevel.sourceByEntryId,
                        categoryTree = folderTree,
                        onBack = {
                            scrollMemory.markBack("vocab:lang:${tier.language}")
                            navTier = VocabNavTier.LanguageFolder(tier.language)
                        },
                        onAddWords = {
                            openImportFromContext(null, tier.language, tier.levelCode, tier.customLevelLabel)
                        },
                        onOpenAudit = {
                            auditMixedSources = compiledLevel.sourceByEntryId
                            auditTargetDeck = compiledLevel.virtualDeck
                        },
                        onToggleBookmark = { entryId ->
                            val realDeckId = compiledLevel.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onToggleEntryBookmark(realDeckId, entryId)
                            }
                        },
                        onDeleteEntry = { entryId ->
                            val realDeckId = compiledLevel.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onDeleteEntry(realDeckId, entryId)
                            }
                        },
                        onRateEntry = { entryId, rating ->
                            val realDeckId = compiledLevel.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onRateEntry(realDeckId, entryId, rating)
                            }
                        },
                        onResetSrs = {
                            onResetLevelSrs(tier.language, tier.levelCode, tier.customLevelLabel)
                        },
                        onUnlinkFromFolder = onUnlinkEntryFromFolder,
                        onRemoveEntryTag = { entryId, tag ->
                            val realDeckId = compiledLevel.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onRemoveEntryTag(realDeckId, entryId, tag)
                            }
                        },
                        onRecordRecentLookup = { deckId, entry ->
                            onRecordRecentLookup(tier.language, deckId, entry)
                        },
                        onOpenWordDetail = { deckId, entry, sourceTitle ->
                            openWordDetail(tier.language, deckId, entry.id, sourceTitle)
                        },
                        scrollMemory = scrollMemory,
                        routeKey = routeKeyForTier(tier)
                    )
                }

                is VocabNavTier.CustomCategoryFolder -> {
                    val folderTree = remember(tier.language, decks, vocabFolders, vocabEntryFolderLinks, srsByDeck) {
                        VocabularyEngine.compileVocabularyFolderTree(
                            language = tier.language,
                            decks = decks,
                            folders = vocabFolders,
                            links = vocabEntryFolderLinks,
                            srsByDeck = srsByDeck
                        )
                    }
                    val compiledFolder = remember(
                        tier.language, tier.folderId, tier.includeSubfolders, decks, vocabFolders, vocabEntryFolderLinks, srsByDeck
                    ) {
                        VocabularyEngine.compileCustomFolderVocabularyDeck(
                            language = tier.language,
                            folderId = tier.folderId,
                            decks = decks,
                            folders = vocabFolders,
                            links = vocabEntryFolderLinks,
                            srsByDeck = srsByDeck,
                            includeSubfolders = tier.includeSubfolders
                        )
                    }
                    val activeNode = folderTree.nodeById[tier.folderId]
                    val childNodes = folderTree.childrenByParentId[tier.folderId].orEmpty()
                    val canSubcategorize = activeNode != null &&
                        activeNode.cumulativeUniqueWords > 0 &&
                        activeNode.depth + 1 < VocabularyFolderPathHelper.MAX_FOLDER_DEPTH
                    val activeMeaningMode = vocabMeaningDisplayModesByLang[tier.language.trim().lowercase(Locale.ROOT)]
                        ?: VocabMeaningDisplayMode.TARGET_MEANING
                    VocabularyDeckDetailView(
                        deck = compiledFolder.virtualDeck,
                        srsMap = compiledFolder.srsByEntryId,
                        preferredEnglishVariant = preferredEnglishVariant,
                        meaningDisplayMode = activeMeaningMode,
                        ttsSpeaker = ttsSpeaker,
                        isMixedVirtualDeck = true,
                        showSourceBadges = true,
                        compiledSources = compiledFolder.sourceByEntryId,
                        categoryTree = folderTree,
                        activeCustomFolderId = tier.folderId,
                        childFolderNodes = childNodes,
                        folderBreadcrumbPath = activeNode?.breadcrumbDisplay.orEmpty(),
                        onOpenChildFolder = { childId ->
                            navigateForwardToTier(
                                VocabNavTier.CustomCategoryFolder(
                                    language = tier.language,
                                    folderId = childId,
                                    includeSubfolders = true
                                )
                            )
                        },
                        includeSubfoldersToggle = if ((activeNode?.childCount ?: 0) > 0) tier.includeSubfolders else null,
                        onToggleIncludeSubfolders = { nextInclude ->
                            navTier = tier.copy(includeSubfolders = nextInclude)
                        },
                        onLaunchAiSubcategorize = if (canSubcategorize && FeatureToggles.isVocabCategoryAiTreeActive()) {
                            {
                                subcatParentFolderId = tier.folderId
                                catDialogInitialTab = 0
                                catDialogLanguage = tier.language
                            }
                        } else null,
                        onUnlinkFromFolder = onUnlinkEntryFromFolder,
                        onRemoveEntryTag = { entryId, tag ->
                            val realDeckId = compiledFolder.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onRemoveEntryTag(realDeckId, entryId, tag)
                            }
                        },
                        onRecordRecentLookup = { deckId, entry ->
                            onRecordRecentLookup(tier.language, deckId, entry)
                        },
                        onOpenWordDetail = { deckId, entry, sourceTitle ->
                            openWordDetail(tier.language, deckId, entry.id, sourceTitle)
                        },
                        onBack = {
                            stepBackOneTier()
                        },
                        onAddWords = {
                            openImportFromContext(null, tier.language, VocabularyLevel.INTERMEDIATE.code, "")
                        },
                        onOpenAudit = {
                            auditMixedSources = compiledFolder.sourceByEntryId
                            auditTargetDeck = compiledFolder.virtualDeck
                        },
                        onToggleBookmark = { entryId ->
                            val realDeckId = compiledFolder.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onToggleEntryBookmark(realDeckId, entryId)
                            }
                        },
                        onDeleteEntry = { entryId ->
                            val realDeckId = compiledFolder.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onDeleteEntry(realDeckId, entryId)
                            }
                        },
                        onRateEntry = { entryId, rating ->
                            val realDeckId = compiledFolder.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onRateEntry(realDeckId, entryId, rating)
                            }
                        },
                        onResetSrs = { onResetLanguageSrs(tier.language) },
                        scrollMemory = scrollMemory,
                        routeKey = routeKeyForTier(tier)
                    )
                }

                is VocabNavTier.MixedFolder -> {
                    val compiled = remember(tier.language, decks, srsByDeck) {
                        VocabularyEngine.compileMixedVocabularyDeck(
                            language = tier.language,
                            decks = decks,
                            srsByDeck = srsByDeck
                        )
                    }
                    val folderTree = remember(tier.language, decks, vocabFolders, vocabEntryFolderLinks, srsByDeck) {
                        VocabularyEngine.compileVocabularyFolderTree(
                            language = tier.language,
                            decks = decks,
                            folders = vocabFolders,
                            links = vocabEntryFolderLinks,
                            srsByDeck = srsByDeck
                        )
                    }
                    val activeMeaningMode = vocabMeaningDisplayModesByLang[tier.language.trim().lowercase(Locale.ROOT)]
                        ?: VocabMeaningDisplayMode.TARGET_MEANING
                    VocabularyDeckDetailView(
                        deck = compiled.virtualDeck,
                        srsMap = compiled.srsByEntryId,
                        initialStudyModeTab = tier.initialTab,
                        initialTagFilter = tier.initialTagFilter,
                        preferredEnglishVariant = preferredEnglishVariant,
                        meaningDisplayMode = activeMeaningMode,
                        ttsSpeaker = ttsSpeaker,
                        isMixedVirtualDeck = true,
                        showSourceBadges = true,
                        compiledSources = compiled.sourceByEntryId,
                        categoryTree = folderTree,
                        onUnlinkFromFolder = onUnlinkEntryFromFolder,
                        onRemoveEntryTag = { entryId, tag ->
                            val realDeckId = compiled.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onRemoveEntryTag(realDeckId, entryId, tag)
                            }
                        },
                        onRecordRecentLookup = { deckId, entry ->
                            onRecordRecentLookup(tier.language, deckId, entry)
                        },
                        onOpenWordDetail = { deckId, entry, sourceTitle ->
                            openWordDetail(tier.language, deckId, entry.id, sourceTitle)
                        },
                        onBack = {
                            stepBackOneTier()
                        },
                        onAddWords = {
                            openImportFromContext(null, tier.language, VocabularyLevel.INTERMEDIATE.code, "")
                        },
                        onOpenAudit = {
                            auditMixedSources = compiled.sourceByEntryId
                            auditTargetDeck = compiled.virtualDeck
                        },
                        onToggleBookmark = { entryId ->
                            val realDeckId = compiled.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onToggleEntryBookmark(realDeckId, entryId)
                            }
                        },
                        onDeleteEntry = { entryId ->
                            val realDeckId = compiled.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onDeleteEntry(realDeckId, entryId)
                            }
                        },
                        onRateEntry = { entryId, rating ->
                            val realDeckId = compiled.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onRateEntry(realDeckId, entryId, rating)
                            }
                        },
                        onResetSrs = { onResetLanguageSrs(tier.language) },
                        scrollMemory = scrollMemory,
                        routeKey = routeKeyForTier(tier)
                    )
                }

                is VocabNavTier.AllDueReview -> {
                    val compiledDue = remember(decks, srsByDeck) {
                        VocabularyEngine.compileAllDueVocabularyDeck(
                            decks = decks,
                            srsByDeck = srsByDeck,
                            nowMillis = TrustedTimeManager.getTrustedTimeMillis()
                        )
                    }
                    VocabularyDeckDetailView(
                        deck = compiledDue.virtualDeck,
                        srsMap = compiledDue.srsByEntryId,
                        initialStudyModeTab = tier.initialTab,
                        preferredEnglishVariant = preferredEnglishVariant,
                        ttsSpeaker = ttsSpeaker,
                        isMixedVirtualDeck = true,
                        showSourceBadges = true,
                        compiledSources = compiledDue.sourceByEntryId,
                        onBack = {
                            scrollMemory.markBack("vocab:root")
                            navTier = VocabNavTier.LanguagesRoot
                        },
                        onAddWords = {
                            openImportFromContext(null, "English", VocabularyLevel.INTERMEDIATE.code, "")
                        },
                        onOpenAudit = {
                            auditMixedSources = compiledDue.sourceByEntryId
                            auditTargetDeck = compiledDue.virtualDeck
                        },
                        onToggleBookmark = { entryId ->
                            val realDeckId = compiledDue.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onToggleEntryBookmark(realDeckId, entryId)
                            }
                        },
                        onDeleteEntry = { entryId ->
                            val realDeckId = compiledDue.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onDeleteEntry(realDeckId, entryId)
                            }
                        },
                        onRateEntry = { entryId, rating ->
                            val realDeckId = compiledDue.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onRateEntry(realDeckId, entryId, rating)
                            }
                        },
                        onResetSrs = {},
                        onRemoveEntryTag = { entryId, tag ->
                            val realDeckId = compiledDue.sourceByEntryId[entryId]?.originDeckId
                            if (!realDeckId.isNullOrBlank()) {
                                onRemoveEntryTag(realDeckId, entryId, tag)
                            }
                        },
                        onRecordRecentLookup = { deckId, entry ->
                            onRecordRecentLookup(entry.language.ifBlank { "English" }, deckId, entry)
                        },
                        onOpenWordDetail = { deckId, entry, sourceTitle ->
                            openWordDetail(entry.language.ifBlank { "English" }, deckId, entry.id, sourceTitle)
                        },
                        scrollMemory = scrollMemory,
                        routeKey = routeKeyForTier(tier)
                    )
                }

                is VocabNavTier.WordDetail -> {
                    val liveDeck = remember(decks, tier.deckId) {
                        decks.firstOrNull { it.id == tier.deckId }
                    }
                    val langRecentFallback = remember(recentVocabLookupsByLang, tier.language, tier.entryId) {
                        recentVocabLookupsByLang[tier.language.trim().lowercase(Locale.ROOT)]
                            ?.firstOrNull { it.entryId == tier.entryId }
                            ?.let { item ->
                                VocabularyEntry(
                                    id = item.entryId,
                                    word = item.word,
                                    partOfSpeech = item.partOfSpeech,
                                    levelCode = item.levelCode,
                                    customLevelLabel = item.customLevelLabel,
                                    meaning = item.meaning,
                                    translation = item.translation,
                                    translationLanguage = item.translationLanguage,
                                    language = item.language
                                )
                            }
                    }
                    val liveEntry = remember(liveDeck, tier.entryId, langRecentFallback) {
                        liveDeck?.entries?.firstOrNull { it.id == tier.entryId } ?: langRecentFallback
                    }
                    if (liveEntry == null) {
                        LaunchedEffect(tier) {
                            stepBackOneTier()
                        }
                    } else {
                        val effectiveLanguage = liveEntry.language
                            .ifBlank { liveDeck?.language.orEmpty() }
                            .ifBlank { tier.language }
                        val srsState = srsByDeck[tier.deckId]?.get(liveEntry.id)
                        val srsStatus = if (srsState != null) {
                            SpacedRepetitionEngine.statusOf(srsState, TrustedTimeManager.getTrustedTimeMillis())
                        } else {
                            FlashcardSrsStatus.NEW
                        }
                        val folderTree = remember(effectiveLanguage, decks, vocabFolders, vocabEntryFolderLinks, srsByDeck) {
                            VocabularyEngine.compileVocabularyFolderTree(
                                language = effectiveLanguage,
                                decks = decks,
                                folders = vocabFolders,
                                links = vocabEntryFolderLinks,
                                srsByDeck = srsByDeck
                            )
                        }
                        val assignedFolders = remember(folderTree, liveEntry.id) {
                            folderTree.entryFolderIdsByEntryId[liveEntry.id]
                                .orEmpty()
                                .mapNotNull { fid ->
                                    folderTree.nodeById[fid]?.let { node -> fid to node.breadcrumbDisplay }
                                }
                        }
                        val resolvedSourceTitle = liveDeck?.title?.takeIf { it.isNotBlank() } ?: tier.sourceTitle
                        VocabularyWordDetailScreen(
                            entry = liveEntry,
                            sourceTitle = resolvedSourceTitle,
                            language = effectiveLanguage,
                            srsState = srsState,
                            srsStatus = srsStatus,
                            assignedFolders = assignedFolders,
                            preferredEnglishVariant = preferredEnglishVariant,
                            ttsSpeaker = ttsSpeaker,
                            onBack = stepBackOneTier,
                            onToggleBookmark = {
                                if (liveDeck != null) {
                                    onToggleEntryBookmark(liveDeck.id, liveEntry.id)
                                }
                            },
                            onDeleteEntry = {
                                if (liveDeck != null) {
                                    onDeleteEntry(liveDeck.id, liveEntry.id)
                                }
                                stepBackOneTier()
                            },
                            onRateEntry = if (liveDeck != null) {
                                { rating -> onRateEntry(liveDeck.id, liveEntry.id, rating) }
                            } else null,
                            onOpenFolder = { folderId ->
                                openLinkedTierFromWordDetail(
                                    VocabNavTier.CustomCategoryFolder(
                                        language = effectiveLanguage,
                                        folderId = folderId,
                                        includeSubfolders = true
                                    )
                                )
                            },
                            onUnlinkFolder = if (liveDeck != null) {
                                { folderId -> onUnlinkEntryFromFolder(liveEntry.id, folderId) }
                            } else null,
                            // [DEPRECATED 2026-12-05] Reason: #Tag pills on Word Detail are display-only; tapping no longer opens tag-filtered MixedFolder. Restore if: clickable tag filtering returns.
                            onTapTag = null,
                            onRemoveTag = if (liveDeck != null) {
                                { tag -> onRemoveEntryTag(liveDeck.id, liveEntry.id, tag) }
                            } else null
                        )
                    }
                }
            }
        }

        if (showImportDialog) {
            VocabularyImportDialog(
                targetDeck = importTargetDeck,
                allDecks = decks,
                initialLanguage = importInitialLanguage,
                initialLevelCode = importInitialLevelCode,
                initialCustomLevelLabel = importInitialCustomLabel,
                preferredEnglishVariant = preferredEnglishVariant,
                onDismiss = {
                    showImportDialog = false
                    importTargetDeck = null
                },
                onCommitImport = { targetId, title, lang, transLang, lvlCode, customLvl, dom, analysis, decisions, langVariant ->
                    onCommitImport(targetId, title, lang, transLang, lvlCode, customLvl, dom, analysis, decisions, langVariant)
                },
                onCommitSmartRoutedImport = onCommitSmartRoutedImport
            )
        }

        auditTargetDeck?.let { target ->
            val mixedMap = auditMixedSources
            VocabularyAuditHubDialog(
                deck = target,
                preferredEnglishVariant = preferredEnglishVariant,
                onDismiss = {
                    auditTargetDeck = null
                    auditMixedSources = null
                },
                onApplyAuditFixes = { findings ->
                    if (mixedMap != null) {
                        val originByEntryId = mixedMap.mapValues { it.value.originDeckId }
                        onApplyMixedAuditFixes(originByEntryId, findings)
                    } else {
                        onApplyAuditFixes(target.id, findings)
                    }
                }
            )
        }

        showWotdHistoryForState?.let { readyState ->
            val historyMeaningMode = vocabMeaningDisplayModesByLang[readyState.language.trim().lowercase(Locale.ROOT)]
                ?: VocabMeaningDisplayMode.TARGET_MEANING
            WordOfTheDayHistoryDialog(
                language = readyState.language,
                cycleNumber = readyState.cycleNumber,
                seenInCycleCount = readyState.seenInCycleCount,
                uniqueWordCount = readyState.uniqueWordCount,
                history = readyState.history,
                meaningDisplayMode = historyMeaningMode,
                colors = colors,
                onDismiss = { showWotdHistoryForState = null },
                onOpenHistoryItem = { historyItem ->
                    showWotdHistoryForState = null
                    val host = decks.firstOrNull { it.id == historyItem.sourceDeckId }
                    val matchedEntry = host?.entries?.firstOrNull {
                        it.normalizedWordKey() == historyItem.wordKey
                    }
                    if (host != null && matchedEntry != null) {
                        onRecordRecentLookup(readyState.language, host.id, matchedEntry)
                        openWordDetail(readyState.language, host.id, matchedEntry.id, host.title)
                    } else {
                        navTier = resolveLevelTierForDeck(
                            deck = host,
                            fallbackLanguage = readyState.language,
                            levelCodeHint = historyItem.levelCode,
                            customHint = historyItem.customLevelLabel
                        )
                    }
                }
            )
        }

        catDialogLanguage?.let { targetLanguage ->
            VocabularyCategorizationDialog(
                language = targetLanguage,
                decks = decks,
                folders = vocabFolders,
                links = vocabEntryFolderLinks,
                srsByDeck = srsByDeck,
                exclusions = categorizationExclusions,
                approvedRecheckEntryIds = approvedRecheckEntryIds,
                subcategorizeParentFolderId = subcatParentFolderId,
                initialTab = catDialogInitialTab,
                onDismiss = {
                    catDialogLanguage = null
                    subcatParentFolderId = null
                },
                onUnlockRecheckForEntries = onUnlockCategorizationRecheck,
                onApplyPlan = { acceptedAssignments, acceptedDiscards, parentFolderId ->
                    onApplyCategorizationPlan(
                        targetLanguage,
                        acceptedAssignments,
                        acceptedDiscards,
                        parentFolderId
                    )
                },
                onRemoveExclusion = onRemoveCategorizationExclusion,
                onClearAllLanguageExclusions = { onClearLanguageCategorizationExclusions(targetLanguage) },
                onConsolidateMicroFolders = { onConsolidateSmallSubfolders(targetLanguage) }
            )
        }
    }

    pendingResetLevel?.let { summary ->
        AlertDialog(
            onDismissRequest = { pendingResetLevel = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            shape = RoundedCornerShape(tokens.dialogRadius),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Reset Level Progress?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    "Reset SM-2 spaced repetition progress for \"${summary.language} • ${summary.levelTitle}\"? Your saved words will remain intact.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetLevelSrs(summary.language, summary.levelCode, summary.customLevelLabel)
                        pendingResetLevel = null
                    },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.amber, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingResetLevel = null },
                    modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        )
    }

    pendingDeleteLevel?.let { summary ->
        AlertDialog(
            onDismissRequest = { pendingDeleteLevel = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            shape = RoundedCornerShape(tokens.dialogRadius),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Delete Level Folder?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    "\"${summary.language} • ${summary.levelTitle}\" (${summary.uniqueWords} words) and its spaced repetition history will be permanently removed.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val currentTier = navTier
                        if (currentTier is VocabNavTier.LevelFolder &&
                            currentTier.language.equals(summary.language, ignoreCase = true) &&
                            currentTier.levelCode.equals(summary.levelCode, ignoreCase = true) &&
                            currentTier.customLevelLabel.equals(summary.customLevelLabel, ignoreCase = true)
                        ) {
                            navTier = VocabNavTier.LanguageFolder(summary.language)
                        }
                        onDeleteLevelFolder(summary.language, summary.levelCode, summary.customLevelLabel)
                        pendingDeleteLevel = null
                    },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.red, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteLevel = null },
                    modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        )
    }
}
