import type {
  VocabularyCategorizationExclusion,
  VocabularyDeck,
  VocabularyEntry,
  VocabularyEntryFolderLink,
  VocabularyFolder,
  VocabularyGlossaryDetails,
} from '../types/phase4';
import { normalizeWordKey } from './vocabularyEngine';
import {
  addVocabTags,
  AI_RECOMMENDED_MAX_DEPTH,
  buildCanonicalFolderPathKey,
  canonicalExclusionKey,
  canonicalizeFolderSegmentKey,
  extractVocabTags,
  MAX_VOCAB_FOLDER_DEPTH,
  mergeGlossaryDetails,
  MIN_SUBFOLDER_WORDS_THRESHOLD,
  normalizeVocabTag,
  parseAllFolderPathSegments,
  parseFolderPathSegments,
} from './vocabularyFolderUtils';
import {
  collectFolderSubtreeIds,
  compileVocabularyFolderTree,
  ensureFolderPath,
  type VocabularyFolderNodeSummary,
} from './vocabularyFolderTree';

export interface CategorizationQueueStats {
  language: string;
  totalUniqueWords: number;
  categorizedWords: number;
  excludedWords: number;
  remainingEligibleWords: number;
}

export interface CategorizationBatchResult {
  language: string;
  stats: CategorizationQueueStats;
  batchEntries: VocabularyEntry[];
  skippedExcludedCount: number;
  approvedRecheckUsedIds: Set<string>;
}

export interface SubcategorizationBatchResult {
  language: string;
  parentNode: VocabularyFolderNodeSummary;
  existingChildFolders: VocabularyFolderNodeSummary[];
  batchEntries: VocabularyEntry[];
  totalCandidateWords: number;
  autoExpandedSubtree: boolean;
}

export interface ResolvedFolderPathPreview {
  displayPath: string;
  canonicalPath: string;
  existingLeafFolderId: string | null;
  willCreateNew: boolean;
}

export interface CategorizedAssignmentPreview {
  entry: VocabularyEntry;
  resolvedPaths: ResolvedFolderPathPreview[];
  categoryLabel: string;
  domain: string;
  tags: string[];
  reason: string;
  moveFromParent: boolean;
  matchSource: string;
}

export interface UncategorizableDecisionPreview {
  entry: VocabularyEntry;
  reason: string;
  wasPreviouslyExcluded: boolean;
  matchSource: string;
}

export interface UnmatchedCategorizationItem {
  rawWord: string;
  rawEntryId: string;
  rawStatus: string;
  note: string;
}

export interface CategorizationParsePreview {
  categorizedItems: CategorizedAssignmentPreview[];
  discardedItems: UncategorizableDecisionPreview[];
  unmatchedItems: UnmatchedCategorizationItem[];
  missingBatchEntries: VocabularyEntry[];
  wasTruncatedSalvage: boolean;
  totalRawObjectsParsed: number;
  warnings: string[];
}

export interface CategorizationApplyOutcome {
  updatedDecks: VocabularyDeck[];
  updatedFolders: VocabularyFolder[];
  updatedLinks: VocabularyEntryFolderLink[];
  updatedExclusions: VocabularyCategorizationExclusion[];
  categorizedWordsCount: number;
  foldersCreatedCount: number;
  discardedWordsCount: number;
  movedFromParentCount: number;
  tagsAttachedCount: number;
}

export interface MicroFolderConsolidationItem {
  folderId: string;
  folderName: string;
  breadcrumbDisplay: string;
  depth: number;
  wordCount: number;
  targetAncestorFolderId: string;
  targetAncestorDisplay: string;
  tagName: string;
}

export interface MicroFolderConsolidationPreview {
  language: string;
  minWordsThreshold: number;
  items: MicroFolderConsolidationItem[];
  totalFoldersToConsolidate: number;
  totalWordsToRetag: number;
}

export interface MicroFolderConsolidationOutcome {
  updatedDecks: VocabularyDeck[];
  updatedFolders: VocabularyFolder[];
  updatedLinks: VocabularyEntryFolderLink[];
  consolidatedFoldersCount: number;
  movedLinksCount: number;
  taggedEntriesCount: number;
}

export const DEFAULT_CATEGORIZATION_BATCH_SIZE = 25;
export const ALLOWED_CATEGORIZATION_BATCH_SIZES = [20, 30, 40] as const;
const MAX_FULL_CONTEXT_FOLDERS = 100;

