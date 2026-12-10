package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FlashcardSrsStatus
import com.example.model.VocabMeaningDisplayMode
import com.example.model.VocabularyEntry
import com.example.model.VocabularyLanguageVariants
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.util.VocabularyTtsSpeaker

/**
 * Compact, scannable dictionary-style row card.
 * By default (`showPreviewsInList = false`), renders a clean headword + audio + chevron row
 * for fast scanning; toggling "Show meanings & badges in list" reveals
 * POS/Level/SRS pills, bookmark button, and the resolved meaning preview.
 * Tapping opens the dedicated VocabularyWordDetailScreen for full lexical details.
 *
 * [DEPRECATED 2026-12-04] Reason: Replaced inline expandable word block in list views with scannable dictionary list row + dedicated Word Detail page. Restore if: inline list expansion is desired.
 * [DEPRECATED 2026-12-05] Reason: Made POS/Level/SRS badge strip, bookmark star, and meaning line opt-in via showPreviewsInList so default word lists stay crisp and clean. Restore if: always-on list previews are desired.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VocabularyWordRowCard(
    entry: VocabularyEntry,
    srsStatus: FlashcardSrsStatus,
    sourceDeckTitle: String? = null,
    speakLanguage: String = "English",
    preferredEnglishVariant: String = VocabularyLanguageVariants.DEFAULT_ENGLISH_VARIANT,
    meaningDisplayMode: VocabMeaningDisplayMode = VocabMeaningDisplayMode.TARGET_MEANING,
    showPreviewsInList: Boolean = false,
    ttsSpeaker: VocabularyTtsSpeaker,
    hideMeanings: Boolean,
    colors: ExamColorPalette,
    onOpenWordDetail: () -> Unit,
    onToggleBookmark: () -> Unit,
    onSpeakWord: (() -> Unit)? = null
) {
    val tokens = ExamTheme.tokens
    val (statusBg, statusFg) = when (srsStatus) {
        FlashcardSrsStatus.NEW -> colors.tealLight to colors.tealDark
        // [DEPRECATED 2026-12-01] Reason: Replaced amber-on-amberLight with higher-contrast badgeWarningText on badgeWarningBg. Restore if: theme token mapping reverts.
        FlashcardSrsStatus.DUE -> colors.badgeWarningBg to colors.badgeWarningText
        FlashcardSrsStatus.LEARNING -> colors.surfaceVariant to colors.inkBold
        FlashcardSrsStatus.MASTERED -> colors.greenLight to colors.green
    }
    val resolvedMeaning = entry.resolveDisplayMeaning(meaningDisplayMode)
    val compactVariantBadge = entry.languageVariant
        .trim()
        .takeIf { it.isNotBlank() && !it.equals("Neutral", ignoreCase = true) }

    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(tokens.cardBorderWidth.coerceAtLeast(0.7.dp), colors.border),
        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenWordDetail() }
            .testTag("vocab_word_card_${entry.normalizedWordKey()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = tokens.cardPaddingHorizontal,
                    vertical = if (showPreviewsInList) 11.dp else 8.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (showPreviewsInList) 4.dp else 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!showPreviewsInList && compactVariantBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = colors.surfaceVariant,
                            border = BorderStroke(0.6.dp, colors.borderLight)
                        ) {
                            Text(
                                text = compactVariantBadge,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkMuted,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                    Text(
                        text = entry.word,
                        fontSize = 16.sp,
                        fontWeight = if (showPreviewsInList) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = colors.inkBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (showPreviewsInList && entry.pronunciation.isNotBlank()) {
                        Text(
                            text = entry.pronunciation,
                            fontSize = 11.5.sp,
                            color = colors.teal,
                            fontStyle = FontStyle.Italic,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (showPreviewsInList) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (entry.partOfSpeech.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(5.dp), color = colors.surfaceVariant) {
                                Text(
                                    text = entry.partOfSpeech,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                )
                            }
                        }
                        Surface(shape = RoundedCornerShape(5.dp), color = colors.tealLight) {
                            Text(
                                text = entry.effectiveLevelBadge(speakLanguage),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.tealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                            )
                        }
                        Surface(shape = RoundedCornerShape(5.dp), color = statusBg) {
                            Text(
                                text = srsStatus.label,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                            )
                        }
                        if (!sourceDeckTitle.isNullOrBlank()) {
                            Surface(shape = RoundedCornerShape(5.dp), color = colors.surfaceVariant.copy(alpha = 0.7f)) {
                                Text(
                                    text = sourceDeckTitle,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .widthIn(max = 160.dp)
                                        .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                )
                            }
                        }
                    }

                    if (hideMeanings) {
                        Text(
                            text = "Tap to open entry & reveal meaning…",
                            fontSize = 12.sp,
                            color = colors.badgeWarningText,
                            fontStyle = FontStyle.Italic,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (resolvedMeaning.isNotBlank()) {
                        Text(
                            text = resolvedMeaning,
                            fontSize = 12.5.sp,
                            color = colors.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (hideMeanings) {
                    Text(
                        text = "Recall • Tap to reveal",
                        fontSize = 11.sp,
                        color = colors.badgeWarningText,
                        fontStyle = FontStyle.Italic,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        onSpeakWord?.invoke()
                        ttsSpeaker.speak(
                            text = entry.word,
                            language = speakLanguage,
                            preferredEnglishVariant = preferredEnglishVariant,
                            utteranceKey = "word_${entry.id}"
                        )
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Pronounce ${entry.word}",
                        tint = colors.teal,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (showPreviewsInList) {
                    IconButton(onClick = onToggleBookmark, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = if (entry.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark word",
                            tint = if (entry.isBookmarked) colors.amber else colors.inkMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open ${entry.word} detail",
                    tint = colors.inkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun VocabFilterChip(
    label: String,
    selected: Boolean,
    colors: ExamColorPalette,
    isAccentAmber: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        selected && isAccentAmber -> colors.badgeWarningBg
        selected -> colors.tealLight
        else -> colors.surface
    }
    val fg = when {
        selected && isAccentAmber -> colors.badgeWarningText
        selected -> colors.tealDark
        else -> colors.inkBold
    }
    val borderColor = when {
        selected && isAccentAmber -> colors.amber
        selected -> colors.teal
        else -> colors.border
    }
    // [DEPRECATED 2026-12-01] Reason: 44.dp chip height fell 4.dp below Material 48.dp touch target standard. Upgraded to 48.dp min height. Restore if: 44.dp compact chip height is desired.
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.1.dp else 0.7.dp, borderColor),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
