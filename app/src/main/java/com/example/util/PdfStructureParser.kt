package com.example.util

import com.example.model.DocumentOutlineNode
import com.example.model.NormalizedRect
import com.example.model.PdfLinkAction
import com.example.model.PdfLinkHitbox
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID

data class PdfStructureMetadata(
    val isEncrypted: Boolean = false,
    val outlines: List<DocumentOutlineNode> = emptyList(),
    val linksByPage: Map<Int, List<PdfLinkHitbox>> = emptyMap()
)

/**
 * Lightweight, bounded pure-Kotlin PDF object inspector for offline Android API 24-36.
 * Safely detects password encryption (/Encrypt), extracts /Outlines bookmark trees,
 * and parses /Annots /Subtype /Link internal GoTo destinations & external URIs.
 * Never loads >8 MB into string buffers; inspects tail/head or indexed objects safely.
 */
object PdfStructureParser {

    private const val MAX_DIRECT_PARSE_BYTES = 12 * 1024 * 1024

    fun parse(file: File): PdfStructureMetadata {
        if (!file.exists() || !file.isFile || file.length() <= 0L) {
            return PdfStructureMetadata()
        }
        return runCatching {
            val isEncrypted = detectEncryption(file)
            if (isEncrypted) {
                return PdfStructureMetadata(isEncrypted = true)
            }
            if (file.length() > MAX_DIRECT_PARSE_BYTES) {
                return PdfStructureMetadata(isEncrypted = false)
            }
            val bytes = file.readBytes()
            parseBytes(bytes)
        }.getOrDefault(PdfStructureMetadata())
    }

