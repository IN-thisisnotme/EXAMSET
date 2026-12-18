package com.example.ui.screens.pdfstudio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AnnotationLineStyle
import com.example.model.DEFAULT_SHAPE_COLOR_PRESETS
import com.example.model.EraserMode
import com.example.model.EraserSettingsConfig
import com.example.model.GlowPenDurationPreset
import com.example.model.GlowPenSettingsConfig
import com.example.model.PenFamily
import com.example.model.PenPresetItem
import com.example.model.ShapeKind
import com.example.model.ShapeSettingsConfig
import com.example.ui.theme.PdfAnnotationUiTokens
import kotlin.math.roundToInt

private fun penPxRange(family: PenFamily): ClosedFloatingPointRange<Float> = when (family) {
    PenFamily.BALLPOINT, PenFamily.FOUNTAIN -> 0.1f..10f
    PenFamily.HIGHLIGHTER_STRAIGHT, PenFamily.HIGHLIGHTER_ROUND, PenFamily.MASK_TAPE -> 1f..40f
}

private fun normToPenPx(family: PenFamily, norm: Float): Float = when (family) {
    PenFamily.BALLPOINT, PenFamily.FOUNTAIN -> (norm * 400f).coerceIn(0.1f, 10f)
    PenFamily.HIGHLIGHTER_STRAIGHT, PenFamily.HIGHLIGHTER_ROUND -> (norm * 1000f).coerceIn(1f, 40f)
    PenFamily.MASK_TAPE -> (norm * 1200f).coerceIn(1f, 40f)
}

private fun penPxToNorm(family: PenFamily, px: Float): Float = when (family) {
    PenFamily.BALLPOINT, PenFamily.FOUNTAIN -> (px / 400f).coerceIn(0.00025f, 0.025f)
    PenFamily.HIGHLIGHTER_STRAIGHT, PenFamily.HIGHLIGHTER_ROUND -> (px / 1000f).coerceIn(0.001f, 0.04f)
    PenFamily.MASK_TAPE -> (px / 1200f).coerceIn(0.00083f, 0.033f)
}

private val SHAPE_PANEL_GRID = listOf(
    ShapeKind.AUTO,
    ShapeKind.CIRCLE,
    ShapeKind.TRIANGLE,
    ShapeKind.RECT,
    ShapeKind.PENTAGON,
    ShapeKind.STRAIGHT_LINE,
    ShapeKind.ARROW,
    ShapeKind.CURVE_LINE
)

internal data class PdfStickerCatalogOption(
    val id: String,
    val label: String,
    val glyph: String,
    val bgHex: String
)

internal val PDF_STICKER_CATALOG = listOf(
    PdfStickerCatalogOption("STAR", "High Yield", "★", "#FACC15"),
    PdfStickerCatalogOption("REVISE", "Revise", "↻", "#38BDF8"),
    PdfStickerCatalogOption("FORMULA", "Formula", "∑", "#C084FC"),
    PdfStickerCatalogOption("CHECK", "Mastered", "✓", "#34D399"),
    PdfStickerCatalogOption("DOUBT", "Doubt", "?", "#FB7185"),
    PdfStickerCatalogOption("KEY_POINT", "Key Point", "!", "#F59E0B"),
    PdfStickerCatalogOption("PYQ", "PYQ", "Q", "#60A5FA"),
    PdfStickerCatalogOption("TRAP", "Trap", "⚠", "#EF4444"),
    PdfStickerCatalogOption("MNEMONIC", "Mnemonic", "M", "#A78BFA"),
    PdfStickerCatalogOption("PIN", "Pin", "P", "#2DD4BF")
)

