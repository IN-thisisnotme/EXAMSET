package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class VocabularyGlossaryDetails(
    val categoryLabel: String = "",
    val domain: String = "",
    val attributes: Map<String, String> = emptyMap(),
    val relatedTerms: List<String> = emptyList()
) {
    fun vocabTags(): List<String> {
        val raw = attributes[TAGS_ATTR_KEY]?.trim().orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(',', ';', '|')
            .map { normalizeTag(it) }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.ROOT) }
    }

    fun withTags(tags: List<String>): VocabularyGlossaryDetails {
        val clean = tags.map { normalizeTag(it) }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.ROOT) }
        val nextAttrs = attributes.toMutableMap()
        if (clean.isNotEmpty()) {
            nextAttrs[TAGS_ATTR_KEY] = clean.joinToString(", ")
        } else {
            nextAttrs.remove(TAGS_ATTR_KEY)
        }
        return copy(attributes = nextAttrs)
    }

    fun addingTags(incomingTags: List<String>): VocabularyGlossaryDetails {
        if (incomingTags.isEmpty()) return this
        return withTags(vocabTags() + incomingTags)
    }

    fun removingTag(tagToRemove: String): VocabularyGlossaryDetails {
        val target = normalizeTag(tagToRemove)
        if (target.isBlank()) return this
        return withTags(vocabTags().filterNot { it.equals(target, ignoreCase = true) })
    }

    fun isEmpty(): Boolean {
        return categoryLabel.isBlank() &&
            domain.isBlank() &&
            attributes.isEmpty() &&
            relatedTerms.isEmpty()
    }

    fun mergedWith(incoming: VocabularyGlossaryDetails): VocabularyGlossaryDetails {
        if (this.isEmpty()) return incoming
        if (incoming.isEmpty()) return this
        val mergedAttrs = linkedMapOf<String, String>().apply {
            putAll(attributes)
            incoming.attributes.forEach { (k, v) ->
                val ck = k.trim()
                val cv = v.trim()
                if (ck.isNotBlank() && cv.isNotBlank() && ck != TAGS_ATTR_KEY && !containsKey(ck)) {
                    put(ck, cv)
                }
            }
        }
        val mergedTags = (vocabTags() + incoming.vocabTags())
            .map { normalizeTag(it) }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.ROOT) }
        if (mergedTags.isNotEmpty()) {
            mergedAttrs[TAGS_ATTR_KEY] = mergedTags.joinToString(", ")
        }
        val mergedRelated = (relatedTerms + incoming.relatedTerms)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.ROOT) }
        return VocabularyGlossaryDetails(
            categoryLabel = categoryLabel.ifBlank { incoming.categoryLabel }.trim(),
            domain = domain.ifBlank { incoming.domain }.trim(),
            attributes = mergedAttrs,
            relatedTerms = mergedRelated
        )
    }

    fun toJson(): JSONObject = JSONObject().apply {
        if (categoryLabel.isNotBlank()) put("categoryLabel", categoryLabel.trim())
        if (domain.isNotBlank()) put("domain", domain.trim())
        if (attributes.isNotEmpty()) {
            put("attributes", JSONObject().apply {
                attributes.forEach { (k, v) ->
                    val ck = k.trim()
                    val cv = v.trim()
                    if (ck.isNotBlank() && cv.isNotBlank()) put(ck, cv)
                }
            })
        }
        if (relatedTerms.isNotEmpty()) {
            put("relatedTerms", JSONArray().apply {
                relatedTerms.map { it.trim() }.filter { it.isNotBlank() }.distinct().forEach { put(it) }
            })
        }
    }

    companion object {
        const val TAGS_ATTR_KEY = "tags"

        fun normalizeTag(raw: String): String {
            return raw.trim()
                .removePrefix("#")
                .trim()
                .replace(Regex("\\s+"), " ")
        }

        fun fromJson(obj: JSONObject?): VocabularyGlossaryDetails {
            if (obj == null) return VocabularyGlossaryDetails()
            val attrsObj = obj.optJSONObject("attributes")
            val attrs = linkedMapOf<String, String>()
            if (attrsObj != null) {
                val keys = attrsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next().trim()
                    val v = attrsObj.optString(k, "").trim()
                    if (k.isNotBlank() && v.isNotBlank()) attrs[k] = v
                }
            }
            val relArr = obj.optJSONArray("relatedTerms")
            val rel = buildList {
                if (relArr != null) {
                    for (i in 0 until relArr.length()) {
                        val s = relArr.optString(i, "").trim()
                        if (s.isNotBlank()) add(s)
                    }
                }
            }.distinctBy { it.lowercase(Locale.ROOT) }
            return VocabularyGlossaryDetails(
                categoryLabel = obj.optString("categoryLabel", "").trim(),
                domain = obj.optString("domain", "").trim(),
                attributes = attrs,
                relatedTerms = rel
            )
        }
    }
}

