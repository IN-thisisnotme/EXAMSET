package com.example.util

import com.example.util.MarkdownPdfConverter.Style

/**
 * Chunk 4D-2: groups Markdown pipe tables for the reflow view.
 *
 * Works on the existing [MarkdownPdfConverter.parse] output so the fixed-layout PDF converter is
 * unchanged. Pure Kotlin so it can be unit tested on the JVM.
 */
object ReflowTables {
    sealed interface Item {
        /** Index of the first parsed block covered by this item. */
        val startIndex: Int
        /** Number of parsed blocks covered by this item. */
        val count: Int
    }

    data class Single(override val startIndex: Int, val block: MarkdownPdfConverter.Block) : Item {
        override val count: Int get() = 1
    }

    data class Table(
        override val startIndex: Int,
        override val count: Int,
        val header: List<String>,
        val rows: List<List<String>>
    ) : Item

    private val SEPARATOR = Regex("""^\|?\s*:?-{3,}:?\s*(\|\s*:?-{3,}:?\s*)*\|?$""")

    fun isSeparator(text: String): Boolean = text.trim().let { it.contains('-') && SEPARATOR.matches(it) }

    private fun looksLikeRow(block: MarkdownPdfConverter.Block): Boolean =
        block.style == Style.BODY && block.text.count { it == '|' } >= 1 && !block.text.startsWith("•")

    fun splitRow(text: String): List<String> =
        text.trim().removePrefix("|").removeSuffix("|").split('|').map { it.trim() }

    fun group(blocks: List<MarkdownPdfConverter.Block>): List<Item> {
        val out = mutableListOf<Item>()
        var i = 0
        while (i < blocks.size) {
            val header = blocks[i]
            val isTableStart = looksLikeRow(header) &&
                i + 1 < blocks.size &&
                blocks[i + 1].style == Style.BODY &&
                isSeparator(blocks[i + 1].text)
            if (!isTableStart) {
                out += Single(i, header)
                i++
                continue
            }
            val head = splitRow(header.text)
            val columns = head.size
            var end = i + 2
            val rows = mutableListOf<List<String>>()
            while (end < blocks.size && looksLikeRow(blocks[end]) && !isSeparator(blocks[end].text)) {
                val cells = splitRow(blocks[end].text)
                rows += List(columns) { cells.getOrElse(it) { "" } }
                end++
            }
            out += Table(startIndex = i, count = end - i, header = head, rows = rows)
            i = end
        }
        return out
    }

    /** Position in [items] of the item that contains the parsed block [blockIndex]. */
    fun itemIndexForBlock(items: List<Item>, blockIndex: Int): Int =
        items.indexOfFirst { blockIndex >= it.startIndex && blockIndex < it.startIndex + it.count }
            .let { if (it >= 0) it else (items.size - 1).coerceAtLeast(0) }
}
