package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import com.example.ui.components.IosTextField
import com.example.ui.components.IosSheetHeader
import com.example.ui.components.IosInsetGroupCard
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosGreenSwitch
import com.example.ui.components.IosBottomSheetDialog
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaperEntity
import com.example.model.FolderItem
import com.example.ui.MainViewModel
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.parseHexColorSafe

/** Shared left-aligned iOS list row used by the folder picker sheets (Assign / Move / Quick-Jump). */
@Composable
private fun FolderPickerRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    depth: Int = 0,
    dotColor: Color? = null,
    badge: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = ExamTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(start = (14 + depth * 16).dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (dotColor != null) {
            Box(modifier = Modifier.size(10.dp).background(dotColor, CircleShape))
        } else {
            Icon(Icons.Default.Folder, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = colors.inkBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!badge.isNullOrBlank()) {
            Text(text = badge, fontSize = 12.sp, color = colors.inkMuted, maxLines = 1)
        }
        if (selected) {
            Icon(
                Icons.Default.Check,
                contentDescription = "Selected",
                tint = colors.teal,
                modifier = Modifier.size(20.dp)
            )
        }
        if (trailing != null) trailing()
    }
}

/** Header "Cancel" text action shared by the folder sheets below. */
@Composable
private fun FolderSheetCancelAction(testTag: String, onClick: () -> Unit) {
    val colors = ExamTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag)
    ) {
        Text("Cancel", fontSize = 15.5.sp, color = colors.inkMuted)
    }
}

/**
 * Step 5 & 6: Hierarchical Folder Assignment Tree (native iOS bottom sheet, Chunk 4B-2e Part 6).
 */