@Composable
internal fun PdfStudioAnnotationSettingsSheetHost(
    sheetKind: PdfAnnotationSheetKind?,
    tokens: PdfAnnotationUiTokens,
    isLightTheme: Boolean,
    editingPreset: PenPresetItem,
    canDeletePreset: Boolean,
    isNewPenCreation: Boolean,
    recentColors: List<String>,
    eraserConfig: EraserSettingsConfig,
    shapeConfig: ShapeSettingsConfig,
    glowPenConfig: GlowPenSettingsConfig = GlowPenSettingsConfig(),
    activeStickerRef: String,
    onDismiss: () -> Unit,
    onUpdatePreset: (PenPresetItem) -> Unit,
    onConfirmAddNewPreset: () -> Unit,
    onDeletePreset: (String) -> Unit,
    onUpdateEraserConfig: (EraserSettingsConfig) -> Unit,
    onClearPage: () -> Unit,
    onUpdateShapeConfig: (ShapeSettingsConfig) -> Unit,
    onUpdateGlowPenConfig: (GlowPenSettingsConfig) -> Unit = {},
    onSelectSticker: (String) -> Unit
) {
    var showClearConfirm by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val sheetMaxHeight = minOf(maxHeight * 0.64f, 540.dp)

        AnimatedVisibility(
            visible = sheetKind != null,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            if (sheetKind != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val sheetTestTag = when (sheetKind) {
                        PdfAnnotationSheetKind.PEN_SETTINGS -> "pdf_pen_config_sheet"
                        PdfAnnotationSheetKind.ERASER_SETTINGS -> "pdf_eraser_settings_sheet"
                        PdfAnnotationSheetKind.SHAPE_SETTINGS -> "pdf_shape_settings_sheet"
                        PdfAnnotationSheetKind.GLOW_PEN_SETTINGS -> "pdf_glow_pen_settings_sheet"
                        PdfAnnotationSheetKind.STICKER_PICKER -> "pdf_sticker_picker_sheet"
                    }

                    Surface(
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        color = tokens.sheetSurface,
                        border = BorderStroke(0.5.dp, tokens.border.copy(alpha = 0.5f)),
                        shadowElevation = 24.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .heightIn(max = sheetMaxHeight)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                            .testTag(sheetTestTag)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            IosSheetHeader(
                                title = when (sheetKind) {
                                    PdfAnnotationSheetKind.PEN_SETTINGS -> editingPreset.family.label
                                    PdfAnnotationSheetKind.ERASER_SETTINGS -> "Eraser"
                                    PdfAnnotationSheetKind.SHAPE_SETTINGS -> "Shapes"
                                    PdfAnnotationSheetKind.GLOW_PEN_SETTINGS -> "Laser Pointer"
                                    PdfAnnotationSheetKind.STICKER_PICKER -> "Stickers"
                                },
                                tokens = tokens,
                                onDone = onDismiss
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                when (sheetKind) {
                                    PdfAnnotationSheetKind.PEN_SETTINGS -> PenSettingsSheetContent(
                                        preset = editingPreset,
                                        recentColors = recentColors,
                                        tokens = tokens,
                                        isLightTheme = isLightTheme,
                                        onUpdate = onUpdatePreset
                                    )

                                    PdfAnnotationSheetKind.ERASER_SETTINGS -> EraserSettingsSheetContent(
                                        config = eraserConfig,
                                        tokens = tokens,
                                        onUpdate = onUpdateEraserConfig,
                                        onRequestClearPage = { showClearConfirm = true }
                                    )

                                    PdfAnnotationSheetKind.SHAPE_SETTINGS -> ShapeSettingsSheetContent(
                                        config = shapeConfig,
                                        tokens = tokens,
                                        onUpdate = onUpdateShapeConfig
                                    )

                                    PdfAnnotationSheetKind.GLOW_PEN_SETTINGS -> GlowPenSettingsSheetContent(
                                        config = glowPenConfig,
                                        recentColors = recentColors,
                                        tokens = tokens,
                                        onUpdate = onUpdateGlowPenConfig
                                    )

                                    PdfAnnotationSheetKind.STICKER_PICKER -> StickerPickerSheetContent(
                                        activeStickerRef = activeStickerRef,
                                        tokens = tokens,
                                        onSelectSticker = onSelectSticker
                                    )
                                }
                            }

                            // Pinned iOS action footer so Add / Delete and Close stay anchored
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (sheetKind == PdfAnnotationSheetKind.PEN_SETTINGS) {
                                    if (isNewPenCreation) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                onClick = onConfirmAddNewPreset,
                                                shape = RoundedCornerShape(12.dp),
                                                color = tokens.amberAccent.copy(alpha = 0.16f),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("pdf_pen_config_confirm_add_btn")
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = null, tint = tokens.amberAccent, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Add", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tokens.amberAccent)
                                                }
                                            }
                                            if (canDeletePreset) {
                                                Surface(
                                                    onClick = { onDeletePreset(editingPreset.id) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = tokens.danger.copy(alpha = 0.14f),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("pdf_pen_config_delete_btn")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                                        horizontalArrangement = Arrangement.Center,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        LiddedTrashIcon(tint = tokens.danger)
                                                        Spacer(Modifier.width(5.dp))
                                                        Text("Delete", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tokens.danger)
                                                    }
                                                }
                                            }
                                        }
                                    } else if (canDeletePreset) {
                                        Surface(
                                            onClick = { onDeletePreset(editingPreset.id) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = tokens.danger.copy(alpha = 0.14f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("pdf_pen_config_delete_btn")
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                LiddedTrashIcon(tint = tokens.danger)
                                                Spacer(Modifier.width(8.dp))
                                                Text("Delete Pen", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tokens.danger)
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(thickness = 0.6.dp, color = tokens.divider)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            showClearConfirm = false
                                            onDismiss()
                                        }
                                        .semantics { contentDescription = "Close annotation panel" }
                                        .testTag("pdf_sheet_close_btn")
                                ) {
                                    Text(
                                        text = "Close",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.amberAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Native iOS bottom Action Sheet for Clear Page confirmation
        AnimatedVisibility(
            visible = showClearConfirm && sheetKind != null,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showClearConfirm = false }
                    )
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 500.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.sheetSurface,
                        border = BorderStroke(0.5.dp, tokens.border.copy(alpha = 0.5f)),
                        shadowElevation = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Clear this document page?",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = "All ink strokes, highlights, shapes, stickers, and notes on the active page will be cleared (you can still undo).",
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = tokens.textSecondary
                                )
                            }
                            HorizontalDivider(thickness = 0.6.dp, color = tokens.divider)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable {
                                        showClearConfirm = false
                                        onClearPage()
                                    }
                                    .testTag("pdf_eraser_clear_page_confirm_btn")
                            ) {
                                Text(
                                    text = "Clear Page",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = tokens.danger
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { showClearConfirm = false },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.sheetSurface,
                        border = BorderStroke(0.5.dp, tokens.border.copy(alpha = 0.5f)),
                        shadowElevation = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Cancel",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.amberAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PenSettingsSheetContent(
    preset: PenPresetItem,
    recentColors: List<String>,
    tokens: PdfAnnotationUiTokens,
    isLightTheme: Boolean,
    onUpdate: (PenPresetItem) -> Unit
) {
    val pxRange = penPxRange(preset.family)
    val currentPx = ((normToPenPx(preset.family, preset.strokeWidthNorm) * 10f).roundToInt() / 10f)
        .coerceIn(pxRange.start, pxRange.endInclusive)
    val activeColor = parsePdfStudioHexColor(preset.colorHex, tokens.amberAccent)

    // Compact centered iOS segmented pen-type pill (~38dp tall vs previous 68dp full-width card)
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tokens.tileSurface,
            border = BorderStroke(0.6.dp, tokens.border),
            modifier = Modifier.testTag("pdf_pen_family_selector")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PenFamily.entries.forEach { family ->
                    val selected = preset.family == family
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 52.dp, height = 60.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) tokens.sheetSurface else Color.Transparent)
                            .border(
                                width = if (selected) 0.5.dp else 0.dp,
                                color = if (selected) tokens.border else Color.Transparent,
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable {
                                if (!selected) {
                                    val width = com.example.model.DEFAULT_PEN_PRESETS.first { it.family == family }.strokeWidthNorm
                                    onUpdate(preset.copy(family = family, strokeWidthNorm = width))
                                }
                            }
                            .semantics { contentDescription = family.label }
                            .testTag("pdf_pen_family_${family.name.lowercase()}")
                    ) {
                        PenNibIllustrationCanvas(
                            family = family,
                            colorHex = if (selected) preset.colorHex else "#9CA3AF",
                            verticalCapsule = true,
                            visualSizeDp = 48f,
                            selected = selected,
                            straightLineEnabled = selected && preset.straightLineEnabled,
                            isLightSurface = isLightTheme,
                            surfaceColor = if (selected) tokens.sheetSurface else tokens.tileSurface,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                }
            }
        }
    }
    IosGroupCard(tokens) {
    // Thickness stepper + slider + right preview dot
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Pen thickness", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallStepButton(icon = Icons.Default.Remove, desc = "Decrease thickness", tokens = tokens) {
                        val nextPx = ((currentPx - 0.1f) * 10f).roundToInt() / 10f
                        onUpdate(preset.copy(strokeWidthNorm = penPxToNorm(preset.family, nextPx.coerceIn(pxRange.start, pxRange.endInclusive))))
                    }
                    Text(
                        text = String.format(java.util.Locale.US, "%.1fpx", currentPx),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    SmallStepButton(icon = Icons.Default.Add, desc = "Increase thickness", tokens = tokens) {
                        val nextPx = ((currentPx + 0.1f) * 10f).roundToInt() / 10f
                        onUpdate(preset.copy(strokeWidthNorm = penPxToNorm(preset.family, nextPx.coerceIn(pxRange.start, pxRange.endInclusive))))
                    }
                }
            }
            Slider(
                value = currentPx,
                onValueChange = { raw ->
                    val snapped = ((raw * 10f).roundToInt() / 10f).coerceIn(pxRange.start, pxRange.endInclusive)
                    onUpdate(preset.copy(strokeWidthNorm = penPxToNorm(preset.family, snapped)))
                },
                valueRange = pxRange,
                colors = SliderDefaults.colors(
                    thumbColor = tokens.amberAccent,
                    activeTrackColor = tokens.amberAccent,
                    inactiveTrackColor = tokens.trackInactive
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .testTag("pdf_pen_config_width_slider")
            )
        }
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp)) {
            val dotDp = ((currentPx / pxRange.endInclusive) * 20f + 3f).dp
            Box(modifier = Modifier.size(dotDp).clip(CircleShape).background(activeColor))
        }
    }

    }
    IosGroupCard(tokens) {
    // Straight line toggle
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StraightLineRulerIcon(tint = tokens.textPrimary)
            Text("Straight line", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
        }
        Switch(
            checked = preset.straightLineEnabled,
            onCheckedChange = { onUpdate(preset.copy(straightLineEnabled = it)) },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF34C759),
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = tokens.trackInactive,
                uncheckedBorderColor = Color.Transparent
            ),
            modifier = Modifier.testTag("pdf_pen_straight_line_switch")
        )
    }

    HorizontalDivider(color = tokens.divider.copy(alpha = 0.6f))

    // Line Type selector
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LineTypePenIcon(tint = tokens.textPrimary)
            Text("Line Type", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(tokens.trackInactive.copy(alpha = 0.55f))
                .padding(2.dp)
        ) {
            AnnotationLineStyle.entries.forEach { style ->
                val sel = preset.lineStyle == style
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 48.dp, height = 30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (sel) tokens.sheetSurface else Color.Transparent)
                        .border(1.5.dp, if (sel) tokens.amberAccent else tokens.border, RoundedCornerShape(7.dp))
                        .clickable { onUpdate(preset.copy(lineStyle = style)) }
                        .semantics { contentDescription = "${style.label} line type" }
                        .testTag("pdf_pen_line_${style.wireName.lowercase()}")
                ) {
                    LineTypeWaveIcon(
                        lineStyle = style.wireName,
                        tint = if (sel) tokens.amberAccent else tokens.textSecondary
                    )
                }
            }
        }
    }

    }
    IosGroupCard(tokens) {
    PdfBasicAndRecentColorSection(
        selectedHex = preset.colorHex,
        recentColors = recentColors,
        tokens = tokens,
        onSelectHex = { hex -> onUpdate(preset.copy(colorHex = hex)) }
    )
    }
}

