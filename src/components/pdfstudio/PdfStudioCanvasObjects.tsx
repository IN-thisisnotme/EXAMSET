import React, { useEffect, useRef, useState } from 'react';
import { Check, ChevronDown, ChevronUp, ClipboardCopy, Copy, Edit3, GripVertical, Maximize2, Minimize2, Minus, Palette, Plus, StickyNote, X } from 'lucide-react';
import {
  rotateNormPoint,
  rotateNormRect,
  unrotateNormPoint,
  type CanvasObjectAnnotation,
  type MaskTapeBox,
  type NormalizedPoint,
  type NormalizedQuad,
  type NormalizedRect,
  type PageAnnotationsPayload,
  type StudioTool,
  type TextMarkupAnnotation,
} from '../../types/studyDocs';
import { PDF_STICKER_CATALOG } from './pdfStickerCatalog';
import { LiddedTrashSvg } from './PdfStudioToolIcons';
import { LASSO_SCALE_STEP, LASSO_STROKE_THICKER, LASSO_STROKE_THINNER } from '../../utils/pdfLassoTransforms';
import {
  pointInPolygon,
  polylineIntersectsPolygon,
  rectIntersectsPolygon,
} from '../../utils/pdfCanvasMath';
import {
  getCachedCanvasImageElementSync,
  loadCachedCanvasImageElement,
} from '../../utils/studyDocImageAssets';

export interface PdfLassoSelectionSet {
  inkIds: Set<string>;
  highlightIds: Set<string>;
  textMarkupIds?: Set<string>;
  shapeIds: Set<string>;
  noteIds: Set<string>;
  canvasObjectIds: Set<string>;
  maskIds: Set<string>;
  bounds: NormalizedRect | null;
}

export function isLassoSelectionEmpty(sel: PdfLassoSelectionSet): boolean {
  return (
    sel.inkIds.size === 0 &&
    sel.highlightIds.size === 0 &&
    (sel.textMarkupIds?.size ?? 0) === 0 &&
    sel.shapeIds.size === 0 &&
    sel.noteIds.size === 0 &&
    sel.canvasObjectIds.size === 0 &&
    sel.maskIds.size === 0
  );
}

export function getLassoTotalCount(sel: PdfLassoSelectionSet): number {
  return (
    sel.inkIds.size +
    sel.highlightIds.size +
    (sel.textMarkupIds?.size ?? 0) +
    sel.shapeIds.size +
    sel.noteIds.size +
    sel.canvasObjectIds.size +
    sel.maskIds.size
  );
}

function getTextMarkupBoundingRect(tm: TextMarkupAnnotation): NormalizedRect | null {
  if (tm.rect && tm.rect.width > 0 && tm.rect.height > 0) return tm.rect;
  if (!tm.quads || tm.quads.length === 0) return null;
  let minX = Number.POSITIVE_INFINITY;
  let minY = Number.POSITIVE_INFINITY;
  let maxX = Number.NEGATIVE_INFINITY;
  let maxY = Number.NEGATIVE_INFINITY;
  for (const q of tm.quads) {
    for (const p of [q.p1, q.p2, q.p3, q.p4]) {
      minX = Math.min(minX, p.x);
      minY = Math.min(minY, p.y);
      maxX = Math.max(maxX, p.x);
      maxY = Math.max(maxY, p.y);
    }
  }
  if (!Number.isFinite(minX)) return null;
  return {
    x: minX,
    y: minY,
    width: Math.max(0.004, maxX - minX),
    height: Math.max(0.004, maxY - minY),
  };
}

export function computeLassoSelection(
  poly: NormalizedPoint[],
  payload: PageAnnotationsPayload,
  masks: MaskTapeBox[]
): PdfLassoSelectionSet {
  if (poly.length < 3) {
    return {
      inkIds: new Set(),
      highlightIds: new Set(),
      textMarkupIds: new Set(),
      shapeIds: new Set(),
      noteIds: new Set(),
      canvasObjectIds: new Set(),
      maskIds: new Set(),
      bounds: null,
    };
  }
  const inkIds = new Set(
    payload.inkStrokes.filter((s) => polylineIntersectsPolygon(s.points, poly)).map((s) => s.id)
  );
  const highlightIds = new Set(
    payload.highlights
      .filter(
        (h) =>
          (h.rect && rectIntersectsPolygon(h.rect, poly)) ||
          (h.points && polylineIntersectsPolygon(h.points, poly))
      )
      .map((h) => h.id)
  );
  const textMarkupIds = new Set(
    (payload.textMarkups ?? [])
      .filter((tm) => {
        const rect = getTextMarkupBoundingRect(tm);
        return Boolean(rect && rectIntersectsPolygon(rect, poly));
      })
      .map((tm) => tm.id)
  );
  const shapeIds = new Set(
    payload.shapes.filter((s) => rectIntersectsPolygon(s.rect, poly)).map((s) => s.id)
  );
  const noteIds = new Set(
    payload.textNotes.filter((n) => pointInPolygon(n.position, poly)).map((n) => n.id)
  );
  const canvasObjectIds = new Set(
    (payload.canvasObjects ?? [])
      .filter((o) => rectIntersectsPolygon(o.rect, poly))
      .map((o) => o.id)
  );
  const maskIds = new Set(
    masks.filter((m) => rectIntersectsPolygon(m.rect, poly)).map((m) => m.id)
  );

  let minX = Number.POSITIVE_INFINITY;
  let minY = Number.POSITIVE_INFINITY;
  let maxX = Number.NEGATIVE_INFINITY;
  let maxY = Number.NEGATIVE_INFINITY;
  let any = false;
  const expandPt = (x: number, y: number) => {
    minX = Math.min(minX, x);
    minY = Math.min(minY, y);
    maxX = Math.max(maxX, x);
    maxY = Math.max(maxY, y);
    any = true;
  };
  const expandRect = (r: NormalizedRect) => {
    expandPt(r.x, r.y);
    expandPt(r.x + r.width, r.y + r.height);
  };

  payload.inkStrokes.filter((s) => inkIds.has(s.id)).forEach((s) => s.points.forEach((p) => expandPt(p.x, p.y)));
  payload.highlights.filter((h) => highlightIds.has(h.id)).forEach((h) => {
    if (h.rect) expandRect(h.rect);
    h.points?.forEach((p) => expandPt(p.x, p.y));
  });
  (payload.textMarkups ?? [])
    .filter((tm) => textMarkupIds.has(tm.id))
    .forEach((tm) => {
      const r = getTextMarkupBoundingRect(tm);
      if (r) expandRect(r);
    });
  payload.shapes.filter((s) => shapeIds.has(s.id)).forEach((s) => expandRect(s.rect));
  payload.textNotes.filter((n) => noteIds.has(n.id)).forEach((n) => {
    expandPt(n.position.x - 0.02, n.position.y - 0.02);
    expandPt(n.position.x + 0.08, n.position.y + 0.05);
  });
  (payload.canvasObjects ?? []).filter((o) => canvasObjectIds.has(o.id)).forEach((o) => expandRect(o.rect));
  masks.filter((m) => maskIds.has(m.id)).forEach((m) => expandRect(m.rect));

  const bounds = any
    ? {
        x: Math.max(0, Math.min(0.98, minX)),
        y: Math.max(0, Math.min(0.98, minY)),
        width: Math.max(0.02, Math.min(1, maxX - minX)),
        height: Math.max(0.02, Math.min(1, maxY - minY)),
      }
    : null;

  return { inkIds, highlightIds, textMarkupIds, shapeIds, noteIds, canvasObjectIds, maskIds, bounds };
}

