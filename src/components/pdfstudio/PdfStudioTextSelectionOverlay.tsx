import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Check, Copy, Highlighter, StickyNote, Strikethrough, Underline, Waves, EyeOff, X } from 'lucide-react';
import {
  normalizeRotationDegrees,
  rotateNormRect,
  unrotateNormPoint,
  type NormalizedPoint,
  type NormalizedQuad,
  type NormalizedRect,
  type TextMarkupAnnotation,
  type TextMarkupKind,
} from '../../types/studyDocs';
import type { PositionedPdfTextItem } from '../../utils/pdfRendererAdapter';

function clamp01(v: number): number {
  return Math.max(0, Math.min(1, v));
}

export function getTextRunCanonicalRect(item: PositionedPdfTextItem): NormalizedRect {
  if (item.normRect) return item.normRect;
  const h = Math.max(0.008, Math.min(0.25, item.normHeight || 0.014));
  const w = Math.max(0.004, Math.min(1 - item.normX, item.normWidth || 0.01));
  const top =
    typeof item.normTop === 'number'
      ? clamp01(item.normTop)
      : clamp01((item.normY || 0) - h * 0.85);
  return {
    x: clamp01(item.normX),
    y: top,
    width: Math.min(1 - clamp01(item.normX), w),
    height: Math.min(1 - top, h * 1.12),
  };
}

export function mergeRectsToLineQuads(rects: NormalizedRect[]): {
  quads: NormalizedQuad[];
  boundingRect: NormalizedRect | null;
} {
  if (!rects || rects.length === 0) {
    return { quads: [], boundingRect: null };
  }
  const sorted = [...rects]
    .filter((r) => r.width > 0.001 && r.height > 0.001)
    .sort((a, b) => {
      const ca = a.y + a.height * 0.5;
      const cb = b.y + b.height * 0.5;
      if (Math.abs(ca - cb) <= Math.max(a.height, b.height) * 0.55) {
        return a.x - b.x;
      }
      return a.y - b.y;
    });

  if (sorted.length === 0) {
    return { quads: [], boundingRect: null };
  }

  const lines: NormalizedRect[] = [];
  let cur: NormalizedRect = { ...sorted[0] };

  for (let i = 1; i < sorted.length; i++) {
    const r = sorted[i];
    const curCy = cur.y + cur.height * 0.5;
    const rCy = r.y + r.height * 0.5;
    const maxH = Math.max(cur.height, r.height);
    const sameLine = Math.abs(curCy - rCy) <= maxH * 0.65;
    const xGap = r.x - (cur.x + cur.width);
    if (sameLine && xGap <= Math.max(0.06, maxH * 2.5)) {
      const x1 = Math.min(cur.x, r.x);
      const y1 = Math.min(cur.y, r.y);
      const x2 = Math.max(cur.x + cur.width, r.x + r.width);
      const y2 = Math.max(cur.y + cur.height, r.y + r.height);
      cur = { x: x1, y: y1, width: x2 - x1, height: y2 - y1 };
    } else {
      lines.push(cur);
      cur = { ...r };
    }
  }
  lines.push(cur);

  const quads: NormalizedQuad[] = lines.map((ln) => ({
    p1: { x: ln.x, y: ln.y },
    p2: { x: ln.x + ln.width, y: ln.y },
    p3: { x: ln.x + ln.width, y: ln.y + ln.height },
    p4: { x: ln.x, y: ln.y + ln.height },
  }));

  const bx1 = Math.min(...lines.map((l) => l.x));
  const by1 = Math.min(...lines.map((l) => l.y));
  const bx2 = Math.max(...lines.map((l) => l.x + l.width));
  const by2 = Math.max(...lines.map((l) => l.y + l.height));

  return {
    quads,
    boundingRect: {
      x: bx1,
      y: by1,
      width: Math.max(0.002, bx2 - bx1),
      height: Math.max(0.002, by2 - by1),
    },
  };
}

function pointNearRect(pt: NormalizedPoint, r: NormalizedRect, padX: number, padY: number): boolean {
  return (
    pt.x >= r.x - padX &&
    pt.x <= r.x + r.width + padX &&
    pt.y >= r.y - padY &&
    pt.y <= r.y + r.height + padY
  );
}

