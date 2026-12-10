import React, { useRef, useState } from 'react';
import {
  ArrowUpRight,
  Bookmark,
  BookOpen,
  Check,
  Columns2,
  Crop,
  Eraser,
  Eye,
  EyeOff,
  FolderOpen,
  Grid,
  GripHorizontal,
  Hand,
  Highlighter,
  Layers,
  Maximize2,
  Minimize2,
  Minus,
  MoreHorizontal,
  PanelLeft,
  PanelRight,
  Pen,
  Printer,
  Redo2,
  RectangleHorizontal,
  Search,
  Square,
  Circle,
  StickyNote,
  Undo2,
  View,
} from 'lucide-react';
import type {
  BottomQuickActionConfig,
  DocumentViewerPrefs,
  PdfResponsiveWorkspaceMetrics,
  QuickActionId,
  StudioTool,
} from '../../types/studyDocs';
import type { HighlightVariant, ShapeVariant } from './PdfStudioAnnotationCanvas';
import { useTheme } from '../../theme/ThemeProvider';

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
      return <StickyNote className="w-[18px] h-[18px]" />;
    case 'BOOKMARKS_OUTLINE':
      return <Bookmark className="w-[18px] h-[18px]" />;
    case 'PAGE_NAV':
      return <Grid className="w-[18px] h-[18px]" />;
    case 'EXPORT_PRINT':
      return <Printer className="w-[18px] h-[18px]" />;
    case 'RECALL_COVER':
      return <View className="w-[18px] h-[18px]" />;
    case 'SPLIT_SCREEN':
      return <Columns2 className="w-[18px] h-[18px]" />;
    case 'TAB_MANAGER':
      return <Layers className="w-[18px] h-[18px]" />;
    case 'MORE':
    default:
      return <MoreHorizontal className="w-[18px] h-[18px]" />;
  }
}

const STUDIO_TOOL_ITEMS: Array<{
  id: StudioTool;
  label: string;
  icon: React.ReactNode;
}> = [
  { id: 'PAN_ZOOM', label: 'Pan & Read', icon: <Hand className="w-4 h-4" /> },
  { id: 'HIGHLIGHT', label: 'Highlight', icon: <Highlighter className="w-4 h-4" /> },
  { id: 'INK', label: 'Ink Draw', icon: <Pen className="w-4 h-4" /> },
  { id: 'TEXT_NOTE', label: 'Sticky Note', icon: <StickyNote className="w-4 h-4" /> },
  { id: 'SHAPE_BOX', label: 'Shapes', icon: <Square className="w-4 h-4" /> },
  { id: 'MASK_TAPE', label: 'Mask Tape', icon: <RectangleHorizontal className="w-4 h-4" /> },
  { id: 'OCR_CROP', label: 'OCR to MCQ', icon: <Crop className="w-4 h-4" /> },
  { id: 'ERASER', label: 'Eraser', icon: <Eraser className="w-4 h-4" /> },
];

interface PdfStudioFloatingAnnotationToolbarProps {
  activeTool: StudioTool;
  shapeVariant: ShapeVariant;
  highlightVariant: HighlightVariant;
  activeColorHex: string;
  strokeWidthNorm: number;
  canUndo: boolean;
  canRedo: boolean;
  viewerPrefs: DocumentViewerPrefs;
  showLayerPanel: boolean;
  showCoverPanel: boolean;
  isDockedLeft: boolean;
  isCollapsed: boolean;
  onToggleDockedSide: () => void;
  onToggleCollapsed: () => void;
  onSelectTool: (tool: StudioTool) => void;
  onSelectShapeVariant: (shape: ShapeVariant) => void;
  onSelectHighlightVariant: (variant: HighlightVariant) => void;
  onSelectColorHex: (hex: string) => void;
  onSelectStrokeWidth: (widthNorm: number) => void;
  onUndo: () => void;
  onRedo: () => void;
  onToggleShowAll: () => void;
  onToggleLayerPanel: () => void;
  onToggleCoverPanel: () => void;
}

export const PdfStudioFloatingAnnotationToolbar: React.FC<
  PdfStudioFloatingAnnotationToolbarProps
