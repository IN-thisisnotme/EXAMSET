import test from 'node:test';
import assert from 'node:assert/strict';

import {
  partialErasePolyline,
  pointInPolygon,
  polylineIntersectsPolygon,
  recognizeAutoShape,
  rectIntersectsPolygon,
  snapToStraightLine,
} from '../src/utils/pdfCanvasMath';
import {
  computeLassoSelection,
  deleteLassoSelection,
  duplicateLassoSelection,
  getLassoTotalCount,
  recolorLassoSelection,
  translateLassoSelection,
} from '../src/components/pdfstudio/PdfStudioCanvasObjects';
import type { MaskTapeBox, PageAnnotationsPayload } from '../src/types/studyDocs';

test('Phase 5A snapToStraightLine collapses multi-point stroke to endpoints', () => {
  const snapped = snapToStraightLine([
    { x: 0.1, y: 0.2 },
    { x: 0.4, y: 0.26 },
    { x: 0.7, y: 0.19 },
    { x: 0.9, y: 0.2 },
  ]);
  assert.equal(snapped.length, 2);
  assert.deepEqual(snapped[0], { x: 0.1, y: 0.2 });
  assert.deepEqual(snapped[1], { x: 0.9, y: 0.2 });
});

test('Phase 5A partialErasePolyline splits a stroke cleanly around circular eraser hole', () => {
  const pieces = partialErasePolyline(
    [
      { x: 0.1, y: 0.5 },
      { x: 0.9, y: 0.5 },
    ],
    { x: 0.5, y: 0.5 },
    0.08
  );
  assert.equal(pieces.length, 2);
  assert.ok(Math.abs(pieces[0][0].x - 0.1) < 0.002);
  assert.ok(Math.abs(pieces[0][pieces[0].length - 1].x - 0.42) < 0.005);
  assert.ok(Math.abs(pieces[1][0].x - 0.58) < 0.005);
  assert.ok(Math.abs(pieces[1][pieces[1].length - 1].x - 0.9) < 0.002);
});

test('Phase 5A recognizeAutoShape distinguishes Circle, Triangle, Rect, Straight, and Curve lines', () => {
  const circlePts = Array.from({ length: 37 }, (_, i) => {
    const a = (i * 2 * Math.PI) / 36;
    return { x: 0.5 + 0.15 * Math.cos(a), y: 0.5 + 0.15 * Math.sin(a) };
  });
  assert.equal(recognizeAutoShape(circlePts).shapeKind, 'CIRCLE');

  const triPts = [
    { x: 0.5, y: 0.2 },
    { x: 0.6, y: 0.35 },
    { x: 0.7, y: 0.5 },
    { x: 0.5, y: 0.5 },
    { x: 0.3, y: 0.5 },
    { x: 0.4, y: 0.35 },
    { x: 0.5, y: 0.2 },
  ];
  assert.equal(recognizeAutoShape(triPts).shapeKind, 'TRIANGLE');

  const rectPts = [
    { x: 0.2, y: 0.2 },
    { x: 0.4, y: 0.2 },
    { x: 0.6, y: 0.2 },
    { x: 0.6, y: 0.5 },
    { x: 0.4, y: 0.5 },
    { x: 0.2, y: 0.5 },
    { x: 0.2, y: 0.35 },
    { x: 0.2, y: 0.2 },
  ];
  assert.equal(recognizeAutoShape(rectPts).shapeKind, 'RECT');

  const pentPts = Array.from({ length: 6 }, (_, i) => {
    const a = -Math.PI / 2 + (i * 2 * Math.PI) / 5;
    return { x: 0.5 + 0.2 * Math.cos(a), y: 0.5 + 0.2 * Math.sin(a) };
  });
  assert.equal(recognizeAutoShape(pentPts).shapeKind, 'PENTAGON');

  // Straight Line (diagonal so it does not trigger flat-horizontal UNDERLINE snapping)
  const straightPts = [
    { x: 0.1, y: 0.2 },
    { x: 0.3, y: 0.3 },
    { x: 0.5, y: 0.4 },
    { x: 0.7, y: 0.5 },
  ];
  assert.equal(recognizeAutoShape(straightPts).shapeKind, 'STRAIGHT_LINE');

  // Flat Horizontal Underline
  const underlinePts = [
    { x: 0.1, y: 0.2 },
    { x: 0.3, y: 0.2 },
    { x: 0.65, y: 0.2 },
    { x: 0.9, y: 0.2 },
  ];
  const underlineGeo = recognizeAutoShape(underlinePts);
  assert.equal(underlineGeo.shapeKind, 'UNDERLINE');
  assert.ok(Math.abs(underlineGeo.start.y - 0.2) < 0.001);
  assert.ok(Math.abs(underlineGeo.end.y - 0.2) < 0.001);

  // Arrow (straight shaft + double-back hook at tip)
  const arrowPts = [
    { x: 0.15, y: 0.5 },
    { x: 0.3, y: 0.5 },
    { x: 0.45, y: 0.5 },
    { x: 0.65, y: 0.5 },
    { x: 0.58, y: 0.44 },
    { x: 0.56, y: 0.42 },
  ];
  const arrowGeo = recognizeAutoShape(arrowPts);
  assert.equal(arrowGeo.shapeKind, 'ARROW');
  assert.ok(Math.abs(arrowGeo.end.x - 0.65) < 0.001);

  const curvePts = [
    { x: 0.1, y: 0.6 },
    { x: 0.3, y: 0.35 },
    { x: 0.5, y: 0.25 },
    { x: 0.7, y: 0.35 },
    { x: 0.9, y: 0.6 },
  ];
  const curve = recognizeAutoShape(curvePts);
  assert.equal(curve.shapeKind, 'CURVE_LINE');
  assert.ok(curve.controlPoint);
});

