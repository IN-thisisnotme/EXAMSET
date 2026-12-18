import React, { useEffect, useRef, useState } from 'react';
import { GripHorizontal, GripVertical, X } from 'lucide-react';
import {
  createDefaultEraserSettingsConfig,
  createDefaultGlowPenSettingsConfig,
  createDefaultShapeSettingsConfig,
  getAppearanceFilterCss,
  getAppearanceSurfacePalette,
  GLOW_PEN_HOLD_FRACTION,
  mapPenFamilyToInkPenFamily,
  normalizeRotationDegrees,
  resolveGlowPenFadeMs,
  resolveWebPdfInteractionBehavior,
  rotateNormPoint,
  rotateNormRect as sharedRotateNormRect,
  unrotateNormPoint,
  type CanvasObjectAnnotation,
  type CoverSheetState,
  type DocumentViewerPrefs,
  type EraserSettingsConfig,
  type GlowPenSettingsConfig,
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
  type ShapeKind,
  type ShapeSettingsConfig,
  type StrokeInputSource,
  type StudioTool,
  type TextMarkupAnnotation,
  type TextMarkupKind,
  type TextNoteAnnotation,
} from '../../types/studyDocs';
import { useTheme } from '../../theme/ThemeProvider';
import {
  selectPositionedTextInRect,
  type PositionedPdfTextItem,
} from '../../utils/pdfRendererAdapter';
import {
  isScribbleEraseGesture,
  partialErasePolyline,
  recognizeAutoShape,
  snapEndpointAngle,
  snapToStraightLine,
} from '../../utils/pdfCanvasMath';
import {
  computeLassoSelection,
  deleteLassoSelection,
  duplicateLassoSelection,
  isLassoSelectionEmpty,
  PdfCanvasStickersAndTextBoxesOverlay,
  PdfCollapsibleYellowStickyNote,
  PdfLassoFloatingActionPill,
  recolorLassoSelection,
  translateLassoSelection,
  type PdfLassoSelectionSet,
} from './PdfStudioCanvasObjects';
import {
  computeSmartTextSnapMarkup,
  PdfStudioTextSelectionOverlay,
} from './PdfStudioTextSelectionOverlay';
import { LiddedTrashSvg } from './PdfStudioToolIcons';
import { PdfStudioCropMarginGuide } from './PdfStudioCropMarginGuide';
import { scaleLassoSelection, scaleLassoStrokeWidth } from '../../utils/pdfLassoTransforms';

export type ShapeVariant = ShapeKind;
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
  eraserConfig?: EraserSettingsConfig;
  shapeConfig?: ShapeSettingsConfig;
  glowPenConfig?: GlowPenSettingsConfig;
  reducedMotion?: boolean;
  activeStickerRef?: string;
  useStylusPressure?: boolean;
  onAutoDeselectEraser?: () => void;
  onLassoSelectionChanged?: (hasSelection: boolean) => void;
  finerPenThickness?: boolean;
  straightAngleCorrection?: boolean;
  maskingPenAnswerPopup?: boolean;
  referenceLinkEnabled?: boolean;
  annotationMarkerEnabled?: boolean;
  oneFingerSwipeGesture?: boolean;
  oneFingerSwipePen?: boolean;
  eraserGestureInPenMode?: boolean;
  touchAndHoldInPenMode?: boolean;
  onFlipPrevPage?: () => void;
  onFlipNextPage?: () => void;
  pageTextRuns?: PositionedPdfTextItem[];
  onNotify?: (message: string) => void;
}

interface GlowTrailPointSample {
  x: number;
  y: number;
  t: number;
}

interface GlowTrailStroke {
  id: string;
  colorHex: string;
  strokeWidthNorm: number;
  points: GlowTrailPointSample[];
  tailAnchor?: GlowTrailPointSample;
}

function computeGlowTrailLinearAlpha(
  lastPointTimeMs: number,
  nowMs: number,
  fadeMs: number
): number {
  const safeFade = Math.max(1, fadeMs);
  const holdMs = safeFade * GLOW_PEN_HOLD_FRACTION;
  const remMs = Math.max(1, safeFade - holdMs);
  const idleMs = Math.max(0, nowMs - lastPointTimeMs);
  const fadeU = Math.max(0, Math.min(1, (idleMs - holdMs) / remMs));
  return Math.max(0, Math.min(1, 1 - fadeU));
}

