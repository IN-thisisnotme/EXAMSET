package com.example.util

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Locale

/**
 * Chunk 4D-2 (first slice): lays Markdown / plain text out as A4 PDF pages at import time,
 * so the existing reader and annotation tools work on it unchanged. No HTML is interpreted.
 */
object MarkdownPdfConverter {
    private const val MAX_BYTES = 20 * 1024 * 1024
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 48

    enum class Style { H1, H2, H3, BODY, CODE, IMAGE }

    data class Block(val style: Style, val text: String)

    fun isTextDocument(name: String, mimeType: String?): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext in setOf("md", "markdown", "txt")) return true
        if (ext in setOf("pdf", "png", "jpg", "jpeg", "webp")) return false
        return mimeType?.lowercase(Locale.ROOT) in setOf("text/markdown", "text/x-markdown", "text/plain")
    }

    fun parse(source: String): List<Block> {
        var inCode = false
        val blocks = mutableListOf<Block>()
        source.removePrefix("\uFEFF").lines().forEach { line ->
            val trimmed = line.trim()
            when {
                line.startsWith(EpubTextExtractor.IMAGE_MARK) -> blocks += Block(Style.IMAGE, line.drop(1))
                trimmed.startsWith("```") -> inCode = !inCode
                inCode -> blocks += Block(Style.CODE, line)
                trimmed.startsWith("### ") -> blocks += Block(Style.H3, inline(trimmed.drop(4)))
                trimmed.startsWith("## ") -> blocks += Block(Style.H2, inline(trimmed.drop(3)))
                trimmed.startsWith("# ") -> blocks += Block(Style.H1, inline(trimmed.drop(2)))
                trimmed.startsWith("- ") || trimmed.startsWith("* ") ->
                    blocks += Block(Style.BODY, "•  " + inline(trimmed.drop(2)))
                else -> blocks += Block(Style.BODY, inline(line))
            }
        }
        return blocks
    }

    private fun inline(text: String): String = text
        .replace(Regex("""!?\[([^\]]*)]\(([^)]*)\)"""), "$1")
        .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
        .replace(Regex("""(?<![\w*])\*(?!\s)([^*]+?)(?<!\s)\*(?![\w*])"""), "$1")
        .replace(Regex("""`([^`]+)`"""), "$1")

    fun toPdf(input: InputStream): ByteArray = toRendered(input).pdf

    /** Same as [toPdf] but also reports each heading's page so an Outline can be built. */
    fun toRendered(input: InputStream): Rendered {
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(16 * 1024)
        while (true) {
            val read = input.read(chunk)
            if (read < 0) break
            buffer.write(chunk, 0, read)
            require(buffer.size() <= MAX_BYTES) { "Text files larger than 20 MB are not supported yet." }
        }
        return renderWithHeadings(buffer.toString("UTF-8"))
    }

    class Rendered(
        val pdf: ByteArray,
        val sectionPages: List<Int>,
        val headings: List<MarkdownOutline.Heading> = emptyList()
    )

    fun render(source: String): ByteArray = renderWithHeadings(source).pdf

    fun renderWithHeadings(source: String): Rendered {
        require(source.isNotBlank() && '\u0000' !in source) { "This file is empty or is not a text file." }
        return render(listOf(source)) { null }
    }

    /** Lays Markdown sections out as PDF pages; each section starts on a new page. */
    fun render(sections: List<String>, loadImage: (String) -> Bitmap?): Rendered {

        val pdf = PdfDocument()
        try {
            var number = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, number).create())
            var y = MARGIN
            val sectionPages = mutableListOf<Int>()
            val headings = mutableListOf<MarkdownOutline.Heading>()
            fun newPage() {
                pdf.finishPage(page)
                number++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, number).create())
                y = MARGIN
            }
            sections.forEachIndexed { index, section ->
            if (index > 0 && y > MARGIN) newPage()
            sectionPages += number - 1
            parse(section).forEach blocks@{ block ->
                if (block.style == Style.IMAGE) {
                    val bitmap = loadImage(block.text) ?: return@blocks
                    val scale = minOf(
                        (PAGE_W - 2f * MARGIN) / bitmap.width,
                        (PAGE_H - 2f * MARGIN) / bitmap.height,
                        1.5f
                    )
                    val w = (bitmap.width * scale).toInt()
                    val h = (bitmap.height * scale).toInt()
                    if (y + h > PAGE_H - MARGIN) newPage()
                    val left = (PAGE_W - w) / 2
                    page.canvas.drawBitmap(bitmap, null, Rect(left, y, left + w, y + h), Paint(Paint.FILTER_BITMAP_FLAG))
                    y += h + 8
                    return@blocks
                }
                val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
                    textSize = when (block.style) {
                        Style.H1 -> 22f
                        Style.H2 -> 18f
                        Style.H3 -> 15f
                        Style.BODY -> 12f
                        Style.CODE -> 10f
                        Style.IMAGE -> 12f
                    }
                    typeface = when (block.style) {
                        Style.CODE -> Typeface.MONOSPACE
                        Style.BODY -> Typeface.DEFAULT
                        else -> Typeface.DEFAULT_BOLD
                    }
                }
                val width = PAGE_W - 2 * MARGIN
                val layout = StaticLayout.Builder
                    .obtain(block.text, 0, block.text.length, paint, width)
                    .build()
                val headingLevel = when (block.style) {
                    Style.H1 -> 1
                    Style.H2 -> 2
                    Style.H3 -> 3
                    else -> 0
                }
                // Draw line by line so long paragraphs flow onto the next page.
                for (line in 0 until layout.lineCount) {
                    val top = layout.getLineTop(line)
                    val height = layout.getLineBottom(line) - top
                    if (y + height > PAGE_H - MARGIN) newPage()
                    if (line == 0 && headingLevel > 0) {
                        headings += MarkdownOutline.Heading(headingLevel, block.text, number - 1)
                    }
                    page.canvas.save()
                    page.canvas.translate(MARGIN.toFloat(), (y - top).toFloat())
                    page.canvas.clipRect(0, top, width, top + height)
                    layout.draw(page.canvas)
                    page.canvas.restore()
                    y += height
                }
                y += 4
            }
            }
            pdf.finishPage(page)
            val bytes = ByteArrayOutputStream().also { pdf.writeTo(it) }.toByteArray()
            return Rendered(bytes, sectionPages, headings)
        } finally {
            pdf.close()
        }
    }
}
