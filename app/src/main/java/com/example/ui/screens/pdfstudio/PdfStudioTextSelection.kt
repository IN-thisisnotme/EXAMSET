package com.example.ui.screens.pdfstudio

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StudyDocumentEntity
import com.example.model.MaskTapeBox
import com.example.model.NormalizedPoint
import com.example.model.NormalizedQuad
import com.example.model.NormalizedRect
import com.example.model.TextMarkupAnnotation
import com.example.model.TextMarkupKind
import com.example.util.AppPrivateDocumentStore
import com.example.util.PdfBoxTextSelector
import com.example.util.StudyDocumentRenderer
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
internal fun rememberSelectablePdfFile(document: StudyDocumentEntity): File? {
    val context = LocalContext.current
    return remember(document.id, document.storageRef) {
        if (document.mimeType == "application/pdf") {
            AppPrivateDocumentStore.resolvePrivateFile(context, document.storageRef)
        } else null
    }
}

internal class PdfTextSelectionState {
    var text by mutableStateOf("")
    var rects by mutableStateOf<List<NormalizedRect>>(emptyList())
    fun clear() {
        text = ""
        rects = emptyList()
    }
}

@Composable
internal fun rememberPdfTextSelection(documentKey: String, rotationDeg: Int): PdfTextSelectionState =
    remember(documentKey, rotationDeg) { PdfTextSelectionState() }

