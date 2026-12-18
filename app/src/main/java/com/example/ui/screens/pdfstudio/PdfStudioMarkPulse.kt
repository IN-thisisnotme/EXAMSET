package com.example.ui.screens.pdfstudio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.model.NormalizedRect
import kotlinx.coroutines.delay

/** Chunk 4G-1: brief outline around the mark the reader just jumped to. */
internal object PdfMarkPulse {
    data class Target(val page: Int, val rects: List<NormalizedRect>, val nonce: Long)

    var target by mutableStateOf<Target?>(null)
        private set

    fun show(page: Int, rects: List<NormalizedRect>) {
        target = if (rects.isEmpty()) null else Target(page, rects, System.nanoTime())
    }

    fun clear(shown: Target? = target) {
        if (target == shown) target = null
    }
}

@Composable
internal fun PdfMarkPulseLayer(page: Int, toDisplay: (NormalizedRect) -> NormalizedRect) {
    val target = PdfMarkPulse.target?.takeIf { it.page == page } ?: return
    val alpha = remember(target.nonce) { Animatable(0f) }
    LaunchedEffect(target.nonce) {
        delay(250) // let the page scroll into view first
        repeat(3) {
            alpha.animateTo(1f, tween(220))
            alpha.animateTo(0f, tween(220))
        }
        PdfMarkPulse.clear(target)
    }
    Canvas(Modifier.fillMaxSize()) {
        val pad = 3.dp.toPx()
        target.rects.map(toDisplay).forEach {
            drawRoundRect(
                color = Color(0xFFF5B731).copy(alpha = alpha.value),
                topLeft = Offset(it.x * size.width - pad, it.y * size.height - pad),
                size = Size(it.width * size.width + pad * 2, it.height * size.height + pad * 2),
                cornerRadius = CornerRadius(pad * 2),
                style = Stroke(3.dp.toPx())
            )
        }
    }
}