function edgePoints(vs: Array<[number, number]>, perEdge = 30) {
  const out: Array<{ x: number; y: number }> = [];
  const ring = [...vs, vs[0]];
  for (let e = 0; e < ring.length - 1; e++) {
    const [ax, ay] = ring[e];
    const [bx, by] = ring[e + 1];
    for (let i = 0; i < perEdge; i++) {
      const t = i / perEdge;
      out.push({ x: ax + (bx - ax) * t, y: ay + (by - ay) * t });
    }
  }
  return out;
}

test('Chunk 4C-3 recognizeAutoShape keeps overshoot RECT, SQUARE, TRIANGLE and rounded CIRCLE accurate', () => {
  const rect = edgePoints([
    [0.3, 0.3],
    [0.6, 0.3],
    [0.6, 0.5],
    [0.3, 0.5],
  ]);
  assert.equal(recognizeAutoShape([...rect, ...rect.slice(0, 8)]).shapeKind, 'RECT');

  const square = edgePoints([
    [0.3, 0.3],
    [0.5, 0.3],
    [0.5, 0.5],
    [0.3, 0.5],
  ]);
  assert.equal(recognizeAutoShape([...square, ...square.slice(0, 8)]).shapeKind, 'RECT');

  const tri = edgePoints([
    [0.4, 0.3],
    [0.55, 0.55],
    [0.25, 0.55],
  ]);
  assert.equal(recognizeAutoShape([...tri, ...tri.slice(0, 8)]).shapeKind, 'TRIANGLE');

  // Heavily rounded squircle stays CIRCLE via contour edge-deviation check
  const roundedClosed = Array.from({ length: 49 }, (_, i) => {
    const a = (i * 2 * Math.PI) / 48;
    const rx = 0.14 * Math.sign(Math.cos(a)) * Math.pow(Math.abs(Math.cos(a)), 0.75);
    const ry = 0.14 * Math.sign(Math.sin(a)) * Math.pow(Math.abs(Math.sin(a)), 0.75);
    return { x: 0.5 + rx, y: 0.5 + ry };
  });
  assert.equal(recognizeAutoShape(roundedClosed).shapeKind, 'CIRCLE');
});

