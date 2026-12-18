package com.example.util

import com.example.model.DocumentOutlineNode
import java.util.UUID

/**
 * Chunk 4D-2: builds the document Outline from Markdown headings (`#`, `##`, `###`).
 * Pure logic: the converter supplies each heading's 0-indexed PDF page.
 */
object MarkdownOutline {
    data class Heading(val level: Int, val title: String, val page: Int)

    const val MAX_TITLE_CHARS = 120
    const val MAX_NODES = 2000

    /**
     * Nests headings by level (an `##` under a `#` becomes its child). A heading that skips a level
     * (`#` then `###`) is attached to the nearest shallower heading. Blank titles are skipped.
     */
    fun build(
        headings: List<Heading>,
        newId: () -> String = { UUID.randomUUID().toString() }
    ): List<DocumentOutlineNode> {
        class Mutable(val level: Int, val node: DocumentOutlineNode, val kids: MutableList<Mutable> = mutableListOf())

        val roots = mutableListOf<Mutable>()
        val stack = ArrayDeque<Mutable>()
        var count = 0
        for (h in headings) {
            if (count >= MAX_NODES) break
            val title = h.title.trim().take(MAX_TITLE_CHARS).trim()
            if (title.isEmpty()) continue
            val level = h.level.coerceIn(1, 3)
            val entry = Mutable(
                level,
                DocumentOutlineNode(id = newId(), title = title, pageNumber = h.page.coerceAtLeast(0), isCustom = true)
            )
            while (stack.isNotEmpty() && stack.last().level >= level) stack.removeLast()
            if (stack.isEmpty()) roots += entry else stack.last().kids += entry
            stack.addLast(entry)
            count++
        }
        fun freeze(m: Mutable): DocumentOutlineNode = m.node.copy(children = m.kids.map(::freeze))
        return roots.map(::freeze)
    }
}
