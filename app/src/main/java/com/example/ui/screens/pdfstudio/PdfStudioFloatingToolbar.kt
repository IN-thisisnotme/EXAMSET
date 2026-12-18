package com.example.ui.screens.pdfstudio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SwapVert
// [DEPRECATED 2026-12-16] Reason: Floating toolbar a11y menu controls restyled to dark iOS borderless action pills. Restore if: Material3 OutlinedButton styling is restored.
// import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
// import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.BottomQuickActionConfig
import com.example.model.DEFAULT_PEN_PRESETS
import com.example.model.EraserSettingsConfig
import com.example.model.FLOATING_TOOLBAR_CORNER_RADIUS_DP
import com.example.model.FLOATING_TOOLBAR_CROSS_AXIS_DP
import com.example.model.FLOATING_TOOLBAR_FIXED_CELL_DP
import com.example.model.FloatingToolbarOrientation
import com.example.model.GlowPenSettingsConfig
import com.example.model.HighlightKind
import com.example.model.PenFamily
import com.example.model.PenPresetItem
import com.example.model.ShapeKind
import com.example.model.ShapeSettingsConfig
import com.example.model.StudioTool
import com.example.model.clampFloatingCapsulePx
import com.example.model.reanchorFloatingCapsuleNorm
import com.example.model.resolveDockableEdgeFlags
import com.example.model.resolveEdgeSmartPopoverPlacement
import com.example.model.resolveFloatingToolbarMaxDp
import com.example.model.resolveFloatingToolbarPenRegionMaxDp
// [DEPRECATED 2026-12-14] Reason: Automatic edge snapping removed on drag release so the toolbar moves freely in 2D; restore if edge snapping returns.
// import com.example.model.snapFloatingCapsuleNearestEdge
import com.example.ui.theme.resolvePdfAnnotationUiTokens
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

internal enum class PdfAnnotationSheetKind {
    PEN_SETTINGS,
    ERASER_SETTINGS,
    SHAPE_SETTINGS,
    GLOW_PEN_SETTINGS,
    STICKER_PICKER
}

/**
 * Production-grade free-floating 2D annotation toolbar with zero edge snapping,
 * orientation-independent layout memory, realistic color-tinted pen nibs with rotated
 * thickness numbers, mode switch (Pen <-> Gesture), and slide-up settings sheet host
 * positioned cleanly beneath the draggable toolbar so the toolbar always stays accessible.
 */
