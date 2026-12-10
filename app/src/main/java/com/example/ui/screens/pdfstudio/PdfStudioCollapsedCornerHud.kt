package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PdfAnnotationInteractionMode
import com.example.model.formatElapsedMmSs
import com.example.ui.theme.LocalPdfReaderTokens

/**
 * Chunk 4B-1b Flexcil-style translucent corner pills when the reader top/bottom chrome is collapsed (`v`).
 * Keeps >= 95% of the viewport pure document canvas while retaining essential navigation,
 * pen capsule launch, Reading Mode selector, Audio timer/sheet badge, Tabs handle, and `^` expand trigger.
 */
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
    onExpandChrome: () -> Unit
) {
    val tokens = LocalPdfReaderTokens.current
    var showModeMenu by remember { mutableStateOf(false) }

    // Top-left floating pill cluster: <- Back | Pen Launcher | Book-eye Reading Mode | Optional Restore/Tabs
    Row(
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("pdf_collapsed_top_left_hud"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = tokens.surfaceElevated.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, tokens.border),
            shadowElevation = 6.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_collapsed_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Study Library",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onLaunchPenCapsule,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_collapsed_pen_launcher_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Open annotation capsule",
                        tint = when {
                            isPenLauncherActive -> tokens.accentWarmYellow
                            interactionMode == PdfAnnotationInteractionMode.READING_ANNOTATION -> tokens.accentAmber
                            else -> tokens.textSecondary
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box {
                    val modeIcon = when (interactionMode) {
                        PdfAnnotationInteractionMode.READING_ANNOTATION -> Icons.Default.Visibility
                        PdfAnnotationInteractionMode.READING_ONLY_LOCKED -> Icons.Default.Lock
                        PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS -> Icons.Default.VisibilityOff
                    }
                    val modeTint = when (interactionMode) {
                        PdfAnnotationInteractionMode.READING_ANNOTATION -> tokens.accentAmber
                        PdfAnnotationInteractionMode.READING_ONLY_LOCKED -> tokens.accentWarmYellow
                        PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS -> tokens.textSecondary
                    }
                    Surface(
                        onClick = { showModeMenu = true },
                        shape = RoundedCornerShape(18.dp),
                        color = tokens.surfaceSubtle.copy(alpha = 0.9f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_collapsed_mode_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = "Reading mode: ${interactionMode.label}",
                                tint = modeTint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = interactionMode.shortLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showModeMenu,
                        onDismissRequest = { showModeMenu = false },
                        containerColor = tokens.surfaceElevated
                    ) {
                        SyncPdfDialogSystemBars()
                        PdfAnnotationInteractionMode.entries.forEach { modeOption ->
                            val isSelected = interactionMode == modeOption
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = modeOption.label,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (isSelected) tokens.accentAmber else tokens.textPrimary
                                    )
                                },
                                leadingIcon = {
                                    val optIcon = when (modeOption) {
                                        PdfAnnotationInteractionMode.READING_ANNOTATION -> Icons.Default.Visibility
                                        PdfAnnotationInteractionMode.READING_ONLY_LOCKED -> Icons.Default.Lock
                                        PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS -> Icons.Default.VisibilityOff
                                    }
                                    Icon(
                                        imageVector = optIcon,
                                        contentDescription = null,
                                        tint = if (isSelected) tokens.accentAmber else tokens.textSecondary
                                    )
                                },
                                onClick = {
                                    showModeMenu = false
                                    onSelectInteractionMode(modeOption)
                                },
                                modifier = Modifier.testTag("pdf_collapsed_mode_opt_${modeOption.wireName}")
                            )
                        }
                    }
                }
            }
        }

        if (interactionMode == PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS) {
            Surface(
                onClick = { onSelectInteractionMode(PdfAnnotationInteractionMode.READING_ANNOTATION) },
                shape = RoundedCornerShape(20.dp),
                color = tokens.accentMutedContainer.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, tokens.accentAmber),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pdf_collapsed_show_annotations_pill")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = "Show Notes",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.accentWarmYellow
                    )
                }
            }
        }

        if (isTabBarHidden && openTabsCount > 0) {
            Surface(
                onClick = onOpenTabSwitcher,
                shape = RoundedCornerShape(20.dp),
                color = tokens.surfaceElevated.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, tokens.border),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pdf_collapsed_tabs_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tab,
                        contentDescription = "Open tab switcher",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "$openTabsCount",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.textPrimary
                    )
                }
            }
        }
    }

    // Top-right floating pill cluster: Mic timer badge + ^ Expand Chrome chevron
    Row(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("pdf_collapsed_top_right_hud"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onOpenAudioSheet,
            shape = RoundedCornerShape(24.dp),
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
                .heightIn(min = 48.dp)
                .widthIn(min = 48.dp)
                .testTag("pdf_collapsed_mic_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isRecordingAudio) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(tokens.danger)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = if (isRecordingAudio) {
                        "Recording audio ${formatElapsedMmSs(recordingElapsedSeconds)}"
                    } else {
                        "Open audio notes"
                    },
                    tint = if (isRecordingAudio) tokens.danger else tokens.textPrimary,
                    modifier = Modifier.size(17.dp)
                )
                if (isRecordingAudio) {
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = formatElapsedMmSs(recordingElapsedSeconds),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.textPrimary,
                        modifier = Modifier.testTag("pdf_collapsed_mic_timer")
                    )
                } else if (audioClipsCount > 0) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$audioClipsCount",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentWarmYellow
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
