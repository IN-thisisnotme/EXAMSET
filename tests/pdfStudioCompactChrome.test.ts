import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import {
  COMPACT_TOOLBAR_CELL_PX,
  COMPACT_TOOLBAR_CROSS_AXIS_PX,
  MIN_ACCESSIBLE_TARGET_PX,
  TAB_CAPSULE_HEIGHT_PX,
  TAB_HIT_SLOP_PX,
  TAB_STRIP_BUTTON_WIDTH_PX,
  TAB_STRIP_HEIGHT_PX,
  TOP_COMMAND_BAR_BUTTON_WIDTH_PX,
  TOP_COMMAND_BAR_HEIGHT_PX,
} from '../src/utils/pdfStudioChromeMetrics';
import {
  FLOATING_TOOLBAR_CROSS_AXIS_DP,
  FLOATING_TOOLBAR_FIXED_CELL_DP,
  resolveResponsiveFloatingToolbarMetrics,
} from '../src/types/studyDocs';

function readProjectFile(relPath: string): string {
  return fs.readFileSync(path.resolve(process.cwd(), relPath), 'utf8');
}

/** Source of one exported component, up to the next top-level export. */
function sliceComponent(src: string, startNeedle: string, endNeedle?: string): string {
  const a = src.indexOf(startNeedle);
  assert.ok(a >= 0, startNeedle);
  const b = endNeedle ? src.indexOf(endNeedle, a + 1) : src.length;
  assert.ok(b > a, endNeedle ?? 'end');
  return src.slice(a, b);
}

const TAB_STRIP_SRC = 'src/components/pdfstudio/PdfStudioTabStrip.tsx';

test('Chunk 4C-4 (Web): compact metrics match the Android retune (36 / 34 / 40x30)', () => {
  assert.equal(TOP_COMMAND_BAR_HEIGHT_PX, 36);
  assert.equal(TOP_COMMAND_BAR_BUTTON_WIDTH_PX, 40);
  assert.equal(TAB_STRIP_HEIGHT_PX, 34);
  assert.equal(TAB_STRIP_BUTTON_WIDTH_PX, 36);
  assert.equal(COMPACT_TOOLBAR_CROSS_AXIS_PX, 40);
  assert.equal(COMPACT_TOOLBAR_CELL_PX, 30);
  assert.equal(FLOATING_TOOLBAR_CROSS_AXIS_DP, COMPACT_TOOLBAR_CROSS_AXIS_PX);
  assert.equal(FLOATING_TOOLBAR_FIXED_CELL_DP, COMPACT_TOOLBAR_CELL_PX);
});

test('Chunk 4C-4 (Web): every compact hit size stays above the 24px WCAG 2.2 AA minimum', () => {
  for (const px of [
    TOP_COMMAND_BAR_HEIGHT_PX,
    TOP_COMMAND_BAR_BUTTON_WIDTH_PX,
    TAB_STRIP_HEIGHT_PX,
    TAB_STRIP_BUTTON_WIDTH_PX,
    COMPACT_TOOLBAR_CROSS_AXIS_PX,
    COMPACT_TOOLBAR_CELL_PX,
  ]) {
    assert.ok(px >= MIN_ACCESSIBLE_TARGET_PX, String(px));
  }
});

test('Chunk 4C-4 (Web): tab capsule fits inside the strip with an even hit-slop corridor', () => {
  assert.equal(TAB_HIT_SLOP_PX, 3);
  assert.equal(TAB_CAPSULE_HEIGHT_PX + 2 * TAB_HIT_SLOP_PX, TAB_STRIP_HEIGHT_PX);
});

test('Chunk 4C-4 (Web): toolbar tiers below desktop use the compact 40x30 cell', () => {
  const phone = resolveResponsiveFloatingToolbarMetrics({ stageWidthPx: 390, stageHeightPx: 700 });
  const tablet = resolveResponsiveFloatingToolbarMetrics({ stageWidthPx: 900, stageHeightPx: 700 });
  const compactPreset = resolveResponsiveFloatingToolbarMetrics({
    stageWidthPx: 1400,
    stageHeightPx: 800,
    sizePreset: 'COMPACT',
  });
  for (const m of [phone, tablet, compactPreset]) {
    assert.equal(m.crossAxisPx, 40);
    assert.equal(m.cellMainPx, 30);
    assert.equal(m.cornerRadiusPx, 11);
    assert.equal(m.iconSizePx, 20);
  }
});

