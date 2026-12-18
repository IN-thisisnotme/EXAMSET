package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
// [DEPRECATED 2026-12-16] Reason: Raw .navigationBarsPadding() can collapse on HyperOS/gesture-nav ModalBottomSheet windows; replaced with decorView-backed safe floor. Restore if: reverting to raw navigationBarsPadding.
// import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CompiledVocabularyFolderTree
import com.example.model.FlashcardSrsState
import com.example.model.FlashcardSrsStatus
import com.example.model.SrsRating
import com.example.model.VocabMeaningDisplayMode
import com.example.model.VocabularyCompiledSource
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyFolderNodeSummary
import com.example.model.VocabularyLanguageVariants
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.components.rememberStableSafeDrawingBottomDp
import com.example.ui.theme.ExamTheme
import com.example.util.SpacedRepetitionEngine
import com.example.util.TrustedTimeManager
import com.example.util.VocabularyTtsSpeaker
import com.example.util.rememberVocabularyTtsSpeaker
import java.util.Locale

// [DEPRECATED 2026-12-05] Reason: Replaced UNMASTERED with granular NEW/MASTERED filters inside dedicated filter sheet. Restore if: unmastered-only shortcut is needed.
internal enum class VocabListFilter(val label: String) {
    ALL("All"),
    DUE("Due"),
    NEW("New"),
    MASTERED("Mastered"),
    BOOKMARKED("Saved")
}