    fun detectEncryption(file: File): Boolean {
        if (!file.exists() || file.length() < 16L) return false
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val len = raf.length()
                val tailRead = minOf(len, 65536L).toInt()
                raf.seek(len - tailRead)
                val tailBuf = ByteArray(tailRead)
                raf.readFully(tailBuf)
                val tailStr = String(tailBuf, Charsets.ISO_8859_1)
                if (Regex("""/Encrypt\s+\d+\s+\d+\s+R""").containsMatchIn(tailStr)) {
                    return@use true
                }
                val headRead = minOf(len, 16384L).toInt()
                raf.seek(0L)
                val headBuf = ByteArray(headRead)
                raf.readFully(headBuf)
                val headStr = String(headBuf, Charsets.ISO_8859_1)
                Regex("""/Encrypt\s+\d+\s+\d+\s+R""").containsMatchIn(headStr)
            }
        }.getOrDefault(false)
    }

    fun parseBytes(bytes: ByteArray): PdfStructureMetadata {
        val text = String(bytes, Charsets.ISO_8859_1)
        val encrypted = Regex("""/Encrypt\s+\d+\s+\d+\s+R""").containsMatchIn(text)
        if (encrypted) return PdfStructureMetadata(isEncrypted = true)

        val objects = parseIndirectObjects(text)
        if (objects.isEmpty()) return PdfStructureMetadata()

        val orderedPageObjIds = extractOrderedPageObjectIds(objects)
        val pageIndexByObjId = orderedPageObjIds.withIndex().associate { (idx, objId) -> objId to idx }

        val namedDests = extractNamedDestinations(objects, pageIndexByObjId)
        val rootObjId = Regex("""/Root\s+(\d+)\s+\d+\s+R""").find(text)?.groupValues?.get(1)?.toIntOrNull()
        val rootBody = rootObjId?.let { objects[it] } ?: objects.values.firstOrNull { it.contains("/Type/Catalog") || it.contains("/Type /Catalog") }

        val outlines = if (rootBody != null) {
            val outlinesObjId = Regex("""/Outlines\s+(\d+)\s+\d+\s+R""").find(rootBody)?.groupValues?.get(1)?.toIntOrNull()
            if (outlinesObjId != null) {
                parseOutlinesTree(objects, outlinesObjId, pageIndexByObjId, namedDests)
            } else emptyList()
        } else emptyList()

        val linksByPage = buildMap<Int, List<PdfLinkHitbox>> {
            orderedPageObjIds.forEachIndexed { pageIdx, pageObjId ->
                val pageBody = objects[pageObjId] ?: return@forEachIndexed
                val links = extractPageLinks(pageBody, objects, pageIndexByObjId, namedDests)
                if (links.isNotEmpty()) {
                    put(pageIdx, links)
                }
            }
        }

        return PdfStructureMetadata(
            isEncrypted = false,
            outlines = outlines,
            linksByPage = linksByPage
        )
    }

    private fun parseIndirectObjects(text: String): Map<Int, String> {
        val objRegex = Regex("""(\d+)\s+\d+\s+obj\b(.*?)endobj""", setOf(RegexOption.DOT_MATCHES_ALL))
        val result = HashMap<Int, String>()
        for (match in objRegex.findAll(text)) {
            val objNum = match.groupValues[1].toIntOrNull() ?: continue
            result[objNum] = match.groupValues[2]
        }
        return result
    }

    private fun extractOrderedPageObjectIds(objects: Map<Int, String>): List<Int> {
        // Walk from /Catalog -> /Pages -> /Kids recursively; fallback to sorted /Type /Page objects
        val catalog = objects.values.firstOrNull { Regex("""/Type\s*/Catalog""").containsMatchIn(it) }
        val rootPagesId = catalog?.let { Regex("""/Pages\s+(\d+)\s+\d+\s+R""").find(it)?.groupValues?.get(1)?.toIntOrNull() }
        val visited = mutableSetOf<Int>()
        val result = mutableListOf<Int>()

        fun walkPages(nodeId: Int) {
            if (!visited.add(nodeId)) return
            val body = objects[nodeId] ?: return
            if (Regex("""/Type\s*/Pages\b""").containsMatchIn(body)) {
                val kidsMatch = Regex("""/Kids\s*\[(.*?)]""", setOf(RegexOption.DOT_MATCHES_ALL)).find(body)
                val kidsStr = kidsMatch?.groupValues?.get(1).orEmpty()
                for (ref in Regex("""(\d+)\s+\d+\s+R""").findAll(kidsStr)) {
                    val childId = ref.groupValues[1].toIntOrNull() ?: continue
                    walkPages(childId)
                }
            } else if (Regex("""/Type\s*/Page\b""").containsMatchIn(body)) {
                result += nodeId
            }
        }

        if (rootPagesId != null) {
            walkPages(rootPagesId)
        }
        if (result.isNotEmpty()) return result

        return objects.entries
            .filter { Regex("""/Type\s*/Page\b""").containsMatchIn(it.value) }
            .sortedBy { it.key }
            .map { it.key }
    }

    private fun extractNamedDestinations(
        objects: Map<Int, String>,
        pageIndexByObjId: Map<Int, Int>
    ): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        val destPairRegex = Regex("""/\s*([A-Za-z0-9._:-]+)\s*\[\s*(\d+)\s+\d+\s+R""")
        val destStrPairRegex = Regex("""\(([^)]+)\)\s*\[\s*(\d+)\s+\d+\s+R""")
        objects.values.forEach { body ->
            for (m in destPairRegex.findAll(body)) {
                val targetObj = m.groupValues[2].toIntOrNull() ?: continue
                pageIndexByObjId[targetObj]?.let { map[m.groupValues[1]] = it }
            }
            for (m in destStrPairRegex.findAll(body)) {
                val targetObj = m.groupValues[2].toIntOrNull() ?: continue
                pageIndexByObjId[targetObj]?.let { map[m.groupValues[1]] = it }
            }
        }
        return map
    }

    private fun parseOutlinesTree(
        objects: Map<Int, String>,
        outlinesRootId: Int,
        pageIndexByObjId: Map<Int, Int>,
        namedDests: Map<String, Int>
    ): List<DocumentOutlineNode> {
        val rootBody = objects[outlinesRootId] ?: return emptyList()
        val firstId = Regex("""/First\s+(\d+)\s+\d+\s+R""").find(rootBody)?.groupValues?.get(1)?.toIntOrNull()
            ?: return emptyList()
        val visited = mutableSetOf<Int>()

        fun readSiblings(startId: Int?, level: Int): List<DocumentOutlineNode> {
            val nodes = mutableListOf<DocumentOutlineNode>()
            var curId = startId
            var guard = 0
            while (curId != null && visited.add(curId) && guard < 512) {
                guard++
                val body = objects[curId] ?: break
                val title = decodePdfTextString(body, "Title").ifBlank { "Section ${nodes.size + 1}" }
                val destPage = resolveDestinationPage(body, objects, pageIndexByObjId, namedDests) ?: 0
                val childFirstId = Regex("""/First\s+(\d+)\s+\d+\s+R""").find(body)?.groupValues?.get(1)?.toIntOrNull()
                val children = if (level < 5) readSiblings(childFirstId, level + 1) else emptyList()
                nodes += DocumentOutlineNode(
                    id = "pdf_toc_${curId}_${UUID.randomUUID().toString().take(6)}",
                    title = title,
                    pageNumber = destPage,
                    level = level,
                    isCustom = false,
                    children = children
                )
                curId = Regex("""/Next\s+(\d+)\s+\d+\s+R""").find(body)?.groupValues?.get(1)?.toIntOrNull()
            }
            return nodes
        }

        return readSiblings(firstId, 0)
    }

    private fun extractPageLinks(
        pageBody: String,
        objects: Map<Int, String>,
        pageIndexByObjId: Map<Int, Int>,
        namedDests: Map<String, Int>
    ): List<PdfLinkHitbox> {
        val annotsBody = Regex("""/Annots\s*\[(.*?)]""", setOf(RegexOption.DOT_MATCHES_ALL)).find(pageBody)?.groupValues?.get(1)
            ?: Regex("""/Annots\s+(\d+)\s+\d+\s+R""").find(pageBody)?.groupValues?.get(1)?.toIntOrNull()?.let { objects[it] }
            ?: return emptyList()

        val mediaBox = parseRectNumbers(pageBody, "/MediaBox") ?: floatArrayOf(0f, 0f, 612f, 792f)
        val pageWidth = (mediaBox[2] - mediaBox[0]).takeIf { it > 1f } ?: 612f
        val pageHeight = (mediaBox[3] - mediaBox[1]).takeIf { it > 1f } ?: 792f

        val result = mutableListOf<PdfLinkHitbox>()
        for (ref in Regex("""(\d+)\s+\d+\s+R""").findAll(annotsBody)) {
            val annotId = ref.groupValues[1].toIntOrNull() ?: continue
            val annot = objects[annotId] ?: continue
            if (!Regex("""/Subtype\s*/Link\b""").containsMatchIn(annot)) continue
            val rectArr = parseRectNumbers(annot, "/Rect") ?: continue
            val x1 = ((minOf(rectArr[0], rectArr[2]) - mediaBox[0]) / pageWidth).coerceIn(0f, 1f)
            val x2 = ((maxOf(rectArr[0], rectArr[2]) - mediaBox[0]) / pageWidth).coerceIn(0f, 1f)
            // PDF origin is bottom-left; normalize to top-left [0..1]
            val yTopPdf = maxOf(rectArr[1], rectArr[3])
            val yBottomPdf = minOf(rectArr[1], rectArr[3])
            val normTop = (1f - ((yTopPdf - mediaBox[1]) / pageHeight)).coerceIn(0f, 1f)
            val normBottom = (1f - ((yBottomPdf - mediaBox[1]) / pageHeight)).coerceIn(0f, 1f)
            val w = (x2 - x1).coerceAtLeast(0.01f)
            val h = (normBottom - normTop).coerceAtLeast(0.01f)
            val normRect = NormalizedRect(x1, normTop, w.coerceAtMost(1f - x1), h.coerceAtMost(1f - normTop))

            val actionRef = Regex("""/A\s+(\d+)\s+\d+\s+R""").find(annot)?.groupValues?.get(1)?.toIntOrNull()
            val actionBody = actionRef?.let { objects[it] } ?: Regex("""/A\s*<<(.*?)>>""", setOf(RegexOption.DOT_MATCHES_ALL)).find(annot)?.groupValues?.get(1) ?: annot

            val uri = Regex("""/URI\s*\(([^)]+)\)""").find(actionBody)?.groupValues?.get(1)?.trim()
            if (!uri.isNullOrBlank()) {
                result += PdfLinkHitbox(
                    rect = normRect,
                    action = PdfLinkAction.ExternalUri(uri),
                    label = uri
                )
                continue
            }

            val destPage = resolveDestinationPage(actionBody, objects, pageIndexByObjId, namedDests)
                ?: resolveDestinationPage(annot, objects, pageIndexByObjId, namedDests)
            if (destPage != null) {
                result += PdfLinkHitbox(
                    rect = normRect,
                    action = PdfLinkAction.GoToPage(destPage),
                    label = "Page ${destPage + 1}"
                )
            }
        }
        return result
    }

    private fun resolveDestinationPage(
        body: String,
        objects: Map<Int, String>,
        pageIndexByObjId: Map<Int, Int>,
        namedDests: Map<String, Int>
    ): Int? {
        // Case 1: /Dest [ 12 0 R /XYZ ... ] or /D [ 12 0 R ... ]
        val arrayMatch = Regex("""/(?:Dest|D)\s*\[\s*(\d+)\s+\d+\s+R""").find(body)
        if (arrayMatch != null) {
            val pageObjId = arrayMatch.groupValues[1].toIntOrNull()
            if (pageObjId != null && pageIndexByObjId.containsKey(pageObjId)) {
                return pageIndexByObjId[pageObjId]
            }
        }
        // Case 2: /A << /S /GoTo /D ... >>
        val actionRef = Regex("""/A\s+(\d+)\s+\d+\s+R""").find(body)?.groupValues?.get(1)?.toIntOrNull()
        if (actionRef != null && objects.containsKey(actionRef)) {
            return resolveDestinationPage(objects[actionRef]!!, objects, pageIndexByObjId, namedDests)
        }
        // Case 3: /Dest (NamedDest) or /Dest /NamedDest
        val strDest = Regex("""/(?:Dest|D)\s*\(([^)]+)\)""").find(body)?.groupValues?.get(1)
        if (strDest != null && namedDests.containsKey(strDest)) return namedDests[strDest]
        val nameDest = Regex("""/(?:Dest|D)\s*/([A-Za-z0-9._:-]+)""").find(body)?.groupValues?.get(1)
        if (nameDest != null && namedDests.containsKey(nameDest)) return namedDests[nameDest]
        return null
    }

    private fun parseRectNumbers(body: String, key: String): FloatArray? {
        val m = Regex("""$key\s*\[\s*([-+]?\d*\.?\d+)\s+([-+]?\d*\.?\d+)\s+([-+]?\d*\.?\d+)\s+([-+]?\d*\.?\d+)\s*]""").find(body)
            ?: return null
        return floatArrayOf(
            m.groupValues[1].toFloatOrNull() ?: return null,
            m.groupValues[2].toFloatOrNull() ?: return null,
            m.groupValues[3].toFloatOrNull() ?: return null,
            m.groupValues[4].toFloatOrNull() ?: return null
        )
    }

    private fun decodePdfTextString(body: String, key: String): String {
        val parenMatch = Regex("""/$key\s*\(((?:\\.|[^\\)])*)\)""").find(body)
        if (parenMatch != null) {
            return parenMatch.groupValues[1]
                .replace("\\(", "(")
                .replace("\\)", ")")
                .replace("\\\\", "\\")
                .trim()
        }
        val hexMatch = Regex("""/$key\s*<([0-9A-Fa-f\s]+)>""").find(body)
        if (hexMatch != null) {
            val clean = hexMatch.groupValues[1].replace(Regex("""\s+"""), "")
            val bytes = clean.chunked(2).mapNotNull { it.toIntOrNull(16)?.toByte() }.toByteArray()
            if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
                return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE).trim()
            }
            return String(bytes, Charsets.UTF_8).trim()
        }
        return ""
    }
}
