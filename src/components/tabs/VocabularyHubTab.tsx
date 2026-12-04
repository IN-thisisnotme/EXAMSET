import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useTheme } from '../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../theme/colors';
import {
  FlashcardSrsState,
  HeadwordQueueItem,
  LanguageWordOfTheDayState,
  RecentVocabularyLookupItem,
  SrsRating,
  VocabularyCategorizationExclusion,
  VocabularyDeck,
  VocabularyEntry,
  VocabularyEntryFolderLink,
  VocabularyFolder,
  VocabularyGlossaryDetails,
} from '../../types/phase4';
import { SpacedRepetitionEngine } from '../../utils/spacedRepetitionEngine';
import { VocabularyEngine } from '../../utils/vocabularyEngine';
import { extractVocabTags } from '../../utils/vocabularyFolderUtils';
import {
  compileCustomFolderVocabularyDeck,
  compileVocabularyFolderTree,
  type CompiledVocabularyFolderTree,
} from '../../utils/vocabularyFolderTree';
import {
  VocabularyCategorizationEngine,
  type CategorizedAssignmentPreview,
  type UncategorizableDecisionPreview,
  type CategorizationApplyOutcome,
} from '../../utils/vocabularyCategorizationEngine';
import { VocabularyCategorizationModal } from '../VocabularyCategorizationModal';
import { flattenDecksToQueueItems, VocabQueueEntry } from '../VocabularyRecallView';
import { useRouteScrollMemory } from '../../hooks/useRouteScrollMemory';
import {
  captureAndSaveRouteScroll,
  markRouteBack,
  markRouteForward,
} from '../../utils/routeScrollMemory';
import {
  getVocabDocumentTitle,
  getVocabRouteKey,
  HubView,
  isOAuthOrRestrictedUrl,
  parseVocabHashToView,
  pushOrReplaceVocabHash,
  vocabViewToHash,
} from './vocab/VocabularyHubTypes';
import { VocabularyWordCard } from './vocab/VocabularyWordCard';
import {
  DeckDetailView,
  FolderDetailView,
  VirtualCollectionView,
} from './vocab/VocabularyDetailViews';
import {
  VocabularyLanguagesHomeView,
  VocabularyLevelsView,
} from './vocab/VocabularyLevelsAndHomeView';

interface VocabularyHubTabProps {
  decks: VocabularyDeck[];
  srsByDeck: Record<string, Record<string, FlashcardSrsState>>;
  vocabFolders: VocabularyFolder[];
  vocabEntryFolderLinks: VocabularyEntryFolderLink[];
  categorizationExclusions: VocabularyCategorizationExclusion[];
  approvedRecheckEntryIds: Set<string>;
  englishVariant: string;
  headwordInbox: HeadwordQueueItem[];
  wotdStates: Record<string, LanguageWordOfTheDayState>;
  recentVocabLookups?: Record<string, RecentVocabularyLookupItem[]>;
  onChangeEnglishVariant: (variant: string) => void;
  onUpdateDecks: (decks: VocabularyDeck[]) => void;
  onUpdateSrs: (nextSrs: Record<string, Record<string, FlashcardSrsState>>) => void;
  onUpsertFolderPath: (
    language: string,
    rawPath: string,
    description: string,
    parentFolderId: string | null
  ) => void;
  onRenameFolder: (folderId: string, newName: string, description: string) => void;
  onDeleteFolder: (folderId: string) => void;
  onUnlinkEntryFromFolder: (entryId: string, folderId: string) => void;
  onAssignEntryToFolder: (
    entryId: string,
    folderId: string,
    glossaryPatch?: VocabularyGlossaryDetails
  ) => void;
  onUnlockCategorizationRecheck: (entryIds: Set<string>) => void;
  onConsumeCategorizationRecheck: (entryIds?: Set<string>) => void;
  onApplyCategorizationPlan: (params: {
    language: string;
    acceptedAssignments: CategorizedAssignmentPreview[];
    acceptedDiscards: UncategorizableDecisionPreview[];
    subcategorizeParentFolderId?: string | null;
  }) => CategorizationApplyOutcome;
  onRemoveCategorizationExclusion: (exclusionId: string) => void;
  onClearLanguageCategorizationExclusions: (language: string) => void;
  onConsolidateSmallSubfolders?: (language: string) => void;
  onRemoveEntryTag?: (deckId: string, entryId: string, tag: string) => void;
  onSaveWotdStates: (next: Record<string, LanguageWordOfTheDayState>) => void;
  onSaveRecentVocabLookups?: (next: Record<string, RecentVocabularyLookupItem[]>) => void;
  onOpenImportModal: (defaultLanguage?: string) => void;
  onOpenHeadwordInbox: () => void;
  onOpenAuditModal: (deck: VocabularyDeck) => void;
  registerBackHandler?: (handler: (() => boolean) | null) => void;
}

