package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
// [DEPRECATED 2026-12-01] Reason: Raw .statusBarsPadding()/.navigationBarsPadding() drops to 0dp on HyperOS overlays; use rememberStableSafeDrawingTopDp/BottomDp. Restore if: reverting to raw inset modifiers.
// import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
// import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.StudyNoteEntity
import com.example.ui.components.rememberStableSafeDrawingBottomDp
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.MonospaceFontFamily
import com.example.util.DictationConfig
import com.example.util.DictationElevationInterval
import com.example.util.DictationEngine
import com.example.util.DictationPlaybackPhase
import com.example.util.DictationPunctuationMode
import com.example.util.StudyNoteBlock
import com.example.util.rememberDictationTtsController
import kotlin.math.roundToInt

@Composable
fun NotebookDictationScreen(
    note: StudyNoteEntity,
    blocks: List<StudyNoteBlock>,
    preferredEnglishVariant: String = "US",
    onLogStudySeconds: (Long) -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val view = LocalView.current

    val formatRule = remember(note.formatRuleJson, note.collectionType) { note.parsedFormatRule() }
    val passages = remember(blocks) { DictationEngine.extractPassages(blocks) }

    val controller = rememberDictationTtsController(
        passages = passages,
        language = formatRule.language.ifBlank { "English" },
        preferredEnglishVariant = preferredEnglishVariant,
        onLogStudySeconds = onLogStudySeconds
    )

    var showProofreadText by remember { mutableStateOf(false) }

    // Keep device screen awake strictly while audio dictation is active
    DisposableEffect(view, controller.isPlaying) {
        view.keepScreenOn = controller.isPlaying
        onDispose {
            view.keepScreenOn = false
        }
    }

    BackHandler {
        controller.shutdown()
        onDismiss()
    }

    val currentPassage = controller.currentPassage
    val phrases = controller.phrases
    val currentPhrase = controller.currentPhrase
    val cfg = controller.config
    val isProofreadVisible = showProofreadText || controller.phase == DictationPlaybackPhase.COMPLETED

    val speechLanguages = remember(formatRule.language) {
        (listOf(formatRule.language.ifBlank { "English" }) +
            listOf("English", "Hindi", "French", "German", "Spanish", "Japanese", "Sanskrit"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    val stableTopInset = rememberStableSafeDrawingTopDp()
    val stableBottomInset = rememberStableSafeDrawingBottomDp()
    Surface(
        modifier = Modifier
            .fillMaxSize()
            // [DEPRECATED 2026-12-01] Reason: Raw .statusBarsPadding()/.navigationBarsPadding() drops to 0dp on HyperOS overlays; use stable decorView inset floor. Restore if: reverting to raw inset modifiers.
            // .statusBarsPadding()
            // .navigationBarsPadding()
            .padding(top = stableTopInset, bottom = stableBottomInset)
            .testTag("notebook_dictation_screen"),
        color = colors.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Surface(color = colors.surface, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            controller.shutdown()
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dictation_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Exit Dictation",
                            tint = colors.inkBold
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                            .padding(end = 6.dp)
                    ) {
                        Text(
                            text = "Notebook Dictation",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkBold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Leaf timer composable isolates 1-second ticks
                    DictationSessionTimerPill(
                        secondsProvider = { controller.sessionActiveSeconds },
                        isPlaying = controller.isPlaying
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        onClick = { showProofreadText = !showProofreadText },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = if (isProofreadVisible) colors.teal else colors.surfaceVariant,
                        border = BorderStroke(tokens.cardBorderWidth, if (isProofreadVisible) colors.teal else colors.border),
                        modifier = Modifier
                            .heightIn(min = tokens.minTouchTarget)
                            .testTag("dictation_proofread_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isProofreadVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle Proofread Text",
                                tint = if (isProofreadVisible) Color.White else colors.inkBold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isProofreadVisible) "Proofread" else "Concealed",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isProofreadVisible) Color.White else colors.inkBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (passages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.EditNote,
                            contentDescription = null,
                            tint = colors.teal,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "No Dictatable Passages Found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                        Text(
                            text = "Add Q&A blocks, multi-liner notes, or one-liners to this Knowledge Set to start notebook dictation practice.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Passage Navigation Card
                    if (passages.size > 1) {
                        Surface(
                            shape = RoundedCornerShape(tokens.cardRadius),
                            color = tokens.cardContainerColor(colors),
                            border = tokens.cardBorderStroke(colors),
                            shadowElevation = tokens.cardShadowElevation(colors),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = {
                                        controller.selectPassage(
                                            (controller.currentPassageIndex - 1).coerceAtLeast(0),
                                            autoStart = controller.isPlaying
                                        )
                                    },
                                    enabled = controller.currentPassageIndex > 0,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ChevronLeft,
                                        contentDescription = "Previous Card",
                                        tint = if (controller.currentPassageIndex > 0) colors.inkBold else colors.inkMuted
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "CARD ${controller.currentPassageIndex + 1} OF ${passages.size} • ${currentPassage?.badge.orEmpty()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonospaceFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.tealDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = currentPassage?.title.orEmpty(),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        controller.selectPassage(
                                            (controller.currentPassageIndex + 1).coerceAtMost(passages.lastIndex),
                                            autoStart = controller.isPlaying
                                        )
                                    },
                                    enabled = controller.currentPassageIndex < passages.lastIndex,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ChevronRight,
                                        contentDescription = "Next Card",
                                        tint = if (controller.currentPassageIndex < passages.lastIndex) colors.inkBold else colors.inkMuted
                                    )
                                }
                            }
                        }
                    }

                    // Active Paper-First Dictation Hero Stage
                    Card(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                        border = tokens.cardBorderStroke(colors, highlighted = controller.isPlaying),
                        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dictation_hero_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            colors.tealLight.copy(alpha = if (colors.isDark) 0.25f else 0.45f),
                                            tokens.cardContainerColor(colors)
                                        )
                                    )
                                )
                                .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
                            verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val phaseLabel = when (controller.phase) {
                                    DictationPlaybackPhase.IDLE -> "Ready — Pick up your pen"
                                    DictationPlaybackPhase.SPEAKING_PHRASE -> "Speaking Phrase..."
                                    DictationPlaybackPhase.WRITING_PAUSE -> {
                                        val remSec = (controller.writingPauseRemainingMs + 400L) / 1000L
                                        "Write in Notebook (${remSec}s pause)"
                                    }
                                    DictationPlaybackPhase.PAUSED -> "Paused"
                                    DictationPlaybackPhase.COMPLETED -> "Card Complete — Flip to Proofread"
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = when (controller.phase) {
                                            DictationPlaybackPhase.SPEAKING_PHRASE -> colors.teal
                                            DictationPlaybackPhase.WRITING_PAUSE -> colors.amber
                                            DictationPlaybackPhase.COMPLETED -> colors.green
                                            else -> colors.surfaceVariant
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = when (controller.phase) {
                                                    DictationPlaybackPhase.SPEAKING_PHRASE -> Icons.AutoMirrored.Filled.VolumeUp
                                                    DictationPlaybackPhase.WRITING_PAUSE -> Icons.Default.EditNote
                                                    else -> Icons.Default.GraphicEq
                                                },
                                                contentDescription = null,
                                                tint = if (controller.phase == DictationPlaybackPhase.IDLE || controller.phase == DictationPlaybackPhase.PAUSED) {
                                                    colors.inkBold
                                                } else Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = phaseLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (controller.phase == DictationPlaybackPhase.IDLE || controller.phase == DictationPlaybackPhase.PAUSED) {
                                                    colors.inkBold
                                                } else Color.White,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "Phrase ${(controller.currentPhraseIndex + 1).coerceAtMost(phrases.size.coerceAtLeast(1))}/${phrases.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = MonospaceFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            currentPassage?.promptQuestion?.takeIf { it.isNotBlank() }?.let { promptText ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(
                                            text = "PROMPT / TOPIC",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.tealDark
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        val basePromptStyle = MaterialTheme.typography.bodyLarge
                                        Text(
                                            text = promptText,
                                            style = if (tokens.distractionFreeReading) basePromptStyle.copy(lineHeight = basePromptStyle.lineHeight * 1.15f) else basePromptStyle,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.inkBold
                                        )
                                    }
                                }
                            }

                            // Smooth Writing Gap / Passage Progress Bar
                            val animatedPause by animateFloatAsState(
                                targetValue = if (controller.phase == DictationPlaybackPhase.WRITING_PAUSE) {
                                    controller.writingPauseProgress
                                } else if (phrases.isNotEmpty()) {
                                    ((controller.currentPhraseIndex + 1).toFloat() / phrases.size.toFloat()).coerceIn(0f, 1f)
                                } else 0f,
                                animationSpec = if (tokens.motionDurationMs(100) == 0) snap() else spring(),
                                label = "dictation_progress"
                            )
                            LinearProgressIndicator(
                                progress = { animatedPause.coerceIn(0f, 1f) },
                                color = if (controller.phase == DictationPlaybackPhase.WRITING_PAUSE) colors.amber else colors.teal,
                                trackColor = colors.borderLight,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )

                            // Concealed Notebook Focus Mode vs Interactive Proofread View
                            if (!isProofreadVisible) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (currentPhrase != null && controller.isPlaying) {
                                            "${currentPhrase.wordCount} words in current phrase • Listen & write on paper"
                                        } else {
                                            "Text concealed so you write genuinely from audio"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.inkMuted,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Tap 'Concealed' above anytime to Proofread against the model text.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkMuted.copy(alpha = 0.85f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                HorizontalDivider(color = colors.border.copy(alpha = 0.7f))
                                Text(
                                    text = "PROOFREAD SCRIPT (Tap any phrase to jump audio)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.tealDark,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    phrases.forEach { ph ->
                                        val isActive = ph.index == controller.currentPhraseIndex
                                        Surface(
                                            shape = RoundedCornerShape(tokens.controlRadius),
                                            color = if (isActive) colors.teal else colors.surfaceVariant.copy(alpha = 0.65f),
                                            border = if (isActive) BorderStroke(1.dp, colors.tealDark) else BorderStroke(tokens.cardBorderWidth, colors.borderLight),
                                            modifier = Modifier
                                                .heightIn(min = tokens.minTouchTarget)
                                                .clickable { controller.jumpToPhrase(ph.index) }
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = ph.displayText,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isActive) Color.White else colors.inkBold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    color = colors.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(tokens.cardBorderWidth, colors.borderLight),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val baseProofreadStyle = MaterialTheme.typography.bodyLarge
                                    Text(
                                        text = currentPassage?.originalProofreadText?.ifBlank { currentPassage.rawDictationText }
                                            ?: currentPassage?.rawDictationText.orEmpty(),
                                        style = if (tokens.distractionFreeReading) baseProofreadStyle.copy(lineHeight = baseProofreadStyle.lineHeight * 1.15f) else baseProofreadStyle,
                                        color = colors.inkBold,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Oversized Pen-in-Hand Transport Controls
                    Card(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                        border = tokens.cardBorderStroke(colors),
                        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .widthIn(min = maxWidth)
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(
                                        onClick = { controller.rewindOneSentence() },
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(colors.surfaceVariant)
                                            .testTag("dictation_rewind_sentence_btn")
                                    ) {
                                        Icon(
                                            Icons.Default.SkipPrevious,
                                            contentDescription = "Rewind One Sentence",
                                            tint = colors.inkBold,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Sentence -",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.inkMuted,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Button(
                                        onClick = { controller.playPause() },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.teal,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier
                                            .size(72.dp)
                                            .testTag("dictation_play_pause_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (controller.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (controller.isPlaying) "Pause Dictation" else "Start Dictation",
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (controller.isPlaying) "Pause" else "Dictate",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.tealDark,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(
                                        onClick = { controller.repeatCurrentPhrase() },
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(colors.surfaceVariant)
                                            .testTag("dictation_repeat_phrase_btn")
                                    ) {
                                        Icon(
                                            Icons.Default.Replay,
                                            contentDescription = "Repeat Current Phrase",
                                            tint = colors.inkBold,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Repeat",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.inkMuted,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(
                                        onClick = { controller.skipToNextPhrase() },
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(colors.surfaceVariant)
                                            .testTag("dictation_next_phrase_btn")
                                    ) {
                                        Icon(
                                            Icons.Default.SkipNext,
                                            contentDescription = "Skip to Next Phrase",
                                            tint = colors.inkBold,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Skip",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.inkMuted,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Adjustable WPM Switch Card (Live -5 / +5 WPM & Slider)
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Speed, contentDescription = null, tint = colors.teal, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text(
                                            text = "Handwriting Pace Switch",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = "Crisp speech bursts + smart writing pauses",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkMuted,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.tealLight
                                ) {
                                    Text(
                                        text = "${cfg.targetWpm} WPM",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = MonospaceFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.tealDark,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                            .testTag("dictation_current_wpm_label")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { controller.adjustWpm(-DictationConfig.WPM_STEP) },
                                    enabled = cfg.targetWpm > DictationConfig.MIN_WPM,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dictation_wpm_minus_btn")
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "-5 WPM",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Slider(
                                    value = cfg.targetWpm.toFloat(),
                                    onValueChange = { raw ->
                                        val snapped = ((raw / 5f).roundToInt() * 5)
                                            .coerceIn(DictationConfig.MIN_WPM, DictationConfig.MAX_WPM)
                                        controller.setTargetWpm(snapped)
                                    },
                                    valueRange = DictationConfig.MIN_WPM.toFloat()..DictationConfig.MAX_WPM.toFloat(),
                                    steps = ((DictationConfig.MAX_WPM - DictationConfig.MIN_WPM) / 5) - 1,
                                    colors = SliderDefaults.colors(
                                        thumbColor = colors.teal,
                                        activeTrackColor = colors.teal
                                    ),
                                    modifier = Modifier.weight(1f)
                                )

                                OutlinedButton(
                                    onClick = { controller.adjustWpm(DictationConfig.WPM_STEP) },
                                    enabled = cfg.targetWpm < DictationConfig.MAX_WPM,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dictation_wpm_plus_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "+5 WPM",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Elevating WPM Mode Card
                    Card(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                        border = tokens.cardBorderStroke(colors, highlighted = cfg.elevatingEnabled, highlightColor = colors.amber),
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
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = colors.amber, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text(
                                            text = "Elevating Speed Mode",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = if (cfg.elevatingEnabled) {
                                                "Auto-steps +${cfg.stepWpm} WPM (${cfg.elevationInterval.label}) up to ${cfg.targetMaxWpm} WPM"
                                            } else {
                                                "Gradually increase speed during practice to build exam stamina"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkMuted
                                        )
                                    }
                                }
                                Switch(
                                    checked = cfg.elevatingEnabled,
                                    onCheckedChange = { enabled ->
                                        controller.updateElevatingConfig(enabled = enabled)
                                    },
                                    colors = SwitchDefaults.colors(checkedTrackColor = colors.amber),
                                    modifier = Modifier.testTag("dictation_elevating_switch")
                                )
                            }

                            AnimatedVisibility(visible = cfg.elevatingEnabled) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                                    Text(
                                        text = "Start Speed → Target Speed",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkMuted
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            30 to 60,
                                            35 to 75,
                                            45 to 90,
                                            60 to 110
                                        ).forEach { (start, max) ->
                                            val active = cfg.startWpm == start && cfg.targetMaxWpm == max
                                            Surface(
                                                onClick = {
                                                    controller.updateElevatingConfig(
                                                        enabled = true,
                                                        startWpm = start,
                                                        targetMaxWpm = max
                                                    )
                                                    controller.setTargetWpm(start)
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (active) colors.amber else colors.surfaceVariant,
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                    Text(
                                                        text = "$start → $max WPM",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontFamily = MonospaceFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (active) Color.White else colors.inkBold,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Elevation Cadence",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkMuted
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        DictationElevationInterval.entries.forEach { interval ->
                                            val active = cfg.elevationInterval == interval
                                            Surface(
                                                onClick = {
                                                    controller.updateElevatingConfig(
                                                        enabled = true,
                                                        interval = interval
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (active) colors.teal else colors.surfaceVariant,
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                    Text(
                                                        text = interval.label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (active) Color.White else colors.inkBold,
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
                    }

                    // Formatting Cues & Speech Language Card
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
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val activePunctMode = cfg.effectivePunctuationMode
                                Text(
                                    text = "Spoken Punctuation & Structure Cues",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                                Text(
                                    text = activePunctMode.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkMuted
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DictationPunctuationMode.entries.forEach { mode ->
                                        val selected = activePunctMode == mode
                                        val tag = when (mode) {
                                            DictationPunctuationMode.OFF -> "dictation_punctuation_mode_off"
                                            DictationPunctuationMode.ESSENTIAL -> "dictation_punctuation_mode_essential"
                                            DictationPunctuationMode.FULL_VERBATIM -> "dictation_punctuation_mode_verbatim"
                                        }
                                        Surface(
                                            onClick = { controller.setPunctuationMode(mode) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) colors.teal else colors.surfaceVariant,
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (selected) colors.tealDark else colors.border
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag(tag)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = mode.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) Color.White else colors.inkBold,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

                            Text(
                                text = "Dictation Voice Language",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkMuted
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                speechLanguages.forEach { lang ->
                                    val active = controller.language.equals(lang, ignoreCase = true)
                                    Surface(
                                        onClick = { controller.updateLanguage(lang, controller.englishVariant) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (active) colors.teal else colors.surfaceVariant,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                            Text(
                                                text = lang,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (active) Color.White else colors.inkBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun DictationSessionTimerPill(
    secondsProvider: () -> Long,
    isPlaying: Boolean
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val secs = secondsProvider()
    val mins = secs / 60L
    val rem = secs % 60L
    val formatted = String.format(java.util.Locale.US, "%02d:%02d", mins, rem)

    Surface(
        shape = RoundedCornerShape(tokens.pillRadius),
        color = if (isPlaying) colors.tealLight else colors.surfaceVariant,
        border = BorderStroke(tokens.cardBorderWidth, if (isPlaying) colors.teal else colors.border),
        modifier = Modifier.widthIn(min = 66.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.Timer,
                contentDescription = "Session Study Time",
                tint = if (isPlaying) colors.tealDark else colors.inkMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = formatted,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = MonospaceFontFamily,
                fontWeight = FontWeight.Bold,
                color = if (isPlaying) colors.tealDark else colors.inkBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
