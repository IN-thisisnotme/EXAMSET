package com.example.ui.components

import com.example.data.PaperEntity
import com.example.model.FolderItem

private const val LITERAL_SLASH_PLACEHOLDER = "\u0000LITERAL_SLASH\u0000"

internal fun parseSubjectSegments(raw: String): List<String> {
    val clean = raw.trim()
    if (clean.isBlank()) return emptyList()
    return clean.replace("//", LITERAL_SLASH_PLACEHOLDER)
        .split("/", ">")
        .map { it.replace(LITERAL_SLASH_PLACEHOLDER, "/").trim() }
        .filter { it.isNotBlank() }
}

internal fun subjectSegmentsMatch(a: List<String>, b: List<String>): Boolean {
    if (a.size != b.size) return false
    return a.zip(b).all { (segA, segB) -> segA.equals(segB, ignoreCase = true) }
}

internal fun getFolderPathSegments(folderId: String?, folders: List<FolderItem>): List<String> {
    if (folderId.isNullOrBlank() || folderId == "all" || folders.isEmpty()) return emptyList()
    val folderById = folders.associateBy { it.id }
    val chain = mutableListOf<String>()
    var curr = folderById[folderId]
    val visited = mutableSetOf<String>()
    while (curr != null && visited.add(curr.id)) {
        chain.add(0, curr.name.trim())
        curr = curr.parentId?.let { folderById[it] }
    }
    return chain
}

fun resolveFolderBySubjectPath(path: String, folders: List<FolderItem>): FolderItem? {
    val cleanPath = path.trim()
    if (cleanPath.isBlank() ||
        cleanPath.equals("General", ignoreCase = true) ||
        cleanPath.equals("General Studies", ignoreCase = true) ||
        folders.isEmpty()
    ) {
        return null
    }

    // 1. Direct match against full canonical "Parent > Child" folder paths (preserves literal '/' inside folder names)
    val canonicalInput = cleanPath.split(">").joinToString(" > ") { it.trim() }
    val directMatch = folders.find { folder ->
        getFolderPathSegments(folder.id, folders).joinToString(" > ").equals(canonicalInput, ignoreCase = true)
    }
    if (directMatch != null) return directMatch

    // 2. Segment walk supporting '/', '>', and '//'-escaped literal slashes
    val segments = parseSubjectSegments(cleanPath)
    if (segments.isEmpty()) return null

    var currentParentId: String? = null
    var lastFolder: FolderItem? = null
    for (segment in segments) {
        val match = folders.find { f ->
            f.parentId == currentParentId && f.name.equals(segment, ignoreCase = true)
        } ?: return null
        lastFolder = match
        currentParentId = match.id
    }
    return lastFolder
}

internal fun extractSetNumberValue(setNumber: String, title: String = ""): Int? {
    val trimmedSet = setNumber.trim()
    if (trimmedSet.isNotBlank()) {
        val explicitSetNum = Regex("""\b(?:Set|Series|Part)\s*[-:#]?\s*(\d+)\b""", RegexOption.IGNORE_CASE)
            .find(trimmedSet)?.groupValues?.get(1)?.toIntOrNull()
        if (explicitSetNum != null) return explicitSetNum

        val anyDigits = Regex("""(\d+)""").find(trimmedSet)?.groupValues?.get(1)?.toIntOrNull()
        if (anyDigits != null) return anyDigits

        val strippedPrefix = trimmedSet
            .replace(Regex("""^(?:(?:Set|Series|Part)\s*[:\-]?\s*)+""", RegexOption.IGNORE_CASE), "")
            .trim()
        if (strippedPrefix.length == 1) {
            val ch = strippedPrefix[0].uppercaseChar()
            if (ch in 'A'..'Z') return ch - 'A' + 1
        }
        // Set field already has a non-empty value; do not misread years/numbers in title
        return null
    }

    if (title.isBlank()) return null
    val explicitInTitle = Regex("""\b(?:Set|Series|Part)\s*[-:#]?\s*(\d+)\b""", RegexOption.IGNORE_CASE)
        .find(title)?.groupValues?.get(1)?.toIntOrNull()
    if (explicitInTitle != null) return explicitInTitle

    val explicitLetterInTitle = Regex("""\b(?:Set|Series|Part)\s*[-:#]?\s*([A-Z])\b""", RegexOption.IGNORE_CASE)
        .find(title)?.groupValues?.get(1)?.uppercase()?.firstOrNull()
    if (explicitLetterInTitle != null && explicitLetterInTitle in 'A'..'Z') {
        return explicitLetterInTitle - 'A' + 1
    }
    return null
}