export function translateLassoSelection(
  payload: PageAnnotationsPayload,
  masks: MaskTapeBox[],
  sel: PdfLassoSelectionSet,
  dx: number,
  dy: number
): { payload: PageAnnotationsPayload; masks: MaskTapeBox[] } {
  const shiftPt = (p: NormalizedPoint): NormalizedPoint => ({
    x: Math.max(0, Math.min(1, p.x + dx)),
    y: Math.max(0, Math.min(1, p.y + dy)),
  });
  const shiftRect = (r: NormalizedRect): NormalizedRect => ({
    ...r,
    x: Math.max(0, Math.min(Math.max(0, 1 - r.width), r.x + dx)),
    y: Math.max(0, Math.min(Math.max(0, 1 - r.height), r.y + dy)),
  });
  const shiftQuad = (q: NormalizedQuad): NormalizedQuad => ({
    p1: shiftPt(q.p1),
    p2: shiftPt(q.p2),
    p3: shiftPt(q.p3),
    p4: shiftPt(q.p4),
  });
  return {
    payload: {
      ...payload,
      inkStrokes: payload.inkStrokes.map((s) =>
        sel.inkIds.has(s.id) ? { ...s, points: s.points.map(shiftPt) } : s
      ),
      highlights: payload.highlights.map((h) =>
        sel.highlightIds.has(h.id)
          ? {
              ...h,
              rect: h.rect ? shiftRect(h.rect) : h.rect,
              points: h.points ? h.points.map(shiftPt) : h.points,
            }
          : h
      ),
      textMarkups: (payload.textMarkups ?? []).map((tm) =>
        sel.textMarkupIds?.has(tm.id)
          ? {
              ...tm,
              rect: tm.rect ? shiftRect(tm.rect) : tm.rect,
              quads: tm.quads.map(shiftQuad),
            }
          : tm
      ),
      shapes: payload.shapes.map((sh) =>
        sel.shapeIds.has(sh.id)
          ? {
              ...sh,
              rect: shiftRect(sh.rect),
              start: sh.start ? shiftPt(sh.start) : sh.start,
              end: sh.end ? shiftPt(sh.end) : sh.end,
              points: sh.points ? sh.points.map(shiftPt) : sh.points,
            }
          : sh
      ),
      textNotes: payload.textNotes.map((n) =>
        sel.noteIds.has(n.id) ? { ...n, position: shiftPt(n.position) } : n
      ),
      canvasObjects: (payload.canvasObjects ?? []).map((o) =>
        sel.canvasObjectIds.has(o.id)
          ? { ...o, rect: shiftRect(o.rect), points: o.points ? o.points.map(shiftPt) : o.points }
          : o
      ),
    },
    masks: masks.map((m) => (sel.maskIds.has(m.id) ? { ...m, rect: shiftRect(m.rect) } : m)),
  };
}

export function duplicateLassoSelection(
  payload: PageAnnotationsPayload,
  masks: MaskTapeBox[],
  sel: PdfLassoSelectionSet,
  makeUid: (prefix: string) => string
): { payload: PageAnnotationsPayload; masks: MaskTapeBox[] } {
  const d = 0.03;
  const offsetPt = (p: NormalizedPoint): NormalizedPoint => ({
    x: Math.min(1, p.x + d),
    y: Math.min(1, p.y + d),
  });
  const offsetRect = (r: NormalizedRect): NormalizedRect => ({
    ...r,
    x: Math.min(Math.max(0, 1 - r.width), r.x + d),
    y: Math.min(Math.max(0, 1 - r.height), r.y + d),
  });
  const offsetQuad = (q: NormalizedQuad): NormalizedQuad => ({
    p1: offsetPt(q.p1),
    p2: offsetPt(q.p2),
    p3: offsetPt(q.p3),
    p4: offsetPt(q.p4),
  });
  return {
    payload: {
      ...payload,
      inkStrokes: [
        ...payload.inkStrokes,
        ...payload.inkStrokes
          .filter((s) => sel.inkIds.has(s.id))
          .map((s) => ({ ...s, id: makeUid('ink'), points: s.points.map(offsetPt) })),
      ],
      highlights: [
        ...payload.highlights,
        ...payload.highlights
          .filter((h) => sel.highlightIds.has(h.id))
          .map((h) => ({
            ...h,
            id: makeUid('hl'),
            rect: h.rect ? offsetRect(h.rect) : h.rect,
            points: h.points ? h.points.map(offsetPt) : h.points,
          })),
      ],
      textMarkups: [
        ...(payload.textMarkups ?? []),
        ...(payload.textMarkups ?? [])
          .filter((tm) => sel.textMarkupIds?.has(tm.id))
          .map((tm) => ({
            ...tm,
            id: makeUid('tm'),
            rect: tm.rect ? offsetRect(tm.rect) : tm.rect,
            quads: tm.quads.map(offsetQuad),
          })),
      ],
      shapes: [
        ...payload.shapes,
        ...payload.shapes
          .filter((s) => sel.shapeIds.has(s.id))
          .map((s) => ({
            ...s,
            id: makeUid('sh'),
            rect: offsetRect(s.rect),
            start: s.start ? offsetPt(s.start) : s.start,
            end: s.end ? offsetPt(s.end) : s.end,
            points: s.points ? s.points.map(offsetPt) : s.points,
          })),
      ],
      textNotes: [
        ...payload.textNotes,
        ...payload.textNotes
          .filter((n) => sel.noteIds.has(n.id))
          .map((n) => ({ ...n, id: makeUid('note'), position: offsetPt(n.position) })),
      ],
      canvasObjects: [
        ...(payload.canvasObjects ?? []),
        ...(payload.canvasObjects ?? [])
          .filter((o) => sel.canvasObjectIds.has(o.id))
          .map((o) => ({
            ...o,
            id: makeUid('obj'),
            rect: offsetRect(o.rect),
            points: o.points ? o.points.map(offsetPt) : o.points,
          })),
      ],
    },
    masks: [
      ...masks,
      ...masks
        .filter((m) => sel.maskIds.has(m.id))
        .map((m) => ({ ...m, id: makeUid('mask'), rect: offsetRect(m.rect) })),
    ],
  };
}

