package com.example.ui.screens.pdfstudio

import kotlin.math.abs
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.rememberUpdatedState
import com.example.model.TextMarkupKind
import com.example.model.TextMarkupAnnotation
import com.example.model.PageAnnotationsPayload
import com.example.model.MaskTapeBox
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.automirrored.filled.ViewList
// [DEPRECATED 2026-12-16] Reason: Replaced Material AlertDialog and OutlinedTextField in PdfStudioNavigationDrawer with native iOS sheets/action sheets and filled input wells. Restore if: reverting drawer dialogs to M3.
// import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
// import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.ui.components.IosActionSheetDialog
import com.example.ui.components.IosActionSheetOption
import com.example.ui.components.IosBottomSheetDialog
import com.example.ui.components.IosSheetHeader
import com.example.ui.components.IosTextField
import com.example.ui.components.IosTintedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ReadingHistoryEntity
import com.example.data.StudyDocumentEntity
import com.example.model.CanvasObjectKind
import com.example.model.DocumentOutlineNode
import com.example.model.HierarchicalBookmarkModel
import com.example.model.PageBookmarkItem
import com.example.model.PdfLinkAction
import com.example.model.PdfLinkHitbox
import com.example.model.StudyDocSearchMatch
import com.example.ui.coordinators.PageAnnotationSnapshot
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.AppPrivateDocumentStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

private enum class PdfNavTab(
    val title: String,
    val contentDesc: String,
    val icon: ImageVector
) {
    SEARCH("Search", "Search", Icons.Default.Search),
    PAGES("Page Navigation", "Page Navigation", Icons.Default.GridView),
    OUTLINE("Outlines", "Outlines", Icons.AutoMirrored.Filled.FormatListBulleted),
    BOOKMARKS("Bookmarks", "Bookmarks", Icons.Default.BookmarkBorder),
    NOTES("Annotations", "Annotations", Icons.Default.Gesture)
}

private enum class AnnotationsFilterTab(val label: String) {
    ALL("All"),
    ANNOTATIONS("Annotations"),
    MASKINGS("Maskings"),
    LINKS("Links")
}

private sealed interface SidebarAnnotationEntry {
    val pageIndex: Int
    val key: String

    data class DrawingSummary(
        override val pageIndex: Int,
        override val key: String,
        val strokeCount: Int,
        /** Chunk 4G-3: ids of the strokes, highlights and shapes on the page (audio can be linked to these). */
        val drawingIds: Set<String> = emptySet()
    ) : SidebarAnnotationEntry

    data class TextEntry(
        override val pageIndex: Int,
        override val key: String,
        val snippet: String,
        /** Chunk 4G-3: topic tags of a sticky note; empty for text boxes. */
        val topicTags: List<String> = emptyList()
    ) : SidebarAnnotationEntry

    data class ImageEntry(
        override val pageIndex: Int,
        override val key: String,
        val title: String,
        val assetRef: String
    ) : SidebarAnnotationEntry

    data class MarkupEntry(
        override val pageIndex: Int,
        override val key: String,
        val markup: TextMarkupAnnotation
    ) : SidebarAnnotationEntry

    data class MaskingEntry(
        override val pageIndex: Int,
        override val key: String,
        val label: String,
        val boxes: List<MaskTapeBox>
    ) : SidebarAnnotationEntry

    data class LinkEntry(
        override val pageIndex: Int,
        override val key: String,
        val label: String,
        val targetPage: Int?,
        val externalUri: String?
    ) : SidebarAnnotationEntry
}

private val SidebarAnnotationEntry.typeLabel: String
    get() = when (this) {
        is SidebarAnnotationEntry.MarkupEntry -> markup.kind.name.lowercase().replaceFirstChar { it.uppercase() }
        is SidebarAnnotationEntry.MaskingEntry -> "Mask"
        is SidebarAnnotationEntry.TextEntry -> "Text"
        is SidebarAnnotationEntry.ImageEntry -> "Image"
        is SidebarAnnotationEntry.DrawingSummary -> "Drawing"
        is SidebarAnnotationEntry.LinkEntry -> "Link"
    }

private val SidebarAnnotationEntry.colorKey: String?
    get() = when (this) {
        is SidebarAnnotationEntry.MarkupEntry -> markup.colorHex.uppercase()
        is SidebarAnnotationEntry.MaskingEntry -> boxes.firstOrNull()?.colorHex?.uppercase()
        else -> null
    }

/** Ids removed by "Delete"; empty for entries that cannot be deleted from the list. */
private val SidebarAnnotationEntry.deletableIds: Set<String>
    get() = when (this) {
        is SidebarAnnotationEntry.MarkupEntry -> setOf(markup.id)
        is SidebarAnnotationEntry.MaskingEntry -> boxes.map { it.id }.toSet()
        is SidebarAnnotationEntry.TextEntry -> setOf(key.substringAfter('_'))
        is SidebarAnnotationEntry.ImageEntry -> setOf(key.substringAfter('_'))
        else -> emptySet()
    }

private val SidebarAnnotationEntry.copyableText: String
    get() = when (this) {
        is SidebarAnnotationEntry.MarkupEntry -> markup.text
        is SidebarAnnotationEntry.TextEntry -> snippet
        is SidebarAnnotationEntry.LinkEntry -> externalUri.orEmpty()
        else -> ""
    }

/** Chunk 4G-3: annotation ids that audio can be linked to; empty for entries the recorder never links. */
private val SidebarAnnotationEntry.audioCandidateIds: Set<String>
    get() = when (this) {
        is SidebarAnnotationEntry.DrawingSummary -> drawingIds
        is SidebarAnnotationEntry.TextEntry -> setOf(key.substringAfter('_'))
        else -> emptySet()
    }

private val SidebarAnnotationEntry.topics: List<String>
    get() = (this as? SidebarAnnotationEntry.TextEntry)?.topicTags.orEmpty()

/** Only sticky notes carry topic tags; text boxes and everything else return null. */
private val SidebarAnnotationEntry.editableNoteId: String?
    get() = (this as? SidebarAnnotationEntry.TextEntry)
        ?.takeIf { it.key.startsWith("note_") }
        ?.key?.substringAfter('_')

private data class TopicEdit(val page: Int, val noteId: String)

private const val AUDIO_ONLY_LABEL = "With audio"

private fun sidebarColor(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(FlexcilSidebarMuted)

private fun sidebarColorName(hex: String): String = when (hex.uppercase()) {
    TEXT_BLACK -> "Black"
    TEXT_YELLOW -> "Yellow"
    TEXT_BLUE -> "Blue"
    TEXT_TAPE_RED -> "Red"
    else -> hex
}

@Composable
private fun <T : Any> InspectorFilterChip(
    title: String,
    selected: T?,
    options: List<T>,
    label: (T) -> String,
    tag: String,
    modifier: Modifier = Modifier,
    onSelect: (T?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(FlexcilSidebarSurface)
                .clickable { open = true }
                .testTag(tag)
        ) {
            Text(
                text = (selected?.let(label) ?: title) + " ▾",
                fontSize = 12.5.sp,
                color = if (selected != null) FlexcilSidebarAmber else FlexcilSidebarMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("All") }, onClick = { open = false; onSelect(null) })
            options.forEach { option ->
                DropdownMenuItem(text = { Text(label(option)) }, onClick = { open = false; onSelect(option) })
            }
        }
    }
}

