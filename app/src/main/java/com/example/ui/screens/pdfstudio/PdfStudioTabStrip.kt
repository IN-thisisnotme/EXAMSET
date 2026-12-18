package com.example.ui.screens.pdfstudio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.StudyDocumentEntity
import com.example.model.DocumentSessionModel
import com.example.model.PdfAnnotationInteractionMode
import com.example.model.PdfResponsiveWorkspaceMetrics
import com.example.model.TabGroupModel
import com.example.model.stripDocumentExtension
import kotlin.math.abs
import kotlin.math.roundToInt

internal val PDF_TAB_COLOR_PRESETS = listOf(
    "" to "Default",
    "#0F766E" to "Teal",
    "#2563EB" to "Blue",
    "#7C3AED" to "Violet",
    "#D97706" to "Amber",
    "#DC2626" to "Crimson",
    "#059669" to "Emerald"
)

internal fun resolveTabDisplayTitle(
    session: DocumentSessionModel,
    doc: StudyDocumentEntity?
): String = stripDocumentExtension(session.tabLabel.ifBlank { doc?.title ?: "Document" })

// [DEPRECATED 2026-12-14] Reason: Replaced 4-icon bar with Flexcil 9-icon dark command bar matching Screenshot_20261214_012834_936a5dfc.jpg (Back, Overview, Export, Apps, Hide-Notes, Undo/Redo, Mic+Timer, Collapse, View-Setting, Right-Sidebar). Restore if: 4-icon minimal top bar is requested.
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PdfStudioTopCommandBar(
    document: StudyDocumentEntity,
    activeSession: DocumentSessionModel?,
    openSessions: List<DocumentSessionModel>,
    closedSessionsCount: Int,
    currentPage: Int,
    isCurrentBookmarked: Boolean,
    showViewPanel: Boolean,
    showSearchPanel: Boolean,
    isExporting: Boolean,
    isSplitActive: Boolean,
    metrics: PdfResponsiveWorkspaceMetrics,
    onBackToLibrary: () -> Unit,
    onToggleNavDrawer: () -> Unit = {},
    onOpenDirectJump: () -> Unit = {},
    onToggleSearch: () -> Unit = {},
    onToggleBookmarkDialog: () -> Unit = {},
    onOpenTabManager: () -> Unit = {},
    onAddFromLibrary: () -> Unit = {},
    onImportFromDevice: () -> Unit = {},
    onOpenRecentHistory: () -> Unit = {},
    onDuplicateCurrentView: () -> Unit = {},
    onToggleViewPanel: () -> Unit = {},
    onEnterPresentationMode: () -> Unit = {},
    onToggleSplitScreen: () -> Unit = {},
    onOpenGroupsAndPresets: () -> Unit = {},
    onShowDocumentInfo: () -> Unit = {},
    onExportAnnotatedPdf: () -> Unit = {},
    onShareAnnotatedPdf: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onReopenLastClosedTab: () -> Unit = {},
    workspaceVisibility: com.example.model.WorkspaceVisibility = com.example.model.WorkspaceVisibility.STANDARD,
    onSetWorkspaceVisibility: (com.example.model.WorkspaceVisibility) -> Unit = {},
    isAnnotationActive: Boolean = false,
    onOpenPageOverview: () -> Unit = onToggleNavDrawer,
    onToggleQuickAnnotation: () -> Unit = {},
    interactionMode: PdfAnnotationInteractionMode = PdfAnnotationInteractionMode.READING_ANNOTATION,
    onSetInteractionMode: (PdfAnnotationInteractionMode) -> Unit = {},
    tabBarHidden: Boolean = false,
    onToggleTabBarHidden: () -> Unit = {},
    onOpenTabSwitcher: () -> Unit = onOpenTabManager,
    onOpenAudioRecorder: () -> Unit = {},
    isRecordingAudio: Boolean = false,
    recordingElapsedSec: Int = 0,
    onToggleChromeCollapsed: () -> Unit = {},
    onCycleReadingMode: (() -> Unit)? = null,
    onToggleHideDrawnAnnotations: (() -> Unit)? = null,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    showNavDrawer: Boolean = false,
    onToggleMoreDrawer: () -> Unit = {}
) {
    val barBg = Color(0xFF1C1C1E)
    val barDivider = Color(0xFF2C2C2E)
    val iconPrimary = Color(0xFFF5F5F7)
    val iconMuted = Color(0xFF8E8E93)
    val flexcilAmber = Color(0xFFF5B731)
    val recordCrimson = Color(0xFFFF453A)

    val modeHighlighted = interactionMode != PdfAnnotationInteractionMode.READING_ANNOTATION || tabBarHidden
    val handleCycleMode: () -> Unit = {
        if (onCycleReadingMode != null) {
            onCycleReadingMode()
        } else {
            val next = com.example.model.nextReaderModeCycleStep(tabBarHidden, interactionMode)
            onSetInteractionMode(next.interactionMode)
            if (next.tabBarHidden != tabBarHidden) {
                onToggleTabBarHidden()
            }
        }
    }
    val handleToggleHideNotes: () -> Unit = {
        if (onToggleHideDrawnAnnotations != null) {
            onToggleHideDrawnAnnotations()
        } else {
            onSetInteractionMode(
                com.example.model.toggleHideDrawnAnnotations(
                    currentMode = interactionMode,
                    restoreMode = PdfAnnotationInteractionMode.READING_ANNOTATION
                )
            )
        }
    }

    Surface(
        color = barBg,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_top_command_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp)
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left Flexcil Cluster: <- Back, Overview Grid, Export, 9-dot More, Reading Mode, Undo(/Redo)
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackToLibrary,
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .testTag("pdf_reader_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to document library",
                            tint = iconPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenPageOverview,
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .testTag("pdf_page_overview_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = "Page overview",
                            tint = iconPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = onExportAnnotatedPdf,
                        enabled = !isExporting,
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .testTag("pdf_top_export_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Export or share annotated document",
                            tint = if (isExporting) flexcilAmber else iconPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleMoreDrawer,
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .testTag("pdf_top_apps_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Workspaces,
                            contentDescription = "Workspace tools and split screen",
                            tint = if (isSplitActive) flexcilAmber else iconPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = handleCycleMode,
                                onLongClick = handleToggleHideNotes
                            )
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                contentDescription = "Cycle reading mode (current: ${interactionMode.label}); long press to toggle hide drawn notes"
                            }
                            .testTag("pdf_reading_mode_btn")
                    ) {
                        Icon(
                            imageVector = when (interactionMode) {
                                PdfAnnotationInteractionMode.READING_ANNOTATION -> Icons.AutoMirrored.Filled.MenuBook
                                PdfAnnotationInteractionMode.READING_ONLY_LOCKED -> Icons.Default.Lock
                                PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS -> Icons.Default.VisibilityOff
                            },
                            contentDescription = null,
                            tint = if (modeHighlighted) flexcilAmber else iconPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .testTag("pdf_undo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo last annotation",
                            tint = if (canUndo) iconPrimary else iconMuted.copy(alpha = 0.36f),
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    if (canRedo) {
                        IconButton(
                            onClick = onRedo,
                            modifier = Modifier
                                .size(width = 40.dp, height = 36.dp)
                                .testTag("pdf_redo_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = "Redo annotation",
                                tint = iconPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Right Flexcil Cluster: Mic (+ elapsed timer), Collapse Chrome, View Setting, Right Sidebar
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onOpenAudioRecorder,
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .testTag("pdf_audio_entry_btn")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = if (isRecordingAudio) {
                                        "Recording voice note"
                                    } else {
                                        "Voice notes recorder"
                                    },
                                    tint = if (isRecordingAudio) flexcilAmber else iconPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (isRecordingAudio) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(recordCrimson)
                                            .testTag("pdf_audio_recording_dot")
                                    )
                                }
                            }
                            if (isRecordingAudio) {
                                val mm = recordingElapsedSec / 60
                                val ss = recordingElapsedSec % 60
                                Text(
                                    text = "%02d:%02d".format(mm, ss),
                                    fontSize = 8.5.sp,
                                    lineHeight = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = iconPrimary
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleChromeCollapsed,
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .testTag("pdf_collapse_chrome_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Collapse reading toolbars",
                            tint = iconMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleViewPanel,
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .testTag("pdf_view_setting_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "View setting",
                                tint = if (showViewPanel) flexcilAmber else iconPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleNavDrawer,
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .testTag("pdf_nav_drawer_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Toggle document inspector sidebar",
                            tint = if (showNavDrawer) flexcilAmber else iconPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = barDivider)
        }
    }
}

@Composable
private fun TabColorTagOutlineIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(11.dp)) {
        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        val tagPath = Path().apply {
            moveTo(w * 0.22f, h * 0.16f)
            lineTo(w * 0.56f, h * 0.16f)
            lineTo(w * 0.86f, h * 0.46f)
            lineTo(w * 0.48f, h * 0.84f)
            lineTo(w * 0.18f, h * 0.54f)
            lineTo(w * 0.18f, h * 0.20f)
            close()
        }
        drawPath(tagPath, color = tint, style = stroke)
        drawCircle(
            color = tint,
            radius = 1.dp.toPx(),
            center = Offset(w * 0.36f, h * 0.34f)
        )
    }
}

@Composable
private fun TabPinOutlineIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(11.dp)) {
        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        val pinPath = Path().apply {
            moveTo(w * 0.30f, h * 0.16f)
            lineTo(w * 0.70f, h * 0.16f)
            lineTo(w * 0.64f, h * 0.42f)
            lineTo(w * 0.78f, h * 0.56f)
            lineTo(w * 0.22f, h * 0.56f)
            lineTo(w * 0.36f, h * 0.42f)
            close()
        }
        drawPath(pinPath, color = tint, style = stroke)
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.56f),
            end = Offset(w * 0.50f, h * 0.88f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun TabLockOutlineIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(11.dp)) {
        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        val shackle = Path().apply {
            moveTo(w * 0.32f, h * 0.46f)
            lineTo(w * 0.32f, h * 0.30f)
            cubicTo(w * 0.32f, h * 0.14f, w * 0.68f, h * 0.14f, w * 0.68f, h * 0.30f)
            lineTo(w * 0.68f, h * 0.46f)
        }
        drawPath(shackle, color = tint, style = stroke)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.20f, h * 0.46f),
            size = Size(w * 0.60f, h * 0.38f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = stroke
        )
    }
}

@Composable
private fun TabPendingEditOutlineIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(11.dp)) {
        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        val pencil = Path().apply {
            moveTo(w * 0.72f, h * 0.14f)
            lineTo(w * 0.86f, h * 0.28f)
            lineTo(w * 0.34f, h * 0.80f)
            lineTo(w * 0.16f, h * 0.84f)
            lineTo(w * 0.20f, h * 0.66f)
            close()
        }
        drawPath(pencil, color = tint, style = stroke)
    }
}

