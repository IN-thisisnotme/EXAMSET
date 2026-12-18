import type {
  FlashcardSrsState,
  FlashcardSrsStatus,
  VocabularyDeck,
  VocabularyEntry,
  VocabularyEntryFolderLink,
  VocabularyFolder,
} from '../types/phase4';
import { SpacedRepetitionEngine } from './spacedRepetitionEngine';
import { normalizeWordKey } from './vocabularyKeyUtils';
import {
  buildCanonicalFolderPathKey,
  canonicalizeFolderSegmentKey,
  parseFolderPathSegments,
} from './vocabularyFolderUtils';

export interface VocabularyFolderNodeSummary {
  folder: VocabularyFolder;
  depth: number;
  breadcrumbNames: string[];
  breadcrumbDisplay: string;
  directEntryIds: Set<string>;
  cumulativeEntryIds: Set<string>;
  subFolderIds: string[];
  childCount: number;
  dueCount: number;
  masteredCount: number;
  directUniqueWords: number;
  cumulativeUniqueWords: number;
}

export interface CompiledVocabularyFolderTree {
  language: string;
  roots: VocabularyFolderNodeSummary[];
  allNodesOrdered: VocabularyFolderNodeSummary[];
  nodeById: Map<string, VocabularyFolderNodeSummary>;
  childrenByParentId: Map<string | null, VocabularyFolderNodeSummary[]>;
  entryFolderIdsByEntryId: Map<string, string[]>;
  folderNotesByEntryId: Map<string, Array<{ folderName: string; note: string }>>;
  unlinkedUniqueWords: number;
}

export interface CompiledCustomFolderDeckResult {
  language: string;
  virtualDeck: VocabularyDeck;
  sourceDeckIdByEntryId: Record<string, string>;
  sourceDeckTitleByEntryId: Record<string, string>;
  srsByEntryId: Record<string, FlashcardSrsState>;
  compiledLevelCount: number;
  compiledDeckCount: number;
}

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

