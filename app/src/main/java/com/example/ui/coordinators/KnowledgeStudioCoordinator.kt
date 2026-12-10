package com.example.ui.coordinators

import com.example.data.AttemptEntity
import com.example.data.ExamSetPreferences
import com.example.data.PaperDao
import com.example.data.PaperEntity
import com.example.data.StudyNoteDao
import com.example.data.StudyNoteEntity
import com.example.model.ExamConfig
import com.example.model.FlashcardSrsState
import com.example.model.FolderItem
import com.example.model.KnowledgeCollectionType
import com.example.model.KnowledgeFormatRule
import com.example.model.QuestionPaper
import com.example.model.SrsRating
import com.example.ui.KnowledgeEditorDraft
import com.example.ui.components.RouteScrollMemoryStore
import com.example.util.SpacedRepetitionEngine
import com.example.util.StudyNoteParser
import com.example.util.TrustedTimeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class KnowledgeWeakAreaContext(
    val currentPaperEntityId: Long?,
    val currentAttemptId: Long?,
    val attempts: List<AttemptEntity>,
    val examConfig: ExamConfig
)

/**
 * Manages Knowledge Sets Studio CRUD, Course/Subject taxonomy, SM-2 flashcard SRS review,
 * Weak-Area knowledge set synthesis, and Active Recall compilation.
 */