export function recolorLassoSelection(
  payload: PageAnnotationsPayload,
  sel: PdfLassoSelectionSet,
  colorHex: string
): PageAnnotationsPayload {
  return {
    ...payload,
    inkStrokes: payload.inkStrokes.map((s) =>
      sel.inkIds.has(s.id) ? { ...s, colorHex } : s
    ),
    highlights: payload.highlights.map((h) =>
      sel.highlightIds.has(h.id) ? { ...h, colorHex } : h
    ),
    textMarkups: (payload.textMarkups ?? []).map((tm) =>
      sel.textMarkupIds?.has(tm.id) ? { ...tm, colorHex } : tm
    ),
    shapes: payload.shapes.map((s) =>
      sel.shapeIds.has(s.id) ? { ...s, colorHex } : s
    ),
    canvasObjects: (payload.canvasObjects ?? []).map((o) =>
      sel.canvasObjectIds.has(o.id) ? { ...o, colorHex } : o
    ),
  };
}

export function deleteLassoSelection(
  payload: PageAnnotationsPayload,
  masks: MaskTapeBox[],
  sel: PdfLassoSelectionSet
): { payload: PageAnnotationsPayload; masks: MaskTapeBox[] } {
  return {
    payload: {
      ...payload,
      inkStrokes: payload.inkStrokes.filter((s) => !sel.inkIds.has(s.id)),
      highlights: payload.highlights.filter((h) => !sel.highlightIds.has(h.id)),
      textMarkups: (payload.textMarkups ?? []).filter((tm) => !sel.textMarkupIds?.has(tm.id)),
      shapes: payload.shapes.filter((s) => !sel.shapeIds.has(s.id)),
      textNotes: payload.textNotes.filter((n) => !sel.noteIds.has(n.id)),
      canvasObjects: (payload.canvasObjects ?? []).filter((o) => !sel.canvasObjectIds.has(o.id)),
    },
    masks: masks.filter((m) => !sel.maskIds.has(m.id)),
  };
}

function clampCanvasNorm(v: number, min = 0, max = 1): number {
  return Math.max(min, Math.min(max, v));
}

function unrotateDeltaToCanonical(
  dxDisp: number,
  dyDisp: number,
  normRot: number
): NormalizedPoint {
  const p0 = unrotateNormPoint({ x: 0.5, y: 0.5 }, normRot);
  const p1 = unrotateNormPoint({ x: 0.5 + dxDisp, y: 0.5 + dyDisp }, normRot);
  return { x: p1.x - p0.x, y: p1.y - p0.y };
}

function unrotateDispRectToCanonical(
  dispRect: NormalizedRect,
  normRot: number
): NormalizedRect {
  const a = unrotateNormPoint({ x: dispRect.x, y: dispRect.y }, normRot);
  const b = unrotateNormPoint(
    { x: dispRect.x + dispRect.width, y: dispRect.y + dispRect.height },
    normRot
  );
  const x1 = clampCanvasNorm(Math.min(a.x, b.x), 0, 0.96);
  const y1 = clampCanvasNorm(Math.min(a.y, b.y), 0, 0.96);
  const x2 = clampCanvasNorm(Math.max(a.x, b.x), 0.04, 1);
  const y2 = clampCanvasNorm(Math.max(a.y, b.y), 0.04, 1);
  return {
    x: x1,
    y: y1,
    width: clampCanvasNorm(x2 - x1, 0.04, 0.96),
    height: clampCanvasNorm(y2 - y1, 0.04, 0.96),
  };
}

