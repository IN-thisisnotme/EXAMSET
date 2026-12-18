import type {
  NormalizedPoint,
  NormalizedRect,
  ShapeKind,
} from '../types/studyDocs';

export interface RecognizedShapeGeometry {
  shapeKind: ShapeKind;
  rect: NormalizedRect;
  start: NormalizedPoint;
  end: NormalizedPoint;
  controlPoint?: NormalizedPoint;
}

export function snapToStraightLine(points: NormalizedPoint[]): NormalizedPoint[] {
  if (points.length <= 2) return points;
  return [points[0], points[points.length - 1]];
}

export function snapEndpointAngle(
  start: NormalizedPoint,
  end: NormalizedPoint,
  enabled: boolean,
  thresholdDeg = 7
): NormalizedPoint {
  if (!enabled) return end;
  const dx = end.x - start.x;
  const dy = end.y - start.y;
  const len = Math.hypot(dx, dy);
  if (len < 0.008) return end;
  const angleDeg = (Math.atan2(dy, dx) * 180) / Math.PI;
  const snappedDeg = Math.round(angleDeg / 45) * 45;
  if (Math.abs(angleDeg - snappedDeg) > thresholdDeg) return end;
  const rad = (snappedDeg * Math.PI) / 180;
  return {
    x: Math.max(0, Math.min(1, start.x + len * Math.cos(rad))),
    y: Math.max(0, Math.min(1, start.y + len * Math.sin(rad))),
  };
}

export function isScribbleEraseGesture(points: NormalizedPoint[]): boolean {
  if (points.length < 8) return false;
  let minX = Number.POSITIVE_INFINITY;
  let minY = Number.POSITIVE_INFINITY;
  let maxX = Number.NEGATIVE_INFINITY;
  let maxY = Number.NEGATIVE_INFINITY;
  let pathLen = 0;
  for (let i = 0; i < points.length; i++) {
    const p = points[i];
    if (p.x < minX) minX = p.x;
    if (p.y < minY) minY = p.y;
    if (p.x > maxX) maxX = p.x;
    if (p.y > maxY) maxY = p.y;
    if (i > 0) {
      pathLen += Math.hypot(p.x - points[i - 1].x, p.y - points[i - 1].y);
    }
  }
  const diag = Math.hypot(maxX - minX, maxY - minY);
  if (diag < 0.03 || diag > 0.28) return false;
  if (pathLen / diag < 2.2) return false;

  let prevVx = 0;
  let prevVy = 0;
  let reversals = 0;
  for (let i = 1; i < points.length; i++) {
    const vx = points[i].x - points[i - 1].x;
    const vy = points[i].y - points[i - 1].y;
    const segLen = Math.hypot(vx, vy);
    if (segLen < 0.004) continue;
    const nx = vx / segLen;
    const ny = vy / segLen;
    if (prevVx !== 0 || prevVy !== 0) {
      const dot = prevVx * nx + prevVy * ny;
      if (dot < -0.25) reversals++;
    }
    prevVx = nx;
    prevVy = ny;
  }
  return reversals >= 3;
}

/**
 * Exact circle-segment intersection partial eraser: splits an ink or freehand highlight
 * polyline around the circular eraser footprint, returning 0, 1, or 2+ surviving polylines.
 */
