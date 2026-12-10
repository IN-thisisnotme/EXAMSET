import React from 'react';
import { ChevronRight, Star, Volume2 } from 'lucide-react';
import { useTheme } from '../../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../../theme/colors';
import {
  FlashcardSrsStatus,
  VocabMeaningDisplayMode,
  VocabularyEntry,
} from '../../../types/phase4';
import { resolveSpeechLocale, speakText } from '../../../utils/browserSpeech';
import { VocabularyEngine } from '../../../utils/vocabularyEngine';

interface VocabularyWordCardProps {
  deckId: string;
  entry: VocabularyEntry;
  srsStatus?: FlashcardSrsStatus;
  hideMeanings?: boolean;
  showPreviewsInList?: boolean;
  meaningDisplayMode?: VocabMeaningDisplayMode;
  showDeckLabel?: string;
  onOpenWordDetail: (deckId: string, entry: VocabularyEntry) => void;
  onToggleBookmark: (deckId: string, entryId: string) => void;
  onRecordLookup?: (deckId: string, entry: VocabularyEntry) => void;
}

/**
 * Compact, scannable dictionary-style row card.
 * By default (`showPreviewsInList = false`), renders a crisp headword + audio + chevron row
 * for fast scanning; enabling "Show meanings & badges in list" reveals
 * POS/Level/SRS pills, bookmark button, and the resolved meaning preview.
 *
 * [DEPRECATED 2026-12-04] Reason: Replaced inline multi-section word card in lists with scannable dictionary row + dedicated Word Detail route (#/vocab/<lang>/word/<deckId>/<entryId>). Restore if: inline list details are desired.
 * [DEPRECATED 2026-12-05] Reason: Made badge strip, bookmark star, and meaning preview opt-in via showPreviewsInList so default word lists stay crisp and clean. Restore if: always-on list previews are desired.
 */
export const VocabularyWordCard: React.FC<VocabularyWordCardProps> = React.memo(
  ({
    deckId,
    entry,
    srsStatus = 'NEW',
    hideMeanings = false,
    showPreviewsInList = false,
    meaningDisplayMode = 'TARGET_MEANING',
    showDeckLabel,
    onOpenWordDetail,
    onToggleBookmark,
    onRecordLookup,
  }) => {
    const { colors, tokens } = useTheme();
    const previewText = VocabularyEngine.resolveEntryDisplayMeaning(entry, meaningDisplayMode);
    const compactVariantBadge =
      entry.languageVariant &&
      entry.languageVariant.trim() &&
      entry.languageVariant.trim().toLowerCase() !== 'neutral'
        ? entry.languageVariant.trim()
        : '';
    const statusBadgeStyle =
      srsStatus === 'NEW'
        ? { bg: colors.tealLight, fg: colors.tealDark }
        : srsStatus === 'DUE'
        ? { bg: colors.badgeWarningBg, fg: colors.badgeWarningText }
        : srsStatus === 'LEARNING'
        ? { bg: colors.surfaceVariant, fg: colors.inkBold }
        : { bg: colors.greenLight, fg: colors.greenDark };

    return (
      <div
        role="button"
        tabIndex={0}
        data-scroll-anchor={`vocab-word-${deckId}-${entry.id}`}
        onClick={() => {
          onRecordLookup?.(deckId, entry);
          onOpenWordDetail(deckId, entry);
        }}
        onKeyDown={(e) => {
          if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            onRecordLookup?.(deckId, entry);
            onOpenWordDetail(deckId, entry);
          }
        }}
        className="border flex items-center justify-between gap-2.5 cursor-pointer transition focus-visible:outline-none focus-visible:ring-2"
        style={{
          ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
          paddingTop: showPreviewsInList ? undefined : '10px',
          paddingBottom: showPreviewsInList ? undefined : '10px',
          transitionDuration: `${tokens.motionMs(140)}ms`,
        }}
      >
        <div className={`min-w-0 flex-1 ${showPreviewsInList ? 'space-y-1.5' : 'space-y-0.5'}`}>
          {/* Headword (plus compact variant badge in minimal default, or IPA in preview mode) */}
          <div className="flex items-baseline gap-2 min-w-0 flex-wrap">
            {!showPreviewsInList && compactVariantBadge && (
              <span
                className="px-1.5 py-0.5 text-[0.625rem] font-bold border flex-shrink-0"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  color: colors.muted,
                  borderColor: colors.borderLight,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                {compactVariantBadge}
              </span>
            )}
            <span
              className={`text-base ${showPreviewsInList ? 'font-black' : 'font-semibold'} break-words`}
              style={{ color: colors.inkBold }}
            >
              {entry.word}
            </span>
            {showPreviewsInList && entry.pronunciation && (
              <span className="font-mono italic text-xs truncate" style={{ color: colors.tealDark }}>
                {entry.pronunciation}
              </span>
            )}
          </div>

          {showPreviewsInList ? (
            <>
              <div className="flex flex-wrap min-w-0 max-w-full gap-1.5 items-center">
                {entry.partOfSpeech && (
                  <span
                    className="px-2 py-0.5 text-[0.625rem] font-semibold border"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      color: colors.muted,
                      borderColor: colors.border,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    {entry.partOfSpeech}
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
                  {entry.customLevelLabel || entry.levelCode}
                </span>
                <span
                  className="px-2 py-0.5 text-[0.625rem] font-bold"
                  style={{
                    backgroundColor: statusBadgeStyle.bg,
                    color: statusBadgeStyle.fg,
                    borderRadius: `${tokens.pillRadiusPx}px`,
                  }}
                >
                  {srsStatus}
                </span>
                {showDeckLabel && (
                  <span className="text-[0.625rem] font-medium truncate" style={{ color: colors.muted }}>
                    • {showDeckLabel}
                  </span>
                )}
              </div>

              {hideMeanings ? (
                <p className="text-xs italic truncate" style={{ color: colors.badgeWarningText }}>
                  Tap to open entry &amp; reveal meaning…
                </p>
              ) : (
                previewText && (
                  <p className="text-xs es-clamp-2" style={{ color: colors.ink }}>
                    {previewText}
                  </p>
                )
              )}
            </>
          ) : hideMeanings ? (
            <p className="text-[0.6875rem] italic truncate" style={{ color: colors.badgeWarningText }}>
              Recall • Tap to reveal
            </p>
          ) : null}
        </div>

        <div className="flex items-center gap-1 flex-shrink-0">
          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              speakText(entry.word, {
                lang: resolveSpeechLocale(entry.language, entry.languageVariant),
              });
              onRecordLookup?.(deckId, entry);
            }}
            className="min-w-[44px] min-h-[44px] flex items-center justify-center border focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.tealDark,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
            title="Pronounce word"
            aria-label={`Pronounce ${entry.word}`}
          >
            <Volume2 className="w-4 h-4" />
          </button>
          {showPreviewsInList && (
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                onToggleBookmark(deckId, entry.id);
                onRecordLookup?.(deckId, entry);
              }}
              className="min-w-[44px] min-h-[44px] flex items-center justify-center border focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
              title="Star word"
              aria-label={`Star ${entry.word}`}
            >
              <Star
                className="w-4 h-4"
                style={{
                  color: entry.isBookmarked ? colors.amber : colors.muted,
                  fill: entry.isBookmarked ? colors.amber : 'none',
                }}
              />
            </button>
          )}
          <ChevronRight className="w-4 h-4 ml-0.5" style={{ color: colors.muted }} />
        </div>
      </div>
    );
  }
);

VocabularyWordCard.displayName = 'VocabularyWordCard';
