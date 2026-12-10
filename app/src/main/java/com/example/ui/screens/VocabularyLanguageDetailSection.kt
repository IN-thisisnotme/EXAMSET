package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FlashcardSrsState
import com.example.model.VocabMeaningDisplayMode
import com.example.model.VocabularyCategorizationExclusion
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyEntryFolderLink
import com.example.model.VocabularyFolder
import com.example.model.VocabularyLanguageVariants
import com.example.model.VocabularyLevelFolderSummary
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.util.FeatureToggles
import com.example.util.RecentVocabularyLookupItem
import com.example.util.TrustedTimeManager
import com.example.util.VocabularyCategorizationEngine
import com.example.util.VocabularyEngine
import com.example.util.VocabularyTtsSpeaker
import com.example.util.WordOfTheDayUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VocabularyLanguageFolderView(
    language: String,
    decks: List<VocabularyDeck>,
    srsByDeck: Map<String, Map<String, FlashcardSrsState>>,
    vocabFolders: List<VocabularyFolder> = emptyList(),
    vocabEntryFolderLinks: List<VocabularyEntryFolderLink> = emptyList(),
    categorizationExclusions: List<VocabularyCategorizationExclusion> = emptyList(),
    recentLookups: List<RecentVocabularyLookupItem> = emptyList(),
    preferredEnglishVariant: String,
    meaningDisplayMode: VocabMeaningDisplayMode = VocabMeaningDisplayMode.TARGET_MEANING,
    ttsSpeaker: VocabularyTtsSpeaker,
    wordOfTheDayState: WordOfTheDayUiState,
    languageInboxCount: Int = 0,
    onBack: () -> Unit,
    onOpenHeadwordInbox: () -> Unit = {},
    onChangeEnglishVariant: (String) -> Unit,
    onChangeMeaningDisplayMode: (VocabMeaningDisplayMode) -> Unit = {},
    onCycleNextWordOfTheDay: () -> Unit,
    onOpenWotdHistory: (WordOfTheDayUiState.Ready) -> Unit,
    onToggleWotdBookmark: (deckId: String, entryId: String) -> Unit,
    onPracticeWotdInMixed: () -> Unit,
    onOpenWotdSourceLevel: (WordOfTheDayUiState.Ready) -> Unit,
    onOpenWotdEntry: (WordOfTheDayUiState.Ready) -> Unit = {},
    onRecordRecentLookup: (deckId: String, entry: VocabularyEntry) -> Unit = { _, _ -> },
    onOpenRecentWords: () -> Unit = {},
    onOpenFavouritesWords: () -> Unit = {},
    onOpenTopicsHub: () -> Unit = {},
    onOpenLevelFolder: (VocabularyLevelFolderSummary) -> Unit,
    onAuditLevelFolder: (VocabularyLevelFolderSummary) -> Unit,
    onResetLevelFolder: (VocabularyLevelFolderSummary) -> Unit,
    onDeleteLevelFolder: (VocabularyLevelFolderSummary) -> Unit,
    onOpenMixedFolder: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenAiPromptBuilder: () -> Unit,
    onOpenAiCategorize: () -> Unit = {},
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() }
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val nowMillis = TrustedTimeManager.getTrustedTimeMillis()
    val isEnglish = VocabularyLanguageVariants.isEnglish(language)
    val detectedTranslationLanguage = remember(language, decks) {
        val targetLang = language.trim().lowercase(Locale.ROOT)
        decks.filter { it.language.trim().ifBlank { "English" }.lowercase(Locale.ROOT) == targetLang }
            .firstNotNullOfOrNull { deck ->
                deck.translationLanguage.trim().takeIf { it.isNotBlank() }
                    ?: deck.entries.firstNotNullOfOrNull { it.translationLanguage.trim().takeIf { tl -> tl.isNotBlank() } }
            }.orEmpty()
    }

    val levelSummaries = remember(language, decks, srsByDeck, nowMillis) {
        VocabularyEngine.buildLevelFolderSummaries(
            language = language,
            decks = decks,
            srsByDeck = srsByDeck,
            nowMillis = nowMillis
        )
    }

    val compiledMixed = remember(language, decks, srsByDeck) {
        VocabularyEngine.compileMixedVocabularyDeck(
            language = language,
            decks = decks,
            srsByDeck = srsByDeck
        )
    }
    val mixedStats = remember(compiledMixed, nowMillis) {
        VocabularyEngine.computeDeckSrsStats(
            deck = compiledMixed.virtualDeck,
            srsMap = compiledMixed.srsByEntryId,
            nowMillis = nowMillis
        )
    }
    val folderTree = remember(language, decks, vocabFolders, vocabEntryFolderLinks, srsByDeck, nowMillis) {
        VocabularyEngine.compileVocabularyFolderTree(
            language = language,
            decks = decks,
            folders = vocabFolders,
            links = vocabEntryFolderLinks,
            srsByDeck = srsByDeck,
            nowMillis = nowMillis
        )
    }
    val categorizationQueueStats = remember(language, decks, vocabFolders, vocabEntryFolderLinks, categorizationExclusions) {
        VocabularyCategorizationEngine.computeQueueStats(
            language = language,
            decks = decks,
            folders = vocabFolders,
            links = vocabEntryFolderLinks,
            exclusions = categorizationExclusions
        )
    }
    val favouritesCount = remember(compiledMixed) {
        compiledMixed.virtualDeck.entries.count { it.isBookmarked }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header with breadcrumb
        Surface(color = colors.surface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vocab_lang_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Languages", tint = colors.inkBold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = language,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    // [DEPRECATED 2026-12-01] Reason: Redundant prefix caused awkward 2-line wrap ("315 Unique\nWords") in header. Restore if: full breadcrumb prefix is preferred.
                    // text = "Vocabulary Hub / $language • ${compiledMixed.virtualDeck.entries.size} Unique Words",
                    Text(
                        text = "${compiledMixed.virtualDeck.entries.size} words • Vocabulary Hub",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onOpenAiPromptBuilder,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vocab_lang_prompt_shortcut")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "Vocabulary AI Prompt Builder", tint = colors.amber)
                }
                Button(
                    onClick = onOpenImport,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryButtonBg,
                        contentColor = colors.primaryButtonText
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .heightIn(min = 48.dp)
                        .testTag("vocab_lang_import_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Import", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }

        val folderListState = rememberRouteLazyListState(
            memory = scrollMemory,
            routeKey = "vocab:lang:$language"
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = folderListState,
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize()
                    .padding(horizontal = tokens.cardPaddingHorizontal),
                contentPadding = PaddingValues(vertical = tokens.spacingSm),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
            ) {
            // Language Settings: English Origin (if English) + Dictionary Meaning Display Language (for all languages)
            item(key = "vocab_language_preferences_bar") {
                Surface(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    color = colors.surface,
                    border = BorderStroke(tokens.cardBorderWidth, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.spacingSm),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isEnglish) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = "English Origin:",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkMuted
                                    )
                                }
                                VocabularyLanguageVariants.ENGLISH_VARIANTS.forEach { variant ->
                                    val active = preferredEnglishVariant.equals(variant, ignoreCase = true)
                                    Surface(
                                        onClick = { onChangeEnglishVariant(variant) },
                                        shape = RoundedCornerShape(tokens.controlRadius),
                                        color = if (active) colors.primaryButtonBg else colors.surfaceVariant.copy(alpha = 0.6f),
                                        border = BorderStroke(tokens.cardBorderWidth, if (active) colors.primaryButtonBg else colors.border),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("vocab_lang_variant_${variant.lowercase(Locale.ROOT)}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = variant,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (active) colors.primaryButtonText else colors.inkBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "Dictionary Meaning:",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkMuted
                                )
                            }
                            val translationLabel = detectedTranslationLanguage.ifBlank { "Translation" }
                            listOf(
                                VocabMeaningDisplayMode.TARGET_MEANING to language.ifBlank { "Target" },
                                VocabMeaningDisplayMode.CONFIGURED_TRANSLATION to translationLabel,
                                VocabMeaningDisplayMode.BILINGUAL to "Bilingual"
                            ).forEach { (mode, label) ->
                                val active = meaningDisplayMode == mode
                                Surface(
                                    onClick = { onChangeMeaningDisplayMode(mode) },
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    color = if (active) colors.tealLight else colors.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(tokens.cardBorderWidth, if (active) colors.teal else colors.border),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("vocab_lang_meaning_mode_${mode.code.lowercase(Locale.ROOT)}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) colors.tealDark else colors.inkBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1. Proficiency Level Folders + Mixed Vocabulary FIRST (direct jump without scrolling)
            if (levelSummaries.isEmpty()) {
                item(key = "vocab_lang_empty") {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        border = BorderStroke(0.8.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No $language words yet",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "Import or generate $language vocabulary to populate proficiency level folders (A1–C2) and unlock Mixed Vocabulary + daily UTC Word of the Day.",
                                fontSize = 12.5.sp,
                                color = colors.inkMuted,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )
                            Button(
                                onClick = onOpenImport,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primaryButtonBg,
                                    contentColor = colors.primaryButtonText
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add $language Vocabulary", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                item(key = "vocab_levels_header") {
                    Text(
                        text = "PROFICIENCY LEVELS (${levelSummaries.size})",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkMuted,
                        letterSpacing = 0.6.sp
                    )
                }

                items(
                    items = levelSummaries,
                    key = { "${it.levelCode}_${it.customLevelLabel}" }
                ) { levelSummary ->
                    LevelFolderCard(
                        summary = levelSummary,
                        colors = colors,
                        onOpen = { onOpenLevelFolder(levelSummary) },
                        onAudit = { onAuditLevelFolder(levelSummary) },
                        onResetSrs = { onResetLevelFolder(levelSummary) },
                        onDelete = { onDeleteLevelFolder(levelSummary) }
                    )
                }

                // All-Levels Compilation: Mixed Vocabulary
                if (compiledMixed.virtualDeck.entries.isNotEmpty()) {
                    item(key = "vocab_mixed_folder_card") {
                        MixedVocabularyFolderCard(
                            language = language,
                            uniqueWords = compiledMixed.virtualDeck.entries.size,
                            compiledLevelCount = compiledMixed.compiledLevelCount,
                            dueCount = mixedStats.dueCount,
                            masteredCount = mixedStats.masteredCount,
                            colors = colors,
                            onOpen = onOpenMixedFolder
                        )
                    }
                }
            }

            // 2. Slim dictionary-style TODAY Word of the Day Card
            if (wordOfTheDayState is WordOfTheDayUiState.Ready &&
                wordOfTheDayState.language.equals(language, ignoreCase = true)
            ) {
                item(key = "vocab_word_of_the_day") {
                    val liveBookmarked = remember(decks, wordOfTheDayState.sourceDeckId, wordOfTheDayState.entry.id) {
                        decks.firstOrNull { it.id == wordOfTheDayState.sourceDeckId }
                            ?.entries
                            ?.firstOrNull { it.id == wordOfTheDayState.entry.id }
                            ?.isBookmarked
                            ?: wordOfTheDayState.entry.isBookmarked
                    }
                    WordOfTheDayCard(
                        state = wordOfTheDayState,
                        liveBookmarked = liveBookmarked,
                        preferredEnglishVariant = preferredEnglishVariant,
                        meaningDisplayMode = meaningDisplayMode,
                        ttsSpeaker = ttsSpeaker,
                        colors = colors,
                        onNextWord = onCycleNextWordOfTheDay,
                        onOpenHistory = { onOpenWotdHistory(wordOfTheDayState) },
                        onToggleBookmark = {
                            onToggleWotdBookmark(wordOfTheDayState.sourceDeckId, wordOfTheDayState.entry.id)
                        },
                        onPracticeMixed = onPracticeWotdInMixed,
                        onOpenSourceLevel = { onOpenWotdSourceLevel(wordOfTheDayState) },
                        onOpenEntryDetail = { onOpenWotdEntry(wordOfTheDayState) },
                        onRecordLookup = {
                            onRecordRecentLookup(wordOfTheDayState.sourceDeckId, wordOfTheDayState.entry)
                        }
                    )
                }
            }

            // 3. Recent & Favourites Quick-Access Row
            item(key = "vocab_recent_favourites_row") {
                val latestRecentSnippet = remember(recentLookups, meaningDisplayMode) {
                    val latest = recentLookups.firstOrNull() ?: return@remember null
                    val resolved = latest.resolveDisplayMeaning(meaningDisplayMode)
                    if (resolved.isNotBlank()) "${latest.word} — $resolved" else latest.word
                }
                RecentAndFavouritesQuickRow(
                    recentCount = recentLookups.size,
                    favouritesCount = favouritesCount,
                    colors = colors,
                    latestRecentSnippet = latestRecentSnippet,
                    onOpenRecent = onOpenRecentWords,
                    onOpenFavourites = onOpenFavouritesWords
                )
            }

            // [DEPRECATED 2026-12-04] Reason: Replaced long inline VocabularyTopicFolderSection accordion on Language Dashboard with SpecialTopicsEntryCard opening dedicated TopicsRoot drill-down screen. Restore if: inline folder tree accordion on Language screen is desired.
            if (FeatureToggles.isVocabCategoryAiTreeActive()) {
                item(key = "vocab_special_topics_card") {
                    SpecialTopicsEntryCard(
                        language = language,
                        folderTree = folderTree,
                        queueStats = categorizationQueueStats,
                        colors = colors,
                        onOpenTopicsHub = onOpenTopicsHub,
                        onOpenAiCategorize = onOpenAiCategorize
                    )
                }
            }

            // 4. Compact Headword Inbox Strip
            item(key = "vocab_lang_inbox_strip") {
                OutlinedButton(
                    onClick = onOpenHeadwordInbox,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.9.dp, colors.teal.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.surface,
                        contentColor = colors.tealDark
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("vocab_lang_open_inbox_button")
                ) {
                    Icon(Icons.Default.Inbox, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (languageInboxCount > 0) {
                            "$language Headword Inbox ($languageInboxCount queued)"
                        } else {
                            "Open $language Headword Inbox"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            }
        }
    }
}

@Composable
internal fun LevelFolderCard(
    summary: VocabularyLevelFolderSummary,
    colors: ExamColorPalette,
    showLanguageInTitle: Boolean = false,
    onOpen: () -> Unit,
    onAudit: (() -> Unit)? = null,
    onResetSrs: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val tokens = ExamTheme.tokens
    var menuExpanded by remember { mutableStateOf(false) }
    val masteryFraction = if (summary.uniqueWords > 0) {
        (summary.masteredCount.toFloat() / summary.uniqueWords.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation),
        border = BorderStroke(tokens.cardBorderWidth, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
            .testTag("vocab_level_folder_${summary.language.lowercase(Locale.ROOT)}_${summary.levelCode.lowercase(Locale.ROOT)}")
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = tokens.cardPaddingHorizontal,
                vertical = tokens.cardPaddingVertical
            ),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = colors.amberLight,
                    border = BorderStroke(0.8.dp, colors.amber.copy(alpha = 0.4f)),
                    modifier = Modifier.widthIn(min = 48.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = summary.compactBadge,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.amber,
                            maxLines = 1
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (showLanguageInTitle) "${summary.language} • ${summary.levelTitle}" else summary.levelTitle,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${summary.uniqueWords} Words • ${summary.masteredCount} Mastered",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (summary.dueCount > 0) {
                    Surface(shape = RoundedCornerShape(6.dp), color = colors.amberLight) {
                        Text(
                            text = "${summary.dueCount} Due",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.amber,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                if (onAudit != null || onResetSrs != null || onDelete != null) {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "${summary.levelTitle} folder options", tint = colors.inkMuted)
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            onAudit?.let { auditAction ->
                                DropdownMenuItem(
                                    text = { Text("AI Audit Level") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = null, tint = colors.teal) },
                                    onClick = { menuExpanded = false; auditAction() }
                                )
                            }
                            onResetSrs?.let { resetAction ->
                                DropdownMenuItem(
                                    text = { Text("Reset Level Progress") },
                                    leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, tint = colors.amber) },
                                    onClick = { menuExpanded = false; resetAction() }
                                )
                            }
                            onDelete?.let { deleteAction ->
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Delete Level Folder", color = colors.red) },
                                    leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = colors.red) },
                                    onClick = { menuExpanded = false; deleteAction() }
                                )
                            }
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Open ${summary.levelTitle}",
                        tint = colors.inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { masteryFraction },
                color = colors.teal,
                trackColor = colors.borderLight,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MixedVocabularyFolderCard(
    language: String,
    uniqueWords: Int,
    compiledLevelCount: Int,
    dueCount: Int,
    masteredCount: Int,
    colors: ExamColorPalette,
    onOpen: () -> Unit
) {
    val tokens = ExamTheme.tokens
    val masteryFraction = if (uniqueWords > 0) {
        (masteredCount.toFloat() / uniqueWords.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation),
        border = BorderStroke(tokens.cardBorderWidth.coerceAtLeast(1.dp), colors.teal.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
            .testTag("vocab_mixed_folder_${language.lowercase(Locale.ROOT)}")
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = tokens.cardPaddingHorizontal,
                vertical = tokens.cardPaddingVertical
            ),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = colors.tealLight,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Mixed Vocabulary compilation",
                            tint = colors.tealDark,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Mixed Vocabulary",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Compiles all $uniqueWords $language words across $compiledLevelCount level(s) for unified A–Z study & SM-2 recall.",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted,
                        lineHeight = 16.sp
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open Mixed Vocabulary",
                    tint = colors.tealDark,
                    modifier = Modifier.size(22.dp)
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(shape = RoundedCornerShape(6.dp), color = colors.tealLight) {
                    Text(
                        text = "$uniqueWords Unique",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.tealDark,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(6.dp), color = colors.greenLight) {
                    Text(
                        text = "$masteredCount Mastered",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.green,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (dueCount > 0) {
                    // [DEPRECATED 2026-12-01] Reason: Replaced amber-on-amberLight with higher-contrast badgeWarningText on badgeWarningBg. Restore if: theme token mapping reverts.
                    Surface(shape = RoundedCornerShape(6.dp), color = colors.badgeWarningBg) {
                        Text(
                            text = "$dueCount Due",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.badgeWarningText,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(6.dp), color = colors.surfaceVariant) {
                    Text(
                        text = "Live Sync",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { masteryFraction },
                color = colors.teal,
                trackColor = colors.borderLight,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
            )
        }
    }
}
