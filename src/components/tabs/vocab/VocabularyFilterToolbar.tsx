import React, { useEffect, useMemo, useState } from 'react';
import { Eye, EyeOff, Search, SlidersHorizontal, X } from 'lucide-react';
import { useTheme } from '../../../theme/ThemeProvider';

export type VocabStatusFilter = 'ALL' | 'DUE' | 'NEW' | 'MASTERED' | 'BOOKMARKED';

const STATUS_LABELS: Record<VocabStatusFilter, string> = {
  ALL: 'All',
  DUE: 'Due',
  NEW: 'New',
  MASTERED: 'Mastered',
  BOOKMARKED: 'Saved',
};

interface VocabularyFilterToolbarProps {
  searchPlaceholder: string;
  deckSearch: string;
  onChangeDeckSearch: (val: string) => void;
  statusFilter: VocabStatusFilter;
  onChangeStatusFilter: (next: VocabStatusFilter) => void;
  hideMeanings?: boolean;
  onToggleHideMeanings?: () => void;
  showPreviewsInList?: boolean;
  onToggleShowPreviewsInList?: () => void;
  categoryOptions?: string[];
  selectedCategoryFilter?: string;
  onChangeCategoryFilter?: (cat: string) => void;
  tagOptions?: string[];
  selectedTagFilter?: string;
  onChangeTagFilter?: (tag: string) => void;
  posOptions?: string[];
  selectedPosFilter: string;
  onChangePosFilter: (pos: string) => void;
  filteredCount?: number;
  onClearAllFilters?: () => void;
}

