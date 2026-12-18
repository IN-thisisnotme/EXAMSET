import type {
  VocabularyCategorizationExclusion,
  VocabularyDeck,
  VocabularyEntry,
  VocabularyEntryFolderLink,
  VocabularyFolder,
} from '../types/phase4';
import { normalizeWordKey } from './vocabularyKeyUtils';
import {
  AI_RECOMMENDED_MAX_DEPTH,
  buildCanonicalFolderPathKey,
  canonicalizeFolderSegmentKey,
  MAX_VOCAB_FOLDER_DEPTH,
  MIN_SUBFOLDER_WORDS_THRESHOLD,
  normalizeVocabTag,
  parseAllFolderPathSegments,
  parseFolderPathSegments,
} from './vocabularyFolderUtils';
import {
  compileVocabularyFolderTree,
  type VocabularyFolderNodeSummary,
} from './vocabularyFolderTree';
import {
  buildExclusionSetsForLanguage,
  CANONICAL_TOPIC_ROOTS,
  canonicalSpellingMatchKey,
  type CategorizationBatchResult,
  type CategorizationParsePreview,
  type CategorizationQueueStats,
  type CategorizedAssignmentPreview,
  cleanLanguage,
  collectUniqueEntriesForLanguage,
  DEFAULT_CATEGORIZATION_BATCH_SIZE,
  isEntryExcluded,
  JUNK_FOLDER_NAMES,
  MAX_FULL_CONTEXT_FOLDERS,
  type ResolvedFolderPathPreview,
  type SubcategorizationBatchResult,
  type UncategorizableDecisionPreview,
  type UnmatchedCategorizationItem,
} from './vocabularyCategorizationTypes';

function stripCodeFences(raw: string): string {
  const cleaned = String(raw || '')
    .replace(/[\uFEFF\u200B\u200C\u200D\u2060]/g, '')
    .replace(/\r\n/g, '\n')
    .trim();
  const match = /```(?:json|text|markdown|md)?\s*([\s\S]*?)```/i.exec(cleaned);
  if (match && match[1].trim()) return match[1].trim();
  return cleaned
    .replace(/^```(?:json|text|markdown|md)?\s*/i, '')
    .replace(/```$/, '')
    .trim();
}

function isLikelyItemObject(obj: unknown): obj is Record<string, unknown> {
  if (!obj || typeof obj !== 'object' || Array.isArray(obj)) return false;
  const rec = obj as Record<string, unknown>;
  return (
    'word' in rec ||
    'entryId' in rec ||
    'status' in rec ||
    'folderPaths' in rec ||
    'folders' in rec ||
    'paths' in rec
  );
}

export function salvageJsonObjects(rawText: string): Record<string, unknown>[] {
  const out: Record<string, unknown>[] = [];
  let inString = false;
  let escaped = false;
  const startStack: number[] = [];

  for (let i = 0; i < rawText.length; i++) {
    const ch = rawText[i];
    if (inString) {
      if (escaped) escaped = false;
      else if (ch === '\\') escaped = true;
      else if (ch === '"') inString = false;
      continue;
    }
    if (ch === '"') {
      inString = true;
    } else if (ch === '{') {
      startStack.push(i);
    } else if (ch === '}') {
      const startIdx = startStack.pop();
      if (startIdx !== undefined && startStack.length <= 1) {
        const snippet = rawText.slice(startIdx, i + 1);
        try {
          const parsed = JSON.parse(snippet);
          if (
            isLikelyItemObject(parsed) &&
            !('items' in parsed) &&
            !('results' in parsed)
          ) {
            out.push(parsed);
          }
        } catch {
          // Ignore malformed snippet
        }
      }
    }
  }
  return out;
}

