package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.model.PdfAnnotationInteractionMode
import com.example.model.nextReaderModeCycleStep
import com.example.model.toggleHideDrawnAnnotations
import com.example.ui.theme.LocalPdfReaderTokens

/**
 * Chunk 4B-2b Flexcil-style icon-only translucent corner circles when reader chrome is collapsed (`v`).
 * Zero visible text ("Edit", "Read", "Clean", "Show Notes", timer, or clip counts).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BoxScope.PdfStudioCollapsedCornerHud(
    interactionMode: PdfAnnotationInteractionMode,
    isRecordingAudio: Boolean,
    recordingElapsedSeconds: Int,
    audioClipsCount: Int,
    isTabBarHidden: Boolean,
    openTabsCount: Int,
    isPenLauncherActive: Boolean = false,
    onBack: () -> Unit,
    onLaunchPenCapsule: () -> Unit,
    onSelectInteractionMode: (PdfAnnotationInteractionMode) -> Unit,
    onOpenTabSwitcher: () -> Unit,
    onOpenAudioSheet: () -> Unit,
    onExpandChrome: () -> Unit,
    onCycleReadingMode: (() -> Unit)? = null,
    onToggleHideDrawnAnnotations: (() -> Unit)? = null
) {
    val tokens = LocalPdfReaderTokens.current
    val handleCycleMode: () -> Unit = {
        if (onCycleReadingMode != null) {
            onCycleReadingMode()
        } else {
            val step = nextReaderModeCycleStep(isTabBarHidden, interactionMode)
            onSelectInteractionMode(step.interactionMode)
        }
    }
    val handleToggleHideNotes: () -> Unit = {
        if (onToggleHideDrawnAnnotations != null) {
            onToggleHideDrawnAnnotations()
        } else {
            onSelectInteractionMode(
                toggleHideDrawnAnnotations(
                    currentMode = interactionMode,
                    restoreMode = PdfAnnotationInteractionMode.READING_ANNOTATION
                )
            )
        }
    }

    // Top-left icon-only circles: <- Back | Pen Capsule | Mode | [Restore Notes] | [Tab Switcher]
    Row(
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("pdf_collapsed_top_left_hud"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = tokens.surfaceElevated.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, tokens.border),
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(48.dp)
                .testTag("pdf_collapsed_back_btn")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Study Library",
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Surface(
            onClick = onLaunchPenCapsule,
            shape = CircleShape,
            color = tokens.surfaceElevated.copy(alpha = 0.88f),
            border = BorderStroke(
                width = 1.dp,
                color = if (isPenLauncherActive) tokens.accentAmber else tokens.border
            ),
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(48.dp)
                .testTag("pdf_collapsed_pen_launcher_btn")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Toggle annotation capsule",
                    tint = when {
                        isPenLauncherActive -> tokens.accentWarmYellow
                        interactionMode == PdfAnnotationInteractionMode.READING_ANNOTATION -> tokens.accentAmber
                        else -> tokens.textSecondary
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        val modeIcon = when (interactionMode) {
            PdfAnnotationInteractionMode.READING_ANNOTATION -> Icons.Default.MenuBook
            PdfAnnotationInteractionMode.READING_ONLY_LOCKED -> Icons.Default.Lock
            PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS -> Icons.Default.VisibilityOff
        }
        val modeTint = when (interactionMode) {
            PdfAnnotationInteractionMode.READING_ANNOTATION -> tokens.accentAmber
            PdfAnnotationInteractionMode.READING_ONLY_LOCKED -> tokens.accentWarmYellow
            PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS -> tokens.textSecondary
        }

        Surface(
            shape = CircleShape,
            color = tokens.surfaceElevated.copy(alpha = 0.88f),
            border = BorderStroke(
                width = 1.dp,
                color = if (interactionMode != PdfAnnotationInteractionMode.READING_ANNOTATION) tokens.accentAmber else tokens.border
            ),
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .combinedClickable(
                    onClick = handleCycleMode,
                    onLongClick = handleToggleHideNotes
                )
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = "Cycle reading mode (current: ${interactionMode.label}); long press to toggle hide drawn notes"
                }
                .testTag("pdf_collapsed_mode_btn")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = modeIcon,
                    contentDescription = null,
                    tint = modeTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (interactionMode == PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS) {
            Surface(
                onClick = handleToggleHideNotes,
                shape = CircleShape,
                color = tokens.accentMutedContainer.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, tokens.accentAmber),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("pdf_collapsed_show_annotations_pill")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = "Restore hidden annotations",
                        tint = tokens.accentWarmYellow,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (isTabBarHidden && openTabsCount > 0) {
            Surface(
                onClick = onOpenTabSwitcher,
                shape = CircleShape,
                color = tokens.surfaceElevated.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, tokens.border),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("pdf_collapsed_tabs_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Tab,
                        contentDescription = "Open tab switcher ($openTabsCount open)",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    // Top-right icon-only circles: Mic (with crimson recording dot) + ^ Expand Chrome
    Row(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("pdf_collapsed_top_right_hud"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onOpenAudioSheet,
            shape = CircleShape,
            color = if (isRecordingAudio) {
                tokens.dangerContainer.copy(alpha = 0.94f)
            } else {
                tokens.surfaceElevated.copy(alpha = 0.88f)
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (isRecordingAudio) tokens.danger else tokens.border
            ),
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(48.dp)
                .testTag("pdf_collapsed_mic_btn")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = if (isRecordingAudio) {
                        "Recording audio note"
                    } else {
                        "Open audio notes"
                    },
                    tint = if (isRecordingAudio) tokens.danger else tokens.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                if (isRecordingAudio) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 10.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(tokens.danger)
                            .testTag("pdf_collapsed_mic_recording_dot")
                    )
                }
            }
        }

        Surface(
            onClick = onExpandChrome,
            shape = CircleShape,
            color = tokens.surfaceElevated.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, tokens.accentAmber),
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(48.dp)
                .testTag("pdf_collapsed_expand_btn")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Expand toolbar and tabs",
                    tint = tokens.accentAmber,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
