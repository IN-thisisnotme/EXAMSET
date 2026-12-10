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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Tag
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
import com.example.model.FlashcardSrsState
import com.example.model.FlashcardSrsStatus
import com.example.model.SrsRating
import com.example.model.VocabularyEntry
import com.example.model.VocabularyLanguageVariants
import com.example.ui.theme.ExamTheme
import com.example.util.SpacedRepetitionEngine
import com.example.util.TrustedTimeManager
import com.example.util.VocabularyTtsSpeaker
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VocabularyWordDetailScreen(
    entry: VocabularyEntry,
    sourceTitle: String,
    language: String,
    srsState: FlashcardSrsState?,
    srsStatus: FlashcardSrsStatus,
    assignedFolders: List<Pair<String, String>>,
    preferredEnglishVariant: String,
    ttsSpeaker: VocabularyTtsSpeaker,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDeleteEntry: () -> Unit,
    onRateEntry: ((SrsRating) -> Unit)? = null,
    onOpenFolder: ((folderId: String) -> Unit)? = null,
    onUnlinkFolder: ((folderId: String) -> Unit)? = null,
    onTapTag: ((tag: String) -> Unit)? = null,
    onRemoveTag: ((tag: String) -> Unit)? = null
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val nowMillis = TrustedTimeManager.getTrustedTimeMillis()
    val scrollState = rememberScrollState()

    var showDeleteConfirm by remember(entry.id) { mutableStateOf(false) }
    var pendingUnlinkFolder by remember(entry.id) { mutableStateOf<Pair<String, String>?>(null) }
    var pendingRemoveTag by remember(entry.id) { mutableStateOf<String?>(null) }
    var lastRatedFeedback by remember(entry.id) { mutableStateOf<String?>(null) }

    val entryTags = remember(entry.glossaryDetails) { entry.glossaryDetails.vocabTags() }
    val intervalPreviews = remember(srsState, nowMillis) {
        SpacedRepetitionEngine.previewNextIntervalLabels(srsState, nowMillis)
    }

    val (statusBg, statusFg) = when (srsStatus) {
        FlashcardSrsStatus.NEW -> colors.tealLight to colors.tealDark
        FlashcardSrsStatus.DUE -> colors.badgeWarningBg to colors.badgeWarningText
        FlashcardSrsStatus.LEARNING -> colors.surfaceVariant to colors.inkBold
        FlashcardSrsStatus.MASTERED -> colors.greenLight to colors.green
    }

    val originVariantBadge = remember(entry.languageVariant, language, preferredEnglishVariant) {
        val raw = entry.languageVariant.trim()
        when {
            raw.isNotBlank() -> VocabularyLanguageVariants.shortBadge(raw)
            VocabularyLanguageVariants.isEnglish(language) -> VocabularyLanguageVariants.shortBadge(preferredEnglishVariant)
            else -> ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("vocab_word_detail_screen")
    ) {
        // Dictionary Header Bar
        Surface(color = colors.surface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vocab_word_detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.inkBold
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sourceTitle.ifBlank { language },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$language • ${entry.effectiveLevelBadge(language)} • ${srsStatus.label}",
                        fontSize = 11.sp,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vocab_word_detail_bookmark_button")
                ) {
                    Icon(
                        imageVector = if (entry.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = if (entry.isBookmarked) "Remove bookmark" else "Bookmark word",
                        tint = if (entry.isBookmarked) colors.amber else colors.inkMuted
                    )
                }

                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vocab_word_detail_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove word",
                        tint = colors.red
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingMd)
            ) {
                // 1. Hero Headword + Pronunciation + Metadata Pills
                Card(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                    border = tokens.cardBorderStroke(colors, highlighted = true, highlightColor = colors.teal.copy(alpha = 0.4f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(tokens.cardPaddingHorizontal, tokens.cardPaddingVertical),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = entry.word,
                                    fontSize = 27.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.inkBold,
                                    lineHeight = 32.sp
                                )

                                if (entry.pronunciation.isNotBlank() || originVariantBadge.isNotBlank()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (originVariantBadge.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(tokens.pillRadius),
                                                color = colors.amberLight
                                            ) {
                                                Text(
                                                    text = originVariantBadge,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = colors.amber,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (entry.pronunciation.isNotBlank()) {
                                            Text(
                                                text = entry.pronunciation,
                                                fontSize = 14.5.sp,
                                                color = colors.teal,
                                                fontStyle = FontStyle.Italic
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Surface(
                                onClick = {
                                    ttsSpeaker.speak(
                                        text = entry.word,
                                        language = entry.language.ifBlank { language },
                                        preferredEnglishVariant = preferredEnglishVariant,
                                        utteranceKey = "detail_${entry.id}"
                                    )
                                },
                                shape = CircleShape,
                                color = colors.tealLight,
                                border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .size(52.dp)
                                    .testTag("vocab_word_detail_speak_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Pronounce ${entry.word}",
                                        tint = colors.tealDark,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (entry.partOfSpeech.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(tokens.pillRadius),
                                    color = colors.surfaceVariant,
                                    border = BorderStroke(0.6.dp, colors.border)
                                ) {
                                    Text(
                                        text = entry.partOfSpeech,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(tokens.pillRadius),
                                color = colors.tealLight
                            ) {
                                Text(
                                    text = entry.effectiveLevelBadge(language),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.tealDark,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(tokens.pillRadius),
                                color = statusBg
                            ) {
                                Text(
                                    text = srsStatus.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = statusFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (entry.glossaryDetails.categoryLabel.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(tokens.pillRadius),
                                    color = colors.blueLight
                                ) {
                                    Text(
                                        text = entry.glossaryDetails.categoryLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Definition & Bridge Translation Card
                Card(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                    border = tokens.cardBorderStroke(colors),
                    elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(tokens.cardPaddingHorizontal, tokens.cardPaddingVertical),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "DEFINITION",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkMuted,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = entry.meaning.ifBlank { "No definition recorded yet." },
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.inkBold,
                            lineHeight = if (tokens.distractionFreeReading) 25.sp else 22.5.sp
                        )

                        if (entry.translation.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = colors.tealLight.copy(alpha = 0.5f),
                                border = BorderStroke(0.7.dp, colors.teal.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = entry.translationLanguage.trim().ifBlank { "Bridge Translation" }.uppercase(Locale.ROOT),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.tealDark,
                                        letterSpacing = 0.6.sp
                                    )
                                    Text(
                                        text = entry.translation,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.tealDark,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Contextual Examples
                if (entry.examples.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                        border = tokens.cardBorderStroke(colors),
                        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(tokens.cardPaddingHorizontal, tokens.cardPaddingVertical),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "CONTEXTUAL EXAMPLES (${entry.examples.size})",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.inkMuted,
                                letterSpacing = 0.8.sp
                            )
                            entry.examples.forEachIndexed { idx, ex ->
                                Surface(
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    color = colors.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(0.6.dp, colors.borderLight),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 11.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = ex.context.uppercase(Locale.ROOT),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.teal,
                                                letterSpacing = 0.5.sp
                                            )
                                            Text(
                                                text = ex.sentence,
                                                fontSize = 13.5.sp,
                                                color = colors.inkBold,
                                                lineHeight = if (tokens.distractionFreeReading) 22.sp else 19.5.sp
                                            )
                                            if (ex.translation.isNotBlank()) {
                                                Text(
                                                    text = ex.translation,
                                                    fontSize = 12.sp,
                                                    color = colors.inkMuted,
                                                    fontStyle = FontStyle.Italic,
                                                    lineHeight = 17.sp
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                ttsSpeaker.speak(
                                                    text = ex.sentence,
                                                    language = entry.language.ifBlank { language },
                                                    preferredEnglishVariant = preferredEnglishVariant,
                                                    utteranceKey = "detail_ex_${entry.id}_$idx"
                                                )
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Listen to example ${idx + 1}",
                                                tint = colors.teal,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Lexical Network & Usage Note
                if (entry.synonyms.isNotEmpty() || entry.antonyms.isNotEmpty() || entry.collocations.isNotEmpty() || entry.usageNote.isNotBlank()) {
                    Card(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                        border = tokens.cardBorderStroke(colors),
                        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(tokens.cardPaddingHorizontal, tokens.cardPaddingVertical),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "LEXICAL NETWORK & USAGE",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.inkMuted,
                                letterSpacing = 0.8.sp
                            )

                            if (entry.synonyms.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("Synonyms", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        entry.synonyms.forEach { syn ->
                                            Surface(shape = RoundedCornerShape(tokens.pillRadius), color = colors.tealLight.copy(alpha = 0.65f)) {
                                                Text(
                                                    text = "≈ $syn",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.tealDark,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (entry.antonyms.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("Antonyms", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        entry.antonyms.forEach { ant ->
                                            Surface(shape = RoundedCornerShape(tokens.pillRadius), color = colors.redLight) {
                                                Text(
                                                    text = "≠ $ant",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.red,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (entry.collocations.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("Collocations", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        entry.collocations.forEach { col ->
                                            Surface(
                                                shape = RoundedCornerShape(tokens.pillRadius),
                                                color = colors.surfaceVariant,
                                                border = BorderStroke(0.6.dp, colors.borderLight)
                                            ) {
                                                Text(
                                                    text = "• $col",
                                                    fontSize = 12.sp,
                                                    color = colors.inkBold,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (entry.usageNote.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    color = colors.amberLight.copy(alpha = 0.55f),
                                    border = BorderStroke(0.7.dp, colors.amber.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "USAGE NOTE",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colors.badgeWarningText,
                                            letterSpacing = 0.6.sp
                                        )
                                        Text(
                                            text = entry.usageNote,
                                            fontSize = 12.5.sp,
                                            color = colors.inkBold,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Topic Folders & #Tags
                if (assignedFolders.isNotEmpty() || entryTags.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                        border = tokens.cardBorderStroke(colors),
                        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(tokens.cardPaddingHorizontal, tokens.cardPaddingVertical),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "TOPICS & TAGS",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.inkMuted,
                                letterSpacing = 0.8.sp
                            )

                            if (assignedFolders.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    assignedFolders.forEach { (fId, breadcrumb) ->
                                        Surface(
                                            onClick = { onOpenFolder?.invoke(fId) },
                                            enabled = onOpenFolder != null,
                                            shape = RoundedCornerShape(tokens.pillRadius),
                                            color = colors.surfaceVariant.copy(alpha = 0.75f),
                                            border = BorderStroke(0.7.dp, colors.borderLight),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Folder,
                                                    contentDescription = null,
                                                    tint = colors.tealDark,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = breadcrumb,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.inkBold,
                                                    maxLines = 1
                                                )
                                                if (onUnlinkFolder != null) {
                                                    IconButton(
                                                        onClick = { pendingUnlinkFolder = fId to breadcrumb },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Unlink from $breadcrumb",
                                                            tint = colors.inkMuted,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (entryTags.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    entryTags.forEach { tag ->
                                        // [DEPRECATED 2026-12-05] Reason: #Tag pills on Word Detail are display-only; tapping no longer opens tag-filtered collection. Restore if: clickable tag filtering returns.
                                        Surface(
                                            shape = RoundedCornerShape(tokens.pillRadius),
                                            color = colors.blueLight,
                                            border = BorderStroke(0.7.dp, colors.teal.copy(alpha = 0.4f)),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Tag,
                                                    contentDescription = null,
                                                    tint = colors.tealDark,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = tag,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.tealDark,
                                                    maxLines = 1
                                                )
                                                if (onRemoveTag != null) {
                                                    IconButton(
                                                        onClick = { pendingRemoveTag = tag },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Remove #$tag tag",
                                                            tint = colors.inkMuted,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Quick Active Recall Bar (SM-2)
                if (onRateEntry != null) {
                    Card(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                        border = tokens.cardBorderStroke(colors),
                        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(tokens.cardPaddingHorizontal, tokens.cardPaddingVertical),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Psychology,
                                    contentDescription = null,
                                    tint = colors.teal,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "QUICK ACTIVE RECALL (SM-2)",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.inkMuted,
                                    letterSpacing = 0.8.sp
                                )
                            }

                            if (lastRatedFeedback != null) {
                                Text(
                                    text = lastRatedFeedback!!,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.tealDark
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SrsRating.entries.forEach { rating ->
                                    val (btnBg, btnFg) = when (rating) {
                                        SrsRating.AGAIN -> colors.badgeDangerBg to colors.badgeDangerText
                                        SrsRating.HARD -> colors.badgeWarningBg to colors.badgeWarningText
                                        SrsRating.GOOD -> colors.tealLight to colors.tealDark
                                        SrsRating.EASY -> colors.greenLight to colors.green
                                    }
                                    val nextLabel = intervalPreviews[rating].orEmpty()
                                    Surface(
                                        onClick = {
                                            onRateEntry(rating)
                                            lastRatedFeedback = "Rated ${rating.label} • Next interval: $nextLabel"
                                        },
                                        shape = RoundedCornerShape(tokens.controlRadius),
                                        color = btnBg,
                                        border = BorderStroke(0.8.dp, btnFg.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .widthIn(min = 78.dp)
                                            .heightIn(min = 48.dp)
                                            .testTag("vocab_word_detail_rate_${rating.name.lowercase(Locale.ROOT)}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                text = rating.label,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = btnFg,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = nextLabel,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = btnFg.copy(alpha = 0.85f),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp)
                .testTag("vocab_detail_delete_dialog"),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Remove \"${entry.word}\"?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    "\"${entry.word}\" and its spaced repetition history will be permanently removed from \"${sourceTitle.ifBlank { language }}\".",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteEntry()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.badgeDangerBg,
                        contentColor = colors.badgeDangerText
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Remove", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel", color = colors.inkMuted) }
            }
        )
    }

    pendingUnlinkFolder?.let { (folderId, folderName) ->
        AlertDialog(
            onDismissRequest = { pendingUnlinkFolder = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Unlink \"${entry.word}\"?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    "Remove \"${entry.word}\" from topic folder \"$folderName\"? The word and its SM-2 review history stay safe in its proficiency deck.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUnlinkFolder?.invoke(folderId)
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

    pendingRemoveTag?.let { tag ->
        AlertDialog(
            onDismissRequest = { pendingRemoveTag = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Remove Tag \"#$tag\"?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    "Remove the #$tag tag from \"${entry.word}\"? The word and its topic folders remain untouched.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveTag?.invoke(tag)
                        pendingRemoveTag = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.badgeDangerBg,
                        contentColor = colors.badgeDangerText
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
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