// [DEPRECATED 2026-12-17] Reason: Chunk 4B-2e Part 6 replaced the stock Material AlertDialog with a native iOS bottom sheet + inset grouped list. Restore if: Material AlertDialog styling is requested.
@Composable
internal fun AssignFolderTreeDialog(
    targetPaper: PaperEntity? = null,
    batchCount: Int = 1,
    folders: List<FolderItem>,
    onAssign: (folderId: String?, displayPath: String) -> Unit,
    onCreateNewFolder: (parent: FolderItem?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val flattenedFolders = remember(folders) { flattenFolderHierarchy(folders) }

    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "assign_folder_sheet"
    ) {
        IosSheetHeader(
            title = if (targetPaper != null) "Move to Folder" else "Move $batchCount Sets",
            onClose = onDismiss,
            closeTestTag = "assign_folder_close"
        )
        Text(
            text = if (targetPaper != null) "Select a folder for \"${targetPaper.title}\"." else "Select a destination folder for $batchCount question sets.",
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = colors.inkMuted,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp)
        )
        IosInsetGroupCard(modifier = Modifier.padding(horizontal = 16.dp)) {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                item(key = "general") {
                    FolderPickerRow(
                        title = "General (No Folder)",
                        selected = targetPaper != null && targetPaper.folderId == null,
                        onClick = { onAssign(null, "General") }
                    )
                }
                flattenedFolders.forEach { node ->
                    item(key = node.folder.id) {
                        IosHairlineDivider(startIndent = 14.dp)
                        FolderPickerRow(
                            title = node.folder.name,
                            selected = targetPaper != null && targetPaper.folderId == node.folder.id,
                            depth = node.depth,
                            dotColor = parseHexColorSafe(node.folder.color),
                            onClick = { onAssign(node.folder.id, node.fullPath) },
                            trailing = {
                                IconButton(
                                    onClick = { onCreateNewFolder(node.folder) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = "Add subfolder",
                                        tint = colors.inkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
        IosInsetGroupCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onCreateNewFolder(null) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("assign_folder_new_main"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = colors.teal, modifier = Modifier.size(20.dp))
                Text("New Main Folder", fontSize = 16.sp, color = colors.teal)
            }
        }
    }
}

/**
 * Step 8: Re-parenting sheet to move a folder in the hierarchy without cycle loops.
 */
// [DEPRECATED 2026-12-17] Reason: Chunk 4B-2e Part 6 replaced the stock Material AlertDialog with a native iOS bottom sheet (Cancel | Move Folder | Move). Restore if: Material AlertDialog styling is requested.
@Composable
internal fun ReparentFolderDialog(
    folderToReparent: FolderItem,
    folders: List<FolderItem>,
    descendantIds: Set<String>,
    onReparent: (targetParentId: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    var selectedParentId by remember { mutableStateOf<String?>(folderToReparent.parentId) }

    // Exclude folder itself and all of its descendants from destinations
    val invalidIds = remember(folderToReparent, descendantIds) {
        descendantIds + folderToReparent.id
    }
    val candidates = remember(folders, invalidIds) {
        flattenFolderHierarchy(folders).filter { it.folder.id !in invalidIds }
    }

    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "reparent_folder_sheet"
    ) {
        IosSheetHeader(
            title = "Move Folder",
            onClose = onDismiss,
            doneLabel = "Move",
            onDone = { onReparent(selectedParentId) },
            doneTestTag = "reparent_folder_confirm",
            showClosePill = false,
            leadingAction = { FolderSheetCancelAction("reparent_folder_cancel", onDismiss) }
        )
        Text(
            text = "Select a new parent for \"${folderToReparent.name}\".",
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = colors.inkMuted,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp)
        )
        IosInsetGroupCard(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                item(key = "root") {
                    FolderPickerRow(
                        title = "Top Level",
                        subtitle = if (folderToReparent.parentId == null) "Current parent" else null,
                        selected = selectedParentId == null,
                        onClick = { selectedParentId = null }
                    )
                }
                candidates.forEach { node ->
                    item(key = node.folder.id) {
                        IosHairlineDivider(startIndent = 14.dp)
                        FolderPickerRow(
                            title = node.folder.name,
                            subtitle = when {
                                folderToReparent.parentId == node.folder.id -> "Current parent"
                                node.depth > 0 -> node.fullPath
                                else -> null
                            },
                            selected = selectedParentId == node.folder.id,
                            depth = node.depth,
                            dotColor = parseHexColorSafe(node.folder.color),
                            onClick = { selectedParentId = node.folder.id }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Step 9: Duplicate Folder sheet. Clones a folder branch with optional contained sets and subfolders.
 */
// [DEPRECATED 2026-12-17] Reason: Chunk 4B-2e Part 6 replaced the stock Material AlertDialog (OutlinedTextField + Checkbox rows) with a native iOS sheet using IosTextField and IosGreenSwitch rows. Restore if: Material AlertDialog styling is requested.
@Composable
internal fun DuplicateFolderDialog(
    folder: FolderItem,
    hasSubfolders: Boolean,
    onDuplicate: (newName: String, includePapers: Boolean, includeSubfolders: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    var newName by remember { mutableStateOf("${folder.name} (Copy)") }
    var includePapers by remember { mutableStateOf(true) }
    var includeSubfolders by remember { mutableStateOf(true) }
    val submit = {
        if (newName.isNotBlank()) onDuplicate(newName.trim(), includePapers, includeSubfolders)
    }

    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "duplicate_folder_sheet"
    ) {
        IosSheetHeader(
            title = "Duplicate Folder",
            onClose = onDismiss,
            doneLabel = "Duplicate",
            onDone = { submit() },
            doneTestTag = "duplicate_folder_confirm",
            showClosePill = false,
            leadingAction = { FolderSheetCancelAction("duplicate_folder_cancel", onDismiss) }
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
                text = "Create a full copy of \"${folder.name}\".",
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IosTextField(
                value = newName,
                onValueChange = { newName = it },
                label = "Copy name",
                placeholder = "Folder name",
                modifier = Modifier.fillMaxWidth().testTag("duplicate_folder_name_field"),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() })
            )
            IosInsetGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable { includePapers = !includePapers }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Include question sets", fontSize = 16.sp, color = colors.inkBold)
                        Text("Copies contained papers with new set bindings", fontSize = 12.sp, color = colors.inkMuted)
                    }
                    IosGreenSwitch(checked = includePapers, onCheckedChange = { includePapers = it })
                }
                if (hasSubfolders) {
                    IosHairlineDivider(startIndent = 14.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { includeSubfolders = !includeSubfolders }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Include subfolders", fontSize = 16.sp, color = colors.inkBold)
                            Text("Clones the child hierarchy recursively", fontSize = 12.sp, color = colors.inkMuted)
                        }
                        IosGreenSwitch(checked = includeSubfolders, onCheckedChange = { includeSubfolders = it })
                    }
                }
            }
        }
    }
}

/**
 * Step 10: Folder Hierarchy Quick Search & Quick-Jump sheet.
 * One-tap navigation to any nested folder with live search and folder set counts.
 */
// [DEPRECATED 2026-12-17] Reason: Chunk 4B-2e Part 6 replaced the stock Material AlertDialog + OutlinedTextField with a native iOS sheet using a rounded IosTextField search well. Restore if: Material AlertDialog styling is requested.
@Composable
internal fun FolderQuickJumpDialog(
    currentFolderId: String,
    folders: List<FolderItem>,
    papers: List<PaperEntity>,
    viewModel: MainViewModel,
    onSelectFolder: (folderId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    val allNodes = remember(folders) { flattenFolderHierarchy(folders) }

    val filteredNodes = remember(searchQuery, allNodes) {
        if (searchQuery.isBlank()) {
            allNodes
        } else {
            val q = searchQuery.trim().lowercase()
            allNodes.filter { it.folder.name.lowercase().contains(q) || it.fullPath.lowercase().contains(q) }
        }
    }
    val totalLibraryPapers = remember(papers) { papers.size }

    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "folder_quick_jump_sheet"
    ) {
        IosSheetHeader(
            title = "Quick Jump",
            onClose = onDismiss,
            closeTestTag = "folder_quick_jump_close"
        )
        IosTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = "Search folders",
            modifier = Modifier.padding(horizontal = 16.dp).testTag("folder_quick_jump_search"),
            leading = {
                Icon(Icons.Default.Search, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
            },
            trailing = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = colors.inkMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        )
        Spacer(modifier = Modifier.height(10.dp))
        IosInsetGroupCard(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                if (searchQuery.isBlank() || "all folders".contains(searchQuery.lowercase()) || "root".contains(searchQuery.lowercase())) {
                    item(key = "root-all") {
                        FolderPickerRow(
                            title = "All Folders",
                            subtitle = "Complete library overview",
                            selected = currentFolderId == "all",
                            badge = "$totalLibraryPapers sets",
                            onClick = {
                                onSelectFolder("all")
                                onDismiss()
                            }
                        )
                    }
                }
                filteredNodes.forEach { node ->
                    item(key = node.folder.id) {
                        val directSets = remember(node.folder.id, papers) {
                            papers.count { it.folderId == node.folder.id }
                        }
                        val descendantIds = remember(node.folder.id, folders) {
                            viewModel.getAllDescendantFolderIds(node.folder.id)
                        }
                        val totalSubtreeSets = remember(descendantIds, papers) {
                            papers.count { it.folderId in descendantIds }
                        }
                        val hasChildren = descendantIds.size > 1
                        IosHairlineDivider(startIndent = 14.dp)
                        FolderPickerRow(
                            title = node.folder.name,
                            subtitle = if (node.depth > 0) node.fullPath else null,
                            selected = currentFolderId == node.folder.id,
                            depth = node.depth,
                            dotColor = parseHexColorSafe(node.folder.color),
                            badge = if (hasChildren && totalSubtreeSets > directSets) "$directSets · $totalSubtreeSets total" else "$directSets sets",
                            onClick = {
                                onSelectFolder(node.folder.id)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FolderTreeItem(
    folder: FolderItem,
    depth: Int,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onAddSub: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val col = parseHexColorSafe(folder.color)
    val indent = (depth * 18).dp

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = indent)
            .heightIn(min = tokens.minTouchTarget)
            .clickable { onSelect() },
        shape = RoundedCornerShape(tokens.controlRadius),
        color = if (isSelected) col.copy(alpha = 0.15f) else Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (depth > 0) {
                Icon(
                    Icons.Default.SubdirectoryArrowRight,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Box(modifier = Modifier.size(9.dp).background(col, CircleShape))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = folder.name,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) col else colors.inkBold,
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = onAddSub,
                modifier = Modifier.size(tokens.minTouchTarget)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add subfolder", tint = colors.inkMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}
