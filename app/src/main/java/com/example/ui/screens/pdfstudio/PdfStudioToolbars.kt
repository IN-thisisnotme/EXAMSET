package com.example.ui.screens.pdfstudio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixOff
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pages
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AnnotationLayerKey
import com.example.model.BottomQuickActionConfig
import com.example.model.CoverSheetOrientation
import com.example.model.CoverSheetState
import com.example.model.DEFAULT_PEN_PRESETS
import com.example.model.DocumentViewerPrefs
import com.example.model.FloatingToolbarOrientation
import com.example.model.HighlightKind
import com.example.model.PdfResponsiveWorkspaceMetrics
import com.example.model.PenFamily
import com.example.model.PenPresetItem
import com.example.model.QuickActionId
import com.example.model.ShapeKind
import com.example.model.StudioTool
import com.example.model.clampFloatingCapsulePx
import com.example.model.resolveEdgeSmartPopoverPlacement
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.LocalPdfReaderTokens
import com.example.ui.theme.contrastOn
import kotlin.math.roundToInt

internal val PDF_STUDIO_COLOR_PRESETS = listOf(
    "#FACC15" to "Amber",
    "#0F766E" to "Teal",
    "#DC2626" to "Crimson",
    "#2563EB" to "Cobalt",
    "#1E293B" to "Slate"
)

internal fun parsePdfStudioHexColor(hex: String, fallback: Color): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}

/**
 * Chunk 4C: Free 2D XY Floating Annotation Capsule (Vertical <-> Horizontal, Unified Pen Presets, Full Memory).
 * - Sleek 38dp width (Vertical, <= 65% viewport H) / 40dp height (Horizontal, <= 75% viewport W)
 * - 48dp semantic touch bounds preserved cleanly without bloating the compact visual pill
 * - Zero dock-side switch button & zero boxy side sub-panels; uses edge-smart dark popovers
 */
