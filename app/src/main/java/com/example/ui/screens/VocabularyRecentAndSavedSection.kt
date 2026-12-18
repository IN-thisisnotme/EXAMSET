package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.model.VocabMeaningDisplayMode
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.ui.components.AdaptiveSingleLineSearchField
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.util.RecentVocabularyLookupItem
import com.example.util.SpacedRepetitionEngine
import com.example.util.TrustedTimeManager
import com.example.util.VocabularyTtsSpeaker
import java.util.Locale

@Composable
internal fun RecentAndFavouritesQuickRow(
    recentCount: Int,
    favouritesCount: Int,
    colors: ExamColorPalette,
    latestRecentSnippet: String? = null,
    onOpenRecent: () -> Unit,
    onOpenFavourites: () -> Unit
) {
    val tokens = ExamTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm)
    ) {
        Card(
            onClick = onOpenRecent,
            shape = RoundedCornerShape(tokens.cardRadius),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(tokens.cardBorderWidth, colors.border),
            elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 68.dp)
                .testTag("vocab_quick_recent_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.tealLight,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = colors.tealDark,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Recent",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = latestRecentSnippet?.takeIf { it.isNotBlank() }
                            ?: if (recentCount == 1) "1 lookup" else "$recentCount lookups",
                        fontSize = 11.sp,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Card(
            onClick = onOpenFavourites,
            shape = RoundedCornerShape(tokens.cardRadius),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(tokens.cardBorderWidth, colors.border),
            elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 68.dp)
                .testTag("vocab_quick_favourites_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.amberLight,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = null,
                            tint = colors.amber,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Favourites",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (favouritesCount == 1) "1 saved word" else "$favouritesCount saved",
                        fontSize = 11.sp,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private data class ResolvedWordEntryRow(
    val deckId: String,
    val deckTitle: String,
    val entry: VocabularyEntry,
    val timestampLabel: String = ""
)

@Composable
internal fun VocabularyRecentAndFavouritesScreen(
    language: String,
    isFavouritesMode: Boolean,
    decks: List<VocabularyDeck>,
    srsByDeck: Map<String, Map<String, FlashcardSrsState>>,
    recentItems: List<RecentVocabularyLookupItem>,
    categoryTree: CompiledVocabularyFolderTree?,
    preferredEnglishVariant: String,
    meaningDisplayMode: VocabMeaningDisplayMode = VocabMeaningDisplayMode.TARGET_MEANING,
    ttsSpeaker: VocabularyTtsSpeaker,
    onBack: () -> Unit,
    onSwitchMode: (favouritesMode: Boolean) -> Unit,
    onToggleBookmark: (deckId: String, entryId: String) -> Unit,
    onDeleteEntry: (deckId: String, entryId: String) -> Unit,
    onClearRecent: () -> Unit,
    onRecordRecentLookup: (deckId: String, entry: VocabularyEntry) -> Unit,
    onOpenWordDetail: (deckId: String, entry: VocabularyEntry, sourceTitle: String) -> Unit = { _, _, _ -> },
    onPracticeInMixed: () -> Unit,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() }
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val nowMillis = TrustedTimeManager.getTrustedTimeMillis()
    var searchQuery by rememberSaveable(language, isFavouritesMode) { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }

    val langDecks = remember(language, decks) {
        val target = language.trim().lowercase(Locale.ROOT)
        decks.filter { it.language.trim().ifBlank { "English" }.lowercase(Locale.ROOT) == target }
    }

    val entryLookup = remember(langDecks, decks) {
        val byId = mutableMapOf<String, Pair<VocabularyDeck, VocabularyEntry>>()
        val byWordKey = mutableMapOf<String, Pair<VocabularyDeck, VocabularyEntry>>()
        (langDecks + decks).forEach { d ->
            d.entries.forEach { e ->
                byId.putIfAbsent(e.id, d to e)
                byWordKey.putIfAbsent(e.normalizedWordKey(), d to e)
            }
        }
        byId to byWordKey
    }

    val recentRows = remember(recentItems, entryLookup) {
        val (byId, byWordKey) = entryLookup
        recentItems.mapNotNull { item ->
            val resolved = byId[item.entryId] ?: byWordKey[item.wordKey]
            val deckId = resolved?.first?.id ?: item.deckId
            val deckTitle = resolved?.first?.title ?: ""
            val entry = resolved?.second ?: VocabularyEntry(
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
            ResolvedWordEntryRow(
                deckId = deckId,
                deckTitle = deckTitle,
                entry = entry
            )
        }
    }

    val favouriteRows = remember(langDecks) {
        val seenKeys = mutableSetOf<String>()
        buildList {
            langDecks.forEach { d ->
                d.entries.forEach { e ->
                    if (e.isBookmarked) {
                        val wk = e.normalizedWordKey()
                        if (seenKeys.add(wk)) {
                            add(
                                ResolvedWordEntryRow(
                                    deckId = d.id,
                                    deckTitle = d.title,
                                    entry = e
                                )
                            )
                        }
                    }
                }
            }
        }.sortedBy { it.entry.word.lowercase(Locale.ROOT) }
    }

    val activeRows = if (isFavouritesMode) favouriteRows else recentRows
    val filteredRows = remember(activeRows, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) activeRows
        else activeRows.filter { row ->
            row.entry.word.lowercase(Locale.ROOT).contains(q) ||
                row.entry.meaning.lowercase(Locale.ROOT).contains(q) ||
                row.entry.translation.lowercase(Locale.ROOT).contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = colors.surface, shadowElevation = 1.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                            .testTag("vocab_recent_saved_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to $language", tint = colors.inkBold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFavouritesMode) "Favourite Words" else "Recent Words",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$language • ${activeRows.size} word(s)",
                            fontSize = 11.5.sp,
                            color = colors.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!isFavouritesMode && recentRows.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearConfirm = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("vocab_recent_clear_button")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear recent history", tint = colors.red)
                        }
                    } else if (isFavouritesMode && favouriteRows.isNotEmpty()) {
                        IconButton(
                            onClick = onPracticeInMixed,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Psychology, contentDescription = "Practice in Mixed SM-2", tint = colors.tealDark)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = tokens.spacingMd, end = tokens.spacingMd, bottom = tokens.spacingSm),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(false, "Recent (${recentRows.size})", Icons.Default.History),
                        Triple(true, "Favourites (${favouriteRows.size})", Icons.Default.Bookmark)
                    ).forEach { (favMode, label, icon) ->
                        val selected = isFavouritesMode == favMode
                        Surface(
                            onClick = { onSwitchMode(favMode) },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = if (selected) colors.tealLight else colors.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                if (selected) 1.2.dp else tokens.cardBorderWidth.coerceAtLeast(0.7.dp),
                                if (selected) colors.teal else colors.border
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag(if (favMode) "vocab_switch_favourites_tab" else "vocab_switch_recent_tab")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) colors.tealDark else colors.inkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) colors.tealDark else colors.inkBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        val listState = rememberRouteLazyListState(
            memory = scrollMemory,
            routeKey = if (isFavouritesMode) "vocab:fav:$language" else "vocab:recent:$language",
            filterSignature = searchQuery
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize()
                    .padding(horizontal = tokens.cardPaddingHorizontal),
                contentPadding = PaddingValues(vertical = tokens.spacingSm),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
            ) {
                item(key = "recent_saved_search") {
                    AdaptiveSingleLineSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholderText = if (isFavouritesMode) "Filter favourite words..." else "Filter recent lookups...",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (filteredRows.isEmpty()) {
                    item(key = "recent_saved_empty") {
                        Text(
                            text = when {
                                searchQuery.isNotBlank() -> "No words match \"$searchQuery\"."
                                isFavouritesMode -> "No favourite words yet. Bookmark any word to save it here."
                                else -> "No recent lookups yet. Open, expand, or pronounce any word to track it here."
                            },
                            fontSize = 13.sp,
                            color = colors.inkMuted,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 16.dp)
                        )
                    }
                } else {
                    items(filteredRows, key = { "${it.deckId}_${it.entry.id}" }) { row ->
                        val srsState = srsByDeck[row.deckId]?.get(row.entry.id)
                        val srsStatus = if (srsState != null) {
                            SpacedRepetitionEngine.statusOf(srsState, nowMillis)
                        } else {
                            FlashcardSrsStatus.NEW
                        }
                        // [DEPRECATED 2026-12-04] Reason: Replaced inline VocabularyWordExpandableCard with scannable VocabularyWordRowCard + VocabularyWordDetailScreen. Restore if: inline expansion in list is desired.
                        VocabularyWordRowCard(
                            entry = row.entry,
                            srsStatus = srsStatus,
                            sourceDeckTitle = row.deckTitle.ifBlank { null },
                            speakLanguage = row.entry.language.ifBlank { language },
                            preferredEnglishVariant = preferredEnglishVariant,
                            meaningDisplayMode = meaningDisplayMode,
                            showPreviewsInList = false,
                            ttsSpeaker = ttsSpeaker,
                            hideMeanings = false,
                            colors = colors,
                            onOpenWordDetail = {
                                onRecordRecentLookup(row.deckId, row.entry)
                                onOpenWordDetail(row.deckId, row.entry, row.deckTitle.ifBlank { language })
                            },
                            onToggleBookmark = { onToggleBookmark(row.deckId, row.entry.id) },
                            onSpeakWord = {
                                onRecordRecentLookup(row.deckId, row.entry)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            shape = RoundedCornerShape(tokens.dialogRadius),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 440.dp),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Clear Recent Lookups?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    "Clears your recently viewed $language words history. Your saved vocabulary decks and SM-2 progress stay intact.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearRecent()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.badgeDangerBg,
                        contentColor = colors.badgeDangerText
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Clear History", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel", color = colors.inkMuted) }
            }
        )
    }
}