private fun normalizeVocabPosLabel(raw: String): String {
    val trimmed = raw.trim().trimEnd('.').replace(Regex("\\s+"), " ")
    if (trimmed.isBlank()) return ""
    return when (trimmed.lowercase(Locale.ROOT)) {
        "n", "noun", "nouns" -> "Noun"
        "v", "vb", "verb", "verbs" -> "Verb"
        "adj", "adjective", "adjectives" -> "Adjective"
        "adv", "adverb", "adverbs" -> "Adverb"
        "prep", "preposition" -> "Preposition"
        "conj", "conjunction" -> "Conjunction"
        "pron", "pronoun" -> "Pronoun"
        "interj", "interjection" -> "Interjection"
        "phr", "phrase" -> "Phrase"
        "idiom" -> "Idiom"
        else -> trimmed.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun VocabularyDeckDetailView(
    deck: VocabularyDeck,
    srsMap: Map<String, FlashcardSrsState>,
    initialStudyModeTab: Int = 0,
    initialTagFilter: String = "",
    preferredEnglishVariant: String = VocabularyLanguageVariants.DEFAULT_ENGLISH_VARIANT,
    meaningDisplayMode: VocabMeaningDisplayMode = VocabMeaningDisplayMode.TARGET_MEANING,
    ttsSpeaker: VocabularyTtsSpeaker? = null,
    isMixedVirtualDeck: Boolean = false,
    showSourceBadges: Boolean = isMixedVirtualDeck,
    compiledSources: Map<String, VocabularyCompiledSource> = emptyMap(),
    categoryTree: CompiledVocabularyFolderTree? = null,
    activeCustomFolderId: String? = null,
    childFolderNodes: List<VocabularyFolderNodeSummary> = emptyList(),
    folderBreadcrumbPath: String = "",
    onOpenChildFolder: ((String) -> Unit)? = null,
    includeSubfoldersToggle: Boolean? = null,
    onToggleIncludeSubfolders: ((Boolean) -> Unit)? = null,
    onLaunchAiSubcategorize: (() -> Unit)? = null,
    onUnlinkFromFolder: ((entryId: String, folderId: String) -> Unit)? = null,
    onRemoveEntryTag: ((entryId: String, tag: String) -> Unit)? = null,
    onRecordRecentLookup: ((deckId: String, entry: VocabularyEntry) -> Unit)? = null,
    onOpenWordDetail: (deckId: String, entry: VocabularyEntry, sourceTitle: String) -> Unit = { _, _, _ -> },
    onBack: () -> Unit,
    onAddWords: () -> Unit,
    onOpenAudit: () -> Unit,
    onToggleBookmark: (entryId: String) -> Unit,
    onDeleteEntry: (entryId: String) -> Unit,
    onRateEntry: (entryId: String, rating: SrsRating) -> Unit,
    onResetSrs: () -> Unit,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() },
    routeKey: String = "vocab:deck:${deck.id}"
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val activeSpeaker = ttsSpeaker ?: rememberVocabularyTtsSpeaker()
    val nowMillis = TrustedTimeManager.getTrustedTimeMillis()
    var studyModeTab by rememberSaveable(deck.id, initialStudyModeTab) { mutableIntStateOf(initialStudyModeTab) } // 0 = A-Z List, 1 = SM-2 Active Recall
    var listFilter by rememberSaveable(deck.id) { mutableStateOf(VocabListFilter.ALL) }
    // [DEPRECATED 2026-12-05] Reason: Unbounded Focus (categoryLabel) and #Tags pill filters retired from Filter modal sheet; kept empty-initialized so words are never trapped behind hidden filter chips. Restore if: Focus or #Tag filter chips return.
    var selectedCategoryFilter by rememberSaveable(deck.id) { mutableStateOf("") }
    var selectedTagFilter by rememberSaveable(deck.id) { mutableStateOf("") }
    var selectedPosFilter by rememberSaveable(deck.id) { mutableStateOf("") }
    var searchQuery by rememberSaveable(deck.id) { mutableStateOf("") }
    var hideMeanings by rememberSaveable(deck.id) { mutableStateOf(false) }
    var showPreviewsInList by rememberSaveable(deck.id) { mutableStateOf(false) }
    var showFilterSheet by rememberSaveable(deck.id) { mutableStateOf(false) }
    // [DEPRECATED 2026-12-04] Reason: Inline expandedIds & delete/unlink/tag dialogs moved into dedicated VocabularyWordDetailScreen. Restore if: inline row expansion is desired.

    val sortedEntries = remember(deck.entries) { deck.sortedEntriesAscending() }
    val posOptions = remember(sortedEntries) {
        sortedEntries
            .mapNotNull { normalizeVocabPosLabel(it.partOfSpeech).takeIf { p -> p.isNotBlank() } }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .sortedBy { it.lowercase(Locale.ROOT) }
    }

    val activeFilterCount = remember(
        listFilter,
        selectedPosFilter,
        includeSubfoldersToggle
    ) {
        (if (listFilter != VocabListFilter.ALL) 1 else 0) +
            (if (selectedPosFilter.isNotBlank()) 1 else 0) +
            (if (includeSubfoldersToggle == false) 1 else 0)
    }

    val filteredEntries = remember(
        sortedEntries, srsMap, listFilter, selectedCategoryFilter, selectedTagFilter, selectedPosFilter, searchQuery
    ) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        sortedEntries.filter { entry ->
            val srsStatus = SpacedRepetitionEngine.statusOf(srsMap[entry.id], nowMillis)
            val entryTags = entry.glossaryDetails.vocabTags()
            val filterMatch = when (listFilter) {
                VocabListFilter.ALL -> true
                VocabListFilter.DUE -> srsStatus == FlashcardSrsStatus.DUE || srsStatus == FlashcardSrsStatus.NEW
                VocabListFilter.NEW -> srsStatus == FlashcardSrsStatus.NEW
                VocabListFilter.MASTERED -> srsStatus == FlashcardSrsStatus.MASTERED
                VocabListFilter.BOOKMARKED -> entry.isBookmarked
            }
            val categoryMatch = selectedCategoryFilter.isBlank() ||
                entry.glossaryDetails.categoryLabel.trim().equals(selectedCategoryFilter, ignoreCase = true)
            val tagMatch = selectedTagFilter.isBlank() ||
                entryTags.any { it.equals(selectedTagFilter, ignoreCase = true) }
            val posMatch = selectedPosFilter.isBlank() ||
                normalizeVocabPosLabel(entry.partOfSpeech).equals(selectedPosFilter, ignoreCase = true)
            val queryMatch = q.isBlank() ||
                entry.word.lowercase(Locale.ROOT).contains(q) ||
                entry.meaning.lowercase(Locale.ROOT).contains(q) ||
                entry.translation.lowercase(Locale.ROOT).contains(q) ||
                entry.partOfSpeech.lowercase(Locale.ROOT).contains(q) ||
                entry.glossaryDetails.categoryLabel.lowercase(Locale.ROOT).contains(q) ||
                entryTags.any { it.lowercase(Locale.ROOT).contains(q) }
            filterMatch && categoryMatch && tagMatch && posMatch && queryMatch
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Deck Header
        Surface(color = colors.surface, shadowElevation = 1.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.inkBold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        if (folderBreadcrumbPath.isNotBlank()) {
                            Text(
                                text = "Topics › $folderBreadcrumbPath",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.tealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = deck.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isMixedVirtualDeck) {
                                "${deck.language} • ${deck.domain} • ${deck.entries.size} Words"
                            } else {
                                "${deck.languageDisplay()} • ${deck.effectiveLevelTitle()} • ${deck.entries.size} Words"
                            },
                            fontSize = 11.sp,
                            color = colors.inkMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (onLaunchAiSubcategorize != null) {
                        IconButton(
                            onClick = onLaunchAiSubcategorize,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("vocab_folder_subcategorize_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountTree,
                                contentDescription = "AI Sub-categorize this folder",
                                tint = colors.amber
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenAudit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("vocab_deck_audit_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = "Vocabulary Audit Hub", tint = colors.teal)
                    }
                    IconButton(
                        onClick = onAddWords,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("vocab_deck_add_words_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Import or add words", tint = colors.inkBold)
                    }
                }

                // Mode Switcher: A-Z Word List vs SM-2 Active Recall
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = tokens.spacingMd, end = tokens.spacingMd, bottom = tokens.spacingSm),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs),
                    verticalArrangement = Arrangement.spacedBy(tokens.spacingXs)
                ) {
                    listOf(
                        Triple(0, "A–Z Word List", Icons.Default.SortByAlpha),
                        Triple(1, "SM-2 Active Recall", Icons.Default.Psychology)
                    ).forEach { (idx, label, icon) ->
                        val adaptive = ExamTheme.adaptive
                        val selected = studyModeTab == idx
                        Surface(
                            onClick = { studyModeTab = idx },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = if (selected) colors.tealLight else colors.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(if (selected) 1.2.dp else tokens.cardBorderWidth.coerceAtLeast(0.7.dp), if (selected) colors.teal else colors.border),
                            modifier = Modifier
                                .widthIn(min = if (adaptive.isMiniWindow) 124.dp else 156.dp)
                                .heightIn(min = 48.dp)
                                .testTag("vocab_deck_tab_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = if (selected) colors.tealDark else colors.inkMuted, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) colors.tealDark else colors.inkBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        if (studyModeTab == 1) {
            VocabularyRecallView(
                deck = deck,
                srsMap = srsMap,
                onRateEntry = onRateEntry,
                onResetDeckSrs = onResetSrs,
                preferredEnglishVariant = preferredEnglishVariant,
                ttsSpeaker = activeSpeaker,
                modifier = Modifier.weight(1f)
            )
        } else {
            val deckItemKeys = remember(filteredEntries, childFolderNodes) {
                buildList {
                    if (childFolderNodes.isNotEmpty() && onOpenChildFolder != null) {
                        add("vocab_child_folders_header")
                        childFolderNodes.forEach { add("child_${it.folder.id}") }
                    }
                    add("vocab_list_controls")
                    if (filteredEntries.isEmpty()) add("vocab_list_empty")
                    else filteredEntries.forEach { add(it.id) }
                }
            }
            val deckListState = rememberRouteLazyListState(
                memory = scrollMemory,
                routeKey = routeKey,
                itemKeys = deckItemKeys,
                filterSignature = "$listFilter|$selectedCategoryFilter|$selectedTagFilter|$selectedPosFilter|$searchQuery|${includeSubfoldersToggle ?: ""}"
            )
            LazyColumn(
                state = deckListState,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (childFolderNodes.isNotEmpty() && onOpenChildFolder != null) {
                    item(key = "vocab_child_folders_header") {
                        Text(
                            text = "CHILD FOLDERS (${childFolderNodes.size})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkMuted,
                            letterSpacing = 0.6.sp
                        )
                    }
                    items(childFolderNodes, key = { "child_${it.folder.id}" }) { childNode ->
                        val wordUnit = if (childNode.cumulativeUniqueWords == 1) "word" else "words"
                        Card(
                            onClick = { onOpenChildFolder(childNode.folder.id) },
                            shape = RoundedCornerShape(tokens.cardRadius),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(tokens.cardBorderWidth, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vocab_child_folder_card_${childNode.folder.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = colors.tealLight.copy(alpha = 0.75f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (childNode.childCount > 0) Icons.Default.FolderOpen else Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = colors.tealDark,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = childNode.folder.name,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${childNode.cumulativeUniqueWords} $wordUnit",
                                        fontSize = 11.sp,
                                        color = colors.inkMuted
                                    )
                                }
                                if (childNode.dueCount > 0) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = colors.badgeWarningBg) {
                                        Text(
                                            text = "${childNode.dueCount} Due",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.badgeWarningText,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Open ${childNode.folder.name}",
                                    tint = colors.inkMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Clean Search + Single Compact Filter Bar
                item(key = "vocab_list_controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { com.example.ui.components.SingleLineEllipsizedPlaceholder("Search word, meaning, or #tag...", fontSizeSp = 12.5f) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp)) },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear search", tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.teal,
                                unfocusedBorderColor = colors.border,
                                focusedContainerColor = colors.surface,
                                unfocusedContainerColor = colors.surface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val quickStatusLabel = when (listFilter) {
                                VocabListFilter.ALL -> "All (${filteredEntries.size})"
                                else -> "${listFilter.label} (${filteredEntries.size})"
                            }
                            VocabFilterChip(
                                label = quickStatusLabel,
                                selected = listFilter != VocabListFilter.ALL,
                                colors = colors,
                                onClick = {
                                    listFilter = when (listFilter) {
                                        VocabListFilter.ALL -> VocabListFilter.DUE
                                        VocabListFilter.DUE -> VocabListFilter.BOOKMARKED
                                        else -> VocabListFilter.ALL
                                    }
                                }
                            )

                            Surface(
                                onClick = { showFilterSheet = true },
                                shape = RoundedCornerShape(8.dp),
                                color = if (activeFilterCount > 0) colors.tealLight else colors.surface,
                                border = BorderStroke(
                                    if (activeFilterCount > 0) 1.1.dp else 0.7.dp,
                                    if (activeFilterCount > 0) colors.teal else colors.border
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("vocab_filters_sheet_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "Open filters",
                                        tint = if (activeFilterCount > 0) colors.tealDark else colors.inkBold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (activeFilterCount > 0) "Filters ($activeFilterCount)" else "Filters",
                                        fontSize = 11.5.sp,
                                        fontWeight = if (activeFilterCount > 0) FontWeight.Bold else FontWeight.Medium,
                                        color = if (activeFilterCount > 0) colors.tealDark else colors.inkBold
                                    )
                                }
                            }

                            Surface(
                                onClick = { hideMeanings = !hideMeanings },
                                shape = RoundedCornerShape(8.dp),
                                color = if (hideMeanings) colors.amberLight else colors.surface,
                                border = BorderStroke(0.9.dp, if (hideMeanings) colors.amber else colors.border),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("vocab_hide_meanings_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (hideMeanings) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle recall mask",
                                        tint = if (hideMeanings) colors.amber else colors.inkMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (hideMeanings) "Hidden" else "Recall",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (hideMeanings) colors.amber else colors.inkBold
                                    )
                                }
                            }
                        }

                        // [DEPRECATED 2026-12-05] Reason: Stacked horizontal filter strips (Status, #Tags, Focus, POS) cluttered small screens and clipped labels. Moved into clean ModalBottomSheet via "Filters" button. Restore if: inline filter strips are desired.
                    }
                }

                if (filteredEntries.isEmpty()) {
                    item(key = "vocab_list_empty") {
                        Text(
                            text = if (deck.entries.isEmpty()) "No words yet. Tap + above to paste JSON/Text or add words." else "No words match this filter.",
                            fontSize = 13.sp,
                            color = colors.inkMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp)
                        )
                    }
                } else {
                    items(filteredEntries, key = { it.id }) { entry ->
                        val srsStatus = SpacedRepetitionEngine.statusOf(srsMap[entry.id], nowMillis)
                        val sourceInfo = if (showSourceBadges) compiledSources[entry.id] else null
                        val resolveLookupDeckId = compiledSources[entry.id]?.originDeckId?.takeIf { it.isNotBlank() } ?: deck.id
                        val resolveSourceTitle = compiledSources[entry.id]?.originDeckTitle ?: deck.title
                        // [DEPRECATED 2026-12-04] Reason: Replaced inline VocabularyWordExpandableCard with scannable VocabularyWordRowCard + VocabularyWordDetailScreen. Restore if: inline expansion in list is desired.
                        VocabularyWordRowCard(
                            entry = entry,
                            srsStatus = srsStatus,
                            sourceDeckTitle = sourceInfo?.originDeckTitle,
                            speakLanguage = entry.language.ifBlank { deck.language },
                            preferredEnglishVariant = preferredEnglishVariant,
                            meaningDisplayMode = meaningDisplayMode,
                            showPreviewsInList = showPreviewsInList,
                            ttsSpeaker = activeSpeaker,
                            hideMeanings = hideMeanings,
                            colors = colors,
                            onOpenWordDetail = {
                                onRecordRecentLookup?.invoke(resolveLookupDeckId, entry)
                                onOpenWordDetail(resolveLookupDeckId, entry, resolveSourceTitle)
                            },
                            onToggleBookmark = { onToggleBookmark(entry.id) },
                            onSpeakWord = {
                                onRecordRecentLookup?.invoke(resolveLookupDeckId, entry)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = colors.surface,
            contentColor = colors.inkBold,
            modifier = Modifier.testTag("vocab_filters_modal_sheet")
        ) {
            val density = LocalDensity.current
            val imeBottomDp = with(density) { WindowInsets.ime.getBottom(this).toDp() }
            val safeNavBottom = if (imeBottomDp > 0.dp) {
                0.dp
            } else {
                maxOf(
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                    rememberStableSafeDrawingBottomDp(),
                    24.dp
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // [DEPRECATED 2026-12-16] Reason: Raw .navigationBarsPadding() collapsed on HyperOS/gesture-nav bottom sheets; replaced with safeNavBottom floor. Restore if: reverting to raw navigationBarsPadding.
                    // .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp + safeNavBottom),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Filter Vocabulary",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    TextButton(
                        onClick = {
                            listFilter = VocabListFilter.ALL
                            selectedCategoryFilter = ""
                            selectedTagFilter = ""
                            selectedPosFilter = ""
                            if (includeSubfoldersToggle == false && onToggleIncludeSubfolders != null) {
                                onToggleIncludeSubfolders(true)
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Clear All",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.tealDark
                        )
                    }
                }

                HorizontalDivider(color = colors.borderLight)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Status", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VocabListFilter.entries.forEach { f ->
                            VocabFilterChip(
                                label = f.label,
                                selected = listFilter == f,
                                colors = colors,
                                onClick = { listFilter = f }
                            )
                        }
                    }
                }

                if (includeSubfoldersToggle != null && onToggleIncludeSubfolders != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Folder Scope", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VocabFilterChip(
                                label = "All Subfolders",
                                selected = includeSubfoldersToggle,
                                colors = colors,
                                onClick = { if (!includeSubfoldersToggle) onToggleIncludeSubfolders(true) }
                            )
                            VocabFilterChip(
                                label = "Direct Only",
                                selected = !includeSubfoldersToggle,
                                colors = colors,
                                isAccentAmber = true,
                                onClick = { if (includeSubfoldersToggle) onToggleIncludeSubfolders(false) }
                            )
                        }
                    }
                }

                // [DEPRECATED 2026-12-05] Reason: Unbounded Focus (categoryLabel) filter chips removed from modal sheet; badge stays on Word Detail and text search still matches silently. Restore if: Focus filter pills return.

                if (posOptions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Part of Speech", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VocabFilterChip(
                                label = "All POS",
                                selected = selectedPosFilter.isBlank(),
                                colors = colors,
                                onClick = { selectedPosFilter = "" }
                            )
                            posOptions.forEach { posLabel ->
                                VocabFilterChip(
                                    label = posLabel,
                                    selected = selectedPosFilter.equals(posLabel, ignoreCase = true),
                                    colors = colors,
                                    onClick = {
                                        selectedPosFilter = if (selectedPosFilter.equals(posLabel, ignoreCase = true)) "" else posLabel
                                    }
                                )
                            }
                        }
                    }
                }

                // [DEPRECATED 2026-12-05] Reason: Unbounded #Tags filter list removed from Filter Vocabulary modal sheet. Restore if: #Tags filter pills return.

                HorizontalDivider(color = colors.borderLight)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Show meanings & badges in list",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold
                        )
                        Text(
                            text = "Off by default for clean dictionary scanning",
                            fontSize = 11.sp,
                            color = colors.inkMuted
                        )
                    }
                    Switch(
                        checked = showPreviewsInList,
                        onCheckedChange = { showPreviewsInList = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.teal)
                    )
                }

                Button(
                    onClick = { showFilterSheet = false },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Show ${filteredEntries.size} word${if (filteredEntries.size == 1) "" else "s"}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
