import React, { useEffect, useLayoutEffect, useRef, useState } from 'react';
import {
  BookOpen,
  ChevronLeft,
  ChevronRight,
  ChevronsLeft,
  ChevronsRight,
  X,
} from 'lucide-react';
import { parseDirectPageInput } from '../../types/studyDocs';
import { useTheme } from '../../theme/ThemeProvider';

interface PdfStudioFloatingPageHudProps {
  currentPage: number;
  pageCount: number;
  chapterTitle: string | null;
  expanded: boolean;
  pillVisible?: boolean;
  alignCornerEnd?: boolean;
  onExpandedChange: (expanded: boolean) => void;
  onJumpToPage: (pageIndex: number, recordJumpHistory: boolean) => void;
}

/**
 * Chunk 4B compact floating page indicator (`14 / 128`) replacing the permanently mounted
 * full-width bottom scrubber. Tapping expands a compact page navigator with slider,
 * First/Last/Prev/Next controls, direct numeric entry, chapter context, outside-tap dismissal,
 * and automatic idle collapse.
 */
export const PdfStudioFloatingPageHud: React.FC<PdfStudioFloatingPageHudProps> = ({
  currentPage,
  pageCount,
  chapterTitle,
  expanded,
  pillVisible = true,
  alignCornerEnd = true,
  onExpandedChange,
  onJumpToPage,
}) => {
  const { colors, tokens } = useTheme();
  const safePageCount = Math.max(1, pageCount);
  const safePage = Math.max(0, Math.min(safePageCount - 1, currentPage));
  const [pageInput, setPageInput] = useState<string>(String(safePage + 1));
  const [inputError, setInputError] = useState<string | null>(null);
  const [interactionNonce, setInteractionNonce] = useState<number>(0);
  const containerRef = useRef<HTMLDivElement | null>(null);
  const pillRef = useRef<HTMLButtonElement | null>(null);

  useEffect(() => {
    setPageInput(String(safePage + 1));
    setInputError(null);
  }, [safePage, expanded]);

  useEffect(() => {
    if (!expanded) return;
    const timer = window.setTimeout(() => {
      onExpandedChange(false);
    }, 8500);
    return () => window.clearTimeout(timer);
  }, [expanded, interactionNonce, onExpandedChange]);

  useEffect(() => {
    if (!expanded) return;
    const onOutsideMouseDown = (e: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        onExpandedChange(false);
      }
    };
    window.document.addEventListener('mousedown', onOutsideMouseDown);
    return () => window.document.removeEventListener('mousedown', onOutsideMouseDown);
  }, [expanded, onExpandedChange]);

  const handleSubmitDirectPage = (e: React.FormEvent) => {
    e.preventDefault();
    setInteractionNonce((n) => n + 1);
    const parsed = parseDirectPageInput(pageInput, safePageCount);
    if (!parsed.valid) {
      setInputError(parsed.reason);
      return;
    }
    setInputError(null);
    onJumpToPage(parsed.pageIndex, true);
    onExpandedChange(false);
  };

  const showPill = expanded || pillVisible;

  useLayoutEffect(() => {
    const pillEl = pillRef.current;
    if (!pillEl) return;
    if (!showPill && typeof document !== 'undefined' && document.activeElement === pillEl) {
      pillEl.blur();
    }
    pillEl.inert = !showPill;
    pillEl.setAttribute('aria-hidden', String(!showPill));
  }, [showPill]);

  return (
    <div
      ref={containerRef}
      className={`pointer-events-none flex flex-col gap-2 ${
        alignCornerEnd ? 'items-end max-w-[340px]' : 'items-center max-w-[360px] w-full'
      }`}
    >
      {expanded && (
        <div
          data-testid="pdf-floating-page-hud-expanded"
          className="pointer-events-auto w-full border p-3 shadow-2xl space-y-2.5"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.border,
            borderRadius: `${tokens.cardRadiusPx}px`,
            color: colors.inkBold,
          }}
          onClick={(e) => e.stopPropagation()}
        >
          <div className="flex items-start justify-between gap-2">
            <div className="min-w-0 flex-1">
              <div className="text-xs font-extrabold tabular-nums" style={{ color: colors.inkBold }}>
                Page {safePage + 1} / {safePageCount}
              </div>
              {chapterTitle && (
                <div
                  data-testid="pdf-floating-page-hud-chapter"
                  className="mt-0.5 flex items-center gap-1 text-[11px] truncate"
                  style={{ color: colors.inkMuted }}
                  title={chapterTitle}
                >
                  <BookOpen className="w-3 h-3 shrink-0" style={{ color: colors.amber }} />
                  <span className="truncate">{chapterTitle}</span>
                </div>
              )}
            </div>
            <button
              type="button"
              data-testid="pdf-floating-page-hud-close-btn"
              onClick={() => onExpandedChange(false)}
              aria-label="Collapse page navigator"
              className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-lg hover:opacity-80 shrink-0"
              style={{ color: colors.inkMuted }}
            >
              <X className="w-4 h-4" />
            </button>
          </div>

          {safePageCount > 1 && (
            <input
              type="range"
              data-testid="pdf-floating-page-hud-slider"
              min={0}
              max={safePageCount - 1}
              value={safePage}
              onChange={(e) => {
                setInteractionNonce((n) => n + 1);
                const next = Number(e.target.value);
                if (Number.isFinite(next) && next !== safePage) {
                  onJumpToPage(next, false);
                }
              }}
              aria-label="Scrub document pages"
              className="w-full accent-amber-500 cursor-pointer"
            />
          )}

          <div className="flex items-center justify-between gap-1">
            <button
              type="button"
              data-testid="pdf-first-page-btn"
              disabled={safePage <= 0}
              onClick={() => {
                setInteractionNonce((n) => n + 1);
                onJumpToPage(0, true);
                onExpandedChange(false);
              }}
              aria-label="First page"
              title="First page"
              className="min-w-[44px] min-h-[44px] flex items-center justify-center border disabled:opacity-35"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <ChevronsLeft className="w-4 h-4" />
            </button>

            <button
              type="button"
              data-testid="pdf-prev-page-btn"
              disabled={safePage <= 0}
              onClick={() => {
                setInteractionNonce((n) => n + 1);
                onJumpToPage(Math.max(0, safePage - 1), true);
              }}
              aria-label="Previous page"
              title="Previous page"
              className="min-w-[44px] min-h-[44px] flex items-center justify-center border disabled:opacity-35"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <ChevronLeft className="w-4 h-4" />
            </button>

            <button
              type="button"
              data-testid="pdf-next-page-btn"
              disabled={safePage >= safePageCount - 1}
              onClick={() => {
                setInteractionNonce((n) => n + 1);
                onJumpToPage(Math.min(safePageCount - 1, safePage + 1), true);
              }}
              aria-label="Next page"
              title="Next page"
              className="min-w-[44px] min-h-[44px] flex items-center justify-center border disabled:opacity-35"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <ChevronRight className="w-4 h-4" />
            </button>

            <button
              type="button"
              data-testid="pdf-last-page-btn"
              disabled={safePage >= safePageCount - 1}
              onClick={() => {
                setInteractionNonce((n) => n + 1);
                onJumpToPage(safePageCount - 1, true);
                onExpandedChange(false);
              }}
              aria-label="Last page"
              title="Last page"
              className="min-w-[44px] min-h-[44px] flex items-center justify-center border disabled:opacity-35"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <ChevronsRight className="w-4 h-4" />
            </button>
          </div>

          <form onSubmit={handleSubmitDirectPage} className="flex items-center gap-2">
            <input
              type="text"
              inputMode="numeric"
              data-testid="pdf-floating-page-input"
              value={pageInput}
              onChange={(e) => {
                setInteractionNonce((n) => n + 1);
                setPageInput(e.target.value);
                setInputError(null);
              }}
              placeholder={`1–${safePageCount}`}
              aria-label="Jump to page number"
              className="flex-1 min-h-[44px] px-3 py-1 text-xs font-bold tabular-nums border"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: inputError ? colors.red : colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            />
            <button
              type="submit"
              data-testid="pdf-floating-page-go-btn"
              className="min-w-[56px] min-h-[44px] px-3 text-xs font-extrabold"
              style={{
                backgroundColor: colors.teal,
                color: colors.onAccentText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Go
            </button>
          </form>

          {inputError && (
            <div
              data-testid="pdf-floating-page-error"
              className="text-[11px] font-semibold"
              style={{ color: colors.red }}
            >
              {inputError}
            </div>
          )}
        </div>
      )}

      <button
        ref={pillRef}
        type="button"
        data-testid="pdf-floating-page-hud-pill"
        onClick={(e) => {
          e.stopPropagation();
          onExpandedChange(!expanded);
        }}
        aria-expanded={expanded}
        tabIndex={showPill ? 0 : -1}
        aria-label={`Page ${safePage + 1} of ${safePageCount}. Tap to open page navigator`}
        className={`min-w-[48px] min-h-[44px] flex items-center justify-center transition-all duration-200 ${
          showPill
            ? 'pointer-events-auto opacity-100 translate-y-0'
            : 'pointer-events-none opacity-0 translate-y-1'
        }`}
      >
        <span
          className="h-[26px] rounded-full border px-2.5 flex items-center gap-1 text-[11.5px] leading-none shadow-sm backdrop-blur-md transition-colors"
          style={{
            backgroundColor: expanded
              ? 'rgba(28, 28, 30, 0.94)'
              : 'rgba(28, 28, 30, 0.72)',
            borderColor: expanded ? '#F5B731' : 'rgba(60, 60, 67, 0.45)',
            color: '#F5F5F7',
          }}
        >
          <span className="font-normal" style={{ color: '#A1A1A6' }}>
            Page
          </span>
          <span
            data-testid="pdf-floating-page-hud-pill-num"
            className="font-semibold tabular-nums"
            style={{ color: expanded ? '#F5B731' : '#F5F5F7' }}
          >
            {safePage + 1}
          </span>
          <span className="font-normal tabular-nums" style={{ color: '#A1A1A6' }}>
            of {safePageCount}
          </span>
        </span>
      </button>
    </div>
  );
};
