import React from 'react';
import {
  ArrowLeft,
  BookOpen,
  Calendar,
  ChevronDown,
  ChevronRight,
  ChevronUp,
  Clock,
  Flame,
  Folder,
  GitBranch,
  Globe,
  Inbox,
  Layers,
  Lock,
  Plus,
  RefreshCw,
  Search,
  Sparkles,
  Star,
  Trash2,
  Volume2,
} from 'lucide-react';
import { useTheme } from '../../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../../theme/colors';
import {
  FlashcardSrsState,
  HeadwordQueueItem,
  RecentVocabularyLookupItem,
  VocabMeaningDisplayMode,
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
// [DEPRECATED 2026-12-04] Reason: Inline VocabularyCategoryBrowser replaced by SpecialTopicsEntryCard opening VocabularyTopicsHubView. Restore if: inline folder tree on Language view is desired.
// import { VocabularyCategoryBrowser } from '../../VocabularyCategoryBrowser';
import { VocabQueueEntry } from '../../VocabularyRecallView';

function formatWotdDisplayDate(utcDateKey: string): string {
  const parts = (utcDateKey || '').trim().split('-');
  if (parts.length === 3 && parts[0].length === 4) {
    return `${parts[2]}.${parts[1]}.${parts[0]}`;
  }
  return utcDateKey;
}

export interface VocabularyLevelsViewProps {
  language: string;
  decks: VocabularyDeck[];
  srsByDeck: Record<string, Record<string, FlashcardSrsState>>;
  englishVariant: string;
  onChangeEnglishVariant: (variant: string) => void;
  meaningDisplayMode?: VocabMeaningDisplayMode;
  onChangeMeaningDisplayMode?: (mode: VocabMeaningDisplayMode) => void;
  latestRecentLookup?: RecentVocabularyLookupItem | null;
  headwordInboxCount: number;
  onOpenHeadwordInbox: () => void;
  recentCount: number;
  favouritesCount: number;
  wotdResolution: ReturnType<typeof VocabularyEngine.resolveWordOfTheDay> | null;
  wotdHistoryOpen: boolean;
  onToggleWotdHistory: () => void;
  onCycleWotd: (language: string) => void;
  onRecordWotdLookup: (deckId: string, entry: VocabularyEntry) => void;
  onToggleWotdBookmark: (deckId: string, entryId: string) => void;
  activeFolderTree: CompiledVocabularyFolderTree | null;
  activeQueueStats: CategorizationQueueStats | null;
  activeConsolidationPreview?: MicroFolderConsolidationPreview | null;
  activeTagsWithCounts?: Array<{ tag: string; count: number }>;
  pendingDeleteDeckId: string | null;
  onArmDeleteDeck: (deckId: string) => void;
  onConfirmDeleteDeck: (deckId: string) => void;
  onBackToLanguages: () => void;
  onPracticeMixedCompilation: (langDecks: VocabularyDeck[]) => void;
  onOpenImportModal: (language: string) => void;
  onOpenTopicsHub: () => void;
  onOpenRecent: () => void;
  onOpenFavourites: () => void;
  onOpenFolder?: (folderId: string, includeSubfolders: boolean) => void;
  onOpenTagFilter?: (tag: string, langDecks: VocabularyDeck[]) => void;
  onConsolidateMicroFolders?: () => void;
  onOpenAiCategorize: () => void;
  onOpenDiscardedManager: () => void;
  onOpenAiSubcategorize?: (folderId: string) => void;
  onCreateFolderPath?: (rawPath: string, description: string, parentFolderId: string | null) => void;
  onRenameFolder?: (folderId: string, newName: string, description: string) => void;
  onDeleteFolder?: (folderId: string) => void;
  onOpenDeck: (deckId: string, subTab: 'WORDS' | 'RECALL') => void;
  onOpenWotdEntry?: (deckId: string, entry: VocabularyEntry) => void;
}

export const VocabularyLevelsView: React.FC<VocabularyLevelsViewProps> = ({
  language,
  decks,
  srsByDeck,
  englishVariant,
  onChangeEnglishVariant,
  meaningDisplayMode = 'TARGET_MEANING',
  onChangeMeaningDisplayMode,
  latestRecentLookup = null,
  headwordInboxCount,
  onOpenHeadwordInbox,
  recentCount,
  favouritesCount,
  wotdResolution,
  wotdHistoryOpen,
  onToggleWotdHistory,
  onCycleWotd,
  onRecordWotdLookup,
  onToggleWotdBookmark,
  activeFolderTree,
  activeQueueStats,
  pendingDeleteDeckId,
  onArmDeleteDeck,
  onConfirmDeleteDeck,
  onBackToLanguages,
  onPracticeMixedCompilation,
  onOpenImportModal,
  onOpenTopicsHub,
  onOpenRecent,
  onOpenFavourites,
  onOpenAiCategorize,
  onOpenDiscardedManager,
  onOpenDeck,
  onOpenWotdEntry,
}) => {
  const { colors, tokens } = useTheme();
  const [wotdDetailsOpen, setWotdDetailsOpen] = React.useState(false);

  const langDecks = decks.filter(
    (d) => d.language.trim().toLowerCase() === language.trim().toLowerCase()
  );
  const isEnglish = language.trim().toLowerCase() === 'english';
  const totalWordsInLang = langDecks.reduce((s, d) => s + d.entries.length, 0);
  const detectedTranslationLanguage = React.useMemo(() => {
    for (const d of langDecks) {
      if ((d.translationLanguage || '').trim()) return d.translationLanguage.trim();
      for (const e of d.entries) {
        if ((e.translationLanguage || '').trim()) return e.translationLanguage.trim();
      }
    }
    return '';
  }, [langDecks]);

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

  const topicProgressPct =
    activeQueueStats && activeQueueStats.totalUniqueWords > 0
      ? Math.min(
          100,
          Math.round((activeQueueStats.categorizedWords / activeQueueStats.totalUniqueWords) * 100)
        )
      : 0;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingMdPx}px` }}>
      {/* Language Header + English Origin + Mixed + Inbox */}
      <div
        className="border flex flex-col gap-3"
        style={{
          ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
          backgroundColor: colors.surfaceVariant,
        }}
      >
        <div className="flex flex-wrap min-w-0 max-w-full justify-between gap-3 items-center">
          <div className="flex items-center gap-3 flex-wrap min-w-0">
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
                {language} Vocabulary Studio
              </h3>
              <p className="text-xs break-words" style={{ color: colors.muted }}>
                {langDecks.length} deck(s) • {totalWordsInLang} word(s) • Levels, Topics &amp; Daily Spotlight
              </p>
            </div>
          </div>

          <div className="es-wrap-actions min-w-0 max-w-full items-center">
            {isEnglish && (
              <div
                className="flex flex-wrap items-center gap-1 px-2 py-1 border min-h-[44px]"
                style={{
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <span className="font-bold text-[0.6875rem] mr-1" style={{ color: colors.muted }}>
                  Origin:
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
            )}

            {onChangeMeaningDisplayMode && (
              <div
                className="flex flex-wrap items-center gap-1 px-2 py-1 border min-h-[44px]"
                style={{
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <span className="font-bold text-[0.6875rem] mr-1" style={{ color: colors.muted }}>
                  Dictionary Meaning:
                </span>
                {(
                  [
                    ['TARGET_MEANING', language || 'Target'],
                    ['CONFIGURED_TRANSLATION', detectedTranslationLanguage || 'Translation'],
                    ['BILINGUAL', 'Bilingual'],
                  ] as const
                ).map(([mode, label]) => {
                  const active = meaningDisplayMode === mode;
                  return (
                    <button
                      key={mode}
                      type="button"
                      onClick={() => onChangeMeaningDisplayMode(mode)}
                      className="px-2.5 py-1.5 min-h-[36px] font-bold text-[0.6875rem] focus-visible:outline-none focus-visible:ring-2"
                      style={{
                        borderRadius: `${tokens.pillRadiusPx}px`,
                        ...(active
                          ? { backgroundColor: colors.tealLight, color: colors.tealDark }
                          : { color: colors.ink }),
                      }}
                    >
                      {label}
                    </button>
                  );
                })}
              </div>
            )}

            <button
              type="button"
              onClick={onOpenHeadwordInbox}
              className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Inbox className="w-4 h-4" style={{ color: colors.teal }} />
              Inbox ({headwordInboxCount})
            </button>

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
                Mixed SM-2 ({totalWordsInLang})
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
              Import Words
            </button>
          </div>
        </div>
      </div>

      {/* 1. Levels-First Section (Primary Entry at Top) */}
      <div className="space-y-2.5">
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <h4 className="text-xs font-black uppercase tracking-wider" style={{ color: colors.muted }}>
            Proficiency Levels &amp; Mixed Vocabulary
          </h4>
          <span className="text-[0.6875rem] font-semibold" style={{ color: colors.muted }}>
            Jump directly to any level deck
          </span>
        </div>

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
                            <div className="min-w-0">
                              <div className="text-xs font-bold es-clamp-2" style={{ color: colors.inkBold }}>
                                {deck.title}
                              </div>
                              <div className="text-[0.625rem] break-words" style={{ color: colors.muted }}>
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

      {/* 2. Slim Dictionary-Style Word of the Day Card */}
      {/* [DEPRECATED 2026-12-04] Reason: Replaced bloated expanded WOTD header/example layout with slim dictionary-style TODAY card featuring collapsed Details toggle & lookup recording. Restore if: always-expanded WOTD layout is needed. */}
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
          <div className="flex flex-wrap min-w-0 max-w-full justify-between gap-2 items-center">
            <div className="flex items-center gap-2 flex-wrap">
              <span
                className="inline-flex items-center gap-1 px-2 py-0.5 text-[0.625rem] font-black uppercase tracking-wider"
                style={{
                  backgroundColor: colors.teal,
                  color: colors.onAccentText,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                <Calendar className="w-3 h-3" />
                TODAY
              </span>
              <span className="text-xs font-bold" style={{ color: colors.inkBold }}>
                {formatWotdDisplayDate(wotdResolution.utcDateKey)} UTC
              </span>
              {wotdResolution.unlocked && (
                <span className="text-[0.6875rem] font-semibold" style={{ color: colors.tealDark }}>
                  Cycle #{wotdResolution.cycleNumber} ({wotdResolution.seenCount}/
                  {wotdResolution.uniqueCount} seen)
                </span>
              )}
            </div>

            {wotdResolution.unlocked && (
              <button
                type="button"
                onClick={onToggleWotdHistory}
                className="px-3 py-1.5 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
                style={{
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                View All ({wotdResolution.history.length})
              </button>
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
                className="border space-y-2.5"
                style={{
                  ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
                }}
              >
                {/* Headword + Circular Speaker Row */}
                <div className="flex items-start justify-between gap-3">
                  <div
                    className={`min-w-0 flex-1 space-y-1 ${
                      wotdResolution.sourceDeck && onOpenWotdEntry ? 'cursor-pointer' : ''
                    }`}
                    onClick={() => {
                      if (wotdResolution.sourceDeck && onOpenWotdEntry) {
                        onOpenWotdEntry(wotdResolution.sourceDeck.id, wotdResolution.entry!);
                      }
                    }}
                  >
                    <div className="flex items-baseline gap-2 flex-wrap">
                      <span className="text-xl font-black tracking-tight" style={{ color: colors.tealDark }}>
                        {wotdResolution.entry.word}
                      </span>
                      {wotdResolution.entry.pronunciation && (
                        <span className="font-mono italic text-xs" style={{ color: colors.muted }}>
                          {wotdResolution.entry.pronunciation}
                        </span>
                      )}
                    </div>
                    <div className="flex items-center gap-1.5 flex-wrap">
                      {wotdResolution.entry.partOfSpeech && (
                        <span
                          className="px-2 py-0.5 text-[0.625rem] font-bold border"
                          style={{
                            backgroundColor: colors.surfaceVariant,
                            borderColor: colors.border,
                            color: colors.ink,
                            borderRadius: `${tokens.pillRadiusPx}px`,
                          }}
                        >
                          {wotdResolution.entry.partOfSpeech}
                        </span>
                      )}
                      <span
                        className="px-2 py-0.5 text-[0.625rem] font-bold"
                        style={{
                          backgroundColor: colors.tealLight,
                          color: colors.tealDark,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                        }}
                      >
                        {wotdResolution.entry.customLevelLabel || wotdResolution.entry.levelCode}
                      </span>
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={() => {
                      speakText(wotdResolution.entry!.word, {
                        lang: resolveSpeechLocale(language, wotdResolution.entry!.languageVariant),
                      });
                      if (wotdResolution.sourceDeck) {
                        onRecordWotdLookup(wotdResolution.sourceDeck.id, wotdResolution.entry!);
                      }
                    }}
                    className="w-11 h-11 min-w-[44px] min-h-[44px] rounded-full flex items-center justify-center border flex-shrink-0 focus-visible:outline-none focus-visible:ring-2"
                    style={{
                      backgroundColor: colors.tealLight,
                      borderColor: colors.teal,
                      color: colors.tealDark,
                    }}
                    aria-label={`Pronounce ${wotdResolution.entry.word}`}
                    title="Pronounce"
                  >
                    <Volume2 className="w-5 h-5" />
                  </button>
                </div>

                {/* Concise 1-2 line meaning in configured display language */}
                {(() => {
                  const primaryWotdMeaning = VocabularyEngine.resolveEntryDisplayMeaning(
                    wotdResolution.entry!,
                    meaningDisplayMode
                  );
                  return primaryWotdMeaning ? (
                    <p
                      className={`text-xs font-semibold ${wotdDetailsOpen ? '' : 'es-clamp-2'} ${
                        tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'
                      }`}
                      style={{ color: colors.ink }}
                    >
                      {primaryWotdMeaning}
                    </p>
                  ) : null;
                })()}

                {/* Collapsible Details (complementary meaning, examples, synonyms) */}
                {wotdDetailsOpen && (
                  <div
                    className="pt-2 border-t space-y-1.5 text-xs"
                    style={{ borderColor: colors.borderLight }}
                  >
                    {(() => {
                      const primaryWotdMeaning = VocabularyEngine.resolveEntryDisplayMeaning(
                        wotdResolution.entry!,
                        meaningDisplayMode
                      );
                      const complement =
                        meaningDisplayMode === 'TARGET_MEANING'
                          ? wotdResolution.entry!.translation.trim()
                          : meaningDisplayMode === 'CONFIGURED_TRANSLATION'
                          ? wotdResolution.entry!.meaning.trim()
                          : '';
                      return complement &&
                        complement.toLowerCase() !== primaryWotdMeaning.toLowerCase() ? (
                        <p className="font-semibold" style={{ color: colors.tealDark }}>
                          {meaningDisplayMode === 'TARGET_MEANING' ? 'Translation: ' : 'Definition: '}
                          {complement}
                        </p>
                      ) : null;
                    })()}
                    {wotdResolution.entry.examples[0] && (
                      <p className="italic" style={{ color: colors.muted }}>
                        “{wotdResolution.entry.examples[0].sentence}”
                      </p>
                    )}
                    {wotdResolution.entry.synonyms.length > 0 && (
                      <p className="text-[0.6875rem]" style={{ color: colors.muted }}>
                        <strong style={{ color: colors.ink }}>Synonyms:</strong>{' '}
                        {wotdResolution.entry.synonyms.join(', ')}
                      </p>
                    )}
                  </div>
                )}

                {/* Compact Footer Controls */}
                <div
                  className="pt-2 border-t flex items-center justify-between gap-2 flex-wrap"
                  style={{ borderColor: colors.borderLight }}
                >
                  <div className="flex items-center gap-1.5 flex-wrap">
                    {wotdResolution.sourceDeck && (
                      <button
                        type="button"
                        onClick={() => {
                          onToggleWotdBookmark(
                            wotdResolution.sourceDeck!.id,
                            wotdResolution.entry!.id
                          );
                          onRecordWotdLookup(
                            wotdResolution.sourceDeck!.id,
                            wotdResolution.entry!
                          );
                        }}
                        className="min-w-[44px] min-h-[44px] flex items-center justify-center border focus-visible:outline-none focus-visible:ring-2"
                        style={{
                          backgroundColor: colors.surfaceVariant,
                          borderColor: colors.border,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                        aria-label={
                          wotdResolution.entry.isBookmarked
                            ? `Remove ${wotdResolution.entry.word} from favourites`
                            : `Save ${wotdResolution.entry.word} to favourites`
                        }
                        title="Bookmark Word of the Day"
                      >
                        <Star
                          className="w-4 h-4"
                          style={{
                            color: wotdResolution.entry.isBookmarked ? colors.amber : colors.muted,
                            fill: wotdResolution.entry.isBookmarked ? colors.amber : 'none',
                          }}
                        />
                      </button>
                    )}

                    <button
                      type="button"
                      onClick={() => onCycleWotd(language)}
                      className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
                      style={{
                        backgroundColor: colors.surfaceVariant,
                        borderColor: colors.border,
                        color: colors.ink,
                        borderRadius: `${tokens.controlRadiusPx}px`,
                      }}
                    >
                      <RefreshCw className="w-3.5 h-3.5" />
                      Next
                    </button>

                    <button
                      type="button"
                      onClick={() => {
                        const next = !wotdDetailsOpen;
                        setWotdDetailsOpen(next);
                        if (next && wotdResolution.sourceDeck) {
                          onRecordWotdLookup(
                            wotdResolution.sourceDeck.id,
                            wotdResolution.entry!
                          );
                        }
                      }}
                      className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
                      style={{
                        backgroundColor: wotdDetailsOpen ? colors.tealLight : colors.surfaceVariant,
                        borderColor: wotdDetailsOpen ? colors.teal : colors.border,
                        color: wotdDetailsOpen ? colors.tealDark : colors.inkBold,
                        borderRadius: `${tokens.controlRadiusPx}px`,
                      }}
                    >
                      {wotdDetailsOpen ? (
                        <ChevronUp className="w-3.5 h-3.5" />
                      ) : (
                        <ChevronDown className="w-3.5 h-3.5" />
                      )}
                      Details
                    </button>
                  </div>

                  {wotdResolution.sourceDeck && (
                    <div className="flex items-center gap-1.5 flex-wrap">
                      {onOpenWotdEntry && (
                        <button
                          type="button"
                          onClick={() =>
                            onOpenWotdEntry(wotdResolution.sourceDeck!.id, wotdResolution.entry!)
                          }
                          className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
                          style={{
                            backgroundColor: colors.teal,
                            color: colors.onAccentText,
                            borderRadius: `${tokens.controlRadiusPx}px`,
                          }}
                        >
                          Open Entry
                          <ChevronRight className="w-3.5 h-3.5" />
                        </button>
                      )}
                      <button
                        type="button"
                        onClick={() => {
                          onRecordWotdLookup(wotdResolution.sourceDeck!.id, wotdResolution.entry!);
                          onOpenDeck(wotdResolution.sourceDeck!.id, 'WORDS');
                        }}
                        className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
                        style={{
                          backgroundColor: colors.surface,
                          borderColor: colors.border,
                          color: colors.tealDark,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                      >
                        Open {wotdResolution.sourceDeck.customLevelLabel || wotdResolution.sourceDeck.levelCode}
                        <ChevronRight className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  )}
                </div>

                {wotdHistoryOpen && wotdResolution.history.length > 0 && (
                  <div
                    className="pt-2 mt-1 border-t text-[0.6875rem] space-y-1.5"
                    style={{ borderColor: colors.borderLight }}
                  >
                    <div className="font-bold" style={{ color: colors.muted }}>
                      Recent Spotlight History:
                    </div>
                    {wotdResolution.history.slice(0, 8).map((h) => {
                      const historyMatch = (() => {
                        for (const d of langDecks) {
                          const hit = d.entries.find(
                            (e) =>
                              (h.wordKey && e.word.trim().toLowerCase() === h.wordKey.toLowerCase()) ||
                              e.word.trim().toLowerCase() === h.word.trim().toLowerCase()
                          );
                          if (hit) return { deckId: d.id, entry: hit };
                        }
                        return null;
                      })();
                      const historyMeaning = VocabularyEngine.resolveEntryDisplayMeaning(
                        historyMatch?.entry || h,
                        meaningDisplayMode
                      );
                      const formattedDate = formatWotdDisplayDate(h.utcDateKey);
                      if (historyMatch && onOpenWotdEntry) {
                        return (
                          <button
                            key={`${h.utcDateKey}-${h.wordKey}`}
                            type="button"
                            onClick={() => onOpenWotdEntry(historyMatch.deckId, historyMatch.entry)}
                            className="w-full text-left py-2 px-2.5 rounded border hover:opacity-85 space-y-0.5"
                            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.borderLight }}
                          >
                            <div className="flex justify-between items-center gap-2">
                              <span className="font-bold truncate" style={{ color: colors.tealDark }}>
                                {h.word}
                                {h.levelCode ? ` (${h.customLevelLabel || h.levelCode})` : ''}
                              </span>
                              <span className="flex-shrink-0 inline-flex items-center gap-1" style={{ color: colors.muted }}>
                                {formattedDate}
                                <ChevronRight className="w-3 h-3" />
                              </span>
                            </div>
                            {historyMeaning && (
                              <p className="text-[0.6875rem] es-clamp-2" style={{ color: colors.ink }}>
                                {historyMeaning}
                              </p>
                            )}
                          </button>
                        );
                      }
                      return (
                        <div
                          key={`${h.utcDateKey}-${h.wordKey}`}
                          className="py-1.5 px-2 rounded space-y-0.5"
                          style={{ backgroundColor: colors.surfaceVariant }}
                        >
                          <div className="flex justify-between gap-2">
                            <span className="font-bold truncate" style={{ color: colors.tealDark }}>
                              {h.word}
                              {h.levelCode ? ` (${h.customLevelLabel || h.levelCode})` : ''}
                            </span>
                            <span className="flex-shrink-0" style={{ color: colors.muted }}>
                              {formattedDate}
                            </span>
                          </div>
                          {historyMeaning && (
                            <p className="text-[0.6875rem] es-clamp-2" style={{ color: colors.ink }}>
                              {historyMeaning}
                            </p>
                          )}
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>
            )
          )}
        </div>
      )}

      {/* 3. Recent & Favourites Quick-Access Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <button
          type="button"
          onClick={onOpenRecent}
          className="border flex items-center justify-between gap-3 text-left min-h-[64px] transition focus-visible:outline-none focus-visible:ring-2"
          style={{
            ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
            transitionDuration: `${tokens.motionMs(180)}ms`,
          }}
        >
          <div className="flex items-center gap-3 min-w-0">
            <div
              className="p-2.5 flex-shrink-0"
              style={{
                backgroundColor: colors.blueLight,
                color: colors.tealDark,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Clock className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <div className="text-sm font-black" style={{ color: colors.inkBold }}>
                Recent Lookups
              </div>
              <div className="text-xs truncate" style={{ color: colors.muted }}>
                {latestRecentLookup
                  ? (() => {
                      const snippet = VocabularyEngine.resolveEntryDisplayMeaning(
                        latestRecentLookup,
                        meaningDisplayMode
                      );
                      return snippet
                        ? `${latestRecentLookup.word} — ${snippet}`
                        : latestRecentLookup.word;
                    })()
                  : recentCount > 0
                  ? `${recentCount} word(s) viewed recently`
                  : 'No recent words yet'}
              </div>
            </div>
          </div>
          <ChevronRight className="w-4 h-4 flex-shrink-0" style={{ color: colors.muted }} />
        </button>

        <button
          type="button"
          onClick={onOpenFavourites}
          className="border flex items-center justify-between gap-3 text-left min-h-[64px] transition focus-visible:outline-none focus-visible:ring-2"
          style={{
            ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
            transitionDuration: `${tokens.motionMs(180)}ms`,
          }}
        >
          <div className="flex items-center gap-3 min-w-0">
            <div
              className="p-2.5 flex-shrink-0"
              style={{
                backgroundColor: colors.badgeWarningBg,
                color: colors.badgeWarningText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Star className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <div className="text-sm font-black" style={{ color: colors.inkBold }}>
                Favourites
              </div>
              <div className="text-xs" style={{ color: colors.muted }}>
                {favouritesCount > 0 ? `${favouritesCount} starred word(s)` : 'Star words for quick access'}
              </div>
            </div>
          </div>
          <ChevronRight className="w-4 h-4 flex-shrink-0" style={{ color: colors.muted }} />
        </button>
      </div>

      {/* 4. Special Topics Entry Card -> Dedicated Topics Hub */}
      {activeFolderTree && activeQueueStats && (
        <div
          className="border space-y-3"
          style={resolveCardSurfaceCss(colors, tokens, {
            highlightColor: colors.teal,
            includePadding: true,
          })}
        >
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <button
              type="button"
              onClick={onOpenTopicsHub}
              className="flex items-center justify-between gap-3 text-left min-w-0 flex-1 min-h-[44px] rounded focus-visible:outline-none focus-visible:ring-2"
            >
              <div className="flex items-center gap-3 min-w-0 flex-1">
                <div
                  className="p-2.5 flex-shrink-0"
                  style={{
                    backgroundColor: colors.tealLight,
                    color: colors.tealDark,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <GitBranch className="w-5 h-5" />
                </div>
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2 flex-wrap">
                    <h4 className="text-sm font-black" style={{ color: colors.inkBold }}>
                      Special Topics
                    </h4>
                    <span
                      className="px-2 py-0.5 text-[0.625rem] font-bold"
                      style={{
                        backgroundColor: colors.surfaceVariant,
                        color: colors.tealDark,
                        borderRadius: `${tokens.pillRadiusPx}px`,
                      }}
                    >
                      {activeFolderTree.roots.length} Parent Folder(s)
                    </span>
                  </div>
                  <p className="text-xs" style={{ color: colors.muted }}>
                    {activeQueueStats.totalUniqueWords === 0
                      ? 'Browse topic folders, child sub-topics & #tags'
                      : `${activeQueueStats.categorizedWords}/${activeQueueStats.totalUniqueWords} categorized (${topicProgressPct}%) • ${activeFolderTree.allNodesOrdered.length} folder(s)`}
                  </p>
                </div>
              </div>
              <ChevronRight className="w-5 h-5 flex-shrink-0" style={{ color: colors.muted }} />
            </button>

            <div className="es-wrap-actions min-w-0 max-w-full gap-2 items-center">
              <button
                type="button"
                onClick={onOpenTopicsHub}
                className="flex items-center gap-1.5 px-3 py-2 border text-xs font-bold min-h-[44px] focus-visible:outline-none focus-visible:ring-2"
                style={{
                  backgroundColor: colors.tealLight,
                  borderColor: colors.teal,
                  color: colors.tealDark,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <Folder className="w-3.5 h-3.5" />
                Browse Topics
              </button>

              {activeQueueStats.remainingEligibleWords > 0 && (
                <button
                  type="button"
                  onClick={onOpenAiCategorize}
                  className="flex items-center gap-1.5 px-3 py-2 text-xs font-bold min-h-[44px] focus-visible:outline-none focus-visible:ring-2"
                  style={{
                    backgroundColor: colors.primaryButtonBg,
                    color: colors.primaryButtonText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Sparkles className="w-3.5 h-3.5" />
                  AI Sort ({activeQueueStats.remainingEligibleWords})
                </button>
              )}

              {activeQueueStats.excludedWords > 0 && (
                <button
                  type="button"
                  onClick={onOpenDiscardedManager}
                  className="flex items-center gap-1.5 px-3 py-2 border text-xs font-bold min-h-[44px] focus-visible:outline-none focus-visible:ring-2"
                  style={{
                    backgroundColor: colors.badgeWarningBg,
                    borderColor: colors.amber,
                    color: colors.badgeWarningText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Lock className="w-3.5 h-3.5" />
                  Discarded ({activeQueueStats.excludedWords})
                </button>
              )}
            </div>
          </div>

          {activeQueueStats.totalUniqueWords > 0 && (
            <div className="w-full h-1.5 rounded-full overflow-hidden" style={{ backgroundColor: colors.borderLight }}>
              <div
                className="h-full transition-all"
                style={{
                  width: `${topicProgressPct}%`,
                  backgroundColor: colors.teal,
                  transitionDuration: `${tokens.motionMs(280)}ms`,
                }}
              />
            </div>
          )}
        </div>
      )}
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
        className="es-hero-bar p-4 sm:p-5 border"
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
          <p className="text-xs mt-1 leading-relaxed opacity-85" style={{ color: colors.navyBannerText }}>
            Organize vocabulary by Language → Proficiency Folder (CEFR / JLPT / HSK / TOPIK) with UTC Word of the Day, Headword Inbox &amp; SM-2 SRS.
          </p>
        </div>

        <div className="es-wrap-actions text-xs">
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

              <div className="flex flex-wrap min-w-0 max-w-full gap-2 text-[0.6875rem] font-bold">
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