private val FlexcilSidebarBg = Color(0xFF141416)
private val FlexcilSidebarSurface = Color(0xFF1C1C1E)
private val FlexcilSidebarInputBg = Color(0xFF0A0A0C)
private val FlexcilSidebarBorder = Color(0xFF2C2C2E)
private val FlexcilSidebarAmber = Color(0xFFF5B731)
private val FlexcilSidebarPrimary = Color(0xFFF5F5F7)
private val FlexcilSidebarMuted = Color(0xFF8E8E93)
private val FlexcilSidebarDanger = Color(0xFFFF453A)

@Composable
internal fun PdfStudioNavDrawerContent(
    document: StudyDocumentEntity,
    currentPage: Int,
    embeddedOutlines: List<DocumentOutlineNode>,
    customOutlines: List<DocumentOutlineNode>,
    namedBookmarks: List<PageBookmarkItem>,
    hierarchicalBookmarks: List<HierarchicalBookmarkModel>,
    readingHistory: List<ReadingHistoryEntity>,
    annotationsByPage: Map<Int, PageAnnotationSnapshot>,
    loadThumbnail: suspend (StudyDocumentEntity, Int) -> Bitmap?,
    onJumpToPage: (Int) -> Unit,
    onAddCustomOutline: (title: String, pageNumber: Int, level: Int, parentId: String?) -> Unit,
    onRenameCustomOutline: (nodeId: String, newTitle: String) -> Unit,
    onDeleteCustomOutline: (nodeId: String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onRemoveBookmark: (Int) -> Unit,
    onCreateHierarchicalBookmark: (isFolder: Boolean, parentId: String?) -> Unit,
    onEditHierarchicalBookmark: (HierarchicalBookmarkModel) -> Unit,
    onDeleteHierarchicalBookmark: (bookmarkId: String, deleteChildren: Boolean) -> Unit,
    onExportBookmarksJson: () -> Unit,
    onExportBookmarksMarkdown: () -> Unit,
    onOpenBookmarkImport: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseDrawer: () -> Unit,
    requestedSectionKey: String? = null,
    onClearRequestedSection: () -> Unit = {},
    topContentInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
    sessionKey: String = document.id,
    pdfLinksByPage: Map<Int, List<PdfLinkHitbox>> = emptyMap(),
    onOpenExternalUri: (String) -> Unit = {},
    onClearAllAnnotations: () -> Unit = {},
    onMutatePage: (Int, PageAnnotationsPayload, List<MaskTapeBox>) -> Unit = { _, _, _ -> },
    searchQueryDraft: String = "",
    onSearchQueryDraftChange: (String) -> Unit = {},
    searchResults: List<StudyDocSearchMatch> = emptyList(),
    isSearching: Boolean = false,
    onSubmitSearch: (String) -> Unit = {},
    onSelectSearchMatch: (Int) -> Unit = {},
    /** Chunk 4B-2c: phone presentation with a drag grabber and a sticky amber Close footer. */
    asBottomSheet: Boolean = false,
    /** Chunk 4G-2: only the grabber and title are shown. */
    peek: Boolean = false,
    /** Chunk 4G-2: header swipe on the sheet. Null keeps swipe-down-to-close. */
    onSheetSwipe: ((up: Boolean) -> Unit)? = null,
    /** Chunk 4G-2: called after jumping to an item. */
    onAfterJump: () -> Unit = onCloseDrawer,
    /** Chunk 4G-3: audio links by annotation id, and the action that plays one. */
    audioLinks: Map<String, PdfAudioAnnotationLink> = emptyMap(),
    onPlayAudio: (annotationId: String) -> Unit = {}
) {
    val bodyState = rememberSaveableStateHolder()
    val currentSheetSwipe by rememberUpdatedState(onSheetSwipe)
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    var selectedTab by rememberSaveable(sessionKey) { mutableStateOf(PdfNavTab.PAGES) }
    var useThumbnailGrid by rememberSaveable(sessionKey) { mutableStateOf(true) }
    var showHistoryInPages by rememberSaveable(sessionKey) { mutableStateOf(false) }
    var pageJumpInput by remember(sessionKey, currentPage) { mutableStateOf((currentPage + 1).toString()) }
    var annotationsFilter by rememberSaveable(sessionKey) { mutableStateOf(AnnotationsFilterTab.ALL) }
    var showOutlineComposer by remember(sessionKey) { mutableStateOf(false) }
    var confirmClearAllDialog by remember { mutableStateOf(false) }
    var editingTopic by remember(sessionKey) { mutableStateOf<TopicEdit?>(null) }
    var topicDraft by remember(sessionKey) { mutableStateOf("") }

    LaunchedEffect(requestedSectionKey, sessionKey) {
        if (!requestedSectionKey.isNullOrBlank()) {
            when {
                requestedSectionKey.equals("HISTORY", ignoreCase = true) -> {
                    selectedTab = PdfNavTab.PAGES
                    showHistoryInPages = true
                }
                else -> {
                    val target = PdfNavTab.entries.firstOrNull {
                        it.name.equals(requestedSectionKey, ignoreCase = true)
                    }
                    if (target != null) {
                        selectedTab = target
                        showHistoryInPages = false
                    }
                }
            }
            onClearRequestedSection()
        }
    }

    var newOutlineTitle by remember(sessionKey) { mutableStateOf("") }
    var renamingNode by remember(sessionKey) { mutableStateOf<DocumentOutlineNode?>(null) }
    var renameDraft by remember(sessionKey) { mutableStateOf("") }
    var addingSubchapterParent by remember(sessionKey) { mutableStateOf<DocumentOutlineNode?>(null) }
    var subchapterDraft by remember(sessionKey) { mutableStateOf("") }

    val bookmarkPages = remember(namedBookmarks, hierarchicalBookmarks) {
        (namedBookmarks.map { it.page } +
            hierarchicalBookmarks.filter { !it.isFolder }.map { it.pageNumber }).toSet()
    }

    val flattenedEmbedded = remember(embeddedOutlines) {
        fun flatten(nodes: List<DocumentOutlineNode>): List<DocumentOutlineNode> = buildList {
            nodes.forEach { n ->
                add(n)
                if (n.children.isNotEmpty()) addAll(flatten(n.children))
            }
        }
        flatten(embeddedOutlines)
    }

    val flattenedCustom = remember(customOutlines) {
        fun flatten(nodes: List<DocumentOutlineNode>, depth: Int): List<DocumentOutlineNode> = buildList {
            nodes.forEach { n ->
                add(n.copy(level = depth.coerceAtLeast(n.level)))
                if (n.children.isNotEmpty()) addAll(flatten(n.children, depth + 1))
            }
        }
        flatten(customOutlines, 0)
    }

    val docHistory = remember(readingHistory, document.id) {
        readingHistory.filter { it.documentId == document.id }
    }

    val groupedAnnotationEntries = remember(annotationsByPage, pdfLinksByPage, annotationsFilter) {
        val allPages = (annotationsByPage.keys + pdfLinksByPage.keys).sorted()
        buildList {
            for (p in allPages) {
                val snap = annotationsByPage[p]
                val links = pdfLinksByPage[p].orEmpty()
                val items = buildList {
                    if (snap != null) {
                        val payload = snap.payload
                        val drawCount = payload.inkStrokes.size +
                            payload.highlights.size +
                            payload.shapes.size +
                            payload.canvasObjects.count {
                                it.kind != CanvasObjectKind.TEXT_BOX &&
                                    it.kind != CanvasObjectKind.IMAGE_OBJECT &&
                                    it.kind != CanvasObjectKind.STICKER
                            }
                        if (annotationsFilter == AnnotationsFilterTab.ALL ||
                            annotationsFilter == AnnotationsFilterTab.ANNOTATIONS
                        ) {
                            if (drawCount > 0) {
                                add(
                                    SidebarAnnotationEntry.DrawingSummary(
                                        pageIndex = p,
                                        key = "draw_$p",
                                        strokeCount = drawCount,
                                        drawingIds = drawingAnnotationIds(payload)
                                    )
                                )
                            }
                            payload.textMarkups.forEach { markup ->
                                add(
                                    SidebarAnnotationEntry.MarkupEntry(
                                        pageIndex = p,
                                        key = "markup_${markup.id}",
                                        markup = markup
                                    )
                                )
                            }
                            payload.textNotes.forEach { note ->
                                add(
                                    SidebarAnnotationEntry.TextEntry(
                                        pageIndex = p,
                                        key = "note_${note.id}",
                                        snippet = note.text.trim(),
                                        topicTags = note.topicTags
                                    )
                                )
                            }
                            payload.canvasObjects.forEach { obj ->
                                when (obj.kind) {
                                    CanvasObjectKind.TEXT_BOX -> add(
                                        SidebarAnnotationEntry.TextEntry(
                                            pageIndex = p,
                                            key = "tb_${obj.id}",
                                            snippet = obj.text.trim()
                                        )
                                    )
                                    CanvasObjectKind.IMAGE_OBJECT,
                                    CanvasObjectKind.STICKER -> add(
                                        SidebarAnnotationEntry.ImageEntry(
                                            pageIndex = p,
                                            key = "img_${obj.id}",
                                            title = if (obj.kind == CanvasObjectKind.STICKER) "Sticker" else "Image",
                                            assetRef = obj.assetRef
                                        )
                                    )
                                    else -> Unit
                                }
                            }
                        }
                        if (annotationsFilter == AnnotationsFilterTab.ALL ||
                            annotationsFilter == AnnotationsFilterTab.MASKINGS
                        ) {
                            groupMasks(snap.masks).forEach { boxes ->
                                val first = boxes.first()
                                add(
                                    SidebarAnnotationEntry.MaskingEntry(
                                        pageIndex = p,
                                        key = "mask_${first.id}",
                                        label = if (first.id.startsWith("texttape_")) "Text masking"
                                            else first.label.ifBlank { "Drawing masking" },
                                        boxes = boxes
                                    )
                                )
                            }
                        }
                    }
                    if (annotationsFilter == AnnotationsFilterTab.ALL ||
                        annotationsFilter == AnnotationsFilterTab.LINKS
                    ) {
                        links.forEachIndexed { idx, link ->
                            val targetPage = (link.action as? PdfLinkAction.GoToPage)?.pageNumber
                            val externalUri = (link.action as? PdfLinkAction.ExternalUri)?.uri
                            val lbl = link.label.takeIf { it.isNotBlank() } ?: when {
                                targetPage != null -> "Link to Page ${targetPage + 1}"
                                !externalUri.isNullOrBlank() -> externalUri
                                else -> "Document Link"
                            }
                            add(
                                SidebarAnnotationEntry.LinkEntry(
                                    pageIndex = p,
                                    key = "link_${p}_$idx",
                                    label = lbl,
                                    targetPage = targetPage,
                                    externalUri = externalUri
                                )
                            )
                        }
                    }
                }
                if (items.isNotEmpty()) {
                    add(p to items)
                }
            }
        }
    }

    var typeFilter by rememberSaveable(sessionKey) { mutableStateOf<String?>(null) }
    var colorFilter by rememberSaveable(sessionKey) { mutableStateOf<String?>(null) }
    var pageFilter by rememberSaveable(sessionKey) { mutableStateOf<Int?>(null) }
    var topicFilter by rememberSaveable(sessionKey) { mutableStateOf<String?>(null) }
    var audioOnlyChoice by rememberSaveable(sessionKey) { mutableStateOf(false) }
    val allEntries = groupedAnnotationEntries.flatMap { it.second }
    val typeOptions = allEntries.map { it.typeLabel }.distinct()
    val colorOptions = allEntries.mapNotNull { it.colorKey }.distinct()
    val pageOptions = groupedAnnotationEntries.map { it.first }
    val topicChoices = topicOptions(allEntries.map { it.topics })
    // A choice that no longer matches anything (after a delete or tab change) falls back to "All".
    val inspectorFilter = InspectorFilter(
        type = typeFilter?.takeIf { it in typeOptions },
        colorHex = colorFilter?.takeIf { it in colorOptions },
        page = pageFilter?.takeIf { it in pageOptions },
        topic = topicFilter?.let { chosen -> topicChoices.firstOrNull { it.equals(chosen, ignoreCase = true) } },
        audioOnly = audioOnlyChoice && audioLinks.isNotEmpty()
    )
    val visibleAnnotationEntries = groupedAnnotationEntries.mapNotNull { (page, entries) ->
        entries.filter {
            inspectorFilter.matches(
                it.typeLabel, it.colorKey, page, it.topics,
                earliestAudioLink(it.audioCandidateIds, audioLinks) != null
            )
        }
            .takeIf { it.isNotEmpty() }
            ?.let { page to it }
    }
    val clipboard = LocalClipboardManager.current

    val totalAnnotationsToClear = remember(annotationsByPage) {
        annotationsByPage.values.sumOf { snap ->
            snap.payload.highlights.size +
                snap.payload.inkStrokes.size +
                snap.payload.textNotes.size +
                snap.payload.shapes.size +
                snap.payload.textMarkups.size +
                snap.payload.canvasObjects.size +
                snap.masks.size
        }
    }

    Surface(
        color = FlexcilSidebarBg,
        contentColor = FlexcilSidebarPrimary,
        modifier = modifier
            .fillMaxHeight()
            .semantics { contentDescription = "${document.title}, ${document.pageCount} pages, ${selectedTab.title}" }
            .testTag("pdf_nav_drawer_sheet")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Flexcil Centered Title Header + X Close Button
            // Chunk 4B-2c: as a bottom sheet, the grabber + title area can be swiped down to close.
            // Only this area takes the drag, so the lists below keep scrolling normally.
            var sheetDragDelta by remember { mutableFloatStateOf(0f) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FlexcilSidebarBg)
                    .then(
                        if (asBottomSheet) {
                            Modifier
                                .pointerInput(sessionKey) {
                                    detectVerticalDragGestures(
                                        onDragStart = { sheetDragDelta = 0f },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            sheetDragDelta += dragAmount
                                        },
                                        onDragEnd = {
                                            val swipe = currentSheetSwipe
                                            val threshold = 56.dp.toPx()
                                            if (swipe == null) {
                                                if (sheetDragDelta >= threshold) onCloseDrawer()
                                            } else if (abs(sheetDragDelta) >= threshold) {
                                                swipe(sheetDragDelta < 0f)
                                            }
                                        }
                                    )
                                }
                                .testTag("pdf_inspector_sheet_drag_area")
                        } else {
                            Modifier.padding(top = topContentInset)
                        }
                    )
            ) {
                if (asBottomSheet) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 8.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(FlexcilSidebarMuted.copy(alpha = 0.6f))
                            .testTag("pdf_inspector_sheet_grabber")
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = selectedTab.title,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FlexcilSidebarPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    IconButton(
                        onClick = onCloseDrawer,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(48.dp)
                            .testTag("pdf_drawer_close_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (asBottomSheet) FlexcilSidebarBorder else Color.Transparent)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close inspector sidebar",
                                tint = FlexcilSidebarPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            if (!peek) bodyState.SaveableStateProvider("body") {
            // Flexcil 5-Icon Equal-Width Tab Strip (Search | Pages | Outlines | Bookmarks | Annotations)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(FlexcilSidebarBg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PdfNavTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(selected = isSelected, role = Role.Tab) {
                                selectedTab = tab
                                if (tab != PdfNavTab.PAGES) {
                                    showHistoryInPages = false
                                }
                            }
                            .testTag("pdf_nav_tab_${tab.name}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.contentDesc,
                            tint = if (isSelected) FlexcilSidebarAmber else FlexcilSidebarPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(if (isSelected) FlexcilSidebarAmber else Color.Transparent)
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.6.dp, color = FlexcilSidebarBorder)

            // Tab bodies take the remaining height so the sheet footer below always stays pinned.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (selectedTab) {
                    PdfNavTab.SEARCH -> {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(FlexcilSidebarInputBg)
                                        .border(1.dp, FlexcilSidebarBorder, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    if (searchQueryDraft.isEmpty()) {
                                        Text(
                                            text = "Search in document...",
                                            color = FlexcilSidebarMuted,
                                            fontSize = 13.5.sp
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQueryDraft,
                                        onValueChange = onSearchQueryDraftChange,
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = FlexcilSidebarPrimary,
                                            fontSize = 13.5.sp
                                        ),
                                        cursorBrush = SolidColor(FlexcilSidebarAmber),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = {
                                            if (searchQueryDraft.isNotBlank()) onSubmitSearch(searchQueryDraft)
                                        }),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pdf_drawer_search_input")
                                    )
                                }

                                Surface(
                                    onClick = {
                                        if (searchQueryDraft.isNotBlank()) {
                                            onSubmitSearch(searchQueryDraft)
                                        } else {
                                            onOpenSearch()
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = FlexcilSidebarAmber,
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("pdf_drawer_search_go_btn")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    ) {
                                        Text(
                                            text = if (isSearching) "..." else "Go",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (searchResults.isNotEmpty()) {
                                        "${searchResults.size} matches"
                                    } else {
                                        "Results"
                                    },
                                    fontSize = 12.sp,
                                    color = FlexcilSidebarMuted
                                )
                                TextButton(
                                    onClick = onOpenSearch,
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("pdf_drawer_search_shortcut_btn")
                                ) {
                                    Text(
                                        text = "Advanced & OCR Filters",
                                        fontSize = 12.sp,
                                        color = FlexcilSidebarAmber,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            if (searchResults.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(FlexcilSidebarSurface)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = null,
                                                tint = FlexcilSidebarAmber.copy(alpha = 0.65f),
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                        Text(
                                            text = if (isSearching) "Searching document..." else "Search PDF & Notes",
                                            fontSize = 14.sp,
                                            color = FlexcilSidebarAmber
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    items(searchResults.take(60).size, key = { idx ->
                                        val m = searchResults[idx]
                                        "${m.documentId}_${m.pageNumber}_$idx"
                                    }) { idx ->
                                        val hit = searchResults[idx]
                                        Surface(
                                            onClick = {
                                                onSelectSearchMatch(idx)
                                                onAfterJump()
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = FlexcilSidebarSurface,
                                            border = BorderStroke(0.6.dp, FlexcilSidebarBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "Page ${hit.pageNumber + 1} • ${hit.source}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = FlexcilSidebarAmber
                                                )
                                                Text(
                                                    text = hit.snippet,
                                                    fontSize = 12.5.sp,
                                                    color = FlexcilSidebarPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PdfNavTab.PAGES -> {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            // Top Numeric Page Jump Input + Amber Go Pill + Grid/History controls
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(FlexcilSidebarInputBg)
                                        .border(1.dp, FlexcilSidebarBorder, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    if (pageJumpInput.isEmpty()) {
                                        Text(
                                            text = "1–${document.pageCount}",
                                            color = FlexcilSidebarMuted,
                                            fontSize = 14.sp
                                        )
                                    }
                                    BasicTextField(
                                        value = pageJumpInput,
                                        onValueChange = { raw ->
                                            pageJumpInput = raw.filter { it.isDigit() }
                                        },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = FlexcilSidebarPrimary,
                                            fontSize = 14.sp
                                        ),
                                        cursorBrush = SolidColor(FlexcilSidebarAmber),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Go
                                        ),
                                        keyboardActions = KeyboardActions(onGo = {
                                            val target = pageJumpInput.toIntOrNull()
                                            if (target != null && document.pageCount > 0) {
                                                onJumpToPage((target - 1).coerceIn(0, document.pageCount - 1))
                                                onAfterJump()
                                            }
                                        }),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pdf_drawer_page_jump_input")
                                    )
                                }

                                Surface(
                                    onClick = {
                                        val target = pageJumpInput.toIntOrNull()
                                        if (target != null && document.pageCount > 0) {
                                            onJumpToPage((target - 1).coerceIn(0, document.pageCount - 1))
                                            onAfterJump()
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = FlexcilSidebarAmber,
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("pdf_drawer_page_jump_go_btn")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 18.dp)
                                    ) {
                                        Text(
                                            text = "Go",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        showHistoryInPages = false
                                        useThumbnailGrid = !useThumbnailGrid
                                    },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("pdf_pages_view_toggle_btn")
                                ) {
                                    Icon(
                                        imageVector = if (useThumbnailGrid) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                        contentDescription = if (useThumbnailGrid) "Switch to compact list" else "Switch to thumbnail grid",
                                        tint = FlexcilSidebarMuted,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                if (docHistory.isNotEmpty() || showHistoryInPages) {
                                    IconButton(
                                        onClick = { showHistoryInPages = !showHistoryInPages },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("pdf_pages_history_toggle_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = "Recent reading history",
                                            tint = if (showHistoryInPages) FlexcilSidebarAmber else FlexcilSidebarMuted,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }

                            if (showHistoryInPages) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Recent Visits (${docHistory.size})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = FlexcilSidebarMuted
                                        )
                                        if (readingHistory.isNotEmpty()) {
                                            TextButton(
                                                onClick = onClearHistory,
                                                modifier = Modifier
                                                    .heightIn(min = 44.dp)
                                                    .testTag("pdf_clear_reading_history_btn")
                                            ) {
                                                Text("Clear All", color = FlexcilSidebarDanger, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                    if (docHistory.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "No recent page jumps yet.",
                                                fontSize = 13.sp,
                                                color = FlexcilSidebarMuted
                                            )
                                        }
                                    } else {
                                        val timeFmt = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }
                                        LazyColumn(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            items(docHistory, key = { it.id }) { item ->
                                                Surface(
                                                    onClick = {
                                                        onJumpToPage(item.pageNumber)
                                                        onAfterJump()
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = FlexcilSidebarSurface,
                                                    border = BorderStroke(0.6.dp, FlexcilSidebarBorder),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(Icons.Default.History, contentDescription = null, tint = FlexcilSidebarAmber, modifier = Modifier.size(16.dp))
                                                        Text(
                                                            text = "Page ${item.pageNumber + 1}",
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = FlexcilSidebarPrimary,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = timeFmt.format(Date(item.visitedAt)),
                                                            fontSize = 11.sp,
                                                            color = FlexcilSidebarMuted
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (useThumbnailGrid) {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 116.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    items(document.pageCount, key = { it }) { pageIdx ->
                                        PageThumbnailCard(
                                            document = document,
                                            pageIdx = pageIdx,
                                            isCurrent = pageIdx == currentPage,
                                            isBookmarked = bookmarkPages.contains(pageIdx),
                                            hasAnnotations = annotationsByPage[pageIdx]?.let {
                                                !it.payload.isEmpty || it.masks.isNotEmpty()
                                            } == true,
                                            loadThumbnail = loadThumbnail,
                                            onClick = {
                                                onJumpToPage(pageIdx)
                                                onAfterJump()
                                            }
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    items(document.pageCount, key = { it }) { pageIdx ->
                                        val isCurrent = pageIdx == currentPage
                                        val isBm = bookmarkPages.contains(pageIdx)
                                        val hasAnno = annotationsByPage[pageIdx]?.let {
                                            !it.payload.isEmpty || it.masks.isNotEmpty()
                                        } == true
                                        Surface(
                                            onClick = {
                                                onJumpToPage(pageIdx)
                                                onAfterJump()
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isCurrent) FlexcilSidebarAmber.copy(alpha = 0.14f) else FlexcilSidebarSurface,
                                            border = BorderStroke(if (isCurrent) 1.5.dp else 0.6.dp, if (isCurrent) FlexcilSidebarAmber else FlexcilSidebarBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("pdf_nav_page_list_item_$pageIdx")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Page ${pageIdx + 1}",
                                                    fontSize = 13.sp,
                                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isCurrent) FlexcilSidebarAmber else FlexcilSidebarPrimary
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (hasAnno) {
                                                        Icon(
                                                            imageVector = Icons.Default.Gesture,
                                                            contentDescription = "Has annotations",
                                                            tint = FlexcilSidebarAmber,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                    if (isBm) {
                                                        Icon(
                                                            imageVector = Icons.Default.Bookmark,
                                                            contentDescription = "Bookmarked",
                                                            tint = FlexcilSidebarAmber,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PdfNavTab.OUTLINE -> {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            if (showOutlineComposer) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BasicTextField(
                                        value = newOutlineTitle,
                                        onValueChange = { newOutlineTitle = it },
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 14.sp, color = FlexcilSidebarPrimary),
                                        cursorBrush = SolidColor(FlexcilSidebarAmber),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pdf_custom_outline_input"),
                                        decorationBox = { inner ->
                                            Box(
                                                contentAlignment = Alignment.CenterStart,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 44.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(FlexcilSidebarInputBg)
                                                    .border(0.6.dp, FlexcilSidebarBorder, RoundedCornerShape(10.dp))
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                if (newOutlineTitle.isEmpty()) {
                                                    Text(
                                                        text = "Chapter for p.${currentPage + 1}",
                                                        fontSize = 13.sp,
                                                        color = FlexcilSidebarMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                inner()
                                            }
                                        }
                                    )
                                    Button(
                                        onClick = {
                                            if (newOutlineTitle.isNotBlank()) {
                                                onAddCustomOutline(newOutlineTitle.trim(), currentPage, 0, null)
                                                newOutlineTitle = ""
                                                showOutlineComposer = false
                                            }
                                        },
                                        enabled = newOutlineTitle.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = FlexcilSidebarAmber,
                                            contentColor = Color(0xFF111111)
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("pdf_custom_outline_add_btn")
                                    ) {
                                        Text("Add", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (flattenedEmbedded.isEmpty() && flattenedCustom.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(FlexcilSidebarSurface)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                                contentDescription = null,
                                                tint = FlexcilSidebarAmber.copy(alpha = 0.6f),
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                        Text(
                                            text = "No Outlines",
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = FlexcilSidebarAmber
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (flattenedEmbedded.isNotEmpty()) {
                                        item {
                                            Text(
                                                text = "PDF Contents (${flattenedEmbedded.size})",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = FlexcilSidebarMuted,
                                                modifier = Modifier.padding(bottom = 2.dp)
                                            )
                                        }
                                        items(flattenedEmbedded, key = { "emb_${it.id}" }) { node ->
                                            OutlineNodeRow(
                                                node = node,
                                                isCurrentPage = node.pageNumber == currentPage,
                                                onJump = {
                                                    onJumpToPage(node.pageNumber)
                                                    onAfterJump()
                                                },
                                                onAddChild = null,
                                                onRename = null,
                                                onDelete = null
                                            )
                                        }
                                    }

                                    if (flattenedCustom.isNotEmpty()) {
                                        item {
                                            Text(
                                                text = "Custom Outlines (${flattenedCustom.size})",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = FlexcilSidebarAmber,
                                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                            )
                                        }
                                        items(flattenedCustom, key = { "cust_${it.id}" }) { node ->
                                            OutlineNodeRow(
                                                node = node,
                                                isCurrentPage = node.pageNumber == currentPage,
                                                onJump = {
                                                    onJumpToPage(node.pageNumber)
                                                    onAfterJump()
                                                },
                                                onAddChild = {
                                                    addingSubchapterParent = node
                                                    subchapterDraft = ""
                                                },
                                                onRename = {
                                                    renamingNode = node
                                                    renameDraft = node.title
                                                },
                                                onDelete = { onDeleteCustomOutline(node.id) }
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 0.6.dp, color = FlexcilSidebarBorder)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable { showOutlineComposer = !showOutlineComposer }
                                    .padding(horizontal = 16.dp)
                                    .testTag("pdf_outline_footer_add_btn"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = FlexcilSidebarAmber,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "ADD OUTLINE",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FlexcilSidebarAmber,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    PdfNavTab.BOOKMARKS -> {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            if (hierarchicalBookmarks.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(FlexcilSidebarSurface)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Bookmark,
                                                contentDescription = null,
                                                tint = FlexcilSidebarAmber.copy(alpha = 0.6f),
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                        Text(
                                            text = "No Bookmarks",
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = FlexcilSidebarAmber
                                        )
                                        TextButton(
                                            onClick = onOpenBookmarkImport,
                                            modifier = Modifier.heightIn(min = 44.dp)
                                        ) {
                                            Text(
                                                text = "Import JSON / Markdown",
                                                fontSize = 12.sp,
                                                color = FlexcilSidebarMuted
                                            )
                                        }
                                    }
                                }
                            } else {
                                // [DEPRECATED 2026-12-08] Reason: Replaced flat namedBookmarks drawer tab with PdfStudioHierarchicalBookmarksPane supporting nested folders, colour tags, revision importance, and JSON/Markdown import/export. Restore if: reverting Stage 3 bookmarks.
                                PdfStudioHierarchicalBookmarksPane(
                                    bookmarks = hierarchicalBookmarks,
                                    currentPage = currentPage,
                                    onJumpToPage = onJumpToPage,
                                    onCreateBookmark = onCreateHierarchicalBookmark,
                                    onEditBookmark = onEditHierarchicalBookmark,
                                    onDeleteBookmark = onDeleteHierarchicalBookmark,
                                    onExportJson = onExportBookmarksJson,
                                    onExportMarkdown = onExportBookmarksMarkdown,
                                    onOpenImportDialog = onOpenBookmarkImport,
                                    onCloseDrawer = onAfterJump,
                                    modifier = Modifier.weight(1f),
                                    darkFlexcilSurface = true
                                )
                            }

                            HorizontalDivider(thickness = 0.6.dp, color = FlexcilSidebarBorder)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable { onCreateHierarchicalBookmark(false, null) }
                                    .padding(horizontal = 16.dp)
                                    .testTag("pdf_bookmarks_footer_add_btn"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = FlexcilSidebarAmber,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "ADD BOOKMARK",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FlexcilSidebarAmber,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    PdfNavTab.NOTES -> {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            // Flexcil 4-Filter Sub-tabs: All | Annotations | Maskings | Links
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AnnotationsFilterTab.entries.forEach { filter ->
                                    val selected = annotationsFilter == filter
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable { annotationsFilter = filter }
                                            .testTag("pdf_annotations_filter_${filter.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = filter.label,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (selected) FlexcilSidebarAmber else FlexcilSidebarMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (allEntries.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    InspectorFilterChip(
                                        "Type", inspectorFilter.type, typeOptions, { it },
                                        "pdf_annotations_type_filter", Modifier.weight(1f)
                                    ) { typeFilter = it }
                                    InspectorFilterChip(
                                        "Colour", inspectorFilter.colorHex, colorOptions, ::sidebarColorName,
                                        "pdf_annotations_color_filter", Modifier.weight(1f)
                                    ) { colorFilter = it }
                                    InspectorFilterChip(
                                        "Page", inspectorFilter.page, pageOptions, { "Page ${it + 1}" },
                                        "pdf_annotations_page_filter", Modifier.weight(1f)
                                    ) { pageFilter = it }
                                }
                                if (topicChoices.isNotEmpty() || audioLinks.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (topicChoices.isNotEmpty()) {
                                            InspectorFilterChip(
                                                "Topic", inspectorFilter.topic, topicChoices, { it },
                                                "pdf_annotations_topic_filter", Modifier.weight(1f)
                                            ) { topicFilter = it }
                                        }
                                        if (audioLinks.isNotEmpty()) {
                                            InspectorFilterChip(
                                                "Audio", AUDIO_ONLY_LABEL.takeIf { inspectorFilter.audioOnly },
                                                listOf(AUDIO_ONLY_LABEL), { it },
                                                "pdf_annotations_audio_filter", Modifier.weight(1f)
                                            ) { audioOnlyChoice = it != null }
                                        }
                                    }
                                }
                            }

                            if (visibleAnnotationEntries.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(FlexcilSidebarSurface)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Gesture,
                                                contentDescription = null,
                                                tint = FlexcilSidebarAmber.copy(alpha = 0.6f),
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                        Text(
                                            text = "No ${annotationsFilter.label}",
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = FlexcilSidebarAmber
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    visibleAnnotationEntries.forEach { (pageIdx, entries) ->
                                        item(key = "page_hdr_$pageIdx") {
                                            Text(
                                                text = "Page ${pageIdx + 1}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = FlexcilSidebarMuted,
                                                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                                            )
                                        }
                                        items(entries, key = { it.key }) { entry ->
                                            val audioId = earliestAudioLink(entry.audioCandidateIds, audioLinks)
                                            val noteId = entry.editableNoteId
                                            FlexcilAnnotationItemRow(
                                                entry = entry,
                                                hasAudio = audioId != null,
                                                onJumpToAudio = audioId?.let { id ->
                                                    {
                                                        onJumpToPage(entry.pageIndex)
                                                        onPlayAudio(id)
                                                        onAfterJump()
                                                    }
                                                },
                                                onEditTopic = noteId?.let { id ->
                                                    {
                                                        topicDraft = entry.topics.joinToString(", ")
                                                        editingTopic = TopicEdit(entry.pageIndex, id)
                                                    }
                                                },
                                                onCopy = entry.copyableText.takeIf { it.isNotBlank() }?.let { text ->
                                                    { clipboard.setText(AnnotatedString(text)) }
                                                },
                                                onDelete = entry.deletableIds.takeIf { it.isNotEmpty() }?.let { ids ->
                                                    {
                                                        annotationsByPage[entry.pageIndex]?.let { snap ->
                                                            val (payload, masks) = deleteFromPage(snap.payload, snap.masks, ids)
                                                            onMutatePage(entry.pageIndex, payload, masks)
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    when (entry) {
                                                        is SidebarAnnotationEntry.LinkEntry -> {
                                                            if (entry.targetPage != null) {
                                                                onJumpToPage(entry.targetPage)
                                                                onAfterJump()
                                                            } else if (!entry.externalUri.isNullOrBlank()) {
                                                                onOpenExternalUri(entry.externalUri)
                                                            } else {
                                                                onJumpToPage(entry.pageIndex)
                                                                onAfterJump()
                                                            }
                                                        }
                                                        else -> {
                                                            onJumpToPage(entry.pageIndex)
                                                            PdfMarkPulse.show(
                                                                entry.pageIndex,
                                                                when (entry) {
                                                                    is SidebarAnnotationEntry.MarkupEntry -> markupRects(entry.markup)
                                                                    is SidebarAnnotationEntry.MaskingEntry -> entry.boxes.map { it.rect }
                                                                    else -> emptyList()
                                                                }
                                                            )
                                                            onAfterJump()
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 0.6.dp, color = FlexcilSidebarBorder)
                            val canDeleteAll = totalAnnotationsToClear > 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable(enabled = canDeleteAll) {
                                        confirmClearAllDialog = true
                                    }
                                    .padding(horizontal = 16.dp)
                                    .testTag("pdf_annotations_delete_all_btn"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = if (canDeleteAll) FlexcilSidebarDanger else FlexcilSidebarDanger.copy(alpha = 0.4f),
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "Delete all annotations and notes",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (canDeleteAll) FlexcilSidebarDanger else FlexcilSidebarDanger.copy(alpha = 0.4f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (asBottomSheet) {
                HorizontalDivider(thickness = 0.6.dp, color = FlexcilSidebarBorder)
                Surface(
                    onClick = onCloseDrawer,
                    shape = RoundedCornerShape(12.dp),
                    color = FlexcilSidebarAmber,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .heightIn(min = 48.dp)
                        .testTag("pdf_drawer_close_footer_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Close",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF111111)
                        )
                    }
                }
            }
            }
        }
    }

    if (confirmClearAllDialog) {
        IosActionSheetDialog(
            title = "Delete all annotations and notes?",
            message = "This permanently clears all drawings, highlights, notes, images, and maskings across every page in \"${document.title}\".",
            actions = listOf(
                IosActionSheetOption(
                    label = "Delete All",
                    isDestructive = true,
                    onClick = {
                        confirmClearAllDialog = false
                        onClearAllAnnotations()
                    }
                )
            ),
            cancelLabel = "Cancel",
            onDismiss = { confirmClearAllDialog = false },
            immersiveSystemBars = true
        )
    }

    editingTopic?.let { target ->
        val saveTopics = {
            annotationsByPage[target.page]?.let { snap ->
                onMutatePage(
                    target.page,
                    withNoteTopics(snap.payload, target.noteId, parseTopicTags(topicDraft)),
                    snap.masks
                )
            }
            editingTopic = null
        }
        IosBottomSheetDialog(
            onDismissRequest = { editingTopic = null },
            immersiveSystemBars = true
        ) {
            IosSheetHeader(
                title = "Edit Topic",
                onClose = { editingTopic = null },
                doneLabel = "Save",
                onDone = saveTopics,
                showClosePill = true
            )
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IosTextField(
                    value = topicDraft,
                    onValueChange = { topicDraft = it },
                    label = "Topics",
                    placeholder = "e.g. Polity, Article 21",
                    singleLine = false,
                    minLines = 2
                )
                Text(
                    text = "Separate topics with commas. Up to $MAX_TOPIC_TAGS topics, $MAX_TOPIC_LENGTH characters each.",
                    fontSize = 12.sp,
                    color = colors.inkMuted
                )
            }
        }
    }

    renamingNode?.let { node ->
        IosBottomSheetDialog(
            onDismissRequest = { renamingNode = null },
            immersiveSystemBars = true
        ) {
            IosSheetHeader(
                title = "Rename Outline Section",
                onClose = { renamingNode = null },
                doneLabel = "Save",
                onDone = {
                    if (renameDraft.isNotBlank()) {
                        onRenameCustomOutline(node.id, renameDraft.trim())
                    }
                    renamingNode = null
                },
                showClosePill = true
            )
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IosTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = "Section title",
                    placeholder = "Enter section title…",
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IosTintedButton(
                        onClick = { renamingNode = null },
                        contentColor = colors.inkMuted,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Cancel", color = colors.inkBold, fontWeight = FontWeight.Medium)
                    }
                    IosTintedButton(
                        onClick = {
                            if (renameDraft.isNotBlank()) {
                                onRenameCustomOutline(node.id, renameDraft.trim())
                            }
                            renamingNode = null
                        },
                        contentColor = colors.teal,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    addingSubchapterParent?.let { parent ->
        IosBottomSheetDialog(
            onDismissRequest = { addingSubchapterParent = null },
            immersiveSystemBars = true
        ) {
            IosSheetHeader(
                title = "Add Sub-Chapter",
                onClose = { addingSubchapterParent = null }
            )
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Under \"${parent.title}\" • Page ${currentPage + 1}",
                    fontSize = 13.sp,
                    color = colors.inkMuted
                )
                IosTextField(
                    value = subchapterDraft,
                    onValueChange = { subchapterDraft = it },
                    label = "Sub-chapter title (p.${currentPage + 1})",
                    placeholder = "Enter sub-chapter title…",
                    singleLine = true,
                    modifier = Modifier.testTag("pdf_custom_outline_sub_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IosTintedButton(
                        onClick = { addingSubchapterParent = null },
                        contentColor = colors.inkMuted,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Cancel", color = colors.inkBold, fontWeight = FontWeight.Medium)
                    }
                    IosTintedButton(
                        onClick = {
                            if (subchapterDraft.isNotBlank()) {
                                onAddCustomOutline(
                                    subchapterDraft.trim(),
                                    currentPage,
                                    (parent.level + 1).coerceIn(1, 5),
                                    parent.id
                                )
                            }
                            addingSubchapterParent = null
                        },
                        enabled = subchapterDraft.isNotBlank(),
                        contentColor = colors.teal,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pdf_custom_outline_sub_confirm_btn")
                    ) {
                        Text("Add Sub-Chapter", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun FlexcilAnnotationItemRow(
    entry: SidebarAnnotationEntry,
    onClick: () -> Unit,
    onCopy: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    hasAudio: Boolean = false,
    onJumpToAudio: (() -> Unit)? = null,
    onEditTopic: (() -> Unit)? = null
) {
    var menuOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val dashStroke = remember {
        Stroke(
            width = 2.2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = if (onCopy != null || onDelete != null || onJumpToAudio != null || onEditTopic != null) {
                    { menuOpen = true }
                } else null
            )
            .testTag("pdf_annotation_row_${entry.key}")
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Dashed square preview icon box matching Screenshot_20261214_005210_2bfe606d.jpg
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 56.dp, height = 64.dp)
                .background(FlexcilSidebarInputBg.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
                .drawBehind {
                    drawRoundRect(
                        color = Color(0xFF6E6E73),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                        style = dashStroke
                    )
                }
        ) {
            when (entry) {
                is SidebarAnnotationEntry.MarkupEntry -> {
                    val color = sidebarColor(entry.markup.colorHex)
                    val underline = entry.markup.kind == TextMarkupKind.UNDERLINE
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .background(if (underline) Color.Transparent else color, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = "T",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (underline) FlexcilSidebarPrimary else Color(0xFF333333)
                        )
                        if (underline) {
                            // A black line needs a light backing to show on the dark panel.
                            val backing = if (entry.markup.colorHex == TEXT_BLACK) FlexcilSidebarMuted else Color.Transparent
                            Box(Modifier.size(20.dp, 4.dp).background(backing).padding(vertical = 1.dp).background(color))
                        }
                    }
                }
                is SidebarAnnotationEntry.DrawingSummary -> {
                    Icon(
                        imageVector = Icons.Default.Gesture,
                        contentDescription = null,
                        tint = FlexcilSidebarMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
                is SidebarAnnotationEntry.TextEntry -> {
                    Icon(
                        imageVector = Icons.Default.TextFields,
                        contentDescription = null,
                        tint = FlexcilSidebarMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
                is SidebarAnnotationEntry.ImageEntry -> {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = null,
                        tint = FlexcilSidebarMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
                is SidebarAnnotationEntry.MaskingEntry -> {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Gesture,
                            contentDescription = null,
                            tint = FlexcilSidebarDanger.copy(alpha = 0.65f),
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "T",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = FlexcilSidebarPrimary
                        )
                    }
                }
                is SidebarAnnotationEntry.LinkEntry -> {
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = null,
                        tint = FlexcilSidebarAmber,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            when (entry) {
                is SidebarAnnotationEntry.MarkupEntry -> {
                    Text(text = entry.typeLabel, fontSize = 14.sp, color = FlexcilSidebarPrimary)
                    if (entry.markup.text.isNotBlank()) {
                        Text(
                            text = entry.markup.text,
                            fontSize = 13.sp,
                            color = FlexcilSidebarMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                is SidebarAnnotationEntry.DrawingSummary -> {
                    Text(
                        text = "Drawing",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = FlexcilSidebarPrimary
                    )
                    if (entry.strokeCount > 1) {
                        Text(
                            text = "${entry.strokeCount} strokes",
                            fontSize = 12.sp,
                            color = FlexcilSidebarMuted
                        )
                    }
                }
                is SidebarAnnotationEntry.TextEntry -> {
                    Text(
                        text = "Text",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = FlexcilSidebarPrimary
                    )
                    if (entry.snippet.isNotBlank()) {
                        Text(
                            text = entry.snippet,
                            fontSize = 13.sp,
                            color = FlexcilSidebarMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (entry.topicTags.isNotEmpty()) {
                        Text(
                            text = entry.topicTags.joinToString("  ") { "#$it" },
                            fontSize = 12.sp,
                            color = FlexcilSidebarAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("pdf_annotation_topics_${entry.key}")
                        )
                    }
                }
                is SidebarAnnotationEntry.ImageEntry -> {
                    Text(
                        text = entry.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = FlexcilSidebarPrimary
                    )
                    if (entry.assetRef.isNotBlank()) {
                        val thumbBmp by produceState<Bitmap?>(initialValue = null, entry.assetRef) {
                            value = withContext(Dispatchers.IO) {
                                runCatching {
                                    val file = AppPrivateDocumentStore.resolvePrivateAssetFile(context, entry.assetRef)
                                    if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                                }.getOrNull()
                            }
                        }
                        thumbBmp?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = entry.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .size(width = 64.dp, height = 46.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .border(0.6.dp, FlexcilSidebarBorder, RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
                is SidebarAnnotationEntry.MaskingEntry -> {
                    Text(
                        text = entry.label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = FlexcilSidebarPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "No correct answer rate",
                        fontSize = 12.5.sp,
                        color = FlexcilSidebarMuted
                    )
                    Text(
                        text = "0 Try / 0 Correct",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = FlexcilSidebarPrimary
                    )
                }
                is SidebarAnnotationEntry.LinkEntry -> {
                    Text(
                        text = "Link",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = FlexcilSidebarPrimary
                    )
                    Text(
                        text = entry.label,
                        fontSize = 12.5.sp,
                        color = FlexcilSidebarAmber,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (hasAudio) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = "Has linked audio",
                tint = FlexcilSidebarAmber,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(16.dp)
                    .testTag("pdf_annotation_audio_${entry.key}")
            )
        }
    }
    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
        onJumpToAudio?.let { play ->
            DropdownMenuItem(text = { Text("Jump to Audio") }, onClick = { menuOpen = false; play() })
        }
        onEditTopic?.let { edit ->
            DropdownMenuItem(text = { Text("Edit Topic") }, onClick = { menuOpen = false; edit() })
        }
        onCopy?.let { copy ->
            DropdownMenuItem(text = { Text("Copy") }, onClick = { menuOpen = false; copy() })
        }
        onDelete?.let { delete ->
            DropdownMenuItem(text = { Text("Delete") }, onClick = { menuOpen = false; delete() })
        }
    }
}

@Composable
private fun PageThumbnailCard(
    document: StudyDocumentEntity,
    pageIdx: Int,
    isCurrent: Boolean,
    isBookmarked: Boolean,
    hasAnnotations: Boolean,
    loadThumbnail: suspend (StudyDocumentEntity, Int) -> Bitmap?,
    onClick: () -> Unit
) {
    var thumbBitmap by remember(document.id, pageIdx) { mutableStateOf<Bitmap?>(null) }
    var attempted by remember(document.id, pageIdx) { mutableStateOf(false) }

    LaunchedEffect(document.id, pageIdx) {
        thumbBitmap = loadThumbnail(document, pageIdx)
        attempted = true
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.72f)
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White)
            .border(
                width = if (isCurrent) 2.5.dp else 1.dp,
                color = if (isCurrent) FlexcilSidebarAmber else FlexcilSidebarBorder,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .testTag("pdf_thumb_card_$pageIdx")
    ) {
        val bmp = thumbBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Thumbnail page ${pageIdx + 1}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!attempted) {
            CircularProgressIndicator(
                color = FlexcilSidebarAmber,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(20.dp)
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = FlexcilSidebarMuted,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(22.dp)
            )
        }

        if (isBookmarked || hasAnnotations) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x991C1C1E))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasAnnotations) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(FlexcilSidebarAmber)
                    )
                }
                if (isBookmarked) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = "Bookmarked",
                        tint = FlexcilSidebarAmber,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }

        // Bottom centered Flexcil dark translucent badge "1 v"
        Surface(
            color = Color(0xCC2C2C2E),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${pageIdx + 1}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FlexcilSidebarPrimary
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = FlexcilSidebarPrimary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun OutlineNodeRow(
    node: DocumentOutlineNode,
    isCurrentPage: Boolean,
    onJump: () -> Unit,
    onAddChild: (() -> Unit)?,
    onRename: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    Surface(
        onClick = onJump,
        shape = RoundedCornerShape(8.dp),
        color = if (isCurrentPage) FlexcilSidebarAmber.copy(alpha = 0.14f) else FlexcilSidebarSurface,
        border = BorderStroke(if (isCurrentPage) 1.dp else 0.6.dp, if (isCurrentPage) FlexcilSidebarAmber else FlexcilSidebarBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (node.level.coerceIn(0, 4) * 10).dp)
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.title,
                    fontSize = 12.5.sp,
                    fontWeight = if (isCurrentPage) FontWeight.Bold else FontWeight.Medium,
                    color = FlexcilSidebarPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "p.${node.pageNumber + 1}",
                    fontSize = 11.sp,
                    color = FlexcilSidebarAmber,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (onAddChild != null) {
                IconButton(
                    onClick = onAddChild,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("pdf_outline_add_child_${node.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add sub-chapter under ${node.title}",
                        tint = FlexcilSidebarAmber,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (onRename != null) {
                IconButton(onClick = onRename, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Rename outline node", tint = FlexcilSidebarMuted, modifier = Modifier.size(16.dp))
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete outline node", tint = FlexcilSidebarDanger, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
