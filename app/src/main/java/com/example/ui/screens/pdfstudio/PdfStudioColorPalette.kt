package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DEFAULT_BASIC_COLOR_PAGES
import com.example.model.DEFAULT_RECENT_COLORS
import com.example.ui.theme.PdfAnnotationUiTokens
import kotlinx.coroutines.launch

private fun parseRgbChannels(hex: String): Triple<Int, Int, Int> {
    val clean = hex.trim().removePrefix("#")
    return if (clean.length == 6) {
        val r = clean.substring(0, 2).toIntOrNull(16) ?: 255
        val g = clean.substring(2, 4).toIntOrNull(16) ?: 194
        val b = clean.substring(4, 6).toIntOrNull(16) ?: 68
        Triple(r, g, b)
    } else {
        Triple(255, 194, 68)
    }
}

private fun formatRgbHex(r: Int, g: Int, b: Int): String =
    String.format(java.util.Locale.US, "#%02X%02X%02X", r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))

internal fun swatchSemanticName(hex: String): String = when (hex.uppercase()) {
    "#DC2626", "#FF1E1E" -> "crimson"
    "#2563EB", "#008CFF" -> "cobalt"
    "#0F766E" -> "teal"
    "#FACC15", "#FFC244" -> "amber"
    else -> hex.removePrefix("#").lowercase()
}

/**
 * 3-page swipeable Basic colors strip + indicator dots + wrapping Recent colors block
 * matching the dark/light reference screenshots.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PdfBasicAndRecentColorSection(
    selectedHex: String,
    recentColors: List<String>,
    tokens: PdfAnnotationUiTokens,
    onSelectHex: (String) -> Unit
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val (initR, initG, initB) = remember(selectedHex) { parseRgbChannels(selectedHex) }
    var rCh by remember(selectedHex) { mutableIntStateOf(initR) }
    var gCh by remember(selectedHex) { mutableIntStateOf(initG) }
    var bCh by remember(selectedHex) { mutableIntStateOf(initB) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Basic colors", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            if (page < 2) {
                val palette = DEFAULT_BASIC_COLOR_PAGES[page]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    palette.forEachIndexed { idx, rawHex ->
                        val hex = if (page == 0 && idx == 0) "#DC2626" else rawHex
                        val isSel = selectedHex.equals(hex, ignoreCase = true)
                        val colorVal = parsePdfStudioHexColor(hex, tokens.amberAccent)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .background(colorVal)
                                .then(
                                    if (isSel) Modifier.border(2.dp, Color.White).border(0.8.dp, tokens.amberAccent)
                                    else Modifier
                                )
                                .clickable { onSelectHex(hex) }
                                .semantics { contentDescription = "Color $hex" }
                                .testTag("pdf_color_${swatchSemanticName(hex)}")
                        )
                    }
                }
            } else {
                // Page 3: Custom R / G / B sliders + live preview swatch
                val previewHex = formatRgbHex(rCh, gCh, bCh)
                val previewColor = Color(rCh, gCh, bCh)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.sheetSurface, RoundedCornerShape(12.dp))
                        .border(0.8.dp, tokens.border.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        RgbChannelRow("R", rCh, Color(0xFFEF4444), tokens) {
                            rCh = it
                            onSelectHex(formatRgbHex(it, gCh, bCh))
                        }
                        RgbChannelRow("G", gCh, Color(0xFF22C55E), tokens) {
                            gCh = it
                            onSelectHex(formatRgbHex(rCh, it, bCh))
                        }
                        RgbChannelRow("B", bCh, Color(0xFF3B82F6), tokens) {
                            bCh = it
                            onSelectHex(formatRgbHex(rCh, gCh, it))
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(previewColor)
                                .border(1.5.dp, tokens.amberAccent, RoundedCornerShape(10.dp))
                        )
                        Text(previewHex, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = tokens.textSecondary)
                    }
                }
            }
        }

        // 3 Page indicator dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { pageIndex ->
                val active = pagerState.currentPage == pageIndex
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (active) 7.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (active) tokens.amberAccent else tokens.textSecondary.copy(alpha = 0.45f))
                        .clickable {
                            scope.launch { pagerState.animateScrollToPage(pageIndex) }
                        }
                        .semantics { contentDescription = "Color palette page ${pageIndex + 1}" }
                )
            }
        }

        Spacer(Modifier.height(2.dp))
        Text("Recent colors", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)

        val displayRecents = recentColors.ifEmpty { DEFAULT_RECENT_COLORS }
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            displayRecents.take(14).forEach { hex ->
                val isSel = selectedHex.equals(hex, ignoreCase = true)
                val colorVal = parsePdfStudioHexColor(hex, tokens.amberAccent)
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(colorVal)
                        .then(
                            if (isSel) Modifier.border(2.dp, Color.White).border(0.8.dp, tokens.amberAccent)
                            else Modifier
                        )
                        .clickable { onSelectHex(hex) }
                        .semantics { contentDescription = "Recent color $hex" }
                )
            }
        }
    }
}

@Composable
private fun RgbChannelRow(
    label: String,
    value: Int,
    accent: Color,
    tokens: PdfAnnotationUiTokens,
    onChange: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = tokens.textSecondary, modifier = Modifier.width(14.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = tokens.trackInactive),
            modifier = Modifier.weight(1f).height(24.dp)
        )
        Text(value.toString(), fontSize = 10.sp, color = tokens.textPrimary, modifier = Modifier.width(28.dp))
    }
}

/**
 * Compact connected color strip with Rainbow Custom '+' trigger and optional 'No fill' tile
 * matching Screenshot 3 (Shape Settings Stroke & Background colors).
 */
