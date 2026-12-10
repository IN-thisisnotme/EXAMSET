import test from 'node:test';
import assert from 'node:assert/strict';

import {
  PDF_READER_CHARCOAL_PALETTE,
  PDF_READER_CHARCOAL_TOKENS,
  resolveIsPdfReaderShellActive,
  resolvePdfReaderCssVars,
  resolveWebPdfReaderBackAction,
  type WebPdfReaderBackPriorityState,
} from '../src/theme/pdfReaderTheme';
import { getAppearanceSurfacePalette } from '../src/types/studyDocs';

function hexToRelativeLuminance(hex: string): number {
  const clean = hex.replace('#', '');
  const r = parseInt(clean.slice(0, 2), 16) / 255;
  const g = parseInt(clean.slice(2, 4), 16) / 255;
  const b = parseInt(clean.slice(4, 6), 16) / 255;
  const lin = (c: number) => (c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4));
  return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b);
}

function contrastRatioHex(fgHex: string, bgHex: string): number {
  const l1 = hexToRelativeLuminance(fgHex);
  const l2 = hexToRelativeLuminance(bgHex);
  const lighter = Math.max(l1, l2);
  const darker = Math.min(l1, l2);
  return (lighter + 0.05) / (darker + 0.05);
}

function makeBaseBackState(): WebPdfReaderBackPriorityState {
  return {
    isPresentationMode: false,
    showJumpModal: false,
    showSettingsModal: false,
    showTabManagerModal: false,
    showPresetsModal: false,
    showHierarchicalBookmarkEditor: false,
    showBookmarkImportModal: false,
    hasOcrBridge: false,
    hasPendingExternalUri: false,
    hasTabMetadataModal: false,
    hasPendingNarrowSplitWarning: false,
    hasMissingPresetRecovery: false,
    showNavDrawer: false,
    showSearchPanel: false,
    showViewPanel: false,
    showLayerPanel: false,
    showCoverPanel: false,
    workspaceVisibility: 'STANDARD',
  };
}

test('Charcoal reader palette and CSS variables enforce dark Charcoal tokens with accessible contrast', () => {
  assert.equal(PDF_READER_CHARCOAL_TOKENS.background, '#14161A');
  assert.equal(PDF_READER_CHARCOAL_TOKENS.surfaceElevated, '#1B1F26');
  assert.equal(PDF_READER_CHARCOAL_TOKENS.surfaceSubtle, '#21262F');
  assert.equal(PDF_READER_CHARCOAL_TOKENS.border, '#282E38');
  assert.equal(PDF_READER_CHARCOAL_TOKENS.textPrimary, '#F3F5F8');
  assert.equal(PDF_READER_CHARCOAL_TOKENS.textSecondary, '#A8B1BF');
  assert.equal(PDF_READER_CHARCOAL_TOKENS.accentAmber, '#F59E0B');
  assert.equal(PDF_READER_CHARCOAL_TOKENS.accentWarmYellow, '#FBBF24');
  assert.equal(PDF_READER_CHARCOAL_TOKENS.onAccent, '#14161A');
  assert.equal(PDF_READER_CHARCOAL_TOKENS.disabled, '#6E7785');

  assert.equal(PDF_READER_CHARCOAL_PALETTE.bg, '#14161A');
  assert.equal(PDF_READER_CHARCOAL_PALETTE.surface, '#1B1F26');
  assert.equal(PDF_READER_CHARCOAL_PALETTE.teal, '#F59E0B');
  assert.equal(PDF_READER_CHARCOAL_PALETTE.primaryButtonBg, '#F59E0B');
  assert.equal(PDF_READER_CHARCOAL_PALETTE.primaryButtonText, '#14161A');

  const vars = resolvePdfReaderCssVars() as Record<string, string>;
  assert.equal(vars['--es-bg'], '#14161A');
  assert.equal(vars['--es-surface'], '#1B1F26');
  assert.equal(vars['--es-border'], '#282E38');
  assert.equal(vars['--es-ink'], '#F3F5F8');
  assert.equal(vars['--es-teal'], '#F59E0B');
  assert.equal(vars['--es-reader-disabled'], '#6E7785');
  assert.equal(vars.colorScheme, 'dark');

  assert.ok(contrastRatioHex(PDF_READER_CHARCOAL_TOKENS.textPrimary, PDF_READER_CHARCOAL_TOKENS.background) >= 12);
  assert.ok(contrastRatioHex(PDF_READER_CHARCOAL_TOKENS.textSecondary, PDF_READER_CHARCOAL_TOKENS.surfaceElevated) >= 6);
  assert.ok(contrastRatioHex(PDF_READER_CHARCOAL_TOKENS.onAccent, PDF_READER_CHARCOAL_TOKENS.accentAmber) >= 8);
  assert.ok(contrastRatioHex(PDF_READER_CHARCOAL_TOKENS.disabled, PDF_READER_CHARCOAL_TOKENS.surfaceElevated) >= 3);
});

