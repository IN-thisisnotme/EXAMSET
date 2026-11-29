package com.example.util

import com.example.model.VocabularyCategorizationExclusion
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyEntryFolderLink
import com.example.model.VocabularyFolder
import com.example.model.VocabularyFolderNodeSummary
import com.example.model.VocabularyFolderPathHelper
import com.example.model.VocabularyGlossaryDetails
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class CategorizationQueueStats(
    val language: String,
    val totalUniqueWords: Int,
    val categorizedWords: Int,
    val excludedWords: Int,
    val remainingEligibleWords: Int
)

data class CategorizationBatchResult(
    val language: String,
    val stats: CategorizationQueueStats,
    val batchEntries: List<VocabularyEntry>,
    val skippedExcludedCount: Int,
    val approvedRecheckUsedIds: Set<String>
)

data class SubcategorizationBatchResult(
    val language: String,
    val parentNode: VocabularyFolderNodeSummary,
    val existingChildFolders: List<VocabularyFolderNodeSummary>,
    val batchEntries: List<VocabularyEntry>,
    val totalCandidateWords: Int,
    val autoExpandedSubtree: Boolean
)

data class ResolvedFolderPathPreview(
    val displayPath: String,
    val canonicalPath: String,
    val existingLeafFolderId: String? = null,
    val willCreateNew: Boolean = true
)

data class CategorizedAssignmentPreview(
    val entry: VocabularyEntry,
    val resolvedPaths: List<ResolvedFolderPathPreview>,
    val categoryLabel: String = "",
    val domain: String = "",
    val reason: String = "",
    val moveFromParent: Boolean = true,
    val matchSource: String = "id"
)

data class UncategorizableDecisionPreview(
    val entry: VocabularyEntry,
    val reason: String = "",
    val wasPreviouslyExcluded: Boolean = false,
    val matchSource: String = "id"
)

data class UnmatchedCategorizationItem(
    val rawWord: String,
    val rawEntryId: String,
    val rawStatus: String,
    val note: String
)

data class CategorizationParsePreview(
    val categorizedItems: List<CategorizedAssignmentPreview>,
    val discardedItems: List<UncategorizableDecisionPreview>,
    val unmatchedItems: List<UnmatchedCategorizationItem>,
    val missingBatchEntries: List<VocabularyEntry>,
    val wasTruncatedSalvage: Boolean,
    val totalRawObjectsParsed: Int,
    val warnings: List<String>
)

data class CategorizationApplyOutcome(
    val updatedDecks: List<VocabularyDeck>,
    val updatedFolders: List<VocabularyFolder>,
    val updatedLinks: List<VocabularyEntryFolderLink>,
    val updatedExclusions: List<VocabularyCategorizationExclusion>,
    val categorizedWordsCount: Int,
    val foldersCreatedCount: Int,
    val discardedWordsCount: Int,
    val movedFromParentCount: Int
)

object VocabularyCategorizationEngine {

    const val DEFAULT_BATCH_SIZE = 25
    val ALLOWED_BATCH_SIZES = listOf(20, 30, 40)
    private const val MAX_FULL_CONTEXT_FOLDERS = 100

    private val JUNK_FOLDER_NAMES = setOf(
        "misc", "miscellaneous", "other", "others", "uncategorized",
        "uncategorizable", "unknown", "none", "n/a", "na", "general"
    )

    private fun cleanLanguage(language: String): String =
        language.trim().ifBlank { "English" }

    private fun collectUniqueEntriesForLanguage(
        language: String,
        decks: List<VocabularyDeck>,
        preferredLinkedIds: Set<String> = emptySet()
    ): List<VocabularyEntry> {
        val cleanLang = cleanLanguage(language)
        val langDecks = decks
            .filter { cleanLanguage(it.language).equals(cleanLang, ignoreCase = true) }
            .sortedWith(
                compareBy<VocabularyDeck>(
                    { it.resolvedLevel().sortRank },
                    { -it.updatedAt },
                    { it.title.lowercase(Locale.ROOT) }
                )
            )
        val byKey = linkedMapOf<String, VocabularyEntry>()
        langDecks.forEach { deck ->
            deck.entries.forEach { entry ->
                val key = entry.normalizedWordKey().ifBlank { entry.id }
                val existing = byKey[key]
                if (existing == null) {
                    byKey[key] = entry
                } else {
                    val existingLinked = existing.id in preferredLinkedIds || existing.folderIds.isNotEmpty()
                    val incomingLinked = entry.id in preferredLinkedIds || entry.folderIds.isNotEmpty()
                    if (!existingLinked && incomingLinked) {
                        byKey[key] = entry
                    }
                }
            }
        }
        return byKey.values.sortedWith(
            compareBy<VocabularyEntry>(
                { it.word.trim().lowercase(Locale.ROOT) },
                { it.partOfSpeech.trim().lowercase(Locale.ROOT) },
                { it.createdAt }
            )
        )
    }

    private fun buildExclusionSetsForLanguage(
        language: String,
        exclusions: List<VocabularyCategorizationExclusion>
    ): Pair<Set<String>, Set<String>> {
        val cleanLang = cleanLanguage(language)
        val wordKeys = mutableSetOf<String>()
        val entryIds = mutableSetOf<String>()
        exclusions.forEach { ex ->
            if (cleanLanguage(ex.language).equals(cleanLang, ignoreCase = true)) {
                val wk = ex.wordKey.trim().lowercase(Locale.ROOT)
                if (wk.isNotBlank()) wordKeys.add(wk)
                val eid = ex.entryId.trim()
                if (eid.isNotBlank()) entryIds.add(eid)
            }
        }
        return wordKeys to entryIds
    }

