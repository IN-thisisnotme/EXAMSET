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
    OCR_CROP("OCR"), // [DEPRECATED 2026-12-13] Reason: OCR-to-MCQ bridge removed (4B-2d); value kept only so old saved configs still parse. Restore if: OCR crop returns.
    LASSO("Lasso"),
    STICKER("Sticker"),
    TEXT_BOX("Text Box"),
    GLOW_PEN("Glow Pen"),
    IMAGE("Image")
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
    AUTO("AUTO", "Auto"),
    CIRCLE("CIRCLE", "Circle"),
    TRIANGLE("TRIANGLE", "Triangle"),
    RECT("RECT", "Rectangle"),
    PENTAGON("PENTAGON", "Pentagon"),
    STRAIGHT_LINE("STRAIGHT_LINE", "Straight line"),
    ARROW("ARROW", "Arrow line"),
    CURVE_LINE("CURVE_LINE", "Curve line"),
    UNDERLINE("UNDERLINE", "Underline");

    companion object {
        fun fromWire(raw: String?): ShapeKind {
            val clean = raw?.trim().orEmpty()
            if (clean.equals("ARROW_LINE", ignoreCase = true)) return ARROW
            if (clean.equals("LINE", ignoreCase = true)) return STRAIGHT_LINE
            return entries.firstOrNull { it.wireName.equals(clean, ignoreCase = true) } ?: RECT
        }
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

const val ANNOTATION_SCHEMA_VERSION = 2

enum class TextMarkupKind(val wireName: String, val label: String) {
    HIGHLIGHT("HIGHLIGHT", "Highlight"),
    UNDERLINE("UNDERLINE", "Underline"),
    STRIKETHROUGH("STRIKETHROUGH", "Strikethrough"),
    SQUIGGLY("SQUIGGLY", "Squiggly");

    companion object {
        fun fromWire(raw: String?): TextMarkupKind =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: HIGHLIGHT
    }
}

data class NormalizedQuad(
    val p1: NormalizedPoint,
    val p2: NormalizedPoint,
    val p3: NormalizedPoint,
    val p4: NormalizedPoint
)

data class TextMarkupAnnotation(
    val id: String,
    val kind: TextMarkupKind = TextMarkupKind.HIGHLIGHT,
    val colorHex: String = "#FACC15",
    val opacity: Float = 0.34f,
    val quads: List<NormalizedQuad> = emptyList(),
    val rect: NormalizedRect? = null,
    val strokeWidthNorm: Float = 0.004f,
    val createdAt: Long = System.currentTimeMillis(),
    /** Selected words, when the mark came from text selection. Empty for older marks. */
    val text: String = ""
)

enum class InkPenFamily(val wireName: String, val label: String) {
    BALLPOINT("BALLPOINT", "Ballpoint"),
    FOUNTAIN("FOUNTAIN", "Fountain Pen"),
    HIGHLIGHTER("HIGHLIGHTER", "Highlighter"),
    ROUND_MARKER("ROUND_MARKER", "Rounded Marker"),
    PENCIL("PENCIL", "Pencil"),
    MASK_TAPE("MASK_TAPE", "Mask Tape");

    companion object {
        fun fromWire(raw: String?): InkPenFamily =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: BALLPOINT
    }
}

enum class AnnotationLineStyle(val wireName: String, val label: String) {
    SOLID("SOLID", "Solid"),
    DASHED("DASHED", "Dashed"),
    DOTTED("DOTTED", "Dotted");

    companion object {
        fun fromWire(raw: String?): AnnotationLineStyle =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: SOLID
    }
}

enum class AnnotationBlendMode(val wireName: String) {
    NORMAL("NORMAL"),
    MULTIPLY("MULTIPLY"),
    SCREEN("SCREEN");

    companion object {
        fun fromWire(raw: String?): AnnotationBlendMode =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: NORMAL
    }
}

enum class StrokeInputSource(val wireName: String) {
    STYLUS("STYLUS"),
    TOUCH("TOUCH"),
    MOUSE("MOUSE"),
    UNKNOWN("UNKNOWN");

    companion object {
        fun fromWire(raw: String?): StrokeInputSource =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: UNKNOWN
    }
}

enum class NoteAnchorType(val wireName: String) {
    FLOATING("FLOATING"),
    ANCHORED("ANCHORED");

    companion object {
        fun fromWire(raw: String?): NoteAnchorType =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: FLOATING
    }
}

enum class CanvasObjectKind(val wireName: String, val label: String) {
    CONNECTOR_STRAIGHT("CONNECTOR_STRAIGHT", "Straight Connector"),
    CONNECTOR_ELBOW("CONNECTOR_ELBOW", "Elbow Connector"),
    CONNECTOR_CURVED("CONNECTOR_CURVED", "Curved Connector"),
    TRIANGLE("TRIANGLE", "Triangle"),
    ELLIPSE("ELLIPSE", "Ellipse"),
    POLYGON("POLYGON", "Polygon"),
    CALLOUT("CALLOUT", "Callout"),
    NUMBERED_MARKER("NUMBERED_MARKER", "Numbered Marker"),
    STICKER("STICKER", "Sticker"),
    TEXT_BOX("TEXT_BOX", "Text Box"),
    IMAGE_OBJECT("IMAGE_OBJECT", "Image Object");

    companion object {
        fun fromWire(raw: String?): CanvasObjectKind {
            val clean = raw?.trim().orEmpty()
            if (clean.equals("IMAGE_SNIPPET", ignoreCase = true)) return IMAGE_OBJECT
            return entries.firstOrNull { it.wireName.equals(clean, ignoreCase = true) } ?: CALLOUT
        }
    }
}

data class CanvasObjectAnnotation(
    val id: String,
    val kind: CanvasObjectKind,
    val rect: NormalizedRect,
    val points: List<NormalizedPoint> = emptyList(),
    val colorHex: String = "#0284C7",
    val fillColorHex: String? = null,
    val strokeWidthNorm: Float = 0.004f,
    val opacity: Float = 1.0f,
    val lineStyle: AnnotationLineStyle = AnnotationLineStyle.SOLID,
    val text: String = "",
    val label: String = "",
    val assetRef: String = "",
    val rotationDeg: Float = 0f,
    val zIndex: Int = 0,
    val metadata: Map<String, String> = emptyMap(),
    val createdAt: Long = System.currentTimeMillis()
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
    val createdAt: Long = System.currentTimeMillis(),
    val penFamily: InkPenFamily = InkPenFamily.BALLPOINT,
    val opacity: Float = 1.0f,
    val lineStyle: AnnotationLineStyle = AnnotationLineStyle.SOLID,
    val blendMode: AnnotationBlendMode = AnnotationBlendMode.NORMAL,
    val inputSource: StrokeInputSource = StrokeInputSource.UNKNOWN,
    val pressureSensitivityEnabled: Boolean = false,
    val straightLineEnabled: Boolean = false,
    val pressures: List<Float> = emptyList(),
    val timestampsMs: List<Long> = emptyList()
)

data class TextNoteAnnotation(
    val id: String,
    val position: NormalizedPoint,
    val text: String,
    val colorHex: String = "#FEF08A",
    val createdAt: Long = System.currentTimeMillis(),
    val anchorType: NoteAnchorType = NoteAnchorType.FLOATING,
    val anchorRect: NormalizedRect? = null,
    val topicTags: List<String> = emptyList(),
    val backlinks: List<String> = emptyList(),
    val audioCueIds: List<String> = emptyList(),
    val isMinimized: Boolean = false,
    val zIndex: Int = 0
)

data class ShapeBoxAnnotation(
    val id: String,
    val shape: ShapeKind = ShapeKind.RECT,
    val rect: NormalizedRect,
    val start: NormalizedPoint? = null,
    val end: NormalizedPoint? = null,
    val colorHex: String = "#0284C7",
    val strokeWidthNorm: Float = 0.004f,
    val createdAt: Long = System.currentTimeMillis(),
    val fillColorHex: String? = null,
    val opacity: Float = 1.0f,
    val lineStyle: AnnotationLineStyle = AnnotationLineStyle.SOLID,
    val points: List<NormalizedPoint> = emptyList()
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
    CUSTOM("CUSTOM", "Custom Limit", "Specify a custom per-file size limit between 10 MB and 2,048 MB.", 250L * 1024L * 1024L);

    companion object {
        const val MIN_CUSTOM_BYTES = 10L * 1024L * 1024L
        const val MAX_CUSTOM_BYTES = 2048L * 1024L * 1024L

        fun fromWire(raw: String?): ImportPolicyPreset =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

// [DEPRECATED 2026-12-13] Reason: Monthly Budget removed from schema/UI/logic; ImportQuotaState retains per-file ImportPolicyPreset and customPerFileLimitBytes only. Restore if: monthly quota tracking returns.
data class ImportQuotaState(
    val policyPreset: ImportPolicyPreset = ImportPolicyPreset.STANDARD,
    val customPerFileLimitBytes: Long = ImportPolicyPreset.CUSTOM.defaultLimitBytes
) {
    val effectivePerFileLimitBytes: Long
        get() = when (policyPreset) {
            ImportPolicyPreset.CUSTOM -> customPerFileLimitBytes.coerceIn(
                ImportPolicyPreset.MIN_CUSTOM_BYTES,
                ImportPolicyPreset.MAX_CUSTOM_BYTES
            )
            else -> policyPreset.defaultLimitBytes
        }
}

enum class LimitExceededReason {
    PER_FILE_CAP,
    // [DEPRECATED 2026-12-13] Reason: MONTHLY_BUDGET_LOCKED retired with Monthly Budget removal.
    INSUFFICIENT_STORAGE
}

data class LimitExceededDetails(
    val fileName: String,
    val fileSizeBytes: Long,
    val configuredCapBytes: Long,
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
    val customOutline: List<DocumentOutlineNode> = emptyList(),
    /** Chunk 4D-1: draws a margin guide only; never changes the file or annotation coordinates. */
    val cropMarginPreview: Boolean = false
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

    fun rotateNormRect(r: NormalizedRect, rotationDeg: Int): NormalizedRect {
        if (normalizeRotationDegrees(rotationDeg) == 0) return r
        val p1 = rotateNormPoint(NormalizedPoint(r.x, r.y), rotationDeg)
        val p2 = rotateNormPoint(NormalizedPoint(r.x + r.width, r.y + r.height), rotationDeg)
        val x1 = minOf(p1.x, p2.x)
        val y1 = minOf(p1.y, p2.y)
        val x2 = maxOf(p1.x, p2.x)
        val y2 = maxOf(p1.y, p2.y)
        return NormalizedRect(
            x = x1,
            y = y1,
            width = (x2 - x1).coerceAtLeast(0.002f),
            height = (y2 - y1).coerceAtLeast(0.002f)
        )
    }

    fun buildTwoPageSpreads(
        pageCount: Int,
        firstPageAlone: Boolean = true
    ): List<TwoPageSpreadPair> {
        if (pageCount <= 0) return emptyList()
        if (!firstPageAlone) {
            val list = mutableListOf<TwoPageSpreadPair>()
            var idx = 0
            while (idx < pageCount) {
                val right = if (idx + 1 < pageCount) idx + 1 else null
                list += TwoPageSpreadPair(leftPage = idx, rightPage = right)
                idx += 2
            }
            return list
        }
        val list = mutableListOf(TwoPageSpreadPair(leftPage = 0, rightPage = null))
        var idx = 1
        while (idx < pageCount) {
            val right = if (idx + 1 < pageCount) idx + 1 else null
            list += TwoPageSpreadPair(leftPage = idx, rightPage = right)
            idx += 2
        }
        return list
    }

    fun spreadIndexForPage(
        pageIndex: Int,
        pageCount: Int,
        firstPageAlone: Boolean = true
    ): Int {
        if (pageCount <= 0 || pageIndex <= 0) return 0
        val clamped = pageIndex.coerceIn(0, pageCount - 1)
        return if (firstPageAlone) ((clamped + 1) / 2) else (clamped / 2)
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
    val schemaVersion: Int = ANNOTATION_SCHEMA_VERSION,
    val highlights: List<HighlightAnnotation> = emptyList(),
    val inkStrokes: List<InkStrokeAnnotation> = emptyList(),
    val textNotes: List<TextNoteAnnotation> = emptyList(),
    val shapes: List<ShapeBoxAnnotation> = emptyList(),
    val textMarkups: List<TextMarkupAnnotation> = emptyList(),
    val canvasObjects: List<CanvasObjectAnnotation> = emptyList(),
    val unknownExtensions: Map<String, String> = emptyMap()
) {
    val isEmpty: Boolean
        get() = highlights.isEmpty() &&
            inkStrokes.isEmpty() &&
            textNotes.isEmpty() &&
            shapes.isEmpty() &&
            textMarkups.isEmpty() &&
            canvasObjects.isEmpty() &&
            unknownExtensions.isEmpty()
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
                customOutline = customOutline,
                cropMarginPreview = obj.optBoolean("cropMarginPreview", false)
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
            put("cropMarginPreview", prefs.cropMarginPreview)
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
        if (!x.isFinite() || !y.isFinite() || !w.isFinite() || !h.isFinite()) return null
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

    fun parsePageAnnotations(rawJson: String?): PageAnnotationsPayload =
        AnnotationSchemaMigrator.migrateJson(rawJson).payload

    fun encodePageAnnotations(payload: PageAnnotationsPayload): String =
        AnnotationSchemaMigrator.encodePayload(payload)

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
        @Suppress("DEPRECATION")
        put("floatingToolbarLeft", config.floatingToolbarLeft)
        put("floatingToolbarCollapsed", config.floatingToolbarCollapsed)
        put("autoHideImmersiveMs", config.autoHideImmersiveMs.coerceIn(1500L, 10000L))
        put("floatingToolbarOrientation", config.floatingToolbarOrientation.wireName)
        put("floatingToolbarXNorm", config.floatingToolbarXNorm.coerceIn(0f, 1f).toDouble())
        put("floatingToolbarYNorm", config.floatingToolbarYNorm.coerceIn(0f, 1f).toDouble())
        config.portraitLayout?.let { mem ->
            put("portraitLayout", JSONObject().apply {
                put("xNorm", mem.xNorm.coerceIn(0f, 1f).toDouble())
                put("yNorm", mem.yNorm.coerceIn(0f, 1f).toDouble())
                put("orientation", mem.orientation.wireName)
            })
        }
        config.landscapeLayout?.let { mem ->
            put("landscapeLayout", JSONObject().apply {
                put("xNorm", mem.xNorm.coerceIn(0f, 1f).toDouble())
                put("yNorm", mem.yNorm.coerceIn(0f, 1f).toDouble())
                put("orientation", mem.orientation.wireName)
            })
        }
        put("floatingCapsuleActiveTool", config.floatingCapsuleActiveTool.name)
        put("floatingCapsuleActivePresetId", config.floatingCapsuleActivePresetId)
        put("floatingCapsuleColorHex", config.floatingCapsuleColorHex)
        put("floatingCapsuleStrokeWidthNorm", config.floatingCapsuleStrokeWidthNorm.coerceIn(0.001f, 0.06f).toDouble())
        put("floatingCapsulePenPresets", JSONArray().apply {
            config.floatingCapsulePenPresets.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("family", p.family.wireName)
                    put("label", p.label)
                    put("colorHex", p.colorHex)
                    put("strokeWidthNorm", p.strokeWidthNorm.coerceIn(0.001f, 0.06f).toDouble())
                    put("opacity", p.opacity.coerceIn(0.1f, 1f).toDouble())
                    put("straightLineEnabled", p.straightLineEnabled)
                    put("lineStyle", p.lineStyle.wireName)
                })
            }
        })
        put("eraserConfig", JSONObject().apply {
            put("strokeWidthNorm", config.eraserConfig.strokeWidthNorm.coerceIn(0.004f, 0.09f).toDouble())
            put("mode", config.eraserConfig.mode.wireName)
            put("erasePen", config.eraserConfig.erasePen)
            put("eraseHighlighter", config.eraserConfig.eraseHighlighter)
            put("eraseMaskingPen", config.eraserConfig.eraseMaskingPen)
            put("eraseShape", config.eraserConfig.eraseShape)
            put("autoDeselect", config.eraserConfig.autoDeselect)
        })
        put("shapeConfig", JSONObject().apply {
            put("shapeKind", config.shapeConfig.shapeKind.wireName)
            put("strokeWidthNorm", config.shapeConfig.strokeWidthNorm.coerceIn(0.001f, 0.06f).toDouble())
            put("opacity", config.shapeConfig.opacity.coerceIn(0.05f, 1f).toDouble())
            put("lineStyle", config.shapeConfig.lineStyle.wireName)
            put("strokeColorHex", config.shapeConfig.strokeColorHex)
            config.shapeConfig.fillColorHex?.let { put("fillColorHex", it) }
            put("colorPresets", JSONArray().apply {
                config.shapeConfig.colorPresets.forEach { cp ->
                    put(JSONObject().apply {
                        put("strokeColorHex", cp.strokeColorHex)
                        cp.fillColorHex?.let { put("fillColorHex", it) }
                    })
                }
            })
        })
        put("glowPenConfig", JSONObject().apply {
            put("durationPreset", config.glowPenConfig.durationPreset.wireName)
            put("fadeMs", config.glowPenConfig.effectiveFadeMs)
            put("colorHex", config.glowPenConfig.colorHex)
            put("strokeWidthNorm", config.glowPenConfig.strokeWidthNorm.coerceIn(0.002f, 0.04f).toDouble())
        })
        put("recentColors", JSONArray(config.recentColors.take(24)))
        put("activeStickerRef", config.activeStickerRef)
        put("floatingToolbarLightTheme", config.floatingToolbarLightTheme)
        put("penGestureMode", config.penGestureMode)
        put("scrollingDirectionVertical", config.scrollingDirectionVertical)
        put("firstPageAlone", config.firstPageAlone)
        put("onePageFlipping", config.onePageFlipping)
        put("referenceLinkEnabled", config.referenceLinkEnabled)
        put("annotationMarkerEnabled", config.annotationMarkerEnabled)
        put("finerPenThickness", config.finerPenThickness)
        put("straightAngleCorrection", config.straightAngleCorrection)
        put("maskingPenAnswerPopup", config.maskingPenAnswerPopup)
        put("captureWithAnnotations", config.captureWithAnnotations)
        put("oneFingerSwipeGesture", config.oneFingerSwipeGesture)
        put("oneFingerSwipePen", config.oneFingerSwipePen)
        put("eraserGestureInPenMode", config.eraserGestureInPenMode)
        put("touchAndHoldInPenMode", config.touchAndHoldInPenMode)
        put("showStatusBar", config.showStatusBar)
        put("showNavigationBar", config.showNavigationBar)
        put("keepScreenAwake", config.keepScreenAwake)
        put("disableBackButton", config.disableBackButton)
        put("useStylusPressure", config.useStylusPressure)
    }.toString()

    private fun parseOrientationMemory(obj: JSONObject?): FloatingCapsuleOrientationMemory? {
        if (obj == null) return null
        val x = obj.optDouble("xNorm", Double.NaN).toFloat()
        val y = obj.optDouble("yNorm", Double.NaN).toFloat()
        if (!x.isFinite() || !y.isFinite()) return null
        return FloatingCapsuleOrientationMemory(
            xNorm = x.coerceIn(0f, 1f),
            yNorm = y.coerceIn(0f, 1f),
            orientation = FloatingToolbarOrientation.fromWire(obj.optString("orientation"))
        )
    }

    private fun parsePenPresets(arr: JSONArray?): List<PenPresetItem> {
        if (arr == null || arr.length() == 0) return DEFAULT_PEN_PRESETS
        val parsed = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                if (id.isEmpty()) continue
                val family = PenFamily.fromWire(obj.optString("family"))
                val widthRaw = obj.optDouble("strokeWidthNorm", 0.004).toFloat()
                val opacityRaw = obj.optDouble("opacity", 1.0).toFloat()
                add(
                    PenPresetItem(
                        id = id,
                        family = family,
                        label = obj.optString("label", family.shortCode).trim().ifEmpty { family.shortCode },
                        colorHex = obj.optString("colorHex", "#0F766E").trim().ifEmpty { "#0F766E" },
                        strokeWidthNorm = if (widthRaw.isFinite()) upgradeOldDefaultWidth(id, widthRaw.coerceIn(0.001f, 0.06f)) else 0.004f,
                        opacity = if (opacityRaw.isFinite()) opacityRaw.coerceIn(0.1f, 1f) else 1f,
                        straightLineEnabled = obj.optBoolean("straightLineEnabled", family == PenFamily.HIGHLIGHTER_STRAIGHT),
                        lineStyle = AnnotationLineStyle.fromWire(obj.optString("lineStyle"))
                    )
                )
            }
        }
        return parsed.ifEmpty { DEFAULT_PEN_PRESETS }
    }

    private fun parseEraserConfig(obj: JSONObject?): EraserSettingsConfig {
        if (obj == null) return EraserSettingsConfig()
        val sw = obj.optDouble("strokeWidthNorm", 0.022).toFloat()
        return EraserSettingsConfig(
            strokeWidthNorm = if (sw.isFinite()) sw.coerceIn(0.004f, 0.09f) else 0.022f,
            mode = EraserMode.fromWire(obj.optString("mode")),
            erasePen = obj.optBoolean("erasePen", true),
            eraseHighlighter = obj.optBoolean("eraseHighlighter", true),
            eraseMaskingPen = obj.optBoolean("eraseMaskingPen", true),
            eraseShape = obj.optBoolean("eraseShape", true),
            autoDeselect = obj.optBoolean("autoDeselect", false)
        )
    }

    private fun parseShapeConfig(obj: JSONObject?): ShapeSettingsConfig {
        if (obj == null) return ShapeSettingsConfig()
        val sw = obj.optDouble("strokeWidthNorm", 0.0032).toFloat()
        val op = obj.optDouble("opacity", 1.0).toFloat()
        val presetsArr = obj.optJSONArray("colorPresets")
        val presets = buildList {
            if (presetsArr != null) {
                for (i in 0 until presetsArr.length()) {
                    val p = presetsArr.optJSONObject(i) ?: continue
                    val stroke = p.optString("strokeColorHex", "").trim().ifEmpty { "#000000" }
                    val fill = p.optString("fillColorHex", "").trim().ifEmpty { null }
                    add(ShapeColorPresetPair(stroke, fill))
                }
            }
        }.ifEmpty { DEFAULT_SHAPE_COLOR_PRESETS }
        val rawFill = obj.optString("fillColorHex", "").trim().ifEmpty { null }
        return ShapeSettingsConfig(
            shapeKind = ShapeKind.fromWire(obj.optString("shapeKind").ifBlank { ShapeKind.AUTO.wireName }),
            strokeWidthNorm = if (sw.isFinite()) sw.coerceIn(0.001f, 0.06f) else 0.0032f,
            opacity = if (op.isFinite()) op.coerceIn(0.05f, 1f) else 1f,
            lineStyle = AnnotationLineStyle.fromWire(obj.optString("lineStyle")),
            strokeColorHex = obj.optString("strokeColorHex", "#000000").trim().ifEmpty { "#000000" },
            fillColorHex = rawFill,
            colorPresets = presets
        )
    }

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
            }
            val legacyLeft = obj.optBoolean("floatingToolbarLeft", false)
            val hasExplicitX = obj.has("floatingToolbarXNorm")
            val rawX = obj.optDouble("floatingToolbarXNorm", if (legacyLeft) 0.04 else 0.94).toFloat()
            val rawY = obj.optDouble("floatingToolbarYNorm", 0.45).toFloat()
            val xNorm = if (rawX.isFinite()) rawX.coerceIn(0f, 1f) else if (legacyLeft) 0.04f else 0.94f
            val yNorm = if (rawY.isFinite()) rawY.coerceIn(0f, 1f) else 0.45f
            val presets = parsePenPresets(obj.optJSONArray("floatingCapsulePenPresets"))
            val rawActivePresetId = obj.optString("floatingCapsuleActivePresetId", presets.first().id)
            val activePresetId = if (presets.any { it.id == rawActivePresetId }) rawActivePresetId else presets.first().id
            val rawToolName = obj.optString("floatingCapsuleActiveTool", StudioTool.PAN_ZOOM.name)
            val activeTool = StudioTool.entries.firstOrNull { it.name.equals(rawToolName, ignoreCase = true) }
                ?: StudioTool.PAN_ZOOM
            val rawStroke = obj.optDouble("floatingCapsuleStrokeWidthNorm", 0.004).toFloat()
            val recentArr = obj.optJSONArray("recentColors")
            val recentColors = buildList {
                if (recentArr != null) {
                    for (i in 0 until recentArr.length()) {
                        val hex = recentArr.optString(i, "").trim()
                        if (hex.startsWith("#") && hex !in this) add(hex)
                    }
                }
            }.ifEmpty { DEFAULT_RECENT_COLORS }
            BottomQuickActionConfig(
                visible = obj.optBoolean("visible", true),
                compactOnPhone = obj.optBoolean("compactOnPhone", true),
                actions = migrateLegacyQuickActions(parsedActions),
                floatingToolbarLeft = legacyLeft,
                floatingToolbarCollapsed = obj.optBoolean("floatingToolbarCollapsed", false),
                autoHideImmersiveMs = obj.optLong("autoHideImmersiveMs", 3500L).coerceIn(1500L, 10000L),
                floatingToolbarOrientation = FloatingToolbarOrientation.fromWire(obj.optString("floatingToolbarOrientation")),
                floatingToolbarXNorm = if (hasExplicitX) xNorm else if (legacyLeft) 0.04f else 0.94f,
                floatingToolbarYNorm = yNorm,
                portraitLayout = parseOrientationMemory(obj.optJSONObject("portraitLayout")),
                landscapeLayout = parseOrientationMemory(obj.optJSONObject("landscapeLayout")),
                floatingCapsuleActiveTool = activeTool,
                floatingCapsuleActivePresetId = activePresetId,
                floatingCapsuleColorHex = obj.optString("floatingCapsuleColorHex", "#FACC15").ifBlank { "#FACC15" },
                floatingCapsuleStrokeWidthNorm = if (rawStroke.isFinite()) rawStroke.coerceIn(0.001f, 0.06f) else 0.004f,
                floatingCapsulePenPresets = presets,
                eraserConfig = parseEraserConfig(obj.optJSONObject("eraserConfig")),
                shapeConfig = parseShapeConfig(obj.optJSONObject("shapeConfig")),
                glowPenConfig = parseGlowPenConfig(obj.optJSONObject("glowPenConfig")),
                recentColors = recentColors,
                activeStickerRef = obj.optString("activeStickerRef", "STAR").trim().ifEmpty { "STAR" },
                floatingToolbarLightTheme = obj.optBoolean("floatingToolbarLightTheme", false),
                penGestureMode = if (obj.has("penGestureMode")) {
                    obj.optBoolean("penGestureMode", false)
                } else {
                    activeTool == StudioTool.PAN_ZOOM
                },
                scrollingDirectionVertical = obj.optBoolean("scrollingDirectionVertical", true),
                firstPageAlone = obj.optBoolean("firstPageAlone", true),
                onePageFlipping = obj.optBoolean("onePageFlipping", false),
                referenceLinkEnabled = obj.optBoolean("referenceLinkEnabled", true),
                annotationMarkerEnabled = obj.optBoolean("annotationMarkerEnabled", true),
                finerPenThickness = obj.optBoolean("finerPenThickness", false),
                straightAngleCorrection = obj.optBoolean("straightAngleCorrection", true),
                maskingPenAnswerPopup = obj.optBoolean("maskingPenAnswerPopup", true),
                captureWithAnnotations = obj.optBoolean("captureWithAnnotations", true),
                oneFingerSwipeGesture = obj.optBoolean("oneFingerSwipeGesture", true),
                oneFingerSwipePen = obj.optBoolean("oneFingerSwipePen", false),
                eraserGestureInPenMode = obj.optBoolean("eraserGestureInPenMode", false),
                touchAndHoldInPenMode = obj.optBoolean("touchAndHoldInPenMode", true),
                showStatusBar = obj.optBoolean("showStatusBar", false),
                showNavigationBar = obj.optBoolean("showNavigationBar", true),
                keepScreenAwake = obj.optBoolean("keepScreenAwake", true),
                disableBackButton = obj.optBoolean("disableBackButton", false),
                useStylusPressure = obj.optBoolean("useStylusPressure", true)
            )
        }.getOrDefault(BottomQuickActionConfig())
    }

    private fun parseGlowPenConfig(obj: JSONObject?): GlowPenSettingsConfig {
        if (obj == null) return GlowPenSettingsConfig()
        val preset = GlowPenDurationPreset.fromWire(obj.optString("durationPreset"))
        val rawFade = obj.optLong("fadeMs", preset.durationMs)
        val rawSw = obj.optDouble("strokeWidthNorm", 0.0065).toFloat()
        return GlowPenSettingsConfig(
            durationPreset = preset,
            fadeMs = rawFade.coerceIn(800L, 6000L),
            colorHex = obj.optString("colorHex", "#FF2D55").trim().ifEmpty { "#FF2D55" },
            strokeWidthNorm = if (rawSw.isFinite()) rawSw.coerceIn(0.002f, 0.04f) else 0.0065f
        )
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

enum class FloatingToolbarOrientation(val wireName: String, val label: String) {
    VERTICAL("VERTICAL", "Vertical"),
    HORIZONTAL("HORIZONTAL", "Horizontal");

    fun toggled(): FloatingToolbarOrientation =
        if (this == VERTICAL) HORIZONTAL else VERTICAL

    companion object {
        fun fromWire(raw: String?): FloatingToolbarOrientation =
            if (raw.equals("HORIZONTAL", ignoreCase = true)) HORIZONTAL else VERTICAL
    }
}

enum class PenFamily(val wireName: String, val label: String, val shortCode: String) {
    BALLPOINT("BALLPOINT", "Ballpoint Pen", "0.5"),
    FOUNTAIN("FOUNTAIN", "Fountain Pen", "1.5"),
    HIGHLIGHTER_STRAIGHT("HIGHLIGHTER_STRAIGHT", "Straight Highlighter", "4.2"),
    HIGHLIGHTER_ROUND("HIGHLIGHTER_ROUND", "Round Highlighter", "3.6"),
    MASK_TAPE("MASK_TAPE", "Mask Tape", "M");

    fun mappedStudioTool(): StudioTool = when (this) {
        BALLPOINT, FOUNTAIN -> StudioTool.INK
        HIGHLIGHTER_STRAIGHT, HIGHLIGHTER_ROUND -> StudioTool.HIGHLIGHT
        MASK_TAPE -> StudioTool.MASK_TAPE
    }

    // Both highlighter families paint freehand strokes whose width follows the preset thickness.
    // [DEPRECATED 2026-12-13] Reason: HIGHLIGHTER_STRAIGHT mapped to HighlightKind.BOX (rectangle drag) and ignored thickness. Restore if: rectangle highlight mode returns to the slanted highlighter. Legacy BOX highlights still render and export.
    fun mappedHighlightKind(): HighlightKind = HighlightKind.FREEHAND

    fun mappedInkPenFamily(): InkPenFamily = when (this) {
        BALLPOINT -> InkPenFamily.BALLPOINT
        FOUNTAIN -> InkPenFamily.FOUNTAIN
        HIGHLIGHTER_STRAIGHT -> InkPenFamily.HIGHLIGHTER
        HIGHLIGHTER_ROUND -> InkPenFamily.ROUND_MARKER
        MASK_TAPE -> InkPenFamily.MASK_TAPE
    }

    companion object {
        fun fromWire(raw: String?): PenFamily =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: BALLPOINT
    }
}

data class PenPresetItem(
    val id: String,
    val family: PenFamily,
    val label: String,
    val colorHex: String,
    val strokeWidthNorm: Float,
    val opacity: Float = 1.0f,
    val straightLineEnabled: Boolean = false,
    val lineStyle: AnnotationLineStyle = AnnotationLineStyle.SOLID
)

enum class EraserMode(val wireName: String, val label: String) {
    STROKE("STROKE", "Stroke eraser"),
    PARTIAL("PARTIAL", "Partial eraser");

    companion object {
        fun fromWire(raw: String?): EraserMode =
            if (raw.equals("PARTIAL", ignoreCase = true)) PARTIAL else STROKE
    }
}

data class EraserSettingsConfig(
    val strokeWidthNorm: Float = 0.022f,
    val mode: EraserMode = EraserMode.STROKE,
    val erasePen: Boolean = true,
    val eraseHighlighter: Boolean = true,
    val eraseMaskingPen: Boolean = true,
    val eraseShape: Boolean = true,
    val autoDeselect: Boolean = false
)

data class ShapeColorPresetPair(
    val strokeColorHex: String,
    val fillColorHex: String? = null
)

val DEFAULT_SHAPE_COLOR_PRESETS: List<ShapeColorPresetPair> = listOf(
    ShapeColorPresetPair("#000000", null),
    ShapeColorPresetPair("#0000FF", null),
    ShapeColorPresetPair("#FF0000", null),
    ShapeColorPresetPair("#FFFF00", null)
)

data class ShapeSettingsConfig(
    val shapeKind: ShapeKind = ShapeKind.AUTO,
    val strokeWidthNorm: Float = 0.0032f,
    val opacity: Float = 1.0f,
    val lineStyle: AnnotationLineStyle = AnnotationLineStyle.SOLID,
    val strokeColorHex: String = "#000000",
    val fillColorHex: String? = null,
    val colorPresets: List<ShapeColorPresetPair> = DEFAULT_SHAPE_COLOR_PRESETS
)

const val GLOW_PEN_FADE_MS = 2500L
const val GLOW_PEN_HOLD_FRACTION = 0.34f

enum class GlowPenDurationPreset(val wireName: String, val label: String, val durationMs: Long) {
    SHORT("SHORT", "Short (1.5s)", 1500L),
    STANDARD("STANDARD", "Standard (2.5s)", GLOW_PEN_FADE_MS),
    LONG("LONG", "Long (4.0s)", 4000L);

    companion object {
        fun fromWire(raw: String?): GlowPenDurationPreset =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

data class GlowPenSettingsConfig(
    val durationPreset: GlowPenDurationPreset = GlowPenDurationPreset.STANDARD,
    val fadeMs: Long = GLOW_PEN_FADE_MS,
    val colorHex: String = "#FF2D55",
    val strokeWidthNorm: Float = 0.0065f
) {
    val effectiveFadeMs: Long
        get() = fadeMs.coerceIn(800L, 6000L)
}

val DEFAULT_BASIC_COLOR_PAGES: List<List<String>> = listOf(
    listOf(
        "#FF0000", "#FF6B00", "#FFB800", "#38E51A",
        "#00E58B", "#00D8FF", "#0088FF", "#6C3BFF",
        "#C800FF", "#7B7F87", "#FFFFFF", "#000000"
    ),
    listOf(
        "#DC2626", "#EA580C", "#D97706", "#16A34A",
        "#0F766E", "#0284C7", "#2563EB", "#7C3AED",
        "#DB2777", "#64748B", "#FEF08A", "#1E293B"
    )
)

val DEFAULT_RECENT_COLORS: List<String> = listOf(
    "#000000", "#00C8FF", "#FFE600", "#FF0000",
    "#FFFFFF", "#10E5A5", "#A88BFA", "#FF3D9A",
    "#14D8FF", "#00E1FF", "#FFE100", "#0084FF",
    "#E5C400"
)

/** Saved presets still at a former factory width move to the new default; custom widths are kept. */
private fun upgradeOldDefaultWidth(id: String, width: Float): Float {
    // Former factory widths per preset id (oldest first). 2026-12-18 defaults were thinned for PDF text annotation.
    val formerDefaults: List<Float> = when (id) {
        "pen_ballpoint" -> listOf(0.0028f, 0.00125f)
        "pen_fountain" -> listOf(0.0045f, 0.00625f)
        "pen_highlighter_straight" -> listOf(0.022f, 0.0042f)
        "pen_highlighter_round" -> listOf(0.018f, 0.030f, 0.016f)
        "pen_mask_tape" -> listOf(0.012f, 0.0125f)
        else -> return width
    }
    if (formerDefaults.none { kotlin.math.abs(width - it) <= 0.000001f }) return width
    return DEFAULT_PEN_PRESETS.first { it.id == id }.strokeWidthNorm
}

/**
 * Factory pen widths tuned for annotating PDF text (width = fraction of page width; badge px = norm x 400 for
 * pens, x 1000 for highlighters, x 1200 for tape). [DEPRECATED 2026-12-18] Previous defaults: ballpoint 0.00125,
 * fountain 0.00625, straight highlighter 0.0042, round highlighter 0.016, mask tape 0.0125. Restore if: thicker
 * factory strokes are requested again.
 */
val DEFAULT_PEN_PRESETS: List<PenPresetItem> = listOf(
    PenPresetItem(
        id = "pen_ballpoint",
        family = PenFamily.BALLPOINT,
        label = "0.4",
        colorHex = "#1E293B",
        strokeWidthNorm = 0.0010f,
        opacity = 1.0f,
        straightLineEnabled = false
    ),
    PenPresetItem(
        id = "pen_fountain",
        family = PenFamily.FOUNTAIN,
        label = "1.2",
        colorHex = "#0F766E",
        strokeWidthNorm = 0.0030f,
        opacity = 1.0f,
        straightLineEnabled = false
    ),
    PenPresetItem(
        id = "pen_highlighter_straight",
        family = PenFamily.HIGHLIGHTER_STRAIGHT,
        label = "3.5",
        colorHex = "#FACC15",
        strokeWidthNorm = 0.0035f,
        opacity = 0.36f,
        straightLineEnabled = true
    ),
    PenPresetItem(
        id = "pen_highlighter_round",
        family = PenFamily.HIGHLIGHTER_ROUND,
        label = "4",
        colorHex = "#2563EB",
        strokeWidthNorm = 0.0040f,
        opacity = 0.34f,
        straightLineEnabled = false
    ),
    PenPresetItem(
        id = "pen_mask_tape",
        family = PenFamily.MASK_TAPE,
        label = "12",
        colorHex = "#0F172A",
        strokeWidthNorm = 0.0100f,
        opacity = 0.96f,
        straightLineEnabled = false
    )
)

data class FloatingCapsuleOrientationMemory(
    val xNorm: Float,
    val yNorm: Float,
    val orientation: FloatingToolbarOrientation
)

data class ClampedFloatingCapsulePx(
    val leftPx: Float,
    val topPx: Float,
    val xNorm: Float,
    val yNorm: Float
)

data class EdgeSmartPopoverPlacement(
    val openOnLeadingSide: Boolean,
    val alignCrossEnd: Boolean
)

// [DEPRECATED 2026-12-13] Reason: Replaced 20f capsule corner radius with Flexcil 11f filleted rectangle + 0f zero-gap edge docking. Restore if: pill radius is desired.
// [DEPRECATED 2026-12-15] Reason: Expanded cross-axis and cell size from 42x30dp to 44x44dp so 28dp vector pen icons + 6dp slide fit cleanly inside >=44dp accessible hit targets (Chunk 4C-5 Part A). Restore if: compact 42x30dp capsule geometry is required.
// const val LEGACY_FLOATING_TOOLBAR_CROSS_AXIS_DP = 42f
// const val LEGACY_FLOATING_TOOLBAR_FIXED_CELL_DP = 30f
// [DEPRECATED 2026-12-17] Reason: 44x44dp capsule was far taller/wider than the Flexcil reference (cell pitch ~28-30dp, width ~38-40dp). Compact geometry restored per owner request. Restore if: 44dp accessible cells are required again.
// const val CHUNK_4C5_FLOATING_TOOLBAR_CROSS_AXIS_DP = 44f
// const val CHUNK_4C5_FLOATING_TOOLBAR_FIXED_CELL_DP = 44f
const val FLOATING_TOOLBAR_CROSS_AXIS_DP = 40f
const val FLOATING_TOOLBAR_CORNER_RADIUS_DP = 11f
const val FLOATING_TOOLBAR_FIXED_CELL_DP = 30f

enum class FloatingToolbarEdge {
    TOP,
    BOTTOM,
    LEFT,
    RIGHT
}

data class DockableEdgeFlags(
    val top: Boolean,
    val bottom: Boolean,
    val left: Boolean,
    val right: Boolean
)

data class SnappedFloatingCapsuleResult(
    val leftPx: Float,
    val topPx: Float,
    val xNorm: Float,
    val yNorm: Float,
    val orientation: FloatingToolbarOrientation,
    val snappedEdge: FloatingToolbarEdge
)

fun resolveFloatingToolbarMaxDp(stageMainAxisDp: Float): Float {
    val safeStage = if (stageMainAxisDp.isFinite()) stageMainAxisDp.coerceAtLeast(180f) else 640f
    return minOf(safeStage - 8f, safeStage * 0.84f).coerceAtLeast(180f)
}

fun resolveFloatingToolbarPenRegionMaxDp(stageMainAxisDp: Float): Float {
    val safeStage = if (stageMainAxisDp.isFinite()) stageMainAxisDp.coerceAtLeast(180f) else 640f
    return (safeStage * 0.34f).coerceIn(132f, 268f)
}

fun clampFloatingCapsulePx(
    xNorm: Float,
    yNorm: Float,
    stageWidthPx: Float,
    stageHeightPx: Float,
    capsuleWidthPx: Float,
    capsuleHeightPx: Float,
    marginPx: Float = 0f,
    maxBottomVisibleHeightPx: Float? = null
): ClampedFloatingCapsulePx {
    val safeStageW = if (stageWidthPx.isFinite()) stageWidthPx.coerceAtLeast(120f) else 360f
    val safeStageH = if (stageHeightPx.isFinite()) stageHeightPx.coerceAtLeast(120f) else 640f
    val safeMargin = marginPx.coerceAtLeast(0f)
    val safeCapW = capsuleWidthPx.coerceIn(24f, (safeStageW - safeMargin * 2f).coerceAtLeast(24f))
    val safeCapH = capsuleHeightPx.coerceIn(24f, (safeStageH - safeMargin * 2f).coerceAtLeast(24f))
    val verticalClampExtentPx = if (maxBottomVisibleHeightPx != null && maxBottomVisibleHeightPx.isFinite()) {
        maxBottomVisibleHeightPx.coerceIn(24f, safeCapH)
    } else {
        safeCapH
    }
    val minX = safeMargin
    val maxX = (safeStageW - safeCapW - safeMargin).coerceAtLeast(minX)
    val minY = safeMargin
    val maxY = (safeStageH - verticalClampExtentPx - safeMargin).coerceAtLeast(minY)
    val cleanX = (if (xNorm.isFinite()) xNorm else 0.94f).coerceIn(0f, 1f)
    val cleanY = (if (yNorm.isFinite()) yNorm else 0.45f).coerceIn(0f, 1f)
    val left = (minX + cleanX * (maxX - minX)).coerceIn(minX, maxX)
    val top = (minY + cleanY * (maxY - minY)).coerceIn(minY, maxY)
    val resolvedXNorm = if (maxX > minX) ((left - minX) / (maxX - minX)).coerceIn(0f, 1f) else 0f
    val resolvedYNorm = if (maxY > minY) ((top - minY) / (maxY - minY)).coerceIn(0f, 1f) else 0f
    return ClampedFloatingCapsulePx(left, top, resolvedXNorm, resolvedYNorm)
}

/**
 * Re-derives normalized XY so the capsule's leading edge (top-left, where the Pen/Gesture
 * pencil sits) stays at [anchorLeftPx]/[anchorTopPx] after the capsule is re-measured.
 */
fun reanchorFloatingCapsuleNorm(
    anchorLeftPx: Float,
    anchorTopPx: Float,
    stageWidthPx: Float,
    stageHeightPx: Float,
    capsuleWidthPx: Float,
    capsuleHeightPx: Float,
    marginPx: Float = 0f,
    maxBottomVisibleHeightPx: Float? = null
): Pair<Float, Float> {
    val safeStageW = if (stageWidthPx.isFinite()) stageWidthPx.coerceAtLeast(120f) else 360f
    val safeStageH = if (stageHeightPx.isFinite()) stageHeightPx.coerceAtLeast(120f) else 640f
    val safeMargin = marginPx.coerceAtLeast(0f)
    val safeCapW = capsuleWidthPx.coerceIn(24f, (safeStageW - safeMargin * 2f).coerceAtLeast(24f))
    val safeCapH = capsuleHeightPx.coerceIn(24f, (safeStageH - safeMargin * 2f).coerceAtLeast(24f))
    val verticalClampExtentPx = if (maxBottomVisibleHeightPx != null && maxBottomVisibleHeightPx.isFinite()) {
        maxBottomVisibleHeightPx.coerceIn(24f, safeCapH)
    } else {
        safeCapH
    }
    val minX = safeMargin
    val maxX = (safeStageW - safeCapW - safeMargin).coerceAtLeast(minX)
    val minY = safeMargin
    val maxY = (safeStageH - verticalClampExtentPx - safeMargin).coerceAtLeast(minY)
    val x = if (maxX > minX) ((anchorLeftPx - minX) / (maxX - minX)).coerceIn(0f, 1f) else 0f
    val y = if (maxY > minY) ((anchorTopPx - minY) / (maxY - minY)).coerceIn(0f, 1f) else 0f
    return x to y
}

fun snapFloatingCapsuleNearestEdge(
    leftPx: Float,
    topPx: Float,
    stageWidthPx: Float,
    stageHeightPx: Float,
    capsuleWidthPx: Float,
    capsuleHeightPx: Float,
    verticalSizePx: Pair<Float, Float>,
    horizontalSizePx: Pair<Float, Float>,
    currentOrientation: FloatingToolbarOrientation
): SnappedFloatingCapsuleResult {
    val safeW = if (stageWidthPx.isFinite()) stageWidthPx.coerceAtLeast(120f) else 360f
    val safeH = if (stageHeightPx.isFinite()) stageHeightPx.coerceAtLeast(120f) else 640f
    val curW = capsuleWidthPx.coerceIn(24f, safeW)
    val curH = capsuleHeightPx.coerceIn(24f, safeH)
    val dLeft = leftPx.coerceAtLeast(0f)
    val dRight = (safeW - (leftPx + curW)).coerceAtLeast(0f)
    val dTop = topPx.coerceAtLeast(0f)
    val dBottom = (safeH - (topPx + curH)).coerceAtLeast(0f)
    val nearestEdge = listOf(
        FloatingToolbarEdge.LEFT to dLeft,
        FloatingToolbarEdge.RIGHT to dRight,
        FloatingToolbarEdge.TOP to dTop,
        FloatingToolbarEdge.BOTTOM to dBottom
    ).minBy { it.second }.first
    val nextOrientation = when (nearestEdge) {
        FloatingToolbarEdge.LEFT, FloatingToolbarEdge.RIGHT -> FloatingToolbarOrientation.VERTICAL
        FloatingToolbarEdge.TOP, FloatingToolbarEdge.BOTTOM -> FloatingToolbarOrientation.HORIZONTAL
    }
    val targetW = (if (nextOrientation == FloatingToolbarOrientation.VERTICAL) verticalSizePx.first else horizontalSizePx.first)
        .coerceIn(24f, safeW)
    val targetH = (if (nextOrientation == FloatingToolbarOrientation.VERTICAL) verticalSizePx.second else horizontalSizePx.second)
        .coerceIn(24f, safeH)
    val maxX = (safeW - targetW).coerceAtLeast(0f)
    val maxY = (safeH - targetH).coerceAtLeast(0f)
    val targetLeft = when (nearestEdge) {
        FloatingToolbarEdge.LEFT -> 0f
        FloatingToolbarEdge.RIGHT -> maxX
        FloatingToolbarEdge.TOP, FloatingToolbarEdge.BOTTOM ->
            if (currentOrientation == nextOrientation) leftPx.coerceIn(0f, maxX)
            else (leftPx + curW * 0.5f - targetW * 0.5f).coerceIn(0f, maxX)
    }
    val targetTop = when (nearestEdge) {
        FloatingToolbarEdge.TOP -> 0f
        FloatingToolbarEdge.BOTTOM -> maxY
        FloatingToolbarEdge.LEFT, FloatingToolbarEdge.RIGHT ->
            if (currentOrientation == nextOrientation) topPx.coerceIn(0f, maxY)
            else (topPx + curH * 0.5f - targetH * 0.5f).coerceIn(0f, maxY)
    }
    val xNorm = if (maxX > 0f) (targetLeft / maxX).coerceIn(0f, 1f) else 0f
    val yNorm = if (maxY > 0f) (targetTop / maxY).coerceIn(0f, 1f) else 0f
    return SnappedFloatingCapsuleResult(
        leftPx = targetLeft,
        topPx = targetTop,
        xNorm = xNorm,
        yNorm = yNorm,
        orientation = nextOrientation,
        snappedEdge = nearestEdge
    )
}

/**
 * Returns which outward dockable directional yellow triangles should appear around the Pen/Gesture toggle while dragging:
 * Any edge currently touched (within [edgeThresholdPx]) is suppressed; all remaining dockable edges show flags.
 */
fun resolveDockableEdgeFlags(
    leftPx: Float,
    topPx: Float,
    capsuleWidthPx: Float,
    capsuleHeightPx: Float,
    stageWidthPx: Float,
    stageHeightPx: Float,
    edgeThresholdPx: Float = 20f
): DockableEdgeFlags {
    val safeW = stageWidthPx.coerceAtLeast(120f)
    val safeH = stageHeightPx.coerceAtLeast(120f)
    val atLeft = leftPx <= edgeThresholdPx
    val atRight = (safeW - (leftPx + capsuleWidthPx)) <= edgeThresholdPx
    val atTop = topPx <= edgeThresholdPx
    val atBottom = (safeH - (topPx + capsuleHeightPx)) <= edgeThresholdPx
    return DockableEdgeFlags(
        top = !atTop,
        bottom = !atBottom,
        left = !atLeft,
        right = !atRight
    )
}

fun resolveEdgeSmartPopoverPlacement(
    capsuleLeftPx: Float,
    capsuleTopPx: Float,
    capsuleWidthPx: Float,
    capsuleHeightPx: Float,
    stageWidthPx: Float,
    stageHeightPx: Float,
    orientation: FloatingToolbarOrientation
): EdgeSmartPopoverPlacement {
    val centerX = capsuleLeftPx + capsuleWidthPx * 0.5f
    val centerY = capsuleTopPx + capsuleHeightPx * 0.5f
    return if (orientation == FloatingToolbarOrientation.VERTICAL) {
        val spaceLeft = capsuleLeftPx
        val spaceRight = (stageWidthPx - (capsuleLeftPx + capsuleWidthPx)).coerceAtLeast(0f)
        EdgeSmartPopoverPlacement(
            openOnLeadingSide = spaceLeft >= spaceRight,
            alignCrossEnd = centerY > stageHeightPx * 0.55f
        )
    } else {
        val spaceTop = capsuleTopPx
        val spaceBottom = (stageHeightPx - (capsuleTopPx + capsuleHeightPx)).coerceAtLeast(0f)
        EdgeSmartPopoverPlacement(
            openOnLeadingSide = spaceTop >= spaceBottom,
            alignCrossEnd = centerX > stageWidthPx * 0.55f
        )
    }
}

data class BottomQuickActionConfig(
    val visible: Boolean = true,
    val compactOnPhone: Boolean = true,
    val actions: List<QuickActionId> = DEFAULT_ACTIONS,
    @Deprecated("Replaced by free 2D XY floatingToolbarXNorm/YNorm in Chunk 4C; kept for backward JSON migration.")
    val floatingToolbarLeft: Boolean = false,
    val floatingToolbarCollapsed: Boolean = false,
    val autoHideImmersiveMs: Long = 3500L,
    val floatingToolbarOrientation: FloatingToolbarOrientation = FloatingToolbarOrientation.VERTICAL,
    val floatingToolbarXNorm: Float = 0.94f,
    val floatingToolbarYNorm: Float = 0.45f,
    val portraitLayout: FloatingCapsuleOrientationMemory? = null,
    val landscapeLayout: FloatingCapsuleOrientationMemory? = null,
    val floatingCapsuleActiveTool: StudioTool = StudioTool.PAN_ZOOM,
    val floatingCapsuleActivePresetId: String = "pen_ballpoint",
    val floatingCapsuleColorHex: String = "#FACC15",
    val floatingCapsuleStrokeWidthNorm: Float = 0.0010f,
    val floatingCapsulePenPresets: List<PenPresetItem> = DEFAULT_PEN_PRESETS,
    val eraserConfig: EraserSettingsConfig = EraserSettingsConfig(),
    val shapeConfig: ShapeSettingsConfig = ShapeSettingsConfig(),
    val glowPenConfig: GlowPenSettingsConfig = GlowPenSettingsConfig(),
    val recentColors: List<String> = DEFAULT_RECENT_COLORS,
    val activeStickerRef: String = "STAR",
    val floatingToolbarLightTheme: Boolean = false,
    val penGestureMode: Boolean = false,
    // Flexcil View Setting preferences (Android + Web)
    val scrollingDirectionVertical: Boolean = true,
    val firstPageAlone: Boolean = true,
    val onePageFlipping: Boolean = false,
    val referenceLinkEnabled: Boolean = true,
    val annotationMarkerEnabled: Boolean = true,
    val finerPenThickness: Boolean = false,
    val straightAngleCorrection: Boolean = true,
    val maskingPenAnswerPopup: Boolean = true,
    val captureWithAnnotations: Boolean = true,
    val oneFingerSwipeGesture: Boolean = true,
    val oneFingerSwipePen: Boolean = false,
    val eraserGestureInPenMode: Boolean = false,
    val touchAndHoldInPenMode: Boolean = true,
    val showStatusBar: Boolean = false,
    val showNavigationBar: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val disableBackButton: Boolean = false,
    val useStylusPressure: Boolean = true
) {
    fun resolveCapsuleLayout(isLandscape: Boolean): FloatingCapsuleOrientationMemory {
        val oriented = if (isLandscape) landscapeLayout else portraitLayout
        return oriented ?: FloatingCapsuleOrientationMemory(
            xNorm = floatingToolbarXNorm.coerceIn(0f, 1f),
            yNorm = floatingToolbarYNorm.coerceIn(0f, 1f),
            orientation = floatingToolbarOrientation
        )
    }

    fun withUpdatedCapsuleLayout(
        xNorm: Float,
        yNorm: Float,
        orientation: FloatingToolbarOrientation,
        isLandscape: Boolean
    ): BottomQuickActionConfig {
        val cleanMem = FloatingCapsuleOrientationMemory(
            xNorm = xNorm.coerceIn(0f, 1f),
            yNorm = yNorm.coerceIn(0f, 1f),
            orientation = orientation
        )
        return copy(
            floatingToolbarOrientation = orientation,
            floatingToolbarXNorm = cleanMem.xNorm,
            floatingToolbarYNorm = cleanMem.yNorm,
            portraitLayout = if (isLandscape) portraitLayout else cleanMem,
            landscapeLayout = if (isLandscape) cleanMem else landscapeLayout
        )
    }

    fun nudgeCapsule(dxNorm: Float, dyNorm: Float, isLandscape: Boolean): BottomQuickActionConfig {
        val cur = resolveCapsuleLayout(isLandscape)
        return withUpdatedCapsuleLayout(
            xNorm = (cur.xNorm + dxNorm).coerceIn(0f, 1f),
            yNorm = (cur.yNorm + dyNorm).coerceIn(0f, 1f),
            orientation = cur.orientation,
            isLandscape = isLandscape
        )
    }

    companion object {
        // [DEPRECATED 2026-12-11] Reason: Chunk 4B-2b Flexcil slim bottom bar uses strictly 4 icon-only actions (Pages, Inspector, Export/Share, More). Restore if: 5-item bottom bar defaults are needed.
        val LEGACY_FIVE_DEFAULT_ACTIONS = listOf(
            QuickActionId.PAGE_NAV,
            QuickActionId.NOTES_INSPECTOR,
            QuickActionId.EXPORT_PRINT,
            QuickActionId.BOOKMARKS_OUTLINE,
            QuickActionId.RECALL_COVER
        )
        val DEFAULT_ACTIONS = listOf(
            QuickActionId.PAGE_NAV,
            QuickActionId.NOTES_INSPECTOR,
            QuickActionId.EXPORT_PRINT,
            QuickActionId.MORE
        )
    }
}

fun migrateLegacyQuickActions(parsedActions: List<QuickActionId>): List<QuickActionId> =
    if (parsedActions.isEmpty() || parsedActions == BottomQuickActionConfig.LEGACY_FIVE_DEFAULT_ACTIONS) {
        BottomQuickActionConfig.DEFAULT_ACTIONS
    } else {
        parsedActions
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

/**
 * Chunk 4B-2b 3-step Reading Mode click cycle:
 * 1) STANDARD (Tab Bar + Annotation Capsule visible)
 * 2) FULL_SCREEN (Tab Bar hidden, Annotation Capsule visible)
 * 3) CLEAN_VIEW (Tab Bar & Tools hidden, drawn annotations remain visible & read-only)
 */
enum class ReaderModeCycleStage(val label: String) {
    STANDARD("Standard"),
    FULL_SCREEN("Full-Screen"),
    CLEAN_VIEW("Clean View")
}

data class ReaderModeCycleStep(
    val stage: ReaderModeCycleStage,
    val tabBarHidden: Boolean,
    val interactionMode: PdfAnnotationInteractionMode
)

fun resolveReaderModeCycleStage(
    tabBarHidden: Boolean,
    interactionMode: PdfAnnotationInteractionMode
): ReaderModeCycleStage = when (interactionMode) {
    PdfAnnotationInteractionMode.READING_ONLY_LOCKED -> ReaderModeCycleStage.CLEAN_VIEW
    PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS ->
        if (tabBarHidden) ReaderModeCycleStage.CLEAN_VIEW else ReaderModeCycleStage.STANDARD
    PdfAnnotationInteractionMode.READING_ANNOTATION ->
        if (tabBarHidden) ReaderModeCycleStage.FULL_SCREEN else ReaderModeCycleStage.STANDARD
}

fun nextReaderModeCycleStep(
    tabBarHidden: Boolean,
    interactionMode: PdfAnnotationInteractionMode
): ReaderModeCycleStep {
    if (interactionMode == PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS) {
        return ReaderModeCycleStep(
            stage = ReaderModeCycleStage.STANDARD,
            tabBarHidden = false,
            interactionMode = PdfAnnotationInteractionMode.READING_ANNOTATION
        )
    }
    return when (resolveReaderModeCycleStage(tabBarHidden, interactionMode)) {
        ReaderModeCycleStage.STANDARD -> ReaderModeCycleStep(
            stage = ReaderModeCycleStage.FULL_SCREEN,
            tabBarHidden = true,
            interactionMode = PdfAnnotationInteractionMode.READING_ANNOTATION
        )
        ReaderModeCycleStage.FULL_SCREEN -> ReaderModeCycleStep(
            stage = ReaderModeCycleStage.CLEAN_VIEW,
            tabBarHidden = true,
            interactionMode = PdfAnnotationInteractionMode.READING_ONLY_LOCKED
        )
        ReaderModeCycleStage.CLEAN_VIEW -> ReaderModeCycleStep(
            stage = ReaderModeCycleStage.STANDARD,
            tabBarHidden = false,
            interactionMode = PdfAnnotationInteractionMode.READING_ANNOTATION
        )
    }
}

fun toggleHideDrawnAnnotations(
    currentMode: PdfAnnotationInteractionMode,
    restoreMode: PdfAnnotationInteractionMode = PdfAnnotationInteractionMode.READING_ANNOTATION
): PdfAnnotationInteractionMode =
    if (currentMode == PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS) {
        if (restoreMode == PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS) {
            PdfAnnotationInteractionMode.READING_ANNOTATION
        } else {
            restoreMode
        }
    } else {
        PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS
    }

fun stripDocumentExtension(rawTitle: String): String {
    val trimmed = rawTitle.trim()
    if (trimmed.isEmpty()) return trimmed
    val dotIdx = trimmed.lastIndexOf('.')
    if (dotIdx <= 0) return trimmed
    val ext = trimmed.substring(dotIdx + 1).lowercase(java.util.Locale.ROOT)
    return if (ext in setOf("pdf", "png", "jpg", "jpeg", "webp", "bmp", "tif", "tiff", "md", "markdown", "txt", "epub")) {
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