@Composable
internal fun BoxScope.PdfStudioFloatingAnnotationToolbar(
    activeTool: StudioTool,
    shapeVariant: ShapeKind,
    highlightVariant: HighlightKind,
    activeColorHex: String,
    strokeWidthNorm: Float,
    canUndo: Boolean,
    canRedo: Boolean,
    viewerPrefs: DocumentViewerPrefs,
    showLayerPanel: Boolean,
    showCoverPanel: Boolean,
    @Suppress("UNUSED_PARAMETER") isDockedLeft: Boolean = false, // [DEPRECATED 2026-12-11] Legacy edge-docking flag retired in Chunk 4C. Restore if: edge locking is ever re-added.
    isCollapsed: Boolean,
    @Suppress("UNUSED_PARAMETER") onToggleDockedSide: () -> Unit = {}, // [DEPRECATED 2026-12-11] Legacy dock-side toggle retired in Chunk 4C. Restore if: edge dock button is ever needed.
    onToggleCollapsed: () -> Unit,
    onSelectTool: (StudioTool) -> Unit,
    onSelectShapeVariant: (ShapeKind) -> Unit,
    onSelectHighlightVariant: (HighlightKind) -> Unit,
    onSelectColorHex: (String) -> Unit,
    onSelectStrokeWidth: (Float) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleShowAll: () -> Unit,
    onToggleLayerPanel: () -> Unit,
    onToggleCoverPanel: () -> Unit,
    quickActionConfig: BottomQuickActionConfig = BottomQuickActionConfig(),
    isLandscape: Boolean = false,
    onUpdateQuickActionConfig: ((BottomQuickActionConfig) -> Unit)? = null,
    onActivePenPresetChanged: ((PenPresetItem) -> Unit)? = null
) {
    val charcoal = LocalPdfReaderTokens.current
    val density = LocalDensity.current

    // Local config mirror so stateless tests without an external state holder still work seamlessly
    var localConfig by remember { mutableStateOf(quickActionConfig) }
    LaunchedEffect(quickActionConfig) {
        localConfig = quickActionConfig
    }
    val emitConfig: (BottomQuickActionConfig) -> Unit = { next ->
        localConfig = next
        onUpdateQuickActionConfig?.invoke(next)
    }

    val mem = localConfig.resolveCapsuleLayout(isLandscape)
    var xNormState by remember(isLandscape) { mutableFloatStateOf(mem.xNorm) }
    var yNormState by remember(isLandscape) { mutableFloatStateOf(mem.yNorm) }
    LaunchedEffect(mem.xNorm, mem.yNorm) {
        xNormState = mem.xNorm
        yNormState = mem.yNorm
    }

    val orientation = mem.orientation
    val presets = localConfig.floatingCapsulePenPresets.ifEmpty { DEFAULT_PEN_PRESETS }
    val activePresetId = localConfig.floatingCapsuleActivePresetId
    val activePreset = presets.firstOrNull { it.id == activePresetId } ?: presets.first()

    var showPenConfigSheet by remember { mutableStateOf(false) }
    var showShapesPopover by remember { mutableStateOf(false) }
    var showA11yMenu by remember { mutableStateOf(false) }

    val applyPresetSelection: (PenPresetItem) -> Unit = { preset ->
        val mappedTool = preset.family.mappedStudioTool()
        val mappedHl = preset.family.mappedHighlightKind()
        onSelectTool(mappedTool)
        onSelectHighlightVariant(mappedHl)
        onSelectColorHex(preset.colorHex)
        onSelectStrokeWidth(preset.strokeWidthNorm)
        onActivePenPresetChanged?.invoke(preset)
        emitConfig(
            localConfig.copy(
                floatingCapsuleActivePresetId = preset.id,
                floatingCapsuleActiveTool = mappedTool,
                floatingCapsuleColorHex = preset.colorHex,
                floatingCapsuleStrokeWidthNorm = preset.strokeWidthNorm
            )
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
    ) {
        val stageWPx = with(density) { maxWidth.toPx() }.coerceAtLeast(120f)
        val stageHPx = with(density) { maxHeight.toPx() }.coerceAtLeast(120f)
        val marginPx = with(density) { 8.dp.toPx() }
        val defaultCapWPx = with(density) {
            if (isCollapsed) 48.dp.toPx()
            else if (orientation == FloatingToolbarOrientation.VERTICAL) 38.dp.toPx()
            else (maxWidth * 0.65f).toPx()
        }
        val defaultCapHPx = with(density) {
            if (isCollapsed) 48.dp.toPx()
            else if (orientation == FloatingToolbarOrientation.VERTICAL) (maxHeight * 0.55f).toPx()
            else 40.dp.toPx()
        }
        var measuredCapWPx by remember(isCollapsed, orientation) { mutableIntStateOf(defaultCapWPx.roundToInt()) }
        var measuredCapHPx by remember(isCollapsed, orientation) { mutableIntStateOf(defaultCapHPx.roundToInt()) }

        val effectiveW = if (measuredCapWPx > 0) measuredCapWPx.toFloat() else defaultCapWPx
        val effectiveH = if (measuredCapHPx > 0) measuredCapHPx.toFloat() else defaultCapHPx

        val clamped = clampFloatingCapsulePx(
            xNorm = xNormState,
            yNorm = yNormState,
            stageWidthPx = stageWPx,
            stageHeightPx = stageHPx,
            capsuleWidthPx = effectiveW,
            capsuleHeightPx = effectiveH,
            marginPx = marginPx
        )

        val updateFromPxDelta: (Float, Float, Boolean) -> Unit = { dx, dy, persist ->
            val minX = marginPx
            val maxX = (stageWPx - effectiveW - marginPx).coerceAtLeast(minX)
            val minY = marginPx
            val maxY = (stageHPx - effectiveH - marginPx).coerceAtLeast(minY)
            val nextLeft = (clamped.leftPx + dx).coerceIn(minX, maxX)
            val nextTop = (clamped.topPx + dy).coerceIn(minY, maxY)
            val nextXNorm = if (maxX > minX) ((nextLeft - minX) / (maxX - minX)).coerceIn(0f, 1f) else 0f
            val nextYNorm = if (maxY > minY) ((nextTop - minY) / (maxY - minY)).coerceIn(0f, 1f) else 0f
            xNormState = nextXNorm
            yNormState = nextYNorm
            if (persist) {
                emitConfig(
                    localConfig.withUpdatedCapsuleLayout(
                        xNorm = nextXNorm,
                        yNorm = nextYNorm,
                        orientation = orientation,
                        isLandscape = isLandscape
                    )
                )
            }
        }

        val drag2DModifier = Modifier.pointerInput(isLandscape, orientation, isCollapsed, stageWPx, stageHPx, effectiveW, effectiveH) {
            detectDragGestures(
                onDragStart = {
                    showPenConfigSheet = false
                    showShapesPopover = false
                },
                onDragEnd = {
                    emitConfig(
                        localConfig.withUpdatedCapsuleLayout(
                            xNorm = xNormState,
                            yNorm = yNormState,
                            orientation = orientation,
                            isLandscape = isLandscape
                        )
                    )
                },
                onDragCancel = {
                    emitConfig(
                        localConfig.withUpdatedCapsuleLayout(
                            xNorm = xNormState,
                            yNorm = yNormState,
                            orientation = orientation,
                            isLandscape = isLandscape
                        )
                    )
                }
            ) { change, dragAmount ->
                change.consume()
                updateFromPxDelta(dragAmount.x, dragAmount.y, false)
            }
        }

        val activeSwatch = parsePdfStudioHexColor(activeColorHex, charcoal.accentAmber)

        if (isCollapsed) {
            // 48dp interactive hit wrapper keeping visible pen circle at crisp 38dp
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(clamped.leftPx.roundToInt(), clamped.topPx.roundToInt()) }
                    .onSizeChanged { sz ->
                        if (sz.width > 0 && sz.height > 0) {
                            measuredCapWPx = sz.width
                            measuredCapHPx = sz.height
                        }
                    }
                    .size(48.dp)
                    .then(drag2DModifier)
                    .clickable { onToggleCollapsed() }
                    .semantics { contentDescription = "Expand floating annotation capsule (${activeTool.label})" }
                    .testTag("pdf_floating_toolbar_toggle_btn")
            ) {
                Surface(
                    shape = CircleShape,
                    color = charcoal.surfaceElevated.copy(alpha = 0.96f),
                    border = BorderStroke(1.5.dp, charcoal.accentAmber),
                    shadowElevation = 8.dp,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = toolIcon(activeTool),
                            contentDescription = null,
                            tint = charcoal.accentWarmYellow,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(5.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(activeSwatch)
                                .border(0.8.dp, charcoal.textPrimary, CircleShape)
                        )
                    }
                }
            }
            return@BoxWithConstraints
        }

        val isVertical = orientation == FloatingToolbarOrientation.VERTICAL
        val maxLenDp = if (isVertical) (maxHeight * 0.65f).coerceAtLeast(220.dp) else (maxWidth * 0.75f).coerceAtLeast(220.dp)

        // Subtle dashed divider composable
        val dashedDivider: @Composable () -> Unit = {
            if (isVertical) {
                Canvas(
                    modifier = Modifier
                        .width(22.dp)
                        .height(6.dp)
                        .padding(vertical = 2.dp)
                ) {
                    drawLine(
                        color = charcoal.border,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .width(6.dp)
                        .height(22.dp)
                        .padding(horizontal = 2.dp)
                ) {
                    drawLine(
                        color = charcoal.border,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width / 2f, size.height),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                    )
                }
            }
        }

        // Main Charcoal 2D XY Floating Capsule
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = charcoal.surfaceElevated.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, charcoal.border),
            shadowElevation = 8.dp,
            modifier = Modifier
                .offset { IntOffset(clamped.leftPx.roundToInt(), clamped.topPx.roundToInt()) }
                .onSizeChanged { sz ->
                    if (sz.width > 0 && sz.height > 0) {
                        measuredCapWPx = sz.width
                        measuredCapHPx = sz.height
                    }
                }
                .then(
                    if (isVertical) Modifier.width(38.dp).heightIn(max = maxLenDp)
                    else Modifier.height(40.dp).widthIn(max = maxLenDp)
                )
                .testTag("pdf_floating_annotation_toolbar")
        ) {
            val slotModifier = if (isVertical) {
                Modifier.fillMaxWidth().height(36.dp).minimumInteractiveComponentSize()
            } else {
                Modifier.fillMaxHeight().width(36.dp).minimumInteractiveComponentSize()
            }

            val itemsContent: @Composable () -> Unit = {
                // 1) Dedicated 2D drag handle (tap opens Accessibility Position & Controls menu)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = slotModifier
                        .then(drag2DModifier)
                        .clickable {
                            showA11yMenu = !showA11yMenu
                            if (showA11yMenu) {
                                showPenConfigSheet = false
                                showShapesPopover = false
                            }
                        }
                        .semantics {
                            contentDescription = "Reposition floating annotation capsule or open position controls"
                        }
                        .testTag("pdf_floating_toolbar_drag_handle")
                ) {
                    Icon(
                        imageVector = Icons.Default.DragIndicator,
                        contentDescription = null,
                        tint = if (showA11yMenu) charcoal.accentWarmYellow else charcoal.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // 2) Vertical <-> Horizontal orientation flip directly on capsule
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = slotModifier
                        .clip(CircleShape)
                        .clickable {
                            val toggled = orientation.toggled()
                            showPenConfigSheet = false
                            showShapesPopover = false
                            emitConfig(
                                localConfig.withUpdatedCapsuleLayout(
                                    xNorm = xNormState,
                                    yNorm = yNormState,
                                    orientation = toggled,
                                    isLandscape = isLandscape
                                )
                            )
                        }
                        .semantics {
                            contentDescription = if (isVertical) "Switch capsule to horizontal" else "Switch capsule to vertical"
                        }
                        .testTag("pdf_floating_toolbar_orientation_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = null,
                        tint = charcoal.accentWarmYellow,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // 3) Collapse button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = slotModifier
                        .clip(CircleShape)
                        .clickable {
                            showPenConfigSheet = false
                            showShapesPopover = false
                            showA11yMenu = false
                            onToggleCollapsed()
                        }
                        .semantics { contentDescription = "Collapse annotation capsule" }
                        .testTag("pdf_floating_toolbar_toggle_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.CloseFullscreen,
                        contentDescription = null,
                        tint = charcoal.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }

                dashedDivider()

                // 4) Unified Pen Categorization (Ballpoint, Fountain, Straight HL, Round HL, Mask Tape)
                presets.forEach { preset ->
                    val mappedTool = preset.family.mappedStudioTool()
                    val isSelected = activePreset.id == preset.id &&
                        activeTool == mappedTool &&
                        (preset.family != PenFamily.HIGHLIGHTER_STRAIGHT || highlightVariant == HighlightKind.BOX) &&
                        (preset.family != PenFamily.HIGHLIGHTER_ROUND || highlightVariant == HighlightKind.FREEHAND)
                    val swatchColor = parsePdfStudioHexColor(preset.colorHex, charcoal.accentAmber)

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = slotModifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) charcoal.accentMutedContainer else Color.Transparent)
                            .border(
                                width = if (isSelected) 1.2.dp else 0.dp,
                                color = if (isSelected) charcoal.accentAmber else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                if (isSelected) {
                                    showPenConfigSheet = !showPenConfigSheet
                                    showShapesPopover = false
                                    showA11yMenu = false
                                } else {
                                    showPenConfigSheet = false
                                    showShapesPopover = false
                                    applyPresetSelection(preset)
                                }
                            }
                            .semantics {
                                contentDescription = "${preset.family.label} (${preset.label})"
                            }
                            .testTag("pdf_pen_preset_${preset.id}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (preset.family == PenFamily.MASK_TAPE) 12.dp else 10.dp)
                                    .clip(if (preset.family == PenFamily.HIGHLIGHTER_STRAIGHT) RoundedCornerShape(2.dp) else CircleShape)
                                    .background(swatchColor)
                                    .border(0.8.dp, charcoal.textPrimary.copy(alpha = 0.7f), CircleShape)
                            )
                            Text(
                                text = preset.label.take(4),
                                fontSize = 8.sp,
                                lineHeight = 9.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isSelected) charcoal.accentWarmYellow else charcoal.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // + Add Pen Preset
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = slotModifier
                        .clip(CircleShape)
                        .clickable {
                            val newId = "pen_custom_${System.currentTimeMillis().toString(36)}"
                            val nextPreset = activePreset.copy(
                                id = newId,
                                label = "P${presets.size + 1}"
                            )
                            val updatedList = presets + nextPreset
                            onSelectTool(nextPreset.family.mappedStudioTool())
                            onSelectHighlightVariant(nextPreset.family.mappedHighlightKind())
                            onSelectColorHex(nextPreset.colorHex)
                            onSelectStrokeWidth(nextPreset.strokeWidthNorm)
                            onActivePenPresetChanged?.invoke(nextPreset)
                            emitConfig(
                                localConfig.copy(
                                    floatingCapsulePenPresets = updatedList,
                                    floatingCapsuleActivePresetId = newId,
                                    floatingCapsuleActiveTool = nextPreset.family.mappedStudioTool(),
                                    floatingCapsuleColorHex = nextPreset.colorHex,
                                    floatingCapsuleStrokeWidthNorm = nextPreset.strokeWidthNorm
                                )
                            )
                            showShapesPopover = false
                            showA11yMenu = false
                            showPenConfigSheet = true
                        }
                        .semantics { contentDescription = "Add custom pen preset" }
                        .testTag("pdf_add_pen_preset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = charcoal.accentAmber,
                        modifier = Modifier.size(16.dp)
                    )
                }

                dashedDivider()

                // 5) Auxiliary Tools (strictly implemented capabilities only)
                listOf(
                    StudioTool.PAN_ZOOM,
                    StudioTool.ERASER,
                    StudioTool.SHAPE_BOX,
                    StudioTool.TEXT_NOTE
                ).forEach { tool ->
                    val selected = activeTool == tool
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = slotModifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) charcoal.accentAmber else Color.Transparent)
                            .clickable {
                                if (tool == StudioTool.SHAPE_BOX && activeTool == StudioTool.SHAPE_BOX) {
                                    showShapesPopover = !showShapesPopover
                                    showPenConfigSheet = false
                                    showA11yMenu = false
                                } else {
                                    showShapesPopover = tool == StudioTool.SHAPE_BOX
                                    showPenConfigSheet = false
                                    showA11yMenu = false
                                    onSelectTool(tool)
                                    emitConfig(localConfig.copy(floatingCapsuleActiveTool = tool))
                                }
                            }
                            .semantics { contentDescription = tool.label }
                            .testTag("pdf_tool_${tool.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = if (tool == StudioTool.SHAPE_BOX) shapeKindIcon(shapeVariant) else toolIcon(tool),
                            contentDescription = null,
                            tint = if (selected) charcoal.onAccent else charcoal.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                dashedDivider()

                // 6) Undo / Redo / Visibility / Layers / Cover Sheet
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = slotModifier
                        .clip(CircleShape)
                        .clickable(enabled = canUndo) { onUndo() }
                        .semantics { contentDescription = "Undo page annotation" }
                        .testTag("pdf_undo_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Undo,
                        contentDescription = null,
                        tint = if (canUndo) charcoal.textPrimary else charcoal.disabled,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = slotModifier
                        .clip(CircleShape)
                        .clickable(enabled = canRedo) { onRedo() }
                        .semantics { contentDescription = "Redo page annotation" }
                        .testTag("pdf_redo_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Redo,
                        contentDescription = null,
                        tint = if (canRedo) charcoal.textPrimary else charcoal.disabled,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = slotModifier
                        .clip(CircleShape)
                        .clickable { onToggleShowAll() }
                        .semantics {
                            contentDescription = if (viewerPrefs.showAllAnnotations) "Hide all annotations" else "Show all annotations"
                        }
                        .testTag("pdf_master_visibility_btn")
                ) {
                    Icon(
                        imageVector = if (viewerPrefs.showAllAnnotations) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = null,
                        tint = if (viewerPrefs.showAllAnnotations) charcoal.accentWarmYellow else charcoal.danger,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = slotModifier
                        .clip(CircleShape)
                        .background(if (showLayerPanel) charcoal.accentMutedContainer else Color.Transparent)
                        .clickable { onToggleLayerPanel() }
                        .semantics { contentDescription = "Toggle annotation layers panel" }
                        .testTag("pdf_layers_panel_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = null,
                        tint = if (showLayerPanel) charcoal.accentWarmYellow else charcoal.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = slotModifier
                        .clip(CircleShape)
                        .background(if (viewerPrefs.coverSheet.enabled || showCoverPanel) charcoal.accentMutedContainer else Color.Transparent)
                        .clickable { onToggleCoverPanel() }
                        .semantics { contentDescription = "Toggle Answer-Key Cover Sheet" }
                        .testTag("pdf_cover_sheet_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ViewAgenda,
                        contentDescription = null,
                        tint = if (viewerPrefs.coverSheet.enabled || showCoverPanel) charcoal.accentWarmYellow else charcoal.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            if (isVertical) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsContent()
                }
            } else {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsContent()
                }
            }
        }

        // Edge-smart Popover Positioning Calculation
        val popoverPlacement = resolveEdgeSmartPopoverPlacement(
            capsuleLeftPx = clamped.leftPx,
            capsuleTopPx = clamped.topPx,
            capsuleWidthPx = effectiveW,
            capsuleHeightPx = effectiveH,
            stageWidthPx = stageWPx,
            stageHeightPx = stageHPx,
            orientation = orientation
        )

        val anyPopoverOpen = showPenConfigSheet || showShapesPopover || showA11yMenu
        if (anyPopoverOpen) {
            val popW = 248.dp
            val popWPx = with(density) { popW.toPx() }
            val estPopHPx = with(density) { 290.dp.toPx() }
            val gapPx = with(density) { 8.dp.toPx() }

            val rawPopX = if (isVertical) {
                if (popoverPlacement.openOnLeadingSide) clamped.leftPx - popWPx - gapPx
                else clamped.leftPx + effectiveW + gapPx
            } else {
                if (popoverPlacement.alignCrossEnd) clamped.leftPx + effectiveW - popWPx
                else clamped.leftPx
            }
            val rawPopY = if (isVertical) {
                if (popoverPlacement.alignCrossEnd) clamped.topPx + effectiveH - estPopHPx
                else clamped.topPx
            } else {
                if (popoverPlacement.openOnLeadingSide) clamped.topPx - estPopHPx - gapPx
                else clamped.topPx + effectiveH + gapPx
            }

            val popX = rawPopX.coerceIn(marginPx, (stageWPx - popWPx - marginPx).coerceAtLeast(marginPx))
            val popY = rawPopY.coerceIn(marginPx, (stageHPx - estPopHPx - marginPx).coerceAtLeast(marginPx))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = charcoal.surfaceElevated.copy(alpha = 0.98f),
                border = BorderStroke(1.dp, charcoal.border),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .offset { IntOffset(popX.roundToInt(), popY.roundToInt()) }
                    .width(popW)
                    .heightIn(max = (maxHeight * 0.72f).coerceAtLeast(200.dp))
                    .testTag(
                        when {
                            showPenConfigSheet -> "pdf_pen_config_sheet"
                            showShapesPopover -> "pdf_shapes_config_popover"
                            else -> "pdf_floating_capsule_a11y_menu"
                        }
                    )
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showPenConfigSheet) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Pen Preset (${activePreset.family.label})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = charcoal.accentWarmYellow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { showPenConfigSheet = false },
                                modifier = Modifier.size(36.dp).minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close pen config", tint = charcoal.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }

                        // Family picker row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PenFamily.entries.forEach { fam ->
                                val chosen = activePreset.family == fam
                                Surface(
                                    onClick = {
                                        val updatedPreset = activePreset.copy(
                                            family = fam,
                                            label = fam.shortCode,
                                            straightLineEnabled = fam == PenFamily.HIGHLIGHTER_STRAIGHT
                                        )
                                        val nextList = presets.map { if (it.id == activePreset.id) updatedPreset else it }
                                        onSelectTool(fam.mappedStudioTool())
                                        onSelectHighlightVariant(fam.mappedHighlightKind())
                                        onActivePenPresetChanged?.invoke(updatedPreset)
                                        emitConfig(
                                            localConfig.copy(
                                                floatingCapsulePenPresets = nextList,
                                                floatingCapsuleActiveTool = fam.mappedStudioTool()
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (chosen) charcoal.accentMutedContainer else charcoal.surfaceSubtle,
                                    border = BorderStroke(1.dp, if (chosen) charcoal.accentAmber else charcoal.border),
                                    modifier = Modifier.heightIn(min = 36.dp).minimumInteractiveComponentSize()
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                        Text(
                                            text = when (fam) {
                                                PenFamily.BALLPOINT -> "Ball"
                                                PenFamily.FOUNTAIN -> "Fount"
                                                PenFamily.HIGHLIGHTER_STRAIGHT -> "HL Box"
                                                PenFamily.HIGHLIGHTER_ROUND -> "HL Rnd"
                                                PenFamily.MASK_TAPE -> "Mask"
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (chosen) charcoal.accentWarmYellow else charcoal.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Color swatches
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PDF_STUDIO_COLOR_PRESETS.forEach { (hex, name) ->
                                val selected = activePreset.colorHex.equals(hex, ignoreCase = true)
                                val swatch = parsePdfStudioHexColor(hex, charcoal.accentAmber)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            val updatedPreset = activePreset.copy(colorHex = hex)
                                            val nextList = presets.map { if (it.id == activePreset.id) updatedPreset else it }
                                            onSelectColorHex(hex)
                                            onActivePenPresetChanged?.invoke(updatedPreset)
                                            emitConfig(
                                                localConfig.copy(
                                                    floatingCapsulePenPresets = nextList,
                                                    floatingCapsuleColorHex = hex
                                                )
                                            )
                                        }
                                        .testTag("pdf_color_${name.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(if (selected) 2.dp else 1.dp, if (selected) charcoal.accentWarmYellow else charcoal.border, CircleShape)
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Default.Check, contentDescription = name, tint = contrastOn(swatch), modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Stroke thickness slider
                        Text(
                            text = "Stroke Width: ${(activePreset.strokeWidthNorm * 1000f).roundToInt() / 10f} pt",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = charcoal.textPrimary
                        )
                        Slider(
                            value = activePreset.strokeWidthNorm.coerceIn(0.001f, 0.03f),
                            onValueChange = { w ->
                                val cleanW = w.coerceIn(0.001f, 0.03f)
                                val lbl = String.format(java.util.Locale.US, "%.1f", cleanW * 400f)
                                val updatedPreset = activePreset.copy(
                                    strokeWidthNorm = cleanW,
                                    label = if (activePreset.family == PenFamily.MASK_TAPE) "M" else lbl
                                )
                                val nextList = presets.map { if (it.id == activePreset.id) updatedPreset else it }
                                onSelectStrokeWidth(cleanW)
                                onActivePenPresetChanged?.invoke(updatedPreset)
                                emitConfig(
                                    localConfig.copy(
                                        floatingCapsulePenPresets = nextList,
                                        floatingCapsuleStrokeWidthNorm = cleanW
                                    )
                                )
                            },
                            valueRange = 0.0015f..0.03f,
                            colors = SliderDefaults.colors(thumbColor = charcoal.accentAmber, activeTrackColor = charcoal.accentAmber),
                            modifier = Modifier.testTag("pdf_pen_config_width_slider")
                        )

                        // Opacity slider
                        Text(
                            text = "Opacity: ${(activePreset.opacity * 100f).roundToInt()}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = charcoal.textPrimary
                        )
                        Slider(
                            value = activePreset.opacity.coerceIn(0.15f, 1f),
                            onValueChange = { op ->
                                val updatedPreset = activePreset.copy(opacity = op.coerceIn(0.15f, 1f))
                                val nextList = presets.map { if (it.id == activePreset.id) updatedPreset else it }
                                onActivePenPresetChanged?.invoke(updatedPreset)
                                emitConfig(localConfig.copy(floatingCapsulePenPresets = nextList))
                            },
                            valueRange = 0.15f..1f,
                            colors = SliderDefaults.colors(thumbColor = charcoal.accentAmber, activeTrackColor = charcoal.accentAmber)
                        )

                        if (presets.size > 1) {
                            OutlinedButton(
                                onClick = {
                                    val filtered = presets.filterNot { it.id == activePreset.id }
                                    val fallback = filtered.first()
                                    emitConfig(localConfig.copy(floatingCapsulePenPresets = filtered))
                                    applyPresetSelection(fallback)
                                    showPenConfigSheet = false
                                },
                                border = BorderStroke(1.dp, charcoal.danger),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = charcoal.danger),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp).testTag("pdf_pen_config_delete_btn")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Delete Preset", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (showShapesPopover) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Shapes & Stroke", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = charcoal.accentWarmYellow)
                            IconButton(
                                onClick = { showShapesPopover = false },
                                modifier = Modifier.size(36.dp).minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close shapes menu", tint = charcoal.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ShapeKind.entries.forEach { sk ->
                                val selected = shapeVariant == sk
                                Surface(
                                    onClick = { onSelectShapeVariant(sk) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) charcoal.accentMutedContainer else charcoal.surfaceSubtle,
                                    border = BorderStroke(1.dp, if (selected) charcoal.accentAmber else charcoal.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 42.dp)
                                        .testTag("pdf_shape_${sk.wireName.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(shapeKindIcon(sk), contentDescription = null, tint = if (selected) charcoal.accentWarmYellow else charcoal.textPrimary, modifier = Modifier.size(15.dp))
                                        Text(sk.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (selected) charcoal.accentWarmYellow else charcoal.textPrimary)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PDF_STUDIO_COLOR_PRESETS.forEach { (hex, name) ->
                                val selected = activeColorHex.equals(hex, ignoreCase = true)
                                val swatch = parsePdfStudioHexColor(hex, charcoal.accentAmber)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .minimumInteractiveComponentSize()
                                        .clickable { onSelectColorHex(hex) }
                                        .testTag("pdf_color_${name.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(if (selected) 2.dp else 1.dp, if (selected) charcoal.accentWarmYellow else charcoal.border, CircleShape)
                                    ) {
                                        if (selected) Icon(Icons.Default.Check, contentDescription = name, tint = contrastOn(swatch), modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(0.0025f to "Thin", 0.004f to "Med", 0.008f to "Bold").forEach { (w, lbl) ->
                                val selected = kotlin.math.abs(strokeWidthNorm - w) < 0.001f
                                Surface(
                                    onClick = { onSelectStrokeWidth(w) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) charcoal.accentAmber else charcoal.surfaceSubtle,
                                    modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("pdf_stroke_${lbl.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(lbl, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (selected) charcoal.onAccent else charcoal.textPrimary)
                                    }
                                }
                            }
                        }
                    } else {
                        // Non-drag Accessibility & Position Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Capsule Position", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = charcoal.accentWarmYellow)
                            IconButton(
                                onClick = { showA11yMenu = false },
                                modifier = Modifier.size(36.dp).minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close position controls", tint = charcoal.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }

                        val nudge: (Float, Float) -> Unit = { dx, dy ->
                            val nextCfg = localConfig.withUpdatedCapsuleLayout(
                                xNorm = (xNormState + dx).coerceIn(0f, 1f),
                                yNorm = (yNormState + dy).coerceIn(0f, 1f),
                                orientation = orientation,
                                isLandscape = isLandscape
                            )
                            xNormState = nextCfg.floatingToolbarXNorm
                            yNormState = nextCfg.floatingToolbarYNorm
                            emitConfig(nextCfg)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { nudge(0f, -0.06f) },
                                border = BorderStroke(1.dp, charcoal.border),
                                modifier = Modifier.heightIn(min = 44.dp).testTag("pdf_capsule_nudge_up")
                            ) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move capsule up", tint = charcoal.textPrimary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { nudge(-0.06f, 0f) },
                                    border = BorderStroke(1.dp, charcoal.border),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("pdf_capsule_nudge_left")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Move capsule left", tint = charcoal.textPrimary)
                                }
                                OutlinedButton(
                                    onClick = { nudge(0.06f, 0f) },
                                    border = BorderStroke(1.dp, charcoal.border),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("pdf_capsule_nudge_right")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Move capsule right", tint = charcoal.textPrimary)
                                }
                            }
                            OutlinedButton(
                                onClick = { nudge(0f, 0.06f) },
                                border = BorderStroke(1.dp, charcoal.border),
                                modifier = Modifier.heightIn(min = 44.dp).testTag("pdf_capsule_nudge_down")
                            ) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move capsule down", tint = charcoal.textPrimary)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val nextOrient = orientation.toggled()
                                emitConfig(
                                    localConfig.withUpdatedCapsuleLayout(
                                        xNorm = xNormState,
                                        yNorm = yNormState,
                                        orientation = nextOrient,
                                        isLandscape = isLandscape
                                    )
                                )
                            },
                            border = BorderStroke(1.dp, charcoal.accentAmber),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("pdf_capsule_a11y_flip_btn")
                        ) {
                            Icon(Icons.Default.SwapVert, contentDescription = null, tint = charcoal.accentWarmYellow, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isVertical) "Switch to Horizontal" else "Switch to Vertical",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = charcoal.accentWarmYellow
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                xNormState = 0.94f
                                yNormState = 0.45f
                                emitConfig(
                                    localConfig.withUpdatedCapsuleLayout(
                                        xNorm = 0.94f,
                                        yNorm = 0.45f,
                                        orientation = FloatingToolbarOrientation.VERTICAL,
                                        isLandscape = isLandscape
                                    )
                                )
                                showA11yMenu = false
                            },
                            border = BorderStroke(1.dp, charcoal.border),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("pdf_capsule_reset_pos_btn")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, tint = charcoal.textPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset Capsule Position", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = charcoal.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

// [DEPRECATED 2026-12-11] Legacy vertical-only left/right edge-locked subPanel and SwapHoriz dock toggle retained in git history; retired in Chunk 4C in favor of free 2D XY Vertical<->Horizontal Charcoal capsule + edge-smart popovers.


/**
 * Chunk 4B-2b Slim 44dp Icon-Only Bottom Dock (4 evenly spaced Flexcil controls, zero text labels).
 * Caller omits this composable when hidden so zero blank margin/space is reserved.
 */
@Composable
internal fun PdfStudioBottomQuickActionBar(
    config: BottomQuickActionConfig,
    metrics: PdfResponsiveWorkspaceMetrics,
    isAnnotationActive: Boolean,
    isSplitActive: Boolean,
    isCoverActive: Boolean,
    openTabsCount: Int,
    onAction: (QuickActionId) -> Unit,
    isInspectorActive: Boolean = false,
    isMoreActive: Boolean = false
) {
    val tokens = ExamTheme.tokens
    val charcoal = LocalPdfReaderTokens.current

    Surface(
        color = charcoal.surfaceElevated,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_bottom_quick_action_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 0.75.dp, color = charcoal.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                config.actions.forEach { action ->
                    val isHighlighted = when (action) {
                        QuickActionId.ANNOTATE -> isAnnotationActive
                        QuickActionId.NOTES_INSPECTOR -> isInspectorActive
                        QuickActionId.SPLIT_SCREEN -> isSplitActive
                        QuickActionId.RECALL_COVER -> isCoverActive
                        QuickActionId.MORE -> isMoreActive
                        else -> false
                    }
                    val actionDesc = if (action == QuickActionId.TAB_MANAGER) {
                        "${action.label} ($openTabsCount open)"
                    } else {
                        action.label
                    }
                    Surface(
                        onClick = { onAction(action) },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = if (isHighlighted) charcoal.accentMutedContainer else Color.Transparent,
                        border = if (isHighlighted) BorderStroke(1.dp, charcoal.accentAmber) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .widthIn(min = 48.dp)
                            .semantics { contentDescription = actionDesc }
                            .testTag("pdf_quick_action_${action.wireName.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = quickActionIcon(action),
                                contentDescription = actionDesc,
                                tint = if (isHighlighted) charcoal.accentWarmYellow else charcoal.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun quickActionIcon(action: QuickActionId): ImageVector = when (action) {
    QuickActionId.LIBRARY -> Icons.Default.FolderOpen
    QuickActionId.SEARCH -> Icons.Default.Search
    QuickActionId.ANNOTATE -> Icons.Default.Brush
    QuickActionId.NOTES_INSPECTOR -> Icons.AutoMirrored.Filled.LibraryBooks
    QuickActionId.BOOKMARKS_OUTLINE -> Icons.Default.Bookmarks
    QuickActionId.PAGE_NAV -> Icons.Default.GridView
    QuickActionId.EXPORT_PRINT -> Icons.Default.UploadFile
    QuickActionId.RECALL_COVER -> Icons.Default.ViewAgenda
    QuickActionId.SPLIT_SCREEN -> Icons.Default.Splitscreen
    QuickActionId.TAB_MANAGER -> Icons.Default.Tab
    QuickActionId.MORE -> Icons.AutoMirrored.Filled.MenuOpen
}

@Deprecated(
    message = "Replaced by movable/dockable PdfStudioFloatingAnnotationToolbar and PdfStudioBottomQuickActionBar in Chunk 2D.",
    replaceWith = ReplaceWith("PdfStudioFloatingAnnotationToolbar")
)
@Composable
internal fun PdfStudioToolBar(
    activeTool: StudioTool,
    shapeVariant: ShapeKind,
    highlightVariant: HighlightKind,
    activeColorHex: String,
    strokeWidthNorm: Float,
    canUndo: Boolean,
    canRedo: Boolean,
    viewerPrefs: DocumentViewerPrefs,
    showLayerPanel: Boolean,
    showCoverPanel: Boolean,
    onSelectTool: (StudioTool) -> Unit,
    onSelectShapeVariant: (ShapeKind) -> Unit,
    onSelectHighlightVariant: (HighlightKind) -> Unit,
    onSelectColorHex: (String) -> Unit,
    onSelectStrokeWidth: (Float) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleShowAll: () -> Unit,
    onToggleLayerPanel: () -> Unit,
    onToggleCoverPanel: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    Surface(
        color = colors.surface,
        border = BorderStroke(0.75.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Primary tools row + Undo / Redo / Visibility / Cover toggles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioTool.entries.forEach { tool ->
                    val selected = activeTool == tool
                    Surface(
                        onClick = { onSelectTool(tool) },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = if (selected) colors.teal else colors.surfaceVariant,
                        border = BorderStroke(1.dp, if (selected) colors.teal else colors.border),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_tool_${tool.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = toolIcon(tool),
                                contentDescription = tool.label,
                                tint = if (selected) contrastOn(colors.teal) else colors.inkBold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tool.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) contrastOn(colors.teal) else colors.inkBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_undo_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Undo,
                        contentDescription = "Undo page annotation",
                        tint = if (canUndo) colors.inkBold else colors.muted.copy(alpha = 0.45f)
                    )
                }

                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_redo_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Redo,
                        contentDescription = "Redo page annotation",
                        tint = if (canRedo) colors.inkBold else colors.muted.copy(alpha = 0.45f)
                    )
                }

                Surface(
                    onClick = onToggleShowAll,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = if (viewerPrefs.showAllAnnotations) colors.tealLight else colors.redLight,
                    border = BorderStroke(
                        1.dp,
                        if (viewerPrefs.showAllAnnotations) colors.teal else colors.red
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_master_visibility_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (viewerPrefs.showAllAnnotations) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (viewerPrefs.showAllAnnotations) "Hide all annotations" else "Show all annotations",
                            tint = if (viewerPrefs.showAllAnnotations) colors.tealDark else colors.red,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (viewerPrefs.showAllAnnotations) "Shown" else "Hidden",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (viewerPrefs.showAllAnnotations) colors.tealDark else colors.red
                        )
                    }
                }

                Surface(
                    onClick = onToggleLayerPanel,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = if (showLayerPanel) colors.navyBanner else colors.surfaceVariant,
                    border = BorderStroke(1.dp, if (showLayerPanel) colors.navyBanner else colors.border),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_layers_panel_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Layer toggles",
                            tint = if (showLayerPanel) colors.navyBannerText else colors.inkBold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Layers",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (showLayerPanel) colors.navyBannerText else colors.inkBold
                        )
                    }
                }

                Surface(
                    onClick = onToggleCoverPanel,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = if (viewerPrefs.coverSheet.enabled || showCoverPanel) colors.tealLight else colors.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (viewerPrefs.coverSheet.enabled || showCoverPanel) colors.teal else colors.border
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_cover_sheet_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewAgenda,
                            contentDescription = "Answer-Key Cover Sheet",
                            tint = if (viewerPrefs.coverSheet.enabled) colors.tealDark else colors.inkBold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Cover",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (viewerPrefs.coverSheet.enabled) colors.tealDark else colors.inkBold
                        )
                    }
                }
            }

            // Contextual options row for active drawing tool
            val showSubOptions = activeTool == StudioTool.HIGHLIGHT ||
                activeTool == StudioTool.INK ||
                activeTool == StudioTool.SHAPE_BOX ||
                activeTool == StudioTool.TEXT_NOTE ||
                activeTool == StudioTool.MASK_TAPE

            AnimatedVisibility(visible = showSubOptions) {
                Column {
                    HorizontalDivider(color = colors.borderLight, thickness = 0.6.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activeTool == StudioTool.HIGHLIGHT) {
                            HighlightKind.entries.forEach { hk ->
                                val selected = highlightVariant == hk
                                val label = if (hk == HighlightKind.BOX) "Box Highlight" else "Span Highlight"
                                Surface(
                                    onClick = { onSelectHighlightVariant(hk) },
                                    shape = RoundedCornerShape(tokens.pillRadius),
                                    color = if (selected) colors.tealLight else colors.surfaceVariant,
                                    border = BorderStroke(1.dp, if (selected) colors.teal else colors.border),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_highlight_kind_${hk.wireName.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) colors.tealDark else colors.inkBold
                                        )
                                    }
                                }
                            }
                        }

                        if (activeTool == StudioTool.SHAPE_BOX) {
                            ShapeKind.entries.forEach { sk ->
                                val selected = shapeVariant == sk
                                Surface(
                                    onClick = { onSelectShapeVariant(sk) },
                                    shape = RoundedCornerShape(tokens.pillRadius),
                                    color = if (selected) colors.tealLight else colors.surfaceVariant,
                                    border = BorderStroke(1.dp, if (selected) colors.teal else colors.border),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_shape_${sk.wireName.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = shapeKindIcon(sk),
                                            contentDescription = sk.label,
                                            tint = if (selected) colors.tealDark else colors.inkBold,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = sk.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) colors.tealDark else colors.inkBold
                                        )
                                    }
                                }
                            }
                        }

                        PDF_STUDIO_COLOR_PRESETS.forEach { (hex, name) ->
                            val selected = activeColorHex.equals(hex, ignoreCase = true)
                            val swatch = parsePdfStudioHexColor(hex, colors.teal)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { onSelectColorHex(hex) }
                                    .testTag("pdf_color_${name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) colors.inkBold else colors.border,
                                            shape = CircleShape
                                        )
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "$name selected",
                                            tint = contrastOn(swatch),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (activeTool == StudioTool.INK || activeTool == StudioTool.SHAPE_BOX || activeTool == StudioTool.HIGHLIGHT) {
                            listOf(
                                0.0025f to "Thin",
                                0.004f to "Med",
                                0.008f to "Bold"
                            ).forEach { (w, label) ->
                                val selected = kotlin.math.abs(strokeWidthNorm - w) < 0.001f
                                Surface(
                                    onClick = { onSelectStrokeWidth(w) },
                                    shape = RoundedCornerShape(tokens.pillRadius),
                                    color = if (selected) colors.navyBanner else colors.surfaceVariant,
                                    border = BorderStroke(0.8.dp, if (selected) colors.navyBanner else colors.border),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_stroke_${label.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) colors.navyBannerText else colors.inkBold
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

@Composable
internal fun PdfStudioLayerVisibilityPanel(
    viewerPrefs: DocumentViewerPrefs,
    selectedClearLayer: AnnotationLayerKey,
    onSelectClearLayer: (AnnotationLayerKey) -> Unit,
    onToggleShowAll: () -> Unit,
    onToggleLayer: (AnnotationLayerKey) -> Unit,
    onClearSelectedLayer: () -> Unit,
    onClearCurrentPage: () -> Unit,
    onOpenNotesList: (() -> Unit)? = null
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val lv = viewerPrefs.layerVisibility

    Surface(
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border),
        shape = RoundedCornerShape(tokens.cardRadius),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Annotation Layers (Non-Destructive)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "Master toggle preserves your individual layer switches.",
                        fontSize = 11.sp,
                        color = colors.inkMuted
                    )
                }
                Switch(
                    checked = viewerPrefs.showAllAnnotations,
                    onCheckedChange = { onToggleShowAll() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = contrastOn(colors.teal),
                        checkedTrackColor = colors.teal
                    ),
                    modifier = Modifier.testTag("pdf_layer_master_switch")
                )
            }

            HorizontalDivider(color = colors.borderLight)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnnotationLayerKey.entries.forEach { layer ->
                    val enabled = when (layer) {
                        AnnotationLayerKey.HIGHLIGHTS -> lv.highlights
                        AnnotationLayerKey.INK -> lv.ink
                        AnnotationLayerKey.TEXT_NOTES -> lv.textNotes
                        AnnotationLayerKey.SHAPES -> lv.shapes
                        AnnotationLayerKey.MASKS -> lv.masks
                    }
                    Surface(
                        onClick = { onToggleLayer(layer) },
                        shape = RoundedCornerShape(tokens.pillRadius),
                        color = if (enabled) colors.tealLight else colors.surfaceVariant,
                        border = BorderStroke(1.dp, if (enabled) colors.teal else colors.border),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_layer_toggle_${layer.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (enabled) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "${layer.label} visibility",
                                tint = if (enabled) colors.tealDark else colors.muted,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = layer.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (enabled) colors.tealDark else colors.muted
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.borderLight)

            Text(
                text = "Clear Page Layers (Undoable)",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkBold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnnotationLayerKey.entries.forEach { layer ->
                    val selected = selectedClearLayer == layer
                    Surface(
                        onClick = { onSelectClearLayer(layer) },
                        shape = RoundedCornerShape(tokens.pillRadius),
                        color = if (selected) colors.navyBanner else colors.surfaceVariant,
                        border = BorderStroke(0.8.dp, if (selected) colors.navyBanner else colors.border),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = layer.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) colors.navyBannerText else colors.inkBold
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onClearSelectedLayer,
                    border = BorderStroke(1.dp, colors.amber),
                    shape = RoundedCornerShape(tokens.controlRadius),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pdf_clear_selected_layer_btn")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = colors.amber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Clear ${selectedClearLayer.label}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onClearCurrentPage,
                    border = BorderStroke(1.dp, colors.red),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.red),
                    shape = RoundedCornerShape(tokens.controlRadius),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pdf_clear_page_btn")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = colors.red, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Clear Page",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.red,
                        maxLines = 1
                    )
                }
            }

            if (onOpenNotesList != null) {
                OutlinedButton(
                    onClick = onOpenNotesList,
                    border = BorderStroke(1.dp, colors.teal),
                    shape = RoundedCornerShape(tokens.controlRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pdf_open_notes_inspector_btn")
                ) {
                    Icon(Icons.Default.StickyNote2, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Open Annotated Pages & Notes List",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.tealDark
                    )
                }
            }
        }
    }
}

@Composable
internal fun PdfStudioCoverSheetPanel(
    coverSheet: CoverSheetState,
    onUpdateCoverSheet: (CoverSheetState) -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val clamped = coverSheet.clamped()

    Surface(
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border),
        shape = RoundedCornerShape(tokens.cardRadius),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Answer-Key Cover Sheet",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "Independent opaque shade to hide solutions while practicing.",
                        fontSize = 11.sp,
                        color = colors.inkMuted
                    )
                }
                Switch(
                    checked = clamped.enabled,
                    onCheckedChange = { onUpdateCoverSheet(clamped.copy(enabled = it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = contrastOn(colors.teal),
                        checkedTrackColor = colors.teal
                    ),
                    modifier = Modifier.testTag("pdf_cover_sheet_enable_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CoverSheetOrientation.entries.forEach { orient ->
                    val selected = clamped.orientation == orient
                    Surface(
                        onClick = {
                            onUpdateCoverSheet(clamped.copy(enabled = true, orientation = orient))
                        },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = if (selected) colors.tealLight else colors.surfaceVariant,
                        border = BorderStroke(1.dp, if (selected) colors.teal else colors.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pdf_cover_orient_${orient.wireName.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (orient == CoverSheetOrientation.HORIZONTAL) "Horizontal Shade" else "Vertical Shade",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) colors.tealDark else colors.inkBold
                            )
                        }
                    }
                }
            }

            Column {
                Text(
                    text = "Coverage: ${((1f - clamped.fraction) * 100f).roundToInt()}% covered (drag on page or slide)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkBold
                )
                Slider(
                    value = clamped.fraction,
                    onValueChange = { f -> onUpdateCoverSheet(clamped.copy(enabled = true, fraction = f)) },
                    valueRange = 0.1f..0.9f,
                    colors = SliderDefaults.colors(thumbColor = colors.teal, activeTrackColor = colors.teal)
                )
            }

            Column {
                Text(
                    text = "Opacity: ${(clamped.opacity * 100f).roundToInt()}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkBold
                )
                Slider(
                    value = clamped.opacity,
                    onValueChange = { op -> onUpdateCoverSheet(clamped.copy(opacity = op)) },
                    valueRange = 0.75f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = colors.teal, activeTrackColor = colors.teal)
                )
            }
        }
    }
}

private fun toolIcon(tool: StudioTool): ImageVector = when (tool) {
    StudioTool.PAN_ZOOM -> Icons.Default.PanTool
    StudioTool.HIGHLIGHT -> Icons.Default.Edit
    StudioTool.INK -> Icons.Default.Brush
    StudioTool.TEXT_NOTE -> Icons.Default.NoteAdd
    StudioTool.SHAPE_BOX -> Icons.Default.CropSquare
    StudioTool.MASK_TAPE -> Icons.Default.VisibilityOff
    StudioTool.ERASER -> Icons.Default.AutoFixOff
    StudioTool.OCR_CROP -> Icons.Default.CropFree
}

private fun shapeKindIcon(kind: ShapeKind): ImageVector = when (kind) {
    ShapeKind.RECT -> Icons.Default.CropSquare
    ShapeKind.CIRCLE -> Icons.Default.RadioButtonUnchecked
    ShapeKind.ARROW -> Icons.AutoMirrored.Filled.ArrowForward
    ShapeKind.UNDERLINE -> Icons.Default.HorizontalRule
}
