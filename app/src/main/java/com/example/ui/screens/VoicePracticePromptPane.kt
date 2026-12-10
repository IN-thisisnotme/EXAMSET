package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FolderItem
import com.example.model.VoiceFolderPromptResult
import com.example.model.VoicePracticeMode
import com.example.model.VoicePromptItem
import com.example.model.VoiceSourceFilter
import com.example.ui.components.LatexText
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.MonospaceFontFamily
import com.example.util.FolderPathSuggestion
import com.example.util.SavedVoiceClip
import com.example.util.VoiceAudioPlayer

@Composable
internal fun VoiceFolderAndPromptPane(
    selectedFolderId: String,
    selectedFolderLabel: String,
    showFolderDropdown: Boolean,
    onShowFolderDropdownChange: (Boolean) -> Unit,
    onSelectFolderId: (String) -> Unit,
    folderSuggestions: List<FolderPathSuggestion>,
    folderIdByPath: Map<String, FolderItem>,
    sourceFilter: VoiceSourceFilter,
    onSelectSourceFilter: (VoiceSourceFilter) -> Unit,
    includeFormulas: Boolean,
    onToggleIncludeFormulas: () -> Unit,
    isBuildingPrompts: Boolean,
    folderResult: VoiceFolderPromptResult,
    orderedPrompts: List<VoicePromptItem>,
    safePromptIndex: Int,
    currentPrompt: VoicePromptItem?,
    practiceMode: VoicePracticeMode,
    readAloudScript: String,
    readAloudWordCount: Int,
    showDictateText: Boolean,
    onToggleDictateText: () -> Unit,
    showReadContextDrawer: Boolean,
    onToggleReadContextDrawer: () -> Unit,
    revealReference: Boolean,
    onToggleRevealReference: () -> Unit,
    currentStackClips: List<SavedVoiceClip>,
    selectedStackClipId: String?,
    audioPlayer: VoiceAudioPlayer,
    onPrevPrompt: () -> Unit,
    onShufflePrompts: () -> Unit,
    onNextPrompt: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    Column(verticalArrangement = Arrangement.spacedBy(tokens.spacingMd)) {
        // Folder & Filter Controls Card
        Card(
            shape = RoundedCornerShape(tokens.cardRadius),
            colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
            border = tokens.cardBorderStroke(colors),
            elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SUBJECT FOLDER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkMuted
                    )
                    Text(
                        text = when {
                            isBuildingPrompts -> stringResource(R.string.voice_prompts_loading_short)
                            folderResult.isTruncated -> "${orderedPrompts.size}+ prompts ready"
                            else -> "${orderedPrompts.size} prompts ready"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.tealDark,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = { onShowFolderDropdownChange(true) },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = colors.surfaceVariant,
                        border = BorderStroke(tokens.cardBorderWidth, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = tokens.minTouchTarget)
                            .testTag("voice_folder_picker_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = colors.teal,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = selectedFolderLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Default.ExpandMore,
                                contentDescription = "Choose Folder",
                                tint = colors.inkMuted
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showFolderDropdown,
                        onDismissRequest = { onShowFolderDropdownChange(false) },
                        modifier = Modifier.widthIn(min = 240.dp, max = 380.dp)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "All Subject Folders",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selectedFolderId == "all") FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                onSelectFolderId("all")
                                onShowFolderDropdownChange(false)
                            }
                        )
                        folderSuggestions.forEach { suggestion ->
                            val resolvedFolder = folderIdByPath[suggestion.fullPath]
                            if (resolvedFolder != null) {
                                val indentPrefix = "  ".repeat((suggestion.depth - 1).coerceAtLeast(0))
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = "$indentPrefix${suggestion.leafName}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (selectedFolderId == resolvedFolder.id) FontWeight.Bold else FontWeight.Normal
                                            )
                                            Text(
                                                text = "${suggestion.levelLabel} • ${suggestion.fullPath}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.inkMuted
                                            )
                                        }
                                    },
                                    onClick = {
                                        onSelectFolderId(resolvedFolder.id)
                                        onShowFolderDropdownChange(false)
                                    }
                                )
                            }
                        }
                    }
                }

                // Horizontally scrollable Source & Formula Filter Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VoiceSourceFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = sourceFilter == filter,
                            onClick = { onSelectSourceFilter(filter) },
                            label = {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.tealLight,
                                selectedLabelColor = colors.tealDark
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    FilterChip(
                        selected = includeFormulas,
                        onClick = onToggleIncludeFormulas,
                        label = {
                            Text(
                                text = "Formulas",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.amberLight,
                            selectedLabelColor = colors.inkBold
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("voice_include_formulas_chip")
                    )
                }

                if (folderResult.isTruncated && !isBuildingPrompts) {
                    Text(
                        text = stringResource(R.string.voice_prompts_truncated_notice, orderedPrompts.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted
                    )
                }
            }
        }

        // Active Prompt & Unambiguous "What to Read / Speak" Card
        if (isBuildingPrompts) {
            Card(
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                border = tokens.cardBorderStroke(colors),
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_prompts_loading_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = colors.teal,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = stringResource(R.string.voice_prompts_loading_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.voice_prompts_loading_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else if (currentPrompt == null) {
            Card(
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                border = tokens.cardBorderStroke(colors),
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.RecordVoiceOver,
                        contentDescription = null,
                        tint = colors.teal,
                        modifier = Modifier.size(38.dp)
                    )
                    Text(
                        text = "No spoken prompts in this folder yet",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Add Study Notes or Exam MCQs to this folder (or choose All Subject Folders) to practice reading and speaking aloud.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                border = tokens.cardBorderStroke(colors, highlighted = true),
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_prompt_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
                    verticalArrangement = Arrangement.spacedBy(tokens.spacingMd)
                ) {
                    // Horizontally scrollable prompt metadata strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = RoundedCornerShape(8.dp), color = colors.tealLight) {
                            Text(
                                text = "ITEM ${safePromptIndex + 1} / ${orderedPrompts.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonospaceFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.tealDark,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.surfaceVariant
                        ) {
                            Text(
                                text = currentPrompt.sourceLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (currentPrompt.language.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.navyBanner
                            ) {
                                Text(
                                    text = currentPrompt.language,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.navyBannerText,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if ((practiceMode == VoicePracticeMode.DICTATE_COMPARE || practiceMode == VoicePracticeMode.READ_ALOUD) &&
                            readAloudWordCount > 0
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.amberLight
                            ) {
                                Text(
                                    text = "$readAloudWordCount words",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonospaceFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.amber,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Topic Title
                    Text(
                        text = currentPrompt.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )

                    when (practiceMode) {
                        VoicePracticeMode.DICTATE_COMPARE -> {
                            // Dedicated On-Screen Text + Playback Sync Follow-Along Card
                            val activePlaybackClip = currentStackClips.firstOrNull {
                                it.id == audioPlayer.activeClipId || it.filePath == audioPlayer.activeFilePath
                            }
                            val isPlaybackActive = audioPlayer.isPlaying ||
                                audioPlayer.isWaitingBetweenTakes ||
                                audioPlayer.isSequenceMode

                            Surface(
                                shape = RoundedCornerShape(tokens.cardRadius),
                                color = colors.surfaceElevated,
                                border = tokens.cardBorderStroke(colors, highlighted = isPlaybackActive),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_dictate_text_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = colors.navyBanner
                                        ) {
                                            Text(
                                                text = "ON-SCREEN DICTATION TEXT",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colors.navyBannerText,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Surface(
                                            onClick = onToggleDictateText,
                                            shape = RoundedCornerShape(6.dp),
                                            color = colors.surfaceVariant,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("voice_dictate_toggle_text_btn")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (showDictateText) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                    contentDescription = null,
                                                    tint = colors.tealDark,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = if (showDictateText) "Hide Text" else "Show Text",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.tealDark,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }

                                    // Synchronized playback follow-along ribbon right over the text
                                    AnimatedVisibility(visible = isPlaybackActive) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = colors.tealLight,
                                            border = BorderStroke(0.9.dp, colors.teal.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("voice_dictate_playback_sync_banner")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .horizontalScroll(rememberScrollState()),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.GraphicEq,
                                                        contentDescription = null,
                                                        tint = colors.tealDark,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    val label = when {
                                                        audioPlayer.isWaitingBetweenTakes -> "Pause before next take…"
                                                        activePlaybackClip != null ->
                                                            "Follow along • v${activePlaybackClip.takeNumber} (${formatDurationMs(audioPlayer.currentPositionMs)} / ${formatDurationMs(audioPlayer.totalDurationMs)})"
                                                        else -> "Playing take…"
                                                    }
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontFamily = MonospaceFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.tealDark,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }

                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    IconButton(
                                                        onClick = {
                                                            if (audioPlayer.isSequenceMode) {
                                                                audioPlayer.toggleSequencePlayPause(currentStackClips, selectedStackClipId)
                                                            } else if (activePlaybackClip != null) {
                                                                audioPlayer.playClip(activePlaybackClip)
                                                            }
                                                        },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (audioPlayer.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                            contentDescription = if (audioPlayer.isPlaying) "Pause" else "Resume",
                                                            tint = colors.tealDark
                                                        )
                                                    }
                                                    if (audioPlayer.isSequenceMode && currentStackClips.size > 1) {
                                                        IconButton(
                                                            onClick = { audioPlayer.skipToNextInSequence() },
                                                            modifier = Modifier.size(48.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.SkipNext,
                                                                contentDescription = "Next Take",
                                                                tint = colors.tealDark
                                                            )
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = { audioPlayer.stopAndRelease() },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Stop,
                                                            contentDescription = "Stop Playback",
                                                            tint = colors.inkBold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    AnimatedVisibility(visible = showDictateText) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            HorizontalDivider(color = colors.borderLight)
                                            val scriptLines = remember(readAloudScript) {
                                                readAloudScript.lines().filter { it.isNotBlank() }
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                scriptLines.forEach { line ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .padding(top = 8.dp)
                                                                .size(6.dp)
                                                                .clip(CircleShape)
                                                                .background(colors.teal)
                                                        )
                                                        Box(modifier = Modifier.weight(1f)) {
                                                            LatexText(
                                                                text = line,
                                                                fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                                                                fontWeight = FontWeight.Medium,
                                                                color = colors.inkBold,
                                                                isBold = false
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

                        VoicePracticeMode.READ_ALOUD -> {
                            // Crystal-clear Teleprompter / Script Box matching graded text 1-to-1
                            Surface(
                                shape = RoundedCornerShape(tokens.cardRadius),
                                color = colors.tealLight.copy(alpha = if (colors.isDark) 0.24f else 0.52f),
                                border = tokens.cardBorderStroke(colors, highlighted = true),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_read_aloud_script_box")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = colors.teal
                                        ) {
                                            Text(
                                                text = "READ THESE EXACT LINES ALOUD",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colors.primaryButtonText,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = "Checked 1-to-1 word-for-word",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.tealDark,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    HorizontalDivider(color = colors.teal.copy(alpha = 0.2f))

                                    val scriptLines = remember(readAloudScript) {
                                        readAloudScript.lines().filter { it.isNotBlank() }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        scriptLines.forEach { line ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(top = 8.dp)
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.teal)
                                                )
                                                Box(modifier = Modifier.weight(1f)) {
                                                    LatexText(
                                                        text = line,
                                                        fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                                                        fontWeight = FontWeight.Medium,
                                                        color = colors.inkBold,
                                                        isBold = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Optional collapsible context (question stem / MCQ options) kept separate so users never read unscored lines by mistake
                            val hasDistinctContext = currentPrompt.promptQuestion.isNotBlank() &&
                                currentPrompt.promptQuestion.trim() != readAloudScript.trim()
                            if (hasDistinctContext || currentPrompt.optionExpressions.isNotEmpty()) {
                                Surface(
                                    onClick = onToggleReadContextDrawer,
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.surfaceVariant,
                                    border = BorderStroke(0.8.dp, colors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Question Context & Choices (not read aloud)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.inkMuted,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier
                                                .weight(1f)
                                                .horizontalScroll(rememberScrollState())
                                        )
                                        Icon(
                                            imageVector = if (showReadContextDrawer) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = "Toggle context",
                                            tint = colors.inkMuted
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = showReadContextDrawer) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (hasDistinctContext) {
                                            LatexText(
                                                text = currentPrompt.promptQuestion,
                                                fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                                                color = colors.inkMuted
                                            )
                                        }
                                        VoicePromptFormulaAndOptionsBlock(
                                            prompt = currentPrompt,
                                            showFormulas = false,
                                            showOptions = true
                                        )
                                    }
                                }
                            }
                        }

                        VoicePracticeMode.EXPLAIN_FROM_MEMORY -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.surfaceVariant,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = colors.navyBanner
                                        ) {
                                            Text(
                                                text = "ANSWER FROM MEMORY",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colors.navyBannerText,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = "Speak in your own words",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkMuted,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    LatexText(
                                        text = currentPrompt.promptQuestion,
                                        fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkBold,
                                        isBold = true
                                    )
                                }
                            }

                            VoicePromptFormulaAndOptionsBlock(
                                prompt = currentPrompt,
                                showFormulas = false,
                                showOptions = true
                            )

                            Surface(
                                onClick = onToggleRevealReference,
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceVariant,
                                border = BorderStroke(0.8.dp, colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (revealReference) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = colors.teal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (revealReference) "Hide Reference Answer" else "Peek Reference Answer",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            AnimatedVisibility(visible = revealReference) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VoicePromptFormulaAndOptionsBlock(
                                        prompt = currentPrompt,
                                        showFormulas = true,
                                        showOptions = false
                                    )
                                    LatexText(
                                        text = readAloudScript,
                                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                                        color = colors.ink
                                    )
                                }
                            }
                        }

                        VoicePracticeMode.FREE_SUBJECT_SPEAK -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.surfaceVariant,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = colors.tealDark
                                        ) {
                                            Text(
                                                text = "FREE SPEAK TOPIC",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colors.primaryButtonText,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = "Pace & subject keywords tracked",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkMuted,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    LatexText(
                                        text = currentPrompt.promptQuestion,
                                        fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkBold,
                                        isBold = true
                                    )
                                }
                            }
                        }
                    }

                    // Horizontally Scrollable Prompt Navigation Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onPrevPrompt,
                            enabled = safePromptIndex > 0,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Prev", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                        }

                        OutlinedButton(
                            onClick = onShufflePrompts,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Shuffle, contentDescription = "Shuffle Prompts", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Shuffle", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                        }

                        OutlinedButton(
                            onClick = onNextPrompt,
                            enabled = safePromptIndex < orderedPrompts.lastIndex,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Next", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun VoicePromptFormulaAndOptionsBlock(
    prompt: VoicePromptItem,
    showFormulas: Boolean = true,
    showOptions: Boolean = true
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val displayFormulas = showFormulas && prompt.formulaExpressions.isNotEmpty()
    val displayOptions = showOptions && prompt.optionExpressions.isNotEmpty()
    if (!displayFormulas && !displayOptions) return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
    ) {
        if (displayFormulas) {
            Surface(
                shape = RoundedCornerShape(tokens.controlRadius),
                color = colors.amberLight.copy(alpha = if (colors.isDark) 0.22f else 0.55f),
                border = BorderStroke(tokens.cardBorderWidth, colors.amber.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_formula_box")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "FORMULAS & EXPRESSIONS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.amber
                    )
                    prompt.formulaExpressions.forEach { expr ->
                        LatexText(
                            text = expr,
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                            color = colors.inkBold,
                            fontWeight = FontWeight.SemiBold,
                            isBold = true
                        )
                    }
                }
            }
        }

        if (displayOptions) {
            Surface(
                shape = RoundedCornerShape(tokens.controlRadius),
                color = colors.surfaceVariant,
                border = tokens.cardBorderStroke(colors),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_options_box")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "OPTIONS & EXPRESSIONS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkMuted
                    )
                    prompt.optionExpressions.forEach { opt ->
                        LatexText(
                            text = opt,
                            fontSize = MaterialTheme.typography.bodySmall.fontSize,
                            color = colors.ink
                        )
                    }
                }
            }
        }
    }
}
