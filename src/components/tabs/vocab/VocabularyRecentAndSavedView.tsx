import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  Bookmark,
  Clock,
  Layers,
  Search,
  Star,
  Trash2,
  Volume2,
  X,
} from 'lucide-react';
import { useTheme } from '../../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../../theme/colors';
import {
  RecentVocabularyLookupItem,
  VocabularyDeck,
  VocabularyEntry,
} from '../../../types/phase4';
import { resolveSpeechLocale, speakText } from '../../../utils/browserSpeech';
import { extractVocabTags } from '../../../utils/vocabularyFolderUtils';

export interface VocabularyRecentAndSavedViewProps {
  language: string;
  mode: 'RECENT' | 'FAVOURITES';
  langDecks: VocabularyDeck[];
  allDecks: VocabularyDeck[];
  recentLookups: RecentVocabularyLookupItem[];
  onBack: () => void;
  onSwitchMode: (mode: 'RECENT' | 'FAVOURITES') => void;
  onClearRecent: () => void;
  onPracticeFavourites: (favouriteItems: Array<{ deck: VocabularyDeck; entry: VocabularyEntry }>) => void;
  onRecordLookup?: (deckId: string, entry: VocabularyEntry) => void;
  renderWordCard: (deckId: string, entry: VocabularyEntry, showDeckLabel?: string) => React.ReactNode;
}

