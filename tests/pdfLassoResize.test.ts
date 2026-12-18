import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import { scaleLassoSelection, scaleLassoStrokeWidth } from '../src/utils/pdfLassoTransforms';

const near = (a: number, b: number, eps = 1e-6) => assert.ok(Math.abs(a - b) <= eps, `${a} !~ ${b}`);

function sel(over: Record<string, unknown> = {}): any {
  return {
    inkIds: new Set<string>(),
    highlightIds: new Set<string>(),
    textMarkupIds: new Set<string>(),
    shapeIds: new Set<string>(),
    noteIds: new Set<string>(),
    canvasObjectIds: new Set<string>(),
    maskIds: new Set<string>(),
    bounds: null,
    ...over,
  };
}
const stroke = (id: string, w: number, pts: Array<[number, number]>) => ({
  id,
  strokeWidthNorm: w,
  colorHex: '#000',
  points: pts.map(([x, y]) => ({ x, y })),
});
const payload = (over: Record<string, unknown> = {}): any => ({
  inkStrokes: [],
  highlights: [],
  shapes: [],
  textNotes: [],
  textMarkups: [],
  canvasObjects: [],
  ...over,
});
const only = sel({ inkIds: new Set(['a']) });

test('4F-3 Web scaling grows about the centre and leaves unselected strokes alone', () => {
  const p = payload({
    inkStrokes: [stroke('a', 0.004, [[0.4, 0.4], [0.6, 0.6]]), stroke('b', 0.004, [[0.1, 0.1]])],
  });
  const out = scaleLassoSelection(p, [], only, 2);
  const pts = out.payload.inkStrokes[0].points;
  near(pts[0].x, 0.3);
  near(pts[1].y, 0.7);
  assert.deepEqual(out.payload.inkStrokes[1], p.inkStrokes[1]);
  near(out.bounds!.x, 0.3);
  near(out.bounds!.width, 0.4);
});

test('4F-3 Web scaled group stays on the page without distortion', () => {
  const p = payload({ inkStrokes: [stroke('a', 0.004, [[0, 0], [0.4, 0.2]])] });
  const out = scaleLassoSelection(p, [], only, 10);
  const pts = out.payload.inkStrokes[0].points;
  assert.ok(pts.every((q: any) => q.x >= 0 && q.x <= 1 && q.y >= 0 && q.y <= 1));
  near(pts[1].x - pts[0].x, 1);
  near(pts[1].y - pts[0].y, 0.5);
});

test('4F-3 Web shrinking is floored so a selection never collapses to a point', () => {
  const p = payload({ inkStrokes: [stroke('a', 0.004, [[0.2, 0.2], [0.6, 0.6]])] });
  const out = scaleLassoSelection(p, [], only, 0.0001);
  const pts = out.payload.inkStrokes[0].points;
  near(pts[1].x - pts[0].x, 0.02);
});

test('4F-3 Web scaling covers shapes, notes, canvas objects, masks and text markups together', () => {
  const rect = { x: 0.4, y: 0.4, width: 0.1, height: 0.1 };
  const p = payload({
    shapes: [{ id: 's', rect, strokeWidthNorm: 0.004, colorHex: '#000' }],
    textNotes: [{ id: 'n', position: { x: 0.5, y: 0.5 }, text: 't' }],
    canvasObjects: [{ id: 'o', rect, strokeWidthNorm: 0.004 }],
    textMarkups: [
      {
        id: 't',
        rect,
        quads: [{ p1: { x: 0.4, y: 0.4 }, p2: { x: 0.5, y: 0.4 }, p3: { x: 0.5, y: 0.5 }, p4: { x: 0.4, y: 0.5 } }],
        strokeWidthNorm: 0.004,
      },
    ],
  });
  const masks: any[] = [{ id: 'm', rect }];
  const s = sel({
    shapeIds: new Set(['s']),
    noteIds: new Set(['n']),
    canvasObjectIds: new Set(['o']),
    textMarkupIds: new Set(['t']),
    maskIds: new Set(['m']),
  });
  const out = scaleLassoSelection(p, masks, s, 2);
  // group spans 0.4..0.5 (shape/obj/mask/markup) with note at 0.5 -> centre 0.45, so width doubles to 0.2
  near(out.payload.shapes[0].rect.width, 0.2);
  near(out.payload.shapes[0].rect.x, 0.35);
  near(out.payload.canvasObjects[0].rect.width, 0.2);
  near(out.masks[0].rect.width, 0.2);
  near(out.payload.textMarkups[0].quads[0].p3.x, 0.55);
  near(out.payload.textNotes[0].position.x, 0.55);
});