const CanvasImageSnippetItem: React.FC<{
  obj: CanvasObjectAnnotation;
  effectiveTool: StudioTool;
  annotationsEditable: boolean;
  normRot: number;
  isSelected: boolean;
  stageRef: React.RefObject<HTMLDivElement | null>;
  onSelect: () => void;
  onUpdate: (updated: CanvasObjectAnnotation) => void;
  onDelete: () => void;
}> = ({
  obj,
  effectiveTool,
  annotationsEditable,
  normRot,
  isSelected,
  stageRef,
  onSelect,
  onUpdate,
  onDelete,
}) => {
  const assetRef = obj.assetRef ?? '';
  const [imgSrc, setImgSrc] = useState<string | null>(
    () => getCachedCanvasImageElementSync(assetRef)?.src ?? null
  );
  const [draftRect, setDraftRect] = useState<NormalizedRect | null>(null);
  const dragSessionRef = useRef<{
    mode: 'MOVE' | 'RESIZE';
    startX: number;
    startY: number;
    startRect: NormalizedRect;
    stageW: number;
    stageH: number;
    latestRect: NormalizedRect;
  } | null>(null);

  useEffect(() => {
    setDraftRect(null);
  }, [obj.rect]);

  useEffect(() => {
    let cancelled = false;
    const sync = getCachedCanvasImageElementSync(assetRef);
    if (sync) {
      setImgSrc(sync.src);
      return;
    }
    if (!assetRef) {
      setImgSrc(null);
      return;
    }
    void loadCachedCanvasImageElement(assetRef).then((el) => {
      if (!cancelled) {
        setImgSrc(el?.src ?? null);
      }
    });
    return () => {
      cancelled = true;
    };
  }, [assetRef]);

  const activeRect = draftRect ?? obj.rect;
  const rr = rotateNormRect(activeRect, normRot);

  const measureStage = (): { w: number; h: number } => {
    const el = stageRef.current;
    return {
      w: Math.max(1, el?.clientWidth ?? 760),
      h: Math.max(1, el?.clientHeight ?? 1000),
    };
  };

  const isLaserPointer = effectiveTool === 'GLOW_PEN';

  const handleBodyPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    if (isLaserPointer) return;
    e.stopPropagation();
    if (!annotationsEditable) return;
    if (effectiveTool === 'ERASER') {
      onDelete();
      return;
    }
    onSelect();
    if (e.button !== 0 && e.pointerType === 'mouse') return;
    const { w, h } = measureStage();
    e.currentTarget.setPointerCapture(e.pointerId);
    dragSessionRef.current = {
      mode: 'MOVE',
      startX: e.clientX,
      startY: e.clientY,
      startRect: obj.rect,
      stageW: w,
      stageH: h,
      latestRect: obj.rect,
    };
  };

  const handleResizePointerDown = (e: React.PointerEvent<HTMLButtonElement>) => {
    if (isLaserPointer) return;
    e.stopPropagation();
    if (!annotationsEditable || effectiveTool === 'ERASER') return;
    onSelect();
    const { w, h } = measureStage();
    e.currentTarget.setPointerCapture(e.pointerId);
    dragSessionRef.current = {
      mode: 'RESIZE',
      startX: e.clientX,
      startY: e.clientY,
      startRect: obj.rect,
      stageW: w,
      stageH: h,
      latestRect: obj.rect,
    };
  };

  const handlePointerMove = (e: React.PointerEvent) => {
    const sess = dragSessionRef.current;
    if (!sess) return;
    e.stopPropagation();
    const dxDisp = (e.clientX - sess.startX) / sess.stageW;
    const dyDisp = (e.clientY - sess.startY) / sess.stageH;
    let nextRect: NormalizedRect;
    if (sess.mode === 'MOVE') {
      const dc = unrotateDeltaToCanonical(dxDisp, dyDisp, normRot);
      nextRect = {
        ...sess.startRect,
        x: clampCanvasNorm(sess.startRect.x + dc.x, 0, Math.max(0, 1 - sess.startRect.width)),
        y: clampCanvasNorm(sess.startRect.y + dc.y, 0, Math.max(0, 1 - sess.startRect.height)),
      };
    } else {
      const startDisp = rotateNormRect(sess.startRect, normRot);
      const nextDispW = clampCanvasNorm(
        startDisp.width + dxDisp,
        0.04,
        Math.min(0.96, Math.max(0.04, 1 - startDisp.x))
      );
      const nextDispH = clampCanvasNorm(
        startDisp.height + dyDisp,
        0.04,
        Math.min(0.96, Math.max(0.04, 1 - startDisp.y))
      );
      nextRect = unrotateDispRectToCanonical(
        { ...startDisp, width: nextDispW, height: nextDispH },
        normRot
      );
    }
    sess.latestRect = nextRect;
    setDraftRect(nextRect);
  };

  const handlePointerUp = (e: React.PointerEvent) => {
    const sess = dragSessionRef.current;
    if (!sess) return;
    e.stopPropagation();
    dragSessionRef.current = null;
    const finalRect = sess.latestRect;
    const moved =
      Math.abs(finalRect.x - sess.startRect.x) > 0.001 ||
      Math.abs(finalRect.y - sess.startRect.y) > 0.001 ||
      Math.abs(finalRect.width - sess.startRect.width) > 0.001 ||
      Math.abs(finalRect.height - sess.startRect.height) > 0.001;
    if (moved) {
      onUpdate({ ...obj, rect: finalRect });
    } else {
      setDraftRect(null);
    }
  };

  return (
    <div
      data-testid={`pdf-image-obj-${obj.id}`}
      onPointerDown={handleBodyPointerDown}
      onPointerMove={handlePointerMove}
      onPointerUp={handlePointerUp}
      onPointerCancel={handlePointerUp}
      onClick={(e) => {
        if (isLaserPointer) return;
        e.stopPropagation();
      }}
      role="img"
      aria-label="Inserted canvas image"
      className={`absolute rounded-md overflow-visible select-none ${
        isLaserPointer
          ? 'pointer-events-none'
          : annotationsEditable && effectiveTool !== 'ERASER'
            ? 'cursor-move'
            : 'cursor-pointer'
      }`}
      style={{
        left: `${rr.x * 100}%`,
        top: `${rr.y * 100}%`,
        width: `${rr.width * 100}%`,
        height: `${rr.height * 100}%`,
        border: isSelected && !isLaserPointer ? '2px solid #38BDF8' : '1px solid rgba(148,163,184,0.45)',
        boxShadow: isSelected && !isLaserPointer ? '0 4px 16px rgba(14,165,233,0.28)' : '0 2px 8px rgba(15,23,42,0.12)',
        touchAction: 'none',
      }}
    >
      {imgSrc ? (
        <img
          src={imgSrc}
          alt="Inserted study canvas snippet"
          draggable={false}
          className="w-full h-full object-fill rounded-[4px] pointer-events-none select-none"
          style={{ opacity: typeof obj.opacity === 'number' ? clampCanvasNorm(obj.opacity, 0.1, 1) : 1 }}
        />
      ) : (
        <div className="w-full h-full flex items-center justify-center rounded-[4px] bg-slate-800/20 text-[10px] font-bold text-slate-500">
          Loading image…
        </div>
      )}
      {isSelected && annotationsEditable && effectiveTool !== 'ERASER' && !isLaserPointer && (
        <button
          type="button"
          data-testid={`pdf-image-resize-${obj.id}`}
          aria-label="Resize inserted image"
          onPointerDown={handleResizePointerDown}
          onPointerMove={handlePointerMove}
          onPointerUp={handlePointerUp}
          onPointerCancel={handlePointerUp}
          className="absolute -right-3 -bottom-3 w-8 h-8 flex items-center justify-center cursor-nwse-resize"
          style={{ touchAction: 'none' }}
        >
          <span className="w-4 h-4 rounded-full bg-[#38BDF8] border-2 border-white shadow-md block" />
        </button>
      )}
    </div>
  );
};