@Composable
internal fun PdfShapeColorRow(
    title: String,
    selectedHex: String,
    allowNoFill: Boolean,
    tokens: PdfAnnotationUiTokens,
    onSelectHex: (String) -> Unit
) {
    var showMixer by remember { mutableStateOf(false) }
    val (initR, initG, initB) = remember(selectedHex) { parseRgbChannels(selectedHex.ifBlank { "#000000" }) }
    var rCh by remember(selectedHex) { mutableIntStateOf(initR) }
    var gCh by remember(selectedHex) { mutableIntStateOf(initG) }
    var bCh by remember(selectedHex) { mutableIntStateOf(initB) }

    val baseSwatches = listOf(
        "#000000", "#DC2626", "#FF6B00", "#FFB800", "#3FE815",
        "#00E096", "#00D4FF", "#008CFF", "#7C3AED", "#D900FF", "#808080", "#FFFFFF"
    )

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable { showMixer = !showMixer }
                    .semantics { contentDescription = "Custom RGB picker for $title" }
            ) {
                Canvas(modifier = Modifier.size(26.dp)) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color(0xFFFF1E1E),
                                Color(0xFFFFB800),
                                Color(0xFF3FE815),
                                Color(0xFF00D4FF),
                                Color(0xFF7C3AED),
                                Color(0xFFD900FF),
                                Color(0xFFFF1E1E)
                            )
                        ),
                        style = Stroke(width = 3.2.dp.toPx())
                    )
                }
                Icon(Icons.Default.Add, contentDescription = null, tint = tokens.textPrimary, modifier = Modifier.size(14.dp))
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (allowNoFill) {
                val noFillSel = selectedHex.isBlank()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .background(Color.White)
                        .then(if (noFillSel) Modifier.border(2.dp, tokens.amberAccent) else Modifier.border(0.8.dp, tokens.border))
                        .clickable { onSelectHex("") }
                        .semantics { contentDescription = "No fill" }
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawLine(Color(0xFFEF4444), Offset(3f, size.height - 3f), Offset(size.width - 3f, 3f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                    }
                }
            }
            val list = if (allowNoFill) baseSwatches else baseSwatches
            list.forEach { hex ->
                val isSel = selectedHex.equals(hex, ignoreCase = true)
                val swatchColor = parsePdfStudioHexColor(hex, Color.Black)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .background(swatchColor)
                        .then(if (isSel) Modifier.border(2.dp, Color.White).border(0.8.dp, tokens.amberAccent) else Modifier)
                        .clickable { onSelectHex(hex) }
                        .semantics { contentDescription = "$title $hex" }
                )
            }
        }

        if (showMixer) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.sheetSurface, RoundedCornerShape(10.dp))
                    .border(0.8.dp, tokens.border.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(8.dp)
            ) {
                RgbChannelRow("R", rCh, Color(0xFFEF4444), tokens) {
                    rCh = it
                    onSelectHex(formatRgbHex(it, gCh, bCh))
                }
                RgbChannelRow("G", gCh, Color(0xFF22C55E), tokens) {
                    gCh = it
                    onSelectHex(formatRgbHex(rCh, it, bCh))
                }
                RgbChannelRow("B", bCh, Color(0xFF3B82F6), tokens) {
                    bCh = it
                    onSelectHex(formatRgbHex(rCh, gCh, it))
                }
            }
        }
    }
}