export function partialErasePolyline(
  points: NormalizedPoint[],
  center: NormalizedPoint,
  radiusNorm: number
): NormalizedPoint[][] {
  if (points.length < 2) {
    if (
      points.length === 0 ||
      Math.hypot(points[0].x - center.x, points[0].y - center.y) <= radiusNorm
    ) {
      return [];
    }
    return [points];
  }
  const rSq = radiusNorm * radiusNorm;
  const pieces: NormalizedPoint[][] = [];
  let currentPiece: NormalizedPoint[] = [];

  const appendPt = (pt: NormalizedPoint) => {
    const last = currentPiece[currentPiece.length - 1];
    if (!last || Math.hypot(pt.x - last.x, pt.y - last.y) > 1e-5) {
      currentPiece.push(pt);
    }
  };

  const flushPiece = () => {
    if (currentPiece.length >= 2) {
      pieces.push(currentPiece);
    }
    currentPiece = [];
  };

  for (let i = 0; i < points.length - 1; i++) {
    const a = points[i];
    const b = points[i + 1];
    const dx = b.x - a.x;
    const dy = b.y - a.y;
    const segLenSq = dx * dx + dy * dy;
    if (segLenSq <= 1e-10) continue;

    const fx = a.x - center.x;
    const fy = a.y - center.y;
    const bCoef = 2 * (fx * dx + fy * dy);
    const cCoef = fx * fx + fy * fy - rSq;
    const disc = bCoef * bCoef - 4 * segLenSq * cCoef;

    if (disc <= 0) {
      const mx = fx + dx * 0.5;
      const my = fy + dy * 0.5;
      if (mx * mx + my * my > rSq) {
        appendPt(a);
        appendPt(b);
      } else {
        flushPiece();
      }
      continue;
    }

    const sqrtDisc = Math.sqrt(disc);
    const tEnter = (-bCoef - sqrtDisc) / (2 * segLenSq);
    const tExit = (-bCoef + sqrtDisc) / (2 * segLenSq);
    const clEnter = Math.max(0, Math.min(1, tEnter));
    const clExit = Math.max(0, Math.min(1, tExit));

    if (tExit <= 0 || tEnter >= 1) {
      appendPt(a);
      appendPt(b);
    } else if (tEnter <= 0 && tExit >= 1) {
      flushPiece();
    } else if (tEnter > 0 && tExit < 1) {
      appendPt(a);
      appendPt({ x: a.x + dx * clEnter, y: a.y + dy * clEnter });
      flushPiece();
      appendPt({ x: a.x + dx * clExit, y: a.y + dy * clExit });
      appendPt(b);
    } else if (tEnter > 0) {
      appendPt(a);
      appendPt({ x: a.x + dx * clEnter, y: a.y + dy * clEnter });
      flushPiece();
    } else {
      flushPiece();
      appendPt({ x: a.x + dx * clExit, y: a.y + dy * clExit });
      appendPt(b);
    }
  }
  flushPiece();
  return pieces;
}

// [DEPRECATED 2026-12-14] Reason: RDP vertex count + fillRatio heuristics misread closed strokes with a duplicated/overshot closing vertex (turning rectangles into pentagons) and rounded shapes; replaced by overshoot trimming + arc-length contour corner verifier matching Android PdfStudioCanvasMath.kt. Restore only if vertex-reduction fallback is explicitly required.
// function rdpSimplify(points: NormalizedPoint[], epsilon: number): NormalizedPoint[] {
//   if (points.length < 3) return points;
//   let maxDist = 0;
//   let index = 0;
//   const start = points[0];
//   const end = points[points.length - 1];
//   const dx = end.x - start.x;
//   const dy = end.y - start.y;
//   const len = Math.max(1e-6, Math.hypot(dx, dy));
//   for (let i = 1; i < points.length - 1; i++) {
//     const pt = points[i];
//     const d = Math.abs(dy * pt.x - dx * pt.y + end.x * start.y - end.y * start.x) / len;
//     if (d > maxDist) {
//       maxDist = d;
//       index = i;
//     }
//   }
//   if (maxDist > epsilon) {
//     const left = rdpSimplify(points.slice(0, index + 1), epsilon);
//     const right = rdpSimplify(points.slice(index), epsilon);
//     return [...left.slice(0, -1), ...right];
//   }
//   return [start, end];
// }

function detectArrow(
  clean: NormalizedPoint[]
): { tip: NormalizedPoint; tail: NormalizedPoint[] } | null {
  if (clean.length < 6) return null;
  const start = clean[0];
  let tipIdx = 0;
  let tipDist = 0;
  for (let i = 0; i < clean.length; i++) {
    const p = clean[i];
    const d = Math.hypot(p.x - start.x, p.y - start.y);
    if (d > tipDist) {
      tipDist = d;
      tipIdx = i;
    }
  }
  if (tipDist < 0.06 || tipIdx < 2 || tipIdx > clean.length - 3) return null;
  let shaftLen = 0;
  for (let i = 1; i <= tipIdx; i++) {
    shaftLen += Math.hypot(clean[i].x - clean[i - 1].x, clean[i].y - clean[i - 1].y);
  }
  if (tipDist / Math.max(shaftLen, 1e-4) < 0.85) return null;
  const tip = clean[tipIdx];
  const tail = clean.slice(tipIdx);
  let tailLen = 0;
  for (let i = 1; i < tail.length; i++) {
    tailLen += Math.hypot(tail[i].x - tail[i - 1].x, tail[i].y - tail[i - 1].y);
  }
  if (tailLen < tipDist * 0.2 || tailLen > tipDist * 1.8) return null;
  if (tail.some((p) => Math.hypot(p.x - tip.x, p.y - tip.y) > tipDist * 0.5)) return null;
  // The hook must double back (not continue gently past the shaft).
  const last = clean[clean.length - 1];
  const shaftDirX = tip.x - start.x;
  const shaftDirY = tip.y - start.y;
  const hookDirX = last.x - tip.x;
  const hookDirY = last.y - tip.y;
  const dot = shaftDirX * hookDirX + shaftDirY * hookDirY;
  if (dot > 0) return null;
  return { tip, tail };
}

