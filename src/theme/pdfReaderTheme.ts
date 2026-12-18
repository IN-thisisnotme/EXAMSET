import type { CSSProperties } from 'react';
import type { ExamColorPalette } from './colors';

/**
 * Stage 4A Charcoal Reader Design System tokens for Web.
 * Visually consistent regardless of global ExamSet theme and decoupled from PDF page appearance.
 */
export interface PdfReaderCharcoalTokens {
  readonly background: '#14161A';
  readonly surfaceElevated: '#1B1F26';
  readonly surfaceSubtle: '#21262F';
  readonly border: '#282E38';
  readonly borderSubtle: '#232831';
  readonly textPrimary: '#F3F5F8';
  readonly textSecondary: '#A8B1BF';
  readonly accentAmber: '#F59E0B';
  readonly accentAmberBright: '#FFC244';
  readonly accentWarmYellow: '#FBBF24';
  readonly accentMutedContainer: '#2B2212';
  readonly onAccent: '#14161A';
  readonly disabled: '#6E7785';
  readonly danger: '#F87171';
  readonly dangerContainer: '#36171A';
  readonly success: '#34D399';
  readonly successContainer: '#132B21';
}

export const PDF_READER_CHARCOAL_TOKENS: PdfReaderCharcoalTokens = {
  background: '#14161A',
  surfaceElevated: '#1B1F26',
  surfaceSubtle: '#21262F',
  border: '#282E38',
  borderSubtle: '#232831',
  textPrimary: '#F3F5F8',
  textSecondary: '#A8B1BF',
  accentAmber: '#F59E0B',
  accentAmberBright: '#FFC244',
  accentWarmYellow: '#FBBF24',
  accentMutedContainer: '#2B2212',
  onAccent: '#14161A',
  disabled: '#6E7785',
  danger: '#F87171',
  dangerContainer: '#36171A',
  success: '#34D399',
  successContainer: '#132B21',
};

export interface PdfAnnotationUiTokens {
  isDark: boolean;
  toolbarSurface: string;
  sheetSurface: string;
  tileSurface: string;
  iconHighlightSquare: string;
  border: string;
  divider: string;
  textPrimary: string;
  textSecondary: string;
  amberAccent: string;
  amberMutedContainer: string;
  danger: string;
  trackInactive: string;
}

export function resolvePdfAnnotationUiTokens(isLight: boolean): PdfAnnotationUiTokens {
  if (isLight) {
    return {
      isDark: false,
      toolbarSurface: '#F8FAFC',
      sheetSurface: '#F2F2F7',
      tileSurface: '#FFFFFF',
      iconHighlightSquare: '#E2E8F0',
      border: '#CBD5E1',
      divider: '#E5E7EB',
      textPrimary: '#0F172A',
      textSecondary: '#64748B',
      amberAccent: '#F59E0B',
      amberMutedContainer: '#FEF3C7',
      danger: '#FF3B30',
      trackInactive: '#D1D5DB',
    };
  }
  return {
    isDark: true,
    toolbarSurface: '#171717',
    sheetSurface: '#1C1C1E',
    tileSurface: '#2C2C2E',
    iconHighlightSquare: '#28292E',
    border: '#3A3A3C',
    divider: '#38383A',
    textPrimary: '#F3F5F8',
    textSecondary: '#A8B1BF',
    amberAccent: '#FFC244',
    amberMutedContainer: '#332A16',
    danger: '#FF453A',
    trackInactive: '#48484A',
  };
}