class KnowledgeStudioCoordinator(
    private val scope: CoroutineScope,
    private val paperDao: PaperDao,
    private val studyNoteDao: StudyNoteDao,
    private val appPreferences: ExamSetPreferences,
    private val routeScrollMemory: RouteScrollMemoryStore,
    private val foldersProvider: () -> List<FolderItem>,
    private val fullFolderPathProvider: (String?) -> String,
    private val paperExporter: (PaperEntity) -> QuestionPaper,
    private val weakAreaContextProvider: () -> KnowledgeWeakAreaContext,
    private val onStatusMessage: (String) -> Unit,
    private val onOpenMcqDraftText: (String) -> Unit,
    private val onNavigateBackFromMcqDraft: () -> Unit
) {
    private val _flashcardSrsByNote = MutableStateFlow(appPreferences.getAllFlashcardSrsMaps())
    val flashcardSrsByNote: StateFlow<Map<Long, Map<Int, FlashcardSrsState>>> = _flashcardSrsByNote.asStateFlow()

    private val _knowledgeEditorDraft = MutableStateFlow<KnowledgeEditorDraft?>(null)
    val knowledgeEditorDraft: StateFlow<KnowledgeEditorDraft?> = _knowledgeEditorDraft.asStateFlow()

    private val _activeKnowledgeReaderNoteId = MutableStateFlow<Long?>(null)
    val activeKnowledgeReaderNoteId: StateFlow<Long?> = _activeKnowledgeReaderNoteId.asStateFlow()

    private val _showRootKnowledgeLibrary = MutableStateFlow(false)
    val showRootKnowledgeLibrary: StateFlow<Boolean> = _showRootKnowledgeLibrary.asStateFlow()

    private val _selectedKnowledgeCourse = MutableStateFlow<String?>(null)
    val selectedKnowledgeCourse: StateFlow<String?> = _selectedKnowledgeCourse.asStateFlow()

    private val _selectedKnowledgeSubject = MutableStateFlow<String?>(null)
    val selectedKnowledgeSubject: StateFlow<String?> = _selectedKnowledgeSubject.asStateFlow()

    private val _knowledgeCoursesMap = MutableStateFlow(appPreferences.getKnowledgeCoursesMap())
    val knowledgeCoursesMap: StateFlow<Map<String, List<String>>> = _knowledgeCoursesMap.asStateFlow()

    private val _pendingKnowledgeReturnNoteId = MutableStateFlow<Long?>(null)
    val pendingKnowledgeReturnNoteId: StateFlow<Long?> = _pendingKnowledgeReturnNoteId.asStateFlow()

    fun setFlashcardSrsByNote(map: Map<Long, Map<Int, FlashcardSrsState>>) {
        _flashcardSrsByNote.value = map
    }

    fun openKnowledgeEditor(
        note: StudyNoteEntity? = null,
        defaultFolderId: String? = null,
        defaultCourse: String = "",
        defaultSubject: String = "",
        defaultLinkedPaperId: Long? = null,
        prefillTitle: String = "",
        prefillContent: String = "",
        defaultCollectionType: KnowledgeCollectionType = KnowledgeCollectionType.ONE_LINERS,
        defaultFormatRule: KnowledgeFormatRule? = null
    ) {
        val resolvedCourse = note?.course?.trim()?.ifBlank {
            defaultCourse.trim().ifBlank { resolveRootFolderName(note.folderId ?: defaultFolderId) }
        } ?: defaultCourse.trim().ifBlank {
            resolveRootFolderName(defaultFolderId)
        }
        _knowledgeEditorDraft.value = KnowledgeEditorDraft(
            note = note,
            defaultFolderId = defaultFolderId,
            defaultCourse = resolvedCourse,
            defaultSubject = defaultSubject,
            defaultLinkedPaperId = defaultLinkedPaperId,
            prefillTitle = prefillTitle,
            prefillContent = prefillContent,
            defaultCollectionType = defaultCollectionType,
            defaultFormatRule = defaultFormatRule
        )
    }

    fun closeKnowledgeEditor() {
        _knowledgeEditorDraft.value = null
    }

    fun openKnowledgeReader(noteId: Long) {
        routeScrollMemory.markForward("knowledge_reader:$noteId")
        _activeKnowledgeReaderNoteId.value = noteId
    }

    fun closeKnowledgeReader() {
        val c = _selectedKnowledgeCourse.value ?: "ALL"
        val s = _selectedKnowledgeSubject.value ?: "ALL"
        routeScrollMemory.markBack("knowledge_root:$c:$s")
        _activeKnowledgeReaderNoteId.value = null
    }

    fun openRootKnowledgeLibrary() {
        routeScrollMemory.markForward("knowledge_root:ALL:ALL")
        _showRootKnowledgeLibrary.value = true
    }

    fun closeRootKnowledgeLibrary() {
        _showRootKnowledgeLibrary.value = false
    }

    fun selectKnowledgeCourse(course: String?) {
        if (course != null) {
            routeScrollMemory.markForward("knowledge_root:$course:ALL")
        } else {
            routeScrollMemory.markBack("knowledge_root:ALL:ALL")
        }
        _selectedKnowledgeCourse.value = course
        _selectedKnowledgeSubject.value = null
    }

    fun selectKnowledgeSubject(subject: String?) {
        val c = _selectedKnowledgeCourse.value ?: "ALL"
        if (subject != null) {
            routeScrollMemory.markForward("knowledge_root:$c:$subject")
        } else {
            routeScrollMemory.markBack("knowledge_root:$c:ALL")
        }
        _selectedKnowledgeSubject.value = subject
    }

    fun resolveRootFolderName(folderId: String?): String {
        if (folderId.isNullOrBlank() || folderId == "all") return ""
        val folderMap = foldersProvider().associateBy { it.id }
        var cur = folderMap[folderId] ?: return ""
        var guard = 0
        while (cur.parentId != null && guard < 16) {
            cur = folderMap[cur.parentId] ?: break
            guard++
        }
        return cur.name.trim()
    }

    private fun registerCourseSubjectInternal(course: String, subject: String) {
        val cleanCourse = course.trim()
        if (cleanCourse.isBlank()) return
        val cleanSubject = subject.trim()
        val current = _knowledgeCoursesMap.value.toMutableMap()
        val existingSubjects = current[cleanCourse].orEmpty().toMutableList()
        if (cleanSubject.isNotBlank() && existingSubjects.none { it.equals(cleanSubject, ignoreCase = true) }) {
            existingSubjects.add(cleanSubject)
        }
        current[cleanCourse] = existingSubjects
        _knowledgeCoursesMap.value = current
        appPreferences.saveKnowledgeCoursesMap(current)
    }

    fun createKnowledgeCourse(rawCourseName: String): Boolean {
        val clean = rawCourseName.trim()
        if (clean.isBlank()) return false
        val current = _knowledgeCoursesMap.value.toMutableMap()
        val existingKey = current.keys.firstOrNull { it.equals(clean, ignoreCase = true) }
        if (existingKey == null) {
            current[clean] = emptyList()
            _knowledgeCoursesMap.value = current
            appPreferences.saveKnowledgeCoursesMap(current)
            onStatusMessage("Created Course: $clean")
        }
        _selectedKnowledgeCourse.value = existingKey ?: clean
        _selectedKnowledgeSubject.value = null
        return true
    }

    fun addSubjectToKnowledgeCourse(courseName: String, rawSubjectName: String): Boolean {
        val cleanCourse = courseName.trim()
        val cleanSubject = rawSubjectName.trim()
        if (cleanCourse.isBlank() || cleanSubject.isBlank()) return false
        registerCourseSubjectInternal(cleanCourse, cleanSubject)
        _selectedKnowledgeCourse.value = cleanCourse
        _selectedKnowledgeSubject.value = cleanSubject
        onStatusMessage("Added Subject \"$cleanSubject\" to $cleanCourse")
        return true
    }

    fun renameKnowledgeCourse(oldCourse: String, newCourse: String) {
        val cleanOld = oldCourse.trim()
        val cleanNew = newCourse.trim()
        if (cleanOld.isBlank() || cleanNew.isBlank() || cleanOld == cleanNew) return
        val current = _knowledgeCoursesMap.value.toMutableMap()
        val oldSubs = current.remove(cleanOld).orEmpty()
        val mergedSubs = (current[cleanNew].orEmpty() + oldSubs).distinct()
        current[cleanNew] = mergedSubs
        _knowledgeCoursesMap.value = current
        appPreferences.saveKnowledgeCoursesMap(current)
        if (_selectedKnowledgeCourse.value == cleanOld) {
            _selectedKnowledgeCourse.value = cleanNew
        }
        scope.launch(Dispatchers.IO) {
            studyNoteDao.renameCourse(cleanOld, cleanNew)
            withContext(Dispatchers.Main) {
                onStatusMessage("Renamed Course to \"$cleanNew\"")
            }
        }
    }

    fun renameKnowledgeSubject(courseName: String, oldSubject: String, newSubject: String) {
        val cleanCourse = courseName.trim()
        val cleanOld = oldSubject.trim()
        val cleanNew = newSubject.trim()
        if (cleanCourse.isBlank() || cleanOld.isBlank() || cleanNew.isBlank() || cleanOld == cleanNew) return
        val current = _knowledgeCoursesMap.value.toMutableMap()
        val subs = current[cleanCourse].orEmpty().map { if (it == cleanOld) cleanNew else it }.distinct()
        current[cleanCourse] = subs
        _knowledgeCoursesMap.value = current
        appPreferences.saveKnowledgeCoursesMap(current)
        if (_selectedKnowledgeSubject.value == cleanOld) {
            _selectedKnowledgeSubject.value = cleanNew
        }
        scope.launch(Dispatchers.IO) {
            studyNoteDao.renameSubjectInCourse(cleanCourse, cleanOld, cleanNew)
            withContext(Dispatchers.Main) {
                onStatusMessage("Renamed Subject to \"$cleanNew\"")
            }
        }
    }

    fun assignNoteCourseAndSubject(noteId: Long, courseName: String, subjectName: String) {
        val cleanCourse = courseName.trim()
        val cleanSubject = subjectName.trim()
        if (noteId <= 0L || cleanSubject.isBlank()) return
        if (cleanCourse.isNotBlank()) {
            registerCourseSubjectInternal(cleanCourse, cleanSubject)
        }
        scope.launch(Dispatchers.IO) {
            studyNoteDao.assignCourseAndSubject(noteId, cleanCourse, cleanSubject)
            withContext(Dispatchers.Main) {
                onStatusMessage("Moved to ${if (cleanCourse.isNotBlank()) "$cleanCourse → " else ""}$cleanSubject")
            }
        }
    }

    fun saveStudyNote(
        id: Long = 0L,
        title: String,
        subject: String,
        sourceAi: String,
        rawContent: String,
        folderId: String?,
        collectionType: KnowledgeCollectionType = KnowledgeCollectionType.ONE_LINERS,
        customLabel: String = "",
        linkedPaperId: Long? = null,
        formatRule: KnowledgeFormatRule = KnowledgeFormatRule(collectionType = collectionType),
        course: String = "",
        onSaved: (Long) -> Unit = {}
    ) {
        val cleanContent = rawContent.trim()
        if (cleanContent.isBlank()) {
            onStatusMessage("Knowledge set content cannot be empty")
            return
        }
        val cleanTitle = title.trim().ifBlank {
            cleanContent.lineSequence().firstOrNull { it.isNotBlank() }
                ?.replace(Regex("""^[#>*\-\d.\s]+"""), "")
                ?.take(48)
                ?.ifBlank { "Knowledge Set" }
                ?: "Knowledge Set"
        }
        val cleanSource = sourceAi.trim().ifBlank { StudyNoteParser.detectSourceHint(cleanContent) }
        val cleanCourse = course.trim().ifBlank {
            if (subject.contains(">")) subject.substringBefore(">").trim()
            else resolveRootFolderName(folderId)
        }
        val cleanSubject = subject.trim().let {
            if (it.contains(">")) it.substringAfterLast(">").trim() else it
        }.ifBlank {
            if (!folderId.isNullOrBlank()) fullFolderPathProvider(folderId).substringAfterLast(">").trim()
            else "General Notes"
        }
        if (cleanCourse.isNotBlank()) {
            registerCourseSubjectInternal(cleanCourse, cleanSubject)
        }
        val effectiveRule = formatRule.copy(
            collectionType = collectionType,
            customCollectionLabel = customLabel.trim()
        )

        scope.launch(Dispatchers.IO) {
            val existing = if (id > 0L) studyNoteDao.getStudyNoteById(id) else null
            val now = System.currentTimeMillis()
            val savedId = if (existing != null) {
                studyNoteDao.updateStudyNote(
                    existing.copy(
                        title = cleanTitle,
                        subject = cleanSubject,
                        course = cleanCourse.ifBlank { existing.course },
                        sourceAi = cleanSource,
                        rawContent = cleanContent,
                        folderId = folderId,
                        collectionType = collectionType.code,
                        customLabel = customLabel.trim(),
                        linkedPaperId = linkedPaperId,
                        formatRuleJson = effectiveRule.toJson(),
                        updatedAt = now
                    )
                )
                existing.id
            } else {
                studyNoteDao.insertStudyNote(
                    StudyNoteEntity(
                        folderId = folderId,
                        title = cleanTitle,
                        subject = cleanSubject,
                        course = cleanCourse,
                        sourceAi = cleanSource,
                        rawContent = cleanContent,
                        collectionType = collectionType.code,
                        customLabel = customLabel.trim(),
                        linkedPaperId = linkedPaperId,
                        formatRuleJson = effectiveRule.toJson(),
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
            withContext(Dispatchers.Main) {
                onStatusMessage(if (existing != null) "Updated Knowledge Set: $cleanTitle" else "Saved Knowledge Set: $cleanTitle")
                onSaved(savedId)
            }
        }
    }

    fun appendToStudyNote(
        noteId: Long,
        rawAppendText: String,
        skipDuplicates: Boolean = true,
        onCompleted: (addedUnits: Int, skippedDuplicates: Int) -> Unit = { _, _ -> }
    ) {
        if (noteId <= 0L || rawAppendText.isBlank()) {
            onStatusMessage("Nothing to append")
            onCompleted(0, 0)
            return
        }
        scope.launch(Dispatchers.IO) {
            val existing = studyNoteDao.getStudyNoteById(noteId)
            if (existing == null) {
                withContext(Dispatchers.Main) {
                    onStatusMessage("Knowledge set not found")
                    onCompleted(0, 0)
                }
                return@launch
            }
            val rule = existing.parsedFormatRule()
            val preview = StudyNoteParser.prepareAppendedContent(
                existingRaw = existing.rawContent,
                newRaw = rawAppendText,
                rule = rule,
                skipDuplicates = skipDuplicates
            )
            if (preview.appendSegment.isBlank()) {
                withContext(Dispatchers.Main) {
                    onStatusMessage(
                        if (preview.skippedDuplicatesCount > 0) {
                            "All ${preview.skippedDuplicatesCount} item(s) already exist in this set"
                        } else {
                            "No valid new items found to append"
                        }
                    )
                    onCompleted(0, preview.skippedDuplicatesCount)
                }
                return@launch
            }
            studyNoteDao.updateStudyNote(
                existing.copy(
                    rawContent = preview.combinedContent,
                    updatedAt = System.currentTimeMillis()
                )
            )
            withContext(Dispatchers.Main) {
                val added = preview.addedUnitCount.coerceAtLeast(if (preview.structuralBlocksCount > 0) 1 else 0)
                val msg = if (preview.skippedDuplicatesCount > 0) {
                    "Appended $added item(s) (${preview.skippedDuplicatesCount} duplicate(s) skipped)"
                } else {
                    "Appended $added item(s) to ${existing.title}"
                }
                onStatusMessage(msg)
                onCompleted(added, preview.skippedDuplicatesCount)
            }
        }
    }

    fun toggleStudyNoteLineBookmark(note: StudyNoteEntity, blockIndex: Int) {
        scope.launch(Dispatchers.IO) {
            val fresh = studyNoteDao.getStudyNoteById(note.id) ?: note
            val current = fresh.getBookmarkedIndices().toMutableSet()
            if (blockIndex in current) current.remove(blockIndex) else current.add(blockIndex)
            studyNoteDao.updateStudyNote(fresh.withBookmarkedIndices(current))
        }
    }

    fun toggleStudyNoteBlockMastered(note: StudyNoteEntity, blockIndex: Int) {
        scope.launch(Dispatchers.IO) {
            val fresh = studyNoteDao.getStudyNoteById(note.id) ?: note
            val current = fresh.getMasteredIndices().toMutableSet()
            if (blockIndex in current) current.remove(blockIndex) else current.add(blockIndex)
            studyNoteDao.updateStudyNote(fresh.withMasteredIndices(current))
        }
    }

    fun reviewFlashcard(note: StudyNoteEntity, blockIndex: Int, rating: SrsRating) {
        val now = TrustedTimeManager.getTrustedTimeMillis()
        val noteMap = _flashcardSrsByNote.value[note.id].orEmpty()
        val updatedCard = SpacedRepetitionEngine.computeNextState(
            current = noteMap[blockIndex],
            blockIndex = blockIndex,
            rating = rating,
            nowMillis = now
        )
        val updatedNoteMap = noteMap + (blockIndex to updatedCard)
        _flashcardSrsByNote.value = _flashcardSrsByNote.value + (note.id to updatedNoteMap)

        scope.launch(Dispatchers.IO) {
            appPreferences.saveFlashcardSrsMap(note.id, updatedNoteMap)
            val fresh = studyNoteDao.getStudyNoteById(note.id) ?: note
            val currentMastered = fresh.getMasteredIndices().toMutableSet()
            val shouldBeMastered = rating == SrsRating.EASY || SpacedRepetitionEngine.isMasteredBySrs(updatedCard)
            val changed = if (rating == SrsRating.AGAIN) {
                currentMastered.remove(blockIndex)
            } else if (shouldBeMastered) {
                currentMastered.add(blockIndex)
            } else {
                false
            }
            if (changed) {
                studyNoteDao.updateStudyNote(fresh.withMasteredIndices(currentMastered))
            }
        }
    }

    fun resetFlashcardSrsProgress(note: StudyNoteEntity) {
        _flashcardSrsByNote.value = _flashcardSrsByNote.value - note.id
        scope.launch(Dispatchers.IO) {
            appPreferences.clearFlashcardSrsMap(note.id)
            val fresh = studyNoteDao.getStudyNoteById(note.id) ?: note
            if (fresh.getMasteredIndices().isNotEmpty()) {
                studyNoteDao.updateStudyNote(fresh.withMasteredIndices(emptySet()))
            }
            withContext(Dispatchers.Main) {
                onStatusMessage("Reset spaced repetition schedule for ${note.title}")
            }
        }
    }

    fun deleteStudyNote(note: StudyNoteEntity) {
        _flashcardSrsByNote.value = _flashcardSrsByNote.value - note.id
        scope.launch(Dispatchers.IO) {
            appPreferences.clearFlashcardSrsMap(note.id)
            studyNoteDao.deleteStudyNote(note)
            withContext(Dispatchers.Main) {
                if (_activeKnowledgeReaderNoteId.value == note.id) {
                    _activeKnowledgeReaderNoteId.value = null
                }
                onStatusMessage("Deleted Knowledge Set: ${note.title}")
            }
        }
    }

    fun assignStudyNoteToFolder(noteId: Long, folderId: String?) {
        scope.launch(Dispatchers.IO) {
            studyNoteDao.assignNoteToFolder(noteId, folderId)
            withContext(Dispatchers.Main) {
                onStatusMessage("Moved Knowledge Set")
            }
        }
    }

    fun createWeakAreaKnowledgeSetFromTest(
        paper: QuestionPaper,
        incorrectNums: Set<Int>,
        unattendedNums: Set<Int>,
        answers: Map<Int, String>,
        rollNumber: String? = null,
        bookletNumber: String? = null,
        bookletCode: String? = null,
        attemptId: Long? = null
    ) {
        val ctx = weakAreaContextProvider()
        val linkedId = if (paper.id > 0L) paper.id else ctx.currentPaperEntityId
        val currentAttempt = (attemptId ?: ctx.currentAttemptId)?.let { aId ->
            ctx.attempts.find { it.id == aId }
        }

        val resolvedRoll = rollNumber?.takeIf { it.isNotBlank() }
            ?: currentAttempt?.getCandidateRollNumber()?.takeIf { it.isNotBlank() }
            ?: ctx.examConfig.rollNumber.takeIf { it.isNotBlank() }
            ?: paper.metadata.rollNumber.takeIf { it.isNotBlank() }
            ?: "UNASSIGNED"

        val resolvedBooklet = bookletNumber?.takeIf { it.isNotBlank() }
            ?: currentAttempt?.getCandidateBookletNumber()?.takeIf { it.isNotBlank() }
            ?: ctx.examConfig.bookletNumber.takeIf { it.isNotBlank() }
            ?: paper.metadata.bookletNumber.takeIf { it.isNotBlank() }
            ?: "0000001"

        val resolvedCode = bookletCode?.takeIf { it.isNotBlank() }
            ?: currentAttempt?.getCandidateBookletCode()?.takeIf { it.isNotBlank() }
            ?: ctx.examConfig.seriesCode.takeIf { it.isNotBlank() }
            ?: paper.metadata.setNumber.takeIf { it.isNotBlank() }
            ?: "Set A"

        val resolvedAttemptId = attemptId ?: ctx.currentAttemptId
        val attemptSuffix = if (resolvedAttemptId != null && resolvedAttemptId > 0L) " #$resolvedAttemptId" else ""

        val noteTitle = "Weak Areas: ${paper.metadata.title} (Roll $resolvedRoll • Bklt $resolvedBooklet • Set $resolvedCode$attemptSuffix)".take(96)

        scope.launch(Dispatchers.IO) {
            val existingNotes = if (linkedId != null && linkedId > 0L) {
                studyNoteDao.getNotesLinkedToPaperOnce(linkedId)
            } else emptyList()

            val existingNote = existingNotes.find { note ->
                note.collectionType == KnowledgeCollectionType.WEAK_AREA_REVIEW.code &&
                    (note.title == noteTitle ||
                        (note.rawContent.contains("Roll No: `$resolvedRoll`") && note.rawContent.contains("Booklet No: `$resolvedBooklet`")))
            }

            val content = StudyNoteParser.buildWeakAreaNoteContent(
                paper = paper,
                incorrectNums = incorrectNums,
                unattendedNums = unattendedNums,
                answers = answers,
                rollNumber = resolvedRoll,
                bookletNumber = resolvedBooklet,
                bookletCode = resolvedCode,
                attemptId = resolvedAttemptId,
                attemptTimestamp = currentAttempt?.submittedAt ?: currentAttempt?.createdAt,
                score = currentAttempt?.score,
                totalMarks = (paper.questions.size * (paper.metadata.positiveMarks.takeIf { it > 0 } ?: 4.0))
            )

            val targetId = existingNote?.id ?: 0L
            withContext(Dispatchers.Main) {
                saveStudyNote(
                    id = targetId,
                    title = noteTitle,
                    subject = paper.metadata.subject,
                    sourceAi = "Test Review",
                    rawContent = content,
                    folderId = paper.metadata.folderId,
                    collectionType = KnowledgeCollectionType.WEAK_AREA_REVIEW,
                    customLabel = "Weak Areas",
                    linkedPaperId = linkedId,
                    formatRule = KnowledgeFormatRule(
                        collectionType = KnowledgeCollectionType.WEAK_AREA_REVIEW,
                        customCollectionLabel = "Weak Areas",
                        preserveNestedBullets = true
                    ),
                    course = resolveRootFolderName(paper.metadata.folderId),
                    onSaved = { newId ->
                        val action = if (targetId > 0L) "Updated existing" else "Created unique"
                        onStatusMessage("$action Weak Areas Knowledge Set: $noteTitle")
                        openKnowledgeReader(newId)
                    }
                )
            }
        }
    }

    fun syncLinkedKnowledgeSetTitles(paperId: Long, oldTitle: String, newTitle: String) {
        if (paperId <= 0L || oldTitle.isBlank() || newTitle.isBlank() || oldTitle == newTitle) return
        scope.launch(Dispatchers.IO) {
            val linkedNotes = studyNoteDao.getNotesLinkedToPaperOnce(paperId)
            if (linkedNotes.isEmpty()) return@launch

            linkedNotes.forEach { note ->
                val updatedTitle = if (note.title.contains(oldTitle, ignoreCase = true)) {
                    note.title.replace(oldTitle, newTitle, ignoreCase = true)
                } else if (note.collectionType == KnowledgeCollectionType.WEAK_AREA_REVIEW.code) {
                    note.title.replaceFirst(Regex("""^Weak Areas:\s*[^(\[]+"""), "Weak Areas: $newTitle ")
                } else {
                    note.title
                }

                val updatedRaw = if (note.rawContent.contains(oldTitle, ignoreCase = true)) {
                    note.rawContent.replace(oldTitle, newTitle, ignoreCase = true)
                } else {
                    note.rawContent
                }

                if (updatedTitle != note.title || updatedRaw != note.rawContent) {
                    studyNoteDao.updateStudyNote(
                        note.copy(
                            title = updatedTitle.take(120),
                            rawContent = updatedRaw,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    fun compileActiveRecallSetForSubjectOrFolder(
        folderId: String?,
        subjectName: String,
        courseName: String = ""
    ) {
        scope.launch(Dispatchers.IO) {
            val allPapers = paperDao.getAllPapersOnce()
            val coursePapersEntities = allPapers.filter { p ->
                if (!folderId.isNullOrBlank() && folderId != "all") {
                    p.folderId == folderId || (subjectName.isNotBlank() && p.subject.equals(subjectName, ignoreCase = true))
                } else if (subjectName.isNotBlank() && subjectName != "All") {
                    p.subject.equals(subjectName, ignoreCase = true)
                } else {
                    true
                }
            }

            val targetFolderId = if (!folderId.isNullOrBlank() && folderId != "all") folderId else null
            val resolvedCourse = courseName.trim().ifBlank { resolveRootFolderName(targetFolderId) }
            val resolvedSubject = subjectName.trim().ifBlank {
                coursePapersEntities.firstOrNull()?.subject ?: "General Studies"
            }

            val courseNotes = if (!targetFolderId.isNullOrBlank()) {
                studyNoteDao.getNotesForFolderOnce(targetFolderId)
            } else {
                studyNoteDao.getAllStudyNotesOnce().filter {
                    it.subject.equals(resolvedSubject, ignoreCase = true) &&
                        (resolvedCourse.isBlank() || it.effectiveCourseLabel().equals(resolvedCourse, ignoreCase = true))
                }
            }

            if (coursePapersEntities.isEmpty() && courseNotes.isEmpty()) {
                withContext(Dispatchers.Main) {
                    onStatusMessage("No study material found in $resolvedSubject to compile.")
                }
                return@launch
            }

            val parsedPapers = coursePapersEntities.map(paperExporter)

            val compiledContent = StudyNoteParser.compileSubjectActiveRecallSet(
                subjectName = resolvedSubject,
                papers = parsedPapers,
                existingNotes = courseNotes,
                courseOrFolderTitle = if (resolvedCourse.isNotBlank()) "$resolvedCourse • $resolvedSubject" else resolvedSubject
            )

            val masterTitle = "Master Active Recall: $resolvedSubject".take(80)

            val existingMasterNote = courseNotes.find { note ->
                note.title.startsWith("Master Active Recall: $resolvedSubject", ignoreCase = true) ||
                    (targetFolderId != null && note.folderId == targetFolderId && note.title.startsWith("Master Active Recall", ignoreCase = true))
            }

            val targetNoteId = existingMasterNote?.id ?: 0L
            val now = System.currentTimeMillis()

            val finalNoteId = if (existingMasterNote != null) {
                studyNoteDao.updateStudyNote(
                    existingMasterNote.copy(
                        title = masterTitle,
                        subject = resolvedSubject,
                        course = resolvedCourse.ifBlank { existingMasterNote.course },
                        rawContent = compiledContent,
                        updatedAt = now
                    )
                )
                existingMasterNote.id
            } else {
                studyNoteDao.insertStudyNote(
                    StudyNoteEntity(
                        folderId = targetFolderId,
                        title = masterTitle,
                        subject = resolvedSubject,
                        course = resolvedCourse,
                        sourceAi = "Course Compiler",
                        rawContent = compiledContent,
                        collectionType = KnowledgeCollectionType.MULTI_LINER.code,
                        customLabel = "Course Master",
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }

            withContext(Dispatchers.Main) {
                val action = if (targetNoteId > 0L) "Updated" else "Compiled"
                onStatusMessage("$action Master Active Recall for $resolvedSubject (${parsedPapers.size} Sets, ${courseNotes.size} Notes)")
                openKnowledgeReader(finalNoteId)
            }
        }
    }

    fun openMcqDraftFromKnowledgeSet(note: StudyNoteEntity) {
        val draft = StudyNoteParser.convertNoteBlocksToMcqDraft(note)
        if (draft.isBlank()) {
            onStatusMessage("Add structured key-value lines or Multi-Liner cards first to generate MCQs.")
            return
        }
        _pendingKnowledgeReturnNoteId.value = note.id
        _activeKnowledgeReaderNoteId.value = null
        _knowledgeEditorDraft.value = null
        onOpenMcqDraftText(draft)
        onStatusMessage("Generated MCQ draft from \"${note.title}\" in Exam Tools")
    }

    fun returnFromKnowledgeMcqDraft(): Boolean {
        val noteId = _pendingKnowledgeReturnNoteId.value ?: return false
        _pendingKnowledgeReturnNoteId.value = null
        onNavigateBackFromMcqDraft()
        _activeKnowledgeReaderNoteId.value = noteId
        return true
    }

    fun clearPendingKnowledgeReturnNoteId() {
        _pendingKnowledgeReturnNoteId.value = null
    }
}
