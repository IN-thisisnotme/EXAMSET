package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

internal val LocalCropMarginPreview = compositionLocalOf { false }

/** Share of the page's width/height treated as margin on each side. */
private const val MARGIN = 0.07f

/** Dims the outer margins and outlines the area that would remain. */
@Composable
internal fun PdfStudioCropMarginGuide(modifier: Modifier = Modifier) {
    Canvas(modifier.testTag("pdf_crop_margin_guide")) {
        val x = size.width * MARGIN
        val y = size.height * MARGIN
        val inner = Size(size.width - 2 * x, size.height - 2 * y)
        val shade = Color.Black.copy(alpha = 0.35f)
        drawRect(shade, size = Size(size.width, y))
        drawRect(shade, topLeft = Offset(0f, size.height - y), size = Size(size.width, y))
        drawRect(shade, topLeft = Offset(0f, y), size = Size(x, inner.height))
        drawRect(shade, topLeft = Offset(size.width - x, y), size = Size(x, inner.height))
        drawRect(
            color = Color(0xFFF59E0B),
            topLeft = Offset(x, y),
            size = inner,
            style = Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
            )
        )
    }
}
