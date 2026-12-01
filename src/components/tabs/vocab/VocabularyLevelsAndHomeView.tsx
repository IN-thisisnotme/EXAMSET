import React from 'react';
import {
  ArrowLeft,
  BookOpen,
  Calendar,
  Flame,
  Folder,
  Globe,
  Inbox,
  Layers,
  Plus,
  RefreshCw,
  Search,
  Sparkles,
  Trash2,
  Volume2,
} from 'lucide-react';
import { useTheme } from '../../../theme/ThemeProvider';
import {
  FlashcardSrsState,
  HeadwordQueueItem,
  VocabularyDeck,
  VocabularyEntry,
  VocabularyLevelCode,
} from '../../../types/phase4';
import { resolveSpeechLocale, speakText } from '../../../utils/browserSpeech';
import { SpacedRepetitionEngine } from '../../../utils/spacedRepetitionEngine';
import {
  FOLDER_LEVEL_CODES,
  getLevelDescriptor,
  VocabularyEngine,
  WOTD_MIN_WORDS_THRESHOLD,
} from '../../../utils/vocabularyEngine';
import { type CompiledVocabularyFolderTree } from '../../../utils/vocabularyFolderTree';
import {
  type CategorizationQueueStats,
  type MicroFolderConsolidationPreview,
} from '../../../utils/vocabularyCategorizationEngine';
import { VocabularyCategoryBrowser } from '../../VocabularyCategoryBrowser';
import { VocabQueueEntry } from '../../VocabularyRecallView';

export interface VocabularyLevelsViewProps {
  language: string;
  decks: VocabularyDeck[];
  srsByDeck: Record<string, Record<string, FlashcardSrsState>>;
  wotdResolution: ReturnType<typeof VocabularyEngine.resolveWordOfTheDay> | null;
  wotdHistoryOpen: boolean;
  onToggleWotdHistory: () => void;
  onCycleWotd: (language: string) => void;
  activeFolderTree: CompiledVocabularyFolderTree | null;
  activeQueueStats: CategorizationQueueStats | null;
  activeConsolidationPreview: MicroFolderConsolidationPreview | null;
  activeTagsWithCounts: Array<{ tag: string; count: number }>;
  pendingDeleteDeckId: string | null;
  onArmDeleteDeck: (deckId: string) => void;
  onConfirmDeleteDeck: (deckId: string) => void;
  onBackToLanguages: () => void;
  onPracticeMixedCompilation: (langDecks: VocabularyDeck[]) => void;
  onOpenImportModal: (language: string) => void;
  onOpenFolder: (folderId: string, includeSubfolders: boolean) => void;
  onOpenTagFilter: (tag: string, langDecks: VocabularyDeck[]) => void;
  onConsolidateMicroFolders?: () => void;
  onOpenAiCategorize: () => void;
  onOpenDiscardedManager: () => void;
  onOpenAiSubcategorize: (folderId: string) => void;
  onCreateFolderPath: (rawPath: string, description: string, parentFolderId: string | null) => void;
  onRenameFolder: (folderId: string, newName: string, description: string) => void;
  onDeleteFolder: (folderId: string) => void;
  onOpenDeck: (deckId: string, subTab: 'WORDS' | 'RECALL') => void;
}

