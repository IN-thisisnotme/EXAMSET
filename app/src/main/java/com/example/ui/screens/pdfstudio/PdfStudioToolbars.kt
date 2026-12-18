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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.AutoFixOff
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ChangeHistory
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
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pages
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pentagon
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
// [DEPRECATED 2026-12-16] Reason: Clear/annotate action buttons restyled to iOS tinted buttons in PdfStudioToolbars. Restore if: Material3 OutlinedButton styling is restored.
// import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
// import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.components.IosTintedButton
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
    @Suppress("UNUSED_PARAMETER") canUndo: Boolean = false, // [DEPRECATED 2026-12-11] Reason: Undo/Redo moved to PdfStudioTopCommandBar. Restore if: capsule Undo/Redo is re-enabled.
    @Suppress("UNUSED_PARAMETER") canRedo: Boolean = false, // [DEPRECATED 2026-12-11] Reason: Undo/Redo moved to PdfStudioTopCommandBar. Restore if: capsule Undo/Redo is re-enabled.
    @Suppress("UNUSED_PARAMETER") viewerPrefs: DocumentViewerPrefs = DocumentViewerPrefs(),
    @Suppress("UNUSED_PARAMETER") showLayerPanel: Boolean = false,
    @Suppress("UNUSED_PARAMETER") showCoverPanel: Boolean = false,
    @Suppress("UNUSED_PARAMETER") isDockedLeft: Boolean = false, // [DEPRECATED 2026-12-11] Legacy edge-docking flag retired in Chunk 4C. Restore if: edge locking is ever re-added.
    isCollapsed: Boolean,
    @Suppress("UNUSED_PARAMETER") onToggleDockedSide: () -> Unit = {}, // [DEPRECATED 2026-12-11] Legacy dock-side toggle retired in Chunk 4C. Restore if: edge dock button is ever needed.
    onToggleCollapsed: () -> Unit,
    onSelectTool: (StudioTool) -> Unit,
    onSelectShapeVariant: (ShapeKind) -> Unit,
    onSelectHighlightVariant: (HighlightKind) -> Unit,
    onSelectColorHex: (String) -> Unit,
    onSelectStrokeWidth: (Float) -> Unit,
    @Suppress("UNUSED_PARAMETER") onUndo: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onRedo: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onToggleShowAll: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onToggleLayerPanel: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onToggleCoverPanel: () -> Unit = {},
    quickActionConfig: BottomQuickActionConfig = BottomQuickActionConfig(),
    isLandscape: Boolean = false,
    onUpdateQuickActionConfig: ((BottomQuickActionConfig) -> Unit)? = null,
    onActivePenPresetChanged: ((PenPresetItem) -> Unit)? = null,
    hasLassoSelection: Boolean = false,
    onClearPageRequested: () -> Unit = {},
    onRequestInsertImage: () -> Unit = {}
) {
    // [DEPRECATED 2026-12-11] Reason: Monolithic inline floating capsule & popover implementation modularized into PdfStudioFloatingToolbarV2, PdfStudioToolIcons, PdfStudioColorPalette, and PdfStudioAnnotationSheets (retained in git history). Restore if: monolithic toolbar rendering is needed.
    PdfStudioFloatingToolbarV2(
        activeTool = activeTool,
        shapeVariant = shapeVariant,
        highlightVariant = highlightVariant,
        activeColorHex = activeColorHex,
        strokeWidthNorm = strokeWidthNorm,
        isCollapsed = isCollapsed,
        onToggleCollapsed = onToggleCollapsed,
        onSelectTool = onSelectTool,
        onSelectShapeVariant = onSelectShapeVariant,
        onSelectHighlightVariant = onSelectHighlightVariant,
        onSelectColorHex = onSelectColorHex,
        onSelectStrokeWidth = onSelectStrokeWidth,
        quickActionConfig = quickActionConfig,
        isLandscape = isLandscape,
        onUpdateQuickActionConfig = { updated -> onUpdateQuickActionConfig?.invoke(updated) },
        onActivePenPresetChanged = onActivePenPresetChanged,
        hasLassoSelection = hasLassoSelection,
        onClearPageRequested = onClearPageRequested,
        onRequestInsertImage = onRequestInsertImage
    )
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
                        imageVector = Icons.AutoMirrored.Filled.Undo,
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
                        imageVector = Icons.AutoMirrored.Filled.Redo,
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
                            listOf(HighlightKind.FREEHAND).forEach { hk -> // rectangle mode retired for highlighters (2026-12-13)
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
                IosTintedButton(
                    onClick = onClearSelectedLayer,
                    contentColor = colors.amber,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pdf_clear_selected_layer_btn")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = colors.amber, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Clear ${selectedClearLayer.label}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.amber,
                        maxLines = 1
                    )
                }

                IosTintedButton(
                    onClick = onClearCurrentPage,
                    contentColor = colors.red,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pdf_clear_page_btn")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = colors.red, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Clear Page",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.red,
                        maxLines = 1
                    )
                }
            }

            if (onOpenNotesList != null) {
                IosTintedButton(
                    onClick = onOpenNotesList,
                    contentColor = colors.teal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pdf_open_notes_inspector_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.StickyNote2, contentDescription = null, tint = colors.teal, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Open Annotated Pages & Notes List",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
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
    StudioTool.TEXT_NOTE -> Icons.AutoMirrored.Filled.NoteAdd
    StudioTool.SHAPE_BOX -> Icons.Default.CropSquare
    StudioTool.MASK_TAPE -> Icons.Default.VisibilityOff
    StudioTool.ERASER -> Icons.Default.AutoFixOff
    StudioTool.OCR_CROP -> Icons.Default.CropFree
    StudioTool.LASSO -> Icons.Default.Gesture
    StudioTool.STICKER -> Icons.Default.EmojiEmotions
    StudioTool.TEXT_BOX -> Icons.Default.TextFields
    StudioTool.GLOW_PEN -> Icons.Default.AutoFixHigh
    StudioTool.IMAGE -> Icons.Default.Image
}

private fun shapeKindIcon(kind: ShapeKind): ImageVector = when (kind) {
    ShapeKind.AUTO -> Icons.Default.AutoFixHigh
    ShapeKind.RECT -> Icons.Default.CropSquare
    ShapeKind.CIRCLE -> Icons.Default.RadioButtonUnchecked
    ShapeKind.TRIANGLE -> Icons.Default.ChangeHistory
    ShapeKind.PENTAGON -> Icons.Default.Pentagon
    ShapeKind.STRAIGHT_LINE -> Icons.Default.HorizontalRule
    ShapeKind.ARROW -> Icons.AutoMirrored.Filled.ArrowForward
    ShapeKind.CURVE_LINE -> Icons.AutoMirrored.Filled.ShowChart
    ShapeKind.UNDERLINE -> Icons.Default.HorizontalRule
}