function segmentIntersectsRect(
  a: NormalizedPoint,
  b: NormalizedPoint,
  r: NormalizedRect,
  padX: number,
  padY: number
): boolean {
  const steps = Math.max(2, Math.ceil(Math.hypot(b.x - a.x, b.y - a.y) / 0.008));
  for (let i = 0; i <= steps; i++) {
    const t = i / steps;
    const p = { x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t };
    if (pointNearRect(p, r, padX, padY)) return true;
  }
  return false;
}

export function computeSmartTextSnapMarkup(params: {
  id: string;
  strokePoints: NormalizedPoint[];
  runs: PositionedPdfTextItem[];
  kind: TextMarkupKind;
  colorHex: string;
  opacity: number;
  strokeWidthNorm: number;
}): TextMarkupAnnotation | null {
  const { strokePoints, runs, kind, colorHex, opacity, strokeWidthNorm, id } = params;
  if (!runs || runs.length === 0 || strokePoints.length === 0) return null;

  const minX = Math.min(...strokePoints.map((p) => p.x));
  const maxX = Math.max(...strokePoints.map((p) => p.x));
  const strokeSpanW = maxX - minX;

  const matchedRects: NormalizedRect[] = [];
  for (const run of runs) {
    if (!run.str || !run.str.trim()) continue;
    const r = getTextRunCanonicalRect(run);
    const padX = Math.max(0.003, Math.min(0.012, strokeWidthNorm * 0.25));
    const padY = Math.max(0.004, r.height * 0.35);

    let hit = false;
    if (strokePoints.length === 1) {
      hit = pointNearRect(strokePoints[0], r, padX, padY);
    } else {
      for (let i = 1; i < strokePoints.length; i++) {
        if (segmentIntersectsRect(strokePoints[i - 1], strokePoints[i], r, padX, padY)) {
          hit = true;
          break;
        }
      }
    }
    if (!hit) continue;

    // If an OCR run spans a wide line segment and the user dragged across a shorter sub-range,
    // clip horizontally to the dragged X interval so partial-line OCR highlights stay precise.
    if (r.width > 0.12 && strokeSpanW >= 0.015 && strokeSpanW < r.width * 0.85) {
      const linePts = strokePoints.filter(
        (p) => p.y >= r.y - padY && p.y <= r.y + r.height + padY
      );
      const lx1 = linePts.length > 0 ? Math.min(...linePts.map((p) => p.x)) : minX;
      const lx2 = linePts.length > 0 ? Math.max(...linePts.map((p) => p.x)) : maxX;
      const cx1 = Math.max(r.x, lx1);
      const cx2 = Math.min(r.x + r.width, lx2);
      if (cx2 - cx1 >= 0.008) {
        matchedRects.push({
          x: cx1,
          y: r.y,
          width: cx2 - cx1,
          height: r.height,
        });
        continue;
      }
    }

    matchedRects.push(r);
  }

  if (matchedRects.length === 0) return null;
  const { quads, boundingRect } = mergeRectsToLineQuads(matchedRects);
  if (quads.length === 0 || !boundingRect) return null;

  return {
    id,
    kind,
    colorHex,
    opacity: Math.min(1, Math.max(0.12, opacity)),
    quads,
    rect: boundingRect,
    strokeWidthNorm: Math.max(0.0025, Math.min(0.012, strokeWidthNorm * 0.28)),
    createdAt: Date.now(),
  };
}

interface ActiveTextSelectionState {
  text: string;
  quads: NormalizedQuad[];
  canonicalBounds: NormalizedRect;
  displayBounds: NormalizedRect;
}

export interface PdfStudioTextSelectionOverlayProps {
  runs: PositionedPdfTextItem[];
  normRot: number;
  cssWidth: number;
  cssHeight: number;
  active: boolean;
  annotationsEditable: boolean;
  activeColorHex: string;
  onCopyText?: (text: string) => void;
  onApplyTextMarkup: (params: {
    kind: TextMarkupKind;
    quads: NormalizedQuad[];
    rect: NormalizedRect;
    text: string;
  }) => void;
  onCreateMaskTape: (rect: NormalizedRect, label: string) => void;
  onCreateStickyNote: (position: NormalizedPoint, text: string) => void;
}

