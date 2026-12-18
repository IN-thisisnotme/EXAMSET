package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.VoiceAnalysisUiState
import com.example.model.VoiceComparisonTolerance
import com.example.model.VoicePromptItem
import com.example.ui.components.VoiceLanguageSelectorBar
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.MonospaceFontFamily
import com.example.util.VoiceMicSessionStatus
import com.example.util.VoiceSpeechEngineMode
import com.example.util.VoiceSpeechSessionController
import java.util.Locale
import kotlin.math.abs

internal enum class VoiceCaptureBehavior(
    val label: String,
    val helperSummary: String
) {
    ZERO_BEEP_STUDIO(
        label = "Zero-Beep Studio",
        helperSummary = "Records cleanly with 0 pause beeps, then reads words from your audio."
    ),
    LIVE_SILENT_MIC(
        label = "Live Silent Mic",
        helperSummary = "Streams live words while locking system earcons muted for the full session."
    ),
    AUDIO_ONLY(
        label = "Audio Only (0 Beeps)",
        helperSummary = "Pure local recording for listen-back & 3-take comparison."
    )
}

@Composable
internal fun VoiceRecorderStudioCard(
    speechController: VoiceSpeechSessionController,
    captureBehavior: VoiceCaptureBehavior,
    onSelectCaptureBehavior: (VoiceCaptureBehavior) -> Unit,
    sttSupported: Boolean,
    postAudioSttSupported: Boolean,
    detectedPromptLanguage: String,
    selectedLanguageOverride: String?,
    englishVariant: String,
    libraryLanguages: List<String>,
    effectiveLanguageBadge: String,
    onSelectLanguageOverride: (String?) -> Unit,
    onSelectEnglishVariant: (String) -> Unit,
    showStudioOptions: Boolean,
    onToggleStudioOptions: () -> Unit,
    comparisonTolerance: VoiceComparisonTolerance,
    onSelectComparisonTolerance: (VoiceComparisonTolerance) -> Unit,
    hasMicPermission: Boolean,
    micPermissionDenied: Boolean,
    micPermanentlyDenied: Boolean,
    onRequestMicPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    currentPrompt: VoicePromptItem?,
    onStartMainMic: () -> Unit,
    onStartAudioOnlyMic: () -> Unit,
    onResumeMic: () -> Unit,
    onFinishMicSession: () -> Unit,
    onCancelSession: () -> Unit,
    showManualInput: Boolean,
    onToggleManualInput: () -> Unit,
    manualSpokenText: String,
    onManualSpokenTextChange: (String) -> Unit,
    onEditLiveWords: (String) -> Unit,
    onEvaluateManualText: (String) -> Unit,
    analysisState: VoiceAnalysisUiState,
    onResetAll: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    val borderColor by animateColorAsState(
        targetValue = when (speechController.status) {
            VoiceMicSessionStatus.LISTENING -> colors.red
            VoiceMicSessionStatus.PAUSED_BY_USER -> colors.amber
            VoiceMicSessionStatus.IDLE -> colors.border
        },
        animationSpec = tween(durationMillis = tokens.motionDurationMs(180)),
        label = "mic_card_border"
    )

    // Pro Microphone & Live Speech-to-Text Studio Card
    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = BorderStroke(1.3.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_recorder_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            when (speechController.status) {
                                VoiceMicSessionStatus.LISTENING -> colors.redLight.copy(alpha = 0.45f)
                                VoiceMicSessionStatus.PAUSED_BY_USER -> colors.amberLight.copy(alpha = 0.45f)
                                VoiceMicSessionStatus.IDLE -> colors.tealLight.copy(alpha = if (colors.isDark) 0.14f else 0.28f)
                            },
                            tokens.cardContainerColor(colors)
                        )
                    )
                )
                .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(tokens.spacingMd)
        ) {
            // Status & Active Speaking Timer Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                when (speechController.status) {
                                    VoiceMicSessionStatus.LISTENING -> colors.red
                                    VoiceMicSessionStatus.PAUSED_BY_USER -> colors.amber
                                    VoiceMicSessionStatus.IDLE -> colors.teal
                                }
                            )
                    )
                    Text(
                        text = when {
                            speechController.isTranscribingWav ->
                                "Reading Words Silently ($effectiveLanguageBadge)"
                            speechController.status == VoiceMicSessionStatus.LISTENING &&
                                captureBehavior == VoiceCaptureBehavior.ZERO_BEEP_STUDIO &&
                                speechController.isAudioOnlySession ->
                                "Zero-Beep Recording ($effectiveLanguageBadge)"
                            speechController.status == VoiceMicSessionStatus.LISTENING &&
                                speechController.isAudioOnlySession ->
                                "Recording Local Take (Zero Beeps)"
                            speechController.status == VoiceMicSessionStatus.LISTENING ->
                                "Listening Silently ($effectiveLanguageBadge)"
                            speechController.status == VoiceMicSessionStatus.PAUSED_BY_USER ->
                                "Paused by You"
                            else -> "Voice Studio Ready"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            speechController.isTranscribingWav -> colors.tealDark
                            speechController.status == VoiceMicSessionStatus.LISTENING -> colors.red
                            speechController.status == VoiceMicSessionStatus.PAUSED_BY_USER -> colors.amber
                            else -> colors.inkBold
                        },
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceVariant
                ) {
                    Text(
                        text = formatDurationMs(speechController.activeSpeakingMs),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = MonospaceFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.tealDark,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Live Audio Energy Meter
            VoiceAudioLevelBars(
                level = speechController.normalizedRmsLevel,
                status = speechController.status,
                activeColor = colors.red,
                pausedColor = colors.amber,
                idleColor = colors.border
            )

            // Multilingual Speech Language & English Accent Variant Picker
            VoiceLanguageSelectorBar(
                detectedPromptLanguage = detectedPromptLanguage,
                selectedLanguageOverride = selectedLanguageOverride,
                englishVariant = englishVariant,
                libraryLanguages = libraryLanguages,
                enabled = !speechController.isSessionActive && !speechController.isTranscribingWav,
                onSelectLanguageOverride = onSelectLanguageOverride,
                onSelectEnglishVariant = onSelectEnglishVariant
            )

            // Clean Collapsible Studio Options (keeps recorder UI uncluttered & mature)
            Surface(
                onClick = onToggleStudioOptions,
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(0.9.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("voice_studio_options_toggle")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = colors.tealDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = "Recording & Comparison Settings",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "${captureBehavior.label} • ${comparisonTolerance.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Icon(
                        imageVector = if (showStudioOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle recording settings",
                        tint = colors.inkMuted
                    )
                }
            }

            AnimatedVisibility(visible = showStudioOptions) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val availableBehaviors = remember(postAudioSttSupported, sttSupported) {
                        buildList {
                            if (postAudioSttSupported) add(VoiceCaptureBehavior.ZERO_BEEP_STUDIO)
                            if (sttSupported) add(VoiceCaptureBehavior.LIVE_SILENT_MIC)
                            add(VoiceCaptureBehavior.AUDIO_ONLY)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        availableBehaviors.forEach { behavior ->
                            FilterChip(
                                selected = captureBehavior == behavior,
                                onClick = { onSelectCaptureBehavior(behavior) },
                                enabled = !speechController.isSessionActive && !speechController.isTranscribingWav,
                                label = {
                                    Text(
                                        text = behavior.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (behavior == VoiceCaptureBehavior.ZERO_BEEP_STUDIO ||
                                        behavior == VoiceCaptureBehavior.AUDIO_ONLY
                                    ) {
                                        colors.greenLight
                                    } else {
                                        colors.tealLight
                                    },
                                    selectedLabelColor = if (behavior == VoiceCaptureBehavior.ZERO_BEEP_STUDIO ||
                                        behavior == VoiceCaptureBehavior.AUDIO_ONLY
                                    ) {
                                        colors.green
                                    } else {
                                        colors.tealDark
                                    }
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("voice_capture_behavior_${behavior.name.lowercase(Locale.ROOT)}")
                            )
                        }
                    }

                    if (captureBehavior != VoiceCaptureBehavior.AUDIO_ONLY) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VoiceSpeechEngineMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = speechController.engineMode == mode,
                                    onClick = { speechController.engineMode = mode },
                                    enabled = !speechController.isSessionActive && !speechController.isTranscribingWav,
                                    label = {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium,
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
                                selected = speechController.suppressSystemBeeps,
                                onClick = {
                                    speechController.setSystemBeepSuppressionEnabled(!speechController.suppressSystemBeeps)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (speechController.suppressSystemBeeps) {
                                            Icons.AutoMirrored.Filled.VolumeOff
                                        } else {
                                            Icons.AutoMirrored.Filled.VolumeUp
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Mute Beeps Guard",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.greenLight,
                                    selectedLabelColor = colors.green
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("voice_silent_mic_chip")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VoiceComparisonTolerance.entries.forEach { tol ->
                            FilterChip(
                                selected = comparisonTolerance == tol,
                                onClick = { onSelectComparisonTolerance(tol) },
                                label = {
                                    Text(
                                        text = tol.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.tealLight,
                                    selectedLabelColor = colors.tealDark
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("voice_tolerance_${tol.name.lowercase(Locale.ROOT)}")
                            )
                        }
                    }
                }
            }

            // 30-Second Continuous Silence Safety Countdown Banner
            AnimatedVisibility(visible = speechController.isSilenceCountdownVisible) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.amberLight,
                    border = BorderStroke(0.9.dp, colors.amber.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Quiet detected — auto-finishing in ${speechController.silenceRemainingSeconds}s. Keep speaking or tap Pause to hold indefinitely.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.amber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Informational Notice (e.g., auto fallback or pause saved state)
            speechController.statusNotice?.let { notice ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.tealLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.tealDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Live Captured Words Box (shown whenever session active or transcript exists)
            val liveText = speechController.liveTranscript
            val liveWordCount = remember(liveText) {
                if (liveText.isBlank()) 0 else liveText.trim().split(Regex("\\s+")).size
            }
            if (speechController.isSessionActive || liveText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceVariant,
                    border = BorderStroke(0.9.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_live_transcript_box")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CAPTURED LIVE SPEECH",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.tealDark
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "$liveWordCount words",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (liveText.isNotBlank() && !speechController.isListening) {
                                    Surface(
                                        onClick = { onEditLiveWords(liveText) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.tealLight,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("voice_edit_captured_words_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit captured words",
                                                tint = colors.tealDark,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Edit Words",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.tealDark,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            text = liveText.ifBlank {
                                when {
                                    speechController.isPaused ->
                                        "Session paused cleanly — your take is safe. Tap Resume or Finish when ready."
                                    speechController.isAudioOnlySession &&
                                        captureBehavior == VoiceCaptureBehavior.ZERO_BEEP_STUDIO ->
                                        "Recording cleanly with 0 pause beeps. Speak naturally — words are read silently when you tap Finish & Read Words."
                                    speechController.isAudioOnlySession ->
                                        "Recording pure local audio (0 beeps). Saved on this device only."
                                    else ->
                                        "Speak clearly — system earcons stay muted throughout this live session."
                                }
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (liveText.isBlank()) colors.inkMuted else colors.inkBold
                        )
                    }
                }
            }

            if (!hasMicPermission) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (micPermissionDenied) colors.redLight.copy(alpha = 0.65f) else colors.amberLight.copy(alpha = 0.65f),
                    border = BorderStroke(
                        1.dp,
                        if (micPermissionDenied) colors.red.copy(alpha = 0.45f) else colors.amber.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_mic_permission_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (micPermanentlyDenied) {
                                stringResource(R.string.voice_mic_permission_settings_needed)
                            } else {
                                stringResource(R.string.voice_mic_permission_needed)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (micPermissionDenied) colors.red else colors.inkBold,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!micPermanentlyDenied) {
                                Button(
                                    onClick = onRequestMicPermission,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.teal,
                                        contentColor = colors.primaryButtonText
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("voice_grant_mic_btn")
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.voice_mic_allow_btn),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenAppSettings,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("voice_open_settings_btn")
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.voice_mic_open_settings_btn),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Primary Studio Controls
            when (speechController.status) {
                VoiceMicSessionStatus.IDLE -> {
                    val micScale by animateFloatAsState(
                        targetValue = if (currentPrompt != null && !speechController.isTranscribingWav) 1.0f else 0.96f,
                        animationSpec = if (tokens.motionDurationMs(100) == 0) snap() else spring(),
                        label = "mic_ready_scale"
                    )
                    Button(
                        onClick = onStartMainMic,
                        enabled = currentPrompt != null && !speechController.isTranscribingWav,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.teal,
                            contentColor = colors.primaryButtonText
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .size((76 * micScale).dp)
                            .testTag("voice_record_toggle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Start Speaking",
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Text(
                        text = if (speechController.isTranscribingWav) {
                            "Reading spoken words silently from your local recording ($effectiveLanguageBadge)..."
                        } else {
                            "${captureBehavior.label} ($effectiveLanguageBadge) • ${captureBehavior.helperSummary}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center
                    )
                }

                VoiceMicSessionStatus.LISTENING,
                VoiceMicSessionStatus.PAUSED_BY_USER -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (speechController.isListening) {
                            Button(
                                onClick = { speechController.pauseByUser() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.amber,
                                    contentColor = colors.primaryButtonText
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("voice_pause_btn")
                            ) {
                                Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Pause",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        } else {
                            Button(
                                onClick = onResumeMic,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.teal,
                                    contentColor = colors.primaryButtonText
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("voice_resume_btn")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (speechController.isAudioOnlySession) "Resume Audio" else "Resume Mic",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Button(
                            onClick = onFinishMicSession,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.green,
                                contentColor = colors.primaryButtonText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("voice_finish_check_btn")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    speechController.isAudioOnlySession &&
                                        captureBehavior == VoiceCaptureBehavior.ZERO_BEEP_STUDIO &&
                                        postAudioSttSupported -> "Finish & Read Words"
                                    speechController.isAudioOnlySession -> "Save to Stack"
                                    else -> "Finish & Check"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        OutlinedButton(
                            onClick = onCancelSession,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("voice_cancel_session_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Secondary Utility Bar (horizontally scrollable — zero Google beep popups)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!speechController.isSessionActive &&
                    !speechController.isTranscribingWav &&
                    captureBehavior != VoiceCaptureBehavior.AUDIO_ONLY
                ) {
                    OutlinedButton(
                        onClick = onStartAudioOnlyMic,
                        enabled = currentPrompt != null,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("voice_record_audio_only_btn")
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Record Audio Take",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // [DEPRECATED 2026-11-26] Reason: System Dialog (May Beep) button removed so Google Voice pop-up chimes cannot interrupt sessions. Restore if: user requests Google popup modal again.

                OutlinedButton(
                    onClick = onToggleManualInput,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("voice_manual_toggle_btn")
                ) {
                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showManualInput) "Hide Text Input" else "Type / Dictate Check",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (analysisState != VoiceAnalysisUiState.Idle || liveText.isNotBlank() || speechController.isTranscribingWav) {
                    OutlinedButton(
                        onClick = onResetAll,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("voice_reset_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showManualInput) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualSpokenText,
                        onValueChange = onManualSpokenTextChange,
                        label = {
                            Text(
                                "Spoken / Dictated Text",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        placeholder = {
                            Text(
                                "Use keyboard mic or type what you recited...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        minLines = 3,
                        maxLines = 6,
                        textStyle = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_manual_input")
                    )
                    Button(
                        onClick = { onEvaluateManualText(manualSpokenText) },
                        enabled = currentPrompt != null && manualSpokenText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.navyBanner,
                            contentColor = colors.navyBannerText
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("voice_manual_check_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Compare Against Shown Text",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun VoiceAudioLevelBars(
    level: Float,
    status: VoiceMicSessionStatus,
    activeColor: Color,
    pausedColor: Color,
    idleColor: Color
) {
    val tokens = ExamTheme.tokens
    val animatedLevel by animateFloatAsState(
        targetValue = when (status) {
            VoiceMicSessionStatus.LISTENING -> level.coerceIn(0.08f, 1f)
            VoiceMicSessionStatus.PAUSED_BY_USER -> 0.25f
            VoiceMicSessionStatus.IDLE -> 0.1f
        },
        animationSpec = if (tokens.motionDurationMs(100) == 0) snap() else spring(stiffness = 380f, dampingRatio = 0.7f),
        label = "audio_level_meter"
    )
    val barColor = when (status) {
        VoiceMicSessionStatus.LISTENING -> activeColor
        VoiceMicSessionStatus.PAUSED_BY_USER -> pausedColor
        VoiceMicSessionStatus.IDLE -> idleColor
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .padding(horizontal = 8.dp)
    ) {
        val barCount = 24
        val spacing = size.width / barCount
        val barWidth = (spacing * 0.45f).coerceAtLeast(3.dp.toPx())
        val centerIdx = (barCount - 1) / 2f

        for (i in 0 until barCount) {
            val distanceWeight = 1f - (abs(i - centerIdx) / centerIdx) * 0.65f
            val microWave = if (i % 2 == 0) 1.0f else 0.72f
            val hFraction = (animatedLevel * distanceWeight * microWave).coerceIn(0.14f, 1f)
            val barHeight = size.height * hFraction
            val x = i * spacing + (spacing - barWidth) / 2f
            val y = (size.height - barHeight) / 2f
            drawRoundRect(
                color = barColor.copy(alpha = if (status == VoiceMicSessionStatus.IDLE) 0.45f else 0.9f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

internal fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
