import React, { useEffect, useRef, useState } from 'react';
import { GripHorizontal, GripVertical, X } from 'lucide-react';
import {
  getAppearanceFilterCss,
  getAppearanceSurfacePalette,
  mapPenFamilyToInkPenFamily,
  normalizeRotationDegrees,
  resolveWebPdfInteractionBehavior,
  rotateNormPoint,
  unrotateNormPoint,
  type CoverSheetState,
  type DocumentViewerPrefs,
  type HighlightAnnotation,
  type InkStrokeAnnotation,
  type MaskTapeBox,
  type NormalizedPoint,
  type NormalizedRect,
  type PageAnnotationsPayload,
  type PdfInteractionBehavior,
  type PdfLinkHitbox,
  type PenPresetItem,
  type ReadingAppearance,
  type ShapeBoxAnnotation,
  type StrokeInputSource,
  type StudioTool,
  type TextNoteAnnotation,
} from '../../types/studyDocs';
import { useTheme } from '../../theme/ThemeProvider';

export type ShapeVariant = 'RECT' | 'CIRCLE' | 'ARROW' | 'UNDERLINE';
export type HighlightVariant = 'BOX' | 'FREEHAND';

interface PdfStudioAnnotationCanvasProps {
  baseCanvas: HTMLCanvasElement | null;
  pageWidthPx: number;
  pageHeightPx: number;
  zoomScale: number;
  baseWidthPx?: number;
  rotationDeg?: number;
  readingAppearance?: ReadingAppearance;
  brightness?: number;
  contrast?: number;
  linkHitboxes?: PdfLinkHitbox[];
  onTriggerLink?: (link: PdfLinkHitbox) => void;
  onDoubleTapZoom?: (clientX: number, clientY: number) => void;
  onStageSingleTap?: () => void;
  activeTool: StudioTool;
  shapeVariant: ShapeVariant;
  highlightVariant: HighlightVariant;
  activeColorHex: string;
  strokeWidthNorm: number;
  activePenPreset?: PenPresetItem;
  payload: PageAnnotationsPayload;
  masks: MaskTapeBox[];
  viewerPrefs: DocumentViewerPrefs;
  interactionBehavior?: PdfInteractionBehavior;
  onMutatePage: (
    nextPayload: PageAnnotationsPayload,
    nextMasks: MaskTapeBox[]
  ) => void;
  onToggleMaskReveal: (maskId: string) => void;
  onUpdateCoverSheet: (nextCoverSheet: CoverSheetState) => void;
  onOcrRegionSelected?: (rect: NormalizedRect, previewDataUrl?: string) => void;
}

function clamp01(v: number): number {
  return Math.max(0, Math.min(1, v));
}

function rectFromPoints(a: NormalizedPoint, b: NormalizedPoint): NormalizedRect {
  const x1 = clamp01(Math.min(a.x, b.x));
  const y1 = clamp01(Math.min(a.y, b.y));
  const x2 = clamp01(Math.max(a.x, b.x));
  const y2 = clamp01(Math.max(a.y, b.y));
  return {
    x: x1,
    y: y1,
    width: Math.max(0.002, x2 - x1),
    height: Math.max(0.002, y2 - y1),
  };
}

function rotateNormRect(rect: NormalizedRect, rotDeg: number): NormalizedRect {
  if (normalizeRotationDegrees(rotDeg) === 0) return rect;
  const p1 = rotateNormPoint({ x: rect.x, y: rect.y }, rotDeg);
  const p2 = rotateNormPoint({ x: rect.x + rect.width, y: rect.y + rect.height }, rotDeg);
  const x1 = Math.min(p1.x, p2.x);
  const y1 = Math.min(p1.y, p2.y);
  const x2 = Math.max(p1.x, p2.x);
  const y2 = Math.max(p1.y, p2.y);
  return {
    x: x1,
    y: y1,
    width: Math.max(0.002, x2 - x1),
    height: Math.max(0.002, y2 - y1),
  };
}

function makeUid(prefix: string): string {
  return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
}

function pointNearRect(pt: NormalizedPoint, r: NormalizedRect, pad = 0.02): boolean {
  return (
    pt.x >= r.x - pad &&
    pt.x <= r.x + r.width + pad &&
    pt.y >= r.y - pad &&
    pt.y <= r.y + r.height + pad
  );
}

