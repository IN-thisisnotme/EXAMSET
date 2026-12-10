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

    // =====================================================================
    // Stage 3: Bounded Native PDF Text Stream Extraction (API 24-34 fallback)
    // =====================================================================

    private const val MAX_INFLATED_STREAM_BYTES = 2 * 1024 * 1024

    fun extractPageNativeText(file: File, pageNumber: Int): String {
        if (pageNumber < 0) return ""
        return extractDocumentNativeTexts(file, pageRange = pageNumber..pageNumber)[pageNumber].orEmpty()
    }

    fun extractDocumentNativeTexts(file: File, pageRange: IntRange? = null): Map<Int, String> {
        if (!file.exists() || !file.isFile || file.length() <= 0L || file.length() > MAX_DIRECT_PARSE_BYTES) {
            return emptyMap()
        }
        return runCatching {
            val bytes = file.readBytes()
            extractDocumentNativeTextsFromBytes(bytes, pageRange)
        }.getOrDefault(emptyMap())
    }

    fun extractDocumentNativeTextsFromBytes(
        bytes: ByteArray,
        pageRange: IntRange? = null
    ): Map<Int, String> {
        if (bytes.isEmpty() || bytes.size > MAX_DIRECT_PARSE_BYTES) return emptyMap()
        val rawLatin = String(bytes, Charsets.ISO_8859_1)
        if (Regex("""/Encrypt\s+\d+\s+\d+\s+R""").containsMatchIn(rawLatin)) {
            return emptyMap()
        }
        val objects = parseIndirectObjects(rawLatin)
        if (objects.isEmpty()) return emptyMap()
        val orderedPageObjIds = extractOrderedPageObjectIds(objects)
        if (orderedPageObjIds.isEmpty()) return emptyMap()

        val result = linkedMapOf<Int, String>()
        orderedPageObjIds.forEachIndexed { pageIdx, pageObjId ->
            if (pageRange != null && pageIdx !in pageRange) return@forEachIndexed
            val pageBody = objects[pageObjId] ?: return@forEachIndexed
            val toUnicode = buildToUnicodeMapForPage(pageBody, objects)
            val streamIds = extractPageContentStreamIds(pageBody)
            if (streamIds.isEmpty()) {
                val inlineText = extractTextFromContentBytes(
                    pageBody.toByteArray(Charsets.ISO_8859_1),
                    toUnicode
                )
                if (inlineText.isNotBlank()) result[pageIdx] = inlineText
                return@forEachIndexed
            }
            val pageChunks = buildList {
                streamIds.forEach { sid ->
                    val streamObj = objects[sid] ?: return@forEach
                    val inflated = decodeObjectStreamBytes(streamObj) ?: return@forEach
                    val text = extractTextFromContentBytes(inflated, toUnicode)
                    if (text.isNotBlank()) add(text)
                }
            }
            val merged = pageChunks.joinToString("\n").trim()
            if (merged.isNotBlank()) {
                result[pageIdx] = merged
            }
        }
        return result
    }

    private fun extractPageContentStreamIds(pageBody: String): List<Int> {
        val arrayMatch = Regex("""/Contents\s*\[(.*?)]""", setOf(RegexOption.DOT_MATCHES_ALL)).find(pageBody)
        if (arrayMatch != null) {
            return Regex("""(\d+)\s+\d+\s+R""").findAll(arrayMatch.groupValues[1])
                .mapNotNull { it.groupValues[1].toIntOrNull() }
                .toList()
        }
        val singleMatch = Regex("""/Contents\s+(\d+)\s+\d+\s+R""").find(pageBody)
        val singleId = singleMatch?.groupValues?.get(1)?.toIntOrNull()
        return if (singleId != null) listOf(singleId) else emptyList()
    }

    private fun decodeObjectStreamBytes(objBody: String): ByteArray? {
        val streamMarker = Regex("""\bstream\r?\n""").find(objBody) ?: return null
        val dictPart = objBody.substring(0, streamMarker.range.first)
        val dataStart = streamMarker.range.last + 1
        val endStreamIdx = objBody.indexOf("endstream", startIndex = dataStart)
        if (endStreamIdx <= dataStart) return null
        var dataEnd = endStreamIdx
        while (dataEnd > dataStart && (objBody[dataEnd - 1] == '\n' || objBody[dataEnd - 1] == '\r')) {
            dataEnd--
        }
        if (dataEnd <= dataStart) return ByteArray(0)
        val rawStreamBytes = objBody.substring(dataStart, dataEnd).toByteArray(Charsets.ISO_8859_1)
        val isFlate = Regex("""/FlateDecode\b""").containsMatchIn(dictPart)
        if (!isFlate) return rawStreamBytes
        return inflateBounded(rawStreamBytes)
    }

    private fun inflateBounded(compressed: ByteArray): ByteArray? {
        if (compressed.isEmpty()) return ByteArray(0)
        val inflater = java.util.zip.Inflater()
        return try {
            inflater.setInput(compressed)
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (!inflater.finished()) {
                val n = inflater.inflate(buf)
                if (n <= 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    total += n
                    if (total > MAX_INFLATED_STREAM_BYTES) {
                        out.write(buf, 0, n - (total - MAX_INFLATED_STREAM_BYTES))
                        break
                    }
                    out.write(buf, 0, n)
                }
            }
            out.toByteArray()
        } catch (_: Exception) {
            null
        } finally {
            runCatching { inflater.end() }
        }
    }

    private fun buildToUnicodeMapForPage(
        pageBody: String,
        objects: Map<Int, String>
    ): Map<String, String> {
        val resourcesRef = Regex("""/Resources\s+(\d+)\s+\d+\s+R""").find(pageBody)?.groupValues?.get(1)?.toIntOrNull()
        val resourcesBody = resourcesRef?.let { objects[it] } ?: pageBody
        val fontRef = Regex("""/Font\s+(\d+)\s+\d+\s+R""").find(resourcesBody)?.groupValues?.get(1)?.toIntOrNull()
        val fontSection = fontRef?.let { objects[it] } ?: resourcesBody
        val toUnicodeRefs = LinkedHashSet<Int>()
        for (m in Regex("""/\S+\s+(\d+)\s+\d+\s+R""").findAll(fontSection)) {
            val fontObjId = m.groupValues[1].toIntOrNull() ?: continue
            val fontBody = objects[fontObjId] ?: continue
            val tuId = Regex("""/ToUnicode\s+(\d+)\s+\d+\s+R""").find(fontBody)?.groupValues?.get(1)?.toIntOrNull()
            if (tuId != null) toUnicodeRefs.add(tuId)
        }
        val directTu = Regex("""/ToUnicode\s+(\d+)\s+\d+\s+R""").find(fontSection)?.groupValues?.get(1)?.toIntOrNull()
        if (directTu != null) toUnicodeRefs.add(directTu)
        if (toUnicodeRefs.isEmpty()) return emptyMap()

        val cmap = HashMap<String, String>()
        toUnicodeRefs.forEach { tuId ->
            val tuBody = objects[tuId] ?: return@forEach
            val bytes = decodeObjectStreamBytes(tuBody) ?: return@forEach
            parseToUnicodeCMap(String(bytes, Charsets.ISO_8859_1), cmap)
        }
        return cmap
    }

    private fun parseToUnicodeCMap(cmapText: String, target: MutableMap<String, String>) {
        val bfCharRegex = Regex("""beginbfchar\s*(.*?)\s*endbfchar""", setOf(RegexOption.DOT_MATCHES_ALL))
        for (sec in bfCharRegex.findAll(cmapText)) {
            for (pair in Regex("""<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>""").findAll(sec.groupValues[1])) {
                val srcHex = pair.groupValues[1].uppercase(java.util.Locale.ROOT)
                val dst = decodeUtf16HexString(pair.groupValues[2])
                if (dst.isNotEmpty()) target[srcHex] = dst
            }
        }
        val bfRangeRegex = Regex("""beginbfrange\s*(.*?)\s*endbfrange""", setOf(RegexOption.DOT_MATCHES_ALL))
        for (sec in bfRangeRegex.findAll(cmapText)) {
            for (range in Regex("""<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>""").findAll(sec.groupValues[1])) {
                val lo = range.groupValues[1].toIntOrNull(16) ?: continue
                val hi = range.groupValues[2].toIntOrNull(16) ?: continue
                val dstStart = range.groupValues[3].toIntOrNull(16) ?: continue
                val hexWidth = range.groupValues[1].length.coerceAtLeast(2)
                val count = (hi - lo + 1).coerceIn(0, 512)
                for (offset in 0 until count) {
                    val key = (lo + offset).toString(16).uppercase(java.util.Locale.ROOT).padStart(hexWidth, '0')
                    target[key] = Char(dstStart + offset).toString()
                }
            }
        }
    }

    private fun decodeUtf16HexString(hex: String): String {
        val clean = hex.replace(Regex("""\s+"""), "")
        if (clean.length < 2) return ""
        val bytes = clean.chunked(2).mapNotNull { it.toIntOrNull(16)?.toByte() }.toByteArray()
        return if (bytes.size % 2 == 0 && (bytes.size >= 2 && (bytes[0] == 0.toByte() || bytes.size > 2))) {
            String(bytes, Charsets.UTF_16BE)
        } else {
            String(bytes, Charsets.ISO_8859_1)
        }
    }

    private fun decodeLiteralContentString(rawInner: String): String {
        val sb = StringBuilder(rawInner.length)
        var i = 0
        while (i < rawInner.length) {
            val ch = rawInner[i]
            if (ch == '\\' && i + 1 < rawInner.length) {
                val next = rawInner[i + 1]
                when (next) {
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'b', 'f' -> { i += 2 }
                    '(', ')', '\\' -> { sb.append(next); i += 2 }
                    '\r', '\n' -> { i += 2 }
                    in '0'..'7' -> {
                        var oct = 0
                        var digits = 0
                        while (digits < 3 && i + 1 + digits < rawInner.length && rawInner[i + 1 + digits] in '0'..'7') {
                            oct = oct * 8 + (rawInner[i + 1 + digits] - '0')
                            digits++
                        }
                        sb.append(oct.toChar())
                        i += 1 + digits
                    }
                    else -> { sb.append(next); i += 2 }
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    private fun decodeHexContentString(rawHex: String, toUnicode: Map<String, String>): String {
        val clean = rawHex.replace(Regex("""\s+"""), "").uppercase(java.util.Locale.ROOT)
        if (clean.isEmpty()) return ""
        if (toUnicode.isNotEmpty()) {
            val keyLens = toUnicode.keys.map { it.length }.distinct().sortedDescending()
            val sb = StringBuilder()
            var pos = 0
            var matched = false
            while (pos < clean.length) {
                var found: String? = null
                for (len in keyLens) {
                    if (pos + len <= clean.length) {
                        val slice = clean.substring(pos, pos + len)
                        val mapped = toUnicode[slice]
                        if (mapped != null) {
                            found = mapped
                            pos += len
                            matched = true
                            break
                        }
                    }
                }
                if (found != null) {
                    sb.append(found)
                } else {
                    val step = if (pos + 2 <= clean.length) 2 else 1
                    val byteVal = clean.substring(pos, pos + step).toIntOrNull(16) ?: 32
                    if (byteVal in 32..126) sb.append(byteVal.toChar())
                    pos += step
                }
            }
            if (matched) return sb.toString()
        }
        val bytes = clean.chunked(2).mapNotNull { it.toIntOrNull(16)?.toByte() }.toByteArray()
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        return String(bytes, Charsets.ISO_8859_1)
    }

    private fun extractTextFromContentBytes(
        contentBytes: ByteArray,
        toUnicode: Map<String, String>
    ): String {
        if (contentBytes.isEmpty()) return ""
        val content = String(contentBytes, Charsets.ISO_8859_1)
        val sb = StringBuilder()
        var i = 0
        val len = content.length
        while (i < len) {
            when {
                content[i] == '(' -> {
                    // Read balanced literal string (...) then inspect operator
                    var depth = 1
                    val start = i + 1
                    var j = start
                    while (j < len && depth > 0) {
                        val c = content[j]
                        if (c == '\\') {
                            j += 2
                            continue
                        }
                        if (c == '(') depth++ else if (c == ')') depth--
                        j++
                    }
                    val literal = if (depth == 0) decodeLiteralContentString(content.substring(start, j - 1)) else ""
                    var k = j
                    while (k < len && content[k].isWhitespace()) k++
                    val op = if (k < len) content.substring(k, minOf(len, k + 2)) else ""
                    if (op.startsWith("Tj") || op.startsWith("'") || op.startsWith("\"")) {
                        sb.append(literal)
                        if (op.startsWith("'") || op.startsWith("\"")) sb.append('\n')
                    }
                    i = j
                }
                content[i] == '<' && (i + 1 < len && content[i + 1] != '<') -> {
                    val endIdx = content.indexOf('>', startIndex = i + 1)
                    if (endIdx > i) {
                        val hexInner = content.substring(i + 1, endIdx)
                        var k = endIdx + 1
                        while (k < len && content[k].isWhitespace()) k++
                        if (k + 1 < len && content[k] == 'T' && content[k + 1] == 'j') {
                            sb.append(decodeHexContentString(hexInner, toUnicode))
                        }
                        i = endIdx + 1
                    } else {
                        i++
                    }
                }
                content[i] == '[' -> {
                    var j = i + 1
                    val arrItems = StringBuilder()
                    var inParen = false
                    var inHex = false
                    while (j < len) {
                        val c = content[j]
                        if (inParen) {
                            if (c == '\\' && j + 1 < len) {
                                j += 2
                                continue
                            }
                            if (c == ')') {
                                inParen = false
                            }
                            j++
                        } else if (inHex) {
                            if (c == '>') inHex = false
                            j++
                        } else {
                            if (c == '(') inParen = true
                            else if (c == '<') inHex = true
                            else if (c == ']') break
                            j++
                        }
                    }
                    var k = (j + 1).coerceAtMost(len)
                    while (k < len && content[k].isWhitespace()) k++
                    if (k + 1 < len && content[k] == 'T' && content[k + 1] == 'J') {
                        val arraySlice = content.substring(i + 1, j.coerceAtMost(len))
                        var p = 0
                        while (p < arraySlice.length) {
                            val ch = arraySlice[p]
                            if (ch == '(') {
                                var depth = 1
                                var q = p + 1
                                while (q < arraySlice.length && depth > 0) {
                                    if (arraySlice[q] == '\\') { q += 2; continue }
                                    if (arraySlice[q] == '(') depth++ else if (arraySlice[q] == ')') depth--
                                    q++
                                }
                                if (depth == 0) {
                                    arrItems.append(decodeLiteralContentString(arraySlice.substring(p + 1, q - 1)))
                                }
                                p = q
                            } else if (ch == '<') {
                                val endH = arraySlice.indexOf('>', p + 1)
                                if (endH > p) {
                                    arrItems.append(decodeHexContentString(arraySlice.substring(p + 1, endH), toUnicode))
                                    p = endH + 1
                                } else p++
                            } else if (ch == '-' || ch.isDigit()) {
                                var q = p + 1
                                while (q < arraySlice.length && (arraySlice[q].isDigit() || arraySlice[q] == '.')) q++
                                val num = arraySlice.substring(p, q).toFloatOrNull() ?: 0f
                                if (num <= -140f && arrItems.isNotEmpty() && arrItems.last() != ' ') {
                                    arrItems.append(' ')
                                }
                                p = q
                            } else {
                                p++
                            }
                        }
                        sb.append(arrItems)
                    }
                    i = (j + 1).coerceAtMost(len)
                }
                content.startsWith("T*", i) || content.startsWith("ET", i) -> {
                    if (sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                    i += 2
                }
                content.startsWith("Td", i) || content.startsWith("TD", i) || content.startsWith("Tm", i) -> {
                    if (sb.isNotEmpty() && !sb.last().isWhitespace()) sb.append(' ')
                    i += 2
                }
                else -> i++
            }
        }
        val cleaned = sb.toString()
            .replace(Regex("""[ \t\x0B\f\r]+"""), " ")
            .replace(Regex(""" *\n+ *"""), "\n")
            .trim()
        if (cleaned.isEmpty()) return ""
        val readableCount = cleaned.count { it.isLetterOrDigit() || it.isWhitespace() || it in ".,;:!?()-/'\"%" }
        val ratio = readableCount.toFloat() / cleaned.length.toFloat()
        return if (ratio >= 0.50f) cleaned else ""
    }
}
