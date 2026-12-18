package com.example.util

/**
 * User-controlled folders for PDF Studio documents (Chunk 4B-2d).
 * A folder is the document's `linkedSubject` tag, so no schema change or migration is required.
 * Folders are only created, renamed, merged or emptied by an explicit user action.
 */
object StudyDocFolders {
    const val FILTER_ALL = "ALL"
    const val FILTER_UNFILED = "__UNFILED__"

    data class FolderSummary(val name: String, val count: Int)

    data class RenamePlan(
        val valid: Boolean,
        val ids: List<String>,
        val target: String,
        val mergesIntoExisting: Boolean
    )

    fun normalize(raw: String): String = raw.trim().replace(Regex("\\s+"), " ")

    /** [docs] are (documentId, linkedSubject) pairs. */
    fun listFolders(docs: List<Pair<String, String>>): List<FolderSummary> =
        docs.map { normalize(it.second) }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .map { FolderSummary(it.key, it.value) }
            .sortedBy { it.name.lowercase() }

    fun matchesFilter(subject: String, filter: String): Boolean {
        val folder = normalize(subject)
        return when (filter) {
            FILTER_ALL -> true
            FILTER_UNFILED -> folder.isEmpty()
            else -> folder == filter
        }
    }

    fun planRename(docs: List<Pair<String, String>>, oldName: String, newNameRaw: String): RenamePlan {
        val from = normalize(oldName)
        val requested = normalize(newNameRaw)
        if (from.isEmpty() || requested.isEmpty()) return RenamePlan(false, emptyList(), "", false)
        val existing = listFolders(docs).firstOrNull {
            it.name.equals(requested, ignoreCase = true) && it.name != from
        }
        val target = existing?.name ?: requested
        if (target == from) return RenamePlan(false, emptyList(), target, false)
        val ids = docs.filter { normalize(it.second) == from }.map { it.first }
        return RenamePlan(ids.isNotEmpty(), ids, target, existing != null)
    }
}
