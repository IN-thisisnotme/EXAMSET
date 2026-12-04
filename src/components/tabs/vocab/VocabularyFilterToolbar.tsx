import React from 'react';
import { Eye, EyeOff, Search, Star } from 'lucide-react';
import { useTheme } from '../../../theme/ThemeProvider';

interface VocabularyFilterToolbarProps {
  searchPlaceholder: string;
  deckSearch: string;
  onChangeDeckSearch: (val: string) => void;
  starredOnly: boolean;
  onToggleStarredOnly: () => void;
  hideMeanings?: boolean;
  onToggleHideMeanings?: () => void;
  categoryOptions?: string[];
  selectedCategoryFilter: string;
  onChangeCategoryFilter: (cat: string) => void;
  tagOptions: string[];
  selectedTagFilter: string;
  onChangeTagFilter: (tag: string) => void;
  showAllFilterTags: boolean;
  onToggleShowAllFilterTags: () => void;
  posOptions?: string[];
  selectedPosFilter: string;
  onChangePosFilter: (pos: string) => void;
}

export const VocabularyFilterToolbar: React.FC<VocabularyFilterToolbarProps> = ({
  searchPlaceholder,
  deckSearch,
  onChangeDeckSearch,
  starredOnly,
  onToggleStarredOnly,
  hideMeanings = false,
  onToggleHideMeanings,
  categoryOptions = [],
  selectedCategoryFilter,
  onChangeCategoryFilter,
  tagOptions,
  selectedTagFilter,
  onChangeTagFilter,
  showAllFilterTags,
  onToggleShowAllFilterTags,
  posOptions = [],
  selectedPosFilter,
  onChangePosFilter,
}) => {
  const { colors, tokens } = useTheme();

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingSmPx}px` }}>
      <div className="es-scroll-row min-w-0 max-w-full gap-2 items-center">
        <div className="relative flex-1 min-w-[200px]">
          <Search
            className="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
            style={{ color: colors.muted }}
          />
          <input
            type="text"
            value={deckSearch}
            onChange={(e) => onChangeDeckSearch(e.target.value)}
            placeholder={searchPlaceholder}
            aria-label={searchPlaceholder}
            className="w-full pl-9 pr-3 py-2 min-h-[44px] border text-xs focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          />
        </div>

        <button
          type="button"
          onClick={onToggleStarredOnly}
          className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
          style={{
            borderRadius: `${tokens.controlRadiusPx}px`,
            transition: `background-color ${tokens.motionMs(160)}ms ease, border-color ${tokens.motionMs(160)}ms ease`,
            ...(starredOnly
              ? {
                  backgroundColor: colors.badgeWarningBg,
                  borderColor: colors.amber,
                  color: colors.badgeWarningText,
                }
              : {
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.ink,
                }),
          }}
        >
          <Star className="w-3.5 h-3.5" />
          Starred Only
        </button>

        {onToggleHideMeanings && (
          <button
            type="button"
            onClick={onToggleHideMeanings}
            className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              borderRadius: `${tokens.controlRadiusPx}px`,
              transition: `background-color ${tokens.motionMs(160)}ms ease, border-color ${tokens.motionMs(160)}ms ease`,
              ...(hideMeanings
                ? {
                    backgroundColor: colors.amberLight,
                    borderColor: colors.amber,
                    color: colors.badgeWarningText,
                  }
                : {
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    color: colors.ink,
                  }),
            }}
            aria-label="Toggle hide meanings for quick recall"
          >
            {hideMeanings ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
            {hideMeanings ? 'Hidden' : 'Recall'}
          </button>
        )}
      </div>

      {categoryOptions.length > 0 && (
        <div className="es-scroll-row min-w-0 max-w-full gap-1.5 text-xs items-center">
          <span className="font-bold text-[0.6875rem] min-h-[44px] inline-flex items-center" style={{ color: colors.muted }}>
            Focus:
          </span>
          <button
            type="button"
            onClick={() => onChangeCategoryFilter('')}
            className="px-3 py-1.5 min-h-[44px] border text-[0.6875rem] font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              borderRadius: `${tokens.pillRadiusPx}px`,
              ...(!selectedCategoryFilter
                ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: colors.tealDark }
                : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }),
            }}
          >
            All Focuses
          </button>
          {categoryOptions.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() =>
                onChangeCategoryFilter(
                  selectedCategoryFilter.toLowerCase() === cat.toLowerCase() ? '' : cat
                )
              }
              className="px-3 py-1.5 min-h-[44px] border text-[0.6875rem] font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                borderRadius: `${tokens.pillRadiusPx}px`,
                ...(selectedCategoryFilter.toLowerCase() === cat.toLowerCase()
                  ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: colors.tealDark }
                  : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }),
              }}
            >
              {cat}
            </button>
          ))}
        </div>
      )}

      {tagOptions.length > 0 && (
        <div
          className={
            showAllFilterTags
              ? 'flex flex-wrap gap-1.5 text-xs items-center'
              : 'es-scroll-row min-w-0 max-w-full gap-1.5 text-xs items-center'
          }
        >
          <span
            className="font-bold text-[0.6875rem] min-h-[44px] inline-flex items-center"
            style={{ color: colors.muted }}
          >
            #Tags ({tagOptions.length}):
          </span>
          <button
            type="button"
            onClick={() => onChangeTagFilter('')}
            className="px-3 py-1.5 border text-[0.6875rem] font-bold min-h-[44px] focus-visible:outline-none focus-visible:ring-2"
            style={{
              borderRadius: `${tokens.pillRadiusPx}px`,
              ...(!selectedTagFilter
                ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: colors.tealDark }
                : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }),
            }}
          >
            All Tags
          </button>
          {tagOptions.length > 12 && (
            <button
              type="button"
              onClick={onToggleShowAllFilterTags}
              className="px-3 py-1.5 border text-[0.6875rem] font-bold min-h-[44px] focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.teal,
                color: colors.tealDark,
                borderRadius: `${tokens.pillRadiusPx}px`,
              }}
            >
              {showAllFilterTags ? 'Show fewer' : `All (${tagOptions.length})`}
            </button>
          )}
          {(showAllFilterTags ? tagOptions : tagOptions.slice(0, 12)).map((tag) => (
            <button
              key={tag}
              type="button"
              onClick={() =>
                onChangeTagFilter(selectedTagFilter.toLowerCase() === tag.toLowerCase() ? '' : tag)
              }
              className="px-3 py-1.5 border text-[0.6875rem] font-bold min-h-[44px] focus-visible:outline-none focus-visible:ring-2"
              style={{
                borderRadius: `${tokens.pillRadiusPx}px`,
                ...(selectedTagFilter.toLowerCase() === tag.toLowerCase()
                  ? {
                      backgroundColor: colors.primaryButtonBg,
                      borderColor: colors.primaryButtonBg,
                      color: colors.primaryButtonText,
                    }
                  : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.tealDark }),
              }}
            >
              #{tag}
            </button>
          ))}
        </div>
      )}

      {posOptions.length > 1 && (
        <div className="es-scroll-row min-w-0 max-w-full gap-1.5 text-xs items-center">
          <span className="font-bold text-[0.6875rem] min-h-[44px] inline-flex items-center" style={{ color: colors.muted }}>
            POS:
          </span>
          <button
            type="button"
            onClick={() => onChangePosFilter('')}
            className="px-3 py-1.5 min-h-[44px] border text-[0.6875rem] font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              borderRadius: `${tokens.pillRadiusPx}px`,
              ...(!selectedPosFilter
                ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: colors.tealDark }
                : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }),
            }}
          >
            All POS
          </button>
          {posOptions.map((pos) => (
            <button
              key={pos}
              type="button"
              onClick={() =>
                onChangePosFilter(selectedPosFilter.toLowerCase() === pos.toLowerCase() ? '' : pos)
              }
              className="px-3 py-1.5 min-h-[44px] border text-[0.6875rem] font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                borderRadius: `${tokens.pillRadiusPx}px`,
                ...(selectedPosFilter.toLowerCase() === pos.toLowerCase()
                  ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: colors.tealDark }
                  : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }),
              }}
            >
              {pos}
            </button>
          ))}
        </div>
      )}
    </div>
  );
};
