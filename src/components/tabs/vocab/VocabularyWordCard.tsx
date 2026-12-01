import React from 'react';
import { Folder, Hash, Star, Trash2, Volume2, X } from 'lucide-react';
import { useTheme } from '../../../theme/ThemeProvider';
import { VocabularyEntry } from '../../../types/phase4';
import { resolveSpeechLocale, speakText } from '../../../utils/browserSpeech';
import { extractVocabTags } from '../../../utils/vocabularyFolderUtils';

interface VocabularyWordCardProps {
  deckId: string;
  entry: VocabularyEntry;
  showDeckLabel?: string;
  linkedFolderIds: string[];
  folderBreadcrumbById: Map<string, string>;
  selectedTagFilter: string;
  canFilterByTag: boolean;
  isPendingDelete: boolean;
  canRemoveTag: boolean;
  onSelectTagFilter: (tag: string) => void;
  onRequestUnlinkFolder: (target: {
    word: string;
    entryId: string;
    folderId: string;
    folderName: string;
  }) => void;
  onRequestRemoveTag: (target: {
    deckId: string;
    word: string;
    entryId: string;
    tag: string;
  }) => void;
  onToggleBookmark: (deckId: string, entryId: string) => void;
  onArmDeleteWord: (key: string) => void;
  onConfirmDeleteWord: (deckId: string, entryId: string) => void;
}

