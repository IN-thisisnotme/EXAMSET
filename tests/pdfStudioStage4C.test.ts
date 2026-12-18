import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import {
  DEFAULT_PEN_PRESETS,
  clampFloatingCapsulePx,
  createDefaultBottomQuickActionConfig,
  mapPenFamilyToHighlightKind,
  mapPenFamilyToStudioTool,
  resolveEdgeSmartPopoverPlacement,
  resolveFloatingCapsuleLayout,
  updateFloatingCapsuleLayoutMemory,
} from '../src/types/studyDocs';
import {
  getPdfWorkspacePolicyPrefs,
  savePdfWorkspacePolicyPrefs,
} from '../src/utils/pdfImportPolicy';

test('Chunk 4C clampFloatingCapsulePx keeps capsule inside viewport bounds for all edge/NaN inputs', () => {
  const tl = clampFloatingCapsulePx({
    xNorm: -1.5,
    yNorm: -0.4,
    stageWidthPx: 420,
    stageHeightPx: 840,
    capsuleWidthPx: 38,
    capsuleHeightPx: 260,
    marginPx: 8,
  });
  assert.equal(tl.leftPx, 8);
  assert.equal(tl.topPx, 8);
  assert.equal(tl.xNorm, 0);
  assert.equal(tl.yNorm, 0);

  const br = clampFloatingCapsulePx({
    xNorm: 4,
    yNorm: Number.NaN,
    stageWidthPx: 420,
    stageHeightPx: 840,
    capsuleWidthPx: 38,
    capsuleHeightPx: 260,
    marginPx: 8,
  });
  assert.equal(br.leftPx, 374);
  assert.equal(br.xNorm, 1);
  assert.ok(Math.abs(br.yNorm - 0.45) < 0.002);
});

test('Chunk 4C resolveEdgeSmartPopoverPlacement opens toward roomier side of viewport', () => {
  const rightBottom = resolveEdgeSmartPopoverPlacement({
    capsuleLeftPx: 370,
    capsuleTopPx: 590,
    capsuleWidthPx: 38,
    capsuleHeightPx: 180,
    stageWidthPx: 420,
    stageHeightPx: 840,
    orientation: 'VERTICAL',
  });
  assert.equal(rightBottom.openOnLeadingSide, true);
  assert.equal(rightBottom.alignCrossEnd, true);

  const horizontalTopLeft = resolveEdgeSmartPopoverPlacement({
    capsuleLeftPx: 18,
    capsuleTopPx: 16,
    capsuleWidthPx: 220,
    capsuleHeightPx: 40,
    stageWidthPx: 900,
    stageHeightPx: 420,
    orientation: 'HORIZONTAL',
  });
  assert.equal(horizontalTopLeft.openOnLeadingSide, false);
  assert.equal(horizontalTopLeft.alignCrossEnd, false);
});

test('Chunk 4C portrait/landscape XY and orientation memory round-trips independently and migrates legacy left dock', () => {
  const base = createDefaultBottomQuickActionConfig();
  const afterPortrait = updateFloatingCapsuleLayoutMemory(base, {
    xNorm: 0.14,
    yNorm: 0.22,
    orientation: 'VERTICAL',
    isLandscape: false,
  });
  const afterLandscape = updateFloatingCapsuleLayoutMemory(afterPortrait, {
    xNorm: 0.58,
    yNorm: 0.86,
    orientation: 'HORIZONTAL',
    isLandscape: true,
  });

  const pMem = resolveFloatingCapsuleLayout(afterLandscape, false);
  assert.equal(pMem.xNorm, 0.14);
  assert.equal(pMem.yNorm, 0.22);
  assert.equal(pMem.orientation, 'VERTICAL');

  const lMem = resolveFloatingCapsuleLayout(afterLandscape, true);
  assert.equal(lMem.xNorm, 0.58);
  assert.equal(lMem.yNorm, 0.86);
  assert.equal(lMem.orientation, 'HORIZONTAL');

  // Legacy left-dock config resolves to xNorm=0.04 when no floatingToolbarXNorm exists
  const legacyCfg = createDefaultBottomQuickActionConfig();
  legacyCfg.floatingToolbarLeft = true;
  delete legacyCfg.floatingToolbarXNorm;
  const legacyMem = resolveFloatingCapsuleLayout(legacyCfg, false);
  assert.equal(legacyMem.xNorm, 0.04);

  // Full policy persistence round-trip
  savePdfWorkspacePolicyPrefs({
    tabLayoutMode: 'ADAPTIVE',
    visibility: 'STANDARD',
    restorePreviousWorkspace: true,
    quickActionConfig: afterLandscape,
    activeSessionId: null,
    secondarySplitSessionId: null,
    splitDirection: 'NONE',
    splitRatio: 0.5,
  });
  const reloaded = getPdfWorkspacePolicyPrefs();
  assert.equal(reloaded.quickActionConfig.portraitLayout?.xNorm, 0.14);
  assert.equal(reloaded.quickActionConfig.landscapeLayout?.orientation, 'HORIZONTAL');
  assert.equal(reloaded.quickActionConfig.floatingCapsulePenPresets?.length, DEFAULT_PEN_PRESETS.length);
});

test('Chunk 4C pen families map cleanly and Web toolbar removes legacy dock-side toggle and boxy subpanel', () => {
  assert.equal(mapPenFamilyToStudioTool('BALLPOINT'), 'INK');
  assert.equal(mapPenFamilyToStudioTool('FOUNTAIN'), 'INK');
  assert.equal(mapPenFamilyToStudioTool('HIGHLIGHTER_STRAIGHT'), 'HIGHLIGHT');
  assert.equal(mapPenFamilyToHighlightKind('HIGHLIGHTER_STRAIGHT'), 'FREEHAND');
  assert.equal(mapPenFamilyToHighlightKind('HIGHLIGHTER_ROUND'), 'FREEHAND');
  assert.equal(mapPenFamilyToStudioTool('MASK_TAPE'), 'MASK_TAPE');

  const floatingToolbarSrc = fs.readFileSync(
    path.join(process.cwd(), 'src/components/pdfstudio/PdfStudioFloatingToolbar.tsx'),
    'utf8'
  );
  const sheetsSrc = fs.readFileSync(
    path.join(process.cwd(), 'src/components/pdfstudio/PdfStudioAnnotationSheets.tsx'),
    'utf8'
  );
  assert.ok(floatingToolbarSrc.includes('pdf-floating-toolbar-orientation-btn'));
  assert.ok(floatingToolbarSrc.includes('pdf-floating-capsule-a11y-menu'));
  assert.ok(sheetsSrc.includes('pdf-pen-config-sheet'));
  assert.equal(floatingToolbarSrc.includes('pdf-floating-toolbar-dock-btn'), false);
});