@Composable
private fun EraserSettingsSheetContent(
    config: EraserSettingsConfig,
    tokens: PdfAnnotationUiTokens,
    onUpdate: (EraserSettingsConfig) -> Unit,
    onRequestClearPage: () -> Unit
) {
    val eraserPx = (config.strokeWidthNorm * 625f).coerceIn(5f, 50f).roundToInt()

    IosGroupCard(tokens) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Eraser size", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
                    Text("${eraserPx}px", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                }
                Slider(
                    value = eraserPx.toFloat(),
                    onValueChange = { onUpdate(config.copy(strokeWidthNorm = (it / 625f).coerceIn(0.008f, 0.08f))) },
                    valueRange = 5f..50f,
                    colors = SliderDefaults.colors(
                        thumbColor = tokens.amberAccent,
                        activeTrackColor = tokens.amberAccent,
                        inactiveTrackColor = tokens.trackInactive
                    ),
                    modifier = Modifier.fillMaxWidth().height(26.dp).testTag("pdf_eraser_size_slider")
                )
            }
            Box(
                modifier = Modifier
                    .size((eraserPx * 0.65f + 6f).dp.coerceIn(14.dp, 38.dp))
                    .border(1.4.dp, tokens.amberAccent, CircleShape)
            )
        }

        HorizontalDivider(thickness = 0.6.dp, color = tokens.divider)

        // Native iOS Segmented Mode Control
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.trackInactive.copy(alpha = 0.55f))
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(EraserMode.STROKE to "Stroke eraser", EraserMode.PARTIAL to "Partial eraser").forEach { (mode, label) ->
                val sel = config.mode == mode
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) tokens.sheetSurface else Color.Transparent)
                        .border(
                            width = if (sel) 0.5.dp else 0.dp,
                            color = if (sel) tokens.border.copy(alpha = 0.5f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onUpdate(config.copy(mode = mode)) }
                        .testTag("pdf_eraser_mode_${mode.wireName.lowercase()}")
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (sel) tokens.textPrimary else tokens.textSecondary
                    )
                }
            }
        }
    }

    IosGroupCard(tokens) {
        LayerFilterSwitchRow("Pen", config.erasePen, tokens, "pdf_eraser_filter_pen") {
            onUpdate(config.copy(erasePen = it))
        }
        HorizontalDivider(thickness = 0.6.dp, color = tokens.divider)
        LayerFilterSwitchRow("Highlighter", config.eraseHighlighter, tokens, "pdf_eraser_filter_highlighter") {
            onUpdate(config.copy(eraseHighlighter = it))
        }
        HorizontalDivider(thickness = 0.6.dp, color = tokens.divider)
        LayerFilterSwitchRow("Masking Pen", config.eraseMaskingPen, tokens, "pdf_eraser_filter_mask") {
            onUpdate(config.copy(eraseMaskingPen = it))
        }
        HorizontalDivider(thickness = 0.6.dp, color = tokens.divider)
        LayerFilterSwitchRow("Shape", config.eraseShape, tokens, "pdf_eraser_filter_shape") {
            onUpdate(config.copy(eraseShape = it))
        }
    }

    IosGroupCard(tokens) {
        LayerFilterSwitchRow("Auto-Deselect", config.autoDeselect, tokens, "pdf_eraser_auto_deselect") {
            onUpdate(config.copy(autoDeselect = it))
        }
        HorizontalDivider(thickness = 0.6.dp, color = tokens.divider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onRequestClearPage),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_eraser_clear_page_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = tokens.danger, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Clear Document Page", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tokens.danger)
                }
            }
        }
    }
}