const CanvasTextBoxItem: React.FC<{
  obj: CanvasObjectAnnotation;
  effectiveTool: StudioTool;
  annotationsEditable: boolean;
  normRot: number;
  isSelected: boolean;
  isEditingInline: boolean;
  stageRef: React.RefObject<HTMLDivElement | null>;
  onSelect: () => void;
  onStartInlineEdit: () => void;
  onFinishInlineEdit: (finalText: string) => void;
  onUpdate: (updated: CanvasObjectAnnotation) => void;
  onDelete: () => void;
}> = ({
  obj,
  effectiveTool,
  annotationsEditable,
  normRot,
  isSelected,
  isEditingInline,
  stageRef,
  onSelect,
  onStartInlineEdit,
  onFinishInlineEdit,
  onUpdate,
  onDelete,
}) => {
  const [draftRect, setDraftRect] = useState<NormalizedRect | null>(null);
  const [draftText, setDraftText] = useState<string>(obj.text ?? '');
  const textareaRef = useRef<HTMLTextAreaElement | null>(null);
  const dragSessionRef = useRef<{
    mode: 'MOVE' | 'RESIZE';
    startX: number;
    startY: number;
    startRect: NormalizedRect;
    stageW: number;
    stageH: number;
    latestRect: NormalizedRect;
  } | null>(null);

  useEffect(() => {
    setDraftRect(null);
  }, [obj.rect]);

  useEffect(() => {
    setDraftText(obj.text ?? '');
  }, [obj.text]);

  useEffect(() => {
    if (isEditingInline) {
      textareaRef.current?.focus();
    }
  }, [isEditingInline]);

  const activeRect = draftRect ?? obj.rect;
  const rr = rotateNormRect(activeRect, normRot);

  const measureStage = (): { w: number; h: number } => {
    const el = stageRef.current;
    return {
      w: Math.max(1, el?.clientWidth ?? 760),
      h: Math.max(1, el?.clientHeight ?? 1000),
    };
  };

  const isLaserPointer = effectiveTool === 'GLOW_PEN';

  const handleBodyPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    if (isLaserPointer) return;
    e.stopPropagation();
    if (!annotationsEditable) return;
    if (effectiveTool === 'ERASER') {
      onDelete();
      return;
    }
    if (isEditingInline) return;
    onSelect();
    if (e.button !== 0 && e.pointerType === 'mouse') return;
    const { w, h } = measureStage();
    e.currentTarget.setPointerCapture(e.pointerId);
    dragSessionRef.current = {
      mode: 'MOVE',
      startX: e.clientX,
      startY: e.clientY,
      startRect: activeRect,
      stageW: w,
      stageH: h,
      latestRect: activeRect,
    };
  };

  const handleMoveGripPointerDown = (e: React.PointerEvent<HTMLButtonElement>) => {
    if (isLaserPointer) return;
    e.stopPropagation();
    if (!annotationsEditable || effectiveTool === 'ERASER') return;
    onSelect();
    const { w, h } = measureStage();
    e.currentTarget.setPointerCapture(e.pointerId);
    dragSessionRef.current = {
      mode: 'MOVE',
      startX: e.clientX,
      startY: e.clientY,
      startRect: activeRect,
      stageW: w,
      stageH: h,
      latestRect: activeRect,
    };
  };

  const handleResizePointerDown = (e: React.PointerEvent<HTMLButtonElement>) => {
    if (isLaserPointer) return;
    e.stopPropagation();
    if (!annotationsEditable || effectiveTool === 'ERASER') return;
    onSelect();
    const { w, h } = measureStage();
    e.currentTarget.setPointerCapture(e.pointerId);
    dragSessionRef.current = {
      mode: 'RESIZE',
      startX: e.clientX,
      startY: e.clientY,
      startRect: activeRect,
      stageW: w,
      stageH: h,
      latestRect: activeRect,
    };
  };

  const handlePointerMove = (e: React.PointerEvent) => {
    const sess = dragSessionRef.current;
    if (!sess) return;
    e.stopPropagation();
    const dxDisp = (e.clientX - sess.startX) / sess.stageW;
    const dyDisp = (e.clientY - sess.startY) / sess.stageH;
    let nextRect: NormalizedRect;
    if (sess.mode === 'MOVE') {
      const dc = unrotateDeltaToCanonical(dxDisp, dyDisp, normRot);
      nextRect = {
        ...sess.startRect,
        x: clampCanvasNorm(sess.startRect.x + dc.x, 0, Math.max(0, 1 - sess.startRect.width)),
        y: clampCanvasNorm(sess.startRect.y + dc.y, 0, Math.max(0, 1 - sess.startRect.height)),
      };
    } else {
      const startDisp = rotateNormRect(sess.startRect, normRot);
      const nextDispW = clampCanvasNorm(
        startDisp.width + dxDisp,
        0.08,
        Math.min(0.96, Math.max(0.08, 1 - startDisp.x))
      );
      const nextDispH = clampCanvasNorm(
        startDisp.height + dyDisp,
        0.045,
        Math.min(0.90, Math.max(0.045, 1 - startDisp.y))
      );
      nextRect = unrotateDispRectToCanonical(
        { ...startDisp, width: nextDispW, height: nextDispH },
        normRot
      );
    }
    sess.latestRect = nextRect;
    setDraftRect(nextRect);
  };

  const handlePointerUp = (e: React.PointerEvent) => {
    const sess = dragSessionRef.current;
    if (!sess) return;
    e.stopPropagation();
    const moved =
      Math.abs(sess.latestRect.x - sess.startRect.x) > 0.002 ||
      Math.abs(sess.latestRect.y - sess.startRect.y) > 0.002 ||
      Math.abs(sess.latestRect.width - sess.startRect.width) > 0.002 ||
      Math.abs(sess.latestRect.height - sess.startRect.height) > 0.002;
    dragSessionRef.current = null;
    if (moved) {
      onUpdate({ ...obj, rect: sess.latestRect, text: draftText });
    } else {
      setDraftRect(null);
      if (sess.mode === 'MOVE' && isSelected && !isEditingInline && annotationsEditable && effectiveTool !== 'ERASER') {
        onStartInlineEdit();
      }
    }
  };

  const fontSizePreset = obj.metadata?.fontSize === 'S' || obj.metadata?.fontSize === 'L' ? obj.metadata.fontSize : 'M';
  const fontPx = fontSizePreset === 'S' ? 11 : fontSizePreset === 'L' ? 17 : 13;
  const isClearFill = obj.fillColorHex === 'transparent';

  return (
    <div
      data-testid={`pdf-textbox-obj-${obj.id}`}
      onPointerDown={handleBodyPointerDown}
      onPointerMove={handlePointerMove}
      onPointerUp={handlePointerUp}
      onPointerCancel={handlePointerUp}
      onClick={(e) => {
        if (isLaserPointer) return;
        e.stopPropagation();
        if (!annotationsEditable || effectiveTool === 'ERASER') return;
        if (!isSelected) onSelect();
        else if (!isEditingInline) onStartInlineEdit();
      }}
      className={`absolute rounded-md overflow-visible shadow-sm ${
        isLaserPointer
          ? 'pointer-events-none'
          : isEditingInline
            ? 'cursor-text'
            : annotationsEditable && effectiveTool !== 'ERASER'
              ? 'cursor-move'
              : 'cursor-pointer'
      }`}
      style={{
        left: `${rr.x * 100}%`,
        top: `${rr.y * 100}%`,
        width: `${Math.max(8, rr.width * 100)}%`,
        minHeight: `${Math.max(4.5, rr.height * 100)}%`,
        minWidth: '96px',
        border: (isSelected || isEditingInline) && !isLaserPointer ? '2px solid #F5B731' : `1.2px solid ${obj.colorHex || '#0F172A'}`,
        color: obj.colorHex || '#0F172A',
        backgroundColor: isClearFill ? 'transparent' : obj.fillColorHex || 'rgba(255,255,255,0.94)',
        touchAction: isEditingInline && !isLaserPointer ? 'auto' : 'none',
      }}
    >
      {isEditingInline && annotationsEditable && !isLaserPointer ? (
        <textarea
          ref={textareaRef}
          data-testid={`pdf-textbox-inline-input-${obj.id}`}
          value={draftText}
          onChange={(e) => {
            const next = e.target.value;
            setDraftText(next);
            onUpdate({ ...obj, rect: activeRect, text: next });
          }}
          onPointerDown={(e) => e.stopPropagation()}
          onKeyDown={(e) => {
            if (e.key === 'Escape') {
              e.stopPropagation();
              onFinishInlineEdit(draftText);
            }
          }}
          placeholder="Type text…"
          className="w-full h-full min-h-[44px] bg-transparent px-2.5 py-1.5 font-medium resize-none focus:outline-none"
          style={{ color: obj.colorHex || '#0F172A', fontSize: `${fontPx}px`, lineHeight: 1.35 }}
        />
      ) : (
        <div
          className="px-2.5 py-1.5 font-medium whitespace-pre-wrap break-words min-h-[44px]"
          style={{ fontSize: `${fontPx}px`, lineHeight: 1.35 }}
        >
          {obj.text || <span className="opacity-50">Tap to edit text</span>}
        </div>
      )}

      {(isSelected || isEditingInline) && annotationsEditable && effectiveTool !== 'ERASER' && !isLaserPointer && (
        <>
          <div
            data-testid={`pdf-textbox-controls-${obj.id}`}
            onPointerDown={(e) => e.stopPropagation()}
            onClick={(e) => e.stopPropagation()}
            className="absolute -top-9 right-0 flex items-center rounded-lg bg-[#1F2024] border border-[#F5B731] shadow-lg overflow-hidden z-20"
          >
            <button
              type="button"
              data-testid={`pdf-textbox-move-${obj.id}`}
              aria-label="Drag to move text box"
              onPointerDown={handleMoveGripPointerDown}
              onPointerMove={handlePointerMove}
              onPointerUp={handlePointerUp}
              onPointerCancel={handlePointerUp}
              className="min-w-[30px] min-h-[32px] flex items-center justify-center text-[#F5B731] hover:bg-white/10 cursor-move"
              style={{ touchAction: 'none' }}
            >
              <GripVertical className="w-3.5 h-3.5" />
            </button>
            {(['S', 'M', 'L'] as const).map((sz) => {
              const active = fontSizePreset === sz;
              return (
                <button
                  key={sz}
                  type="button"
                  data-testid={`pdf-textbox-size-${sz.toLowerCase()}-${obj.id}`}
                  aria-label={`Text size ${sz}`}
                  onClick={() =>
                    onUpdate({
                      ...obj,
                      metadata: { ...(obj.metadata ?? {}), fontSize: sz },
                    })
                  }
                  className="min-w-[24px] min-h-[32px] px-1 text-[10px] font-bold hover:bg-white/10"
                  style={{ color: active ? '#F5B731' : '#E2E8F0' }}
                >
                  {sz}
                </button>
              );
            })}
            <button
              type="button"
              data-testid={`pdf-textbox-fill-toggle-${obj.id}`}
              aria-label={isClearFill ? 'Use card background fill' : 'Use transparent background'}
              onClick={() =>
                onUpdate({
                  ...obj,
                  fillColorHex: isClearFill ? 'rgba(255,255,255,0.94)' : 'transparent',
                })
              }
              className="min-w-[38px] min-h-[32px] px-1.5 text-[10px] font-semibold text-slate-200 hover:bg-white/10 border-l border-white/10"
            >
              {isClearFill ? 'Clear' : 'Card'}
            </button>
            <button
              type="button"
              data-testid={`pdf-textbox-edit-done-btn-${obj.id}`}
              aria-label={isEditingInline ? 'Finish editing text box' : 'Edit text box'}
              onClick={() => (isEditingInline ? onFinishInlineEdit(draftText) : onStartInlineEdit())}
              className="min-w-[30px] min-h-[32px] flex items-center justify-center text-white hover:bg-white/10"
            >
              {isEditingInline ? <Check className="w-3.5 h-3.5" /> : <Edit3 className="w-3.5 h-3.5" />}
            </button>
            <button
              type="button"
              data-testid={`pdf-textbox-inline-delete-btn-${obj.id}`}
              aria-label="Delete text box"
              onClick={onDelete}
              className="min-w-[30px] min-h-[32px] flex items-center justify-center text-red-400 hover:bg-white/10"
            >
              <LiddedTrashSvg className="w-3.5 h-3.5" />
            </button>
          </div>
          <button
            type="button"
            data-testid={`pdf-textbox-resize-${obj.id}`}
            aria-label="Resize text box"
            onPointerDown={handleResizePointerDown}
            onPointerMove={handlePointerMove}
            onPointerUp={handlePointerUp}
            onPointerCancel={handlePointerUp}
            className="absolute -right-3 -bottom-3 w-8 h-8 flex items-center justify-center cursor-nwse-resize z-20"
            style={{ touchAction: 'none' }}
          >
            <span className="w-4 h-4 rounded-full bg-[#F5B731] border-2 border-white shadow-md block" />
          </button>
        </>
      )}
    </div>
  );
};