export function compileVocabularyFolderTree(
  language: string,
  decks: VocabularyDeck[],
  folders: VocabularyFolder[],
  links: VocabularyEntryFolderLink[],
  srsByDeck: Record<string, Record<string, FlashcardSrsState>>,
  nowMillis: number = Date.now()
): CompiledVocabularyFolderTree {
  const cleanLang = cleanLanguage(language);
  const langDecks = decks.filter(
    (d) => cleanLanguage(d.language).toLowerCase() === cleanLang.toLowerCase()
  );

  const entryStatusById = new Map<string, FlashcardSrsStatus>();
  const validEntryIds = new Set<string>();
  for (const deck of langDecks) {
    const deckSrs = srsByDeck[deck.id] || {};
    for (const entry of deck.entries) {
      validEntryIds.add(entry.id);
      if (!entryStatusById.has(entry.id)) {
        entryStatusById.set(entry.id, SpacedRepetitionEngine.statusOf(deckSrs[entry.id], nowMillis));
      }
    }
  }

  const langFolders = folders
    .filter((f) => cleanLanguage(f.language).toLowerCase() === cleanLang.toLowerCase())
    .slice()
    .sort((a, b) => {
      const sa = a.sortOrder ?? 0;
      const sb = b.sortOrder ?? 0;
      if (sa !== sb) return sa - sb;
      const nameCmp = a.name.trim().toLowerCase().localeCompare(b.name.trim().toLowerCase());
      if (nameCmp !== 0) return nameCmp;
      return (a.createdAt || 0) - (b.createdAt || 0);
    });

  const rawFolderById = new Map<string, VocabularyFolder>();
  for (const f of langFolders) rawFolderById.set(f.id, f);

  // Break cyclic/orphan parentId safely
  const safeParentById = new Map<string, string | null>();
  for (const f of langFolders) {
    const parent =
      f.parentId && f.parentId !== f.id && rawFolderById.has(f.parentId) ? f.parentId : null;
    if (!parent) {
      safeParentById.set(f.id, null);
    } else {
      const visited = new Set<string>([f.id]);
      let cursor: string | null = parent;
      let hasCycle = false;
      while (cursor) {
        if (visited.has(cursor)) {
          hasCycle = true;
          break;
        }
        visited.add(cursor);
        const nextParent: string | null = rawFolderById.get(cursor)?.parentId || null;
        cursor = nextParent && rawFolderById.has(nextParent) ? nextParent : null;
      }
      safeParentById.set(f.id, hasCycle ? null : parent);
    }
  }

  const rawChildrenByParent = new Map<string | null, VocabularyFolder[]>();
  for (const f of langFolders) {
    const pId = safeParentById.get(f.id) ?? null;
    const list = rawChildrenByParent.get(pId) || [];
    list.push(f);
    rawChildrenByParent.set(pId, list);
  }

  const directEntryIdsByFolder = new Map<string, Set<string>>();
  const entryFolderIdsMap = new Map<string, string[]>();
  const folderNotesMap = new Map<string, Array<{ folderName: string; note: string }>>();

  for (const link of links) {
    if (validEntryIds.has(link.entryId) && rawFolderById.has(link.folderId)) {
      let set = directEntryIdsByFolder.get(link.folderId);
      if (!set) {
        set = new Set<string>();
        directEntryIdsByFolder.set(link.folderId, set);
      }
      set.add(link.entryId);

      const list = entryFolderIdsMap.get(link.entryId) || [];
      if (!list.includes(link.folderId)) {
        list.push(link.folderId);
        entryFolderIdsMap.set(link.entryId, list);
      }
      if (link.folderNote && link.folderNote.trim()) {
        const notes = folderNotesMap.get(link.entryId) || [];
        notes.push({
          folderName: rawFolderById.get(link.folderId)?.name || '',
          note: link.folderNote.trim(),
        });
        folderNotesMap.set(link.entryId, notes);
      }
    }
  }

  // Fallback for entries with inline folderIds not yet materialized in links
  for (const deck of langDecks) {
    for (const entry of deck.entries) {
      for (const fId of entry.folderIds || []) {
        if (rawFolderById.has(fId)) {
          let set = directEntryIdsByFolder.get(fId);
          if (!set) {
            set = new Set<string>();
            directEntryIdsByFolder.set(fId, set);
          }
          set.add(entry.id);
          const list = entryFolderIdsMap.get(entry.id) || [];
          if (!list.includes(fId)) {
            list.push(fId);
            entryFolderIdsMap.set(entry.id, list);
          }
        }
      }
    }
  }

  const nodeById = new Map<string, VocabularyFolderNodeSummary>();
  const allNodesOrdered: VocabularyFolderNodeSummary[] = [];

  const buildNode = (
    folder: VocabularyFolder,
    depth: number,
    ancestors: string[]
  ): VocabularyFolderNodeSummary => {
    const breadcrumbNames = [...ancestors, folder.name.trim()];
    const directEntryIds = new Set(directEntryIdsByFolder.get(folder.id) || []);
    const children = rawChildrenByParent.get(folder.id) || [];
    const childSummaries = children.map((child) => buildNode(child, depth + 1, breadcrumbNames));

    const cumulativeEntryIds = new Set<string>(directEntryIds);
    const subFolderIds: string[] = [];
    for (const cs of childSummaries) {
      for (const eid of cs.cumulativeEntryIds) cumulativeEntryIds.add(eid);
      subFolderIds.push(cs.folder.id, ...cs.subFolderIds);
    }

    let dueCount = 0;
    let masteredCount = 0;
    for (const eid of cumulativeEntryIds) {
      const status = entryStatusById.get(eid) || 'NEW';
      if (status === 'DUE' || status === 'NEW') dueCount++;
      else if (status === 'MASTERED') masteredCount++;
    }

    const summary: VocabularyFolderNodeSummary = {
      folder: { ...folder, parentId: safeParentById.get(folder.id) ?? null },
      depth,
      breadcrumbNames,
      breadcrumbDisplay: breadcrumbNames.join(' > '),
      directEntryIds,
      cumulativeEntryIds,
      subFolderIds,
      childCount: childSummaries.length,
      dueCount,
      masteredCount,
      directUniqueWords: directEntryIds.size,
      cumulativeUniqueWords: cumulativeEntryIds.size,
    };
    nodeById.set(folder.id, summary);
    return summary;
  };

  const roots = (rawChildrenByParent.get(null) || []).map((r) => buildNode(r, 0, []));
  const collectPreOrder = (node: VocabularyFolderNodeSummary) => {
    allNodesOrdered.push(node);
    for (const child of rawChildrenByParent.get(node.folder.id) || []) {
      const childSummary = nodeById.get(child.id);
      if (childSummary) collectPreOrder(childSummary);
    }
  };
  for (const r of roots) collectPreOrder(r);

  const childrenByParentId = new Map<string | null, VocabularyFolderNodeSummary[]>();
  childrenByParentId.set(null, roots);
  for (const node of allNodesOrdered) {
    childrenByParentId.set(
      node.folder.id,
      (rawChildrenByParent.get(node.folder.id) || [])
        .map((c) => nodeById.get(c.id))
        .filter((x): x is VocabularyFolderNodeSummary => Boolean(x))
    );
  }

  let unlinkedUniqueWords = 0;
  for (const eid of validEntryIds) {
    if (!entryFolderIdsMap.has(eid)) unlinkedUniqueWords++;
  }

  return {
    language: cleanLang,
    roots,
    allNodesOrdered,
    nodeById,
    childrenByParentId,
    entryFolderIdsByEntryId: entryFolderIdsMap,
    folderNotesByEntryId: folderNotesMap,
    unlinkedUniqueWords,
  };
}