test('resolveIsPdfReaderShellActive activates full-bleed shell only when PDF Studio has an active document', () => {
  assert.equal(resolveIsPdfReaderShellActive('pdf_studio', 'doc-123'), true);
  assert.equal(resolveIsPdfReaderShellActive('pdf_studio', null), false);
  assert.equal(resolveIsPdfReaderShellActive('pdf_studio', undefined), false);
  assert.equal(resolveIsPdfReaderShellActive('pdf_studio', ''), false);
  assert.equal(resolveIsPdfReaderShellActive('home', 'doc-123'), false);
  assert.equal(resolveIsPdfReaderShellActive('exam_set', 'doc-123'), false);
  assert.equal(resolveIsPdfReaderShellActive('study_notes', 'doc-123'), false);
});

test('resolveWebPdfReaderBackAction enforces deterministic Escape/Back priority order', () => {
  assert.equal(
    resolveWebPdfReaderBackAction({
      ...makeBaseBackState(),
      isPresentationMode: true,
      showJumpModal: true,
      showNavDrawer: true,
      showSearchPanel: true,
      workspaceVisibility: 'DISTRACTION_FREE',
    }),
    'EXIT_PRESENTATION'
  );

  const orderedChecks: Array<[Partial<WebPdfReaderBackPriorityState>, string]> = [
    [{ showJumpModal: true, showNavDrawer: true }, 'CLOSE_JUMP_MODAL'],
    [{ showSettingsModal: true, showNavDrawer: true }, 'CLOSE_SETTINGS_MODAL'],
    [{ showTabManagerModal: true, showNavDrawer: true }, 'CLOSE_TAB_MANAGER'],
    [{ showPresetsModal: true, showNavDrawer: true }, 'CLOSE_PRESETS_MODAL'],
    [{ showHierarchicalBookmarkEditor: true, showNavDrawer: true }, 'CLOSE_BOOKMARK_EDITOR'],
    [{ showBookmarkImportModal: true, showNavDrawer: true }, 'CLOSE_BOOKMARK_IMPORT'],
    [{ hasOcrBridge: true, showNavDrawer: true }, 'CLOSE_OCR_BRIDGE'],
    [{ hasPendingExternalUri: true, showNavDrawer: true }, 'CLOSE_EXTERNAL_LINK'],
    [{ hasTabMetadataModal: true, showNavDrawer: true }, 'CLOSE_TAB_METADATA_MODAL'],
    [{ hasPendingNarrowSplitWarning: true, showNavDrawer: true }, 'CLOSE_NARROW_SPLIT_WARNING'],
    [{ hasMissingPresetRecovery: true, showNavDrawer: true }, 'CLOSE_MISSING_PRESET_RECOVERY'],
    [{ showNavDrawer: true, showSearchPanel: true }, 'CLOSE_DRAWER'],
    [{ showSearchPanel: true, showViewPanel: true }, 'CLOSE_SEARCH_PANEL'],
    [{ showViewPanel: true, showLayerPanel: true }, 'CLOSE_VIEW_PANEL'],
    [{ showLayerPanel: true, showCoverPanel: true }, 'CLOSE_LAYER_PANEL'],
    [{ showCoverPanel: true, workspaceVisibility: 'IMMERSIVE' }, 'CLOSE_COVER_PANEL'],
    [{ workspaceVisibility: 'IMMERSIVE' }, 'EXIT_VISIBILITY_MODE'],
    [{ workspaceVisibility: 'DISTRACTION_FREE' }, 'EXIT_VISIBILITY_MODE'],
    [{}, 'CLOSE_DOCUMENT'],
  ];

  for (const [override, expected] of orderedChecks) {
    assert.equal(
      resolveWebPdfReaderBackAction({ ...makeBaseBackState(), ...override }),
      expected
    );
  }
});

test('Per-document PDF page appearance surfaces remain decoupled from Charcoal reader chrome', () => {
  const light = getAppearanceSurfacePalette('LIGHT');
  const sepia = getAppearanceSurfacePalette('SEPIA');
  const paper = getAppearanceSurfacePalette('PAPER');
  const dark = getAppearanceSurfacePalette('DARK');

  assert.equal(light.paperBgHex, '#FFFFFF');
  assert.equal(sepia.paperBgHex, '#F4ECD8');
  assert.equal(paper.paperBgHex, '#FAF7F0');
  assert.equal(dark.paperBgHex, '#111827');

  for (const pageBg of [light.paperBgHex, sepia.paperBgHex, paper.paperBgHex, dark.paperBgHex]) {
    assert.notEqual(pageBg, PDF_READER_CHARCOAL_TOKENS.background);
  }
});