test('4F-3 Web empty selection and bad factors are no-ops', () => {
  const p = payload({ inkStrokes: [stroke('a', 0.004, [[0.4, 0.4], [0.6, 0.6]])] });
  assert.equal(scaleLassoSelection(p, [], sel(), 2).bounds, null);
  assert.equal(scaleLassoSelection(p, [], only, 0).payload, p);
  assert.equal(scaleLassoSelection(p, [], only, NaN).payload, p);
  assert.equal(scaleLassoStrokeWidth(p, only, -1), p);
});

test('4F-3 Web stroke width changes are bounded and never move the wrong way', () => {
  const p = payload({ inkStrokes: [stroke('a', 0.045, [[0.2, 0.2]])] });
  near(scaleLassoStrokeWidth(p, only, 1.25).inkStrokes[0].strokeWidthNorm, 0.05);
  const wide = payload({ inkStrokes: [stroke('a', 0.09, [[0.2, 0.2]])] });
  near(scaleLassoStrokeWidth(wide, only, 1.25).inkStrokes[0].strokeWidthNorm, 0.09);
  const thin = payload({ inkStrokes: [stroke('a', 0.0005, [[0.2, 0.2]])] });
  near(scaleLassoStrokeWidth(thin, only, 0.8).inkStrokes[0].strokeWidthNorm, 0.0005);
  const mid = payload({ inkStrokes: [stroke('a', 0.01, [[0.2, 0.2]])] });
  near(scaleLassoStrokeWidth(mid, only, 0.8).inkStrokes[0].strokeWidthNorm, 0.008);
});

test('4F-3 Web stroke width touches highlights with a width only, never text markups', () => {
  const p = payload({
    highlights: [
      { id: 'h1', strokeWidthNorm: 0.02, colorHex: '#ff0' },
      { id: 'h2', colorHex: '#ff0' },
    ],
    textMarkups: [{ id: 't', quads: [], strokeWidthNorm: 0.004 }],
  });
  const s = sel({ highlightIds: new Set(['h1', 'h2']), textMarkupIds: new Set(['t']) });
  const out = scaleLassoStrokeWidth(p, s, 1.25);
  near(out.highlights[0].strokeWidthNorm!, 0.025);
  assert.equal(out.highlights[1].strokeWidthNorm, undefined);
  assert.equal(out.textMarkups[0].strokeWidthNorm, 0.004);
});

test('4F-3 Web pill exposes accessible resize controls wired through the canvas mutation path', () => {
  const read = (f: string) => fs.readFileSync(path.resolve(process.cwd(), f), 'utf8');
  const objs = read('src/components/pdfstudio/PdfStudioCanvasObjects.tsx');
  for (const id of ['resize-btn', 'shrink-btn', 'grow-btn', 'thinner-btn', 'thicker-btn']) {
    assert.ok(objs.includes(`data-testid="pdf-lasso-${id}"`), id);
  }
  for (const label of ['Resize selection', 'Make selection smaller', 'Make selection larger', 'Thinner strokes', 'Thicker strokes']) {
    assert.ok(objs.includes(`aria-label="${label}"`), label);
  }
  const canvas = read('src/components/pdfstudio/PdfStudioAnnotationCanvas.tsx');
  assert.match(canvas, /scaleLassoSelection\(payload, masks, lassoSelection, factor\)/);
  assert.match(canvas, /onMutatePage\(scaleLassoStrokeWidth\(payload, lassoSelection, factor\), masks\)/);
});