export function compileCustomFolderVocabularyDeck(
  language: string,
  folderId: string,
  decks: VocabularyDeck[],
  folders: VocabularyFolder[],
  links: VocabularyEntryFolderLink[],
  srsByDeck: Record<string, Record<string, FlashcardSrsState>>,
  includeSubfolders: boolean = true
): CompiledCustomFolderDeckResult {
  const cleanLang = cleanLanguage(language);
  const tree = compileVocabularyFolderTree(cleanLang, decks, folders, links, srsByDeck);
  const node = tree.nodeById.get(folderId);
  const targetEntryIds = !node
    ? new Set<string>()
    : includeSubfolders
      ? node.cumulativeEntryIds
      : node.directEntryIds;

  const langDecks = decks
    .filter((d) => cleanLanguage(d.language).toLowerCase() === cleanLang.toLowerCase())
    .slice()
    .sort((a, b) => {
      const ra = LEVEL_SORT_RANK[a.levelCode] ?? 4;
      const rb = LEVEL_SORT_RANK[b.levelCode] ?? 4;
      if (ra !== rb) return ra - rb;
      return (b.updatedAt || 0) - (a.updatedAt || 0);
    });

  const dedupedByKey = new Map<string, { entry: VocabularyEntry; deck: VocabularyDeck }>();
  const srsByEntryId: Record<string, FlashcardSrsState> = {};
  const levelKeys = new Set<string>();
  const contributingDecks = new Set<string>();

  for (const deck of langDecks) {
    const deckSrs = srsByDeck[deck.id] || {};
    for (const entry of deck.entries) {
      if (!targetEntryIds.has(entry.id)) continue;
      const wk = normalizeWordKey(entry.word) || entry.id;
      const existing = dedupedByKey.get(wk);
      if (!existing) {
        dedupedByKey.set(wk, { entry, deck });
        if (deckSrs[entry.id]) srsByEntryId[entry.id] = deckSrs[entry.id];
        levelKeys.add(entry.levelCode);
        contributingDecks.add(deck.id);
      } else if (!srsByEntryId[existing.entry.id] && deckSrs[entry.id]) {
        srsByEntryId[existing.entry.id] = deckSrs[entry.id];
      }
    }
  }

  const sortedEntries = Array.from(dedupedByKey.values())
    .map((p) => p.entry)
    .sort((a, b) => {
      const cmp = a.word.trim().toLowerCase().localeCompare(b.word.trim().toLowerCase());
      if (cmp !== 0) return cmp;
      return a.partOfSpeech.trim().toLowerCase().localeCompare(b.partOfSpeech.trim().toLowerCase());
    });

  const sourceDeckIdByEntryId: Record<string, string> = {};
  const sourceDeckTitleByEntryId: Record<string, string> = {};
  for (const { entry, deck } of dedupedByKey.values()) {
    sourceDeckIdByEntryId[entry.id] = deck.id;
    sourceDeckTitleByEntryId[entry.id] = deck.title;
  }

  const displayTitle = node?.folder.name || 'Custom Folder';
  const breadcrumbSub = node?.breadcrumbDisplay || displayTitle;

  const virtualDeck: VocabularyDeck = {
    id: `__vocab_folder_${folderId}_${includeSubfolders ? 'tree' : 'direct'}`,
    title: displayTitle,
    language: cleanLang,
    languageVariant: langDecks.find((d) => Boolean(d.languageVariant))?.languageVariant || '',
    translationLanguage: '',
    levelCode: 'MIXED',
    customLevelLabel: '',
    domain:
      includeSubfolders && (node?.childCount || 0) > 0
        ? `${breadcrumbSub} (Cumulative • ${node?.childCount} Sub-folder(s))`
        : breadcrumbSub,
    entries: sortedEntries,
    createdAt: Date.now(),
    updatedAt: Date.now(),
  };

  return {
    language: cleanLang,
    virtualDeck,
    sourceDeckIdByEntryId,
    sourceDeckTitleByEntryId,
    srsByEntryId,
    compiledLevelCount: levelKeys.size,
    compiledDeckCount: contributingDecks.size,
  };
}