export const VocabularyWordCard: React.FC<VocabularyWordCardProps> = React.memo(
  ({
    deckId,
    entry,
    showDeckLabel,
    linkedFolderIds,
    folderBreadcrumbById,
    selectedTagFilter,
    canFilterByTag,
    isPendingDelete,
    canRemoveTag,
    onSelectTagFilter,
    onRequestUnlinkFolder,
    onRequestRemoveTag,
    onToggleBookmark,
    onArmDeleteWord,
    onConfirmDeleteWord,
  }) => {
    const { colors } = useTheme();
    const categoryLabel = (entry.glossaryDetails?.categoryLabel || '').trim();
    const entryTags = extractVocabTags(entry.glossaryDetails);

    return (
      <div
        data-scroll-anchor={`vocab-word-${deckId}-${entry.id}`}
        className="p-4 rounded-xl border space-y-2"
        style={{
          backgroundColor: entry.isBookmarked ? colors.amberLight : colors.surfaceVariant,
          borderColor: entry.isBookmarked ? colors.amber : colors.border,
        }}
      >
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0 flex-1">
            <div className="es-scroll-row min-w-0 max-w-full gap-2">
              <span className="text-base font-black" style={{ color: colors.inkBold }}>
                {entry.word}
              </span>
              {entry.pronunciation && (
                <span className="font-mono text-xs" style={{ color: colors.muted }}>
                  {entry.pronunciation}
                </span>
              )}
              <span
                className="px-2 py-0.5 rounded text-[0.625rem] font-bold border"
                style={{
                  backgroundColor: colors.tealLight,
                  color: colors.tealDark,
                  borderColor: colors.teal,
                }}
              >
                {entry.customLevelLabel || entry.levelCode}
              </span>
              {entry.partOfSpeech && (
                <span
                  className="px-2 py-0.5 rounded text-[0.625rem] font-semibold border"
                  style={{
                    backgroundColor: colors.surface,
                    color: colors.ink,
                    borderColor: colors.border,
                  }}
                >
                  {entry.partOfSpeech}
                </span>
              )}
              {categoryLabel && (
                <span
                  className="px-2 py-0.5 rounded text-[0.625rem] font-bold"
                  style={{ backgroundColor: colors.tealLight, color: colors.tealDark }}
                >
                  {categoryLabel}
                </span>
              )}
              {showDeckLabel && (
                <span className="text-[0.625rem] font-semibold" style={{ color: colors.muted }}>
                  • {showDeckLabel}
                </span>
              )}
            </div>

            {linkedFolderIds.length > 0 && (
              <div className="es-scroll-row min-w-0 max-w-full gap-1.5 mt-1.5">
                {linkedFolderIds.map((fId) => {
                  const crumb = folderBreadcrumbById.get(fId);
                  if (!crumb) return null;
                  return (
                    <span
                      key={fId}
                      className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md border text-[0.625rem] font-semibold"
                      style={{
                        backgroundColor: colors.surface,
                        borderColor: colors.borderLight,
                        color: colors.inkBold,
                      }}
                    >
                      <Folder className="w-3 h-3" style={{ color: colors.tealDark }} />
                      <span>{crumb}</span>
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
                        className="ml-0.5 hover:opacity-75"
                        title={`Unlink from ${crumb}`}
                        aria-label={`Unlink ${entry.word} from ${crumb}`}
                      >
                        <X className="w-3 h-3" style={{ color: colors.muted }} />
                      </button>
                    </span>
                  );
                })}
              </div>
            )}

            {entryTags.length > 0 && (
              <div className="es-scroll-row min-w-0 max-w-full gap-1.5 mt-1.5">
                {entryTags.map((tag) => {
                  const isActiveTag = selectedTagFilter.toLowerCase() === tag.toLowerCase();
                  return (
                    <span
                      key={tag}
                      className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md border text-[0.625rem] font-bold"
                      style={
                        isActiveTag
                          ? {
                              backgroundColor: colors.primaryButtonBg,
                              borderColor: colors.primaryButtonBg,
                              color: colors.primaryButtonText,
                            }
                          : {
                              backgroundColor: colors.surface,
                              borderColor: colors.border,
                              color: colors.tealDark,
                            }
                      }
                    >
                      <button
                        type="button"
                        onClick={() => {
                          if (canFilterByTag) {
                            onSelectTagFilter(tag);
                          }
                        }}
                        className="inline-flex items-center gap-0.5"
                        title={`Filter by #${tag}`}
                      >
                        <Hash className="w-2.5 h-2.5" />
                        <span>{tag}</span>
                      </button>
                      {canRemoveTag && (
                        <button
                          type="button"
                          onClick={() =>
                            onRequestRemoveTag({
                              deckId,
                              word: entry.word,
                              entryId: entry.id,
                              tag,
                            })
                          }
                          className="ml-0.5 hover:opacity-75"
                          title={`Remove #${tag}`}
                          aria-label={`Remove tag ${tag} from ${entry.word}`}
                        >
                          <X className="w-2.5 h-2.5" />
                        </button>
                      )}
                    </span>
                  );
                })}
              </div>
            )}

            <p className="text-xs font-bold mt-1" style={{ color: colors.inkBold }}>
              {entry.meaning}
            </p>
            {entry.translation && (
              <p className="text-xs font-semibold mt-0.5" style={{ color: colors.tealDark }}>
                Translation: {entry.translation}
              </p>
            )}
          </div>

          <div className="flex items-center gap-1 flex-shrink-0">
            <button
              type="button"
              onClick={() =>
                speakText(entry.word, {
                  lang: resolveSpeechLocale(entry.language, entry.languageVariant),
                })
              }
              className="p-1.5 rounded-lg border"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.tealDark,
              }}
              title="Pronounce word"
            >
              <Volume2 className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              onClick={() => onToggleBookmark(deckId, entry.id)}
              className="p-1.5 rounded-lg border"
              style={{ backgroundColor: colors.surface, borderColor: colors.border }}
              title="Star word"
            >
              <Star
                className="w-3.5 h-3.5"
                style={{
                  color: entry.isBookmarked ? colors.amber : colors.muted,
                  fill: entry.isBookmarked ? colors.amber : 'none',
                }}
              />
            </button>
            {isPendingDelete ? (
              <button
                type="button"
                onClick={() => onConfirmDeleteWord(deckId, entry.id)}
                className="px-2 py-1 rounded-lg border font-bold text-[0.625rem]"
                style={{
                  backgroundColor: colors.badgeDangerBg,
                  borderColor: colors.red,
                  color: colors.badgeDangerText,
                }}
              >
                Delete
              </button>
            ) : (
              <button
                type="button"
                onClick={() => onArmDeleteWord(`${deckId}-${entry.id}`)}
                className="p-1.5 rounded-lg border"
                style={{
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  color: colors.red,
                }}
                title="Remove word"
              >
                <Trash2 className="w-3.5 h-3.5" />
              </button>
            )}
          </div>
        </div>

        {entry.examples.length > 0 && (
          <div
            className="text-xs space-y-0.5 pl-2 border-l-2"
            style={{ borderColor: colors.teal, color: colors.ink }}
          >
            {entry.examples.map((ex, i) => (
              <div key={i}>
                <span className="font-bold mr-1" style={{ color: colors.muted }}>
                  [{ex.context}]
                </span>
                {ex.sentence}
              </div>
            ))}
          </div>
        )}

        {(entry.synonyms.length > 0 || entry.collocations.length > 0 || entry.usageNote) && (
          <div className="space-y-1 text-[0.6875rem]" style={{ color: colors.muted }}>
            {(entry.synonyms.length > 0 || entry.collocations.length > 0) && (
              <div className="es-scroll-row min-w-0 max-w-full gap-3">
                {entry.synonyms.length > 0 && (
                  <span>
                    <strong style={{ color: colors.ink }}>Synonyms:</strong> {entry.synonyms.join(', ')}
                  </span>
                )}
                {entry.collocations.length > 0 && (
                  <span>
                    <strong style={{ color: colors.ink }}>Collocations:</strong>{' '}
                    {entry.collocations.join(', ')}
                  </span>
                )}
              </div>
            )}
            {entry.usageNote && (
              <p className="leading-relaxed">
                <strong style={{ color: colors.ink }}>Note:</strong> {entry.usageNote}
              </p>
            )}
          </div>
        )}
      </div>
    );
  }
);

VocabularyWordCard.displayName = 'VocabularyWordCard';