function pointNearSegment(
  p: NormalizedPoint,
  a: NormalizedPoint,
  b: NormalizedPoint,
  tol = 0.025
): boolean {
  const dx = b.x - a.x;
  const dy = b.y - a.y;
  const lenSq = dx * dx + dy * dy;
  if (lenSq <= 1e-9) {
    return Math.hypot(p.x - a.x, p.y - a.y) <= tol;
  }
  const t = Math.max(0, Math.min(1, ((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq));
  const projX = a.x + t * dx;
  const projY = a.y + t * dy;
  return Math.hypot(p.x - projX, p.y - projY) <= tol;
}

function pointNearPolyline(
  pt: NormalizedPoint,
  points: NormalizedPoint[],
  tol = 0.028
): boolean {
  if (points.length === 0) return false;
  if (points.length === 1) {
    return Math.hypot(pt.x - points[0].x, pt.y - points[0].y) <= tol;
  }
  for (let i = 1; i < points.length; i++) {
    if (pointNearSegment(pt, points[i - 1], points[i], tol)) return true;
  }
  return false;
}

export const PdfStudioAnnotationCanvas: React.FC<PdfStudioAnnotationCanvasProps> = ({
  baseCanvas,
  pageWidthPx,
  pageHeightPx,
  zoomScale,
  baseWidthPx = 760,
  rotationDeg = 0,
  readingAppearance = 'LIGHT',
  brightness = 1.0,
  contrast = 1.0,
  linkHitboxes = [],
  onTriggerLink,
  onDoubleTapZoom,
  onStageSingleTap,
  activeTool,
  shapeVariant,
  highlightVariant,
  activeColorHex,
  strokeWidthNorm,
  activePenPreset,
  payload,
  masks,
  viewerPrefs,
  interactionBehavior,
  onMutatePage,
  onToggleMaskReveal,
  onUpdateCoverSheet,
  onOcrRegionSelected,
}) => {
  const { colors, tokens } = useTheme();
  const displayCanvasRef = useRef<HTMLCanvasElement | null>(null);
  const stageRef = useRef<HTMLDivElement | null>(null);
  const lastTapTimeRef = useRef<number>(0);
  const singleTapTimerRef = useRef<number | null>(null);
  const tapCandidateRef = useRef<{ x: number; y: number } | null>(null);
  const livePressuresRef = useRef<number[]>([]);
  const liveTimestampsRef = useRef<number[]>([]);
  const strokeInputSourceRef = useRef<StrokeInputSource>('UNKNOWN');

  const [dragStart, setDragStart] = useState<NormalizedPoint | null>(null);
  const [dragCurrent, setDragCurrent] = useState<NormalizedPoint | null>(null);
  const [livePoints, setLivePoints] = useState<NormalizedPoint[]>([]);
  const [draggingCoverSheet, setDraggingCoverSheet] = useState(false);

  const [pendingNotePos, setPendingNotePos] = useState<NormalizedPoint | null>(null);
  const [editingNoteId, setEditingNoteId] = useState<string | null>(null);
  const [noteDraftText, setNoteDraftText] = useState<string>('');

  const resolvedBehavior =
    interactionBehavior ??
    resolveWebPdfInteractionBehavior('READING_ANNOTATION', viewerPrefs, activeTool);
  const vis = resolvedBehavior.effectiveVisibility;
  const effectiveTool = resolvedBehavior.effectiveCanvasTool;
  const annotationsEditable = resolvedBehavior.annotationsEditable;
  const normRot = normalizeRotationDegrees(rotationDeg);
  const swapsAxes = normRot === 90 || normRot === 270;

  // Blit offscreen cached page bitmap into display canvas cleanly, honoring per-page non-destructive rotation
  useEffect(() => {
    const target = displayCanvasRef.current;
    if (!target || !baseCanvas || baseCanvas.width <= 0 || baseCanvas.height <= 0) return;
    target.width = swapsAxes ? baseCanvas.height : baseCanvas.width;
    target.height = swapsAxes ? baseCanvas.width : baseCanvas.height;
    const ctx = target.getContext('2d');
    if (!ctx) return;
    ctx.clearRect(0, 0, target.width, target.height);
    if (normRot === 0) {
      ctx.drawImage(baseCanvas, 0, 0);
    } else {
      ctx.save();
      ctx.translate(target.width / 2, target.height / 2);
      ctx.rotate((normRot * Math.PI) / 180);
      ctx.drawImage(baseCanvas, -baseCanvas.width / 2, -baseCanvas.height / 2);
      ctx.restore();
    }
  }, [baseCanvas, pageWidthPx, pageHeightPx, normRot, swapsAxes]);

  useEffect(() => {
    return () => {
      if (singleTapTimerRef.current !== null) {
        window.clearTimeout(singleTapTimerRef.current);
      }
    };
  }, []);

  const cssWidth = Math.max(220, Math.round(baseWidthPx * zoomScale));
  const rawAspect = pageHeightPx > 0 && pageWidthPx > 0 ? pageHeightPx / pageWidthPx : 1.414;
  const displayAspect = swapsAxes ? 1 / Math.max(0.2, rawAspect) : rawAspect;
  const cssHeight = Math.round(cssWidth * displayAspect);

  const getScreenNormalizedPoint = (clientX: number, clientY: number): NormalizedPoint => {
    const el = stageRef.current;
    if (!el) return { x: 0.5, y: 0.5 };
    const rect = el.getBoundingClientRect();
    return {
      x: clamp01((clientX - rect.left) / Math.max(1, rect.width)),
      y: clamp01((clientY - rect.top) / Math.max(1, rect.height)),
    };
  };

  // Canonical unrotated [0..1] page coordinate
  const getNormalizedPoint = (clientX: number, clientY: number): NormalizedPoint => {
    return unrotateNormPoint(getScreenNormalizedPoint(clientX, clientY), normRot);
  };

  const eraseAtPoint = (pt: NormalizedPoint) => {
    if (!annotationsEditable) return;
    // Priority top-to-bottom: masks -> textNotes -> shapes -> ink -> highlights
    const maskIdx = masks.findIndex((m) => pointNearRect(pt, m.rect, 0.015));
    if (maskIdx >= 0) {
      const nextMasks = masks.filter((_, idx) => idx !== maskIdx);
      onMutatePage(payload, nextMasks);
      return;
    }

    const noteIdx = payload.textNotes.findIndex(
      (n) => Math.hypot(pt.x - n.position.x, pt.y - n.position.y) <= 0.045
    );
    if (noteIdx >= 0) {
      onMutatePage(
        {
          ...payload,
          textNotes: payload.textNotes.filter((_, idx) => idx !== noteIdx),
        },
        masks
      );
      return;
    }

    const shapeIdx = payload.shapes.findIndex((sh) => {
      if (sh.shape === 'ARROW' || sh.shape === 'UNDERLINE') {
        const s = sh.start || { x: sh.rect.x, y: sh.rect.y };
        const e =
          sh.shape === 'UNDERLINE'
            ? { x: sh.rect.x + sh.rect.width, y: sh.end?.y ?? sh.rect.y + sh.rect.height }
            : sh.end || { x: sh.rect.x + sh.rect.width, y: sh.rect.y + sh.rect.height };
        return pointNearSegment(pt, s, e, 0.025);
      }
      return pointNearRect(pt, sh.rect, 0.018);
    });
    if (shapeIdx >= 0) {
      onMutatePage(
        {
          ...payload,
          shapes: payload.shapes.filter((_, idx) => idx !== shapeIdx),
        },
        masks
      );
      return;
    }

    const inkIdx = payload.inkStrokes.findIndex((st) => pointNearPolyline(pt, st.points, 0.025));
    if (inkIdx >= 0) {
      onMutatePage(
        {
          ...payload,
          inkStrokes: payload.inkStrokes.filter((_, idx) => idx !== inkIdx),
        },
        masks
      );
      return;
    }

    const hlIdx = payload.highlights.findIndex((hl) => {
      if (hl.kind === 'BOX' && hl.rect) return pointNearRect(pt, hl.rect, 0.015);
      if (hl.points) return pointNearPolyline(pt, hl.points, 0.03);
      return false;
    });
    if (hlIdx >= 0) {
      onMutatePage(
        {
          ...payload,
          highlights: payload.highlights.filter((_, idx) => idx !== hlIdx),
        },
        masks
      );
      return;
    }

    const markups = payload.textMarkups ?? [];
    const tmIdx = markups.findIndex((tm) => {
      if (tm.rect && pointNearRect(pt, tm.rect, 0.015)) return true;
      return tm.quads.some((q) => {
        const minX = Math.min(q.p1.x, q.p2.x, q.p3.x, q.p4.x);
        const minY = Math.min(q.p1.y, q.p2.y, q.p3.y, q.p4.y);
        const maxX = Math.max(q.p1.x, q.p2.x, q.p3.x, q.p4.x);
        const maxY = Math.max(q.p1.y, q.p2.y, q.p3.y, q.p4.y);
        return pointNearRect(
          pt,
          { x: minX, y: minY, width: Math.max(0.002, maxX - minX), height: Math.max(0.002, maxY - minY) },
          0.015
        );
      });
    });
    if (tmIdx >= 0) {
      onMutatePage(
        {
          ...payload,
          textMarkups: markups.filter((_, idx) => idx !== tmIdx),
        },
        masks
      );
    }
  };

  const handleStagePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    if (effectiveTool === 'PAN_ZOOM') {
      const now = Date.now();
      if (e.button === 0 && now - lastTapTimeRef.current < 280) {
        lastTapTimeRef.current = 0;
        tapCandidateRef.current = null;
        if (singleTapTimerRef.current !== null) {
          window.clearTimeout(singleTapTimerRef.current);
          singleTapTimerRef.current = null;
        }
        onDoubleTapZoom?.(e.clientX, e.clientY);
      } else if (e.button === 0) {
        lastTapTimeRef.current = now;
        tapCandidateRef.current = { x: e.clientX, y: e.clientY };
      }
      return;
    }
    if (!annotationsEditable) return;
    tapCandidateRef.current = null;
    if (e.button === 2) return;
    const pt = getNormalizedPoint(e.clientX, e.clientY);

    if (effectiveTool === 'ERASER') {
      e.currentTarget.setPointerCapture(e.pointerId);
      setDragStart(pt);
      eraseAtPoint(pt);
      return;
    }

    if (effectiveTool === 'TEXT_NOTE') {
      setEditingNoteId(null);
      setPendingNotePos(pt);
      setNoteDraftText('');
      return;
    }

    e.currentTarget.setPointerCapture(e.pointerId);
    setDragStart(pt);
    setDragCurrent(pt);
    if (effectiveTool === 'INK' || (effectiveTool === 'HIGHLIGHT' && highlightVariant === 'FREEHAND')) {
      setLivePoints([pt]);
      const pSample = Number.isFinite(e.pressure) && e.pressure > 0 ? Math.min(1, Math.max(0, e.pressure)) : 0.5;
      livePressuresRef.current = [pSample];
      liveTimestampsRef.current = [Math.max(0, Math.round(e.timeStamp || Date.now()))];
      strokeInputSourceRef.current =
        e.pointerType === 'pen'
          ? 'STYLUS'
          : e.pointerType === 'touch'
          ? 'TOUCH'
          : e.pointerType === 'mouse'
          ? 'MOUSE'
          : 'UNKNOWN';
    } else {
      setLivePoints([]);
      livePressuresRef.current = [];
      liveTimestampsRef.current = [];
    }
  };

  const handleStagePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!dragStart || !annotationsEditable) return;
    const pt = getNormalizedPoint(e.clientX, e.clientY);
    setDragCurrent(pt);

    if (effectiveTool === 'ERASER') {
      eraseAtPoint(pt);
      return;
    }

    if (effectiveTool === 'INK' || (effectiveTool === 'HIGHLIGHT' && highlightVariant === 'FREEHAND')) {
      setLivePoints((prev) => {
        const last = prev[prev.length - 1];
        if (!last || Math.hypot(pt.x - last.x, pt.y - last.y) >= 0.004) {
          const pSample = Number.isFinite(e.pressure) && e.pressure > 0 ? Math.min(1, Math.max(0, e.pressure)) : 0.5;
          livePressuresRef.current.push(pSample);
          const prevTs = liveTimestampsRef.current[liveTimestampsRef.current.length - 1] ?? 0;
          liveTimestampsRef.current.push(Math.max(prevTs, Math.round(e.timeStamp || Date.now())));
          return [...prev, pt];
        }
        return prev;
      });
    }
  };

  const finishStroke = (e?: React.PointerEvent<HTMLDivElement>) => {
    if (effectiveTool === 'PAN_ZOOM') {
      const candidate = tapCandidateRef.current;
      tapCandidateRef.current = null;
      if (
        candidate &&
        e &&
        e.button === 0 &&
        onStageSingleTap &&
        Math.hypot(e.clientX - candidate.x, e.clientY - candidate.y) <= 6
      ) {
        if (singleTapTimerRef.current !== null) {
          window.clearTimeout(singleTapTimerRef.current);
        }
        singleTapTimerRef.current = window.setTimeout(() => {
          singleTapTimerRef.current = null;
          onStageSingleTap();
        }, 280);
      }
      return;
    }
    if (!dragStart) return;
    if (!annotationsEditable) {
      setDragStart(null);
      setDragCurrent(null);
      setLivePoints([]);
      livePressuresRef.current = [];
      liveTimestampsRef.current = [];
      return;
    }
    const endPt = dragCurrent || dragStart;

    if (effectiveTool === 'INK') {
      const pts = livePoints.length > 0 ? livePoints : [dragStart, endPt];
      const pressures =
        livePressuresRef.current.length === pts.length
          ? [...livePressuresRef.current]
          : pts.map(() => 0.5);
      const timestampsMs =
        liveTimestampsRef.current.length === pts.length
          ? [...liveTimestampsRef.current]
          : undefined;
      const hasVariedPressure = pressures.some((p) => Math.abs(p - 0.5) > 0.02);
      const nextStroke: InkStrokeAnnotation = {
        id: makeUid('ink'),
        colorHex: activeColorHex,
        strokeWidthNorm,
        points: pts,
        createdAt: Date.now(),
        penFamily: activePenPreset ? mapPenFamilyToInkPenFamily(activePenPreset.family) : 'BALLPOINT',
        opacity: activePenPreset ? Math.min(1, Math.max(0.05, activePenPreset.opacity)) : 1.0,
        lineStyle: 'SOLID',
        inputSource: strokeInputSourceRef.current,
        pressureSensitivityEnabled: activePenPreset?.family === 'FOUNTAIN' || hasVariedPressure,
        straightLineEnabled: activePenPreset?.straightLineEnabled ?? false,
        pressures,
        ...(timestampsMs ? { timestampsMs } : {}),
      };
      onMutatePage({ ...payload, inkStrokes: [...payload.inkStrokes, nextStroke] }, masks);
    } else if (effectiveTool === 'HIGHLIGHT') {
      if (highlightVariant === 'FREEHAND') {
        const pts = livePoints.length > 0 ? livePoints : [dragStart, endPt];
        const nextHl: HighlightAnnotation = {
          id: makeUid('hl'),
          kind: 'FREEHAND',
          colorHex: activeColorHex,
          opacity: 0.34,
          points: pts,
          strokeWidthNorm: Math.max(0.022, strokeWidthNorm * 4.5),
          createdAt: Date.now(),
        };
        onMutatePage({ ...payload, highlights: [...payload.highlights, nextHl] }, masks);
      } else {
        const r = rectFromPoints(dragStart, endPt);
        if (r.width >= 0.01 || r.height >= 0.01) {
          const nextHl: HighlightAnnotation = {
            id: makeUid('hl'),
            kind: 'BOX',
            colorHex: activeColorHex,
            opacity: 0.34,
            rect: r,
            createdAt: Date.now(),
          };
          onMutatePage({ ...payload, highlights: [...payload.highlights, nextHl] }, masks);
        }
      }
    } else if (effectiveTool === 'SHAPE_BOX') {
      const dist = Math.hypot(endPt.x - dragStart.x, endPt.y - dragStart.y);
      if (dist >= 0.012) {
        const r = rectFromPoints(dragStart, endPt);
        const nextShape: ShapeBoxAnnotation = {
          id: makeUid('sh'),
          shape: shapeVariant,
          rect: r,
          start: dragStart,
          end: shapeVariant === 'UNDERLINE' ? { x: endPt.x, y: dragStart.y } : endPt,
          colorHex: activeColorHex,
          strokeWidthNorm,
          createdAt: Date.now(),
        };
        onMutatePage({ ...payload, shapes: [...payload.shapes, nextShape] }, masks);
      }
    } else if (effectiveTool === 'MASK_TAPE') {
      const r = rectFromPoints(dragStart, endPt);
      if (r.width >= 0.02 && r.height >= 0.015) {
        const nextMask: MaskTapeBox = {
          id: makeUid('mask'),
          rect: r,
          label: `Mask #${masks.length + 1}`,
          colorHex: '#0F172A',
          isRevealed: false,
          createdAt: Date.now(),
        };
        onMutatePage(payload, [...masks, nextMask]);
      }
    } else if (effectiveTool === 'OCR_CROP') {
      const r = rectFromPoints(dragStart, endPt);
      if (r.width >= 0.025 && r.height >= 0.018) {
        const screenR = rotateNormRect(r, normRot);
        let previewDataUrl: string | undefined;
        const src = displayCanvasRef.current;
        if (src && src.width > 0 && src.height > 0) {
          const sx = Math.max(0, Math.floor(screenR.x * src.width));
          const sy = Math.max(0, Math.floor(screenR.y * src.height));
          const sw = Math.max(1, Math.min(src.width - sx, Math.round(screenR.width * src.width)));
          const sh = Math.max(1, Math.min(src.height - sy, Math.round(screenR.height * src.height)));
          const tempCanvas = document.createElement('canvas');
          tempCanvas.width = sw;
          tempCanvas.height = sh;
          try {
            const tctx = tempCanvas.getContext('2d');
            if (tctx) {
              tctx.drawImage(src, sx, sy, sw, sh, 0, 0, sw, sh);
              previewDataUrl = tempCanvas.toDataURL('image/png');
            }
          } finally {
            tempCanvas.width = 0;
            tempCanvas.height = 0;
          }
        }
        onOcrRegionSelected?.(r, previewDataUrl);
      }
    }

    setDragStart(null);
    setDragCurrent(null);
    setLivePoints([]);
  };

  const handleSaveTextNote = () => {
    if (!annotationsEditable) {
      setPendingNotePos(null);
      setEditingNoteId(null);
      return;
    }
    const trimmed = noteDraftText.trim();
    if (editingNoteId) {
      if (!trimmed) {
        onMutatePage(
          {
            ...payload,
            textNotes: payload.textNotes.filter((n) => n.id !== editingNoteId),
          },
          masks
        );
      } else {
        onMutatePage(
          {
            ...payload,
            textNotes: payload.textNotes.map((n) =>
              n.id === editingNoteId ? { ...n, text: trimmed } : n
            ),
          },
          masks
        );
      }
      setEditingNoteId(null);
      setNoteDraftText('');
      return;
    }

    if (pendingNotePos && trimmed) {
      const newNote: TextNoteAnnotation = {
        id: makeUid('note'),
        position: pendingNotePos,
        text: trimmed,
        colorHex: '#FEF08A',
        createdAt: Date.now(),
      };
      onMutatePage({ ...payload, textNotes: [...payload.textNotes, newNote] }, masks);
    }
    setPendingNotePos(null);
    setNoteDraftText('');
  };

  // Answer-Key Cover Sheet drag handlers (screen-relative)
  const handleCoverDragStart = (e: React.PointerEvent<HTMLDivElement>) => {
    e.stopPropagation();
    e.currentTarget.setPointerCapture(e.pointerId);
    setDraggingCoverSheet(true);
  };

  const handleCoverDragMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!draggingCoverSheet) return;
    e.stopPropagation();
    const pt = getScreenNormalizedPoint(e.clientX, e.clientY);
    const rawFrac = viewerPrefs.coverSheet.orientation === 'VERTICAL' ? pt.x : pt.y;
    const clampedFrac = Math.max(0.1, Math.min(0.9, rawFrac));
    onUpdateCoverSheet({
      ...viewerPrefs.coverSheet,
      fraction: clampedFrac,
    });
  };

  const handleCoverDragEnd = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!draggingCoverSheet) return;
    e.stopPropagation();
    setDraggingCoverSheet(false);
  };

  const svgViewW = 1000;
  const svgViewH = Math.max(400, Math.round(1000 * displayAspect));
  const toScreenPt = (p: NormalizedPoint) => rotateNormPoint(p, normRot);
  const toSvgPoints = (pts: NormalizedPoint[]) =>
    pts
      .map((p) => {
        const sp = toScreenPt(p);
        return `${(sp.x * svgViewW).toFixed(1)},${(sp.y * svgViewH).toFixed(1)}`;
      })
      .join(' ');

  const cover = viewerPrefs.coverSheet;
  const palette = getAppearanceSurfacePalette(readingAppearance);
  const canvasFilterCss = getAppearanceFilterCss(readingAppearance, brightness, contrast);

  return (
    <div className="inline-block relative select-none">
      <div
        ref={stageRef}
        data-testid="pdf-studio-page-stage"
        onPointerDown={handleStagePointerDown}
        onPointerMove={handleStagePointerMove}
        onPointerUp={(e) => finishStroke(e)}
        onPointerCancel={() => {
          tapCandidateRef.current = null;
          finishStroke();
        }}
        className="relative shadow-lg border overflow-hidden"
        style={{
          width: `${cssWidth}px`,
          height: `${cssHeight}px`,
          backgroundColor: palette.paperBgHex,
          borderColor: colors.border,
          touchAction: effectiveTool === 'PAN_ZOOM' ? 'pan-x pan-y pinch-zoom' : 'none',
          cursor:
            effectiveTool === 'PAN_ZOOM'
              ? 'grab'
              : effectiveTool === 'ERASER'
              ? 'cell'
              : effectiveTool === 'TEXT_NOTE'
              ? 'text'
              : 'crosshair',
        }}
      >
        <canvas
          ref={displayCanvasRef}
          className="w-full h-full block pointer-events-none"
          style={{
            filter: canvasFilterCss,
          }}
        />

        {/* Vector Annotation Layer (rotated cleanly into screen coords) */}
        <svg
          viewBox={`0 0 ${svgViewW} ${svgViewH}`}
          preserveAspectRatio="none"
          className="absolute inset-0 w-full h-full pointer-events-none"
        >
          {/* 1. Highlights */}
          {vis.highlights &&
            payload.highlights.map((hl) => {
              if (hl.kind === 'BOX' && hl.rect) {
                const rr = rotateNormRect(hl.rect, normRot);
                return (
                  <rect
                    key={hl.id}
                    x={rr.x * svgViewW}
                    y={rr.y * svgViewH}
                    width={rr.width * svgViewW}
                    height={rr.height * svgViewH}
                    fill={hl.colorHex || '#FACC15'}
                    fillOpacity={hl.opacity || 0.34}
                    rx={4}
                  />
                );
              }
              if (hl.points && hl.points.length > 0) {
                return (
                  <polyline
                    key={hl.id}
                    points={toSvgPoints(hl.points)}
                    fill="none"
                    stroke={hl.colorHex || '#FACC15'}
                    strokeOpacity={hl.opacity || 0.34}
                    strokeWidth={Math.max(10, (hl.strokeWidthNorm || 0.025) * svgViewW)}
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  />
                );
              }
              return null;
            })}

          {/* 1b. Text Markups (Highlight, Underline, Strikethrough, Squiggly) */}
          {vis.highlights &&
            (payload.textMarkups ?? []).map((tm) => {
              const color = tm.colorHex || '#FACC15';
              const op = Math.min(1, Math.max(0.1, tm.opacity ?? 0.34));
              const lw = Math.max(2.5, (tm.strokeWidthNorm || 0.004) * svgViewW);
              const quadRects: NormalizedRect[] =
                tm.quads && tm.quads.length > 0
                  ? tm.quads.map((q) => {
                      const pMin = toScreenPt({
                        x: Math.min(q.p1.x, q.p2.x, q.p3.x, q.p4.x),
                        y: Math.min(q.p1.y, q.p2.y, q.p3.y, q.p4.y),
                      });
                      const pMax = toScreenPt({
                        x: Math.max(q.p1.x, q.p2.x, q.p3.x, q.p4.x),
                        y: Math.max(q.p1.y, q.p2.y, q.p3.y, q.p4.y),
                      });
                      return rectFromPoints(pMin, pMax);
                    })
                  : tm.rect
                  ? [rotateNormRect(tm.rect, normRot)]
                  : [];
              return (
                <g key={tm.id} opacity={op}>
                  {quadRects.map((rr, idx) => {
                    const x1 = rr.x * svgViewW;
                    const y1 = rr.y * svgViewH;
                    const x2 = (rr.x + rr.width) * svgViewW;
                    const y2 = (rr.y + rr.height) * svgViewH;
                    if (tm.kind === 'HIGHLIGHT') {
                      return (
                        <rect
                          key={`${tm.id}_q${idx}`}
                          x={x1}
                          y={y1}
                          width={x2 - x1}
                          height={y2 - y1}
                          fill={color}
                          rx={2}
                        />
                      );
                    }
                    if (tm.kind === 'UNDERLINE') {
                      return (
                        <line
                          key={`${tm.id}_q${idx}`}
                          x1={x1}
                          y1={y2}
                          x2={x2}
                          y2={y2}
                          stroke={color}
                          strokeWidth={lw}
                          strokeLinecap="round"
                        />
                      );
                    }
                    if (tm.kind === 'STRIKETHROUGH') {
                      const midY = (y1 + y2) * 0.5;
                      return (
                        <line
                          key={`${tm.id}_q${idx}`}
                          x1={x1}
                          y1={midY}
                          x2={x2}
                          y2={midY}
                          stroke={color}
                          strokeWidth={lw}
                          strokeLinecap="round"
                        />
                      );
                    }
                    // SQUIGGLY
                    const step = Math.max(8, lw * 2.4);
                    const amp = Math.max(2, lw * 0.7);
                    const pts: string[] = [`${x1.toFixed(1)},${y2.toFixed(1)}`];
                    let cx = x1;
                    let up = true;
                    while (cx < x2) {
                      const nx = Math.min(x2, cx + step);
                      const mx = (cx + nx) * 0.5;
                      pts.push(`${mx.toFixed(1)},${(up ? y2 - amp : y2 + amp).toFixed(1)}`);
                      pts.push(`${nx.toFixed(1)},${y2.toFixed(1)}`);
                      cx = nx;
                      up = !up;
                    }
                    return (
                      <polyline
                        key={`${tm.id}_q${idx}`}
                        points={pts.join(' ')}
                        fill="none"
                        stroke={color}
                        strokeWidth={Math.max(1.8, lw * 0.85)}
                        strokeLinecap="round"
                        strokeLinejoin="round"
                      />
                    );
                  })}
                </g>
              );
            })}

          {/* 2. Ink Strokes */}
          {vis.ink &&
            payload.inkStrokes.map((st) => {
              if (st.points.length === 0) return null;
              const baseSw = Math.max(1.8, (st.strokeWidthNorm || 0.004) * svgViewW);
              const opacity = Math.min(1, Math.max(0.05, st.opacity ?? 1.0));
              const dashArray =
                st.lineStyle === 'DASHED'
                  ? `${(baseSw * 3.5).toFixed(1)} ${(baseSw * 2.2).toFixed(1)}`
                  : st.lineStyle === 'DOTTED'
                  ? `${baseSw.toFixed(1)} ${(baseSw * 2).toFixed(1)}`
                  : undefined;
              if (
                st.pressureSensitivityEnabled &&
                st.pressures &&
                st.pressures.length === st.points.length &&
                !dashArray &&
                st.points.length > 1
              ) {
                return (
                  <g key={st.id} opacity={opacity}>
                    {st.points.slice(1).map((pt, idx) => {
                      const a = toScreenPt(st.points[idx]);
                      const b = toScreenPt(pt);
                      const avgP = Math.min(1, Math.max(0, (st.pressures![idx] + st.pressures![idx + 1]) * 0.5));
                      const segSw = Math.max(1.5, baseSw * (0.55 + avgP * 0.9));
                      return (
                        <line
                          key={`${st.id}_seg${idx}`}
                          x1={a.x * svgViewW}
                          y1={a.y * svgViewH}
                          x2={b.x * svgViewW}
                          y2={b.y * svgViewH}
                          stroke={st.colorHex || '#0F766E'}
                          strokeWidth={segSw}
                          strokeLinecap="round"
                        />
                      );
                    })}
                  </g>
                );
              }
              return (
                <polyline
                  key={st.id}
                  points={toSvgPoints(st.points)}
                  fill="none"
                  stroke={st.colorHex || '#0F766E'}
                  strokeOpacity={opacity}
                  strokeWidth={baseSw}
                  strokeDasharray={dashArray}
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              );
            })}

          {/* 3. Geometric Shapes */}
          {vis.shapes &&
            payload.shapes.map((sh) => {
              const color = sh.colorHex || '#0284C7';
              const sw = Math.max(2, (sh.strokeWidthNorm || 0.004) * svgViewW);
              const rr = rotateNormRect(sh.rect, normRot);
              if (sh.shape === 'RECT') {
                return (
                  <rect
                    key={sh.id}
                    x={rr.x * svgViewW}
                    y={rr.y * svgViewH}
                    width={rr.width * svgViewW}
                    height={rr.height * svgViewH}
                    fill="none"
                    stroke={color}
                    strokeWidth={sw}
                    rx={3}
                  />
                );
              }
              if (sh.shape === 'CIRCLE') {
                return (
                  <ellipse
                    key={sh.id}
                    cx={(rr.x + rr.width / 2) * svgViewW}
                    cy={(rr.y + rr.height / 2) * svgViewH}
                    rx={Math.max(2, (rr.width / 2) * svgViewW)}
                    ry={Math.max(2, (rr.height / 2) * svgViewH)}
                    fill="none"
                    stroke={color}
                    strokeWidth={sw}
                  />
                );
              }
              if (sh.shape === 'ARROW') {
                const sPt = toScreenPt(sh.start || { x: sh.rect.x, y: sh.rect.y });
                const ePt = toScreenPt(
                  sh.end || { x: sh.rect.x + sh.rect.width, y: sh.rect.y + sh.rect.height }
                );
                const x1 = sPt.x * svgViewW;
                const y1 = sPt.y * svgViewH;
                const x2 = ePt.x * svgViewW;
                const y2 = ePt.y * svgViewH;
                const angle = Math.atan2(y2 - y1, x2 - x1);
                const headLen = Math.max(12, sw * 4);
                const p1x = x2 - headLen * Math.cos(angle - Math.PI / 6);
                const p1y = y2 - headLen * Math.sin(angle - Math.PI / 6);
                const p2x = x2 - headLen * Math.cos(angle + Math.PI / 6);
                const p2y = y2 - headLen * Math.sin(angle + Math.PI / 6);
                return (
                  <g key={sh.id}>
                    <line
                      x1={x1}
                      y1={y1}
                      x2={x2}
                      y2={y2}
                      stroke={color}
                      strokeWidth={sw}
                      strokeLinecap="round"
                    />
                    <polygon points={`${x2},${y2} ${p1x},${p1y} ${p2x},${p2y}`} fill={color} />
                  </g>
                );
              }
              // UNDERLINE
              const sPt = toScreenPt(sh.start || { x: sh.rect.x, y: sh.rect.y });
              const ePt = toScreenPt({
                x: sh.end?.x ?? sh.rect.x + sh.rect.width,
                y: sh.end?.y ?? sh.rect.y + sh.rect.height,
              });
              return (
                <line
                  key={sh.id}
                  x1={sPt.x * svgViewW}
                  y1={sPt.y * svgViewH}
                  x2={ePt.x * svgViewW}
                  y2={ePt.y * svgViewH}
                  stroke={color}
                  strokeWidth={Math.max(2.5, sw * 1.2)}
                  strokeLinecap="round"
                />
              );
            })}

          {/* Live Drag Preview */}
          {annotationsEditable && dragStart && dragCurrent && (
            <>
              {(effectiveTool === 'INK' ||
                (effectiveTool === 'HIGHLIGHT' && highlightVariant === 'FREEHAND')) &&
                livePoints.length > 0 && (
                  <polyline
                    points={toSvgPoints(livePoints)}
                    fill="none"
                    stroke={activeColorHex}
                    strokeOpacity={effectiveTool === 'HIGHLIGHT' ? 0.38 : 0.95}
                    strokeWidth={
                      effectiveTool === 'HIGHLIGHT'
                        ? Math.max(10, strokeWidthNorm * 4.5 * svgViewW)
                        : Math.max(1.8, strokeWidthNorm * svgViewW)
                    }
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  />
                )}
              {effectiveTool === 'HIGHLIGHT' && highlightVariant === 'BOX' && (() => {
                const r = rotateNormRect(rectFromPoints(dragStart, dragCurrent), normRot);
                return (
                  <rect
                    x={r.x * svgViewW}
                    y={r.y * svgViewH}
                    width={r.width * svgViewW}
                    height={r.height * svgViewH}
                    fill={activeColorHex}
                    fillOpacity={0.34}
                  />
                );
              })()}
              {effectiveTool === 'MASK_TAPE' && (() => {
                const r = rotateNormRect(rectFromPoints(dragStart, dragCurrent), normRot);
                return (
                  <rect
                    x={r.x * svgViewW}
                    y={r.y * svgViewH}
                    width={r.width * svgViewW}
                    height={r.height * svgViewH}
                    fill="#0F172A"
                    fillOpacity={0.78}
                    stroke="#38BDF8"
                    strokeWidth={2}
                    strokeDasharray="6 4"
                  />
                );
              })()}
              {effectiveTool === 'OCR_CROP' && (() => {
                const r = rotateNormRect(rectFromPoints(dragStart, dragCurrent), normRot);
                return (
                  <rect
                    x={r.x * svgViewW}
                    y={r.y * svgViewH}
                    width={r.width * svgViewW}
                    height={r.height * svgViewH}
                    fill={colors.teal}
                    fillOpacity={0.14}
                    stroke={colors.teal}
                    strokeWidth={2.5}
                    strokeDasharray="8 4"
                    rx={4}
                  />
                );
              })()}
              {effectiveTool === 'SHAPE_BOX' && (() => {
                const r = rotateNormRect(rectFromPoints(dragStart, dragCurrent), normRot);
                const sw = Math.max(2, strokeWidthNorm * svgViewW);
                if (shapeVariant === 'RECT') {
                  return (
                    <rect
                      x={r.x * svgViewW}
                      y={r.y * svgViewH}
                      width={r.width * svgViewW}
                      height={r.height * svgViewH}
                      fill="none"
                      stroke={activeColorHex}
                      strokeWidth={sw}
                    />
                  );
                }
                if (shapeVariant === 'CIRCLE') {
                  return (
                    <ellipse
                      cx={(r.x + r.width / 2) * svgViewW}
                      cy={(r.y + r.height / 2) * svgViewH}
                      rx={Math.max(2, (r.width / 2) * svgViewW)}
                      ry={Math.max(2, (r.height / 2) * svgViewH)}
                      fill="none"
                      stroke={activeColorHex}
                      strokeWidth={sw}
                    />
                  );
                }
                const sPt = toScreenPt(dragStart);
                const ePt = toScreenPt(
                  shapeVariant === 'UNDERLINE'
                    ? { x: dragCurrent.x, y: dragStart.y }
                    : dragCurrent
                );
                return (
                  <line
                    x1={sPt.x * svgViewW}
                    y1={sPt.y * svgViewH}
                    x2={ePt.x * svgViewW}
                    y2={ePt.y * svgViewH}
                    stroke={activeColorHex}
                    strokeWidth={shapeVariant === 'UNDERLINE' ? Math.max(2.5, sw * 1.2) : sw}
                    strokeDasharray={shapeVariant === 'ARROW' ? '6 4' : undefined}
                    strokeLinecap="round"
                  />
                );
              })()}
            </>
          )}
        </svg>

        {/* Interactive PDF Hyperlink Overlays (visible in Pan & Read mode) */}
        {effectiveTool === 'PAN_ZOOM' &&
          linkHitboxes.map((lnk, idx) => {
            const rr = rotateNormRect(lnk.rect, normRot);
            return (
              <button
                key={`${lnk.kind}-${idx}`}
                type="button"
                onPointerDown={(e) => e.stopPropagation()}
                onClick={(e) => {
                  e.stopPropagation();
                  onTriggerLink?.(lnk);
                }}
                className="absolute rounded transition hover:bg-sky-500/20 focus:outline-none focus:ring-2 focus:ring-sky-500"
                style={{
                  left: `${rr.x * 100}%`,
                  top: `${rr.y * 100}%`,
                  width: `${Math.max(1.5, rr.width * 100)}%`,
                  height: `${Math.max(1.5, rr.height * 100)}%`,
                  borderBottom: '1px dotted rgba(2, 132, 199, 0.55)',
                }}
                title={
                  lnk.kind === 'URI'
                    ? `Open link: ${lnk.uri}`
                    : `Jump to Page ${(lnk.pageNumber ?? 0) + 1}`
                }
                aria-label={lnk.label || (lnk.kind === 'URI' ? 'External PDF link' : 'Internal PDF link')}
              />
            );
          })}

        {/* 4. Interactive Text Notes Overlay */}
        {vis.textNotes &&
          payload.textNotes.map((note) => {
            const sp = toScreenPt(note.position);
            return (
              <button
                key={note.id}
                type="button"
                onPointerDown={(e) => e.stopPropagation()}
                onClick={(e) => {
                  e.stopPropagation();
                  if (!annotationsEditable) return;
                  if (effectiveTool === 'ERASER') {
                    onMutatePage(
                      {
                        ...payload,
                        textNotes: payload.textNotes.filter((n) => n.id !== note.id),
                      },
                      masks
                    );
                  } else {
                    setPendingNotePos(null);
                    setEditingNoteId(note.id);
                    setNoteDraftText(note.text);
                  }
                }}
                className="absolute px-2 py-1 text-[0.7rem] font-bold shadow border text-left max-w-[200px] truncate"
                style={{
                  left: `${Math.min(82, sp.x * 100)}%`,
                  top: `${Math.min(90, sp.y * 100)}%`,
                  backgroundColor: note.colorHex || '#FEF08A',
                  borderColor: '#92400E',
                  color: '#1E293B',
                  borderRadius: '6px',
                }}
                title={annotationsEditable ? 'Click to edit sticky note' : note.text}
              >
                {note.text}
              </button>
            );
          })}

        {/* 5. Interactive Tap-to-Reveal Study Mask Tape Overlay */}
        {vis.masks &&
          masks.map((mask) => {
            const rr = rotateNormRect(mask.rect, normRot);
            return (
              <button
                key={mask.id}
                type="button"
                onPointerDown={(e) => {
                  if (effectiveTool === 'PAN_ZOOM' || effectiveTool === 'MASK_TAPE') {
                    e.stopPropagation();
                  }
                }}
                onClick={(e) => {
                  e.stopPropagation();
                  if (!annotationsEditable) return;
                  if (effectiveTool === 'ERASER') {
                    onMutatePage(
                      payload,
                      masks.filter((m) => m.id !== mask.id)
                    );
                  } else {
                    onToggleMaskReveal(mask.id);
                  }
                }}
                className="absolute flex items-center justify-center text-[0.65rem] font-extrabold tracking-wide transition"
                style={{
                  left: `${rr.x * 100}%`,
                  top: `${rr.y * 100}%`,
                  width: `${rr.width * 100}%`,
                  height: `${rr.height * 100}%`,
                  backgroundColor: mask.isRevealed ? 'rgba(15, 23, 42, 0.08)' : mask.colorHex || '#0F172A',
                  color: mask.isRevealed ? '#0F172A' : '#F8FAFC',
                  border: mask.isRevealed ? '1.5px dashed #0284C7' : '1.5px solid #38BDF8',
                  borderRadius: '4px',
                }}
                title={mask.isRevealed ? 'Tap to hide mask tape again' : 'Tap to peek / reveal'}
                aria-label={mask.isRevealed ? `Hide ${mask.label}` : `Reveal ${mask.label}`}
              >
                <span className="px-1 truncate">
                  {mask.isRevealed ? 'Tap to hide' : mask.label || 'Tap to reveal'}
                </span>
              </button>
            );
          })}

        {/* 6. Independent Answer-Key Cover Sheet Overlay (separate from annotation layers) */}
        {cover.enabled && (
          <div
            data-testid="pdf-studio-cover-sheet"
            style={
              cover.orientation === 'VERTICAL'
                ? {
                    position: 'absolute',
                    top: 0,
                    bottom: 0,
                    right: 0,
                    left: `${cover.fraction * 100}%`,
                    backgroundColor: colors.navyBanner,
                    opacity: cover.opacity,
                    borderLeft: `3px solid ${colors.teal}`,
                  }
                : {
                    position: 'absolute',
                    left: 0,
                    right: 0,
                    bottom: 0,
                    top: `${cover.fraction * 100}%`,
                    backgroundColor: colors.navyBanner,
                    opacity: cover.opacity,
                    borderTop: `3px solid ${colors.teal}`,
                  }
            }
            onPointerDown={(e) => e.stopPropagation()}
          >
            <div
              onPointerDown={handleCoverDragStart}
              onPointerMove={handleCoverDragMove}
              onPointerUp={handleCoverDragEnd}
              onPointerCancel={handleCoverDragEnd}
              className="w-full h-full flex flex-col items-center justify-center gap-1 cursor-grab active:cursor-grabbing select-none p-2"
              style={{ color: colors.navyBannerText, touchAction: 'none' }}
              title="Drag to slide Answer-Key Cover Sheet"
            >
              {cover.orientation === 'VERTICAL' ? (
                <GripVertical className="w-5 h-5" style={{ color: colors.teal }} />
              ) : (
                <GripHorizontal className="w-5 h-5" style={{ color: colors.teal }} />
              )}
              <span className="text-[0.6875rem] font-extrabold uppercase tracking-wider text-center">
                Cover Sheet ({Math.round((1 - cover.fraction) * 100)}% covered)
              </span>
              <span className="text-[0.625rem] opacity-80 text-center">
                Drag handle to slide • Independent of annotations
              </span>
            </div>
          </div>
        )}
      </div>

      {/* Inline Text Note Editor Popover */}
      {annotationsEditable && (pendingNotePos || editingNoteId) && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.48)' }}
          onClick={() => {
            setPendingNotePos(null);
            setEditingNoteId(null);
          }}
        >
          <div
            role="dialog"
            aria-modal="true"
            className="w-full max-w-sm p-4 border space-y-3 shadow-2xl"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between">
              <h4 className="text-sm font-black" style={{ color: colors.inkBold }}>
                {editingNoteId ? 'Edit Sticky Note' : 'Add Sticky Note'}
              </h4>
              <button
                type="button"
                onClick={() => {
                  setPendingNotePos(null);
                  setEditingNoteId(null);
                }}
                className="min-w-[36px] min-h-[36px] flex items-center justify-center"
                aria-label="Close note editor"
              >
                <X className="w-4 h-4" style={{ color: colors.muted }} />
              </button>
            </div>
            <textarea
              rows={3}
              autoFocus
              value={noteDraftText}
              onChange={(e) => setNoteDraftText(e.target.value)}
              placeholder="Write annotation text..."
              className="w-full p-2.5 text-xs border"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            />
            <div className="flex justify-between gap-2">
              {editingNoteId ? (
                <button
                  type="button"
                  onClick={() => {
                    onMutatePage(
                      {
                        ...payload,
                        textNotes: payload.textNotes.filter((n) => n.id !== editingNoteId),
                      },
                      masks
                    );
                    setEditingNoteId(null);
                    setNoteDraftText('');
                  }}
                  className="min-h-[38px] px-3 py-1.5 text-xs font-bold border"
                  style={{
                    borderColor: colors.red,
                    color: colors.red,
                    backgroundColor: colors.surfaceVariant,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  Delete Note
                </button>
              ) : (
                <span />
              )}
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => {
                    setPendingNotePos(null);
                    setEditingNoteId(null);
                  }}
                  className="min-h-[38px] px-3 py-1.5 text-xs font-bold border"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  Cancel
                </button>
                <button
                  type="button"
                  onClick={handleSaveTextNote}
                  className="min-h-[38px] px-4 py-1.5 text-xs font-extrabold"
                  style={{
                    backgroundColor: colors.teal,
                    color: colors.onAccentText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  Save Note
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
