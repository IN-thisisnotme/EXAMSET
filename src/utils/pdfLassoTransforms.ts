import type {
  MaskTapeBox,
  NormalizedPoint,
  NormalizedQuad,
  NormalizedRect,
  PageAnnotationsPayload,
} from '../types/studyDocs';
import type { PdfLassoSelectionSet } from '../components/pdfstudio/PdfStudioCanvasObjects';

/**
 * Chunk 4F-3 (Web): lasso resize + stroke-width. Pure functions, ports of Android
 * `PdfLassoOperations.scaleSelection` / `scaleSelectionStrokeWidth`. All geometry stays in
 * canonical normalized page space, so rotation never affects the result.
 */

/** Same step the Android resize buttons use (15%). */
export const LASSO_SCALE_STEP = 1.15;
export const LASSO_STROKE_THINNER = 0.8;
export const LASSO_STROKE_THICKER = 1.25;
const MIN_SELECTION_SIZE = 0.02;

const clamp01 = (v: number) => Math.min(1, Math.max(0, v));

/**
 * Uniformly scales the selection about the centre of its geometry. The factor is limited so the
 * group stays on the page; if it would cross an edge the whole group is shifted (never clamped
 * point-by-point), so shapes are never distorted. Stroke widths are unchanged.
 */
export function scaleLassoSelection(
  payload: PageAnnotationsPayload,
  masks: MaskTapeBox[],
  sel: PdfLassoSelectionSet,
  factor: number
): { payload: PageAnnotationsPayload; masks: MaskTapeBox[]; bounds: NormalizedRect | null } {
  const xs: number[] = [];
  const ys: number[] = [];
  const addPt = (p: NormalizedPoint) => {
    xs.push(p.x);
    ys.push(p.y);
  };
  const addRect = (r: NormalizedRect) => {
    xs.push(r.x, r.x + r.width);
    ys.push(r.y, r.y + r.height);
  };

  payload.inkStrokes.filter((s) => sel.inkIds.has(s.id)).forEach((s) => s.points.forEach(addPt));
  payload.highlights
    .filter((h) => sel.highlightIds.has(h.id))
    .forEach((h) => {
      if (h.rect) addRect(h.rect);
      h.points?.forEach(addPt);
    });
  (payload.textMarkups ?? [])
    .filter((tm) => sel.textMarkupIds?.has(tm.id))
    .forEach((tm) => {
      if (tm.rect) addRect(tm.rect);
      tm.quads.forEach((q) => [q.p1, q.p2, q.p3, q.p4].forEach(addPt));
    });
  payload.shapes
    .filter((s) => sel.shapeIds.has(s.id))
    .forEach((s) => {
      addRect(s.rect);
      if (s.start) addPt(s.start);
      if (s.end) addPt(s.end);
      s.points?.forEach(addPt);
    });
  payload.textNotes.filter((n) => sel.noteIds.has(n.id)).forEach((n) => addPt(n.position));
  (payload.canvasObjects ?? [])
    .filter((o) => sel.canvasObjectIds.has(o.id))
    .forEach((o) => {
      addRect(o.rect);
      o.points?.forEach(addPt);
    });
  masks.filter((m) => sel.maskIds.has(m.id)).forEach((m) => addRect(m.rect));

  if (xs.length === 0 || !Number.isFinite(factor) || factor <= 0) return { payload, masks, bounds: null };
  const minX = Math.min(...xs);
  const maxX = Math.max(...xs);
  const minY = Math.min(...ys);
  const maxY = Math.max(...ys);
  const w = maxX - minX;
  const h = maxY - minY;
  const largest = Math.max(w, h);
  if (largest <= 0) return { payload, masks, bounds: null };

  const maxFactor = Math.max(
    1,
    Math.min(w > 0 ? 1 / w : Number.MAX_VALUE, h > 0 ? 1 / h : Number.MAX_VALUE)
  );
  const minFactor = Math.min(1, MIN_SELECTION_SIZE / largest);
  const f = Math.min(maxFactor, Math.max(minFactor, factor));
  const cx = (minX + maxX) / 2;
  const cy = (minY + maxY) / 2;

  const edgeShift = (centre: number, size: number) => {
    const low = centre - size / 2;
    const high = centre + size / 2;
    if (low < 0) return -low;
    if (high > 1) return 1 - high;
    return 0;
  };
  const shiftX = edgeShift(cx, w * f);
  const shiftY = edgeShift(cy, h * f);
  const mapX = (x: number) => clamp01(cx + (x - cx) * f + shiftX);
  const mapY = (y: number) => clamp01(cy + (y - cy) * f + shiftY);
  const mapPt = (p: NormalizedPoint): NormalizedPoint => ({ x: mapX(p.x), y: mapY(p.y) });
  const mapRect = (r: NormalizedRect): NormalizedRect => ({
    ...r,
    x: mapX(r.x),
    y: mapY(r.y),
    width: r.width * f,
    height: r.height * f,
  });
  const mapQuad = (q: NormalizedQuad): NormalizedQuad => ({
    p1: mapPt(q.p1),
    p2: mapPt(q.p2),
    p3: mapPt(q.p3),
    p4: mapPt(q.p4),
  });

  const newW = w * f;
  const newH = h * f;
  const bounds: NormalizedRect = {
    x: clamp01(cx + shiftX - newW / 2),
    y: clamp01(cy + shiftY - newH / 2),
    width: Math.max(0.02, newW),
    height: Math.max(0.02, newH),
  };

  return {
    bounds,
    payload: {
      ...payload,
      inkStrokes: payload.inkStrokes.map((s) =>
        sel.inkIds.has(s.id) ? { ...s, points: s.points.map(mapPt) } : s
      ),
      highlights: payload.highlights.map((hl) =>
        sel.highlightIds.has(hl.id)
          ? {
              ...hl,
              rect: hl.rect ? mapRect(hl.rect) : hl.rect,
              points: hl.points ? hl.points.map(mapPt) : hl.points,
            }
          : hl
      ),
      textMarkups: (payload.textMarkups ?? []).map((tm) =>
        sel.textMarkupIds?.has(tm.id)
          ? { ...tm, rect: tm.rect ? mapRect(tm.rect) : tm.rect, quads: tm.quads.map(mapQuad) }
          : tm
      ),
      shapes: payload.shapes.map((sh) =>
        sel.shapeIds.has(sh.id)
          ? {
              ...sh,
              rect: mapRect(sh.rect),
              start: sh.start ? mapPt(sh.start) : sh.start,
              end: sh.end ? mapPt(sh.end) : sh.end,
              points: sh.points ? sh.points.map(mapPt) : sh.points,
            }
          : sh
      ),
      textNotes: payload.textNotes.map((n) =>
        sel.noteIds.has(n.id) ? { ...n, position: mapPt(n.position) } : n
      ),
      canvasObjects: (payload.canvasObjects ?? []).map((o) =>
        sel.canvasObjectIds.has(o.id)
          ? { ...o, rect: mapRect(o.rect), points: o.points ? o.points.map(mapPt) : o.points }
          : o
      ),
    },
    masks: masks.map((m) => (sel.maskIds.has(m.id) ? { ...m, rect: mapRect(m.rect) } : m)),
  };
}