    fun isEntryExcluded(
        entry: VocabularyEntry,
        excludedWordKeys: Set<String>,
        excludedEntryIds: Set<String>
    ): Boolean {
        if (entry.id in excludedEntryIds) return true
        val wk = entry.normalizedWordKey()
        return wk.isNotBlank() && wk in excludedWordKeys
    }

    fun computeQueueStats(
        language: String,
        decks: List<VocabularyDeck>,
        folders: List<VocabularyFolder>,
        links: List<VocabularyEntryFolderLink>,
        exclusions: List<VocabularyCategorizationExclusion>
    ): CategorizationQueueStats {
        val cleanLang = cleanLanguage(language)
        val validFolderIds = folders
            .filter { cleanLanguage(it.language).equals(cleanLang, ignoreCase = true) }
            .map { it.id }
            .toSet()

        val linkedEntryIds = mutableSetOf<String>()
        links.forEach { link ->
            if (link.folderId in validFolderIds) {
                linkedEntryIds.add(link.entryId)
            }
        }
        decks.filter { cleanLanguage(it.language).equals(cleanLang, ignoreCase = true) }
            .forEach { deck ->
                deck.entries.forEach { entry ->
                    if (entry.folderIds.any { it in validFolderIds }) {
                        linkedEntryIds.add(entry.id)
                    }
                }
            }

        val uniqueEntries = collectUniqueEntriesForLanguage(cleanLang, decks, linkedEntryIds)
        val linkedWordKeys = uniqueEntries
            .filter { it.id in linkedEntryIds || it.folderIds.any { fId -> fId in validFolderIds } }
            .map { it.normalizedWordKey().ifBlank { it.id } }
            .toSet()

        val (excludedWordKeys, excludedEntryIds) = buildExclusionSetsForLanguage(cleanLang, exclusions)

        var categorized = 0
        var excluded = 0
        var remaining = 0
        uniqueEntries.forEach { entry ->
            val wk = entry.normalizedWordKey().ifBlank { entry.id }
            when {
                entry.id in linkedEntryIds || wk in linkedWordKeys -> categorized++
                isEntryExcluded(entry, excludedWordKeys, excludedEntryIds) -> excluded++
                else -> remaining++
            }
        }

        return CategorizationQueueStats(
            language = cleanLang,
            totalUniqueWords = uniqueEntries.size,
            categorizedWords = categorized,
            excludedWords = excluded,
            remainingEligibleWords = remaining
        )
    }

    fun buildCategorizationBatch(
        language: String,
        decks: List<VocabularyDeck>,
        folders: List<VocabularyFolder>,
        links: List<VocabularyEntryFolderLink>,
        exclusions: List<VocabularyCategorizationExclusion>,
        batchSize: Int = DEFAULT_BATCH_SIZE,
        recheckApprovedEntryIds: Set<String> = emptySet()
    ): CategorizationBatchResult {
        val cleanLang = cleanLanguage(language)
        val stats = computeQueueStats(cleanLang, decks, folders, links, exclusions)
        val validFolderIds = folders
            .filter { cleanLanguage(it.language).equals(cleanLang, ignoreCase = true) }
            .map { it.id }
            .toSet()
        val linkedEntryIds = links.filter { it.folderId in validFolderIds }.map { it.entryId }.toSet()
        val uniqueEntries = collectUniqueEntriesForLanguage(cleanLang, decks, linkedEntryIds)
        val linkedWordKeys = uniqueEntries
            .filter { it.id in linkedEntryIds || it.folderIds.any { fId -> fId in validFolderIds } }
            .map { it.normalizedWordKey().ifBlank { it.id } }
            .toSet()

        val (excludedWordKeys, excludedEntryIds) = buildExclusionSetsForLanguage(cleanLang, exclusions)
        val clampedLimit = batchSize.coerceIn(1, 60)

        val approvedQueue = mutableListOf<VocabularyEntry>()
        val normalQueue = mutableListOf<VocabularyEntry>()
        var skippedExcluded = 0

        uniqueEntries.forEach { entry ->
            val wk = entry.normalizedWordKey().ifBlank { entry.id }
            val alreadyCategorized = entry.id in linkedEntryIds || wk in linkedWordKeys
            if (alreadyCategorized) return@forEach

            val isExcluded = isEntryExcluded(entry, excludedWordKeys, excludedEntryIds)
            if (isExcluded) {
                if (entry.id in recheckApprovedEntryIds) {
                    approvedQueue.add(entry)
                } else {
                    skippedExcluded++
                }
            } else {
                normalQueue.add(entry)
            }
        }

        // Put explicitly unlocked recheck entries first so single-use session token targets them immediately
        val batch = (approvedQueue + normalQueue).take(clampedLimit)
        val usedApproved = batch.filter { it.id in recheckApprovedEntryIds }.map { it.id }.toSet()

        return CategorizationBatchResult(
            language = cleanLang,
            stats = stats,
            batchEntries = batch,
            skippedExcludedCount = skippedExcluded,
            approvedRecheckUsedIds = usedApproved
        )
    }

