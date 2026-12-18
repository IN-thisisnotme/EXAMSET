package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
// [DEPRECATED 2026-12-16] Reason: Replaced Material OutlinedTextField and TextButton in PdfStudioFolderManagerDialog with IosTextField and IosTintedButton. Restore if: Material inputs are requested.
// import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
// import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.IosBottomSheetDialog
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosInsetGroupCard
import com.example.ui.components.IosSheetHeader
import com.example.ui.components.IosTextField
import com.example.ui.components.IosTintedButton
import com.example.ui.theme.ExamTheme
import com.example.util.StudyDocFolders

/**
 * Library folder manager (Chunk 4B-2d / iOS Polish): rename, merge and unfile user folders.
 * Folders are subject tags owned by the user; nothing is filed automatically and nothing is deleted.
 */
@Composable
fun PdfStudioFolderManagerDialog(
    folders: List<StudyDocFolders.FolderSummary>,
    onRename: (oldName: String, newName: String) -> Unit,
    onUnfile: (name: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    var renaming by remember { mutableStateOf<String?>(null) }
    var renameValue by remember { mutableStateOf("") }

    // [DEPRECATED 2026-12-14] Reason: Replaced Material AlertDialog with native iOS inset grouped bottom sheet matching Step 6 polish. Restore if: Material AlertDialog styling is requested.
    /*
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage folders", fontWeight = FontWeight.Bold) },
        ...
    )
    */
    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "pdf_folder_manager_sheet"
    ) {
        IosSheetHeader(
            title = "Manage Folders",
            onClose = onDismiss,
            doneLabel = "Done",
            onDone = onDismiss,
            showClosePill = false
        )

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                // [DEPRECATED 2026-12-16] Reason: Hardcoded 520dp max height could overflow half-screen/landscape sheet bounds; replaced with flexible weight(1f, fill = false). Restore if: fixed 520dp height cap is ever desired.
                // .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Renaming to an existing folder merges them. Unfiling moves documents back to the Library; nothing is deleted.",
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            IosInsetGroupCard {
                folders.forEachIndexed { index, folder ->
                    if (index > 0) {
                        IosHairlineDivider(startIndent = 56.dp)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.teal.copy(alpha = if (colors.isDark) 0.18f else 0.12f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = colors.teal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${folder.count} ${if (folder.count == 1) "document" else "documents"}",
                                    fontSize = 12.sp,
                                    color = colors.inkMuted
                                )
                            }

                            if (renaming != folder.name) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(role = Role.Button) {
                                                renaming = folder.name
                                                renameValue = folder.name
                                            }
                                            .padding(horizontal = 10.dp)
                                            .testTag("pdf_folder_rename_${folder.name}")
                                    ) {
                                        Text(
                                            text = "Rename",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.teal
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(role = Role.Button) { onUnfile(folder.name) }
                                            .padding(horizontal = 10.dp)
                                            .testTag("pdf_folder_unfile_${folder.name}")
                                    ) {
                                        Text(
                                            text = "Unfile all",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.red
                                        )
                                    }
                                }
                            }
                        }

                        if (renaming == folder.name) {
                            // [DEPRECATED 2026-12-16] Reason: Replaced Material OutlinedTextField and TextButtons with native iOS well input and tinted buttons. Restore if: Material outlined input is requested.
                            // OutlinedTextField(value = renameValue, onValueChange = { renameValue = it }, singleLine = true, label = { Text("Folder name") }, modifier = Modifier.fillMaxWidth().testTag("pdf_folder_rename_input"))
                            IosTextField(
                                value = renameValue,
                                onValueChange = { renameValue = it },
                                label = "Folder name",
                                placeholder = "Enter folder name",
                                singleLine = true,
                                minHeight = 48.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pdf_folder_rename_input")
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IosTintedButton(
                                    onClick = { renaming = null },
                                    contentColor = colors.inkMuted,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Cancel", fontWeight = FontWeight.Medium)
                                }
                                IosTintedButton(
                                    onClick = {
                                        onRename(folder.name, renameValue)
                                        renaming = null
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Save", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