export const VocabularyHubTab: React.FC<VocabularyHubTabProps> = ({
  decks,
  srsByDeck,
  vocabFolders,
  vocabEntryFolderLinks,
  categorizationExclusions,
  approvedRecheckEntryIds,
  englishVariant,
  headwordInbox,
  wotdStates,
  recentVocabLookups: _recentVocabLookups,
  onChangeEnglishVariant,
  onUpdateDecks,
  onUpdateSrs,
  onUpsertFolderPath,
  onRenameFolder,
  onDeleteFolder,
  onUnlinkEntryFromFolder,
  onAssignEntryToFolder: _onAssignEntryToFolder,
  onUnlockCategorizationRecheck,
  onConsumeCategorizationRecheck: _onConsumeCategorizationRecheck,
  onApplyCategorizationPlan,
  onRemoveCategorizationExclusion,
  onClearLanguageCategorizationExclusions,
  onConsolidateSmallSubfolders,
  onRemoveEntryTag,
  onSaveWotdStates,
  onSaveRecentVocabLookups: _onSaveRecentVocabLookups,
  onOpenImportModal,
  onOpenHeadwordInbox,
  onOpenAuditModal,
  registerBackHandler,
}) => {
  const { colors, tokens } = useTheme();
  const initialHashParsed = useMemo(
    () =>
      typeof window !== 'undefined' && !isOAuthOrRestrictedUrl() && window.location.hash.startsWith('#/vocab')
        ? parseVocabHashToView(window.location.hash, decks, vocabFolders)
        : { view: { kind: 'LANGUAGES' } as HubView },
    // eslint-disable-next-line react-hooks/exhaustive-deps
    []
  );
  const [view, setView] = useState<HubView>(initialHashParsed.view);
  const [deckSubTab, setDeckSubTab] = useState<'WORDS' | 'RECALL'>(
    initialHashParsed.nextSubTab ?? 'WORDS'
  );
  const hasUserNavigatedRef = useRef(false);
  const [globalSearch, setGlobalSearch] = useState<string>('');
  const [deckSearch, setDeckSearch] = useState<string>('');
  const [starredOnly, setStarredOnly] = useState<boolean>(false);
  const [selectedCategoryFilter, setSelectedCategoryFilter] = useState<string>('');
  const [selectedPosFilter, setSelectedPosFilter] = useState<string>('');
  const [selectedTagFilter, setSelectedTagFilter] = useState<string>(
    initialHashParsed.tagFilter ?? ''
  );
  const [showAllFilterTags, setShowAllFilterTags] = useState<boolean>(false);
  const [wotdHistoryOpen, setWotdHistoryOpen] = useState<boolean>(false);
  const [pendingDeleteWordId, setPendingDeleteWordId] = useState<string | null>(null);
  const [pendingDeleteDeckId, setPendingDeleteDeckId] = useState<string | null>(null);
  const [pendingUnlinkTarget, setPendingUnlinkTarget] = useState<{
    word: string;
    entryId: string;
    folderId: string;
    folderName: string;
  } | null>(null);
  const [pendingRemoveTagTarget, setPendingRemoveTagTarget] = useState<{
    deckId: string;
    word: string;
    entryId: string;
    tag: string;
  } | null>(null);
  const [catModalState, setCatModalState] = useState<{
    language: string;
    initialTab: 'ORGANIZER' | 'DISCARDED';
    subcategorizeParentFolderId: string | null;
  } | null>(null);

  const vocabRouteKey = getVocabRouteKey(view, deckSubTab);
  const vocabFilterSignature = useMemo(() => {
    if (view.kind === 'LANGUAGES') return globalSearch.trim();
    if (
      (view.kind === 'DECK_DETAIL' ||
        view.kind === 'FOLDER_DETAIL' ||
        view.kind === 'VIRTUAL_COLLECTION') &&
      deckSubTab === 'WORDS'
    ) {
      return `${deckSearch.trim()}|${starredOnly ? 1 : 0}|${selectedCategoryFilter}|${selectedPosFilter}|${selectedTagFilter}`;
    }
    return '';
  }, [
    view.kind,
    globalSearch,
    deckSubTab,
    deckSearch,
    starredOnly,
    selectedCategoryFilter,
    selectedPosFilter,
    selectedTagFilter,
  ]);

  useRouteScrollMemory({
    routeKey: vocabRouteKey,
    filterSignature: vocabFilterSignature,
  });

  const navigateVocabView = useCallback(
    (
      nextView: HubView,
      options?: {
        isBack?: boolean;
        nextSubTab?: 'WORDS' | 'RECALL';
        fromPopState?: boolean;
        replaceHash?: boolean;
      }
    ) => {
      const targetSubTab = options?.nextSubTab ?? deckSubTab;
      captureAndSaveRouteScroll(vocabRouteKey, vocabFilterSignature);
      const targetKey = getVocabRouteKey(nextView, targetSubTab);
      if (options?.isBack) {
        markRouteBack(targetKey);
      } else {
        markRouteForward(targetKey);
      }
      if (!options?.fromPopState) {
        hasUserNavigatedRef.current = true;
        pushOrReplaceVocabHash(vocabViewToHash(nextView), Boolean(options?.replaceHash));
      }
      if (options?.nextSubTab !== undefined) {
        setDeckSubTab(options.nextSubTab);
      }
      setView(nextView);
    },
    [deckSubTab, vocabRouteKey, vocabFilterSignature]
  );

  // Sync document title for active Vocabulary Hub view
  useEffect(() => {
    if (typeof document === 'undefined') return;
    document.title = getVocabDocumentTitle(view, decks, vocabFolders);
  }, [view, decks, vocabFolders]);

  // Ensure hash initializes on mount and resolves cold deep links after IDB hydration
  useEffect(() => {
    if (typeof window === 'undefined' || isOAuthOrRestrictedUrl()) return;
    const currentHash = window.location.hash || '';
    if (!currentHash.startsWith('#/vocab')) {
      pushOrReplaceVocabHash(vocabViewToHash(view), true);
      return;
    }
    if (!hasUserNavigatedRef.current && (decks.length > 0 || vocabFolders.length > 0)) {
      const resolved = parseVocabHashToView(currentHash, decks, vocabFolders);
      const resolvedKey = getVocabRouteKey(resolved.view, resolved.nextSubTab ?? deckSubTab);
      const currentKey = getVocabRouteKey(view, deckSubTab);
      const needsVirtualDecksHydration =
        view.kind === 'VIRTUAL_COLLECTION' &&
        view.decks.length === 0 &&
        resolved.view.kind === 'VIRTUAL_COLLECTION' &&
        resolved.view.decks.length > 0;
      if (resolvedKey !== currentKey || needsVirtualDecksHydration) {
        if (resolved.nextSubTab !== undefined) setDeckSubTab(resolved.nextSubTab);
        if (resolved.tagFilter !== undefined) setSelectedTagFilter(resolved.tagFilter);
        setView(resolved.view);
      }
    }
  }, [decks, vocabFolders, view, deckSubTab]);

  // Respond to browser Back/Forward (popstate) and manual hash edits (hashchange) without page reload
  const decksRef = useRef(decks);
  decksRef.current = decks;
  const foldersRef = useRef(vocabFolders);
  foldersRef.current = vocabFolders;
  const viewRef = useRef(view);
  viewRef.current = view;
  const deckSubTabRef = useRef(deckSubTab);
  deckSubTabRef.current = deckSubTab;

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const syncFromHash = () => {
      if (isOAuthOrRestrictedUrl()) return;
      const hash = window.location.hash || '';
      if (!hash.startsWith('#/vocab')) return;
      const parsed = parseVocabHashToView(hash, decksRef.current, foldersRef.current);
      const targetSubTab = parsed.nextSubTab ?? deckSubTabRef.current;
      const targetKey = getVocabRouteKey(parsed.view, targetSubTab);
      const currentKey = getVocabRouteKey(viewRef.current, deckSubTabRef.current);
      if (targetKey !== currentKey) {
        if (parsed.tagFilter !== undefined) {
          setSelectedTagFilter(parsed.tagFilter);
        } else if (parsed.view.kind !== 'VIRTUAL_COLLECTION') {
          setSelectedTagFilter('');
        }
        navigateVocabView(parsed.view, {
          isBack: true,
          nextSubTab: parsed.nextSubTab,
          fromPopState: true,
        });
      }
    };
    window.addEventListener('popstate', syncFromHash);
    window.addEventListener('hashchange', syncFromHash);
    return () => {
      window.removeEventListener('popstate', syncFromHash);
      window.removeEventListener('hashchange', syncFromHash);
    };
  }, [navigateVocabView]);

  const resetDetailFilters = useCallback(() => {
    setSelectedCategoryFilter('');
    setSelectedPosFilter('');
    setSelectedTagFilter('');
    setDeckSearch('');
  }, []);

  useEffect(() => {
    if (!registerBackHandler) return;
    const hasSubBack = Boolean(catModalState || globalSearch.trim() || view.kind !== 'LANGUAGES');
    if (!hasSubBack) {
      registerBackHandler(null);
      return;
    }
    registerBackHandler(() => {
      if (catModalState) {
        setCatModalState(null);
        return true;
      }
      if (view.kind === 'WORD_DETAIL') {
        navigateVocabView(
          { kind: 'DECK_DETAIL', language: view.language, deckId: view.deckId },
          { isBack: true }
        );
        return true;
      }
      if (view.kind === 'TOPICS' || view.kind === 'RECENT_AND_SAVED') {
        navigateVocabView({ kind: 'LEVELS', language: view.language }, { isBack: true });
        return true;
      }
      if (view.kind === 'DECK_DETAIL' || view.kind === 'FOLDER_DETAIL') {
        resetDetailFilters();
        navigateVocabView({ kind: 'LEVELS', language: view.language }, { isBack: true });
        return true;
      }
      if (view.kind === 'VIRTUAL_COLLECTION') {
        resetDetailFilters();
        navigateVocabView(
          view.backLanguage ? { kind: 'LEVELS', language: view.backLanguage } : { kind: 'LANGUAGES' },
          { isBack: true }
        );
        return true;
      }
      if (view.kind === 'LEVELS') {
        navigateVocabView({ kind: 'LANGUAGES' }, { isBack: true });
        return true;
      }
      if (globalSearch.trim()) {
        setGlobalSearch('');
        return true;
      }
      return false;
    });
    return () => registerBackHandler(null);
  }, [registerBackHandler, catModalState, globalSearch, view, navigateVocabView, resetDetailFilters]);

  const languageStats = useMemo(
    () => VocabularyEngine.computeLanguageStats(decks, srsByDeck),
    [decks, srsByDeck]
  );
  const allQueueItems = useMemo(() => flattenDecksToQueueItems(decks), [decks]);
  const totalDueAcrossAll = useMemo(
    () => languageStats.reduce((sum, l) => sum + l.dueCount, 0),
    [languageStats]
  );

  const globalSearchHits = useMemo(() => {
    const q = globalSearch.trim().toLowerCase();
    if (!q) return [];
    const matches: VocabQueueEntry[] = [];
    for (const d of decks) {
      for (const e of d.entries) {
        if (
          e.word.toLowerCase().includes(q) ||
          e.meaning.toLowerCase().includes(q) ||
          e.translation.toLowerCase().includes(q) ||
          (e.glossaryDetails?.categoryLabel || '').toLowerCase().includes(q) ||
          extractVocabTags(e.glossaryDetails).some((t) => t.toLowerCase().includes(q))
        ) {
          matches.push({ deckId: d.id, deckTitle: d.title, entry: e });
        }
      }
    }
    return matches.slice(0, 60);
  }, [decks, globalSearch]);

  const activeLevelLanguage =
    view.kind === 'LEVELS' || view.kind === 'TOPICS' || view.kind === 'RECENT_AND_SAVED'
      ? view.language
      : '';
  const wotdResolution = useMemo(() => {
    if (!activeLevelLanguage) return null;
    return VocabularyEngine.resolveWordOfTheDay(decks, activeLevelLanguage, wotdStates, false);
  }, [decks, activeLevelLanguage, wotdStates]);

  useEffect(() => {
    if (wotdResolution?.updatedState && activeLevelLanguage) {
      const key = activeLevelLanguage.trim().toLowerCase();
      onSaveWotdStates({
        ...wotdStates,
        [key]: wotdResolution.updatedState,
      });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [
    activeLevelLanguage,
    wotdResolution?.updatedState?.activeWordKey,
    wotdResolution?.updatedState?.activeUtcDateKey,
  ]);

  const handleCycleWotd = (language: string) => {
    const res = VocabularyEngine.resolveWordOfTheDay(decks, language, wotdStates, true);
    if (res.updatedState) {
      onSaveWotdStates({
        ...wotdStates,
        [language.trim().toLowerCase()]: res.updatedState,
      });
    }
  };

  const handleRateEntry = (deckId: string, entryId: string, rating: SrsRating) => {
    const deckSrs = srsByDeck[deckId] || {};
    const prev = deckSrs[entryId];
    const nextState = SpacedRepetitionEngine.computeNextState(prev, 0, rating);
    onUpdateSrs({
      ...srsByDeck,
      [deckId]: {
        ...deckSrs,
        [entryId]: nextState,
      },
    });
  };

  const handleToggleWordBookmark = useCallback(
    (deckId: string, entryId: string) => {
      const nextDecks = decks.map((d) =>
        d.id === deckId
          ? {
              ...d,
              entries: d.entries.map((e) =>
                e.id === entryId ? { ...e, isBookmarked: !e.isBookmarked, updatedAt: Date.now() } : e
              ),
            }
          : d
      );
      onUpdateDecks(nextDecks);
    },
    [decks, onUpdateDecks]
  );

  const handleDeleteWord = useCallback(
    (deckId: string, entryId: string) => {
      const nextDecks = decks.map((d) =>
        d.id === deckId
          ? { ...d, entries: d.entries.filter((e) => e.id !== entryId), updatedAt: Date.now() }
          : d
      );
      onUpdateDecks(nextDecks);
      setPendingDeleteWordId(null);
    },
    [decks, onUpdateDecks]
  );

  const handleDeleteDeck = (deckId: string) => {
    const remaining = decks.filter((d) => d.id !== deckId);
    onUpdateDecks(remaining);
    setPendingDeleteDeckId(null);
    if (view.kind === 'DECK_DETAIL' && view.deckId === deckId) {
      navigateVocabView({ kind: 'LEVELS', language: view.language }, { isBack: true });
    }
  };

  const handleResetSrsForDecks = (deckIds: string[]) => {
    const next = { ...srsByDeck };
    for (const id of deckIds) {
      delete next[id];
    }
    onUpdateSrs(next);
  };

  const handleExportDeckJson = (deck: VocabularyDeck) => {
    const blob = new Blob([JSON.stringify(deck, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${deck.title.replace(/[^a-z0-9]+/gi, '_').toLowerCase()}.json`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const activeLangForTree =
    view.kind === 'LEVELS' ||
    view.kind === 'TOPICS' ||
    view.kind === 'RECENT_AND_SAVED' ||
    view.kind === 'DECK_DETAIL' ||
    view.kind === 'FOLDER_DETAIL' ||
    view.kind === 'WORD_DETAIL'
      ? view.language
      : '';

  const activeFolderTree = useMemo<CompiledVocabularyFolderTree | null>(() => {
    if (!activeLangForTree) return null;
    return compileVocabularyFolderTree(
      activeLangForTree,
      decks,
      vocabFolders,
      vocabEntryFolderLinks,
      srsByDeck
    );
  }, [activeLangForTree, decks, vocabFolders, vocabEntryFolderLinks, srsByDeck]);

  const activeLangDecks = useMemo(() => {
    if (!activeLangForTree) return [];
    const target = activeLangForTree.trim().toLowerCase();
    return decks.filter((d) => (d.language.trim() || 'English').toLowerCase() === target);
  }, [activeLangForTree, decks]);

  const activeQueueStats = useMemo(() => {
    if (!activeLangForTree) return null;
    return VocabularyCategorizationEngine.computeQueueStats(
      activeLangForTree,
      decks,
      vocabFolders,
      vocabEntryFolderLinks,
      categorizationExclusions
    );
  }, [activeLangForTree, decks, vocabFolders, vocabEntryFolderLinks, categorizationExclusions]);

  const activeConsolidationPreview = useMemo(() => {
    if (!activeLangForTree) return null;
    return VocabularyCategorizationEngine.previewMicroFolderConsolidation(
      activeLangForTree,
      activeLangDecks,
      vocabFolders,
      vocabEntryFolderLinks
    );
  }, [activeLangForTree, activeLangDecks, vocabFolders, vocabEntryFolderLinks]);

  const activeTagsWithCounts = useMemo(() => {
    if (!activeLangForTree) return [];
    const counts = new Map<string, { tag: string; count: number }>();
    const seenWordKeys = new Set<string>();
    for (const d of activeLangDecks) {
      for (const e of d.entries) {
        const wk = `${e.word.trim().toLowerCase()}::${e.id}`;
        if (seenWordKeys.has(wk)) continue;
        seenWordKeys.add(wk);
        for (const tag of extractVocabTags(e.glossaryDetails)) {
          const key = tag.toLowerCase();
          const cur = counts.get(key);
          if (cur) cur.count += 1;
          else counts.set(key, { tag, count: 1 });
        }
      }
    }
    return Array.from(counts.values()).sort(
      (a, b) => b.count - a.count || a.tag.localeCompare(b.tag)
    );
  }, [activeLangForTree, activeLangDecks]);

  const folderBreadcrumbById = useMemo(() => {
    const map = new Map<string, string>();
    if (activeFolderTree) {
      for (const [id, node] of activeFolderTree.nodeById.entries()) {
        map.set(id, node.breadcrumbDisplay);
      }
    }
    return map;
  }, [activeFolderTree]);

  const canFilterByTag =
    view.kind === 'DECK_DETAIL' ||
    view.kind === 'FOLDER_DETAIL' ||
    view.kind === 'VIRTUAL_COLLECTION';

  const handleSelectTagFilter = useCallback((tag: string) => {
    setSelectedTagFilter((cur) => (cur.toLowerCase() === tag.toLowerCase() ? '' : tag));
  }, []);

  const renderWordCard = useCallback(
    (deckId: string, entry: VocabularyEntry, showDeckLabel?: string) => {
      const linkedFolderIds =
        activeFolderTree?.entryFolderIdsByEntryId.get(entry.id) || entry.folderIds || [];
      return (
        <VocabularyWordCard
          key={`${deckId}-${entry.id}`}
          deckId={deckId}
          entry={entry}
          showDeckLabel={showDeckLabel}
          linkedFolderIds={linkedFolderIds}
          folderBreadcrumbById={folderBreadcrumbById}
          selectedTagFilter={selectedTagFilter}
          canFilterByTag={canFilterByTag}
          isPendingDelete={pendingDeleteWordId === `${deckId}-${entry.id}`}
          canRemoveTag={Boolean(onRemoveEntryTag)}
          onSelectTagFilter={handleSelectTagFilter}
          onRequestUnlinkFolder={setPendingUnlinkTarget}
          onRequestRemoveTag={setPendingRemoveTagTarget}
          onToggleBookmark={handleToggleWordBookmark}
          onArmDeleteWord={setPendingDeleteWordId}
          onConfirmDeleteWord={handleDeleteWord}
        />
      );
    },
    [
      activeFolderTree,
      folderBreadcrumbById,
      selectedTagFilter,
      canFilterByTag,
      pendingDeleteWordId,
      onRemoveEntryTag,
      handleSelectTagFilter,
      handleToggleWordBookmark,
      handleDeleteWord,
    ]
  );

  const selectedDeck = useMemo(
    () =>
      view.kind === 'DECK_DETAIL' || view.kind === 'WORD_DETAIL'
        ? decks.find((d) => d.id === view.deckId) || null
        : null,
    [view, decks]
  );

  const deckCategoryOptions = useMemo(() => {
    if (!selectedDeck) return [];
    const uniq = new Set<string>();
    for (const e of selectedDeck.entries) {
      const c = (e.glossaryDetails?.categoryLabel || '').trim();
      if (c) uniq.add(c);
    }
    return Array.from(uniq).sort((a, b) => a.localeCompare(b));
  }, [selectedDeck]);

  const deckPosOptions = useMemo(() => {
    if (!selectedDeck) return [];
    const uniq = new Set<string>();
    for (const e of selectedDeck.entries) {
      const p = (e.partOfSpeech || '').trim();
      if (p) uniq.add(p);
    }
    return Array.from(uniq).sort((a, b) => a.localeCompare(b));
  }, [selectedDeck]);

  const deckTagOptions = useMemo(() => {
    if (!selectedDeck) return [];
    const uniq = new Map<string, string>();
    for (const e of selectedDeck.entries) {
      for (const t of extractVocabTags(e.glossaryDetails)) {
        const key = t.toLowerCase();
        if (!uniq.has(key)) uniq.set(key, t);
      }
    }
    return Array.from(uniq.values()).sort((a, b) => a.localeCompare(b));
  }, [selectedDeck]);

  const filteredDeckEntries = useMemo(() => {
    if (!selectedDeck) return [];
    const q = deckSearch.trim().toLowerCase();
    return [...selectedDeck.entries]
      .filter((e) => !starredOnly || e.isBookmarked)
      .filter(
        (e) =>
          !selectedCategoryFilter ||
          (e.glossaryDetails?.categoryLabel || '').trim().toLowerCase() ===
            selectedCategoryFilter.toLowerCase()
      )
      .filter(
        (e) =>
          !selectedPosFilter ||
          (e.partOfSpeech || '').trim().toLowerCase() === selectedPosFilter.toLowerCase()
      )
      .filter(
        (e) =>
          !selectedTagFilter ||
          extractVocabTags(e.glossaryDetails).some(
            (t) => t.toLowerCase() === selectedTagFilter.toLowerCase()
          )
      )
      .filter(
        (e) =>
          !q ||
          e.word.toLowerCase().includes(q) ||
          e.meaning.toLowerCase().includes(q) ||
          e.translation.toLowerCase().includes(q) ||
          (e.glossaryDetails?.categoryLabel || '').toLowerCase().includes(q) ||
          extractVocabTags(e.glossaryDetails).some((t) => t.toLowerCase().includes(q))
      )
      .sort((a, b) => a.word.localeCompare(b.word));
  }, [
    selectedDeck,
    deckSearch,
    starredOnly,
    selectedCategoryFilter,
    selectedPosFilter,
    selectedTagFilter,
  ]);

  const compiledCustomFolder = useMemo(() => {
    if (view.kind !== 'FOLDER_DETAIL') return null;
    return compileCustomFolderVocabularyDeck(
      view.language,
      view.folderId,
      decks,
      vocabFolders,
      vocabEntryFolderLinks,
      srsByDeck,
      view.includeSubfolders
    );
  }, [view, decks, vocabFolders, vocabEntryFolderLinks, srsByDeck]);

  const filteredCustomFolderItems = useMemo(() => {
    if (!compiledCustomFolder) return [];
    const q = deckSearch.trim().toLowerCase();
    return compiledCustomFolder.virtualDeck.entries
      .filter((e) => !starredOnly || e.isBookmarked)
      .filter(
        (e) =>
          !selectedCategoryFilter ||
          (e.glossaryDetails?.categoryLabel || '').trim().toLowerCase() ===
            selectedCategoryFilter.toLowerCase()
      )
      .filter(
        (e) =>
          !selectedPosFilter ||
          (e.partOfSpeech || '').trim().toLowerCase() === selectedPosFilter.toLowerCase()
      )
      .filter(
        (e) =>
          !selectedTagFilter ||
          extractVocabTags(e.glossaryDetails).some(
            (t) => t.toLowerCase() === selectedTagFilter.toLowerCase()
          )
      )
      .filter(
        (e) =>
          !q ||
          e.word.toLowerCase().includes(q) ||
          e.meaning.toLowerCase().includes(q) ||
          e.translation.toLowerCase().includes(q) ||
          (e.glossaryDetails?.categoryLabel || '').toLowerCase().includes(q) ||
          extractVocabTags(e.glossaryDetails).some((t) => t.toLowerCase().includes(q))
      )
      .map((entry) => ({
        entry,
        deckId:
          compiledCustomFolder.sourceDeckIdByEntryId[entry.id] ||
          compiledCustomFolder.virtualDeck.id,
        deckTitle: compiledCustomFolder.sourceDeckTitleByEntryId[entry.id] || '',
      }));
  }, [
    compiledCustomFolder,
    deckSearch,
    starredOnly,
    selectedCategoryFilter,
    selectedPosFilter,
    selectedTagFilter,
  ]);

  const confirmationModals = (
    <>
      {pendingUnlinkTarget && (
        <div className="fixed inset-0 z-[70] bg-black/55 flex items-center justify-center p-4">
          <div
            className="w-full max-w-md border space-y-4 shadow-2xl"
            style={{
              ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
          >
            <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
              Remove “{pendingUnlinkTarget.word}” from Folder?
            </h4>
            <p
              className={`text-xs ${tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'}`}
              style={{ color: colors.ink }}
            >
              This unlinks <strong>{pendingUnlinkTarget.word}</strong> from Topic Folder “
              {pendingUnlinkTarget.folderName}”. Your proficiency deck card and SM-2 progress
              remain untouched.
            </p>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setPendingUnlinkTarget(null)}
                className="px-4 py-2 min-h-[44px] border text-xs font-bold"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.ink,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  onUnlinkEntryFromFolder(
                    pendingUnlinkTarget.entryId,
                    pendingUnlinkTarget.folderId
                  );
                  setPendingUnlinkTarget(null);
                }}
                className="px-4 py-2 min-h-[44px] border text-xs font-bold"
                style={{
                  backgroundColor: colors.badgeDangerBg,
                  borderColor: colors.red,
                  color: colors.badgeDangerText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Unlink Word
              </button>
            </div>
          </div>
        </div>
      )}

      {pendingRemoveTagTarget && (
        <div className="fixed inset-0 z-[70] bg-black/55 flex items-center justify-center p-4">
          <div
            className="w-full max-w-md border space-y-4 shadow-2xl"
            style={{
              ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
          >
            <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
              Remove Tag #{pendingRemoveTagTarget.tag}?
            </h4>
            <p
              className={`text-xs ${tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'}`}
              style={{ color: colors.ink }}
            >
              Confirm removing <strong>#{pendingRemoveTagTarget.tag}</strong> from “
              {pendingRemoveTagTarget.word}”.
            </p>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setPendingRemoveTagTarget(null)}
                className="px-4 py-2 min-h-[44px] border text-xs font-bold"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.ink,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  onRemoveEntryTag?.(
                    pendingRemoveTagTarget.deckId,
                    pendingRemoveTagTarget.entryId,
                    pendingRemoveTagTarget.tag
                  );
                  if (selectedTagFilter.toLowerCase() === pendingRemoveTagTarget.tag.toLowerCase()) {
                    setSelectedTagFilter('');
                  }
                  setPendingRemoveTagTarget(null);
                }}
                className="px-4 py-2 min-h-[44px] border text-xs font-bold"
                style={{
                  backgroundColor: colors.badgeDangerBg,
                  borderColor: colors.red,
                  color: colors.badgeDangerText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Remove Tag
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );

  const categorizationModal = catModalState ? (
    <VocabularyCategorizationModal
      language={catModalState.language}
      decks={decks}
      folders={vocabFolders}
      links={vocabEntryFolderLinks}
      srsByDeck={srsByDeck}
      exclusions={categorizationExclusions}
      approvedRecheckEntryIds={approvedRecheckEntryIds}
      subcategorizeParentFolderId={catModalState.subcategorizeParentFolderId}
      initialTab={catModalState.initialTab}
      onClose={() => setCatModalState(null)}
      onUnlockRecheck={onUnlockCategorizationRecheck}
      onApplyPlan={onApplyCategorizationPlan}
      onRemoveExclusion={onRemoveCategorizationExclusion}
      onClearAllLanguageExclusions={() =>
        onClearLanguageCategorizationExclusions(catModalState.language)
      }
      onConsolidateMicroFolders={
        onConsolidateSmallSubfolders
          ? () => onConsolidateSmallSubfolders(catModalState.language)
          : undefined
      }
    />
  ) : null;

  const sharedFilterProps = {
    deckSearch,
    onChangeDeckSearch: setDeckSearch,
    starredOnly,
    onToggleStarredOnly: () => setStarredOnly((v) => !v),
    selectedCategoryFilter,
    onChangeCategoryFilter: setSelectedCategoryFilter,
    selectedTagFilter,
    onChangeTagFilter: setSelectedTagFilter,
    showAllFilterTags,
    onToggleShowAllFilterTags: () => setShowAllFilterTags((v) => !v),
    selectedPosFilter,
    onChangePosFilter: setSelectedPosFilter,
    deckSubTab,
    onChangeDeckSubTab: setDeckSubTab,
    srsByDeck,
    onRateEntry: handleRateEntry,
    onToggleWordBookmark: handleToggleWordBookmark,
    onResetSrsForDecks: handleResetSrsForDecks,
    renderWordCard,
  };

  if (view.kind === 'VIRTUAL_COLLECTION') {
    const queueItems = flattenDecksToQueueItems(view.decks);
    const virtualTagOptionsMap = new Map<string, string>();
    for (const it of queueItems) {
      for (const t of extractVocabTags(it.entry.glossaryDetails)) {
        const key = t.toLowerCase();
        if (!virtualTagOptionsMap.has(key)) virtualTagOptionsMap.set(key, t);
      }
    }
    const virtualTagOptions = Array.from(virtualTagOptionsMap.values()).sort((a, b) =>
      a.localeCompare(b)
    );
    const vq = deckSearch.trim().toLowerCase();
    const filteredVirtualItems = queueItems
      .filter((it) => !starredOnly || it.entry.isBookmarked)
      .filter(
        (it) =>
          !selectedTagFilter ||
          extractVocabTags(it.entry.glossaryDetails).some(
            (t) => t.toLowerCase() === selectedTagFilter.toLowerCase()
          )
      )
      .filter(
        (it) =>
          !vq ||
          it.entry.word.toLowerCase().includes(vq) ||
          it.entry.meaning.toLowerCase().includes(vq) ||
          it.entry.translation.toLowerCase().includes(vq) ||
          extractVocabTags(it.entry.glossaryDetails).some((t) => t.toLowerCase().includes(vq))
      );

    return (
      <>
        <VirtualCollectionView
          title={view.title}
          subtitle={view.subtitle}
          decks={view.decks}
          tagOptions={virtualTagOptions}
          filteredVirtualItems={filteredVirtualItems}
          onBack={() => {
            resetDetailFilters();
            navigateVocabView(
              view.backLanguage ? { kind: 'LEVELS', language: view.backLanguage } : { kind: 'LANGUAGES' },
              { isBack: true }
            );
          }}
          {...sharedFilterProps}
        />
        {confirmationModals}
      </>
    );
  }

  if (view.kind === 'FOLDER_DETAIL' && compiledCustomFolder) {
    return (
      <>
        <FolderDetailView
          language={view.language}
          folderId={view.folderId}
          includeSubfolders={view.includeSubfolders}
          compiledCustomFolder={compiledCustomFolder}
          activeFolderTree={activeFolderTree}
          filteredCustomFolderItems={filteredCustomFolderItems}
          onToggleIncludeSubfolders={() =>
            navigateVocabView(
              { ...view, includeSubfolders: !view.includeSubfolders },
              { replaceHash: true }
            )
          }
          onOpenAiSubcategorize={() =>
            setCatModalState({
              language: view.language,
              initialTab: 'ORGANIZER',
              subcategorizeParentFolderId: view.folderId,
            })
          }
          onBack={() => {
            resetDetailFilters();
            navigateVocabView({ kind: 'LEVELS', language: view.language }, { isBack: true });
          }}
          {...sharedFilterProps}
        />
        {categorizationModal}
        {confirmationModals}
      </>
    );
  }

  if ((view.kind === 'DECK_DETAIL' || view.kind === 'WORD_DETAIL') && selectedDeck) {
    return (
      <>
        <DeckDetailView
          language={view.language}
          selectedDeck={selectedDeck}
          deckCategoryOptions={deckCategoryOptions}
          deckTagOptions={deckTagOptions}
          deckPosOptions={deckPosOptions}
          filteredDeckEntries={filteredDeckEntries}
          onBack={() => {
            setSelectedCategoryFilter('');
            setSelectedPosFilter('');
            setSelectedTagFilter('');
            navigateVocabView({ kind: 'LEVELS', language: view.language }, { isBack: true });
          }}
          onOpenAuditModal={onOpenAuditModal}
          onExportDeckJson={handleExportDeckJson}
          {...sharedFilterProps}
        />
        {confirmationModals}
      </>
    );
  }

  if (
    view.kind === 'LEVELS' ||
    view.kind === 'TOPICS' ||
    view.kind === 'RECENT_AND_SAVED' ||
    view.kind === 'WORD_DETAIL'
  ) {
    const lang = view.language;
    return (
      <>
        <VocabularyLevelsView
          language={lang}
          decks={decks}
          srsByDeck={srsByDeck}
          wotdResolution={wotdResolution}
          wotdHistoryOpen={wotdHistoryOpen}
          onToggleWotdHistory={() => setWotdHistoryOpen((v) => !v)}
          onCycleWotd={handleCycleWotd}
          activeFolderTree={activeFolderTree}
          activeQueueStats={activeQueueStats}
          activeConsolidationPreview={activeConsolidationPreview}
          activeTagsWithCounts={activeTagsWithCounts}
          pendingDeleteDeckId={pendingDeleteDeckId}
          onArmDeleteDeck={setPendingDeleteDeckId}
          onConfirmDeleteDeck={handleDeleteDeck}
          onBackToLanguages={() => navigateVocabView({ kind: 'LANGUAGES' }, { isBack: true })}
          onPracticeMixedCompilation={(langDecks) =>
            navigateVocabView(
              {
                kind: 'VIRTUAL_COLLECTION',
                title: `${lang} — Mixed Compilation`,
                subtitle: `All ${langDecks.reduce((s, d) => s + d.entries.length, 0)} words across ${lang} levels`,
                decks: langDecks,
                backLanguage: lang,
                slug: 'mixed',
              },
              { nextSubTab: 'RECALL' }
            )
          }
          onOpenImportModal={onOpenImportModal}
          onOpenFolder={(folderId, includeSubfolders) => {
            resetDetailFilters();
            navigateVocabView(
              {
                kind: 'FOLDER_DETAIL',
                language: lang,
                folderId,
                includeSubfolders,
              },
              { nextSubTab: 'WORDS' }
            );
          }}
          onOpenTagFilter={(tag, langDecks) => {
            setDeckSearch('');
            setSelectedCategoryFilter('');
            setSelectedPosFilter('');
            setSelectedTagFilter(tag);
            navigateVocabView(
              {
                kind: 'VIRTUAL_COLLECTION',
                title: `${lang} — #${tag}`,
                subtitle: `Tagged words across ${lang} decks`,
                decks: langDecks,
                backLanguage: lang,
                slug: 'tag',
                tagFilter: tag,
              },
              { nextSubTab: 'WORDS' }
            );
          }}
          onConsolidateMicroFolders={() => onConsolidateSmallSubfolders?.(lang)}
          onOpenAiCategorize={() =>
            setCatModalState({
              language: lang,
              initialTab: 'ORGANIZER',
              subcategorizeParentFolderId: null,
            })
          }
          onOpenDiscardedManager={() =>
            setCatModalState({
              language: lang,
              initialTab: 'DISCARDED',
              subcategorizeParentFolderId: null,
            })
          }
          onOpenAiSubcategorize={(folderId) =>
            setCatModalState({
              language: lang,
              initialTab: 'ORGANIZER',
              subcategorizeParentFolderId: folderId,
            })
          }
          onCreateFolderPath={(rawPath, description, parentFolderId) =>
            onUpsertFolderPath(lang, rawPath, description, parentFolderId)
          }
          onRenameFolder={onRenameFolder}
          onDeleteFolder={onDeleteFolder}
          onOpenDeck={(deckId, subTab) =>
            navigateVocabView(
              { kind: 'DECK_DETAIL', language: lang, deckId },
              { nextSubTab: subTab }
            )
          }
        />
        {categorizationModal}
        {confirmationModals}
      </>
    );
  }

  return (
    <>
      <VocabularyLanguagesHomeView
        englishVariant={englishVariant}
        onChangeEnglishVariant={onChangeEnglishVariant}
        headwordInbox={headwordInbox}
        onOpenHeadwordInbox={onOpenHeadwordInbox}
        allQueueItemsCount={allQueueItems.length}
        totalDueAcrossAll={totalDueAcrossAll}
        languageStats={languageStats}
        globalSearch={globalSearch}
        onChangeGlobalSearch={setGlobalSearch}
        globalSearchHits={globalSearchHits}
        onReviewAllDue={() =>
          navigateVocabView(
            {
              kind: 'VIRTUAL_COLLECTION',
              title: 'Cross-Language Active Recall',
              subtitle: `${totalDueAcrossAll} due/new words across ${languageStats.length} language(s)`,
              decks,
              slug: 'due',
            },
            { nextSubTab: 'RECALL' }
          )
        }
        onOpenImportModal={onOpenImportModal}
        onOpenLanguageLevels={(language) => navigateVocabView({ kind: 'LEVELS', language })}
        renderWordCard={renderWordCard}
      />
      {confirmationModals}
    </>
  );
};

export default VocabularyHubTab;
