package com.example.util

import com.example.model.HierarchicalBookmarkModel
import com.example.model.PageAnnotationsPayload
import com.example.model.StudyDocStage3Codec
import java.util.Locale

/** Where an annotation's audio starts, expressed without any UI types so it stays JVM-testable. */
data class StudySummaryAudioRef(
    val clipLabel: String,
    val offsetMs: Long
)

/**
 * Builds the `5B` Markdown study summary: bookmarks, sticky notes, text highlights/underlines
 * and audio timestamps, grouped by type then ordered by page.
 *
 * Pure function (no Android, no I/O, no clock): the caller supplies everything, so the output
 * is deterministic and unit-testable. Page numbers are written 1-based; inputs are 0-based.
 */
object StudySummaryMarkdownExporter {

    const val MAX_TITLE_CHARS = 140
    const val MAX_ENTRY_CHARS = 2000

    fun build(
        documentTitle: String,
        pageCount: Int,
        bookmarks: List<HierarchicalBookmarkModel>,
        annotationsByPage: Map<Int, PageAnnotationsPayload>,
        audioByAnnotationId: Map<String, StudySummaryAudioRef> = emptyMap(),
        exportedOn: String = ""
    ): String {
        val title = StudyDocStage3Codec.sanitizeShortText(documentTitle, MAX_TITLE_CHARS)
            .ifBlank { "Study Document" }
        val sb = StringBuilder()
        sb.append("# Study Summary — ").append(escapeInline(title)).append("\n\n")
        val meta = buildList {
            if (pageCount > 0) add(if (pageCount == 1) "1 page" else "$pageCount pages")
            if (exportedOn.isNotBlank()) add("Exported $exportedOn")
        }
        if (meta.isNotEmpty()) sb.append("_").append(meta.joinToString(" · ")).append("_\n\n")

        val pages = annotationsByPage.toSortedMap()
        val bookmarkEntries = bookmarks
            .filter { !it.isFolder }
            .sortedWith(compareBy({ it.pageNumber }, { it.sortOrder }, { it.title }))
        val noteEntries = pages.flatMap { (page, payload) ->
            payload.textNotes
                .filter { it.text.isNotBlank() }
                .sortedBy { it.createdAt }
                .map { page to it }
        }
        val markEntries = pages.flatMap { (page, payload) ->
            payload.textMarkups
                .filter { it.text.isNotBlank() }
                .sortedBy { it.createdAt }
                .map { page to it }
        }

        if (bookmarkEntries.isEmpty() && noteEntries.isEmpty() && markEntries.isEmpty()) {
            sb.append("_No bookmarks, notes or highlighted text to summarise yet._\n")
            return sb.toString()
        }

        if (bookmarkEntries.isNotEmpty()) {
            sb.append("## Bookmarks\n\n")
            bookmarkEntries.forEach { bm ->
                sb.append("- **p.").append(bm.pageNumber + 1).append("** ")
                    .append(escapeInline(bm.title.ifBlank { "Untitled" }))
                if (bm.category.isNotBlank()) sb.append(" #").append(bm.category.trim().replace(Regex("\\s+"), "_"))
                sb.append('\n')
                if (bm.anchorSnippet.isNotBlank()) appendQuote(sb, bm.anchorSnippet, "  ")
                if (bm.description.isNotBlank()) {
                    sb.append("  - ").append(oneLine(bm.description)).append('\n')
                }
            }
            sb.append('\n')
        }

        if (noteEntries.isNotEmpty()) {
            sb.append("## Notes\n\n")
            noteEntries.forEach { (page, note) ->
                sb.append("- **p.").append(page + 1).append("** ").append(oneLine(note.text))
                val topics = note.topicTags.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                if (topics.isNotEmpty()) {
                    sb.append(' ').append(topics.joinToString(" ") { "#" + it.replace(Regex("\\s+"), "_") })
                }
                audioByAnnotationId[note.id]?.let { sb.append(" — ").append(audioLabel(it)) }
                sb.append('\n')
                note.backlinks.map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach {
                    sb.append("  - Link: ").append(oneLine(it)).append('\n')
                }
            }
            sb.append('\n')
        }

        if (markEntries.isNotEmpty()) {
            sb.append("## Highlights & Underlines\n\n")
            markEntries.forEach { (page, mark) ->
                sb.append("- **p.").append(page + 1).append("** (")
                    .append(mark.kind.label.lowercase(Locale.ROOT)).append(")")
                audioByAnnotationId[mark.id]?.let { sb.append(" — ").append(audioLabel(it)) }
                sb.append('\n')
                appendQuote(sb, mark.text, "  ")
            }
            sb.append('\n')
        }

        return sb.toString().trimEnd() + "\n"
    }

    /** `m:ss`, or `h:mm:ss` from one hour up. Negative offsets are treated as zero. */
    fun formatTimestamp(offsetMs: Long): String {
        val totalSeconds = (offsetMs.coerceAtLeast(0L) / 1000L)
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.ROOT, "%d:%02d", m, s)
    }

    private fun audioLabel(ref: StudySummaryAudioRef): String =
        "audio " + escapeInline(ref.clipLabel.ifBlank { "recording" }) + " @ " + formatTimestamp(ref.offsetMs)

    private fun appendQuote(sb: StringBuilder, raw: String, indent: String) {
        clean(raw).lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach {
            sb.append(indent).append("> ").append(it).append('\n')
        }
    }

    private fun clean(raw: String): String =
        StudyDocStage3Codec.sanitizeShortText(raw, MAX_ENTRY_CHARS)

    private fun oneLine(raw: String): String =
        clean(raw).replace(Regex("\\s*\\R\\s*"), " ")

    /** Keeps a title from breaking the heading or list line it is written on. */
    private fun escapeInline(raw: String): String =
        raw.replace(Regex("\\s*\\R\\s*"), " ").trim()
}
