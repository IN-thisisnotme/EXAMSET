package com.example.model

import org.json.JSONArray
import org.json.JSONObject

enum class StudioTool(val label: String) {
    PAN_ZOOM("Pan"),
    HIGHLIGHT("Highlight"),
    INK("Ink"),
    TEXT_NOTE("Note"),
    SHAPE_BOX("Shape"),
    MASK_TAPE("Mask Tape"),
    ERASER("Eraser"),
    OCR_CROP("OCR")
}

enum class PdfAnnotationInteractionMode(
    val wireName: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String
) {
    READING_ANNOTATION(
        "READING_ANNOTATION",
        "Reading + Annotation",
        "Annotate",
        "View & edit highlights, ink, notes, and masks"
    ),
    READING_ONLY_LOCKED(
        "READING_ONLY_LOCKED",
        "Reading Only — Annotation Locked",
        "Locked",
        "Render saved annotations but lock all editing"
    ),
    READING_HIDE_ANNOTATIONS(
        "READING_HIDE_ANNOTATIONS",
        "Reading — Hide Annotations",
        "Hidden",
        "Clean reading canvas without modifying saved layers"
    );

    fun next(): PdfAnnotationInteractionMode = when (this) {
        READING_ANNOTATION -> READING_ONLY_LOCKED
        READING_ONLY_LOCKED -> READING_HIDE_ANNOTATIONS
        READING_HIDE_ANNOTATIONS -> READING_ANNOTATION
    }

    companion object {
        fun fromWire(raw: String?): PdfAnnotationInteractionMode =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: READING_ANNOTATION
    }
}

data class PdfInteractionBehavior(
    val mode: PdfAnnotationInteractionMode,
    val renderAnnotations: Boolean,
    val annotationsEditable: Boolean,
    val showFloatingAnnotationCapsule: Boolean,
    val effectiveCanvasTool: StudioTool,
    val effectiveVisibility: EffectiveLayerVisibility
) {
    val showFloatingAnnotationToolbar: Boolean
        get() = showFloatingAnnotationCapsule

    val showHiddenAnnotationsBanner: Boolean
        get() = !renderAnnotations

    fun effectiveCanvasTool(requestedTool: StudioTool): StudioTool =
        if (annotationsEditable) requestedTool else StudioTool.PAN_ZOOM
}

data class PdfStudioAudioClip(
    val id: String,
    val documentId: String,
    val filePath: String,
    val displayName: String,
    val durationSeconds: Int,
    val createdAtMs: Long
)

enum class ShapeKind(val wireName: String, val label: String) {
    RECT("RECT", "Rect"),
    CIRCLE("CIRCLE", "Circle"),
    ARROW("ARROW", "Arrow"),
    UNDERLINE("UNDERLINE", "Underline");

    companion object {
        fun fromWire(raw: String?): ShapeKind =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: RECT
    }
}

enum class HighlightKind(val wireName: String) {
    BOX("BOX"),
    FREEHAND("FREEHAND");

    companion object {
        fun fromWire(raw: String?): HighlightKind =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: BOX
    }
}

enum class CoverSheetOrientation(val wireName: String) {
    HORIZONTAL("HORIZONTAL"),
    VERTICAL("VERTICAL");

    companion object {
        fun fromWire(raw: String?): CoverSheetOrientation =
            if (raw.equals("VERTICAL", ignoreCase = true)) VERTICAL else HORIZONTAL
    }
}

enum class AnnotationLayerKey(val label: String) {
    HIGHLIGHTS("Highlights"),
    INK("Ink"),
    TEXT_NOTES("Text Notes"),
    SHAPES("Shapes"),
    MASKS("Mask Tape")
}

data class NormalizedPoint(
    val x: Float,
    val y: Float
)

data class NormalizedRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

data class HighlightAnnotation(
    val id: String,
    val kind: HighlightKind = HighlightKind.BOX,
    val colorHex: String = "#FACC15",
    val opacity: Float = 0.34f,
    val rect: NormalizedRect? = null,
    val points: List<NormalizedPoint> = emptyList(),
    val strokeWidthNorm: Float = 0.025f,
    val createdAt: Long = System.currentTimeMillis()
)

data class InkStrokeAnnotation(
    val id: String,
    val colorHex: String = "#0F766E",
    val strokeWidthNorm: Float = 0.004f,
    val points: List<NormalizedPoint>,
    val createdAt: Long = System.currentTimeMillis()
)

data class TextNoteAnnotation(
    val id: String,
    val position: NormalizedPoint,
    val text: String,
    val colorHex: String = "#FEF08A",
    val createdAt: Long = System.currentTimeMillis()
)

data class ShapeBoxAnnotation(
    val id: String,
    val shape: ShapeKind = ShapeKind.RECT,
    val rect: NormalizedRect,
    val start: NormalizedPoint? = null,
    val end: NormalizedPoint? = null,
    val colorHex: String = "#0284C7",
    val strokeWidthNorm: Float = 0.004f,
    val createdAt: Long = System.currentTimeMillis()
)

