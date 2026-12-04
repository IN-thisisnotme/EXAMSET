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
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.model.CompiledVocabularyFolderTree
import com.example.model.FlashcardSrsState
import com.example.model.FlashcardSrsStatus
import com.example.model.SrsRating
import com.example.model.VocabularyCompiledSource
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyLanguageVariants
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.theme.ExamTheme
import com.example.util.SpacedRepetitionEngine
import com.example.util.TrustedTimeManager
import com.example.util.VocabularyTtsSpeaker
import com.example.util.rememberVocabularyTtsSpeaker
import java.util.Locale

internal enum class VocabListFilter(val label: String) {
    ALL("All (A–Z)"),
    DUE("Due"),
    BOOKMARKED("Saved"),
    UNMASTERED("Learning")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VocabularyDeckDetailView(
    deck: VocabularyDeck,
    srsMap: Map<String, FlashcardSrsState>,
    initialStudyModeTab: Int = 0,
    initialTagFilter: String = "",
    preferredEnglishVariant: String = VocabularyLanguageVariants.DEFAULT_ENGLISH_VARIANT,
    ttsSpeaker: VocabularyTtsSpeaker? = null,
    isMixedVirtualDeck: Boolean = false,
    showSourceBadges: Boolean = isMixedVirtualDeck,
    compiledSources: Map<String, VocabularyCompiledSource> = emptyMap(),
    categoryTree: CompiledVocabularyFolderTree? = null,
    activeCustomFolderId: String? = null,
    includeSubfoldersToggle: Boolean? = null,
    onToggleIncludeSubfolders: ((Boolean) -> Unit)? = null,
    onLaunchAiSubcategorize: (() -> Unit)? = null,
    onUnlinkFromFolder: ((entryId: String, folderId: String) -> Unit)? = null,
    onRemoveEntryTag: ((entryId: String, tag: String) -> Unit)? = null,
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
    var selectedCategoryFilter by rememberSaveable(deck.id) { mutableStateOf("") }
    var selectedTagFilter by rememberSaveable(deck.id, initialTagFilter) { mutableStateOf(initialTagFilter) }
    var showAllDeckTags by rememberSaveable(deck.id) { mutableStateOf(false) }
    var selectedPosFilter by rememberSaveable(deck.id) { mutableStateOf("") }
    var searchQuery by rememberSaveable(deck.id) { mutableStateOf("") }
    var hideMeanings by rememberSaveable(deck.id) { mutableStateOf(false) }
    val expandedIds = remember(deck.id) { mutableStateMapOf<String, Boolean>() }
    var pendingDeleteEntry by remember(deck.id) { mutableStateOf<VocabularyEntry?>(null) }
    var pendingUnlinkFolder by remember(deck.id) { mutableStateOf<Triple<VocabularyEntry, String, String>?>(null) }
    var pendingRemoveTag by remember(deck.id) { mutableStateOf<Pair<VocabularyEntry, String>?>(null) }

    val sortedEntries = remember(deck.entries) { deck.sortedEntriesAscending() }
    val categoryOptions = remember(sortedEntries) {
        sortedEntries
            .mapNotNull { it.glossaryDetails.categoryLabel.trim().takeIf { lbl -> lbl.isNotBlank() } }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .sortedBy { it.lowercase(Locale.ROOT) }
    }
    val tagOptions = remember(sortedEntries) {
        sortedEntries
            .flatMap { it.glossaryDetails.vocabTags() }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .sortedBy { it.lowercase(Locale.ROOT) }
    }
    val posOptions = remember(sortedEntries) {
        sortedEntries
            .mapNotNull { it.partOfSpeech.trim().takeIf { p -> p.isNotBlank() } }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .sortedBy { it.lowercase(Locale.ROOT) }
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
                VocabListFilter.BOOKMARKED -> entry.isBookmarked
                VocabListFilter.UNMASTERED -> srsStatus != FlashcardSrsStatus.MASTERED
            }
            val categoryMatch = selectedCategoryFilter.isBlank() ||
                entry.glossaryDetails.categoryLabel.trim().equals(selectedCategoryFilter, ignoreCase = true)
            val tagMatch = selectedTagFilter.isBlank() ||
                entryTags.any { it.equals(selectedTagFilter, ignoreCase = true) }
            val posMatch = selectedPosFilter.isBlank() ||
                entry.partOfSpeech.trim().equals(selectedPosFilter, ignoreCase = true)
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = tokens.spacingMd, end = tokens.spacingMd, bottom = tokens.spacingSm),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs)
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
                                .widthIn(min = if (adaptive.isMiniWindow) 124.dp else 164.dp)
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
                                    softWrap = false,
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
            val deckItemKeys = remember(filteredEntries) {
                buildList {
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
                // Search + Quick Self-Test Hide Meanings bar
                item(key = "vocab_list_controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { com.example.ui.components.SingleLineEllipsizedPlaceholder("Filter A–Z words...", fontSizeSp = 12f) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.teal,
                                    unfocusedBorderColor = colors.border,
                                    focusedContainerColor = colors.surface,
                                    unfocusedContainerColor = colors.surface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                            )
                            Surface(
                                onClick = { hideMeanings = !hideMeanings },
                                shape = RoundedCornerShape(10.dp),
                                color = if (hideMeanings) colors.amberLight else colors.surface,
                                border = BorderStroke(0.9.dp, if (hideMeanings) colors.amber else colors.border),
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .testTag("vocab_hide_meanings_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (hideMeanings) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle hide meanings",
                                        tint = if (hideMeanings) colors.amber else colors.inkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (hideMeanings) "Hidden" else "Recall",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (hideMeanings) colors.amber else colors.inkBold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (includeSubfoldersToggle != null && onToggleIncludeSubfolders != null) {
                                VocabFilterChip(
                                    label = if (includeSubfoldersToggle) "All Subfolders" else "Direct Only",
                                    selected = true,
                                    colors = colors,
                                    isAccentAmber = !includeSubfoldersToggle,
                                    onClick = { onToggleIncludeSubfolders(!includeSubfoldersToggle) }
                                )
                            }
                            VocabListFilter.entries.forEach { f ->
                                VocabFilterChip(
                                    label = f.label,
                                    selected = listFilter == f,
                                    colors = colors,
                                    onClick = { listFilter = f }
                                )
                            }
                        }

                        if (tagOptions.isNotEmpty()) {
                            val visibleDeckTags = remember(tagOptions, showAllDeckTags) {
                                if (showAllDeckTags) tagOptions else tagOptions.take(12)
                            }
                            val deckTagChips: @Composable () -> Unit = {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = "#Tags (${tagOptions.size}):",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkMuted
                                    )
                                }
                                VocabFilterChip(
                                    label = "All Tags",
                                    selected = selectedTagFilter.isBlank(),
                                    colors = colors,
                                    onClick = { selectedTagFilter = "" }
                                )
                                if (tagOptions.size > 12) {
                                    VocabFilterChip(
                                        label = if (showAllDeckTags) "Show fewer" else "All (${tagOptions.size})",
                                        selected = showAllDeckTags,
                                        colors = colors,
                                        onClick = { showAllDeckTags = !showAllDeckTags }
                                    )
                                }
                                visibleDeckTags.forEach { tagLabel ->
                                    VocabFilterChip(
                                        label = "#$tagLabel",
                                        selected = selectedTagFilter.equals(tagLabel, ignoreCase = true),
                                        colors = colors,
                                        onClick = {
                                            selectedTagFilter = if (selectedTagFilter.equals(tagLabel, ignoreCase = true)) "" else tagLabel
                                        }
                                    )
                                }
                            }
                            if (showAllDeckTags) {
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("vocab_deck_tags_filter_row"),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    deckTagChips()
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .testTag("vocab_deck_tags_filter_row"),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    deckTagChips()
                                }
                            }
                        }

                        if (categoryOptions.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Focus:", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                                VocabFilterChip(
                                    label = "All",
                                    selected = selectedCategoryFilter.isBlank(),
                                    colors = colors,
                                    onClick = { selectedCategoryFilter = "" }
                                )
                                categoryOptions.forEach { catLabel ->
                                    VocabFilterChip(
                                        label = catLabel,
                                        selected = selectedCategoryFilter.equals(catLabel, ignoreCase = true),
                                        colors = colors,
                                        onClick = {
                                            selectedCategoryFilter = if (selectedCategoryFilter.equals(catLabel, ignoreCase = true)) "" else catLabel
                                        }
                                    )
                                }
                            }
                        }

                        if (posOptions.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("POS:", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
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
                        val isExpanded = expandedIds[entry.id] == true
                        val srsStatus = SpacedRepetitionEngine.statusOf(srsMap[entry.id], nowMillis)
                        val sourceInfo = if (showSourceBadges) compiledSources[entry.id] else null
                        val assignedFolders = remember(categoryTree, entry.id) {
                            categoryTree?.entryFolderIdsByEntryId?.get(entry.id)
                                .orEmpty()
                                .mapNotNull { fid ->
                                    categoryTree?.nodeById?.get(fid)?.let { node -> fid to node.breadcrumbDisplay }
                                }
                        }
                        VocabularyWordExpandableCard(
                            entry = entry,
                            srsStatus = srsStatus,
                            sourceDeckTitle = sourceInfo?.originDeckTitle,
                            assignedFolders = assignedFolders,
                            activeCustomFolderId = activeCustomFolderId,
                            speakLanguage = entry.language.ifBlank { deck.language },
                            preferredEnglishVariant = preferredEnglishVariant,
                            ttsSpeaker = activeSpeaker,
                            hideMeanings = hideMeanings,
                            isExpanded = isExpanded,
                            colors = colors,
                            onToggleExpand = { expandedIds[entry.id] = !isExpanded },
                            onToggleBookmark = { onToggleBookmark(entry.id) },
                            onUnlinkFolder = onUnlinkFromFolder?.let {
                                { fid ->
                                    val crumb = assignedFolders.firstOrNull { it.first == fid }?.second
                                        ?: categoryTree?.nodeById?.get(fid)?.breadcrumbDisplay
                                        ?: "this folder"
                                    pendingUnlinkFolder = Triple(entry, fid, crumb)
                                }
                            },
                            onTapTag = { tag ->
                                selectedTagFilter = if (selectedTagFilter.equals(tag, ignoreCase = true)) "" else tag
                            },
                            onRemoveTag = onRemoveEntryTag?.let {
                                { tag -> pendingRemoveTag = entry to tag }
                            },
                            onDelete = { pendingDeleteEntry = entry }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteEntry?.let { target ->
        val originTitle = compiledSources[target.id]?.originDeckTitle ?: deck.title
        AlertDialog(
            onDismissRequest = { pendingDeleteEntry = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp)
                .testTag("vocab_delete_word_dialog"),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Remove \"${target.word}\"?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    "\"${target.word}\" and its spaced repetition history will be permanently removed from \"$originTitle\".",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        expandedIds.remove(target.id)
                        onDeleteEntry(target.id)
                        pendingDeleteEntry = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.badgeDangerBg,
                        contentColor = colors.badgeDangerText
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vocab_delete_word_confirm_button")
                ) { Text("Remove", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteEntry = null },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vocab_delete_word_cancel_button")
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        )
    }

    pendingUnlinkFolder?.let { (targetEntry, folderId, folderName) ->
        AlertDialog(
            onDismissRequest = { pendingUnlinkFolder = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp)
                .testTag("vocab_unlink_folder_dialog"),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Unlink \"${targetEntry.word}\"?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    "Remove \"${targetEntry.word}\" from topic folder \"$folderName\"? The word and its SM-2 review history stay safe in its proficiency deck.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUnlinkFromFolder?.invoke(targetEntry.id, folderId)
                        pendingUnlinkFolder = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.badgeWarningBg,
                        contentColor = colors.badgeWarningText
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Unlink", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingUnlinkFolder = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel", color = colors.inkMuted) }
            }
        )
    }

    pendingRemoveTag?.let { (targetEntry, tag) ->
        AlertDialog(
            onDismissRequest = { pendingRemoveTag = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp)
                .testTag("vocab_remove_tag_dialog"),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Remove Tag \"#$tag\"?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    "Remove the #$tag tag from \"${targetEntry.word}\"? The word and its topic folders remain untouched.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveEntryTag?.invoke(targetEntry.id, tag)
                        if (selectedTagFilter.equals(tag, ignoreCase = true)) {
                            selectedTagFilter = ""
                        }
                        pendingRemoveTag = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.badgeDangerBg,
                        contentColor = colors.badgeDangerText
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vocab_remove_tag_confirm_button")
                ) { Text("Remove Tag", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRemoveTag = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel", color = colors.inkMuted) }
            }
        )
    }
}