/** Long-press, then drag, to select. Android 15+ uses the system reader; older versions use PdfBox. */
@Composable
internal fun Modifier.pdfTextSelection(
    state: PdfTextSelectionState,
    file: File?,
    pageNumber: Int,
    toCanonical: (NormalizedPoint) -> NormalizedPoint
): Modifier {
    val scope = rememberCoroutineScope()
    val currentToCanonical by rememberUpdatedState(toCanonical)
    if (file == null) {
        SideEffect { state.clear() }
        return this
    }
    val context = LocalContext.current.applicationContext
    return pointerInput(state, file, pageNumber) {
        var start = Offset.Zero
        var end = Offset.Zero
        var job: Job? = null
        fun point(o: Offset) = currentToCanonical(
            NormalizedPoint(
                (o.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                (o.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        )
        fun select() {
            val a = point(start)
            val b = point(end)
            job?.cancel()
            job = scope.launch {
                try {
                    val hit = if (Build.VERSION.SDK_INT >= 35) {
                        StudyDocumentRenderer.selectPageText(file, pageNumber, a.x, a.y, b.x, b.y)
                    } else {
                        PdfBoxTextSelector.select(context, file, pageNumber, a, b)
                    }
                    state.text = hit?.first.orEmpty()
                    state.rects = hit?.second.orEmpty()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    state.clear() // Encrypted or unreadable page: nothing to select.
                }
            }
        }
        detectDragGesturesAfterLongPress(
            onDragStart = {
                state.clear()
                start = it
                end = it
                select()
            },
            onDrag = { change, _ ->
                change.consume()
                end = change.position
                select()
            }
        )
    }
}

/** Toolbar colours. A button, the mark it makes and its side tag all use the same value. */
internal const val TEXT_BLACK = "#000000"
internal const val TEXT_YELLOW = "#FEEF88"
internal const val TEXT_BLUE = "#C3EEFF"
internal const val TEXT_PINK = "#F5BDBC"
internal const val TEXT_TAPE_RED = "#E01F20"
internal const val TEXT_TAPE_EDGE = "#870F10"

/** Rounded block with a torn (zigzag) right end. */
internal val TornTapeShape = GenericShape { size, _ ->
    val r = minOf(size.height * 0.18f, size.width * 0.2f)
    val tooth = minOf(size.height * 0.16f, size.width * 0.2f)
    moveTo(r, 0f)
    lineTo(size.width, 0f)
    for (i in 1..6) lineTo(if (i % 2 == 1) size.width - tooth else size.width, size.height * i / 6f)
    lineTo(r, size.height)
    quadraticBezierTo(0f, size.height, 0f, size.height - r)
    lineTo(0f, r)
    quadraticBezierTo(0f, 0f, r, 0f)
    close()
}

/** Actions that need the reader screen; set by it. */
internal object PdfTextActions {
    var outline: (String, Int) -> Unit = { _, _ -> }
    var bookmark: (String, Int) -> Unit = { _, _ -> }
    var search: (String) -> Unit = {}
    var lastUnderline by mutableStateOf(TEXT_YELLOW)
    var lastHighlight by mutableStateOf(TEXT_YELLOW)
}

private fun hexColor(hex: String) = Color(android.graphics.Color.parseColor(hex))

@Composable
private fun LetterButton(label: String, underline: String? = null, fill: String? = null, torn: Boolean = false, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(48.dp).clickable(onClick = onClick).semantics { contentDescription = label }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = if (fill != null) {
                Modifier.background(hexColor(fill), if (torn) TornTapeShape else RoundedCornerShape(6.dp)).padding(horizontal = 8.dp)
            } else Modifier
        ) {
            Text("T", color = if (fill != null) Color(0xFF333333) else Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (underline != null) Box(Modifier.size(22.dp, 2.dp).background(hexColor(underline)))
        }
    }
}

@Composable
internal fun PdfTextSelectionLayer(
    state: PdfTextSelectionState,
    stageSize: IntSize,
    page: Int,
    toDisplay: (NormalizedRect) -> NormalizedRect,
    onMarkup: (TextMarkupAnnotation) -> Unit,
    onTape: (List<MaskTapeBox>) -> Unit
) {
    if (state.rects.isEmpty()) return
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val shown = state.rects.map(toDisplay)

    Canvas(Modifier.fillMaxSize()) {
        shown.forEach {
            drawRect(
                color = Color(0x552563EB),
                topLeft = Offset(it.x * size.width, it.y * size.height),
                size = Size(it.width * size.width, it.height * size.height)
            )
        }
    }

    fun apply(kind: TextMarkupKind, colorHex: String) {
        if (kind == TextMarkupKind.UNDERLINE) PdfTextActions.lastUnderline = colorHex
        else PdfTextActions.lastHighlight = colorHex
        onMarkup(
            TextMarkupAnnotation(
                id = "markup_" + UUID.randomUUID(),
                kind = kind,
                colorHex = colorHex,
                opacity = 1f,
                text = state.text.take(2000),
                quads = state.rects.map { r ->
                    NormalizedQuad(
                        NormalizedPoint(r.x, r.y),
                        NormalizedPoint(r.x + r.width, r.y),
                        NormalizedPoint(r.x + r.width, r.y + r.height),
                        NormalizedPoint(r.x, r.y + r.height)
                    )
                }
            )
        )
        state.clear()
    }

    fun translate() {
        val intent = Intent(Intent.ACTION_PROCESS_TEXT)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_PROCESS_TEXT, state.text)
            .putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
        runCatching { context.startActivity(Intent.createChooser(intent, "Translate with")) }
    }

    @Composable
    fun icon(image: ImageVector, label: String, run: () -> Unit) {
        IconButton(onClick = run) { Icon(image, contentDescription = label, tint = Color.White) }
    }

    var popupSize by remember { mutableStateOf(IntSize.Zero) }
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .onSizeChanged { popupSize = it }
            .offset {
                val top = shown.minOf { it.y } * stageSize.height
                val bottom = shown.maxOf { it.y + it.height } * stageSize.height
                val y = if (top >= popupSize.height) top - popupSize.height else bottom
                val x = (shown.first().x * stageSize.width)
                    .coerceIn(0f, (stageSize.width - popupSize.width).coerceAtLeast(0).toFloat())
                IntOffset(x.roundToInt(), y.roundToInt())
            }
    ) {
        Surface(color = Color(0xFF262626), shape = RoundedCornerShape(10.dp), shadowElevation = 6.dp) {
            Row {
                LetterButton("Black underline", underline = TEXT_BLACK) { apply(TextMarkupKind.UNDERLINE, TEXT_BLACK) }
                LetterButton("Yellow underline", underline = TEXT_YELLOW) { apply(TextMarkupKind.UNDERLINE, TEXT_YELLOW) }
                LetterButton("Yellow highlight", fill = TEXT_YELLOW) { apply(TextMarkupKind.HIGHLIGHT, TEXT_YELLOW) }
                LetterButton("Blue highlight", fill = TEXT_BLUE) { apply(TextMarkupKind.HIGHLIGHT, TEXT_BLUE) }
                LetterButton("Mask tape", fill = TEXT_PINK, torn = true) {
                    val group = "texttape_" + UUID.randomUUID() + "_"
                    onTape(state.rects.map { MaskTapeBox(id = group + UUID.randomUUID(), rect = it, colorHex = TEXT_TAPE_RED) })
                    state.clear()
                }
            }
        }
        Surface(color = Color(0xFF262626), shape = RoundedCornerShape(10.dp), shadowElevation = 6.dp) {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                LetterButton("Last underline", underline = PdfTextActions.lastUnderline) {
                    apply(TextMarkupKind.UNDERLINE, PdfTextActions.lastUnderline)
                }
                LetterButton("Last highlight", fill = PdfTextActions.lastHighlight) {
                    apply(TextMarkupKind.HIGHLIGHT, PdfTextActions.lastHighlight)
                }
                icon(Icons.Default.ContentCopy, "Copy") {
                    clipboard.setText(AnnotatedString(state.text))
                    state.clear()
                }
                icon(Icons.Default.Translate, "Translate") { translate() }
                icon(Icons.Default.PlaylistAdd, "Add to outline") {
                    PdfTextActions.outline(state.text.take(80), page)
                    state.clear()
                }
                icon(Icons.Default.BookmarkAdd, "Add bookmark") {
                    PdfTextActions.bookmark(state.text.take(80), page)
                    state.clear()
                }
                icon(Icons.Default.Search, "Search") {
                    PdfTextActions.search(state.text.take(100))
                    state.clear()
                }
            }
        }
    }
}