function segmentCrossingParamOnSecond(
  a: NormalizedPoint,
  b: NormalizedPoint,
  c: NormalizedPoint,
  d: NormalizedPoint
): number | null {
  const rx = b.x - a.x;
  const ry = b.y - a.y;
  const sx = d.x - c.x;
  const sy = d.y - c.y;
  const den = rx * sy - ry * sx;
  if (Math.abs(den) < 1e-12) return null;
  const t = ((c.x - a.x) * sy - (c.y - a.y) * sx) / den;
  const u = ((c.x - a.x) * ry - (c.y - a.y) * rx) / den;
  return t >= 0 && t <= 1 && u >= 0 && u <= 1 ? u : null;
}

/**
 * Cuts the overshoot tail of a closed stroke: when a late segment crosses an early one,
 * only the loop between the crossing points is kept. Returns input unchanged if nothing crosses.
 */
export function trimClosedStrokeOvershoot(points: NormalizedPoint[]): NormalizedPoint[] {
  const n = points.length;
  if (n < 8) return points;
  const maxLate = Math.max(3, Math.floor(n * 0.35));
  const maxEarly = Math.floor(n * 0.35);
  let i = n - 2;
  const lastI = n - 2 - maxLate;
  while (i > lastI && i >= 1) {
    for (let j = 0; j < maxEarly; j++) {
      if (j + 1 >= i) continue;
      const u = segmentCrossingParamOnSecond(points[i], points[i + 1], points[j], points[j + 1]);
      if (u === null) continue;
      const a = points[j];
      const b = points[j + 1];
      const ip: NormalizedPoint = { x: a.x + (b.x - a.x) * u, y: a.y + (b.y - a.y) * u };
      return [ip, ...points.slice(j + 1, i + 1), ip];
    }
    i--;
  }
  return points;
}

function extractResampledContourCorners(points: NormalizedPoint[]): {
  sx: number[];
  sy: number[];
  corners: number[];
} | null {
  if (points.length < 3) return null;
  const ring = [...points, points[0]];
  const cum = new Array<number>(ring.length).fill(0);
  for (let i = 1; i < ring.length; i++) {
    cum[i] = cum[i - 1] + Math.hypot(ring[i].x - ring[i - 1].x, ring[i].y - ring[i - 1].y);
  }
  const total = cum[cum.length - 1];
  if (total < 1e-4) return null;
  const n = 72;
  const sx = new Array<number>(n);
  const sy = new Array<number>(n);
  let seg = 1;
  for (let i = 0; i < n; i++) {
    const target = (total * i) / n;
    while (seg < ring.length - 1 && cum[seg] < target) seg++;
    const segLen = Math.max(1e-6, cum[seg] - cum[seg - 1]);
    const t = Math.max(0, Math.min(1, (target - cum[seg - 1]) / segLen));
    sx[i] = ring[seg - 1].x + (ring[seg].x - ring[seg - 1].x) * t;
    sy[i] = ring[seg - 1].y + (ring[seg].y - ring[seg - 1].y) * t;
  }
  const k = 5;
  const turn = new Array<number>(n);
  for (let i = 0; i < n; i++) {
    const a = (i - k + n) % n;
    const c = (i + k) % n;
    const v1x = sx[i] - sx[a];
    const v1y = sy[i] - sy[a];
    const v2x = sx[c] - sx[i];
    const v2y = sy[c] - sy[i];
    const cross = v1x * v2y - v1y * v2x;
    const dot = v1x * v2x + v1y * v2y;
    turn[i] = Math.abs((Math.atan2(cross, dot) * 180) / Math.PI);
  }
  const accepted: number[] = [];
  const candidates = turn
    .map((deg, idx) => ({ deg, idx }))
    .filter((entry) => entry.deg >= 52)
    .sort((a, b) => b.deg - a.deg);
  for (const { idx } of candidates) {
    const farEnough = accepted.every((other) => {
      const d = Math.abs(idx - other);
      return Math.min(d, n - d) >= 8;
    });
    if (farEnough) accepted.push(idx);
  }
  accepted.sort((a, b) => a - b);
  return { sx, sy, corners: accepted };
}

