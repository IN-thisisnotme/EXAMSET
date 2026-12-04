package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.model.CompiledVocabularyFolderTree
import com.example.model.VocabularyFolderNodeSummary
import com.example.model.VocabularyFolderPathHelper
import com.example.ui.components.AdaptiveSingleLineSearchField
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.SingleLineEllipsizedPlaceholder
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.util.CategorizationQueueStats
import com.example.util.MicroFolderConsolidationPreview
import java.util.Locale

@Composable
internal fun SpecialTopicsEntryCard(
    language: String,
    folderTree: CompiledVocabularyFolderTree,
    queueStats: CategorizationQueueStats,
    colors: ExamColorPalette,
    onOpenTopicsHub: () -> Unit,
    onOpenAiCategorize: () -> Unit
) {
    val tokens = ExamTheme.tokens
    val parentCount = folderTree.roots.size
    val totalFoldersCount = folderTree.allNodesOrdered.size
    val progressFraction = if (queueStats.totalUniqueWords > 0) {
        (queueStats.categorizedWords.toFloat() / queueStats.totalUniqueWords.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        onClick = onOpenTopicsHub,
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = tokens.cardBorderStroke(colors, highlighted = true, highlightColor = colors.teal.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vocab_special_topics_entry_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.tealLight,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = "Special Topics",
                            tint = colors.tealDark,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Special Topics",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (parentCount == 0) {
                            "Organize $language by topic & child sub-folders"
                        } else {
                            val topicUnit = if (parentCount == 1) "topic" else "topics"
                            val folderUnit = if (totalFoldersCount == 1) "folder" else "folders"
                            "$parentCount parent $topicUnit • $totalFoldersCount $folderUnit total"
                        },
                        fontSize = 11.5.sp,
                        color = colors.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open Special Topics",
                    tint = colors.tealDark,
                    modifier = Modifier.size(22.dp)
                )
            }

            if (queueStats.totalUniqueWords > 0) {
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
                    Surface(shape = RoundedCornerShape(tokens.pillRadius), color = colors.tealLight) {
                        Text(
                            text = "${queueStats.categorizedWords}/${queueStats.totalUniqueWords} Categorized",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.tealDark,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (queueStats.remainingEligibleWords > 0) {
                        Surface(
                            onClick = onOpenAiCategorize,
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = colors.surfaceVariant,
                            border = BorderStroke(0.75.dp, colors.border),
                            modifier = Modifier.heightIn(min = 32.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = colors.amber, modifier = Modifier.size(12.dp))
                                Text(
                                    text = "AI Sort (${queueStats.remainingEligibleWords})",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    if (queueStats.excludedWords > 0) {
                        Surface(shape = RoundedCornerShape(tokens.pillRadius), color = colors.badgeWarningBg) {
                            Text(
                                text = "${queueStats.excludedWords} Locked",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.badgeWarningText,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VocabularyTopicsHubScreen(
    language: String,
    folderTree: CompiledVocabularyFolderTree,
    queueStats: CategorizationQueueStats,
    consolidationPreview: MicroFolderConsolidationPreview?,
    tagsWithCounts: List<Pair<String, Int>>,
    onBack: () -> Unit,
    onOpenFolder: (folderId: String, includeSubfolders: Boolean) -> Unit,
    onOpenTagFilter: (tag: String) -> Unit,
    onConsolidateMicroFolders: () -> Unit,
    onOpenAiCategorize: () -> Unit,
    onOpenDiscardedManager: () -> Unit,
    onOpenAiSubcategorize: (folderId: String) -> Unit,
    onCreateFolderPath: (rawPath: String, description: String, parentFolderId: String?) -> Unit,
    onRenameFolder: (folderId: String, newName: String, description: String) -> Unit,
    onDeleteFolder: (folderId: String) -> Unit,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() }
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    var folderQuery by rememberSaveable(language) { mutableStateOf("") }
    var showAllTags by rememberSaveable(language) { mutableStateOf(false) }
    var tagSearchQuery by rememberSaveable(language) { mutableStateOf("") }
    var showCreateDialogParentId by remember { mutableStateOf<Pair<String?, String>?>(null) }
    var pendingRenameNode by remember { mutableStateOf<VocabularyFolderNodeSummary?>(null) }
    var pendingDeleteNode by remember { mutableStateOf<VocabularyFolderNodeSummary?>(null) }
    var showConsolidateConfirm by remember { mutableStateOf(false) }

    val filteredRoots = remember(folderTree.roots, folderTree.childrenByParentId, folderQuery) {
        val q = folderQuery.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) {
            folderTree.roots
        } else {
            folderTree.roots.filter { root ->
                val children = folderTree.childrenByParentId[root.folder.id].orEmpty()
                root.folder.name.lowercase(Locale.ROOT).contains(q) ||
                    root.folder.description.lowercase(Locale.ROOT).contains(q) ||
                    children.any { it.folder.name.lowercase(Locale.ROOT).contains(q) }
            }
        }
    }

    val filteredTags = remember(tagsWithCounts, tagSearchQuery) {
        val q = tagSearchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) tagsWithCounts
        else tagsWithCounts.filter { (tag, _) -> tag.lowercase(Locale.ROOT).contains(q) }
    }
    val visibleTags = remember(filteredTags, showAllTags, tagSearchQuery) {
        if (showAllTags || tagSearchQuery.isNotBlank()) filteredTags
        else filteredTags.take(12)
    }

    val progressFraction = if (queueStats.totalUniqueWords > 0) {
        (queueStats.categorizedWords.toFloat() / queueStats.totalUniqueWords.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = colors.surface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vocab_topics_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to $language", tint = colors.inkBold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Special Topics",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$language • ${folderTree.roots.size} topic folders",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { showCreateDialogParentId = null to "" },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    border = BorderStroke(0.9.dp, colors.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .heightIn(min = 48.dp)
                        .testTag("vocab_topics_new_folder_button")
                ) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("New", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }

        val listState = rememberRouteLazyListState(
            memory = scrollMemory,
            routeKey = "vocab:topics:$language",
            filterSignature = folderQuery
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize()
                    .padding(horizontal = tokens.cardPaddingHorizontal),
                contentPadding = PaddingValues(vertical = tokens.spacingSm),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
            ) {
                item(key = "topics_controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)) {
                        AdaptiveSingleLineSearchField(
                            value = folderQuery,
                            onValueChange = { folderQuery = it },
                            placeholderText = "Filter topic folders or child sub-folders...",
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vocab_topics_search_input")
                        )

                        if (queueStats.totalUniqueWords > 0) {
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                color = colors.teal,
                                trackColor = colors.borderLight,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                            )
                        }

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
                                    .heightIn(min = 48.dp)
                                    .testTag("vocab_topics_ai_categorize_button")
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
                                    modifier = Modifier.heightIn(min = 48.dp)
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
                                    modifier = Modifier.heightIn(min = 48.dp)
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
                            if (showAllTags || tagSearchQuery.isNotBlank()) {
                                OutlinedTextField(
                                    value = tagSearchQuery,
                                    onValueChange = { tagSearchQuery = it },
                                    placeholder = {
                                        SingleLineEllipsizedPlaceholder("Filter ${tagsWithCounts.size} #tags...", fontSizeSp = 12f)
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.Search, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(17.dp))
                                    },
                                    trailingIcon = {
                                        if (tagSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { tagSearchQuery = "" }, modifier = Modifier.size(48.dp)) {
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
                                )
                            }

                            val tagStripContent: @Composable () -> Unit = {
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
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(tokens.pillRadius),
                                            color = if (showAllTags) colors.tealLight else colors.surface,
                                            border = BorderStroke(0.9.dp, colors.teal.copy(alpha = 0.6f))
                                        ) {
                                            Text(
                                                text = if (showAllTags) "Show fewer" else "All (${tagsWithCounts.size})",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.tealDark,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                visibleTags.forEach { (tag, count) ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable { onOpenTagFilter(tag) }
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(tokens.pillRadius),
                                            color = colors.surfaceVariant,
                                            border = BorderStroke(0.75.dp, colors.borderLight)
                                        ) {
                                            Text(
                                                text = "#$tag ($count)",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.inkBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (showAllTags || tagSearchQuery.isNotBlank()) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) { tagStripContent() }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) { tagStripContent() }
                            }
                        }
                    }
                }

                if (filteredRoots.isEmpty()) {
                    item(key = "topics_empty") {
                        Card(
                            shape = RoundedCornerShape(tokens.cardRadius),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(0.8.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (folderQuery.isBlank()) "No topic folders yet" else "No topic folders match \"$folderQuery\"",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                                Text(
                                    text = "Create a parent folder (like Science, Travel, or Food & Drink) or run AI Categorize to organize your $language words into browsable folders and child sub-folders.",
                                    fontSize = 12.sp,
                                    color = colors.inkMuted,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                } else {
                    items(filteredRoots, key = { it.folder.id }) { node ->
                        ParentTopicFolderCard(
                            node = node,
                            colors = colors,
                            onOpen = { onOpenFolder(node.folder.id, true) },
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

    showCreateDialogParentId?.let { (parentId, parentDisplay) ->
        TopicFolderEditorDialog(
            title = if (parentId == null) "New $language Topic Folder" else "Add Sub-folder",
            subtitle = if (parentId == null) {
                "Use \" > \" for 2-level paths (e.g. Food & Drink > Fruits). Max ${VocabularyFolderPathHelper.MAX_FOLDER_DEPTH} levels."
            } else {
                "Creating child folder inside \"$parentDisplay\"."
            },
            initialNameOrPath = "",
            initialDescription = "",
            fieldLabel = if (parentId == null) "Folder name or path" else "Sub-folder name",
            colors = colors,
            onDismiss = { showCreateDialogParentId = null },
            onSave = { pathInput, descInput ->
                onCreateFolderPath(pathInput, descInput, parentId)
                showCreateDialogParentId = null
            }
        )
    }

    pendingRenameNode?.let { target ->
        TopicFolderEditorDialog(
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
                .widthIn(max = 460.dp),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Delete \"${target.folder.name}\"?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    buildString {
                        append("Removes topic folder \"${target.breadcrumbDisplay}\"")
                        if (target.childCount > 0) {
                            append(" and its ${target.subFolderIds.size} sub-folder(s)")
                        }
                        append(". All words remain safely stored in their A1–C2 decks.")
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
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Delete Folder", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteNode = null },
                    modifier = Modifier.heightIn(min = 48.dp)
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
                .widthIn(max = 500.dp),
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
                Text(
                    text = "Sub-folders with fewer than ${consolidationPreview.minWordsThreshold} words will be merged into their parent Topic folder and preserved as searchable #tags on ${consolidationPreview.totalWordsToRetag} word(s).",
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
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
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Consolidate & Tag", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConsolidateConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel", color = colors.inkMuted) }
            }
        )
    }
}

@Composable
private fun ParentTopicFolderCard(
    node: VocabularyFolderNodeSummary,
    colors: ExamColorPalette,
    onOpen: () -> Unit,
    onOpenDirectOnly: () -> Unit,
    onAiSubcategorize: () -> Unit,
    onAddChildFolder: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = ExamTheme.tokens
    var menuExpanded by remember { mutableStateOf(false) }
    val canAddChild = node.depth + 1 < VocabularyFolderPathHelper.MAX_FOLDER_DEPTH
    val wordUnit = if (node.cumulativeUniqueWords == 1) "word" else "words"
    val subUnit = if (node.childCount == 1) "child folder" else "child folders"
    val subtitle = if (node.childCount > 0) {
        "${node.cumulativeUniqueWords} $wordUnit • ${node.childCount} $subUnit"
    } else {
        "${node.cumulativeUniqueWords} $wordUnit"
    }

    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(tokens.cardBorderWidth, colors.border),
        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vocab_parent_topic_card_${node.folder.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.tealLight.copy(alpha = 0.75f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (node.childCount > 0) Icons.Default.FolderOpen else Icons.Default.Folder,
                        contentDescription = null,
                        tint = colors.tealDark,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = node.folder.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (node.folder.description.isNotBlank()) {
                    Text(
                        text = node.folder.description,
                        fontSize = 11.sp,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (node.dueCount > 0) {
                Surface(shape = RoundedCornerShape(6.dp), color = colors.badgeWarningBg) {
                    Text(
                        text = "${node.dueCount} Due",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.badgeWarningText,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "${node.folder.name} actions", tint = colors.inkMuted)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Open Topic (${node.cumulativeUniqueWords})") },
                        leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null, tint = colors.tealDark) },
                        onClick = { menuExpanded = false; onOpen() }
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

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Open ${node.folder.name}",
                tint = colors.inkMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun TopicFolderEditorDialog(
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
            .widthIn(max = 480.dp),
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
                    modifier = Modifier.fillMaxWidth()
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
                modifier = Modifier.heightIn(min = 48.dp)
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
