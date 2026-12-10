package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.StudyDocumentEntity
import com.example.model.DocumentSessionModel
import com.example.model.SplitDirection
import com.example.model.TabGroupModel
import com.example.model.WorkspacePresetModel
import com.example.ui.coordinators.MissingPresetRecoveryState
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import kotlin.math.roundToInt

private val STUDY_GROUP_COLORS = listOf(
    "#0F766E" to "Teal",
    "#2563EB" to "Blue",
    "#D97706" to "Amber",
    "#7C3AED" to "Violet",
    "#DC2626" to "Red"
)

private val QUICK_WORKSPACE_TEMPLATES = listOf(
    "GS Prelims",
    "Current Affairs",
    "Optional Paper",
    "Essay Prep",
    "CSAT Practice"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PdfStudioWorkspacePresetsDialog(
    openSessions: List<DocumentSessionModel>,
    tabGroups: List<TabGroupModel>,
    workspacePresets: List<WorkspacePresetModel>,
    splitDirection: SplitDirection,
    onDismiss: () -> Unit,
    onSaveWorkspacePreset: (name: String, description: String) -> Unit,
    onOpenWorkspacePreset: (presetId: String) -> Unit,
    onDeleteWorkspacePreset: (presetId: String) -> Unit,
    onCreateTabGroup: (name: String, colorHex: String) -> Unit,
    onRenameTabGroup: (groupId: String, newName: String) -> Unit,
    onToggleTabGroupCollapsed: (groupId: String) -> Unit,
    onDeleteTabGroup: (groupId: String) -> Unit,
    immersiveSystemBars: Boolean = false
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    var activeSection by rememberSaveable { mutableStateOf("PRESETS") } // PRESETS | GROUPS
    var presetNameInput by rememberSaveable { mutableStateOf("") }
    var presetDescInput by rememberSaveable { mutableStateOf("") }
    var newGroupNameInput by rememberSaveable { mutableStateOf("") }
    var newGroupColorHex by rememberSaveable { mutableStateOf("#0F766E") }
    var renamingGroup by remember { mutableStateOf<TabGroupModel?>(null) }
    var renameGroupDraft by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SyncPdfDialogSystemBars(enabled = immersiveSystemBars)
        Surface(
            shape = RoundedCornerShape(tokens.cardRadius),
            color = colors.background,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .testTag("pdf_workspace_presets_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tab Groups & Workspace Presets",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkBold
                        )
                        Text(
                            text = "Save multi-tab study sets & split views. Deleting groups/presets never deletes PDFs.",
                            fontSize = 11.5.sp,
                            color = colors.inkMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_presets_dialog_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Tab Groups and Workspace Presets",
                            tint = colors.inkBold
                        )
                    }
                }

                // Section Toggle Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeSection == "PRESETS",
                        onClick = { activeSection = "PRESETS" },
                        label = {
                            Text(
                                text = "Workspace Presets (${workspacePresets.size})",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.tealLight,
                            selectedLabelColor = colors.tealDark
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_section_presets_tab")
                    )
                    FilterChip(
                        selected = activeSection == "GROUPS",
                        onClick = { activeSection = "GROUPS" },
                        label = {
                            Text(
                                text = "Tab Groups (${tabGroups.size})",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.tealLight,
                            selectedLabelColor = colors.tealDark
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_section_groups_tab")
                    )
                }

                HorizontalDivider(color = colors.borderLight)

                if (activeSection == "PRESETS") {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(tokens.cardRadius),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Save Current Workspace (${openSessions.size} open tab${if (openSessions.size == 1) "" else "s"}${if (splitDirection != SplitDirection.NONE) " • ${splitDirection.label}" else ""})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.inkBold
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        QUICK_WORKSPACE_TEMPLATES.forEach { tpl ->
                                            Surface(
                                                onClick = { presetNameInput = tpl },
                                                shape = RoundedCornerShape(tokens.pillRadius),
                                                color = if (presetNameInput == tpl) colors.tealLight else colors.surfaceVariant,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (presetNameInput == tpl) colors.teal else colors.border
                                                ),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 10.dp)
                                                ) {
                                                    Text(
                                                        text = tpl,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (presetNameInput == tpl) colors.tealDark else colors.inkBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = presetNameInput,
                                        onValueChange = { presetNameInput = it },
                                        label = { Text("Preset Name") },
                                        placeholder = { Text("e.g., GS Polity + Laxmikanth PYQs") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pdf_preset_name_input")
                                    )
                                    OutlinedTextField(
                                        value = presetDescInput,
                                        onValueChange = { presetDescInput = it },
                                        label = { Text("Description (optional)") },
                                        placeholder = { Text("Pages, revision targets, or notes") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pdf_preset_desc_input")
                                    )
                                    Button(
                                        onClick = {
                                            val cleanName = presetNameInput.trim().ifBlank {
                                                "Workspace ${workspacePresets.size + 1}"
                                            }
                                            onSaveWorkspacePreset(cleanName, presetDescInput.trim())
                                            presetNameInput = ""
                                            presetDescInput = ""
                                        },
                                        enabled = openSessions.isNotEmpty(),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("pdf_preset_save_btn")
                                    ) {
                                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Save Current Tabs & Split Layout",
                                            fontWeight = FontWeight.Bold,
                                            color = contrastOn(colors.teal)
                                        )
                                    }
                                }
                            }
                        }

                        if (workspacePresets.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(tokens.cardRadius),
                                    color = colors.surfaceVariant,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BookmarkAdded,
                                            contentDescription = null,
                                            tint = colors.muted,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Text(
                                            text = "No saved workspace presets yet",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkBold
                                        )
                                        Text(
                                            text = "Save your open PDFs above to reopen exact pages, zoom levels, and split layouts anytime.",
                                            fontSize = 11.5.sp,
                                            color = colors.inkMuted
                                        )
                                    }
                                }
                            }
                        } else {
                            items(workspacePresets, key = { it.id }) { preset ->
                                Surface(
                                    shape = RoundedCornerShape(tokens.cardRadius),
                                    color = colors.surface,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_preset_card_${preset.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = preset.name,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = colors.inkBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = buildString {
                                                        append("${preset.tabs.size} tab${if (preset.tabs.size == 1) "" else "s"}")
                                                        if (preset.splitDirection != SplitDirection.NONE) {
                                                            append(" • Split: ${preset.splitDirection.label} (${(preset.splitRatio * 100).roundToInt()}%)")
                                                        }
                                                    },
                                                    fontSize = 11.5.sp,
                                                    color = colors.inkMuted
                                                )
                                                if (preset.description.isNotBlank()) {
                                                    Text(
                                                        text = preset.description,
                                                        fontSize = 11.sp,
                                                        color = colors.inkMuted,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    onOpenWorkspacePreset(preset.id)
                                                    onDismiss()
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("pdf_preset_open_btn_${preset.id}")
                                            ) {
                                                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Open Workspace", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                                            }
                                            OutlinedButton(
                                                onClick = { onDeleteWorkspacePreset(preset.id) },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("pdf_preset_delete_btn_${preset.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete preset ${preset.name}",
                                                    tint = colors.red,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Delete", color = colors.red, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(tokens.cardRadius),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Create Study Tab Group",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.inkBold
                                    )
                                    OutlinedTextField(
                                        value = newGroupNameInput,
                                        onValueChange = { newGroupNameInput = it },
                                        label = { Text("Group Name") },
                                        placeholder = { Text("e.g., Polity, Economy, Geography") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pdf_group_name_input")
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        STUDY_GROUP_COLORS.forEach { (hex, label) ->
                                            val dotColor = Color(android.graphics.Color.parseColor(hex))
                                            FilterChip(
                                                selected = newGroupColorHex == hex,
                                                onClick = { newGroupColorHex = hex },
                                                leadingIcon = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(10.dp)
                                                            .clip(CircleShape)
                                                            .background(dotColor)
                                                    )
                                                },
                                                label = { Text(label, fontSize = 11.sp) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            val clean = newGroupNameInput.trim()
                                            if (clean.isNotEmpty()) {
                                                onCreateTabGroup(clean, newGroupColorHex)
                                                newGroupNameInput = ""
                                            }
                                        },
                                        enabled = newGroupNameInput.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("pdf_group_create_btn")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Create Tab Group", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                                    }
                                }
                            }
                        }

                        if (tabGroups.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(tokens.cardRadius),
                                    color = colors.surfaceVariant,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = colors.muted,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Text(
                                            text = "No tab groups created yet",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkBold
                                        )
                                        Text(
                                            text = "Group open tabs by exam subject. Deleting a group ungroups tabs safely and keeps every PDF.",
                                            fontSize = 11.5.sp,
                                            color = colors.inkMuted
                                        )
                                    }
                                }
                            }
                        } else {
                            items(tabGroups, key = { it.id }) { grp ->
                                val memberCount = openSessions.count { it.groupId == grp.id }
                                val accentColor = remember(grp.colorHex) {
                                    runCatching { Color(android.graphics.Color.parseColor(grp.colorHex)) }
                                        .getOrDefault(colors.teal)
                                }
                                Surface(
                                    shape = RoundedCornerShape(tokens.cardRadius),
                                    color = colors.surface,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_group_card_${grp.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(accentColor)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = grp.name,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colors.inkBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "$memberCount assigned tab${if (memberCount == 1) "" else "s"} • ${if (grp.isCollapsed) "Collapsed" else "Expanded"}",
                                                fontSize = 11.sp,
                                                color = colors.inkMuted
                                            )
                                        }
                                        IconButton(
                                            onClick = { onToggleTabGroupCollapsed(grp.id) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pdf_group_collapse_btn_${grp.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (grp.isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                                contentDescription = if (grp.isCollapsed) "Expand group ${grp.name}" else "Collapse group ${grp.name}",
                                                tint = colors.inkBold
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                renamingGroup = grp
                                                renameGroupDraft = grp.name
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pdf_group_rename_btn_${grp.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Rename group ${grp.name}",
                                                tint = colors.inkBold
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteTabGroup(grp.id) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pdf_group_delete_btn_${grp.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete group ${grp.name}",
                                                tint = colors.red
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

    renamingGroup?.let { grp ->
        AlertDialog(
            onDismissRequest = { renamingGroup = null },
            containerColor = colors.surface,
            title = {
                Column {
                    SyncPdfDialogSystemBars(enabled = immersiveSystemBars)
                    Text("Rename Tab Group", fontWeight = FontWeight.Bold, color = colors.inkBold)
                }
            },
            text = {
                OutlinedTextField(
                    value = renameGroupDraft,
                    onValueChange = { renameGroupDraft = it },
                    label = { Text("Group Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = renameGroupDraft.trim()
                        if (clean.isNotEmpty()) {
                            onRenameTabGroup(grp.id, clean)
                        }
                        renamingGroup = null
                    },
                    enabled = renameGroupDraft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { renamingGroup = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        )
    }
}

@Composable
internal fun PdfStudioMissingPresetRelinkDialog(
    recoveryState: MissingPresetRecoveryState,
    libraryDocuments: List<StudyDocumentEntity>,
    onRelinkWithExistingDocument: (oldDocId: String, replacementDoc: StudyDocumentEntity) -> Unit,
    onImportReplacementDocument: (oldDocId: String) -> Unit,
    onDismiss: () -> Unit,
    immersiveSystemBars: Boolean = false
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        modifier = Modifier.testTag("pdf_missing_preset_relink_dialog"),
        title = {
            Column {
                SyncPdfDialogSystemBars(enabled = immersiveSystemBars)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = colors.amber
                    )
                    Text(
                        text = "Relink Missing PDFs",
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Preset \"${recoveryState.presetName}\" references ${recoveryState.missingEntries.size} file(s) no longer in your library. Relink to an existing PDF or import a replacement.",
                    fontSize = 12.sp,
                    color = colors.inkMuted
                )
                recoveryState.missingEntries.forEach { entry ->
                    var pickerExpanded by remember(entry.missingDocumentId) { mutableStateOf(false) }
                    Surface(
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = colors.surfaceVariant,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_relink_entry_${entry.missingDocumentId}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = entry.missingTitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Saved at Page ${entry.sessionTemplate.currentPage + 1}",
                                fontSize = 11.sp,
                                color = colors.inkMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    OutlinedButton(
                                        onClick = { pickerExpanded = true },
                                        enabled = libraryDocuments.isNotEmpty(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("pdf_relink_pick_btn_${entry.missingDocumentId}")
                                    ) {
                                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Library PDF", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    DropdownMenu(
                                        expanded = pickerExpanded,
                                        onDismissRequest = { pickerExpanded = false }
                                    ) {
                                        libraryDocuments.forEach { candidate ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "${candidate.title} (${candidate.pageCount}p)",
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                onClick = {
                                                    pickerExpanded = false
                                                    onRelinkWithExistingDocument(entry.missingDocumentId, candidate)
                                                },
                                                modifier = Modifier.testTag("pdf_relink_candidate_${candidate.id}")
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = { onImportReplacementDocument(entry.missingDocumentId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_relink_import_btn_${entry.missingDocumentId}")
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Import", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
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
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pdf_relink_dismiss_btn")
            ) {
                Text("Skip Remaining", fontWeight = FontWeight.Bold, color = colors.inkMuted)
            }
        }
    )
}

@Composable
internal fun PdfStudioSplitNarrowWarningDialog(
    logicalWidthDp: Int,
    onUseTopBottom: () -> Unit,
    onProceedSideBySideAnyway: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        modifier = Modifier.testTag("pdf_split_narrow_warning_dialog"),
        title = {
            Column {
                SyncPdfDialogSystemBars(enabled = true)
                Text(
                    text = "Narrow Screen for Side-by-Side Split",
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBold
                )
            }
        },
        text = {
            Text(
                text = "Available width is ${logicalWidthDp}dp (< 600dp). Top / Bottom stacked split keeps both documents readable without cramping text.",
                fontSize = 12.5.sp,
                color = colors.inkMuted
            )
        },
        confirmButton = {
            Button(
                onClick = onUseTopBottom,
                colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pdf_split_use_stacked_btn")
            ) {
                Text("Use Top / Bottom (Recommended)", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
                OutlinedButton(
                    onClick = onProceedSideBySideAnyway,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_split_side_anyway_btn")
                ) {
                    Text("Side-by-Side Anyway", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}
