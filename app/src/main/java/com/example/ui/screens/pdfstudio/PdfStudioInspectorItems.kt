package com.example.ui.screens.pdfstudio

import com.example.model.MaskTapeBox
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.TextMarkupAnnotation

/** Chunk 4G-1/4G-3: list, filter, delete, topic and audio-link logic for the Annotations tab. No Compose here. */

/** Lines of one text mask share a group (texttape_<selection>_<line>); any other mask stands alone. */
internal fun maskGroupId(id: String): String =
    if (id.startsWith("texttape_") && id.count { it == '_' } > 1) id.substringBeforeLast('_') else id

internal fun groupMasks(masks: List<MaskTapeBox>): List<List<MaskTapeBox>> =
    masks.groupBy { maskGroupId(it.id) }.values.toList()

internal fun markupRects(markup: TextMarkupAnnotation): List<NormalizedRect> =
    if (markup.quads.isEmpty()) listOfNotNull(markup.rect)
    else markup.quads.map { q ->
        val xs = listOf(q.p1.x, q.p2.x, q.p3.x, q.p4.x)
        val ys = listOf(q.p1.y, q.p2.y, q.p3.y, q.p4.y)
        NormalizedRect(xs.min(), ys.min(), xs.max() - xs.min(), ys.max() - ys.min())
    }

internal data class InspectorFilter(
    val type: String? = null,
    val colorHex: String? = null,
    val page: Int? = null,
    /** Chunk 4G-3: keep only entries carrying this topic tag (case-insensitive). */
    val topic: String? = null,
    /** Chunk 4G-3: keep only entries that have linked audio. */
    val audioOnly: Boolean = false
) {
    fun matches(
        entryType: String,
        entryColor: String?,
        entryPage: Int,
        entryTopics: List<String> = emptyList(),
        entryHasAudio: Boolean = false
    ): Boolean =
        (type == null || type == entryType) &&
            (colorHex == null || colorHex.equals(entryColor, ignoreCase = true)) &&
            (page == null || page == entryPage) &&
            (topic == null || entryTopics.any { it.equals(topic, ignoreCase = true) }) &&
            (!audioOnly || entryHasAudio)
}

/** Chunk 4G-3: topic tags are short, few and unique ignoring case. */
internal const val MAX_TOPIC_TAGS = 8
internal const val MAX_TOPIC_LENGTH = 32

/** Splits typed text on commas, semicolons and new lines; drops a leading `#`, blanks and repeats. */
internal fun parseTopicTags(input: String): List<String> {
    val seen = HashSet<String>()
    val out = ArrayList<String>()
    for (raw in input.split(',', ';', '\n')) {
        val tag = raw.trim().trimStart('#').trim().take(MAX_TOPIC_LENGTH).trim()
        if (tag.isEmpty() || !seen.add(tag.lowercase())) continue
        out += tag
        if (out.size == MAX_TOPIC_TAGS) break
    }
    return out
}

/** Distinct topics for the filter menu: first spelling seen is shown, sorted ignoring case. */
internal fun topicOptions(tagLists: List<List<String>>): List<String> {
    val byKey = LinkedHashMap<String, String>()
    tagLists.forEach { tags -> tags.forEach { byKey.putIfAbsent(it.lowercase(), it) } }
    return byKey.values.sortedBy { it.lowercase() }
}

/** Replaces the topic tags of one sticky note; every other annotation is untouched. */
internal fun withNoteTopics(
    payload: PageAnnotationsPayload,
    noteId: String,
    tags: List<String>
): PageAnnotationsPayload = payload.copy(
    textNotes = payload.textNotes.map { if (it.id == noteId) it.copy(topicTags = tags) else it }
)

/** Ids the recorder can link audio to on a page (it drops cues for these four kinds). */
internal fun drawingAnnotationIds(payload: PageAnnotationsPayload): Set<String> = buildSet {
    payload.inkStrokes.forEach { add(it.id) }
    payload.highlights.forEach { add(it.id) }
    payload.shapes.forEach { add(it.id) }
}

/**
 * The annotation to play for a list entry covering [ids]: the one whose audio cue has the smallest
 * offset (ties: clip name, then id, so the pick is stable). Null when none of them has audio.
 */
internal fun earliestAudioLink(ids: Set<String>, links: Map<String, PdfAudioAnnotationLink>): String? =
    ids.filter { it in links }.minWithOrNull(
        compareBy<String>({ links.getValue(it).offsetMs }, { links.getValue(it).clipId }, { it })
    )

/** Removes the listed markups, notes, canvas objects and masks from one page; the rest is untouched. */
internal fun deleteFromPage(
    payload: PageAnnotationsPayload,
    masks: List<MaskTapeBox>,
    ids: Set<String>
): Pair<PageAnnotationsPayload, List<MaskTapeBox>> = payload.copy(
    textMarkups = payload.textMarkups.filterNot { it.id in ids },
    textNotes = payload.textNotes.filterNot { it.id in ids },
    canvasObjects = payload.canvasObjects.filterNot { it.id in ids }
) to masks.filterNot { it.id in ids }