// [DEPRECATED 2026-12-05] Reason: Unbounded Focus (categoryLabel) and #Tags pill lists removed from VocabularyFilterToolbar modal sheet; only bounded Status & Part of Speech filters remain. Restore if: Focus or #Tag filter chips are desired again.
export const VocabularyFilterToolbar: React.FC<VocabularyFilterToolbarProps> = ({
  searchPlaceholder,
  deckSearch,
  onChangeDeckSearch,
  statusFilter,
  onChangeStatusFilter,
  hideMeanings = false,
  onToggleHideMeanings,
  showPreviewsInList = false,
  onToggleShowPreviewsInList,
  categoryOptions: _categoryOptions = [],
  selectedCategoryFilter: _selectedCategoryFilter = '',
  onChangeCategoryFilter,
  tagOptions: _tagOptions = [],
  selectedTagFilter: _selectedTagFilter = '',
  onChangeTagFilter,
  posOptions = [],
  selectedPosFilter,
  onChangePosFilter,
  filteredCount,
  onClearAllFilters,
}) => {
  const { colors, tokens } = useTheme();
  const [filterModalOpen, setFilterModalOpen] = useState(false);

  const activeFilterCount =
    (statusFilter !== 'ALL' ? 1 : 0) +
    (selectedPosFilter ? 1 : 0);

  // [DEPRECATED 2026-12-05] Reason: tagSearchQuery/matchingTags retired along with #Tags filter section in modal sheet. Restore if: #Tags filter section returns.

  useEffect(() => {
    if (!filterModalOpen) return;
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setFilterModalOpen(false);
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [filterModalOpen]);

  const handleCycleQuickStatus = () => {
    if (statusFilter === 'ALL') onChangeStatusFilter('DUE');
    else if (statusFilter === 'DUE') onChangeStatusFilter('BOOKMARKED');
    else onChangeStatusFilter('ALL');
  };

  const handleClearAll = () => {
    onChangeStatusFilter('ALL');
    onChangeCategoryFilter?.('');
    onChangeTagFilter?.('');
    onChangePosFilter('');
    onClearAllFilters?.();
  };

  const quickStatusLabel =
    filteredCount !== undefined
      ? `${STATUS_LABELS[statusFilter]} (${filteredCount})`
      : STATUS_LABELS[statusFilter];

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingSmPx}px` }}>
      {/* Search Bar */}
      <div className="relative w-full min-w-0">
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
          className="w-full pl-9 pr-10 py-2 min-h-[44px] border text-xs focus-visible:outline-none focus-visible:ring-2"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
            color: colors.inkBold,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        />
        {deckSearch && (
          <button
            type="button"
            onClick={() => onChangeDeckSearch('')}
            aria-label="Clear search"
            className="absolute right-1 top-1/2 -translate-y-1/2 min-w-[40px] min-h-[40px] flex items-center justify-center focus-visible:outline-none focus-visible:ring-2"
            style={{ color: colors.muted }}
          >
            <X className="w-4 h-4" />
          </button>
        )}
      </div>

      {/* Single Clean Compact Filter Row */}
      <div className="flex flex-wrap items-center gap-2">
        <button
          type="button"
          onClick={handleCycleQuickStatus}
          className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
          style={{
            borderRadius: `${tokens.controlRadiusPx}px`,
            transition: `background-color ${tokens.motionMs(160)}ms ease, border-color ${tokens.motionMs(160)}ms ease`,
            ...(statusFilter !== 'ALL'
              ? {
                  backgroundColor: colors.tealLight,
                  borderColor: colors.teal,
                  color: colors.tealDark,
                }
              : {
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  color: colors.inkBold,
                }),
          }}
        >
          {quickStatusLabel}
        </button>

        <button
          type="button"
          onClick={() => setFilterModalOpen(true)}
          className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
          style={{
            borderRadius: `${tokens.controlRadiusPx}px`,
            transition: `background-color ${tokens.motionMs(160)}ms ease, border-color ${tokens.motionMs(160)}ms ease`,
            ...(activeFilterCount > 0
              ? {
                  backgroundColor: colors.tealLight,
                  borderColor: colors.teal,
                  color: colors.tealDark,
                }
              : {
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  color: colors.inkBold,
                }),
          }}
          aria-haspopup="dialog"
          aria-expanded={filterModalOpen}
        >
          <SlidersHorizontal className="w-3.5 h-3.5" />
          {activeFilterCount > 0 ? `Filters (${activeFilterCount})` : 'Filters'}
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
                    backgroundColor: colors.surface,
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

      {/* Dedicated Modal Filter Sheet */}
      {filterModalOpen && (
        <div
          className="fixed inset-0 z-[75] bg-black/55 flex items-end sm:items-center justify-center p-0 sm:p-4"
          onClick={() => setFilterModalOpen(false)}
          role="dialog"
          aria-modal="true"
          aria-label="Filter Vocabulary"
        >
          <div
            className="w-full sm:max-w-lg max-h-[85vh] overflow-y-auto border shadow-2xl space-y-4 p-4 sm:p-5"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
              color: colors.ink,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between gap-2 pb-2 border-b" style={{ borderColor: colors.borderLight }}>
              <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
                Filter Vocabulary
              </h4>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={handleClearAll}
                  className="px-3 py-1.5 min-h-[44px] text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
                  style={{ color: colors.tealDark }}
                >
                  Clear All
                </button>
                <button
                  type="button"
                  onClick={() => setFilterModalOpen(false)}
                  aria-label="Close filter dialog"
                  className="min-w-[44px] min-h-[44px] flex items-center justify-center border focus-visible:outline-none focus-visible:ring-2"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
            </div>

            {/* Status */}
            <div className="space-y-2">
              <div className="text-xs font-bold" style={{ color: colors.muted }}>
                Status
              </div>
              <div className="flex flex-wrap gap-2">
                {(Object.keys(STATUS_LABELS) as VocabStatusFilter[]).map((key) => {
                  const active = statusFilter === key;
                  return (
                    <button
                      key={key}
                      type="button"
                      onClick={() => onChangeStatusFilter(key)}
                      className="px-3 py-1.5 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
                      style={{
                        borderRadius: `${tokens.pillRadiusPx}px`,
                        ...(active
                          ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: colors.tealDark }
                          : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }),
                      }}
                    >
                      {STATUS_LABELS[key]}
                    </button>
                  );
                })}
              </div>
            </div>

            {/* [DEPRECATED 2026-12-05] Reason: Focus (categoryLabel) filter chips often grew long like tags; removed from modal sheet while keeping badge on Word Detail and silent search. Restore if: Focus filter pills are desired. */}
            {/* categoryOptions.length > 0 && ( ... ) */}

            {/* POS */}
            {posOptions.length > 0 && (
              <div className="space-y-2">
                <div className="text-xs font-bold" style={{ color: colors.muted }}>
                  Part of Speech
                </div>
                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={() => onChangePosFilter('')}
                    className="px-3 py-1.5 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
                    style={{
                      borderRadius: `${tokens.pillRadiusPx}px`,
                      ...(!selectedPosFilter
                        ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: colors.tealDark }
                        : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }),
                    }}
                  >
                    All POS
                  </button>
                  {posOptions.map((pos) => {
                    const active = selectedPosFilter.toLowerCase() === pos.toLowerCase();
                    return (
                      <button
                        key={pos}
                        type="button"
                        onClick={() => onChangePosFilter(active ? '' : pos)}
                        className="px-3 py-1.5 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
                        style={{
                          borderRadius: `${tokens.pillRadiusPx}px`,
                          ...(active
                            ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: colors.tealDark }
                            : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }),
                        }}
                      >
                        {pos}
                      </button>
                    );
                  })}
                </div>
              </div>
            )}

            {/* [DEPRECATED 2026-12-05] Reason: Unbounded #Tags filter list removed from Filter Vocabulary modal sheet. Restore if: #Tags filter pills are desired. */}
            {/* tagOptions.length > 0 && ( ... ) */}

            {/* Optional List Previews Toggle */}
            {onToggleShowPreviewsInList && (
              <div
                className="pt-3 border-t flex items-center justify-between gap-3"
                style={{ borderColor: colors.borderLight }}
              >
                <div className="min-w-0">
                  <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
                    Show meanings &amp; badges in list
                  </div>
                  <div className="text-[0.6875rem]" style={{ color: colors.muted }}>
                    Off by default for clean dictionary scanning
                  </div>
                </div>
                <button
                  type="button"
                  role="switch"
                  aria-checked={showPreviewsInList}
                  onClick={onToggleShowPreviewsInList}
                  className="px-3 py-1.5 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2 flex-shrink-0"
                  style={{
                    borderRadius: `${tokens.pillRadiusPx}px`,
                    ...(showPreviewsInList
                      ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: colors.tealDark }
                      : { backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.muted }),
                  }}
                >
                  {showPreviewsInList ? 'On' : 'Off'}
                </button>
              </div>
            )}

            <button
              type="button"
              onClick={() => setFilterModalOpen(false)}
              className="w-full py-2.5 min-h-[44px] font-bold text-xs focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.primaryButtonBg,
                color: colors.primaryButtonText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              {filteredCount !== undefined
                ? `Show ${filteredCount} word${filteredCount === 1 ? '' : 's'}`
                : 'Done'}
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