test('Chunk 4C-4 (Web): desktop tier and the explicit Large preset keep their roomier sizes', () => {
  const desktop = resolveResponsiveFloatingToolbarMetrics({ stageWidthPx: 1400, stageHeightPx: 800 });
  const large = resolveResponsiveFloatingToolbarMetrics({
    stageWidthPx: 900,
    stageHeightPx: 700,
    sizePreset: 'LARGE',
  });
  assert.equal(desktop.crossAxisPx, 58);
  assert.equal(desktop.cellMainPx, 48);
  assert.equal(large.crossAxisPx, 60);
  assert.equal(large.cellMainPx, 50);
});

test('Chunk 4C-4 (Web): the pen glyph highlight box still fits inside the 30px cell', () => {
  const m = resolveResponsiveFloatingToolbarMetrics({ stageWidthPx: 390, stageHeightPx: 700 });
  const highlightBoxPx = Math.min(m.cellMainPx - 4, m.iconSizePx + 8);
  assert.ok(highlightBoxPx <= m.cellMainPx);
  assert.ok(highlightBoxPx >= MIN_ACCESSIBLE_TARGET_PX - 4);
});

test('Chunk 4C-4 (Web): top command bar uses 36px height and 40x36 buttons with no 44px classes left', () => {
  const src = readProjectFile(TAB_STRIP_SRC);
  const top = sliceComponent(src, 'export const PdfStudioTopCommandBar', 'export const PdfStudioDocumentTabStrip');
  assert.match(top, /h-\[36px\] min-h-\[36px\]/);
  assert.equal((top.match(/min-w-\[40px\] h-\[36px\]/g) ?? []).length, 11);
  assert.equal(/\[44px\]/.test(top), false);
  assert.ok(top.includes('data-testid="pdf-top-command-bar"'));
});

test('Chunk 4C-4 (Web): tab strip uses 34px height, 36x34 buttons, 28px capsule and 3px hit-slop', () => {
  const src = readProjectFile(TAB_STRIP_SRC);
  const strip = sliceComponent(src, 'export const PdfStudioDocumentTabStrip');
  assert.match(strip, /h-\[34px\] min-h-\[34px\] border-b/);
  assert.equal((strip.match(/min-w-\[36px\] h-\[34px\]/g) ?? []).length, 2);
  assert.match(strip, /w-full h-\[28px\] rounded-\[9px\]/);
  assert.match(strip, /h-\[34px\] -my-\[3px\]/);
  assert.match(strip, /top-\[-3px\] bottom-\[-3px\]/);
  assert.match(strip, /min-w-\[48px\] h-\[34px\] px-2/);
  // Old 44px geometry must not survive outside [DEPRECATED] comments.
  const live = strip.replace(/\{\/\*[\s\S]*?\*\/\}/g, '');
  assert.equal(/\[44px\]|\[35px\]|\[4\.5px\]|\[-4\.5px\]/.test(live), false);
});

test('Chunk 4C-4 (Web): top bar and tab strip keep their test hooks and accessible names', () => {
  const src = readProjectFile(TAB_STRIP_SRC);
  for (const id of [
    'pdf-top-command-bar',
    'pdf-document-tab-strip',
    'pdf-reader-back-btn',
    'pdf-tab-strip-hide-btn',
    'pdf-tab-strip-add-btn',
    'pdf-tab-manager-btn',
  ]) {
    assert.ok(src.includes(id), id);
  }
  assert.ok(src.includes('aria-label="Add new document tab"'));
  assert.ok(src.includes('aria-label="Hide document tab bar"'));
});

