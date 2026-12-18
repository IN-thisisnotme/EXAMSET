package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PaperEntity
import com.example.data.StudyNoteEntity
import com.example.model.FlashcardSrsState
import com.example.model.FolderItem
import com.example.ui.MainViewModel
import com.example.ui.components.HeadwordInboxDialog
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.components.rememberStableSafeDrawingBottomDp
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamTheme

@Composable
internal fun HomeRootKnowledgeLibraryOverlay(
    viewModel: MainViewModel,
    studyNotes: List<StudyNoteEntity>,
    savedPapers: List<PaperEntity>,
    folders: List<FolderItem>,
    knowledgeCoursesMap: Map<String, List<String>>,
    selectedKnowledgeCourse: String?,
    selectedKnowledgeSubject: String?,
    lastActiveFolderId: String,
    flashcardSrsByNote: Map<Long, Map<Int, FlashcardSrsState>>,
    rootKnowledgeSearchQuery: String,
    onRootKnowledgeSearchQueryChange: (String) -> Unit,
    isChildOverlayBlocking: Boolean
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    BackHandler(enabled = !isChildOverlayBlocking) {
        when {
            selectedKnowledgeSubject != null -> viewModel.selectKnowledgeSubject(null)
            selectedKnowledgeCourse != null -> viewModel.selectKnowledgeCourse(null)
            else -> viewModel.closeRootKnowledgeLibrary()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val stableTopInset = rememberStableSafeDrawingTopDp(isLandscape = isLandscape)
        val stableBottomInset = rememberStableSafeDrawingBottomDp(isLandscape = isLandscape)
        val rootKnowledgeListState = rememberRouteLazyListState(
            memory = viewModel.routeScrollMemory,
            routeKey = "knowledge_root:${selectedKnowledgeCourse ?: "ALL"}:${selectedKnowledgeSubject ?: "ALL"}",
            filterSignature = rootKnowledgeSearchQuery
        )

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // [DEPRECATED 2026-12-01] Reason: Raw .statusBarsPadding() drops to 0dp transiently; use remembered non-zero safeDrawing floors. Restore if: reverting to raw statusBarsPadding.
                    .padding(top = stableTopInset, bottom = stableBottomInset)
            ) {
                Surface(color = colors.surface, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                when {
                                    selectedKnowledgeSubject != null -> viewModel.selectKnowledgeSubject(null)
                                    selectedKnowledgeCourse != null -> viewModel.selectKnowledgeCourse(null)
                                    else -> viewModel.closeRootKnowledgeLibrary()
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("root_knowledge_library_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back from Knowledge Sets",
                                tint = colors.inkBold
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = selectedKnowledgeSubject ?: selectedKnowledgeCourse ?: "Knowledge Sets",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    selectedKnowledgeSubject != null && selectedKnowledgeCourse != null ->
                                        "$selectedKnowledgeCourse • Subject Deck & Notes"
                                    selectedKnowledgeCourse != null ->
                                        "Select Subject or Add Knowledge Set"
                                    else ->
                                        "${studyNotes.size} Knowledge Sets • Courses & Subjects"
                                },
                                fontSize = 11.5.sp,
                                color = colors.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                HorizontalDivider(color = colors.border, thickness = 0.8.dp)

                val linkedTitlesMap = remember(savedPapers) { savedPapers.associate { it.id to it.title } }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        state = rootKnowledgeListState,
                        modifier = Modifier
                            .widthIn(max = 860.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(
                            horizontal = tokens.cardPaddingHorizontal,
                            vertical = tokens.spacingSm
                        ),
                        verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
                    ) {
                    item(key = "root_knowledge_course_browser") {
                        KnowledgeCourseBrowser(
                            notes = studyNotes,
                            folders = folders,
                            registeredCoursesMap = knowledgeCoursesMap,
                            selectedCourse = selectedKnowledgeCourse,
                            selectedSubject = selectedKnowledgeSubject,
                            onSelectCourse = { viewModel.selectKnowledgeCourse(it) },
                            onSelectSubject = { viewModel.selectKnowledgeSubject(it) },
                            onCreateCourse = { viewModel.createKnowledgeCourse(it) },
                            onAddSubjectToCourse = { courseName, subjectName ->
                                viewModel.addSubjectToKnowledgeCourse(courseName, subjectName)
                            },
                            onRenameCourse = { oldName, newName ->
                                viewModel.renameKnowledgeCourse(oldName, newName)
                            },
                            onRenameSubject = { courseName, oldSubject, newSubject ->
                                viewModel.renameKnowledgeSubject(courseName, oldSubject, newSubject)
                            },
                            onAssignNoteCourseSubject = { noteId, courseName, subjectName ->
                                viewModel.assignNoteCourseAndSubject(noteId, courseName, subjectName)
                            },
                            searchQuery = rootKnowledgeSearchQuery,
                            onSearchQueryChange = onRootKnowledgeSearchQueryChange,
                            onAddKnowledgeSet = { cName, sName ->
                                viewModel.openKnowledgeEditor(
                                    defaultFolderId = lastActiveFolderId.takeIf { it != "all" },
                                    defaultCourse = cName,
                                    defaultSubject = sName
                                )
                            },
                            onOpenNote = { note -> viewModel.openKnowledgeReader(note.id) },
                            onEditNote = { note ->
                                viewModel.openKnowledgeEditor(
                                    note = note,
                                    defaultFolderId = note.folderId,
                                    defaultCourse = note.course,
                                    defaultSubject = note.subject,
                                    defaultLinkedPaperId = note.linkedPaperId
                                )
                            },
                            onDeleteNote = { note -> viewModel.deleteStudyNote(note) },
                            linkedPaperTitles = linkedTitlesMap,
                            flashcardSrsByNote = flashcardSrsByNote,
                            onCompileCourseActiveRecall = { cName, sName ->
                                viewModel.compileActiveRecallSetForSubjectOrFolder(
                                    folderId = null,
                                    subjectName = sName,
                                    courseName = cName
                                )
                            },
                            isParentOverlayBlocking = isChildOverlayBlocking
                        )
                    }
                    item(key = "root_knowledge_bottom_spacer") {
                        Spacer(modifier = Modifier.height(28.dp))
                    }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeVocabularyHubOverlay(
    viewModel: MainViewModel
) {
    val vocabDecks by viewModel.vocabularyDecks.collectAsStateWithLifecycle()
    val vocabSrs by viewModel.vocabularySrsByDeck.collectAsStateWithLifecycle()
    val vocabFolders by viewModel.vocabularyFolders.collectAsStateWithLifecycle()
    val vocabLinks by viewModel.vocabularyEntryFolderLinks.collectAsStateWithLifecycle()
    val vocabExclusions by viewModel.vocabCategorizationExclusions.collectAsStateWithLifecycle()
    val approvedRecheckIds by viewModel.approvedCategorizationRecheckIds.collectAsStateWithLifecycle()
    val englishVariant by viewModel.preferredEnglishVariant.collectAsStateWithLifecycle()
    val wordOfDayState by viewModel.wordOfTheDayState.collectAsStateWithLifecycle()
    val recentVocabLookupsByLang by viewModel.recentVocabLookupsByLang.collectAsStateWithLifecycle()
    val vocabMeaningDisplayModesByLang by viewModel.vocabMeaningDisplayModesByLang.collectAsStateWithLifecycle()
    val vocabReminderEnabled by viewModel.vocabularyReminderEnabled.collectAsStateWithLifecycle()
    val headwordInboxItems by viewModel.headwordInbox.collectAsStateWithLifecycle()
    val headwordCountsByLang = remember(headwordInboxItems) {
        headwordInboxItems.groupingBy { it.language.trim() }.eachCount()
    }
    var showHeadwordInboxDialog by remember { mutableStateOf(false) }
    var headwordInboxLangFilter by remember { mutableStateOf<String?>(null) }

    VocabularyHubDialog(
        decks = vocabDecks,
        srsByDeck = vocabSrs,
        vocabFolders = vocabFolders,
        vocabEntryFolderLinks = vocabLinks,
        categorizationExclusions = vocabExclusions,
        approvedRecheckEntryIds = approvedRecheckIds,
        preferredEnglishVariant = englishVariant,
        wordOfTheDayState = wordOfDayState,
        vocabularyReminderEnabled = vocabReminderEnabled,
        headwordInboxCount = headwordInboxItems.size,
        headwordInboxCountsByLanguage = headwordCountsByLang,
        initialLanguageFilter = viewModel.vocabularyHubInitialLanguage,
        onDismiss = { viewModel.closeVocabularyHub() },
        onOpenAiPromptBuilderForVocab = {
            viewModel.closeVocabularyHub()
            viewModel.promptBuilderMode = PromptBuilderMode.VOCABULARY
            viewModel.selectTab(5)
        },
        onOpenHeadwordInbox = { langFilter ->
            headwordInboxLangFilter = langFilter
            showHeadwordInboxDialog = true
        },
        onChangeEnglishVariant = { variant ->
            viewModel.setPreferredEnglishVariant(variant)
        },
        vocabMeaningDisplayModesByLang = vocabMeaningDisplayModesByLang,
        onChangeVocabMeaningDisplayMode = { lang, mode ->
            viewModel.setVocabMeaningDisplayMode(lang, mode)
        },
        onToggleVocabularyReminder = { enabled ->
            viewModel.setVocabularyReminderEnabled(enabled)
        },
        onActiveLanguageChanged = { activeLang ->
            viewModel.loadWordOfTheDayForLanguage(activeLang, cycleNext = false)
        },
        onCycleNextWordOfTheDay = { activeLang ->
            viewModel.loadWordOfTheDayForLanguage(activeLang, cycleNext = true)
        },
        onCommitImport = { targetDeckId, title, language, translationLanguage, levelCode, customLevelLabel, domain, analysis, decisions, languageVariant ->
            viewModel.commitVocabularyImport(
                targetDeckId = targetDeckId,
                title = title,
                language = language,
                translationLanguage = translationLanguage,
                levelCode = levelCode,
                customLevelLabel = customLevelLabel,
                domain = domain,
                analysis = analysis,
                decisions = decisions,
                languageVariant = languageVariant
            )
        },
        onCommitSmartRoutedImport = { targets, entryBucketById, analysis, decisions ->
            viewModel.commitSmartRoutedVocabularyImport(
                targets = targets,
                entryBucketById = entryBucketById,
                analysis = analysis,
                decisions = decisions
            )
        },
        onRenameDeck = { deckId, newTitle, language, translationLanguage, levelCode, customLevelLabel, languageVariant ->
            viewModel.renameVocabularyDeck(deckId, newTitle, language, translationLanguage, levelCode, customLevelLabel, languageVariant)
        },
        onDeleteDeck = { deckId -> viewModel.deleteVocabularyDeck(deckId) },
        onToggleEntryBookmark = { deckId, entryId -> viewModel.toggleVocabularyEntryBookmark(deckId, entryId) },
        onDeleteEntry = { deckId, entryId -> viewModel.deleteVocabularyEntry(deckId, entryId) },
        onRateEntry = { deckId, entryId, rating -> viewModel.rateVocabularyEntry(deckId, entryId, rating) },
        onResetDeckSrs = { deckId -> viewModel.resetVocabularyDeckSrs(deckId) },
        onResetLanguageSrs = { language -> viewModel.resetVocabularyLanguageSrs(language) },
        onResetLevelSrs = { language, levelCode, customLevelLabel ->
            viewModel.resetVocabularyLevelSrs(language, levelCode, customLevelLabel)
        },
        onDeleteLevelFolder = { language, levelCode, customLevelLabel ->
            viewModel.deleteVocabularyLevelFolder(language, levelCode, customLevelLabel)
        },
        onApplyAuditFixes = { deckId, findings ->
            viewModel.applyVocabularyAuditFixes(deckId, findings)
        },
        onApplyMixedAuditFixes = { originMap, findings ->
            viewModel.applyMixedVocabularyAuditFixes(originMap, findings)
        },
        onUpsertFolderPath = { language, rawPath, description, parentFolderId ->
            viewModel.upsertVocabularyFolderPath(language, rawPath, description, parentFolderId)
        },
        onRenameFolder = { folderId, newName, description ->
            viewModel.renameVocabularyFolder(folderId, newName, description)
        },
        onDeleteFolder = { folderId ->
            viewModel.deleteVocabularyFolder(folderId)
        },
        onUnlinkEntryFromFolder = { entryId, folderId ->
            viewModel.unlinkVocabularyEntryFromFolder(entryId, folderId)
        },
        onUnlockCategorizationRecheck = { entryIds ->
            viewModel.unlockCategorizationRecheck(entryIds)
        },
        onApplyCategorizationPlan = { language, acceptedAssignments, acceptedDiscards, subcategorizeParentFolderId ->
            viewModel.applyVocabularyCategorizationPlan(
                language = language,
                acceptedAssignments = acceptedAssignments,
                acceptedDiscards = acceptedDiscards,
                subcategorizeParentFolderId = subcategorizeParentFolderId
            )
        },
        onRemoveCategorizationExclusion = { exclusionId ->
            viewModel.removeCategorizationExclusion(exclusionId)
        },
        onClearLanguageCategorizationExclusions = { language ->
            viewModel.clearLanguageCategorizationExclusions(language)
        },
        onConsolidateSmallSubfolders = { language ->
            viewModel.consolidateSmallVocabularySubfolders(language)
        },
        onRemoveEntryTag = { deckId, entryId, tag ->
            viewModel.removeVocabularyEntryTag(deckId, entryId, tag)
        },
        recentVocabLookupsByLang = recentVocabLookupsByLang,
        onRecordRecentLookup = { language, deckId, entry ->
            viewModel.recordRecentVocabularyLookup(language, deckId, entry)
        },
        onClearRecentLookups = { language ->
            viewModel.clearRecentVocabularyLookups(language)
        },
        scrollMemory = viewModel.routeScrollMemory
    )

    if (showHeadwordInboxDialog) {
        HeadwordInboxDialog(
            viewModel = viewModel,
            initialLanguageFilter = headwordInboxLangFilter,
            onDismiss = { showHeadwordInboxDialog = false }
        )
    }
}
