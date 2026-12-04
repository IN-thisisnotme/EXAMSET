import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowLeft,
  Brain,
  Check,
  Folder,
  Hash,
  Link2,
  Star,
  Trash2,
  Volume2,
  X,
} from 'lucide-react';
import { useTheme } from '../../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../../theme/colors';
import {
  FlashcardSrsState,
  FlashcardSrsStatus,
  SrsRating,
  VocabularyDeck,
  VocabularyEntry,
} from '../../../types/phase4';
import { resolveSpeechLocale, speakText } from '../../../utils/browserSpeech';
import { SpacedRepetitionEngine } from '../../../utils/spacedRepetitionEngine';
import { extractVocabTags } from '../../../utils/vocabularyFolderUtils';

export interface VocabularyWordDetailViewProps {
  language: string;
  deck: VocabularyDeck;
  entry: VocabularyEntry;
  englishVariant: string;
  srsState?: FlashcardSrsState;
  srsStatus: FlashcardSrsStatus;
  backLabel: string;
  linkedFolderIds: string[];
  folderBreadcrumbById: Map<string, string>;
  canRemoveTag: boolean;
  onBack: () => void;
  onToggleBookmark: (deckId: string, entryId: string) => void;
  onDeleteWord: (deckId: string, entryId: string) => void;
  onRateEntry: (deckId: string, entryId: string, rating: SrsRating) => void;
  onOpenFolder?: (folderId: string) => void;
  onRequestUnlinkFolder?: (target: {
    word: string;
    entryId: string;
    folderId: string;
    folderName: string;
  }) => void;
  onTapTag?: (tag: string) => void;
  onRequestRemoveTag?: (target: {
    deckId: string;
    word: string;
    entryId: string;
    tag: string;
  }) => void;
}

const SRS_RATINGS: Array<{ rating: SrsRating; label: string }> = [
  { rating: 'AGAIN', label: 'Again' },
  { rating: 'HARD', label: 'Hard' },
  { rating: 'GOOD', label: 'Good' },
  { rating: 'EASY', label: 'Easy' },
];