test('Phase 5B Lasso selection supports translate, duplicate, recolor, and delete', () => {
  const payload: PageAnnotationsPayload = {
    inkStrokes: [
      {
        id: 'ink_in',
        colorHex: '#000000',
        strokeWidthNorm: 0.003,
        points: [
          { x: 0.25, y: 0.25 },
          { x: 0.35, y: 0.35 },
        ],
        createdAt: 1,
      },
      {
        id: 'ink_out',
        colorHex: '#000000',
        strokeWidthNorm: 0.003,
        points: [
          { x: 0.85, y: 0.85 },
          { x: 0.92, y: 0.92 },
        ],
        createdAt: 2,
      },
    ],
    highlights: [
      {
        id: 'hl_in',
        kind: 'BOX',
        colorHex: '#FFFF00',
        opacity: 0.34,
        rect: { x: 0.22, y: 0.22, width: 0.1, height: 0.05 },
        createdAt: 3,
      },
    ],
    shapes: [
      {
        id: 'sh_in',
        shape: 'RECT',
        rect: { x: 0.3, y: 0.3, width: 0.1, height: 0.1 },
        colorHex: '#000000',
        strokeWidthNorm: 0.003,
        createdAt: 4,
      },
    ],
    textNotes: [
      {
        id: 'note_in',
        position: { x: 0.32, y: 0.32 },
        text: 'Sticky',
        colorHex: '#FEF08A',
        isMinimized: true,
        createdAt: 5,
      },
    ],
    canvasObjects: [
      {
        id: 'stk_in',
        kind: 'STICKER',
        rect: { x: 0.26, y: 0.26, width: 0.08, height: 0.05 },
        colorHex: '#FFC244',
        strokeWidthNorm: 0.003,
        opacity: 1,
        lineStyle: 'SOLID',
        assetRef: 'STAR',
        createdAt: 6,
      },
    ],
  };
  const masks: MaskTapeBox[] = [
    {
      id: 'mask_in',
      rect: { x: 0.28, y: 0.28, width: 0.06, height: 0.04 },
      label: 'M1',
      colorHex: '#0F172A',
      isRevealed: false,
      createdAt: 7,
    },
  ];
  const poly = [
    { x: 0.15, y: 0.15 },
    { x: 0.55, y: 0.15 },
    { x: 0.55, y: 0.55 },
    { x: 0.15, y: 0.55 },
  ];

  assert.equal(pointInPolygon({ x: 0.32, y: 0.32 }, poly), true);
  assert.equal(polylineIntersectsPolygon(payload.inkStrokes[0].points, poly), true);
  assert.equal(rectIntersectsPolygon(payload.shapes[0].rect, poly), true);

  const sel = computeLassoSelection(poly, payload, masks);
  assert.equal(getLassoTotalCount(sel), 6);

  const translated = translateLassoSelection(payload, masks, sel, 0.1, 0.1);
  assert.ok(Math.abs(translated.payload.inkStrokes[0].points[0].x - 0.35) < 0.001);
  assert.ok(Math.abs(translated.payload.inkStrokes[1].points[0].x - 0.85) < 0.001);

  let n = 0;
  const duplicated = duplicateLassoSelection(payload, masks, sel, (p) => `${p}_d_${++n}`);
  assert.equal(duplicated.payload.inkStrokes.length, 3);
  assert.equal(duplicated.payload.canvasObjects?.length, 2);
  assert.equal(duplicated.masks.length, 2);

  const recolored = recolorLassoSelection(payload, sel, '#DC2626');
  assert.equal(recolored.inkStrokes[0].colorHex, '#DC2626');
  assert.equal(recolored.inkStrokes[1].colorHex, '#000000');

  const deleted = deleteLassoSelection(payload, masks, sel);
  assert.equal(deleted.payload.inkStrokes.length, 1);
  assert.equal(deleted.payload.inkStrokes[0].id, 'ink_out');
  assert.equal(deleted.payload.canvasObjects?.length, 0);
  assert.equal(deleted.masks.length, 0);
});
