import type {
  VocabularyCategorizationExclusion,
  VocabularyDeck,
  VocabularyEntryFolderLink,
  VocabularyFolder,
  VocabularyGlossaryDetails,
} from '../types/phase4';
import { normalizeWordKey } from './vocabularyKeyUtils';
import {
  addVocabTags,
  canonicalExclusionKey,
  extractVocabTags,
  MAX_VOCAB_FOLDER_DEPTH,
  mergeGlossaryDetails,
  MIN_SUBFOLDER_WORDS_THRESHOLD,
  normalizeVocabTag,
} from './vocabularyFolderUtils';
import {
  collectFolderSubtreeIds,
  compileVocabularyFolderTree,
  ensureFolderPath,
  type VocabularyFolderNodeSummary,
} from './vocabularyFolderTree';
import {
  type CategorizationApplyOutcome,
  type CategorizedAssignmentPreview,
  cleanLanguage,
  type MicroFolderConsolidationItem,
  type MicroFolderConsolidationOutcome,
  type MicroFolderConsolidationPreview,
  type UncategorizableDecisionPreview,
} from './vocabularyCategorizationTypes';

export function applyCategorizationPlan(params: {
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
              const beforeTags = new Set(
                extractVocabTags(entry.glossaryDetails).map((t) => t.toLowerCase())
              );
              const addedTagsCount = extractVocabTags(nextGlossary).filter(
                (t) => !beforeTags.has(t.toLowerCase())
              ).length;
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
}

export function previewMicroFolderConsolidation(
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
}

export function consolidateMicroFoldersToTags(params: {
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
  const preview = previewMicroFolderConsolidation(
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
}

export function migrateSubChildFoldersToTags(params: {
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
}
