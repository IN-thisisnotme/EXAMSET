package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

data class AnnotationMigrationResult(
    val payload: PageAnnotationsPayload,
    val warnings: List<String> = emptyList(),
    val sourceVersion: Int = ANNOTATION_SCHEMA_VERSION,
    val didMigrate: Boolean = false,
    val quarantinedEntries: Int = 0
)

/**
 * Chunk 4E — Versioned Annotation Schema v2 & Safe Migration Engine.
 * - Upgrades v0 (legacy unversioned) and v1 payloads cleanly to schemaVersion = 2.
 * - Idempotent across repeated migrations.
 * - Validates and clamps numeric coordinates to [0..1], sanitizes strokes/pressures/timestamps.
 * - Captures and re-emits unknown future top-level JSON fields losslessly.
 * - Quarantines corrupt entries without throwing or wiping valid annotations.
 */
object AnnotationSchemaMigrator {

    private val KNOWN_TOP_LEVEL_KEYS = setOf(
        "schemaVersion",
        "highlights",
        "inkStrokes",
        "textNotes",
        "shapes",
        "textMarkups",
        "canvasObjects"
    )

    private fun finiteFloatOrNull(v: Double): Float? =
        if (v.isNaN() || v.isInfinite()) null else v.toFloat()

    private fun parsePointSafe(obj: JSONObject?): NormalizedPoint? {
        if (obj == null) return null
        val x = finiteFloatOrNull(obj.optDouble("x", Double.NaN)) ?: return null
        val y = finiteFloatOrNull(obj.optDouble("y", Double.NaN)) ?: return null
        return NormalizedPoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
    }

