package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.FlashcardSrsState
import com.example.model.VocabularyCategorizationExclusion
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntryFolderLink
import com.example.model.VocabularyFolder
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.util.CategorizationApplyOutcome
import com.example.util.CategorizationParsePreview
import com.example.util.CategorizedAssignmentPreview
import com.example.util.UncategorizableDecisionPreview
import com.example.util.VocabularyCategorizationEngine
import com.example.util.VocabularyEngine
import java.util.Locale

@Composable
fun VocabularyCategorizationDialog(
    language: String,
    decks: List<VocabularyDeck>,
    folders: List<VocabularyFolder>,
    links: List<VocabularyEntryFolderLink>,
    srsByDeck: Map<String, Map<String, FlashcardSrsState>>,
    exclusions: List<VocabularyCategorizationExclusion>,
    approvedRecheckEntryIds: Set<String>,
    subcategorizeParentFolderId: String? = null,
    initialTab: Int = 0, // 0 = AI Organizer, 1 = Discarded Locks
    onDismiss: () -> Unit,
    onUnlockRecheckForEntries: (Set<String>) -> Unit,
    onApplyPlan: (
        acceptedAssignments: List<CategorizedAssignmentPreview>,
        acceptedDiscards: List<UncategorizableDecisionPreview>,
        parentFolderId: String?
    ) -> CategorizationApplyOutcome,
    onRemoveExclusion: (exclusionId: String) -> Unit,
    onClearAllLanguageExclusions: () -> Unit
) {
    val colors = ExamTheme.colors
    val clipboard = LocalClipboardManager.current

    var activeTab by remember(initialTab, subcategorizeParentFolderId) {
        mutableIntStateOf(if (subcategorizeParentFolderId != null) 0 else initialTab)
    }
    var wizardStep by remember(language, subcategorizeParentFolderId) { mutableIntStateOf(0) }
    var batchSize by remember { mutableIntStateOf(VocabularyCategorizationEngine.DEFAULT_BATCH_SIZE) }
    var includeChildSubfolderWords by remember { mutableStateOf(false) }

    var promptCopiedBanner by remember { mutableStateOf(false) }
    var rawJsonInput by remember { mutableStateOf("") }
    var parsePreview by remember { mutableStateOf<CategorizationParsePreview?>(null) }
    var lastApplyOutcome by remember { mutableStateOf<CategorizationApplyOutcome?>(null) }

    val acceptedCategorizedMap = remember { mutableStateMapOf<String, Boolean>() }
    val editedPathByEntryId = remember { mutableStateMapOf<String, String>() }
    val moveFromParentByEntryId = remember { mutableStateMapOf<String, Boolean>() }
    val acceptedDiscardMap = remember { mutableStateMapOf<String, Boolean>() }
    val rescuedFolderPathByEntryId = remember { mutableStateMapOf<String, String>() }
    var editingEntryId by remember { mutableStateOf<String?>(null) }

    val folderTree = remember(language, decks, folders, links, srsByDeck) {
        VocabularyEngine.compileVocabularyFolderTree(
            language = language,
            decks = decks,
            folders = folders,
            links = links,
            srsByDeck = srsByDeck
        )
    }

    val languageExclusions = remember(language, exclusions) {
        val cleanLang = language.trim().ifBlank { "English" }
        exclusions.filter { it.language.trim().ifBlank { "English" }.equals(cleanLang, ignoreCase = true) }
    }
    val languageDecks = remember(language, decks) {
        val cleanLang = language.trim().ifBlank { "English" }
        decks.filter { it.language.trim().ifBlank { "English" }.equals(cleanLang, ignoreCase = true) }
    }

    val subcatBatch = remember(
        subcategorizeParentFolderId, language, decks, folders, links, batchSize, includeChildSubfolderWords
    ) {
        subcategorizeParentFolderId?.let { pid ->
            VocabularyCategorizationEngine.buildSubcategorizationBatch(
                language = language,
                parentFolderId = pid,
                decks = decks,
                folders = folders,
                links = links,
                batchSize = batchSize,
                includeChildSubfolderWords = includeChildSubfolderWords
            )
        }
    }

    val generalBatch = remember(
        subcategorizeParentFolderId, language, decks, folders, links, exclusions, batchSize, approvedRecheckEntryIds
    ) {
        if (subcategorizeParentFolderId != null) null
        else VocabularyCategorizationEngine.buildCategorizationBatch(
            language = language,
            decks = decks,
            folders = folders,
            links = links,
            exclusions = exclusions,
            batchSize = batchSize,
            recheckApprovedEntryIds = approvedRecheckEntryIds
        )
    }

    val currentBatchEntries = subcatBatch?.batchEntries ?: generalBatch?.batchEntries.orEmpty()
    val compiledPrompt = remember(
        subcatBatch, generalBatch, folderTree, language
    ) {
        if (subcatBatch != null) {
            VocabularyCategorizationEngine.buildSubcategorizationPrompt(
                language = language,
                parentNode = subcatBatch.parentNode,
                existingChildFolders = subcatBatch.existingChildFolders,
                batchEntries = subcatBatch.batchEntries
            )
        } else {
            VocabularyCategorizationEngine.buildCategorizationPrompt(
                language = language,
                batchEntries = generalBatch?.batchEntries.orEmpty(),
                existingFoldersTree = folderTree.allNodesOrdered
            )
        }
    }

    fun runParseAndPopulatePreview(jsonText: String) {
        val preview = VocabularyCategorizationEngine.parseCategorizationResponse(
            rawResponse = jsonText,
            batchEntries = currentBatchEntries,
            language = language,
            existingFolders = folders,
            existingExclusions = exclusions,
            subcategorizeParent = subcatBatch?.parentNode
        )
        parsePreview = preview
        lastApplyOutcome = null
        acceptedCategorizedMap.clear()
        editedPathByEntryId.clear()
        moveFromParentByEntryId.clear()
        acceptedDiscardMap.clear()
        rescuedFolderPathByEntryId.clear()
        editingEntryId = null

        preview.categorizedItems.forEach { item ->
            acceptedCategorizedMap[item.entry.id] = true
            editedPathByEntryId[item.entry.id] = item.resolvedPaths.joinToString("; ") { it.displayPath }
            moveFromParentByEntryId[item.entry.id] = item.moveFromParent
        }
        preview.discardedItems.forEach { item ->
            acceptedDiscardMap[item.entry.id] = true
            rescuedFolderPathByEntryId[item.entry.id] = ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BackHandler {
            when {
                activeTab == 1 -> activeTab = 0
                wizardStep == 1 -> wizardStep = 0
                else -> onDismiss()
            }
        }

        Surface(
            color = colors.background,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("vocab_categorization_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Surface(color = colors.surface, shadowElevation = 1.dp) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (wizardStep == 1 && activeTab == 0) wizardStep = 0 else onDismiss()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("vocab_cat_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.inkBold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (subcatBatch != null) {
                                        "AI Sub-categorize • ${subcatBatch.parentNode.folder.name}"
                                    } else {
                                        "$language • AI Topic Organizer"
                                    },
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.inkBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (subcatBatch != null) {
                                        "Parent: ${subcatBatch.parentNode.breadcrumbDisplay} • ${subcatBatch.totalCandidateWords} candidate(s)"
                                    } else {
                                        val s = generalBatch?.stats
                                        "${s?.categorizedWords ?: 0}/${s?.totalUniqueWords ?: 0} categorized • ${s?.remainingEligibleWords ?: 0} queued"
                                    },
                                    fontSize = 11.5.sp,
                                    color = colors.inkMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (subcatBatch == null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    0 to "AI Organizer",
                                    1 to "Discarded (${languageExclusions.size})"
                                ).forEach { (idx, label) ->
                                    val selected = activeTab == idx
                                    Surface(
                                        onClick = { activeTab = idx },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (selected) colors.tealLight else colors.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(if (selected) 1.1.dp else 0.7.dp, if (selected) colors.teal else colors.border),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("vocab_cat_tab_$idx")
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                            Text(
                                                text = label,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) colors.tealDark else colors.inkBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeTab == 1 && subcatBatch == null) {
                    VocabularyDiscardLockPanel(
                        language = language,
                        exclusions = languageExclusions,
                        languageDecks = languageDecks,
                        approvedRecheckEntryIds = approvedRecheckEntryIds,
                        colors = colors,
                        onUnlockRecheckForEntries = { entryIds ->
                            onUnlockRecheckForEntries(entryIds)
                            activeTab = 0
                            wizardStep = 0
                            promptCopiedBanner = false
                            parsePreview = null
                            lastApplyOutcome = null
                        },
                        onRemoveExclusion = onRemoveExclusion,
                        onClearAllForLanguage = onClearAllLanguageExclusions,
                        modifier = Modifier
                            .weight(1f)
                            .padding(16.dp)
                    )
                } else {
                    // Stepper bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0 to "1. Batch & Prompt", 1 to "2. Paste & Review Diff").forEach { (stepIdx, label) ->
                            val active = wizardStep == stepIdx
                            Surface(
                                onClick = { wizardStep = stepIdx },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) colors.teal else colors.surface,
                                border = BorderStroke(0.9.dp, if (active) colors.teal else colors.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("vocab_cat_step_$stepIdx")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else colors.inkBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    if (wizardStep == 0) {
                        OrganizerPromptStep(
                            language = language,
                            batchEntriesSize = currentBatchEntries.size,
                            batchWordsPreview = currentBatchEntries.map { it.word },
                            batchSize = batchSize,
                            onChangeBatchSize = { batchSize = it },
                            generalBatchStats = generalBatch?.stats,
                            skippedExcluded = generalBatch?.skippedExcludedCount ?: 0,
                            approvedRecheckUsedCount = generalBatch?.approvedRecheckUsedIds?.size ?: 0,
                            subcatIncludeChildren = includeChildSubfolderWords,
                            subcatAutoExpanded = subcatBatch?.autoExpandedSubtree == true,
                            isSubcategorizeMode = subcatBatch != null,
                            onToggleSubcatIncludeChildren = { includeChildSubfolderWords = it },
                            existingFoldersCount = if (subcatBatch != null) subcatBatch.existingChildFolders.size else folderTree.allNodesOrdered.size,
                            promptCopiedBanner = promptCopiedBanner,
                            colors = colors,
                            onCopyPrompt = {
                                clipboard.setText(AnnotatedString(compiledPrompt))
                                promptCopiedBanner = true
                            },
                            onProceedToPaste = { wizardStep = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp)
                        )
                    } else {
                        OrganizerReviewStep(
                            rawJsonInput = rawJsonInput,
                            onRawJsonChange = { rawJsonInput = it },
                            parsePreview = parsePreview,
                            lastApplyOutcome = lastApplyOutcome,
                            remainingAfterApply = generalBatch?.stats?.remainingEligibleWords ?: 0,
                            isSubcategorizeMode = subcatBatch != null,
                            parentFolderName = subcatBatch?.parentNode?.folder?.name.orEmpty(),
                            acceptedCategorizedMap = acceptedCategorizedMap,
                            editedPathByEntryId = editedPathByEntryId,
                            moveFromParentByEntryId = moveFromParentByEntryId,
                            acceptedDiscardMap = acceptedDiscardMap,
                            rescuedFolderPathByEntryId = rescuedFolderPathByEntryId,
                            editingEntryId = editingEntryId,
                            onToggleEditingEntry = { id -> editingEntryId = if (editingEntryId == id) null else id },
                            colors = colors,
                            onPasteFromClipboard = {
                                val text = clipboard.getText()?.text.orEmpty()
                                if (text.isNotBlank()) {
                                    rawJsonInput = text
                                    runParseAndPopulatePreview(text)
                                }
                            },
                            onParsePreview = { runParseAndPopulatePreview(rawJsonInput) },
                            onApplyPlan = {
                                val preview = parsePreview ?: return@OrganizerReviewStep
                                val finalAssignments = mutableListOf<CategorizedAssignmentPreview>()
                                preview.categorizedItems.forEach { item ->
                                    if (acceptedCategorizedMap[item.entry.id] == true) {
                                        val rawEdited = editedPathByEntryId[item.entry.id]?.trim().orEmpty()
                                        val splitPaths = rawEdited.split(";").map { it.trim() }.filter { it.isNotBlank() }
                                        val resolved = if (splitPaths.isEmpty()) {
                                            item.resolvedPaths
                                        } else {
                                            VocabularyCategorizationEngine.resolveFolderPathsPreview(
                                                rawPaths = splitPaths,
                                                language = language,
                                                existingFolders = folders,
                                                subcategorizeParent = subcatBatch?.parentNode
                                            )
                                        }
                                        if (resolved.isNotEmpty()) {
                                            finalAssignments.add(
                                                item.copy(
                                                    resolvedPaths = resolved,
                                                    moveFromParent = moveFromParentByEntryId[item.entry.id] ?: item.moveFromParent
                                                )
                                            )
                                        }
                                    }
                                }
                                val finalDiscards = mutableListOf<UncategorizableDecisionPreview>()
                                preview.discardedItems.forEach { item ->
                                    val rescuedPath = rescuedFolderPathByEntryId[item.entry.id]?.trim().orEmpty()
                                    if (rescuedPath.isNotBlank()) {
                                        val resolved = VocabularyCategorizationEngine.resolveFolderPathsPreview(
                                            rawPaths = listOf(rescuedPath),
                                            language = language,
                                            existingFolders = folders,
                                            subcategorizeParent = subcatBatch?.parentNode
                                        )
                                        if (resolved.isNotEmpty()) {
                                            finalAssignments.add(
                                                CategorizedAssignmentPreview(
                                                    entry = item.entry,
                                                    resolvedPaths = resolved,
                                                    moveFromParent = subcatBatch != null,
                                                    matchSource = "manual-rescue"
                                                )
                                            )
                                        }
                                    } else if (acceptedDiscardMap[item.entry.id] == true) {
                                        finalDiscards.add(item)
                                    }
                                }
                                lastApplyOutcome = onApplyPlan(finalAssignments, finalDiscards, subcategorizeParentFolderId)
                            },
                            onStartNextBatch = {
                                rawJsonInput = ""
                                parsePreview = null
                                lastApplyOutcome = null
                                promptCopiedBanner = false
                                wizardStep = 0
                            },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrganizerPromptStep(
    language: String,
    batchEntriesSize: Int,
    batchWordsPreview: List<String>,
    batchSize: Int,
    onChangeBatchSize: (Int) -> Unit,
    generalBatchStats: com.example.util.CategorizationQueueStats?,
    skippedExcluded: Int,
    approvedRecheckUsedCount: Int,
    subcatIncludeChildren: Boolean,
    subcatAutoExpanded: Boolean,
    isSubcategorizeMode: Boolean,
    onToggleSubcatIncludeChildren: (Boolean) -> Unit,
    existingFoldersCount: Int,
    promptCopiedBanner: Boolean,
    colors: ExamColorPalette,
    onCopyPrompt: () -> Unit,
    onProceedToPaste: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(0.9.dp, colors.border)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Batch Size",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(20, 25, 30, 40).forEach { sz ->
                            val selected = batchSize == sz
                            Surface(
                                onClick = { onChangeBatchSize(sz) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) colors.tealLight else colors.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(if (selected) 1.2.dp else 0.7.dp, if (selected) colors.teal else colors.border),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(
                                        text = if (sz == 25) "$sz (Default)" else "$sz words",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) colors.tealDark else colors.inkBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    if (isSubcategorizeMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Include existing child sub-folder words",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkBold
                                )
                                if (subcatAutoExpanded) {
                                    Text(
                                        text = "No direct words here — automatically sampling subtree words.",
                                        fontSize = 11.sp,
                                        color = colors.amber
                                    )
                                }
                            }
                            Switch(
                                checked = subcatIncludeChildren || subcatAutoExpanded,
                                onCheckedChange = onToggleSubcatIncludeChildren
                            )
                        }
                    } else if (generalBatchStats != null) {
                        Text(
                            text = "Queue: $batchEntriesSize in this batch • ${generalBatchStats.remainingEligibleWords} eligible remaining • $skippedExcluded locked discarded skipped",
                            fontSize = 12.sp,
                            color = colors.inkMuted,
                            lineHeight = 16.sp
                        )
                    }

                    if (approvedRecheckUsedCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.amberLight.copy(alpha = 0.5f),
                            border = BorderStroke(0.8.dp, colors.amber)
                        ) {
                            Text(
                                text = "Single-use permission active: $approvedRecheckUsedCount previously discarded word(s) are included first in this batch.",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        if (batchEntriesSize == 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surface,
                    border = BorderStroke(0.8.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (skippedExcluded > 0) {
                            "All eligible $language words are categorized! $skippedExcluded word(s) remain locked in Discarded Words (unlock them from the Discarded tab if you want to recheck)."
                        } else {
                            "No uncategorized $language words queued for this batch."
                        },
                        fontSize = 13.sp,
                        color = colors.inkMuted,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(0.9.dp, colors.border)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Batch Preview ($batchEntriesSize words • $existingFoldersCount existing folders injected)",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                        Text(
                            text = batchWordsPreview.joinToString(", "),
                            fontSize = 12.sp,
                            color = colors.inkMuted,
                            lineHeight = 17.sp,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (promptCopiedBanner) {
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.greenLight,
                        border = BorderStroke(0.8.dp, colors.green.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Prompt copied! Paste it into your AI assistant, then switch to Step 2 and paste the JSON response.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.green
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCopyPrompt,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("vocab_cat_copy_prompt_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Copy Categorization Prompt ($batchEntriesSize Words)", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onProceedToPaste,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.teal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("vocab_cat_next_paste_button")
                    ) {
                        Text("Next: Paste AI JSON Response →", color = colors.tealDark, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun OrganizerReviewStep(
    rawJsonInput: String,
    onRawJsonChange: (String) -> Unit,
    parsePreview: CategorizationParsePreview?,
    lastApplyOutcome: CategorizationApplyOutcome?,
    remainingAfterApply: Int,
    isSubcategorizeMode: Boolean,
    parentFolderName: String,
    acceptedCategorizedMap: MutableMap<String, Boolean>,
    editedPathByEntryId: MutableMap<String, String>,
    moveFromParentByEntryId: MutableMap<String, Boolean>,
    acceptedDiscardMap: MutableMap<String, Boolean>,
    rescuedFolderPathByEntryId: MutableMap<String, String>,
    editingEntryId: String?,
    onToggleEditingEntry: (String) -> Unit,
    colors: ExamColorPalette,
    onPasteFromClipboard: () -> Unit,
    onParsePreview: () -> Unit,
    onApplyPlan: () -> Unit,
    onStartNextBatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (lastApplyOutcome != null) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.greenLight.copy(alpha = 0.65f)),
                    border = BorderStroke(1.dp, colors.green.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.green)
                            Text(
                                text = "Categorization Applied!",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.inkBold
                            )
                        }
                        Text(
                            text = "${lastApplyOutcome.categorizedWordsCount} word(s) organized • ${lastApplyOutcome.foldersCreatedCount} new folder(s) • ${lastApplyOutcome.discardedWordsCount} locked as discarded" +
                                if (lastApplyOutcome.movedFromParentCount > 0) " • ${lastApplyOutcome.movedFromParentCount} moved to child branch" else "",
                            fontSize = 12.sp,
                            color = colors.ink
                        )
                        if (remainingAfterApply > 0) {
                            Button(
                                onClick = onStartNextBatch,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("vocab_cat_next_batch_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Continue Next Batch ($remainingAfterApply remaining)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(0.9.dp, colors.border)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Paste AI JSON Response", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
                        TextButton(
                            onClick = onPasteFromClipboard,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Paste Clipboard", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.tealDark)
                        }
                    }
                    OutlinedTextField(
                        value = rawJsonInput,
                        onValueChange = onRawJsonChange,
                        placeholder = { Text("Paste JSON returned by your AI assistant...", fontSize = 12.sp) },
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.teal, unfocusedBorderColor = colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 110.dp)
                            .testTag("vocab_cat_json_input")
                    )
                    Button(
                        onClick = onParsePreview,
                        enabled = rawJsonInput.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("vocab_cat_parse_button")
                    ) {
                        Text("Parse & Preview Diff", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        parsePreview?.let { preview ->
            if (preview.warnings.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.amberLight.copy(alpha = 0.5f),
                        border = BorderStroke(0.8.dp, colors.amber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = colors.amber, modifier = Modifier.size(18.dp))
                            Text(
                                text = preview.warnings.joinToString("\n"),
                                fontSize = 11.5.sp,
                                color = colors.inkBold,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            if (preview.categorizedItems.isNotEmpty()) {
                item {
                    Text(
                        text = "CATEGORIZED ASSIGNMENTS (${preview.categorizedItems.size})",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkMuted,
                        letterSpacing = 0.6.sp
                    )
                }
                items(preview.categorizedItems, key = { "cat_${it.entry.id}" }) { item ->
                    val checked = acceptedCategorizedMap[item.entry.id] == true
                    val isEditing = editingEntryId == item.entry.id
                    val moveParent = moveFromParentByEntryId[item.entry.id] ?: item.moveFromParent
                    Card(
                        shape = RoundedCornerShape(11.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        border = BorderStroke(if (checked) 1.dp else 0.7.dp, if (checked) colors.teal.copy(alpha = 0.6f) else colors.borderLight)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { acceptedCategorizedMap[item.entry.id] = it },
                                    colors = CheckboxDefaults.colors(checkedColor = colors.teal)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.entry.word, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.inkBold)
                                    val pathLabel = editedPathByEntryId[item.entry.id].orEmpty()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Folder, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = pathLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.tealDark
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onToggleEditingEntry(item.entry.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit folder path", tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item.resolvedPaths.forEach { rp ->
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = if (rp.willCreateNew) colors.tealLight else colors.greenLight
                                    ) {
                                        Text(
                                            text = if (rp.willCreateNew) "NEW BRANCH" else "EXISTING",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (rp.willCreateNew) colors.tealDark else colors.green,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (item.categoryLabel.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(5.dp), color = colors.surfaceVariant) {
                                        Text(
                                            text = item.categoryLabel,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            if (isEditing) {
                                OutlinedTextField(
                                    value = editedPathByEntryId[item.entry.id].orEmpty(),
                                    onValueChange = { editedPathByEntryId[item.entry.id] = it },
                                    label = { Text("Folder path(s), separate multiple with ';'") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (isSubcategorizeMode) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = moveParent,
                                        onCheckedChange = { moveFromParentByEntryId[item.entry.id] = it }
                                    )
                                    Text(
                                        text = "Move out of direct \"$parentFolderName\" folder (keeps parent subtree total)",
                                        fontSize = 11.5.sp,
                                        color = colors.inkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (preview.discardedItems.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = "UNCATEGORIZABLE / DISCARD LOCK (${preview.discardedItems.size})",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.amber,
                        letterSpacing = 0.6.sp
                    )
                }
                items(preview.discardedItems, key = { "disc_${it.entry.id}" }) { item ->
                    val lockChecked = acceptedDiscardMap[item.entry.id] == true
                    val rescuePath = rescuedFolderPathByEntryId[item.entry.id].orEmpty()
                    Card(
                        shape = RoundedCornerShape(11.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.amberLight.copy(alpha = 0.2f)),
                        border = BorderStroke(0.85.dp, colors.amber.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = lockChecked && rescuePath.isBlank(),
                                    onCheckedChange = { acceptedDiscardMap[item.entry.id] = it },
                                    colors = CheckboxDefaults.colors(checkedColor = colors.amber)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.entry.word, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
                                    Text(item.reason, fontSize = 11.5.sp, color = colors.inkMuted, lineHeight = 15.sp)
                                }
                            }
                            OutlinedTextField(
                                value = rescuePath,
                                onValueChange = { rescuedFolderPathByEntryId[item.entry.id] = it },
                                label = { Text("Optional: override & assign folder path instead of discarding") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            if (preview.categorizedItems.isNotEmpty() || preview.discardedItems.isNotEmpty()) {
                item {
                    HorizontalDivider(color = colors.borderLight, modifier = Modifier.padding(vertical = 4.dp))
                    Button(
                        onClick = onApplyPlan,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("vocab_cat_apply_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Confirm & Apply Topic Organization", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