@Composable
private fun ShapeSettingsSheetContent(
    config: ShapeSettingsConfig,
    tokens: PdfAnnotationUiTokens,
    onUpdate: (ShapeSettingsConfig) -> Unit
) {
    val pxRange = 0.5f..12f
    val currentPx = ((config.strokeWidthNorm * 400f) * 10f).roundToInt() / 10f
    val strokeClr = parsePdfStudioHexColor(config.strokeColorHex, tokens.textPrimary)
    val fillClr = config.fillColorHex?.let { parsePdfStudioHexColor(it, Color.Transparent) }

    IosGroupCard(tokens) {
        Text("Shape", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)

        // 2x4 Shape grid matching Reference Screenshot 3 inside inset grouped card
        Column(
            modifier = Modifier.fillMaxWidth().testTag("pdf_shapes_config_popover"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SHAPE_PANEL_GRID.chunked(4).forEach { rowKinds ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    rowKinds.forEach { sk ->
                        val sel = config.shapeKind == sk
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (sel) tokens.amberMutedContainer else tokens.sheetSurface)
                                .border(
                                    width = if (sel) 1.5.dp else 0.6.dp,
                                    color = if (sel) tokens.amberAccent else tokens.border.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(11.dp)
                                )
                                .clickable { onUpdate(config.copy(shapeKind = sk)) }
                                .semantics { contentDescription = sk.label }
                                .testTag("pdf_shape_${sk.wireName.lowercase()}")
                        ) {
                            ShapeKindVectorIcon(kind = sk, tint = if (sel) tokens.amberAccent else tokens.textSecondary)
                        }
                    }
                }
            }
        }
    }

    IosGroupCard(tokens) {
        // Pen thickness + Ink opacity + right shape preview ring
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Pen thickness", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SmallStepButton(Icons.Default.Remove, "Decrease shape thickness", tokens) {
                            val nextPx = (((currentPx - 0.2f).coerceIn(pxRange.start, pxRange.endInclusive)) * 10f).roundToInt() / 10f
                            onUpdate(config.copy(strokeWidthNorm = (nextPx / 400f).coerceIn(0.001f, 0.03f)))
                        }
                        Text(String.format(java.util.Locale.US, "%.1fpx", currentPx.coerceIn(pxRange.start, pxRange.endInclusive)), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                        SmallStepButton(Icons.Default.Add, "Increase shape thickness", tokens) {
                            val nextPx = (((currentPx + 0.2f).coerceIn(pxRange.start, pxRange.endInclusive)) * 10f).roundToInt() / 10f
                            onUpdate(config.copy(strokeWidthNorm = (nextPx / 400f).coerceIn(0.001f, 0.03f)))
                        }
                    }
                }
                Slider(
                    value = currentPx.coerceIn(pxRange.start, pxRange.endInclusive),
                    onValueChange = { onUpdate(config.copy(strokeWidthNorm = (it / 400f).coerceIn(0.001f, 0.03f))) },
                    valueRange = pxRange,
                    colors = SliderDefaults.colors(thumbColor = tokens.amberAccent, activeTrackColor = tokens.amberAccent, inactiveTrackColor = tokens.trackInactive),
                    modifier = Modifier.fillMaxWidth().height(24.dp)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Ink opacity", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
                    Text("${(config.opacity * 100).roundToInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                }
                Slider(
                    value = config.opacity.coerceIn(0.05f, 1f),
                    onValueChange = { onUpdate(config.copy(opacity = it.coerceIn(0.05f, 1f))) },
                    valueRange = 0.05f..1f,
                    colors = SliderDefaults.colors(thumbColor = tokens.amberAccent, activeTrackColor = tokens.amberAccent, inactiveTrackColor = tokens.trackInactive),
                    modifier = Modifier.fillMaxWidth().height(24.dp)
                )
            }
            Canvas(modifier = Modifier.size(44.dp)) {
                val alpha = config.opacity.coerceIn(0.05f, 1f)
                if (fillClr != null && fillClr.alpha > 0f) {
                    drawCircle(color = fillClr.copy(alpha = alpha * 0.7f), radius = size.minDimension * 0.42f)
                }
                val pe = when (config.lineStyle) {
                    AnnotationLineStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f)
                    AnnotationLineStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(2f, 5f), 0f)
                    AnnotationLineStyle.SOLID -> null
                }
                drawCircle(
                    color = strokeClr.copy(alpha = alpha),
                    radius = size.minDimension * 0.42f,
                    style = Stroke(width = currentPx.coerceIn(1.2f, 6f) * 1.4f, pathEffect = pe)
                )
            }
        }

        HorizontalDivider(thickness = 0.6.dp, color = tokens.divider)

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LineTypePenIcon(tint = tokens.textPrimary)
                Text("Line Type", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(tokens.trackInactive.copy(alpha = 0.55f))
                    .padding(2.dp)
            ) {
                AnnotationLineStyle.entries.forEach { style ->
                    val sel = config.lineStyle == style
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 48.dp, height = 30.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (sel) tokens.sheetSurface else Color.Transparent)
                            .border(1.5.dp, if (sel) tokens.amberAccent else tokens.border, RoundedCornerShape(7.dp))
                            .clickable { onUpdate(config.copy(lineStyle = style)) }
                            .semantics { contentDescription = "${style.label} line type" }
                    ) {
                        LineTypeWaveIcon(lineStyle = style.wireName, tint = if (sel) tokens.amberAccent else tokens.textSecondary)
                    }
                }
            }
        }
    }

    IosGroupCard(tokens) {
        PdfShapeColorRow(title = "Stroke Color", selectedHex = config.strokeColorHex, allowNoFill = false, tokens = tokens) {
            onUpdate(config.copy(strokeColorHex = it))
        }

        HorizontalDivider(thickness = 0.6.dp, color = tokens.divider)
        PdfShapeColorRow(title = "Background Color", selectedHex = config.fillColorHex.orEmpty(), allowNoFill = true, tokens = tokens) {
            onUpdate(config.copy(fillColorHex = it.ifBlank { null }))
        }

        HorizontalDivider(thickness = 0.6.dp, color = tokens.divider)
        Text("Color Preset", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            val presets = config.colorPresets.ifEmpty { DEFAULT_SHAPE_COLOR_PRESETS }
            presets.take(4).forEachIndexed { idx, pair ->
                val sc = parsePdfStudioHexColor(pair.strokeColorHex, Color.Black)
                val fc = pair.fillColorHex?.let { parsePdfStudioHexColor(it, Color.Transparent) }
                val isPairSel = config.strokeColorHex.equals(pair.strokeColorHex, true) &&
                    (config.fillColorHex ?: "").equals(pair.fillColorHex ?: "", true)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isPairSel) tokens.sheetSurface else Color.Transparent)
                        .border(if (isPairSel) 1.4.dp else 0.dp, if (isPairSel) tokens.amberAccent else Color.Transparent, RoundedCornerShape(18.dp))
                        .clickable {
                            onUpdate(config.copy(strokeColorHex = pair.strokeColorHex, fillColorHex = pair.fillColorHex))
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("pdf_shape_color_preset_$idx")
                ) {
                    Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(sc))
                    Spacer(Modifier.width(2.dp))
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(fc ?: Color.White)
                            .border(0.8.dp, tokens.border, CircleShape)
                    ) {
                        if (fc == null) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawLine(Color(0xFFEF4444), Offset(4f, size.height - 4f), Offset(size.width - 4f, 4f), strokeWidth = 2f)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlowPenSettingsSheetContent(
    config: GlowPenSettingsConfig,
    recentColors: List<String>,
    tokens: PdfAnnotationUiTokens,
    onUpdate: (GlowPenSettingsConfig) -> Unit
) {
    val pxRange = 2f..24f
    val currentPx = ((config.strokeWidthNorm * 1000f) * 10f).roundToInt() / 10f
    val clampedPx = currentPx.coerceIn(pxRange.start, pxRange.endInclusive)
    val glowColor = parsePdfStudioHexColor(config.colorHex, tokens.amberAccent)

    IosGroupCard(tokens) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = stringResource(R.string.pdf_glow_pen_settings_title),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary
            )
            Text(
                text = stringResource(R.string.pdf_glow_pen_ephemeral_notice),
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = tokens.textSecondary
            )
        }

        HorizontalDivider(thickness = 0.6.dp, color = tokens.divider)

        Text(
            text = "Trail Fade Duration",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = tokens.textPrimary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.trackInactive.copy(alpha = 0.55f))
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val options = listOf(
                GlowPenDurationPreset.SHORT to stringResource(R.string.pdf_glow_duration_short),
                GlowPenDurationPreset.STANDARD to stringResource(R.string.pdf_glow_duration_standard),
                GlowPenDurationPreset.LONG to stringResource(R.string.pdf_glow_duration_long)
            )
            options.forEach { (preset, label) ->
                val sel = config.durationPreset == preset
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) tokens.sheetSurface else Color.Transparent)
                        .border(
                            width = if (sel) 0.5.dp else 0.dp,
                            color = if (sel) tokens.border.copy(alpha = 0.5f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            onUpdate(config.copy(durationPreset = preset, fadeMs = preset.durationMs))
                        }
                        .padding(horizontal = 4.dp)
                        .testTag("pdf_glow_duration_${preset.wireName.lowercase()}")
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (sel) tokens.textPrimary else tokens.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }

    IosGroupCard(tokens) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Glow beam width", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SmallStepButton(Icons.Default.Remove, "Decrease glow width", tokens) {
                            val nextPx = ((clampedPx - 0.5f) * 10f).roundToInt() / 10f
                            onUpdate(config.copy(strokeWidthNorm = (nextPx.coerceIn(pxRange.start, pxRange.endInclusive) / 1000f)))
                        }
                        Text(
                            text = String.format(java.util.Locale.US, "%.1fpx", clampedPx),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        SmallStepButton(Icons.Default.Add, "Increase glow width", tokens) {
                            val nextPx = ((clampedPx + 0.5f) * 10f).roundToInt() / 10f
                            onUpdate(config.copy(strokeWidthNorm = (nextPx.coerceIn(pxRange.start, pxRange.endInclusive) / 1000f)))
                        }
                    }
                }
                Slider(
                    value = clampedPx,
                    onValueChange = { raw ->
                        val snapped = ((raw * 2f).roundToInt() / 2f).coerceIn(pxRange.start, pxRange.endInclusive)
                        onUpdate(config.copy(strokeWidthNorm = snapped / 1000f))
                    },
                    valueRange = pxRange,
                    colors = SliderDefaults.colors(
                        thumbColor = tokens.amberAccent,
                        activeTrackColor = tokens.amberAccent,
                        inactiveTrackColor = tokens.trackInactive
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .testTag("pdf_glow_width_slider")
                )
            }
            Canvas(modifier = Modifier.size(36.dp)) {
                val coreR = (clampedPx / pxRange.endInclusive) * 8f + 4f
                drawCircle(color = glowColor.copy(alpha = 0.28f), radius = coreR * 2.0f)
                drawCircle(color = glowColor.copy(alpha = 0.55f), radius = coreR * 1.35f)
                drawCircle(color = Color.White, radius = coreR * 0.72f)
            }
        }
    }

    IosGroupCard(tokens) {
        PdfBasicAndRecentColorSection(
            selectedHex = config.colorHex,
            recentColors = recentColors,
            tokens = tokens,
            onSelectHex = { hex -> onUpdate(config.copy(colorHex = hex)) }
        )
    }
}