data class VocabularyFolder(
    val id: String = UUID.randomUUID().toString(),
    val language: String = "English",
    val parentId: String? = null,
    val name: String,
    val canonicalPathKey: String = VocabularyFolderPathHelper.canonicalSegmentKey(name),
    val aliases: List<String> = emptyList(),
    val description: String = "",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("language", language.trim().ifBlank { "English" })
        put("parentId", parentId ?: JSONObject.NULL)
        put("name", name.trim())
        put("canonicalPathKey", canonicalPathKey.trim())
        if (aliases.isNotEmpty()) {
            put("aliases", JSONArray().apply { aliases.forEach { put(it.trim()) } })
        }
        if (description.isNotBlank()) put("description", description.trim())
        put("sortOrder", sortOrder)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(obj: JSONObject?): VocabularyFolder? {
            if (obj == null) return null
            val name = obj.optString("name", "").trim().replace(Regex("\\s+"), " ")
            if (name.isBlank()) return null
            val id = obj.optString("id", "").trim().ifBlank { UUID.randomUUID().toString() }
            val parentRaw = if (obj.isNull("parentId")) "" else obj.optString("parentId", "").trim()
            val aliasesArr = obj.optJSONArray("aliases")
            val aliases = buildList {
                if (aliasesArr != null) {
                    for (i in 0 until aliasesArr.length()) {
                        val v = aliasesArr.optString(i, "").trim()
                        if (v.isNotBlank()) add(v)
                    }
                }
            }.distinctBy { it.lowercase(Locale.ROOT) }
            val canonical = obj.optString("canonicalPathKey", "").trim().lowercase(Locale.ROOT)
                .ifBlank { VocabularyFolderPathHelper.canonicalSegmentKey(name) }
            val now = System.currentTimeMillis()
            return VocabularyFolder(
                id = id,
                language = obj.optString("language", "English").trim().ifBlank { "English" },
                parentId = parentRaw.takeIf { it.isNotBlank() },
                name = name,
                canonicalPathKey = canonical,
                aliases = aliases,
                description = obj.optString("description", "").trim(),
                sortOrder = obj.optInt("sortOrder", 0),
                createdAt = obj.optLong("createdAt", now).takeIf { it > 0L } ?: now,
                updatedAt = obj.optLong("updatedAt", now).takeIf { it > 0L } ?: now
            )
        }

        fun serializeList(folders: List<VocabularyFolder>): String {
            val arr = JSONArray()
            folders.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun deserializeList(raw: String?): List<VocabularyFolder> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        fromJson(arr.optJSONObject(i))?.let { add(it) }
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

data class VocabularyEntryFolderLink(
    val entryId: String,
    val folderId: String,
    val isPrimary: Boolean = true,
    val folderNote: String = "",
    val assignedAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("entryId", entryId)
        put("folderId", folderId)
        put("isPrimary", isPrimary)
        if (folderNote.isNotBlank()) put("folderNote", folderNote.trim())
        put("assignedAt", assignedAt)
    }

    companion object {
        fun fromJson(obj: JSONObject?): VocabularyEntryFolderLink? {
            if (obj == null) return null
            val entryId = obj.optString("entryId", "").trim()
            val folderId = obj.optString("folderId", "").trim()
            if (entryId.isBlank() || folderId.isBlank()) return null
            return VocabularyEntryFolderLink(
                entryId = entryId,
                folderId = folderId,
                isPrimary = obj.optBoolean("isPrimary", true),
                folderNote = obj.optString("folderNote", "").trim(),
                assignedAt = obj.optLong("assignedAt", System.currentTimeMillis())
            )
        }

        fun serializeList(links: List<VocabularyEntryFolderLink>): String {
            val arr = JSONArray()
            links.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun deserializeList(raw: String?): List<VocabularyEntryFolderLink> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        fromJson(arr.optJSONObject(i))?.let { add(it) }
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

object VocabularyFolderPathHelper {
    // [DEPRECATED 2026-12-01] Reason: Dropped 3rd+ level sub-child ("child of child") nesting so Topic Folders stay clean (Parent > Child) and finer nuances act as #tags. Restore if: deep folder nesting > 2 levels is ever re-enabled.
    // const val MAX_FOLDER_DEPTH = 6
    const val MAX_FOLDER_DEPTH = 2
    const val AI_RECOMMENDED_MAX_DEPTH = 2
    const val MIN_SUBFOLDER_WORDS_THRESHOLD = 10
    private val DELIMITER_REGEX = Regex("\\s*(?:>|»|->|/)\\s*")

    fun parseAllSegments(rawPath: String): List<String> {
        val cleaned = rawPath.trim().replace(DELIMITER_REGEX, " > ")
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split(">")
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotBlank() }
    }

    fun parseSegments(rawPath: String, maxDepth: Int = MAX_FOLDER_DEPTH): List<String> =
        parseAllSegments(rawPath).take(maxDepth.coerceAtLeast(1))

    fun normalizeDisplayPath(rawPath: String, maxDepth: Int = MAX_FOLDER_DEPTH): String =
        parseSegments(rawPath, maxDepth).joinToString(" > ")

    fun foldPluralSegmentForCanonicalKey(segment: String): String {
        val lower = segment.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        if (lower.length <= 3) return lower
        if (lower.endsWith("ies") && lower.length > 4) {
            return "${lower.dropLast(3)}y"
        }
        if (lower.endsWith("s") &&
            !lower.endsWith("ss") &&
            !lower.endsWith("us") &&
            !lower.endsWith("is") &&
            !lower.endsWith("ics") &&
            !lower.endsWith("ous")
        ) {
            return lower.dropLast(1)
        }
        return lower
    }

    fun canonicalSegmentKey(segment: String): String = foldPluralSegmentForCanonicalKey(segment)

    fun buildCanonicalPathKey(segments: List<String>): String =
        segments.map { canonicalSegmentKey(it) }.filter { it.isNotBlank() }.joinToString(" > ")

    fun mergeFoldersForRestore(
        existing: List<VocabularyFolder>,
        incoming: List<VocabularyFolder>,
        folderIdRemap: MutableMap<String, String> = mutableMapOf()
    ): List<VocabularyFolder> {
        val resultMap = linkedMapOf<String, VocabularyFolder>()
        val keyToId = mutableMapOf<String, String>()

        fun normKey(f: VocabularyFolder): String =
            "${f.language.trim().lowercase(Locale.ROOT)}|${f.canonicalPathKey.trim().lowercase(Locale.ROOT)}"

        existing.forEach { f ->
            resultMap[f.id] = f
            keyToId.putIfAbsent(normKey(f), f.id)
        }

        incoming.forEach { inc ->
            val k = normKey(inc)
            val matchedId = if (resultMap.containsKey(inc.id)) inc.id else keyToId[k]
            if (matchedId == null) {
                val resolvedParent = inc.parentId?.let { folderIdRemap[it] ?: it }
                val inserted = inc.copy(parentId = resolvedParent)
                resultMap[inserted.id] = inserted
                keyToId[k] = inserted.id
            } else {
                folderIdRemap[inc.id] = matchedId
                val ex = resultMap.getValue(matchedId)
                val preferInc = inc.updatedAt > ex.updatedAt
                val mergedAliases = (ex.aliases + inc.aliases)
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinctBy { it.lowercase(Locale.ROOT) }
                resultMap[matchedId] = (if (preferInc) inc else ex).copy(
                    id = ex.id,
                    parentId = ex.parentId ?: inc.parentId?.let { folderIdRemap[it] ?: it },
                    aliases = mergedAliases,
                    description = if (preferInc) inc.description.ifBlank { ex.description } else ex.description.ifBlank { inc.description },
                    updatedAt = maxOf(ex.updatedAt, inc.updatedAt)
                )
            }
        }
        return resultMap.values.toList()
    }

    fun mergeEntryFolderLinksForRestore(
        existing: List<VocabularyEntryFolderLink>,
        incoming: List<VocabularyEntryFolderLink>,
        entryIdRemap: Map<String, String>,
        folderIdRemap: Map<String, String>,
        validFolderIds: Set<String>? = null
    ): List<VocabularyEntryFolderLink> {
        val map = linkedMapOf<Pair<String, String>, VocabularyEntryFolderLink>()
        fun absorb(link: VocabularyEntryFolderLink, remap: Boolean) {
            val eId = if (remap) (entryIdRemap[link.entryId] ?: link.entryId) else link.entryId
            val fId = if (remap) (folderIdRemap[link.folderId] ?: link.folderId) else link.folderId
            if (eId.isBlank() || fId.isBlank()) return
            if (validFolderIds != null && fId !in validFolderIds) return
            val key = eId to fId
            val cur = map[key]
            map[key] = if (cur == null) {
                link.copy(entryId = eId, folderId = fId)
            } else {
                cur.copy(
                    isPrimary = cur.isPrimary || link.isPrimary,
                    folderNote = cur.folderNote.ifBlank { link.folderNote },
                    assignedAt = minOf(cur.assignedAt, link.assignedAt)
                )
            }
        }
        existing.forEach { absorb(it, remap = false) }
        incoming.forEach { absorb(it, remap = true) }
        return map.values.toList()
    }
}

data class VocabularyFolderNodeSummary(
    val folder: VocabularyFolder,
    val depth: Int,
    val breadcrumbNames: List<String>,
    val breadcrumbDisplay: String,
    val directEntryIds: Set<String>,
    val cumulativeEntryIds: Set<String>,
    val subFolderIds: List<String>,
    val childCount: Int,
    val dueCount: Int,
    val masteredCount: Int
) {
    val directUniqueWords: Int get() = directEntryIds.size
    val cumulativeUniqueWords: Int get() = cumulativeEntryIds.size
}

data class CompiledVocabularyFolderTree(
    val language: String,
    val roots: List<VocabularyFolderNodeSummary>,
    val allNodesOrdered: List<VocabularyFolderNodeSummary>,
    val nodeById: Map<String, VocabularyFolderNodeSummary>,
    val childrenByParentId: Map<String?, List<VocabularyFolderNodeSummary>>,
    val entryFolderIdsByEntryId: Map<String, List<String>>,
    val folderNotesByEntryId: Map<String, List<Pair<String, String>>>,
    val unlinkedUniqueWords: Int
)

/**
 * Persisted exclusion lock for words deemed uncategorizable for topic folders.
 * Prevents future AI categorization prompts from re-querying discarded words
 * unless explicitly unlocked via user recheck permission.
 * Discarding only excludes from topic folders; A1–C2 decks, SM-2 SRS & WOTD remain untouched.
 */
data class VocabularyCategorizationExclusion(
    val id: String = UUID.randomUUID().toString(),
    val entryId: String = "",
    val language: String = "English",
    val wordKey: String,
    val word: String,
    val reason: String = "",
    val discardedAt: Long = System.currentTimeMillis(),
    val recheckCount: Int = 0
) {
    fun canonicalKey(): String {
        val lang = language.trim().ifBlank { "English" }.lowercase(Locale.ROOT)
        val wKey = wordKey.trim().lowercase(Locale.ROOT).ifBlank { entryId.trim().lowercase(Locale.ROOT) }
        return "$lang|$wKey"
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        if (entryId.isNotBlank()) put("entryId", entryId)
        put("language", language.trim().ifBlank { "English" })
        put("wordKey", wordKey.trim())
        put("word", word.trim())
        if (reason.isNotBlank()) put("reason", reason.trim())
        put("discardedAt", discardedAt)
        put("recheckCount", recheckCount)
    }

    companion object {
        fun fromJson(obj: JSONObject?): VocabularyCategorizationExclusion? {
            if (obj == null) return null
            val word = obj.optString("word", "").trim()
            val rawWordKey = obj.optString("wordKey", "").trim()
            val entryId = obj.optString("entryId", "").trim()
            val wordKey = rawWordKey.ifBlank { VocabularyEntry.normalizeVocabularyWordKey(word) }
            if (wordKey.isBlank() && entryId.isBlank()) return null
            val now = System.currentTimeMillis()
            return VocabularyCategorizationExclusion(
                id = obj.optString("id", "").trim().ifBlank { UUID.randomUUID().toString() },
                entryId = entryId,
                language = obj.optString("language", "English").trim().ifBlank { "English" },
                wordKey = wordKey,
                word = word.ifBlank { wordKey },
                reason = obj.optString("reason", "").trim(),
                discardedAt = obj.optLong("discardedAt", now).takeIf { it > 0L } ?: now,
                recheckCount = obj.optInt("recheckCount", 0).coerceAtLeast(0)
            )
        }

        fun serializeList(items: List<VocabularyCategorizationExclusion>): String {
            val arr = JSONArray()
            items.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun deserializeList(raw: String?): List<VocabularyCategorizationExclusion> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        fromJson(arr.optJSONObject(i))?.let { add(it) }
                    }
                }
            }.getOrDefault(emptyList())
        }

        fun mergeForRestore(
            existing: List<VocabularyCategorizationExclusion>,
            incoming: List<VocabularyCategorizationExclusion>,
            entryIdRemap: Map<String, String> = emptyMap()
        ): List<VocabularyCategorizationExclusion> {
            val map = linkedMapOf<String, VocabularyCategorizationExclusion>()
            existing.forEach { item ->
                map[item.canonicalKey()] = item
            }
            incoming.forEach { rawInc ->
                val remappedEntryId = rawInc.entryId.takeIf { it.isNotBlank() }?.let { entryIdRemap[it] ?: it }.orEmpty()
                val inc = if (remappedEntryId != rawInc.entryId) rawInc.copy(entryId = remappedEntryId) else rawInc
                val key = inc.canonicalKey()
                val cur = map[key]
                map[key] = if (cur == null) {
                    inc
                } else {
                    val preferInc = inc.discardedAt > cur.discardedAt
                    cur.copy(
                        entryId = cur.entryId.ifBlank { inc.entryId },
                        word = cur.word.ifBlank { inc.word },
                        reason = if (preferInc) inc.reason.ifBlank { cur.reason } else cur.reason.ifBlank { inc.reason },
                        discardedAt = maxOf(cur.discardedAt, inc.discardedAt),
                        recheckCount = maxOf(cur.recheckCount, inc.recheckCount)
                    )
                }
            }
            return map.values.sortedByDescending { it.discardedAt }
        }
    }
}