> = ({
  activeTool,
  shapeVariant,
  highlightVariant,
  activeColorHex,
  strokeWidthNorm,
  canUndo,
  canRedo,
  viewerPrefs,
  showLayerPanel,
  showCoverPanel,
  isDockedLeft,
  isCollapsed,
  onToggleDockedSide,
  onToggleCollapsed,
  onSelectTool,
  onSelectShapeVariant,
  onSelectHighlightVariant,
  onSelectColorHex,
  onSelectStrokeWidth,
  onUndo,
  onRedo,
  onToggleShowAll,
  onToggleLayerPanel,
  onToggleCoverPanel,
}) => {
  const { colors, tokens } = useTheme();
  const [verticalOffsetPx, setVerticalOffsetPx] = useState(0);
  const dragOriginRef = useRef<{ startY: number; startOffset: number } | null>(null);

  const handleDragStart = (e: React.PointerEvent<HTMLButtonElement | HTMLDivElement>) => {
    e.stopPropagation();
    e.currentTarget.setPointerCapture(e.pointerId);
    dragOriginRef.current = { startY: e.clientY, startOffset: verticalOffsetPx };
  };

  const handleDragMove = (e: React.PointerEvent<HTMLButtonElement | HTMLDivElement>) => {
    if (!dragOriginRef.current) return;
    e.stopPropagation();
    const dy = e.clientY - dragOriginRef.current.startY;
    setVerticalOffsetPx(Math.max(-200, Math.min(200, dragOriginRef.current.startOffset + dy)));
  };

  const handleDragEnd = (e: React.PointerEvent<HTMLButtonElement | HTMLDivElement>) => {
    if (!dragOriginRef.current) return;
    e.stopPropagation();
    dragOriginRef.current = null;
  };

  const dockSideClass = isDockedLeft ? 'left-2' : 'right-2';
  const activeMeta = STUDIO_TOOL_ITEMS.find((t) => t.id === activeTool) ?? STUDIO_TOOL_ITEMS[0];

  if (isCollapsed) {
    return (
      <div
        className={`absolute top-1/2 z-30 ${dockSideClass}`}
        style={{ transform: `translateY(calc(-50% + ${verticalOffsetPx}px))` }}
        onPointerDown={(e) => e.stopPropagation()}
        onClick={(e) => e.stopPropagation()}
      >
        <div
          className="flex items-center gap-1 border p-1 shadow-xl backdrop-blur-xs"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.teal,
            borderRadius: `${tokens.pillRadiusPx}px`,
          }}
        >
          <div
            onPointerDown={handleDragStart}
            onPointerMove={handleDragMove}
            onPointerUp={handleDragEnd}
            onPointerCancel={handleDragEnd}
            title="Drag vertically to reposition toolbar"
            className="min-w-[28px] min-h-[40px] flex items-center justify-center cursor-grab active:cursor-grabbing"
            style={{ touchAction: 'none', color: colors.inkMuted }}
          >
            <GripHorizontal className="w-3.5 h-3.5" />
          </div>
          <button
            type="button"
            data-testid="pdf-floating-toolbar-toggle-btn"
            onClick={onToggleCollapsed}
            aria-label={`Expand annotation toolbar (${activeMeta.label})`}
            title={`Expand annotation tools (${activeMeta.label})`}
            className="min-h-[44px] px-2.5 flex items-center gap-1.5 text-xs font-extrabold"
            style={{ color: colors.tealDark }}
          >
            {activeMeta.icon}
            <span
              className="w-2.5 h-2.5 rounded-full border shrink-0"
              style={{ backgroundColor: activeColorHex, borderColor: colors.border }}
            />
            <Maximize2 className="w-3.5 h-3.5" style={{ color: colors.inkMuted }} />
          </button>
        </div>
      </div>
    );
  }

  const showSubOptions =
    activeTool === 'HIGHLIGHT' ||
    activeTool === 'INK' ||
    activeTool === 'SHAPE_BOX' ||
    activeTool === 'TEXT_NOTE' ||
    activeTool === 'MASK_TAPE';

  const subPanel = showSubOptions ? (
    <div
      className="w-40 max-h-[340px] overflow-y-auto border p-2 shadow-xl space-y-2 text-xs"
      style={{
        backgroundColor: colors.surface,
        borderColor: colors.border,
        borderRadius: `${tokens.cardRadiusPx}px`,
      }}
    >
      <div className="text-[11px] font-black" style={{ color: colors.tealDark }}>
        {activeMeta.label}
      </div>

      {activeTool === 'HIGHLIGHT' && (
        <div className="space-y-1">
          {(['BOX', 'FREEHAND'] as HighlightVariant[]).map((hk) => {
            const selected = highlightVariant === hk;
            return (
              <button
                key={hk}
                type="button"
                onClick={() => onSelectHighlightVariant(hk)}
                className="w-full min-h-[38px] px-2.5 py-1 text-[11px] font-bold border text-left"
                style={{
                  backgroundColor: selected ? colors.tealLight : colors.surfaceVariant,
                  borderColor: selected ? colors.teal : colors.border,
                  color: selected ? colors.tealDark : colors.inkBold,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                {hk === 'BOX' ? 'Box Span' : 'Freehand'}
              </button>
            );
          })}
        </div>
      )}

      {activeTool === 'SHAPE_BOX' && (
        <div className="grid grid-cols-2 gap-1">
          {(
            [
              { id: 'RECT' as const, label: 'Rect', icon: <Square className="w-3 h-3" /> },
              { id: 'CIRCLE' as const, label: 'Circle', icon: <Circle className="w-3 h-3" /> },
              { id: 'ARROW' as const, label: 'Arrow', icon: <ArrowUpRight className="w-3 h-3" /> },
              { id: 'UNDERLINE' as const, label: 'Line', icon: <Minus className="w-3 h-3" /> },
            ]
          ).map((sv) => {
            const selected = shapeVariant === sv.id;
            return (
              <button
                key={sv.id}
                type="button"
                onClick={() => onSelectShapeVariant(sv.id)}
                className="min-h-[36px] px-2 py-1 text-[10px] font-bold border flex items-center gap-1"
                style={{
                  backgroundColor: selected ? colors.tealLight : colors.surfaceVariant,
                  borderColor: selected ? colors.teal : colors.border,
                  color: selected ? colors.tealDark : colors.inkBold,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                {sv.icon}
                <span className="truncate">{sv.label}</span>
              </button>
            );
          })}
        </div>
      )}

      <div className="flex flex-wrap gap-1.5">
        {PDF_STUDIO_INK_COLOR_PRESETS.map((preset) => {
          const selected = activeColorHex.toLowerCase() === preset.hex.toLowerCase();
          return (
            <button
              key={preset.hex}
              type="button"
              onClick={() => onSelectColorHex(preset.hex)}
              aria-label={`Color ${preset.label}`}
              title={preset.label}
              className="w-7 h-7 rounded-full border-2 flex items-center justify-center"
              style={{
                backgroundColor: preset.hex,
                borderColor: selected ? colors.inkBold : colors.border,
              }}
            >
              {selected && <Check className="w-3.5 h-3.5 text-white drop-shadow" />}
            </button>
          );
        })}
      </div>

      {(activeTool === 'INK' || activeTool === 'SHAPE_BOX' || activeTool === 'HIGHLIGHT') && (
        <div className="flex gap-1">
          {[
            { label: 'Thin', val: 0.0028 },
            { label: 'Med', val: 0.0045 },
            { label: 'Bold', val: 0.0075 },
          ].map((sz) => {
            const selected = Math.abs(strokeWidthNorm - sz.val) < 0.001;
            return (
              <button
                key={sz.label}
                type="button"
                onClick={() => onSelectStrokeWidth(sz.val)}
                className="flex-1 min-h-[34px] text-[10px] font-bold border"
                style={{
                  backgroundColor: selected ? colors.navyBanner : colors.surfaceVariant,
                  borderColor: selected ? colors.navyBanner : colors.border,
                  color: selected ? colors.navyBannerText : colors.inkBold,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                {sz.label}
              </button>
            );
          })}
        </div>
      )}
    </div>
  ) : null;

  const mainRail = (
    <div
      className="w-12 max-h-[420px] overflow-y-auto border py-1 flex flex-col items-center gap-0.5 shadow-xl"
      style={{
        backgroundColor: colors.surface,
        borderColor: colors.border,
        borderRadius: `${tokens.cardRadiusPx}px`,
      }}
    >
      <button
        type="button"
        onPointerDown={handleDragStart}
        onPointerMove={handleDragMove}
        onPointerUp={handleDragEnd}
        onPointerCancel={handleDragEnd}
        aria-label="Drag floating annotation toolbar vertically"
        title="Drag vertically to move toolbar"
        className="w-10 min-h-[30px] flex items-center justify-center cursor-grab active:cursor-grabbing"
        style={{ touchAction: 'none', color: colors.inkMuted }}
      >
        <GripHorizontal className="w-4 h-4" />
      </button>

      <button
        type="button"
        data-testid="pdf-floating-toolbar-toggle-btn"
        onClick={onToggleCollapsed}
        aria-label="Collapse floating annotation toolbar"
        title="Collapse floating toolbar"
        className="w-10 min-h-[44px] flex items-center justify-center rounded-lg hover:opacity-80"
        style={{ color: colors.inkBold }}
      >
        <Minimize2 className="w-4 h-4" />
      </button>

      <button
        type="button"
        data-testid="pdf-floating-toolbar-dock-btn"
        onClick={onToggleDockedSide}
        aria-label={isDockedLeft ? 'Dock toolbar to right side' : 'Dock toolbar to left side'}
        title={isDockedLeft ? 'Dock to right side' : 'Dock to left side'}
        className="w-10 min-h-[44px] flex items-center justify-center rounded-lg hover:opacity-80"
        style={{ color: colors.tealDark }}
      >
        {isDockedLeft ? <PanelRight className="w-4 h-4" /> : <PanelLeft className="w-4 h-4" />}
      </button>

      <div className="w-8 my-0.5 border-t" style={{ borderColor: colors.borderLight }} />

      {STUDIO_TOOL_ITEMS.map((tool) => {
        const selected = activeTool === tool.id;
        return (
          <button
            key={tool.id}
            type="button"
            data-testid={`pdf-tool-${tool.id.toLowerCase()}`}
            onClick={() => onSelectTool(tool.id)}
            aria-pressed={selected}
            aria-label={tool.label}
            title={tool.label}
            className="w-10 min-h-[44px] flex items-center justify-center border"
            style={{
              backgroundColor: selected ? colors.teal : 'transparent',
              borderColor: selected ? colors.tealDark : 'transparent',
              color: selected ? colors.onAccentText : colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            {tool.icon}
          </button>
        );
      })}

      <div className="w-8 my-0.5 border-t" style={{ borderColor: colors.borderLight }} />

      <button
        type="button"
        data-testid="pdf-undo-btn"
        disabled={!canUndo}
        onClick={onUndo}
        aria-label="Undo page edit"
        title="Undo"
        className="w-10 min-h-[44px] flex items-center justify-center disabled:opacity-35"
        style={{ color: colors.inkBold }}
      >
        <Undo2 className="w-4 h-4" />
      </button>

      <button
        type="button"
        data-testid="pdf-redo-btn"
        disabled={!canRedo}
        onClick={onRedo}
        aria-label="Redo page edit"
        title="Redo"
        className="w-10 min-h-[44px] flex items-center justify-center disabled:opacity-35"
        style={{ color: colors.inkBold }}
      >
        <Redo2 className="w-4 h-4" />
      </button>

      <button
        type="button"
        data-testid="pdf-master-visibility-btn"
        onClick={onToggleShowAll}
        aria-pressed={!viewerPrefs.showAllAnnotations}
        aria-label={viewerPrefs.showAllAnnotations ? 'Hide all annotations' : 'Show all annotations'}
        title={viewerPrefs.showAllAnnotations ? 'Hide All Annotations' : 'Show All Annotations'}
        className="w-10 min-h-[44px] flex items-center justify-center"
        style={{ color: viewerPrefs.showAllAnnotations ? colors.tealDark : colors.red }}
      >
        {viewerPrefs.showAllAnnotations ? (
          <Eye className="w-4 h-4" />
        ) : (
          <EyeOff className="w-4 h-4" />
        )}
      </button>

      <button
        type="button"
        data-testid="pdf-layers-panel-btn"
        onClick={onToggleLayerPanel}
        aria-pressed={showLayerPanel}
        aria-label="Toggle annotation layers panel"
        title="Annotation Layers"
        className="w-10 min-h-[44px] flex items-center justify-center rounded-lg"
        style={{
          backgroundColor: showLayerPanel ? colors.tealLight : 'transparent',
          color: showLayerPanel ? colors.tealDark : colors.inkBold,
        }}
      >
        <Layers className="w-4 h-4" />
      </button>

      <button
        type="button"
        data-testid="pdf-cover-sheet-btn"
        onClick={onToggleCoverPanel}
        aria-pressed={showCoverPanel || viewerPrefs.coverSheet.enabled}
        aria-label="Toggle Answer-Key Cover Sheet"
        title="Answer-Key Cover Sheet"
        className="w-10 min-h-[44px] flex items-center justify-center rounded-lg"
        style={{
          backgroundColor:
            showCoverPanel || viewerPrefs.coverSheet.enabled ? colors.tealLight : 'transparent',
          color:
            showCoverPanel || viewerPrefs.coverSheet.enabled ? colors.tealDark : colors.inkBold,
        }}
      >
        <View className="w-4 h-4" />
      </button>
    </div>
  );

  return (
    <div
      data-testid="pdf-floating-annotation-toolbar"
      className={`absolute top-1/2 z-30 flex items-center gap-1.5 ${dockSideClass}`}
      style={{ transform: `translateY(calc(-50% + ${verticalOffsetPx}px))` }}
      onPointerDown={(e) => e.stopPropagation()}
      onClick={(e) => e.stopPropagation()}
    >
      {isDockedLeft ? (
        <>
          {mainRail}
          {subPanel}
        </>
      ) : (
        <>
          {subPanel}
          {mainRail}
        </>
      )}
    </div>
  );
};

interface PdfStudioBottomQuickActionBarProps {
  config: BottomQuickActionConfig;
  metrics: PdfResponsiveWorkspaceMetrics;
  isAnnotationActive: boolean;
  isSplitActive: boolean;
  isCoverActive: boolean;
  openTabsCount: number;
  onAction: (action: QuickActionId) => void;
}

export const PdfStudioBottomQuickActionBar: React.FC<PdfStudioBottomQuickActionBarProps> = ({
  config,
  metrics,
  isAnnotationActive,
  isSplitActive,
  isCoverActive,
  openTabsCount,
  onAction,
}) => {
  const { colors, tokens } = useTheme();
  const showLabels = metrics.showQuickActionLabels || !config.compactOnPhone;

  return (
    <div
      data-testid="pdf-bottom-quick-action-bar"
      className="flex items-center justify-evenly gap-1 overflow-x-auto px-2 min-h-[46px]"
      style={{
        backgroundColor: colors.surface,
      }}
    >
      {config.actions.map((action) => {
        const highlighted =
          (action === 'ANNOTATE' && isAnnotationActive) ||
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
            aria-label={accessibleLabel}
            aria-pressed={highlighted}
            title={accessibleLabel}
            className="min-w-[44px] min-h-[44px] px-2.5 flex items-center justify-center gap-1.5 border text-xs font-semibold shrink-0 transition"
            style={{
              backgroundColor: highlighted ? colors.tealLight : 'transparent',
              borderColor: highlighted ? colors.teal : 'transparent',
              color: highlighted ? colors.tealDark : colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            {quickActionIcon(action)}
            {showLabels && (
              <span className="whitespace-nowrap">
                {action === 'TAB_MANAGER' ? `Tabs (${openTabsCount})` : meta.shortLabel}
              </span>
            )}
          </button>
        );
      })}
    </div>
  );
};
