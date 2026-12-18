import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import {
  INSPECTOR_PHONE_MAX_WIDTH_PX,
  INSPECTOR_SHEET_MAX_WIDTH_PX,
  clampSheetDrag,
  inspectorSheetWidthPx,
  isPhoneInspectorWidth,
  keyboardInsetPx,
  shouldCloseOnSwipe,
} from '../src/utils/pdfStudioInspectorSheet';

function readProjectFile(relPath: string): string {
  return fs.readFileSync(path.resolve(process.cwd(), relPath), 'utf8');
}

test('Chunk 4B-2c (Web): phone breakpoint matches Android (< 720 uses the bottom sheet)', () => {
  assert.equal(INSPECTOR_PHONE_MAX_WIDTH_PX, 720);
  assert.equal(isPhoneInspectorWidth(360), true);
  assert.equal(isPhoneInspectorWidth(719), true);
  assert.equal(isPhoneInspectorWidth(720), false);
  assert.equal(isPhoneInspectorWidth(1024), false);
  assert.equal(isPhoneInspectorWidth(0), false);
  assert.equal(isPhoneInspectorWidth(Number.NaN), false);
});

test('Chunk 4B-2c (Web): sheet width is capped at 560 and never exceeds the viewport', () => {
  assert.equal(INSPECTOR_SHEET_MAX_WIDTH_PX, 560);
  assert.equal(inspectorSheetWidthPx(390), 390);
  assert.equal(inspectorSheetWidthPx(700), 560);
});

test('Chunk 4B-2c (Web): only downward drags move the sheet', () => {
  assert.equal(clampSheetDrag(-40), 0);
  assert.equal(clampSheetDrag(55), 55);
  assert.equal(clampSheetDrag(Number.NaN), 0);
});

test('Chunk 4B-2c (Web): swipe-down closes on distance or flick, not on taps or short slow drags', () => {
  assert.equal(shouldCloseOnSwipe(120, 900), true); // long slow drag
  assert.equal(shouldCloseOnSwipe(40, 40), true); // quick flick
  assert.equal(shouldCloseOnSwipe(40, 400), false); // short slow drag springs back
  assert.equal(shouldCloseOnSwipe(10, 5), false); // jitter on a tap
  assert.equal(shouldCloseOnSwipe(-200, 100), false); // upward never closes
});

test('Chunk 4B-2c (Web): keyboard inset ignores browser-chrome jitter and reports a real keyboard', () => {
  assert.equal(keyboardInsetPx(800, 800), 0);
  assert.equal(keyboardInsetPx(800, 760), 0);
  assert.equal(keyboardInsetPx(800, 480), 320);
  assert.equal(keyboardInsetPx(800, 480, 0), 320);
  assert.equal(keyboardInsetPx(Number.NaN, 480), 0);
});

test('Chunk 4B-2c (Web): NavDrawer renders a bottom sheet on phones and keeps the sidebar elsewhere', () => {
  const src = readProjectFile('src/components/pdfstudio/PdfStudioNavDrawer.tsx');
  assert.match(src, /from '\.\.\/\.\.\/utils\/pdfStudioInspectorSheet'/);
  assert.match(src, /data-presentation=\{isPhoneSheet \? 'bottom-sheet' : 'sidebar'\}/);
  assert.match(src, /rounded-t-\[28px\]/);
  for (const id of ['pdf-nav-sheet-grabber', 'pdf-nav-sheet-header', 'pdf-nav-sheet-close-footer', 'pdf-nav-drawer-scrim']) {
    assert.ok(src.includes(id), id);
  }
  // Sidebar classes and the original test hooks stay intact for tablets and desktop.
  assert.match(src, /fixed inset-y-0 right-0 z-40 flex w-80 max-w-\[86vw\]/);
  assert.ok(src.includes('data-testid="pdf-nav-drawer"'));
  assert.ok(src.includes('data-testid="pdf-drawer-close-btn"'));
});

test('Chunk 4B-2c (Web): phone sheet has circular x, amber Close footer, swipe handlers and keyboard padding', () => {
  const src = readProjectFile('src/components/pdfstudio/PdfStudioNavDrawer.tsx');
  assert.match(src, /rounded-full bg-white\/10/);
  const footer = src.slice(src.indexOf('pdf-nav-sheet-close-footer'));
  assert.match(footer, /FLEXCIL_AMBER/);
  assert.match(footer, />\s*Close\s*</);
  assert.match(src, /onPointerDown=\{handleSheetPointerDown\}/);
  assert.match(src, /shouldCloseOnSwipe\(dy,/);
  assert.match(src, /window\.visualViewport/);
  assert.match(src, /keyboardInset/);
  assert.match(src, /env\(safe-area-inset-bottom, 0px\)/);
});

test('Chunk 4B-2c (Web): close-button taps are not hijacked by the swipe handler', () => {
  const src = readProjectFile('src/components/pdfstudio/PdfStudioNavDrawer.tsx');
  assert.match(src, /closest\('button'\)/);
});

test('Chunk 4B-2c (Web): sheet is centred without a resting transform so the fixed confirm overlay is not clipped', () => {
  const src = readProjectFile('src/components/pdfstudio/PdfStudioNavDrawer.tsx');
  assert.match(src, /fixed inset-x-0 bottom-0 z-40 mx-auto/);
  const aside = src.slice(src.indexOf('<aside'), src.indexOf('pdf-nav-sheet-grabber'));
  assert.equal(/-translate-x-1\/2/.test(aside), false);
  assert.match(src, /transform: sheetDragY > 0 \? `translateY\(\$\{sheetDragY\}px\)` : undefined/);
});