    fun buildSubcategorizationBatch(
        language: String,
        parentFolderId: String,
        decks: List<VocabularyDeck>,
        folders: List<VocabularyFolder>,
        links: List<VocabularyEntryFolderLink>,
        batchSize: Int = DEFAULT_BATCH_SIZE,
        includeChildSubfolderWords: Boolean = false
    ): SubcategorizationBatchResult? {
        val cleanLang = cleanLanguage(language)
        val tree = VocabularyEngine.compileVocabularyFolderTree(
            language = cleanLang,
            decks = decks,
            folders = folders,
            links = links,
            srsByDeck = emptyMap()
        )
        val parentNode = tree.nodeById[parentFolderId] ?: return null
        val autoExpanded = !includeChildSubfolderWords &&
            parentNode.directEntryIds.isEmpty() &&
            parentNode.cumulativeEntryIds.isNotEmpty()
        val targetIds = if (includeChildSubfolderWords || autoExpanded) {
            parentNode.cumulativeEntryIds
        } else {
            parentNode.directEntryIds
        }

        val uniqueEntries = collectUniqueEntriesForLanguage(cleanLang, decks, targetIds)
            .filter { it.id in targetIds }
        val existingChildren = tree.childrenByParentId[parentFolderId].orEmpty()
        val clampedLimit = batchSize.coerceIn(1, 60)

        return SubcategorizationBatchResult(
            language = cleanLang,
            parentNode = parentNode,
            existingChildFolders = existingChildren,
            batchEntries = uniqueEntries.take(clampedLimit),
            totalCandidateWords = uniqueEntries.size,
            autoExpandedSubtree = autoExpanded
        )
    }

    fun formatExistingFolderTreeContext(
        allNodesOrdered: List<VocabularyFolderNodeSummary>
    ): String {
        if (allNodesOrdered.isEmpty()) {
            return "(No topic folders exist yet for this language. Create clean top-level categories with 1–3 levels, e.g. \"Food & Drink > Fruits\".)"
        }
        if (allNodesOrdered.size <= MAX_FULL_CONTEXT_FOLDERS) {
            return allNodesOrdered.joinToString("\n") { node ->
                "- ${node.breadcrumbDisplay} (${node.cumulativeUniqueWords} words)"
            }
        }
        val topRootsAndDepth1 = allNodesOrdered.filter { it.depth <= 1 }
        val remainingBudget = (MAX_FULL_CONTEXT_FOLDERS - topRootsAndDepth1.size).coerceAtLeast(15)
        val topDeeper = allNodesOrdered
            .filter { it.depth >= 2 }
            .sortedByDescending { it.cumulativeUniqueWords }
            .take(remainingBudget)
        val selected = (topRootsAndDepth1 + topDeeper)
            .distinctBy { it.folder.id }
            .take(MAX_FULL_CONTEXT_FOLDERS)
        val lines = selected.map { "- ${it.breadcrumbDisplay} (${it.cumulativeUniqueWords} words)" }
        return buildString {
            append(lines.joinToString("\n"))
            append("\n(Showing ${selected.size} priority branches out of ${allNodesOrdered.size} total folders; reuse exact breadcrumbs above whenever a word fits.)")
        }
    }

    fun buildCategorizationPrompt(
        language: String,
        batchEntries: List<VocabularyEntry>,
        existingFoldersTree: List<VocabularyFolderNodeSummary>
    ): String {
        val cleanLang = cleanLanguage(language)
        val folderContext = formatExistingFolderTreeContext(existingFoldersTree)
        val wordsBlock = buildWordsPromptBlock(batchEntries)

        return """
You are organizing $cleanLang vocabulary words into a clean, reusable hierarchical Topic / Semantic Category tree (max depth: ${VocabularyFolderPathHelper.MAX_FOLDER_DEPTH} levels separated by " > ", e.g. "Food & Drink > Fruits > Citrus").

EXISTING TOPIC FOLDERS FOR $cleanLang (REUSE THESE EXACT PATHS BEFORE CREATING NEW ONES):
$folderContext

RULES:
1. Classify EVERY word in the input list below. Return ALL ${batchEntries.size} items in order.
2. Reuse an existing folder path verbatim whenever the word fits cleanly (or extend an existing parent like "Fruits > Berries"). Only invent a new root folder if no existing root fits.
3. Keep folder names concise Title Case nouns/topics (2–4 words max per level). Never create generic catch-all folders like "Misc", "Other", "General", or "Uncategorized".
4. If a word truly cannot belong to any meaningful concrete/semantic topic folder (e.g., pure grammatical particles, pronouns, filler interjections, conjunctions, or vague stray fragments), set "status": "UNCATEGORIZABLE", "folderPaths": [], and explain briefly in "reason".
5. Output ONLY valid JSON — no prose or markdown commentary outside JSON.

OUTPUT JSON SCHEMA:
{
  "items": [
    {
      "index": 1,
      "entryId": "EXACT_ENTRY_ID",
      "word": "EXACT_WORD",
      "status": "CATEGORIZED",
      "folderPaths": ["Food & Drink > Fruits"],
      "categoryLabel": "Fruit",
      "domain": "Food & Botany",
      "reason": ""
    },
    {
      "index": 2,
      "entryId": "EXACT_ENTRY_ID_2",
      "word": "although",
      "status": "UNCATEGORIZABLE",
      "folderPaths": [],
      "categoryLabel": "Conjunction",
      "domain": "Grammar",
      "reason": "Pure grammatical conjunction without a concrete semantic topic"
    }
  ]
}

WORDS TO CATEGORIZE (${batchEntries.size}):
$wordsBlock
        """.trimIndent()
    }