export function ensureFolderPath(
  language: string,
  rawPath: string,
  existingFolders: VocabularyFolder[],
  description: string = '',
  nowMillis: number = Date.now()
): { targetFolder: VocabularyFolder; folders: VocabularyFolder[] } | null {
  const cleanLang = cleanLanguage(language);
  const segments = parseFolderPathSegments(rawPath);
  if (segments.length === 0) return null;

  const mutable = existingFolders.slice();
  let currentParentId: string | null = null;
  const pathPrefix: string[] = [];
  let targetFolder: VocabularyFolder | null = null;

  segments.forEach((segName, idx) => {
    pathPrefix.push(segName);
    const canonicalPath = buildCanonicalFolderPathKey(pathPrefix);
    const existingIdx = mutable.findIndex(
      (f) =>
        cleanLanguage(f.language).toLowerCase() === cleanLang.toLowerCase() &&
        (f.canonicalPathKey.toLowerCase() === canonicalPath.toLowerCase() ||
          ((f.parentId || null) === currentParentId &&
            canonicalizeFolderSegmentKey(f.name) === canonicalizeFolderSegmentKey(segName)))
    );

    if (existingIdx >= 0) {
      const existing = mutable[existingIdx];
      const updated =
        idx === segments.length - 1 && description.trim() && !existing.description
          ? { ...existing, description: description.trim(), updatedAt: nowMillis }
          : existing;
      mutable[existingIdx] = updated;
      currentParentId = updated.id;
      targetFolder = updated;
    } else {
      const siblingSort = mutable.filter(
        (f) =>
          cleanLanguage(f.language).toLowerCase() === cleanLang.toLowerCase() &&
          (f.parentId || null) === currentParentId
      ).length;
      const created: VocabularyFolder = {
        id: `vf-${nowMillis.toString(36)}-${Math.random().toString(36).slice(2, 8)}-${idx}`,
        language: cleanLang,
        parentId: currentParentId,
        name: segName,
        canonicalPathKey: canonicalPath,
        ...(idx === segments.length - 1 && description.trim()
          ? { description: description.trim() }
          : {}),
        sortOrder: siblingSort,
        createdAt: nowMillis,
        updatedAt: nowMillis,
      };
      mutable.push(created);
      currentParentId = created.id;
      targetFolder = created;
    }
  });

  return targetFolder ? { targetFolder, folders: mutable } : null;
}

export function collectFolderSubtreeIds(
  rootFolderId: string,
  folders: VocabularyFolder[]
): Set<string> {
  const result = new Set<string>();
  const queue: string[] = [rootFolderId];
  while (queue.length > 0) {
    const current = queue.shift()!;
    if (result.has(current)) continue;
    result.add(current);
    for (const child of folders) {
      if (child.parentId === current && !result.has(child.id)) {
        queue.push(child.id);
      }
    }
  }
  return result;
}

export function renameFolderAndRebuildPaths(
  folderId: string,
  newName: string,
  newDescription: string,
  folders: VocabularyFolder[],
  nowMillis: number = Date.now()
): VocabularyFolder[] {
  const cleanName = newName.trim().replace(/\s+/g, ' ');
  if (!cleanName) return folders;
  const byId = new Map<string, VocabularyFolder>(folders.map((f) => [f.id, f]));
  const target = byId.get(folderId);
  if (!target) return folders;

  byId.set(folderId, {
    ...target,
    name: cleanName,
    ...(newDescription.trim() ? { description: newDescription.trim() } : { description: undefined }),
    updatedAt: nowMillis,
  });

  const buildSegmentsFor = (id: string): string[] => {
    const segs: string[] = [];
    const visited = new Set<string>();
    let cur = byId.get(id);
    while (cur && !visited.has(cur.id)) {
      visited.add(cur.id);
      segs.unshift(cur.name);
      cur = cur.parentId ? byId.get(cur.parentId) : undefined;
    }
    return segs;
  };

  const subtreeIds = collectFolderSubtreeIds(folderId, folders);
  return folders.map((orig) => {
    if (!subtreeIds.has(orig.id)) return orig;
    const base = byId.get(orig.id)!;
    const segs = buildSegmentsFor(orig.id);
    return {
      ...base,
      canonicalPathKey: buildCanonicalFolderPathKey(segs),
      updatedAt: nowMillis,
    };
  });
}
