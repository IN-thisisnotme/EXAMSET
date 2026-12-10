package com.example.model

import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

enum class PageIndexStatus(val wireName: String, val label: String) {
    NOT_INDEXED("NOT_INDEXED", "Not indexed yet"),
    INDEXED_NATIVE("INDEXED_NATIVE", "Native text indexed"),
    INDEXED_OCR("INDEXED_OCR", "OCR indexed"),
    NO_SELECTABLE_TEXT("NO_SELECTABLE_TEXT", "No selectable text"),
    FAILED("FAILED", "Indexing failed");

    companion object {
        fun fromWire(raw: String?): PageIndexStatus =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: NOT_INDEXED
    }
}

enum class StudyDocSearchScope(val wireName: String, val label: String) {
    CURRENT_PAGE("CURRENT_PAGE", "Current Page"),
    CURRENT_DOCUMENT("CURRENT_DOCUMENT", "Current Doc"),
    PAGE_RANGE("PAGE_RANGE", "Page Range"),
    ALL_OPEN_TABS("ALL_OPEN_TABS", "All Open Tabs"),
    ENTIRE_LIBRARY("ENTIRE_LIBRARY", "Entire Library");

    companion object {
        fun fromWire(raw: String?): StudyDocSearchScope =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: CURRENT_DOCUMENT
    }
}

enum class StudyDocSearchSource(val wireName: String, val label: String) {
    NATIVE("NATIVE", "Native"),
    OCR("OCR", "OCR"),
    NOTE("NOTE", "Notes"),
    BOOKMARK("BOOKMARK", "Bookmarks");

    companion object {
        fun fromWire(raw: String?): StudyDocSearchSource = when {
            raw.equals("PDF", ignoreCase = true) || raw.equals("NATIVE", ignoreCase = true) -> NATIVE
            raw.equals("OCR", ignoreCase = true) -> OCR
            raw.equals("Note", ignoreCase = true) || raw.equals("Notes", ignoreCase = true) -> NOTE
            raw.equals("Bookmark", ignoreCase = true) || raw.equals("Bookmarks", ignoreCase = true) -> BOOKMARK
            else -> OCR
        }

        val ALL: Set<StudyDocSearchSource> = setOf(NATIVE, OCR, NOTE, BOOKMARK)
    }
}

data class SearchSnippetHighlight(
    val start: Int,
    val endExclusive: Int
)

data class StudyDocSearchFilters(
    val scope: StudyDocSearchScope = StudyDocSearchScope.CURRENT_DOCUMENT,
    val pageRangeStart: Int = 1,
    val pageRangeEnd: Int = 1,
    val exactPhrase: Boolean = false,
    val wholeWord: Boolean = false,
    val caseSensitive: Boolean = false,
    val sources: Set<StudyDocSearchSource> = StudyDocSearchSource.ALL
) {
    fun normalized(totalPages: Int): StudyDocSearchFilters {
        val safeTotal = totalPages.coerceAtLeast(1)
        val rawStart = pageRangeStart.coerceIn(1, safeTotal)
        val rawEnd = pageRangeEnd.coerceIn(1, safeTotal)
        return copy(
            pageRangeStart = minOf(rawStart, rawEnd),
            pageRangeEnd = maxOf(rawStart, rawEnd),
            sources = if (sources.isEmpty()) StudyDocSearchSource.ALL else sources
        )
    }
}

data class StudyDocIndexSummary(
    val documentId: String = "",
    val totalPages: Int = 0,
    val indexedNativePages: Int = 0,
    val indexedOcrPages: Int = 0,
    val noSelectableTextPages: Int = 0,
    val failedPages: Int = 0,
    val notIndexedPages: Int = 0,
    val isIndexing: Boolean = false,
    val isPaused: Boolean = false
) {
    val indexedPages: Int
        get() = indexedNativePages + indexedOcrPages + noSelectableTextPages

    val isFullyProcessed: Boolean
        get() = totalPages > 0 && notIndexedPages == 0 && failedPages == 0
}

