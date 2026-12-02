package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FlashcardSrsStatus
import com.example.model.VocabularyEntry
import com.example.model.VocabularyLanguageVariants
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.util.VocabularyTtsSpeaker
import java.util.Locale

@Composable
internal fun VocabularyWordExpandableCard(
    entry: VocabularyEntry,
    srsStatus: FlashcardSrsStatus,
    sourceDeckTitle: String? = null,
    assignedFolders: List<Pair<String, String>> = emptyList(),
    activeCustomFolderId: String? = null,
    speakLanguage: String = "English",
    preferredEnglishVariant: String = VocabularyLanguageVariants.DEFAULT_ENGLISH_VARIANT,
    ttsSpeaker: VocabularyTtsSpeaker,
    hideMeanings: Boolean,
    isExpanded: Boolean,
    colors: ExamColorPalette,
    onToggleExpand: () -> Unit,
    onToggleBookmark: () -> Unit,
    onUnlinkFolder: ((folderId: String) -> Unit)? = null,
    onTapTag: ((tag: String) -> Unit)? = null,
    onRemoveTag: ((tag: String) -> Unit)? = null,
    onDelete: () -> Unit
) {
    val tokens = ExamTheme.tokens
    val entryTags = remember(entry.glossaryDetails) { entry.glossaryDetails.vocabTags() }
    val (statusBg, statusFg) = when (srsStatus) {
        FlashcardSrsStatus.NEW -> colors.tealLight to colors.tealDark
        // [DEPRECATED 2026-12-01] Reason: Replaced amber-on-amberLight with higher-contrast badgeWarningText on badgeWarningBg. Restore if: theme token mapping reverts.
        FlashcardSrsStatus.DUE -> colors.badgeWarningBg to colors.badgeWarningText
        FlashcardSrsStatus.LEARNING -> colors.surfaceVariant to colors.inkBold
        FlashcardSrsStatus.MASTERED -> colors.greenLight to colors.green
    }

    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(if (isExpanded) 1.dp else tokens.cardBorderWidth.coerceAtLeast(0.7.dp), if (isExpanded) colors.teal.copy(alpha = 0.5f) else colors.border),
        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleExpand() }
            .testTag("vocab_word_card_${entry.normalizedWordKey()}")
    ) {
        Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical), verticalArrangement = Arrangement.spacedBy(tokens.spacingXs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = entry.word,
                            fontSize = 15.5.sp,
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
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (entry.glossaryDetails.categoryLabel.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(5.dp), color = colors.tealLight.copy(alpha = 0.75f)) {
                                Text(
                                    text = entry.glossaryDetails.categoryLabel,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.tealDark,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Surface(shape = RoundedCornerShape(5.dp), color = statusBg) {
                            Text(
                                text = entry.effectiveLevelBadge(),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusFg,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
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
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .widthIn(max = 160.dp)
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    if (entry.pronunciation.isNotBlank()) {
                        Text(
                            text = entry.pronunciation,
                            fontSize = 11.5.sp,
                            color = colors.teal,
                            fontStyle = FontStyle.Italic
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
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
                    IconButton(onClick = onToggleBookmark, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = if (entry.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark word",
                            tint = if (entry.isBookmarked) colors.amber else colors.inkMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse word" else "Expand word",
                        tint = colors.inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (assignedFolders.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    assignedFolders.forEach { (fId, breadcrumb) ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(0.6.dp, colors.borderLight)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(12.dp))
                                Text(
                                    text = breadcrumb,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (onUnlinkFolder != null) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clickable { onUnlinkFolder(fId) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Unlink from $breadcrumb",
                                            tint = colors.inkMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (entryTags.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    entryTags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.blueLight,
                            border = BorderStroke(0.6.dp, colors.teal.copy(alpha = 0.35f)),
                            modifier = (if (onTapTag != null) {
                                Modifier.clickable { onTapTag(tag) }
                            } else Modifier).heightIn(min = 34.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "#$tag",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.tealDark,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (onRemoveTag != null) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clickable { onRemoveTag(tag) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove #$tag tag",
                                            tint = colors.inkMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (hideMeanings && !isExpanded) {
                Text(
                    text = "Tap to reveal meaning, translation & ${entry.examples.size} context example(s)…",
                    fontSize = 12.sp,
                    color = colors.badgeWarningText,
                    fontStyle = FontStyle.Italic
                )
            } else {
                Text(
                    text = entry.meaning,
                    fontSize = 13.sp,
                    color = colors.ink,
                    lineHeight = 18.sp,
                    maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.translation.isNotBlank()) {
                    Text(
                        text = entry.translation,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.tealDark
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = colors.borderLight)

                    if (entry.examples.isNotEmpty()) {
                        Text(
                            text = "CONTEXT EXAMPLES (${entry.examples.size})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkMuted,
                            letterSpacing = 0.5.sp
                        )
                        entry.examples.forEach { ex ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(0.6.dp, colors.borderLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(ex.context.uppercase(Locale.ROOT), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = colors.teal)
                                    Text(ex.sentence, fontSize = 12.5.sp, color = colors.inkBold, lineHeight = 18.sp)
                                    if (ex.translation.isNotBlank()) {
                                        Text(ex.translation, fontSize = 11.5.sp, color = colors.inkMuted, fontStyle = FontStyle.Italic)
                                    }
                                }
                            }
                        }
                    }

                    if (entry.synonyms.isNotEmpty() || entry.antonyms.isNotEmpty() || entry.collocations.isNotEmpty()) {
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
                            entry.collocations.forEach { col ->
                                Surface(shape = RoundedCornerShape(6.dp), color = colors.surfaceVariant) {
                                    Text("• $col", fontSize = 11.sp, color = colors.ink, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                }
                            }
                        }
                    }

                    if (entry.usageNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.amberLight.copy(alpha = 0.55f),
                            border = BorderStroke(0.6.dp, colors.amber.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Usage Note: ${entry.usageNote}",
                                fontSize = 11.5.sp,
                                color = colors.inkBold,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activeCustomFolderId != null && onUnlinkFolder != null) {
                            TextButton(
                                onClick = { onUnlinkFolder(activeCustomFolderId) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.LinkOff, contentDescription = null, tint = colors.amber, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Unlink from Folder", fontSize = 11.5.sp, color = colors.amber, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        TextButton(
                            onClick = onDelete,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = colors.red, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Remove Word", fontSize = 11.5.sp, color = colors.red, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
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
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