    private fun parsePointsSafe(arr: JSONArray?): List<NormalizedPoint> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                parsePointSafe(arr.optJSONObject(i))?.let(::add)
            }
        }
    }

    private fun parseRectSafe(obj: JSONObject?): NormalizedRect? {
        if (obj == null) return null
        val x = finiteFloatOrNull(obj.optDouble("x", Double.NaN)) ?: return null
        val y = finiteFloatOrNull(obj.optDouble("y", Double.NaN)) ?: return null
        val w = finiteFloatOrNull(obj.optDouble("width", Double.NaN)) ?: return null
        val h = finiteFloatOrNull(obj.optDouble("height", Double.NaN)) ?: return null
        return NormalizedRect(
            x = x.coerceIn(0f, 1f),
            y = y.coerceIn(0f, 1f),
            width = w.coerceIn(0.001f, 1f),
            height = h.coerceIn(0.001f, 1f)
        )
    }

    private fun parseQuadSafe(obj: JSONObject?): NormalizedQuad? {
        if (obj == null) return null
        val p1 = parsePointSafe(obj.optJSONObject("p1")) ?: return null
        val p2 = parsePointSafe(obj.optJSONObject("p2")) ?: return null
        val p3 = parsePointSafe(obj.optJSONObject("p3")) ?: return null
        val p4 = parsePointSafe(obj.optJSONObject("p4")) ?: return null
        return NormalizedQuad(p1, p2, p3, p4)
    }

    private fun parseStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotEmpty() && s !in this) add(s)
            }
        }
    }

    private fun sanitizePressures(
        arr: JSONArray?,
        pointCount: Int,
        warnings: MutableList<String>,
        strokeId: String
    ): List<Float> {
        if (arr == null || arr.length() == 0 || pointCount <= 0) return emptyList()
        val raw = mutableListOf<Float>()
        var hadInvalid = false
        val limit = minOf(arr.length(), pointCount)
        for (i in 0 until limit) {
            val d = arr.optDouble(i, Double.NaN)
            val f = finiteFloatOrNull(d)
            if (f == null) {
                hadInvalid = true
                raw.add(0.5f)
            } else {
                raw.add(f.coerceIn(0f, 1f))
            }
        }
        if (arr.length() > pointCount || hadInvalid) {
            warnings += "Sanitized pressure samples for stroke '$strokeId'."
        }
        return raw
    }

    private fun sanitizeTimestamps(arr: JSONArray?, pointCount: Int): List<Long> {
        if (arr == null || arr.length() == 0 || pointCount <= 0) return emptyList()
        val out = mutableListOf<Long>()
        val limit = minOf(arr.length(), pointCount)
        var last = 0L
        for (i in 0 until limit) {
            val raw = arr.optLong(i, last).coerceAtLeast(0L)
            val mono = maxOf(last, raw)
            out.add(mono)
            last = mono
        }
        return out
    }

    fun migrateJson(rawJson: String?): AnnotationMigrationResult {
        if (rawJson.isNullOrBlank() || rawJson.trim() == "{}") {
            return AnnotationMigrationResult(
                payload = PageAnnotationsPayload(schemaVersion = ANNOTATION_SCHEMA_VERSION),
                sourceVersion = ANNOTATION_SCHEMA_VERSION,
                didMigrate = false
            )
        }

        val obj = try {
            JSONObject(rawJson)
        } catch (_: Exception) {
            return AnnotationMigrationResult(
                payload = PageAnnotationsPayload(schemaVersion = ANNOTATION_SCHEMA_VERSION),
                warnings = listOf("Malformed annotation payload JSON quarantined safely."),
                sourceVersion = 0,
                didMigrate = true,
                quarantinedEntries = 1
            )
        }

        return migrateJsonObject(obj)
    }

    fun migrateJsonObject(obj: JSONObject): AnnotationMigrationResult {
        val warnings = mutableListOf<String>()
        var quarantined = 0

        val rawVersion = obj.optInt("schemaVersion", if (obj.has("schemaVersion")) 1 else 0)
        val sourceVersion = rawVersion.coerceAtLeast(0)
        val upgradedFromLegacy = sourceVersion < ANNOTATION_SCHEMA_VERSION

        // 1. Highlights
        val hlArr = obj.optJSONArray("highlights")
        val highlights = buildList {
            if (hlArr != null) {
                for (i in 0 until hlArr.length()) {
                    val h = hlArr.optJSONObject(i)
                    if (h == null) {
                        quarantined++
                        warnings += "Quarantined malformed highlight at index $i."
                        continue
                    }
                    val id = h.optString("id", "").ifBlank { "hl_$i" }
                    val kind = HighlightKind.fromWire(h.optString("kind"))
                    val color = h.optString("colorHex", "#FACC15").ifBlank { "#FACC15" }
                    val opRaw = finiteFloatOrNull(h.optDouble("opacity", 0.34)) ?: 0.34f
                    val opacity = opRaw.coerceIn(0.1f, 0.7f)
                    val rect = parseRectSafe(h.optJSONObject("rect"))
                    val pts = parsePointsSafe(h.optJSONArray("points"))
                    val swRaw = finiteFloatOrNull(h.optDouble("strokeWidthNorm", 0.025)) ?: 0.025f
                    val sw = swRaw.coerceIn(0.005f, 0.1f)
                    val createdAt = h.optLong("createdAt", 0L).coerceAtLeast(0L)
                    if (rect != null || pts.isNotEmpty()) {
                        add(HighlightAnnotation(id, kind, color, opacity, rect, pts, sw, createdAt))
                    } else {
                        quarantined++
                        warnings += "Quarantined highlight '$id' missing valid geometry."
                    }
                }
            }
        }

        // 2. Ink strokes (v1 {x,y} upgrades cleanly to v2 uniform-width strokes)
        val inkArr = obj.optJSONArray("inkStrokes")
        val inkStrokes = buildList {
            if (inkArr != null) {
                for (i in 0 until inkArr.length()) {
                    val s = inkArr.optJSONObject(i)
                    if (s == null) {
                        quarantined++
                        warnings += "Quarantined malformed ink stroke at index $i."
                        continue
                    }
                    val id = s.optString("id", "").ifBlank { "ink_$i" }
                    val pts = parsePointsSafe(s.optJSONArray("points"))
                    if (pts.isEmpty()) {
                        quarantined++
                        warnings += "Quarantined ink stroke '$id' with no valid points."
                        continue
                    }
                    val swRaw = finiteFloatOrNull(s.optDouble("strokeWidthNorm", 0.004)) ?: 0.004f
                    val opRaw = finiteFloatOrNull(s.optDouble("opacity", 1.0)) ?: 1.0f
                    val pressures = sanitizePressures(s.optJSONArray("pressures"), pts.size, warnings, id)
                    val timestamps = sanitizeTimestamps(s.optJSONArray("timestampsMs"), pts.size)
                    add(
                        InkStrokeAnnotation(
                            id = id,
                            colorHex = s.optString("colorHex", "#0F766E").ifBlank { "#0F766E" },
                            strokeWidthNorm = swRaw.coerceIn(0.001f, 0.06f),
                            points = pts,
                            createdAt = s.optLong("createdAt", 0L).coerceAtLeast(0L),
                            penFamily = InkPenFamily.fromWire(s.optString("penFamily")),
                            opacity = opRaw.coerceIn(0.05f, 1.0f),
                            lineStyle = AnnotationLineStyle.fromWire(s.optString("lineStyle")),
                            blendMode = AnnotationBlendMode.fromWire(s.optString("blendMode")),
                            inputSource = StrokeInputSource.fromWire(s.optString("inputSource")),
                            pressureSensitivityEnabled = s.optBoolean("pressureSensitivityEnabled", pressures.isNotEmpty()),
                            straightLineEnabled = s.optBoolean("straightLineEnabled", false),
                            pressures = pressures,
                            timestampsMs = timestamps
                        )
                    )
                }
            }
        }

        // 3. Text Notes (v2 anchored + topic tags + backlinks + audio cues)
        val noteArr = obj.optJSONArray("textNotes")
        val textNotes = buildList {
            if (noteArr != null) {
                for (i in 0 until noteArr.length()) {
                    val n = noteArr.optJSONObject(i)
                    if (n == null) {
                        quarantined++
                        warnings += "Quarantined malformed text note at index $i."
                        continue
                    }
                    val id = n.optString("id", "").ifBlank { "note_$i" }
                    val pos = parsePointSafe(n.optJSONObject("position"))
                    if (pos == null) {
                        quarantined++
                        warnings += "Quarantined text note '$id' missing valid coordinates."
                        continue
                    }
                    add(
                        TextNoteAnnotation(
                            id = id,
                            position = pos,
                            text = n.optString("text", ""),
                            colorHex = n.optString("colorHex", "#FEF08A").ifBlank { "#FEF08A" },
                            createdAt = n.optLong("createdAt", 0L).coerceAtLeast(0L),
                            anchorType = NoteAnchorType.fromWire(n.optString("anchorType")),
                            anchorRect = parseRectSafe(n.optJSONObject("anchorRect")),
                            topicTags = parseStringList(n.optJSONArray("topicTags")),
                            backlinks = parseStringList(n.optJSONArray("backlinks")),
                            audioCueIds = parseStringList(n.optJSONArray("audioCueIds")),
                            isMinimized = n.optBoolean("isMinimized", false),
                            zIndex = n.optInt("zIndex", 0)
                        )
                    )
                }
            }
        }

        // 4. Shapes
        val shArr = obj.optJSONArray("shapes")
        val shapes = buildList {
            if (shArr != null) {
                for (i in 0 until shArr.length()) {
                    val sh = shArr.optJSONObject(i)
                    if (sh == null) {
                        quarantined++
                        warnings += "Quarantined malformed shape at index $i."
                        continue
                    }
                    val id = sh.optString("id", "").ifBlank { "sh_$i" }
                    val rect = parseRectSafe(sh.optJSONObject("rect"))
                    if (rect == null) {
                        quarantined++
                        warnings += "Quarantined shape '$id' with invalid rect."
                        continue
                    }
                    val swRaw = finiteFloatOrNull(sh.optDouble("strokeWidthNorm", 0.004)) ?: 0.004f
                    val opRaw = finiteFloatOrNull(sh.optDouble("opacity", 1.0)) ?: 1.0f
                    val fillRaw = sh.optString("fillColorHex", "").trim().ifEmpty { null }
                    add(
                        ShapeBoxAnnotation(
                            id = id,
                            shape = ShapeKind.fromWire(sh.optString("shape")),
                            rect = rect,
                            start = parsePointSafe(sh.optJSONObject("start")),
                            end = parsePointSafe(sh.optJSONObject("end")),
                            colorHex = sh.optString("colorHex", "#0284C7").ifBlank { "#0284C7" },
                            strokeWidthNorm = swRaw.coerceIn(0.001f, 0.06f),
                            createdAt = sh.optLong("createdAt", 0L).coerceAtLeast(0L),
                            fillColorHex = fillRaw,
                            opacity = opRaw.coerceIn(0.05f, 1.0f),
                            lineStyle = AnnotationLineStyle.fromWire(sh.optString("lineStyle")),
                            points = parsePointsSafe(sh.optJSONArray("points"))
                        )
                    )
                }
            }
        }

        // 5. Text Markups (Highlight, Underline, Strikethrough, Squiggly)
        val tmArr = obj.optJSONArray("textMarkups")
        val textMarkups = buildList {
            if (tmArr != null) {
                for (i in 0 until tmArr.length()) {
                    val tm = tmArr.optJSONObject(i)
                    if (tm == null) {
                        quarantined++
                        warnings += "Quarantined malformed text markup at index $i."
                        continue
                    }
                    val id = tm.optString("id", "").ifBlank { "tm_$i" }
                    val quadsArr = tm.optJSONArray("quads")
                    val quads = buildList {
                        if (quadsArr != null) {
                            for (qIdx in 0 until quadsArr.length()) {
                                parseQuadSafe(quadsArr.optJSONObject(qIdx))?.let(::add)
                            }
                        }
                    }
                    val rect = parseRectSafe(tm.optJSONObject("rect"))
                    if (quads.isEmpty() && rect == null) {
                        quarantined++
                        warnings += "Quarantined text markup '$id' missing quads and rect."
                        continue
                    }
                    val opRaw = finiteFloatOrNull(tm.optDouble("opacity", 0.34)) ?: 0.34f
                    val swRaw = finiteFloatOrNull(tm.optDouble("strokeWidthNorm", 0.004)) ?: 0.004f
                    add(
                        TextMarkupAnnotation(
                            id = id,
                            kind = TextMarkupKind.fromWire(tm.optString("kind")),
                            colorHex = tm.optString("colorHex", "#FACC15").ifBlank { "#FACC15" },
                            opacity = opRaw.coerceIn(0.1f, 1.0f),
                            quads = quads,
                            rect = rect,
                            strokeWidthNorm = swRaw.coerceIn(0.001f, 0.06f),
                            createdAt = tm.optLong("createdAt", 0L).coerceAtLeast(0L),
                            text = tm.optString("text", "")
                        )
                    )
                }
            }
        }

        // 6. Reserved Extensible Canvas Objects (4F-2)
        val coArr = obj.optJSONArray("canvasObjects")
        val canvasObjects = buildList {
            if (coArr != null) {
                for (i in 0 until coArr.length()) {
                    val co = coArr.optJSONObject(i)
                    if (co == null) {
                        quarantined++
                        warnings += "Quarantined malformed canvas object at index $i."
                        continue
                    }
                    val id = co.optString("id", "").ifBlank { "obj_$i" }
                    val rect = parseRectSafe(co.optJSONObject("rect"))
                    if (rect == null) {
                        quarantined++
                        warnings += "Quarantined canvas object '$id' with invalid rect."
                        continue
                    }
                    val swRaw = finiteFloatOrNull(co.optDouble("strokeWidthNorm", 0.004)) ?: 0.004f
                    val opRaw = finiteFloatOrNull(co.optDouble("opacity", 1.0)) ?: 1.0f
                    val rotRaw = finiteFloatOrNull(co.optDouble("rotationDeg", 0.0)) ?: 0f
                    val metaObj = co.optJSONObject("metadata")
                    val metaMap = buildMap<String, String> {
                        if (metaObj != null) {
                            val keys = metaObj.keys()
                            while (keys.hasNext()) {
                                val k = keys.next()
                                put(k, metaObj.optString(k, ""))
                            }
                        }
                    }
                    val fillRaw = co.optString("fillColorHex", "").trim().ifEmpty { null }
                    val cleanAssetRef = co.optString("assetRef", "")
                        .trim()
                        .replace(Regex("[\\u0000-\\u001F\\u007F]"), "")
                        .substringAfterLast('/')
                        .substringAfterLast('\\')
                        .let { if (it == "." || it == "..") "" else it }
                        .take(128)
                    add(
                        CanvasObjectAnnotation(
                            id = id,
                            kind = CanvasObjectKind.fromWire(co.optString("kind")),
                            rect = rect,
                            points = parsePointsSafe(co.optJSONArray("points")),
                            colorHex = co.optString("colorHex", "#0284C7").ifBlank { "#0284C7" },
                            fillColorHex = fillRaw,
                            strokeWidthNorm = swRaw.coerceIn(0.001f, 0.06f),
                            opacity = opRaw.coerceIn(0.05f, 1.0f),
                            lineStyle = AnnotationLineStyle.fromWire(co.optString("lineStyle")),
                            text = co.optString("text", ""),
                            label = co.optString("label", ""),
                            assetRef = cleanAssetRef,
                            rotationDeg = rotRaw.coerceIn(-360f, 360f),
                            zIndex = co.optInt("zIndex", 0),
                            metadata = metaMap,
                            createdAt = co.optLong("createdAt", 0L).coerceAtLeast(0L)
                        )
                    )
                }
            }
        }

        // 7. Unknown top-level future extension fields (preserved verbatim across encode/decode)
        val unknownExtensions = buildMap<String, String> {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key !in KNOWN_TOP_LEVEL_KEYS) {
                    val v = obj.opt(key)
                    val encoded = when (v) {
                        null, JSONObject.NULL -> "null"
                        is JSONObject, is JSONArray, is Number, is Boolean -> v.toString()
                        else -> JSONObject.quote(v.toString())
                    }
                    put(key, encoded)
                }
            }
        }

        return AnnotationMigrationResult(
            payload = PageAnnotationsPayload(
                schemaVersion = ANNOTATION_SCHEMA_VERSION,
                highlights = highlights,
                inkStrokes = inkStrokes,
                textNotes = textNotes,
                shapes = shapes,
                textMarkups = textMarkups,
                canvasObjects = canvasObjects,
                unknownExtensions = unknownExtensions
            ),
            warnings = warnings,
            sourceVersion = sourceVersion,
            didMigrate = upgradedFromLegacy || quarantined > 0,
            quarantinedEntries = quarantined
        )
    }

    fun migratePayload(payload: PageAnnotationsPayload): PageAnnotationsPayload =
        migrateJsonObject(JSONObject(encodePayload(payload))).payload

    private fun encodePoint(pt: NormalizedPoint): JSONObject = JSONObject().apply {
        put("x", pt.x.coerceIn(0f, 1f).toDouble())
        put("y", pt.y.coerceIn(0f, 1f).toDouble())
    }

    private fun encodePoints(pts: List<NormalizedPoint>): JSONArray = JSONArray().apply {
        pts.forEach { put(encodePoint(it)) }
    }

    private fun encodeRect(r: NormalizedRect): JSONObject = JSONObject().apply {
        put("x", r.x.coerceIn(0f, 1f).toDouble())
        put("y", r.y.coerceIn(0f, 1f).toDouble())
        put("width", r.width.coerceIn(0.001f, 1f).toDouble())
        put("height", r.height.coerceIn(0.001f, 1f).toDouble())
    }

    private fun encodeQuad(q: NormalizedQuad): JSONObject = JSONObject().apply {
        put("p1", encodePoint(q.p1))
        put("p2", encodePoint(q.p2))
        put("p3", encodePoint(q.p3))
        put("p4", encodePoint(q.p4))
    }

    fun encodePayload(payload: PageAnnotationsPayload): String {
        return JSONObject().apply {
            put("schemaVersion", ANNOTATION_SCHEMA_VERSION)
            put("highlights", JSONArray().apply {
                payload.highlights.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("kind", h.kind.wireName)
                        put("colorHex", h.colorHex)
                        put("opacity", h.opacity.coerceIn(0.1f, 0.7f).toDouble())
                        h.rect?.let { put("rect", encodeRect(it)) }
                        if (h.points.isNotEmpty()) put("points", encodePoints(h.points))
                        put("strokeWidthNorm", h.strokeWidthNorm.coerceIn(0.005f, 0.1f).toDouble())
                        put("createdAt", h.createdAt.coerceAtLeast(0L))
                    })
                }
            })
            put("inkStrokes", JSONArray().apply {
                payload.inkStrokes.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("colorHex", s.colorHex)
                        put("strokeWidthNorm", s.strokeWidthNorm.coerceIn(0.001f, 0.06f).toDouble())
                        put("points", encodePoints(s.points))
                        put("createdAt", s.createdAt.coerceAtLeast(0L))
                        put("penFamily", s.penFamily.wireName)
                        put("opacity", s.opacity.coerceIn(0.05f, 1.0f).toDouble())
                        put("lineStyle", s.lineStyle.wireName)
                        put("blendMode", s.blendMode.wireName)
                        put("inputSource", s.inputSource.wireName)
                        put("pressureSensitivityEnabled", s.pressureSensitivityEnabled)
                        put("straightLineEnabled", s.straightLineEnabled)
                        if (s.pressures.isNotEmpty()) {
                            put("pressures", JSONArray().apply {
                                s.pressures.forEach { p -> put(p.coerceIn(0f, 1f).toDouble()) }
                            })
                        }
                        if (s.timestampsMs.isNotEmpty()) {
                            put("timestampsMs", JSONArray().apply {
                                s.timestampsMs.forEach { ts -> put(ts.coerceAtLeast(0L)) }
                            })
                        }
                    })
                }
            })
            put("textNotes", JSONArray().apply {
                payload.textNotes.forEach { n ->
                    put(JSONObject().apply {
                        put("id", n.id)
                        put("position", encodePoint(n.position))
                        put("text", n.text)
                        put("colorHex", n.colorHex)
                        put("createdAt", n.createdAt.coerceAtLeast(0L))
                        put("anchorType", n.anchorType.wireName)
                        n.anchorRect?.let { put("anchorRect", encodeRect(it)) }
                        if (n.topicTags.isNotEmpty()) put("topicTags", JSONArray(n.topicTags))
                        if (n.backlinks.isNotEmpty()) put("backlinks", JSONArray(n.backlinks))
                        if (n.audioCueIds.isNotEmpty()) put("audioCueIds", JSONArray(n.audioCueIds))
                        if (n.isMinimized) put("isMinimized", true)
                        if (n.zIndex != 0) put("zIndex", n.zIndex)
                    })
                }
            })
            put("shapes", JSONArray().apply {
                payload.shapes.forEach { sh ->
                    put(JSONObject().apply {
                        put("id", sh.id)
                        put("shape", sh.shape.wireName)
                        put("rect", encodeRect(sh.rect))
                        sh.start?.let { put("start", encodePoint(it)) }
                        sh.end?.let { put("end", encodePoint(it)) }
                        put("colorHex", sh.colorHex)
                        put("strokeWidthNorm", sh.strokeWidthNorm.coerceIn(0.001f, 0.06f).toDouble())
                        put("createdAt", sh.createdAt.coerceAtLeast(0L))
                        sh.fillColorHex?.let { put("fillColorHex", it) }
                        if (sh.opacity != 1.0f) put("opacity", sh.opacity.coerceIn(0.05f, 1.0f).toDouble())
                        if (sh.lineStyle != AnnotationLineStyle.SOLID) put("lineStyle", sh.lineStyle.wireName)
                        if (sh.points.isNotEmpty()) put("points", encodePoints(sh.points))
                    })
                }
            })
            put("textMarkups", JSONArray().apply {
                payload.textMarkups.forEach { tm ->
                    put(JSONObject().apply {
                        put("id", tm.id)
                        put("kind", tm.kind.wireName)
                        put("colorHex", tm.colorHex)
                        put("opacity", tm.opacity.coerceIn(0.1f, 1.0f).toDouble())
                        if (tm.quads.isNotEmpty()) {
                            put("quads", JSONArray().apply { tm.quads.forEach { put(encodeQuad(it)) } })
                        }
                        tm.rect?.let { put("rect", encodeRect(it)) }
                        put("strokeWidthNorm", tm.strokeWidthNorm.coerceIn(0.001f, 0.06f).toDouble())
                        put("createdAt", tm.createdAt.coerceAtLeast(0L))
                        if (tm.text.isNotEmpty()) put("text", tm.text)
                    })
                }
            })
            put("canvasObjects", JSONArray().apply {
                payload.canvasObjects.forEach { co ->
                    put(JSONObject().apply {
                        put("id", co.id)
                        put("kind", co.kind.wireName)
                        put("rect", encodeRect(co.rect))
                        if (co.points.isNotEmpty()) put("points", encodePoints(co.points))
                        put("colorHex", co.colorHex)
                        co.fillColorHex?.let { put("fillColorHex", it) }
                        put("strokeWidthNorm", co.strokeWidthNorm.coerceIn(0.001f, 0.06f).toDouble())
                        put("opacity", co.opacity.coerceIn(0.05f, 1.0f).toDouble())
                        put("lineStyle", co.lineStyle.wireName)
                        if (co.text.isNotEmpty()) put("text", co.text)
                        if (co.label.isNotEmpty()) put("label", co.label)
                        if (co.assetRef.isNotEmpty()) put("assetRef", co.assetRef)
                        if (co.rotationDeg != 0f) put("rotationDeg", co.rotationDeg.toDouble())
                        if (co.zIndex != 0) put("zIndex", co.zIndex)
                        if (co.metadata.isNotEmpty()) put("metadata", JSONObject(co.metadata))
                        put("createdAt", co.createdAt.coerceAtLeast(0L))
                    })
                }
            })
            payload.unknownExtensions.forEach { (k, rawVal) ->
                if (k !in KNOWN_TOP_LEVEL_KEYS) {
                    val decoded = runCatching { JSONTokener(rawVal).nextValue() }.getOrElse { rawVal }
                    put(k, decoded)
                }
            }
        }.toString()
    }
}
