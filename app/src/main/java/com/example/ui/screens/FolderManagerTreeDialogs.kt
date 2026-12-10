package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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

/**
 * Step 5 & 6: Hierarchical Folder Assignment Tree Dialog
 */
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
    val tokens = ExamTheme.tokens
    val flattenedFolders = remember(folders) { flattenFolderHierarchy(folders) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(tokens.dialogRadius),
        containerColor = tokens.cardContainerColor(colors),
        title = {
            Text(
                text = if (targetPaper != null) "Move to Folder" else "Move $batchCount Sets to Folder",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
            ) {
                Text(
                    text = if (targetPaper != null) "Select a folder for \"${targetPaper.title}\":" else "Select destination folder for $batchCount question sets:",
                    fontSize = 12.sp,
                    color = colors.inkMuted
                )
                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Option 1: General / No Folder
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = tokens.minTouchTarget)
                                .clickable { onAssign(null, "General") },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = if (targetPaper != null && targetPaper.folderId == null) colors.surfaceVariant else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("General (No Folder)", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                            }
                        }
                    }

                    // Hierarchical Folder Tree for any arbitrary nesting depth
                    flattenedFolders.forEach { node ->
                        item(key = node.folder.id) {
                            FolderTreeItem(
                                folder = node.folder,
                                depth = node.depth,
                                isSelected = targetPaper != null && targetPaper.folderId == node.folder.id,
                                onSelect = { onAssign(node.folder.id, node.fullPath) },
                                onAddSub = { onCreateNewFolder(node.folder) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                TextButton(
                    onClick = { onCreateNewFolder(null) },
                    modifier = Modifier
                        .align(Alignment.Start)
                        .heightIn(min = tokens.minTouchTarget)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+ Create New Main Folder", fontSize = 12.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
            ) {
                Text("Close")
            }
        }
    )
}

/**
 * Step 8: Re-parenting Dialog to move folder in hierarchy without cycle loops
 */
@Composable
internal fun ReparentFolderDialog(
    folderToReparent: FolderItem,
    folders: List<FolderItem>,
    descendantIds: Set<String>,
    onReparent: (targetParentId: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    var selectedParentId by remember { mutableStateOf<String?>(folderToReparent.parentId) }

    // Exclude folder itself and all of its descendants from destinations
    val invalidIds = remember(folderToReparent, descendantIds) {
        descendantIds + folderToReparent.id
    }

    val candidates = remember(folders, invalidIds) {
        flattenFolderHierarchy(folders).filter { it.folder.id !in invalidIds }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(tokens.dialogRadius),
        containerColor = tokens.cardContainerColor(colors),
        title = {
            Text(
                text = "Move Folder",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                Text(
                    text = "Select a new parent folder for \"${folderToReparent.name}\":",
                    fontSize = 12.5.sp,
                    color = colors.inkMuted
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Option 1: Root / Top-Level
                    item {
                        val isSelected = selectedParentId == null
                        val isCurrentParent = folderToReparent.parentId == null
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = tokens.minTouchTarget)
                                .clickable { selectedParentId = null },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = if (isSelected) colors.navyBanner.copy(alpha = 0.12f) else colors.surfaceVariant.copy(alpha = 0.4f),
                            border = if (isSelected) BorderStroke(1.5.dp, colors.navyBanner) else BorderStroke(tokens.cardBorderWidth, colors.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = if (isSelected) colors.navyBanner else colors.inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Root Level (Top Level / Main Exam)",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) colors.navyBanner else colors.inkBold
                                    )
                                    if (isCurrentParent) {
                                        Text(
                                            text = "Current Parent",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.tealDark
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = colors.navyBanner,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Candidate destination folders
                    candidates.forEach { node ->
                        item(key = node.folder.id) {
                            val isSelected = selectedParentId == node.folder.id
                            val isCurrentParent = folderToReparent.parentId == node.folder.id
                            val nodeColor = parseHexColorSafe(node.folder.color)

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = tokens.minTouchTarget)
                                    .clickable { selectedParentId = node.folder.id },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = if (isSelected) colors.navyBanner.copy(alpha = 0.12f) else tokens.cardContainerColor(colors),
                                border = if (isSelected) BorderStroke(1.5.dp, colors.navyBanner) else tokens.cardBorderStroke(colors)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = (10 + (node.depth * 14)).dp,
                                            end = 10.dp,
                                            top = 8.dp,
                                            bottom = 8.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (node.depth > 0) {
                                        Icon(
                                            imageVector = Icons.Default.SubdirectoryArrowRight,
                                            contentDescription = null,
                                            tint = colors.inkMuted,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(nodeColor, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = node.folder.name,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) colors.navyBanner else colors.inkBold
                                        )
                                        if (node.depth > 0) {
                                            Text(
                                                text = node.fullPath,
                                                fontSize = 9.5.sp,
                                                color = colors.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isCurrentParent) {
                                            Text(
                                                text = "Current Parent",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.tealDark
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = colors.navyBanner,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onReparent(selectedParentId) },
                shape = RoundedCornerShape(tokens.controlRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.navyBanner,
                    contentColor = colors.navyBannerText
                ),
                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
            ) {
                Text("Move Here", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
            ) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Step 9: Duplicate Folder Dialog
 * Enables cloning a folder branch with option to duplicate all contained question sets and subfolders.
 */
@Composable
internal fun DuplicateFolderDialog(
    folder: FolderItem,
    hasSubfolders: Boolean,
    onDuplicate: (newName: String, includePapers: Boolean, includeSubfolders: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    var newName by remember { mutableStateOf("${folder.name} (Copy)") }
    var includePapers by remember { mutableStateOf(true) }
    var includeSubfolders by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(tokens.dialogRadius),
        containerColor = tokens.cardContainerColor(colors),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = null,
                    tint = colors.teal,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Duplicate Folder", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Create a full copy of \"${folder.name}\":",
                    fontSize = 13.sp,
                    color = colors.inkMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Cloned Folder Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.teal,
                        unfocusedBorderColor = colors.border,
                        focusedLabelColor = colors.teal
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Checkbox: Include question sets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { includePapers = !includePapers }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = includePapers,
                        onCheckedChange = { includePapers = it },
                        colors = CheckboxDefaults.colors(checkedColor = colors.teal)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Include all question sets", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.inkBold)
                        Text("Duplicates contained exam papers with new set bindings", fontSize = 11.sp, color = colors.inkMuted)
                    }
                }

                // Checkbox: Include nested subfolders (if any exist)
                if (hasSubfolders) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { includeSubfolders = !includeSubfolders }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = includeSubfolders,
                            onCheckedChange = { includeSubfolders = it },
                            colors = CheckboxDefaults.colors(checkedColor = colors.teal)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Include nested subfolders", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.inkBold)
                            Text("Recursively clones child hierarchy and branch structure", fontSize = 11.sp, color = colors.inkMuted)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newName.isNotBlank()) {
                        onDuplicate(newName.trim(), includePapers, includeSubfolders)
                    }
                },
                enabled = newName.isNotBlank(),
                shape = RoundedCornerShape(tokens.controlRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.navyBanner,
                    contentColor = colors.navyBannerText
                ),
                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
            ) {
                Text("Duplicate", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
            ) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Step 10: Folder Hierarchy Quick Search & Quick-Jump Dialog
 * Enables 1-tap navigation directly to any nested folder across the entire hierarchy with instant live search and folder set counts.
 */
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
    val tokens = ExamTheme.tokens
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

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(tokens.dialogRadius),
        containerColor = tokens.cardContainerColor(colors),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = null,
                    tint = colors.teal,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Library Quick-Jump", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Jump directly to any folder across the tree", fontSize = 11.sp, color = colors.inkMuted)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { com.example.ui.components.SingleLineEllipsizedPlaceholder("Search folders or path...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(14.dp))
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.teal,
                        unfocusedBorderColor = colors.border,
                        focusedLabelColor = colors.teal
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Option 0: Root / All Sets
                    if (searchQuery.isBlank() || "all folders".contains(searchQuery.lowercase()) || "root".contains(searchQuery.lowercase())) {
                        item(key = "root-all") {
                            val isSelected = currentFolderId == "all"
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = tokens.minTouchTarget)
                                    .clickable {
                                        onSelectFolder("all")
                                        onDismiss()
                                    },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = if (isSelected) colors.navyBanner.copy(alpha = 0.12f) else tokens.cardContainerColor(colors),
                                border = if (isSelected) BorderStroke(1.2.dp, colors.navyBanner) else tokens.cardBorderStroke(colors)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Folder, contentDescription = null, tint = colors.inkBold, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("All Folders (Root)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
                                        Text("Complete library overview", fontSize = 10.sp, color = colors.inkMuted)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.surfaceVariant
                                    ) {
                                        Text(
                                            text = "$totalLibraryPapers sets",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.inkMuted,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Nodes
                    filteredNodes.forEach { node ->
                        item(key = node.folder.id) {
                            val isSelected = currentFolderId == node.folder.id
                            val nodeColor = parseHexColorSafe(node.folder.color)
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

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = tokens.minTouchTarget)
                                    .clickable {
                                        onSelectFolder(node.folder.id)
                                        onDismiss()
                                    },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = if (isSelected) colors.navyBanner.copy(alpha = 0.12f) else tokens.cardContainerColor(colors),
                                border = if (isSelected) BorderStroke(1.2.dp, colors.navyBanner) else tokens.cardBorderStroke(colors)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = (8 + (node.depth * 14)).dp,
                                            end = 10.dp,
                                            top = 7.dp,
                                            bottom = 7.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (node.depth > 0) {
                                        Icon(
                                            imageVector = Icons.Default.SubdirectoryArrowRight,
                                            contentDescription = null,
                                            tint = colors.inkMuted,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(nodeColor, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = node.folder.name,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) colors.navyBanner else colors.inkBold
                                        )
                                        if (node.depth > 0) {
                                            Text(
                                                text = node.fullPath,
                                                fontSize = 9.sp,
                                                color = colors.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) colors.navyBanner.copy(alpha = 0.15f) else colors.surfaceVariant
                                        ) {
                                            Text(
                                                text = if (hasChildren && totalSubtreeSets > directSets) "$directSets direct • $totalSubtreeSets total" else "$directSets sets",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) colors.navyBanner else colors.inkMuted,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Active Folder",
                                                tint = colors.navyBanner,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
            ) {
                Text("Close")
            }
        }
    )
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