internal fun isSetNumberMatch(setA: String, setB: String): Boolean {
    val a = setA.trim()
    val b = setB.trim()
    if (a.isBlank() || b.isBlank()) return false
    if (a.equals(b, ignoreCase = true)) return true
    val numA = extractSetNumberValue(a)
    val numB = extractSetNumberValue(b)
    return numA != null && numB != null && numA == numB
}

internal fun paperBelongsToDestination(
    paper: PaperEntity,
    subject: String,
    targetFolderId: String? = null,
    folders: List<FolderItem> = emptyList()
): Boolean {
    val cleanTargetId = targetFolderId?.trim()?.takeIf { it.isNotBlank() && it != "all" }
    val resolvedFolderId = cleanTargetId ?: if (folders.isNotEmpty()) {
        resolveFolderBySubjectPath(subject, folders)?.id
    } else {
        null
    }

    val subjectSegs = parseSubjectSegments(subject)
    val targetPathSegs = if (resolvedFolderId != null && folders.isNotEmpty()) {
        getFolderPathSegments(resolvedFolderId, folders).ifEmpty { subjectSegs }
    } else {
        subjectSegs
    }

    return when {
        resolvedFolderId != null -> {
            if (paper.folderId == resolvedFolderId) {
                true
            } else if (paper.folderId.isNullOrBlank()) {
                targetPathSegs.isNotEmpty() &&
                    subjectSegmentsMatch(parseSubjectSegments(paper.subject), targetPathSegs)
            } else {
                // Paper explicitly lives in a different folder
                false
            }
        }
        subjectSegs.isNotEmpty() -> {
            val paperFolderId = paper.folderId?.trim()?.takeIf { it.isNotBlank() && it != "all" }
            if (paperFolderId != null && folders.isNotEmpty()) {
                val paperFolderSegs = getFolderPathSegments(paperFolderId, folders)
                if (paperFolderSegs.isNotEmpty()) {
                    // Belongs to an existing folder whose path != subjectSegs
                    subjectSegmentsMatch(paperFolderSegs, subjectSegs)
                } else {
                    subjectSegmentsMatch(parseSubjectSegments(paper.subject), subjectSegs)
                }
            } else {
                subjectSegmentsMatch(parseSubjectSegments(paper.subject), subjectSegs)
            }
        }
        else -> {
            // Unfiled / Root destination
            val pSub = paper.subject.trim()
            paper.folderId.isNullOrBlank() && (
                pSub.isBlank() ||
                    pSub.equals("General", ignoreCase = true) ||
                    pSub.equals("General Studies", ignoreCase = true)
            )
        }
    }
}

fun computeNextSetForSubject(
    subject: String,
    papers: List<PaperEntity>,
    targetFolderId: String? = null,
    folders: List<FolderItem> = emptyList()
): String {
    val relevantPapers = papers.filter { p ->
        paperBelongsToDestination(
            paper = p,
            subject = subject,
            targetFolderId = targetFolderId,
            folders = folders
        )
    }
    if (relevantPapers.isEmpty()) return "01"

    val foundNumbers = relevantPapers.mapNotNull { p ->
        extractSetNumberValue(p.setNumber, p.title)
    }

    val nextNum = if (foundNumbers.isNotEmpty()) {
        (foundNumbers.maxOrNull() ?: 0) + 1
    } else {
        relevantPapers.size + 1
    }
    return String.format(java.util.Locale.US, "%02d", nextNum)
}
