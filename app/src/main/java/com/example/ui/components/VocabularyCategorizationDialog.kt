package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
// [DEPRECATED 2026-12-01] Reason: Raw .statusBarsPadding() inside Dialog(decorFitsSystemWindows = false) is suppressed on HyperOS/MIUI; use rememberStableSafeDrawingTopDp/BottomDp. Restore if: reverting to raw statusBarsPadding.
// import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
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
import com.example.util.CategorizationQueueStats
import com.example.util.CategorizedAssignmentPreview
import com.example.util.MicroFolderConsolidationPreview
import com.example.util.UncategorizableDecisionPreview
import com.example.util.VocabularyCategorizationEngine
import com.example.util.VocabularyEngine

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
    onClearAllLanguageExclusions: () -> Unit,
    onConsolidateMicroFolders: (() -> Unit)? = null
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val clipboard = LocalClipboardManager.current

    var activeTab by remember(initialTab, subcategorizeParentFolderId) {
        mutableIntStateOf(if (subcategorizeParentFolderId != null) 0 else initialTab)
    }
    var wizardStep by remember(language, subcategorizeParentFolderId) { mutableIntStateOf(0) } // 0=Prompt, 1=Review, 2=Applied
    var batchSize by remember { mutableIntStateOf(VocabularyCategorizationEngine.DEFAULT_BATCH_SIZE) }
    var includeChildSubfolderWords by remember { mutableStateOf(false) }

    var promptCopiedBanner by remember { mutableStateOf(false) }
    var rawJsonInput by remember { mutableStateOf("") }
    var parsePreview by remember { mutableStateOf<CategorizationParsePreview?>(null) }
    var lastApplyOutcome by remember { mutableStateOf<CategorizationApplyOutcome?>(null) }
    var showConsolidateConfirm by remember { mutableStateOf(false) }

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

    val consolidationPreview = remember(language, languageDecks, folders, links) {
        VocabularyCategorizationEngine.previewMicroFolderConsolidation(
            language = language,
            decks = languageDecks,
            folders = folders,
            links = links
        )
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

    fun clearReviewState() {
        rawJsonInput = ""
        parsePreview = null
        acceptedCategorizedMap.clear()
        editedPathByEntryId.clear()
        moveFromParentByEntryId.clear()
        acceptedDiscardMap.clear()
        rescuedFolderPathByEntryId.clear()
        editingEntryId = null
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

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = maxWidth > maxHeight
            val isCompactLandscape = maxWidth >= 600.dp && maxHeight < 500.dp
            val stableTopInset = rememberStableSafeDrawingTopDp(isLandscape = isLandscape)
            val stableBottomInset = rememberStableSafeDrawingBottomDp(isLandscape = isLandscape)
            // [DEPRECATED 2026-12-01] Reason: Outer Surface.padding(top = stableTopInset) left a transparent status-bar strip bleeding underlying Vocabulary Hub text. Moved top inset inside header Surface. Restore if: reverting to padded outer Surface.
            Surface(
                color = colors.background,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("vocab_categorization_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = stableBottomInset)
                ) {
                    // Header (extends opaque surface color cleanly behind status bar)
                    Surface(color = colors.surface, shadowElevation = 1.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = stableTopInset)
                        ) {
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
                                            shape = RoundedCornerShape(tokens.controlRadius),
                                            color = if (selected) colors.teal else colors.surfaceVariant.copy(alpha = 0.55f),
                                            border = BorderStroke(if (selected) 1.2.dp else 0.7.dp, if (selected) colors.teal else colors.border),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = tokens.minTouchTarget)
                                                .testTag("vocab_cat_tab_$idx")
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                                Text(
                                                    text = label,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) com.example.ui.theme.contrastOn(colors.teal) else colors.inkMuted,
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
                                clearReviewState()
                                lastApplyOutcome = null
                            },
                            onRemoveExclusion = onRemoveExclusion,
                            onClearAllForLanguage = onClearAllLanguageExclusions,
                            modifier = Modifier
                                .weight(1f)
                                .padding(16.dp)
                        )
                    } else {
                        // 3-Step Guided Stepper Bar (horizontally scrollable for large font scales)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // [DEPRECATED 2026-12-01] Reason: Showing "3. Applied ✓" on Step 1 before any batch was applied implied premature completion. Use "3. Summary" until lastApplyOutcome != null. Restore if: static label is desired.
                            val steps = listOf(
                                0 to "1. Prompt",
                                1 to "2. Review Diff",
                                2 to if (lastApplyOutcome != null) "3. Applied ✓" else "3. Summary"
                            )
                            steps.forEach { (stepIdx, label) ->
                                val active = wizardStep == stepIdx
                                val completed = stepIdx < wizardStep || (stepIdx == 2 && lastApplyOutcome != null)
                                val enabled = stepIdx != 2 || lastApplyOutcome != null
                                Surface(
                                    onClick = {
                                        if (enabled) wizardStep = stepIdx
                                    },
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    color = when {
                                        active && stepIdx == 2 -> colors.badgeSuccessBg
                                        active -> colors.primaryButtonBg
                                        completed -> colors.badgeSuccessBg.copy(alpha = 0.55f)
                                        else -> colors.surface
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            active && stepIdx == 2 -> colors.green
                                            active -> colors.primaryButtonBg
                                            completed -> colors.green.copy(alpha = 0.5f)
                                            else -> colors.border
                                        }
                                    ),
                                    modifier = Modifier
                                        .widthIn(min = 108.dp)
                                        .heightIn(min = tokens.minTouchTarget)
                                        .testTag("vocab_cat_step_$stepIdx")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                active && stepIdx == 2 -> colors.badgeSuccessText
                                                active -> colors.primaryButtonText
                                                completed -> colors.badgeSuccessText
                                                !enabled -> colors.inkMuted
                                                else -> colors.inkBold
                                            },
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = colors.borderLight)

                        when (wizardStep) {
                            0 -> OrganizerPromptStep(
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
                                isCompactLandscape = isCompactLandscape,
                                onToggleSubcatIncludeChildren = { includeChildSubfolderWords = it },
                                existingFoldersCount = if (subcatBatch != null) subcatBatch.existingChildFolders.size else folderTree.allNodesOrdered.size,
                                consolidationPreview = consolidationPreview,
                                canConsolidateMicroFolders = onConsolidateMicroFolders != null,
                                onRequestConsolidate = { showConsolidateConfirm = true },
                                promptCopiedBanner = promptCopiedBanner,
                                colors = colors,
                                onCopyPrompt = {
                                    clipboard.setText(AnnotatedString(compiledPrompt))
                                    promptCopiedBanner = true
                                },
                                onProceedToPaste = { wizardStep = 1 },
                                onDone = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )

                        1 -> OrganizerReviewStep(
                            rawJsonInput = rawJsonInput,
                            onRawJsonChange = { rawJsonInput = it },
                            parsePreview = parsePreview,
                            isSubcategorizeMode = subcatBatch != null,
                            parentFolderName = subcatBatch?.parentNode?.folder?.name.orEmpty(),
                            acceptedCategorizedMap = acceptedCategorizedMap,
                            editedPathByEntryId = editedPathByEntryId,
                            moveFromParentByEntryId = moveFromParentByEntryId,
                            acceptedDiscardMap = acceptedDiscardMap,
                            rescuedFolderPathByEntryId = rescuedFolderPathByEntryId,
                            editingEntryId = editingEntryId,
                            onToggleEditingEntry = { id -> editingEntryId = if (editingEntryId == id) null else id },
                            onSetAllCategorized = { selected ->
                                parsePreview?.categorizedItems?.forEach { item ->
                                    acceptedCategorizedMap[item.entry.id] = selected
                                }
                            },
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
                                clearReviewState()
                                promptCopiedBanner = false
                                wizardStep = 2
                            },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp)
                        )

                        else -> OrganizerDoneStep(
                            language = language,
                            outcome = lastApplyOutcome,
                            generalBatchStats = generalBatch?.stats,
                            isSubcategorizeMode = subcatBatch != null,
                            consolidationPreview = consolidationPreview,
                            canConsolidateMicroFolders = onConsolidateMicroFolders != null,
                            onRequestConsolidate = { showConsolidateConfirm = true },
                            onStartNextBatch = {
                                clearReviewState()
                                lastApplyOutcome = null
                                promptCopiedBanner = false
                                wizardStep = 0
                            },
                            onDone = onDismiss,
                            colors = colors,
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

    if (showConsolidateConfirm && onConsolidateMicroFolders != null) {
        val sample = consolidationPreview.items.take(4).joinToString(", ") {
            "${it.folderName} (${it.wordCount}w → #${it.tagName})"
        }
        AlertDialog(
            onDismissRequest = { showConsolidateConfirm = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            shape = RoundedCornerShape(tokens.dialogRadius),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = {
                Text(
                    "Consolidate ${consolidationPreview.totalFoldersToConsolidate} Small Sub-folders?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    "Sub-folders with fewer than ${consolidationPreview.minWordsThreshold} words will merge into their parent Topic folder and convert their folder names into #tags on ${consolidationPreview.totalWordsToRetag} word(s).\n\nPreview: $sample\n\nAll proficiency decks and SM-2 SRS progress stay intact.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConsolidateConfirm = false
                        onConsolidateMicroFolders()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryButtonBg,
                        contentColor = colors.primaryButtonText
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Consolidate to #Tags", fontWeight = FontWeight.Bold)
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

@Composable
private fun OrganizerPromptStep(
    language: String,
    batchEntriesSize: Int,
    batchWordsPreview: List<String>,
    batchSize: Int,
    onChangeBatchSize: (Int) -> Unit,
    generalBatchStats: CategorizationQueueStats?,
    skippedExcluded: Int,
    approvedRecheckUsedCount: Int,
    subcatIncludeChildren: Boolean,
    subcatAutoExpanded: Boolean,
    isSubcategorizeMode: Boolean,
    isCompactLandscape: Boolean,
    onToggleSubcatIncludeChildren: (Boolean) -> Unit,
    existingFoldersCount: Int,
    consolidationPreview: MicroFolderConsolidationPreview,
    canConsolidateMicroFolders: Boolean,
    onRequestConsolidate: () -> Unit,
    promptCopiedBanner: Boolean,
    colors: ExamColorPalette,
    onCopyPrompt: () -> Unit,
    onProceedToPaste: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ExamTheme.tokens
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingMd)
        ) {
        if (!isSubcategorizeMode && generalBatchStats != null) {
            val total = generalBatchStats.totalUniqueWords.coerceAtLeast(1)
            val pct = ((generalBatchStats.categorizedWords * 100f) / total).toInt().coerceIn(0, 100)
            val allDone = batchEntriesSize == 0 && generalBatchStats.totalUniqueWords > 0
            item {
                Card(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    colors = CardDefaults.cardColors(
                        containerColor = if (allDone) colors.badgeSuccessBg.copy(alpha = 0.35f) else tokens.cardContainerColor(colors)
                    ),
                    border = tokens.cardBorderStroke(colors, highlighted = allDone, highlightColor = colors.green.copy(alpha = 0.6f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Broad Topic Progress ($language)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (allDone) colors.badgeSuccessBg else colors.tealLight
                            ) {
                                Text(
                                    text = if (allDone) "100% Categorized ✓" else "$pct% (${generalBatchStats.categorizedWords}/${generalBatchStats.totalUniqueWords})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (allDone) colors.badgeSuccessText else colors.tealDark,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = {
                                if (generalBatchStats.totalUniqueWords > 0) {
                                    (generalBatchStats.categorizedWords.toFloat() / generalBatchStats.totalUniqueWords.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                            },
                            color = if (allDone) colors.green else colors.teal,
                            trackColor = colors.borderLight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = "2-level broad topics (≥10 words per sub-folder) + multi-label #tags.",
                            fontSize = 11.5.sp,
                            color = colors.inkMuted
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                border = tokens.cardBorderStroke(colors),
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors))
            ) {
                Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical), verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)) {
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(20, 25, 30, 40).forEach { sz ->
                            val selected = batchSize == sz
                            Surface(
                                onClick = { onChangeBatchSize(sz) },
                                shape = RoundedCornerShape(tokens.pillRadius),
                                color = if (selected) colors.primaryButtonBg else colors.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(if (selected) 1.2.dp else 0.7.dp, if (selected) colors.primaryButtonBg else colors.border),
                                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(
                                        text = if (sz == 25) "$sz (Default)" else "$sz words",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) colors.primaryButtonText else colors.inkBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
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
                                    // [DEPRECATED 2026-12-01] Reason: Replaced raw amber text with high-contrast badgeWarningText. Restore if: theme token mapping reverts.
                                    Text(
                                        text = "No direct words here — automatically sampling subtree words.",
                                        fontSize = 11.sp,
                                        color = colors.badgeWarningText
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
                            color = colors.badgeWarningBg,
                            border = BorderStroke(0.8.dp, colors.amber)
                        ) {
                            Text(
                                text = "Single-use permission active: $approvedRecheckUsedCount previously discarded word(s) included first in this batch.",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.badgeWarningText,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        if (batchEntriesSize == 0) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(0.9.dp, colors.green.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.green)
                            Text(
                                text = "All Eligible Words Organized",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.inkBold
                            )
                        }
                        Text(
                            text = if (skippedExcluded > 0) {
                                "All eligible $language words are categorized! $skippedExcluded word(s) remain locked in Discarded Words (unlock them from the Discarded tab if you want to recheck)."
                            } else {
                                "No uncategorized $language words queued for this batch."
                            },
                            fontSize = 12.5.sp,
                            color = colors.inkMuted,
                            lineHeight = 18.sp
                        )
                        if (canConsolidateMicroFolders && consolidationPreview.totalFoldersToConsolidate > 0) {
                            OutlinedButton(
                                onClick = onRequestConsolidate,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.amber),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Compress, contentDescription = null, tint = colors.badgeWarningText, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Consolidate ${consolidationPreview.totalFoldersToConsolidate} Micro-Folders (<10w) to #Tags",
                                    color = colors.badgeWarningText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Button(
                            onClick = onDone,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryButtonBg,
                                contentColor = colors.primaryButtonText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                    border = tokens.cardBorderStroke(colors),
                    elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors))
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
                        color = colors.badgeSuccessBg,
                        border = BorderStroke(0.8.dp, colors.green.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = colors.badgeSuccessText, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Prompt copied! Paste it into your AI assistant, then switch to Step 2 and paste the JSON response.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.badgeSuccessText
                            )
                        }
                    }
                }
            }

            if (isCompactLandscape) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onCopyPrompt,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryButtonBg,
                                contentColor = colors.primaryButtonText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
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

        if (batchEntriesSize > 0 && !isCompactLandscape) {
            Surface(
                color = colors.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HorizontalDivider(color = colors.borderLight)
                    Column(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onCopyPrompt,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryButtonBg,
                                contentColor = colors.primaryButtonText
                            ),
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
}

@Composable
private fun OrganizerReviewStep(
    rawJsonInput: String,
    onRawJsonChange: (String) -> Unit,
    parsePreview: CategorizationParsePreview?,
    isSubcategorizeMode: Boolean,
    parentFolderName: String,
    acceptedCategorizedMap: MutableMap<String, Boolean>,
    editedPathByEntryId: MutableMap<String, String>,
    moveFromParentByEntryId: MutableMap<String, Boolean>,
    acceptedDiscardMap: MutableMap<String, Boolean>,
    rescuedFolderPathByEntryId: MutableMap<String, String>,
    editingEntryId: String?,
    onToggleEditingEntry: (String) -> Unit,
    onSetAllCategorized: (Boolean) -> Unit,
    colors: ExamColorPalette,
    onPasteFromClipboard: () -> Unit,
    onParsePreview: () -> Unit,
    onApplyPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ExamTheme.tokens
    val selectedAssignedCount = parsePreview?.categorizedItems?.count { acceptedCategorizedMap[it.entry.id] == true } ?: 0
    val selectedDiscardCount = parsePreview?.discardedItems?.count { item ->
        val rescue = rescuedFolderPathByEntryId[item.entry.id]?.trim().orEmpty()
        rescue.isNotBlank() || acceptedDiscardMap[item.entry.id] == true
    } ?: 0

    LazyColumn(
        modifier = modifier.imePadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                border = tokens.cardBorderStroke(colors),
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors))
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryButtonBg,
                            contentColor = colors.primaryButtonText
                        ),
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
                        color = colors.badgeWarningBg,
                        border = BorderStroke(0.8.dp, colors.amber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = colors.badgeWarningText, modifier = Modifier.size(18.dp))
                            Text(
                                text = preview.warnings.joinToString("\n"),
                                fontSize = 11.5.sp,
                                color = colors.badgeWarningText,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            if (preview.categorizedItems.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ASSIGNMENTS ($selectedAssignedCount/${preview.categorizedItems.size})",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkMuted,
                            letterSpacing = 0.6.sp
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSetAllCategorized(true) },
                                shape = RoundedCornerShape(tokens.pillRadius),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                            ) {
                                Text("Select All", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.tealDark)
                            }
                            OutlinedButton(
                                onClick = { onSetAllCategorized(false) },
                                shape = RoundedCornerShape(tokens.pillRadius),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                            ) {
                                Text("Deselect All", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                            }
                        }
                    }
                }
                items(preview.categorizedItems, key = { "cat_${it.entry.id}" }) { item ->
                    val checked = acceptedCategorizedMap[item.entry.id] == true
                    val isEditing = editingEntryId == item.entry.id
                    val moveParent = moveFromParentByEntryId[item.entry.id] ?: item.moveFromParent
                    Card(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                        border = tokens.cardBorderStroke(colors, highlighted = checked, highlightColor = colors.teal.copy(alpha = 0.6f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors))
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
                                        color = if (rp.willCreateNew) colors.tealLight else colors.badgeSuccessBg
                                    ) {
                                        Text(
                                            text = if (rp.willCreateNew) "NEW BRANCH" else "EXISTING",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (rp.willCreateNew) colors.tealDark else colors.badgeSuccessText,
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
                                item.tags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = colors.surface,
                                        border = BorderStroke(0.6.dp, colors.teal.copy(alpha = 0.45f))
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Icon(Icons.Default.Tag, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(10.dp))
                                            Text(
                                                text = tag,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.tealDark
                                            )
                                        }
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
                    // [DEPRECATED 2026-12-01] Reason: Replaced amber/amberLight with high-contrast badgeWarningText/badgeWarningBg. Restore if: theme token mapping reverts.
                    Text(
                        text = "UNCATEGORIZABLE / DISCARD LOCK (${preview.discardedItems.size})",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.badgeWarningText,
                        letterSpacing = 0.6.sp
                    )
                }
                items(preview.discardedItems, key = { "disc_${it.entry.id}" }) { item ->
                    val lockChecked = acceptedDiscardMap[item.entry.id] == true
                    val rescuePath = rescuedFolderPathByEntryId[item.entry.id].orEmpty()
                    Card(
                        shape = RoundedCornerShape(11.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.badgeWarningBg.copy(alpha = 0.45f)),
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryButtonBg,
                            contentColor = colors.primaryButtonText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("vocab_cat_apply_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Confirm & Apply ($selectedAssignedCount Assigned • $selectedDiscardCount Discarded)",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrganizerDoneStep(
    language: String,
    outcome: CategorizationApplyOutcome?,
    generalBatchStats: CategorizationQueueStats?,
    isSubcategorizeMode: Boolean,
    consolidationPreview: MicroFolderConsolidationPreview,
    canConsolidateMicroFolders: Boolean,
    onRequestConsolidate: () -> Unit,
    onStartNextBatch: () -> Unit,
    onDone: () -> Unit,
    colors: ExamColorPalette,
    modifier: Modifier = Modifier
) {
    val tokens = ExamTheme.tokens
    val remainingAfterApply = if (isSubcategorizeMode) 0 else generalBatchStats?.remainingEligibleWords ?: 0
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(tokens.spacingMd)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(containerColor = colors.badgeSuccessBg.copy(alpha = 0.45f)),
                border = tokens.cardBorderStroke(colors, highlighted = true, highlightColor = colors.green.copy(alpha = 0.65f)),
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.badgeSuccessText, modifier = Modifier.size(24.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Categorization Applied!",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.inkBold
                            )
                            Text(
                                text = if (remainingAfterApply == 0 && !isSubcategorizeMode) {
                                    "All eligible $language words are now organized."
                                } else {
                                    "$language topic hierarchy and #tags updated cleanly."
                                },
                                fontSize = 12.sp,
                                color = colors.ink
                            )
                        }
                    }

                    if (outcome != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DoneMetricChip("${outcome.categorizedWordsCount} Organized", colors.badgeSuccessBg, colors.badgeSuccessText)
                            DoneMetricChip("${outcome.foldersCreatedCount} New Folders", colors.tealLight, colors.tealDark)
                            DoneMetricChip("${outcome.tagsAttachedCount} #Tags Attached", colors.surface, colors.inkBold)
                            if (outcome.discardedWordsCount > 0) {
                                DoneMetricChip("${outcome.discardedWordsCount} Discarded", colors.badgeWarningBg, colors.badgeWarningText)
                            }
                            if (outcome.movedFromParentCount > 0) {
                                DoneMetricChip("${outcome.movedFromParentCount} Moved", colors.surface, colors.tealDark)
                            }
                        }
                    }

                    if (!isSubcategorizeMode && generalBatchStats != null) {
                        val total = generalBatchStats.totalUniqueWords.coerceAtLeast(1)
                        val pct = ((generalBatchStats.categorizedWords * 100f) / total).toInt().coerceIn(0, 100)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${generalBatchStats.categorizedWords} / ${generalBatchStats.totalUniqueWords} categorized",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                                Text(
                                    text = if (remainingAfterApply == 0) "100% Complete ✓" else "$pct%",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (remainingAfterApply == 0) colors.badgeSuccessText else colors.tealDark
                                )
                            }
                            LinearProgressIndicator(
                                progress = {
                                    (generalBatchStats.categorizedWords.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                },
                                color = if (remainingAfterApply == 0) colors.green else colors.teal,
                                trackColor = colors.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        if (canConsolidateMicroFolders && consolidationPreview.totalFoldersToConsolidate > 0) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.badgeWarningBg.copy(alpha = 0.35f)),
                    border = BorderStroke(0.9.dp, colors.amber.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${consolidationPreview.totalFoldersToConsolidate} Small Sub-Folder(s) Found (<10 words)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkBold
                        )
                        Text(
                            text = "You can merge sub-folders with fewer than ${consolidationPreview.minWordsThreshold} words into their parent topic folder and keep their names as #tags on ${consolidationPreview.totalWordsToRetag} word(s).",
                            fontSize = 12.sp,
                            color = colors.ink,
                            lineHeight = 16.sp
                        )
                        OutlinedButton(
                            onClick = onRequestConsolidate,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.amber),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Compress, contentDescription = null, tint = colors.badgeWarningText, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Consolidate Micro-Folders (<10w)",
                                color = colors.badgeWarningText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (remainingAfterApply > 0) {
                    Button(
                        onClick = onStartNextBatch,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryButtonBg,
                            contentColor = colors.primaryButtonText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("vocab_cat_next_batch_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Continue Next Batch ($remainingAfterApply remaining)", fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onDone,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("vocab_cat_done_button")
                ) {
                    Text(
                        text = if (remainingAfterApply > 0) "Finish for Now" else "Done",
                        color = colors.inkBold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DoneMetricChip(
    text: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color
) {
    val tokens = ExamTheme.tokens
    Surface(
        shape = RoundedCornerShape(tokens.pillRadius),
        color = bg
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = fg,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