export const VocabularyRecentAndSavedView: React.FC<VocabularyRecentAndSavedViewProps> = ({
  language,
  mode,
  langDecks,
  allDecks,
  recentLookups,
  onBack,
  onSwitchMode,
  onClearRecent,
  onPracticeFavourites,
  onRecordLookup,
  renderWordCard,
}) => {
  const { colors, tokens } = useTheme();
  const [searchQuery, setSearchQuery] = useState('');
  const [confirmClearArmed, setConfirmClearArmed] = useState(false);

  const deckById = useMemo(() => {
    const map = new Map<string, VocabularyDeck>();
    for (const d of allDecks) map.set(d.id, d);
    return map;
  }, [allDecks]);

  const favouriteItems = useMemo(() => {
    const seenKeys = new Set<string>();
    const out: Array<{ deck: VocabularyDeck; entry: VocabularyEntry }> = [];
    for (const d of langDecks) {
      for (const e of d.entries) {
        if (!e.isBookmarked) continue;
        const wk = `${e.word.trim().toLowerCase()}::${e.id}`;
        if (seenKeys.has(wk)) continue;
        seenKeys.add(wk);
        out.push({ deck: d, entry: e });
      }
    }
    return out.sort((a, b) => a.entry.word.localeCompare(b.entry.word));
  }, [langDecks]);

  const resolvedRecentItems = useMemo(() => {
    return recentLookups.map((item) => {
      const directDeck = deckById.get(item.deckId);
      let matchedDeck = directDeck;
      let matchedEntry = directDeck?.entries.find((e) => e.id === item.entryId);
      if (!matchedEntry) {
        for (const d of langDecks) {
          const hit = d.entries.find(
            (e) =>
              e.id === item.entryId ||
              (item.wordKey && e.word.trim().toLowerCase() === item.wordKey.toLowerCase())
          );
          if (hit) {
            matchedDeck = d;
            matchedEntry = hit;
            break;
          }
        }
      }
      return {
        snapshot: item,
        deck: matchedDeck || null,
        entry: matchedEntry || null,
      };
    });
  }, [recentLookups, deckById, langDecks]);

  const normalizedQuery = searchQuery.trim().toLowerCase();

  const filteredRecent = useMemo(() => {
    if (!normalizedQuery) return resolvedRecentItems;
    return resolvedRecentItems.filter(({ snapshot, entry }) => {
      const word = (entry?.word || snapshot.word).toLowerCase();
      const meaning = (entry?.meaning || snapshot.meaning).toLowerCase();
      const pos = (entry?.partOfSpeech || snapshot.partOfSpeech).toLowerCase();
      const trans = (entry?.translation || '').toLowerCase();
      const tags = entry ? extractVocabTags(entry.glossaryDetails) : [];
      return (
        word.includes(normalizedQuery) ||
        meaning.includes(normalizedQuery) ||
        pos.includes(normalizedQuery) ||
        trans.includes(normalizedQuery) ||
        tags.some((t) => t.toLowerCase().includes(normalizedQuery))
      );
    });
  }, [resolvedRecentItems, normalizedQuery]);

  const filteredFavourites = useMemo(() => {
    if (!normalizedQuery) return favouriteItems;
    return favouriteItems.filter(({ entry }) => {
      const tags = extractVocabTags(entry.glossaryDetails);
      return (
        entry.word.toLowerCase().includes(normalizedQuery) ||
        entry.meaning.toLowerCase().includes(normalizedQuery) ||
        entry.translation.toLowerCase().includes(normalizedQuery) ||
        (entry.partOfSpeech || '').toLowerCase().includes(normalizedQuery) ||
        tags.some((t) => t.toLowerCase().includes(normalizedQuery))
      );
    });
  }, [favouriteItems, normalizedQuery]);

  const formatTimestamp = (ms: number) => {
    try {
      return new Date(ms).toLocaleDateString(undefined, {
        month: 'short',
        day: 'numeric',
      });
    } catch {
      return '';
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingMdPx}px` }}>
      {/* Header */}
      <div
        className="border flex flex-col lg:flex-row lg:items-center justify-between gap-3"
        style={{
          ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
          backgroundColor: colors.surfaceVariant,
        }}
      >
        <div className="flex items-start gap-3">
          <button
            type="button"
            onClick={onBack}
            className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <ArrowLeft className="w-4 h-4" />
            {language}
          </button>
          <div className="min-w-0">
            <div className="flex items-center gap-2 flex-wrap">
              <span
                className="inline-flex items-center gap-1 px-2 py-0.5 text-[0.625rem] font-black border"
                style={{
                  backgroundColor: mode === 'RECENT' ? colors.blueLight : colors.badgeWarningBg,
                  color: mode === 'RECENT' ? colors.inkBold : colors.badgeWarningText,
                  borderColor: mode === 'RECENT' ? colors.teal : colors.amber,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                {mode === 'RECENT' ? <Clock className="w-3 h-3" /> : <Star className="w-3 h-3" />}
                {mode === 'RECENT' ? 'Recent Lookups' : 'Saved Favourites'}
              </span>
              <span className="text-[0.6875rem]" style={{ color: colors.muted }}>
                {mode === 'RECENT'
                  ? `${recentLookups.length} of 30 max`
                  : `${favouriteItems.length} starred word(s)`}
              </span>
            </div>
            <h3 className="text-base sm:text-lg font-black mt-0.5 es-clamp-2" style={{ color: colors.inkBold }}>
              {language} — {mode === 'RECENT' ? 'Recent Vocabulary' : 'Favourite Words'}
            </h3>
          </div>
        </div>

        <div className="es-scroll-row min-w-0 max-w-full gap-2 items-center text-xs">
          <div
            className="flex border p-0.5"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <button
              type="button"
              onClick={() => {
                setConfirmClearArmed(false);
                onSwitchMode('RECENT');
              }}
              className="flex items-center gap-1.5 px-3 py-1.5 min-h-[44px] font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                borderRadius: `${Math.max(4, tokens.controlRadiusPx - 2)}px`,
                ...(mode === 'RECENT'
                  ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                  : { color: colors.ink }),
              }}
            >
              <Clock className="w-3.5 h-3.5" />
              Recent ({recentLookups.length})
            </button>
            <button
              type="button"
              onClick={() => {
                setConfirmClearArmed(false);
                onSwitchMode('FAVOURITES');
              }}
              className="flex items-center gap-1.5 px-3 py-1.5 min-h-[44px] font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                borderRadius: `${Math.max(4, tokens.controlRadiusPx - 2)}px`,
                ...(mode === 'FAVOURITES'
                  ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                  : { color: colors.ink }),
              }}
            >
              <Star className="w-3.5 h-3.5" />
              Favourites ({favouriteItems.length})
            </button>
          </div>

          {mode === 'RECENT' && recentLookups.length > 0 && (
            confirmClearArmed ? (
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => {
                    onClearRecent();
                    setConfirmClearArmed(false);
                  }}
                  className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
                  style={{
                    backgroundColor: colors.badgeDangerBg,
                    borderColor: colors.red,
                    color: colors.badgeDangerText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  Confirm Clear
                </button>
                <button
                  type="button"
                  onClick={() => setConfirmClearArmed(false)}
                  className="px-3 py-1.5 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.ink,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  Cancel
                </button>
              </div>
            ) : (
              <button
                type="button"
                onClick={() => setConfirmClearArmed(true)}
                className="flex items-center gap-1.5 px-3 py-1.5 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
                style={{
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  color: colors.red,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <Trash2 className="w-3.5 h-3.5" />
                Clear Recent
              </button>
            )
          )}

          {mode === 'FAVOURITES' && favouriteItems.length > 0 && (
            <button
              type="button"
              onClick={() => onPracticeFavourites(favouriteItems)}
              className="flex items-center gap-1.5 px-3 py-1.5 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.tealLight,
                borderColor: colors.teal,
                color: colors.tealDark,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Layers className="w-3.5 h-3.5" />
              Practice Favourites (SM-2)
            </button>
          )}
        </div>
      </div>

      {/* Filter input */}
      <div className="relative flex items-center">
        <Search
          className="w-4 h-4 absolute left-3.5 pointer-events-none"
          style={{ color: colors.muted }}
        />
        <input
          type="text"
          value={searchQuery}
          onChange={(e) => setSearchQuery(e.target.value)}
          placeholder={
            mode === 'RECENT'
              ? `Filter ${language} recent lookups...`
              : `Filter ${language} starred words...`
          }
          aria-label={`Filter ${mode === 'RECENT' ? 'recent lookups' : 'favourite words'}`}
          className="w-full pl-10 pr-11 py-2 min-h-[44px] border text-xs focus-visible:outline-none focus-visible:ring-2"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
            color: colors.inkBold,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        />
        {searchQuery && (
          <button
            type="button"
            onClick={() => setSearchQuery('')}
            aria-label="Clear filter"
            className="absolute right-0.5 min-w-[44px] min-h-[44px] flex items-center justify-center rounded hover:opacity-80"
            style={{ color: colors.muted }}
          >
            <X className="w-4 h-4" />
          </button>
        )}
      </div>

      {/* Content */}
      {mode === 'RECENT' ? (
        filteredRecent.length === 0 ? (
          <div
            className="p-8 border text-center space-y-2"
            style={{
              ...resolveCardSurfaceCss(colors, tokens),
              backgroundColor: colors.surfaceVariant,
            }}
          >
            <Clock className="w-8 h-8 mx-auto" style={{ color: colors.muted }} />
            <p className="text-sm font-bold" style={{ color: colors.inkBold }}>
              {recentLookups.length === 0
                ? `No recent ${language} lookups yet`
                : `No recent words match “${searchQuery}”`}
            </p>
            <p className="text-xs" style={{ color: colors.muted }}>
              {recentLookups.length === 0
                ? 'Pronounce, bookmark, or inspect words in any deck or topic folder to build your quick-access lookup trail.'
                : 'Try a different keyword or clear the filter.'}
            </p>
          </div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingSmPx}px` }}>
            {filteredRecent.map(({ snapshot, deck, entry }) => {
              if (deck && entry) {
                const dateLabel = formatTimestamp(snapshot.viewedAtMillis);
                const subLabel = dateLabel ? `${deck.title} • Viewed ${dateLabel}` : deck.title;
                return renderWordCard(deck.id, entry, subLabel);
              }
              return (
                <div
                  key={`${snapshot.deckId}-${snapshot.entryId}-${snapshot.viewedAtMillis}`}
                  className="border space-y-1.5"
                  style={{
                    ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
                    backgroundColor: colors.surfaceVariant,
                  }}
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2 flex-wrap">
                        <span className="text-base font-black" style={{ color: colors.inkBold }}>
                          {snapshot.word}
                        </span>
                        {(snapshot.customLevelLabel || snapshot.levelCode) && (
                          <span
                            className="px-2 py-0.5 text-[0.625rem] font-bold border"
                            style={{
                              backgroundColor: colors.tealLight,
                              color: colors.tealDark,
                              borderColor: colors.teal,
                              borderRadius: `${tokens.pillRadiusPx}px`,
                            }}
                          >
                            {snapshot.customLevelLabel || snapshot.levelCode}
                          </span>
                        )}
                        {snapshot.partOfSpeech && (
                          <span
                            className="px-2 py-0.5 text-[0.625rem] font-semibold border"
                            style={{
                              backgroundColor: colors.surface,
                              color: colors.ink,
                              borderColor: colors.border,
                              borderRadius: `${tokens.pillRadiusPx}px`,
                            }}
                          >
                            {snapshot.partOfSpeech}
                          </span>
                        )}
                        <span
                          className="px-2 py-0.5 text-[0.625rem] font-semibold"
                          style={{
                            backgroundColor: colors.surface,
                            color: colors.muted,
                            borderRadius: `${tokens.pillRadiusPx}px`,
                          }}
                        >
                          Saved Snapshot
                        </span>
                      </div>
                      {snapshot.meaning && (
                        <p className="text-xs font-semibold mt-1" style={{ color: colors.ink }}>
                          {snapshot.meaning}
                        </p>
                      )}
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        speakText(snapshot.word, { lang: resolveSpeechLocale(snapshot.language) });
                        if (onRecordLookup && deck && entry) {
                          onRecordLookup(deck.id, entry);
                        }
                      }}
                      className="min-w-[44px] min-h-[44px] flex items-center justify-center border focus-visible:outline-none focus-visible:ring-2"
                      style={{
                        backgroundColor: colors.surface,
                        borderColor: colors.border,
                        color: colors.tealDark,
                        borderRadius: `${tokens.controlRadiusPx}px`,
                      }}
                      aria-label={`Pronounce ${snapshot.word}`}
                      title="Pronounce word"
                    >
                      <Volume2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        )
      ) : filteredFavourites.length === 0 ? (
        <div
          className="p-8 border text-center space-y-2"
          style={{
            ...resolveCardSurfaceCss(colors, tokens),
            backgroundColor: colors.surfaceVariant,
          }}
        >
          <Bookmark className="w-8 h-8 mx-auto" style={{ color: colors.muted }} />
          <p className="text-sm font-bold" style={{ color: colors.inkBold }}>
            {favouriteItems.length === 0
              ? `No favourite ${language} words starred yet`
              : `No starred words match “${searchQuery}”`}
          </p>
          <p className="text-xs" style={{ color: colors.muted }}>
            {favouriteItems.length === 0
              ? 'Tap the star icon on the Word of the Day or any vocabulary card to save high-priority words here.'
              : 'Try a different keyword or clear the filter.'}
          </p>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingSmPx}px` }}>
          {filteredFavourites.map(({ deck, entry }) =>
            renderWordCard(deck.id, entry, deck.title)
          )}
        </div>
      )}
    </div>
  );
};
