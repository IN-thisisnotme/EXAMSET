import React from 'react';
import {
  Bookmark,
  Columns2,
  FolderOpen,
  Grid,
  Layers,
  Library,
  Pen,
  Search,
  SlidersHorizontal,
  Upload,
  View,
} from 'lucide-react';
import {
  type BottomQuickActionConfig,
  type DocumentViewerPrefs,
  type PdfResponsiveWorkspaceMetrics,
  type PenPresetItem,
  type QuickActionId,
  type StudioTool,
} from '../../types/studyDocs';
import type { HighlightVariant, ShapeVariant } from './PdfStudioAnnotationCanvas';
import { useTheme } from '../../theme/ThemeProvider';
import { createRetryableLazy, LazySuspenseBoundary } from '../LazyChunkErrorBoundary';

const LazyPdfStudioFloatingToolbarV2 = createRetryableLazy(async () => {
  try {
    const mod = await import('./PdfStudioFloatingToolbar');
    return { default: mod.PdfStudioFloatingToolbarV2 };
  } catch (err) {
    throw err;
  }
});

export const PDF_STUDIO_INK_COLOR_PRESETS: Array<{ hex: string; label: string }> = [
  { hex: '#FACC15', label: 'Amber' },
  { hex: '#0F766E', label: 'Teal' },
  { hex: '#DC2626', label: 'Crimson' },
  { hex: '#2563EB', label: 'Cobalt' },
  { hex: '#1E293B', label: 'Slate' },
];

export const PDF_QUICK_ACTION_META: Record<
  QuickActionId,
  { label: string; shortLabel: string; description: string }
> = {
  LIBRARY: { label: 'Library', shortLabel: 'Library', description: 'Return to PDF Library' },
  SEARCH: { label: 'Search', shortLabel: 'Search', description: 'Search inside document' },
  ANNOTATE: { label: 'Annotate', shortLabel: 'Annotate', description: 'Toggle annotation tools' },
  NOTES_INSPECTOR: {
    label: 'Layers & Notes',
    shortLabel: 'Layers',
    description: 'Toggle annotation layers & notes',
  },
  BOOKMARKS_OUTLINE: {
    label: 'Bookmarks',
    shortLabel: 'Bookmarks',
    description: 'Open Bookmarks & Outline',
  },
  PAGE_NAV: { label: 'Pages', shortLabel: 'Pages', description: 'Open Page Overview Grid' },
  EXPORT_PRINT: {
    label: 'Export & Print',
    shortLabel: 'Export',
    description: 'Export or print annotated document',
  },
  RECALL_COVER: {
    label: 'Recall Cover',
    shortLabel: 'Cover',
    description: 'Toggle Answer-Key Cover Sheet',
  },
  SPLIT_SCREEN: { label: 'Split', shortLabel: 'Split', description: 'Split-screen comparison' },
  TAB_MANAGER: { label: 'Tabs', shortLabel: 'Tabs', description: 'Open searchable Tab Manager' },
  MORE: { label: 'Settings', shortLabel: 'More', description: 'PDF Studio & workspace settings' },
};

export const ALL_QUICK_ACTION_IDS: QuickActionId[] = [
  'PAGE_NAV',
  'NOTES_INSPECTOR',
  'EXPORT_PRINT',
  'BOOKMARKS_OUTLINE',
  'RECALL_COVER',
  'LIBRARY',
  'SEARCH',
  'ANNOTATE',
  'SPLIT_SCREEN',
  'TAB_MANAGER',
  'MORE',
];