export const VocabularyLevelsView: React.FC<VocabularyLevelsViewProps> = ({
  language,
  decks,
  srsByDeck,
  wotdResolution,
  wotdHistoryOpen,
  onToggleWotdHistory,
  onCycleWotd,
  activeFolderTree,
  activeQueueStats,
  activeConsolidationPreview,
  activeTagsWithCounts,
  pendingDeleteDeckId,
  onArmDeleteDeck,
  onConfirmDeleteDeck,
  onBackToLanguages,
  onPracticeMixedCompilation,
  onOpenImportModal,
  onOpenFolder,
  onOpenTagFilter,
  onConsolidateMicroFolders,
  onOpenAiCategorize,
  onOpenDiscardedManager,
  onOpenAiSubcategorize,
  onCreateFolderPath,
  onRenameFolder,
  onDeleteFolder,
  onOpenDeck,
}) => {
  const { colors } = useTheme();
  const langDecks = decks.filter(
    (d) => d.language.trim().toLowerCase() === language.trim().toLowerCase()
  );
  const levelBuckets = new Map<VocabularyLevelCode, VocabularyDeck[]>();
  for (const code of [
    ...FOLDER_LEVEL_CODES,
    'MIXED' as VocabularyLevelCode,
    'CUSTOM' as VocabularyLevelCode,
  ]) {
    const matching = langDecks.filter((d) => d.levelCode === code);
    if (matching.length > 0 || FOLDER_LEVEL_CODES.includes(code)) {
      levelBuckets.set(code, matching);
    }
  }

  return (
    <div className="space-y-5">
      <div
        className="p-4 rounded-xl border es-scroll-row min-w-0 max-w-full justify-between gap-3"
        style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
      >
        <div className="flex items-center gap-3 flex-shrink-0">
          <button
            type="button"
            onClick={onBackToLanguages}
            className="flex items-center gap-1 px-3 py-1.5 rounded-lg border text-xs font-bold"
            style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
          >
            <ArrowLeft className="w-4 h-4" />
            All Languages
          </button>
          <div className="min-w-0">
            <h3 className="text-base font-black es-clamp-2" style={{ color: colors.inkBold }}>
              {language} Proficiency Folders
            </h3>
            <p className="text-xs es-scroll-x" style={{ color: colors.muted }}>
              {langDecks.length} deck(s) • Localized proficiency tracks &amp; daily spotlight
            </p>
          </div>
        </div>

        <div className="es-scroll-row min-w-0 max-w-full gap-2">
          {langDecks.length > 0 && (
            <button
              type="button"
              onClick={() => onPracticeMixedCompilation(langDecks)}
              className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg border text-xs font-bold"
              style={{
                backgroundColor: colors.tealLight,
                color: colors.tealDark,
                borderColor: colors.teal,
              }}
            >
              <Layers className="w-3.5 h-3.5" />
              Practice Mixed Compilation
            </button>
          )}
          <button
            type="button"
            onClick={() => onOpenImportModal(language)}
            className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-bold"
            style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
          >
            <Plus className="w-3.5 h-3.5" />
            Import {language} Words
          </button>
        </div>
      </div>

      {/* Word of the Day Card */}
      {wotdResolution && (
        <div
          className="p-4 rounded-xl border space-y-2.5"
          style={{ backgroundColor: colors.blueLight, borderColor: colors.teal }}
        >
          <div className="es-scroll-row min-w-0 max-w-full justify-between gap-2">
            <div className="flex items-center gap-2 text-xs font-black" style={{ color: colors.inkBold }}>
              <Calendar className="w-4 h-4" style={{ color: colors.teal }} />
              <span>
                Word of the Day ({language}) • UTC {wotdResolution.utcDateKey}
              </span>
            </div>

            {wotdResolution.unlocked && (
              <div className="flex items-center gap-1.5 text-xs">
                <button
                  type="button"
                  onClick={() =>
                    speakText(wotdResolution.entry!.word, {
                      lang: resolveSpeechLocale(language, wotdResolution.entry!.languageVariant),
                    })
                  }
                  className="flex items-center gap-1 px-2.5 py-1 rounded-lg border font-bold"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.tealDark,
                  }}
                >
                  <Volume2 className="w-3.5 h-3.5" />
                  Pronounce
                </button>
                <button
                  type="button"
                  onClick={() => onCycleWotd(language)}
                  className="flex items-center gap-1 px-2.5 py-1 rounded-lg border font-bold"
                  style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }}
                >
                  <RefreshCw className="w-3.5 h-3.5" />
                  Next Spotlight
                </button>
                <button
                  type="button"
                  onClick={onToggleWotdHistory}
                  className="px-2.5 py-1 rounded-lg border font-bold"
                  style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }}
                >
                  History ({wotdResolution.history.length})
                </button>
              </div>
            )}
          </div>

          {!wotdResolution.unlocked ? (
            <div className="space-y-1.5 text-xs">
              <p style={{ color: colors.ink }}>
                Daily spotlight unlocks once you save at least{' '}
                <strong>{WOTD_MIN_WORDS_THRESHOLD} unique words</strong> in {language} (currently{' '}
                <strong>
                  {wotdResolution.uniqueCount} / {WOTD_MIN_WORDS_THRESHOLD}
                </strong>
                ).
              </p>
              <div className="w-full h-2 rounded-full overflow-hidden" style={{ backgroundColor: colors.surface }}>
                <div
                  className="h-full"
                  style={{
                    width: `${Math.min(100, (wotdResolution.uniqueCount / WOTD_MIN_WORDS_THRESHOLD) * 100)}%`,
                    backgroundColor: colors.teal,
                  }}
                />
              </div>
            </div>
          ) : (
            wotdResolution.entry && (
              <div
                className="p-3.5 rounded-xl border space-y-1.5"
                style={{ backgroundColor: colors.surface, borderColor: colors.border }}
              >
                <div className="es-scroll-row min-w-0 max-w-full gap-2">
                  <span className="text-lg font-black" style={{ color: colors.inkBold }}>
                    {wotdResolution.entry.word}
                  </span>
                  {wotdResolution.entry.pronunciation && (
                    <span className="font-mono text-xs" style={{ color: colors.muted }}>
                      {wotdResolution.entry.pronunciation}
                    </span>
                  )}
                  <span className="text-[0.6875rem] font-bold" style={{ color: colors.tealDark }}>
                    Cycle #{wotdResolution.cycleNumber} ({wotdResolution.seenCount}/
                    {wotdResolution.uniqueCount} seen)
                  </span>
                </div>
                <p className="text-xs font-semibold" style={{ color: colors.ink }}>
                  {wotdResolution.entry.meaning}
                </p>
                {wotdResolution.entry.examples[0] && (
                  <p className="text-xs italic" style={{ color: colors.muted }}>
                    “{wotdResolution.entry.examples[0].sentence}”
                  </p>
                )}

                {wotdHistoryOpen && wotdResolution.history.length > 0 && (
                  <div
                    className="pt-2 mt-2 border-t text-[0.6875rem] space-y-1"
                    style={{ borderColor: colors.borderLight }}
                  >
                    <div className="font-bold" style={{ color: colors.muted }}>
                      Recent Spotlight History:
                    </div>
                    {wotdResolution.history.slice(0, 6).map((h) => (
                      <div key={`${h.utcDateKey}-${h.wordKey}`} className="flex justify-between">
                        <span className="font-bold" style={{ color: colors.inkBold }}>
                          {h.word}
                        </span>
                        <span style={{ color: colors.muted }}>{h.utcDateKey}</span>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )
          )}
        </div>
      )}

      {/* Topic Hierarchy Folders */}
      {activeFolderTree && activeQueueStats && (
        <VocabularyCategoryBrowser
          language={language}
          folderTree={activeFolderTree}
          queueStats={activeQueueStats}
          consolidationPreview={activeConsolidationPreview}
          tagsWithCounts={activeTagsWithCounts}
          onOpenFolder={onOpenFolder}
          onOpenTagFilter={(tag) => onOpenTagFilter(tag, langDecks)}
          onConsolidateMicroFolders={onConsolidateMicroFolders}
          onOpenAiCategorize={onOpenAiCategorize}
          onOpenDiscardedManager={onOpenDiscardedManager}
          onOpenAiSubcategorize={onOpenAiSubcategorize}
          onCreateFolderPath={onCreateFolderPath}
          onRenameFolder={onRenameFolder}
          onDeleteFolder={onDeleteFolder}
        />
      )}

      {/* Proficiency Level Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {Array.from(levelBuckets.entries()).map(([code, lvlDecks]) => {
          const desc = getLevelDescriptor(code, language);
          const totalWords = lvlDecks.reduce((s, d) => s + d.entries.length, 0);
          return (
            <div
              key={code}
              data-scroll-anchor={`vocab-level-${code}`}
              className="rounded-xl border p-4 space-y-3"
              style={{ backgroundColor: colors.surface, borderColor: colors.border }}
            >
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <Folder className="w-4 h-4" style={{ color: colors.teal }} />
                  <span className="text-sm font-black" style={{ color: colors.inkBold }}>
                    {desc.title}
                  </span>
                </div>
                <span
                  className="px-2 py-0.5 rounded text-[0.625rem] font-bold"
                  style={{ backgroundColor: colors.surfaceVariant, color: colors.ink }}
                >
                  {totalWords} words
                </span>
              </div>

              {lvlDecks.length === 0 ? (
                <p className="text-xs" style={{ color: colors.muted }}>
                  No decks yet in {desc.shortBadge}.
                </p>
              ) : (
                <div className="space-y-2">
                  {lvlDecks.map((deck) => {
                    const stats = SpacedRepetitionEngine.computeDeckStats(
                      deck.entries,
                      (e) => e.id,
                      srsByDeck[deck.id] || {}
                    );
                    return (
                      <div
                        key={deck.id}
                        data-scroll-anchor={`vocab-deck-${deck.id}`}
                        className="p-2.5 rounded-lg border space-y-2"
                        style={{
                          backgroundColor: colors.surfaceVariant,
                          borderColor: colors.borderLight,
                        }}
                      >
                        <div className="flex items-start justify-between gap-2">
                          <div>
                            <div className="text-xs font-bold es-clamp-2" style={{ color: colors.inkBold }}>
                              {deck.title}
                            </div>
                            <div className="text-[0.625rem] es-scroll-x" style={{ color: colors.muted }}>
                              {deck.entries.length} words • {stats.dueCount + stats.newCount} due/new •{' '}
                              {stats.masteredCount} mastered
                            </div>
                          </div>
                        </div>

                        <div className="flex items-center justify-between gap-1">
                          <div className="flex gap-1">
                            <button
                              type="button"
                              onClick={() => onOpenDeck(deck.id, 'WORDS')}
                              className="px-2.5 py-1.5 rounded text-[0.6875rem] font-bold min-h-[36px] focus-visible:outline-none focus-visible:ring-2"
                              style={{
                                backgroundColor: colors.primaryButtonBg,
                                color: colors.primaryButtonText,
                              }}
                            >
                              Open Deck
                            </button>
                            <button
                              type="button"
                              onClick={() => onOpenDeck(deck.id, 'RECALL')}
                              className="px-2.5 py-1.5 rounded border text-[0.6875rem] font-bold min-h-[36px] focus-visible:outline-none focus-visible:ring-2"
                              style={{
                                backgroundColor: colors.surface,
                                borderColor: colors.border,
                                color: colors.tealDark,
                              }}
                            >
                              Train SM-2
                            </button>
                          </div>

                          {pendingDeleteDeckId === deck.id ? (
                            <button
                              type="button"
                              onClick={() => onConfirmDeleteDeck(deck.id)}
                              className="px-2.5 py-1.5 rounded border text-[0.625rem] font-bold min-h-[36px] focus-visible:outline-none focus-visible:ring-2"
                              style={{
                                backgroundColor: colors.badgeDangerBg,
                                borderColor: colors.red,
                                color: colors.badgeDangerText,
                              }}
                            >
                              Confirm
                            </button>
                          ) : (
                            <button
                              type="button"
                              onClick={() => onArmDeleteDeck(deck.id)}
                              className="min-w-[40px] min-h-[40px] flex items-center justify-center rounded border focus-visible:outline-none focus-visible:ring-2"
                              style={{
                                backgroundColor: colors.surface,
                                borderColor: colors.border,
                                color: colors.red,
                              }}
                              title="Delete deck"
                              aria-label={`Delete deck ${deck.title}`}
                            >
                              <Trash2 className="w-3.5 h-3.5" />
                            </button>
                          )}
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
};

export interface VocabularyLanguagesHomeViewProps {
  englishVariant: string;
  onChangeEnglishVariant: (variant: string) => void;
  headwordInbox: HeadwordQueueItem[];
  onOpenHeadwordInbox: () => void;
  allQueueItemsCount: number;
  totalDueAcrossAll: number;
  languageStats: Array<{
    language: string;
    deckCount: number;
    totalWords: number;
    dueCount: number;
    masteredCount: number;
  }>;
  globalSearch: string;
  onChangeGlobalSearch: (q: string) => void;
  globalSearchHits: VocabQueueEntry[];
  onReviewAllDue: () => void;
  onOpenImportModal: (defaultLanguage?: string) => void;
  onOpenLanguageLevels: (language: string) => void;
  renderWordCard: (deckId: string, entry: VocabularyEntry, showDeckLabel?: string) => React.ReactNode;
}

export const VocabularyLanguagesHomeView: React.FC<VocabularyLanguagesHomeViewProps> = ({
  englishVariant,
  onChangeEnglishVariant,
  headwordInbox,
  onOpenHeadwordInbox,
  allQueueItemsCount,
  totalDueAcrossAll,
  languageStats,
  globalSearch,
  onChangeGlobalSearch,
  globalSearchHits,
  onReviewAllDue,
  onOpenImportModal,
  onOpenLanguageLevels,
  renderWordCard,
}) => {
  const { colors } = useTheme();

  return (
    <div className="space-y-5">
      <div
        className="p-4 sm:p-5 rounded-2xl border flex flex-col lg:flex-row lg:items-center justify-between gap-4"
        style={{
          background: colors.heroGradient,
          borderColor: colors.border,
          boxShadow: colors.cardShadow,
        }}
      >
        <div className="min-w-0">
          <h3
            className="text-base font-black flex items-center gap-2 tracking-tight"
            style={{ color: colors.inkBold }}
          >
            <Globe className="w-5 h-5 flex-shrink-0" style={{ color: colors.teal }} />
            <span className="es-clamp-2">Vocabulary Hub &amp; Active Recall Lexicon</span>
          </h3>
          <p className="text-xs mt-1 es-scroll-x" style={{ color: colors.muted }}>
            Organize vocabulary by Language → Proficiency Folder (CEFR / JLPT / HSK / TOPIK) with UTC Word of the Day, Headword Inbox &amp; SM-2 SRS.
          </p>
        </div>

        <div className="es-scroll-row min-w-0 max-w-full gap-2 text-xs">
          <div
            className="flex items-center gap-1 px-2 py-1 rounded-lg border"
            style={{ backgroundColor: colors.surface, borderColor: colors.border }}
          >
            <span className="font-bold text-[0.6875rem] mr-1" style={{ color: colors.muted }}>
              Variant:
            </span>
            {(['UK', 'US', 'Neutral'] as const).map((vr) => (
              <button
                key={vr}
                type="button"
                onClick={() => onChangeEnglishVariant(vr)}
                className="px-2 py-0.5 rounded font-bold text-[0.6875rem]"
                style={
                  englishVariant.toUpperCase() === vr.toUpperCase()
                    ? { backgroundColor: colors.teal, color: colors.onAccentText }
                    : { color: colors.ink }
                }
              >
                {vr}
              </button>
            ))}
          </div>

          <button
            type="button"
            onClick={onOpenHeadwordInbox}
            className="flex items-center gap-1.5 px-3 py-2 rounded-lg border font-bold"
            style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
          >
            <Inbox className="w-4 h-4" style={{ color: colors.teal }} />
            Headword Inbox ({headwordInbox.length})
          </button>

          {allQueueItemsCount > 0 && (
            <button
              type="button"
              onClick={onReviewAllDue}
              className="flex items-center gap-1.5 px-3 py-2 rounded-lg border font-bold"
              style={{
                backgroundColor: colors.tealLight,
                borderColor: colors.teal,
                color: colors.tealDark,
              }}
            >
              <Flame className="w-4 h-4" />
              Review All Due ({totalDueAcrossAll})
            </button>
          )}

          <button
            type="button"
            onClick={() => onOpenImportModal('English')}
            className="flex items-center gap-1.5 px-4 py-2 rounded-lg font-bold shadow-sm"
            style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
          >
            <Plus className="w-4 h-4" />
            Import Words
          </button>
        </div>
      </div>

      {/* Global Search */}
      <div className="relative">
        <Search
          className="w-4 h-4 absolute left-3.5 top-1/2 -translate-y-1/2"
          style={{ color: colors.muted }}
        />
        <input
          type="text"
          value={globalSearch}
          onChange={(e) => onChangeGlobalSearch(e.target.value)}
          placeholder="Search any word, definition, or translation across all language decks..."
          className="w-full pl-10 pr-4 py-2.5 rounded-xl border text-xs"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
            color: colors.inkBold,
          }}
        />
      </div>

      {/* Global Search Results OR Language Folders */}
      {globalSearch.trim() ? (
        <div className="space-y-3">
          <div className="text-xs font-bold" style={{ color: colors.muted }}>
            Search Results ({globalSearchHits.length})
          </div>
          {globalSearchHits.length === 0 ? (
            <div
              className="p-8 rounded-xl border text-center text-xs"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.muted,
              }}
            >
              No matching vocabulary entries found for “{globalSearch}”.
            </div>
          ) : (
            <div className="space-y-2.5">
              {globalSearchHits.map((hit) => renderWordCard(hit.deckId, hit.entry, hit.deckTitle))}
            </div>
          )}
        </div>
      ) : languageStats.length === 0 ? (
        <div
          className="p-10 rounded-xl border text-center space-y-3"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
        >
          <BookOpen className="w-10 h-10 mx-auto" style={{ color: colors.muted }} />
          <p className="text-sm font-bold" style={{ color: colors.inkBold }}>
            No vocabulary decks saved yet.
          </p>
          <button
            type="button"
            onClick={() => onOpenImportModal('English')}
            className="px-4 py-2 rounded-lg text-xs font-bold"
            style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
          >
            Import First Vocabulary Deck
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {languageStats.map((ls) => (
            <div
              key={ls.language}
              data-scroll-anchor={`vocab-lang-${ls.language}`}
              className="p-5 rounded-xl border space-y-4 transition"
              style={{ backgroundColor: colors.surface, borderColor: colors.border }}
            >
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2.5">
                  <div
                    className="p-2.5 rounded-xl"
                    style={{ backgroundColor: colors.tealLight, color: colors.tealDark }}
                  >
                    <Sparkles className="w-5 h-5" />
                  </div>
                  <div>
                    <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
                      {ls.language}
                    </h4>
                    <span className="text-xs" style={{ color: colors.muted }}>
                      {ls.deckCount} deck(s) • {ls.totalWords} words
                    </span>
                  </div>
                </div>
              </div>

              <div className="es-scroll-row min-w-0 max-w-full gap-2 text-[0.6875rem] font-bold">
                <span
                  className="px-2.5 py-1 rounded-lg"
                  style={{ backgroundColor: colors.blueLight, color: colors.inkBold }}
                >
                  {ls.dueCount} Due / New
                </span>
                <span
                  className="px-2.5 py-1 rounded-lg"
                  style={{ backgroundColor: colors.greenLight, color: colors.greenDark }}
                >
                  {ls.masteredCount} Mastered
                </span>
              </div>

              <button
                type="button"
                onClick={() => onOpenLanguageLevels(ls.language)}
                className="w-full py-2.5 rounded-lg text-xs font-bold transition"
                style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
              >
                Open {ls.language} Levels &amp; Word of the Day
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
