package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.model.VocabularyLevel
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.util.TrustedTimeManager
import com.example.util.VocabularyTtsSpeaker
import com.example.util.WordOfTheDayHistoryItem
import com.example.util.WordOfTheDayService
import com.example.util.WordOfTheDayUiState
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
internal fun WordOfTheDayCard(
    state: WordOfTheDayUiState.Ready,
    liveBookmarked: Boolean,
    preferredEnglishVariant: String,
    ttsSpeaker: VocabularyTtsSpeaker,
    colors: ExamColorPalette,
    onNextWord: () -> Unit,
    onOpenHistory: () -> Unit,
    onToggleBookmark: () -> Unit,
    onPracticeMixed: () -> Unit,
    onOpenSourceLevel: () -> Unit,
    onOpenEntryDetail: (() -> Unit)? = null,
    onRecordLookup: () -> Unit = {}
) {
    val tokens = ExamTheme.tokens
    var expanded by remember(state.utcDateKey, state.entry.id) { mutableStateOf(false) }
    var countdownLabel by remember {
        mutableStateOf(WordOfTheDayService.formatUtcCountdownLabel(TrustedTimeManager.getTrustedTimeMillis()))
    }
    LaunchedEffect(state.utcDateKey) {
        while (true) {
            countdownLabel = WordOfTheDayService.formatUtcCountdownLabel(TrustedTimeManager.getTrustedTimeMillis())
            delay(30_000L)
        }
    }
    val entry = state.entry

    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = tokens.cardBorderStroke(colors, highlighted = true, highlightColor = colors.teal.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vocab_word_of_the_day_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingXs)
        ) {
            // [DEPRECATED 2026-12-04] Reason: Replaced 4-icon header + full-width countdown strip with slim Oxford-style TODAY header + View All button. Restore if: verbose multi-row WOTD header is desired.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(tokens.pillRadius), color = colors.tealLight) {
                        Text(
                            text = "TODAY",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.tealDark,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(tokens.pillRadius), color = colors.surfaceVariant) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(11.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${state.dateLabel} • $countdownLabel",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(tokens.pillRadius), color = colors.amberLight) {
                        Text(
                            text = "C${state.cycleNumber} • ${state.seenInCycleCount}/${state.uniqueWordCount}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.amber,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                TextButton(
                    onClick = onOpenHistory,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vocab_wotd_history_button")
                ) {
                    Text(
                        text = "View All (${state.history.size})",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.tealDark,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Headword + prominent circular speaker button + compact metadata
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (onOpenEntryDetail != null) {
                                Modifier.clickable {
                                    onRecordLookup()
                                    onOpenEntryDetail()
                                }
                            } else {
                                Modifier
                            }
                        ),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = entry.word,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkBold,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (entry.partOfSpeech.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(5.dp), color = colors.surfaceVariant) {
                                Text(
                                    text = entry.partOfSpeech,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkMuted,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (entry.levelCode.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(5.dp), color = colors.tealLight) {
                                Text(
                                    text = entry.effectiveLevelBadge(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.tealDark,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (entry.pronunciation.isNotBlank() || state.variant.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (entry.pronunciation.isNotBlank()) {
                                Text(
                                    text = entry.pronunciation,
                                    fontSize = 12.sp,
                                    color = colors.teal,
                                    fontStyle = FontStyle.Italic,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (state.variant.isNotBlank()) {
                                Text(
                                    text = state.variant,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.amber,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    onClick = {
                        onRecordLookup()
                        ttsSpeaker.speak(
                            text = entry.word,
                            language = state.language,
                            preferredEnglishVariant = preferredEnglishVariant,
                            utteranceKey = "wotd_${entry.id}"
                        )
                    },
                    shape = CircleShape,
                    color = colors.tealLight,
                    border = BorderStroke(0.9.dp, colors.teal.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vocab_wotd_speak_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Pronounce ${entry.word}",
                            tint = colors.tealDark,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // Concise 1-2 line definition preview (full detail opens on expand or level screen)
            Text(
                text = entry.meaning,
                fontSize = 13.sp,
                color = colors.ink,
                lineHeight = if (tokens.distractionFreeReading) 20.sp else 18.sp,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(tokens.motionDurationMs(180))) + expandVertically(tween(tokens.motionDurationMs(220))),
                exit = fadeOut(tween(tokens.motionDurationMs(150))) + shrinkVertically(tween(tokens.motionDurationMs(200)))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(tokens.spacingXs),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    if (entry.translation.isNotBlank()) {
                        Text(
                            text = entry.translation,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.tealDark
                        )
                    }
                    if (entry.examples.isNotEmpty()) {
                        entry.examples.take(2).forEach { ex ->
                            Surface(
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = colors.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(0.6.dp, colors.borderLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(ex.context.uppercase(Locale.ROOT), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = colors.teal)
                                    Text(
                                        ex.sentence,
                                        fontSize = 12.sp,
                                        color = colors.inkBold,
                                        lineHeight = if (tokens.distractionFreeReading) 19.sp else 17.sp
                                    )
                                    if (ex.translation.isNotBlank()) {
                                        Text(ex.translation, fontSize = 11.5.sp, color = colors.inkMuted, fontStyle = FontStyle.Italic)
                                    }
                                }
                            }
                        }
                    }
                    if (entry.synonyms.isNotEmpty() || entry.antonyms.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            entry.synonyms.forEach { syn ->
                                Surface(shape = RoundedCornerShape(6.dp), color = colors.tealLight.copy(alpha = 0.5f)) {
                                    Text("≈ $syn", fontSize = 11.sp, color = colors.tealDark, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                }
                            }
                            entry.antonyms.forEach { ant ->
                                Surface(shape = RoundedCornerShape(6.dp), color = colors.redLight) {
                                    Text("≠ $ant", fontSize = 11.sp, color = colors.red, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                }
                            }
                        }
                    }
                    if (entry.usageNote.isNotBlank()) {
                        Text(
                            text = entry.usageNote,
                            fontSize = 11.5.sp,
                            color = colors.inkMuted,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Compact footer actions: Bookmark, Next, Expand details, Open Source Level
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vocab_wotd_bookmark_button")
                ) {
                    Icon(
                        imageVector = if (liveBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = if (liveBookmarked) "Remove bookmark" else "Bookmark Word of the Day",
                        tint = if (liveBookmarked) colors.amber else colors.inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onNextWord,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vocab_wotd_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Next Word of the Day",
                        tint = colors.teal,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    onClick = {
                        val nextExpanded = !expanded
                        expanded = nextExpanded
                        if (nextExpanded) onRecordLookup()
                    },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = colors.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(0.75.dp, colors.border),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (expanded) "Less" else "Details",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "Collapse" else "Expand",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (onOpenEntryDetail != null) {
                    Surface(
                        onClick = {
                            onRecordLookup()
                            onOpenEntryDetail()
                        },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = colors.teal,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vocab_wotd_open_entry_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Open Entry",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = com.example.ui.theme.contrastOn(colors.teal),
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = com.example.ui.theme.contrastOn(colors.teal),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                val wotdLevel = VocabularyLevel.fromCode(entry.levelCode)
                    .takeUnless { it == VocabularyLevel.MIXED }
                    ?: VocabularyLevel.INTERMEDIATE
                Surface(
                    onClick = {
                        onRecordLookup()
                        onOpenSourceLevel()
                    },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = colors.tealLight.copy(alpha = 0.7f),
                    border = BorderStroke(0.75.dp, colors.teal.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vocab_wotd_open_deck_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = wotdLevel.compactBadgeForLanguage(state.language, entry.customLevelLabel),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.tealDark,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    onClick = onPracticeMixed,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = colors.badgeWarningBg,
                    border = BorderStroke(0.75.dp, colors.amber.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vocab_wotd_practice_mixed_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Psychology, contentDescription = null, tint = colors.badgeWarningText, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Mixed SM-2",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.badgeWarningText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun WordOfTheDayHistoryDialog(
    language: String,
    cycleNumber: Int,
    seenInCycleCount: Int,
    uniqueWordCount: Int,
    history: List<WordOfTheDayHistoryItem>,
    colors: ExamColorPalette,
    onDismiss: () -> Unit,
    onOpenHistoryItem: (WordOfTheDayHistoryItem) -> Unit
) {
    val tokens = ExamTheme.tokens
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        shape = RoundedCornerShape(tokens.dialogRadius),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 24.dp)
            .widthIn(max = 520.dp)
            .testTag("vocab_wotd_history_dialog"),
        containerColor = colors.surface,
        titleContentColor = colors.inkBold,
        textContentColor = colors.ink,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "$language • Word of the Day History",
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBold
                )
                Text(
                    text = "Resets daily at 00:00 UTC • Cycle $cycleNumber ($seenInCycleCount/$uniqueWordCount seen without skips)",
                    fontSize = 11.5.sp,
                    color = colors.inkMuted,
                    lineHeight = 16.sp
                )
            }
        },
        text = {
            if (history.isEmpty()) {
                Text(
                    text = "No Word of the Day history recorded yet for $language.",
                    fontSize = 13.sp,
                    color = colors.inkMuted,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = history,
                        key = { "${it.utcDateKey}_${it.wordKey}_${it.shownAtMillis}" }
                    ) { item ->
                        Surface(
                            onClick = { onOpenHistoryItem(item) },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = colors.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(0.7.dp, colors.borderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = RoundedCornerShape(5.dp), color = colors.tealLight) {
                                        Text(
                                            text = "${item.utcDateKey} UTC",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.tealDark,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (item.levelCode.isNotBlank()) {
                                        val lvl = VocabularyLevel.fromCode(item.levelCode)
                                            .takeUnless { it == VocabularyLevel.MIXED }
                                            ?: VocabularyLevel.INTERMEDIATE
                                        Surface(shape = RoundedCornerShape(5.dp), color = colors.badgeWarningBg) {
                                            Text(
                                                text = lvl.compactBadgeForLanguage(language, item.customLevelLabel),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.badgeWarningText,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (item.partOfSpeech.isNotBlank()) {
                                        Text(
                                            text = item.partOfSpeech,
                                            fontSize = 10.5.sp,
                                            color = colors.inkMuted,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                Text(
                                    text = item.word,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.inkBold
                                )
                                if (item.meaning.isNotBlank()) {
                                    Text(
                                        text = item.meaning,
                                        fontSize = 12.sp,
                                        color = colors.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 16.sp
                                    )
                                }
                                if (item.translation.isNotBlank()) {
                                    Text(
                                        text = item.translation,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.tealDark
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(tokens.controlRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.teal,
                    contentColor = com.example.ui.theme.contrastOn(colors.teal)
                ),
                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
            ) {
                Text("Close")
            }
        }
    )
}
