import React from 'react';
import { ExamStore } from '../data/examStore';
import {
  FlashcardSrsState,
  VocabularyCategorizationExclusion,
  VocabularyDeck,
  VocabularyEntryFolderLink,
  VocabularyFolder,
  VocabularyGlossaryDetails,
} from '../types/phase4';
import type {
  CategorizationApplyOutcome,
  CategorizedAssignmentPreview,
  UncategorizableDecisionPreview,
} from '../utils/vocabularyCategorizationEngine';
import {
  collectFolderSubtreeIds,
  ensureFolderPath,
  renameFolderAndRebuildPaths,
} from '../utils/vocabularyFolderTree';
import {
  MAX_VOCAB_FOLDER_DEPTH,
  MIN_SUBFOLDER_WORDS_THRESHOLD,
  normalizeVocabTag,
  removeVocabTag,
} from '../utils/vocabularyFolderUtils';

interface UseVocabActionsParams {
  vocabDecks: VocabularyDeck[];
  setVocabDecks: React.Dispatch<React.SetStateAction<VocabularyDeck[]>>;
  vocabFolders: VocabularyFolder[];
  setVocabFolders: React.Dispatch<React.SetStateAction<VocabularyFolder[]>>;
  vocabEntryFolderLinks: VocabularyEntryFolderLink[];
  setVocabEntryFolderLinks: React.Dispatch<React.SetStateAction<VocabularyEntryFolderLink[]>>;
  vocabCategorizationExclusions: VocabularyCategorizationExclusion[];
  setVocabCategorizationExclusions: React.Dispatch<
    React.SetStateAction<VocabularyCategorizationExclusion[]>
  >;
  approvedCategorizationRecheckIds: Set<string>;
  setApprovedCategorizationRecheckIds: React.Dispatch<React.SetStateAction<Set<string>>>;
  setVocabSrs: React.Dispatch<
    React.SetStateAction<Record<string, Record<string, FlashcardSrsState>>>
  >;
  showToast: (message: string) => void;
}