@Composable
private fun TabCloseOutlineIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(11.dp)) {
        val w = size.width
        val h = size.height
        val strokePx = 1.5.dp.toPx()
        drawLine(
            color = tint,
            start = Offset(w * 0.24f, h * 0.24f),
            end = Offset(w * 0.76f, h * 0.76f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.76f, h * 0.24f),
            end = Offset(w * 0.24f, h * 0.76f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
    }
}

/**
 * iOS-style horizontal document tab strip:
 * - 35dp visual capsule tabs inside a 44dp hit-slop corridor
 * - Active tab uses a translucent tinted rounded capsule (11dp radius) and primary label text
 * - Close (x) appears on the active tab only; other tabs close via long-press menu or swipe-up
 * - Edge fade masks when scrollable and smooth item/selection animations
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PdfStudioDocumentTabStrip(
    sessions: List<DocumentSessionModel>,
    documentsById: Map<String, StudyDocumentEntity>,
    tabGroups: List<TabGroupModel>,
    activeSessionId: String?,
    closedSessionsCount: Int,
    metrics: PdfResponsiveWorkspaceMetrics,
    onActivateTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onAddFromLibrary: () -> Unit,
    onDuplicateTab: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onCloseOthers: (String) -> Unit,
    onCloseToRight: (String) -> Unit,
    onCloseUnpinned: () -> Unit,
    onCloseAll: () -> Unit,
    onReopenLastClosed: () -> Unit,
    onRequestRenameLabel: (DocumentSessionModel) -> Unit,
    onRequestColorTag: (DocumentSessionModel) -> Unit,
    onRequestMoveToGroup: (DocumentSessionModel) -> Unit,
    onOpenInSplitScreen: (DocumentSessionModel) -> Unit,
    onShowDocumentInfo: (StudyDocumentEntity) -> Unit,
    onOpenTabManager: () -> Unit = {},
    onImportFromDevice: () -> Unit = {},
    onOpenRecentHistory: () -> Unit = {},
    onDuplicateCurrentView: () -> Unit = {},
    onHideTabBar: (() -> Unit)? = null,
    onOpenTabSwitcher: (() -> Unit)? = null
) {
    val stripBg = Color(0xFF161618)
    val stripBorder = Color(0xFF2C2C2E)
    val flexcilAmber = Color(0xFFF5B731)
    val primaryText = Color(0xFFF5F5F7)
    val mutedText = Color(0xFF8E8E93)
    val listState = rememberLazyListState()
    val showLeftFade by remember { derivedStateOf { listState.canScrollBackward } }
    val showRightFade by remember { derivedStateOf { listState.canScrollForward } }

    LaunchedEffect(activeSessionId, sessions.size) {
        val idx = sessions.indexOfFirst { it.sessionId == activeSessionId }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
    }

    var contextMenuSessionId by remember { mutableStateOf<String?>(null) }
    var showAddTabMenu by remember { mutableStateOf(false) }

    Surface(
        color = stripBg,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_document_tab_strip")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onHideTabBar != null) {
                    IconButton(
                        onClick = onHideTabBar,
                        modifier = Modifier
                            .size(width = 36.dp, height = 34.dp)
                            .testTag("pdf_tab_strip_hide_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Hide document tab bar",
                            tint = mutedText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    VerticalDivider(
                        thickness = 1.dp,
                        color = stripBorder,
                        modifier = Modifier.height(22.dp)
                    )
                }

                LazyRow(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            val fadePx = 18.dp.toPx().coerceAtMost(size.width * 0.25f)
                            if (fadePx > 1f) {
                                if (showLeftFade) {
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(Color.Transparent, Color.Black),
                                            startX = 0f,
                                            endX = fadePx
                                        ),
                                        topLeft = Offset.Zero,
                                        size = Size(fadePx, size.height),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                                if (showRightFade) {
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(Color.Black, Color.Transparent),
                                            startX = size.width - fadePx,
                                            endX = size.width
                                        ),
                                        topLeft = Offset(size.width - fadePx, 0f),
                                        size = Size(fadePx, size.height),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                            }
                        },
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(sessions.size, key = { idx -> sessions[idx].sessionId }) { idx ->
                        val session = sessions[idx]
                        val doc = documentsById[session.documentId]
                        val isActive = session.sessionId == activeSessionId
                        val label = resolveTabDisplayTitle(session, doc)
                        val tagColor = session.colorTagHex.takeIf { it.isNotBlank() }
                            ?.let { parsePdfStudioHexColor(it, flexcilAmber) }
                        val activeAccent = tagColor ?: flexcilAmber
                        val capsuleShape = RoundedCornerShape(11.dp)

                        val capsuleFill by animateColorAsState(
                            targetValue = if (isActive) activeAccent.copy(alpha = 0.18f) else Color.Transparent,
                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                            label = "tabCapsuleFill"
                        )
                        val capsuleBorder by animateColorAsState(
                            targetValue = if (isActive) activeAccent.copy(alpha = 0.34f) else Color.Transparent,
                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                            label = "tabCapsuleBorder"
                        )
                        val labelColor by animateColorAsState(
                            targetValue = if (isActive) primaryText else mutedText,
                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                            label = "tabLabelColor"
                        )
                        var swipeOffsetY by remember(session.sessionId) { mutableFloatStateOf(0f) }

                        Box(
                            modifier = Modifier.animateItem(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 100.dp, max = 160.dp)
                                    .height(34.dp)
                                    .offset { IntOffset(0, swipeOffsetY.roundToInt()) }
                                    .pointerInput(session.sessionId) {
                                        val touchSlopPx = 8.dp.toPx()
                                        val closeThresholdPx = 26.dp.toPx()
                                        val maxDragUpPx = 44.dp.toPx()
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            var totalDx = 0f
                                            var totalDy = 0f
                                            var trackingVerticalSwipe = false
                                            var lastPos = down.position
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                    ?: event.changes.firstOrNull()
                                                    ?: break
                                                if (!change.pressed) {
                                                    if (trackingVerticalSwipe && swipeOffsetY <= -closeThresholdPx) {
                                                        onCloseTab(session.sessionId)
                                                    }
                                                    swipeOffsetY = 0f
                                                    break
                                                }
                                                totalDx += change.position.x - lastPos.x
                                                totalDy += change.position.y - lastPos.y
                                                lastPos = change.position
                                                if (!trackingVerticalSwipe && (abs(totalDx) > touchSlopPx || abs(totalDy) > touchSlopPx)) {
                                                    if (totalDy < 0f && abs(totalDy) > abs(totalDx) * 1.35f) {
                                                        trackingVerticalSwipe = true
                                                    } else {
                                                        swipeOffsetY = 0f
                                                        break
                                                    }
                                                }
                                                if (trackingVerticalSwipe) {
                                                    change.consume()
                                                    swipeOffsetY = totalDy.coerceIn(-maxDragUpPx, 0f)
                                                }
                                            }
                                        }
                                    }
                                    .combinedClickable(
                                        onClick = { onActivateTab(session.sessionId) },
                                        onLongClick = { contextMenuSessionId = session.sessionId }
                                    )
                                    .semantics {
                                        contentDescription = buildString {
                                            append("Document tab: ")
                                            append(label)
                                            if (session.isPinned) append(", pinned")
                                            if (session.isLocked) append(", locked")
                                            if (session.hasPendingEdits) append(", unsaved changes")
                                        }
                                    }
                                    .testTag("pdf_tab_chip_${session.sessionId}"),
                                contentAlignment = Alignment.Center
                            ) {
                                // Visual 35dp iOS capsule inside the 44dp hit-slop corridor
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(35.dp)
                                        .clip(capsuleShape)
                                        .background(capsuleFill, capsuleShape)
                                        .then(
                                            if (isActive) {
                                                Modifier
                                                    .border(0.75.dp, capsuleBorder, capsuleShape)
                                                    .testTag("pdf_tab_active_indicator_${session.sessionId}")
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                start = 10.dp,
                                                end = if (isActive) 28.dp else 10.dp
                                            ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (tagColor != null) {
                                            TabColorTagOutlineIcon(tint = tagColor)
                                        }
                                        if (session.isPinned) {
                                            TabPinOutlineIcon(
                                                tint = if (isActive) activeAccent else mutedText
                                            )
                                        }
                                        if (session.isLocked) {
                                            TabLockOutlineIcon(
                                                tint = if (isActive) activeAccent else mutedText
                                            )
                                        }
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                            color = labelColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (session.hasPendingEdits) {
                                            TabPendingEditOutlineIcon(
                                                tint = if (isActive) activeAccent else mutedText
                                            )
                                        }
                                    }
                                }

                                // Active tab only: crisp x without outlined circle, preserving 44dp vertical hit-slop
                                if (isActive) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .size(width = 28.dp, height = 34.dp)
                                            .clip(RoundedCornerShape(topEnd = 11.dp, bottomEnd = 11.dp))
                                            .clickable { onCloseTab(session.sessionId) }
                                            .semantics {
                                                role = Role.Button
                                                contentDescription = "Close tab $label"
                                            }
                                            .testTag("pdf_tab_close_${session.sessionId}")
                                    ) {
                                        TabCloseOutlineIcon(tint = primaryText.copy(alpha = 0.85f))
                                    }
                                }
                            }

                            PdfTabContextMenuDropdown(
                                expanded = contextMenuSessionId == session.sessionId,
                                session = session,
                                hasClosedTabs = closedSessionsCount > 0,
                                hasDocument = doc != null,
                                onDismiss = { contextMenuSessionId = null },
                                onActivate = { onActivateTab(session.sessionId) },
                                onCloseCurrent = { onCloseTab(session.sessionId) },
                                onCloseOthers = { onCloseOthers(session.sessionId) },
                                onCloseToRight = { onCloseToRight(session.sessionId) },
                                onCloseUnpinned = onCloseUnpinned,
                                onCloseAll = onCloseAll,
                                onReopenLastClosed = onReopenLastClosed,
                                onTogglePin = { onTogglePin(session.sessionId) },
                                onToggleLock = { onToggleLock(session.sessionId) },
                                onRenameLabel = { onRequestRenameLabel(session) },
                                onColorTag = { onRequestColorTag(session) },
                                onDuplicateView = { onDuplicateTab(session.sessionId) },
                                onMoveToGroup = { onRequestMoveToGroup(session) },
                                onSplitScreen = { onOpenInSplitScreen(session) },
                                onDocumentInfo = { doc?.let(onShowDocumentInfo) }
                            )
                        }
                        // [DEPRECATED 2026-12-15] Reason: Replaced flat full-height tabs, 2dp bottom underline, outlined circular active close button, per-tab 44dp close button, and inter-tab VerticalDividers with iOS-style 35dp capsule tabs inside 44dp hit-slop wrappers. Restore if: divider-separated flat Flexcil tabs are requested.
                    }
                }

                VerticalDivider(
                    thickness = 1.dp,
                    color = stripBorder,
                    modifier = Modifier.height(22.dp)
                )

                // Fixed trailing + Add Tab & Flexcil "N v" Tab Switcher
                Box {
                    IconButton(
                        onClick = { showAddTabMenu = true },
                        modifier = Modifier
                            .size(width = 36.dp, height = 34.dp)
                            .testTag("pdf_tab_strip_add_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.pdf_add_tab),
                            tint = flexcilAmber,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showAddTabMenu,
                        onDismissRequest = { showAddTabMenu = false }
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                            text = { Text("Open from Library") },
                            onClick = {
                                showAddTabMenu = false
                                onAddFromLibrary()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.UploadFile, contentDescription = null) },
                            text = { Text("Import from Device") },
                            onClick = {
                                showAddTabMenu = false
                                onImportFromDevice()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
                            text = { Text("Recent History") },
                            onClick = {
                                showAddTabMenu = false
                                onOpenRecentHistory()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            text = { Text(stringResource(R.string.pdf_duplicate_view)) },
                            onClick = {
                                showAddTabMenu = false
                                onDuplicateCurrentView()
                            }
                        )
                        if (closedSessionsCount > 0) {
                            HorizontalDivider()
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Restore, contentDescription = null) },
                                text = { Text("Reopen Last Closed ($closedSessionsCount)") },
                                onClick = {
                                    showAddTabMenu = false
                                    onReopenLastClosed()
                                }
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(34.dp)
                        .widthIn(min = 52.dp)
                        .combinedClickable(
                            onClick = { (onOpenTabSwitcher ?: onOpenTabManager).invoke() },
                            onLongClick = onOpenTabManager
                        )
                        .padding(horizontal = 8.dp)
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = "Open tab switcher (${sessions.size.coerceAtLeast(1)} open tabs)"
                        }
                        .testTag("pdf_tab_manager_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = sessions.size.coerceAtLeast(1).toString(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF5F5F7)
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = mutedText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = stripBorder)
        }
    }
}

/**
 * Shared 15-action context menu for Tab Strip and Tab Manager rows.
 */
@Composable
internal fun PdfTabContextMenuDropdown(
    expanded: Boolean,
    session: DocumentSessionModel,
    hasClosedTabs: Boolean,
    hasDocument: Boolean,
    onDismiss: () -> Unit,
    onActivate: () -> Unit,
    onCloseCurrent: () -> Unit,
    onCloseOthers: () -> Unit,
    onCloseToRight: () -> Unit,
    onCloseUnpinned: () -> Unit,
    onCloseAll: () -> Unit,
    onReopenLastClosed: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleLock: () -> Unit,
    onRenameLabel: () -> Unit,
    onColorTag: () -> Unit,
    onDuplicateView: () -> Unit,
    onMoveToGroup: () -> Unit,
    onSplitScreen: () -> Unit,
    onDocumentInfo: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.Tab, contentDescription = null) },
            text = { Text("Activate Tab") },
            onClick = {
                onDismiss()
                onActivate()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
            text = { Text(stringResource(R.string.pdf_duplicate_view)) },
            onClick = {
                onDismiss()
                onDuplicateView()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.Splitscreen, contentDescription = null) },
            text = { Text(stringResource(R.string.pdf_tab_split_screen)) },
            onClick = {
                onDismiss()
                onSplitScreen()
            }
        )
        HorizontalDivider()
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
            text = { Text(if (session.isPinned) stringResource(R.string.pdf_tab_unpin) else stringResource(R.string.pdf_tab_pin)) },
            onClick = {
                onDismiss()
                onTogglePin()
            }
        )
        DropdownMenuItem(
            leadingIcon = {
                Icon(
                    if (session.isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                    contentDescription = null
                )
            },
            text = { Text(if (session.isLocked) stringResource(R.string.pdf_tab_unlock) else stringResource(R.string.pdf_tab_lock)) },
            onClick = {
                onDismiss()
                onToggleLock()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
            text = { Text(stringResource(R.string.pdf_tab_rename)) },
            onClick = {
                onDismiss()
                onRenameLabel()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null) },
            text = { Text(stringResource(R.string.pdf_tab_color_tag)) },
            onClick = {
                onDismiss()
                onColorTag()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.Layers, contentDescription = null) },
            text = { Text(stringResource(R.string.pdf_tab_move_group)) },
            onClick = {
                onDismiss()
                onMoveToGroup()
            }
        )
        if (hasDocument) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                text = { Text(stringResource(R.string.pdf_tab_doc_info)) },
                onClick = {
                    onDismiss()
                    onDocumentInfo()
                }
            )
        }
        HorizontalDivider()
        if (hasClosedTabs) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Default.Restore, contentDescription = null) },
                text = { Text(stringResource(R.string.pdf_tab_reopen_closed)) },
                onClick = {
                    onDismiss()
                    onReopenLastClosed()
                }
            )
        }
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.Close, contentDescription = null) },
            text = { Text(stringResource(R.string.pdf_tab_close)) },
            onClick = {
                onDismiss()
                onCloseCurrent()
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.pdf_tab_close_others)) },
            onClick = {
                onDismiss()
                onCloseOthers()
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.pdf_tab_close_right)) },
            onClick = {
                onDismiss()
                onCloseToRight()
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.pdf_tab_close_unpinned)) },
            onClick = {
                onDismiss()
                onCloseUnpinned()
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.pdf_tab_close_all)) },
            onClick = {
                onDismiss()
                onCloseAll()
            }
        )
    }
}