test('Chunk 4C-4 (Web): the trailing tab count + switcher stays fixed outside the scroll area', () => {
  const src = readProjectFile(TAB_STRIP_SRC);
  const strip = sliceComponent(src, 'export const PdfStudioDocumentTabStrip');
  assert.ok(strip.indexOf('Fixed trailing') > strip.indexOf('ref={scrollRef}'));
  assert.match(strip, /flex items-center shrink-0 h-full border-l/);
});

// ---- Gesture-mode parity (Web PdfStudioAnnotationCanvas.tsx vs Android PdfStudioCanvasView.kt) ----

test('Chunk 4C-4 (Web): canvas pointer handling never depends on penGestureMode (Android root-cause parity)', () => {
  const src = readProjectFile('src/components/pdfstudio/PdfStudioAnnotationCanvas.tsx');
  assert.equal(/penGestureMode|isGestureMode|currentPenGestureMode/.test(src), false);
  assert.match(src, /const effectiveTool = resolvedBehavior\.effectiveCanvasTool;/);
});

test('Chunk 4C-4 (Web): the canvas still pans/zooms only when PAN_ZOOM is the effective tool', () => {
  const src = readProjectFile('src/components/pdfstudio/PdfStudioAnnotationCanvas.tsx');
  assert.match(src, /touchAction:\s*effectiveTool === 'PAN_ZOOM'/);
  assert.match(src, /if \(effectiveTool === 'PAN_ZOOM'\) \{\s*touchSwipeStartRef/);
});

test('Chunk 4C-4 (Web): all seven Gesture-mode tools are selectable and keep Gesture mode active', () => {
  const src = readProjectFile('src/components/pdfstudio/PdfStudioFloatingToolbar.tsx');
  for (const tool of ['SHAPE_BOX', 'LASSO', 'STICKER', 'TEXT_NOTE', 'GLOW_PEN', 'TEXT_BOX', 'IMAGE']) {
    assert.ok(src.includes(`id: '${tool}' as StudioTool`), tool);
  }
  // Only the Eraser is hidden in Gesture mode, and it is the only tool that forces Pen mode.
  assert.match(src, /const hiddenInGestureMode = tool\.id === 'ERASER' && !isPenMode;/);
  const forcedPen = src.match(/penGestureMode: false/g) ?? [];
  assert.ok(forcedPen.length >= 1);
  // Five branches carry the flag: Shapes, Glow Pen, Image, Sticker and one generic branch for
  // Lasso, Sticky Note and Text Box (7 tools in total).
  assert.equal((src.match(/penGestureMode: isGestureMode/g) ?? []).length, 5);
  assert.match(src, /\} else \{\s*setActiveSheet\(null\);\s*onSelectTool\(tool\.id\);[\s\S]{0,160}penGestureMode: isGestureMode/);
});

test('Chunk 4C-4 (Web): the Pen/Gesture toggle is 2-step in Gesture mode and shows mode toasts', () => {
  const src = readProjectFile('src/components/pdfstudio/PdfStudioFloatingToolbar.tsx');
  const fn = sliceComponent(src, 'const togglePenGestureMode = () => {', 'const dockFlags');
  const deselect = fn.indexOf("if (activeTool !== 'PAN_ZOOM') {");
  const toPen = fn.indexOf("showModeToast('Pen Mode')");
  const toGesture = fn.indexOf("showModeToast('Gesture Mode')");
  assert.ok(deselect >= 0 && toPen > deselect && toGesture > toPen);
  // Step 1 (deselect) stays in Gesture mode and shows no toast, exactly like Android.
  const step1 = fn.slice(deselect, fn.indexOf('} else {', deselect));
  assert.match(step1, /penGestureMode: true/);
  assert.equal(/showModeToast/.test(step1), false);
});

test('Chunk 4C-4 (Web): the toolbar keeps its free 2D drag (edge snapping on release stays retired)', () => {
  const src = readProjectFile('src/components/pdfstudio/PdfStudioFloatingToolbar.tsx');
  assert.match(src, /\[DEPRECATED 2026-12-14\][^\n]*snapFloatingCapsuleNearestEdge/);
  assert.match(src, /resolveDockableEdgeFlags\(/);
});