export const VocabularyWordDetailView: React.FC<VocabularyWordDetailViewProps> = ({
  language,
  deck,
  entry,
  englishVariant,
  srsState,
  srsStatus,
  backLabel,
  linkedFolderIds,
  folderBreadcrumbById,
  canRemoveTag,
  onBack,
  onToggleBookmark,
  onDeleteWord,
  onRateEntry,
  onOpenFolder,
  onRequestUnlinkFolder,
  onTapTag,
  onRequestRemoveTag,
}) => {
  const { colors, tokens } = useTheme();
  const [deleteArmed, setDeleteArmed] = useState(false);
  const [copiedLink, setCopiedLink] = useState(false);
  const [lastRatedFeedback, setLastRatedFeedback] = useState<string | null>(null);

  useEffect(() => {
    setDeleteArmed(false);
    setCopiedLink(false);
    setLastRatedFeedback(null);
  }, [deck.id, entry.id]);

  const effectiveLang = (entry.language || deck.language || language || 'English').trim();
  const isEnglish = effectiveLang.toLowerCase() === 'english';
  const originBadge = (entry.languageVariant || (isEnglish ? englishVariant : '')).trim();
  const speechLocale = resolveSpeechLocale(
    effectiveLang,
    entry.languageVariant || (isEnglish ? englishVariant : undefined)
  );
  const entryTags = useMemo(() => extractVocabTags(entry.glossaryDetails), [entry.glossaryDetails]);
  const categoryLabel = (entry.glossaryDetails?.categoryLabel || '').trim();
  const levelBadge = (entry.customLevelLabel || entry.levelCode || deck.customLevelLabel || deck.levelCode).trim();
  const intervalPreviews = useMemo(
    () => SpacedRepetitionEngine.previewNextIntervalLabels(srsState),
    [srsState]
  );

  const statusColors = useMemo(() => {
    switch (srsStatus) {
      case 'NEW':
        return { bg: colors.tealLight, fg: colors.tealDark };
      case 'DUE':
        return { bg: colors.badgeWarningBg, fg: colors.badgeWarningText };
      case 'LEARNING':
        return { bg: colors.surfaceVariant, fg: colors.inkBold };
      case 'MASTERED':
        return { bg: colors.greenLight, fg: colors.greenDark };
    }
  }, [srsStatus, colors]);

  const handleCopyLink = async () => {
    if (typeof window === 'undefined') return;
    const url = window.location.href;
    try {
      if (navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(url);
      } else {
        const ta = document.createElement('textarea');
        ta.value = url;
        ta.style.position = 'fixed';
        ta.style.opacity = '0';
        document.body.appendChild(ta);
        ta.select();
        document.execCommand('copy');
        document.body.removeChild(ta);
      }
      setCopiedLink(true);
      window.setTimeout(() => setCopiedLink(false), 2000);
    } catch {
      // Ignore clipboard permission failures in restricted sandboxes
    }
  };

  return (
    <div
      data-testid="vocab-word-detail-view"
      style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingMdPx}px` }}
    >
      {/* Oxford Dictionary Header Bar */}
      <div
        className="border flex flex-wrap items-center justify-between gap-2.5"
        style={{
          ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
          backgroundColor: colors.surfaceVariant,
        }}
      >
        <div className="flex items-center gap-3 min-w-0 flex-1">
          <button
            type="button"
            onClick={onBack}
            className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold flex-shrink-0 focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <ArrowLeft className="w-4 h-4" />
            <span>{backLabel}</span>
          </button>

          <div className="min-w-0">
            <div className="text-xs font-black truncate" style={{ color: colors.inkBold }}>
              {deck.title || effectiveLang}
            </div>
            <div className="text-[0.6875rem] truncate" style={{ color: colors.muted }}>
              {effectiveLang} • {levelBadge} • {srsStatus}
            </div>
          </div>
        </div>

        <div className="flex items-center gap-1.5 flex-wrap">
          <button
            type="button"
            onClick={() => onToggleBookmark(deck.id, entry.id)}
            className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: entry.isBookmarked ? colors.amberLight : colors.surface,
              borderColor: entry.isBookmarked ? colors.amber : colors.border,
              color: entry.isBookmarked ? colors.amber : colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
            aria-label={entry.isBookmarked ? `Remove ${entry.word} bookmark` : `Bookmark ${entry.word}`}
            title={entry.isBookmarked ? 'Bookmarked' : 'Bookmark word'}
          >
            <Star
              className="w-4 h-4"
              style={{
                color: entry.isBookmarked ? colors.amber : colors.muted,
                fill: entry.isBookmarked ? colors.amber : 'none',
              }}
            />
            <span className="hidden sm:inline">{entry.isBookmarked ? 'Saved' : 'Save'}</span>
          </button>

          <button
            type="button"
            onClick={handleCopyLink}
            className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: copiedLink ? colors.tealLight : colors.surface,
              borderColor: copiedLink ? colors.teal : colors.border,
              color: copiedLink ? colors.tealDark : colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
            title="Copy direct link to this word entry"
            aria-label="Copy link to word entry"
          >
            {copiedLink ? <Check className="w-4 h-4" /> : <Link2 className="w-4 h-4" />}
            <span>{copiedLink ? 'Copied!' : 'Copy Link'}</span>
          </button>

          {deleteArmed ? (
            <div className="flex items-center gap-1">
              <button
                type="button"
                onClick={() => onDeleteWord(deck.id, entry.id)}
                className="px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
                style={{
                  backgroundColor: colors.badgeDangerBg,
                  borderColor: colors.red,
                  color: colors.badgeDangerText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Confirm Delete
              </button>
              <button
                type="button"
                onClick={() => setDeleteArmed(false)}
                className="px-2.5 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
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
              onClick={() => setDeleteArmed(true)}
              className="min-w-[44px] min-h-[44px] px-2.5 flex items-center justify-center border focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.red,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
              aria-label={`Remove ${entry.word}`}
              title="Remove word"
            >
              <Trash2 className="w-4 h-4" />
            </button>
          )}
        </div>
      </div>

      {/* 1. Hero Headword + Pronunciation + Metadata Pills */}
      <div
        className="border space-y-3"
        style={resolveCardSurfaceCss(colors, tokens, {
          selected: true,
          highlightColor: colors.teal,
          includePadding: true,
        })}
      >
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0 flex-1 space-y-1.5">
            <h2
              className="text-2xl sm:text-3xl font-black tracking-tight break-words"
              style={{ color: colors.inkBold }}
            >
              {entry.word}
            </h2>

            {(originBadge || entry.pronunciation) && (
              <div className="flex items-center gap-2 flex-wrap">
                {originBadge && (
                  <span
                    className="px-2 py-0.5 text-[0.6875rem] font-extrabold"
                    style={{
                      backgroundColor: colors.badgeWarningBg,
                      color: colors.badgeWarningText,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    {originBadge}
                  </span>
                )}
                {entry.pronunciation && (
                  <span
                    className="font-mono italic text-sm font-semibold"
                    style={{ color: colors.tealDark }}
                  >
                    {entry.pronunciation}
                  </span>
                )}
              </div>
            )}
          </div>

          <button
            type="button"
            onClick={() => speakText(entry.word, { lang: speechLocale })}
            className="w-12 h-12 min-w-[48px] min-h-[48px] rounded-full flex items-center justify-center border flex-shrink-0 focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.tealLight,
              borderColor: colors.teal,
              color: colors.tealDark,
            }}
            aria-label={`Pronounce ${entry.word}`}
            title="Pronounce word"
          >
            <Volume2 className="w-5 h-5" />
          </button>
        </div>

        <div className="flex items-center gap-1.5 flex-wrap">
          {entry.partOfSpeech && (
            <span
              className="px-2.5 py-1 text-[0.6875rem] font-bold border"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.pillRadiusPx}px`,
              }}
            >
              {entry.partOfSpeech}
            </span>
          )}
          <span
            className="px-2.5 py-1 text-[0.6875rem] font-bold"
            style={{
              backgroundColor: colors.tealLight,
              color: colors.tealDark,
              borderRadius: `${tokens.pillRadiusPx}px`,
            }}
          >
            {levelBadge}
          </span>
          <span
            className="px-2.5 py-1 text-[0.6875rem] font-bold"
            style={{
              backgroundColor: statusColors.bg,
              color: statusColors.fg,
              borderRadius: `${tokens.pillRadiusPx}px`,
            }}
          >
            {srsStatus}
          </span>
          {categoryLabel && (
            <span
              className="px-2.5 py-1 text-[0.6875rem] font-bold"
              style={{
                backgroundColor: colors.blueLight,
                color: colors.inkBold,
                borderRadius: `${tokens.pillRadiusPx}px`,
              }}
            >
              {categoryLabel}
            </span>
          )}
        </div>
      </div>

      {/* 2. Definition & Bridge Translation */}
      <div
        className="border space-y-2.5"
        style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
      >
        <div
          className="text-[0.625rem] font-black uppercase tracking-wider"
          style={{ color: colors.muted }}
        >
          Definition
        </div>
        <p
          className={`text-sm sm:text-base font-semibold ${
            tokens.distractionFreeReading ? 'leading-[1.75]' : 'leading-relaxed'
          }`}
          style={{ color: colors.inkBold }}
        >
          {entry.meaning || 'No definition recorded yet.'}
        </p>

        {entry.translation && (
          <div
            className="p-3 border space-y-0.5"
            style={{
              backgroundColor: colors.tealLight,
              borderColor: colors.teal,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <div
              className="text-[0.625rem] font-black uppercase tracking-wider"
              style={{ color: colors.tealDark }}
            >
              {(entry.translationLanguage || 'Bridge Translation').trim()}
            </div>
            <div className="text-sm font-bold" style={{ color: colors.tealDark }}>
              {entry.translation}
            </div>
          </div>
        )}
      </div>

      {/* 3. Contextual Examples */}
      {entry.examples.length > 0 && (
        <div
          className="border space-y-2.5"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <div
            className="text-[0.625rem] font-black uppercase tracking-wider"
            style={{ color: colors.muted }}
          >
            Contextual Examples ({entry.examples.length})
          </div>
          <div className="space-y-2">
            {entry.examples.map((ex, idx) => (
              <div
                key={idx}
                className="p-3 border flex items-start justify-between gap-2.5"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.borderLight,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <div className="min-w-0 flex-1 space-y-1">
                  <div
                    className="text-[0.625rem] font-black uppercase tracking-wider"
                    style={{ color: colors.tealDark }}
                  >
                    {ex.context}
                  </div>
                  <p
                    className={`text-xs sm:text-sm font-medium ${
                      tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'
                    }`}
                    style={{ color: colors.inkBold }}
                  >
                    {ex.sentence}
                  </p>
                  {ex.translation && (
                    <p className="text-xs italic" style={{ color: colors.muted }}>
                      {ex.translation}
                    </p>
                  )}
                </div>
                <button
                  type="button"
                  onClick={() => speakText(ex.sentence, { lang: speechLocale })}
                  className="min-w-[44px] min-h-[44px] flex items-center justify-center border flex-shrink-0 focus-visible:outline-none focus-visible:ring-2"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.tealDark,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                  aria-label={`Listen to example ${idx + 1}`}
                  title="Listen to example"
                >
                  <Volume2 className="w-4 h-4" />
                </button>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* 4. Lexical Network & Usage Note */}
      {(entry.synonyms.length > 0 ||
        entry.antonyms.length > 0 ||
        entry.collocations.length > 0 ||
        Boolean(entry.usageNote)) && (
        <div
          className="border space-y-3"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <div
            className="text-[0.625rem] font-black uppercase tracking-wider"
            style={{ color: colors.muted }}
          >
            Lexical Network &amp; Usage
          </div>

          {entry.synonyms.length > 0 && (
            <div className="space-y-1.5">
              <div className="text-[0.6875rem] font-bold" style={{ color: colors.muted }}>
                Synonyms
              </div>
              <div className="flex flex-wrap gap-1.5">
                {entry.synonyms.map((syn) => (
                  <span
                    key={syn}
                    className="px-2.5 py-1 text-xs font-semibold"
                    style={{
                      backgroundColor: colors.tealLight,
                      color: colors.tealDark,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    ≈ {syn}
                  </span>
                ))}
              </div>
            </div>
          )}

          {entry.antonyms.length > 0 && (
            <div className="space-y-1.5">
              <div className="text-[0.6875rem] font-bold" style={{ color: colors.muted }}>
                Antonyms
              </div>
              <div className="flex flex-wrap gap-1.5">
                {entry.antonyms.map((ant) => (
                  <span
                    key={ant}
                    className="px-2.5 py-1 text-xs font-semibold"
                    style={{
                      backgroundColor: colors.redLight,
                      color: colors.red,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    ≠ {ant}
                  </span>
                ))}
              </div>
            </div>
          )}

          {entry.collocations.length > 0 && (
            <div className="space-y-1.5">
              <div className="text-[0.6875rem] font-bold" style={{ color: colors.muted }}>
                Collocations
              </div>
              <div className="flex flex-wrap gap-1.5">
                {entry.collocations.map((col) => (
                  <span
                    key={col}
                    className="px-2.5 py-1 text-xs font-medium border"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.borderLight,
                      color: colors.inkBold,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    • {col}
                  </span>
                ))}
              </div>
            </div>
          )}

          {entry.usageNote && (
            <div
              className="p-3 border space-y-1"
              style={{
                backgroundColor: colors.badgeWarningBg,
                borderColor: colors.amber,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <div
                className="text-[0.625rem] font-black uppercase tracking-wider"
                style={{ color: colors.badgeWarningText }}
              >
                Usage Note
              </div>
              <p
                className={`text-xs ${
                  tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'
                }`}
                style={{ color: colors.inkBold }}
              >
                {entry.usageNote}
              </p>
            </div>
          )}
        </div>
      )}

      {/* 5. Topic Folders & #Tags */}
      {(linkedFolderIds.length > 0 || entryTags.length > 0) && (
        <div
          className="border space-y-3"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <div
            className="text-[0.625rem] font-black uppercase tracking-wider"
            style={{ color: colors.muted }}
          >
            Topics &amp; Tags
          </div>

          {linkedFolderIds.length > 0 && (
            <div className="flex flex-wrap gap-1.5">
              {linkedFolderIds.map((fId) => {
                const crumb = folderBreadcrumbById.get(fId);
                if (!crumb) return null;
                return (
                  <span
                    key={fId}
                    className="inline-flex items-center gap-1 px-2.5 py-1 min-h-[40px] border text-xs font-semibold"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.borderLight,
                      color: colors.inkBold,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    <button
                      type="button"
                      onClick={() => onOpenFolder?.(fId)}
                      disabled={!onOpenFolder}
                      className="inline-flex items-center gap-1.5 min-h-[32px] hover:underline focus-visible:outline-none focus-visible:ring-2"
                      title={`Open topic folder ${crumb}`}
                    >
                      <Folder className="w-3.5 h-3.5" style={{ color: colors.tealDark }} />
                      <span>{crumb}</span>
                    </button>
                    {onRequestUnlinkFolder && (
                      <button
                        type="button"
                        onClick={() =>
                          onRequestUnlinkFolder({
                            word: entry.word,
                            entryId: entry.id,
                            folderId: fId,
                            folderName: crumb,
                          })
                        }
                        className="ml-1 min-w-[28px] min-h-[28px] flex items-center justify-center rounded hover:opacity-75"
                        title={`Unlink from ${crumb}`}
                        aria-label={`Unlink ${entry.word} from ${crumb}`}
                      >
                        <X className="w-3.5 h-3.5" style={{ color: colors.muted }} />
                      </button>
                    )}
                  </span>
                );
              })}
            </div>
          )}

          {entryTags.length > 0 && (
            <div className="flex flex-wrap gap-1.5">
              {entryTags.map((tag) => (
                <span
                  key={tag}
                  className="inline-flex items-center gap-1 px-2.5 py-1 min-h-[40px] border text-xs font-bold"
                  style={{
                    backgroundColor: colors.blueLight,
                    borderColor: colors.teal,
                    color: colors.tealDark,
                    borderRadius: `${tokens.pillRadiusPx}px`,
                  }}
                >
                  <button
                    type="button"
                    onClick={() => onTapTag?.(tag)}
                    disabled={!onTapTag}
                    className="inline-flex items-center gap-0.5 min-h-[32px] hover:underline focus-visible:outline-none focus-visible:ring-2"
                    title={`View all words tagged #${tag}`}
                  >
                    <Hash className="w-3 h-3" />
                    <span>{tag}</span>
                  </button>
                  {canRemoveTag && onRequestRemoveTag && (
                    <button
                      type="button"
                      onClick={() =>
                        onRequestRemoveTag({
                          deckId: deck.id,
                          word: entry.word,
                          entryId: entry.id,
                          tag,
                        })
                      }
                      className="ml-1 min-w-[28px] min-h-[28px] flex items-center justify-center rounded hover:opacity-75"
                      title={`Remove #${tag}`}
                      aria-label={`Remove tag ${tag} from ${entry.word}`}
                    >
                      <X className="w-3.5 h-3.5" style={{ color: colors.muted }} />
                    </button>
                  )}
                </span>
              ))}
            </div>
          )}
        </div>
      )}

      {/* 6. Quick Active Recall Bar (SM-2) */}
      <div
        className="border space-y-2.5"
        style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
      >
        <div className="flex items-center gap-1.5">
          <Brain className="w-4 h-4" style={{ color: colors.teal }} />
          <span
            className="text-[0.625rem] font-black uppercase tracking-wider"
            style={{ color: colors.muted }}
          >
            Quick Active Recall (SM-2)
          </span>
        </div>

        {lastRatedFeedback && (
          <div className="text-xs font-bold" style={{ color: colors.tealDark }}>
            {lastRatedFeedback}
          </div>
        )}

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
          {SRS_RATINGS.map(({ rating, label }) => {
            const nextLabel = intervalPreviews[rating] || '';
            const style =
              rating === 'AGAIN'
                ? { bg: colors.badgeDangerBg, fg: colors.badgeDangerText, border: colors.red }
                : rating === 'HARD'
                ? { bg: colors.badgeWarningBg, fg: colors.badgeWarningText, border: colors.amber }
                : rating === 'GOOD'
                ? { bg: colors.tealLight, fg: colors.tealDark, border: colors.teal }
                : { bg: colors.greenLight, fg: colors.greenDark, border: colors.green };

            return (
              <button
                key={rating}
                type="button"
                onClick={() => {
                  onRateEntry(deck.id, entry.id, rating);
                  setLastRatedFeedback(`Rated ${label} • Next interval: ${nextLabel}`);
                }}
                className="flex flex-col items-center justify-center py-2 px-3 min-h-[48px] border text-center focus-visible:outline-none focus-visible:ring-2"
                style={{
                  backgroundColor: style.bg,
                  borderColor: style.border,
                  color: style.fg,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <span className="text-xs font-black">{label}</span>
                <span className="text-[0.625rem] font-semibold opacity-85">{nextLabel}</span>
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
};
