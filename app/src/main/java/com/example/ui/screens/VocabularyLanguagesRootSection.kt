package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.model.FlashcardSrsState
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyLanguageFolderSummary
import com.example.model.VocabularyLevelFolderSummary
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.TrustedTimeManager
import com.example.util.VocabularyEngine
import com.example.util.VocabularyTtsSpeaker
import com.example.util.WordOfTheDayService
import java.util.Locale

@Composable
internal fun VocabularyLanguagesRootView(
    decks: List<VocabularyDeck>,
    srsByDeck: Map<String, Map<String, FlashcardSrsState>>,
    preferredEnglishVariant: String,
    ttsSpeaker: VocabularyTtsSpeaker,
    reminderEnabled: Boolean,
    headwordInboxCount: Int = 0,
    onToggleReminder: (Boolean) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenLanguageFolder: (String) -> Unit,
    onOpenLevelFolder: (VocabularyLevelFolderSummary) -> Unit,
    onOpenAllDueReview: () -> Unit,
    onOpenWordHit: (VocabularyDeck, VocabularyEntry) -> Unit,
    onOpenImport: () -> Unit,
    onOpenHeadwordInbox: () -> Unit = {},
    onOpenAiPromptBuilder: () -> Unit,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() }
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val context = LocalContext.current
    val nowMillis = TrustedTimeManager.getTrustedTimeMillis()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleReminder(true)
        } else {
            Toast.makeText(
                context,
                "Notification permission denied. Enable notifications in Android settings to receive daily vocabulary reminders.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val handleReminderClick: () -> Unit = {
        if (reminderEnabled) {
            onToggleReminder(false)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                onToggleReminder(true)
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            onToggleReminder(true)
        }
    }

    val languageSummaries = remember(decks, srsByDeck, nowMillis) {
        VocabularyEngine.buildLanguageFolderSummaries(
            decks = decks,
            srsByDeck = srsByDeck,
            nowMillis = nowMillis,
            wotdThreshold = WordOfTheDayService.MIN_WORDS_THRESHOLD
        )
    }

    val totalWords = remember(languageSummaries) { languageSummaries.sumOf { it.uniqueWords } }
    val totalLevels = remember(languageSummaries) { languageSummaries.sumOf { it.levelCount } }
    val totalDue = remember(languageSummaries) { languageSummaries.sumOf { it.dueCount } }

    val q = searchQuery.trim().lowercase(Locale.ROOT)
    val matchingLevelFolders = remember(languageSummaries, decks, srsByDeck, q, nowMillis) {
        if (q.isBlank()) emptyList() else {
            languageSummaries.flatMap { langSummary ->
                VocabularyEngine.buildLevelFolderSummaries(
                    language = langSummary.language,
                    decks = decks,
                    srsByDeck = srsByDeck,
                    nowMillis = nowMillis
                )
            }.filter { summary ->
                summary.language.lowercase(Locale.ROOT).contains(q) ||
                    summary.levelTitle.lowercase(Locale.ROOT).contains(q) ||
                    summary.compactBadge.lowercase(Locale.ROOT).contains(q) ||
                    summary.customLevelLabel.lowercase(Locale.ROOT).contains(q)
            }.sortedWith(compareBy({ it.language.lowercase(Locale.ROOT) }, { it.sortRank }, { it.levelTitle.lowercase(Locale.ROOT) }))
        }
    }
    val matchingWordHits = remember(decks, q) {
        if (q.isBlank()) emptyList() else VocabularyEngine.searchEntriesAcrossDecks(decks, q, limit = 25)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Bar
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
                        .testTag("vocab_hub_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Vocabulary Hub", tint = colors.inkBold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Vocabulary Hub",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${languageSummaries.size} Language(s) • $totalLevels Level(s) • $totalWords Words${if (totalDue > 0) " • $totalDue Due" else ""}",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = handleReminderClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vocab_hub_reminder_toggle")
                ) {
                    Icon(
                        imageVector = if (reminderEnabled) Icons.Default.Notifications else Icons.Default.NotificationsNone,
                        contentDescription = if (reminderEnabled) "Disable daily vocabulary reminder" else "Enable daily vocabulary reminder",
                        tint = if (reminderEnabled) colors.teal else colors.inkMuted
                    )
                }
                IconButton(
                    onClick = onOpenAiPromptBuilder,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vocab_hub_prompt_shortcut")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "Vocabulary AI Prompt Builder", tint = colors.amber)
                }
                Button(
                    onClick = onOpenImport,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = contrastOn(colors.teal)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .heightIn(min = 48.dp)
                        .testTag("vocab_hub_new_set_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Import", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }

        val rootListState = rememberRouteLazyListState(
            memory = scrollMemory,
            routeKey = "vocab:root",
            filterSignature = q
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = rootListState,
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize()
                    .padding(horizontal = tokens.cardPaddingHorizontal),
                contentPadding = PaddingValues(vertical = tokens.spacingSm),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
            ) {
            if (decks.isNotEmpty()) {
                item(key = "vocab_hub_search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            com.example.ui.components.SingleLineEllipsizedPlaceholder(
                                text = "Search languages, levels, or any word...",
                                fontSizeSp = 12.5f
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp)) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search", tint = colors.inkMuted, modifier = Modifier.size(17.dp))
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
                            .heightIn(min = 56.dp)
                            .testTag("vocab_hub_search_input")
                    )
                }
            }

            if (q.isBlank()) {
                item(key = "vocab_headword_inbox_banner") {
                    Card(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation),
                        border = BorderStroke(tokens.cardBorderWidth, colors.teal.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vocab_headword_inbox_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.tealLight,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Inbox,
                                            contentDescription = null,
                                            tint = colors.tealDark,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (headwordInboxCount > 0) {
                                            "Headword Inbox ($headwordInboxCount)"
                                        } else {
                                            "Headword Inbox"
                                        },
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.inkBold
                                    )
                                    Text(
                                        text = if (headwordInboxCount > 0) {
                                            "$headwordInboxCount queued word(s) awaiting enrichment — hidden from WOTD & SRS."
                                        } else {
                                            "Capture bare words or import Stage-1 AI JSON with zero duplicates."
                                        },
                                        fontSize = 11.5.sp,
                                        color = colors.inkMuted
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenHeadwordInbox,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.teal),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.tealDark),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("vocab_open_headword_inbox_button")
                            ) {
                                Icon(Icons.Default.Inbox, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Inbox", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            if (decks.isEmpty()) {
                item(key = "vocab_empty_state") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        border = BorderStroke(0.9.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.tealLight,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Translate, contentDescription = null, tint = colors.teal, modifier = Modifier.size(28.dp))
                                }
                            }
                            Text(
                                text = "Build Your Multi-Language Vocabulary",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Organize cleanly by Language Folder -> Proficiency Level Folder (Beginner A1 to Mastery C2 or Custom Exam Track) + Mixed Vocabulary compilation. Each language unlocks its own offline UTC Word of the Day once ${WordOfTheDayService.MIN_WORDS_THRESHOLD}+ words are saved.",
                                fontSize = 12.5.sp,
                                color = colors.inkMuted,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onOpenImport,
                                shape = RoundedCornerShape(tokens.controlRadius),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = contrastOn(colors.teal)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add or Paste Vocabulary", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onOpenAiPromptBuilder,
                                shape = RoundedCornerShape(tokens.controlRadius),
                                border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = colors.amber, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generate Vocabulary Prompt with AI Builder", color = colors.tealDark, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else if (q.isNotBlank()) {
                if (matchingWordHits.isNotEmpty()) {
                    item(key = "vocab_search_words_header") {
                        Text(
                            text = "MATCHING WORDS (${matchingWordHits.size})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkMuted,
                            letterSpacing = 0.6.sp
                        )
                    }
                    items(
                        items = matchingWordHits,
                        key = { "word_hit_${it.deck.id}_${it.entry.id}" }
                    ) { hit ->
                        val (effLvl, effCustom) = VocabularyEngine.resolveEffectiveEntryLevel(hit.entry, hit.deck)
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(0.75.dp, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenWordHit(hit.deck, hit.entry) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = hit.entry.word,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colors.inkBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Surface(shape = RoundedCornerShape(5.dp), color = colors.tealLight) {
                                            Text(
                                                text = "${hit.deck.language} • ${effLvl.compactBadge(effCustom)}",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.tealDark,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = hit.entry.meaning.ifBlank { hit.entry.translation },
                                        fontSize = 12.sp,
                                        color = colors.inkMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        ttsSpeaker.speak(
                                            text = hit.entry.word,
                                            language = hit.deck.language,
                                            preferredEnglishVariant = preferredEnglishVariant,
                                            utteranceKey = "search_${hit.entry.id}"
                                        )
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Pronounce ${hit.entry.word}",
                                        tint = colors.teal,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Open ${hit.entry.word} detail",
                                    tint = colors.inkMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                if (matchingLevelFolders.isNotEmpty()) {
                    item(key = "vocab_search_header") {
                        Text(
                            text = "MATCHING LEVEL FOLDERS (${matchingLevelFolders.size})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkMuted,
                            letterSpacing = 0.6.sp
                        )
                    }
                    items(
                        items = matchingLevelFolders,
                        key = { "search_lvl_${it.language}_${it.levelCode}_${it.customLevelLabel}" }
                    ) { levelSummary ->
                        LevelFolderCard(
                            summary = levelSummary,
                            colors = colors,
                            showLanguageInTitle = true,
                            onOpen = { onOpenLevelFolder(levelSummary) }
                        )
                    }
                }
                if (matchingLevelFolders.isEmpty() && matchingWordHits.isEmpty()) {
                    item(key = "vocab_search_empty") {
                        Text(
                            text = "No vocabulary folders or words match \"$searchQuery\".",
                            fontSize = 13.sp,
                            color = colors.inkMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp)
                        )
                    }
                }
            } else {
                if (totalDue > 0) {
                    item(key = "vocab_all_due_banner") {
                        Card(
                            shape = RoundedCornerShape(tokens.cardRadius),
                            colors = CardDefaults.cardColors(containerColor = colors.amberLight.copy(alpha = 0.55f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation),
                            border = BorderStroke(tokens.cardBorderWidth, colors.amber.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vocab_all_due_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "$totalDue Word(s) Due Across All Languages",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.inkBold
                                    )
                                    Text(
                                        text = "Review overdue & new SM-2 cards together in one quick session.",
                                        fontSize = 11.5.sp,
                                        color = colors.inkMuted
                                    )
                                }
                                Button(
                                    onClick = onOpenAllDueReview,
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.amber,
                                        contentColor = contrastOn(colors.amber)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("vocab_review_all_due_button")
                                ) {
                                    Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Review Due", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                item(key = "vocab_lang_folders_header") {
                    Text(
                        text = "LANGUAGE FOLDERS (${languageSummaries.size})",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkMuted,
                        letterSpacing = 0.6.sp
                    )
                }
                items(languageSummaries, key = { it.language.lowercase(Locale.ROOT) }) { summary ->
                    LanguageFolderCard(
                        summary = summary,
                        colors = colors,
                        onOpen = { onOpenLanguageFolder(summary.language) }
                    )
                }
            }
            }
        }
    }
}

@Composable
internal fun LanguageFolderCard(
    summary: VocabularyLanguageFolderSummary,
    colors: ExamColorPalette,
    onOpen: () -> Unit
) {
    val tokens = ExamTheme.tokens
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
            .testTag("vocab_lang_folder_${summary.language.lowercase(Locale.ROOT)}")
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
                    shape = RoundedCornerShape(12.dp),
                    color = colors.tealLight,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = "${summary.language} folder",
                            tint = colors.tealDark,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = summary.language,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${summary.levelCount} Level Folder(s) • ${summary.uniqueWords} Words • Mixed Vocabulary ready",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open ${summary.language} folder",
                    tint = colors.inkMuted,
                    modifier = Modifier.size(22.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(6.dp), color = colors.surfaceVariant) {
                    Text(
                        text = "${summary.uniqueWords} Words",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(6.dp), color = colors.greenLight) {
                    Text(
                        text = "${summary.masteredCount} Mastered",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.green,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (summary.dueCount > 0) {
                    Surface(shape = RoundedCornerShape(6.dp), color = colors.amberLight) {
                        Text(
                            text = "${summary.dueCount} Due",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.amber,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (summary.wotdUnlocked) {
                    Surface(shape = RoundedCornerShape(6.dp), color = colors.tealLight) {
                        Text(
                            text = "Word of the Day Active",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.tealDark,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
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