export const PdfStudioTextSelectionOverlay: React.FC<PdfStudioTextSelectionOverlayProps> = ({
  runs,
  normRot,
  cssWidth,
  cssHeight,
  active,
  annotationsEditable,
  activeColorHex,
  onCopyText,
  onApplyTextMarkup,
  onCreateMaskTape,
  onCreateStickyNote,
}) => {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const [selectionState, setSelectionState] = useState<ActiveTextSelectionState | null>(null);
  const [copiedFeedback, setCopiedFeedback] = useState(false);

  const positionedRuns = useMemo(
    () =>
      runs
        .map((item, idx) => {
          if (!item.str || item.str.length === 0) return null;
          const canon = getTextRunCanonicalRect(item);
          const disp = rotateNormRect(canon, normRot);
          return { idx, str: item.str, disp };
        })
        .filter((x): x is { idx: number; str: string; disp: NormalizedRect } => x !== null),
    [runs, normRot]
  );

  const clearDomSelection = useCallback(() => {
    setSelectionState(null);
    setCopiedFeedback(false);
    try {
      const sel = window.getSelection();
      if (sel && sel.rangeCount > 0 && containerRef.current) {
        const range = sel.getRangeAt(0);
        if (containerRef.current.contains(range.commonAncestorContainer)) {
          sel.removeAllRanges();
        }
      }
    } catch {
      // Ignore selection clear error
    }
  }, []);

  const syncSelectionFromDom = useCallback(() => {
    if (!active || !containerRef.current || typeof window === 'undefined') {
      setSelectionState(null);
      return;
    }
    const sel = window.getSelection();
    if (!sel || sel.isCollapsed || sel.rangeCount === 0) {
      setSelectionState(null);
      return;
    }
    const text = sel.toString().replace(/\s+/g, ' ').trim();
    if (!text) {
      setSelectionState(null);
      return;
    }
    const range = sel.getRangeAt(0);
    const root = containerRef.current;
    if (
      !root.contains(range.startContainer) &&
      !root.contains(range.endContainer) &&
      !root.contains(range.commonAncestorContainer)
    ) {
      setSelectionState(null);
      return;
    }

    const hostRect = root.getBoundingClientRect();
    if (hostRect.width <= 1 || hostRect.height <= 1) return;

    const clientRects = Array.from(range.getClientRects()).filter(
      (cr) => cr.width >= 2 && cr.height >= 2
    );
    if (clientRects.length === 0) {
      setSelectionState(null);
      return;
    }

    const rot = normalizeRotationDegrees(normRot);
    const canonRects: NormalizedRect[] = [];
    const dispRects: NormalizedRect[] = [];

    for (const cr of clientRects) {
      const dx1 = clamp01((cr.left - hostRect.left) / hostRect.width);
      const dy1 = clamp01((cr.top - hostRect.top) / hostRect.height);
      const dx2 = clamp01((cr.right - hostRect.left) / hostRect.width);
      const dy2 = clamp01((cr.bottom - hostRect.top) / hostRect.height);
      if (dx2 - dx1 < 0.002 || dy2 - dy1 < 0.002) continue;
      dispRects.push({ x: dx1, y: dy1, width: dx2 - dx1, height: dy2 - dy1 });

      const c1 = unrotateNormPoint({ x: dx1, y: dy1 }, rot);
      const c2 = unrotateNormPoint({ x: dx2, y: dy2 }, rot);
      const cx1 = Math.min(c1.x, c2.x);
      const cy1 = Math.min(c1.y, c2.y);
      const cx2 = Math.max(c1.x, c2.x);
      const cy2 = Math.max(c1.y, c2.y);
      canonRects.push({
        x: cx1,
        y: cy1,
        width: Math.max(0.002, cx2 - cx1),
        height: Math.max(0.002, cy2 - cy1),
      });
    }

    const merged = mergeRectsToLineQuads(canonRects);
    if (merged.quads.length === 0 || !merged.boundingRect || dispRects.length === 0) {
      setSelectionState(null);
      return;
    }

    const dMinX = Math.min(...dispRects.map((d) => d.x));
    const dMinY = Math.min(...dispRects.map((d) => d.y));
    const dMaxX = Math.max(...dispRects.map((d) => d.x + d.width));
    const dMaxY = Math.max(...dispRects.map((d) => d.y + d.height));

    setCopiedFeedback(false);
    setSelectionState({
      text,
      quads: merged.quads,
      canonicalBounds: merged.boundingRect,
      displayBounds: {
        x: dMinX,
        y: dMinY,
        width: Math.max(0.01, dMaxX - dMinX),
        height: Math.max(0.01, dMaxY - dMinY),
      },
    });
  }, [active, normRot]);

  useEffect(() => {
    if (!active) {
      setSelectionState(null);
      return;
    }
    const handleSelChange = () => syncSelectionFromDom();
    document.addEventListener('selectionchange', handleSelChange);
    return () => {
      document.removeEventListener('selectionchange', handleSelChange);
    };
  }, [active, syncSelectionFromDom]);

  if (!active || positionedRuns.length === 0) {
    return null;
  }

  const handleCopy = async () => {
    if (!selectionState) return;
    try {
      await navigator.clipboard?.writeText(selectionState.text);
    } catch {
      // Ignore clipboard error; onCopyText still notifies
    }
    setCopiedFeedback(true);
    onCopyText?.(selectionState.text);
  };

  const pillTopPct =
    selectionState && selectionState.displayBounds.y > 0.12
      ? Math.max(2, selectionState.displayBounds.y * 100 - 8.5)
      : selectionState
        ? Math.min(88, (selectionState.displayBounds.y + selectionState.displayBounds.height) * 100 + 2)
        : 10;
  const pillLeftPct = selectionState
    ? Math.min(58, Math.max(2, selectionState.displayBounds.x * 100))
    : 10;

  return (
    <div
      ref={containerRef}
      data-testid="pdf-text-selection-layer"
      aria-label="Selectable document text"
      onPointerDown={(e) => e.stopPropagation()}
      onPointerUp={() => {
        window.setTimeout(syncSelectionFromDom, 0);
      }}
      className="absolute inset-0 select-text cursor-text overflow-hidden"
    >
      {positionedRuns.map(({ idx, str, disp }) => {
        const fontPx = Math.max(6, Math.round(disp.height * cssHeight * 0.82));
        return (
          <span
            key={idx}
            data-run-idx={idx}
            className="absolute whitespace-pre leading-none select-text selection:bg-sky-500/35"
            style={{
              left: `${disp.x * 100}%`,
              top: `${disp.y * 100}%`,
              width: `${Math.max(0.4, disp.width * 100)}%`,
              height: `${Math.max(0.8, disp.height * 100)}%`,
              fontSize: `${fontPx}px`,
              color: 'transparent',
              WebkitTextFillColor: 'transparent',
              overflow: 'hidden',
              maxWidth: `${cssWidth}px`,
            }}
          >
            {str}
          </span>
        );
      })}

      {selectionState && (
        <div
          data-testid="pdf-text-selection-action-pill"
          onPointerDown={(e) => {
            e.preventDefault();
            e.stopPropagation();
          }}
          onClick={(e) => e.stopPropagation()}
          className="absolute z-30 flex items-center gap-0.5 rounded-full bg-[#1E1F23]/95 border border-[#FFC244]/80 px-1.5 py-1 shadow-2xl text-white backdrop-blur-md select-none"
          style={{
            left: `${pillLeftPct}%`,
            top: `${pillTopPct}%`,
          }}
        >
          <button
            type="button"
            data-testid="pdf-text-sel-copy-btn"
            onClick={() => void handleCopy()}
            title="Copy selected text"
            aria-label="Copy selected text"
            className="min-w-[38px] min-h-[38px] px-2 rounded-full flex items-center gap-1 text-[11px] font-semibold hover:bg-white/10 transition"
          >
            {copiedFeedback ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}
            <span>{copiedFeedback ? 'Copied' : 'Copy'}</span>
          </button>

          {annotationsEditable && (
            <>
              <div className="w-px h-5 bg-white/15 mx-0.5" />
              <button
                type="button"
                data-testid="pdf-text-sel-highlight-btn"
                onClick={() => {
                  onApplyTextMarkup({
                    kind: 'HIGHLIGHT',
                    quads: selectionState.quads,
                    rect: selectionState.canonicalBounds,
                    text: selectionState.text,
                  });
                  clearDomSelection();
                }}
                title="Highlight text"
                aria-label="Highlight selected text"
                className="min-w-[38px] min-h-[38px] rounded-full flex items-center justify-center hover:bg-white/10 transition"
                style={{ color: activeColorHex || '#FACC15' }}
              >
                <Highlighter className="w-4 h-4" />
              </button>
              <button
                type="button"
                data-testid="pdf-text-sel-underline-btn"
                onClick={() => {
                  onApplyTextMarkup({
                    kind: 'UNDERLINE',
                    quads: selectionState.quads,
                    rect: selectionState.canonicalBounds,
                    text: selectionState.text,
                  });
                  clearDomSelection();
                }}
                title="Underline text"
                aria-label="Underline selected text"
                className="min-w-[38px] min-h-[38px] rounded-full flex items-center justify-center hover:bg-white/10 transition"
              >
                <Underline className="w-4 h-4" />
              </button>
              <button
                type="button"
                data-testid="pdf-text-sel-strike-btn"
                onClick={() => {
                  onApplyTextMarkup({
                    kind: 'STRIKETHROUGH',
                    quads: selectionState.quads,
                    rect: selectionState.canonicalBounds,
                    text: selectionState.text,
                  });
                  clearDomSelection();
                }}
                title="Strikethrough text"
                aria-label="Strikethrough selected text"
                className="min-w-[38px] min-h-[38px] rounded-full flex items-center justify-center hover:bg-white/10 transition"
              >
                <Strikethrough className="w-4 h-4" />
              </button>
              <button
                type="button"
                data-testid="pdf-text-sel-squiggly-btn"
                onClick={() => {
                  onApplyTextMarkup({
                    kind: 'SQUIGGLY',
                    quads: selectionState.quads,
                    rect: selectionState.canonicalBounds,
                    text: selectionState.text,
                  });
                  clearDomSelection();
                }}
                title="Squiggly underline"
                aria-label="Squiggly underline selected text"
                className="min-w-[38px] min-h-[38px] rounded-full flex items-center justify-center hover:bg-white/10 transition"
              >
                <Waves className="w-4 h-4" />
              </button>
              <button
                type="button"
                data-testid="pdf-text-sel-mask-btn"
                onClick={() => {
                  onCreateMaskTape(selectionState.canonicalBounds, selectionState.text);
                  clearDomSelection();
                }}
                title="Mask selected text"
                aria-label="Mask selected text"
                className="min-w-[38px] min-h-[38px] rounded-full flex items-center justify-center hover:bg-white/10 transition"
              >
                <EyeOff className="w-4 h-4" />
              </button>
              <button
                type="button"
                data-testid="pdf-text-sel-note-btn"
                onClick={() => {
                  onCreateStickyNote(
                    {
                      x: clamp01(selectionState.canonicalBounds.x + selectionState.canonicalBounds.width),
                      y: clamp01(selectionState.canonicalBounds.y),
                    },
                    selectionState.text
                  );
                  clearDomSelection();
                }}
                title="Add sticky note from selection"
                aria-label="Add sticky note from selected text"
                className="min-w-[38px] min-h-[38px] rounded-full flex items-center justify-center text-amber-300 hover:bg-white/10 transition"
              >
                <StickyNote className="w-4 h-4" />
              </button>
            </>
          )}

          <button
            type="button"
            data-testid="pdf-text-sel-close-btn"
            onClick={clearDomSelection}
            aria-label="Dismiss selection actions"
            className="min-w-[34px] min-h-[38px] rounded-full flex items-center justify-center text-slate-400 hover:bg-white/10 transition"
          >
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      )}
    </div>
  );
};