@Composable
internal fun PdfStudioFloatingToolbarV2(
    activeTool: StudioTool,
    shapeVariant: ShapeKind,
    highlightVariant: HighlightKind,
    activeColorHex: String,
    strokeWidthNorm: Float,
    isCollapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    onSelectTool: (StudioTool) -> Unit,
    onSelectShapeVariant: (ShapeKind) -> Unit,
    onSelectHighlightVariant: (HighlightKind) -> Unit,
    onSelectColorHex: (String) -> Unit,
    onSelectStrokeWidth: (Float) -> Unit,
    quickActionConfig: BottomQuickActionConfig = BottomQuickActionConfig(),
    isLandscape: Boolean = false,
    onUpdateQuickActionConfig: (BottomQuickActionConfig) -> Unit = {},
    onActivePenPresetChanged: ((PenPresetItem) -> Unit)? = null,
    hasLassoSelection: Boolean = false,
    onClearPageRequested: () -> Unit = {},
    onRequestInsertImage: () -> Unit = {}
) {
    val density = LocalDensity.current
    var localConfig by remember(quickActionConfig) { mutableStateOf(quickActionConfig) }
    val uiTokens = resolvePdfAnnotationUiTokens(localConfig.floatingToolbarLightTheme)

    val layoutMem = localConfig.resolveCapsuleLayout(isLandscape)
    var isDragging by remember { mutableStateOf(false) }
    var xNormState by remember(isLandscape) { mutableFloatStateOf(layoutMem.xNorm) }
    var yNormState by remember(isLandscape) { mutableFloatStateOf(layoutMem.yNorm) }
    LaunchedEffect(isLandscape, layoutMem.xNorm, layoutMem.yNorm, isDragging) {
        if (!isDragging) {
            xNormState = layoutMem.xNorm
            yNormState = layoutMem.yNorm
        }
    }
    val orientation = layoutMem.orientation

    var activeSheet by remember { mutableStateOf<PdfAnnotationSheetKind?>(null) }
    var editingPresetId by remember { mutableStateOf<String?>(null) }
    var isCreatingNewPen by remember { mutableStateOf(false) }
    var showA11yMenu by remember { mutableStateOf(false) }
    var lastDrawingTool by remember {
        mutableStateOf(
            if (activeTool != StudioTool.PAN_ZOOM && activeTool != StudioTool.LASSO) activeTool else StudioTool.INK
        )
    }
    var isPenGestureMode by remember {
        mutableStateOf(localConfig.penGestureMode)
    }
    var modeToastText by remember { mutableStateOf<String?>(null) }
    var modeToastNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(modeToastNonce) {
        if (modeToastNonce > 0) {
            kotlinx.coroutines.delay(1400L)
            modeToastText = null
        }
    }
    val showModeToast: (String) -> Unit = { label ->
        modeToastText = label
        modeToastNonce++
    }
    val isPenSectionExpanded = !isPenGestureMode
    val penScrollState = rememberScrollState()
    val auxScrollState = rememberScrollState()

    LaunchedEffect(activeTool, localConfig.penGestureMode) {
        // [DEPRECATED 2026-12-13] Reason: ActiveTool == PAN_ZOOM no longer forces Gesture Mode; penGestureMode owns the mode state independently so Gesture tools can be deselected cleanly. Restore if: PAN_ZOOM should force gesture mode.
        isPenGestureMode = localConfig.penGestureMode
        if (!localConfig.penGestureMode &&
            activeTool != StudioTool.PAN_ZOOM &&
            activeTool != StudioTool.ERASER
        ) {
            lastDrawingTool = activeTool
        }
    }

    val emitConfig: (BottomQuickActionConfig) -> Unit = { updated ->
        localConfig = updated
        onUpdateQuickActionConfig(updated)
    }

    val presets = localConfig.floatingCapsulePenPresets.ifEmpty { DEFAULT_PEN_PRESETS }
    val activePreset = presets.firstOrNull { it.id == localConfig.floatingCapsuleActivePresetId }
        ?: presets.first()
    val editingPreset = presets.firstOrNull { it.id == editingPresetId } ?: activePreset

    val applyPresetSelection: (PenPresetItem, BottomQuickActionConfig) -> Unit = { preset, baseConfig ->
        val mappedTool = preset.family.mappedStudioTool()
        val mappedHl = preset.family.mappedHighlightKind()
        isPenGestureMode = false
        lastDrawingTool = mappedTool
        onSelectTool(mappedTool)
        onSelectHighlightVariant(mappedHl)
        onSelectColorHex(preset.colorHex)
        onSelectStrokeWidth(preset.strokeWidthNorm)
        onActivePenPresetChanged?.invoke(preset)
        emitConfig(
            baseConfig.copy(
                floatingCapsuleActivePresetId = preset.id,
                floatingCapsuleActiveTool = mappedTool,
                floatingCapsuleColorHex = preset.colorHex,
                floatingCapsuleStrokeWidthNorm = preset.strokeWidthNorm,
                penGestureMode = false
            )
        )
    }

    var pinAnchorLeftPx by remember { mutableFloatStateOf(Float.NaN) }
    var pinAnchorTopPx by remember { mutableFloatStateOf(Float.NaN) }
    var isAnchorPinnedForToggle by remember { mutableStateOf(false) }

    LaunchedEffect(isPenGestureMode) {
        if (isAnchorPinnedForToggle) {
            kotlinx.coroutines.delay(280L)
            isAnchorPinnedForToggle = false
        }
    }

    var toggleSnapshotLeftPx by remember { mutableFloatStateOf(Float.NaN) }
    var toggleSnapshotTopPx by remember { mutableFloatStateOf(Float.NaN) }

    val togglePenGestureMode: () -> Unit = {
        showA11yMenu = false
        if (toggleSnapshotLeftPx.isFinite() && toggleSnapshotTopPx.isFinite()) {
            pinAnchorLeftPx = toggleSnapshotLeftPx
            pinAnchorTopPx = toggleSnapshotTopPx
            isAnchorPinnedForToggle = true
        }
        if (isPenGestureMode) {
            if (activeTool != StudioTool.PAN_ZOOM) {
                // Step 1 in Gesture Mode: tapping toggle while a Gesture tool is active deselects it first.
                activeSheet = null
                onSelectTool(StudioTool.PAN_ZOOM)
                emitConfig(
                    localConfig.copy(
                        floatingCapsuleActiveTool = StudioTool.PAN_ZOOM,
                        penGestureMode = true
                    )
                )
            } else {
                // Step 2 in Gesture Mode (no tool active): switch Gesture Mode -> Pen Mode.
                val restoreTool = if (lastDrawingTool != StudioTool.PAN_ZOOM && lastDrawingTool != StudioTool.LASSO) {
                    lastDrawingTool
                } else {
                    activePreset.family.mappedStudioTool()
                }
                isPenGestureMode = false
                onSelectTool(restoreTool)
                emitConfig(
                    localConfig.copy(
                        floatingCapsuleActiveTool = restoreTool,
                        penGestureMode = false
                    )
                )
                showModeToast("Pen Mode")
            }
        } else {
            if (activeTool != StudioTool.PAN_ZOOM && activeTool != StudioTool.LASSO) {
                lastDrawingTool = activeTool
            }
            activeSheet = null
            isPenGestureMode = true
            onSelectTool(StudioTool.PAN_ZOOM)
            emitConfig(
                localConfig.copy(
                    floatingCapsuleActiveTool = StudioTool.PAN_ZOOM,
                    penGestureMode = true
                )
            )
            showModeToast("Gesture Mode")
        }
    }

    var stageCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var dragHandleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { stageCoords = it }
    ) {
        val stageWPx = with(density) { maxWidth.toPx() }.coerceAtLeast(120f)
        val stageHPx = with(density) { maxHeight.toPx() }.coerceAtLeast(120f)
        val marginPx = 0f
        val isVertical = orientation == FloatingToolbarOrientation.VERTICAL
        val crossAxisDp = FLOATING_TOOLBAR_CROSS_AXIS_DP.dp
        val cellMainDp = FLOATING_TOOLBAR_FIXED_CELL_DP.dp
        val cornerRadiusDp = FLOATING_TOOLBAR_CORNER_RADIUS_DP.dp
        val stageMainAxisDp = if (isVertical) maxHeight.value else maxWidth.value
        val maxTotalDp = resolveFloatingToolbarMaxDp(stageMainAxisDp).dp
        val fixedChromeDp = if (isPenSectionExpanded) 104f else 100f
        val availableScrollDp = (maxTotalDp.value - fixedChromeDp).coerceAtLeast(88f)
        val maxPenRegionDp = minOf(
            resolveFloatingToolbarPenRegionMaxDp(stageMainAxisDp),
            availableScrollDp * 0.52f
        ).coerceAtLeast(FLOATING_TOOLBAR_FIXED_CELL_DP).dp

        val defaultCapWPx = with(density) {
            if (isVertical) crossAxisDp.toPx() else maxTotalDp.toPx()
        }
        val defaultCapHPx = with(density) {
            if (isVertical) maxTotalDp.toPx() else crossAxisDp.toPx()
        }
        var measuredCapWPx by remember(orientation) { mutableIntStateOf(defaultCapWPx.roundToInt()) }
        var measuredCapHPx by remember(orientation) { mutableIntStateOf(defaultCapHPx.roundToInt()) }
        val effectiveW = if (measuredCapWPx > 0) measuredCapWPx.toFloat() else defaultCapWPx
        val effectiveH = if (measuredCapHPx > 0) measuredCapHPx.toFloat() else defaultCapHPx

        val verticalBottomVisibleExtentPx = with(density) { (1.dp + cellMainDp + 2.dp).toPx() }
        val maxBottomVisiblePx = if (isVertical) verticalBottomVisibleExtentPx else null

        val clamped = clampFloatingCapsulePx(
            xNorm = xNormState,
            yNorm = yNormState,
            stageWidthPx = stageWPx,
            stageHeightPx = stageHPx,
            capsuleWidthPx = effectiveW,
            capsuleHeightPx = effectiveH,
            marginPx = marginPx,
            maxBottomVisibleHeightPx = maxBottomVisiblePx
        )

        val verticalClampHeightPx = if (isVertical) {
            verticalBottomVisibleExtentPx.coerceIn(24f, effectiveH)
        } else {
            effectiveH
        }
        val resolvedLeftPx = if (isAnchorPinnedForToggle && pinAnchorLeftPx.isFinite()) {
            val maxL = (stageWPx - effectiveW - marginPx).coerceAtLeast(marginPx)
            pinAnchorLeftPx.coerceIn(marginPx, maxL)
        } else {
            clamped.leftPx
        }
        val resolvedTopPx = if (isAnchorPinnedForToggle && pinAnchorTopPx.isFinite()) {
            val maxT = (stageHPx - verticalClampHeightPx - marginPx).coerceAtLeast(marginPx)
            pinAnchorTopPx.coerceIn(marginPx, maxT)
        } else {
            clamped.topPx
        }

        SideEffect {
            if (!isAnchorPinnedForToggle) {
                toggleSnapshotLeftPx = clamped.leftPx
                toggleSnapshotTopPx = clamped.topPx
            }
        }

        val latestStageW by rememberUpdatedState(stageWPx)
        val latestStageH by rememberUpdatedState(stageHPx)
        val latestEffectiveW by rememberUpdatedState(effectiveW)
        val latestEffectiveH by rememberUpdatedState(effectiveH)
        val latestVerticalBottomVisiblePx by rememberUpdatedState(verticalBottomVisibleExtentPx)
        val latestMarginPx by rememberUpdatedState(marginPx)
        val latestOrientation by rememberUpdatedState(orientation)
        val latestIsLandscape by rememberUpdatedState(isLandscape)
        val latestLocalConfig by rememberUpdatedState(localConfig)
        val latestEmitConfig by rememberUpdatedState(emitConfig)
        val latestTogglePenGestureMode by rememberUpdatedState(togglePenGestureMode)

        // [DEPRECATED 2026-12-12] Reason: Keying pointerInput on stage/capsule dimensions and reading captured clamped.leftPx/topPx caused stale origin + local-coordinate oscillation/snap-back during drag. Restore if: reverting to raw local drag deltas.
        // Single-surface dual-purpose Pencil gesture handler:
        // - Tap (within touchSlop before long-press): deselect active Gesture tool, or toggle Pen Mode <-> Gesture Mode
        // - Long-press (within touchSlop): toggle Toolbar Position & Theme menu
        // - Drag (beyond touchSlop): smooth 2D move in stationary stage coordinates with zero edge snapping or orientation switching
        val pencilTouchModifier = Modifier
            .onGloballyPositioned { dragHandleCoords = it }
            .pointerInput(Unit) {
                fun resolveStageFinger(localPos: Offset): Offset? {
                    val sc = stageCoords?.takeIf { it.isAttached } ?: return null
                    val dc = dragHandleCoords?.takeIf { it.isAttached } ?: return null
                    return runCatching { sc.localPositionOf(dc, localPos) }.getOrNull()
                }

                fun resolveClampMaxY(minY: Float): Float {
                    val vH = if (latestOrientation == FloatingToolbarOrientation.VERTICAL) {
                        latestVerticalBottomVisiblePx.coerceIn(24f, latestEffectiveH)
                    } else {
                        latestEffectiveH
                    }
                    return (latestStageH - vH - minY).coerceAtLeast(minY)
                }

                fun persistDraggedPosition() {
                    isDragging = false
                    val minX = latestMarginPx
                    val maxX = (latestStageW - latestEffectiveW - minX).coerceAtLeast(minX)
                    val minY = latestMarginPx
                    val maxY = resolveClampMaxY(minY)
                    val curLeft = (minX + xNormState * (maxX - minX)).coerceIn(minX, maxX)
                    val curTop = (minY + yNormState * (maxY - minY)).coerceIn(minY, maxY)
                    val cleanXNorm = if (maxX > minX) ((curLeft - minX) / (maxX - minX)).coerceIn(0f, 1f) else 0f
                    val cleanYNorm = if (maxY > minY) ((curTop - minY) / (maxY - minY)).coerceIn(0f, 1f) else 0f
                    // [DEPRECATED 2026-12-14] Reason: Removed snapFloatingCapsuleNearestEdge and automatic VERTICAL<->HORIZONTAL orientation flip on drag release; toolbar now remains freely positioned wherever released. Restore if: edge snapping on release is requested again.
                    // val snapped = snapFloatingCapsuleNearestEdge(...)
                    xNormState = cleanXNorm
                    yNormState = cleanYNorm
                    latestEmitConfig(
                        latestLocalConfig.withUpdatedCapsuleLayout(
                            xNorm = cleanXNorm,
                            yNorm = cleanYNorm,
                            orientation = latestOrientation,
                            isLandscape = latestIsLandscape
                        )
                    )
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val touchSlop = viewConfiguration.touchSlop
                    val longPressMs = viewConfiguration.longPressTimeoutMillis
                    val downUptimeMs = down.uptimeMillis
                    var lastEventUptimeMs = downUptimeMs
                    var dragged = false
                    var longPressed = false
                    var startLeftPx = 0f
                    var startTopPx = 0f
                    var startStageFinger: Offset? = null
                    var prevLocalPos = down.position
                    var cumulativeLocalDelta = Offset.Zero

                    try {
                        while (true) {
                            val event = if (!dragged && !longPressed) {
                                val remainingMs = (downUptimeMs + longPressMs - lastEventUptimeMs).coerceAtLeast(1L)
                                withTimeoutOrNull(remainingMs) { awaitPointerEvent() }
                            } else {
                                awaitPointerEvent()
                            }

                            if (event == null) {
                                longPressed = true
                                showA11yMenu = !showA11yMenu
                                if (showA11yMenu) activeSheet = null
                                continue
                            }

                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                            if (change != null) {
                                lastEventUptimeMs = change.uptimeMillis
                            }
                            if (change == null || !change.pressed) {
                                val heldMs = (change?.uptimeMillis ?: lastEventUptimeMs) - downUptimeMs
                                if (dragged) {
                                    persistDraggedPosition()
                                } else if (!longPressed && heldMs >= longPressMs) {
                                    longPressed = true
                                    showA11yMenu = !showA11yMenu
                                    if (showA11yMenu) activeSheet = null
                                } else if (!longPressed) {
                                    latestTogglePenGestureMode()
                                }
                                break
                            }

                            if (!dragged) {
                                val dist = (change.position - down.position).getDistance()
                                prevLocalPos = change.position
                                if (dist > touchSlop) {
                                    dragged = true
                                    isDragging = true
                                    isAnchorPinnedForToggle = false
                                    showA11yMenu = false
                                    val minX = latestMarginPx
                                    val maxX = (latestStageW - latestEffectiveW - minX).coerceAtLeast(minX)
                                    val minY = latestMarginPx
                                    val maxY = resolveClampMaxY(minY)
                                    startLeftPx = (minX + xNormState * (maxX - minX)).coerceIn(minX, maxX)
                                    startTopPx = (minY + yNormState * (maxY - minY)).coerceIn(minY, maxY)
                                    startStageFinger = resolveStageFinger(down.position)
                                    cumulativeLocalDelta = change.position - down.position
                                    change.consume()
                                }
                            } else {
                                val stepDelta = change.position - prevLocalPos
                                prevLocalPos = change.position
                                change.consume()
                                val minX = latestMarginPx
                                val maxX = (latestStageW - latestEffectiveW - minX).coerceAtLeast(minX)
                                val minY = latestMarginPx
                                val maxY = resolveClampMaxY(minY)
                                val currentStageFinger = resolveStageFinger(change.position)
                                val originFinger = startStageFinger
                                val totalDelta = if (originFinger != null && currentStageFinger != null) {
                                    currentStageFinger - originFinger
                                } else {
                                    cumulativeLocalDelta += stepDelta
                                    cumulativeLocalDelta
                                }
                                val nextLeft = (startLeftPx + totalDelta.x).coerceIn(minX, maxX)
                                val nextTop = (startTopPx + totalDelta.y).coerceIn(minY, maxY)
                                xNormState = if (maxX > minX) ((nextLeft - minX) / (maxX - minX)).coerceIn(0f, 1f) else 0f
                                yNormState = if (maxY > minY) ((nextTop - minY) / (maxY - minY)).coerceIn(0f, 1f) else 0f
                            }
                        }
                    } finally {
                        if (dragged && isDragging) {
                            persistDraggedPosition()
                        } else {
                            isDragging = false
                        }
                    }
                }
            }

        // Slide-up settings panel layer rendered BELOW the floating toolbar zIndex
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f),
            contentAlignment = Alignment.BottomCenter
        ) {
            PdfStudioAnnotationSettingsSheetHost(
                sheetKind = activeSheet,
                tokens = uiTokens,
                isLightTheme = localConfig.floatingToolbarLightTheme,
                editingPreset = editingPreset,
                canDeletePreset = presets.size > 1,
                isNewPenCreation = isCreatingNewPen,
                recentColors = localConfig.recentColors,
                eraserConfig = localConfig.eraserConfig,
                shapeConfig = localConfig.shapeConfig.copy(shapeKind = shapeVariant),
                glowPenConfig = localConfig.glowPenConfig,
                activeStickerRef = localConfig.activeStickerRef,
                onDismiss = {
                    activeSheet = null
                    isCreatingNewPen = false
                },
                onUpdatePreset = { updatedPreset ->
                    val nextList = presets.map { if (it.id == updatedPreset.id) updatedPreset else it }
                    val updatedRecent = if (updatedPreset.colorHex != editingPreset.colorHex) {
                        (listOf(updatedPreset.colorHex) + localConfig.recentColors.filterNot {
                            it.equals(updatedPreset.colorHex, ignoreCase = true)
                        }).take(14)
                    } else {
                        localConfig.recentColors
                    }
                    onSelectTool(updatedPreset.family.mappedStudioTool())
                    onSelectHighlightVariant(updatedPreset.family.mappedHighlightKind())
                    onSelectColorHex(updatedPreset.colorHex)
                    onSelectStrokeWidth(updatedPreset.strokeWidthNorm)
                    onActivePenPresetChanged?.invoke(updatedPreset)
                    emitConfig(
                        localConfig.copy(
                            floatingCapsulePenPresets = nextList,
                            floatingCapsuleActivePresetId = updatedPreset.id,
                            floatingCapsuleActiveTool = updatedPreset.family.mappedStudioTool(),
                            floatingCapsuleColorHex = updatedPreset.colorHex,
                            floatingCapsuleStrokeWidthNorm = updatedPreset.strokeWidthNorm,
                            recentColors = updatedRecent
                        )
                    )
                },
                onConfirmAddNewPreset = {
                    // Preset already added cleanly upon '+' tap; closing keeps it saved
                    isCreatingNewPen = false
                    activeSheet = null
                },
                onDeletePreset = { targetId ->
                    if (presets.size > 1) {
                        val filtered = presets.filterNot { it.id == targetId }
                        val fallback = filtered.first()
                        // One emit, so the removal and the new selection cannot overwrite each other.
                        applyPresetSelection(fallback, localConfig.copy(floatingCapsulePenPresets = filtered))
                    }
                    activeSheet = null
                    isCreatingNewPen = false
                },
                onUpdateEraserConfig = { nextEraser: EraserSettingsConfig ->
                    emitConfig(localConfig.copy(eraserConfig = nextEraser))
                },
                onClearPage = {
                    onClearPageRequested()
                    activeSheet = null
                },
                onUpdateShapeConfig = { nextShape: ShapeSettingsConfig ->
                    onSelectShapeVariant(nextShape.shapeKind)
                    onSelectColorHex(nextShape.strokeColorHex)
                    onSelectStrokeWidth(nextShape.strokeWidthNorm)
                    emitConfig(
                        localConfig.copy(
                            shapeConfig = nextShape,
                            floatingCapsuleColorHex = nextShape.strokeColorHex,
                            floatingCapsuleStrokeWidthNorm = nextShape.strokeWidthNorm
                        )
                    )
                },
                onUpdateGlowPenConfig = { nextGlow: GlowPenSettingsConfig ->
                    val updatedRecent = if (!nextGlow.colorHex.equals(localConfig.glowPenConfig.colorHex, ignoreCase = true)) {
                        (listOf(nextGlow.colorHex) + localConfig.recentColors.filterNot {
                            it.equals(nextGlow.colorHex, ignoreCase = true)
                        }).take(14)
                    } else {
                        localConfig.recentColors
                    }
                    onSelectColorHex(nextGlow.colorHex)
                    onSelectStrokeWidth(nextGlow.strokeWidthNorm)
                    emitConfig(
                        localConfig.copy(
                            glowPenConfig = nextGlow,
                            floatingCapsuleColorHex = nextGlow.colorHex,
                            floatingCapsuleStrokeWidthNorm = nextGlow.strokeWidthNorm,
                            recentColors = updatedRecent
                        )
                    )
                },
                onSelectSticker = { stickerId ->
                    onSelectTool(StudioTool.STICKER)
                    emitConfig(
                        localConfig.copy(
                            activeStickerRef = stickerId,
                            floatingCapsuleActiveTool = StudioTool.STICKER
                        )
                    )
                    activeSheet = null
                }
            )
        }

        // Floating Toolbar Layer ALWAYS above settings panels, clipped cleanly at stage bounds so off-stage bottom tools never cover BottomDockSlot
        Box(modifier = Modifier.fillMaxSize().clipToBounds().zIndex(3f)) {
            // [DEPRECATED 2026-12-12] Reason: Extra floating toolbar collapse-to-circle toggle (isCollapsed / pdf_floating_toolbar_toggle_btn) removed per Chunk 4C-2; top golden Pencil toggles Pen Mode <-> Gesture Mode instead. Restore if: separate circle collapse is needed.
            // if (isCollapsed) { ... }

            val dottedDivider: @Composable () -> Unit = {
                val dotColor = if (localConfig.floatingToolbarLightTheme) {
                    Color.Black.copy(alpha = 0.24f)
                } else {
                    Color.White.copy(alpha = 0.28f)
                }
                if (isVertical) {
                    Canvas(
                        modifier = Modifier
                            .padding(vertical = 1.dp)
                            .width(20.dp)
                            .height(2.dp)
                    ) {
                        val count = 6
                        val r = 0.85.dp.toPx()
                        val step = (size.width - r * 2f) / (count - 1).coerceAtLeast(1)
                        val cy = size.height * 0.5f
                        for (i in 0 until count) {
                            drawCircle(color = dotColor, radius = r, center = Offset(r + step * i, cy))
                        }
                    }
                } else {
                    Canvas(
                        modifier = Modifier
                            .padding(horizontal = 1.dp)
                            .width(2.dp)
                            .height(20.dp)
                    ) {
                        val count = 6
                        val r = 0.85.dp.toPx()
                        val step = (size.height - r * 2f) / (count - 1).coerceAtLeast(1)
                        val cx = size.width * 0.5f
                        for (i in 0 until count) {
                            drawCircle(color = dotColor, radius = r, center = Offset(cx, r + step * i))
                        }
                    }
                }
            }

            val fixedCellModifier = if (isVertical) {
                Modifier.width(crossAxisDp).height(cellMainDp)
            } else {
                Modifier.width(cellMainDp).height(crossAxisDp)
            }

            // [DEPRECATED 2026-12-12] Reason: Separate 6-dot DragIndicator (pdf_floating_toolbar_drag_handle), pdf_mode_switch_btn, and pdf_floating_toolbar_toggle_btn slots retired in Chunk 4C-2; single top golden Pencil performs tap = Pen <-> Gesture and drag = 2D move. Restore if: separate drag handle or collapse button is needed.

            val pencilSlot: @Composable () -> Unit = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = fixedCellModifier
                        .systemGestureExclusion()
                        .then(pencilTouchModifier)
                        .semantics(mergeDescendants = true) {
                            contentDescription = if (isPenSectionExpanded) {
                                "Pen mode active; tap for gesture mode, drag to move toolbar, long press for position and theme menu"
                            } else if (activeTool != StudioTool.PAN_ZOOM) {
                                "Gesture mode tool active; tap to deselect tool, drag to move toolbar, long press for position and theme menu"
                            } else {
                                "Gesture mode active; tap for pen mode, drag to move toolbar, long press for position and theme menu"
                            }
                            stateDescription = if (isPenSectionExpanded) "Pen mode" else "Gesture mode"
                            onClick(label = if (isPenSectionExpanded) "Switch to gesture mode" else "Switch to pen mode") {
                                togglePenGestureMode()
                                true
                            }
                            customActions = listOf(
                                CustomAccessibilityAction("Toolbar position and theme menu") {
                                    showA11yMenu = !showA11yMenu
                                    if (showA11yMenu) activeSheet = null
                                    true
                                }
                            )
                        }
                        .testTag("pdf_floating_toolbar_pencil_btn")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(uiTokens.iconHighlightSquare)
                    ) {
                        ModeSwitchVectorIcon(
                            isPenMode = isPenSectionExpanded,
                            tint = if (isPenSectionExpanded) Color(0xFFFACC15) else uiTokens.amberAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            val penPresetsContent: @Composable () -> Unit = {
                presets.forEach { preset ->
                    val mappedTool = preset.family.mappedStudioTool()
                    val isSelected = !isPenGestureMode &&
                        activePreset.id == preset.id &&
                        activeTool == mappedTool
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = fixedCellModifier
                            .clipToBounds()
                            .clickable {
                                showA11yMenu = false
                                if (isSelected) {
                                    editingPresetId = preset.id
                                    isCreatingNewPen = false
                                    activeSheet = if (activeSheet == PdfAnnotationSheetKind.PEN_SETTINGS) null else PdfAnnotationSheetKind.PEN_SETTINGS
                                } else {
                                    activeSheet = null
                                    isCreatingNewPen = false
                                    applyPresetSelection(preset, localConfig)
                                }
                            }
                            .semantics {
                                contentDescription = "${preset.family.label} ${formatPenThicknessBadge(preset.family, preset.strokeWidthNorm)}"
                            }
                            .testTag("pdf_pen_preset_${preset.id}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    // Selection emphasis is drawn inside the icon (reach rule); no layout-level scaling.
                                    scaleX = 1f
                                    scaleY = 1f
                                    transformOrigin = if (isVertical) TransformOrigin(0f, 0.5f) else TransformOrigin(0.5f, 1f)
                                }
                        ) {
                            PenNibIllustrationCanvas(
                                family = preset.family,
                                colorHex = preset.colorHex,
                                thicknessText = formatPenThicknessBadge(preset.family, preset.strokeWidthNorm),
                                verticalCapsule = isVertical,
                                selected = isSelected,
                                straightLineEnabled = preset.straightLineEnabled,
                                isLightSurface = localConfig.floatingToolbarLightTheme,
                                surfaceColor = uiTokens.toolbarSurface,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        // [DEPRECATED 2026-12-14] Reason: Replaced TopEnd dash indicator with an attached ruler graphic drawn directly on each pen tool icon in PenNibIllustrationCanvas. Restore if: corner dash is desired.
                        // if (preset.straightLineEnabled) { Box(...) }
                    }
                }

                // + Add New Pen slot -> faint rounded square background only behind '+' and 'Image'
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = fixedCellModifier
                        .clickable {
                            showA11yMenu = false
                            val newId = "pen_custom_${System.currentTimeMillis().toString(36)}"
                            val nextPreset = activePreset.copy(id = newId, label = "P${presets.size + 1}")
                            val updatedList = presets + nextPreset
                            val mappedTool = nextPreset.family.mappedStudioTool()
                            isPenGestureMode = false
                            lastDrawingTool = mappedTool
                            onSelectTool(mappedTool)
                            onSelectHighlightVariant(nextPreset.family.mappedHighlightKind())
                            onSelectColorHex(nextPreset.colorHex)
                            onSelectStrokeWidth(nextPreset.strokeWidthNorm)
                            onActivePenPresetChanged?.invoke(nextPreset)
                            emitConfig(
                                localConfig.copy(
                                    floatingCapsulePenPresets = updatedList,
                                    floatingCapsuleActivePresetId = newId,
                                    floatingCapsuleActiveTool = mappedTool,
                                    floatingCapsuleColorHex = nextPreset.colorHex,
                                    floatingCapsuleStrokeWidthNorm = nextPreset.strokeWidthNorm,
                                    penGestureMode = false
                                )
                            )
                            editingPresetId = newId
                            isCreatingNewPen = true
                            activeSheet = PdfAnnotationSheetKind.PEN_SETTINGS
                        }
                        .semantics { contentDescription = "Add new pen" }
                        .testTag("pdf_add_pen_preset_btn")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(uiTokens.iconHighlightSquare)
                    ) {
                        ThinPlusIcon(
                            tint = uiTokens.textPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            val fixedTools = listOf(
                StudioTool.ERASER,
                StudioTool.SHAPE_BOX,
                StudioTool.LASSO,
                StudioTool.STICKER,
                StudioTool.TEXT_NOTE,
                StudioTool.GLOW_PEN,
                StudioTool.TEXT_BOX,
                StudioTool.IMAGE
            )

            val auxToolsContent: @Composable () -> Unit = {
                fixedTools.forEach { tool ->
                    val renderToolCell: @Composable () -> Unit = {
                        val selected = activeTool == tool
                        val tint = if (selected) uiTokens.amberAccent else uiTokens.textPrimary
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = fixedCellModifier
                                .clickable {
                                    showA11yMenu = false
                                    when (tool) {
                                        StudioTool.ERASER -> {
                                            isPenGestureMode = false
                                            if (selected) {
                                                activeSheet = if (activeSheet == PdfAnnotationSheetKind.ERASER_SETTINGS) null else PdfAnnotationSheetKind.ERASER_SETTINGS
                                            } else {
                                                activeSheet = null
                                                onSelectTool(tool)
                                                emitConfig(localConfig.copy(floatingCapsuleActiveTool = tool, penGestureMode = false))
                                            }
                                        }
                                        StudioTool.SHAPE_BOX -> {
                                            if (selected) {
                                                activeSheet = if (activeSheet == PdfAnnotationSheetKind.SHAPE_SETTINGS) null else PdfAnnotationSheetKind.SHAPE_SETTINGS
                                            } else {
                                                onSelectTool(tool)
                                                // Entering the Shapes tool always starts in Auto (not Rectangle).
                                                onSelectShapeVariant(ShapeKind.AUTO)
                                                emitConfig(
                                                    localConfig.copy(
                                                        floatingCapsuleActiveTool = tool,
                                                        penGestureMode = isPenGestureMode,
                                                        shapeConfig = localConfig.shapeConfig.copy(shapeKind = ShapeKind.AUTO)
                                                    )
                                                )
                                                activeSheet = PdfAnnotationSheetKind.SHAPE_SETTINGS
                                            }
                                        }
                                        StudioTool.GLOW_PEN -> {
                                            if (selected) {
                                                activeSheet = if (activeSheet == PdfAnnotationSheetKind.GLOW_PEN_SETTINGS) null else PdfAnnotationSheetKind.GLOW_PEN_SETTINGS
                                            } else {
                                                activeSheet = null
                                                val glowCfg = localConfig.glowPenConfig
                                                onSelectTool(tool)
                                                onSelectColorHex(glowCfg.colorHex)
                                                onSelectStrokeWidth(glowCfg.strokeWidthNorm)
                                                emitConfig(
                                                    localConfig.copy(
                                                        floatingCapsuleActiveTool = tool,
                                                        penGestureMode = isPenGestureMode,
                                                        floatingCapsuleColorHex = glowCfg.colorHex,
                                                        floatingCapsuleStrokeWidthNorm = glowCfg.strokeWidthNorm
                                                    )
                                                )
                                            }
                                        }
                                        StudioTool.IMAGE -> {
                                            activeSheet = null
                                            onSelectTool(tool)
                                            emitConfig(localConfig.copy(floatingCapsuleActiveTool = tool, penGestureMode = isPenGestureMode))
                                            onRequestInsertImage()
                                        }
                                        StudioTool.STICKER -> {
                                            onSelectTool(tool)
                                            emitConfig(localConfig.copy(floatingCapsuleActiveTool = tool, penGestureMode = isPenGestureMode))
                                            activeSheet = if (selected && activeSheet == PdfAnnotationSheetKind.STICKER_PICKER) null else PdfAnnotationSheetKind.STICKER_PICKER
                                        }
                                        StudioTool.LASSO -> {
                                            activeSheet = null
                                            onSelectTool(tool)
                                            emitConfig(localConfig.copy(floatingCapsuleActiveTool = tool, penGestureMode = isPenGestureMode))
                                        }
                                        else -> {
                                            activeSheet = null
                                            onSelectTool(tool)
                                            emitConfig(localConfig.copy(floatingCapsuleActiveTool = tool, penGestureMode = isPenGestureMode))
                                        }
                                    }
                                }
                                .semantics { contentDescription = tool.label }
                                .testTag("pdf_tool_${tool.name.lowercase()}")
                        ) {
                            val iconModifier = if (tool == StudioTool.IMAGE) {
                                Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) uiTokens.amberMutedContainer else uiTokens.iconHighlightSquare)
                            } else if (selected) {
                                Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(uiTokens.amberMutedContainer)
                            } else {
                                Modifier.size(26.dp)
                            }
                            val cellBg = if (selected) uiTokens.amberMutedContainer else uiTokens.toolbarSurface
                            Box(contentAlignment = Alignment.Center, modifier = iconModifier) {
                                when (tool) {
                                    StudioTool.ERASER -> EraserToolIcon(tint, surfaceColor = cellBg)
                                    StudioTool.SHAPE_BOX -> ShapeToolGroupIcon(tint, surfaceColor = cellBg)
                                    StudioTool.LASSO -> LassoToolIcon(tint, showBadgeDot = hasLassoSelection && !isPenGestureMode)
                                    StudioTool.STICKER -> StickerToolIcon(tint)
                                    StudioTool.TEXT_NOTE -> StickyNoteToolIcon(tint)
                                    StudioTool.GLOW_PEN -> GlowPenToolIcon(tint)
                                    StudioTool.TEXT_BOX -> TextBoxTtIcon(tint)
                                    StudioTool.IMAGE -> ImageInsertToolIcon(tint)
                                    else -> Unit
                                }
                            }
                        }
                    }

                    if (tool == StudioTool.ERASER) {
                        AnimatedVisibility(
                            visible = !isPenGestureMode,
                            enter = (if (isVertical) {
                                expandVertically(tween(220, easing = FastOutSlowInEasing), expandFrom = Alignment.Top)
                            } else {
                                expandHorizontally(tween(220, easing = FastOutSlowInEasing), expandFrom = Alignment.Start)
                            }) + fadeIn(tween(180)),
                            exit = (if (isVertical) {
                                shrinkVertically(tween(200, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top)
                            } else {
                                shrinkHorizontally(tween(200, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Start)
                            }) + fadeOut(tween(130))
                        ) {
                            renderToolCell()
                        }
                    } else {
                        renderToolCell()
                    }
                }
            }

            val axisSlot: @Composable () -> Unit = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = fixedCellModifier
                        .systemGestureExclusion()
                        .clickable {
                            showA11yMenu = false
                            emitConfig(
                                localConfig.withUpdatedCapsuleLayout(
                                    xNorm = xNormState,
                                    yNorm = yNormState,
                                    orientation = orientation.toggled(),
                                    isLandscape = isLandscape
                                )
                            )
                        }
                        .semantics {
                            contentDescription = if (isVertical) "Switch floating toolbar to horizontal" else "Switch floating toolbar to vertical"
                        }
                        .testTag("pdf_floating_toolbar_orientation_btn")
                ) {
                    XYFlipAxisIcon(tint = uiTokens.textPrimary)
                }
            }

            val capsuleBorderColor = if (localConfig.floatingToolbarLightTheme) {
                Color.Black.copy(alpha = 0.10f)
            } else {
                Color.White.copy(alpha = 0.14f)
            }
            Surface(
                shape = RoundedCornerShape(cornerRadiusDp),
                color = uiTokens.toolbarSurface.copy(alpha = 0.94f),
                border = BorderStroke(0.6.dp, capsuleBorderColor),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .offset { IntOffset(resolvedLeftPx.roundToInt(), resolvedTopPx.roundToInt()) }
                    .onSizeChanged { sz ->
                        if (sz.width > 0 && sz.height > 0) {
                            measuredCapWPx = sz.width
                            measuredCapHPx = sz.height
                            if (isAnchorPinnedForToggle && pinAnchorLeftPx.isFinite() && pinAnchorTopPx.isFinite()) {
                                val (nx, ny) = reanchorFloatingCapsuleNorm(
                                    anchorLeftPx = pinAnchorLeftPx,
                                    anchorTopPx = pinAnchorTopPx,
                                    stageWidthPx = stageWPx,
                                    stageHeightPx = stageHPx,
                                    capsuleWidthPx = sz.width.toFloat(),
                                    capsuleHeightPx = sz.height.toFloat(),
                                    marginPx = marginPx,
                                    maxBottomVisibleHeightPx = maxBottomVisiblePx
                                )
                                xNormState = nx
                                yNormState = ny
                            }
                        }
                    }
                    .then(
                        if (isVertical) Modifier.width(crossAxisDp).heightIn(max = maxTotalDp)
                        else Modifier.height(crossAxisDp).widthIn(max = maxTotalDp)
                    )
                    .testTag("pdf_floating_annotation_toolbar")
            ) {
                if (isVertical) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 1.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        pencilSlot()
                        dottedDivider()
                        AnimatedVisibility(
                            visible = isPenSectionExpanded,
                            enter = expandVertically(
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                expandFrom = Alignment.Top
                            ) + fadeIn(tween(180)),
                            exit = shrinkVertically(
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Top
                            ) + fadeOut(tween(130))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = maxPenRegionDp)
                                        .testTag("pdf_toolbar_pen_scroll_region")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalScroll(penScrollState),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(0.dp)
                                    ) {
                                        penPresetsContent()
                                    }
                                }
                                dottedDivider()
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                                .testTag("pdf_toolbar_aux_scroll_region")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(auxScrollState),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                auxToolsContent()
                            }
                        }
                        dottedDivider()
                        axisSlot()
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        pencilSlot()
                        dottedDivider()
                        AnimatedVisibility(
                            visible = isPenSectionExpanded,
                            enter = expandHorizontally(
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                expandFrom = Alignment.Start
                            ) + fadeIn(tween(180)),
                            exit = shrinkHorizontally(
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Start
                            ) + fadeOut(tween(130))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxHeight(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .widthIn(max = maxPenRegionDp)
                                        .testTag("pdf_toolbar_pen_scroll_region")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .horizontalScroll(penScrollState),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                                    ) {
                                        penPresetsContent()
                                    }
                                }
                                dottedDivider()
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxHeight()
                                .testTag("pdf_toolbar_aux_scroll_region")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .horizontalScroll(auxScrollState),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                auxToolsContent()
                            }
                        }
                        dottedDivider()
                        axisSlot()
                    }
                }
            }

            if (isDragging) {
                val cellMainPx = with(density) { cellMainDp.toPx() }
                val edgeFlags = resolveDockableEdgeFlags(
                    leftPx = resolvedLeftPx,
                    topPx = resolvedTopPx,
                    capsuleWidthPx = effectiveW,
                    capsuleHeightPx = effectiveH,
                    stageWidthPx = stageWPx,
                    stageHeightPx = stageHPx,
                    edgeThresholdPx = with(density) { 10.dp.toPx() }
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("pdf_floating_toolbar_drag_flags")
                ) {
                    val triColor = Color(0xFFFACC15)
                    val triHalfBase = 5.5.dp.toPx()
                    val triHeight = 6.dp.toPx()
                    val gap = 4.dp.toPx()
                    val toggleW = if (isVertical) effectiveW else cellMainPx
                    val toggleH = if (isVertical) cellMainPx else effectiveH
                    val txCenter = resolvedLeftPx + toggleW * 0.5f
                    val tyCenter = resolvedTopPx + toggleH * 0.5f
                    val safeTxCenter = txCenter.coerceIn(triHalfBase + 2f, (size.width - triHalfBase - 2f).coerceAtLeast(triHalfBase + 2f))
                    val safeTyCenter = tyCenter.coerceIn(triHalfBase + 2f, (size.height - triHalfBase - 2f).coerceAtLeast(triHalfBase + 2f))

                    if (edgeFlags.top) {
                        val baseY = (resolvedTopPx - gap).coerceAtLeast(triHeight + 2f)
                        val path = Path().apply {
                            moveTo(safeTxCenter, baseY - triHeight)
                            lineTo(safeTxCenter - triHalfBase, baseY)
                            lineTo(safeTxCenter + triHalfBase, baseY)
                            close()
                        }
                        drawPath(path, color = triColor)
                    }
                    if (edgeFlags.bottom) {
                        val cx = if (isVertical) resolvedLeftPx + effectiveW * 0.5f else safeTxCenter
                        val baseY = (resolvedTopPx + effectiveH + gap).coerceAtMost(size.height - triHeight - 2f)
                        val path = Path().apply {
                            moveTo(cx, baseY + triHeight)
                            lineTo(cx - triHalfBase, baseY)
                            lineTo(cx + triHalfBase, baseY)
                            close()
                        }
                        drawPath(path, color = triColor)
                    }
                    if (edgeFlags.left) {
                        val baseX = (resolvedLeftPx - gap).coerceAtLeast(triHeight + 2f)
                        val path = Path().apply {
                            moveTo(baseX - triHeight, safeTyCenter)
                            lineTo(baseX, safeTyCenter - triHalfBase)
                            lineTo(baseX, safeTyCenter + triHalfBase)
                            close()
                        }
                        drawPath(path, color = triColor)
                    }
                    if (edgeFlags.right) {
                        val cy = if (!isVertical) resolvedTopPx + effectiveH * 0.5f else safeTyCenter
                        val baseX = (resolvedLeftPx + effectiveW + gap).coerceAtMost(size.width - triHeight - 2f)
                        val path = Path().apply {
                            moveTo(baseX + triHeight, cy)
                            lineTo(baseX, cy - triHalfBase)
                            lineTo(baseX, cy + triHalfBase)
                            close()
                        }
                        drawPath(path, color = triColor)
                    }
                }
            }

            AnimatedVisibility(
                visible = modeToastText != null,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(220)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.45f),
                    shadowElevation = 0.dp,
                    modifier = Modifier.testTag("pdf_mode_toast_pill")
                ) {
                    Text(
                        text = modeToastText.orEmpty(),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp)
                    )
                }
            }

            if (showA11yMenu) {
                val placement = resolveEdgeSmartPopoverPlacement(
                    capsuleLeftPx = clamped.leftPx,
                    capsuleTopPx = clamped.topPx,
                    capsuleWidthPx = effectiveW,
                    capsuleHeightPx = effectiveH,
                    stageWidthPx = stageWPx,
                    stageHeightPx = stageHPx,
                    orientation = orientation
                )
                val popW = 248.dp
                val popWPx = with(density) { popW.toPx() }
                val estPopHPx = with(density) { 310.dp.toPx() }
                val gapPx = with(density) { 8.dp.toPx() }
                val rawPopX = if (isVertical) {
                    if (placement.openOnLeadingSide) clamped.leftPx - popWPx - gapPx else clamped.leftPx + effectiveW + gapPx
                } else {
                    if (placement.alignCrossEnd) clamped.leftPx + effectiveW - popWPx else clamped.leftPx
                }
                val rawPopY = if (isVertical) {
                    if (placement.alignCrossEnd) clamped.topPx + effectiveH - estPopHPx else clamped.topPx
                } else {
                    if (placement.openOnLeadingSide) clamped.topPx - estPopHPx - gapPx else clamped.topPx + effectiveH + gapPx
                }
                val popX = rawPopX.coerceIn(marginPx, (stageWPx - popWPx - marginPx).coerceAtLeast(marginPx))
                val popY = rawPopY.coerceIn(marginPx, (stageHPx - estPopHPx - marginPx).coerceAtLeast(marginPx))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = uiTokens.sheetSurface,
                    border = BorderStroke(1.dp, uiTokens.border),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .offset { IntOffset(popX.roundToInt(), popY.roundToInt()) }
                        .width(popW)
                        .testTag("pdf_floating_capsule_a11y_menu")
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
                            Text("Toolbar Position & Theme", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = uiTokens.amberAccent)
                            IconButton(
                                onClick = { showA11yMenu = false },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close menu", tint = uiTokens.textSecondary, modifier = Modifier.size(16.dp))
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

                        // [DEPRECATED 2026-12-16] Reason: Replaced M3 OutlinedButtons with dark iOS borderless action pills while preserving 48dp touch targets and test tags. Restore if: OutlinedButton styling is restored.
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            FloatingA11yIosButton(
                                onClick = { nudge(0f, -0.06f) },
                                containerColor = uiTokens.tileSurface,
                                modifier = Modifier.testTag("pdf_capsule_nudge_up")
                            ) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move capsule up", tint = uiTokens.textPrimary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FloatingA11yIosButton(
                                    onClick = { nudge(-0.06f, 0f) },
                                    containerColor = uiTokens.tileSurface,
                                    modifier = Modifier.weight(1f).testTag("pdf_capsule_nudge_left")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Move capsule left", tint = uiTokens.textPrimary)
                                }
                                FloatingA11yIosButton(
                                    onClick = { nudge(0.06f, 0f) },
                                    containerColor = uiTokens.tileSurface,
                                    modifier = Modifier.weight(1f).testTag("pdf_capsule_nudge_right")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Move capsule right", tint = uiTokens.textPrimary)
                                }
                            }
                            FloatingA11yIosButton(
                                onClick = { nudge(0f, 0.06f) },
                                containerColor = uiTokens.tileSurface,
                                modifier = Modifier.testTag("pdf_capsule_nudge_down")
                            ) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move capsule down", tint = uiTokens.textPrimary)
                            }
                        }

                        FloatingA11yIosButton(
                            onClick = {
                                emitConfig(localConfig.copy(floatingToolbarLightTheme = !localConfig.floatingToolbarLightTheme))
                            },
                            containerColor = uiTokens.tileSurface,
                            modifier = Modifier.fillMaxWidth().testTag("pdf_capsule_theme_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (localConfig.floatingToolbarLightTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = null,
                                tint = uiTokens.amberAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (localConfig.floatingToolbarLightTheme) "Use Dark Toolbar" else "Use Light Toolbar",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = uiTokens.textPrimary
                            )
                        }

                        FloatingA11yIosButton(
                            onClick = {
                                emitConfig(
                                    localConfig.withUpdatedCapsuleLayout(
                                        xNorm = xNormState,
                                        yNorm = yNormState,
                                        orientation = orientation.toggled(),
                                        isLandscape = isLandscape
                                    )
                                )
                            },
                            containerColor = uiTokens.amberMutedContainer,
                            modifier = Modifier.fillMaxWidth().testTag("pdf_capsule_a11y_flip_btn")
                        ) {
                            Icon(Icons.Default.SwapVert, contentDescription = null, tint = uiTokens.amberAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isVertical) "Switch to Horizontal" else "Switch to Vertical",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = uiTokens.amberAccent
                            )
                        }

                        FloatingA11yIosButton(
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
                            containerColor = uiTokens.tileSurface,
                            modifier = Modifier.fillMaxWidth().testTag("pdf_capsule_reset_pos_btn")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, tint = uiTokens.textPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset Capsule Position", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = uiTokens.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingA11yIosButton(
    onClick: () -> Unit,
    containerColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            content = content
        )
    }
}