/** Small "T" beside each marked passage; tap it to remove that markup. */
@Composable
internal fun PdfMarkupTags(
    markups: List<TextMarkupAnnotation>,
    stageSize: IntSize,
    toDisplay: (NormalizedRect) -> NormalizedRect,
    onDelete: (String) -> Unit
) {
    markups.forEach { markup ->
        val first = markup.quads.firstOrNull() ?: return@forEach
        val rect = toDisplay(
            NormalizedRect(first.p1.x, first.p1.y, first.p3.x - first.p1.x, first.p3.y - first.p1.y)
        )
        var open by remember(markup.id) { mutableStateOf(false) }
        val width = with(LocalDensity.current) { 22.dp.toPx() }
        Box(
            Modifier.offset {
                IntOffset(
                    (rect.x * stageSize.width - width * 1.3f).coerceAtLeast(0f).roundToInt(),
                    (rect.y * stageSize.height).roundToInt()
                )
            }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(22.dp)
                    .background(
                        if (markup.kind == TextMarkupKind.UNDERLINE) Color.Transparent else hexColor(markup.colorHex),
                        RoundedCornerShape(4.dp)
                    )
                    .clickable { open = true }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("T", fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF555555))
                    if (markup.kind == TextMarkupKind.UNDERLINE) {
                        Box(Modifier.size(16.dp, 2.dp).background(hexColor(markup.colorHex)))
                    }
                }
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(text = { Text("Delete") }, onClick = {
                    open = false
                    onDelete(markup.id)
                })
            }
        }
    }
}

/** Pink "T" beside each text mask (one per selection); tap it to remove the mask. */
@Composable
internal fun PdfTapeTags(
    masks: List<MaskTapeBox>,
    stageSize: IntSize,
    toDisplay: (NormalizedRect) -> NormalizedRect,
    onDelete: (Set<String>) -> Unit
) {
    // New ids are texttape_<selection>_<line>; older ids have one part and stay separate.
    masks.filter { it.id.startsWith("texttape_") }
        .groupBy { if (it.id.count { c -> c == '_' } > 1) it.id.substringBeforeLast('_') else it.id }
        .forEach { (group, boxes) ->
            val rect = toDisplay(boxes.first().rect)
            var open by remember(group) { mutableStateOf(false) }
            val width = with(LocalDensity.current) { 22.dp.toPx() }
            Box(
                Modifier.offset {
                    IntOffset(
                        (rect.x * stageSize.width - width * 1.3f).coerceAtLeast(0f).roundToInt(),
                        (rect.y * stageSize.height).roundToInt()
                    )
                }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .background(hexColor(TEXT_PINK), RoundedCornerShape(4.dp))
                        .clickable { open = true }
                ) { Text("T", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF555555)) }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    DropdownMenuItem(text = { Text("Delete") }, onClick = {
                        open = false
                        onDelete(boxes.map { it.id }.toSet())
                    })
                }
            }
        }
}
