package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import com.example.ui.components.IosTextField
import com.example.ui.components.IosSheetHeader
import com.example.ui.components.IosInsetGroupCard
import com.example.ui.components.IosBottomSheetDialog
import com.example.ui.components.IosAlertDialog
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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

private val FolderColorOptionsCompact = listOf("#0284C7", "#16A34A", "#D97706", "#7C3AED", "#DC2626", "#0D9488")
private val FolderColorOptionsFull = listOf(
    "#0284C7", "#16A34A", "#D97706", "#7C3AED", "#DC2626",
    "#0D9488", "#E11D48", "#2563EB", "#059669", "#475569"
)

/** Circular colour swatch with a >=48dp touch area and a check mark when selected. */
@Composable
private fun FolderColorSwatch(
    hex: String,
    selected: Boolean,
    swatchSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val colors = ExamTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(swatchSize),
            shape = CircleShape,
            color = parseHexColorSafe(hex),
            border = if (selected) BorderStroke(2.5.dp, colors.inkBold) else null
        ) {
            if (selected) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Selected $hex",
                        tint = Color.White,
                        modifier = Modifier.size(swatchSize / 2)
                    )
                }
            }
        }
    }
}

// [DEPRECATED 2026-12-17] Reason: Chunk 4B-2e Part 6 replaced the stock Material AlertDialog (OutlinedTextField, Button, TextButton) with a native iOS bottom sheet (grabber, centered title, Done pill, inset grouped cards). Restore if: Material AlertDialog styling is requested.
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
    val isSubFolder = parentFolderForNew != null
    val submit = {
        if (newFolderName.isNotBlank()) onCreate(newFolderName.trim())
    }

    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "create_folder_sheet"
    ) {
        IosSheetHeader(
            title = if (isSubFolder) "New Sub-Folder" else "New Folder",
            onClose = onDismiss,
            doneLabel = "Create",
            onDone = { submit() },
            doneTestTag = "create_folder_done",
            showClosePill = false,
            leadingAction = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 12.dp)
                        .testTag("create_folder_cancel")
                ) {
                    Text("Cancel", fontSize = 15.5.sp, color = colors.inkMuted)
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IosInsetGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isSubFolder) Icons.Default.SubdirectoryArrowRight else Icons.Default.Folder,
                        contentDescription = null,
                        tint = if (isSubFolder) colors.teal else colors.navyBanner,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isSubFolder) "Inside ${parentFolderForNew?.name}" else "Top-level folder",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.inkBold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            IosTextField(
                value = newFolderName,
                onValueChange = onNewFolderNameChange,
                label = if (isSubFolder) "Sub-folder name" else "Folder name",
                placeholder = if (isSubFolder) "e.g. Child > Sub-Child" else "e.g. Parent > Child > Sub-Child",
                modifier = Modifier.fillMaxWidth().testTag("create_folder_name_field"),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() })
            )

            val delimiterPlaceholder = "\u0000LITERAL_SLASH\u0000"
            val normalizedPreview = newFolderName.trim().replace("//", delimiterPlaceholder)
            val hasHierarchy = normalizedPreview.contains("/") || normalizedPreview.contains(">")
            val hasEscapedSlash = newFolderName.contains("//")
            val previewSegments = normalizedPreview.split("/", ">")
                .map { it.replace(delimiterPlaceholder, "/").trim() }
                .filter { it.isNotBlank() }

            if (hasHierarchy && previewSegments.size > 1) {
                IosInsetGroupCard(containerColor = colors.blueLight) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SubdirectoryArrowRight,
                                contentDescription = null,
                                tint = colors.navyBanner,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${previewSegments.size} levels",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.navyBanner
                            )
                        }
                        val fullPreviewChain = if (isSubFolder) {
                            "${parentFolderForNew.name} > " + previewSegments.joinToString(" > ")
                        } else {
                            previewSegments.joinToString(" > ")
                        }
                        Text(
                            text = fullPreviewChain,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold
                        )
                    }
                }
            } else if (hasEscapedSlash && !hasHierarchy && previewSegments.isNotEmpty()) {
                IosInsetGroupCard(containerColor = colors.tealLight) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = colors.tealDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Literal slash: \"${previewSegments.first()}\"",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.tealDark
                        )
                    }
                }
            }

            Text(
                text = "Use '/' or '>' to create subfolders (e.g. Prelims/CSAT). Use '//' for a literal '/' (e.g. Paper//1).",
                fontSize = 12.sp,
                color = colors.inkMuted,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Text(
                text = "COLOR TAG",
                fontSize = 13.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(start = 4.dp)
            )
            IosInsetGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FolderColorOptionsCompact.forEach { hex ->
                        FolderColorSwatch(
                            hex = hex,
                            selected = newFolderColor.equals(hex, ignoreCase = true),
                            swatchSize = 28.dp,
                            onClick = { onNewFolderColorChange(hex) }
                        )
                    }
                }
            }
        }
    }
}