/** Counts sharp corners on a closed stroke via turning angle over an evenly resampled contour. */
export function countClosedStrokeCorners(points: NormalizedPoint[]): number {
  const res = extractResampledContourCorners(points);
  return res ? res.corners.length : 0;
}

/**
 * Classifies a closed stroke as CIRCLE / TRIANGLE / RECT / PENTAGON.
 * Corner counting proposes a polygon; the proposal is accepted only when the contour hugs
 * the polygon edges (mean deviation <= 5% of diagonal), otherwise it falls back to CIRCLE.
 */
export function classifyClosedStroke(points: NormalizedPoint[]): ShapeKind {
  const loop = trimClosedStrokeOvershoot(points);
  const res = extractResampledContourCorners(loop);
  if (!res) return 'CIRCLE';
  const { sx, sy, corners } = res;
  if (corners.length < 3 || corners.length > 5) return 'CIRCLE';

  const n = sx.length;
  const minX = Math.min(...sx);
  const maxX = Math.max(...sx);
  const minY = Math.min(...sy);
  const maxY = Math.max(...sy);
  const diag = Math.max(1e-4, Math.hypot(maxX - minX, maxY - minY));

  let devSum = 0;
  for (let i = 0; i < n; i++) {
    let best = Number.POSITIVE_INFINITY;
    for (let e = 0; e < corners.length; e++) {
      const a = corners[e];
      const b = corners[(e + 1) % corners.length];
      const dx = sx[b] - sx[a];
      const dy = sy[b] - sy[a];
      const l2 = dx * dx + dy * dy;
      const t =
        l2 <= 0 ? 0 : Math.max(0, Math.min(1, ((sx[i] - sx[a]) * dx + (sy[i] - sy[a]) * dy) / l2));
      best = Math.min(best, Math.hypot(sx[i] - (sx[a] + dx * t), sy[i] - (sy[a] + dy * t)));
    }
    devSum += best;
  }
  if (devSum / n / diag > 0.05) return 'CIRCLE';
  if (corners.length === 3) return 'TRIANGLE';
  if (corners.length === 4) return 'RECT';
  return 'PENTAGON';
}

