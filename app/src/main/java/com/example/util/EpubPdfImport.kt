package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.model.DocumentOutlineNode
import java.io.File
import java.io.InputStream
import java.util.UUID

/** Chunk 4D-2: EPUB to PDF, with images, cover and a chapter outline. */
object EpubPdfImport {
    class Result(val pdf: ByteArray, val outline: List<DocumentOutlineNode>)

    fun convert(input: InputStream, tempDir: File): Result =
        EpubTextExtractor.Book(input, tempDir).use { book ->
            val rendered = MarkdownPdfConverter.render(book.chapters.map { it.markdown }) { path ->
                book.bytes(path)?.let(::decode)
            }
            val outline = book.chapters.mapIndexedNotNull { index, chapter ->
                chapter.title?.let {
                    DocumentOutlineNode(
                        id = UUID.randomUUID().toString(),
                        title = it,
                        pageNumber = rendered.sectionPages[index],
                        isCustom = true
                    )
                }
            }
            Result(rendered.pdf, outline)
        }

    /** Downsamples large pictures; unsupported formats (such as SVG) are skipped. */
    internal fun decode(bytes: ByteArray): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        var sample = 1
        while (maxOf(options.outWidth, options.outHeight) / sample > 1600) sample *= 2
        options.inJustDecodeBounds = false
        options.inSampleSize = sample
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }
}