function quickActionIcon(id: QuickActionId): React.ReactNode {
  switch (id) {
    case 'LIBRARY':
      return <FolderOpen className="w-[18px] h-[18px]" />;
    case 'SEARCH':
      return <Search className="w-[18px] h-[18px]" />;
    case 'ANNOTATE':
      return <Pen className="w-[18px] h-[18px]" />;
    case 'NOTES_INSPECTOR':
      return <Library className="w-[18px] h-[18px]" />;
    case 'BOOKMARKS_OUTLINE':
      return <Bookmark className="w-[18px] h-[18px]" />;
    case 'PAGE_NAV':
      return <Grid className="w-[18px] h-[18px]" />;
    case 'EXPORT_PRINT':
      return <Upload className="w-[18px] h-[18px]" />;
    case 'RECALL_COVER':
      return <View className="w-[18px] h-[18px]" />;
    case 'SPLIT_SCREEN':
      return <Columns2 className="w-[18px] h-[18px]" />;
    case 'TAB_MANAGER':
      return <Layers className="w-[18px] h-[18px]" />;
    case 'MORE':
    default:
      return <SlidersHorizontal className="w-[18px] h-[18px]" />;
  }
}

// Floating toolbar modularized into PdfStudioFloatingToolbar.tsx

interface PdfStudioFloatingAnnotationToolbarProps {
  activeTool: StudioTool;
  shapeVariant: ShapeVariant;
  highlightVariant: HighlightVariant;
  activeColorHex: string;
  strokeWidthNorm: number;
  /** @deprecated Undo/Redo moved to PdfStudioTopCommandBar (2026-12-11). */
  canUndo?: boolean;
  /** @deprecated Undo/Redo moved to PdfStudioTopCommandBar (2026-12-11). */
  canRedo?: boolean;
  /** @deprecated Layer/visibility controls live in stage panels & top command bar (2026-12-11). */
  viewerPrefs?: DocumentViewerPrefs;
  showLayerPanel?: boolean;
  showCoverPanel?: boolean;
  /** @deprecated Legacy edge-docking flag retired in Chunk 4C. */
  isDockedLeft?: boolean;
  isCollapsed: boolean;
  /** @deprecated Legacy edge-docking callback retired in Chunk 4C. */
  onToggleDockedSide?: () => void;
  onToggleCollapsed: () => void;
  onSelectTool: (tool: StudioTool) => void;
  onSelectShapeVariant: (shape: ShapeVariant) => void;
  onSelectHighlightVariant: (variant: HighlightVariant) => void;
  onSelectColorHex: (hex: string) => void;
  onSelectStrokeWidth: (widthNorm: number) => void;
  onUndo?: () => void;
  onRedo?: () => void;
  onToggleShowAll?: () => void;
  onToggleLayerPanel?: () => void;
  onToggleCoverPanel?: () => void;
  quickActionConfig?: BottomQuickActionConfig;
  isLandscape?: boolean;
  onUpdateQuickActionConfig?: (next: BottomQuickActionConfig) => void;
  onActivePenPresetChanged?: (preset: PenPresetItem) => void;
  hasLassoSelection?: boolean;
  onClearPageRequested?: () => void;
  onRequestInsertImage?: () => void;
}

const FloatingToolbarPlaceholder: React.FC<{ isCollapsed: boolean }> = ({
  isCollapsed,
}) => {
  const { colors, tokens } = useTheme();
  return (
    <div className="pointer-events-none absolute inset-0 z-30 overflow-hidden">
      <div
        role="status"
        aria-label="Loading annotation tools"
        className="absolute right-3 top-3 flex items-center gap-1.5 px-3 py-1.5 border shadow-lg text-[11px] font-bold opacity-85 animate-pulse"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          color: colors.inkMuted,
          borderRadius: `${tokens.pillRadiusPx}px`,
        }}
      >
        <Pen className="w-3.5 h-3.5" style={{ color: colors.teal }} />
        {!isCollapsed && <span>Tools…</span>}
      </div>
    </div>
  );
};

export const PdfStudioFloatingAnnotationToolbar: React.FC<
  PdfStudioFloatingAnnotationToolbarProps
