import type {
  VocabularyCategorizationExclusion,
  VocabularyDeck,
  VocabularyEntry,
  VocabularyEntryFolderLink,
  VocabularyFolder,
} from '../types/phase4';
import { normalizeWordKey } from './vocabularyKeyUtils';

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
  parentNode: import('./vocabularyFolderTree').VocabularyFolderNodeSummary;
  existingChildFolders: import('./vocabularyFolderTree').VocabularyFolderNodeSummary[];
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
export const MAX_FULL_CONTEXT_FOLDERS = 100;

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

export const JUNK_FOLDER_NAMES = new Set([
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

export const LEVEL_SORT_RANK: Record<string, number> = {
  A1: 1,
  A2: 2,
  B1: 3,
  B2: 4,
  C1: 5,
  C2: 6,
  MIXED: 7,
  CUSTOM: 8,
};

export function cleanLanguage(lang: string): string {
  return (lang || '').trim() || 'English';
}

export function canonicalSpellingMatchKey(raw: string): string {
  const base = normalizeWordKey(raw);
  if (!base) return '';
  return /[a-z]/.test(base) ? base.replace(/[-\s']+/g, '') : base;
}

export function collectUniqueEntriesForLanguage(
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

export function buildExclusionSetsForLanguage(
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
