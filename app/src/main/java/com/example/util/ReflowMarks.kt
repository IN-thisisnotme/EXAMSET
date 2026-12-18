package com.example.util

import android.content.Context

/**
 * Chunk 4D-2: lightweight bookmarks inside the reflow view.
 *
 * A mark remembers its block index plus a text snippet. After the text is edited, the snippet is
 * used to find the block again, so marks survive insertions and deletions above them.
 */
object ReflowMarks {
    data class Mark(val index: Int, val snippet: String)

    fun snippetOf(text: String): String = text.trim().take(60)

    fun encode(mark: Mark): String = "${mark.index}|${mark.snippet}"

    fun decode(raw: String): Mark? {
        val sep = raw.indexOf('|')
        if (sep <= 0) return null
        val index = raw.substring(0, sep).toIntOrNull() ?: return null
        return Mark(index.coerceAtLeast(0), raw.substring(sep + 1))
    }

    /** Current block index for [mark], or null when its text no longer exists. */
    fun resolve(blockTexts: List<String>, mark: Mark): Int? {
        if (mark.snippet.isBlank()) return mark.index.takeIf { it in blockTexts.indices }
        if (mark.index in blockTexts.indices && blockTexts[mark.index].trim().startsWith(mark.snippet)) {
            return mark.index
        }
        // Nearest match to the old position wins when the snippet repeats.
        return blockTexts.indices
            .filter { blockTexts[it].trim().startsWith(mark.snippet) }
            .minByOrNull { kotlin.math.abs(it - mark.index) }
    }

    /** Adds the mark, or removes the existing mark for the same block. */
    fun toggle(marks: List<Mark>, mark: Mark): List<Mark> =
        if (marks.any { it.index == mark.index && it.snippet == mark.snippet }) {
            marks.filterNot { it.index == mark.index && it.snippet == mark.snippet }
        } else {
            (marks + mark).sortedBy { it.index }
        }

    fun load(context: Context, documentId: String): List<Mark> =
        prefs(context).getStringSet(key(documentId), emptySet()).orEmpty()
            .mapNotNull(::decode)
            .sortedBy { it.index }

    fun save(context: Context, documentId: String, marks: List<Mark>) {
        prefs(context).edit().putStringSet(key(documentId), marks.map(::encode).toSet()).apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences("pdf_reflow_marks", Context.MODE_PRIVATE)

    private fun key(documentId: String) = "marks_$documentId"
}