> = ({
  activeTool,
  shapeVariant,
  highlightVariant,
  activeColorHex,
  strokeWidthNorm,
  isCollapsed,
  onToggleCollapsed,
  onSelectTool,
  onSelectShapeVariant,
  onSelectHighlightVariant,
  onSelectColorHex,
  onSelectStrokeWidth,
  quickActionConfig,
  isLandscape = false,
  onUpdateQuickActionConfig,
  onActivePenPresetChanged,
  hasLassoSelection = false,
  onClearPageRequested,
  onRequestInsertImage,
}) => (
  <LazySuspenseBoundary
    compact
    label="annotation toolbar"
    fallback={<FloatingToolbarPlaceholder isCollapsed={isCollapsed} />}
  >
    <LazyPdfStudioFloatingToolbarV2
      activeTool={activeTool}
      shapeVariant={shapeVariant}
      highlightVariant={highlightVariant}
      activeColorHex={activeColorHex}
      strokeWidthNorm={strokeWidthNorm}
      isCollapsed={isCollapsed}
      onToggleCollapsed={onToggleCollapsed}
      onSelectTool={onSelectTool}
      onSelectShapeVariant={onSelectShapeVariant}
      onSelectHighlightVariant={onSelectHighlightVariant}
      onSelectColorHex={onSelectColorHex}
      onSelectStrokeWidth={onSelectStrokeWidth}
      quickActionConfig={quickActionConfig}
      isLandscape={isLandscape}
      onUpdateQuickActionConfig={onUpdateQuickActionConfig}
      onActivePenPresetChanged={onActivePenPresetChanged}
      hasLassoSelection={hasLassoSelection}
      onClearPageRequested={onClearPageRequested}
      onRequestInsertImage={onRequestInsertImage}
    />
  </LazySuspenseBoundary>
);

// [DEPRECATED 2026-12-11] Legacy vertical-only left/right edge-locked dock button and inline subPanel retired in Chunk 4C in favor of free 2D XY Vertical<->Horizontal Charcoal capsule + slide-up sheets.


interface PdfStudioBottomQuickActionBarProps {
  config: BottomQuickActionConfig;
  metrics: PdfResponsiveWorkspaceMetrics;
  isAnnotationActive: boolean;
  isInspectorActive?: boolean;
  isMoreActive?: boolean;
  isSplitActive: boolean;
  isCoverActive: boolean;
  openTabsCount: number;
  onAction: (action: QuickActionId) => void;
  onPrefetchAction?: (action: QuickActionId) => void;
}

export const PdfStudioBottomQuickActionBar: React.FC<PdfStudioBottomQuickActionBarProps> = ({
  config,
  isAnnotationActive,
  isInspectorActive = false,
  isMoreActive = false,
  isSplitActive,
  isCoverActive,
  openTabsCount,
  onAction,
  onPrefetchAction,
}) => {
  const { colors, tokens } = useTheme();

  return (
    <div
      data-testid="pdf-bottom-quick-action-bar"
      className="flex items-center justify-evenly h-[44px] min-h-[44px] px-1"
      style={{
        backgroundColor: colors.surface,
      }}
    >
      {config.actions.map((action) => {
        const highlighted =
          (action === 'ANNOTATE' && isAnnotationActive) ||
          (action === 'NOTES_INSPECTOR' && isInspectorActive) ||
          (action === 'MORE' && isMoreActive) ||
          (action === 'SPLIT_SCREEN' && isSplitActive) ||
          (action === 'RECALL_COVER' && isCoverActive);
        const meta = PDF_QUICK_ACTION_META[action];
        const accessibleLabel =
          action === 'TAB_MANAGER' ? `${meta.label} (${openTabsCount} open)` : meta.description;

        return (
          <button
            key={action}
            type="button"
            data-testid={`pdf-quick-action-${action.toLowerCase()}`}
            onClick={() => onAction(action)}
            onMouseEnter={() => onPrefetchAction?.(action)}
            onFocus={() => onPrefetchAction?.(action)}
            aria-label={accessibleLabel}
            aria-pressed={highlighted}
            title={accessibleLabel}
            className="flex-1 min-w-[44px] h-[44px] flex items-center justify-center border transition hover:bg-white/5"
            style={{
              backgroundColor: highlighted ? colors.tealLight : 'transparent',
              borderColor: highlighted ? colors.teal : 'transparent',
              color: highlighted ? colors.tealDark : colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            {quickActionIcon(action)}
          </button>
        );
      })}
    </div>
  );
};
