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
import { resolveCardSurfaceCss } from '../../../theme/colors';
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
  const { colors, tokens } = useTheme();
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
    <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingMdPx}px` }}>
      <div
        className="border es-scroll-row min-w-0 max-w-full justify-between gap-3 items-center"
        style={{
          ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
          backgroundColor: colors.surfaceVariant,
        }}
      >
        <div className="flex items-center gap-3 flex-shrink-0">
          <button
            type="button"
            onClick={onBackToLanguages}
            className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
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

        <div className="es-scroll-row min-w-0 max-w-full gap-2 items-center">
          {langDecks.length > 0 && (
            <button
              type="button"
              onClick={() => onPracticeMixedCompilation(langDecks)}
              className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.tealLight,
                color: colors.tealDark,
                borderColor: colors.teal,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Layers className="w-3.5 h-3.5" />
              Practice Mixed Compilation
            </button>
          )}
          <button
            type="button"
            onClick={() => onOpenImportModal(language)}
            className="flex items-center gap-1.5 px-3.5 py-2 min-h-[44px] text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.primaryButtonBg,
              color: colors.primaryButtonText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <Plus className="w-3.5 h-3.5" />
            Import {language} Words
          </button>
        </div>
      </div>

      {/* Word of the Day Card */}
      {wotdResolution && (
        <div
          className="border space-y-2.5"
          style={{
            ...resolveCardSurfaceCss(colors, tokens, {
              selected: true,
              highlightColor: colors.teal,
              includePadding: true,
            }),
            backgroundColor: colors.blueLight,
          }}
        >
          <div className="es-scroll-row min-w-0 max-w-full justify-between gap-2 items-center">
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
                  className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.tealDark,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Volume2 className="w-3.5 h-3.5" />
                  Pronounce
                </button>
                <button
                  type="button"
                  onClick={() => onCycleWotd(language)}
                  className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.ink,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <RefreshCw className="w-3.5 h-3.5" />
                  Next Spotlight
                </button>
                <button
                  type="button"
                  onClick={onToggleWotdHistory}
                  className="px-3 py-1.5 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.ink,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  History ({wotdResolution.history.length})
                </button>
              </div>
            )}
          </div>

          {!wotdResolution.unlocked ? (
            <div className="space-y-1.5 text-xs">
              <p
                className={tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'}
                style={{ color: colors.ink }}
              >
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
                    transition: `width ${tokens.motionMs(240)}ms ease`,
                  }}
                />
              </div>
            </div>
          ) : (
            wotdResolution.entry && (
              <div
                className="border space-y-1.5"
                style={{
                  ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
                }}
              >
                <div className="es-scroll-row min-w-0 max-w-full gap-2 items-center">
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
                <p
                  className={`text-xs font-semibold ${tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'}`}
                  style={{ color: colors.ink }}
                >
                  {wotdResolution.entry.meaning}
                </p>
                {wotdResolution.entry.examples[0] && (
                  <p
                    className={`text-xs italic ${tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'}`}
                    style={{ color: colors.muted }}
                  >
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
              className="border space-y-3"
              style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
            >
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <Folder className="w-4 h-4" style={{ color: colors.teal }} />
                  <span className="text-sm font-black" style={{ color: colors.inkBold }}>
                    {desc.title}
                  </span>
                </div>
                <span
                  className="px-2 py-0.5 text-[0.625rem] font-bold"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    color: colors.ink,
                    borderRadius: `${tokens.pillRadiusPx}px`,
                  }}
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
                        className="p-2.5 border space-y-2"
                        style={{
                          backgroundColor: colors.surfaceVariant,
                          borderColor: colors.borderLight,
                          borderRadius: `${tokens.controlRadiusPx}px`,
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
                          <div className="flex gap-1.5">
                            <button
                              type="button"
                              onClick={() => onOpenDeck(deck.id, 'WORDS')}
                              className="px-3 py-1.5 text-[0.6875rem] font-bold min-h-[44px] focus-visible:outline-none focus-visible:ring-2"
                              style={{
                                backgroundColor: colors.primaryButtonBg,
                                color: colors.primaryButtonText,
                                borderRadius: `${tokens.controlRadiusPx}px`,
                              }}
                            >
                              Open Deck
                            </button>
                            <button
                              type="button"
                              onClick={() => onOpenDeck(deck.id, 'RECALL')}
                              className="px-3 py-1.5 border text-[0.6875rem] font-bold min-h-[44px] focus-visible:outline-none focus-visible:ring-2"
                              style={{
                                backgroundColor: colors.surface,
                                borderColor: colors.border,
                                color: colors.tealDark,
                                borderRadius: `${tokens.controlRadiusPx}px`,
                              }}
                            >
                              Train SM-2
                            </button>
                          </div>

                          {pendingDeleteDeckId === deck.id ? (
                            <button
                              type="button"
                              onClick={() => onConfirmDeleteDeck(deck.id)}
                              className="px-3 py-1.5 border text-[0.625rem] font-bold min-h-[44px] focus-visible:outline-none focus-visible:ring-2"
                              style={{
                                backgroundColor: colors.badgeDangerBg,
                                borderColor: colors.red,
                                color: colors.badgeDangerText,
                                borderRadius: `${tokens.controlRadiusPx}px`,
                              }}
                            >
                              Confirm
                            </button>
                          ) : (
                            <button
                              type="button"
                              onClick={() => onArmDeleteDeck(deck.id)}
                              className="min-w-[44px] min-h-[44px] flex items-center justify-center border focus-visible:outline-none focus-visible:ring-2"
                              style={{
                                backgroundColor: colors.surface,
                                borderColor: colors.border,
                                color: colors.red,
                                borderRadius: `${tokens.controlRadiusPx}px`,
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
  const { colors, tokens } = useTheme();

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingMdPx}px` }}>
      <div
        className="p-4 sm:p-5 border flex flex-col lg:flex-row lg:items-center justify-between gap-4"
        style={{
          background: colors.heroGradient,
          borderColor: colors.border,
          borderRadius: `${tokens.cardRadiusPx}px`,
          boxShadow: tokens.cardElevationLevel > 0 ? colors.cardShadow : 'none',
        }}
      >
        <div className="min-w-0">
          <h3
            className="text-base font-black flex items-center gap-2 tracking-tight"
            style={{ color: colors.navyBannerText }}
          >
            <Globe className="w-5 h-5 flex-shrink-0" style={{ color: colors.navyBannerText }} />
            <span className="es-clamp-2">Vocabulary Hub &amp; Active Recall Lexicon</span>
          </h3>
          <p className="text-xs mt-1 es-scroll-x opacity-85" style={{ color: colors.navyBannerText }}>
            Organize vocabulary by Language → Proficiency Folder (CEFR / JLPT / HSK / TOPIK) with UTC Word of the Day, Headword Inbox &amp; SM-2 SRS.
          </p>
        </div>

        <div className="es-scroll-row min-w-0 max-w-full gap-2 text-xs items-center">
          <div
            className="flex items-center gap-1 px-2 py-1 border min-h-[44px]"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <span className="font-bold text-[0.6875rem] mr-1" style={{ color: colors.muted }}>
              Variant:
            </span>
            {(['UK', 'US', 'Neutral'] as const).map((vr) => (
              <button
                key={vr}
                type="button"
                onClick={() => onChangeEnglishVariant(vr)}
                className="px-2.5 py-1.5 min-h-[36px] font-bold text-[0.6875rem] focus-visible:outline-none focus-visible:ring-2"
                style={{
                  borderRadius: `${tokens.pillRadiusPx}px`,
                  ...(englishVariant.toUpperCase() === vr.toUpperCase()
                    ? { backgroundColor: colors.teal, color: colors.onAccentText }
                    : { color: colors.ink }),
                }}
              >
                {vr}
              </button>
            ))}
          </div>

          <button
            type="button"
            onClick={onOpenHeadwordInbox}
            className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <Inbox className="w-4 h-4" style={{ color: colors.teal }} />
            Headword Inbox ({headwordInbox.length})
          </button>

          {allQueueItemsCount > 0 && (
            <button
              type="button"
              onClick={onReviewAllDue}
              className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.tealLight,
                borderColor: colors.teal,
                color: colors.tealDark,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Flame className="w-4 h-4" />
              Review All Due ({totalDueAcrossAll})
            </button>
          )}

          <button
            type="button"
            onClick={() => onOpenImportModal('English')}
            className="flex items-center gap-1.5 px-4 py-2 min-h-[44px] font-bold shadow-sm focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.primaryButtonBg,
              color: colors.primaryButtonText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <Plus className="w-4 h-4" />
            Import Words
          </button>
        </div>
      </div>

      {/* Global Search */}
      <div className="relative">
        <Search
          className="w-4 h-4 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none"
          style={{ color: colors.muted }}
        />
        <input
          type="text"
          value={globalSearch}
          onChange={(e) => onChangeGlobalSearch(e.target.value)}
          placeholder="Search any word, definition, or translation across all language decks..."
          aria-label="Search vocabulary across all language decks"
          className="w-full pl-10 pr-4 py-2.5 min-h-[44px] border text-xs focus-visible:outline-none focus-visible:ring-2"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
            color: colors.inkBold,
            borderRadius: `${tokens.controlRadiusPx}px`,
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
              className="p-8 border text-center text-xs"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.muted,
                borderRadius: `${tokens.cardRadiusPx}px`,
              }}
            >
              No matching vocabulary entries found for “{globalSearch}”.
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingSmPx}px` }}>
              {globalSearchHits.map((hit) => renderWordCard(hit.deckId, hit.entry, hit.deckTitle))}
            </div>
          )}
        </div>
      ) : languageStats.length === 0 ? (
        <div
          className="p-10 border text-center space-y-3"
          style={{
            ...resolveCardSurfaceCss(colors, tokens),
            backgroundColor: colors.surfaceVariant,
          }}
        >
          <BookOpen className="w-10 h-10 mx-auto" style={{ color: colors.muted }} />
          <p className="text-sm font-bold" style={{ color: colors.inkBold }}>
            No vocabulary decks saved yet.
          </p>
          <button
            type="button"
            onClick={() => onOpenImportModal('English')}
            className="px-4 py-2 min-h-[44px] text-xs font-bold"
            style={{
              backgroundColor: colors.primaryButtonBg,
              color: colors.primaryButtonText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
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
              className="border space-y-4 transition"
              style={{
                ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
                transitionDuration: `${tokens.motionMs(200)}ms`,
              }}
            >
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2.5">
                  <div
                    className="p-2.5"
                    style={{
                      backgroundColor: colors.tealLight,
                      color: colors.tealDark,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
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
                  className="px-2.5 py-1"
                  style={{
                    backgroundColor: colors.blueLight,
                    color: colors.inkBold,
                    borderRadius: `${tokens.pillRadiusPx}px`,
                  }}
                >
                  {ls.dueCount} Due / New
                </span>
                <span
                  className="px-2.5 py-1"
                  style={{
                    backgroundColor: colors.greenLight,
                    color: colors.greenDark,
                    borderRadius: `${tokens.pillRadiusPx}px`,
                  }}
                >
                  {ls.masteredCount} Mastered
                </span>
              </div>

              <button
                type="button"
                onClick={() => onOpenLanguageLevels(ls.language)}
                className="w-full py-2.5 px-3 min-h-[44px] text-xs font-bold transition focus-visible:outline-none focus-visible:ring-2"
                style={{
                  backgroundColor: colors.primaryButtonBg,
                  color: colors.primaryButtonText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(180)}ms`,
                }}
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