@Composable
private fun StickerPickerSheetContent(
    activeStickerRef: String,
    tokens: PdfAnnotationUiTokens,
    onSelectSticker: (String) -> Unit
) {
    IosGroupCard(tokens) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Study Stickers", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
            Text("Tap page after selecting", fontSize = 11.sp, color = tokens.textSecondary)
        }
        HorizontalDivider(thickness = 0.6.dp, color = tokens.divider)
        PDF_STICKER_CATALOG.chunked(5).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { item ->
                    val sel = activeStickerRef.equals(item.id, ignoreCase = true)
                    val badgeBg = parsePdfStudioHexColor(item.bgHex, tokens.amberAccent)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) tokens.amberMutedContainer else tokens.sheetSurface)
                            .border(
                                width = if (sel) 1.5.dp else 0.6.dp,
                                color = if (sel) tokens.amberAccent else tokens.border.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectSticker(item.id) }
                            .padding(vertical = 6.dp)
                            .testTag("pdf_sticker_pick_${item.id.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(24.dp).clip(CircleShape).background(badgeBg)
                        ) {
                            Text(item.glyph, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(item.label, fontSize = 9.5.sp, color = tokens.textPrimary, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Flat section closed by a hairline divider, shared by every tool menu. */
@Composable
private fun IosGroupCard(
    tokens: PdfAnnotationUiTokens,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
        HorizontalDivider(color = tokens.divider.copy(alpha = 0.6f))
    }
}

/** iOS-style sheet header: grabber, centered semibold title, trailing "Done". */
@Composable
private fun IosSheetHeader(title: String, tokens: PdfAnnotationUiTokens, onDone: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .size(width = 36.dp, height = 5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(tokens.textSecondary.copy(alpha = 0.35f))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
            Text(
                text = "Done",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.amberAccent,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onDone)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .semantics { contentDescription = "Done" }
                    .testTag("pdf_sheet_done_btn")
            )
        }
    }
}

@Composable
private fun SmallStepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tokens: PdfAnnotationUiTokens,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tokens.sheetSurface)
                .border(0.6.dp, tokens.border.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
        ) {
            Icon(icon, contentDescription = desc, tint = tokens.textPrimary, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun LayerFilterSwitchRow(
    label: String,
    checked: Boolean,
    tokens: PdfAnnotationUiTokens,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF34C759),
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = tokens.trackInactive,
                uncheckedBorderColor = Color.Transparent
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
