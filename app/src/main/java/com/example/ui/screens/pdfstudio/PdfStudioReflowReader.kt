package com.example.ui.screens.pdfstudio

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.util.EpubPdfImport
import com.example.util.EpubTextExtractor
import com.example.util.MarkdownPdfConverter
import com.example.util.MarkdownPdfConverter.Style
import com.example.util.ReflowMarks
import com.example.util.ReflowSources
import com.example.util.ReflowTables
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private class ReflowContent(
    val blocks: List<MarkdownPdfConverter.Block>,
    val book: EpubTextExtractor.Book? = null
)

private fun loadReflow(context: Context, source: File): ReflowContent =
    if (source.extension == "epub") {
        val book = source.inputStream().use { EpubTextExtractor.Book(it, context.cacheDir) }
        ReflowContent(book.chapters.flatMap { MarkdownPdfConverter.parse(it.markdown) }, book)
    } else {
        ReflowContent(MarkdownPdfConverter.parse(source.readText()))
    }

/**
 * Reflowing text view with adjustable size and colours.
 * Chunk 4D-2: Markdown/text sources can be edited here, tables render as grids and the view keeps
 * its own bookmarks. Page highlights and ink stay on the PDF pages. EPUB stays read-only.
 */
@Composable
internal fun PdfStudioReflowReader(documentId: String, title: String, source: File, onClose: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("pdf_reflow", Context.MODE_PRIVATE) }
    var fontSize by remember { mutableFloatStateOf(prefs.getFloat("size", 17f)) }
    var theme by remember { mutableIntStateOf(prefs.getInt("theme", 0)) }
    var serif by remember { mutableStateOf(prefs.getBoolean("serif", false)) }
    // Light, Sepia, Dark, High contrast
    val (background, ink) = listOf(
        Color.White to Color(0xFF1C1C1E),
        Color(0xFFF4ECD8) to Color(0xFF433422),
        Color(0xFF14161A) to Color(0xFFE6E8EC),
        Color.Black to Color.White
    )[theme.coerceIn(0, 3)]

    var reloadKey by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf(false) }
    val canEdit = source.extension != "epub"
    val result by produceState<Result<ReflowContent>?>(null, source, reloadKey) {
        value = withContext(Dispatchers.IO) { runCatching { loadReflow(context, source) } }
    }
    val content = result?.getOrNull()
    DisposableEffect(content) { onDispose { content?.book?.close() } }
    var marks by remember(documentId) { mutableStateOf(ReflowMarks.load(context, documentId)) }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize().testTag("pdf_reflow_reader"), color = background, contentColor = ink) {
            Column(Modifier.safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth()) {
                    TextButton(onClick = onClose) { Text("Close") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        fontSize = (fontSize - 2f).coerceAtLeast(10f)
                        prefs.edit().putFloat("size", fontSize).apply()
                    }) { Text("A−") }
                    TextButton(onClick = {
                        fontSize = (fontSize + 2f).coerceAtMost(48f)
                        prefs.edit().putFloat("size", fontSize).apply()
                    }) { Text("A+") }
                    TextButton(onClick = {
                        serif = !serif
                        prefs.edit().putBoolean("serif", serif).apply()
                    }) { Text(if (serif) "Sans" else "Serif") }
                    TextButton(onClick = {
                        theme = (theme + 1) % 4
                        prefs.edit().putInt("theme", theme).apply()
                    }) { Text("Theme") }
                }
                Text(title, Modifier.padding(horizontal = 20.dp), fontWeight = FontWeight.Bold, maxLines = 1)
                if (content == null) {
                    Text(
                        if (result == null) "Loading…" else "This file could not be opened.",
                        Modifier.padding(20.dp)
                    )
                } else {
                    val listState = rememberLazyListState(prefs.getInt("pos_$documentId", 0))
                    DisposableEffect(listState) {
                        onDispose { prefs.edit().putInt("pos_$documentId", listState.firstVisibleItemIndex).apply() }
                    }
                    val items = remember(content) { ReflowTables.group(content.blocks) }
                    // Chapter jump: one entry per top-level or second-level heading.
                    val headings = remember(content) {
                        content.blocks.withIndex().filter {
                            it.value.style == Style.H1 || it.value.style == Style.H2
                        }
                    }
                    val blockTexts = remember(content) { content.blocks.map { it.text } }
                    var contentsOpen by remember { mutableStateOf(false) }
                    var marksOpen by remember { mutableStateOf(false) }
                    val scope = rememberCoroutineScope()
                    Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        if (headings.isNotEmpty()) {
                            Box {
                                TextButton(
                                    onClick = { contentsOpen = true },
                                    modifier = Modifier.testTag("pdf_reflow_contents")
                                ) { Text("Contents ▾") }
                                DropdownMenu(expanded = contentsOpen, onDismissRequest = { contentsOpen = false }) {
                                    headings.forEach { heading ->
                                        DropdownMenuItem(
                                            text = { Text(heading.value.text, maxLines = 2) },
                                            onClick = {
                                                contentsOpen = false
                                                scope.launch {
                                                    listState.scrollToItem(ReflowTables.itemIndexForBlock(items, heading.index))
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        // Bookmark the block at the top of the screen (tap again to remove).
                        TextButton(
                            onClick = {
                                val item = items.getOrNull(listState.firstVisibleItemIndex) ?: return@TextButton
                                val text = blockTexts.getOrNull(item.startIndex).orEmpty()
                                val snippet = ReflowMarks.snippetOf(text).ifBlank { "Image" }
                                marks = ReflowMarks.toggle(marks, ReflowMarks.Mark(item.startIndex, snippet))
                                ReflowMarks.save(context, documentId, marks)
                            },
                            modifier = Modifier.testTag("pdf_reflow_mark")
                        ) { Text("Mark") }
                        if (marks.isNotEmpty()) {
                            Box {
                                TextButton(
                                    onClick = { marksOpen = true },
                                    modifier = Modifier.testTag("pdf_reflow_marks")
                                ) { Text("Marks (${marks.size}) ▾") }
                                DropdownMenu(expanded = marksOpen, onDismissRequest = { marksOpen = false }) {
                                    marks.forEach { mark ->
                                        val target = ReflowMarks.resolve(blockTexts, mark)
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    mark.snippet + if (target == null) "  (text removed)" else "",
                                                    maxLines = 2
                                                )
                                            },
                                            onClick = {
                                                marksOpen = false
                                                if (target != null) {
                                                    scope.launch {
                                                        listState.scrollToItem(ReflowTables.itemIndexForBlock(items, target))
                                                    }
                                                } else {
                                                    marks = marks - mark
                                                    ReflowMarks.save(context, documentId, marks)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (canEdit) {
                            TextButton(
                                onClick = { editing = true },
                                modifier = Modifier.testTag("pdf_reflow_edit")
                            ) { Text("Edit") }
                        }
                    }
                    SelectionContainer {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(items) { _, item ->
                                if (item is ReflowTables.Table) {
                                    ReflowTableView(item, fontSize, serif, ink)
                                    return@itemsIndexed
                                }
                                val block = (item as ReflowTables.Single).block
                                if (block.style == Style.IMAGE) {
                                    ReflowImage(content.book, block.text)
                                } else {
                                    val scale = when (block.style) {
                                        Style.H1 -> 1.6f
                                        Style.H2 -> 1.35f
                                        Style.H3 -> 1.15f
                                        Style.CODE -> 0.85f
                                        else -> 1f
                                    }
                                    Text(
                                        block.text,
                                        fontSize = (fontSize * scale).sp,
                                        lineHeight = (fontSize * scale * 1.45f).sp,
                                        fontWeight = if (scale > 1f) FontWeight.Bold else FontWeight.Normal,
                                        fontFamily = when {
                                            block.style == Style.CODE -> FontFamily.Monospace
                                            serif -> FontFamily.Serif
                                            else -> FontFamily.SansSerif
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (editing) {
        ReflowEditorDialog(documentId, source, background, ink) { saved ->
            editing = false
            if (saved) reloadKey++
        }
    }
}

@Composable
private fun ReflowTableView(table: ReflowTables.Table, fontSize: Float, serif: Boolean, ink: Color) {
    val scroll = rememberScrollState()
    val family = if (serif) FontFamily.Serif else FontFamily.SansSerif
    Column(Modifier.horizontalScroll(scroll).testTag("pdf_reflow_table")) {
        (listOf(table.header) + table.rows).forEachIndexed { rowIndex, cells ->
            Row(
                Modifier.background(
                    when {
                        rowIndex == 0 -> ink.copy(alpha = 0.14f)
                        rowIndex % 2 == 0 -> ink.copy(alpha = 0.05f)
                        else -> Color.Transparent
                    }
                )
            ) {
                cells.forEach { cell ->
                    Text(
                        cell,
                        modifier = Modifier.width(132.dp).padding(horizontal = 8.dp, vertical = 6.dp),
                        fontSize = (fontSize * 0.9f).sp,
                        fontWeight = if (rowIndex == 0) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = family
                    )
                }
            }
        }
    }
}

/**
 * Full-screen text editor for the Markdown/text source. Saving rewrites only the reflow source;
 * the fixed PDF pages (and the annotations on them) are left exactly as they were.
 */
@Composable
private fun ReflowEditorDialog(
    documentId: String,
    source: File,
    background: Color,
    ink: Color,
    onDone: (saved: Boolean) -> Unit
) {
    val context = LocalContext.current
    val loaded by produceState<String?>(null, source) {
        value = withContext(Dispatchers.IO) { runCatching { source.readText() }.getOrDefault("") }
    }
    var text by remember(loaded) { mutableStateOf(loaded.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Dialog(onDismissRequest = { if (!saving) onDone(false) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize().testTag("pdf_reflow_editor"), color = background, contentColor = ink) {
            Column(Modifier.safeDrawingPadding().imePadding()) {
                Row(Modifier.fillMaxWidth()) {
                    TextButton(onClick = { onDone(false) }, enabled = !saving) { Text("Cancel") }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        enabled = !saving && loaded != null,
                        onClick = {
                            saving = true
                            failed = false
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { ReflowSources.writeText(context, documentId, text) }
                                saving = false
                                if (ok) onDone(true) else failed = true
                            }
                        },
                        modifier = Modifier.testTag("pdf_reflow_editor_save")
                    ) { Text("Save") }
                }
                Text(
                    "Edits change this text view only. Highlights and ink on the PDF pages stay where they are.",
                    Modifier.padding(horizontal = 20.dp),
                    fontSize = 12.sp
                )
                if (failed) {
                    Text("Could not save. The file is unchanged.", Modifier.padding(horizontal = 20.dp, vertical = 4.dp), color = Color(0xFFDC2626), fontSize = 12.sp)
                }
                if (loaded == null) {
                    Text("Loading…", Modifier.padding(20.dp))
                } else {
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = ink,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        cursorBrush = SolidColor(ink),
                        modifier = Modifier.fillMaxSize().padding(20.dp).testTag("pdf_reflow_editor_field")
                    )
                }
            }
        }
    }
}

/** List-view entry point; renders nothing for documents without a reflowable source. */
@Composable
internal fun PdfStudioReflowButton(documentId: String, title: String, tint: Color) {
    val context = LocalContext.current
    val source = remember(documentId) { ReflowSources.find(context, documentId) } ?: return
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }, modifier = Modifier.testTag("pdf_doc_reflow_$documentId")) {
        Text("Aa", color = tint)
    }
    if (open) PdfStudioReflowReader(documentId, title, source) { open = false }
}

@Composable
private fun ReflowImage(book: EpubTextExtractor.Book?, path: String) {
    val bitmap by produceState<Bitmap?>(null, book, path) {
        value = withContext(Dispatchers.IO) {
            runCatching { book?.bytes(path)?.let(EpubPdfImport::decode) }.getOrNull()
        }
    }
    bitmap?.let {
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
