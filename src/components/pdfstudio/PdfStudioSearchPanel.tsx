import React from 'react';
import { ChevronLeft, ChevronRight, Pause, Play, RefreshCw, Search, X } from 'lucide-react';
import {
  type SearchSnippetHighlight,
  type StudyDocIndexSummary,
  type StudyDocSearchFilters,
  type StudyDocSearchMatch,
  type StudyDocSearchScope,
  type StudyDocSearchSource,
} from '../../types/studyDocs';
import { useTheme } from '../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../theme/colors';
import type { WebSearchIndexingProgress } from '../../utils/pdfSearchIndexEngine';

interface PdfStudioSearchPanelProps {
  query: string;
  filters: StudyDocSearchFilters;
  results: StudyDocSearchMatch[];
  activeResultIndex: number;
  searching: boolean;
  isStale: boolean;
  progress: WebSearchIndexingProgress | null;
  indexSummary: StudyDocIndexSummary;
  activeDocumentId: string;
  currentPage: number;
  totalPages: number;
  onQueryChange: (q: string) => void;
  onUpdateFilters: (next: StudyDocSearchFilters) => void;
  onRunSearch: () => void;
  onCancelSearch: () => void;
  onClearSearch: () => void;
  onSelectMatch: (index: number) => void;
  onStepMatch: (delta: number) => void;
  onStartOrResumeIndexing: () => void;
  onPauseIndexing: () => void;
  onInvalidateCurrentPage: () => void;
  onClosePanel: () => void;
}

const SCOPE_OPTIONS: Array<{ value: StudyDocSearchScope; label: string }> = [
  { value: 'CURRENT_PAGE', label: 'Current Page' },
  { value: 'CURRENT_DOCUMENT', label: 'Current Doc' },
  { value: 'PAGE_RANGE', label: 'Page Range' },
  { value: 'ALL_OPEN_TABS', label: 'All Open Tabs' },
  { value: 'ENTIRE_LIBRARY', label: 'Entire Library' },
];

const SOURCE_OPTIONS: Array<{ value: StudyDocSearchSource; label: string }> = [
  { value: 'NATIVE', label: 'Native' },
  { value: 'OCR', label: 'OCR' },
  { value: 'NOTE', label: 'Notes' },
  { value: 'BOOKMARK', label: 'Bookmarks' },
];

function renderHighlightedSnippet(
  snippet: string,
  ranges: SearchSnippetHighlight[] | undefined,
  highlightBg: string,
  highlightInk: string
): React.ReactNode {
  if (!ranges || ranges.length === 0) return snippet;
  const sorted = [...ranges].sort((a, b) => a.start - b.start);
  const parts: React.ReactNode[] = [];
  let cursor = 0;
  sorted.forEach((r, idx) => {
    const start = Math.max(cursor, Math.min(snippet.length, r.start));
    const end = Math.max(start, Math.min(snippet.length, r.endExclusive));
    if (start > cursor) {
      parts.push(<span key={`plain-${idx}`}>{snippet.slice(cursor, start)}</span>);
    }
    if (end > start) {
      parts.push(
        <mark
          key={`hl-${idx}`}
          className="px-0.5 rounded font-extrabold"
          style={{ backgroundColor: highlightBg, color: highlightInk }}
        >
          {snippet.slice(start, end)}
        </mark>
      );
    }
    cursor = end;
  });
  if (cursor < snippet.length) {
    parts.push(<span key="tail">{snippet.slice(cursor)}</span>);
  }
  return parts;
}