export const PDF_READER_CHARCOAL_PALETTE: ExamColorPalette = {
  bg: PDF_READER_CHARCOAL_TOKENS.background,
  surface: PDF_READER_CHARCOAL_TOKENS.surfaceElevated,
  surfaceElevated: PDF_READER_CHARCOAL_TOKENS.surfaceElevated,
  surfaceVariant: PDF_READER_CHARCOAL_TOKENS.surfaceSubtle,
  border: PDF_READER_CHARCOAL_TOKENS.border,
  borderLight: PDF_READER_CHARCOAL_TOKENS.borderSubtle,
  ink: PDF_READER_CHARCOAL_TOKENS.textPrimary,
  inkBold: PDF_READER_CHARCOAL_TOKENS.textPrimary,
  inkMuted: PDF_READER_CHARCOAL_TOKENS.textSecondary,
  muted: PDF_READER_CHARCOAL_TOKENS.textSecondary,
  navyBanner: PDF_READER_CHARCOAL_TOKENS.surfaceElevated,
  navyBannerText: PDF_READER_CHARCOAL_TOKENS.textPrimary,
  teal: PDF_READER_CHARCOAL_TOKENS.accentAmber,
  tealDark: PDF_READER_CHARCOAL_TOKENS.accentWarmYellow,
  tealLight: PDF_READER_CHARCOAL_TOKENS.accentMutedContainer,
  blueLight: PDF_READER_CHARCOAL_TOKENS.surfaceSubtle,
  green: PDF_READER_CHARCOAL_TOKENS.success,
  greenDark: '#6EE7B7',
  greenLight: PDF_READER_CHARCOAL_TOKENS.successContainer,
  amber: PDF_READER_CHARCOAL_TOKENS.accentWarmYellow,
  amberLight: PDF_READER_CHARCOAL_TOKENS.accentMutedContainer,
  red: PDF_READER_CHARCOAL_TOKENS.danger,
  redLight: PDF_READER_CHARCOAL_TOKENS.dangerContainer,
  primaryButtonBg: PDF_READER_CHARCOAL_TOKENS.accentAmber,
  primaryButtonText: PDF_READER_CHARCOAL_TOKENS.onAccent,
  badgeSuccessBg: PDF_READER_CHARCOAL_TOKENS.successContainer,
  badgeSuccessText: PDF_READER_CHARCOAL_TOKENS.success,
  badgeWarningBg: PDF_READER_CHARCOAL_TOKENS.accentMutedContainer,
  badgeWarningText: PDF_READER_CHARCOAL_TOKENS.accentWarmYellow,
  badgeDangerBg: PDF_READER_CHARCOAL_TOKENS.dangerContainer,
  badgeDangerText: PDF_READER_CHARCOAL_TOKENS.danger,
  purple: '#C4B5FD',
  purpleLight: '#281F3D',
  onAccentText: PDF_READER_CHARCOAL_TOKENS.onAccent,
  heroGradient: 'linear-gradient(135deg, #1B1F26 0%, #14161A 100%)',
  cardShadow: '0 8px 24px rgba(0, 0, 0, 0.45)',
};

export function resolvePdfReaderCssVars(): CSSProperties {
  return {
    '--es-bg': PDF_READER_CHARCOAL_TOKENS.background,
    '--es-surface': PDF_READER_CHARCOAL_TOKENS.surfaceElevated,
    '--es-surface-variant': PDF_READER_CHARCOAL_TOKENS.surfaceSubtle,
    '--es-border': PDF_READER_CHARCOAL_TOKENS.border,
    '--es-ink': PDF_READER_CHARCOAL_TOKENS.textPrimary,
    '--es-ink-bold': PDF_READER_CHARCOAL_TOKENS.textPrimary,
    '--es-muted': PDF_READER_CHARCOAL_TOKENS.textSecondary,
    '--es-teal': PDF_READER_CHARCOAL_TOKENS.accentAmber,
    '--es-banner': PDF_READER_CHARCOAL_TOKENS.surfaceElevated,
    '--es-reader-disabled': PDF_READER_CHARCOAL_TOKENS.disabled,
    '--es-reader-accent': PDF_READER_CHARCOAL_TOKENS.accentAmber,
    '--es-reader-accent-text': PDF_READER_CHARCOAL_TOKENS.accentWarmYellow,
    backgroundColor: PDF_READER_CHARCOAL_TOKENS.background,
    color: PDF_READER_CHARCOAL_TOKENS.textPrimary,
    colorScheme: 'dark',
  } as CSSProperties;
}

/**
 * Single authoritative predicate controlling whether the global ExamSet web workspace
 * chrome hides in favor of the independent full-bleed PDF reader shell.
 */
export function resolveIsPdfReaderShellActive(
  activeTab: string,
  activeReaderDocId: string | null | undefined
): boolean {
  return activeTab === 'pdf_studio' && Boolean(activeReaderDocId);
}