// [DEPRECATED 2026-12-17] Reason: Chunk 4B-2e Part 6 replaced the stock Material AlertDialog with a native iOS centered alert (IosAlertDialog) with a red destructive confirm. Restore if: Material AlertDialog styling is requested.
@Composable
internal fun DeleteFolderConfirmDialog(
    target: FolderItem,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    IosAlertDialog(
        title = "Delete Folder?",
        message = "Delete \"${target.name}\" and any nested subfolders? Saved test papers are kept and unlinked.",
        onDismissRequest = onDismiss,
        confirmLabel = "Delete",
        confirmDestructive = true,
        onConfirm = onConfirmDelete,
        confirmTestTag = "delete_folder_confirm",
        onDismiss = onDismiss,
        dismissTestTag = "delete_folder_cancel"
    )
}

// [DEPRECATED 2026-12-17] Reason: Chunk 4B-2e Part 6 replaced the stock Material AlertDialog + OutlinedTextField with a native iOS alert hosting an IosTextField. Restore if: Material AlertDialog styling is requested.
@Composable
internal fun RenameFolderDialog(
    target: FolderItem,
    renameFolderName: String,
    onRenameFolderNameChange: (String) -> Unit,
    onConfirmRename: (trimmedName: String) -> Unit,
    onDismiss: () -> Unit
) {
    IosAlertDialog(
        title = "Rename Folder",
        message = "Enter a new name for \"${target.name}\". Contained test sets update automatically.",
        onDismissRequest = onDismiss,
        confirmLabel = "Rename",
        confirmEnabled = renameFolderName.isNotBlank(),
        onConfirm = { onConfirmRename(renameFolderName.trim()) },
        confirmTestTag = "rename_folder_confirm",
        onDismiss = onDismiss,
        dismissTestTag = "rename_folder_cancel"
    ) {
        IosTextField(
            value = renameFolderName,
            onValueChange = onRenameFolderNameChange,
            placeholder = "Folder name",
            modifier = Modifier.fillMaxWidth().testTag("rename_folder_field"),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (renameFolderName.isNotBlank()) onConfirmRename(renameFolderName.trim())
                }
            )
        )
    }
}

// [DEPRECATED 2026-12-17] Reason: Chunk 4B-2e Part 6 replaced the stock Material AlertDialog with a native iOS bottom sheet and an inset grouped swatch card. Restore if: Material AlertDialog styling is requested.
@Composable
internal fun RecolorFolderDialog(
    target: FolderItem,
    recolorFolderHex: String,
    onRecolorFolderHexChange: (String) -> Unit,
    onApplyColor: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "recolor_folder_sheet"
    ) {
        IosSheetHeader(
            title = "Folder Color",
            onClose = onDismiss,
            doneLabel = "Apply",
            onDone = onApplyColor,
            doneTestTag = "recolor_folder_apply",
            showClosePill = false,
            leadingAction = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 12.dp)
                        .testTag("recolor_folder_cancel")
                ) {
                    Text("Cancel", fontSize = 15.5.sp, color = colors.inkMuted)
                }
            }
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
                text = "Choose a color badge for \"${target.name}\".",
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IosInsetGroupCard {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    FolderColorOptionsFull.chunked(5).forEachIndexed { rowIndex, rowColors ->
                        if (rowIndex > 0) Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowColors.forEach { hex ->
                                FolderColorSwatch(
                                    hex = hex,
                                    selected = recolorFolderHex.equals(hex, ignoreCase = true),
                                    swatchSize = 34.dp,
                                    onClick = { onRecolorFolderHexChange(hex) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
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