export function useVocabActions({
  vocabDecks,
  setVocabDecks,
  vocabFolders,
  setVocabFolders,
  vocabEntryFolderLinks,
  setVocabEntryFolderLinks,
  vocabCategorizationExclusions,
  setVocabCategorizationExclusions,
  approvedCategorizationRecheckIds,
  setApprovedCategorizationRecheckIds,
  setVocabSrs,
  showToast,
}: UseVocabActionsParams) {
  const handleUpdateVocabDecks = (next: VocabularyDeck[]) => {
    setVocabDecks(next);
    ExamStore.saveVocabDecks(next);
  };

  const handleUpdateVocabSrs = (next: Record<string, Record<string, FlashcardSrsState>>) => {
    setVocabSrs(next);
    ExamStore.saveVocabSrs(next);
  };

  const handleUpsertVocabFolderPath = (
    language: string,
    rawPath: string,
    description: string = '',
    parentFolderId: string | null = null
  ) => {
    const cleanInput = rawPath.trim();
    if (!cleanInput) return;
    let fullPath = cleanInput;
    if (parentFolderId) {
      const byId = new Map(vocabFolders.map((f) => [f.id, f]));
      const segs: string[] = [];
      let cur = byId.get(parentFolderId);
      const seen = new Set<string>();
      while (cur && !seen.has(cur.id)) {
        seen.add(cur.id);
        segs.unshift(cur.name);
        cur = cur.parentId ? byId.get(cur.parentId) : undefined;
      }
      if (segs.length >= MAX_VOCAB_FOLDER_DEPTH) {
        showToast(
          `Topic folders allow max ${MAX_VOCAB_FOLDER_DEPTH} levels (Parent > Child). Use #tags for finer distinctions.`
        );
        return;
      }
      if (segs.length > 0) fullPath = `${segs.join(' > ')} > ${cleanInput}`;
    }
    const ensured = ensureFolderPath(language, fullPath, vocabFolders, description);
    if (!ensured) return;
    setVocabFolders(ensured.folders);
    ExamStore.saveVocabFolders(ensured.folders);
    showToast(`Saved folder "${ensured.targetFolder.name}"`);
  };

  const handleRenameVocabFolder = (folderId: string, newName: string, description: string = '') => {
    const nextFolders = renameFolderAndRebuildPaths(folderId, newName, description, vocabFolders);
    setVocabFolders(nextFolders);
    ExamStore.saveVocabFolders(nextFolders);
    showToast(`Updated folder "${newName.trim()}"`);
  };

  const handleDeleteVocabFolder = (folderId: string) => {
    const target = vocabFolders.find((f) => f.id === folderId);
    if (!target) return;
    const idsToDelete = collectFolderSubtreeIds(folderId, vocabFolders);
    const nextFolders = vocabFolders.filter((f) => !idsToDelete.has(f.id));
    const nextLinks = vocabEntryFolderLinks.filter((l) => !idsToDelete.has(l.folderId));
    const now = Date.now();
    const nextDecks = vocabDecks.map((deck) => {
      let touched = false;
      const nextEntries = deck.entries.map((entry) => {
        const filtered = (entry.folderIds || []).filter((fid) => !idsToDelete.has(fid));
        if (filtered.length !== (entry.folderIds?.length || 0)) {
          touched = true;
          return { ...entry, folderIds: filtered, updatedAt: now };
        }
        return entry;
      });
      return touched ? { ...deck, entries: nextEntries, updatedAt: now } : deck;
    });
    setVocabFolders(nextFolders);
    setVocabEntryFolderLinks(nextLinks);
    setVocabDecks(nextDecks);
    ExamStore.saveVocabFolders(nextFolders);
    ExamStore.saveVocabEntryFolderLinks(nextLinks);
    ExamStore.saveVocabDecks(nextDecks);
    showToast(`Removed folder "${target.name}" (A1–C2 cards & SRS preserved)`);
  };

  const handleUnlinkEntryFromVocabFolder = (entryId: string, folderId: string) => {
    const nextLinks = vocabEntryFolderLinks.filter(
      (l) => !(l.entryId === entryId && l.folderId === folderId)
    );
    if (nextLinks.length === vocabEntryFolderLinks.length) return;
    const remainingFolderIds = nextLinks.filter((l) => l.entryId === entryId).map((l) => l.folderId);
    const now = Date.now();
    const nextDecks = vocabDecks.map((deck) => {
      let touched = false;
      const nextEntries = deck.entries.map((e) => {
        if (e.id === entryId) {
          touched = true;
          return { ...e, folderIds: remainingFolderIds, updatedAt: now };
        }
        return e;
      });
      return touched ? { ...deck, entries: nextEntries, updatedAt: now } : deck;
    });
    setVocabEntryFolderLinks(nextLinks);
    setVocabDecks(nextDecks);
    ExamStore.saveVocabEntryFolderLinks(nextLinks);
    ExamStore.saveVocabDecks(nextDecks);
    showToast('Unlinked word from folder (A1–C2 card kept)');
  };

  const handleAssignEntryToFolder = (
    entryId: string,
    folderId: string,
    glossaryPatch?: VocabularyGlossaryDetails
  ) => {
    const now = Date.now();
    const nextLinks = vocabEntryFolderLinks.slice();
    const exists = nextLinks.some((l) => l.entryId === entryId && l.folderId === folderId);
    if (!exists) {
      const hasPrimary = nextLinks.some((l) => l.entryId === entryId && l.isPrimary);
      nextLinks.push({
        entryId,
        folderId,
        isPrimary: !hasPrimary,
        assignedAt: now,
      });
    }
    const nextFolderIds = nextLinks.filter((l) => l.entryId === entryId).map((l) => l.folderId);
    const nextDecks = vocabDecks.map((deck) => {
      let touched = false;
      const nextEntries = deck.entries.map((e) => {
        if (e.id !== entryId) return e;
        touched = true;
        return {
          ...e,
          folderIds: nextFolderIds,
          ...(glossaryPatch ? { glossaryDetails: glossaryPatch } : {}),
          updatedAt: now,
        };
      });
      return touched ? { ...deck, entries: nextEntries, updatedAt: now } : deck;
    });
    const nextExclusions = vocabCategorizationExclusions.filter((ex) => ex.entryId !== entryId);
    setVocabEntryFolderLinks(nextLinks);
    setVocabDecks(nextDecks);
    setVocabCategorizationExclusions(nextExclusions);
    ExamStore.saveVocabEntryFolderLinks(nextLinks);
    ExamStore.saveVocabDecks(nextDecks);
    ExamStore.saveVocabCategorizationExclusions(nextExclusions);
    showToast('Assigned word to topic folder');
  };

  const handleUnlockCategorizationRecheck = (entryIds: Set<string>) => {
    if (entryIds.size === 0) return;
    setApprovedCategorizationRecheckIds((prev) => {
      const next = new Set(prev);
      for (const id of entryIds) next.add(id);
      return next;
    });
  };

  const handleConsumeCategorizationRecheck = (entryIds?: Set<string>) => {
    if (!entryIds || entryIds.size === 0) {
      setApprovedCategorizationRecheckIds(new Set());
      return;
    }
    setApprovedCategorizationRecheckIds((prev) => {
      const next = new Set(prev);
      for (const id of entryIds) next.delete(id);
      return next;
    });
  };

  const handleApplyVocabCategorizationPlan = async (params: {
    language: string;
    acceptedAssignments: CategorizedAssignmentPreview[];
    acceptedDiscards: UncategorizableDecisionPreview[];
    subcategorizeParentFolderId?: string | null;
  }): Promise<CategorizationApplyOutcome | null> => {
    let engineMod: typeof import('../utils/vocabularyCategorizationEngine');
    try {
      engineMod = await import('../utils/vocabularyCategorizationEngine');
    } catch {
      showToast('Unable to load Topic Organizer engine. Please try again.');
      return null;
    }
    const outcome = engineMod.VocabularyCategorizationEngine.applyCategorizationPlan({
      language: params.language,
      decks: vocabDecks,
      folders: vocabFolders,
      links: vocabEntryFolderLinks,
      exclusions: vocabCategorizationExclusions,
      acceptedAssignments: params.acceptedAssignments,
      acceptedDiscards: params.acceptedDiscards,
      subcategorizeParentFolderId: params.subcategorizeParentFolderId || null,
      recheckApprovedEntryIds: approvedCategorizationRecheckIds,
    });
    setVocabDecks(outcome.updatedDecks);
    setVocabFolders(outcome.updatedFolders);
    setVocabEntryFolderLinks(outcome.updatedLinks);
    setVocabCategorizationExclusions(outcome.updatedExclusions);
    ExamStore.saveVocabDecks(outcome.updatedDecks);
    ExamStore.saveVocabFolders(outcome.updatedFolders);
    ExamStore.saveVocabEntryFolderLinks(outcome.updatedLinks);
    ExamStore.saveVocabCategorizationExclusions(outcome.updatedExclusions);

    const processedIds = new Set<string>([
      ...params.acceptedAssignments.map((a) => a.entry.id),
      ...params.acceptedDiscards.map((d) => d.entry.id),
    ]);
    if (processedIds.size > 0 && approvedCategorizationRecheckIds.size > 0) {
      handleConsumeCategorizationRecheck(processedIds);
    }

    const parts: string[] = [];
    if (outcome.categorizedWordsCount > 0) parts.push(`categorized ${outcome.categorizedWordsCount}`);
    if (outcome.foldersCreatedCount > 0) parts.push(`created ${outcome.foldersCreatedCount} folder(s)`);
    if (outcome.tagsAttachedCount > 0) parts.push(`attached ${outcome.tagsAttachedCount} tag(s)`);
    if (outcome.movedFromParentCount > 0) parts.push(`refined ${outcome.movedFromParentCount} from parent`);
    if (outcome.discardedWordsCount > 0) parts.push(`locked ${outcome.discardedWordsCount} discarded`);
    if (parts.length > 0) {
      showToast(`Topic Organizer: ${parts.join(', ')}`);
    }
    return outcome;
  };

  const handleConsolidateSmallVocabSubfolders = async (
    language: string,
    minWords: number = MIN_SUBFOLDER_WORDS_THRESHOLD
  ) => {
    let engineMod: typeof import('../utils/vocabularyCategorizationEngine');
    try {
      engineMod = await import('../utils/vocabularyCategorizationEngine');
    } catch {
      showToast('Unable to load Topic Organizer engine. Please try again.');
      return null;
    }
    const outcome = engineMod.VocabularyCategorizationEngine.consolidateMicroFoldersToTags({
      language,
      decks: vocabDecks,
      folders: vocabFolders,
      links: vocabEntryFolderLinks,
      minWords,
    });
    if (outcome.consolidatedFoldersCount === 0) {
      showToast(`No micro sub-folders under ${minWords} words to consolidate`);
      return outcome;
    }
    setVocabDecks(outcome.updatedDecks);
    setVocabFolders(outcome.updatedFolders);
    setVocabEntryFolderLinks(outcome.updatedLinks);
    ExamStore.saveVocabDecks(outcome.updatedDecks);
    ExamStore.saveVocabFolders(outcome.updatedFolders);
    ExamStore.saveVocabEntryFolderLinks(outcome.updatedLinks);
    showToast(
      `Consolidated ${outcome.consolidatedFoldersCount} sub-folder(s) into #tags (${outcome.taggedEntriesCount} word(s) tagged)`
    );
    return outcome;
  };

  const handleRemoveVocabEntryTag = (deckId: string, entryId: string, tag: string) => {
    const cleanTag = normalizeVocabTag(tag);
    if (!cleanTag) return;
    const now = Date.now();
    let changedCount = 0;
    const nextDecks = vocabDecks.map((deck) => {
      const canTouch = deck.id === deckId || deck.entries.some((e) => e.id === entryId);
      if (!canTouch) return deck;
      let deckTouched = false;
      const nextEntries = deck.entries.map((entry) => {
        if (entry.id !== entryId) return entry;
        const nextGlossary = removeVocabTag(entry.glossaryDetails, cleanTag);
        const beforeStr = JSON.stringify(entry.glossaryDetails || null);
        const afterStr = JSON.stringify(nextGlossary || null);
        if (beforeStr === afterStr) return entry;
        deckTouched = true;
        changedCount++;
        const nextEntry = { ...entry, updatedAt: now };
        if (nextGlossary) {
          nextEntry.glossaryDetails = nextGlossary;
        } else {
          delete nextEntry.glossaryDetails;
        }
        return nextEntry;
      });
      return deckTouched ? { ...deck, entries: nextEntries, updatedAt: now } : deck;
    });
    if (changedCount === 0) return;
    setVocabDecks(nextDecks);
    ExamStore.saveVocabDecks(nextDecks);
    showToast(`Removed #${cleanTag} tag (word & SRS preserved)`);
  };

  const handleRemoveCategorizationExclusion = (exclusionId: string) => {
    const next = vocabCategorizationExclusions.filter((ex) => ex.id !== exclusionId);
    if (next.length === vocabCategorizationExclusions.length) return;
    setVocabCategorizationExclusions(next);
    ExamStore.saveVocabCategorizationExclusions(next);
    showToast('Removed word from discard exclusion lock');
  };

  const handleClearLanguageCategorizationExclusions = (language: string) => {
    const cleanLang = (language.trim() || 'English').toLowerCase();
    const next = vocabCategorizationExclusions.filter(
      (ex) => (ex.language.trim() || 'English').toLowerCase() !== cleanLang
    );
    if (next.length === vocabCategorizationExclusions.length) return;
    setVocabCategorizationExclusions(next);
    ExamStore.saveVocabCategorizationExclusions(next);
    showToast(`Cleared discarded word locks for ${language}`);
  };

  return {
    handleUpdateVocabDecks,
    handleUpdateVocabSrs,
    handleUpsertVocabFolderPath,
    handleRenameVocabFolder,
    handleDeleteVocabFolder,
    handleUnlinkEntryFromVocabFolder,
    handleAssignEntryToFolder,
    handleUnlockCategorizationRecheck,
    handleConsumeCategorizationRecheck,
    handleApplyVocabCategorizationPlan,
    handleConsolidateSmallVocabSubfolders,
    handleRemoveVocabEntryTag,
    handleRemoveCategorizationExclusion,
    handleClearLanguageCategorizationExclusions,
  };
}