data class MaskTapeBox(
    val id: String,
    val rect: NormalizedRect,
    val label: String = "Mask",
    val colorHex: String = "#0F172A",
    val isRevealed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class LayerVisibilityPrefs(
    val highlights: Boolean = true,
    val ink: Boolean = true,
    val textNotes: Boolean = true,
    val shapes: Boolean = true,
    val masks: Boolean = true
)

data class EffectiveLayerVisibility(
    val highlights: Boolean,
    val ink: Boolean,
    val textNotes: Boolean,
    val shapes: Boolean,
    val masks: Boolean
)

data class CoverSheetState(
    val enabled: Boolean = false,
    val orientation: CoverSheetOrientation = CoverSheetOrientation.HORIZONTAL,
    val fraction: Float = 0.45f,
    val opacity: Float = 0.96f
) {
    fun clamped(): CoverSheetState = copy(
        fraction = fraction.coerceIn(0.1f, 0.9f),
        opacity = opacity.coerceIn(0.75f, 1.0f)
    )
}

data class PageBookmarkItem(
    val page: Int,
    val label: String = "",
    val createdAt: Long = 0L
)

data class StudyDocSearchMatch(
    val pageNumber: Int,
    val source: String,
    val snippet: String,
    val documentId: String = "",
    val documentTitle: String = "",
    val sourceKind: StudyDocSearchSource = StudyDocSearchSource.fromWire(source),
    val matchCount: Int = 1,
    val highlightRanges: List<SearchSnippetHighlight> = emptyList()
)

data class StudyDocSearchProgress(
    val scannedPages: Int,
    val totalPages: Int,
    val indexedNativePages: Int = 0,
    val indexedOcrPages: Int = 0,
    val noSelectableTextPages: Int = 0,
    val notIndexedPages: Int = 0,
    val statusMessage: String = "",
    val isPaused: Boolean = false
)

data class StudyDocOcrCropResult(
    val text: String,
    val pageNumber: Int,
    val rect: NormalizedRect
)

enum class ReadingMode(val wireName: String, val label: String) {
    CONTINUOUS("CONTINUOUS", "Continuous"),
    SINGLE_PAGE("SINGLE_PAGE", "Single Page"),
    TWO_PAGE("TWO_PAGE", "Two-Page");

    companion object {
        fun fromWire(raw: String?): ReadingMode =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: CONTINUOUS
    }
}

enum class ZoomMode(val wireName: String, val label: String) {
    FIT_WIDTH("FIT_WIDTH", "Fit Width"),
    FIT_PAGE("FIT_PAGE", "Fit Page"),
    ACTUAL_100("ACTUAL_100", "100%"),
    CUSTOM("CUSTOM", "Custom");

    companion object {
        fun fromWire(raw: String?): ZoomMode =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: FIT_WIDTH
    }
}

enum class ReadingAppearance(val wireName: String, val label: String) {
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark"),
    SEPIA("SEPIA", "Sepia"),
    PAPER("PAPER", "Paper");

    companion object {
        fun fromWire(raw: String?): ReadingAppearance =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: LIGHT
    }
}

enum class ImportPolicyPreset(
    val wireName: String,
    val label: String,
    val description: String,
    val defaultLimitBytes: Long
) {
    STANDARD("STANDARD", "Standard (100 MB)", "Balanced per-file limit for lecture notes and question booklets.", 100L * 1024L * 1024L),
    LARGE("LARGE", "Large Books (500 MB)", "For multi-hundred-page standard textbooks and compendiums.", 500L * 1024L * 1024L),
    ADVANCED("ADVANCED", "Advanced (1 GB+)", "For massive scanned archives up to 1.5 GB depending on free storage.", 1536L * 1024L * 1024L),
    CUSTOM("CUSTOM", "Custom Limit", "Specify a custom per-file cap and optional monthly import budget.", 250L * 1024L * 1024L);

    companion object {
        const val MIN_CUSTOM_BYTES = 10L * 1024L * 1024L
        const val MAX_CUSTOM_BYTES = 2048L * 1024L * 1024L

        fun fromWire(raw: String?): ImportPolicyPreset =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

data class ImportQuotaState(
    val policyPreset: ImportPolicyPreset = ImportPolicyPreset.STANDARD,
    val customPerFileLimitBytes: Long = ImportPolicyPreset.CUSTOM.defaultLimitBytes,
    val monthlyBudgetEnabled: Boolean = false,
    val monthlyBudgetBytes: Long = 1024L * 1024L * 1024L,
    val monthlyLockEnabled: Boolean = false,
    val monthlyUsedBytes: Long = 0L,
    val periodKey: String = currentMonthKey()
) {
    val effectivePerFileLimitBytes: Long
        get() = when (policyPreset) {
            ImportPolicyPreset.CUSTOM -> customPerFileLimitBytes.coerceIn(
                ImportPolicyPreset.MIN_CUSTOM_BYTES,
                ImportPolicyPreset.MAX_CUSTOM_BYTES
            )
            else -> policyPreset.defaultLimitBytes
        }

    val remainingMonthlyBytes: Long?
        get() = if (!monthlyBudgetEnabled) null else (monthlyBudgetBytes - monthlyUsedBytes).coerceAtLeast(0L)

    fun rolledOverForMonth(targetMonthKey: String = currentMonthKey()): ImportQuotaState =
        if (periodKey == targetMonthKey) this else copy(monthlyUsedBytes = 0L, periodKey = targetMonthKey)

    companion object {
        fun currentMonthKey(timestampMillis: Long = System.currentTimeMillis()): String {
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestampMillis }
            val year = cal.get(java.util.Calendar.YEAR)
            val month = cal.get(java.util.Calendar.MONTH) + 1
            return String.format(java.util.Locale.US, "%04d-%02d", year, month)
        }
    }
}

enum class LimitExceededReason {
    PER_FILE_CAP,
    MONTHLY_BUDGET_LOCKED,
    INSUFFICIENT_STORAGE
}

data class LimitExceededDetails(
    val fileName: String,
    val fileSizeBytes: Long,
    val configuredCapBytes: Long,
    val remainingMonthlyBytes: Long?,
    val availableStorageBytes: Long,
    val reason: LimitExceededReason,
    val explanation: String,
    val canOneTimeOverride: Boolean,
    val pendingUriString: String = "",
    val pendingDisplayName: String = "",
    val pendingDeclaredMime: String? = null
)

data class ReadingRulerState(
    val enabled: Boolean = false,
    val yNorm: Float = 0.42f,
    val heightNorm: Float = 0.08f,
    val opacity: Float = 0.24f
) {
    fun clamped(): ReadingRulerState = copy(
        yNorm = yNorm.coerceIn(0.02f, 0.90f),
        heightNorm = heightNorm.coerceIn(0.03f, 0.25f),
        opacity = opacity.coerceIn(0.10f, 0.55f)
    )
}

data class DocumentOutlineNode(
    val id: String,
    val title: String,
    val pageNumber: Int, // 0-indexed
    val level: Int = 0,
    val isCustom: Boolean = false,
    val children: List<DocumentOutlineNode> = emptyList()
)

sealed class PdfLinkAction {
    data class GoToPage(val pageNumber: Int) : PdfLinkAction()
    data class ExternalUri(val uri: String) : PdfLinkAction()
}

data class PdfLinkHitbox(
    val rect: NormalizedRect,
    val action: PdfLinkAction,
    val label: String = ""
)

data class TwoPageSpreadPair(
    val leftPage: Int,
    val rightPage: Int?
)

data class DocumentViewerPrefs(
    val showAllAnnotations: Boolean = true,
    val layerVisibility: LayerVisibilityPrefs = LayerVisibilityPrefs(),
    val coverSheet: CoverSheetState = CoverSheetState(),
    val highestPageReached: Int = 0,
    val readingMode: ReadingMode = ReadingMode.CONTINUOUS,
    val zoomMode: ZoomMode = ZoomMode.FIT_WIDTH,
    val zoomScale: Float = 1.0f,
    val readingAppearance: ReadingAppearance = ReadingAppearance.LIGHT,
    val brightness: Float = 1.0f,
    val contrast: Float = 1.0f,
    val pageRotations: Map<Int, Int> = emptyMap(),
    val readingRuler: ReadingRulerState = ReadingRulerState(),
    val customOutline: List<DocumentOutlineNode> = emptyList()
) {
    fun rotationForPage(pageNumber: Int): Int =
        StudyDocumentGeometry.normalizeRotationDegrees(pageRotations[pageNumber] ?: 0)

    fun progressPercent(pageCount: Int, lastOpenedPage: Int = 0): Int {
        if (pageCount <= 0) return 0
        val maxPageIdx = maxOf(highestPageReached, lastOpenedPage).coerceIn(0, pageCount - 1)
        return (((maxPageIdx + 1).toDouble() / pageCount.toDouble()) * 100.0)
            .let { kotlin.math.round(it).toInt() }
            .coerceIn(0, 100)
    }

    fun effectiveVisibility(): EffectiveLayerVisibility =
        if (!showAllAnnotations) {
            EffectiveLayerVisibility(
                highlights = false,
                ink = false,
                textNotes = false,
                shapes = false,
                masks = false
            )
        } else {
            EffectiveLayerVisibility(
                highlights = layerVisibility.highlights,
                ink = layerVisibility.ink,
                textNotes = layerVisibility.textNotes,
                shapes = layerVisibility.shapes,
                masks = layerVisibility.masks
            )
        }
}

object StudyDocumentGeometry {
    fun normalizeRotationDegrees(deg: Int): Int {
        val m = ((deg % 360) + 360) % 360
        return when (m) {
            90, 180, 270 -> m
            else -> 0
        }
    }

    fun rotateNormPoint(pt: NormalizedPoint, rotationDeg: Int): NormalizedPoint {
        val x = pt.x.coerceIn(0f, 1f)
        val y = pt.y.coerceIn(0f, 1f)
        return when (normalizeRotationDegrees(rotationDeg)) {
            90 -> NormalizedPoint(1f - y, x)
            180 -> NormalizedPoint(1f - x, 1f - y)
            270 -> NormalizedPoint(y, 1f - x)
            else -> NormalizedPoint(x, y)
        }
    }

    fun unrotateNormPoint(pt: NormalizedPoint, rotationDeg: Int): NormalizedPoint {
        val x = pt.x.coerceIn(0f, 1f)
        val y = pt.y.coerceIn(0f, 1f)
        return when (normalizeRotationDegrees(rotationDeg)) {
            90 -> NormalizedPoint(y, 1f - x)
            180 -> NormalizedPoint(1f - x, 1f - y)
            270 -> NormalizedPoint(1f - y, x)
            else -> NormalizedPoint(x, y)
        }
    }

    fun buildTwoPageSpreads(pageCount: Int): List<TwoPageSpreadPair> {
        if (pageCount <= 0) return emptyList()
        val list = mutableListOf(TwoPageSpreadPair(leftPage = 0, rightPage = null))
        var idx = 1
        while (idx < pageCount) {
            val right = if (idx + 1 < pageCount) idx + 1 else null
            list += TwoPageSpreadPair(leftPage = idx, rightPage = right)
            idx += 2
        }
        return list
    }

    fun spreadIndexForPage(pageIndex: Int, pageCount: Int): Int {
        if (pageCount <= 0 || pageIndex <= 0) return 0
        val clamped = pageIndex.coerceIn(0, pageCount - 1)
        return ((clamped + 1) / 2)
    }

    sealed class DirectPageParseResult {
        data class Valid(val zeroBasedPage: Int) : DirectPageParseResult()
        data class Invalid(val errorMessage: String) : DirectPageParseResult()
    }

    fun validateDirectPageInput(rawInput: String, totalPages: Int): DirectPageParseResult {
        if (totalPages <= 0) return DirectPageParseResult.Invalid("Document has no readable pages.")
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return DirectPageParseResult.Invalid("Enter a page number (1–$totalPages).")
        val parsed = trimmed.toIntOrNull()
            ?: return DirectPageParseResult.Invalid("Numbers only (1–$totalPages).")
        if (parsed < 1 || parsed > totalPages) {
            return DirectPageParseResult.Invalid("Page must be between 1 and $totalPages.")
        }
        return DirectPageParseResult.Valid(parsed - 1)
    }

    fun computeFocalOffsetAfterZoom(
        currentOffsetPx: Float,
        focalCoordInViewportPx: Float,
        oldScale: Float,
        newScale: Float
    ): Float {
        if (oldScale <= 0.001f || newScale <= 0.001f) return currentOffsetPx
        val ratio = newScale / oldScale
        return (currentOffsetPx + focalCoordInViewportPx) * ratio - focalCoordInViewportPx
    }

    fun formatBytesHuman(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1024L * 1024L * 1024L -> String.format(java.util.Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
            safe >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
            safe >= 1024L -> String.format(java.util.Locale.US, "%.1f KB", safe / 1024.0)
            else -> "$safe B"
        }
    }
}

data class PageAnnotationsPayload(
    val highlights: List<HighlightAnnotation> = emptyList(),
    val inkStrokes: List<InkStrokeAnnotation> = emptyList(),
    val textNotes: List<TextNoteAnnotation> = emptyList(),
    val shapes: List<ShapeBoxAnnotation> = emptyList()
) {
    val isEmpty: Boolean
        get() = highlights.isEmpty() && inkStrokes.isEmpty() && textNotes.isEmpty() && shapes.isEmpty()
}

object StudyDocumentJsonCodec {

    fun parseNamedBookmarks(rawJson: String?): List<PageBookmarkItem> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            val byPage = LinkedHashMap<Int, PageBookmarkItem>()
            for (i in 0 until arr.length()) {
                val raw = arr.opt(i)
                val parsed = when (raw) {
                    is Number -> {
                        val p = raw.toInt()
                        if (p >= 0) PageBookmarkItem(page = p) else null
                    }
                    is JSONObject -> {
                        val p = raw.optInt("page", -1)
                        if (p >= 0) {
                            PageBookmarkItem(
                                page = p,
                                label = raw.optString("label", "").trim(),
                                createdAt = raw.optLong("createdAt", 0L)
                            )
                        } else null
                    }
                    else -> null
                }
                if (parsed != null) {
                    val existing = byPage[parsed.page]
                    if (existing == null || (existing.label.isBlank() && parsed.label.isNotBlank())) {
                        byPage[parsed.page] = parsed
                    }
                }
            }
            byPage.values.sortedBy { it.page }
        }.getOrDefault(emptyList())
    }

    fun encodeNamedBookmarks(bookmarks: List<PageBookmarkItem>): String {
        val deduped = LinkedHashMap<Int, PageBookmarkItem>()
        bookmarks.filter { it.page >= 0 }.sortedBy { it.page }.forEach { item ->
            deduped[item.page] = item.copy(label = item.label.trim())
        }
        val arr = JSONArray()
        deduped.values.forEach { item ->
            arr.put(JSONObject().apply {
                put("page", item.page)
                put("label", item.label)
                put("createdAt", item.createdAt)
            })
        }
        return arr.toString()
    }

    fun parseBookmarks(rawJson: String?): List<Int> =
        parseNamedBookmarks(rawJson).map { it.page }

    fun encodeBookmarks(bookmarks: List<Int>): String =
        encodeNamedBookmarks(bookmarks.filter { it >= 0 }.distinct().sorted().map { PageBookmarkItem(page = it) })

    private fun parseOutlineNodes(arr: JSONArray?): List<DocumentOutlineNode> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").ifBlank { "outline_$i" }
                val title = obj.optString("title", "").trim().ifBlank { "Untitled Section" }
                val page = obj.optInt("pageNumber", 0).coerceAtLeast(0)
                val level = obj.optInt("level", 0).coerceIn(0, 6)
                val isCustom = obj.optBoolean("isCustom", true)
                val children = parseOutlineNodes(obj.optJSONArray("children"))
                add(DocumentOutlineNode(id, title, page, level, isCustom, children))
            }
        }
    }

    private fun encodeOutlineNodes(nodes: List<DocumentOutlineNode>): JSONArray = JSONArray().apply {
        nodes.forEach { node ->
            put(JSONObject().apply {
                put("id", node.id)
                put("title", node.title)
                put("pageNumber", node.pageNumber.coerceAtLeast(0))
                put("level", node.level.coerceIn(0, 6))
                put("isCustom", node.isCustom)
                if (node.children.isNotEmpty()) {
                    put("children", encodeOutlineNodes(node.children))
                }
            })
        }
    }

    fun parseViewerPrefs(rawJson: String?): DocumentViewerPrefs {
        if (rawJson.isNullOrBlank() || rawJson.trim() == "{}") return DocumentViewerPrefs()
        return runCatching {
            val obj = JSONObject(rawJson)
            val showAll = obj.optBoolean("showAllAnnotations", true)
            val lv = obj.optJSONObject("layerVisibility")
            val legacyInkNotes = if (lv != null && lv.has("inkAndNotes")) lv.optBoolean("inkAndNotes", true) else null
            val layerPrefs = LayerVisibilityPrefs(
                highlights = lv?.optBoolean("highlights", true) ?: true,
                ink = if (lv != null && lv.has("ink")) lv.optBoolean("ink", true) else (legacyInkNotes ?: true),
                textNotes = if (lv != null && lv.has("textNotes")) lv.optBoolean("textNotes", true) else (legacyInkNotes ?: true),
                shapes = if (lv != null && lv.has("shapes")) lv.optBoolean("shapes", true) else (legacyInkNotes ?: true),
                masks = lv?.optBoolean("masks", true) ?: true
            )
            val cs = obj.optJSONObject("coverSheet")
            val coverSheet = CoverSheetState(
                enabled = cs?.optBoolean("enabled", false) ?: false,
                orientation = CoverSheetOrientation.fromWire(cs?.optString("orientation")),
                fraction = cs?.optDouble("fraction", 0.45)?.toFloat()?.takeIf { !it.isNaN() } ?: 0.45f,
                opacity = cs?.optDouble("opacity", 0.96)?.toFloat()?.takeIf { !it.isNaN() } ?: 0.96f
            ).clamped()
            val highestPage = obj.optInt("highestPageReached", 0).coerceAtLeast(0)
            val readingMode = ReadingMode.fromWire(obj.optString("readingMode", ""))
            val zoomMode = ZoomMode.fromWire(obj.optString("zoomMode", ""))
            val zoomScale = obj.optDouble("zoomScale", 1.0).toFloat()
                .takeIf { !it.isNaN() }?.coerceIn(0.5f, 4.0f) ?: 1.0f
            val readingAppearance = ReadingAppearance.fromWire(obj.optString("readingAppearance", ""))
            val brightness = obj.optDouble("brightness", 1.0).toFloat()
                .takeIf { !it.isNaN() }?.coerceIn(0.65f, 1.4f) ?: 1.0f
            val contrast = obj.optDouble("contrast", 1.0).toFloat()
                .takeIf { !it.isNaN() }?.coerceIn(0.65f, 1.4f) ?: 1.0f

            val rotObj = obj.optJSONObject("pageRotations")
            val pageRotations = buildMap {
                if (rotObj != null) {
                    val keys = rotObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val pageIdx = k.toIntOrNull()
                        if (pageIdx != null && pageIdx >= 0) {
                            val deg = StudyDocumentGeometry.normalizeRotationDegrees(rotObj.optInt(k, 0))
                            if (deg != 0) put(pageIdx, deg)
                        }
                    }
                }
            }

            val rulerObj = obj.optJSONObject("readingRuler")
            val readingRuler = ReadingRulerState(
                enabled = rulerObj?.optBoolean("enabled", false) ?: false,
                yNorm = rulerObj?.optDouble("yNorm", 0.42)?.toFloat()?.takeIf { !it.isNaN() } ?: 0.42f,
                heightNorm = rulerObj?.optDouble("heightNorm", 0.08)?.toFloat()?.takeIf { !it.isNaN() } ?: 0.08f,
                opacity = rulerObj?.optDouble("opacity", 0.24)?.toFloat()?.takeIf { !it.isNaN() } ?: 0.24f
            ).clamped()

            val customOutline = parseOutlineNodes(obj.optJSONArray("customOutline"))

            DocumentViewerPrefs(
                showAllAnnotations = showAll,
                layerVisibility = layerPrefs,
                coverSheet = coverSheet,
                highestPageReached = highestPage,
                readingMode = readingMode,
                zoomMode = zoomMode,
                zoomScale = zoomScale,
                readingAppearance = readingAppearance,
                brightness = brightness,
                contrast = contrast,
                pageRotations = pageRotations,
                readingRuler = readingRuler,
                customOutline = customOutline
            )
        }.getOrDefault(DocumentViewerPrefs())
    }

    fun encodeViewerPrefs(prefs: DocumentViewerPrefs): String {
        val cs = prefs.coverSheet.clamped()
        val ruler = prefs.readingRuler.clamped()
        return JSONObject().apply {
            put("showAllAnnotations", prefs.showAllAnnotations)
            put("layerVisibility", JSONObject().apply {
                put("highlights", prefs.layerVisibility.highlights)
                put("ink", prefs.layerVisibility.ink)
                put("textNotes", prefs.layerVisibility.textNotes)
                put("shapes", prefs.layerVisibility.shapes)
                put("masks", prefs.layerVisibility.masks)
            })
            put("coverSheet", JSONObject().apply {
                put("enabled", cs.enabled)
                put("orientation", cs.orientation.wireName)
                put("fraction", cs.fraction.toDouble())
                put("opacity", cs.opacity.toDouble())
            })
            put("highestPageReached", prefs.highestPageReached.coerceAtLeast(0))
            put("readingMode", prefs.readingMode.wireName)
            put("zoomMode", prefs.zoomMode.wireName)
            put("zoomScale", prefs.zoomScale.coerceIn(0.5f, 4.0f).toDouble())
            put("readingAppearance", prefs.readingAppearance.wireName)
            put("brightness", prefs.brightness.coerceIn(0.65f, 1.4f).toDouble())
            put("contrast", prefs.contrast.coerceIn(0.65f, 1.4f).toDouble())
            if (prefs.pageRotations.isNotEmpty()) {
                put("pageRotations", JSONObject().apply {
                    prefs.pageRotations.forEach { (page, deg) ->
                        val normDeg = StudyDocumentGeometry.normalizeRotationDegrees(deg)
                        if (page >= 0 && normDeg != 0) put(page.toString(), normDeg)
                    }
                })
            }
            put("readingRuler", JSONObject().apply {
                put("enabled", ruler.enabled)
                put("yNorm", ruler.yNorm.toDouble())
                put("heightNorm", ruler.heightNorm.toDouble())
                put("opacity", ruler.opacity.toDouble())
            })
            if (prefs.customOutline.isNotEmpty()) {
                put("customOutline", encodeOutlineNodes(prefs.customOutline))
            }
        }.toString()
    }

    private fun parsePoint(obj: JSONObject?): NormalizedPoint? {
        if (obj == null) return null
        val x = obj.optDouble("x", Double.NaN).toFloat()
        val y = obj.optDouble("y", Double.NaN).toFloat()
        if (x.isNaN() || y.isNaN()) return null
        return NormalizedPoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
    }

    private fun encodePoint(pt: NormalizedPoint): JSONObject = JSONObject().apply {
        put("x", pt.x.coerceIn(0f, 1f).toDouble())
        put("y", pt.y.coerceIn(0f, 1f).toDouble())
    }

    private fun parsePoints(arr: JSONArray?): List<NormalizedPoint> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                parsePoint(arr.optJSONObject(i))?.let(::add)
            }
        }
    }

    private fun encodePoints(pts: List<NormalizedPoint>): JSONArray = JSONArray().apply {
        pts.forEach { put(encodePoint(it)) }
    }

    private fun parseRect(obj: JSONObject?): NormalizedRect? {
        if (obj == null) return null
        val x = obj.optDouble("x", Double.NaN).toFloat()
        val y = obj.optDouble("y", Double.NaN).toFloat()
        val w = obj.optDouble("width", Double.NaN).toFloat()
        val h = obj.optDouble("height", Double.NaN).toFloat()
        if (x.isNaN() || y.isNaN() || w.isNaN() || h.isNaN()) return null
        return NormalizedRect(
            x = x.coerceIn(0f, 1f),
            y = y.coerceIn(0f, 1f),
            width = w.coerceIn(0.001f, 1f),
            height = h.coerceIn(0.001f, 1f)
        )
    }

    private fun encodeRect(r: NormalizedRect): JSONObject = JSONObject().apply {
        put("x", r.x.coerceIn(0f, 1f).toDouble())
        put("y", r.y.coerceIn(0f, 1f).toDouble())
        put("width", r.width.coerceIn(0.001f, 1f).toDouble())
        put("height", r.height.coerceIn(0.001f, 1f).toDouble())
    }

    fun parsePageAnnotations(rawJson: String?): PageAnnotationsPayload {
        if (rawJson.isNullOrBlank() || rawJson.trim() == "{}") return PageAnnotationsPayload()
        return runCatching {
            val obj = JSONObject(rawJson)

            val hlArr = obj.optJSONArray("highlights")
            val highlights = buildList {
                if (hlArr != null) {
                    for (i in 0 until hlArr.length()) {
                        val h = hlArr.optJSONObject(i) ?: continue
                        val id = h.optString("id", "").ifBlank { "hl_$i" }
                        val kind = HighlightKind.fromWire(h.optString("kind"))
                        val color = h.optString("colorHex", "#FACC15")
                        val opacity = h.optDouble("opacity", 0.34).toFloat().coerceIn(0.1f, 0.7f)
                        val rect = parseRect(h.optJSONObject("rect"))
                        val pts = parsePoints(h.optJSONArray("points"))
                        val sw = h.optDouble("strokeWidthNorm", 0.025).toFloat().coerceIn(0.005f, 0.1f)
                        val createdAt = h.optLong("createdAt", 0L)
                        if (rect != null || pts.isNotEmpty()) {
                            add(HighlightAnnotation(id, kind, color, opacity, rect, pts, sw, createdAt))
                        }
                    }
                }
            }

            val inkArr = obj.optJSONArray("inkStrokes")
            val inkStrokes = buildList {
                if (inkArr != null) {
                    for (i in 0 until inkArr.length()) {
                        val s = inkArr.optJSONObject(i) ?: continue
                        val pts = parsePoints(s.optJSONArray("points"))
                        if (pts.isEmpty()) continue
                        add(
                            InkStrokeAnnotation(
                                id = s.optString("id", "").ifBlank { "ink_$i" },
                                colorHex = s.optString("colorHex", "#0F766E"),
                                strokeWidthNorm = s.optDouble("strokeWidthNorm", 0.004).toFloat().coerceIn(0.001f, 0.03f),
                                points = pts,
                                createdAt = s.optLong("createdAt", 0L)
                            )
                        )
                    }
                }
            }

            val noteArr = obj.optJSONArray("textNotes")
            val textNotes = buildList {
                if (noteArr != null) {
                    for (i in 0 until noteArr.length()) {
                        val n = noteArr.optJSONObject(i) ?: continue
                        val pos = parsePoint(n.optJSONObject("position")) ?: continue
                        add(
                            TextNoteAnnotation(
                                id = n.optString("id", "").ifBlank { "note_$i" },
                                position = pos,
                                text = n.optString("text", ""),
                                colorHex = n.optString("colorHex", "#FEF08A"),
                                createdAt = n.optLong("createdAt", 0L)
                            )
                        )
                    }
                }
            }

            val shArr = obj.optJSONArray("shapes")
            val shapes = buildList {
                if (shArr != null) {
                    for (i in 0 until shArr.length()) {
                        val sh = shArr.optJSONObject(i) ?: continue
                        val rect = parseRect(sh.optJSONObject("rect")) ?: continue
                        add(
                            ShapeBoxAnnotation(
                                id = sh.optString("id", "").ifBlank { "sh_$i" },
                                shape = ShapeKind.fromWire(sh.optString("shape")),
                                rect = rect,
                                start = parsePoint(sh.optJSONObject("start")),
                                end = parsePoint(sh.optJSONObject("end")),
                                colorHex = sh.optString("colorHex", "#0284C7"),
                                strokeWidthNorm = sh.optDouble("strokeWidthNorm", 0.004).toFloat().coerceIn(0.001f, 0.03f),
                                createdAt = sh.optLong("createdAt", 0L)
                            )
                        )
                    }
                }
            }

            PageAnnotationsPayload(highlights, inkStrokes, textNotes, shapes)
        }.getOrDefault(PageAnnotationsPayload())
    }

    fun encodePageAnnotations(payload: PageAnnotationsPayload): String {
        return JSONObject().apply {
            put("highlights", JSONArray().apply {
                payload.highlights.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("kind", h.kind.wireName)
                        put("colorHex", h.colorHex)
                        put("opacity", h.opacity.toDouble())
                        h.rect?.let { put("rect", encodeRect(it)) }
                        if (h.points.isNotEmpty()) put("points", encodePoints(h.points))
                        put("strokeWidthNorm", h.strokeWidthNorm.toDouble())
                        put("createdAt", h.createdAt)
                    })
                }
            })
            put("inkStrokes", JSONArray().apply {
                payload.inkStrokes.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("colorHex", s.colorHex)
                        put("strokeWidthNorm", s.strokeWidthNorm.toDouble())
                        put("points", encodePoints(s.points))
                        put("createdAt", s.createdAt)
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
                        put("createdAt", n.createdAt)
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
                        put("strokeWidthNorm", sh.strokeWidthNorm.toDouble())
                        put("createdAt", sh.createdAt)
                    })
                }
            })
        }.toString()
    }

    fun parseMasks(rawJson: String?): List<MaskTapeBox> {
        if (rawJson.isNullOrBlank() || rawJson.trim() == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    val rect = parseRect(m.optJSONObject("rect")) ?: continue
                    add(
                        MaskTapeBox(
                            id = m.optString("id", "").ifBlank { "mask_$i" },
                            rect = rect,
                            label = m.optString("label", "Mask #${i + 1}"),
                            colorHex = m.optString("colorHex", "#0F172A"),
                            isRevealed = m.optBoolean("isRevealed", false),
                            createdAt = m.optLong("createdAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeMasks(masks: List<MaskTapeBox>): String {
        return JSONArray().apply {
            masks.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("rect", encodeRect(m.rect))
                    put("label", m.label)
                    put("colorHex", m.colorHex)
                    put("isRevealed", m.isRevealed)
                    put("createdAt", m.createdAt)
                })
            }
        }.toString()
    }

    fun encodeTabGroup(group: TabGroupModel): String = JSONObject().apply {
        put("id", group.id)
        put("name", group.name)
        put("colorHex", group.colorHex)
        put("sortOrder", group.sortOrder)
        put("isCollapsed", group.isCollapsed)
        put("createdAt", group.createdAt)
        put("updatedAt", group.updatedAt)
    }.toString()

    fun parseTabGroup(rawJson: String?): TabGroupModel? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(rawJson)
            val id = obj.optString("id", "").trim()
            if (id.isEmpty()) return null
            TabGroupModel(
                id = id,
                name = obj.optString("name", "Study Group").trim().ifBlank { "Study Group" },
                colorHex = obj.optString("colorHex", "#0F766E").ifBlank { "#0F766E" },
                sortOrder = obj.optInt("sortOrder", 0),
                isCollapsed = obj.optBoolean("isCollapsed", false),
                createdAt = obj.optLong("createdAt", 0L),
                updatedAt = obj.optLong("updatedAt", 0L)
            )
        }.getOrNull()
    }

    fun encodeQuickActionConfig(config: BottomQuickActionConfig): String = JSONObject().apply {
        put("visible", config.visible)
        put("compactOnPhone", config.compactOnPhone)
        put("actions", JSONArray().apply { config.actions.forEach { put(it.wireName) } })
        put("floatingToolbarLeft", config.floatingToolbarLeft)
        put("floatingToolbarCollapsed", config.floatingToolbarCollapsed)
        put("autoHideImmersiveMs", config.autoHideImmersiveMs.coerceIn(1500L, 10000L))
    }.toString()

    fun parseQuickActionConfig(rawJson: String?): BottomQuickActionConfig {
        if (rawJson.isNullOrBlank()) return BottomQuickActionConfig()
        return runCatching {
            val obj = JSONObject(rawJson)
            val arr = obj.optJSONArray("actions")
            val parsedActions = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val action = QuickActionId.fromWire(arr.optString(i))
                        if (action != null && action !in this) add(action)
                    }
                }
            }.ifEmpty { BottomQuickActionConfig.DEFAULT_ACTIONS }
            BottomQuickActionConfig(
                visible = obj.optBoolean("visible", true),
                compactOnPhone = obj.optBoolean("compactOnPhone", true),
                actions = parsedActions,
                floatingToolbarLeft = obj.optBoolean("floatingToolbarLeft", false),
                floatingToolbarCollapsed = obj.optBoolean("floatingToolbarCollapsed", false),
                autoHideImmersiveMs = obj.optLong("autoHideImmersiveMs", 3500L).coerceIn(1500L, 10000L)
            )
        }.getOrDefault(BottomQuickActionConfig())
    }

    fun encodeSessionSnapshots(sessions: List<DocumentSessionModel>): String = JSONArray().apply {
        sessions.forEach { s ->
            put(JSONObject().apply {
                put("sessionId", s.sessionId)
                put("documentId", s.documentId)
                put("tabOrder", s.tabOrder)
                put("tabLabel", s.tabLabel)
                put("colorTagHex", s.colorTagHex)
                put("isPinned", s.isPinned)
                put("isLocked", s.isLocked)
                put("groupId", s.groupId ?: "")
                put("currentPage", s.currentPage)
                put("scrollOffset", s.scrollOffset.toDouble())
                put("zoomMode", s.zoomMode.wireName)
                put("zoomScale", s.zoomScale.toDouble())
                put("readingMode", s.readingMode.wireName)
                put("readingAppearance", s.readingAppearance.wireName)
                put("brightness", s.brightness.toDouble())
                put("contrast", s.contrast.toDouble())
                put("viewRotationsJson", encodeViewerPrefs(DocumentViewerPrefs(pageRotations = s.viewRotationByPage)))
                put("sidebarOpen", s.sidebarOpen)
                put("searchQuery", s.searchQuery)
                put("hasPendingEdits", s.hasPendingEdits)
                put("lastActiveAt", s.lastActiveAt)
            })
        }
    }.toString()

    fun parseSessionSnapshots(rawJson: String?): List<DocumentSessionModel> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val sessionId = obj.optString("sessionId", "").trim()
                    val documentId = obj.optString("documentId", "").trim()
                    if (sessionId.isEmpty() || documentId.isEmpty()) continue
                    val rotPrefs = parseViewerPrefs(obj.optString("viewRotationsJson", ""))
                    add(
                        DocumentSessionModel(
                            sessionId = sessionId,
                            documentId = documentId,
                            tabOrder = obj.optInt("tabOrder", i),
                            tabLabel = obj.optString("tabLabel", "").trim(),
                            colorTagHex = obj.optString("colorTagHex", ""),
                            isPinned = obj.optBoolean("isPinned", false),
                            isLocked = obj.optBoolean("isLocked", false),
                            groupId = obj.optString("groupId", "").trim().ifEmpty { null },
                            currentPage = obj.optInt("currentPage", 0).coerceAtLeast(0),
                            scrollOffset = obj.optDouble("scrollOffset", 0.0).toFloat().coerceAtLeast(0f),
                            zoomMode = ZoomMode.fromWire(obj.optString("zoomMode")),
                            zoomScale = obj.optDouble("zoomScale", 1.0).toFloat().coerceIn(0.5f, 4.0f),
                            readingMode = ReadingMode.fromWire(obj.optString("readingMode")),
                            readingAppearance = ReadingAppearance.fromWire(obj.optString("readingAppearance")),
                            brightness = obj.optDouble("brightness", 1.0).toFloat().coerceIn(0.65f, 1.4f),
                            contrast = obj.optDouble("contrast", 1.0).toFloat().coerceIn(0.65f, 1.4f),
                            viewRotationByPage = rotPrefs.pageRotations,
                            sidebarOpen = obj.optBoolean("sidebarOpen", false),
                            searchQuery = obj.optString("searchQuery", ""),
                            hasPendingEdits = obj.optBoolean("hasPendingEdits", false),
                            lastActiveAt = obj.optLong("lastActiveAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

// =====================================================================
// Stage 2: Responsive Tabs, Multi-Document Sessions & Split Workspace
// =====================================================================

enum class TabLayoutMode(val wireName: String, val label: String) {
    ADAPTIVE("ADAPTIVE", "Adaptive Hybrid (Default)"),
    ALWAYS_COMPACT_TABS("ALWAYS_COMPACT_TABS", "Always Show Compact Tabs"),
    USE_TAB_MANAGER("USE_TAB_MANAGER", "Always Use Tab Manager");

    companion object {
        fun fromWire(raw: String?): TabLayoutMode =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: ADAPTIVE
    }
}

enum class WorkspaceVisibility(val wireName: String, val label: String) {
    STANDARD("STANDARD", "Standard"),
    IMMERSIVE("IMMERSIVE", "Immersive"),
    DISTRACTION_FREE("DISTRACTION_FREE", "Distraction-Free");

    companion object {
        fun fromWire(raw: String?): WorkspaceVisibility =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

enum class SplitDirection(val wireName: String, val label: String) {
    NONE("NONE", "Single Pane"),
    VERTICAL("VERTICAL", "Side-by-Side"),
    HORIZONTAL("HORIZONTAL", "Top / Bottom");

    companion object {
        fun fromWire(raw: String?): SplitDirection =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class QuickActionId(val wireName: String, val label: String) {
    LIBRARY("LIBRARY", "Library"),
    SEARCH("SEARCH", "Search"),
    ANNOTATE("ANNOTATE", "Annotate"),
    NOTES_INSPECTOR("NOTES_INSPECTOR", "Layers & Notes"),
    BOOKMARKS_OUTLINE("BOOKMARKS_OUTLINE", "Bookmarks"),
    PAGE_NAV("PAGE_NAV", "Pages"),
    EXPORT_PRINT("EXPORT_PRINT", "Export & Print"),
    RECALL_COVER("RECALL_COVER", "Recall Cover"),
    SPLIT_SCREEN("SPLIT_SCREEN", "Split"),
    TAB_MANAGER("TAB_MANAGER", "Tabs"),
    MORE("MORE", "More");

    companion object {
        fun fromWire(raw: String?): QuickActionId? =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) }
    }
}

data class BottomQuickActionConfig(
    val visible: Boolean = true,
    val compactOnPhone: Boolean = true,
    val actions: List<QuickActionId> = DEFAULT_ACTIONS,
    val floatingToolbarLeft: Boolean = false,
    val floatingToolbarCollapsed: Boolean = false,
    val autoHideImmersiveMs: Long = 3500L
) {
    companion object {
        // [DEPRECATED 2026-12-09] Reason: Chunk 4B Flexcil bottom dock defaults to the 5 core quick tools (Page Overview, Layers & Notes, Export & Print, Bookmarks & Outline, Recall Cover). Restore if: pre-4B 6-item dock defaults are needed.
        // val DEFAULT_ACTIONS = listOf(QuickActionId.LIBRARY, QuickActionId.SEARCH, QuickActionId.ANNOTATE, QuickActionId.BOOKMARKS_OUTLINE, QuickActionId.PAGE_NAV, QuickActionId.RECALL_COVER)
        val DEFAULT_ACTIONS = listOf(
            QuickActionId.PAGE_NAV,
            QuickActionId.NOTES_INSPECTOR,
            QuickActionId.EXPORT_PRINT,
            QuickActionId.BOOKMARKS_OUTLINE,
            QuickActionId.RECALL_COVER
        )
    }
}

fun resolveActiveOutlineChapterTitle(
    embeddedOutlines: List<DocumentOutlineNode>,
    customOutlines: List<DocumentOutlineNode>,
    pageIndex: Int
): String? {
    val flattened = buildList {
        fun walk(nodes: List<DocumentOutlineNode>) {
            nodes.forEach { n ->
                if (n.title.isNotBlank() && n.pageNumber >= 0) {
                    add(n)
                }
                if (n.children.isNotEmpty()) {
                    walk(n.children)
                }
            }
        }
        walk(customOutlines)
        walk(embeddedOutlines)
    }
    if (flattened.isEmpty()) return null
    val match = flattened
        .filter { it.pageNumber <= pageIndex }
        .maxWithOrNull(compareBy<DocumentOutlineNode> { it.pageNumber }.thenBy { it.level })
    return match?.title?.trim()?.takeIf { it.isNotEmpty() }
}

data class DocumentSessionModel(
    val sessionId: String,
    val documentId: String,
    val tabOrder: Int = 0,
    val tabLabel: String = "",
    val colorTagHex: String = "",
    val isPinned: Boolean = false,
    val isLocked: Boolean = false,
    val groupId: String? = null,
    val currentPage: Int = 0,
    val scrollOffset: Float = 0f,
    val zoomMode: ZoomMode = ZoomMode.FIT_WIDTH,
    val zoomScale: Float = 1.0f,
    val readingMode: ReadingMode = ReadingMode.CONTINUOUS,
    val readingAppearance: ReadingAppearance = ReadingAppearance.LIGHT,
    val brightness: Float = 1.0f,
    val contrast: Float = 1.0f,
    val viewRotationByPage: Map<Int, Int> = emptyMap(),
    val sidebarOpen: Boolean = false,
    val searchQuery: String = "",
    val hasPendingEdits: Boolean = false,
    val lastActiveAt: Long = 0L
)

data class TabGroupModel(
    val id: String,
    val name: String,
    val colorHex: String = "#0F766E",
    val sortOrder: Int = 0,
    val isCollapsed: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class WorkspacePresetModel(
    val id: String,
    val name: String,
    val description: String = "",
    val tabs: List<DocumentSessionModel> = emptyList(),
    val activeSessionId: String? = null,
    val splitDirection: SplitDirection = SplitDirection.NONE,
    val splitRatio: Float = 0.5f,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class PdfWorkspaceLayoutPolicy(
    val tabLayoutMode: TabLayoutMode = TabLayoutMode.ADAPTIVE,
    val visibility: WorkspaceVisibility = WorkspaceVisibility.STANDARD,
    val restorePreviousWorkspace: Boolean = true,
    val quickActionConfig: BottomQuickActionConfig = BottomQuickActionConfig()
)

data class PdfResponsiveWorkspaceMetrics(
    val logicalWidthDp: Float,
    val logicalHeightDp: Float,
    val isLandscape: Boolean,
    val isExpandedTablet: Boolean,
    val isCompactPhonePortrait: Boolean,
    val effectiveMinReadableTabWidthDp: Float,
    val showPersistentTabStrip: Boolean,
    val showCompactActiveTabChip: Boolean,
    val showNavigationRailByDefault: Boolean,
    val showRightInspectorSlot: Boolean,
    val canSplitSideBySide: Boolean,
    val canSplitTopBottom: Boolean,
    val showQuickActionLabels: Boolean,
    val reserveBottomBarSpace: Boolean,
    val estimatedTargetWidthPx: Int
)

object PdfWorkspaceLayoutResolver {
    fun resolveMetrics(
        logicalWidthDp: Float,
        logicalHeightDp: Float,
        density: Float,
        fontScale: Float,
        layoutMode: TabLayoutMode,
        visibility: WorkspaceVisibility,
        openTabCount: Int,
        quickActionVisible: Boolean,
        tabBarHidden: Boolean = false
    ): PdfResponsiveWorkspaceMetrics {
        val safeWidthDp = logicalWidthDp.coerceAtLeast(240f)
        val safeHeightDp = logicalHeightDp.coerceAtLeast(280f)
        val safeDensity = density.coerceIn(0.75f, 6f)
        val safeFontScale = fontScale.coerceIn(0.85f, 2.2f)

        val isLandscape = safeWidthDp > safeHeightDp
        val isExpandedTablet = safeWidthDp >= 720f
        val isCompactPhonePortrait = safeWidthDp < 520f && !isLandscape

        // Ensure tab labels never compress into unreadable slivers as system font scale increases
        val minReadableTabWidthDp = (108f * safeFontScale.coerceIn(1.0f, 1.45f)).coerceIn(108f, 168f)
        val availableStripWidthDp = (safeWidthDp - 96f).coerceAtLeast(120f)
        val readableSlots = (availableStripWidthDp / minReadableTabWidthDp).toInt().coerceAtLeast(1)

        val stripAllowedInVisibility = visibility == WorkspaceVisibility.STANDARD && !tabBarHidden
        val adaptiveWantsStrip = when {
            isExpandedTablet -> true
            isLandscape && readableSlots >= 2 -> true
            readableSlots >= 3 && openTabCount <= readableSlots -> true
            else -> false
        }

        val showStrip = stripAllowedInVisibility && when (layoutMode) {
            TabLayoutMode.ALWAYS_COMPACT_TABS -> true
            TabLayoutMode.USE_TAB_MANAGER -> false
            TabLayoutMode.ADAPTIVE -> adaptiveWantsStrip
        }
        val showCompactActiveChip = visibility == WorkspaceVisibility.STANDARD && !tabBarHidden && !showStrip

        // Split-screen viability strictly from logical pane dimensions (never physical pixels)
        val canSideBySide = safeWidthDp >= 600f
        val canTopBottom = safeHeightDp >= 520f

        val stageContentDp = if (isExpandedTablet) (safeWidthDp - 48f).coerceAtLeast(320f) else safeWidthDp
        val estWidthPx = (stageContentDp * safeDensity).toInt().coerceIn(480, 2400)

        return PdfResponsiveWorkspaceMetrics(
            logicalWidthDp = safeWidthDp,
            logicalHeightDp = safeHeightDp,
            isLandscape = isLandscape,
            isExpandedTablet = isExpandedTablet,
            isCompactPhonePortrait = isCompactPhonePortrait,
            effectiveMinReadableTabWidthDp = minReadableTabWidthDp,
            showPersistentTabStrip = showStrip,
            showCompactActiveTabChip = showCompactActiveChip,
            showNavigationRailByDefault = isExpandedTablet,
            showRightInspectorSlot = safeWidthDp >= 840f,
            canSplitSideBySide = canSideBySide,
            canSplitTopBottom = canTopBottom,
            showQuickActionLabels = isExpandedTablet,
            reserveBottomBarSpace = visibility == WorkspaceVisibility.STANDARD && quickActionVisible,
            estimatedTargetWidthPx = estWidthPx
        )
    }
}

/**
 * Chunk 4B-1a pure continuity & scroll-tracking helpers (tested via unit tests without Android UI).
 */
data class ContinuousVisibleItemGeometry(
    val pageIndex: Int,
    val offsetPx: Int,
    val sizePx: Int
)

fun clampPageAndScrollOffset(
    page: Int,
    scrollOffset: Float,
    pageCount: Int
): Pair<Int, Float> {
    val maxIdx = (pageCount - 1).coerceAtLeast(0)
    val clampedPage = page.coerceIn(0, maxIdx)
    val clampedOffset = if (scrollOffset.isFinite()) scrollOffset.coerceAtLeast(0f) else 0f
    return clampedPage to clampedOffset
}

fun resolveDominantContinuousPage(
    visibleItems: List<ContinuousVisibleItemGeometry>,
    viewportStartPx: Int,
    viewportEndPx: Int,
    currentPage: Int
): Int {
    if (visibleItems.isEmpty()) return currentPage.coerceAtLeast(0)
    val viewportHeight = (viewportEndPx - viewportStartPx).coerceAtLeast(1)
    val viewportCenter = (viewportStartPx + viewportEndPx) * 0.5f

    data class CandidateScore(
        val pageIndex: Int,
        val overlapFraction: Float,
        val overlapPx: Int,
        val centerDistPx: Float
    )

    val scored = visibleItems.map { item ->
        val itemStart = item.offsetPx
        val itemEnd = item.offsetPx + item.sizePx.coerceAtLeast(1)
        val overlap = (minOf(itemEnd, viewportEndPx) - maxOf(itemStart, viewportStartPx)).coerceAtLeast(0)
        val fraction = overlap.toFloat() / viewportHeight.toFloat()
        val itemCenter = (itemStart + itemEnd) * 0.5f
        CandidateScore(
            pageIndex = item.pageIndex,
            overlapFraction = fraction,
            overlapPx = overlap,
            centerDistPx = kotlin.math.abs(itemCenter - viewportCenter)
        )
    }

    val best = scored.maxWithOrNull(
        compareBy<CandidateScore> { it.overlapFraction }
            .thenBy { -it.centerDistPx }
    ) ?: return currentPage.coerceAtLeast(0)

    val currentScore = scored.firstOrNull { it.pageIndex == currentPage }
    if (currentScore != null && best.pageIndex != currentPage) {
        // Hysteresis margin: keep current active page until another page leads meaningfully
        // (avoids flickering when two pages share ~50% of the viewport).
        val overlapDelta = best.overlapFraction - currentScore.overlapFraction
        if (overlapDelta < 0.08f && currentScore.overlapFraction >= 0.28f) {
            return currentPage
        }
    }
    return best.pageIndex
}

/**
 * Chunk 4B-1b non-destructive Reading Mode / Interaction policy resolver.
 * Never alters stored [DocumentViewerPrefs.showAllAnnotations] or [DocumentViewerPrefs.layerVisibility].
 */
fun resolvePdfInteractionBehavior(
    mode: PdfAnnotationInteractionMode,
    viewerPrefs: DocumentViewerPrefs,
    requestedTool: StudioTool = StudioTool.PAN_ZOOM
): PdfInteractionBehavior = when (mode) {
    PdfAnnotationInteractionMode.READING_ANNOTATION -> PdfInteractionBehavior(
        mode = mode,
        renderAnnotations = true,
        annotationsEditable = true,
        showFloatingAnnotationCapsule = true,
        effectiveCanvasTool = requestedTool,
        effectiveVisibility = viewerPrefs.effectiveVisibility()
    )
    PdfAnnotationInteractionMode.READING_ONLY_LOCKED -> PdfInteractionBehavior(
        mode = mode,
        renderAnnotations = true,
        annotationsEditable = false,
        showFloatingAnnotationCapsule = false,
        effectiveCanvasTool = StudioTool.PAN_ZOOM,
        effectiveVisibility = viewerPrefs.effectiveVisibility()
    )
    PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS -> PdfInteractionBehavior(
        mode = mode,
        renderAnnotations = false,
        annotationsEditable = false,
        showFloatingAnnotationCapsule = false,
        effectiveCanvasTool = StudioTool.PAN_ZOOM,
        effectiveVisibility = EffectiveLayerVisibility(
            highlights = false,
            ink = false,
            textNotes = false,
            shapes = false,
            masks = false
        )
    )
}

fun stripDocumentExtension(rawTitle: String): String {
    val trimmed = rawTitle.trim()
    if (trimmed.isEmpty()) return trimmed
    val dotIdx = trimmed.lastIndexOf('.')
    if (dotIdx <= 0) return trimmed
    val ext = trimmed.substring(dotIdx + 1).lowercase(java.util.Locale.ROOT)
    return if (ext in setOf("pdf", "png", "jpg", "jpeg", "webp", "bmp", "tif", "tiff")) {
        trimmed.substring(0, dotIdx).trimEnd().ifEmpty { trimmed }
    } else {
        trimmed
    }
}

fun formatElapsedMmSs(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hrs = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (hrs > 0) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
    }
}