export const CANONICAL_TOPIC_ROOTS = [
  'People & Relationships',
  'Communication & Language',
  'Mind & Emotion',
  'Work, Career & Economy',
  'Society, Law & Politics',
  'Arts, Culture & Media',
  'Science & Technology',
  'Nature & Environment',
  'Home & Daily Life',
  'Food & Drink',
  'Health & Body',
  'Travel & Places',
  'Time, Change & Process',
  'Abstract Concepts & Qualities',
] as const;

const JUNK_FOLDER_NAMES = new Set([
  'misc',
  'miscellaneous',
  'other',
  'others',
  'uncategorized',
  'uncategorizable',
  'unknown',
  'none',
  'n/a',
  'na',
  'general',
]);

const LEVEL_SORT_RANK: Record<string, number> = {
  A1: 1,
  A2: 2,
  B1: 3,
  B2: 4,
  C1: 5,
  C2: 6,
  MIXED: 7,
  CUSTOM: 8,
};

function cleanLanguage(lang: string): string {
  return (lang || '').trim() || 'English';
}

export function canonicalSpellingMatchKey(raw: string): string {
  const base = normalizeWordKey(raw);
  if (!base) return '';
  return /[a-z]/.test(base) ? base.replace(/[-\s']+/g, '') : base;
}

function collectUniqueEntriesForLanguage(
  language: string,
  decks: VocabularyDeck[],
  preferredLinkedIds: Set<string> = new Set()
): VocabularyEntry[] {
  const cleanLang = cleanLanguage(language);
  const langDecks = decks
    .filter((d) => cleanLanguage(d.language).toLowerCase() === cleanLang.toLowerCase())
    .slice()
    .sort((a, b) => {
      const ra = LEVEL_SORT_RANK[a.levelCode] ?? 4;
      const rb = LEVEL_SORT_RANK[b.levelCode] ?? 4;
      if (ra !== rb) return ra - rb;
      const uCmp = (b.updatedAt || 0) - (a.updatedAt || 0);
      if (uCmp !== 0) return uCmp;
      return a.title.toLowerCase().localeCompare(b.title.toLowerCase());
    });

  const byKey = new Map<string, VocabularyEntry>();
  for (const deck of langDecks) {
    for (const entry of deck.entries) {
      const key = normalizeWordKey(entry.word) || entry.id;
      const existing = byKey.get(key);
      if (!existing) {
        byKey.set(key, entry);
      } else {
        const existingLinked =
          preferredLinkedIds.has(existing.id) || (existing.folderIds?.length ?? 0) > 0;
        const incomingLinked =
          preferredLinkedIds.has(entry.id) || (entry.folderIds?.length ?? 0) > 0;
        if (!existingLinked && incomingLinked) {
          byKey.set(key, entry);
        }
      }
    }
  }

  return Array.from(byKey.values()).sort((a, b) => {
    const wCmp = a.word.trim().toLowerCase().localeCompare(b.word.trim().toLowerCase());
    if (wCmp !== 0) return wCmp;
    const pCmp = a.partOfSpeech
      .trim()
      .toLowerCase()
      .localeCompare(b.partOfSpeech.trim().toLowerCase());
    if (pCmp !== 0) return pCmp;
    return (a.createdAt || 0) - (b.createdAt || 0);
  });
}

function buildExclusionSetsForLanguage(
  language: string,
  exclusions: VocabularyCategorizationExclusion[]
): { excludedWordKeys: Set<string>; excludedEntryIds: Set<string> } {
  const cleanLang = cleanLanguage(language).toLowerCase();
  const excludedWordKeys = new Set<string>();
  const excludedEntryIds = new Set<string>();
  for (const ex of exclusions) {
    if (cleanLanguage(ex.language).toLowerCase() === cleanLang) {
      const wk = String(ex.wordKey || '').trim().toLowerCase();
      if (wk) excludedWordKeys.add(wk);
      const eid = String(ex.entryId || '').trim();
      if (eid) excludedEntryIds.add(eid);
    }
  }
  return { excludedWordKeys, excludedEntryIds };
}

export function isEntryExcluded(
  entry: VocabularyEntry,
  excludedWordKeys: Set<string>,
  excludedEntryIds: Set<string>
): boolean {
  if (excludedEntryIds.has(entry.id)) return true;
  const wk = normalizeWordKey(entry.word);
  return Boolean(wk && excludedWordKeys.has(wk));
}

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

export const VocabularyCategorizationEngine = {
  computeQueueStats(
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
  },

  buildCategorizationBatch(
    language: string,
    decks: VocabularyDeck[],
    folders: VocabularyFolder[],
    links: VocabularyEntryFolderLink[],
    exclusions: VocabularyCategorizationExclusion[],
    batchSize: number = DEFAULT_CATEGORIZATION_BATCH_SIZE,
    recheckApprovedEntryIds: Set<string> = new Set()
  ): CategorizationBatchResult {
    const cleanLang = cleanLanguage(language);
    const stats = this.computeQueueStats(cleanLang, decks, folders, links, exclusions);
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
  },

  buildSubcategorizationBatch(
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
  },

  formatExistingFolderTreeContext(allNodesOrdered: VocabularyFolderNodeSummary[]): string {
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
  },

  buildCategorizationPrompt(
    language: string,
    batchEntries: VocabularyEntry[],
    existingFoldersTree: VocabularyFolderNodeSummary[]
  ): string {
    const cleanLang = cleanLanguage(language);
    const folderContext = this.formatExistingFolderTreeContext(existingFoldersTree);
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
  },

  buildSubcategorizationPrompt(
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
  },

  resolveFolderPathsPreview(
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
  },

  extractOverflowSubChildTags(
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
  },

  parseCategorizationResponse(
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

      const resolvedPaths = this.resolveFolderPathsPreview(
        rawPaths,
        cleanLang,
        existingFolders,
        subcategorizeParent
      );
      const overflowSubChildTags = this.extractOverflowSubChildTags(rawPaths, subcategorizeParent);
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
  },

  applyCategorizationPlan(params: {
    language: string;
    decks: VocabularyDeck[];
    folders: VocabularyFolder[];
    links: VocabularyEntryFolderLink[];
    exclusions: VocabularyCategorizationExclusion[];
    acceptedAssignments: CategorizedAssignmentPreview[];
    acceptedDiscards: UncategorizableDecisionPreview[];
    subcategorizeParentFolderId?: string | null;
    recheckApprovedEntryIds?: Set<string>;
    nowMillis?: number;
  }): CategorizationApplyOutcome {
    const {
      language,
      decks,
      folders,
      links,
      exclusions,
      acceptedAssignments,
      acceptedDiscards,
      subcategorizeParentFolderId = null,
      recheckApprovedEntryIds = new Set<string>(),
      nowMillis = Date.now(),
    } = params;

    const cleanLang = cleanLanguage(language);
    let workingFolders = folders.slice();
    const initialFolderCount = folders.length;
    let workingLinks = links.slice();
    const linkKeys = new Set(workingLinks.map((l) => `${l.entryId}|${l.folderId}`));

    const entryTargetFolderIds = new Map<string, string[]>();
    const entryGlossaryPatch = new Map<string, VocabularyGlossaryDetails>();
    const moveFromParentByEntry = new Map<string, boolean>();
    let tagsAttachedCount = 0;

    for (const assignment of acceptedAssignments) {
      const eId = assignment.entry.id;
      const targetIds: string[] = [];
      for (const pathPreview of assignment.resolvedPaths) {
        const ensured = ensureFolderPath(
          cleanLang,
          pathPreview.displayPath,
          workingFolders,
          '',
          nowMillis
        );
        if (ensured) {
          workingFolders = ensured.folders;
          targetIds.push(ensured.targetFolder.id);
        }
      }
      if (targetIds.length > 0) {
        const existing = entryTargetFolderIds.get(eId) || [];
        existing.push(...targetIds);
        entryTargetFolderIds.set(eId, existing);
        const cleanTags = (assignment.tags || [])
          .map((t) => normalizeVocabTag(t))
          .filter(Boolean);
        if (assignment.categoryLabel.trim() || assignment.domain.trim() || cleanTags.length > 0) {
          const nextPatch = addVocabTags(
            {
              ...(assignment.categoryLabel.trim()
                ? { categoryLabel: assignment.categoryLabel.trim() }
                : {}),
              ...(assignment.domain.trim() ? { domain: assignment.domain.trim() } : {}),
            },
            cleanTags
          );
          if (nextPatch) {
            const prevPatch = entryGlossaryPatch.get(eId);
            const merged = prevPatch ? mergeGlossaryDetails(prevPatch, nextPatch) : nextPatch;
            if (merged) entryGlossaryPatch.set(eId, merged);
          }
        }
        if (subcategorizeParentFolderId && assignment.moveFromParent) {
          moveFromParentByEntry.set(eId, true);
        }
      }
    }

    const updatedSubtreeIds = subcategorizeParentFolderId
      ? collectFolderSubtreeIds(subcategorizeParentFolderId, workingFolders)
      : new Set<string>();

    let movedFromParentCount = 0;
    for (const [eId, rawTargetIds] of entryTargetFolderIds.entries()) {
      const distinctTargets = Array.from(new Set(rawTargetIds));
      const hasPrimaryAlready = workingLinks.some((l) => l.entryId === eId && l.isPrimary);
      distinctTargets.forEach((fId, idx) => {
        const pairKey = `${eId}|${fId}`;
        if (!linkKeys.has(pairKey)) {
          linkKeys.add(pairKey);
          workingLinks.push({
            entryId: eId,
            folderId: fId,
            isPrimary: !hasPrimaryAlready && idx === 0,
            assignedAt: nowMillis,
          });
        }
      });

      if (subcategorizeParentFolderId && moveFromParentByEntry.get(eId)) {
        const hasStrictDescendant = distinctTargets.some(
          (tid) => tid !== subcategorizeParentFolderId && updatedSubtreeIds.has(tid)
        );
        if (hasStrictDescendant) {
          const beforeLen = workingLinks.length;
          workingLinks = workingLinks.filter(
            (l) => !(l.entryId === eId && l.folderId === subcategorizeParentFolderId)
          );
          if (workingLinks.length < beforeLen) {
            linkKeys.delete(`${eId}|${subcategorizeParentFolderId}`);
            movedFromParentCount++;
          }
        }
      }
    }

    const folderIdsByEntry = new Map<string, string[]>();
    for (const link of workingLinks) {
      const list = folderIdsByEntry.get(link.entryId) || [];
      if (!list.includes(link.folderId)) {
        list.push(link.folderId);
        folderIdsByEntry.set(link.entryId, list);
      }
    }

    const touchedEntryIds = new Set(entryTargetFolderIds.keys());
    const updatedDecks =
      touchedEntryIds.size === 0
        ? decks
        : decks.map((deck) => {
            let deckChanged = false;
            const nextEntries = deck.entries.map((entry) => {
              if (!touchedEntryIds.has(entry.id)) return entry;
              deckChanged = true;
              const nextFolderIds = folderIdsByEntry.get(entry.id) || [];
              const patch = entryGlossaryPatch.get(entry.id);
              const nextGlossary = patch
                ? mergeGlossaryDetails(patch, entry.glossaryDetails)
                : entry.glossaryDetails;
              if (patch && nextGlossary) {
                const beforeTags = new Set(extractVocabTags(entry.glossaryDetails).map((t) => t.toLowerCase()));
                const addedTagsCount = extractVocabTags(nextGlossary).filter((t) => !beforeTags.has(t.toLowerCase())).length;
                tagsAttachedCount += addedTagsCount;
              }
              return {
                ...entry,
                folderIds: nextFolderIds,
                ...(nextGlossary ? { glossaryDetails: nextGlossary } : {}),
                updatedAt: nowMillis,
              };
            });
            return deckChanged ? { ...deck, entries: nextEntries, updatedAt: nowMillis } : deck;
          });

    const categorizedCanonicalKeys = new Set(
      acceptedAssignments
        .filter((a) => (entryTargetFolderIds.get(a.entry.id)?.length || 0) > 0)
        .map((a) =>
          canonicalExclusionKey(
            cleanLang,
            normalizeWordKey(a.entry.word) || a.entry.id,
            a.entry.id
          )
        )
    );

    const exclusionMap = new Map<string, VocabularyCategorizationExclusion>();
    for (const ex of exclusions) {
      const cKey = canonicalExclusionKey(ex.language, ex.wordKey, ex.entryId);
      if (!categorizedCanonicalKeys.has(cKey) && !touchedEntryIds.has(ex.entryId)) {
        exclusionMap.set(cKey, ex);
      }
    }

    for (const discard of acceptedDiscards) {
      const e = discard.entry;
      const wk = normalizeWordKey(e.word) || e.id;
      const cKey = canonicalExclusionKey(cleanLang, wk, e.id);
      const prev = exclusionMap.get(cKey);
      const wasRechecked = recheckApprovedEntryIds.has(e.id) || Boolean(prev);
      if (!prev) {
        exclusionMap.set(cKey, {
          id: `vce-${nowMillis.toString(36)}-${Math.random().toString(36).slice(2, 7)}`,
          entryId: e.id,
          language: cleanLang,
          wordKey: wk,
          word: e.word.trim(),
          ...(discard.reason.trim() ? { reason: discard.reason.trim() } : {}),
          discardedAt: nowMillis,
          recheckCount: 0,
        });
      } else {
        exclusionMap.set(cKey, {
          ...prev,
          entryId: e.id,
          word: e.word.trim() || prev.word,
          ...(discard.reason.trim()
            ? { reason: discard.reason.trim() }
            : prev.reason
              ? { reason: prev.reason }
              : {}),
          discardedAt: nowMillis,
          recheckCount: wasRechecked ? prev.recheckCount + 1 : prev.recheckCount,
        });
      }
    }

    const updatedExclusions = Array.from(exclusionMap.values()).sort(
      (a, b) => b.discardedAt - a.discardedAt
    );

    return {
      updatedDecks,
      updatedFolders: workingFolders,
      updatedLinks: workingLinks,
      updatedExclusions,
      categorizedWordsCount: entryTargetFolderIds.size,
      foldersCreatedCount: Math.max(0, workingFolders.length - initialFolderCount),
      discardedWordsCount: acceptedDiscards.length,
      movedFromParentCount,
      tagsAttachedCount,
    };
  },

  previewMicroFolderConsolidation(
    language: string,
    decks: VocabularyDeck[],
    folders: VocabularyFolder[],
    links: VocabularyEntryFolderLink[],
    minWords: number = MIN_SUBFOLDER_WORDS_THRESHOLD
  ): MicroFolderConsolidationPreview {
    const cleanLang = cleanLanguage(language);
    const threshold = Math.max(1, minWords);
    const tree = compileVocabularyFolderTree(cleanLang, decks, folders, links, {});
    const candidateSet = new Set(
      tree.allNodesOrdered
        .filter((n) => n.depth >= 1 && n.cumulativeUniqueWords < threshold)
        .map((n) => n.folder.id)
    );

    const items: MicroFolderConsolidationItem[] = [];
    const affectedEntryIds = new Set<string>();

    for (const node of tree.allNodesOrdered) {
      if (!candidateSet.has(node.folder.id)) continue;
      let cursorId: string | null = node.folder.parentId;
      let targetNode: VocabularyFolderNodeSummary | null = null;
      const visited = new Set<string>([node.folder.id]);
      while (cursorId && !visited.has(cursorId)) {
        visited.add(cursorId);
        const ancestor = tree.nodeById.get(cursorId);
        if (!ancestor) break;
        if (ancestor.depth === 0 || !candidateSet.has(ancestor.folder.id)) {
          targetNode = ancestor;
          break;
        }
        cursorId = ancestor.folder.parentId;
      }
      if (!targetNode) continue;
      const tagName = normalizeVocabTag(node.folder.name);
      for (const eid of node.cumulativeEntryIds) affectedEntryIds.add(eid);
      items.push({
        folderId: node.folder.id,
        folderName: node.folder.name,
        breadcrumbDisplay: node.breadcrumbDisplay,
        depth: node.depth,
        wordCount: node.cumulativeUniqueWords,
        targetAncestorFolderId: targetNode.folder.id,
        targetAncestorDisplay: targetNode.breadcrumbDisplay,
        tagName,
      });
    }

    return {
      language: cleanLang,
      minWordsThreshold: threshold,
      items,
      totalFoldersToConsolidate: items.length,
      totalWordsToRetag: affectedEntryIds.size,
    };
  },

  consolidateMicroFoldersToTags(params: {
    language: string;
    decks: VocabularyDeck[];
    folders: VocabularyFolder[];
    links: VocabularyEntryFolderLink[];
    minWords?: number;
    nowMillis?: number;
  }): MicroFolderConsolidationOutcome {
    const {
      language,
      decks,
      folders,
      links,
      minWords = MIN_SUBFOLDER_WORDS_THRESHOLD,
      nowMillis = Date.now(),
    } = params;
    const cleanLang = cleanLanguage(language);
    const preview = this.previewMicroFolderConsolidation(
      cleanLang,
      decks,
      folders,
      links,
      minWords
    );
    if (preview.items.length === 0) {
      return {
        updatedDecks: decks,
        updatedFolders: folders,
        updatedLinks: links,
        consolidatedFoldersCount: 0,
        movedLinksCount: 0,
        taggedEntriesCount: 0,
      };
    }

    const itemByFolderId = new Map(preview.items.map((it) => [it.folderId, it]));
    const consolidatedFolderIds = new Set(itemByFolderId.keys());

    const tagsToAttachByEntry = new Map<string, string[]>();
    const targetsByEntry = new Map<string, Set<string>>();
    const keptLinks: VocabularyEntryFolderLink[] = [];
    const existingPairKeys = new Set<string>();
    const primaryExistingEntries = new Set<string>();
    const inheritedNotesByEntryTarget = new Map<string, string>();
    let movedLinksCount = 0;

    for (const link of links) {
      const item = itemByFolderId.get(link.folderId);
      if (!item) {
        const pairKey = `${link.entryId}|${link.folderId}`;
        if (!existingPairKeys.has(pairKey)) {
          existingPairKeys.add(pairKey);
          keptLinks.push(link);
          if (link.isPrimary) primaryExistingEntries.add(link.entryId);
        }
      } else {
        movedLinksCount++;
        const tSet = targetsByEntry.get(link.entryId) || new Set<string>();
        tSet.add(item.targetAncestorFolderId);
        targetsByEntry.set(link.entryId, tSet);
        if (item.tagName) {
          const tList = tagsToAttachByEntry.get(link.entryId) || [];
          tList.push(item.tagName);
          tagsToAttachByEntry.set(link.entryId, tList);
        }
        if (link.folderNote) {
          const noteKey = `${link.entryId}|${item.targetAncestorFolderId}`;
          if (!inheritedNotesByEntryTarget.has(noteKey)) {
            inheritedNotesByEntryTarget.set(noteKey, link.folderNote);
          }
        }
      }
    }

    for (const deck of decks) {
      if (cleanLanguage(deck.language).toLowerCase() !== cleanLang.toLowerCase()) continue;
      for (const entry of deck.entries) {
        for (const fId of entry.folderIds || []) {
          const item = itemByFolderId.get(fId);
          if (item) {
            const tSet = targetsByEntry.get(entry.id) || new Set<string>();
            tSet.add(item.targetAncestorFolderId);
            targetsByEntry.set(entry.id, tSet);
            if (item.tagName) {
              const tList = tagsToAttachByEntry.get(entry.id) || [];
              tList.push(item.tagName);
              tagsToAttachByEntry.set(entry.id, tList);
            }
          }
        }
      }
    }

    for (const [eId, targetFolderIds] of targetsByEntry.entries()) {
      let hasPrimary = primaryExistingEntries.has(eId);
      for (const targetId of targetFolderIds) {
        const pairKey = `${eId}|${targetId}`;
        if (!existingPairKeys.has(pairKey)) {
          existingPairKeys.add(pairKey);
          const inheritedNote = inheritedNotesByEntryTarget.get(pairKey) || '';
          keptLinks.push({
            entryId: eId,
            folderId: targetId,
            isPrimary: !hasPrimary,
            ...(inheritedNote ? { folderNote: inheritedNote } : {}),
            assignedAt: nowMillis,
          });
          if (!hasPrimary) hasPrimary = true;
        }
      }
    }

    const folderIdsByEntry = new Map<string, string[]>();
    for (const link of keptLinks) {
      const list = folderIdsByEntry.get(link.entryId) || [];
      if (!list.includes(link.folderId)) {
        list.push(link.folderId);
        folderIdsByEntry.set(link.entryId, list);
      }
    }

    const touchedEntryIds = new Set<string>([
      ...targetsByEntry.keys(),
      ...tagsToAttachByEntry.keys(),
    ]);
    let taggedEntriesCount = 0;

    const updatedDecks =
      touchedEntryIds.size === 0
        ? decks
        : decks.map((deck) => {
            if (cleanLanguage(deck.language).toLowerCase() !== cleanLang.toLowerCase()) return deck;
            let deckChanged = false;
            const nextEntries = deck.entries.map((entry) => {
              const tagsToAdd = tagsToAttachByEntry.get(entry.id) || [];
              const hadRemovedFolderId = (entry.folderIds || []).some((fid) =>
                consolidatedFolderIds.has(fid)
              );
              if (!touchedEntryIds.has(entry.id) && !hadRemovedFolderId) return entry;
              deckChanged = true;
              const nextFolderIds = Array.from(
                new Set(
                  folderIdsByEntry.get(entry.id) ||
                    (entry.folderIds || []).filter((fid) => !consolidatedFolderIds.has(fid))
                )
              );
              let nextGlossary = entry.glossaryDetails;
              if (tagsToAdd.length > 0) {
                taggedEntriesCount++;
                nextGlossary = addVocabTags(entry.glossaryDetails, tagsToAdd);
              }
              return {
                ...entry,
                folderIds: nextFolderIds,
                ...(nextGlossary ? { glossaryDetails: nextGlossary } : {}),
                updatedAt: nowMillis,
              };
            });
            return deckChanged ? { ...deck, entries: nextEntries, updatedAt: nowMillis } : deck;
          });

    const updatedFolders = folders.filter((f) => !consolidatedFolderIds.has(f.id));

    return {
      updatedDecks,
      updatedFolders,
      updatedLinks: keptLinks,
      consolidatedFoldersCount: consolidatedFolderIds.size,
      movedLinksCount,
      taggedEntriesCount,
    };
  },

  /**
   * Flattens any "child of child" vocabulary folders (depth >= MAX_VOCAB_FOLDER_DEPTH) across all languages
   * into their depth == (MAX_VOCAB_FOLDER_DEPTH - 1) ancestor folder, converting every dropped sub-child
   * folder name into searchable #tags on affected entries while leaving A1–C2 decks & SM-2 SRS intact.
   */
  migrateSubChildFoldersToTags(params: {
    decks: VocabularyDeck[];
    folders: VocabularyFolder[];
    links: VocabularyEntryFolderLink[];
    maxDepth?: number;
    nowMillis?: number;
  }): MicroFolderConsolidationOutcome {
    const {
      decks,
      folders,
      links,
      maxDepth = MAX_VOCAB_FOLDER_DEPTH,
      nowMillis = Date.now(),
    } = params;
    if (folders.length === 0) {
      return {
        updatedDecks: decks,
        updatedFolders: folders,
        updatedLinks: links,
        consolidatedFoldersCount: 0,
        movedLinksCount: 0,
        taggedEntriesCount: 0,
      };
    }

    const cappedMaxDepth = Math.max(1, maxDepth);
    const foldersByLang = new Map<string, VocabularyFolder[]>();
    for (const f of folders) {
      const langKey = cleanLanguage(f.language).toLowerCase();
      const arr = foldersByLang.get(langKey) || [];
      arr.push(f);
      foldersByLang.set(langKey, arr);
    }

    const targetAncestorByRemovedId = new Map<string, string>();
    const tagsToAttachByRemovedId = new Map<string, string[]>();

    for (const langFolders of foldersByLang.values()) {
      const byId = new Map(langFolders.map((f) => [f.id, f]));
      for (const folder of langFolders) {
        const chain: VocabularyFolder[] = [];
        const visited = new Set<string>();
        let cur: VocabularyFolder | undefined = folder;
        while (cur && !visited.has(cur.id)) {
          visited.add(cur.id);
          chain.unshift(cur);
          cur = cur.parentId ? byId.get(cur.parentId) : undefined;
        }
        if (chain.length > cappedMaxDepth) {
          const ancestor = chain[cappedMaxDepth - 1];
          const seenTagKeys = new Set<string>();
          const droppedTags: string[] = [];
          for (const dropped of chain.slice(cappedMaxDepth)) {
            const clean = normalizeVocabTag(dropped.name);
            const tk = clean.toLowerCase();
            if (clean && !seenTagKeys.has(tk)) {
              seenTagKeys.add(tk);
              droppedTags.push(clean);
            }
          }
          targetAncestorByRemovedId.set(folder.id, ancestor.id);
          tagsToAttachByRemovedId.set(folder.id, droppedTags);
        }
      }
    }

    if (targetAncestorByRemovedId.size === 0) {
      return {
        updatedDecks: decks,
        updatedFolders: folders,
        updatedLinks: links,
        consolidatedFoldersCount: 0,
        movedLinksCount: 0,
        taggedEntriesCount: 0,
      };
    }

    const removedFolderIds = new Set(targetAncestorByRemovedId.keys());
    const tagsToAttachByEntry = new Map<string, string[]>();
    const targetsByEntry = new Map<string, Set<string>>();
    const keptLinks: VocabularyEntryFolderLink[] = [];
    const existingPairKeys = new Set<string>();
    const primaryExistingEntries = new Set<string>();
    const inheritedNotesByEntryTarget = new Map<string, string>();
    let movedLinksCount = 0;

    for (const link of links) {
      const targetId = targetAncestorByRemovedId.get(link.folderId);
      if (!targetId) {
        const pairKey = `${link.entryId}|${link.folderId}`;
        if (!existingPairKeys.has(pairKey)) {
          existingPairKeys.add(pairKey);
          keptLinks.push(link);
          if (link.isPrimary) primaryExistingEntries.add(link.entryId);
        }
      } else {
        movedLinksCount++;
        const tSet = targetsByEntry.get(link.entryId) || new Set<string>();
        tSet.add(targetId);
        targetsByEntry.set(link.entryId, tSet);
        const extraTags = tagsToAttachByRemovedId.get(link.folderId) || [];
        if (extraTags.length > 0) {
          const tList = tagsToAttachByEntry.get(link.entryId) || [];
          tList.push(...extraTags);
          tagsToAttachByEntry.set(link.entryId, tList);
        }
        if (link.folderNote) {
          const noteKey = `${link.entryId}|${targetId}`;
          if (!inheritedNotesByEntryTarget.has(noteKey)) {
            inheritedNotesByEntryTarget.set(noteKey, link.folderNote);
          }
        }
      }
    }

    for (const deck of decks) {
      for (const entry of deck.entries) {
        for (const fId of entry.folderIds || []) {
          const targetId = targetAncestorByRemovedId.get(fId);
          if (targetId) {
            const tSet = targetsByEntry.get(entry.id) || new Set<string>();
            tSet.add(targetId);
            targetsByEntry.set(entry.id, tSet);
            const extraTags = tagsToAttachByRemovedId.get(fId) || [];
            if (extraTags.length > 0) {
              const tList = tagsToAttachByEntry.get(entry.id) || [];
              tList.push(...extraTags);
              tagsToAttachByEntry.set(entry.id, tList);
            }
          }
        }
      }
    }

    for (const [eId, targetFolderIds] of targetsByEntry.entries()) {
      let hasPrimary = primaryExistingEntries.has(eId);
      for (const targetId of targetFolderIds) {
        const pairKey = `${eId}|${targetId}`;
        if (!existingPairKeys.has(pairKey)) {
          existingPairKeys.add(pairKey);
          const inheritedNote = inheritedNotesByEntryTarget.get(pairKey) || '';
          keptLinks.push({
            entryId: eId,
            folderId: targetId,
            isPrimary: !hasPrimary,
            ...(inheritedNote ? { folderNote: inheritedNote } : {}),
            assignedAt: nowMillis,
          });
          if (!hasPrimary) hasPrimary = true;
        }
      }
    }

    const folderIdsByEntry = new Map<string, string[]>();
    for (const link of keptLinks) {
      const list = folderIdsByEntry.get(link.entryId) || [];
      if (!list.includes(link.folderId)) {
        list.push(link.folderId);
        folderIdsByEntry.set(link.entryId, list);
      }
    }

    const touchedEntryIds = new Set<string>([
      ...targetsByEntry.keys(),
      ...tagsToAttachByEntry.keys(),
    ]);
    let taggedEntriesCount = 0;

    const updatedDecks =
      touchedEntryIds.size === 0
        ? decks
        : decks.map((deck) => {
            let deckChanged = false;
            const nextEntries = deck.entries.map((entry) => {
              const tagsToAdd = tagsToAttachByEntry.get(entry.id) || [];
              const hadRemovedFolderId = (entry.folderIds || []).some((fid) =>
                removedFolderIds.has(fid)
              );
              if (!touchedEntryIds.has(entry.id) && !hadRemovedFolderId) return entry;
              deckChanged = true;
              const nextFolderIds = Array.from(
                new Set(
                  folderIdsByEntry.get(entry.id) ||
                    (entry.folderIds || []).filter((fid) => !removedFolderIds.has(fid))
                )
              );
              let nextGlossary = entry.glossaryDetails;
              if (tagsToAdd.length > 0) {
                taggedEntriesCount++;
                nextGlossary = addVocabTags(entry.glossaryDetails, tagsToAdd);
              }
              return {
                ...entry,
                folderIds: nextFolderIds,
                ...(nextGlossary ? { glossaryDetails: nextGlossary } : {}),
                updatedAt: nowMillis,
              };
            });
            return deckChanged ? { ...deck, entries: nextEntries, updatedAt: nowMillis } : deck;
          });

    const updatedFolders = folders.filter((f) => !removedFolderIds.has(f.id));

    return {
      updatedDecks,
      updatedFolders,
      updatedLinks: keptLinks,
      consolidatedFoldersCount: removedFolderIds.size,
      movedLinksCount,
      taggedEntriesCount,
    };
  },
};