// [DEPRECATED 2026-12-13] Reason: Replaced by ModeSwitchVectorIcon with distinct Pen vs Gesture icons in Chunk 4C-4. Restore if: legacy pencil-with-dot icon is needed.
/*
@Composable
private fun ToolbarTopPencilIcon(
    tint: Color,
    isPenMode: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(19.dp)) {
        val w = size.width
        val h = size.height
        val sw = (minOf(w, h) * 0.095f).coerceIn(1.3f, 2.0f)
        val body = Path().apply {
            moveTo(w * 0.16f, h * 0.84f)
            lineTo(w * 0.21f, h * 0.58f)
            lineTo(w * 0.67f, h * 0.12f)
            lineTo(w * 0.88f, h * 0.33f)
            lineTo(w * 0.42f, h * 0.79f)
            close()
        }
        val bodyBrush = Brush.linearGradient(
            colors = listOf(lerp(tint, Color.White, 0.35f), tint, lerp(tint, Color.Black, 0.22f)),
            start = Offset(w * 0.45f, h * 0.25f),
            end = Offset(w * 0.72f, h * 0.52f)
        )
        drawPath(body, brush = bodyBrush, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(
            color = tint,
            start = Offset(w * 0.57f, h * 0.22f),
            end = Offset(w * 0.78f, h * 0.43f),
            strokeWidth = sw * 0.9f
        )
        drawLine(
            color = tint.copy(alpha = 0.85f),
            start = Offset(w * 0.22f, h * 0.60f),
            end = Offset(w * 0.40f, h * 0.78f),
            strokeWidth = sw * 0.8f
        )
        if (!isPenMode) {
            drawCircle(
                color = tint,
                radius = minOf(w, h) * 0.085f,
                center = Offset(w * 0.20f, h * 0.80f)
            )
        }
    }
}
*/
