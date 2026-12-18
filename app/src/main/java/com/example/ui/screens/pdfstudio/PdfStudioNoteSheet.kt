package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.IosBottomSheetDialog
import com.example.ui.components.IosSheetHeader
import com.example.ui.components.IosTextField
import com.example.ui.theme.ExamTheme
import com.example.util.NoteDraftFiles

/** `Quick Note` = body only (auto title); `New Note` = title + Markdown body. */
internal enum class LibraryNoteMode { QUICK, NEW }

/** True when Save should be enabled: a body is required for Quick Note, a title or body for New Note. */
internal fun canSaveNote(mode: LibraryNoteMode, title: String, body: String): Boolean =
    NoteDraftFiles.canSave(requireBody = mode == LibraryNoteMode.QUICK, title = title, body = body)

@Composable
internal fun PdfStudioNoteSheet(
    mode: LibraryNoteMode,
    onDismiss: () -> Unit,
    onSave: (title: String, body: String) -> Unit
) {
    val colors = ExamTheme.colors
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    val saveEnabled = canSaveNote(mode, title, body)

    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "pdf_library_note_sheet"
    ) {
        IosSheetHeader(
            title = if (mode == LibraryNoteMode.QUICK) "Quick Note" else "New Note",
            onClose = onDismiss,
            doneLabel = "Save",
            // Disabled state: header only shows Done when a callback exists, so gate the callback.
            onDone = { if (saveEnabled) onSave(title, body) },
            doneTestTag = "pdf_library_note_save",
            showClosePill = true,
            closeTestTag = "pdf_library_note_close"
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (mode == LibraryNoteMode.NEW) {
                IosTextField(
                    value = title,
                    onValueChange = { title = it.take(NoteDraftFiles.MAX_TITLE_CHARS) },
                    placeholder = "Title",
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_library_note_title")
                )
                Spacer(Modifier.height(10.dp))
            }
            IosTextField(
                value = body,
                onValueChange = { body = it },
                placeholder = if (mode == LibraryNoteMode.QUICK) "Jot something down…" else "Write in Markdown…",
                singleLine = false,
                minLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_library_note_body")
            )
            if (body.length > NoteDraftFiles.MAX_BODY_CHARS) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Too long — notes are limited to ${NoteDraftFiles.MAX_BODY_CHARS / 1000}k characters.",
                    fontSize = 12.sp,
                    color = colors.red,
                    modifier = Modifier.testTag("pdf_library_note_too_long")
                )
            }
        }
    }
}
