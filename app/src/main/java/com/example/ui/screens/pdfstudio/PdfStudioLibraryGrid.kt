package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StudyDocumentEntity
import com.example.model.stripDocumentExtension
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun rememberHasAudioNotes(documentId: String): Boolean {
    // Same folder rule as PdfAudioRecorderController.safeDocFolder; read-only, so nothing is created here.
    val context = LocalContext.current
    val hasAudio by produceState(false, documentId) {
        value = withContext(Dispatchers.IO) {
            val folder = documentId.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "doc" }
            File(context.filesDir, "pdf_audio_notes/$folder")
                .listFiles()?.any { it.extension.equals("m4a", ignoreCase = true) } == true
        }
    }
    return hasAudio
}

/** Chunk 4B-3: dark thumbnail card for the Documents Library grid. */
@Composable
internal fun PdfStudioLibraryGridCard(
    document: StudyDocumentEntity,
    sizeLabel: String,
    loadThumbnail: suspend (StudyDocumentEntity) -> Bitmap?,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    /** Null outside multi-select; otherwise whether this card is ticked. */
    selected: Boolean? = null
) {
    // Keyed on the file hash so a relinked file gets a fresh cover.
    val cover by produceState<Bitmap?>(null, document.id, document.sha256Hash) {
        value = loadThumbnail(document)
    }
    val hasAudio = rememberHasAudioNotes(document.id)
    var menuOpen by remember { mutableStateOf(false) }
    var reflowOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val reflowSource = remember(document.id, menuOpen) {
        com.example.util.ReflowSources.find(context, document.id)
    }
    val title = stripDocumentExtension(document.title)
    val muted = Color(0xFFA8B1BF)
    val date = remember(document.updatedAt) {
        SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date(document.updatedAt))
    }

    if (reflowOpen && reflowSource != null) {
        PdfStudioReflowReader(document.id, title, reflowSource) { reflowOpen = false }
    }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF1B1F26),
        contentColor = Color(0xFFF3F5F8),
        modifier = modifier.testTag("pdf_doc_card_${document.id}")
    ) {
        Column(Modifier.padding(6.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF282E38))
            ) {
                val bitmap = cover
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = muted)
                }
                if (selected != null) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = null,
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    )
                }
                if (selected == null) IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.align(Alignment.TopEnd).size(48.dp)
                        .testTag("pdf_doc_favorite_${document.id}")
                ) {
                    Icon(
                        if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                        tint = if (isFavorite) Color(0xFFF59E0B) else muted
                    )
                }
                if (hasAudio) {
                    Icon(
                        Icons.Default.Mic,
                        contentDescription = "Has audio notes",
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).size(18.dp)
                    )
                }
            }
            Text(title, fontSize = 12.sp, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
            Text("$sizeLabel · $date", fontSize = 10.sp, color = muted, maxLines = 1)
            if (selected == null) Box(Modifier.align(Alignment.End)) {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.size(48.dp).testTag("pdf_doc_menu_${document.id}")
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Actions for $title")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (reflowSource != null) {
                        DropdownMenuItem(
                            text = { Text("Read as text") },
                            onClick = { menuOpen = false; reflowOpen = true },
                            modifier = Modifier.testTag("pdf_doc_reflow_${document.id}")
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Rename or tag") },
                        onClick = { menuOpen = false; onEdit() },
                        modifier = Modifier.testTag("pdf_doc_edit_${document.id}")
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = Color(0xFFFF453A)) },
                        onClick = { menuOpen = false; onDelete() },
                        modifier = Modifier.testTag("pdf_doc_delete_${document.id}")
                    )
                }
            }
        }
    }
}

/** Amber "+" speed dial: New Folder, Quick Note, New Note, Files (Chunk 4B-3). */
@Composable
internal fun PdfStudioLibraryFab(
    onNewFolder: () -> Unit,
    onImportFiles: () -> Unit,
    importEnabled: Boolean,
    modifier: Modifier = Modifier,
    onQuickNote: () -> Unit = {},
    onNewNote: () -> Unit = {}
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        FloatingActionButton(
            onClick = { open = true },
            containerColor = Color(0xFFF59E0B),
            contentColor = Color(0xFF111111),
            modifier = Modifier.testTag("pdf_library_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add to Library")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("New Folder") },
                onClick = { open = false; onNewFolder() },
                modifier = Modifier.testTag("pdf_library_fab_folder")
            )
            DropdownMenuItem(
                text = { Text("Quick Note") },
                enabled = importEnabled,
                onClick = { open = false; onQuickNote() },
                modifier = Modifier.testTag("pdf_library_fab_quick_note")
            )
            DropdownMenuItem(
                text = { Text("New Note") },
                enabled = importEnabled,
                onClick = { open = false; onNewNote() },
                modifier = Modifier.testTag("pdf_library_fab_new_note")
            )
            DropdownMenuItem(
                text = { Text("Files") },
                enabled = importEnabled,
                onClick = { open = false; onImportFiles() },
                modifier = Modifier.testTag("pdf_library_fab_files")
            )
        }
    }
}