export const PdfStudioSearchPanel: React.FC<PdfStudioSearchPanelProps> = ({
  query,
  filters,
  results,
  activeResultIndex,
  searching,
  isStale,
  progress,
  indexSummary,
  activeDocumentId,
  currentPage,
  totalPages,
  onQueryChange,
  onUpdateFilters,
  onRunSearch,
  onCancelSearch,
  onClearSearch,
  onSelectMatch,
  onStepMatch,
  onStartOrResumeIndexing,
  onPauseIndexing,
  onInvalidateCurrentPage,
  onClosePanel,
}) => {
  const { colors, tokens } = useTheme();

  const toggleSource = (src: StudyDocSearchSource) => {
    const exists = filters.sources.includes(src);
    const next = exists
      ? filters.sources.filter((s) => s !== src)
      : [...filters.sources, src];
    onUpdateFilters({
      ...filters,
      sources: next.length > 0 ? next : [src],
    });
  };

  const groupedByDoc = React.useMemo(() => {
    const groups = new Map<
      string,
      { docId: string; title: string; items: Array<{ index: number; hit: StudyDocSearchMatch }> }
    >();
    results.forEach((hit, index) => {
      const docId = hit.documentId || activeDocumentId;
      const title = hit.documentTitle || 'Active Document';
      const bucket = groups.get(docId) || { docId, title, items: [] };
      bucket.items.push({ index, hit });
      groups.set(docId, bucket);
    });
    return Array.from(groups.values());
  }, [results, activeDocumentId]);

  const statusLine = React.useMemo(() => {
    if (indexSummary.isIndexing) {
      const done =
        indexSummary.indexedNativePages +
        indexSummary.indexedOcrPages +
        indexSummary.noSelectableTextPages;
      return `Indexing ${done}/${indexSummary.totalPages} pages (${indexSummary.indexedNativePages} native, ${indexSummary.indexedOcrPages} OCR)…`;
    }
    if (
      indexSummary.totalPages > 0 &&
      indexSummary.noSelectableTextPages === indexSummary.totalPages
    ) {
      return `No selectable text detected on ${indexSummary.totalPages} page(s).`;
    }
    const done =
      indexSummary.indexedNativePages +
      indexSummary.indexedOcrPages +
      indexSummary.noSelectableTextPages;
    if (indexSummary.notIndexedPages > 0) {
      return `Indexed ${done}/${indexSummary.totalPages} • ${indexSummary.notIndexedPages} not indexed yet`;
    }
    return `Fully indexed: ${indexSummary.indexedNativePages} native, ${indexSummary.indexedOcrPages} OCR, ${indexSummary.noSelectableTextPages} no selectable text`;
  }, [indexSummary]);

  return (
    <div
      className="space-y-2.5"
      style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
      data-testid="pdf-search-panel"
    >
      {/* Query + Actions */}
      <div className="flex flex-wrap items-center gap-2">
        <div className="relative flex-1 min-w-[200px]">
          <Search className="w-3.5 h-3.5 absolute left-3 top-3" style={{ color: colors.muted }} />
          <input
            type="text"
            value={query}
            onChange={(e) => onQueryChange(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Enter') {
                e.preventDefault();
                onRunSearch();
              }
            }}
            placeholder="Search native text, OCR, sticky notes, bookmarks…"
            className="w-full min-h-[42px] pl-8 pr-8 py-1.5 text-xs border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          />
          {query && (
            <button
              type="button"
              onClick={onClearSearch}
              className="absolute right-1 top-1 min-w-[34px] min-h-[34px] flex items-center justify-center"
              aria-label="Clear search query"
            >
              <X className="w-3.5 h-3.5" style={{ color: colors.muted }} />
            </button>
          )}
        </div>
        {searching ? (
          <button
            type="button"
            onClick={onCancelSearch}
            className="min-h-[42px] px-3.5 py-1.5 text-xs font-extrabold border"
            style={{
              backgroundColor: colors.redLight,
              borderColor: colors.red,
              color: colors.red,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Stop
          </button>
        ) : (
          <button
            type="button"
            onClick={onRunSearch}
            disabled={!query.trim()}
            className="min-h-[42px] px-4 py-1.5 text-xs font-extrabold disabled:opacity-50"
            style={{
              backgroundColor: colors.teal,
              color: colors.onAccentText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Find
          </button>
        )}
        <button
          type="button"
          onClick={onClosePanel}
          className="min-w-[38px] min-h-[38px] flex items-center justify-center border"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
          aria-label="Close search panel"
        >
          <X className="w-4 h-4" style={{ color: colors.inkMuted }} />
        </button>
      </div>

      {/* 5 Scope Pills */}
      <div className="es-scroll-row gap-1.5">
        {SCOPE_OPTIONS.map((opt) => {
          const selected = filters.scope === opt.value;
          return (
            <button
              key={opt.value}
              type="button"
              onClick={() =>
                onUpdateFilters({
                  ...filters,
                  scope: opt.value,
                  pageRangeEnd:
                    filters.pageRangeEnd <= 1 && totalPages > 1 ? totalPages : filters.pageRangeEnd,
                })
              }
              className="min-h-[34px] px-2.5 py-1 text-[0.6875rem] font-bold border whitespace-nowrap"
              style={{
                backgroundColor: selected ? colors.tealLight : colors.surfaceVariant,
                borderColor: selected ? colors.teal : colors.border,
                color: selected ? colors.tealDark : colors.inkBold,
                borderRadius: `${tokens.pillRadiusPx}px`,
              }}
            >
              {opt.label}
            </button>
          );
        })}
      </div>

      {/* Page Range Inputs */}
      {filters.scope === 'PAGE_RANGE' && (
        <div className="flex flex-wrap items-center gap-2 text-xs">
          <label className="flex items-center gap-1.5 font-semibold" style={{ color: colors.inkBold }}>
            <span>From p.</span>
            <input
              type="number"
              min={1}
              max={totalPages}
              value={filters.pageRangeStart}
              onChange={(e) => {
                const v = Number.parseInt(e.target.value, 10);
                if (Number.isFinite(v)) {
                  onUpdateFilters({ ...filters, pageRangeStart: Math.max(1, v) });
                }
              }}
              className="w-16 min-h-[34px] px-2 border text-xs tabular-nums"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            />
          </label>
          <label className="flex items-center gap-1.5 font-semibold" style={{ color: colors.inkBold }}>
            <span>To p.</span>
            <input
              type="number"
              min={1}
              max={totalPages}
              value={filters.pageRangeEnd}
              onChange={(e) => {
                const v = Number.parseInt(e.target.value, 10);
                if (Number.isFinite(v)) {
                  onUpdateFilters({ ...filters, pageRangeEnd: Math.max(1, v) });
                }
              }}
              className="w-16 min-h-[34px] px-2 border text-xs tabular-nums"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            />
          </label>
          <span className="text-[0.6875rem]" style={{ color: colors.inkMuted }}>
            (1–{totalPages})
          </span>
        </div>
      )}

      {/* Match Option & Source Filter Chips */}
      <div className="flex flex-wrap items-center gap-1.5">
        <button
          type="button"
          onClick={() => onUpdateFilters({ ...filters, exactPhrase: !filters.exactPhrase })}
          className="min-h-[32px] px-2.5 py-0.5 text-[0.6875rem] font-bold border"
          style={{
            backgroundColor: filters.exactPhrase ? colors.tealLight : colors.surfaceVariant,
            borderColor: filters.exactPhrase ? colors.teal : colors.border,
            color: filters.exactPhrase ? colors.tealDark : colors.inkBold,
            borderRadius: `${tokens.pillRadiusPx}px`,
          }}
        >
          Exact Phrase
        </button>
        <button
          type="button"
          onClick={() => onUpdateFilters({ ...filters, wholeWord: !filters.wholeWord })}
          className="min-h-[32px] px-2.5 py-0.5 text-[0.6875rem] font-bold border"
          style={{
            backgroundColor: filters.wholeWord ? colors.tealLight : colors.surfaceVariant,
            borderColor: filters.wholeWord ? colors.teal : colors.border,
            color: filters.wholeWord ? colors.tealDark : colors.inkBold,
            borderRadius: `${tokens.pillRadiusPx}px`,
          }}
        >
          Whole Word
        </button>
        <button
          type="button"
          onClick={() => onUpdateFilters({ ...filters, caseSensitive: !filters.caseSensitive })}
          className="min-h-[32px] px-2.5 py-0.5 text-[0.6875rem] font-bold border"
          style={{
            backgroundColor: filters.caseSensitive ? colors.tealLight : colors.surfaceVariant,
            borderColor: filters.caseSensitive ? colors.teal : colors.border,
            color: filters.caseSensitive ? colors.tealDark : colors.inkBold,
            borderRadius: `${tokens.pillRadiusPx}px`,
          }}
        >
          Match Case
        </button>
        <span className="text-[0.6875rem] px-1" style={{ color: colors.border }}>
          |
        </span>
        {SOURCE_OPTIONS.map((src) => {
          const active = filters.sources.includes(src.value);
          return (
            <button
              key={src.value}
              type="button"
              onClick={() => toggleSource(src.value)}
              className="min-h-[32px] px-2.5 py-0.5 text-[0.6875rem] font-bold border"
              style={{
                backgroundColor: active ? colors.amberLight : colors.surfaceVariant,
                borderColor: active ? colors.amber : colors.border,
                color: active ? colors.amber : colors.inkMuted,
                borderRadius: `${tokens.pillRadiusPx}px`,
              }}
            >
              {src.label}
            </button>
          );
        })}
      </div>

      {/* Index Summary Bar + Controls */}
      <div
        className="p-2 border space-y-1.5"
        style={{
          backgroundColor: colors.surfaceVariant,
          borderColor: colors.borderLight,
          borderRadius: `${tokens.controlRadiusPx}px`,
        }}
      >
        <div className="flex flex-wrap items-center justify-between gap-2 text-[0.6875rem]">
          <span className="font-semibold" style={{ color: colors.inkMuted }}>
            {statusLine}
          </span>
          <div className="flex items-center gap-1.5">
            {indexSummary.isIndexing || searching ? (
              <button
                type="button"
                onClick={onPauseIndexing}
                className="min-h-[30px] px-2 py-0.5 font-bold border flex items-center gap-1"
                style={{
                  backgroundColor: colors.redLight,
                  borderColor: colors.red,
                  color: colors.red,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <Pause className="w-3 h-3" />
                <span>Pause Index</span>
              </button>
            ) : indexSummary.notIndexedPages > 0 || indexSummary.failedPages > 0 ? (
              <button
                type="button"
                onClick={onStartOrResumeIndexing}
                className="min-h-[30px] px-2 py-0.5 font-bold border flex items-center gap-1"
                style={{
                  backgroundColor: colors.tealLight,
                  borderColor: colors.teal,
                  color: colors.tealDark,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <Play className="w-3 h-3" />
                <span>
                  {indexSummary.indexedNativePages +
                    indexSummary.indexedOcrPages +
                    indexSummary.noSelectableTextPages >
                  0
                    ? 'Resume Index'
                    : 'Build Index'}
                </span>
              </button>
            ) : null}
            <button
              type="button"
              onClick={onInvalidateCurrentPage}
              className="min-h-[30px] px-2 py-0.5 font-bold border flex items-center gap-1"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
              title="Clear cached index for current page and mark for re-check"
            >
              <RefreshCw className="w-3 h-3" />
              <span>Re-index p.{currentPage + 1}</span>
            </button>
          </div>
        </div>
        {(searching || indexSummary.isIndexing) && progress && (
          <div
            className="w-full h-1.5 rounded-full overflow-hidden"
            style={{ backgroundColor: colors.surface }}
          >
            <div
              className="h-full transition-all"
              style={{
                width: `${Math.round(
                  (progress.scannedPages / Math.max(1, progress.totalPages)) * 100
                )}%`,
                backgroundColor: colors.teal,
              }}
            />
          </div>
        )}
      </div>

      {/* Stale Banner */}
      {isStale && query.trim() && (
        <div
          className="px-2.5 py-1.5 flex items-center justify-between gap-2 border text-xs"
          style={{
            backgroundColor: colors.amberLight,
            borderColor: colors.amber,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <span className="font-semibold" style={{ color: colors.amber }}>
            Results may be outdated after edits.
          </span>
          <button
            type="button"
            onClick={onRunSearch}
            className="min-h-[30px] px-2.5 py-0.5 font-extrabold border"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.amber,
              color: colors.amber,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Refresh
          </button>
        </div>
      )}

      {/* Results Header + Stepper + Grouped List */}
      {results.length > 0 && (
        <div className="space-y-1.5">
          <div className="flex items-center justify-between text-[0.6875rem]">
            <span className="font-bold" style={{ color: colors.inkBold }}>
              {results.length} match(es) • Showing{' '}
              {activeResultIndex >= 0 && activeResultIndex < results.length
                ? activeResultIndex + 1
                : 0}{' '}
              / {results.length}
            </span>
            <div className="flex items-center gap-1">
              <button
                type="button"
                onClick={() => onStepMatch(-1)}
                className="min-w-[34px] min-h-[34px] border flex items-center justify-center"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
                aria-label="Previous search match"
              >
                <ChevronLeft className="w-4 h-4" style={{ color: colors.tealDark }} />
              </button>
              <button
                type="button"
                onClick={() => onStepMatch(1)}
                className="min-w-[34px] min-h-[34px] border flex items-center justify-center"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
                aria-label="Next search match"
              >
                <ChevronRight className="w-4 h-4" style={{ color: colors.tealDark }} />
              </button>
            </div>
          </div>

          <div className="max-h-56 overflow-y-auto space-y-1.5 pr-1">
            {groupedByDoc.map((grp) => (
              <div key={grp.docId} className="space-y-1">
                {(groupedByDoc.length > 1 || grp.docId !== activeDocumentId) && (
                  <div
                    className="text-[0.6875rem] font-extrabold pt-1"
                    style={{ color: colors.tealDark }}
                  >
                    {grp.title} ({grp.items.length})
                  </div>
                )}
                {grp.items.slice(0, 50).map(({ index: globalIdx, hit }) => {
                  const selected = globalIdx === activeResultIndex;
                  const sameSpot =
                    (hit.documentId || activeDocumentId) === activeDocumentId &&
                    hit.pageNumber === currentPage;
                  const isAnnotationBadge =
                    hit.sourceKind === 'NOTE' ||
                    hit.sourceKind === 'BOOKMARK' ||
                    hit.source === 'Note' ||
                    hit.source === 'Bookmark';
                  return (
                    <button
                      key={`${grp.docId}-${hit.pageNumber}-${hit.source}-${globalIdx}`}
                      type="button"
                      onClick={() => onSelectMatch(globalIdx)}
                      className="w-full text-left p-2.5 border flex items-start justify-between gap-2 transition"
                      style={{
                        backgroundColor: selected
                          ? colors.tealLight
                          : sameSpot
                          ? colors.surfaceVariant
                          : colors.surface,
                        borderColor: selected ? colors.teal : colors.border,
                        borderRadius: `${tokens.controlRadiusPx}px`,
                      }}
                    >
                      <div className="min-w-0 space-y-0.5">
                        <div className="flex items-center gap-1.5 text-[0.6875rem] font-extrabold">
                          <span
                            className="px-1.5 py-0.5 rounded text-[0.625rem]"
                            style={{
                              backgroundColor: isAnnotationBadge
                                ? colors.amberLight
                                : colors.tealLight,
                              color: isAnnotationBadge ? colors.amber : colors.tealDark,
                            }}
                          >
                            p.{hit.pageNumber + 1} • {hit.source}
                          </span>
                          {hit.matchCount && hit.matchCount > 1 && (
                            <span style={{ color: colors.inkMuted }}>({hit.matchCount}×)</span>
                          )}
                        </div>
                        <div className="text-xs line-clamp-2" style={{ color: colors.inkBold }}>
                          {renderHighlightedSnippet(
                            hit.snippet,
                            hit.highlightRanges,
                            colors.amberLight,
                            colors.inkBold
                          )}
                        </div>
                      </div>
                    </button>
                  );
                })}
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