export const PdfCanvasStickersAndTextBoxesOverlay: React.FC<{
  canvasObjects: CanvasObjectAnnotation[];
  effectiveTool: StudioTool;
  annotationsEditable: boolean;
  normRot: number;
  selectedObjectId?: string | null;
  editingTextBoxId?: string | null;
  stageRef?: React.RefObject<HTMLDivElement | null>;
  onSelectObject?: (id: string | null) => void;
  onStartInlineEditTextBox?: (id: string | null) => void;
  onFinishInlineEditTextBox?: (obj: CanvasObjectAnnotation, finalText: string) => void;
  onUpdateObject?: (updated: CanvasObjectAnnotation) => void;
  onDeleteObject: (id: string) => void;
  onEditTextBox: (obj: CanvasObjectAnnotation) => void;
}> = ({
  canvasObjects,
  effectiveTool,
  annotationsEditable,
  normRot,
  selectedObjectId = null,
  editingTextBoxId = null,
  stageRef,
  onSelectObject,
  onStartInlineEditTextBox,
  onFinishInlineEditTextBox,
  onUpdateObject,
  onDeleteObject,
  onEditTextBox,
}) => {
  const fallbackStageRef = useRef<HTMLDivElement | null>(null);
  const resolvedStageRef = stageRef ?? fallbackStageRef;

  return (
    <>
      {canvasObjects.map((obj) => {
        // [DEPRECATED 2026-12-12] Reason: Replaced single top-left point rotation with rotateNormRect so bounds stay aligned at 90/180/270 deg. Restore if: reverting object rect rotation.
        // const sp = rotateNormPoint({ x: obj.rect.x, y: obj.rect.y }, normRot);
        const rr = rotateNormRect(obj.rect, normRot);
        if (obj.kind === 'STICKER') {
          const item =
            PDF_STICKER_CATALOG.find((c) => c.id === obj.assetRef?.toUpperCase()) ??
            PDF_STICKER_CATALOG[0];
          return (
            <button
              key={obj.id}
              type="button"
              data-testid={`pdf-sticker-obj-${obj.id}`}
              onPointerDown={(e) => {
                if (effectiveTool === 'GLOW_PEN') return;
                e.stopPropagation();
              }}
              onClick={(e) => {
                if (effectiveTool === 'GLOW_PEN') return;
                e.stopPropagation();
                if (annotationsEditable && effectiveTool === 'ERASER') {
                  onDeleteObject(obj.id);
                }
              }}
              className={`absolute px-2 py-1 rounded-xl border border-slate-900 shadow-md flex items-center gap-1 text-[10px] font-bold text-slate-900 min-h-[32px] ${
                effectiveTool === 'GLOW_PEN' ? 'pointer-events-none' : ''
              }`}
              style={{
                left: `${Math.min(88, rr.x * 100)}%`,
                top: `${Math.min(90, rr.y * 100)}%`,
                backgroundColor: item.bgHex,
              }}
            >
              <span className="font-extrabold">{item.glyph}</span>
              <span>{item.label}</span>
            </button>
          );
        }
        if (obj.kind === 'TEXT_BOX') {
          // [DEPRECATED 2026-12-13] Reason: Replaced static button TEXT_BOX with movable, resizable, inline-editable CanvasTextBoxItem. Restore if: reverting to modal-only editing.
          return (
            <CanvasTextBoxItem
              key={obj.id}
              obj={obj}
              effectiveTool={effectiveTool}
              annotationsEditable={annotationsEditable}
              normRot={normRot}
              isSelected={selectedObjectId === obj.id}
              isEditingInline={editingTextBoxId === obj.id}
              stageRef={resolvedStageRef}
              onSelect={() => {
                onSelectObject?.(obj.id);
                onStartInlineEditTextBox?.(null);
              }}
              onStartInlineEdit={() => {
                onSelectObject?.(obj.id);
                onStartInlineEditTextBox?.(obj.id);
              }}
              onFinishInlineEdit={(finalText) => {
                if (onFinishInlineEditTextBox) {
                  onFinishInlineEditTextBox(obj, finalText);
                } else {
                  onEditTextBox({ ...obj, text: finalText });
                }
              }}
              onUpdate={(updated) => onUpdateObject?.(updated)}
              onDelete={() => onDeleteObject(obj.id)}
            />
          );
        }
        if (obj.kind === 'IMAGE_SNIPPET' || (obj.kind as string) === 'IMAGE_OBJECT') {
          return (
            <CanvasImageSnippetItem
              key={obj.id}
              obj={obj}
              effectiveTool={effectiveTool}
              annotationsEditable={annotationsEditable}
              normRot={normRot}
              isSelected={selectedObjectId === obj.id}
              stageRef={resolvedStageRef}
              onSelect={() => onSelectObject?.(obj.id)}
              onUpdate={(updated) => onUpdateObject?.(updated)}
              onDelete={() => onDeleteObject(obj.id)}
            />
          );
        }
        return null;
      })}
    </>
  );
};