/**
 * Thicker (factor > 1) or thinner (factor < 1) strokes. The limits never push a width the
 * opposite way from what was asked, so an already-extreme stroke is left as it is.
 * Highlights without a stored width, text markups, notes and masks are left untouched.
 */
export function scaleLassoStrokeWidth(
  payload: PageAnnotationsPayload,
  sel: PdfLassoSelectionSet,
  factor: number
): PageAnnotationsPayload {
  if (!Number.isFinite(factor) || factor <= 0) return payload;
  const next = (width: number, lowest: number, highest: number): number =>
    factor >= 1
      ? Math.min(width * factor, Math.max(width, highest))
      : Math.max(width * factor, Math.min(width, lowest));
  return {
    ...payload,
    inkStrokes: payload.inkStrokes.map((s) =>
      sel.inkIds.has(s.id) ? { ...s, strokeWidthNorm: next(s.strokeWidthNorm, 0.001, 0.05) } : s
    ),
    highlights: payload.highlights.map((h) =>
      sel.highlightIds.has(h.id) && typeof h.strokeWidthNorm === 'number'
        ? { ...h, strokeWidthNorm: next(h.strokeWidthNorm, 0.005, 0.08) }
        : h
    ),
    shapes: payload.shapes.map((s) =>
      sel.shapeIds.has(s.id) ? { ...s, strokeWidthNorm: next(s.strokeWidthNorm, 0.001, 0.05) } : s
    ),
    canvasObjects: (payload.canvasObjects ?? []).map((o) =>
      sel.canvasObjectIds.has(o.id)
        ? { ...o, strokeWidthNorm: next(o.strokeWidthNorm, 0.001, 0.05) }
        : o
    ),
  };
}
