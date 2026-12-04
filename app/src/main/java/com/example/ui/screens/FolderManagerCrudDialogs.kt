package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PaperEntity
import com.example.model.FolderItem
import com.example.model.PaperCategory
import com.example.ui.LibraryIndexState
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.compositeRowKey
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.components.rememberStableSafeDrawingBottomDp
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.parseHexColorSafe

@Composable
internal fun CreateFolderDialog(
    parentFolderForNew: FolderItem?,
    newFolderName: String,
    onNewFolderNameChange: (String) -> Unit,
    newFolderColor: String,
    onNewFolderColorChange: (String) -> Unit,
    onCreate: (trimmedName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val colorOptions = listOf("#0284C7", "#16A34A", "#D97706", "#7C3AED", "#DC2626", "#0D9488")
    val isSubFolder = parentFolderForNew != null

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(tokens.dialogRadius),
        containerColor = tokens.cardContainerColor(colors),
        title = {
            Text(
                text = if (isSubFolder) "Create Sub-Folder" else "Create New Folder",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isSubFolder) colors.tealLight else colors.blueLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSubFolder) Icons.Default.SubdirectoryArrowRight else Icons.Default.Folder,
                            contentDescription = null,
                            tint = if (isSubFolder) colors.teal else colors.navyBanner,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSubFolder) "Destination: Sub-Folder under ${parentFolderForNew?.name}" else "Destination: Top-Level Folder (Main Category)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSubFolder) colors.tealDark else colors.inkBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = onNewFolderNameChange,
                    label = { Text(if (isSubFolder) "Sub-Folder Name" else "Folder Name") },
                    placeholder = {
                        com.example.ui.components.SingleLineEllipsizedPlaceholder(
                            text = if (isSubFolder) "e.g. Child > Sub-Child" else "e.g. Parent > Child > Sub-Child"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                )

                val delimiterPlaceholder = "\u0000LITERAL_SLASH\u0000"
                val normalizedPreview = newFolderName.trim().replace("//", delimiterPlaceholder)
                val hasHierarchy = normalizedPreview.contains("/") || normalizedPreview.contains(">")
                val hasEscapedSlash = newFolderName.contains("//")
                val previewSegments = normalizedPreview.split("/", ">")
                    .map { it.replace(delimiterPlaceholder, "/").trim() }
                    .filter { it.isNotBlank() }

                if (hasHierarchy && previewSegments.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.blueLight,
                        border = BorderStroke(1.dp, colors.navyBanner.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.SubdirectoryArrowRight,
                                    contentDescription = null,
                                    tint = colors.navyBanner,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Hierarchy Preview (${previewSegments.size} Levels)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.navyBanner
                                )
                            }
                            val fullPreviewChain = if (isSubFolder && parentFolderForNew != null) {
                                "${parentFolderForNew.name} > " + previewSegments.joinToString(" > ")
                            } else {
                                previewSegments.joinToString(" > ")
                            }
                            Text(
                                text = fullPreviewChain,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                        }
                    }
                } else if (hasEscapedSlash && !hasHierarchy && previewSegments.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.tealLight,
                        border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colors.tealDark,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Literal slash: \"${previewSegments.first()}\"",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.tealDark
                            )
                        }
                    }
                }

                Text(
                    text = "Tip: Use '/' or '>' to create subfolders (e.g. Prelims/CSAT). Use '//' for literal '/' (e.g. Paper//1).",
                    fontSize = 10.sp,
                    color = colors.inkMuted,
                    lineHeight = 13.sp,
                    modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("Select Color Tag", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    colorOptions.forEach { hex ->
                        val col = parseHexColorSafe(hex)
                        Box(
                            modifier = Modifier
                                .size(tokens.minTouchTarget)
                                .clickable { onNewFolderColorChange(hex) },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                modifier = Modifier.size(28.dp),
                                shape = CircleShape,
                                color = col,
                                border = if (newFolderColor == hex) BorderStroke(2.dp, colors.inkBold) else null
                            ) {
                                if (newFolderColor == hex) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Check, contentDescription = "Selected $hex", tint = Color.White, modifier = Modifier.size(16.dp))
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
                onClick = {
                    if (newFolderName.isNotBlank()) {
                        onCreate(newFolderName.trim())
                    }
                },
                shape = RoundedCornerShape(tokens.controlRadius),
                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
            ) {
                Text("Create")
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

@Composable
internal fun DeleteFolderConfirmDialog(
    target: FolderItem,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(tokens.dialogRadius),
        containerColor = tokens.cardContainerColor(colors),
        titleContentColor = colors.inkBold,
        textContentColor = colors.ink,
        title = { Text("Delete Folder?", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Text(
                text = "Are you sure you want to delete \"${target.name}\" and any nested subfolders? Saved test papers will be safely kept and unlinked.",
                fontSize = 13.sp,
                color = colors.ink
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                shape = RoundedCornerShape(tokens.controlRadius),
                colors = ButtonDefaults.buttonColors(containerColor = colors.red, contentColor = Color.White),
                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
            ) {
                Text("Delete", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(tokens.controlRadius),
                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
            ) {
                Text("Cancel", color = colors.inkBold)
            }
        }
    )
}

@Composable
internal fun RenameFolderDialog(
    target: FolderItem,
    renameFolderName: String,
    onRenameFolderNameChange: (String) -> Unit,
    onConfirmRename: (trimmedName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(tokens.dialogRadius),
        containerColor = tokens.cardContainerColor(colors),
        icon = {
            Icon(Icons.Default.Edit, contentDescription = null, tint = colors.navyBanner)
        },
        title = {
            Text("Rename Folder", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                Text(
                    text = "Enter a new name for \"${target.name}\". Contained test sets will automatically update.",
                    fontSize = 12.5.sp,
                    color = colors.inkMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = renameFolderName,
                    onValueChange = onRenameFolderNameChange,
                    label = { Text("Folder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (renameFolderName.isNotBlank()) {
                        onConfirmRename(renameFolderName.trim())
                    }
                },
                shape = RoundedCornerShape(tokens.controlRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.navyBanner,
                    contentColor = colors.navyBannerText
                ),
                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
            ) {
                Text("Rename", fontWeight = FontWeight.Bold)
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

@Composable
internal fun RecolorFolderDialog(
    target: FolderItem,
    recolorFolderHex: String,
    onRecolorFolderHexChange: (String) -> Unit,
    onApplyColor: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val colorOptions = listOf(
        "#0284C7", "#16A34A", "#D97706", "#7C3AED", "#DC2626",
        "#0D9488", "#E11D48", "#2563EB", "#059669", "#475569"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(tokens.dialogRadius),
        containerColor = tokens.cardContainerColor(colors),
        title = {
            Text("Change Folder Color", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                Text(
                    text = "Choose a color badge for \"${target.name}\":",
                    fontSize = 12.5.sp,
                    color = colors.inkMuted
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    colorOptions.take(5).forEach { hex ->
                        val col = parseHexColorSafe(hex)
                        val isSelected = recolorFolderHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(tokens.minTouchTarget)
                                .clickable { onRecolorFolderHexChange(hex) },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                modifier = Modifier.size(34.dp),
                                shape = CircleShape,
                                color = col,
                                border = if (isSelected) BorderStroke(2.5.dp, colors.inkBold) else null
                            ) {
                                if (isSelected) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Check, contentDescription = "Selected $hex", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    colorOptions.drop(5).forEach { hex ->
                        val col = parseHexColorSafe(hex)
                        val isSelected = recolorFolderHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(tokens.minTouchTarget)
                                .clickable { onRecolorFolderHexChange(hex) },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                modifier = Modifier.size(34.dp),
                                shape = CircleShape,
                                color = col,
                                border = if (isSelected) BorderStroke(2.5.dp, colors.inkBold) else null
                            ) {
                                if (isSelected) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Check, contentDescription = "Selected $hex", tint = Color.White, modifier = Modifier.size(18.dp))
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
                onClick = onApplyColor,
                shape = RoundedCornerShape(tokens.controlRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.navyBanner,
                    contentColor = colors.navyBannerText
                ),
                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
            ) {
                Text("Apply Color", fontWeight = FontWeight.Bold)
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

@Composable
internal fun QuickFeatureFilteredPapersDialog(
    filterAction: QuickFeatureAction,
    filteredList: List<PaperEntity>,
    currentPaperEntityId: Long?,
    libraryIndex: LibraryIndexState,
    scrollMemory: RouteScrollMemoryStore,
    onOpenMaster: (PaperEntity) -> Unit,
    onTakeTest: (PaperEntity) -> Unit,
    onAssignFolder: (PaperEntity) -> Unit,
    onChangeCategory: (PaperEntity, PaperCategory) -> Unit,
    onExport: (PaperEntity) -> Unit,
    onDelete: (PaperEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BackHandler { onDismiss() }
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = maxWidth > maxHeight
            val stableTopInset = rememberStableSafeDrawingTopDp(isLandscape = isLandscape)
            val stableBottomInset = rememberStableSafeDrawingBottomDp(isLandscape = isLandscape)
            Surface(
                modifier = Modifier.fillMaxSize(),
                // [DEPRECATED 2026-12-01] Reason: Outer Surface.padding(top=...) left transparent status-bar strip bleeding underlying Home top bar. Moved inset padding inside header/body. Restore if: reverting to padded outer Surface.
                // .padding(top = stableTopInset, bottom = stableBottomInset)
                color = colors.background
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = stableBottomInset)
                ) {
                    Surface(color = colors.surface, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = stableTopInset)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close", tint = colors.inkBold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = filterAction.label,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                                Text(
                                    text = "${filteredList.size} Question Sets",
                                    fontSize = 11.5.sp,
                                    color = colors.inkMuted
                                )
                            }
                        }
                    }

                if (filteredList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No ${filterAction.label.lowercase()} sets found yet.",
                            fontSize = 14.sp,
                            color = colors.inkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val modalCols = if (maxWidth >= 600.dp) 2 else 1
                        val modalItemKeys = remember(filteredList, modalCols, filterAction) {
                            if (modalCols > 1) {
                                filteredList.chunked(modalCols).map { row ->
                                    compositeRowKey(row.map { "qf_${filterAction.name}_${it.id}" })
                                }
                            } else {
                                filteredList.map { "qf_${filterAction.name}_${it.id}" }
                            }
                        }
                        val modalListState = rememberRouteLazyListState(
                            memory = scrollMemory,
                            routeKey = "folders_quick:${filterAction.name}",
                            itemKeys = modalItemKeys
                        )
                        LazyColumn(
                            state = modalListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = if (modalCols > 1) 20.dp else 16.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (modalCols > 1) {
                                items(filteredList.chunked(modalCols), key = { row -> compositeRowKey(row.map { "qf_${filterAction.name}_${it.id}" }) }) { rowPapers ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowPapers.forEach { paper ->
                                            Box(modifier = Modifier.weight(1f)) {
                                                PaperExamCard(
                                                    paper = paper,
                                                    isActive = paper.id == currentPaperEntityId,
                                                    isSelectionMode = false,
                                                    isSelected = false,
                                                    onToggleSelect = {},
                                                    isCompleted = paper.id in libraryIndex.completedPaperIds,
                                                    isInProgress = paper.id in libraryIndex.inProgressPaperIds,
                                                    attemptScore = libraryIndex.latestSubmittedAttemptByPaperId[paper.id]?.score,
                                                    detectedLanguages = libraryIndex.paperLanguagesById[paper.id],
                                                    onOpenMaster = { onOpenMaster(paper) },
                                                    onTakeTest = { onTakeTest(paper) },
                                                    onAssignFolder = { onAssignFolder(paper) },
                                                    onChangeCategory = { cat -> onChangeCategory(paper, cat) },
                                                    onExport = { onExport(paper) },
                                                    onDelete = { onDelete(paper) }
                                                )
                                            }
                                        }
                                        if (rowPapers.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            } else {
                                items(filteredList, key = { "qf_${filterAction.name}_${it.id}" }) { paper ->
                                    PaperExamCard(
                                        paper = paper,
                                        isActive = paper.id == currentPaperEntityId,
                                        isSelectionMode = false,
                                        isSelected = false,
                                        onToggleSelect = {},
                                        isCompleted = paper.id in libraryIndex.completedPaperIds,
                                        isInProgress = paper.id in libraryIndex.inProgressPaperIds,
                                        attemptScore = libraryIndex.latestSubmittedAttemptByPaperId[paper.id]?.score,
                                        detectedLanguages = libraryIndex.paperLanguagesById[paper.id],
                                        onOpenMaster = { onOpenMaster(paper) },
                                        onTakeTest = { onTakeTest(paper) },
                                        onAssignFolder = { onAssignFolder(paper) },
                                        onChangeCategory = { cat -> onChangeCategory(paper, cat) },
                                        onExport = { onExport(paper) },
                                        onDelete = { onDelete(paper) }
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
}