data class SessionSearchState(
    val query: String = "",
    val filters: StudyDocSearchFilters = StudyDocSearchFilters(),
    val results: List<StudyDocSearchMatch> = emptyList(),
    val activeResultIndex: Int = -1,
    val isStale: Boolean = false
)

enum class BookmarkImportance(val wireName: String, val label: String, val rank: Int) {
    LOW("LOW", "Low", 0),
    NORMAL("NORMAL", "Normal", 1),
    HIGH("HIGH", "High", 2),
    CRITICAL("CRITICAL", "Critical", 3);

    companion object {
        fun fromWire(raw: String?): BookmarkImportance =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: NORMAL
    }
}

data class HierarchicalBookmarkModel(
    val id: String,
    val documentId: String,
    val parentId: String? = null,
    val isFolder: Boolean = false,
    val pageNumber: Int = 0,
    val title: String,
    val description: String = "",
    val category: String = "",
    val colorHex: String = "#F59E0B",
    val importance: BookmarkImportance = BookmarkImportance.NORMAL,
    val anchorSnippet: String = "",
    val anchorRect: NormalizedRect? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class BookmarkTreeNode(
    val bookmark: HierarchicalBookmarkModel,
    val depth: Int,
    val children: List<BookmarkTreeNode>
)

data class BookmarkImportParseResult(
    val imported: List<HierarchicalBookmarkModel>,
    val skippedCount: Int = 0,
    val warnings: List<String> = emptyList()
)

object StudyDocStage3Codec {

    private val SAFE_HEX_COLOR_REGEX = Regex("""^#[0-9A-Fa-f]{6}$""")
    const val MAX_IMPORT_BOOKMARKS = 1000
    const val MAX_BOOKMARK_TREE_DEPTH = 10

    fun sanitizeHexColor(raw: String?, fallback: String = "#F59E0B"): String {
        val t = raw?.trim().orEmpty()
        return if (SAFE_HEX_COLOR_REGEX.matches(t)) t.uppercase(Locale.ROOT) else fallback
    }

    fun sanitizeShortText(raw: String?, maxLen: Int = 160): String =
        raw.orEmpty()
            .replace(Regex("""[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]"""), "")
            .trim()
            .take(maxLen)

    fun encodeNormalizedRect(rect: NormalizedRect?): String {
        if (rect == null) return ""
        return JSONObject().apply {
            put("x", rect.x.coerceIn(0f, 1f).toDouble())
            put("y", rect.y.coerceIn(0f, 1f).toDouble())
            put("width", rect.width.coerceIn(0.001f, 1f).toDouble())
            put("height", rect.height.coerceIn(0.001f, 1f).toDouble())
        }.toString()
    }

    fun parseNormalizedRect(raw: String?): NormalizedRect? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val x = obj.optDouble("x", Double.NaN).toFloat()
            val y = obj.optDouble("y", Double.NaN).toFloat()
            val w = obj.optDouble("width", Double.NaN).toFloat()
            val h = obj.optDouble("height", Double.NaN).toFloat()
            if (x.isNaN() || y.isNaN() || w.isNaN() || h.isNaN()) return null
            NormalizedRect(
                x = x.coerceIn(0f, 1f),
                y = y.coerceIn(0f, 1f),
                width = w.coerceIn(0.001f, 1f),
                height = h.coerceIn(0.001f, 1f)
            )
        }.getOrNull()
    }

    fun encodeBookmarkToJson(item: HierarchicalBookmarkModel): JSONObject = JSONObject().apply {
        put("id", item.id)
        put("documentId", item.documentId)
        put("parentId", item.parentId ?: JSONObject.NULL)
        put("isFolder", item.isFolder)
        put("pageNumber", item.pageNumber.coerceAtLeast(0))
        put("title", item.title)
        put("description", item.description)
        put("category", item.category)
        put("colorHex", sanitizeHexColor(item.colorHex))
        put("importance", item.importance.wireName)
        put("anchorSnippet", item.anchorSnippet)
        val rectStr = encodeNormalizedRect(item.anchorRect)
        if (rectStr.isNotEmpty()) put("anchorRect", JSONObject(rectStr))
        put("sortOrder", item.sortOrder)
        put("createdAt", item.createdAt)
        put("updatedAt", item.updatedAt)
    }

    /**
     * Checks whether assigning [candidateParentId] to [bookmarkId] would create a cycle or exceed max depth.
     */
    fun wouldCreateBookmarkCycle(
        bookmarkId: String,
        candidateParentId: String?,
        allById: Map<String, HierarchicalBookmarkModel>
    ): Boolean {
        if (candidateParentId.isNullOrBlank()) return false
        if (candidateParentId == bookmarkId) return true
        var cursor: String? = candidateParentId
        val visited = mutableSetOf(bookmarkId)
        var depth = 0
        while (!cursor.isNullOrBlank()) {
            if (!visited.add(cursor)) return true
            depth++
            if (depth >= MAX_BOOKMARK_TREE_DEPTH) return true
            val parent = allById[cursor] ?: break
            if (!parent.isFolder) return true
            cursor = parent.parentId
        }
        return false
    }

    fun buildBookmarkTree(items: List<HierarchicalBookmarkModel>): List<BookmarkTreeNode> {
        val sorted = items.sortedWith(
            compareBy<HierarchicalBookmarkModel> { !it.isFolder }
                .thenBy { it.sortOrder }
                .thenBy { it.pageNumber }
                .thenBy { it.createdAt }
        )
        val byId = sorted.associateBy { it.id }
        val childrenMap = LinkedHashMap<String?, MutableList<HierarchicalBookmarkModel>>()
        for (item in sorted) {
            val validParent = item.parentId?.takeIf { pid ->
                pid != item.id && byId[pid]?.isFolder == true && !wouldCreateBookmarkCycle(item.id, pid, byId)
            }
            childrenMap.getOrPut(validParent) { mutableListOf() }.add(item)
        }
        val visited = mutableSetOf<String>()
        fun walk(parentId: String?, depth: Int): List<BookmarkTreeNode> {
            if (depth > MAX_BOOKMARK_TREE_DEPTH) return emptyList()
            return childrenMap[parentId].orEmpty().mapNotNull { item ->
                if (!visited.add(item.id)) null
                else BookmarkTreeNode(
                    bookmark = item,
                    depth = depth,
                    children = if (item.isFolder) walk(item.id, depth + 1) else emptyList()
                )
            }
        }
        return walk(null, 0)
    }

    fun flattenBookmarkTree(nodes: List<BookmarkTreeNode>): List<BookmarkTreeNode> = buildList {
        fun visit(list: List<BookmarkTreeNode>) {
            list.forEach { n ->
                add(n)
                if (n.children.isNotEmpty()) visit(n.children)
            }
        }
        visit(nodes)
    }

    fun collectDescendantIds(
        rootId: String,
        allItems: List<HierarchicalBookmarkModel>
    ): Set<String> {
        val result = linkedSetOf(rootId)
        var added = true
        while (added) {
            added = false
            for (item in allItems) {
                if (item.parentId != null && item.parentId in result && item.id !in result) {
                    result.add(item.id)
                    added = true
                }
            }
        }
        return result
    }

    fun legacyBookmarksToHierarchical(
        documentId: String,
        legacyItems: List<PageBookmarkItem>,
        existingBookmarks: List<HierarchicalBookmarkModel>
    ): List<HierarchicalBookmarkModel> {
        val existingPages = existingBookmarks.filter { !it.isFolder }.map { it.pageNumber }.toSet()
        return legacyItems.mapIndexedNotNull { idx, bm ->
            if (bm.page in existingPages) null
            else HierarchicalBookmarkModel(
                id = "legacy_${documentId}_${bm.page}",
                documentId = documentId,
                parentId = null,
                isFolder = false,
                pageNumber = bm.page.coerceAtLeast(0),
                title = sanitizeShortText(bm.label, 120).ifBlank { "Page ${bm.page + 1}" },
                importance = BookmarkImportance.NORMAL,
                sortOrder = idx,
                createdAt = bm.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                updatedAt = bm.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis()
            )
        }
    }

    fun exportBookmarksToJson(
        documentTitle: String,
        bookmarks: List<HierarchicalBookmarkModel>
    ): String = JSONObject().apply {
        put("format", "examset_hierarchical_bookmarks")
        put("schemaVersion", 1)
        put("documentTitle", sanitizeShortText(documentTitle, 140))
        put("exportedAt", System.currentTimeMillis())
        put("bookmarks", JSONArray().apply {
            bookmarks.forEach { put(encodeBookmarkToJson(it)) }
        })
    }.toString(2)

    fun exportBookmarksToMarkdown(
        documentTitle: String,
        bookmarks: List<HierarchicalBookmarkModel>
    ): String {
        val sb = StringBuilder()
        sb.append("# Bookmarks — ").append(sanitizeShortText(documentTitle, 140).ifBlank { "Study Document" }).append('\n').append('\n')
        val tree = buildBookmarkTree(bookmarks)
        fun writeNodes(nodes: List<BookmarkTreeNode>, indentLevel: Int) {
            nodes.forEach { node ->
                val bm = node.bookmark
                val indent = "  ".repeat(indentLevel.coerceIn(0, 8))
                if (bm.isFolder) {
                    sb.append(indent).append("- **").append(bm.title).append("** [Folder]")
                    if (bm.category.isNotBlank()) sb.append(" (`").append(bm.category).append("`)")
                    sb.append('\n')
                } else {
                    sb.append(indent).append("- [p.").append(bm.pageNumber + 1).append("] ")
                    sb.append(bm.title)
                    if (bm.importance != BookmarkImportance.NORMAL) {
                        sb.append(" **[").append(bm.importance.label).append("]**")
                    }
                    if (bm.category.isNotBlank()) sb.append(" #").append(bm.category.replace(" ", "_"))
                    sb.append('\n')
                    if (bm.anchorSnippet.isNotBlank()) {
                        sb.append(indent).append("  > ").append(bm.anchorSnippet).append('\n')
                    }
                    if (bm.description.isNotBlank()) {
                        sb.append(indent).append("  - ").append(bm.description).append('\n')
                    }
                }
                if (node.children.isNotEmpty()) {
                    writeNodes(node.children, indentLevel + 1)
                }
            }
        }
        writeNodes(tree, 0)
        return sb.toString()
    }

    fun parseImportedBookmarksJson(
        rawJson: String,
        targetDocumentId: String,
        maxPages: Int
    ): BookmarkImportParseResult {
        if (rawJson.length > 2 * 1024 * 1024) {
            throw IllegalArgumentException("Bookmark import file exceeds 2 MB safety limit.")
        }
        val trimmed = rawJson.trim()
        val arr = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                root.optJSONArray("bookmarks")
                    ?: throw IllegalArgumentException("Missing 'bookmarks' array in JSON file.")
            }
            else -> throw IllegalArgumentException("Unsupported JSON bookmark payload.")
        }

        val count = minOf(arr.length(), MAX_IMPORT_BOOKMARKS)
        val warnings = mutableListOf<String>()
        if (arr.length() > MAX_IMPORT_BOOKMARKS) {
            warnings += "Truncated import to first $MAX_IMPORT_BOOKMARKS bookmarks."
        }
        val rawItems = mutableListOf<HierarchicalBookmarkModel>()
        val seenIds = mutableSetOf<String>()
        var skipped = 0
        val safeMaxPage = (maxPages - 1).coerceAtLeast(0)
        val now = System.currentTimeMillis()

        for (i in 0 until count) {
            val obj = arr.optJSONObject(i)
            if (obj == null) {
                skipped++
                continue
            }
            val title = sanitizeShortText(obj.optString("title", obj.optString("label", "")), 140)
            if (title.isBlank()) {
                skipped++
                continue
            }
            val rawId = sanitizeShortText(obj.optString("id", ""), 80)
                .replace(Regex("""[^a-zA-Z0-9_.-]"""), "_")
                .ifBlank { "imp_${targetDocumentId}_$i" }
            val uniqueId = if (seenIds.add(rawId)) rawId else "${rawId}_$i"
            val parentId = sanitizeShortText(obj.optString("parentId", ""), 80)
                .takeIf { it.isNotBlank() && it != "null" && it != uniqueId }
            val isFolder = obj.optBoolean("isFolder", false)
            val pageRaw = if (obj.has("pageNumber")) obj.optInt("pageNumber", 0) else obj.optInt("page", 0)
            val page = pageRaw.coerceIn(0, safeMaxPage)
            val rectObj = obj.optJSONObject("anchorRect")
            val rect = rectObj?.let { parseNormalizedRect(it.toString()) }

            rawItems += HierarchicalBookmarkModel(
                id = uniqueId,
                documentId = targetDocumentId,
                parentId = parentId,
                isFolder = isFolder,
                pageNumber = page,
                title = title,
                description = sanitizeShortText(obj.optString("description", ""), 400),
                category = sanitizeShortText(obj.optString("category", ""), 60),
                colorHex = sanitizeHexColor(obj.optString("colorHex", "#F59E0B")),
                importance = BookmarkImportance.fromWire(obj.optString("importance", "NORMAL")),
                anchorSnippet = sanitizeShortText(obj.optString("anchorSnippet", ""), 240),
                anchorRect = rect,
                sortOrder = obj.optInt("sortOrder", i),
                createdAt = obj.optLong("createdAt", now).takeIf { it > 0L } ?: now,
                updatedAt = now
            )
        }

        // Break invalid or cyclic parentIds safely
        val byId = rawItems.associateBy { it.id }
        val validated = rawItems.map { item ->
            val pid = item.parentId
            val cleanPid = if (pid != null && byId[pid]?.isFolder == true && !wouldCreateBookmarkCycle(item.id, pid, byId)) {
                pid
            } else {
                if (pid != null) warnings += "Detached invalid or cyclic parent on \"${item.title}\"."
                null
            }
            item.copy(parentId = cleanPid)
        }
        return BookmarkImportParseResult(imported = validated, skippedCount = skipped, warnings = warnings)
    }

    fun parseImportedBookmarksMarkdown(
        rawMarkdown: String,
        targetDocumentId: String,
        maxPages: Int
    ): BookmarkImportParseResult {
        if (rawMarkdown.length > 1024 * 1024) {
            throw IllegalArgumentException("Markdown import exceeds 1 MB limit.")
        }
        val lines = rawMarkdown.lines()
        val imported = mutableListOf<HierarchicalBookmarkModel>()
        val folderStack = ArrayDeque<Pair<Int, String>>() // indentLevel to folderId
        val safeMaxPage = (maxPages - 1).coerceAtLeast(0)
        val now = System.currentTimeMillis()
        val itemRegex = Regex("""^(\s*)[-*]\s+(.+)$""")
        val pagePrefixRegex = Regex("""^\[p\.(\d+)\]\s*(.+)$""", RegexOption.IGNORE_CASE)

        lines.forEachIndexed { idx, line ->
            if (imported.size >= MAX_IMPORT_BOOKMARKS) return@forEachIndexed
            val match = itemRegex.find(line) ?: return@forEachIndexed
            val indent = match.groupValues[1].length / 2
            var body = match.groupValues[2].trim()

            while (folderStack.isNotEmpty() && folderStack.last().first >= indent) {
                folderStack.removeLast()
            }
            val parentId = folderStack.lastOrNull()?.second

            if (body.contains("[Folder]", ignoreCase = true)) {
                val cleanTitle = sanitizeShortText(
                    body.replace("[Folder]", "", ignoreCase = true)
                        .replace("**", "")
                        .replace(Regex("""\(`[^`]*`\)"""), ""),
                    120
                )
                if (cleanTitle.isNotBlank()) {
                    val folderId = "md_fld_${targetDocumentId}_$idx"
                    imported += HierarchicalBookmarkModel(
                        id = folderId,
                        documentId = targetDocumentId,
                        parentId = parentId,
                        isFolder = true,
                        pageNumber = 0,
                        title = cleanTitle,
                        sortOrder = idx,
                        createdAt = now,
                        updatedAt = now
                    )
                    folderStack.addLast(indent to folderId)
                }
                return@forEachIndexed
            }

            val imp = when {
                body.contains("[Critical]", ignoreCase = true) -> BookmarkImportance.CRITICAL
                body.contains("[High]", ignoreCase = true) -> BookmarkImportance.HIGH
                body.contains("[Low]", ignoreCase = true) -> BookmarkImportance.LOW
                else -> BookmarkImportance.NORMAL
            }
            body = body.replace(Regex("""\*\*\[(Critical|High|Normal|Low)]\*\*""", RegexOption.IGNORE_CASE), "").trim()

            var page = 0
            val pMatch = pagePrefixRegex.find(body)
            if (pMatch != null) {
                val oneBased = pMatch.groupValues[1].toIntOrNull() ?: 1
                page = (oneBased - 1).coerceIn(0, safeMaxPage)
                body = pMatch.groupValues[2].trim()
            }
            val cleanTitle = sanitizeShortText(body, 140)
            if (cleanTitle.isNotBlank()) {
                imported += HierarchicalBookmarkModel(
                    id = "md_bm_${targetDocumentId}_$idx",
                    documentId = targetDocumentId,
                    parentId = parentId,
                    isFolder = false,
                    pageNumber = page,
                    title = cleanTitle,
                    importance = imp,
                    sortOrder = idx,
                    createdAt = now,
                    updatedAt = now
                )
            }
        }
        return BookmarkImportParseResult(imported = imported)
    }

    /**
     * Inserts a custom child outline node safely inside a nested [DocumentOutlineNode] tree,
     * keeping custom study outlines separate from embedded PDF TOC entries.
     */
    fun insertCustomOutlineChild(
        nodes: List<DocumentOutlineNode>,
        parentId: String?,
        newNode: DocumentOutlineNode
    ): List<DocumentOutlineNode> {
        if (parentId.isNullOrBlank()) {
            return (nodes + newNode.copy(level = 0, isCustom = true)).sortedBy { it.pageNumber }
        }
        fun walk(list: List<DocumentOutlineNode>, depth: Int): List<DocumentOutlineNode> =
            list.map { node ->
                if (node.id == parentId) {
                    val child = newNode.copy(level = (depth + 1).coerceIn(0, 5), isCustom = true)
                    node.copy(children = (node.children + child).sortedBy { it.pageNumber })
                } else if (node.children.isNotEmpty()) {
                    node.copy(children = walk(node.children, depth + 1))
                } else {
                    node
                }
            }
        return walk(nodes, 0)
    }

    fun renameCustomOutlineRecursive(
        nodes: List<DocumentOutlineNode>,
        nodeId: String,
        newTitle: String
    ): List<DocumentOutlineNode> = nodes.map { node ->
        val updatedSelf = if (node.id == nodeId) node.copy(title = newTitle) else node
        if (updatedSelf.children.isNotEmpty()) {
            updatedSelf.copy(children = renameCustomOutlineRecursive(updatedSelf.children, nodeId, newTitle))
        } else {
            updatedSelf
        }
    }

    fun deleteCustomOutlineRecursive(
        nodes: List<DocumentOutlineNode>,
        nodeId: String
    ): List<DocumentOutlineNode> = nodes.filterNot { it.id == nodeId }.map { node ->
        if (node.children.isNotEmpty()) {
            node.copy(children = deleteCustomOutlineRecursive(node.children, nodeId))
        } else {
            node
        }
    }
}
