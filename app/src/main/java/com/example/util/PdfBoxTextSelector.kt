package com.example.util

import android.content.Context
import com.example.model.NormalizedPoint
import com.example.model.NormalizedRect
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** Text selection for Android 14 and older, using positions read by PdfBox. */
object PdfBoxTextSelector {
    private class Glyph(val text: String, val rect: NormalizedRect, val spaceBefore: Boolean)

    private val mutex = Mutex()
    private var cachedKey = ""
    private var cached: List<Glyph> = emptyList()

    suspend fun select(
        context: Context,
        file: File,
        pageNumber: Int,
        start: NormalizedPoint,
        end: NormalizedPoint
    ): Pair<String, List<NormalizedRect>>? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val key = "${file.path}:${file.lastModified()}:$pageNumber"
            if (key != cachedKey) {
                PDFBoxResourceLoader.init(context)
                cached = readPage(file, pageNumber)
                cachedKey = key
            }
            val a = nearest(start) ?: return@withLock null
            val b = nearest(end) ?: return@withLock null
            val picked = cached.subList(minOf(a, b), maxOf(a, b) + 1)
            val text = picked.joinToString("") { (if (it.spaceBefore) " " else "") + it.text }.trim()
            text to mergeLines(picked.map { it.rect })
        }
    }

    private fun readPage(file: File, pageNumber: Int): List<Glyph> {
        val glyphs = mutableListOf<Glyph>()
        PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly()).use { document ->
            val stripper = object : PDFTextStripper() {
                var space = false
                override fun writeWordSeparator() {
                    space = true
                }
                override fun writeLineSeparator() {
                    space = true
                }
                override fun writeString(text: String, textPositions: MutableList<TextPosition>) {
                    textPositions.forEach { p ->
                        val w = p.pageWidth
                        val h = p.pageHeight
                        if (w > 0f && h > 0f && p.unicode.isNotBlank()) {
                            // heightDir is roughly the letter height; pad it to cover descenders.
                            val height = p.heightDir * 1.5f
                            glyphs += Glyph(
                                p.unicode,
                                NormalizedRect(
                                    p.xDirAdj / w,
                                    (p.yDirAdj - p.heightDir * 1.15f) / h,
                                    p.widthDirAdj / w,
                                    height / h
                                ),
                                space
                            )
                            space = false
                        } else if (p.unicode.isBlank()) {
                            space = true
                        }
                    }
                }
            }
            stripper.sortByPosition = true
            stripper.startPage = pageNumber + 1
            stripper.endPage = pageNumber + 1
            stripper.getText(document)
        }
        return glyphs
    }

    /** Index of the closest letter, or null when the touch is far from any text. */
    private fun nearest(point: NormalizedPoint): Int? {
        var best: Int? = null
        var bestScore = 0.01f
        cached.forEachIndexed { index, glyph ->
            val r = glyph.rect
            val dx = maxOf(r.x - point.x, 0f, point.x - (r.x + r.width))
            val dy = maxOf(r.y - point.y, 0f, point.y - (r.y + r.height))
            val score = dx * dx + dy * dy
            if (score < bestScore) {
                best = index
                bestScore = score
            }
        }
        return best
    }

    private fun mergeLines(rects: List<NormalizedRect>): List<NormalizedRect> {
        val lines = mutableListOf<NormalizedRect>()
        rects.forEach { r ->
            val last = lines.lastOrNull()
            val middle = r.y + r.height / 2
            val gap = if (last == null) 0f else r.x - (last.x + last.width)
            if (last != null && middle >= last.y && middle <= last.y + last.height && gap > -0.02f && gap < 0.05f) {
                val left = minOf(last.x, r.x)
                val top = minOf(last.y, r.y)
                lines[lines.lastIndex] = NormalizedRect(
                    left,
                    top,
                    maxOf(last.x + last.width, r.x + r.width) - left,
                    maxOf(last.y + last.height, r.y + r.height) - top
                )
            } else {
                lines += r
            }
        }
        return lines
    }
}