function extractJsonItems(rawResponse: string): {
  items: Record<string, unknown>[];
  wasTruncatedSalvage: boolean;
} {
  const cleaned = stripCodeFences(rawResponse);
  if (!cleaned) return { items: [], wasTruncatedSalvage: false };

  const tryParseFull = (text: string): Record<string, unknown>[] | null => {
    try {
      const parsed = JSON.parse(text);
      if (Array.isArray(parsed)) {
        return parsed.filter((x): x is Record<string, unknown> => Boolean(x && typeof x === 'object'));
      }
      if (parsed && typeof parsed === 'object') {
        const rec = parsed as Record<string, unknown>;
        const arr = rec.items || rec.results || rec.categories || rec.words;
        if (Array.isArray(arr)) {
          return arr.filter((x): x is Record<string, unknown> => Boolean(x && typeof x === 'object'));
        }
        if (isLikelyItemObject(rec)) return [rec];
      }
    } catch {
      return null;
    }
    return null;
  };

  const direct = tryParseFull(cleaned);
  if (direct) return { items: direct, wasTruncatedSalvage: false };

  const firstBracket = cleaned.search(/[{\[]/);
  if (firstBracket > 0) {
    const sub = tryParseFull(cleaned.slice(firstBracket));
    if (sub) return { items: sub, wasTruncatedSalvage: false };
  }

  const salvaged = salvageJsonObjects(cleaned);
  return { items: salvaged, wasTruncatedSalvage: salvaged.length > 0 };
}

function extractStringListField(obj: Record<string, unknown>, keys: string[]): string[] {
  for (const key of keys) {
    const v = obj[key];
    if (Array.isArray(v)) {
      const list = v
        .map((x) => String(x || '').trim())
        .filter((s) => s.length > 0 && s.toLowerCase() !== 'null');
      if (list.length > 0) return list;
    } else if (typeof v === 'string') {
      const s = v.trim();
      if (s && s.toLowerCase() !== 'null' && !s.startsWith('[')) return [s];
    }
  }
  return [];
}

function extractTagsFromObj(obj: Record<string, unknown>): string[] {
  const raw = extractStringListField(obj, ['tags', 'tag', 'labels', 'vocabTags']);
  const seen = new Set<string>();
  const out: string[] = [];
  for (const item of raw) {
    for (const part of item.split(/[,;|]/)) {
      const clean = normalizeVocabTag(part);
      const key = clean.toLowerCase();
      if (clean && !seen.has(key)) {
        seen.add(key);
        out.push(clean);
      }
    }
  }
  return out;
}

function rebuildFolderDisplayPath(
  folder: VocabularyFolder,
  langFolders: VocabularyFolder[]
): string {
  const byId = new Map(langFolders.map((f) => [f.id, f]));
  const names: string[] = [];
  const seen = new Set<string>();
  let cur: VocabularyFolder | undefined = folder;
  while (cur && !seen.has(cur.id)) {
    seen.add(cur.id);
    names.unshift(cur.name);
    cur = cur.parentId ? byId.get(cur.parentId) : undefined;
  }
  return names.join(' > ');
}

function buildWordsPromptBlock(entries: VocabularyEntry[]): string {
  return entries
    .map((entry, idx) => {
      const pos = entry.partOfSpeech.trim() || '-';
      const meaning = entry.meaning.trim().replace(/\s+/g, ' ').slice(0, 130);
      const trans = entry.translation.trim().replace(/\s+/g, ' ').slice(0, 60);
      const curCat = (entry.glossaryDetails?.categoryLabel || '').trim();
      const parts = [`pos=${pos}`];
      if (meaning) parts.push(`meaning="${meaning}"`);
      if (trans) parts.push(`trans="${trans}"`);
      if (curCat) parts.push(`hint="${curCat}"`);
      return `${idx + 1}. [id:${entry.id}] ${entry.word.trim()} (${parts.join(' | ')})`;
    })
    .join('\n');
}

export function computeQueueStats(
  language: string,
  decks: VocabularyDeck[],
  folders: VocabularyFolder[],
  links: VocabularyEntryFolderLink[],
  exclusions: VocabularyCategorizationExclusion[]
): CategorizationQueueStats {
  const cleanLang = cleanLanguage(language);
  const validFolderIds = new Set(
    folders
      .filter((f) => cleanLanguage(f.language).toLowerCase() === cleanLang.toLowerCase())
      .map((f) => f.id)
  );

  const linkedEntryIds = new Set<string>();
  for (const link of links) {
    if (validFolderIds.has(link.folderId)) linkedEntryIds.add(link.entryId);
  }
  for (const deck of decks) {
    if (cleanLanguage(deck.language).toLowerCase() !== cleanLang.toLowerCase()) continue;
    for (const entry of deck.entries) {
      if ((entry.folderIds || []).some((fid) => validFolderIds.has(fid))) {
        linkedEntryIds.add(entry.id);
      }
    }
  }

  const uniqueEntries = collectUniqueEntriesForLanguage(cleanLang, decks, linkedEntryIds);
  const linkedWordKeys = new Set<string>();
  for (const entry of uniqueEntries) {
    if (
      linkedEntryIds.has(entry.id) ||
      (entry.folderIds || []).some((fid) => validFolderIds.has(fid))
    ) {
      linkedWordKeys.add(normalizeWordKey(entry.word) || entry.id);
    }
  }

  const { excludedWordKeys, excludedEntryIds } = buildExclusionSetsForLanguage(
    cleanLang,
    exclusions
  );

  let categorizedWords = 0;
  let excludedWords = 0;
  let remainingEligibleWords = 0;
  for (const entry of uniqueEntries) {
    const wk = normalizeWordKey(entry.word) || entry.id;
    if (linkedEntryIds.has(entry.id) || linkedWordKeys.has(wk)) {
      categorizedWords++;
    } else if (isEntryExcluded(entry, excludedWordKeys, excludedEntryIds)) {
      excludedWords++;
    } else {
      remainingEligibleWords++;
    }
  }

  return {
    language: cleanLang,
    totalUniqueWords: uniqueEntries.length,
    categorizedWords,
    excludedWords,
    remainingEligibleWords,
  };
}

export function buildCategorizationBatch(
  language: string,
  decks: VocabularyDeck[],
  folders: VocabularyFolder[],
  links: VocabularyEntryFolderLink[],
  exclusions: VocabularyCategorizationExclusion[],
  batchSize: number = DEFAULT_CATEGORIZATION_BATCH_SIZE,
  recheckApprovedEntryIds: Set<string> = new Set()
): CategorizationBatchResult {
  const cleanLang = cleanLanguage(language);
  const stats = computeQueueStats(cleanLang, decks, folders, links, exclusions);
  const validFolderIds = new Set(
    folders
      .filter((f) => cleanLanguage(f.language).toLowerCase() === cleanLang.toLowerCase())
      .map((f) => f.id)
  );
  const linkedEntryIds = new Set(
    links.filter((l) => validFolderIds.has(l.folderId)).map((l) => l.entryId)
  );
  const uniqueEntries = collectUniqueEntriesForLanguage(cleanLang, decks, linkedEntryIds);
  const linkedWordKeys = new Set(
    uniqueEntries
      .filter(
        (e) =>
          linkedEntryIds.has(e.id) ||
          (e.folderIds || []).some((fid) => validFolderIds.has(fid))
      )
      .map((e) => normalizeWordKey(e.word) || e.id)
  );
  const { excludedWordKeys, excludedEntryIds } = buildExclusionSetsForLanguage(
    cleanLang,
    exclusions
  );
  const limit = Math.max(1, Math.min(60, batchSize));

  const approvedQueue: VocabularyEntry[] = [];
  const normalQueue: VocabularyEntry[] = [];
  let skippedExcludedCount = 0;

  for (const entry of uniqueEntries) {
    const wk = normalizeWordKey(entry.word) || entry.id;
    if (linkedEntryIds.has(entry.id) || linkedWordKeys.has(wk)) continue;
    if (isEntryExcluded(entry, excludedWordKeys, excludedEntryIds)) {
      if (recheckApprovedEntryIds.has(entry.id)) {
        approvedQueue.push(entry);
      } else {
        skippedExcludedCount++;
      }
    } else {
      normalQueue.push(entry);
    }
  }

  const batchEntries = [...approvedQueue, ...normalQueue].slice(0, limit);
  const approvedRecheckUsedIds = new Set(
    batchEntries.filter((e) => recheckApprovedEntryIds.has(e.id)).map((e) => e.id)
  );

  return {
    language: cleanLang,
    stats,
    batchEntries,
    skippedExcludedCount,
    approvedRecheckUsedIds,
  };
}

export function buildSubcategorizationBatch(
  language: string,
  parentFolderId: string,
  decks: VocabularyDeck[],
  folders: VocabularyFolder[],
  links: VocabularyEntryFolderLink[],
  batchSize: number = DEFAULT_CATEGORIZATION_BATCH_SIZE,
  includeChildSubfolderWords: boolean = false
): SubcategorizationBatchResult | null {
  const cleanLang = cleanLanguage(language);
  const tree = compileVocabularyFolderTree(cleanLang, decks, folders, links, {});
  const parentNode = tree.nodeById.get(parentFolderId);
  if (!parentNode || parentNode.depth + 1 >= MAX_VOCAB_FOLDER_DEPTH) return null;

  const autoExpandedSubtree =
    !includeChildSubfolderWords &&
    parentNode.directEntryIds.size === 0 &&
    parentNode.cumulativeEntryIds.size > 0;
  const targetIds =
    includeChildSubfolderWords || autoExpandedSubtree
      ? parentNode.cumulativeEntryIds
      : parentNode.directEntryIds;

  const uniqueEntries = collectUniqueEntriesForLanguage(cleanLang, decks, targetIds).filter((e) =>
    targetIds.has(e.id)
  );
  const existingChildFolders = tree.childrenByParentId.get(parentFolderId) || [];
  const limit = Math.max(1, Math.min(60, batchSize));

  return {
    language: cleanLang,
    parentNode,
    existingChildFolders,
    batchEntries: uniqueEntries.slice(0, limit),
    totalCandidateWords: uniqueEntries.length,
    autoExpandedSubtree,
  };
}

export function formatExistingFolderTreeContext(
  allNodesOrdered: VocabularyFolderNodeSummary[]
): string {
  const allowedNodes = allNodesOrdered.filter((n) => n.depth < MAX_VOCAB_FOLDER_DEPTH);
  if (allowedNodes.length === 0) {
    return `(No topic folders exist yet for this language. Start from broad canonical Topic roots such as: ${CANONICAL_TOPIC_ROOTS.join(', ')}. Keep paths to 1–2 levels, e.g. "Food & Drink > Ingredients".)`;
  }
  if (allowedNodes.length <= MAX_FULL_CONTEXT_FOLDERS) {
    return allowedNodes
      .map((n) => `- ${n.breadcrumbDisplay} (${n.cumulativeUniqueWords} words)`)
      .join('\n');
  }
  const selected = allowedNodes
    .slice()
    .sort((a, b) => (a.depth !== b.depth ? a.depth - b.depth : b.cumulativeUniqueWords - a.cumulativeUniqueWords))
    .slice(0, MAX_FULL_CONTEXT_FOLDERS);
  return [
    ...selected.map((n) => `- ${n.breadcrumbDisplay} (${n.cumulativeUniqueWords} words)`),
    `(Showing ${selected.length} priority branches out of ${allowedNodes.length} total folders; reuse exact breadcrumbs above whenever a word fits.)`,
  ].join('\n');
}

export function buildCategorizationPrompt(
  language: string,
  batchEntries: VocabularyEntry[],
  existingFoldersTree: VocabularyFolderNodeSummary[]
): string {
  const cleanLang = cleanLanguage(language);
  const folderContext = formatExistingFolderTreeContext(existingFoldersTree);
  const wordsBlock = buildWordsPromptBlock(batchEntries);
  const recDepth = AI_RECOMMENDED_MAX_DEPTH;
  const minCluster = MIN_SUBFOLDER_WORDS_THRESHOLD;
  return [
    `You are organizing ${cleanLang} vocabulary words into:`,
    `1. Broad **Topic Folders** (1–${recDepth} levels max, separated by " > ", e.g. "Food & Drink" or "Communication & Language > Rhetoric")`,
    '2. Multi-label **#Tags** ("tags": [...]) for lexical types, registers, tones, grammatical roles, or fine-grained nuances (e.g. "Formal", "Literary", "Slang", "Medical", "Verb of Motion", "Academic", "Criticism").',
    '',
    'CANONICAL BROAD TOPIC ROOTS (PREFER THESE UNLESS ALREADY PRESENT BELOW):',
    CANONICAL_TOPIC_ROOTS.join(', '),
    '',
    `EXISTING TOPIC FOLDERS FOR ${cleanLang} (REUSE THESE EXACT PATHS BEFORE CREATING NEW ONES):`,
    folderContext,
    '',
    'RULES:',
    `1. Classify EVERY word in the input list below. Return ALL ${batchEntries.length} items in order.`,
    `2. TOPIC FOLDERS ARE STRICTLY MAX ${recDepth} LEVELS ("Parent" or "Parent > Child"). NEVER create a 3rd-level child-of-child ("A > B > C") or a niche micro-folder for fewer than ${minCluster} words (put any finer subcategory/nuance in "tags" instead!).`,
    `3. Reuse an existing root or 2-level path verbatim whenever the word fits cleanly. Only create a sub-folder ("Parent > Child") when it represents a broad domain that will hold ${minCluster}+ words. Never create catch-all folders like "Misc", "Other", "General", or "Uncategorized".`,
    '4. Put 3rd-level distinctions, lexical types, registers, styles, and fine nuances into "tags" (1–3 concise Title Case tags per word). Do NOT create sub-child folders ("A > B > C") or separate folders for register, tone, or micro-synonyms.',
    '5. If a word truly cannot belong to any meaningful semantic topic folder (e.g., pure grammatical particles, pronouns, filler interjections, conjunctions), set "status": "UNCATEGORIZABLE", "folderPaths": [], and explain briefly in "reason".',
    '6. Output ONLY valid JSON — no prose or markdown commentary outside JSON.',
    '',
    'OUTPUT JSON SCHEMA:',
    JSON.stringify(
      {
        items: [
          {
            index: 1,
            entryId: 'EXACT_ENTRY_ID',
            word: 'EXACT_WORD',
            status: 'CATEGORIZED',
            folderPaths: ['Food & Drink > Ingredients'],
            tags: ['Culinary', 'Everyday'],
            categoryLabel: 'Fruit',
            domain: 'Food & Drink',
            reason: '',
          },
          {
            index: 2,
            entryId: 'EXACT_ENTRY_ID_2',
            word: 'although',
            status: 'UNCATEGORIZABLE',
            folderPaths: [],
            tags: ['Conjunction', 'Discourse'],
            categoryLabel: 'Conjunction',
            domain: 'Grammar',
            reason: 'Pure grammatical conjunction without a concrete semantic topic',
          },
        ],
      },
      null,
      2
    ),
    '',
    `WORDS TO CATEGORIZE (${batchEntries.length}):`,
    wordsBlock,
  ].join('\n');
}

export function buildSubcategorizationPrompt(
  language: string,
  parentNode: VocabularyFolderNodeSummary,
  existingChildFolders: VocabularyFolderNodeSummary[],
  batchEntries: VocabularyEntry[]
): string {
  const cleanLang = cleanLanguage(language);
  const parentPath = parentNode.breadcrumbDisplay;
  const remainingDepth = Math.max(0, MAX_VOCAB_FOLDER_DEPTH - (parentNode.depth + 1));
  const minCluster = MIN_SUBFOLDER_WORDS_THRESHOLD;
  const childList =
    existingChildFolders.length === 0
      ? `(No sub-folders under "${parentPath}" yet — only propose broad sub-categories expected to hold at least ${minCluster} words.)`
      : existingChildFolders
          .map((c) => `- ${c.breadcrumbDisplay} (${c.cumulativeUniqueWords} words)`)
          .join('\n');
  const wordsBlock = buildWordsPromptBlock(batchEntries);

  return [
    `You are sub-categorizing ${cleanLang} vocabulary words currently inside "${parentPath}" into broad sub-folders beneath "${parentPath}" plus multi-label "tags".`,
    '',
    `PARENT FOLDER: ${parentPath}`,
    `NEW CHILD LEVELS ALLOWED UNDER THIS PARENT: ${remainingDepth} (strict max ${MAX_VOCAB_FOLDER_DEPTH} levels total — NEVER create 3rd-level child-of-child folders; avoid micro-folders with <${minCluster} words)`,
    '',
    `EXISTING CHILD SUB-FOLDERS UNDER "${parentPath}":`,
    childList,
    '',
    'RULES:',
    `1. Every "folderPaths" entry MUST start with "${parentPath}" (either keep directly in "${parentPath}" or place in a broad "${parentPath} > Subcategory" with ${minCluster}+ expected words; never nest deeper than ${MAX_VOCAB_FOLDER_DEPTH} levels). Reuse existing sub-folders above whenever suitable.`,
    '2. Put 3rd-level distinctions, fine nuances, registers, tones, and lexical types into "tags" (1–3 concise tags per word) instead of creating sub-child folders or splitting into tiny 1–4 word folders.',
    `3. Process ALL ${batchEntries.length} words below.`,
    `4. If a word belongs right in "${parentPath}" directly or does not meaningfully fit a broad sub-category, set "status": "CATEGORIZED" with "folderPaths": ["${parentPath}"] and capture the nuance in "tags". If misplaced in this topic altogether, set "status": "UNCATEGORIZABLE" with a brief "reason".`,
    '5. Output ONLY valid JSON — no prose outside the JSON block.',
    '',
    'OUTPUT JSON SCHEMA:',
    JSON.stringify(
      {
        items: [
          {
            index: 1,
            entryId: 'EXACT_ENTRY_ID',
            word: 'EXACT_WORD',
            status: 'CATEGORIZED',
            folderPaths: [`${parentPath} > Subcategory`],
            tags: ['Formal', 'Nuance'],
            categoryLabel: 'Specific Type',
            domain: parentNode.folder.name,
            reason: '',
          },
        ],
      },
      null,
      2
    ),
    '',
    `WORDS INSIDE "${parentPath}" (${batchEntries.length}):`,
    wordsBlock,
  ].join('\n');
}

export function resolveFolderPathsPreview(
  rawPaths: string[],
  language: string,
  existingFolders: VocabularyFolder[],
  subcategorizeParent?: VocabularyFolderNodeSummary | null
): ResolvedFolderPathPreview[] {
  const cleanLang = cleanLanguage(language);
  const langFolders = existingFolders.filter(
    (f) => cleanLanguage(f.language).toLowerCase() === cleanLang.toLowerCase()
  );
  const byCanonicalPath = new Map(
    langFolders.map((f) => [f.canonicalPathKey.trim().toLowerCase(), f])
  );
  const seenCanonical = new Set<string>();
  const results: ResolvedFolderPathPreview[] = [];

  const parentBreadcrumb = subcategorizeParent?.breadcrumbDisplay?.trim() || '';
  const parentCanonicalPrefix =
    subcategorizeParent?.folder.canonicalPathKey.trim().toLowerCase() || '';

  for (const raw of rawPaths) {
    let segments = parseFolderPathSegments(raw);
    if (segments.length === 0) continue;
    if (segments.length === 1 && JUNK_FOLDER_NAMES.has(segments[0].toLowerCase())) {
      continue;
    }

    if (subcategorizeParent && parentBreadcrumb) {
      const candCanonical = buildCanonicalFolderPathKey(segments).toLowerCase();
      const alreadyUnderParent =
        candCanonical === parentCanonicalPrefix ||
        candCanonical.startsWith(`${parentCanonicalPrefix} > `);
      if (!alreadyUnderParent) {
        const parentSegs = parseFolderPathSegments(parentBreadcrumb);
        segments = [...parentSegs, ...segments].slice(0, MAX_VOCAB_FOLDER_DEPTH);
      }
    }

    const displayPath = segments.join(' > ');
    const canonicalPath = buildCanonicalFolderPathKey(segments);
    const normCanonical = canonicalPath.toLowerCase();
    if (!normCanonical || seenCanonical.has(normCanonical)) continue;
    seenCanonical.add(normCanonical);

    // Tier 1: Exact canonical path match
    const tier1 = byCanonicalPath.get(normCanonical);
    if (tier1) {
      results.push({
        displayPath: rebuildFolderDisplayPath(tier1, langFolders),
        canonicalPath: tier1.canonicalPathKey,
        existingLeafFolderId: tier1.id,
        willCreateNew: false,
      });
      continue;
    }

    // Tier 2: Root alias match
    if (segments.length === 1) {
      const targetSegKey = canonicalizeFolderSegmentKey(segments[0]);
      const aliasRoot = langFolders.find(
        (f) =>
          !f.parentId &&
          (f.aliases || []).some((a) => canonicalizeFolderSegmentKey(a) === targetSegKey)
      );
      if (aliasRoot) {
        results.push({
          displayPath: aliasRoot.name,
          canonicalPath: aliasRoot.canonicalPathKey,
          existingLeafFolderId: aliasRoot.id,
          willCreateNew: false,
        });
        continue;
      }
    }

    // Tier 3: Segment-by-segment parent-scoped traversal
    let parentId: string | null = null;
    let lastExisting: VocabularyFolder | null = null;
    let missed = false;
    const resolvedSegNames: string[] = [];
    for (const seg of segments) {
      if (missed) {
        resolvedSegNames.push(seg);
        continue;
      }
      const segKey = canonicalizeFolderSegmentKey(seg);
      const match = langFolders.find(
        (f) =>
          (f.parentId || null) === parentId &&
          (canonicalizeFolderSegmentKey(f.name) === segKey ||
            (f.aliases || []).some((a) => canonicalizeFolderSegmentKey(a) === segKey))
      );
      if (match) {
        parentId = match.id;
        lastExisting = match;
        resolvedSegNames.push(match.name);
      } else {
        missed = true;
        resolvedSegNames.push(seg);
      }
    }

    results.push({
      displayPath: resolvedSegNames.join(' > '),
      canonicalPath: buildCanonicalFolderPathKey(resolvedSegNames),
      existingLeafFolderId: !missed && lastExisting ? lastExisting.id : null,
      willCreateNew: missed,
    });
  }

  return results;
}

export function extractOverflowSubChildTags(
  rawPaths: string[],
  subcategorizeParent?: VocabularyFolderNodeSummary | null
): string[] {
  const parentBreadcrumb = subcategorizeParent?.breadcrumbDisplay?.trim() || '';
  const parentCanonicalPrefix =
    subcategorizeParent?.folder.canonicalPathKey.trim().toLowerCase() || '';
  const parentSegs = parentBreadcrumb ? parseAllFolderPathSegments(parentBreadcrumb) : [];
  const seen = new Set<string>();
  const out: string[] = [];

  for (const raw of rawPaths) {
    let segments = parseAllFolderPathSegments(raw);
    if (segments.length === 0) continue;
    if (subcategorizeParent && parentSegs.length > 0) {
      const candCanonical = buildCanonicalFolderPathKey(segments).toLowerCase();
      const alreadyUnderParent =
        candCanonical === parentCanonicalPrefix ||
        candCanonical.startsWith(`${parentCanonicalPrefix} > `);
      if (!alreadyUnderParent) {
        segments = [...parentSegs, ...segments];
      }
    }
    if (segments.length > MAX_VOCAB_FOLDER_DEPTH) {
      for (const seg of segments.slice(MAX_VOCAB_FOLDER_DEPTH)) {
        const clean = normalizeVocabTag(seg);
        const key = clean.toLowerCase();
        if (clean && !seen.has(key)) {
          seen.add(key);
          out.push(clean);
        }
      }
    }
  }
  return out;
}

export function parseCategorizationResponse(
  rawResponse: string,
  batchEntries: VocabularyEntry[],
  language: string,
  existingFolders: VocabularyFolder[],
  existingExclusions: VocabularyCategorizationExclusion[] = [],
  subcategorizeParent?: VocabularyFolderNodeSummary | null
): CategorizationParsePreview {
  const cleanLang = cleanLanguage(language);
  const { items: rawObjects, wasTruncatedSalvage } = extractJsonItems(rawResponse);
  const warnings: string[] = [];

  if (rawObjects.length === 0) {
    warnings.push('No valid JSON categorization items were found. Paste the AI JSON output.');
    return {
      categorizedItems: [],
      discardedItems: [],
      unmatchedItems: [],
      missingBatchEntries: batchEntries,
      wasTruncatedSalvage: false,
      totalRawObjectsParsed: 0,
      warnings,
    };
  }

  if (wasTruncatedSalvage) {
    warnings.push(
      `Detected incomplete/truncated AI JSON output — salvaged ${rawObjects.length} complete word item(s).`
    );
  }

  const { excludedWordKeys, excludedEntryIds } = buildExclusionSetsForLanguage(
    cleanLang,
    existingExclusions
  );
  const entryById = new Map(batchEntries.map((e) => [e.id, e]));
  const unmatchedByNormKey = new Map<string, VocabularyEntry[]>();
  const unmatchedBySpellingKey = new Map<string, VocabularyEntry[]>();
  for (const entry of batchEntries) {
    const nk = normalizeWordKey(entry.word);
    const list1 = unmatchedByNormKey.get(nk) || [];
    list1.push(entry);
    unmatchedByNormKey.set(nk, list1);

    const sk = canonicalSpellingMatchKey(entry.word);
    const list2 = unmatchedBySpellingKey.get(sk) || [];
    list2.push(entry);
    unmatchedBySpellingKey.set(sk, list2);
  }

  const claimedEntryIds = new Set<string>();
  const categorizedItems: CategorizedAssignmentPreview[] = [];
  const discardedItems: UncategorizableDecisionPreview[] = [];
  const unmatchedItems: UnmatchedCategorizationItem[] = [];

  const wordsAreCompatible = (aiWord: string, candidate: VocabularyEntry): boolean => {
    if (!aiWord.trim()) return true;
    if (normalizeWordKey(aiWord) === normalizeWordKey(candidate.word)) return true;
    const aiCanon = canonicalSpellingMatchKey(aiWord);
    return Boolean(aiCanon && aiCanon === canonicalSpellingMatchKey(candidate.word));
  };

  const claimEntry = (
    obj: Record<string, unknown>
  ): { entry: VocabularyEntry; matchSource: string } | null => {
    const rawId = String(obj.entryId || obj.id || '').trim();
    const rawWord = String(obj.word || '').trim();
    const rawIdx = typeof obj.index === 'number' ? obj.index : Number(obj.index);

    const byId = rawId ? entryById.get(rawId) : undefined;
    if (byId && !claimedEntryIds.has(byId.id) && wordsAreCompatible(rawWord, byId)) {
      claimedEntryIds.add(byId.id);
      return { entry: byId, matchSource: 'entryId' };
    }

    if (Number.isInteger(rawIdx) && rawIdx >= 1 && rawIdx <= batchEntries.length) {
      const byIdx = batchEntries[rawIdx - 1];
      if (!claimedEntryIds.has(byIdx.id) && wordsAreCompatible(rawWord, byIdx)) {
        claimedEntryIds.add(byIdx.id);
        return { entry: byIdx, matchSource: 'index' };
      }
    }

    if (rawWord) {
      const normKey = normalizeWordKey(rawWord);
      const byNorm = (unmatchedByNormKey.get(normKey) || []).find(
        (c) => !claimedEntryIds.has(c.id)
      );
      if (byNorm) {
        claimedEntryIds.add(byNorm.id);
        return { entry: byNorm, matchSource: 'wordKey' };
      }
      const canonKey = canonicalSpellingMatchKey(rawWord);
      const byCanon = (unmatchedBySpellingKey.get(canonKey) || []).find(
        (c) => !claimedEntryIds.has(c.id)
      );
      if (byCanon) {
        claimedEntryIds.add(byCanon.id);
        return { entry: byCanon, matchSource: 'canonicalSpelling' };
      }
    }

    if (byId && !claimedEntryIds.has(byId.id)) {
      claimedEntryIds.add(byId.id);
      return { entry: byId, matchSource: 'entryId-relaxed' };
    }
    return null;
  };

  for (const obj of rawObjects) {
    const rawWord = String(obj.word || '').trim();
    const rawId = String(obj.entryId || obj.id || '').trim();
    const rawStatus = String(obj.status || '').trim().toUpperCase();
    const reason = String(obj.reason || '').trim();
    const categoryLabel = String(obj.categoryLabel || '').trim();
    const domain = String(obj.domain || '').trim();
    const tags = extractTagsFromObj(obj);
    const rawPaths = extractStringListField(obj, [
      'folderPaths',
      'folders',
      'paths',
      'folderPath',
      'folder',
      'categoryPath',
    ]);

    const match = claimEntry(obj);
    if (!match) {
      unmatchedItems.push({
        rawWord: rawWord || '(unknown)',
        rawEntryId: rawId,
        rawStatus: rawStatus || 'UNKNOWN',
        note: 'Did not match any unallocated word in the active batch.',
      });
      continue;
    }

    const { entry, matchSource } = match;
    const isExplicitDiscard =
      rawStatus === 'UNCATEGORIZABLE' ||
      rawStatus === 'DISCARD' ||
      rawStatus === 'UNCLASSIFIABLE' ||
      rawStatus === 'SKIP';

    if (isExplicitDiscard) {
      discardedItems.push({
        entry,
        reason: reason || 'Marked uncategorizable by AI',
        wasPreviouslyExcluded: isEntryExcluded(entry, excludedWordKeys, excludedEntryIds),
        matchSource,
      });
      continue;
    }

    const resolvedPaths = resolveFolderPathsPreview(
      rawPaths,
      cleanLang,
      existingFolders,
      subcategorizeParent
    );
    const overflowSubChildTags = extractOverflowSubChildTags(rawPaths, subcategorizeParent);
    const mergedTags: string[] = [];
    const seenTags = new Set<string>();
    for (const t of [...tags, ...overflowSubChildTags]) {
      const clean = normalizeVocabTag(t);
      const tk = clean.toLowerCase();
      if (clean && !seenTags.has(tk)) {
        seenTags.add(tk);
        mergedTags.push(clean);
      }
    }

    if (resolvedPaths.length === 0) {
      discardedItems.push({
        entry,
        reason: reason || 'No valid topic folder path supplied',
        wasPreviouslyExcluded: isEntryExcluded(entry, excludedWordKeys, excludedEntryIds),
        matchSource,
      });
    } else {
      categorizedItems.push({
        entry,
        resolvedPaths,
        categoryLabel,
        domain,
        tags: mergedTags,
        reason,
        moveFromParent: Boolean(subcategorizeParent),
        matchSource,
      });
    }
  }

  const missingBatchEntries = batchEntries.filter((e) => !claimedEntryIds.has(e.id));
  if (missingBatchEntries.length > 0 && !wasTruncatedSalvage) {
    warnings.push(
      `${missingBatchEntries.length} batch word(s) were omitted by the AI and will remain queued.`
    );
  }

  return {
    categorizedItems,
    discardedItems,
    unmatchedItems,
    missingBatchEntries,
    wasTruncatedSalvage,
    totalRawObjectsParsed: rawObjects.length,
    warnings,
  };
}