function resolveTranslatedGlowPoints(
  trail: GlowTrailStroke,
  nowMs: number,
  fadeMs: number
): NormalizedPoint[] {
  const safeFadeMs = Math.max(1, fadeMs);
  let anchor: GlowTrailPointSample | undefined = trail.tailAnchor;
  const alive: GlowTrailPointSample[] = [];
  for (const pt of trail.points) {
    const age = nowMs - pt.t;
    if (age < safeFadeMs) {
      alive.push(pt);
    } else {
      anchor = pt;
    }
  }
  if (alive.length === 0) return [];
  const firstAlive = alive[0];
  const out: NormalizedPoint[] = [];
  if (anchor) {
    const spanMs = Math.max(1, firstAlive.t - anchor.t);
    const anchorExpiry = anchor.t + safeFadeMs;
    const u = Math.max(0, Math.min(1, (nowMs - anchorExpiry) / spanMs));
    if (u < 0.995) {
      const lx = anchor.x + (firstAlive.x - anchor.x) * u;
      const ly = anchor.y + (firstAlive.y - anchor.y) * u;
      if (Math.hypot(lx - firstAlive.x, ly - firstAlive.y) > 1e-5) {
        out.push({ x: lx, y: ly });
      }
    }
  }
  for (const pt of alive) {
    out.push({ x: pt.x, y: pt.y });
  }
  return out;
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

// [DEPRECATED 2026-12-12] Reason: Replaced local rect rotation with shared rotateNormRect from types/studyDocs. Restore if: canvas-specific rect rotation diverges from shared geometry.
function rotateNormRect(rect: NormalizedRect, rotDeg: number): NormalizedRect {
  return sharedRotateNormRect(rect, rotDeg);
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
  eraserConfig: rawEraserConfig,
  shapeConfig: rawShapeConfig,
  glowPenConfig: rawGlowPenConfig,
  reducedMotion,
  activeStickerRef = 'STAR',
  useStylusPressure = true,
  onAutoDeselectEraser,
  onLassoSelectionChanged,
  finerPenThickness = false,
  straightAngleCorrection = true,
  maskingPenAnswerPopup = true,
  referenceLinkEnabled = true,
  annotationMarkerEnabled = true,
  oneFingerSwipeGesture = true,
  oneFingerSwipePen = false,
  eraserGestureInPenMode = false,
  touchAndHoldInPenMode = true,
  onFlipPrevPage,
  onFlipNextPage,
  pageTextRuns = [],
  onNotify,
}) => {
  const eraserConfig = rawEraserConfig ?? createDefaultEraserSettingsConfig();
  const shapeConfig = rawShapeConfig ?? createDefaultShapeSettingsConfig();
  const glowPenConfig = rawGlowPenConfig ?? createDefaultGlowPenSettingsConfig();
  const effectiveHighlightMode =
    activePenPreset?.highlightMode ??
    (highlightVariant === 'BOX' ? 'BOX' : 'SMART_TEXT');
  const effectiveShapeAngleSnap = shapeConfig.angleSnapEnabled ?? straightAngleCorrection;
  const [revealedMaskPopup, setRevealedMaskPopup] = useState<MaskTapeBox | null>(null);
  const holdTimerRef = useRef<number | null>(null);
  const holdAnchorRef = useRef<NormalizedPoint | null>(null);
  const heldStraightActiveRef = useRef(false);
  const touchSwipeStartRef = useRef<{ x: number; y: number; pointerType: string } | null>(null);

  const { colors, tokens } = useTheme();
  const prefersReducedMotion =
    reducedMotion ??
    (tokens.animationIntensity === 'REDUCED' ||
      (typeof window !== 'undefined' &&
        typeof window.matchMedia === 'function' &&
        window.matchMedia('(prefers-reduced-motion: reduce)').matches));
  const displayCanvasRef = useRef<HTMLCanvasElement | null>(null);
  const stageRef = useRef<HTMLDivElement | null>(null);
  const lastTapTimeRef = useRef<number>(0);
  const singleTapTimerRef = useRef<number | null>(null);
  const tapCandidateRef = useRef<{ x: number; y: number } | null>(null);
  const livePressuresRef = useRef<number[]>([]);
  const liveTimestampsRef = useRef<number[]>([]);
  const rawFreehandPtsRef = useRef<NormalizedPoint[]>([]);
  const strokeInputSourceRef = useRef<StrokeInputSource>('UNKNOWN');
  const workingPayloadRef = useRef<PageAnnotationsPayload>(payload);
  const workingMasksRef = useRef<MaskTapeBox[]>(masks);
  const didEraseAnyRef = useRef<boolean>(false);
  const draggingExistingLassoRef = useRef<boolean>(false);
  const glowTrailsRef = useRef<GlowTrailStroke[]>([]);
  const activeGlowStrokeIdRef = useRef<string | null>(null);
  const glowRafRef = useRef<number | null>(null);
  const glowFadeMsRef = useRef<number>(resolveGlowPenFadeMs(glowPenConfig));
  glowFadeMsRef.current = resolveGlowPenFadeMs(glowPenConfig);

  const [dragStart, setDragStart] = useState<NormalizedPoint | null>(null);
  const [dragCurrent, setDragCurrent] = useState<NormalizedPoint | null>(null);
  const [livePoints, setLivePoints] = useState<NormalizedPoint[]>([]);
  const [draggingCoverSheet, setDraggingCoverSheet] = useState(false);

  const [pendingNotePos, setPendingNotePos] = useState<NormalizedPoint | null>(null);
  const [editingNoteId, setEditingNoteId] = useState<string | null>(null);
  const [noteDraftText, setNoteDraftText] = useState<string>('');
  const [minimizedNoteIds, setMinimizedNoteIds] = useState<Record<string, boolean>>({});

  const [pendingTextBoxRect, setPendingTextBoxRect] = useState<NormalizedRect | null>(null);
  const [editingTextBoxObj, setEditingTextBoxObj] = useState<CanvasObjectAnnotation | null>(null);
  const [textBoxDraftText, setTextBoxDraftText] = useState<string>('');
  const [selectedCanvasObjId, setSelectedCanvasObjId] = useState<string | null>(null);
  const [editingTextBoxId, setEditingTextBoxId] = useState<string | null>(null);
  const [eraserPreview, setEraserPreview] = useState<{
    payload: PageAnnotationsPayload;
    masks: MaskTapeBox[];
  } | null>(null);
  const [glowRenderNowMs, setGlowRenderNowMs] = useState<number>(0);

  const [eraserCursorPt, setEraserCursorPt] = useState<NormalizedPoint | null>(null);
  const [lassoSelection, setLassoSelection] = useState<PdfLassoSelectionSet | null>(null);
  const [lassoDragOffset, setLassoDragOffset] = useState<NormalizedPoint>({ x: 0, y: 0 });

  const resolvedBehavior =
    interactionBehavior ??
    resolveWebPdfInteractionBehavior('READING_ANNOTATION', viewerPrefs, activeTool);
  const vis = resolvedBehavior.effectiveVisibility;
  const effectiveTool = resolvedBehavior.effectiveCanvasTool;
  const annotationsEditable = resolvedBehavior.annotationsEditable;
  const normRot = normalizeRotationDegrees(rotationDeg);
  const swapsAxes = normRot === 90 || normRot === 270;

  const ensureGlowAnimationLoop = () => {
    if (glowRafRef.current !== null || typeof window === 'undefined') return;
    const step = () => {
      const now = Date.now();
      const fadeMs = glowFadeMsRef.current;
      const aliveTrails: GlowTrailStroke[] = [];
      for (const trail of glowTrailsRef.current) {
        let latestExpired = trail.tailAnchor;
        const alivePts: GlowTrailPointSample[] = [];
        for (const pt of trail.points) {
          if (now - pt.t < fadeMs) {
            alivePts.push(pt);
          } else {
            latestExpired = pt;
          }
        }
        if (alivePts.length > 0) {
          aliveTrails.push({ ...trail, points: alivePts, tailAnchor: latestExpired });
        }
      }
      glowTrailsRef.current = aliveTrails;
      setGlowRenderNowMs(now);
      if (aliveTrails.length > 0) {
        glowRafRef.current = window.requestAnimationFrame(step);
      } else {
        glowRafRef.current = null;
      }
    };
    glowRafRef.current = window.requestAnimationFrame(step);
  };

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
    workingPayloadRef.current = payload;
    workingMasksRef.current = masks;
  }, [payload, masks]);

  useEffect(() => {
    if (activeTool !== 'LASSO' && lassoSelection && !isLassoSelectionEmpty(lassoSelection)) {
      setLassoSelection(null);
      setLassoDragOffset({ x: 0, y: 0 });
      onLassoSelectionChanged?.(false);
    }
    if (activeTool === 'ERASER' || activeTool === 'PAN_ZOOM' || activeTool === 'GLOW_PEN') {
      setSelectedCanvasObjId(null);
      setEditingTextBoxId(null);
    }
  }, [activeTool]);

  useEffect(() => {
    return () => {
      if (singleTapTimerRef.current !== null) {
        window.clearTimeout(singleTapTimerRef.current);
      }
      if (glowRafRef.current !== null && typeof window !== 'undefined') {
        window.cancelAnimationFrame(glowRafRef.current);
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

  const performEraseAt = (
    pt: NormalizedPoint,
    curPayload: PageAnnotationsPayload,
    curMasks: MaskTapeBox[]
  ): { nextPayload: PageAnnotationsPayload; nextMasks: MaskTapeBox[] } | null => {
    if (!annotationsEditable) return null;
    const radius = Math.min(0.065, Math.max(0.014, (eraserConfig.strokeWidthNorm || 0.022) * 0.65));

    if (eraserConfig.eraseMaskingPen) {
      const maskIdx = curMasks.findIndex((m) => pointNearRect(pt, m.rect, radius * 0.6));
      if (maskIdx >= 0) {
        return {
          nextPayload: curPayload,
          nextMasks: curMasks.filter((_, idx) => idx !== maskIdx),
        };
      }
    }

    if (eraserConfig.erasePen) {
      const objIdx = (curPayload.canvasObjects ?? []).findIndex((o) =>
        pointNearRect(pt, o.rect, radius * 0.6)
      );
      if (objIdx >= 0) {
        return {
          nextPayload: {
            ...curPayload,
            canvasObjects: (curPayload.canvasObjects ?? []).filter((_, idx) => idx !== objIdx),
          },
          nextMasks: curMasks,
        };
      }

      const noteIdx = curPayload.textNotes.findIndex(
        (n) => Math.hypot(pt.x - n.position.x, pt.y - n.position.y) <= radius * 1.4
      );
      if (noteIdx >= 0) {
        return {
          nextPayload: {
            ...curPayload,
            textNotes: curPayload.textNotes.filter((_, idx) => idx !== noteIdx),
          },
          nextMasks: curMasks,
        };
      }
    }

    if (eraserConfig.eraseShape) {
      const shapeIdx = curPayload.shapes.findIndex((sh) => {
        if (sh.shape === 'ARROW' || sh.shape === 'UNDERLINE' || sh.shape === 'STRAIGHT_LINE') {
          const s = sh.start || { x: sh.rect.x, y: sh.rect.y };
          const e =
            sh.shape === 'UNDERLINE'
              ? { x: sh.rect.x + sh.rect.width, y: sh.end?.y ?? sh.rect.y + sh.rect.height }
              : sh.end || { x: sh.rect.x + sh.rect.width, y: sh.rect.y + sh.rect.height };
          return pointNearSegment(pt, s, e, radius) || pointNearRect(pt, sh.rect, radius * 0.4);
        }
        return pointNearRect(pt, sh.rect, radius * 0.65);
      });
      if (shapeIdx >= 0) {
        return {
          nextPayload: {
            ...curPayload,
            shapes: curPayload.shapes.filter((_, idx) => idx !== shapeIdx),
          },
          nextMasks: curMasks,
        };
      }
    }

    if (eraserConfig.erasePen) {
      if (eraserConfig.mode === 'PARTIAL') {
        let changed = false;
        const nextStrokes: InkStrokeAnnotation[] = [];
        for (const st of curPayload.inkStrokes) {
          if (pointNearPolyline(pt, st.points, radius)) {
            const pieces = partialErasePolyline(st.points, pt, radius);
            changed = true;
            pieces.forEach((piecePts, idx) => {
              nextStrokes.push({
                ...st,
                id: idx === 0 ? st.id : makeUid('ink'),
                points: piecePts,
                pressures: [],
                timestampsMs: undefined,
              });
            });
          } else {
            nextStrokes.push(st);
          }
        }
        if (changed) {
          return {
            nextPayload: { ...curPayload, inkStrokes: nextStrokes },
            nextMasks: curMasks,
          };
        }
      } else {
        const inkIdx = curPayload.inkStrokes.findIndex((st) => pointNearPolyline(pt, st.points, radius));
        if (inkIdx >= 0) {
          return {
            nextPayload: {
              ...curPayload,
              inkStrokes: curPayload.inkStrokes.filter((_, idx) => idx !== inkIdx),
            },
            nextMasks: curMasks,
          };
        }
      }
    }

    if (eraserConfig.eraseHighlighter) {
      if (eraserConfig.mode === 'PARTIAL') {
        let changed = false;
        const nextHighlights: HighlightAnnotation[] = [];
        for (const hl of curPayload.highlights) {
          if (hl.kind === 'FREEHAND' && hl.points && hl.points.length > 0 && pointNearPolyline(pt, hl.points, radius * 1.15)) {
            const pieces = partialErasePolyline(hl.points, pt, radius * 1.15);
            changed = true;
            pieces.forEach((piecePts, idx) => {
              nextHighlights.push({
                ...hl,
                id: idx === 0 ? hl.id : makeUid('hl'),
                points: piecePts,
              });
            });
          } else if (hl.kind === 'BOX' && hl.rect && pointNearRect(pt, hl.rect, radius * 0.5)) {
            changed = true;
          } else {
            nextHighlights.push(hl);
          }
        }
        if (changed) {
          return {
            nextPayload: { ...curPayload, highlights: nextHighlights },
            nextMasks: curMasks,
          };
        }
      } else {
        const hlIdx = curPayload.highlights.findIndex((hl) => {
          if (hl.kind === 'BOX' && hl.rect) return pointNearRect(pt, hl.rect, radius * 0.5);
          if (hl.points) return pointNearPolyline(pt, hl.points, radius * 1.15);
          return false;
        });
        if (hlIdx >= 0) {
          return {
            nextPayload: {
              ...curPayload,
              highlights: curPayload.highlights.filter((_, idx) => idx !== hlIdx),
            },
            nextMasks: curMasks,
          };
        }
      }

      const markups = curPayload.textMarkups ?? [];
      const tmIdx = markups.findIndex((tm) => {
        if (tm.rect && pointNearRect(pt, tm.rect, radius * 0.5)) return true;
        return tm.quads.some((q) => {
          const minX = Math.min(q.p1.x, q.p2.x, q.p3.x, q.p4.x);
          const minY = Math.min(q.p1.y, q.p2.y, q.p3.y, q.p4.y);
          const maxX = Math.max(q.p1.x, q.p2.x, q.p3.x, q.p4.x);
          const maxY = Math.max(q.p1.y, q.p2.y, q.p3.y, q.p4.y);
          return pointNearRect(
            pt,
            { x: minX, y: minY, width: Math.max(0.002, maxX - minX), height: Math.max(0.002, maxY - minY) },
            radius * 0.5
          );
        });
      });
      if (tmIdx >= 0) {
        return {
          nextPayload: {
            ...curPayload,
            textMarkups: markups.filter((_, idx) => idx !== tmIdx),
          },
          nextMasks: curMasks,
        };
      }
    }
    return null;
  };

  const handleStagePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    if (selectedCanvasObjId !== null) {
      setSelectedCanvasObjId(null);
    }
    if (effectiveTool === 'PAN_ZOOM') {
      touchSwipeStartRef.current = { x: e.clientX, y: e.clientY, pointerType: e.pointerType };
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
    if (effectiveTool === 'INK' && oneFingerSwipePen && e.pointerType === 'touch') {
      touchSwipeStartRef.current = { x: e.clientX, y: e.clientY, pointerType: e.pointerType };
      return;
    }
    if (!annotationsEditable) return;
    tapCandidateRef.current = null;
    if (e.button === 2) return;
    const pt = getNormalizedPoint(e.clientX, e.clientY);

    if (effectiveTool === 'GLOW_PEN') {
      e.currentTarget.setPointerCapture(e.pointerId);
      const now = Date.now();
      const id = makeUid('glow');
      const stroke: GlowTrailStroke = {
        id,
        colorHex: glowPenConfig.colorHex || '#FF2D55',
        strokeWidthNorm: glowPenConfig.strokeWidthNorm || 0.0065,
        points: [{ x: pt.x, y: pt.y, t: now }],
      };
      glowTrailsRef.current = [...glowTrailsRef.current, stroke];
      activeGlowStrokeIdRef.current = id;
      setGlowRenderNowMs(now);
      setDragStart(pt);
      setDragCurrent(pt);
      ensureGlowAnimationLoop();
      return;
    }

    if (effectiveTool === 'ERASER') {
      e.currentTarget.setPointerCapture(e.pointerId);
      setDragStart(pt);
      setEraserCursorPt(pt);
      workingPayloadRef.current = payload;
      workingMasksRef.current = masks;
      didEraseAnyRef.current = false;
      const erased = performEraseAt(pt, workingPayloadRef.current, workingMasksRef.current);
      if (erased) {
        workingPayloadRef.current = erased.nextPayload;
        workingMasksRef.current = erased.nextMasks;
        didEraseAnyRef.current = true;
        // [DEPRECATED 2026-12-12] Reason: Batch eraser drag edits into preview state and push one Undo snapshot on release. Restore if: immediate per-dot Undo commits are wanted.
        // onMutatePage(erased.nextPayload, erased.nextMasks);
        setEraserPreview({ payload: erased.nextPayload, masks: erased.nextMasks });
      }
      return;
    }

    if (effectiveTool === 'TEXT_NOTE') {
      setEditingNoteId(null);
      setPendingNotePos(pt);
      setNoteDraftText('');
      return;
    }

    if (effectiveTool === 'STICKER') {
      const newSticker: CanvasObjectAnnotation = {
        id: makeUid('stk'),
        kind: 'STICKER',
        rect: {
          x: Math.min(0.84, clamp01(pt.x)),
          y: Math.min(0.92, clamp01(pt.y)),
          width: 0.14,
          height: 0.055,
        },
        colorHex: activeColorHex,
        strokeWidthNorm,
        opacity: 1,
        lineStyle: 'SOLID',
        assetRef: activeStickerRef,
        createdAt: Date.now(),
      };
      onMutatePage(
        { ...payload, canvasObjects: [...(payload.canvasObjects ?? []), newSticker] },
        masks
      );
      return;
    }

    e.currentTarget.setPointerCapture(e.pointerId);
    setDragStart(pt);
    setDragCurrent(pt);

    if (effectiveTool === 'LASSO') {
      const hasSel = lassoSelection && !isLassoSelectionEmpty(lassoSelection) && lassoSelection.bounds;
      if (hasSel && lassoSelection?.bounds && pointNearRect(pt, lassoSelection.bounds, 0.018)) {
        draggingExistingLassoRef.current = true;
        setLassoDragOffset({ x: 0, y: 0 });
        rawFreehandPtsRef.current = [];
        setLivePoints([]);
      } else {
        draggingExistingLassoRef.current = false;
        if (lassoSelection && !isLassoSelectionEmpty(lassoSelection)) {
          setLassoSelection(null);
          onLassoSelectionChanged?.(false);
        }
        rawFreehandPtsRef.current = [pt];
        setLivePoints([pt]);
      }
      return;
    }

    if (
      effectiveTool === 'INK' ||
      (effectiveTool === 'HIGHLIGHT' && effectiveHighlightMode !== 'BOX') ||
      (effectiveTool === 'SHAPE_BOX' && shapeVariant === 'AUTO')
    ) {
      rawFreehandPtsRef.current = [pt];
      setLivePoints([pt]);
      heldStraightActiveRef.current = false;
      holdAnchorRef.current = pt;
      if (holdTimerRef.current !== null) {
        window.clearTimeout(holdTimerRef.current);
        holdTimerRef.current = null;
      }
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
      rawFreehandPtsRef.current = [];
      setLivePoints([]);
      livePressuresRef.current = [];
      liveTimestampsRef.current = [];
    }
  };

  const handleStagePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!dragStart || !annotationsEditable) return;
    const rawPt = getNormalizedPoint(e.clientX, e.clientY);
    const pt =
      effectiveTool === 'SHAPE_BOX' &&
      (shapeVariant === 'STRAIGHT_LINE' || shapeVariant === 'ARROW' || shapeVariant === 'UNDERLINE')
        ? snapEndpointAngle(dragStart, rawPt, effectiveShapeAngleSnap)
        : rawPt;
    setDragCurrent(pt);

    if (effectiveTool === 'GLOW_PEN') {
      const sid = activeGlowStrokeIdRef.current;
      if (sid) {
        const now = Date.now();
        glowTrailsRef.current = glowTrailsRef.current.map((trail) => {
          if (trail.id !== sid) return trail;
          const last = trail.points[trail.points.length - 1];
          if (
            !last ||
            Math.hypot(pt.x - last.x, pt.y - last.y) >= 0.003 ||
            now - last.t >= 45
          ) {
            return { ...trail, points: [...trail.points, { x: pt.x, y: pt.y, t: now }] };
          }
          return trail;
        });
        setGlowRenderNowMs(now);
        ensureGlowAnimationLoop();
      }
      return;
    }

    if (effectiveTool === 'ERASER') {
      setEraserCursorPt(pt);
      const erased = performEraseAt(pt, workingPayloadRef.current, workingMasksRef.current);
      if (erased) {
        workingPayloadRef.current = erased.nextPayload;
        workingMasksRef.current = erased.nextMasks;
        didEraseAnyRef.current = true;
        setEraserPreview({ payload: erased.nextPayload, masks: erased.nextMasks });
      }
      return;
    }

    if (effectiveTool === 'LASSO') {
      if (draggingExistingLassoRef.current) {
        setLassoDragOffset({ x: pt.x - dragStart.x, y: pt.y - dragStart.y });
      } else {
        const raw = rawFreehandPtsRef.current;
        const last = raw[raw.length - 1];
        if (!last || Math.hypot(pt.x - last.x, pt.y - last.y) >= 0.004) {
          rawFreehandPtsRef.current = [...raw, pt];
          setLivePoints(rawFreehandPtsRef.current);
        }
      }
      return;
    }

    if (
      effectiveTool === 'INK' ||
      (effectiveTool === 'HIGHLIGHT' && effectiveHighlightMode !== 'BOX') ||
      (effectiveTool === 'SHAPE_BOX' && shapeVariant === 'AUTO')
    ) {
      if (
        effectiveTool === 'INK' &&
        activePenPreset?.straightLineEnabled !== true &&
        touchAndHoldInPenMode &&
        !heldStraightActiveRef.current
      ) {
        const anchor = holdAnchorRef.current;
        if (!anchor || Math.hypot(pt.x - anchor.x, pt.y - anchor.y) > 0.009 || holdTimerRef.current === null) {
          holdAnchorRef.current = pt;
          if (holdTimerRef.current !== null) {
            window.clearTimeout(holdTimerRef.current);
          }
          holdTimerRef.current = window.setTimeout(() => {
            holdTimerRef.current = null;
            const rawSnapshot = rawFreehandPtsRef.current;
            if (rawSnapshot.length >= 2) {
              const s0 = rawSnapshot[0];
              const s1 = rawSnapshot[rawSnapshot.length - 1];
              if (Math.hypot(s1.x - s0.x, s1.y - s0.y) >= 0.025) {
                heldStraightActiveRef.current = true;
                const snappedEnd = snapEndpointAngle(s0, s1, straightAngleCorrection);
                setLivePoints([s0, snappedEnd]);
              }
            }
          }, 420);
        }
      }
      const raw = rawFreehandPtsRef.current;
      const last = raw[raw.length - 1];
      if (!last || Math.hypot(pt.x - last.x, pt.y - last.y) >= 0.004) {
        const nextRaw = [...raw, pt];
        rawFreehandPtsRef.current = nextRaw;
        const pSample = Number.isFinite(e.pressure) && e.pressure > 0 ? Math.min(1, Math.max(0, e.pressure)) : 0.5;
        livePressuresRef.current.push(pSample);
        const prevTs = liveTimestampsRef.current[liveTimestampsRef.current.length - 1] ?? 0;
        liveTimestampsRef.current.push(Math.max(prevTs, Math.round(e.timeStamp || Date.now())));
        const isStraight =
          effectiveTool === 'INK' &&
          (activePenPreset?.straightLineEnabled === true || heldStraightActiveRef.current);
        if (isStraight && nextRaw.length >= 2) {
          const snappedEnd = snapEndpointAngle(nextRaw[0], nextRaw[nextRaw.length - 1], straightAngleCorrection);
          setLivePoints([nextRaw[0], snappedEnd]);
        } else {
          setLivePoints(nextRaw);
        }
      } else if (heldStraightActiveRef.current && raw.length >= 2) {
        const snappedEnd = snapEndpointAngle(raw[0], pt, straightAngleCorrection);
        setLivePoints([raw[0], snappedEnd]);
      }
    }
  };

  const finishStroke = (e?: React.PointerEvent<HTMLDivElement>) => {
    if (holdTimerRef.current !== null) {
      window.clearTimeout(holdTimerRef.current);
      holdTimerRef.current = null;
    }
    const swipeStart = touchSwipeStartRef.current;
    touchSwipeStartRef.current = null;
    if (effectiveTool === 'INK' && oneFingerSwipePen && swipeStart && !dragStart) {
      if (e && swipeStart.pointerType === 'touch') {
        const dx = e.clientX - swipeStart.x;
        const dy = e.clientY - swipeStart.y;
        if (Math.abs(dx) >= 56 && Math.abs(dx) > Math.abs(dy) * 1.25) {
          if (dx < 0) onFlipNextPage?.();
          else onFlipPrevPage?.();
        }
      }
      return;
    }
    if (effectiveTool === 'PAN_ZOOM') {
      if (e && swipeStart && oneFingerSwipeGesture && swipeStart.pointerType === 'touch') {
        const dx = e.clientX - swipeStart.x;
        const dy = e.clientY - swipeStart.y;
        if (Math.abs(dx) >= 60 && Math.abs(dx) > Math.abs(dy) * 1.3) {
          tapCandidateRef.current = null;
          if (dx < 0) onFlipNextPage?.();
          else onFlipPrevPage?.();
          return;
        }
      }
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
      setEraserCursorPt(null);
      rawFreehandPtsRef.current = [];
      livePressuresRef.current = [];
      liveTimestampsRef.current = [];
      return;
    }
    const endPt = dragCurrent || dragStart;
    setEraserCursorPt(null);

    if (effectiveTool === 'GLOW_PEN') {
      activeGlowStrokeIdRef.current = null;
    } else if (effectiveTool === 'ERASER') {
      setEraserPreview(null);
      if (didEraseAnyRef.current) {
        onMutatePage(workingPayloadRef.current, workingMasksRef.current);
        if (eraserConfig.autoDeselect) {
          onAutoDeselectEraser?.();
        }
      }
      didEraseAnyRef.current = false;
    } else if (effectiveTool === 'LASSO') {
      if (draggingExistingLassoRef.current && lassoSelection && !isLassoSelectionEmpty(lassoSelection)) {
        const dx = lassoDragOffset.x;
        const dy = lassoDragOffset.y;
        draggingExistingLassoRef.current = false;
        setLassoDragOffset({ x: 0, y: 0 });
        if (Math.hypot(dx, dy) >= 0.005) {
          const moved = translateLassoSelection(payload, masks, lassoSelection, dx, dy);
          onMutatePage(moved.payload, moved.masks);
          setLassoSelection({
            ...lassoSelection,
            bounds: lassoSelection.bounds
              ? {
                  ...lassoSelection.bounds,
                  x: Math.max(0, Math.min(Math.max(0, 1 - lassoSelection.bounds.width), lassoSelection.bounds.x + dx)),
                  y: Math.max(0, Math.min(Math.max(0, 1 - lassoSelection.bounds.height), lassoSelection.bounds.y + dy)),
                }
              : null,
          });
        }
      } else {
        const poly = rawFreehandPtsRef.current.length > 0 ? rawFreehandPtsRef.current : livePoints;
        const sel = computeLassoSelection(poly, payload, masks);
        setLassoSelection(isLassoSelectionEmpty(sel) ? null : sel);
        onLassoSelectionChanged?.(!isLassoSelectionEmpty(sel));
      }
    } else if (effectiveTool === 'TEXT_BOX') {
      const dist = Math.hypot(endPt.x - dragStart.x, endPt.y - dragStart.y);
      const rect =
        dist >= 0.025
          ? rectFromPoints(dragStart, endPt)
          : {
              x: Math.min(0.70, clamp01(dragStart.x)),
              y: Math.min(0.86, clamp01(dragStart.y)),
              width: 0.28,
              height: 0.09,
            };
      const created: CanvasObjectAnnotation = {
        id: makeUid('txt'),
        kind: 'TEXT_BOX',
        rect,
        colorHex: activeColorHex,
        fillColorHex: '#FFFFFF',
        strokeWidthNorm,
        opacity: 1,
        lineStyle: 'SOLID',
        text: '',
        createdAt: Date.now(),
      };
      onMutatePage(
        {
          ...payload,
          canvasObjects: [...(payload.canvasObjects ?? []), created],
        },
        masks
      );
      setSelectedCanvasObjId(created.id);
      setEditingTextBoxId(created.id);
      setEditingTextBoxObj(null);
      setPendingTextBoxRect(null);
    } else if (effectiveTool === 'INK') {
      const rawPts = rawFreehandPtsRef.current.length > 0 ? rawFreehandPtsRef.current : [dragStart, endPt];
      const straightEnabled = activePenPreset?.straightLineEnabled === true || heldStraightActiveRef.current;
      heldStraightActiveRef.current = false;
      if (!straightEnabled && eraserGestureInPenMode && isScribbleEraseGesture(rawPts)) {
        let curPayload = payload;
        let curMasks = masks;
        let erasedAny = false;
        rawPts.forEach((samplePt, idx) => {
          if (idx % 2 === 0 || idx === rawPts.length - 1) {
            const res = performEraseAt(samplePt, curPayload, curMasks);
            if (res) {
              curPayload = res.nextPayload;
              curMasks = res.nextMasks;
              erasedAny = true;
            }
          }
        });
        if (erasedAny) {
          onMutatePage(curPayload, curMasks);
          rawFreehandPtsRef.current = [];
          setDragStart(null);
          setDragCurrent(null);
          setLivePoints([]);
          return;
        }
      }
      const pts =
        straightEnabled && rawPts.length >= 2
          ? [
              rawPts[0],
              snapEndpointAngle(rawPts[0], rawPts[rawPts.length - 1], straightAngleCorrection),
            ]
          : straightEnabled
            ? snapToStraightLine(rawPts)
            : rawPts;
      const effectiveInkStrokeNorm = finerPenThickness
        ? Math.max(0.001, strokeWidthNorm * 0.62)
        : strokeWidthNorm;
      const pressures =
        !straightEnabled && livePressuresRef.current.length === rawPts.length
          ? [...livePressuresRef.current]
          : pts.map(() => 0.5);
      const timestampsMs =
        !straightEnabled && liveTimestampsRef.current.length === rawPts.length
          ? [...liveTimestampsRef.current]
          : undefined;
      const hasVariedPressure = !straightEnabled && pressures.some((p) => Math.abs(p - 0.5) > 0.02);
      const applyPressure =
        Boolean(useStylusPressure) &&
        !straightEnabled &&
        (activePenPreset?.family === 'FOUNTAIN' || hasVariedPressure);
      const nextStroke: InkStrokeAnnotation = {
        id: makeUid('ink'),
        colorHex: activeColorHex,
        strokeWidthNorm: effectiveInkStrokeNorm,
        points: pts,
        createdAt: Date.now(),
        penFamily: activePenPreset ? mapPenFamilyToInkPenFamily(activePenPreset.family) : 'BALLPOINT',
        opacity: activePenPreset ? Math.min(1, Math.max(0.05, activePenPreset.opacity)) : 1.0,
        lineStyle: activePenPreset?.lineStyle ?? 'SOLID',
        inputSource: strokeInputSourceRef.current,
        pressureSensitivityEnabled: applyPressure,
        straightLineEnabled: straightEnabled,
        pressures: applyPressure ? pressures : [],
        ...(timestampsMs ? { timestampsMs } : {}),
      };
      onMutatePage({ ...payload, inkStrokes: [...payload.inkStrokes, nextStroke] }, masks);
    } else if (effectiveTool === 'HIGHLIGHT') {
      const hlOpacity = activePenPreset
        ? Math.min(0.75, Math.max(0.12, activePenPreset.opacity))
        : 0.34;
      if (effectiveHighlightMode === 'BOX') {
        const r = rectFromPoints(dragStart, endPt);
        if (r.width >= 0.01 || r.height >= 0.01) {
          const nextHl: HighlightAnnotation = {
            id: makeUid('hl'),
            kind: 'BOX',
            colorHex: activeColorHex,
            opacity: hlOpacity,
            rect: r,
            createdAt: Date.now(),
          };
          onMutatePage({ ...payload, highlights: [...payload.highlights, nextHl] }, masks);
        }
      } else {
        const pts = rawFreehandPtsRef.current.length > 0 ? rawFreehandPtsRef.current : [dragStart, endPt];
        const markupKind: TextMarkupKind = activePenPreset?.textMarkupKind ?? 'HIGHLIGHT';
        const snappedMarkup =
          effectiveHighlightMode === 'SMART_TEXT' && pageTextRuns.length > 0
            ? computeSmartTextSnapMarkup({
                id: makeUid('tm'),
                strokePoints: pts,
                runs: pageTextRuns,
                kind: markupKind,
                colorHex: activeColorHex,
                opacity:
                  markupKind === 'HIGHLIGHT'
                    ? hlOpacity
                    : Math.max(0.75, Math.min(1, activePenPreset?.opacity ?? 0.92)),
                strokeWidthNorm: Math.max(0.003, Math.min(0.012, strokeWidthNorm * 0.25)),
              })
            : null;
        if (snappedMarkup) {
          onMutatePage(
            { ...payload, textMarkups: [...(payload.textMarkups ?? []), snappedMarkup] },
            masks
          );
        } else {
          const nextHl: HighlightAnnotation = {
            id: makeUid('hl'),
            kind: 'FREEHAND',
            colorHex: activeColorHex,
            opacity: hlOpacity,
            points: pts,
            strokeWidthNorm: Math.max(0.022, strokeWidthNorm * 4.5),
            createdAt: Date.now(),
          };
          onMutatePage({ ...payload, highlights: [...payload.highlights, nextHl] }, masks);
        }
      }
    } else if (effectiveTool === 'SHAPE_BOX') {
      const freePts = rawFreehandPtsRef.current;
      if (shapeVariant === 'AUTO' && freePts.length >= 2) {
        const minX = Math.min(...freePts.map((p) => p.x));
        const minY = Math.min(...freePts.map((p) => p.y));
        const maxX = Math.max(...freePts.map((p) => p.x));
        const maxY = Math.max(...freePts.map((p) => p.y));
        if (Math.hypot(maxX - minX, maxY - minY) >= 0.015) {
          const rec = recognizeAutoShape(freePts);
          const nextShape: ShapeBoxAnnotation = {
            id: makeUid('sh'),
            shape: rec.shapeKind,
            rect: rec.rect,
            start: rec.start,
            end: rec.end,
            colorHex: activeColorHex,
            strokeWidthNorm,
            fillColorHex: shapeConfig.fillColorHex ?? undefined,
            opacity: shapeConfig.opacity,
            lineStyle: shapeConfig.lineStyle,
            points: rec.controlPoint ? [rec.controlPoint] : undefined,
            createdAt: Date.now(),
          };
          onMutatePage({ ...payload, shapes: [...payload.shapes, nextShape] }, masks);
        }
      } else {
        const dist = Math.hypot(endPt.x - dragStart.x, endPt.y - dragStart.y);
        if (dist >= 0.012) {
          const r = rectFromPoints(dragStart, endPt);
          const curveCtrl =
            shapeVariant === 'CURVE_LINE'
              ? {
                  x: Math.min(1, Math.max(0, (dragStart.x + endPt.x) * 0.5)),
                  y: Math.min(
                    1,
                    Math.max(0, Math.min(dragStart.y, endPt.y) - Math.abs(endPt.x - dragStart.x) * 0.25)
                  ),
                }
              : null;
          const nextShape: ShapeBoxAnnotation = {
            id: makeUid('sh'),
            shape: shapeVariant,
            rect: r,
            start: dragStart,
            end: shapeVariant === 'UNDERLINE' ? { x: endPt.x, y: dragStart.y } : endPt,
            colorHex: activeColorHex,
            strokeWidthNorm,
            fillColorHex: shapeConfig.fillColorHex ?? undefined,
            opacity: shapeConfig.opacity,
            lineStyle: shapeConfig.lineStyle,
            points: curveCtrl ? [curveCtrl] : undefined,
            createdAt: Date.now(),
          };
          onMutatePage({ ...payload, shapes: [...payload.shapes, nextShape] }, masks);
        }
      }
    } else if (effectiveTool === 'MASK_TAPE') {
      const r = rectFromPoints(dragStart, endPt);
      if (r.width >= 0.02 && r.height >= 0.015) {
        const nextMask: MaskTapeBox = {
          id: makeUid('mask'),
          rect: r,
          label: `Mask #${masks.length + 1}`,
          colorHex: activeColorHex || '#0F172A',
          isRevealed: false,
          createdAt: Date.now(),
        };
        onMutatePage(payload, [...masks, nextMask]);
      }
    }

    rawFreehandPtsRef.current = [];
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

  const renderPayload = eraserPreview?.payload ?? payload;
  const renderMasks = eraserPreview?.masks ?? masks;

  const cover = viewerPrefs.coverSheet;
  const palette = getAppearanceSurfacePalette(readingAppearance);
  const canvasFilterCss = getAppearanceFilterCss(readingAppearance, brightness, contrast);

  const glowRenderChunks = (() => {
    const trails = glowTrailsRef.current;
    if (trails.length === 0) return [];
    const now = glowRenderNowMs || Date.now();
    const fadeMs = resolveGlowPenFadeMs(glowPenConfig);
    const chunks: Array<{
      key: string;
      d: string;
      colorHex: string;
      baseSw: number;
      alpha: number;
    }> = [];

    // [DEPRECATED 2026-12-14] Reason: Replaced 10%-bucket quantized polyline chunks and quadratic per-point easing with one continuous quadratic-Bezier SVG path per trail, linear opacity fade, and smooth tail-tip translation inside <g opacity> to eliminate dotted round-cap joints. Restore if: per-segment alpha gradient without joint overlap is rendered via canvas/mask shader.
    trails.forEach((trail) => {
      let lastAliveTime = -1;
      for (let i = trail.points.length - 1; i >= 0; i--) {
        if (now - trail.points[i].t < fadeMs) {
          lastAliveTime = trail.points[i].t;
          break;
        }
      }
      if (lastAliveTime < 0) return;

      const translatedPts = resolveTranslatedGlowPoints(trail, now, fadeMs);
      if (translatedPts.length === 0) return;

      const alpha = computeGlowTrailLinearAlpha(lastAliveTime, now, fadeMs);
      if (alpha <= 0.005) return;

      const baseSw = Math.max(2.5, (trail.strokeWidthNorm || 0.0065) * svgViewW);
      const screenPts = translatedPts.map((raw) => {
        const sp = toScreenPt(raw);
        return { x: sp.x * svgViewW, y: sp.y * svgViewH };
      });

      let d: string;
      if (screenPts.length === 1) {
        const x = screenPts[0].x.toFixed(1);
        const y = screenPts[0].y.toFixed(1);
        d = `M ${x} ${y} L ${(screenPts[0].x + 0.1).toFixed(1)} ${y}`;
      } else if (screenPts.length === 2) {
        d = `M ${screenPts[0].x.toFixed(1)} ${screenPts[0].y.toFixed(1)} L ${screenPts[1].x.toFixed(1)} ${screenPts[1].y.toFixed(1)}`;
      } else {
        const parts: string[] = [
          `M ${screenPts[0].x.toFixed(1)} ${screenPts[0].y.toFixed(1)}`,
        ];
        for (let i = 1; i < screenPts.length - 1; i++) {
          const p = screenPts[i];
          const next = screenPts[i + 1];
          const midX = (p.x + next.x) * 0.5;
          const midY = (p.y + next.y) * 0.5;
          parts.push(
            `Q ${p.x.toFixed(1)} ${p.y.toFixed(1)} ${midX.toFixed(1)} ${midY.toFixed(1)}`
          );
        }
        const last = screenPts[screenPts.length - 1];
        parts.push(`L ${last.x.toFixed(1)} ${last.y.toFixed(1)}`);
        d = parts.join(' ');
      }

      chunks.push({
        key: trail.id,
        d,
        colorHex: trail.colorHex,
        baseSw,
        alpha,
      });
    });

    return chunks;
  })();

  return (
    <div
      className={
        effectiveTool === 'PAN_ZOOM' && pageTextRuns.length > 0
          ? 'inline-block relative'
          : 'inline-block relative select-none'
      }
    >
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
          touchAction:
            effectiveTool === 'PAN_ZOOM' || (effectiveTool === 'INK' && oneFingerSwipePen)
              ? 'pan-x pan-y pinch-zoom'
              : 'none',
          cursor:
            effectiveTool === 'PAN_ZOOM'
              ? pageTextRuns.length > 0
                ? 'text'
                : 'grab'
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

        {viewerPrefs.cropMarginPreview && <PdfStudioCropMarginGuide />}

        {/* Vector Annotation Layer (rotated cleanly into screen coords) */}
        <svg
          viewBox={`0 0 ${svgViewW} ${svgViewH}`}
          preserveAspectRatio="none"
          className="absolute inset-0 w-full h-full pointer-events-none"
        >
          {/* 1. Highlights (Union-composited per color/opacity group so overlapping passes never darken) */}
          {/* [DEPRECATED 2026-12-14] Reason: Per-element fillOpacity/strokeOpacity caused overlapping highlight strokes to darken and pen-lift to flicker; replaced with SVG <g opacity> union groups matching Android Canvas.saveLayer. Restore if: per-stroke independent blending is explicitly desired. */}
          {vis.highlights && (() => {
            const liveHl: HighlightAnnotation | null =
              annotationsEditable &&
              dragStart &&
              dragCurrent &&
              effectiveTool === 'HIGHLIGHT' &&
              effectiveHighlightMode !== 'BOX' &&
              livePoints.length > 0
                ? {
                    id: 'live_hl',
                    kind: 'FREEHAND',
                    colorHex: activeColorHex,
                    opacity: activePenPreset
                      ? Math.min(0.75, Math.max(0.12, activePenPreset.opacity))
                      : 0.34,
                    points: livePoints,
                    strokeWidthNorm: Math.max(0.022, strokeWidthNorm * 4.5),
                    createdAt: 0,
                  }
                : null;
            const allHighlights = liveHl
              ? [...renderPayload.highlights, liveHl]
              : renderPayload.highlights;
            const groups = new Map<
              string,
              { color: string; opacity: number; items: HighlightAnnotation[] }
            >();
            for (const hl of allHighlights) {
              const color = (hl.colorHex || '#FACC15').trim() || '#FACC15';
              const op = Math.min(0.7, Math.max(0.1, hl.opacity ?? 0.34));
              const key = `${color.toLowerCase()}|${op.toFixed(3)}`;
              const existing = groups.get(key);
              if (existing) {
                existing.items.push(hl);
              } else {
                groups.set(key, { color, opacity: op, items: [hl] });
              }
            }
            return Array.from(groups.entries()).map(([groupKey, group]) => (
              <g key={groupKey} opacity={group.opacity}>
                {group.items.map((hl) => {
                  if (hl.kind === 'BOX' && hl.rect) {
                    const rr = rotateNormRect(hl.rect, normRot);
                    return (
                      <rect
                        key={hl.id}
                        x={rr.x * svgViewW}
                        y={rr.y * svgViewH}
                        width={rr.width * svgViewW}
                        height={rr.height * svgViewH}
                        fill={group.color}
                        fillOpacity={1}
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
                        stroke={group.color}
                        strokeOpacity={1}
                        strokeWidth={Math.max(10, (hl.strokeWidthNorm || 0.025) * svgViewW)}
                        strokeLinecap="round"
                        strokeLinejoin="round"
                      />
                    );
                  }
                  return null;
                })}
              </g>
            ));
          })()}

          {/* 1b. Text Markups (Highlight, Underline, Strikethrough, Squiggly) */}
          {vis.highlights &&
            (renderPayload.textMarkups ?? []).map((tm) => {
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
            renderPayload.inkStrokes.map((st) => {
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
            renderPayload.shapes.map((sh) => {
              const color = sh.colorHex || '#0284C7';
              const fillColor =
                sh.fillColorHex && sh.fillColorHex.trim().length > 0 ? sh.fillColorHex : 'none';
              const shapeOpacity = typeof sh.opacity === 'number' ? Math.max(0.05, Math.min(1, sh.opacity)) : 1;
              const sw = Math.max(2, (sh.strokeWidthNorm || 0.004) * svgViewW);
              const dashArray =
                sh.lineStyle === 'DASHED'
                  ? `${sw * 3} ${sw * 2}`
                  : sh.lineStyle === 'DOTTED'
                    ? `${sw} ${sw * 1.8}`
                    : undefined;
              const rr = rotateNormRect(sh.rect, normRot);
              if (sh.shape === 'RECT') {
                return (
                  <rect
                    key={sh.id}
                    x={rr.x * svgViewW}
                    y={rr.y * svgViewH}
                    width={rr.width * svgViewW}
                    height={rr.height * svgViewH}
                    fill={fillColor}
                    fillOpacity={fillColor === 'none' ? 0 : shapeOpacity}
                    stroke={color}
                    strokeOpacity={shapeOpacity}
                    strokeWidth={sw}
                    strokeDasharray={dashArray}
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
                    fill={fillColor}
                    fillOpacity={fillColor === 'none' ? 0 : shapeOpacity}
                    stroke={color}
                    strokeOpacity={shapeOpacity}
                    strokeWidth={sw}
                    strokeDasharray={dashArray}
                  />
                );
              }
              if (sh.shape === 'TRIANGLE') {
                const left = rr.x * svgViewW;
                const top = rr.y * svgViewH;
                const w = rr.width * svgViewW;
                const h = rr.height * svgViewH;
                const pts = `${left + w / 2},${top} ${left + w},${top + h} ${left},${top + h}`;
                return (
                  <polygon
                    key={sh.id}
                    points={pts}
                    fill={fillColor}
                    fillOpacity={fillColor === 'none' ? 0 : shapeOpacity}
                    stroke={color}
                    strokeOpacity={shapeOpacity}
                    strokeWidth={sw}
                    strokeDasharray={dashArray}
                    strokeLinejoin="round"
                  />
                );
              }
              if (sh.shape === 'PENTAGON') {
                const cx = (rr.x + rr.width / 2) * svgViewW;
                const cy = (rr.y + rr.height / 2) * svgViewH;
                const rx = Math.max(2, (rr.width / 2) * svgViewW);
                const ry = Math.max(2, (rr.height / 2) * svgViewH);
                const pts = [0, 1, 2, 3, 4]
                  .map((i) => {
                    const ang = -Math.PI / 2 + (i * 2 * Math.PI) / 5;
                    return `${cx + rx * Math.cos(ang)},${cy + ry * Math.sin(ang)}`;
                  })
                  .join(' ');
                return (
                  <polygon
                    key={sh.id}
                    points={pts}
                    fill={fillColor}
                    fillOpacity={fillColor === 'none' ? 0 : shapeOpacity}
                    stroke={color}
                    strokeOpacity={shapeOpacity}
                    strokeWidth={sw}
                    strokeDasharray={dashArray}
                    strokeLinejoin="round"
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
                  <g key={sh.id} opacity={shapeOpacity}>
                    <line
                      x1={x1}
                      y1={y1}
                      x2={x2}
                      y2={y2}
                      stroke={color}
                      strokeWidth={sw}
                      strokeDasharray={dashArray}
                      strokeLinecap="round"
                    />
                    <polygon points={`${x2},${y2} ${p1x},${p1y} ${p2x},${p2y}`} fill={color} />
                  </g>
                );
              }
              if (sh.shape === 'CURVE_LINE') {
                if (sh.points && sh.points.length >= 2) {
                  return (
                    <polyline
                      key={sh.id}
                      points={toSvgPoints(sh.points)}
                      fill="none"
                      stroke={color}
                      strokeOpacity={shapeOpacity}
                      strokeWidth={sw}
                      strokeDasharray={dashArray}
                      strokeLinecap="round"
                      strokeLinejoin="round"
                    />
                  );
                }
                const rawStart = sh.start || { x: sh.rect.x, y: sh.rect.y + sh.rect.height };
                const rawEnd = sh.end || { x: sh.rect.x + sh.rect.width, y: sh.rect.y };
                const sPt = toScreenPt(rawStart);
                const ePt = toScreenPt(rawEnd);
                const x1 = sPt.x * svgViewW;
                const y1 = sPt.y * svgViewH;
                const x2 = ePt.x * svgViewW;
                const y2 = ePt.y * svgViewH;
                const rawCtrl =
                  sh.points && sh.points.length === 1
                    ? sh.points[0]
                    : {
                        x: Math.min(1, Math.max(0, (rawStart.x + rawEnd.x) * 0.5)),
                        y: Math.min(
                          1,
                          Math.max(
                            0,
                            Math.min(rawStart.y, rawEnd.y) - Math.abs(rawEnd.x - rawStart.x) * 0.25
                          )
                        ),
                      };
                const cp = toScreenPt(rawCtrl);
                const ctrlX = cp.x * svgViewW;
                const ctrlY = cp.y * svgViewH;
                return (
                  <path
                    key={sh.id}
                    d={`M ${x1} ${y1} Q ${ctrlX} ${ctrlY} ${x2} ${y2}`}
                    fill="none"
                    stroke={color}
                    strokeOpacity={shapeOpacity}
                    strokeWidth={sw}
                    strokeDasharray={dashArray}
                    strokeLinecap="round"
                  />
                );
              }
              // STRAIGHT_LINE, UNDERLINE, AUTO fallback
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
                  strokeOpacity={shapeOpacity}
                  strokeWidth={sh.shape === 'UNDERLINE' ? Math.max(2.5, sw * 1.2) : sw}
                  strokeDasharray={dashArray}
                  strokeLinecap="round"
                />
              );
            })}

          {/* Live Drag Preview */}
          {annotationsEditable && dragStart && dragCurrent && (
            <>
              {effectiveTool === 'INK' &&
                livePoints.length > 0 && (() => {
                  const inkW = finerPenThickness
                    ? Math.max(0.001, strokeWidthNorm * 0.62)
                    : strokeWidthNorm;
                  const baseSw = Math.max(1.5, inkW * svgViewW);
                  const liveDash =
                    activePenPreset?.lineStyle === 'DASHED'
                      ? `${(baseSw * 3.5).toFixed(1)} ${(baseSw * 2.2).toFixed(1)}`
                      : activePenPreset?.lineStyle === 'DOTTED'
                        ? `${baseSw.toFixed(1)} ${(baseSw * 2).toFixed(1)}`
                        : undefined;
                  return (
                    <polyline
                      points={toSvgPoints(livePoints)}
                      fill="none"
                      stroke={activeColorHex}
                      strokeOpacity={
                        activePenPreset
                          ? Math.min(1, Math.max(0.08, activePenPreset.opacity))
                          : 0.95
                      }
                      strokeWidth={baseSw}
                      strokeDasharray={liveDash}
                      strokeLinecap="round"
                      strokeLinejoin="round"
                    />
                  );
                })()}
              {effectiveTool === 'LASSO' && livePoints.length > 1 && (
                <polyline
                  points={toSvgPoints(livePoints)}
                  fill="none"
                  stroke="#FFC244"
                  strokeWidth={2.5}
                  strokeDasharray="6 4"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              )}
              {effectiveTool === 'HIGHLIGHT' && effectiveHighlightMode === 'BOX' && (() => {
                const r = rotateNormRect(rectFromPoints(dragStart, dragCurrent), normRot);
                return (
                  <rect
                    x={r.x * svgViewW}
                    y={r.y * svgViewH}
                    width={r.width * svgViewW}
                    height={r.height * svgViewH}
                    fill={activeColorHex}
                    fillOpacity={
                      activePenPreset
                        ? Math.min(0.75, Math.max(0.12, activePenPreset.opacity))
                        : 0.34
                    }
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
                    fill={activeColorHex || '#0F172A'}
                    fillOpacity={0.78}
                    stroke="#38BDF8"
                    strokeWidth={2}
                    strokeDasharray="6 4"
                  />
                );
              })()}
              {effectiveTool === 'TEXT_BOX' && (() => {
                const r = rotateNormRect(rectFromPoints(dragStart, dragCurrent), normRot);
                return (
                  <rect
                    x={r.x * svgViewW}
                    y={r.y * svgViewH}
                    width={r.width * svgViewW}
                    height={r.height * svgViewH}
                    fill="none"
                    stroke="#FFC244"
                    strokeWidth={2}
                    strokeDasharray="6 4"
                    rx={4}
                  />
                );
              })()}
              {effectiveTool === 'SHAPE_BOX' && (() => {
                const r = rotateNormRect(rectFromPoints(dragStart, dragCurrent), normRot);
                const sw = Math.max(2, strokeWidthNorm * svgViewW);
                const fillClr =
                  shapeConfig.fillColorHex && shapeConfig.fillColorHex.trim().length > 0
                    ? shapeConfig.fillColorHex
                    : 'none';
                const op = Math.max(0.05, Math.min(1, shapeConfig.opacity));
                const dash =
                  shapeConfig.lineStyle === 'DASHED'
                    ? `${sw * 3} ${sw * 2}`
                    : shapeConfig.lineStyle === 'DOTTED'
                      ? `${sw} ${sw * 1.8}`
                      : undefined;
                if (shapeVariant === 'AUTO' && livePoints.length > 0) {
                  return (
                    <polyline
                      points={toSvgPoints(livePoints)}
                      fill="none"
                      stroke={activeColorHex}
                      strokeOpacity={0.78}
                      strokeWidth={sw}
                      strokeDasharray={`${sw * 2} ${sw * 1.5}`}
                      strokeLinecap="round"
                      strokeLinejoin="round"
                    />
                  );
                }
                if (shapeVariant === 'RECT') {
                  return (
                    <rect
                      x={r.x * svgViewW}
                      y={r.y * svgViewH}
                      width={r.width * svgViewW}
                      height={r.height * svgViewH}
                      fill={fillClr}
                      fillOpacity={fillClr === 'none' ? 0 : op}
                      stroke={activeColorHex}
                      strokeOpacity={op}
                      strokeWidth={sw}
                      strokeDasharray={dash}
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
                      fill={fillClr}
                      fillOpacity={fillClr === 'none' ? 0 : op}
                      stroke={activeColorHex}
                      strokeOpacity={op}
                      strokeWidth={sw}
                      strokeDasharray={dash}
                    />
                  );
                }
                if (shapeVariant === 'TRIANGLE') {
                  const left = r.x * svgViewW;
                  const top = r.y * svgViewH;
                  const w = r.width * svgViewW;
                  const h = r.height * svgViewH;
                  return (
                    <polygon
                      points={`${left + w / 2},${top} ${left + w},${top + h} ${left},${top + h}`}
                      fill={fillClr}
                      fillOpacity={fillClr === 'none' ? 0 : op}
                      stroke={activeColorHex}
                      strokeOpacity={op}
                      strokeWidth={sw}
                      strokeDasharray={dash}
                      strokeLinejoin="round"
                    />
                  );
                }
                if (shapeVariant === 'PENTAGON') {
                  const cx = (r.x + r.width / 2) * svgViewW;
                  const cy = (r.y + r.height / 2) * svgViewH;
                  const rx = Math.max(2, (r.width / 2) * svgViewW);
                  const ry = Math.max(2, (r.height / 2) * svgViewH);
                  const pts = [0, 1, 2, 3, 4]
                    .map((i) => {
                      const ang = -Math.PI / 2 + (i * 2 * Math.PI) / 5;
                      return `${cx + rx * Math.cos(ang)},${cy + ry * Math.sin(ang)}`;
                    })
                    .join(' ');
                  return (
                    <polygon
                      points={pts}
                      fill={fillClr}
                      fillOpacity={fillClr === 'none' ? 0 : op}
                      stroke={activeColorHex}
                      strokeOpacity={op}
                      strokeWidth={sw}
                      strokeDasharray={dash}
                      strokeLinejoin="round"
                    />
                  );
                }
                const sPt = toScreenPt(dragStart);
                const ePt = toScreenPt(
                  shapeVariant === 'UNDERLINE'
                    ? { x: dragCurrent.x, y: dragStart.y }
                    : dragCurrent
                );
                if (shapeVariant === 'CURVE_LINE') {
                  const x1 = sPt.x * svgViewW;
                  const y1 = sPt.y * svgViewH;
                  const x2 = ePt.x * svgViewW;
                  const y2 = ePt.y * svgViewH;
                  const previewCtrl = toScreenPt({
                    x: Math.min(1, Math.max(0, (dragStart.x + dragCurrent.x) * 0.5)),
                    y: Math.min(
                      1,
                      Math.max(
                        0,
                        Math.min(dragStart.y, dragCurrent.y) -
                          Math.abs(dragCurrent.x - dragStart.x) * 0.25
                      )
                    ),
                  });
                  return (
                    <path
                      d={`M ${x1} ${y1} Q ${previewCtrl.x * svgViewW} ${previewCtrl.y * svgViewH} ${x2} ${y2}`}
                      fill="none"
                      stroke={activeColorHex}
                      strokeOpacity={op}
                      strokeWidth={sw}
                      strokeDasharray={dash}
                      strokeLinecap="round"
                    />
                  );
                }
                return (
                  <line
                    x1={sPt.x * svgViewW}
                    y1={sPt.y * svgViewH}
                    x2={ePt.x * svgViewW}
                    y2={ePt.y * svgViewH}
                    stroke={activeColorHex}
                    strokeOpacity={op}
                    strokeWidth={shapeVariant === 'UNDERLINE' ? Math.max(2.5, sw * 1.2) : sw}
                    strokeDasharray={dash ?? (shapeVariant === 'ARROW' ? '6 4' : undefined)}
                    strokeLinecap="round"
                  />
                );
              })()}
            </>
          )}

          {/* Eraser Live Circle Cursor & Lasso Selection Outline */}
          {eraserCursorPt && (() => {
            const ep = toScreenPt(eraserCursorPt);
            const rNorm = Math.min(0.065, Math.max(0.014, (eraserConfig.strokeWidthNorm || 0.022) * 0.65));
            const rPx = rNorm * svgViewW;
            return (
              <circle
                cx={ep.x * svgViewW}
                cy={ep.y * svgViewH}
                r={rPx}
                fill={eraserConfig.mode === 'PARTIAL' ? 'rgba(255,194,68,0.16)' : 'rgba(239,68,68,0.16)'}
                stroke={eraserConfig.mode === 'PARTIAL' ? '#FFC244' : '#EF4444'}
                strokeWidth={2}
              />
            );
          })()}

          {lassoSelection && !isLassoSelectionEmpty(lassoSelection) && lassoSelection.bounds && (() => {
            const shifted: NormalizedRect = {
              ...lassoSelection.bounds,
              x: lassoSelection.bounds.x + lassoDragOffset.x,
              y: lassoSelection.bounds.y + lassoDragOffset.y,
            };
            const rr = rotateNormRect(shifted, normRot);
            return (
              <rect
                x={rr.x * svgViewW}
                y={rr.y * svgViewH}
                width={rr.width * svgViewW}
                height={rr.height * svgViewH}
                fill="rgba(255, 194, 68, 0.08)"
                stroke="#FFC244"
                strokeWidth={2.5}
                strokeDasharray="7 4"
                rx={6}
              />
            );
          })()}
          {/* [DEPRECATED 2026-12-14] Reason: Moved ephemeral Glow Pen laser trails into a top-most pointer-none SVG layer after all overlays so trails stay visible above inserted items. Restore if: trails should render beneath overlays. */}
        </svg>

        {/* Selectable Native + OCR Text Layer (active in Gesture / PAN_ZOOM mode) */}
        <PdfStudioTextSelectionOverlay
          runs={pageTextRuns}
          normRot={normRot}
          cssWidth={cssWidth}
          cssHeight={cssHeight}
          active={effectiveTool === 'PAN_ZOOM' && pageTextRuns.length > 0}
          annotationsEditable={annotationsEditable}
          activeColorHex={activeColorHex}
          onCopyText={() => onNotify?.('Copied selected text.')}
          onApplyTextMarkup={({ kind, quads, rect }) => {
            if (!annotationsEditable) return;
            const nextTm: TextMarkupAnnotation = {
              id: makeUid('tm'),
              kind,
              colorHex:
                kind === 'HIGHLIGHT'
                  ? activeColorHex || '#FACC15'
                  : activeColorHex || '#EF4444',
              opacity: kind === 'HIGHLIGHT' ? 0.36 : 0.92,
              quads,
              rect,
              strokeWidthNorm: 0.004,
              createdAt: Date.now(),
            };
            onMutatePage(
              { ...payload, textMarkups: [...(payload.textMarkups ?? []), nextTm] },
              masks
            );
          }}
          onCreateMaskTape={(rect, label) => {
            if (!annotationsEditable) return;
            const nextMask: MaskTapeBox = {
              id: makeUid('mask'),
              rect,
              label: label || `Mask #${masks.length + 1}`,
              colorHex: activeColorHex || '#0F172A',
              isRevealed: false,
              createdAt: Date.now(),
            };
            onMutatePage(payload, [...masks, nextMask]);
          }}
          onCreateStickyNote={(position, text) => {
            if (!annotationsEditable) return;
            const newNote: TextNoteAnnotation = {
              id: makeUid('note'),
              position,
              text: text || 'Selected note',
              colorHex: '#FEF08A',
              createdAt: Date.now(),
            };
            onMutatePage(
              { ...payload, textNotes: [...payload.textNotes, newNote] },
              masks
            );
          }}
        />

        {/* Interactive PDF Hyperlink Overlays (visible in Pan & Read mode when Reference Link enabled) */}
        {effectiveTool === 'PAN_ZOOM' &&
          referenceLinkEnabled &&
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

        {/* 4. Interactive Collapsible Yellow Sticky Notes + Stickers + Text Boxes + Images + Lasso Pill */}
        {vis.textNotes &&
          renderPayload.textNotes
            .filter((note) => {
              const isMin = Boolean(minimizedNoteIds[note.id] ?? note.isMinimized);
              return annotationMarkerEnabled || !isMin;
            })
            .map((note) => {
            const sp = toScreenPt(note.position);
            const isMin = Boolean(minimizedNoteIds[note.id] ?? note.isMinimized);
            return (
              <PdfCollapsibleYellowStickyNote
                key={note.id}
                noteId={note.id}
                text={note.text}
                isMinimized={isMin}
                screenPos={sp}
                interactive={effectiveTool !== 'GLOW_PEN'}
                onOpenEditor={() => {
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
                onToggleMinimized={() => {
                  const nextMin = !isMin;
                  setMinimizedNoteIds((prev) => ({ ...prev, [note.id]: nextMin }));
                  if (annotationsEditable) {
                    onMutatePage(
                      {
                        ...payload,
                        textNotes: payload.textNotes.map((n) =>
                          n.id === note.id ? { ...n, isMinimized: nextMin } : n
                        ),
                      },
                      masks
                    );
                  }
                }}
              />
            );
          })}

        {vis.ink && (renderPayload.canvasObjects?.length ?? 0) > 0 && (
          <PdfCanvasStickersAndTextBoxesOverlay
            canvasObjects={renderPayload.canvasObjects ?? []}
            effectiveTool={effectiveTool}
            annotationsEditable={annotationsEditable}
            normRot={normRot}
            selectedObjectId={selectedCanvasObjId}
            editingTextBoxId={editingTextBoxId}
            stageRef={stageRef}
            onSelectObject={setSelectedCanvasObjId}
            onStartInlineEditTextBox={setEditingTextBoxId}
            onFinishInlineEditTextBox={(targetObj, finalText) => {
              const trimmed = finalText.trim();
              if (!trimmed) {
                onMutatePage(
                  {
                    ...payload,
                    canvasObjects: (payload.canvasObjects ?? []).filter((o) => o.id !== targetObj.id),
                  },
                  masks
                );
              } else {
                onMutatePage(
                  {
                    ...payload,
                    canvasObjects: (payload.canvasObjects ?? []).map((o) =>
                      o.id === targetObj.id ? { ...o, text: trimmed } : o
                    ),
                  },
                  masks
                );
              }
              setEditingTextBoxId(null);
            }}
            onUpdateObject={(updatedObj) => {
              onMutatePage(
                {
                  ...payload,
                  canvasObjects: (payload.canvasObjects ?? []).map((o) =>
                    o.id === updatedObj.id ? updatedObj : o
                  ),
                },
                masks
              );
            }}
            onDeleteObject={(objId) => {
              if (selectedCanvasObjId === objId) setSelectedCanvasObjId(null);
              if (editingTextBoxId === objId) setEditingTextBoxId(null);
              onMutatePage(
                {
                  ...payload,
                  canvasObjects: (payload.canvasObjects ?? []).filter((o) => o.id !== objId),
                },
                masks
              );
            }}
            onEditTextBox={(obj) => {
              setSelectedCanvasObjId(obj.id);
              setEditingTextBoxId(obj.id);
            }}
          />
        )}

        {lassoSelection && !isLassoSelectionEmpty(lassoSelection) && lassoSelection.bounds && (
          <PdfLassoFloatingActionPill
            selection={lassoSelection}
            displayBounds={rotateNormRect(
              {
                ...lassoSelection.bounds,
                x: lassoSelection.bounds.x + lassoDragOffset.x,
                y: lassoSelection.bounds.y + lassoDragOffset.y,
              },
              normRot
            )}
            onCopyText={
              pageTextRuns.length > 0 && lassoSelection.bounds
                ? () => {
                    const extracted = selectPositionedTextInRect(
                      pageTextRuns,
                      lassoSelection.bounds!,
                      0.015
                    ).trim();
                    if (!extracted) {
                      onNotify?.('No selectable text found inside lasso area.');
                      return;
                    }
                    void navigator.clipboard?.writeText(extracted).catch(() => undefined);
                    onNotify?.('Copied text inside lasso selection.');
                  }
                : undefined
            }
            onDuplicate={() => {
              const dup = duplicateLassoSelection(payload, masks, lassoSelection, makeUid);
              onMutatePage(dup.payload, dup.masks);
              setLassoSelection(null);
              onLassoSelectionChanged?.(false);
            }}
            onRecolor={(hex) => {
              const rec = recolorLassoSelection(payload, lassoSelection, hex);
              onMutatePage(rec, masks);
            }}
            onScale={(factor) => {
              const scaled = scaleLassoSelection(payload, masks, lassoSelection, factor);
              if (!scaled.bounds) return;
              onMutatePage(scaled.payload, scaled.masks);
              // Outline follows the scaled geometry (factor may have been limited to stay on the page).
              setLassoSelection({ ...lassoSelection, bounds: scaled.bounds });
            }}
            onStrokeWidth={(factor) => {
              onMutatePage(scaleLassoStrokeWidth(payload, lassoSelection, factor), masks);
            }}
            onDelete={() => {
              const del = deleteLassoSelection(payload, masks, lassoSelection);
              onMutatePage(del.payload, del.masks);
              setLassoSelection(null);
              onLassoSelectionChanged?.(false);
            }}
            onClear={() => {
              setLassoSelection(null);
              onLassoSelectionChanged?.(false);
            }}
          />
        )}

        {/* 5. Interactive Tap-to-Reveal Study Mask Tape Overlay */}
        {vis.masks &&
          renderMasks.map((mask) => {
            const rr = rotateNormRect(mask.rect, normRot);
            return (
              <button
                key={mask.id}
                type="button"
                onPointerDown={(e) => {
                  if (effectiveTool === 'GLOW_PEN') return;
                  if (effectiveTool === 'PAN_ZOOM' || effectiveTool === 'MASK_TAPE') {
                    e.stopPropagation();
                  }
                }}
                onClick={(e) => {
                  if (effectiveTool === 'GLOW_PEN') return;
                  e.stopPropagation();
                  if (!annotationsEditable) return;
                  if (effectiveTool === 'ERASER') {
                    if (revealedMaskPopup?.id === mask.id) setRevealedMaskPopup(null);
                    onMutatePage(
                      payload,
                      masks.filter((m) => m.id !== mask.id)
                    );
                  } else {
                    if (!mask.isRevealed && maskingPenAnswerPopup) {
                      setRevealedMaskPopup(mask);
                    } else if (revealedMaskPopup?.id === mask.id) {
                      setRevealedMaskPopup(null);
                    }
                    onToggleMaskReveal(mask.id);
                  }
                }}
                className={`absolute flex items-center justify-center text-[0.65rem] font-extrabold tracking-wide transition ${
                  effectiveTool === 'GLOW_PEN' ? 'pointer-events-none' : ''
                }`}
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

        {revealedMaskPopup && (
          <div
            data-testid="pdf-mask-answer-popup"
            onPointerDown={(e) => e.stopPropagation()}
            className="absolute top-3 left-1/2 -translate-x-1/2 z-30 flex items-center gap-3 rounded-xl border px-3.5 py-2.5 shadow-2xl max-w-[90%]"
            style={{
              backgroundColor: 'rgba(28, 28, 30, 0.96)',
              borderColor: '#F5B731',
              color: '#F5F5F7',
            }}
          >
            <div className="min-w-0 flex-1">
              <div className="text-[11px] font-bold" style={{ color: '#F5B731' }}>
                Mask Answer Revealed
              </div>
              <div className="text-[13px] font-medium truncate">
                {revealedMaskPopup.label || 'Mask tape revealed'}
              </div>
            </div>
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                onToggleMaskReveal(revealedMaskPopup.id);
                setRevealedMaskPopup(null);
              }}
              className="min-h-[44px] px-3 rounded-lg border text-xs font-bold shrink-0"
              style={{ borderColor: '#F5B731', color: '#F5B731' }}
            >
              Hide
            </button>
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                setRevealedMaskPopup(null);
              }}
              className="min-h-[44px] px-3 rounded-lg border text-xs font-medium shrink-0"
              style={{ borderColor: '#48484A', color: '#F5F5F7' }}
            >
              Close
            </button>
          </div>
        )}

        {/* 6. Independent Answer-Key Cover Sheet Overlay (separate from annotation layers) */}
        {cover.enabled && (
          <div
            data-testid="pdf-studio-cover-sheet"
            className={effectiveTool === 'GLOW_PEN' ? 'pointer-events-none' : undefined}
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
            onPointerDown={(e) => {
              if (effectiveTool === 'GLOW_PEN') return;
              e.stopPropagation();
            }}
          >
            <div
              onPointerDown={(e) => {
                if (effectiveTool === 'GLOW_PEN') return;
                handleCoverDragStart(e);
              }}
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

        {/* 7. Top-most Ephemeral Glow Pen Laser Trails (Rendered above all inserted items, pointer-transparent) */}
        {glowRenderChunks.length > 0 && (
          <svg
            className="pointer-events-none absolute inset-0 w-full h-full z-20"
            viewBox={`0 0 ${svgViewW} ${svgViewH}`}
            data-testid="pdf-glow-pen-layer"
          >
            {glowRenderChunks.map((chunk) => (
              <g key={chunk.key} opacity={chunk.alpha}>
                {!prefersReducedMotion && (
                  <path
                    d={chunk.d}
                    fill="none"
                    stroke={chunk.colorHex}
                    strokeOpacity={0.28}
                    strokeWidth={chunk.baseSw * 2.8}
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  />
                )}
                <path
                  d={chunk.d}
                  fill="none"
                  stroke={chunk.colorHex}
                  strokeOpacity={0.62}
                  strokeWidth={chunk.baseSw * 1.5}
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
                <path
                  d={chunk.d}
                  fill="none"
                  stroke="#FFFFFF"
                  strokeOpacity={0.94}
                  strokeWidth={Math.max(1.5, chunk.baseSw * 0.6)}
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              </g>
            ))}
          </svg>
        )}
      </div>

      {/* Flexcil-style Bottom ~50% Edge-to-Edge Sticky Note Panel (Screenshot_20261214_005250) */}
      {/* [DEPRECATED 2026-12-13] Reason: Replaced centered pop-up sticky note modal with Flexcil bottom ~50% edge-to-edge panel. Restore if: compact floating dialog is needed. */}
      {annotationsEditable && (pendingNotePos || editingNoteId) && (
        <div
          className="fixed inset-0 z-50 flex flex-col justify-end"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.18)' }}
          onClick={handleSaveTextNote}
        >
          <div
            role="dialog"
            aria-modal="true"
            aria-label="Sticky note editor"
            data-testid="pdf-sticky-note-floating-box"
            className="w-full h-[50vh] min-h-[260px] flex flex-col shadow-2xl"
            style={{
              backgroundColor: '#FEF9C3',
              paddingBottom: 'env(safe-area-inset-bottom, 0px)',
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div
              data-testid="pdf-sticky-note-header"
              className="w-full h-12 px-1 flex items-center justify-between shrink-0"
              style={{ backgroundColor: '#FCE38A' }}
            >
              <button
                type="button"
                data-testid="pdf-sticky-note-close-btn"
                onClick={handleSaveTextNote}
                className="min-w-[44px] min-h-[44px] flex items-center justify-center text-gray-800 hover:bg-black/5 rounded-md"
                aria-label="Close sticky note and keep content"
              >
                <X className="w-5 h-5" />
              </button>
              <button
                type="button"
                data-testid="pdf-text-note-delete-btn"
                onClick={() => {
                  if (editingNoteId) {
                    onMutatePage(
                      {
                        ...payload,
                        textNotes: payload.textNotes.filter((n) => n.id !== editingNoteId),
                      },
                      masks
                    );
                  }
                  setPendingNotePos(null);
                  setEditingNoteId(null);
                  setNoteDraftText('');
                }}
                className="min-w-[44px] min-h-[44px] flex items-center justify-center text-red-600 hover:bg-red-500/10 rounded-md"
                aria-label="Delete sticky note"
              >
                <LiddedTrashSvg className="w-[18px] h-[18px]" />
              </button>
            </div>
            <div
              data-testid="pdf-sticky-note-body"
              className="flex-1 w-full px-4 py-3 overflow-y-auto"
              style={{ backgroundColor: '#FEF9C3' }}
            >
              <textarea
                data-testid="pdf-text-note-input"
                autoFocus
                value={noteDraftText}
                onChange={(e) => setNoteDraftText(e.target.value)}
                placeholder="Write a note…"
                className="w-full h-full bg-transparent text-[15px] leading-relaxed text-gray-800 placeholder:text-gray-500/60 resize-none focus:outline-none"
              />
            </div>
          </div>
        </div>
      )}

      {/* Inline Text Box Create / Edit Modal */}
      {annotationsEditable && (pendingTextBoxRect || editingTextBoxObj) && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.48)' }}
          onClick={() => {
            setPendingTextBoxRect(null);
            setEditingTextBoxObj(null);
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
                {editingTextBoxObj ? 'Edit Text Box' : 'Add Text Box'}
              </h4>
              <button
                type="button"
                onClick={() => {
                  setPendingTextBoxRect(null);
                  setEditingTextBoxObj(null);
                }}
                className="min-w-[36px] min-h-[36px] flex items-center justify-center"
                aria-label="Close text box editor"
              >
                <X className="w-4 h-4" style={{ color: colors.muted }} />
              </button>
            </div>
            <textarea
              rows={3}
              autoFocus
              value={textBoxDraftText}
              onChange={(e) => setTextBoxDraftText(e.target.value)}
              placeholder="Enter text box content..."
              className="w-full p-2.5 text-xs border"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            />
            <div className="flex justify-between gap-2">
              {editingTextBoxObj ? (
                <button
                  type="button"
                  onClick={() => {
                    onMutatePage(
                      {
                        ...payload,
                        canvasObjects: (payload.canvasObjects ?? []).filter(
                          (o) => o.id !== editingTextBoxObj.id
                        ),
                      },
                      masks
                    );
                    setEditingTextBoxObj(null);
                    setTextBoxDraftText('');
                  }}
                  className="min-h-[38px] px-3 py-1.5 text-xs font-bold border inline-flex items-center gap-1.5"
                  style={{
                    borderColor: colors.red,
                    color: colors.red,
                    backgroundColor: colors.surfaceVariant,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <LiddedTrashSvg className="w-3.5 h-3.5" />
                  <span>Delete</span>
                </button>
              ) : (
                <span />
              )}
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => {
                    setPendingTextBoxRect(null);
                    setEditingTextBoxObj(null);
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
                  onClick={() => {
                    const trimmed = textBoxDraftText.trim();
                    if (editingTextBoxObj) {
                      if (!trimmed) {
                        onMutatePage(
                          {
                            ...payload,
                            canvasObjects: (payload.canvasObjects ?? []).filter(
                              (o) => o.id !== editingTextBoxObj.id
                            ),
                          },
                          masks
                        );
                      } else {
                        onMutatePage(
                          {
                            ...payload,
                            canvasObjects: (payload.canvasObjects ?? []).map((o) =>
                              o.id === editingTextBoxObj.id ? { ...o, text: trimmed } : o
                            ),
                          },
                          masks
                        );
                      }
                    } else if (pendingTextBoxRect && trimmed) {
                      const created: CanvasObjectAnnotation = {
                        id: makeUid('txt'),
                        kind: 'TEXT_BOX',
                        rect: pendingTextBoxRect,
                        colorHex: activeColorHex,
                        fillColorHex: 'rgba(255,255,255,0.92)',
                        strokeWidthNorm,
                        opacity: 1,
                        lineStyle: 'SOLID',
                        text: trimmed,
                        createdAt: Date.now(),
                      };
                      onMutatePage(
                        {
                          ...payload,
                          canvasObjects: [...(payload.canvasObjects ?? []), created],
                        },
                        masks
                      );
                    }
                    setPendingTextBoxRect(null);
                    setEditingTextBoxObj(null);
                    setTextBoxDraftText('');
                  }}
                  className="min-h-[38px] px-4 py-1.5 text-xs font-extrabold"
                  style={{
                    backgroundColor: colors.teal,
                    color: colors.onAccentText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  Save
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