export const PdfCollapsibleYellowStickyNote: React.FC<{
  noteId: string;
  text: string;
  isMinimized: boolean;
  screenPos: NormalizedPoint;
  interactive?: boolean;
  onOpenEditor: () => void;
  onToggleMinimized: () => void;
}> = ({ noteId, text, isMinimized, screenPos, interactive = true, onOpenEditor, onToggleMinimized }) => (
  <div
    data-testid={`pdf-text_note_${noteId}`}
    onPointerDown={(e) => {
      if (!interactive) return;
      e.stopPropagation();
    }}
    onClick={(e) => {
      if (!interactive) return;
      e.stopPropagation();
      onOpenEditor();
    }}
    className={`absolute rounded-lg border shadow-md overflow-hidden select-none ${
      interactive ? 'cursor-pointer' : 'pointer-events-none'
    }`}
    style={{
      left: `${Math.min(82, screenPos.x * 100)}%`,
      top: `${Math.min(90, screenPos.y * 100)}%`,
      backgroundColor: '#FEF08A',
      borderColor: '#D97706',
      maxWidth: isMinimized ? '108px' : '200px',
    }}
  >
    {isMinimized ? (
      <div
        onClick={(e) => {
          if (!interactive) return;
          e.stopPropagation();
          onToggleMinimized();
        }}
        className="flex items-center gap-1 px-2 py-1.5 text-[10px] font-bold text-amber-950 min-h-[32px]"
        style={{ backgroundColor: '#FDE047' }}
      >
        <StickyNote className="w-3 h-3" />
        <span>Note</span>
        <ChevronDown className="w-3 h-3" />
      </div>
    ) : (
      <div>
        <div
          className="flex items-center justify-between pl-2 pr-0.5 py-0.5 text-[9px] font-extrabold text-amber-950"
          style={{ backgroundColor: '#FDE047' }}
        >
          <span>Sticky Note</span>
          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              onToggleMinimized();
            }}
            aria-label="Minimize sticky note"
            className="min-w-[32px] min-h-[32px] flex items-center justify-center rounded hover:bg-amber-300/60"
          >
            <ChevronUp className="w-3.5 h-3.5" />
          </button>
        </div>
        <div className="px-2 py-1 text-[11px] font-semibold text-slate-800 break-words">
          {text || 'Note'}
        </div>
      </div>
    )}
  </div>
);