    fun buildSubcategorizationPrompt(
        language: String,
        parentNode: VocabularyFolderNodeSummary,
        existingChildFolders: List<VocabularyFolderNodeSummary>,
        batchEntries: List<VocabularyEntry>
    ): String {
        val cleanLang = cleanLanguage(language)
        val parentPath = parentNode.breadcrumbDisplay
        val remainingDepth = (VocabularyFolderPathHelper.MAX_FOLDER_DEPTH - (parentNode.depth + 1)).coerceAtLeast(1)
        val childList = if (existingChildFolders.isEmpty()) {
            "(No sub-folders under \"$parentPath\" yet — propose 2 to 6 cohesive sub-categories.)"
        } else {
            existingChildFolders.joinToString("\n") { child ->
                "- ${child.breadcrumbDisplay} (${child.cumulativeUniqueWords} words)"
            }
        }
        val wordsBlock = buildWordsPromptBlock(batchEntries)

        return """
You are sub-categorizing $cleanLang vocabulary words currently inside the folder "$parentPath" into finer sub-folders beneath "$parentPath".

PARENT FOLDER: $parentPath
MAX NEW CHILD LEVELS ALLOWED UNDER THIS PARENT: $remainingDepth (total folder depth limit = ${VocabularyFolderPathHelper.MAX_FOLDER_DEPTH})

EXISTING CHILD SUB-FOLDERS UNDER "$parentPath":
$childList

RULES:
1. Every "folderPaths" entry MUST start with "$parentPath > ..." (for example: "$parentPath > Citrus" or "$parentPath > Tropical"). Reuse existing sub-folders above whenever suitable.
2. Process ALL ${batchEntries.size} words below.
3. If a word belongs right in "$parentPath" directly or does not meaningfully fit any sub-category, set "status": "CATEGORIZED" with "folderPaths": ["$parentPath"] (keep at parent) OR if it was misplaced in this topic altogether, set "status": "UNCATEGORIZABLE" with a brief "reason".
4. Output ONLY valid JSON — no prose outside the JSON block.

OUTPUT JSON SCHEMA:
{
  "items": [
    {
      "index": 1,
      "entryId": "EXACT_ENTRY_ID",
      "word": "EXACT_WORD",
      "status": "CATEGORIZED",
      "folderPaths": ["$parentPath > Subcategory"],
      "categoryLabel": "Specific Type",
      "domain": "${parentNode.folder.name}",
      "reason": ""
    }
  ]
}

WORDS INSIDE "$parentPath" (${batchEntries.size}):
$wordsBlock
        """.trimIndent()
    }

    private fun buildWordsPromptBlock(entries: List<VocabularyEntry>): String {
        return entries.mapIndexed { idx, entry ->
            val pos = entry.partOfSpeech.trim().ifBlank { "-" }
            val meaning = entry.meaning.trim().replace(Regex("\\s+"), " ").take(130)
            val trans = entry.translation.trim().replace(Regex("\\s+"), " ").take(60)
            val curCat = entry.glossaryDetails.categoryLabel.trim()
            val meta = buildList {
                add("pos=$pos")
                if (meaning.isNotBlank()) add("meaning=\"$meaning\"")
                if (trans.isNotBlank()) add("trans=\"$trans\"")
                if (curCat.isNotBlank()) add("hint=\"$curCat\"")
            }.joinToString(" | ")
            "${idx + 1}. [id:${entry.id}] ${entry.word.trim()} ($meta)"
        }.joinToString("\n")
    }

    fun resolveFolderPathsPreview(
        rawPaths: List<String>,
        language: String,
        existingFolders: List<VocabularyFolder>,
        subcategorizeParent: VocabularyFolderNodeSummary? = null
    ): List<ResolvedFolderPathPreview> {
        val cleanLang = cleanLanguage(language)
        val langFolders = existingFolders.filter { cleanLanguage(it.language).equals(cleanLang, ignoreCase = true) }
        val byCanonicalPath = langFolders.associateBy { it.canonicalPathKey.trim().lowercase(Locale.ROOT) }
        val seenCanonical = mutableSetOf<String>()
        val results = mutableListOf<ResolvedFolderPathPreview>()

        val parentBreadcrumb = subcategorizeParent?.breadcrumbDisplay?.trim().orEmpty()
        val parentCanonicalPrefix = subcategorizeParent?.folder?.canonicalPathKey?.trim()?.lowercase(Locale.ROOT).orEmpty()

        rawPaths.forEach { raw ->
            var segments = VocabularyFolderPathHelper.parseSegments(raw)
            if (segments.isEmpty()) return@forEach

            // Filter out junk root segment names
            if (segments.size == 1 && segments.first().lowercase(Locale.ROOT) in JUNK_FOLDER_NAMES) {
                return@forEach
            }

            if (subcategorizeParent != null && parentBreadcrumb.isNotBlank()) {
                val candCanonical = VocabularyFolderPathHelper.buildCanonicalPathKey(segments).lowercase(Locale.ROOT)
                val alreadyUnderParent = candCanonical == parentCanonicalPrefix ||
                    candCanonical.startsWith("$parentCanonicalPrefix > ")
                if (!alreadyUnderParent) {
                    val parentSegs = VocabularyFolderPathHelper.parseSegments(parentBreadcrumb)
                    // Check if AI emitted a sibling prefix or bare relative child path
                    segments = (parentSegs + segments).take(VocabularyFolderPathHelper.MAX_FOLDER_DEPTH)
                }
            }

            val displayPath = segments.joinToString(" > ")
            val canonicalPath = VocabularyFolderPathHelper.buildCanonicalPathKey(segments)
            val normCanonical = canonicalPath.lowercase(Locale.ROOT)
            if (normCanonical.isBlank() || !seenCanonical.add(normCanonical)) return@forEach

            // Tier 1: Exact canonical path match
            val tier1 = byCanonicalPath[normCanonical]
            if (tier1 != null) {
                results.add(
                    ResolvedFolderPathPreview(
                        displayPath = rebuildFolderDisplayPath(tier1, langFolders),
                        canonicalPath = tier1.canonicalPathKey,
                        existingLeafFolderId = tier1.id,
                        willCreateNew = false
                    )
                )
                return@forEach
            }

            // Tier 2: Alias match (single-segment root or alias matching last segment under matched parent)
            if (segments.size == 1) {
                val targetSegKey = VocabularyFolderPathHelper.canonicalSegmentKey(segments.first())
                val aliasRoot = langFolders.firstOrNull { f ->
                    f.parentId == null && f.aliases.any {
                        VocabularyFolderPathHelper.canonicalSegmentKey(it) == targetSegKey
                    }
                }
                if (aliasRoot != null) {
                    results.add(
                        ResolvedFolderPathPreview(
                            displayPath = aliasRoot.name,
                            canonicalPath = aliasRoot.canonicalPathKey,
                            existingLeafFolderId = aliasRoot.id,
                            willCreateNew = false
                        )
                    )
                    return@forEach
                }
            }

            // Tier 3: Segment-by-segment parent-scoped traversal
            var parentId: String? = null
            var lastExisting: VocabularyFolder? = null
            var missed = false
            val resolvedSegNames = mutableListOf<String>()
            for (seg in segments) {
                if (missed) {
                    resolvedSegNames.add(seg)
                    continue
                }
                val segKey = VocabularyFolderPathHelper.canonicalSegmentKey(seg)
                val match = langFolders.firstOrNull { f ->
                    f.parentId == parentId && (
                        VocabularyFolderPathHelper.canonicalSegmentKey(f.name) == segKey ||
                            f.aliases.any { VocabularyFolderPathHelper.canonicalSegmentKey(it) == segKey }
                        )
                }
                if (match != null) {
                    parentId = match.id
                    lastExisting = match
                    resolvedSegNames.add(match.name)
                } else {
                    missed = true
                    resolvedSegNames.add(seg)
                }
            }

            results.add(
                ResolvedFolderPathPreview(
                    displayPath = resolvedSegNames.joinToString(" > "),
                    canonicalPath = VocabularyFolderPathHelper.buildCanonicalPathKey(resolvedSegNames),
                    existingLeafFolderId = if (!missed) lastExisting?.id else null,
                    willCreateNew = missed
                )
            )
        }
        return results
    }

