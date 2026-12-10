package com.example.ui.screens.pdfstudio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AutoFixOff
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pages
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Undo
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.model.DocumentViewerPrefs
import com.example.model.HighlightKind
import com.example.model.PdfResponsiveWorkspaceMetrics
import com.example.model.QuickActionId
import com.example.model.ShapeKind
import com.example.model.StudioTool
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
 * Movable, Left/Right-dockable, collapsible Floating Annotation Toolbar inside the reading stage.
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
    isDockedLeft: Boolean,
    isCollapsed: Boolean,
    onToggleDockedSide: () -> Unit,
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
    onToggleCoverPanel: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    var verticalOffsetPx by remember { mutableFloatStateOf(0f) }

    val activeSwatch = parsePdfStudioHexColor(activeColorHex, colors.teal)
    val dockAlignment = if (isDockedLeft) Alignment.CenterStart else Alignment.CenterEnd

    val dragModifier = Modifier.pointerInput(Unit) {
        detectDragGestures { change, dragAmount ->
            change.consume()
            verticalOffsetPx = (verticalOffsetPx + dragAmount.y).coerceIn(-280f, 280f)
        }
    }

    if (isCollapsed) {
        Surface(
            onClick = onToggleCollapsed,
            shape = RoundedCornerShape(tokens.pillRadius),
            color = colors.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.25.dp, colors.teal),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(dockAlignment)
                .padding(horizontal = 8.dp)
                .offset { IntOffset(0, verticalOffsetPx.roundToInt()) }
                .then(dragModifier)
                .heightIn(min = 48.dp)
                .testTag("pdf_floating_toolbar_toggle_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = toolIcon(activeTool),
                    contentDescription = "Expand annotation toolbar (${activeTool.label})",
                    tint = colors.tealDark,
                    modifier = Modifier.size(18.dp)
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(activeSwatch)
                        .border(1.dp, colors.border, CircleShape)
                )
                Icon(
                    imageVector = Icons.Default.OpenInFull,
                    contentDescription = "Expand floating tools",
                    tint = colors.inkMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        return
    }

    val showSubOptions = activeTool == StudioTool.HIGHLIGHT ||
        activeTool == StudioTool.INK ||
        activeTool == StudioTool.SHAPE_BOX ||
        activeTool == StudioTool.TEXT_NOTE ||
        activeTool == StudioTool.MASK_TAPE

    Row(
        modifier = Modifier
            .align(dockAlignment)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .offset { IntOffset(0, verticalOffsetPx.roundToInt()) }
            .testTag("pdf_floating_annotation_toolbar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val subPanel: @Composable () -> Unit = {
            if (showSubOptions) {
                Surface(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    color = colors.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 6.dp,
                    modifier = Modifier.widthIn(min = 128.dp, max = 165.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = activeTool.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.tealDark
                        )

                        if (activeTool == StudioTool.HIGHLIGHT) {
                            HighlightKind.entries.forEach { hk ->
                                val selected = highlightVariant == hk
                                val label = if (hk == HighlightKind.BOX) "Box Span" else "Freehand"
                                Surface(
                                    onClick = { onSelectHighlightVariant(hk) },
                                    shape = RoundedCornerShape(tokens.pillRadius),
                                    color = if (selected) colors.tealLight else colors.surfaceVariant,
                                    border = BorderStroke(1.dp, if (selected) colors.teal else colors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_highlight_kind_${hk.wireName.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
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
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_shape_${sk.wireName.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = shapeKindIcon(sk),
                                            contentDescription = sk.label,
                                            tint = if (selected) colors.tealDark else colors.inkBold,
                                            modifier = Modifier.size(14.dp)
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

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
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
                                            .size(24.dp)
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
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (activeTool == StudioTool.INK || activeTool == StudioTool.SHAPE_BOX || activeTool == StudioTool.HIGHLIGHT) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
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
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("pdf_stroke_${label.lowercase()}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = label,
                                                fontSize = 10.sp,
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

        val mainRail: @Composable () -> Unit = {
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = colors.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = 7.dp,
                modifier = Modifier.width(58.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Drag handle + Dock Left/Right + Collapse
                    Icon(
                        imageVector = Icons.Default.DragIndicator,
                        contentDescription = "Drag floating toolbar vertically",
                        tint = colors.inkMuted,
                        modifier = Modifier
                            .size(22.dp)
                            .then(dragModifier)
                    )
                    IconButton(
                        onClick = onToggleCollapsed,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_floating_toolbar_toggle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloseFullscreen,
                            contentDescription = "Collapse floating annotation toolbar",
                            tint = colors.inkBold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleDockedSide,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_floating_toolbar_dock_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = if (isDockedLeft) "Dock annotation toolbar to right side" else "Dock annotation toolbar to left side",
                            tint = colors.tealDark,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    HorizontalDivider(color = colors.borderLight, modifier = Modifier.padding(horizontal = 6.dp))

                    StudioTool.entries.forEach { tool ->
                        val selected = activeTool == tool
                        Surface(
                            onClick = { onSelectTool(tool) },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = if (selected) colors.teal else Color.Transparent,
                            border = if (selected) BorderStroke(1.dp, colors.tealDark) else null,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_tool_${tool.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = toolIcon(tool),
                                    contentDescription = tool.label,
                                    tint = if (selected) contrastOn(colors.teal) else colors.inkBold,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.borderLight, modifier = Modifier.padding(horizontal = 6.dp))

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
                            tint = if (canUndo) colors.inkBold else colors.muted.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp)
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
                            tint = if (canRedo) colors.inkBold else colors.muted.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleShowAll,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_master_visibility_btn")
                    ) {
                        Icon(
                            imageVector = if (viewerPrefs.showAllAnnotations) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (viewerPrefs.showAllAnnotations) "Hide all annotations" else "Show all annotations",
                            tint = if (viewerPrefs.showAllAnnotations) colors.tealDark else colors.red,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleLayerPanel,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_layers_panel_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Toggle annotation layers panel",
                            tint = if (showLayerPanel) colors.teal else colors.inkBold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleCoverPanel,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_cover_sheet_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewAgenda,
                            contentDescription = "Toggle Answer-Key Cover Sheet",
                            tint = if (viewerPrefs.coverSheet.enabled || showCoverPanel) colors.teal else colors.inkBold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (isDockedLeft) {
            mainRail()
            subPanel()
        } else {
            subPanel()
            mainRail()
        }
    }
}

/**
 * Customizable Bottom Quick-Action Bar (compact icon-only on phones, labeled on expanded screens).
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
    onAction: (QuickActionId) -> Unit
) {
    val tokens = ExamTheme.tokens
    val charcoal = LocalPdfReaderTokens.current
    val showLabels = metrics.showQuickActionLabels || !config.compactOnPhone

    Surface(
        color = charcoal.surfaceElevated,
        modifier = Modifier
            .fillMaxWidth()
            // [DEPRECATED 2026-12-09] Reason: BottomDockSlot in PdfStudioReaderSlots.kt owns navigationBars and displayCutout insets centrally for both the scrubber and quick-action bar to avoid double-padding. Restore if: PdfStudioBottomQuickActionBar is rendered outside BottomDockSlot.
            // .navigationBarsPadding()
            .testTag("pdf_bottom_quick_action_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 0.75.dp, color = charcoal.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                config.actions.forEach { action ->
                    val isHighlighted = when (action) {
                        QuickActionId.ANNOTATE -> isAnnotationActive
                        QuickActionId.SPLIT_SCREEN -> isSplitActive
                        QuickActionId.RECALL_COVER -> isCoverActive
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
                            .heightIn(min = 48.dp)
                            .widthIn(min = 48.dp)
                            .semantics { contentDescription = actionDesc }
                            .testTag("pdf_quick_action_${action.wireName.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (showLabels) 10.dp else 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = quickActionIcon(action),
                                contentDescription = if (showLabels) null else actionDesc,
                                tint = if (isHighlighted) charcoal.accentWarmYellow else charcoal.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            if (showLabels) {
                                Text(
                                    text = if (action == QuickActionId.TAB_MANAGER) "Tabs ($openTabsCount)" else action.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isHighlighted) charcoal.accentWarmYellow else charcoal.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
    QuickActionId.NOTES_INSPECTOR -> Icons.Default.StickyNote2
    QuickActionId.BOOKMARKS_OUTLINE -> Icons.Default.Bookmarks
    QuickActionId.PAGE_NAV -> Icons.Default.GridView
    QuickActionId.EXPORT_PRINT -> Icons.Default.Print
    QuickActionId.RECALL_COVER -> Icons.Default.ViewAgenda
    QuickActionId.SPLIT_SCREEN -> Icons.Default.Splitscreen
    QuickActionId.TAB_MANAGER -> Icons.Default.Tab
    QuickActionId.MORE -> Icons.Default.MoreHoriz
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
