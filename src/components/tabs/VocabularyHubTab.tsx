import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useTheme } from '../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../theme/colors';
import {
  FlashcardSrsState,
  HeadwordQueueItem,
  LanguageWordOfTheDayState,
  RecentVocabularyLookupItem,
  SrsRating,
  VocabMeaningDisplayMode,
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
import { VocabularyTopicsHubView } from '../VocabularyCategoryBrowser';
import { VocabularyWordCard } from './vocab/VocabularyWordCard';
import { VocabularyWordDetailView } from './vocab/VocabularyWordDetailView';
import { VocabularyRecentAndSavedView } from './vocab/VocabularyRecentAndSavedView';
import {
  DeckDetailView,
  FolderDetailView,
  VirtualCollectionView,
} from './vocab/VocabularyDetailViews';
import { type VocabStatusFilter } from './vocab/VocabularyFilterToolbar';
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
  vocabMeaningModes?: Record<string, VocabMeaningDisplayMode>;
  headwordInbox: HeadwordQueueItem[];
  wotdStates: Record<string, LanguageWordOfTheDayState>;
  recentVocabLookups?: Record<string, RecentVocabularyLookupItem[]>;
  onChangeEnglishVariant: (variant: string) => void;
  onChangeVocabMeaningMode?: (language: string, mode: VocabMeaningDisplayMode) => void;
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
  }) => Promise<CategorizationApplyOutcome | null> | CategorizationApplyOutcome | null;
  onRemoveCategorizationExclusion: (exclusionId: string) => void;
  onClearLanguageCategorizationExclusions: (language: string) => void;
  onConsolidateSmallSubfolders?: (language: string) => Promise<unknown> | void;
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
  vocabMeaningModes = {},
  headwordInbox,
  wotdStates,
  recentVocabLookups = {},
  onChangeEnglishVariant,
  onChangeVocabMeaningMode,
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
  onSaveRecentVocabLookups,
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
  // [DEPRECATED 2026-12-05] Reason: Replaced starredOnly + showAllFilterTags with statusFilter + modal filter sheet. Restore if: inline toggle is desired.
  const [statusFilter, setStatusFilter] = useState<VocabStatusFilter>('ALL');
  const [selectedCategoryFilter, setSelectedCategoryFilter] = useState<string>('');
  const [selectedPosFilter, setSelectedPosFilter] = useState<string>('');
  // [DEPRECATED 2026-12-05] Reason: Tag-filter state retired along with #Tags filter UI. Kept empty-initialized for safe state shape compatibility. Restore if: tag-chip filtering returns.
  const [selectedTagFilter, setSelectedTagFilter] = useState<string>('');
  const [wotdHistoryOpen, setWotdHistoryOpen] = useState<boolean>(false);
  const [hideMeanings, setHideMeanings] = useState<boolean>(false);
  const [showPreviewsInList, setShowPreviewsInList] = useState<boolean>(false);
  const [wordOriginStack, setWordOriginStack] = useState<HubView[]>([]);
  // [DEPRECATED 2026-12-04] Reason: pendingDeleteWordId moved inside dedicated VocabularyWordDetailView. Restore if: inline list delete returns.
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
      return `${deckSearch.trim()}|${statusFilter}|${selectedCategoryFilter}|${selectedPosFilter}|${selectedTagFilter}`;
    }
    return '';
  }, [
    view.kind,
    globalSearch,
    deckSubTab,
    deckSearch,
    statusFilter,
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
  const wordOriginStackRef = useRef(wordOriginStack);
  wordOriginStackRef.current = wordOriginStack;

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
        if (viewRef.current.kind === 'WORD_DETAIL') {
          const stack = wordOriginStackRef.current;
          const top = stack[stack.length - 1];
          if (top && getVocabRouteKey(top, targetSubTab) === targetKey) {
            setWordOriginStack((prev) => prev.slice(0, -1));
          }
        }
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
    setStatusFilter('ALL');
    setSelectedCategoryFilter('');
    setSelectedPosFilter('');
    setSelectedTagFilter('');
    setDeckSearch('');
    setHideMeanings(false);
  }, []);

  const handleBackFromWordDetail = useCallback(() => {
    const stack = wordOriginStackRef.current;
    if (stack.length > 0) {
      const origin = stack[stack.length - 1];
      setWordOriginStack((prev) => prev.slice(0, -1));
      if (origin.kind === 'VIRTUAL_COLLECTION' && origin.slug === 'tag') {
        setSelectedTagFilter(origin.tagFilter || '');
      }
      const nextSubTab =
        origin.kind === 'DECK_DETAIL' ||
        origin.kind === 'FOLDER_DETAIL' ||
        origin.kind === 'VIRTUAL_COLLECTION'
          ? 'WORDS'
          : undefined;
      navigateVocabView(origin, { isBack: true, nextSubTab });
      return;
    }
    const cur = viewRef.current;
    if (cur.kind === 'WORD_DETAIL') {
      const hasDeck = decksRef.current.some((d) => d.id === cur.deckId);
      navigateVocabView(
        hasDeck
          ? { kind: 'DECK_DETAIL', language: cur.language, deckId: cur.deckId }
          : { kind: 'LEVELS', language: cur.language },
        { isBack: true }
      );
    }
  }, [navigateVocabView]);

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
        handleBackFromWordDetail();
        return true;
      }
      if (view.kind === 'TOPICS' || view.kind === 'RECENT_AND_SAVED') {
        navigateVocabView({ kind: 'LEVELS', language: view.language }, { isBack: true });
        return true;
      }
      if (view.kind === 'FOLDER_DETAIL') {
        resetDetailFilters();
        const topOrigin = wordOriginStackRef.current[wordOriginStackRef.current.length - 1];
        if (topOrigin?.kind === 'WORD_DETAIL') {
          setWordOriginStack((prev) => prev.slice(0, -1));
          navigateVocabView(topOrigin, { isBack: true });
          return true;
        }
        const currentFolder = vocabFolders.find((f) => f.id === view.folderId);
        if (currentFolder?.parentId) {
          navigateVocabView(
            {
              kind: 'FOLDER_DETAIL',
              language: view.language,
              folderId: currentFolder.parentId,
              includeSubfolders: true,
            },
            { isBack: true, nextSubTab: 'WORDS' }
          );
        } else {
          navigateVocabView({ kind: 'TOPICS', language: view.language }, { isBack: true });
        }
        return true;
      }
      if (view.kind === 'DECK_DETAIL') {
        resetDetailFilters();
        navigateVocabView({ kind: 'LEVELS', language: view.language }, { isBack: true });
        return true;
      }
      if (view.kind === 'VIRTUAL_COLLECTION') {
        resetDetailFilters();
        const topOrigin = wordOriginStackRef.current[wordOriginStackRef.current.length - 1];
        if (topOrigin?.kind === 'WORD_DETAIL') {
          setWordOriginStack((prev) => prev.slice(0, -1));
          navigateVocabView(topOrigin, { isBack: true });
          return true;
        }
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
  }, [
    registerBackHandler,
    catModalState,
    globalSearch,
    view,
    vocabFolders,
    navigateVocabView,
    resetDetailFilters,
    handleBackFromWordDetail,
  ]);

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

  const handleRecordVocabLookup = useCallback(
    (language: string, deckId: string, entry: VocabularyEntry) => {
      if (!onSaveRecentVocabLookups) return;
      const next = VocabularyEngine.recordRecentVocabularyLookup(
        recentVocabLookups,
        language,
        deckId,
        entry
      );
      if (next !== recentVocabLookups) {
        onSaveRecentVocabLookups(next);
      }
    },
    [recentVocabLookups, onSaveRecentVocabLookups]
  );

  const handleClearRecentLookups = useCallback(
    (language: string) => {
      if (!onSaveRecentVocabLookups) return;
      const next = VocabularyEngine.clearRecentVocabularyLookupsForLanguage(
        recentVocabLookups,
        language
      );
      if (next !== recentVocabLookups) {
        onSaveRecentVocabLookups(next);
      }
    },
    [recentVocabLookups, onSaveRecentVocabLookups]
  );

  const handleDeleteWord = useCallback(
    (deckId: string, entryId: string) => {
      const nextDecks = decks.map((d) =>
        d.id === deckId
          ? { ...d, entries: d.entries.filter((e) => e.id !== entryId), updatedAt: Date.now() }
          : d
      );
      onUpdateDecks(nextDecks);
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

  const activeRecentLookups = useMemo(() => {
    if (!activeLangForTree) return [];
    return recentVocabLookups[activeLangForTree.trim().toLowerCase()] || [];
  }, [activeLangForTree, recentVocabLookups]);

  const activeFavouritesCount = useMemo(() => {
    if (!activeLangForTree) return 0;
    const seen = new Set<string>();
    for (const d of activeLangDecks) {
      for (const e of d.entries) {
        if (!e.isBookmarked) continue;
        seen.add(`${e.word.trim().toLowerCase()}::${e.id}`);
      }
    }
    return seen.size;
  }, [activeLangForTree, activeLangDecks]);

  const handleOpenWordDetail = useCallback(
    (deckId: string, entry: VocabularyEntry) => {
      const deckLang = decks.find((d) => d.id === deckId)?.language || '';
      const lang = (entry.language || deckLang || activeLangForTree || 'English').trim() || 'English';
      handleRecordVocabLookup(lang, deckId, entry);
      setWordOriginStack((prev) => [...prev, viewRef.current]);
      navigateVocabView({
        kind: 'WORD_DETAIL',
        language: lang,
        deckId,
        entryId: entry.id,
      });
    },
    [decks, activeLangForTree, handleRecordVocabLookup, navigateVocabView]
  );

  const getBackLabelForWordOrigin = useCallback(
    (origin: HubView | undefined): string => {
      if (!origin) return 'Back to Deck';
      switch (origin.kind) {
        case 'LANGUAGES':
          return globalSearch.trim() ? 'Back to Search' : 'Back to Hub';
        case 'LEVELS':
          return `Back to ${origin.language}`;
        case 'TOPICS':
          return 'Back to Topics';
        case 'RECENT_AND_SAVED':
          return origin.mode === 'FAVOURITES' ? 'Back to Favourites' : 'Back to Recent';
        case 'DECK_DETAIL':
          return 'Back to Deck';
        case 'FOLDER_DETAIL':
          return 'Back to Topic';
        case 'VIRTUAL_COLLECTION':
          if (origin.slug === 'tag' && origin.tagFilter) return `Back to #${origin.tagFilter}`;
          return origin.slug === 'due' ? 'Back to Due' : 'Back to Mixed';
        case 'WORD_DETAIL':
        default:
          return 'Back to Deck';
      }
    },
    [globalSearch]
  );

  // [DEPRECATED 2026-12-04] Reason: Inline list card tag/folder filter props replaced by compact VocabularyWordCard row + VocabularyWordDetailView.
  const applyHideMeaningsInList =
    hideMeanings &&
    (view.kind === 'DECK_DETAIL' ||
      view.kind === 'FOLDER_DETAIL' ||
      view.kind === 'VIRTUAL_COLLECTION');

  const activeMeaningMode: VocabMeaningDisplayMode =
    (activeLangForTree ? vocabMeaningModes[activeLangForTree.trim().toLowerCase()] : undefined) ||
    'TARGET_MEANING';

  const matchesStatusFilter = useCallback(
    (deckId: string, entry: VocabularyEntry): boolean => {
      if (statusFilter === 'ALL') return true;
      if (statusFilter === 'BOOKMARKED') return entry.isBookmarked;
      const st = SpacedRepetitionEngine.statusOf(srsByDeck[deckId]?.[entry.id]);
      if (statusFilter === 'DUE') return st === 'DUE' || st === 'NEW';
      if (statusFilter === 'NEW') return st === 'NEW';
      if (statusFilter === 'MASTERED') return st === 'MASTERED';
      return true;
    },
    [statusFilter, srsByDeck]
  );

  const renderWordCard = useCallback(
    (deckId: string, entry: VocabularyEntry, showDeckLabel?: string) => {
      const srsStatus = SpacedRepetitionEngine.statusOf(srsByDeck[deckId]?.[entry.id]);
      const langKey = (entry.language || activeLangForTree || 'English').trim().toLowerCase();
      const entryMeaningMode = vocabMeaningModes[langKey] || activeMeaningMode;
      return (
        <VocabularyWordCard
          key={`${deckId}-${entry.id}`}
          deckId={deckId}
          entry={entry}
          srsStatus={srsStatus}
          hideMeanings={applyHideMeaningsInList}
          showPreviewsInList={showPreviewsInList}
          meaningDisplayMode={entryMeaningMode}
          showDeckLabel={showDeckLabel}
          onOpenWordDetail={handleOpenWordDetail}
          onToggleBookmark={handleToggleWordBookmark}
          onRecordLookup={(dId, ent) =>
            handleRecordVocabLookup(ent.language || activeLangForTree || 'English', dId, ent)
          }
        />
      );
    },
    [
      srsByDeck,
      applyHideMeaningsInList,
      showPreviewsInList,
      vocabMeaningModes,
      activeMeaningMode,
      activeLangForTree,
      handleOpenWordDetail,
      handleToggleWordBookmark,
      handleRecordVocabLookup,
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
      const p = VocabularyEngine.normalizePosLabel(e.partOfSpeech || '');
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
      .filter((e) => matchesStatusFilter(selectedDeck.id, e))
      .filter(
        (e) =>
          !selectedCategoryFilter ||
          (e.glossaryDetails?.categoryLabel || '').trim().toLowerCase() ===
            selectedCategoryFilter.toLowerCase()
      )
      .filter(
        (e) =>
          !selectedPosFilter ||
          VocabularyEngine.normalizePosLabel(e.partOfSpeech || '').toLowerCase() ===
            selectedPosFilter.toLowerCase()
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
    matchesStatusFilter,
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
      .map((entry) => ({
        entry,
        deckId:
          compiledCustomFolder.sourceDeckIdByEntryId[entry.id] ||
          compiledCustomFolder.virtualDeck.id,
        deckTitle: compiledCustomFolder.sourceDeckTitleByEntryId[entry.id] || '',
      }))
      .filter(({ deckId, entry }) => matchesStatusFilter(deckId, entry))
      .filter(
        ({ entry: e }) =>
          !selectedCategoryFilter ||
          (e.glossaryDetails?.categoryLabel || '').trim().toLowerCase() ===
            selectedCategoryFilter.toLowerCase()
      )
      .filter(
        ({ entry: e }) =>
          !selectedPosFilter ||
          VocabularyEngine.normalizePosLabel(e.partOfSpeech || '').toLowerCase() ===
            selectedPosFilter.toLowerCase()
      )
      .filter(
        ({ entry: e }) =>
          !selectedTagFilter ||
          extractVocabTags(e.glossaryDetails).some(
            (t) => t.toLowerCase() === selectedTagFilter.toLowerCase()
          )
      )
      .filter(
        ({ entry: e }) =>
          !q ||
          e.word.toLowerCase().includes(q) ||
          e.meaning.toLowerCase().includes(q) ||
          e.translation.toLowerCase().includes(q) ||
          (e.glossaryDetails?.categoryLabel || '').toLowerCase().includes(q) ||
          extractVocabTags(e.glossaryDetails).some((t) => t.toLowerCase().includes(q))
      );
  }, [
    compiledCustomFolder,
    deckSearch,
    matchesStatusFilter,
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
    statusFilter,
    onChangeStatusFilter: setStatusFilter,
    hideMeanings,
    onToggleHideMeanings: () => setHideMeanings((v) => !v),
    showPreviewsInList,
    onToggleShowPreviewsInList: () => setShowPreviewsInList((v) => !v),
    selectedCategoryFilter,
    onChangeCategoryFilter: setSelectedCategoryFilter,
    selectedTagFilter,
    onChangeTagFilter: setSelectedTagFilter,
    selectedPosFilter,
    onChangePosFilter: setSelectedPosFilter,
    onClearAllFilters: resetDetailFilters,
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
      .filter((it) => matchesStatusFilter(it.deckId, it.entry))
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
            const topOrigin = wordOriginStackRef.current[wordOriginStackRef.current.length - 1];
            if (topOrigin?.kind === 'WORD_DETAIL') {
              setWordOriginStack((prev) => prev.slice(0, -1));
              navigateVocabView(topOrigin, { isBack: true });
              return;
            }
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
    const currentFolder = vocabFolders.find((f) => f.id === view.folderId);
    const parentFolder = currentFolder?.parentId
      ? vocabFolders.find((f) => f.id === currentFolder.parentId)
      : undefined;
    return (
      <>
        <FolderDetailView
          language={view.language}
          folderId={view.folderId}
          includeSubfolders={view.includeSubfolders}
          compiledCustomFolder={compiledCustomFolder}
          activeFolderTree={activeFolderTree}
          filteredCustomFolderItems={filteredCustomFolderItems}
          parentFolderName={parentFolder?.name}
          onOpenSubfolder={(childFolderId) => {
            resetDetailFilters();
            navigateVocabView(
              {
                kind: 'FOLDER_DETAIL',
                language: view.language,
                folderId: childFolderId,
                includeSubfolders: true,
              },
              { nextSubTab: 'WORDS' }
            );
          }}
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
            const topOrigin = wordOriginStackRef.current[wordOriginStackRef.current.length - 1];
            if (topOrigin?.kind === 'WORD_DETAIL') {
              setWordOriginStack((prev) => prev.slice(0, -1));
              navigateVocabView(topOrigin, { isBack: true });
              return;
            }
            if (parentFolder) {
              navigateVocabView(
                {
                  kind: 'FOLDER_DETAIL',
                  language: view.language,
                  folderId: parentFolder.id,
                  includeSubfolders: true,
                },
                { isBack: true, nextSubTab: 'WORDS' }
              );
            } else {
              navigateVocabView({ kind: 'TOPICS', language: view.language }, { isBack: true });
            }
          }}
          {...sharedFilterProps}
        />
        {categorizationModal}
        {confirmationModals}
      </>
    );
  }

  if (view.kind === 'TOPICS' && activeFolderTree && activeQueueStats) {
    const lang = view.language;
    return (
      <>
        <VocabularyTopicsHubView
          language={lang}
          folderTree={activeFolderTree}
          queueStats={activeQueueStats}
          consolidationPreview={activeConsolidationPreview}
          // [DEPRECATED 2026-12-05] Reason: Unbounded #Tags filter strip removed from Topics Hub. Restore if: tag-chip filtering returns.
          onBackToLanguage={() => navigateVocabView({ kind: 'LEVELS', language: lang }, { isBack: true })}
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
        />
        {categorizationModal}
        {confirmationModals}
      </>
    );
  }

  if (view.kind === 'RECENT_AND_SAVED') {
    const lang = view.language;
    return (
      <>
        <VocabularyRecentAndSavedView
          language={lang}
          mode={view.mode}
          meaningDisplayMode={activeMeaningMode}
          langDecks={activeLangDecks}
          allDecks={decks}
          recentLookups={activeRecentLookups}
          onBack={() => navigateVocabView({ kind: 'LEVELS', language: lang }, { isBack: true })}
          onSwitchMode={(nextMode) =>
            navigateVocabView(
              { kind: 'RECENT_AND_SAVED', language: lang, mode: nextMode },
              { replaceHash: true }
            )
          }
          onClearRecent={() => handleClearRecentLookups(lang)}
          onPracticeFavourites={(favItems) => {
            const entriesByDeck = new Map<string, { deck: VocabularyDeck; entries: VocabularyEntry[] }>();
            for (const { deck, entry } of favItems) {
              const bucket = entriesByDeck.get(deck.id) || { deck, entries: [] };
              bucket.entries.push(entry);
              entriesByDeck.set(deck.id, bucket);
            }
            const favDecks = Array.from(entriesByDeck.values()).map(({ deck, entries }) => ({
              ...deck,
              entries,
            }));
            resetDetailFilters();
            navigateVocabView(
              {
                kind: 'VIRTUAL_COLLECTION',
                title: `${lang} — Favourites`,
                subtitle: `${favItems.length} starred word(s) across ${lang}`,
                decks: favDecks,
                backLanguage: lang,
                slug: 'mixed',
              },
              { nextSubTab: 'RECALL' }
            );
          }}
          onRecordLookup={(dId, ent) => handleRecordVocabLookup(lang, dId, ent)}
          renderWordCard={renderWordCard}
        />
        {confirmationModals}
      </>
    );
  }

  if (view.kind === 'WORD_DETAIL') {
    const targetDeck = selectedDeck;
    const targetEntry = targetDeck?.entries.find((e) => e.id === view.entryId) || null;
    const backLabel = getBackLabelForWordOrigin(wordOriginStack[wordOriginStack.length - 1]);

    if (!targetDeck || !targetEntry) {
      return (
        <div
          className="border p-6 text-center space-y-3"
          style={{
            ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
            backgroundColor: colors.surfaceVariant,
          }}
        >
          <p className="text-sm font-bold" style={{ color: colors.inkBold }}>
            Word entry not found
          </p>
          <p className="text-xs" style={{ color: colors.muted }}>
            This entry may have been removed or moved to another deck.
          </p>
          <button
            type="button"
            onClick={handleBackFromWordDetail}
            className="px-4 py-2 min-h-[44px] border text-xs font-bold"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            {backLabel}
          </button>
        </div>
      );
    }

    const srsState = srsByDeck[targetDeck.id]?.[targetEntry.id];
    const srsStatus = SpacedRepetitionEngine.statusOf(srsState);
    const linkedFolderIds =
      activeFolderTree?.entryFolderIdsByEntryId.get(targetEntry.id) || targetEntry.folderIds || [];

    return (
      <>
        <VocabularyWordDetailView
          language={view.language}
          deck={targetDeck}
          entry={targetEntry}
          englishVariant={englishVariant}
          srsState={srsState}
          srsStatus={srsStatus}
          backLabel={backLabel}
          linkedFolderIds={linkedFolderIds}
          folderBreadcrumbById={folderBreadcrumbById}
          canRemoveTag={Boolean(onRemoveEntryTag)}
          onBack={handleBackFromWordDetail}
          onToggleBookmark={handleToggleWordBookmark}
          onDeleteWord={(dId, eId) => {
            handleDeleteWord(dId, eId);
            handleBackFromWordDetail();
          }}
          onRateEntry={handleRateEntry}
          onOpenFolder={(folderId) => {
            setWordOriginStack((prev) => [...prev, view]);
            resetDetailFilters();
            navigateVocabView(
              {
                kind: 'FOLDER_DETAIL',
                language: view.language,
                folderId,
                includeSubfolders: true,
              },
              { nextSubTab: 'WORDS' }
            );
          }}
          onRequestUnlinkFolder={setPendingUnlinkTarget}
          // [DEPRECATED 2026-12-05] Reason: #Tag pills on Word Detail are display-only; tapping no longer opens tag-filtered collection. Restore if: clickable tag filtering returns.
          onRequestRemoveTag={setPendingRemoveTagTarget}
        />
        {confirmationModals}
      </>
    );
  }

  if (view.kind === 'DECK_DETAIL' && selectedDeck) {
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

  if (view.kind === 'LEVELS' || view.kind === 'TOPICS') {
    const lang = view.language;
    return (
      <>
        <VocabularyLevelsView
          language={lang}
          decks={decks}
          srsByDeck={srsByDeck}
          englishVariant={englishVariant}
          onChangeEnglishVariant={onChangeEnglishVariant}
          meaningDisplayMode={activeMeaningMode}
          onChangeMeaningDisplayMode={(mode) => onChangeVocabMeaningMode?.(lang, mode)}
          latestRecentLookup={activeRecentLookups[0] || null}
          headwordInboxCount={headwordInbox.length}
          onOpenHeadwordInbox={onOpenHeadwordInbox}
          recentCount={activeRecentLookups.length}
          favouritesCount={activeFavouritesCount}
          wotdResolution={wotdResolution}
          wotdHistoryOpen={wotdHistoryOpen}
          onToggleWotdHistory={() => setWotdHistoryOpen((v) => !v)}
          onCycleWotd={handleCycleWotd}
          onRecordWotdLookup={(dId, ent) => handleRecordVocabLookup(lang, dId, ent)}
          onToggleWotdBookmark={handleToggleWordBookmark}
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
          onOpenTopicsHub={() => navigateVocabView({ kind: 'TOPICS', language: lang })}
          onOpenRecent={() =>
            navigateVocabView({ kind: 'RECENT_AND_SAVED', language: lang, mode: 'RECENT' })
          }
          onOpenFavourites={() =>
            navigateVocabView({ kind: 'RECENT_AND_SAVED', language: lang, mode: 'FAVOURITES' })
          }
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
          onOpenDeck={(deckId, subTab) =>
            navigateVocabView(
              { kind: 'DECK_DETAIL', language: lang, deckId },
              { nextSubTab: subTab }
            )
          }
          onOpenWotdEntry={handleOpenWordDetail}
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
