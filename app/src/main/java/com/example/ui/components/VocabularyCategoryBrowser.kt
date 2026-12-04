package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.model.CompiledVocabularyFolderTree
import com.example.model.VocabularyFolderNodeSummary
import com.example.model.VocabularyFolderPathHelper
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.util.CategorizationQueueStats
import com.example.util.MicroFolderConsolidationPreview

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VocabularyTopicFolderSection(
    language: String,
    folderTree: CompiledVocabularyFolderTree,
    queueStats: CategorizationQueueStats,
    colors: ExamColorPalette,
    consolidationPreview: MicroFolderConsolidationPreview? = null,
    tagsWithCounts: List<Pair<String, Int>> = emptyList(),
    onOpenFolder: (folderId: String, includeSubfolders: Boolean) -> Unit,
    onOpenTagFilter: (tag: String) -> Unit = {},
    onConsolidateMicroFolders: () -> Unit = {},
    onOpenAiCategorize: () -> Unit,
    onOpenDiscardedManager: () -> Unit,
    onOpenAiSubcategorize: (folderId: String) -> Unit,
    onCreateFolderPath: (rawPath: String, description: String, parentFolderId: String?) -> Unit,
    onRenameFolder: (folderId: String, newName: String, description: String) -> Unit,
    onDeleteFolder: (folderId: String) -> Unit
) {
    val tokens = ExamTheme.tokens
    var sectionExpanded by remember(language) { mutableStateOf(true) }
    val expandedNodeIds = remember(language) { mutableStateMapOf<String, Boolean>() }
    var showAllTags by remember(language) { mutableStateOf(false) }
    var tagSearchQuery by remember(language) { mutableStateOf("") }

    var showCreateDialogParentId by remember { mutableStateOf<Pair<String?, String>?>(null) }
    var pendingRenameNode by remember { mutableStateOf<VocabularyFolderNodeSummary?>(null) }
    var pendingDeleteNode by remember { mutableStateOf<VocabularyFolderNodeSummary?>(null) }
    var showConsolidateConfirm by remember { mutableStateOf(false) }

    val filteredTags = remember(tagsWithCounts, tagSearchQuery) {
        val q = tagSearchQuery.trim().lowercase()
        if (q.isEmpty()) tagsWithCounts
        else tagsWithCounts.filter { (tag, _) -> tag.lowercase().contains(q) }
    }
    val visibleTags = remember(filteredTags, showAllTags, tagSearchQuery) {
        if (showAllTags || tagSearchQuery.isNotBlank()) filteredTags
        else filteredTags.take(12)
    }

    val progressFraction = if (queueStats.totalUniqueWords > 0) {
        (queueStats.categorizedWords.toFloat() / queueStats.totalUniqueWords.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = tokens.cardBorderStroke(colors, highlighted = true, highlightColor = colors.teal.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vocab_topic_tree_section")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { sectionExpanded = !sectionExpanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.tealLight,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = "Topic hierarchy folders",
                            tint = colors.tealDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Topic Folders (${folderTree.allNodesOrdered.size})",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (queueStats.totalUniqueWords == 0) {
                            "Organize by meaning (e.g. Food > Fruits)"
                        } else {
                            "${queueStats.categorizedWords}/${queueStats.totalUniqueWords} categorized • ${queueStats.remainingEligibleWords} queued"
                        },
                        fontSize = 11.5.sp,
                        color = colors.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { sectionExpanded = !sectionExpanded },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (sectionExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (sectionExpanded) "Collapse topic folders" else "Expand topic folders",
                        tint = colors.inkMuted
                    )
                }
            }

            if (queueStats.totalUniqueWords > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        color = colors.teal,
                        trackColor = colors.borderLight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatBadgeChip("${queueStats.categorizedWords} Categorized", colors.tealLight, colors.tealDark)
                        StatBadgeChip("${queueStats.remainingEligibleWords} Remaining", colors.surfaceVariant, colors.inkBold)
                        if (queueStats.excludedWords > 0) {
                            // [DEPRECATED 2026-12-01] Reason: Replaced amber-on-amberLight with higher-contrast badgeWarningText on badgeWarningBg. Restore if: theme token mapping reverts.
                            StatBadgeChip("${queueStats.excludedWords} Discarded (Locked)", colors.badgeWarningBg, colors.badgeWarningText)
                        }
                    }
                }
            }

            // Primary action buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenAiCategorize,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryButtonBg,
                        contentColor = colors.primaryButtonText
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = tokens.minTouchTarget)
                        .testTag("vocab_ai_categorize_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (queueStats.remainingEligibleWords > 0) {
                            "AI Categorize (${queueStats.remainingEligibleWords})"
                        } else {
                            "AI Categorize"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                OutlinedButton(
                    onClick = { showCreateDialogParentId = null to "" },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    border = BorderStroke(0.9.dp, colors.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = tokens.minTouchTarget)
                        .testTag("vocab_new_topic_folder_button")
                ) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("New Folder", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }

                if (consolidationPreview != null && consolidationPreview.totalFoldersToConsolidate > 0) {
                    OutlinedButton(
                        onClick = { showConsolidateConfirm = true },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        border = BorderStroke(0.9.dp, colors.teal.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.tealLight.copy(alpha = 0.4f),
                            contentColor = colors.tealDark
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = tokens.minTouchTarget)
                            .testTag("vocab_consolidate_micro_folders_button")
                    ) {
                        Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Consolidate <${consolidationPreview.minWordsThreshold}w (${consolidationPreview.totalFoldersToConsolidate})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (queueStats.excludedWords > 0) {
                    OutlinedButton(
                        onClick = onOpenDiscardedManager,
                        shape = RoundedCornerShape(tokens.controlRadius),
                        border = BorderStroke(0.9.dp, colors.amber.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.badgeWarningBg.copy(alpha = 0.55f),
                            contentColor = colors.badgeWarningText
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = tokens.minTouchTarget)
                            .testTag("vocab_discarded_words_button")
                    ) {
                        Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Discarded (${queueStats.excludedWords})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (tagsWithCounts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // [DEPRECATED 2026-12-01] Reason: Fixed tagsWithCounts.take(24) silently hid #tags on large vocabularies and used 36.dp tap targets. Replaced with compact 12-tag preview + "All Tags (N)" expand toggle, searchable FlowRow, and 48.dp touch wrappers. Restore if: 24-tag horizontal strip is desired.
                    if (showAllTags || tagSearchQuery.isNotBlank()) {
                        OutlinedTextField(
                            value = tagSearchQuery,
                            onValueChange = { tagSearchQuery = it },
                            placeholder = {
                                SingleLineEllipsizedPlaceholder(
                                    text = "Filter ${tagsWithCounts.size} #tags...",
                                    fontSizeSp = 12f
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(17.dp))
                            },
                            trailingIcon = {
                                if (tagSearchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { tagSearchQuery = "" },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("vocab_topic_tag_search_clear")
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear tag search", tint = colors.inkMuted)
                                    }
                                }
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.teal,
                                unfocusedBorderColor = colors.border
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("vocab_topic_tag_search_input")
                        )
                    }

                    val tagHeaderAndChips: @Composable () -> Unit = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Tag, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(14.dp))
                            Text(
                                text = "#Tags (${tagsWithCounts.size}):",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        if (tagsWithCounts.size > 12) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        showAllTags = !showAllTags
                                        if (!showAllTags) tagSearchQuery = ""
                                    }
                                    .testTag("vocab_topic_tags_toggle_button")
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(tokens.pillRadius),
                                    color = if (showAllTags) colors.tealLight else colors.surface,
                                    border = BorderStroke(0.9.dp, colors.teal.copy(alpha = 0.6f)),
                                    modifier = Modifier.heightIn(min = 34.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = if (showAllTags) "Show fewer" else "All Tags (${tagsWithCounts.size})",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.tealDark,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                        visibleTags.forEach { (tag, count) ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .heightIn(min = tokens.minTouchTarget)
                                    .clickable { onOpenTagFilter(tag) }
                                    .testTag("vocab_topic_tag_chip_${tag.lowercase()}")
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(tokens.pillRadius),
                                    color = colors.surfaceVariant,
                                    border = BorderStroke(0.75.dp, colors.borderLight),
                                    modifier = Modifier.heightIn(min = 34.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "#$tag ($count)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.inkBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showAllTags || tagSearchQuery.isNotBlank()) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vocab_topic_tags_strip"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            tagHeaderAndChips()
                        }
                        if (visibleTags.isEmpty()) {
                            Text(
                                text = "No #tags match \"$tagSearchQuery\".",
                                fontSize = 11.5.sp,
                                color = colors.inkMuted
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .testTag("vocab_topic_tags_strip"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            tagHeaderAndChips()
                        }
                    }
                }
            }

            if (sectionExpanded) {
                if (folderTree.roots.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(0.7.dp, colors.borderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No topic folders yet. Tap \"AI Categorize\" to batch-sort words into 1–${VocabularyFolderPathHelper.MAX_FOLDER_DEPTH} level topics with #tags, or create folders manually.",
                            fontSize = 12.sp,
                            color = colors.inkMuted,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // [DEPRECATED 2026-12-01] Reason: expandedNodeIds.toMap() allocated a full map on every recomposition. Switched to derivedStateOf keyed on SnapshotStateMap reads. Restore if: plain Map key is preferred.
                        val visibleNodes by remember(folderTree, expandedNodeIds) {
                            derivedStateOf { buildVisibleTreeNodes(folderTree, expandedNodeIds) }
                        }
                        visibleNodes.forEach { node ->
                            val isNodeExpanded = expandedNodeIds[node.folder.id] ?: (node.depth == 0)
                            TopicFolderNodeRow(
                                node = node,
                                isExpanded = isNodeExpanded,
                                colors = colors,
                                onToggleExpand = { expandedNodeIds[node.folder.id] = !isNodeExpanded },
                                onOpenCumulative = { onOpenFolder(node.folder.id, true) },
                                onOpenDirectOnly = { onOpenFolder(node.folder.id, false) },
                                onAiSubcategorize = { onOpenAiSubcategorize(node.folder.id) },
                                onAddChildFolder = { showCreateDialogParentId = node.folder.id to node.breadcrumbDisplay },
                                onRename = { pendingRenameNode = node },
                                onDelete = { pendingDeleteNode = node }
                            )
                        }
                    }
                }
            }
        }
    }

    showCreateDialogParentId?.let { (parentId, parentDisplay) ->
        CreateOrEditVocabFolderDialog(
            title = if (parentId == null) "New $language Topic Folder" else "Add Sub-folder",
            subtitle = if (parentId == null) {
                "Use \" > \" for 2-level paths (e.g. Food & Drink > Fruits). Max ${VocabularyFolderPathHelper.MAX_FOLDER_DEPTH} levels; use #tags for finer distinctions."
            } else {
                "Creating child folder inside \"$parentDisplay\" (max ${VocabularyFolderPathHelper.MAX_FOLDER_DEPTH} levels; use #tags for finer distinctions)"
            },
            initialNameOrPath = "",
            initialDescription = "",
            fieldLabel = if (parentId == null) "Folder name or path" else "Sub-folder name or path",
            colors = colors,
            onDismiss = { showCreateDialogParentId = null },
            onSave = { pathInput, descInput ->
                onCreateFolderPath(pathInput, descInput, parentId)
                showCreateDialogParentId = null
            }
        )
    }

    pendingRenameNode?.let { target ->
        CreateOrEditVocabFolderDialog(
            title = "Edit Folder \"${target.folder.name}\"",
            subtitle = "Breadcrumb: ${target.breadcrumbDisplay}",
            initialNameOrPath = target.folder.name,
            initialDescription = target.folder.description,
            fieldLabel = "Folder name",
            colors = colors,
            onDismiss = { pendingRenameNode = null },
            onSave = { newName, newDesc ->
                onRenameFolder(target.folder.id, newName, newDesc)
                pendingRenameNode = null
            }
        )
    }

    pendingDeleteNode?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNode = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            shape = RoundedCornerShape(tokens.dialogRadius),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp)
                .testTag("vocab_delete_topic_folder_dialog"),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Delete \"${target.folder.name}\"?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    buildString {
                        append("Removes topic folder \"${target.breadcrumbDisplay}\"")
                        if (target.childCount > 0) {
                            val subLabel = if (target.subFolderIds.size == 1) "1 sub-folder" else "${target.subFolderIds.size} sub-folders"
                            append(" and its $subLabel")
                        }
                        append(". All words remain safely stored in their A1–C2 decks with full SM-2 review history.")
                    },
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFolder(target.folder.id)
                        pendingDeleteNode = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.badgeDangerBg,
                        contentColor = colors.badgeDangerText
                    ),
                    modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                ) { Text("Delete Folder", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteNode = null },
                    modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                ) { Text("Cancel", color = colors.inkMuted) }
            }
        )
    }

    if (showConsolidateConfirm && consolidationPreview != null && consolidationPreview.totalFoldersToConsolidate > 0) {
        AlertDialog(
            onDismissRequest = { showConsolidateConfirm = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            shape = RoundedCornerShape(tokens.dialogRadius),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 500.dp)
                .testTag("vocab_consolidate_confirm_dialog"),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = {
                Text(
                    text = "Consolidate ${consolidationPreview.totalFoldersToConsolidate} Micro Sub-folders?",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Sub-folders with fewer than ${consolidationPreview.minWordsThreshold} words will be merged into their parent Topic folder and preserved as searchable #tags on ${consolidationPreview.totalWordsToRetag} ${if (consolidationPreview.totalWordsToRetag == 1) "word" else "words"}. A1–C2 decks and SM-2 history are never modified.",
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        consolidationPreview.items.take(8).forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${item.breadcrumbDisplay} (${item.wordCount}w) → ${item.targetAncestorDisplay} + #${item.tagName}",
                                    fontSize = 11.5.sp,
                                    color = colors.inkBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                        if (consolidationPreview.items.size > 8) {
                            val moreCount = consolidationPreview.items.size - 8
                            Text(
                                text = "…and $moreCount more ${if (moreCount == 1) "sub-folder" else "sub-folders"}",
                                fontSize = 11.sp,
                                color = colors.inkMuted
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConsolidateMicroFolders()
                        showConsolidateConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryButtonBg,
                        contentColor = colors.primaryButtonText
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vocab_consolidate_confirm_button")
                ) {
                    Text("Consolidate & Tag", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConsolidateConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        )
    }
}

private fun buildVisibleTreeNodes(
    tree: CompiledVocabularyFolderTree,
    expandedMap: Map<String, Boolean>
): List<VocabularyFolderNodeSummary> {
    val result = mutableListOf<VocabularyFolderNodeSummary>()
    fun walk(node: VocabularyFolderNodeSummary) {
        result.add(node)
        val isExpanded = expandedMap[node.folder.id] ?: (node.depth == 0)
        if (isExpanded) {
            tree.childrenByParentId[node.folder.id].orEmpty().forEach { child ->
                walk(child)
            }
        }
    }
    tree.roots.forEach { walk(it) }
    return result
}

@Composable
private fun TopicFolderNodeRow(
    node: VocabularyFolderNodeSummary,
    isExpanded: Boolean,
    colors: ExamColorPalette,
    onToggleExpand: () -> Unit,
    onOpenCumulative: () -> Unit,
    onOpenDirectOnly: () -> Unit,
    onAiSubcategorize: () -> Unit,
    onAddChildFolder: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = ExamTheme.tokens
    var menuExpanded by remember { mutableStateOf(false) }
    val indentDp = (node.depth.coerceAtMost(5) * 14).dp
    val canAddChild = node.depth + 1 < VocabularyFolderPathHelper.MAX_FOLDER_DEPTH

    Surface(
        onClick = onOpenCumulative,
        shape = RoundedCornerShape(tokens.cardRadius),
        color = if (node.depth == 0) colors.surfaceVariant.copy(alpha = 0.55f) else tokens.cardContainerColor(colors),
        border = tokens.cardBorderStroke(colors),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = indentDp)
            .testTag("vocab_topic_folder_${node.folder.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (node.childCount > 0) {
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                        contentDescription = if (isExpanded) "Collapse ${node.folder.name}" else "Expand ${node.folder.name}",
                        tint = colors.inkMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.tealLight.copy(alpha = 0.65f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (node.depth == 0) Icons.Default.Folder else Icons.Default.SubdirectoryArrowRight,
                                contentDescription = null,
                                tint = colors.tealDark,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = node.folder.name,
                    fontSize = if (node.depth == 0) 14.sp else 13.sp,
                    fontWeight = if (node.depth == 0) FontWeight.Bold else FontWeight.SemiBold,
                    color = colors.inkBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                // [DEPRECATED 2026-12-01] Reason: Replaced mechanical "word(s)"/"sub-folder(s)" with grammatical singular/plural labels. Restore if: static "(s)" strings are desired.
                val wordUnit = if (node.cumulativeUniqueWords == 1) "word" else "words"
                val subUnit = if (node.childCount == 1) "sub-folder" else "sub-folders"
                val countSummary = if (node.childCount > 0 && node.directUniqueWords > 0 && node.directUniqueWords != node.cumulativeUniqueWords) {
                    "${node.directUniqueWords} direct • ${node.cumulativeUniqueWords} total (${node.childCount} sub)"
                } else if (node.childCount > 0) {
                    "${node.cumulativeUniqueWords} $wordUnit • ${node.childCount} $subUnit"
                } else {
                    "${node.cumulativeUniqueWords} $wordUnit"
                }
                Text(
                    text = countSummary,
                    fontSize = 11.sp,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (node.dueCount > 0) {
                // [DEPRECATED 2026-12-01] Reason: Replaced amber-on-amberLight with higher-contrast badgeWarningText on badgeWarningBg. Restore if: theme token mapping reverts.
                Surface(shape = RoundedCornerShape(6.dp), color = colors.badgeWarningBg) {
                    Text(
                        text = "${node.dueCount} Due",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.badgeWarningText,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vocab_topic_folder_menu_${node.folder.id}")
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "${node.folder.name} actions", tint = colors.inkMuted)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Open Words (${node.cumulativeUniqueWords})") },
                        leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null, tint = colors.tealDark) },
                        onClick = { menuExpanded = false; onOpenCumulative() }
                    )
                    if (node.childCount > 0) {
                        DropdownMenuItem(
                            text = { Text("Direct Words Only (${node.directUniqueWords})") },
                            leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null, tint = colors.inkMuted) },
                            onClick = { menuExpanded = false; onOpenDirectOnly() }
                        )
                    }
                    if (node.cumulativeUniqueWords > 0 && canAddChild) {
                        DropdownMenuItem(
                            text = { Text("AI Sub-categorize Children") },
                            leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = colors.amber) },
                            onClick = { menuExpanded = false; onAiSubcategorize() }
                        )
                    }
                    if (canAddChild) {
                        DropdownMenuItem(
                            text = { Text("Add Sub-folder") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = colors.teal) },
                            onClick = { menuExpanded = false; onAddChildFolder() }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Rename / Edit") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = colors.inkBold) },
                        onClick = { menuExpanded = false; onRename() }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Delete Folder", color = colors.red) },
                        leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = colors.red) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBadgeChip(label: String, bg: Color, fg: Color) {
    val tokens = ExamTheme.tokens
    Surface(shape = RoundedCornerShape(tokens.pillRadius), color = bg) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun CreateOrEditVocabFolderDialog(
    title: String,
    subtitle: String,
    initialNameOrPath: String,
    initialDescription: String,
    fieldLabel: String,
    colors: ExamColorPalette,
    onDismiss: () -> Unit,
    onSave: (nameOrPath: String, description: String) -> Unit
) {
    val tokens = ExamTheme.tokens
    var nameInput by remember(initialNameOrPath) { mutableStateOf(initialNameOrPath) }
    var descInput by remember(initialDescription) { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        shape = RoundedCornerShape(tokens.dialogRadius),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .widthIn(max = 480.dp)
            .testTag("vocab_topic_folder_editor_dialog"),
        containerColor = colors.surface,
        titleContentColor = colors.inkBold,
        textContentColor = colors.ink,
        title = { Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, fontSize = 12.sp, color = colors.inkMuted, lineHeight = 16.sp)
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(fieldLabel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.teal,
                        unfocusedBorderColor = colors.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vocab_topic_folder_name_input")
                )
                OutlinedTextField(
                    value = descInput,
                    onValueChange = { descInput = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.teal,
                        unfocusedBorderColor = colors.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (nameInput.isNotBlank()) onSave(nameInput.trim(), descInput.trim()) },
                enabled = nameInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryButtonBg,
                    contentColor = colors.primaryButtonText
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("vocab_topic_folder_save_button")
            ) { Text("Save", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel", color = colors.inkMuted) }
        }
    )
}