export function recognizeAutoShape(points: NormalizedPoint[]): RecognizedShapeGeometry {
  const clean =
    points.length >= 2
      ? points
      : [
          { x: 0.2, y: 0.2 },
          { x: 0.3, y: 0.3 },
        ];
  let minX = Number.POSITIVE_INFINITY;
  let minY = Number.POSITIVE_INFINITY;
  let maxX = Number.NEGATIVE_INFINITY;
  let maxY = Number.NEGATIVE_INFINITY;
  let pathLen = 0;

  for (let i = 0; i < clean.length; i++) {
    const p = clean[i];
    minX = Math.min(minX, p.x);
    minY = Math.min(minY, p.y);
    maxX = Math.max(maxX, p.x);
    maxY = Math.max(maxY, p.y);
    if (i > 0) {
      pathLen += Math.hypot(p.x - clean[i - 1].x, p.y - clean[i - 1].y);
    }
  }

  const boxW = Math.max(0.012, maxX - minX);
  const boxH = Math.max(0.012, maxY - minY);
  const bbox: NormalizedRect = {
    x: Math.max(0, Math.min(1, minX)),
    y: Math.max(0, Math.min(1, minY)),
    width: boxW,
    height: boxH,
  };
  const diag = Math.max(0.02, Math.hypot(boxW, boxH));

  const pStart = clean[0];
  const pEnd = clean[clean.length - 1];
  const endGap = Math.hypot(pEnd.x - pStart.x, pEnd.y - pStart.y);
  const isClosed =
    clean.length >= 5 && endGap <= Math.max(0.045, diag * 0.42) && pathLen >= diag * 1.4;

  if (!isClosed) {
    const chordLen = Math.max(0.001, endGap);
    const arrowMatch = detectArrow(clean);
    if (arrowMatch) {
      const { tip } = arrowMatch;
      const arrowRect: NormalizedRect = {
        x: Math.max(0, Math.min(1, Math.min(pStart.x, tip.x))),
        y: Math.max(0, Math.min(1, Math.min(pStart.y, tip.y))),
        width: Math.max(0.012, Math.abs(tip.x - pStart.x)),
        height: Math.max(0.012, Math.abs(tip.y - pStart.y)),
      };
      return {
        shapeKind: 'ARROW',
        rect: arrowRect,
        start: pStart,
        end: tip,
      };
    }

    let maxPerp = 0;
    let maxPerpPt = clean[Math.floor(clean.length / 2)];
    for (const pt of clean) {
      const perp =
        Math.abs(
          (pEnd.y - pStart.y) * pt.x -
            (pEnd.x - pStart.x) * pt.y +
            pEnd.x * pStart.y -
            pEnd.y * pStart.x
        ) / chordLen;
      if (perp > maxPerp) {
        maxPerp = perp;
        maxPerpPt = pt;
      }
    }
    const straightness = chordLen / Math.max(pathLen, chordLen);
    if (straightness >= 0.88 && maxPerp <= diag * 0.09) {
      const dx = Math.abs(pEnd.x - pStart.x);
      const dy = Math.abs(pEnd.y - pStart.y);
      if (dx >= 0.05 && dy <= dx * 0.105) {
        const baseY = Math.max(0, Math.min(1, (pStart.y + pEnd.y) * 0.5));
        return {
          shapeKind: 'UNDERLINE',
          rect: bbox,
          start: { x: pStart.x, y: baseY },
          end: { x: pEnd.x, y: baseY },
        };
      }
      return { shapeKind: 'STRAIGHT_LINE', rect: bbox, start: pStart, end: pEnd };
    }
    const midX = (pStart.x + pEnd.x) * 0.5;
    const midY = (pStart.y + pEnd.y) * 0.5;
    const ctrlX = Math.max(0, Math.min(1, midX + (maxPerpPt.x - midX) * 2));
    const ctrlY = Math.max(0, Math.min(1, midY + (maxPerpPt.y - midY) * 2));
    return {
      shapeKind: 'CURVE_LINE',
      rect: bbox,
      start: pStart,
      end: pEnd,
      controlPoint: { x: ctrlX, y: ctrlY },
    };
  }

  const shapeKind = classifyClosedStroke(clean);
  return {
    shapeKind,
    rect: bbox,
    start: { x: bbox.x, y: bbox.y },
    end: { x: bbox.x + bbox.width, y: bbox.y + bbox.height },
  };
}

export function pointInPolygon(pt: NormalizedPoint, poly: NormalizedPoint[]): boolean {
  if (poly.length < 3) return false;
  let inside = false;
  for (let i = 0, j = poly.length - 1; i < poly.length; j = i++) {
    const xi = poly[i].x;
    const yi = poly[i].y;
    const xj = poly[j].x;
    const yj = poly[j].y;
    const denom = Math.abs(yj - yi) < 1e-7 ? 1e-7 : yj - yi;
    const intersect = yi > pt.y !== yj > pt.y && pt.x < ((xj - xi) * (pt.y - yi)) / denom + xi;
    if (intersect) inside = !inside;
  }
  return inside;
}

export function polylineIntersectsPolygon(
  points: NormalizedPoint[],
  poly: NormalizedPoint[]
): boolean {
  if (poly.length < 3 || points.length === 0) return false;
  return points.some((pt) => pointInPolygon(pt, poly));
}

export function rectIntersectsPolygon(rect: NormalizedRect, poly: NormalizedPoint[]): boolean {
  if (poly.length < 3) return false;
  const corners: NormalizedPoint[] = [
    { x: rect.x, y: rect.y },
    { x: rect.x + rect.width, y: rect.y },
    { x: rect.x, y: rect.y + rect.height },
    { x: rect.x + rect.width, y: rect.y + rect.height },
    { x: rect.x + rect.width * 0.5, y: rect.y + rect.height * 0.5 },
  ];
  if (corners.some((c) => pointInPolygon(c, poly))) return true;
  return poly.some(
    (p) => p.x >= rect.x && p.x <= rect.x + rect.width && p.y >= rect.y && p.y <= rect.y + rect.height
  );
}