export type WebPdfReaderBackAction =
  | 'EXIT_PRESENTATION'
  | 'CLOSE_AUDIO_SHEET'
  | 'CLOSE_TAB_SWITCHER'
  | 'CLOSE_JUMP_MODAL'
  | 'CLOSE_SETTINGS_MODAL'
  | 'CLOSE_TAB_MANAGER'
  | 'CLOSE_PRESETS_MODAL'
  | 'CLOSE_BOOKMARK_EDITOR'
  | 'CLOSE_BOOKMARK_IMPORT'
  | 'CLOSE_OCR_BRIDGE'
  | 'CLOSE_EXTERNAL_LINK'
  | 'CLOSE_TAB_METADATA_MODAL'
  | 'CLOSE_NARROW_SPLIT_WARNING'
  | 'CLOSE_MISSING_PRESET_RECOVERY'
  | 'CLOSE_MORE_DRAWER'
  | 'CLOSE_DRAWER'
  | 'CLOSE_PAGE_HUD'
  | 'CLOSE_SEARCH_PANEL'
  | 'CLOSE_VIEW_PANEL'
  | 'CLOSE_LAYER_PANEL'
  | 'CLOSE_COVER_PANEL'
  | 'EXPAND_COLLAPSED_CHROME'
  | 'EXIT_VISIBILITY_MODE'
  | 'CLOSE_DOCUMENT';

export interface WebPdfReaderBackPriorityState {
  isPresentationMode: boolean;
  showAudioSheet?: boolean;
  showTabSwitcher?: boolean;
  showJumpModal: boolean;
  showSettingsModal: boolean;
  showTabManagerModal: boolean;
  showPresetsModal: boolean;
  showHierarchicalBookmarkEditor: boolean;
  showBookmarkImportModal: boolean;
  hasOcrBridge: boolean;
  hasPendingExternalUri: boolean;
  hasTabMetadataModal: boolean;
  hasPendingNarrowSplitWarning: boolean;
  hasMissingPresetRecovery: boolean;
  showMoreDrawer?: boolean;
  showNavDrawer: boolean;
  showFloatingPageHud?: boolean;
  showSearchPanel: boolean;
  showViewPanel: boolean;
  showLayerPanel: boolean;
  showCoverPanel: boolean;
  isChromeCollapsed?: boolean;
  workspaceVisibility: 'STANDARD' | 'IMMERSIVE' | 'DISTRACTION_FREE';
}

export function resolveWebPdfReaderBackAction(
  state: WebPdfReaderBackPriorityState
): WebPdfReaderBackAction {
  if (state.isPresentationMode) return 'EXIT_PRESENTATION';
  if (state.showAudioSheet) return 'CLOSE_AUDIO_SHEET';
  if (state.showTabSwitcher) return 'CLOSE_TAB_SWITCHER';
  if (state.showJumpModal) return 'CLOSE_JUMP_MODAL';
  if (state.showSettingsModal) return 'CLOSE_SETTINGS_MODAL';
  if (state.showTabManagerModal) return 'CLOSE_TAB_MANAGER';
  if (state.showPresetsModal) return 'CLOSE_PRESETS_MODAL';
  if (state.showHierarchicalBookmarkEditor) return 'CLOSE_BOOKMARK_EDITOR';
  if (state.showBookmarkImportModal) return 'CLOSE_BOOKMARK_IMPORT';
  if (state.hasOcrBridge) return 'CLOSE_OCR_BRIDGE';
  if (state.hasPendingExternalUri) return 'CLOSE_EXTERNAL_LINK';
  if (state.hasTabMetadataModal) return 'CLOSE_TAB_METADATA_MODAL';
  if (state.hasPendingNarrowSplitWarning) return 'CLOSE_NARROW_SPLIT_WARNING';
  if (state.hasMissingPresetRecovery) return 'CLOSE_MISSING_PRESET_RECOVERY';
  if (state.showMoreDrawer) return 'CLOSE_MORE_DRAWER';
  if (state.showNavDrawer) return 'CLOSE_DRAWER';
  if (state.showFloatingPageHud) return 'CLOSE_PAGE_HUD';
  if (state.showSearchPanel) return 'CLOSE_SEARCH_PANEL';
  if (state.showViewPanel) return 'CLOSE_VIEW_PANEL';
  if (state.showLayerPanel) return 'CLOSE_LAYER_PANEL';
  if (state.showCoverPanel) return 'CLOSE_COVER_PANEL';
  if (state.isChromeCollapsed) return 'EXPAND_COLLAPSED_CHROME';
  if (state.workspaceVisibility !== 'STANDARD') return 'EXIT_VISIBILITY_MODE';
  return 'CLOSE_DOCUMENT';
}