export const PdfLassoFloatingActionPill: React.FC<{
  selection: PdfLassoSelectionSet;
  displayBounds: NormalizedRect;
  onCopyText?: () => void;
  onDuplicate: () => void;
  onRecolor: (hex: string) => void;
  onScale?: (factor: number) => void;
  onStrokeWidth?: (factor: number) => void;
  onDelete: () => void;
  onClear: () => void;
}> = ({ selection, displayBounds, onCopyText, onDuplicate, onRecolor, onScale, onStrokeWidth, onDelete, onClear }) => {
  const [showRecolor, setShowRecolor] = useState(false);
  const [showResize, setShowResize] = useState(false);
  const topPct = displayBounds.y > 0.12 ? displayBounds.y * 100 - 7 : (displayBounds.y + displayBounds.height) * 100 + 2;

  return (
    <div
      data-testid="pdf-lasso-action-pill"
      onPointerDown={(e) => e.stopPropagation()}
      onClick={(e) => e.stopPropagation()}
      className="absolute z-20 flex flex-col gap-1"
      style={{
        left: `${Math.min(72, Math.max(2, displayBounds.x * 100))}%`,
        top: `${Math.min(90, Math.max(2, topPct))}%`,
      }}
    >
      <div className="flex items-center gap-0.5 rounded-full bg-[#1E1F23] border border-[#FFC244] px-2 py-0.5 shadow-xl text-white text-[10px]">
        <span className="font-bold text-[#FFC244] px-1">{getLassoTotalCount(selection)} sel</span>
        {onCopyText && (
          <button
            type="button"
            data-testid="pdf-lasso-copy-text-btn"
            onClick={onCopyText}
            aria-label="Copy selected text"
            title="Copy Text"
            className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-full hover:bg-white/10"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
          </button>
        )}
        <button
          type="button"
          data-testid="pdf-lasso-duplicate-btn"
          onClick={onDuplicate}
          aria-label="Duplicate selection"
          className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-full hover:bg-white/10"
        >
          <Copy className="w-3.5 h-3.5" />
        </button>
        {onScale && onStrokeWidth && (
          <button
            type="button"
            data-testid="pdf-lasso-resize-btn"
            onClick={() => {
              setShowResize((v) => !v);
              setShowRecolor(false);
            }}
            aria-label="Resize selection"
            aria-expanded={showResize}
            className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-full hover:bg-white/10"
          >
            <Maximize2 className="w-3.5 h-3.5" />
          </button>
        )}
        <button
          type="button"
          data-testid="pdf-lasso-recolor-btn"
          onClick={() => {
            setShowRecolor((v) => !v);
            setShowResize(false);
          }}
          aria-label="Recolor selection"
          className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-full hover:bg-white/10"
        >
          <Palette className="w-3.5 h-3.5" />
        </button>
        <button
          type="button"
          data-testid="pdf-lasso-delete-btn"
          onClick={onDelete}
          aria-label="Delete selection"
          className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-full hover:bg-white/10 text-red-400"
        >
          <LiddedTrashSvg className="w-3.5 h-3.5" />
        </button>
        <button
          type="button"
          data-testid="pdf-lasso-clear-btn"
          onClick={onClear}
          aria-label="Clear selection"
          className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-full hover:bg-white/10 text-slate-400"
        >
          <X className="w-3.5 h-3.5" />
        </button>
      </div>
      {showResize && onScale && onStrokeWidth && (
        <div
          data-testid="pdf-lasso-resize-row"
          className="flex items-center gap-0.5 rounded-xl bg-[#1E1F23] border border-[#484B52] px-1.5 py-0.5 shadow-lg text-white"
        >
          <button
            type="button"
            data-testid="pdf-lasso-shrink-btn"
            onClick={() => onScale(1 / LASSO_SCALE_STEP)}
            aria-label="Make selection smaller"
            className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-full hover:bg-white/10"
          >
            <Minimize2 className="w-3.5 h-3.5" />
          </button>
          <button
            type="button"
            data-testid="pdf-lasso-grow-btn"
            onClick={() => onScale(LASSO_SCALE_STEP)}
            aria-label="Make selection larger"
            className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-full hover:bg-white/10"
          >
            <Maximize2 className="w-3.5 h-3.5" />
          </button>
          <span className="w-px h-5 bg-[#484B52] mx-1" aria-hidden="true" />
          <button
            type="button"
            data-testid="pdf-lasso-thinner-btn"
            onClick={() => onStrokeWidth(LASSO_STROKE_THINNER)}
            aria-label="Thinner strokes"
            className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-full hover:bg-white/10"
          >
            <Minus className="w-3.5 h-3.5" />
          </button>
          <button
            type="button"
            data-testid="pdf-lasso-thicker-btn"
            onClick={() => onStrokeWidth(LASSO_STROKE_THICKER)}
            aria-label="Thicker strokes"
            className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-full hover:bg-white/10"
          >
            <Plus className="w-3.5 h-3.5" />
          </button>
        </div>
      )}
      {showRecolor && (
        <div className="flex items-center gap-1 rounded-xl bg-[#1E1F23] border border-[#484B52] px-1.5 py-1 shadow-lg">
          {['#DC2626', '#FFC244', '#22C55E', '#2563EB', '#1E293B'].map((hex) => (
            <button
              key={hex}
              type="button"
              onClick={() => {
                onRecolor(hex);
                setShowRecolor(false);
              }}
              aria-label={`Recolor ${hex}`}
              className="min-w-[32px] min-h-[32px] flex items-center justify-center rounded-full hover:bg-white/10"
            >
              <span
                className="w-5 h-5 rounded-full border border-white block"
                style={{ backgroundColor: hex }}
              />
            </button>
          ))}
        </div>
      )}
    </div>
  );
};