    private fun rebuildFolderDisplayPath(folder: VocabularyFolder, langFolders: List<VocabularyFolder>): String {
        val byId = langFolders.associateBy { it.id }
        val names = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        var cur: VocabularyFolder? = folder
        while (cur != null && seen.add(cur.id)) {
            names.add(0, cur.name)
            cur = cur.parentId?.let { byId[it] }
        }
        return names.joinToString(" > ")
    }

    private fun stripCodeFences(raw: String): String {
        val cleaned = raw
            .replace("\uFEFF", "")
            .replace(Regex("[\u200B\u200C\u200D\u2060]"), "")
            .replace("\r\n", "\n")
            .trim()
        val match = Regex("```(?:json|text|markdown|md)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE).find(cleaned)
        if (match != null && match.groupValues[1].trim().isNotBlank()) {
            return match.groupValues[1].trim()
        }
        return cleaned
            .replace(Regex("^```(?:json|text|markdown|md)?\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("```$"), "")
            .trim()
    }

    /**
     * Truncation-resilient balanced JSON object extractor. Recovers all complete item
     * objects from truncated LLM JSON responses.
     */
    fun salvageJsonObjects(rawText: String): List<JSONObject> {
        val out = mutableListOf<JSONObject>()
        var inString = false
        var escaped = false
        val startStack = ArrayDeque<Int>()

        for (i in rawText.indices) {
            val ch = rawText[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{' -> startStack.addLast(i)
                '}' -> {
                    if (startStack.isNotEmpty()) {
                        val startIdx = startStack.removeLast()
                        if (startStack.size <= 1) {
                            val snippet = rawText.substring(startIdx, i + 1)
                            val parsed = runCatching { JSONObject(snippet) }.getOrNull()
                            if (parsed != null &&
                                isLikelyItemObject(parsed) &&
                                !parsed.has("items") &&
                                !parsed.has("results")
                            ) {
                                out.add(parsed)
                            }
                        }
                    }
                }
            }
        }
        return out
    }

    private fun isLikelyItemObject(obj: JSONObject): Boolean {
        return obj.has("word") ||
            obj.has("entryId") ||
            obj.has("status") ||
            obj.has("folderPaths") ||
            obj.has("folders") ||
            obj.has("paths")
    }

    private fun extractJsonItems(rawResponse: String): Pair<List<JSONObject>, Boolean> {
        val cleaned = stripCodeFences(rawResponse)
        if (cleaned.isBlank()) return emptyList<JSONObject>() to false

        // Attempt full parse first (JSONArray or wrapped JSONObject)
        if (cleaned.startsWith("[")) {
            val fullArr = runCatching { JSONArray(cleaned) }.getOrNull()
            if (fullArr != null) {
                val items = (0 until fullArr.length()).mapNotNull { fullArr.optJSONObject(it) }
                return items to false
            }
        }
        if (cleaned.startsWith("{")) {
            val fullObj = runCatching { JSONObject(cleaned) }.getOrNull()
            if (fullObj != null) {
                val arr = fullObj.optJSONArray("items")
                    ?: fullObj.optJSONArray("results")
                    ?: fullObj.optJSONArray("categories")
                    ?: fullObj.optJSONArray("words")
                if (arr != null) {
                    val items = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
                    return items to false
                }
                if (isLikelyItemObject(fullObj)) {
                    return listOf(fullObj) to false
                }
            }
        }

        // Try substring from first '{' or '[' in case AI added preamble text
        val firstBracket = cleaned.indexOfFirst { it == '{' || it == '[' }
        if (firstBracket > 0) {
            val sub = cleaned.substring(firstBracket)
            if (sub.startsWith("[")) {
                val arr = runCatching { JSONArray(sub) }.getOrNull()
                if (arr != null) {
                    return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) } to false
                }
            } else if (sub.startsWith("{")) {
                val obj = runCatching { JSONObject(sub) }.getOrNull()
                if (obj != null) {
                    val arr = obj.optJSONArray("items")
                        ?: obj.optJSONArray("results")
                        ?: obj.optJSONArray("categories")
                    if (arr != null) {
                        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) } to false
                    }
                }
            }
        }

        // Fallback: Truncation salvage
        val salvaged = salvageJsonObjects(cleaned)
        return salvaged to (salvaged.isNotEmpty())
    }

    private fun extractStringListField(obj: JSONObject, vararg keys: String): List<String> {
        for (key in keys) {
            val arr = obj.optJSONArray(key)
            if (arr != null) {
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "").trim()
                        if (s.isNotBlank() && !s.equals("null", ignoreCase = true)) add(s)
                    }
                }
                if (list.isNotEmpty()) return list
            }
            val single = obj.optString(key, "").trim()
            if (single.isNotBlank() && !single.equals("null", ignoreCase = true) && !single.startsWith("[")) {
                return listOf(single)
            }
        }
        return emptyList()
    }

    fun parseCategorizationResponse(
        rawResponse: String,
        batchEntries: List<VocabularyEntry>,
        language: String,
        existingFolders: List<VocabularyFolder>,
        existingExclusions: List<VocabularyCategorizationExclusion> = emptyList(),
        subcategorizeParent: VocabularyFolderNodeSummary? = null
    ): CategorizationParsePreview {
        val cleanLang = cleanLanguage(language)
        val (rawObjects, wasTruncatedSalvage) = extractJsonItems(rawResponse)
        val warnings = mutableListOf<String>()
        if (rawObjects.isEmpty()) {
            warnings.add("No valid JSON categorization items were found. Make sure you pasted the AI JSON output.")
            return CategorizationParsePreview(
                categorizedItems = emptyList(),
                discardedItems = emptyList(),
                unmatchedItems = emptyList(),
                missingBatchEntries = batchEntries,
                wasTruncatedSalvage = false,
                totalRawObjectsParsed = 0,
                warnings = warnings
            )
        }
        if (wasTruncatedSalvage) {
            warnings.add("Detected incomplete/truncated AI JSON output — salvaged ${rawObjects.size} complete word item(s).")
        }

        val (excludedWordKeys, excludedEntryIds) = buildExclusionSetsForLanguage(cleanLang, existingExclusions)
        val entryById = batchEntries.associateBy { it.id }
        val unmatchedByNormKey = batchEntries.groupBy { it.normalizedWordKey() }.mapValues { it.value.toMutableList() }
        val unmatchedBySpellingKey = batchEntries.groupBy { VocabularyEntry.canonicalSpellingMatchKey(it.word) }.mapValues { it.value.toMutableList() }

        val claimedEntryIds = mutableSetOf<String>()
        val categorizedItems = mutableListOf<CategorizedAssignmentPreview>()
        val discardedItems = mutableListOf<UncategorizableDecisionPreview>()
        val unmatchedItems = mutableListOf<UnmatchedCategorizationItem>()

        fun wordsAreCompatible(aiWord: String, candidate: VocabularyEntry): Boolean {
            if (aiWord.isBlank()) return true
            val aiNorm = VocabularyEntry.normalizeVocabularyWordKey(aiWord)
            if (aiNorm == candidate.normalizedWordKey()) return true
            val aiCanon = VocabularyEntry.canonicalSpellingMatchKey(aiWord)
            return aiCanon.isNotBlank() && aiCanon == VocabularyEntry.canonicalSpellingMatchKey(candidate.word)
        }

        fun claimEntry(obj: JSONObject): Pair<VocabularyEntry, String>? {
            val rawId = obj.optString("entryId", "").ifBlank { obj.optString("id", "") }.trim()
            val rawWord = obj.optString("word", "").trim()
            val rawIdx = obj.optInt("index", -1)

            // 1. Exact ID + spelling verification
            val byId = rawId.takeIf { it.isNotBlank() }?.let { entryById[it] }
            if (byId != null && byId.id !in claimedEntryIds && wordsAreCompatible(rawWord, byId)) {
                claimedEntryIds.add(byId.id)
                return byId to "entryId"
            }

            // 2. 1-based Index + spelling verification
            if (rawIdx in 1..batchEntries.size) {
                val byIdx = batchEntries[rawIdx - 1]
                if (byIdx.id !in claimedEntryIds && wordsAreCompatible(rawWord, byIdx)) {
                    claimedEntryIds.add(byIdx.id)
                    return byIdx to "index"
                }
            }

            // 3. Exact normalized word key match
            if (rawWord.isNotBlank()) {
                val normKey = VocabularyEntry.normalizeVocabularyWordKey(rawWord)
                val byNorm = unmatchedByNormKey[normKey]?.firstOrNull { it.id !in claimedEntryIds }
                if (byNorm != null) {
                    claimedEntryIds.add(byNorm.id)
                    return byNorm to "wordKey"
                }
                // 4. Canonical diacritic/hyphen-stripped match
                val canonKey = VocabularyEntry.canonicalSpellingMatchKey(rawWord)
                val byCanon = unmatchedBySpellingKey[canonKey]?.firstOrNull { it.id !in claimedEntryIds }
                if (byCanon != null) {
                    claimedEntryIds.add(byCanon.id)
                    return byCanon to "canonicalSpelling"
                }
            }

            // 5. Fallback if entryId matched even if word field had minor annotation (e.g. "apple (noun)")
            if (byId != null && byId.id !in claimedEntryIds) {
                claimedEntryIds.add(byId.id)
                return byId to "entryId-relaxed"
            }
            return null
        }

        rawObjects.forEach { obj ->
            val rawWord = obj.optString("word", "").trim()
            val rawId = obj.optString("entryId", "").ifBlank { obj.optString("id", "") }.trim()
            val rawStatus = obj.optString("status", "").trim().uppercase(Locale.ROOT)
            val reason = obj.optString("reason", "").trim()
            val categoryLabel = obj.optString("categoryLabel", "").trim()
            val domain = obj.optString("domain", "").trim()
            val rawPaths = extractStringListField(obj, "folderPaths", "folders", "paths", "folderPath", "folder", "categoryPath")

            val match = claimEntry(obj)
            if (match == null) {
                unmatchedItems.add(
                    UnmatchedCategorizationItem(
                        rawWord = rawWord.ifBlank { "(unknown)" },
                        rawEntryId = rawId,
                        rawStatus = rawStatus.ifBlank { "UNKNOWN" },
                        note = "Did not match any unallocated word in the active batch."
                    )
                )
                return@forEach
            }
            val (entry, matchSource) = match

            val isExplicitDiscard = rawStatus == "UNCATEGORIZABLE" ||
                rawStatus == "DISCARD" ||
                rawStatus == "UNCLASSIFIABLE" ||
                rawStatus == "SKIP"

            if (isExplicitDiscard) {
                discardedItems.add(
                    UncategorizableDecisionPreview(
                        entry = entry,
                        reason = reason.ifBlank { "Marked uncategorizable by AI" },
                        wasPreviouslyExcluded = isEntryExcluded(entry, excludedWordKeys, excludedEntryIds),
                        matchSource = matchSource
                    )
                )
                return@forEach
            }

            val resolvedPaths = resolveFolderPathsPreview(
                rawPaths = rawPaths,
                language = cleanLang,
                existingFolders = existingFolders,
                subcategorizeParent = subcategorizeParent
            )

            if (resolvedPaths.isEmpty()) {
                discardedItems.add(
                    UncategorizableDecisionPreview(
                        entry = entry,
                        reason = reason.ifBlank { "No valid topic folder path supplied" },
                        wasPreviouslyExcluded = isEntryExcluded(entry, excludedWordKeys, excludedEntryIds),
                        matchSource = matchSource
                    )
                )
            } else {
                categorizedItems.add(
                    CategorizedAssignmentPreview(
                        entry = entry,
                        resolvedPaths = resolvedPaths,
                        categoryLabel = categoryLabel,
                        domain = domain,
                        reason = reason,
                        moveFromParent = subcategorizeParent != null,
                        matchSource = matchSource
                    )
                )
            }
        }

        val missingBatchEntries = batchEntries.filter { it.id !in claimedEntryIds }
        if (missingBatchEntries.isNotEmpty() && !wasTruncatedSalvage) {
            warnings.add("${missingBatchEntries.size} batch word(s) were omitted by the AI and will remain queued.")
        }

        return CategorizationParsePreview(
            categorizedItems = categorizedItems,
            discardedItems = discardedItems,
            unmatchedItems = unmatchedItems,
            missingBatchEntries = missingBatchEntries,
            wasTruncatedSalvage = wasTruncatedSalvage,
            totalRawObjectsParsed = rawObjects.size,
            warnings = warnings
        )
    }

    fun applyCategorizationPlan(
        language: String,
        decks: List<VocabularyDeck>,
        folders: List<VocabularyFolder>,
        links: List<VocabularyEntryFolderLink>,
        exclusions: List<VocabularyCategorizationExclusion>,
        acceptedAssignments: List<CategorizedAssignmentPreview>,
        acceptedDiscards: List<UncategorizableDecisionPreview>,
        subcategorizeParentFolderId: String? = null,
        recheckApprovedEntryIds: Set<String> = emptySet(),
        nowMillis: Long = System.currentTimeMillis()
    ): CategorizationApplyOutcome {
        val cleanLang = cleanLanguage(language)
        var workingFolders = folders
        val initialFolderCount = folders.size
        val workingLinks = links.toMutableList()
        val linkKeys = workingLinks.map { it.entryId to it.folderId }.toMutableSet()

        val entryTargetFolderIds = mutableMapOf<String, MutableList<String>>()
        val entryGlossaryPatch = mutableMapOf<String, VocabularyGlossaryDetails>()
        val parentIdsToUnlinkByEntry = mutableMapOf<String, Boolean>()

        acceptedAssignments.forEach { assignment ->
            val eId = assignment.entry.id
            val resolvedFolderIdsForEntry = mutableListOf<String>()
            assignment.resolvedPaths.forEach { pathPreview ->
                val ensured = VocabularyEngine.ensureFolderPath(
                    language = cleanLang,
                    rawPath = pathPreview.displayPath,
                    existingFolders = workingFolders,
                    nowMillis = nowMillis
                )
                if (ensured != null) {
                    val (leafFolder, nextFolders) = ensured
                    workingFolders = nextFolders
                    resolvedFolderIdsForEntry.add(leafFolder.id)
                }
            }
            if (resolvedFolderIdsForEntry.isNotEmpty()) {
                entryTargetFolderIds.getOrPut(eId) { mutableListOf() }.addAll(resolvedFolderIdsForEntry)
                if (assignment.categoryLabel.isNotBlank() || assignment.domain.isNotBlank()) {
                    entryGlossaryPatch[eId] = VocabularyGlossaryDetails(
                        categoryLabel = assignment.categoryLabel.trim(),
                        domain = assignment.domain.trim()
                    )
                }
                if (subcategorizeParentFolderId != null && assignment.moveFromParent) {
                    parentIdsToUnlinkByEntry[eId] = true
                }
            }
        }

        // Safe descendant check after all folders are ensured
        val updatedSubtreeIds = if (subcategorizeParentFolderId != null) {
            VocabularyEngine.collectFolderSubtreeIds(subcategorizeParentFolderId, workingFolders)
        } else {
            emptySet()
        }

        var movedFromParentCount = 0
        entryTargetFolderIds.forEach { (eId, targetIds) ->
            val distinctTargets = targetIds.distinct()
            val hasPrimaryAlready = workingLinks.any { it.entryId == eId && it.isPrimary }
            distinctTargets.forEachIndexed { idx, fId ->
                val pair = eId to fId
                if (linkKeys.add(pair)) {
                    workingLinks.add(
                        VocabularyEntryFolderLink(
                            entryId = eId,
                            folderId = fId,
                            isPrimary = !hasPrimaryAlready && idx == 0,
                            assignedAt = nowMillis
                        )
                    )
                }
            }

            if (subcategorizeParentFolderId != null && parentIdsToUnlinkByEntry[eId] == true) {
                val hasStrictDescendant = distinctTargets.any {
                    it != subcategorizeParentFolderId && it in updatedSubtreeIds
                }
                if (hasStrictDescendant) {
                    val removed = workingLinks.removeAll {
                        it.entryId == eId && it.folderId == subcategorizeParentFolderId
                    }
                    if (removed) {
                        linkKeys.remove(eId to subcategorizeParentFolderId)
                        movedFromParentCount++
                    }
                }
            }
        }

        val folderIdsByEntry = mutableMapOf<String, List<String>>()
        workingLinks.groupBy { it.entryId }.forEach { (eId, list) ->
            folderIdsByEntry[eId] = list.map { it.folderId }.distinct()
        }

        val touchedEntryIds = entryTargetFolderIds.keys
        val updatedDecks = if (touchedEntryIds.isEmpty()) {
            decks
        } else {
            decks.map { deck ->
                var deckChanged = false
                val nextEntries = deck.entries.map { entry ->
                    if (entry.id !in touchedEntryIds) {
                        entry
                    } else {
                        deckChanged = true
                        val nextFolderIds = folderIdsByEntry[entry.id].orEmpty()
                        val patch = entryGlossaryPatch[entry.id]
                        val nextGlossary = if (patch != null && !patch.isEmpty()) {
                            VocabularyGlossaryDetails(
                                categoryLabel = patch.categoryLabel.ifBlank { entry.glossaryDetails.categoryLabel },
                                domain = patch.domain.ifBlank { entry.glossaryDetails.domain },
                                attributes = entry.glossaryDetails.attributes,
                                relatedTerms = entry.glossaryDetails.relatedTerms
                            )
                        } else {
                            entry.glossaryDetails
                        }
                        entry.copy(
                            folderIds = nextFolderIds,
                            glossaryDetails = nextGlossary,
                            updatedAt = nowMillis
                        )
                    }
                }
                if (deckChanged) deck.copy(entries = nextEntries, updatedAt = nowMillis) else deck
            }
        }

        // Update exclusions: remove newly categorized entries; upsert newly discarded entries
        val categorizedCanonicalKeys = acceptedAssignments
            .filter { entryTargetFolderIds[it.entry.id]?.isNotEmpty() == true }
            .map { assignment ->
                val wk = assignment.entry.normalizedWordKey().ifBlank { assignment.entry.id }
                VocabularyCategorizationExclusion(
                    language = cleanLang,
                    wordKey = wk,
                    word = assignment.entry.word
                ).canonicalKey()
            }
            .toSet()

        val categorizedEntryIds = entryTargetFolderIds.keys
        val exclusionMap = linkedMapOf<String, VocabularyCategorizationExclusion>()
        exclusions.forEach { ex ->
            val cKey = ex.canonicalKey()
            if (cKey !in categorizedCanonicalKeys && ex.entryId !in categorizedEntryIds) {
                exclusionMap[cKey] = ex
            }
        }

        acceptedDiscards.forEach { discard ->
            val e = discard.entry
            val wk = e.normalizedWordKey().ifBlank { e.id }
            val probe = VocabularyCategorizationExclusion(
                entryId = e.id,
                language = cleanLang,
                wordKey = wk,
                word = e.word.trim(),
                reason = discard.reason.trim(),
                discardedAt = nowMillis,
                recheckCount = 0
            )
            val cKey = probe.canonicalKey()
            val prev = exclusionMap[cKey]
            val wasRechecked = e.id in recheckApprovedEntryIds || prev != null
            exclusionMap[cKey] = if (prev == null) {
                probe
            } else {
                prev.copy(
                    entryId = e.id,
                    word = e.word.trim().ifBlank { prev.word },
                    reason = discard.reason.trim().ifBlank { prev.reason },
                    discardedAt = nowMillis,
                    recheckCount = if (wasRechecked) prev.recheckCount + 1 else prev.recheckCount
                )
            }
        }

        val finalExclusions = exclusionMap.values.sortedByDescending { it.discardedAt }
        val foldersCreated = (workingFolders.size - initialFolderCount).coerceAtLeast(0)

        return CategorizationApplyOutcome(
            updatedDecks = updatedDecks,
            updatedFolders = workingFolders,
            updatedLinks = workingLinks.toList(),
            updatedExclusions = finalExclusions,
            categorizedWordsCount = entryTargetFolderIds.size,
            foldersCreatedCount = foldersCreated,
            discardedWordsCount = acceptedDiscards.size,
            movedFromParentCount = movedFromParentCount
        )
    }
}
