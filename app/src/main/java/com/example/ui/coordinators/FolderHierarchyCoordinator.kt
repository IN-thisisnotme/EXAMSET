package com.example.ui.coordinators

import com.example.data.AttemptEntity
import com.example.data.ExamSetPreferences
import com.example.data.PaperDao
import com.example.data.PaperEntity
import com.example.data.StudyNoteEntity
import com.example.data.effectiveCategory
import com.example.model.FolderItem
import com.example.model.PaperCategory
import com.example.model.QuestionPaper
import com.example.ui.LibraryIndexState
import com.example.ui.components.resolveFolderBySubjectPath
import com.example.util.ExamNumberGenerator
import com.example.util.PaperLanguageDetector
import com.example.util.TrustedTimeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Manages hierarchical library folders, breadcrumbs, paper/folder assignment,
 * category classification, and precomputed library indexing.
 */
class FolderHierarchyCoordinator(
    private val scope: CoroutineScope,
    private val paperDao: PaperDao,
    private val appPreferences: ExamSetPreferences,
    private val savedPapersFlow: StateFlow<List<PaperEntity>>,
    allAttemptsFlow: StateFlow<List<AttemptEntity>>,
    studyNotesFlow: StateFlow<List<StudyNoteEntity>>,
    private val activePaperIdProvider: () -> Long?,
    private val currentPaperProvider: () -> QuestionPaper?,
    private val onUpdateCurrentPaper: (QuestionPaper) -> Unit,
    private val onStatusMessage: (String) -> Unit
) {
    private val _folders = MutableStateFlow<List<FolderItem>>(appPreferences.getCustomFolders())
    val folders: StateFlow<List<FolderItem>> = _folders.asStateFlow()

    private val _lastActiveFolderId = MutableStateFlow<String>(appPreferences.getLastActiveFolderId())
    val lastActiveFolderId: StateFlow<String> = _lastActiveFolderId.asStateFlow()

    val libraryIndex: StateFlow<LibraryIndexState> = combine(
        savedPapersFlow,
        allAttemptsFlow,
        _folders,
        studyNotesFlow
    ) { papers, attempts, folderList, notes ->
        val attemptsByPaper = attempts.groupBy { it.paperId }
        val completedIds = mutableSetOf<Long>()
        val inProgressIds = mutableSetOf<Long>()
        val latestSubmitted = mutableMapOf<Long, AttemptEntity>()

        attemptsByPaper.forEach { (paperId, list) ->
            val submitted = list.filter { it.isSubmitted }
            if (submitted.isNotEmpty()) {
                completedIds.add(paperId)
                submitted.maxByOrNull { it.submittedAt ?: it.createdAt }?.let {
                    latestSubmitted[paperId] = it
                }
            } else if (list.any { !it.isSubmitted }) {
                inProgressIds.add(paperId)
            }
        }

        val papersByFolder = papers.groupBy { it.folderId }
        val notesByFolder = notes.groupBy { it.folderId }
        val childrenByParent = folderList.groupBy { it.parentId }
        val oneMonthAgo = System.currentTimeMillis() - (30L * 24L * 60L * 60L * 1000L)

        val directCounts = mutableMapOf<String, Int>()
        val totalCounts = mutableMapOf<String, Int>()
        val completedCounts = mutableMapOf<String, Int>()
        val monthlyCounts = mutableMapOf<String, Int>()
        val notesCounts = mutableMapOf<String, Int>()
        val folderLangs = mutableMapOf<String, List<String>>()

        val paperLanguagesById = papers.associate { p ->
            val langs = runCatching {
                PaperLanguageDetector.detectLanguagesCached(p.id, p.updatedAt, p.rawText, p.title)
            }.getOrElse { listOf("English") }
            p.id to langs
        }

        for (folder in folderList) {
            val desc = mutableSetOf(folder.id)
            val queue = ArrayDeque<String>()
            queue.add(folder.id)
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                val children = childrenByParent[cur] ?: continue
                for (child in children) {
                    if (desc.add(child.id)) queue.add(child.id)
                }
            }
            val direct = papersByFolder[folder.id].orEmpty()
            val allInSubtree = desc.flatMap { dId -> papersByFolder[dId].orEmpty() }
            val allNotesInSubtree = desc.sumOf { dId -> notesByFolder[dId]?.size ?: 0 } +
                allInSubtree.count { it.effectiveCategory() == PaperCategory.STUDY_NOTES }

            directCounts[folder.id] = direct.size
            totalCounts[folder.id] = allInSubtree.size
            completedCounts[folder.id] = allInSubtree.count { it.id in completedIds }
            monthlyCounts[folder.id] = allInSubtree.count { it.updatedAt >= oneMonthAgo }
            notesCounts[folder.id] = allNotesInSubtree
            folderLangs[folder.id] = allInSubtree
                .flatMap { paperLanguagesById[it.id].orEmpty() }
                .distinct()
        }

        val suggested = papers.firstOrNull { it.id in inProgressIds }
            ?: papers.firstOrNull { it.id !in completedIds && it.effectiveCategory() != PaperCategory.STUDY_NOTES }
            ?: papers.firstOrNull()

        val attempted = papers.filter { it.id in completedIds || it.id in inProgressIds }
        val weakPapers = papers.filter { p ->
            val att = latestSubmitted[p.id] ?: return@filter false
            val totalQ = att.totalQuestions.coerceAtLeast(1)
            (att.correctCount.toDouble() / totalQ) < 0.65 || att.incorrectCount >= 3
        }
        val mocks = papers.filter {
            val cat = it.effectiveCategory()
            cat == PaperCategory.MOCK_TEST || cat == PaperCategory.SECTIONAL
        }
        val pyqs = papers.filter { it.effectiveCategory() == PaperCategory.PYQ }

        LibraryIndexState(
            attemptsByPaperId = attemptsByPaper,
            completedPaperIds = completedIds,
            inProgressPaperIds = inProgressIds,
            latestSubmittedAttemptByPaperId = latestSubmitted,
            folderDirectCounts = directCounts,
            folderTotalCounts = totalCounts,
            folderCompletedCounts = completedCounts,
            folderMonthlyCounts = monthlyCounts,
            folderNotesCounts = notesCounts,
            folderLanguages = folderLangs,
            paperLanguagesById = paperLanguagesById,
            suggestedNextPaper = suggested,
            attemptedPapers = attempted,
            weakAccuracyPapers = weakPapers,
            mockPapers = mocks,
            pyqPapers = pyqs
        )
    }.conflate().catch { emit(LibraryIndexState()) }.flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.Eagerly, LibraryIndexState())

    fun setLastActiveFolderId(folderId: String) {
        _lastActiveFolderId.value = folderId
        appPreferences.setLastActiveFolderId(folderId)
    }

    fun applyRestoredFolders(refreshedFolders: List<FolderItem>, refreshedActiveFolderId: String) {
        _folders.value = refreshedFolders
        _lastActiveFolderId.value = refreshedActiveFolderId
    }

    fun createFolderDirect(name: String, color: String, parentId: String? = null): FolderItem? {
        if (name.isBlank()) return null
        val existing = _folders.value.find { it.parentId == parentId && it.name.equals(name.trim(), ignoreCase = true) }
        if (existing != null) return existing

        val newFolder = FolderItem(
            id = "f-${System.currentTimeMillis().toString(36)}",
            name = name.trim(),
            color = color,
            parentId = parentId
        )
        val updated = _folders.value + newFolder
        _folders.value = updated
        appPreferences.saveCustomFolders(updated)
        val parentName = _folders.value.find { it.id == parentId }?.name
        onStatusMessage(
            if (parentName != null) {
                "Sub-folder \"${newFolder.name}\" created in $parentName"
            } else {
                "Folder created: ${newFolder.name}"
            }
        )
        return newFolder
    }

    fun createFolder(name: String, color: String, parentId: String? = null): FolderItem? {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return null

        val placeholder = "\u0000LITERAL_SLASH\u0000"
        val normalized = cleanName.replace("//", placeholder)

        if (normalized.contains("/") || normalized.contains(">")) {
            return resolveOrCreateFolderPath(cleanName, baseParentId = parentId, preferredColor = color)
        }

        val actualName = normalized.replace(placeholder, "/").trim()
        return createFolderDirect(actualName, color, parentId)
    }

    fun getSubfolders(parentId: String?): List<FolderItem> {
        return _folders.value.filter { it.parentId == parentId }
    }

    fun getAllDescendantFolderIds(folderId: String): Set<String> {
        val result = mutableSetOf(folderId)
        val queue = ArrayDeque<String>()
        queue.add(folderId)
        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            val children = _folders.value.filter { it.parentId == curr }.map { it.id }
            for (child in children) {
                if (result.add(child)) {
                    queue.add(child)
                }
            }
        }
        return result
    }

    fun getBreadcrumbPath(folderId: String?): List<FolderItem> {
        if (folderId == null || folderId == "all") return emptyList()
        val path = mutableListOf<FolderItem>()
        var curr = _folders.value.find { it.id == folderId }
        val visited = mutableSetOf<String>()
        while (curr != null && visited.add(curr.id)) {
            path.add(0, curr)
            curr = if (curr.parentId != null) _folders.value.find { it.id == curr.parentId } else null
        }
        return path
    }

    fun getFullFolderPath(folderId: String?): String {
        val crumbs = getBreadcrumbPath(folderId)
        return if (crumbs.isEmpty()) {
            "General"
        } else {
            crumbs.joinToString(" > ") { it.name }
        }
    }

    fun renameFolder(folderId: String, newName: String): Boolean {
        val cleanName = newName.trim()
        if (cleanName.isBlank()) return false
        val target = _folders.value.find { it.id == folderId } ?: return false
        if (target.name == cleanName) return true

        val now = TrustedTimeManager.getTrustedTimeMillis()
        val updatedFolders = _folders.value.map {
            if (it.id == folderId) it.copy(name = cleanName, updatedAt = now) else it
        }
        _folders.value = updatedFolders
        appPreferences.saveCustomFolders(updatedFolders)

        val affectedIds = getAllDescendantFolderIds(folderId)
        scope.launch(Dispatchers.IO) {
            val allPapers = paperDao.getAllPapers().first()
            allPapers.filter { it.folderId in affectedIds }.forEach { paper ->
                val newPath = getFullFolderPath(paper.folderId)
                paperDao.updatePaper(
                    paper.copy(
                        subject = newPath,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
        onStatusMessage("Renamed folder to \"$cleanName\"")
        return true
    }

    fun recolorFolder(folderId: String, newColor: String) {
        val target = _folders.value.find { it.id == folderId } ?: return
        if (target.color == newColor) return

        val now = TrustedTimeManager.getTrustedTimeMillis()
        val updatedFolders = _folders.value.map {
            if (it.id == folderId) it.copy(color = newColor, updatedAt = now) else it
        }
        _folders.value = updatedFolders
        appPreferences.saveCustomFolders(updatedFolders)
        onStatusMessage("Folder color updated")
    }

    fun reparentFolder(folderId: String, newParentId: String?): Boolean {
        val target = _folders.value.find { it.id == folderId } ?: return false
        if (target.parentId == newParentId) return true

        if (newParentId != null) {
            if (newParentId == folderId) {
                onStatusMessage("Cannot move folder into itself")
                return false
            }
            val descendants = getAllDescendantFolderIds(folderId)
            if (newParentId in descendants) {
                onStatusMessage("Cannot move folder into its own sub-folder")
                return false
            }
            val parentExists = _folders.value.any { it.id == newParentId }
            if (!parentExists) {
                onStatusMessage("Target parent folder not found")
                return false
            }
        }

        val now = TrustedTimeManager.getTrustedTimeMillis()
        val updatedFolders = _folders.value.map {
            if (it.id == folderId) it.copy(parentId = newParentId, updatedAt = now) else it
        }
        _folders.value = updatedFolders
        appPreferences.saveCustomFolders(updatedFolders)

        val affectedIds = getAllDescendantFolderIds(folderId)
        scope.launch(Dispatchers.IO) {
            val allPapers = paperDao.getAllPapers().first()
            allPapers.filter { it.folderId in affectedIds }.forEach { paper ->
                val newPath = getFullFolderPath(paper.folderId)
                paperDao.updatePaper(
                    paper.copy(
                        subject = newPath,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }

        val parentName = if (newParentId != null) _folders.value.find { it.id == newParentId }?.name ?: "Parent" else "Root"
        onStatusMessage("Moved \"${target.name}\" to $parentName")
        return true
    }

    fun deleteFolder(folderId: String) {
        val idsToDelete = getAllDescendantFolderIds(folderId)
        val updatedFolders = _folders.value.filter { it.id !in idsToDelete }
        _folders.value = updatedFolders
        appPreferences.saveCustomFolders(updatedFolders)

        scope.launch(Dispatchers.IO) {
            val allPapers = paperDao.getAllPapers().first()
            allPapers.filter { it.folderId in idsToDelete }.forEach { paper ->
                paperDao.updatePaper(
                    paper.copy(
                        folderId = null,
                        subject = "General",
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
        onStatusMessage("Folder and subfolders deleted")
    }

    fun duplicateFolder(
        sourceFolderId: String,
        newName: String,
        includePapers: Boolean = true,
        includeSubfolders: Boolean = true
    ): Boolean {
        val source = _folders.value.find { it.id == sourceFolderId } ?: return false
        val cleanName = newName.trim().ifBlank { "${source.name} (Copy)" }

        val idMap = mutableMapOf<String, String>()
        val newRootId = UUID.randomUUID().toString()
        idMap[source.id] = newRootId

        val clonedFolders = mutableListOf<FolderItem>()
        clonedFolders.add(
            source.copy(
                id = newRootId,
                name = cleanName,
                parentId = source.parentId,
                createdAt = System.currentTimeMillis()
            )
        )

        if (includeSubfolders) {
            val queue = ArrayDeque<String>()
            queue.add(source.id)
            while (queue.isNotEmpty()) {
                val currOldId = queue.removeFirst()
                val children = _folders.value.filter { it.parentId == currOldId }
                for (child in children) {
                    val newChildId = UUID.randomUUID().toString()
                    idMap[child.id] = newChildId
                    val parentNewId = idMap[currOldId]
                    clonedFolders.add(
                        child.copy(
                            id = newChildId,
                            parentId = parentNewId,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    queue.add(child.id)
                }
            }
        }

        val updatedFolders = _folders.value + clonedFolders
        _folders.value = updatedFolders
        appPreferences.saveCustomFolders(updatedFolders)

        if (includePapers) {
            scope.launch(Dispatchers.IO) {
                val allPapers = paperDao.getAllPapers().first()
                val targetPapers = allPapers.filter { it.folderId != null && it.folderId in idMap.keys }
                for (paper in targetPapers) {
                    val targetNewFolderId = idMap[paper.folderId]
                    val newSubject = getFullFolderPath(targetNewFolderId)
                    val clonedTitle = if (paper.folderId == source.id && !includeSubfolders) {
                        "${paper.title} (Copy)"
                    } else {
                        paper.title
                    }
                    val clonedPaper = paper.copy(
                        id = 0L,
                        title = clonedTitle,
                        folderId = targetNewFolderId,
                        subject = newSubject,
                        rollNumber = ExamNumberGenerator.generateRollNumber(),
                        bookletNumber = ExamNumberGenerator.generateBookletNumber(),
                        createdAt = System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                    paperDao.insertPaper(clonedPaper)
                }
            }
        }

        onStatusMessage("Duplicated \"${source.name}\" (${clonedFolders.size} folder${if (clonedFolders.size > 1) "s" else ""})")
        return true
    }

    fun assignPaperToFolder(paper: PaperEntity, folderId: String?, displaySubject: String) {
        scope.launch(Dispatchers.IO) {
            val updated = paper.copy(
                folderId = folderId,
                subject = displaySubject.trim(),
                updatedAt = System.currentTimeMillis()
            )
            paperDao.updatePaper(updated)
            if (activePaperIdProvider() == paper.id) {
                val currentP = currentPaperProvider()
                if (currentP != null) {
                    val updatedMeta = currentP.metadata.copy(
                        folderId = folderId,
                        subject = displaySubject.trim()
                    )
                    onUpdateCurrentPaper(currentP.copy(metadata = updatedMeta))
                }
            }
            onStatusMessage("Moved to $displaySubject")
        }
    }

    fun assignPaperToFolder(paper: PaperEntity, folderName: String) {
        val targetFolder = _folders.value.find { it.name.equals(folderName, ignoreCase = true) }
        val targetId = targetFolder?.id
        assignPaperToFolder(paper, targetId, folderName)
    }

    fun movePapersToFolder(paperIds: Set<Long>, folderId: String?, displaySubject: String) {
        scope.launch(Dispatchers.IO) {
            val allPapers = savedPapersFlow.value
            val targets = allPapers.filter { it.id in paperIds }
            targets.forEach { p ->
                val updated = p.copy(
                    folderId = folderId,
                    subject = displaySubject.trim(),
                    updatedAt = System.currentTimeMillis()
                )
                paperDao.updatePaper(updated)
            }
            val currentId = activePaperIdProvider()
            if (currentId != null && currentId in paperIds) {
                val currentP = currentPaperProvider()
                if (currentP != null) {
                    val updatedMeta = currentP.metadata.copy(
                        folderId = folderId,
                        subject = displaySubject.trim()
                    )
                    onUpdateCurrentPaper(currentP.copy(metadata = updatedMeta))
                }
            }
            onStatusMessage("Moved ${targets.size} sets to $displaySubject")
        }
    }

    fun updatePaperCategory(paperId: Long, category: PaperCategory) {
        scope.launch(Dispatchers.IO) {
            paperDao.updatePaperCategory(paperId, category.code, System.currentTimeMillis())
            if (activePaperIdProvider() == paperId) {
                val active = currentPaperProvider()
                if (active != null) {
                    val updatedMeta = active.metadata.copy(manualCategory = category.code)
                    withContext(Dispatchers.Main) {
                        onUpdateCurrentPaper(active.copy(metadata = updatedMeta))
                    }
                }
            }
            withContext(Dispatchers.Main) {
                onStatusMessage("Assigned category: ${category.label}")
            }
        }
    }

    fun batchUpdatePaperCategory(paperIds: Set<Long>, category: PaperCategory) {
        if (paperIds.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            paperIds.forEach { id ->
                paperDao.updatePaperCategory(id, category.code, now)
            }
            withContext(Dispatchers.Main) {
                onStatusMessage("Updated ${paperIds.size} sets to ${category.label}")
            }
        }
    }

    fun findFolderByPath(path: String): FolderItem? {
        return resolveFolderBySubjectPath(path, _folders.value)
    }

    fun resolveOrCreateFolderPath(
        path: String,
        baseParentId: String? = null,
        preferredColor: String? = null
    ): FolderItem? {
        val cleanPath = path.trim()
        if (cleanPath.isBlank() || cleanPath.equals("General", ignoreCase = true)) return null

        val placeholder = "\u0000LITERAL_SLASH\u0000"
        val normalized = cleanPath.replace("//", placeholder)

        val segments = normalized.split("/", ">")
            .map { it.replace(placeholder, "/").trim() }
            .filter { it.isNotBlank() }

        if (segments.isEmpty()) return null

        var currentParentId: String? = baseParentId
        var lastFolder: FolderItem? = null

        for (segment in segments) {
            val existing = _folders.value.find { f ->
                f.parentId == currentParentId && f.name.equals(segment, ignoreCase = true)
            }

            if (existing != null) {
                lastFolder = existing
                currentParentId = existing.id
            } else {
                val color = preferredColor ?: pickFolderColorForSegment(segment)
                val created = createFolderDirect(name = segment, color = color, parentId = currentParentId)
                if (created != null) {
                    lastFolder = created
                    currentParentId = created.id
                }
            }
        }

        if (segments.size > 1 && lastFolder != null) {
            val fullPath = getFullFolderPath(lastFolder.id)
            onStatusMessage("Created hierarchy: $fullPath")
        }

        return lastFolder
    }

    private fun pickFolderColorForSegment(segment: String): String {
        val s = segment.lowercase()
        return when {
            "upsc" in s || "civil" in s || "ias" in s -> "#0284C7"
            "ssc" in s || "cgl" in s || "chsl" in s -> "#2563EB"
            "rrb" in s || "railway" in s || "ntpc" in s || "alp" in s -> "#D97706"
            "engineering" in s || "je" in s || "ae" in s || "gate" in s || "ese" in s || "pwd" in s -> "#0D9488"
            "state" in s || "psc" in s || "bpsc" in s || "uppsc" in s || "mppsc" in s || "ras" in s || "mpsc" in s || "tnpsc" in s -> "#059669"
            "bank" in s || "ibps" in s || "sbi" in s || "rbi" in s -> "#7C3AED"
            "medical" in s || "neet" in s || "aiims" in s || "norcet" in s -> "#059669"
            "defence" in s || "defense" in s || "nda" in s || "cds" in s || "police" in s || "si" in s -> "#DC2626"
            "teaching" in s || "net" in s || "tet" in s -> "#4F46E5"
            "assignment" in s || "essay" in s || "subjective" in s -> "#7C3AED"
            "module" in s || "unit" in s || "block" in s || "chapter" in s -> "#0D9488"
            "course" in s || "semester" in s || "term" in s || "degree" in s -> "#0284C7"
            "pyq" in s || "previous" in s || "archive" in s -> "#D97706"
            "mock" in s || "test" in s || "quiz" in s -> "#2563EB"
            "revision" in s || "notes" in s || "summary" in s -> "#059669"
            else -> "#0284C7"
        }
    }
}
