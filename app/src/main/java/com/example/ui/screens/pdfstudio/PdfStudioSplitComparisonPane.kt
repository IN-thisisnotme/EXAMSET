package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
// [DEPRECATED 2026-12-16] Reason: Split pane target/ref buttons and quick notes input restyled to native iOS primitives. Restore if: Material3 OutlinedButton/OutlinedTextField styling is restored.
// import androidx.compose.material3.OutlinedButton
// import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.ui.components.IosTextField
import com.example.ui.components.IosTintedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StudyDocumentEntity
import com.example.model.DocumentSessionModel
import com.example.model.DocumentViewerPrefs
import com.example.model.EraserSettingsConfig
import com.example.model.GlowPenSettingsConfig
import com.example.model.HighlightKind
import com.example.model.MaskTapeBox
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.PdfLinkHitbox
import com.example.model.PenPresetItem
import com.example.model.ReadingAppearance
import com.example.model.ReadingMode
import com.example.model.ShapeKind
import com.example.model.ShapeSettingsConfig
import com.example.model.SplitDirection
import com.example.model.StudioTool
import com.example.model.ZoomMode
import com.example.ui.coordinators.PageAnnotationSnapshot
import com.example.ui.theme.ExamTheme
import kotlin.math.roundToInt

@Composable
internal fun PdfStudioSplitControlBar(
    splitDirection: SplitDirection,
    canSplitSideBySide: Boolean,
    openSessions: List<DocumentSessionModel>,
    activeSessionId: String?,
    secondarySession: DocumentSessionModel?,
    documentsById: Map<String, StudyDocumentEntity>,
    isNotesMode: Boolean,
    onToggleDirection: () -> Unit,
    onSwapPanes: () -> Unit,
    onSelectSecondarySession: (String) -> Unit,
    onDuplicatePrimaryIntoSplit: () -> Unit,
    onSelectNotesMode: () -> Unit,
    onExitSplit: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    var targetMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = colors.surfaceElevated,
        border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_split_control_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(tokens.pillRadius),
                    color = colors.tealLight,
                    modifier = Modifier.heightIn(min = 34.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = "SPLIT",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.tealDark
                        )
                    }
                }

                // Target selector (Secondary PDF Tab vs Quick Notes vs Duplicate View)
                Box {
                    val targetTitle = when {
                        isNotesMode -> "Pane 2: Quick Notes"
                        secondarySession != null -> {
                            val title = secondarySession.tabLabel.ifBlank {
                                documentsById[secondarySession.documentId]?.title ?: "PDF"
                            }
                            "Pane 2: $title"
                        }
                        else -> "Choose Pane 2"
                    }
                    // [DEPRECATED 2026-12-16] Reason: Replaced OutlinedButton with borderless iOS tinted button. Restore if: Material3 OutlinedButton is restored.
                    IosTintedButton(
                        onClick = { targetMenuExpanded = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_split_target_btn")
                    ) {
                        Text(
                            text = targetTitle,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(
                        expanded = targetMenuExpanded,
                        onDismissRequest = { targetMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Quick Study Notes") },
                            leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null) },
                            onClick = {
                                targetMenuExpanded = false
                                onSelectNotesMode()
                            },
                            modifier = Modifier.testTag("pdf_split_pick_notes")
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate Active PDF View") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = {
                                targetMenuExpanded = false
                                onDuplicatePrimaryIntoSplit()
                            },
                            modifier = Modifier.testTag("pdf_split_pick_duplicate")
                        )
                        openSessions.filter { it.sessionId != activeSessionId }.forEach { sess ->
                            val label = sess.tabLabel.ifBlank {
                                documentsById[sess.documentId]?.title ?: "Document"
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "$label (p.${sess.currentPage + 1})",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                onClick = {
                                    targetMenuExpanded = false
                                    onSelectSecondarySession(sess.sessionId)
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleDirection,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_split_direction_btn")
                ) {
                    Icon(
                        imageVector = if (splitDirection == SplitDirection.VERTICAL) {
                            Icons.Default.ViewAgenda
                        } else {
                            Icons.Default.ViewColumn
                        },
                        contentDescription = if (splitDirection == SplitDirection.VERTICAL) {
                            "Switch to top and bottom split"
                        } else {
                            "Switch to side-by-side split"
                        },
                        tint = colors.inkBold
                    )
                }

                IconButton(
                    onClick = onSwapPanes,
                    enabled = !isNotesMode && secondarySession != null,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_split_swap_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "Swap split panes",
                        tint = if (!isNotesMode && secondarySession != null) colors.inkBold else colors.muted.copy(alpha = 0.4f)
                    )
                }

                TextButton(
                    onClick = onExitSplit,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_split_exit_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = colors.red, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Exit", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.red)
                }
            }

            if (splitDirection == SplitDirection.VERTICAL && !canSplitSideBySide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.amberLight)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Narrow screen: stacked split is easier to read.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.amber,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onToggleDirection,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Stack Now", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.tealDark)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PdfStudioSplitDividerHandle(
    direction: SplitDirection,
    totalExtentPx: Float,
    currentRatio: Float,
    onRatioChange: (Float) -> Unit
) {
    val colors = ExamTheme.colors
    val safeExtent = totalExtentPx.coerceAtLeast(200f)

    if (direction == SplitDirection.VERTICAL) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(16.dp)
                .fillMaxHeight()
                .background(colors.surfaceVariant)
                .pointerInput(direction, safeExtent, currentRatio) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = dragAmount / safeExtent
                        onRatioChange((currentRatio + delta).coerceIn(0.25f, 0.75f))
                    }
                }
                .testTag("pdf_split_divider")
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(42.dp)
                    .background(colors.teal.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
            )
        }
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(16.dp)
                .fillMaxWidth()
                .background(colors.surfaceVariant)
                .pointerInput(direction, safeExtent, currentRatio) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = dragAmount / safeExtent
                        onRatioChange((currentRatio + delta).coerceIn(0.25f, 0.75f))
                    }
                }
                .testTag("pdf_split_divider")
        ) {
            Box(
                modifier = Modifier
                    .height(4.dp)
                    .width(42.dp)
                    .background(colors.teal.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
internal fun PdfStudioQuickNotesSplitPane(
    notesText: String,
    primaryTitle: String,
    primaryCurrentPage: Int,
    hasOtherPdfTabs: Boolean,
    onNotesChange: (String) -> Unit,
    onSwitchBackToPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    Surface(
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier.testTag("pdf_split_notes_pane")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.EditNote, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(18.dp))
                Text(
                    text = "Quick Study Notes",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBold
                )
                // [DEPRECATED 2026-12-16] Reason: Replaced OutlinedButton with iOS tinted pill button. Restore if: Material3 OutlinedButton is restored.
                IosTintedButton(
                    onClick = {
                        val stamp = "[${primaryTitle.take(22)} p.${primaryCurrentPage + 1}] "
                        val next = if (notesText.isBlank()) stamp else "$notesText\n$stamp"
                        onNotesChange(next)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_split_notes_insert_ref_btn")
                ) {
                    Text("+ Ref p.${primaryCurrentPage + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                if (hasOtherPdfTabs) {
                    TextButton(
                        onClick = onSwitchBackToPdf,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Open PDF Tab", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            // [DEPRECATED 2026-12-16] Reason: Replaced OutlinedTextField with filled iOS well IosTextField inside weight container. Restore if: Material3 OutlinedTextField is restored.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                IosTextField(
                    value = notesText,
                    onValueChange = onNotesChange,
                    placeholder = "Jot structured summary points, Constitutional Articles, PYQ takeaways, or comparison notes alongside the PDF…",
                    singleLine = false,
                    minLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_split_notes_input")
                )
            }
        }
    }
}

@Composable
internal fun PdfStudioSecondaryDocumentPane(
    session: DocumentSessionModel,
    document: StudyDocumentEntity,
    viewerPrefs: DocumentViewerPrefs,
    annotationsByPage: Map<Int, PageAnnotationSnapshot>,
    pdfLinksByPage: Map<Int, List<PdfLinkHitbox>>,
    paneWidthPx: Int,
    activeTool: StudioTool,
    shapeVariant: ShapeKind,
    highlightVariant: HighlightKind,
    activeColorHex: String,
    strokeWidthNorm: Float,
    loadPageBitmap: suspend (StudyDocumentEntity, Int, Int) -> Bitmap?,
    onSelectPage: (Int) -> Unit,
    onZoomChange: (ZoomMode, Float) -> Unit,
    onCycleAppearance: (ReadingAppearance) -> Unit,
    onRotatePage: (Int) -> Unit,
    onMutatePage: (Int, PageAnnotationsPayload, List<MaskTapeBox>) -> Unit,
    onToggleMaskRevealOnPage: (Int, String) -> Unit,
    onUpdateCoverSheet: (com.example.model.CoverSheetState) -> Unit,
    onUpdateReadingRuler: (com.example.model.ReadingRulerState) -> Unit,
    onOpenExternalUri: (String) -> Unit,
    modifier: Modifier = Modifier,
    interactionBehavior: com.example.model.PdfInteractionBehavior? = null,
    loadPageResult: (suspend (StudyDocumentEntity, Int, Int) -> com.example.util.StudyDocPageRenderResult)? = null,
    retrySignal: Int = 0,
    onRequestUnlockDocument: ((String, Int?, String?) -> Unit)? = null,
    activePenPreset: PenPresetItem? = null,
    eraserConfig: EraserSettingsConfig = EraserSettingsConfig(),
    shapeConfig: ShapeSettingsConfig = ShapeSettingsConfig(),
    glowPenConfig: GlowPenSettingsConfig = GlowPenSettingsConfig(),
    reducedMotion: Boolean = ExamTheme.tokens.motionDurationMs(100) == 0,
    activeStickerRef: String = "STAR",
    onAutoDeselectEraser: (() -> Unit)? = null,
    onLassoSelectionChanged: ((Boolean) -> Unit)? = null,
    isPenGestureMode: Boolean = false,
    useStylusPressure: Boolean = true,
    finerPenThickness: Boolean = false,
    straightAngleCorrection: Boolean = true,
    maskingPenAnswerPopup: Boolean = true,
    referenceLinkEnabled: Boolean = true,
    annotationMarkerEnabled: Boolean = true,
    oneFingerSwipeGesture: Boolean = true,
    oneFingerSwipePen: Boolean = false,
    eraserGestureInPenMode: Boolean = false,
    touchAndHoldInPenMode: Boolean = true,
    scrollingDirectionVertical: Boolean = true,
    firstPageAlone: Boolean = true
) {
    val colors = ExamTheme.colors
    val currentPage = session.currentPage.coerceIn(0, (document.pageCount - 1).coerceAtLeast(0))
    val zoomScale = session.zoomScale.coerceIn(0.5f, 4.0f)
    val appearance = session.readingAppearance
    val readingMode = session.readingMode
    val targetWidthPx = (paneWidthPx * zoomScale).roundToInt().coerceIn(360, 1800)

    var singleBitmap by remember(document.id, currentPage, readingMode) { mutableStateOf<Bitmap?>(null) }
    var isLoadingSingle by remember(document.id, currentPage, readingMode) { mutableStateOf(false) }
    var singleError by remember(document.id, currentPage, readingMode) { mutableStateOf<String?>(null) }
    var singleDiagnostic by remember(document.id, currentPage, readingMode) {
        mutableStateOf<com.example.util.StudyDocRenderDiagnostic?>(null)
    }
    var retryNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(document.id, currentPage, targetWidthPx, readingMode, retryNonce, retrySignal) {
        if (readingMode == ReadingMode.SINGLE_PAGE) {
            isLoadingSingle = singleBitmap == null
            singleError = null
            singleDiagnostic = null
            val res = if (loadPageResult != null) {
                loadPageResult.invoke(document, currentPage, targetWidthPx)
            } else {
                val bmp = loadPageBitmap(document, currentPage, targetWidthPx)
                com.example.util.StudyDocPageRenderResult(
                    bitmap = bmp,
                    diagnostic = if (bmp == null) {
                        com.example.util.StudyDocRenderDiagnostic(
                            kind = com.example.util.StudyDocDiagnosticKind.RENDERER_CRASH,
                            message = "Failed to render page ${currentPage + 1}.",
                            pageNumber = currentPage
                        )
                    } else null
                )
            }
            if (res.bitmap != null || singleBitmap == null) {
                singleBitmap = res.bitmap
            }
            singleDiagnostic = res.diagnostic
            if (res.bitmap == null && singleBitmap == null) {
                singleError = res.diagnostic?.message
            }
            isLoadingSingle = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("pdf_secondary_split_pane")
    ) {
        // Independent Secondary Pane Header
        Surface(
            color = colors.surface,
            border = BorderStroke(0.75.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = session.tabLabel.ifBlank { document.title },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.tealDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 6.dp)
                )
                IconButton(
                    onClick = { onSelectPage((currentPage - 1).coerceAtLeast(0)) },
                    enabled = currentPage > 0,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_secondary_prev_page_btn")
                ) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Secondary pane previous page", tint = colors.inkBold)
                }
                Text(
                    text = "${currentPage + 1}/${document.pageCount}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
                IconButton(
                    onClick = { onSelectPage((currentPage + 1).coerceAtMost((document.pageCount - 1).coerceAtLeast(0))) },
                    enabled = currentPage + 1 < document.pageCount,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_secondary_next_page_btn")
                ) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Secondary pane next page", tint = colors.inkBold)
                }
                IconButton(
                    onClick = { onZoomChange(ZoomMode.CUSTOM, (zoomScale - 0.2f).coerceIn(0.5f, 4.0f)) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_secondary_zoom_out_btn")
                ) {
                    Icon(Icons.Default.ZoomOut, contentDescription = "Secondary pane zoom out", tint = colors.inkBold)
                }
                Text(
                    text = "${(zoomScale * 100).roundToInt()}%",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkMuted
                )
                IconButton(
                    onClick = { onZoomChange(ZoomMode.CUSTOM, (zoomScale + 0.2f).coerceIn(0.5f, 4.0f)) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_secondary_zoom_in_btn")
                ) {
                    Icon(Icons.Default.ZoomIn, contentDescription = "Secondary pane zoom in", tint = colors.inkBold)
                }
                IconButton(
                    onClick = { onRotatePage(currentPage) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate secondary page", tint = colors.inkBold)
                }
                IconButton(
                    onClick = {
                        val entries = ReadingAppearance.entries
                        val next = entries[(entries.indexOf(appearance) + 1) % entries.size]
                        onCycleAppearance(next)
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Palette, contentDescription = "Cycle secondary reading appearance", tint = colors.inkBold)
                }
            }
        }

        // Independent Secondary Viewport
        Box(modifier = Modifier.weight(1f)) {
            when (readingMode) {
                ReadingMode.SINGLE_PAGE -> {
                    val snap = annotationsByPage[currentPage]
                    PdfStudioCanvasView(
                        documentKey = "sec_${session.sessionId}_${document.id}_$currentPage",
                        bitmap = singleBitmap,
                        isRendering = isLoadingSingle,
                        renderError = singleError,
                        zoomScale = zoomScale,
                        initialScrollOffset = 0f,
                        activeTool = activeTool,
                        shapeVariant = shapeVariant,
                        highlightVariant = highlightVariant,
                        activeColorHex = activeColorHex,
                        strokeWidthNorm = strokeWidthNorm,
                        payload = snap?.payload ?: PageAnnotationsPayload(),
                        masks = snap?.masks ?: emptyList(),
                        viewerPrefs = viewerPrefs,
                        rotationDeg = viewerPrefs.rotationForPage(currentPage),
                        zoomMode = session.zoomMode,
                        readingAppearance = appearance,
                        brightness = session.brightness,
                        contrast = session.contrast,
                        pdfLinks = pdfLinksByPage[currentPage].orEmpty(),
                        readingRuler = viewerPrefs.readingRuler,
                        onUpdateReadingRuler = onUpdateReadingRuler,
                        onGoToInternalPage = onSelectPage,
                        onOpenExternalUri = onOpenExternalUri,
                        onZoomChange = { nextScale -> onZoomChange(ZoomMode.CUSTOM, nextScale) },
                        onRetryRender = { retryNonce++ },
                        onScrollOffsetChanged = {},
                        onMutatePage = { p, m -> onMutatePage(currentPage, p, m) },
                        onToggleMaskReveal = { maskId -> onToggleMaskRevealOnPage(currentPage, maskId) },
                        onUpdateCoverSheet = onUpdateCoverSheet,
                        interactionBehavior = interactionBehavior,
                        renderDiagnostic = singleDiagnostic,
                        onUnlockDocument = onRequestUnlockDocument?.let { unlock ->
                            { unlock(document.id, currentPage, singleDiagnostic?.message) }
                        },
                        activePenPreset = activePenPreset,
                        eraserConfig = eraserConfig,
                        shapeConfig = shapeConfig,
                        glowPenConfig = glowPenConfig,
                        reducedMotion = reducedMotion,
                        activeStickerRef = activeStickerRef,
                        onAutoDeselectEraser = onAutoDeselectEraser,
                        onLassoSelectionChanged = onLassoSelectionChanged,
                        isPenGestureMode = isPenGestureMode,
                        useStylusPressure = useStylusPressure,
                        finerPenThickness = finerPenThickness,
                        straightAngleCorrection = straightAngleCorrection,
                        maskingPenAnswerPopup = maskingPenAnswerPopup,
                        referenceLinkEnabled = referenceLinkEnabled,
                        annotationMarkerEnabled = annotationMarkerEnabled,
                        oneFingerSwipeGesture = oneFingerSwipeGesture,
                        oneFingerSwipePen = oneFingerSwipePen,
                        eraserGestureInPenMode = eraserGestureInPenMode,
                        touchAndHoldInPenMode = touchAndHoldInPenMode,
                        scrollingDirectionVertical = scrollingDirectionVertical,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                ReadingMode.CONTINUOUS -> {
                    ContinuousPdfViewport(
                        document = document,
                        currentPage = currentPage,
                        zoomScale = zoomScale,
                        zoomMode = session.zoomMode,
                        readingAppearance = appearance,
                        brightness = session.brightness,
                        contrast = session.contrast,
                        activeTool = activeTool,
                        shapeVariant = shapeVariant,
                        highlightVariant = highlightVariant,
                        activeColorHex = activeColorHex,
                        strokeWidthNorm = strokeWidthNorm,
                        viewerPrefs = viewerPrefs,
                        annotationsByPage = annotationsByPage,
                        pdfLinksByPage = pdfLinksByPage,
                        screenWidthPx = paneWidthPx,
                        loadPageBitmap = loadPageBitmap,
                        onVisiblePageTracked = { page, _, _ ->
                            if (page != currentPage) onSelectPage(page)
                        },
                        onMutatePage = onMutatePage,
                        onToggleMaskRevealOnPage = onToggleMaskRevealOnPage,
                        onUpdateCoverSheet = onUpdateCoverSheet,
                        onUpdateReadingRuler = onUpdateReadingRuler,
                        onGoToInternalPage = onSelectPage,
                        onOpenExternalUri = onOpenExternalUri,
                        onZoomChange = { nextScale -> onZoomChange(ZoomMode.CUSTOM, nextScale) },
                        sessionKey = "sec_${session.sessionId}",
                        interactionBehavior = interactionBehavior,
                        loadPageResult = loadPageResult,
                        renderRetrySignal = retrySignal,
                        onRequestUnlockDocument = onRequestUnlockDocument,
                        activePenPreset = activePenPreset,
                        eraserConfig = eraserConfig,
                        shapeConfig = shapeConfig,
                        glowPenConfig = glowPenConfig,
                        reducedMotion = reducedMotion,
                        activeStickerRef = activeStickerRef,
                        onAutoDeselectEraser = onAutoDeselectEraser,
                        onLassoSelectionChanged = onLassoSelectionChanged,
                        isPenGestureMode = isPenGestureMode,
                        useStylusPressure = useStylusPressure,
                        finerPenThickness = finerPenThickness,
                        straightAngleCorrection = straightAngleCorrection,
                        maskingPenAnswerPopup = maskingPenAnswerPopup,
                        referenceLinkEnabled = referenceLinkEnabled,
                        annotationMarkerEnabled = annotationMarkerEnabled,
                        oneFingerSwipeGesture = oneFingerSwipeGesture,
                        oneFingerSwipePen = oneFingerSwipePen,
                        eraserGestureInPenMode = eraserGestureInPenMode,
                        touchAndHoldInPenMode = touchAndHoldInPenMode,
                        scrollingDirectionVertical = scrollingDirectionVertical,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                ReadingMode.TWO_PAGE -> {
                    TwoPageSpreadViewport(
                        document = document,
                        currentPage = currentPage,
                        isExpandedWidth = paneWidthPx >= 1200,
                        zoomScale = zoomScale,
                        zoomMode = session.zoomMode,
                        readingAppearance = appearance,
                        brightness = session.brightness,
                        contrast = session.contrast,
                        activeTool = activeTool,
                        shapeVariant = shapeVariant,
                        highlightVariant = highlightVariant,
                        activeColorHex = activeColorHex,
                        strokeWidthNorm = strokeWidthNorm,
                        viewerPrefs = viewerPrefs,
                        annotationsByPage = annotationsByPage,
                        pdfLinksByPage = pdfLinksByPage,
                        screenWidthPx = paneWidthPx,
                        loadPageBitmap = loadPageBitmap,
                        onMutatePage = onMutatePage,
                        onToggleMaskRevealOnPage = onToggleMaskRevealOnPage,
                        onUpdateCoverSheet = onUpdateCoverSheet,
                        onUpdateReadingRuler = onUpdateReadingRuler,
                        onGoToInternalPage = onSelectPage,
                        onOpenExternalUri = onOpenExternalUri,
                        onZoomChange = { nextScale -> onZoomChange(ZoomMode.CUSTOM, nextScale) },
                        interactionBehavior = interactionBehavior,
                        loadPageResult = loadPageResult,
                        renderRetrySignal = retrySignal,
                        onRequestUnlockDocument = onRequestUnlockDocument,
                        activePenPreset = activePenPreset,
                        eraserConfig = eraserConfig,
                        shapeConfig = shapeConfig,
                        glowPenConfig = glowPenConfig,
                        reducedMotion = reducedMotion,
                        activeStickerRef = activeStickerRef,
                        onAutoDeselectEraser = onAutoDeselectEraser,
                        onLassoSelectionChanged = onLassoSelectionChanged,
                        isPenGestureMode = isPenGestureMode,
                        useStylusPressure = useStylusPressure,
                        finerPenThickness = finerPenThickness,
                        straightAngleCorrection = straightAngleCorrection,
                        maskingPenAnswerPopup = maskingPenAnswerPopup,
                        referenceLinkEnabled = referenceLinkEnabled,
                        annotationMarkerEnabled = annotationMarkerEnabled,
                        oneFingerSwipeGesture = oneFingerSwipeGesture,
                        oneFingerSwipePen = oneFingerSwipePen,
                        eraserGestureInPenMode = eraserGestureInPenMode,
                        touchAndHoldInPenMode = touchAndHoldInPenMode,
                        firstPageAlone = firstPageAlone,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
