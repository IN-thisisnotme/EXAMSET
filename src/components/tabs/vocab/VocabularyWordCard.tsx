import React from 'react';
import { ChevronRight, Star, Volume2 } from 'lucide-react';
import { useTheme } from '../../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../../theme/colors';
import { FlashcardSrsStatus, VocabularyEntry } from '../../../types/phase4';
import { resolveSpeechLocale, speakText } from '../../../utils/browserSpeech';

interface VocabularyWordCardProps {
  deckId: string;
  entry: VocabularyEntry;
  srsStatus?: FlashcardSrsStatus;
  hideMeanings?: boolean;
  showDeckLabel?: string;
  onOpenWordDetail: (deckId: string, entry: VocabularyEntry) => void;
  onToggleBookmark: (deckId: string, entryId: string) => void;
  onRecordLookup?: (deckId: string, entry: VocabularyEntry) => void;
}

/**
 * Compact, scannable Oxford-style dictionary row card.
 * Tapping the row opens the dedicated VocabularyWordDetailView for full definition,
 * examples, lexical network, usage notes, topic folders, #tags, SM-2 recall, and delete.
 *
 * [DEPRECATED 2026-12-04] Reason: Replaced inline multi-section word card in lists with scannable Oxford row + dedicated Word Detail route (#/vocab/<lang>/word/<deckId>/<entryId>). Restore if: inline list details are desired.
 */
export const VocabularyWordCard: React.FC<VocabularyWordCardProps> = React.memo(
  ({
    deckId,
    entry,
    srsStatus = 'NEW',
    hideMeanings = false,
    showDeckLabel,
    onOpenWordDetail,
    onToggleBookmark,
    onRecordLookup,
  }) => {
    const { colors, tokens } = useTheme();
    const previewText = entry.meaning || entry.translation || '';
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
          transitionDuration: `${tokens.motionMs(140)}ms`,
        }}
      >
        <div className="min-w-0 flex-1 space-y-1">
          {/* Headword + italic phonetic */}
          <div className="flex items-baseline gap-2 min-w-0 flex-wrap">
            <span className="text-base font-black truncate" style={{ color: colors.inkBold }}>
              {entry.word}
            </span>
            {entry.pronunciation && (
              <span className="font-mono italic text-xs truncate" style={{ color: colors.tealDark }}>
                {entry.pronunciation}
              </span>
            )}
          </div>

          {/* POS + Level + SM-2 Status + optional source deck */}
          <div className="es-scroll-row min-w-0 max-w-full gap-1.5 items-center">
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

          {/* 1-line meaning preview (respecting Hide Meanings) */}
          {hideMeanings ? (
            <p className="text-xs italic truncate" style={{ color: colors.badgeWarningText }}>
              Tap to open entry &amp; reveal meaning…
            </p>
          ) : (
            previewText && (
              <p className="text-xs truncate" style={{ color: colors.ink }}>
                {previewText}
              </p>
            )
          )}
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
          <ChevronRight className="w-4 h-4 ml-0.5" style={{ color: colors.muted }} />
        </div>
      </div>
    );
  }
);

VocabularyWordCard.displayName = 'VocabularyWordCard';
