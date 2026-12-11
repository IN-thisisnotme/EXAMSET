import React, { useEffect, useLayoutEffect, useRef, useState } from 'react';
import {
  ArrowDown,
  ArrowLeft,
  ArrowRight,
  ArrowUp,
  ArrowUpRight,
  Bookmark,
  Check,
  Circle,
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
  Library,
  Minimize2,
  Minus,
  Pen,
  Plus,
  Redo2,
  RectangleHorizontal,
  RotateCcw,
  Search,
  SlidersHorizontal,
  Square,
  StickyNote,
  Trash2,
  Undo2,
  Upload,
  View,
  X,
} from 'lucide-react';
import {
  type BottomQuickActionConfig,
  clampFloatingCapsulePx,
  createDefaultBottomQuickActionConfig,
  DEFAULT_PEN_PRESETS,
  type DocumentViewerPrefs,
  mapPenFamilyToHighlightKind,
  mapPenFamilyToStudioTool,
  type PdfResponsiveWorkspaceMetrics,
  type PenFamily,
  type PenPresetItem,
  type QuickActionId,
  resolveEdgeSmartPopoverPlacement,
  resolveFloatingCapsuleLayout,
  type StudioTool,
  updateFloatingCapsuleLayoutMemory,
} from '../../types/studyDocs';
import type { HighlightVariant, ShapeVariant } from './PdfStudioAnnotationCanvas';
import { useTheme } from '../../theme/ThemeProvider';
import { PDF_READER_CHARCOAL_TOKENS } from '../../theme/pdfReaderTheme';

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

const PEN_FAMILY_META: Array<{ id: PenFamily; label: string; shortLabel: string; code: string }> = [
  { id: 'BALLPOINT', label: 'Ballpoint Pen', shortLabel: 'Ball', code: '0.5' },
  { id: 'FOUNTAIN', label: 'Fountain Pen', shortLabel: 'Fount', code: '1.5' },
  { id: 'HIGHLIGHTER_STRAIGHT', label: 'Straight Highlighter', shortLabel: 'HL Box', code: '4.2' },
  { id: 'HIGHLIGHTER_ROUND', label: 'Round Highlighter', shortLabel: 'HL Rnd', code: '3.6' },
  { id: 'MASK_TAPE', label: 'Mask Tape', shortLabel: 'Mask', code: 'M' },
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
  /** @deprecated Legacy edge-docking flag retired in Chunk 4C; free 2D XY positioning replaces dock sides. */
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
  onUndo: () => void;
  onRedo: () => void;
  onToggleShowAll: () => void;
  onToggleLayerPanel: () => void;
  onToggleCoverPanel: () => void;
  quickActionConfig?: BottomQuickActionConfig;
  isLandscape?: boolean;
  onUpdateQuickActionConfig?: (next: BottomQuickActionConfig) => void;
  onActivePenPresetChanged?: (preset: PenPresetItem) => void;
}

/**
 * Chunk 4C: Free 2D XY Floating Annotation Capsule (Vertical <-> Horizontal, Unified Pen Presets, Full Memory).
 * Zero dock-side switch button & zero inline boxy sub-panel; uses compact Charcoal edge-smart popovers.
 */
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
  isCollapsed,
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
  quickActionConfig,
  isLandscape = false,
  onUpdateQuickActionConfig,
  onActivePenPresetChanged,
}) => {
  const charcoal = PDF_READER_CHARCOAL_TOKENS;
  const stageBoundsRef = useRef<HTMLDivElement | null>(null);
  const capsuleRef = useRef<HTMLDivElement | null>(null);

  const [localConfig, setLocalConfig] = useState<BottomQuickActionConfig>(
    () => quickActionConfig ?? createDefaultBottomQuickActionConfig()
  );
  useEffect(() => {
    if (quickActionConfig) setLocalConfig(quickActionConfig);
  }, [quickActionConfig]);

  const emitConfig = (next: BottomQuickActionConfig) => {
    setLocalConfig(next);
    onUpdateQuickActionConfig?.(next);
  };

  const mem = resolveFloatingCapsuleLayout(localConfig, isLandscape);
  const [xNorm, setXNorm] = useState(mem.xNorm);
  const [yNorm, setYNorm] = useState(mem.yNorm);
  useEffect(() => {
    setXNorm(mem.xNorm);
    setYNorm(mem.yNorm);
  }, [mem.xNorm, mem.yNorm]);

  const [stageSize, setStageSize] = useState({ width: 900, height: 640 });
  const [capsuleSize, setCapsuleSize] = useState({ width: 38, height: 320 });
  const [showPenConfigSheet, setShowPenConfigSheet] = useState(false);
  const [showShapesPopover, setShowShapesPopover] = useState(false);
  const [showA11yMenu, setShowA11yMenu] = useState(false);

  useLayoutEffect(() => {
    const parentEl = stageBoundsRef.current?.parentElement;
    if (!parentEl) return;
    const syncSize = () => {
      const rect = parentEl.getBoundingClientRect();
      if (rect.width > 0 && rect.height > 0) {
        setStageSize({ width: rect.width, height: rect.height });
      }
    };
    syncSize();
    if (typeof ResizeObserver !== 'undefined') {
      const ro = new ResizeObserver(syncSize);
      ro.observe(parentEl);
      return () => ro.disconnect();
    }
    return undefined;
  }, []);

  useLayoutEffect(() => {
    const capEl = capsuleRef.current;
    if (!capEl) return;
    const rect = capEl.getBoundingClientRect();
    if (rect.width > 0 && rect.height > 0) {
      setCapsuleSize({ width: rect.width, height: rect.height });
    }
  }, [isCollapsed, mem.orientation, localConfig.floatingCapsulePenPresets?.length]);

  const orientation = mem.orientation;
  const isVertical = orientation === 'VERTICAL';
  const presets =
    localConfig.floatingCapsulePenPresets && localConfig.floatingCapsulePenPresets.length > 0
      ? localConfig.floatingCapsulePenPresets
      : DEFAULT_PEN_PRESETS;
  const activePreset =
    presets.find((p) => p.id === localConfig.floatingCapsuleActivePresetId) ?? presets[0];

  const clamped = clampFloatingCapsulePx({
    xNorm,
    yNorm,
    stageWidthPx: stageSize.width,
    stageHeightPx: stageSize.height,
    capsuleWidthPx: isCollapsed ? 48 : capsuleSize.width || (isVertical ? 38 : 300),
    capsuleHeightPx: isCollapsed ? 48 : capsuleSize.height || (isVertical ? 300 : 40),
    marginPx: 8,
  });

  const dragOriginRef = useRef<{
    startX: number;
    startY: number;
    startLeft: number;
    startTop: number;
    moved: boolean;
  } | null>(null);

  const handleDragStart = (e: React.PointerEvent<HTMLElement>) => {
    e.stopPropagation();
    try {
      e.currentTarget.setPointerCapture(e.pointerId);
    } catch {
      // Ignore in synthetic DOM tests without pointer capture support
    }
    dragOriginRef.current = {
      startX: e.clientX,
      startY: e.clientY,
      startLeft: clamped.leftPx,
      startTop: clamped.topPx,
      moved: false,
    };
  };

  const handleDragMove = (e: React.PointerEvent<HTMLElement>) => {
    const origin = dragOriginRef.current;
    if (!origin) return;
    e.stopPropagation();
    const dx = e.clientX - origin.startX;
    const dy = e.clientY - origin.startY;
    if (Math.hypot(dx, dy) > 4) {
      origin.moved = true;
      setShowPenConfigSheet(false);
      setShowShapesPopover(false);
    }
    const margin = 8;
    const capW = isCollapsed ? 48 : capsuleSize.width || 38;
    const capH = isCollapsed ? 48 : capsuleSize.height || 300;
    const maxX = Math.max(margin, stageSize.width - capW - margin);
    const maxY = Math.max(margin, stageSize.height - capH - margin);
    const nextLeft = Math.min(maxX, Math.max(margin, origin.startLeft + dx));
    const nextTop = Math.min(maxY, Math.max(margin, origin.startTop + dy));
    setXNorm(maxX > margin ? (nextLeft - margin) / (maxX - margin) : 0);
    setYNorm(maxY > margin ? (nextTop - margin) / (maxY - margin) : 0);
  };

  const handleDragEnd = (e: React.PointerEvent<HTMLElement>) => {
    const origin = dragOriginRef.current;
    if (!origin) return;
    e.stopPropagation();
    dragOriginRef.current = null;
    if (origin.moved) {
      emitConfig(
        updateFloatingCapsuleLayoutMemory(localConfig, {
          xNorm,
          yNorm,
          orientation,
          isLandscape,
        })
      );
    }
  };

  const handleHandleClick = (e: React.MouseEvent<HTMLButtonElement>) => {
    e.stopPropagation();
    if (dragOriginRef.current?.moved) return;
    setShowA11yMenu((v) => !v);
    setShowPenConfigSheet(false);
    setShowShapesPopover(false);
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLButtonElement>) => {
    const step = e.shiftKey ? 0.1 : 0.05;
    let dx = 0;
    let dy = 0;
    if (e.key === 'ArrowLeft') dx = -step;
    else if (e.key === 'ArrowRight') dx = step;
    else if (e.key === 'ArrowUp') dy = -step;
    else if (e.key === 'ArrowDown') dy = step;
    else if (e.key === 'r' || e.key === 'R') {
      e.preventDefault();
      const toggled = orientation === 'VERTICAL' ? 'HORIZONTAL' : 'VERTICAL';
      emitConfig(
        updateFloatingCapsuleLayoutMemory(localConfig, {
          xNorm,
          yNorm,
          orientation: toggled,
          isLandscape,
        })
      );
      return;
    } else {
      return;
    }
    e.preventDefault();
    const nx = Math.min(1, Math.max(0, xNorm + dx));
    const ny = Math.min(1, Math.max(0, yNorm + dy));
    setXNorm(nx);
    setYNorm(ny);
    emitConfig(
      updateFloatingCapsuleLayoutMemory(localConfig, {
        xNorm: nx,
        yNorm: ny,
        orientation,
        isLandscape,
      })
    );
  };

  const applyPresetSelection = (preset: PenPresetItem) => {
    const mappedTool = mapPenFamilyToStudioTool(preset.family);
    const mappedHl = mapPenFamilyToHighlightKind(preset.family);
    onSelectTool(mappedTool);
    onSelectHighlightVariant(mappedHl);
    onSelectColorHex(preset.colorHex);
    onSelectStrokeWidth(preset.strokeWidthNorm);
    onActivePenPresetChanged?.(preset);
    emitConfig({
      ...localConfig,
      floatingCapsuleActivePresetId: preset.id,
      floatingCapsuleActiveTool: mappedTool,
      floatingCapsuleColorHex: preset.colorHex,
      floatingCapsuleStrokeWidthNorm: preset.strokeWidthNorm,
    });
  };

  const activeMeta = STUDIO_TOOL_ITEMS.find((t) => t.id === activeTool) ?? STUDIO_TOOL_ITEMS[0];

  if (isCollapsed) {
    return (
      <div
        ref={stageBoundsRef}
        className="pointer-events-none absolute inset-0 z-30"
      >
        <div
          ref={capsuleRef}
          className="pointer-events-auto absolute w-12 h-12 flex items-center justify-center"
          style={{ left: `${clamped.leftPx}px`, top: `${clamped.topPx}px` }}
          onPointerDown={(e) => {
            handleDragStart(e);
          }}
          onPointerMove={handleDragMove}
          onPointerUp={handleDragEnd}
          onPointerCancel={handleDragEnd}
          onClick={(e) => e.stopPropagation()}
        >
          <button
            type="button"
            data-testid="pdf-floating-toolbar-toggle-btn"
            onClick={() => {
              if (!dragOriginRef.current?.moved) onToggleCollapsed();
            }}
            aria-label={`Expand annotation capsule (${activeMeta.label})`}
            title={`Expand annotation capsule (${activeMeta.label})`}
            className="w-[38px] h-[38px] rounded-full border-2 flex items-center justify-center relative shadow-2xl transition hover:scale-105"
            style={{
              backgroundColor: charcoal.surfaceElevated,
              borderColor: charcoal.accentAmber,
              color: charcoal.accentWarmYellow,
            }}
          >
            {activeMeta.icon}
            <span
              className="w-2 h-2 rounded-full border absolute bottom-1 right-1"
              style={{ backgroundColor: activeColorHex, borderColor: charcoal.textPrimary }}
            />
          </button>
        </div>
      </div>
    );
  }

  const placement = resolveEdgeSmartPopoverPlacement({
    capsuleLeftPx: clamped.leftPx,
    capsuleTopPx: clamped.topPx,
    capsuleWidthPx: capsuleSize.width || (isVertical ? 38 : 300),
    capsuleHeightPx: capsuleSize.height || (isVertical ? 300 : 40),
    stageWidthPx: stageSize.width,
    stageHeightPx: stageSize.height,
    orientation,
  });

  const popW = 248;
  const popH = 290;
  const gap = 8;
  const capW = capsuleSize.width || (isVertical ? 38 : 300);
  const capH = capsuleSize.height || (isVertical ? 300 : 40);
  const rawPopX = isVertical
    ? placement.openOnLeadingSide
      ? clamped.leftPx - popW - gap
      : clamped.leftPx + capW + gap
    : placement.alignCrossEnd
    ? clamped.leftPx + capW - popW
    : clamped.leftPx;
  const rawPopY = isVertical
    ? placement.alignCrossEnd
      ? clamped.topPx + capH - popH
      : clamped.topPx
    : placement.openOnLeadingSide
    ? clamped.topPx - popH - gap
    : clamped.topPx + capH + gap;
  const popX = Math.min(Math.max(8, stageSize.width - popW - 8), Math.max(8, rawPopX));
  const popY = Math.min(Math.max(8, stageSize.height - popH - 8), Math.max(8, rawPopY));

  const anyPopover = showPenConfigSheet || showShapesPopover || showA11yMenu;

  return (
    <div ref={stageBoundsRef} className="pointer-events-none absolute inset-0 z-30">
      {/* Main Charcoal 2D XY Capsule */}
      <div
        ref={capsuleRef}
        data-testid="pdf-floating-annotation-toolbar"
        data-orientation={orientation}
        className={`pointer-events-auto absolute border shadow-2xl flex ${
          isVertical
            ? 'w-[38px] max-h-[65%] flex-col items-center py-1.5 overflow-y-auto overflow-x-hidden gap-0.5'
            : 'h-[40px] max-w-[75%] flex-row items-center px-1.5 overflow-x-auto overflow-y-hidden gap-0.5'
        }`}
        style={{
          left: `${clamped.leftPx}px`,
          top: `${clamped.topPx}px`,
          borderRadius: '22px',
          backgroundColor: 'rgba(27, 31, 38, 0.96)',
          borderColor: charcoal.border,
          color: charcoal.textPrimary,
        }}
        onPointerDown={(e) => e.stopPropagation()}
        onClick={(e) => e.stopPropagation()}
      >
        {/* 1) Dedicated 2D drag handle + Keyboard/A11y nudge trigger */}
        <button
          type="button"
          data-testid="pdf-floating-toolbar-drag-handle"
          onPointerDown={handleDragStart}
          onPointerMove={handleDragMove}
          onPointerUp={handleDragEnd}
          onPointerCancel={handleDragEnd}
          onClick={handleHandleClick}
          onKeyDown={handleKeyDown}
          aria-label="Drag floating annotation capsule or open position controls (use arrow keys to nudge, R to flip orientation)"
          title="Drag freely anywhere • Tap for position nudges • Arrow keys move • R flips orientation"
          className="w-[34px] h-[34px] shrink-0 rounded-full flex items-center justify-center cursor-grab active:cursor-grabbing"
          style={{
            touchAction: 'none',
            color: showA11yMenu ? charcoal.accentWarmYellow : charcoal.textSecondary,
          }}
        >
          <GripHorizontal className="w-4 h-4" />
        </button>

        {/* 2) Vertical <-> Horizontal orientation flip directly on capsule */}
        <button
          type="button"
          data-testid="pdf-floating-toolbar-orientation-btn"
          onClick={() => {
            const toggled = orientation === 'VERTICAL' ? 'HORIZONTAL' : 'VERTICAL';
            setShowPenConfigSheet(false);
            setShowShapesPopover(false);
            emitConfig(
              updateFloatingCapsuleLayoutMemory(localConfig, {
                xNorm,
                yNorm,
                orientation: toggled,
                isLandscape,
              })
            );
          }}
          aria-label={isVertical ? 'Switch capsule to horizontal' : 'Switch capsule to vertical'}
          title={isVertical ? 'Switch to horizontal capsule' : 'Switch to vertical capsule'}
          className="w-[34px] h-[34px] shrink-0 rounded-full flex items-center justify-center hover:bg-white/10"
          style={{ color: charcoal.accentWarmYellow }}
        >
          <RotateCcw className="w-3.5 h-3.5" />
        </button>

        {/* 3) Collapse button */}
        <button
          type="button"
          data-testid="pdf-floating-toolbar-toggle-btn"
          onClick={() => {
            setShowPenConfigSheet(false);
            setShowShapesPopover(false);
            setShowA11yMenu(false);
            onToggleCollapsed();
          }}
          aria-label="Collapse annotation capsule"
          title="Collapse capsule"
          className="w-[34px] h-[34px] shrink-0 rounded-full flex items-center justify-center hover:bg-white/10"
          style={{ color: charcoal.textPrimary }}
        >
          <Minimize2 className="w-3.5 h-3.5" />
        </button>

        <div
          className={isVertical ? 'w-5 my-0.5 border-t border-dashed shrink-0' : 'h-5 mx-0.5 border-l border-dashed shrink-0'}
          style={{ borderColor: charcoal.border }}
        />

        {/* 4) Unified Pen Presets */}
        {presets.map((preset) => {
          const mappedTool = mapPenFamilyToStudioTool(preset.family);
          const isSelected =
            activePreset.id === preset.id &&
            activeTool === mappedTool &&
            (preset.family !== 'HIGHLIGHTER_STRAIGHT' || highlightVariant === 'BOX') &&
            (preset.family !== 'HIGHLIGHTER_ROUND' || highlightVariant === 'FREEHAND');
          const famMeta = PEN_FAMILY_META.find((f) => f.id === preset.family);

          return (
            <button
              key={preset.id}
              type="button"
              data-testid={`pdf-pen-preset-${preset.id}`}
              onClick={() => {
                if (isSelected) {
                  setShowPenConfigSheet((v) => !v);
                  setShowShapesPopover(false);
                  setShowA11yMenu(false);
                } else {
                  setShowPenConfigSheet(false);
                  setShowShapesPopover(false);
                  applyPresetSelection(preset);
                }
              }}
              aria-pressed={isSelected}
              aria-label={`${famMeta?.label ?? preset.family} (${preset.label})`}
              title={`${famMeta?.label ?? preset.family} (${preset.label}) — tap again to configure`}
              className="w-[34px] h-[34px] shrink-0 rounded-xl flex flex-col items-center justify-center border transition"
              style={{
                backgroundColor: isSelected ? charcoal.accentMutedContainer : 'transparent',
                borderColor: isSelected ? charcoal.accentAmber : 'transparent',
                color: isSelected ? charcoal.accentWarmYellow : charcoal.textSecondary,
              }}
            >
              <span
                className={`${preset.family === 'HIGHLIGHTER_STRAIGHT' ? 'w-2.5 h-2.5 rounded-[3px]' : 'w-2.5 h-2.5 rounded-full'} border`}
                style={{
                  backgroundColor: preset.colorHex,
                  borderColor: 'rgba(243, 245, 248, 0.7)',
                }}
              />
              <span className="text-[8px] font-bold leading-none mt-0.5">{preset.label.slice(0, 4)}</span>
            </button>
          );
        })}

        {/* + Add Pen Preset */}
        <button
          type="button"
          data-testid="pdf-add-pen-preset-btn"
          onClick={() => {
            const newId = `pen_custom_${Date.now().toString(36)}`;
            const nextPreset: PenPresetItem = {
              ...activePreset,
              id: newId,
              label: `P${presets.length + 1}`,
            };
            const updated = [...presets, nextPreset];
            const mappedTool = mapPenFamilyToStudioTool(nextPreset.family);
            onSelectTool(mappedTool);
            onSelectHighlightVariant(mapPenFamilyToHighlightKind(nextPreset.family));
            onSelectColorHex(nextPreset.colorHex);
            onSelectStrokeWidth(nextPreset.strokeWidthNorm);
            onActivePenPresetChanged?.(nextPreset);
            emitConfig({
              ...localConfig,
              floatingCapsulePenPresets: updated,
              floatingCapsuleActivePresetId: newId,
              floatingCapsuleActiveTool: mappedTool,
              floatingCapsuleColorHex: nextPreset.colorHex,
              floatingCapsuleStrokeWidthNorm: nextPreset.strokeWidthNorm,
            });
            setShowShapesPopover(false);
            setShowA11yMenu(false);
            setShowPenConfigSheet(true);
          }}
          aria-label="Add custom pen preset"
          title="Add custom pen preset"
          className="w-[34px] h-[34px] shrink-0 rounded-full flex items-center justify-center hover:bg-white/10"
          style={{ color: charcoal.accentAmber }}
        >
          <Plus className="w-4 h-4" />
        </button>

        <div
          className={isVertical ? 'w-5 my-0.5 border-t border-dashed shrink-0' : 'h-5 mx-0.5 border-l border-dashed shrink-0'}
          style={{ borderColor: charcoal.border }}
        />

        {/* 5) Auxiliary Tools (strictly real implemented capabilities) */}
        {(
          [
            { id: 'PAN_ZOOM' as StudioTool, label: 'Pan & Read', icon: <Hand className="w-4 h-4" /> },
            { id: 'ERASER' as StudioTool, label: 'Eraser', icon: <Eraser className="w-4 h-4" /> },
            {
              id: 'SHAPE_BOX' as StudioTool,
              label: 'Shapes',
              icon:
                shapeVariant === 'CIRCLE' ? (
                  <Circle className="w-4 h-4" />
                ) : shapeVariant === 'ARROW' ? (
                  <ArrowUpRight className="w-4 h-4" />
                ) : shapeVariant === 'UNDERLINE' ? (
                  <Minus className="w-4 h-4" />
                ) : (
                  <Square className="w-4 h-4" />
                ),
            },
            { id: 'TEXT_NOTE' as StudioTool, label: 'Sticky Note', icon: <StickyNote className="w-4 h-4" /> },
          ]
        ).map((tool) => {
          const selected = activeTool === tool.id;
          return (
            <button
              key={tool.id}
              type="button"
              data-testid={`pdf-tool-${tool.id.toLowerCase()}`}
              onClick={() => {
                if (tool.id === 'SHAPE_BOX' && activeTool === 'SHAPE_BOX') {
                  setShowShapesPopover((v) => !v);
                  setShowPenConfigSheet(false);
                  setShowA11yMenu(false);
                } else {
                  setShowShapesPopover(tool.id === 'SHAPE_BOX');
                  setShowPenConfigSheet(false);
                  setShowA11yMenu(false);
                  onSelectTool(tool.id);
                  emitConfig({ ...localConfig, floatingCapsuleActiveTool: tool.id });
                }
              }}
              aria-pressed={selected}
              aria-label={tool.label}
              title={tool.label}
              className="w-[34px] h-[34px] shrink-0 rounded-xl flex items-center justify-center transition"
              style={{
                backgroundColor: selected ? charcoal.accentAmber : 'transparent',
                color: selected ? charcoal.onAccent : charcoal.textPrimary,
              }}
            >
              {tool.icon}
            </button>
          );
        })}

        <div
          className={isVertical ? 'w-5 my-0.5 border-t border-dashed shrink-0' : 'h-5 mx-0.5 border-l border-dashed shrink-0'}
          style={{ borderColor: charcoal.border }}
        />

        {/* 6) Undo / Redo / Visibility / Layers / Cover */}
        <button
          type="button"
          data-testid="pdf-undo-btn"
          disabled={!canUndo}
          onClick={onUndo}
          aria-label="Undo page edit"
          title="Undo"
          className="w-[34px] h-[34px] shrink-0 rounded-full flex items-center justify-center disabled:opacity-35"
          style={{ color: charcoal.textPrimary }}
        >
          <Undo2 className="w-3.5 h-3.5" />
        </button>

        <button
          type="button"
          data-testid="pdf-redo-btn"
          disabled={!canRedo}
          onClick={onRedo}
          aria-label="Redo page edit"
          title="Redo"
          className="w-[34px] h-[34px] shrink-0 rounded-full flex items-center justify-center disabled:opacity-35"
          style={{ color: charcoal.textPrimary }}
        >
          <Redo2 className="w-3.5 h-3.5" />
        </button>

        <button
          type="button"
          data-testid="pdf-master-visibility-btn"
          onClick={onToggleShowAll}
          aria-pressed={!viewerPrefs.showAllAnnotations}
          aria-label={viewerPrefs.showAllAnnotations ? 'Hide all annotations' : 'Show all annotations'}
          title={viewerPrefs.showAllAnnotations ? 'Hide All Annotations' : 'Show All Annotations'}
          className="w-[34px] h-[34px] shrink-0 rounded-full flex items-center justify-center"
          style={{ color: viewerPrefs.showAllAnnotations ? charcoal.accentWarmYellow : charcoal.danger }}
        >
          {viewerPrefs.showAllAnnotations ? <Eye className="w-3.5 h-3.5" /> : <EyeOff className="w-3.5 h-3.5" />}
        </button>

        <button
          type="button"
          data-testid="pdf-layers-panel-btn"
          onClick={onToggleLayerPanel}
          aria-pressed={showLayerPanel}
          aria-label="Toggle annotation layers panel"
          title="Annotation Layers"
          className="w-[34px] h-[34px] shrink-0 rounded-full flex items-center justify-center"
          style={{
            backgroundColor: showLayerPanel ? charcoal.accentMutedContainer : 'transparent',
            color: showLayerPanel ? charcoal.accentWarmYellow : charcoal.textPrimary,
          }}
        >
          <Layers className="w-3.5 h-3.5" />
        </button>

        <button
          type="button"
          data-testid="pdf-cover-sheet-btn"
          onClick={onToggleCoverPanel}
          aria-pressed={showCoverPanel || viewerPrefs.coverSheet.enabled}
          aria-label="Toggle Answer-Key Cover Sheet"
          title="Answer-Key Cover Sheet"
          className="w-[34px] h-[34px] shrink-0 rounded-full flex items-center justify-center"
          style={{
            backgroundColor:
              showCoverPanel || viewerPrefs.coverSheet.enabled ? charcoal.accentMutedContainer : 'transparent',
            color:
              showCoverPanel || viewerPrefs.coverSheet.enabled ? charcoal.accentWarmYellow : charcoal.textPrimary,
          }}
        >
          <View className="w-3.5 h-3.5" />
        </button>
      </div>

      {/* Edge-smart Dark Popover (Pen Config / Shapes / Accessibility Position Controls) */}
      {anyPopover && (
        <div
          data-testid={
            showPenConfigSheet
              ? 'pdf-pen-config-sheet'
              : showShapesPopover
              ? 'pdf-shapes-config-popover'
              : 'pdf-floating-capsule-a11y-menu'
          }
          className="pointer-events-auto absolute w-[248px] max-h-[72%] overflow-y-auto rounded-2xl border p-3 shadow-2xl space-y-2.5 text-xs"
          style={{
            left: `${popX}px`,
            top: `${popY}px`,
            backgroundColor: 'rgba(27, 31, 38, 0.98)',
            borderColor: charcoal.border,
            color: charcoal.textPrimary,
          }}
          onPointerDown={(e) => e.stopPropagation()}
          onClick={(e) => e.stopPropagation()}
        >
          {showPenConfigSheet && (
            <>
              <div className="flex items-center justify-between gap-2">
                <span className="font-bold truncate" style={{ color: charcoal.accentWarmYellow }}>
                  Pen Preset ({PEN_FAMILY_META.find((f) => f.id === activePreset.family)?.label ?? activePreset.family})
                </span>
                <button
                  type="button"
                  onClick={() => setShowPenConfigSheet(false)}
                  aria-label="Close pen config"
                  className="p-1.5 rounded-lg hover:bg-white/10"
                >
                  <X className="w-3.5 h-3.5" />
                </button>
              </div>

              <div className="flex flex-wrap gap-1">
                {PEN_FAMILY_META.map((fam) => {
                  const chosen = activePreset.family === fam.id;
                  return (
                    <button
                      key={fam.id}
                      type="button"
                      onClick={() => {
                        const updatedPreset: PenPresetItem = {
                          ...activePreset,
                          family: fam.id,
                          label: fam.code,
                          straightLineEnabled: fam.id === 'HIGHLIGHTER_STRAIGHT',
                        };
                        const nextList = presets.map((p) => (p.id === activePreset.id ? updatedPreset : p));
                        const mappedTool = mapPenFamilyToStudioTool(fam.id);
                        onSelectTool(mappedTool);
                        onSelectHighlightVariant(mapPenFamilyToHighlightKind(fam.id));
                        onActivePenPresetChanged?.(updatedPreset);
                        emitConfig({
                          ...localConfig,
                          floatingCapsulePenPresets: nextList,
                          floatingCapsuleActiveTool: mappedTool,
                        });
                      }}
                      className="px-2 py-1.5 rounded-lg border text-[10px] font-bold"
                      style={{
                        backgroundColor: chosen ? charcoal.accentMutedContainer : charcoal.surfaceSubtle,
                        borderColor: chosen ? charcoal.accentAmber : charcoal.border,
                        color: chosen ? charcoal.accentWarmYellow : charcoal.textPrimary,
                      }}
                    >
                      {fam.shortLabel}
                    </button>
                  );
                })}
              </div>

              <div className="flex flex-wrap gap-1.5">
                {PDF_STUDIO_INK_COLOR_PRESETS.map((preset) => {
                  const selected = activePreset.colorHex.toLowerCase() === preset.hex.toLowerCase();
                  return (
                    <button
                      key={preset.hex}
                      type="button"
                      onClick={() => {
                        const updatedPreset: PenPresetItem = { ...activePreset, colorHex: preset.hex };
                        const nextList = presets.map((p) => (p.id === activePreset.id ? updatedPreset : p));
                        onSelectColorHex(preset.hex);
                        onActivePenPresetChanged?.(updatedPreset);
                        emitConfig({
                          ...localConfig,
                          floatingCapsulePenPresets: nextList,
                          floatingCapsuleColorHex: preset.hex,
                        });
                      }}
                      aria-label={`Color ${preset.label}`}
                      className="w-7 h-7 rounded-full border-2 flex items-center justify-center"
                      style={{
                        backgroundColor: preset.hex,
                        borderColor: selected ? charcoal.accentWarmYellow : charcoal.border,
                      }}
                    >
                      {selected && <Check className="w-3.5 h-3.5 text-white drop-shadow" />}
                    </button>
                  );
                })}
              </div>

              <div>
                <div className="text-[11px] font-semibold mb-1">
                  Stroke Width: {(activePreset.strokeWidthNorm * 400).toFixed(1)}
                </div>
                <input
                  type="range"
                  data-testid="pdf-pen-config-width-slider"
                  min={0.0015}
                  max={0.03}
                  step={0.0005}
                  value={activePreset.strokeWidthNorm}
                  onChange={(e) => {
                    const cleanW = Math.min(0.03, Math.max(0.001, Number(e.target.value) || 0.004));
                    const updatedPreset: PenPresetItem = {
                      ...activePreset,
                      strokeWidthNorm: cleanW,
                      label: activePreset.family === 'MASK_TAPE' ? 'M' : (cleanW * 400).toFixed(1),
                    };
                    const nextList = presets.map((p) => (p.id === activePreset.id ? updatedPreset : p));
                    onSelectStrokeWidth(cleanW);
                    onActivePenPresetChanged?.(updatedPreset);
                    emitConfig({
                      ...localConfig,
                      floatingCapsulePenPresets: nextList,
                      floatingCapsuleStrokeWidthNorm: cleanW,
                    });
                  }}
                  className="w-full accent-amber-500"
                />
              </div>

              <div>
                <div className="text-[11px] font-semibold mb-1">
                  Opacity: {Math.round(activePreset.opacity * 100)}%
                </div>
                <input
                  type="range"
                  min={0.15}
                  max={1}
                  step={0.05}
                  value={activePreset.opacity}
                  onChange={(e) => {
                    const op = Math.min(1, Math.max(0.15, Number(e.target.value) || 1));
                    const updatedPreset: PenPresetItem = { ...activePreset, opacity: op };
                    const nextList = presets.map((p) => (p.id === activePreset.id ? updatedPreset : p));
                    onActivePenPresetChanged?.(updatedPreset);
                    emitConfig({ ...localConfig, floatingCapsulePenPresets: nextList });
                  }}
                  className="w-full accent-amber-500"
                />
              </div>

              {presets.length > 1 && (
                <button
                  type="button"
                  data-testid="pdf-pen-config-delete-btn"
                  onClick={() => {
                    const filtered = presets.filter((p) => p.id !== activePreset.id);
                    const fallback = filtered[0];
                    emitConfig({ ...localConfig, floatingCapsulePenPresets: filtered });
                    applyPresetSelection(fallback);
                    setShowPenConfigSheet(false);
                  }}
                  className="w-full min-h-[38px] rounded-xl border flex items-center justify-center gap-1.5 text-[11px] font-bold"
                  style={{ borderColor: charcoal.danger, color: charcoal.danger }}
                >
                  <Trash2 className="w-3.5 h-3.5" />
                  Delete Preset
                </button>
              )}
            </>
          )}

          {showShapesPopover && (
            <>
              <div className="flex items-center justify-between gap-2">
                <span className="font-bold" style={{ color: charcoal.accentWarmYellow }}>
                  Shapes &amp; Stroke
                </span>
                <button
                  type="button"
                  onClick={() => setShowShapesPopover(false)}
                  aria-label="Close shapes menu"
                  className="p-1.5 rounded-lg hover:bg-white/10"
                >
                  <X className="w-3.5 h-3.5" />
                </button>
              </div>
              <div className="grid grid-cols-2 gap-1.5">
                {(
                  [
                    { id: 'RECT' as const, label: 'Rect', icon: <Square className="w-3.5 h-3.5" /> },
                    { id: 'CIRCLE' as const, label: 'Circle', icon: <Circle className="w-3.5 h-3.5" /> },
                    { id: 'ARROW' as const, label: 'Arrow', icon: <ArrowUpRight className="w-3.5 h-3.5" /> },
                    { id: 'UNDERLINE' as const, label: 'Line', icon: <Minus className="w-3.5 h-3.5" /> },
                  ]
                ).map((sv) => {
                  const selected = shapeVariant === sv.id;
                  return (
                    <button
                      key={sv.id}
                      type="button"
                      onClick={() => onSelectShapeVariant(sv.id)}
                      className="min-h-[38px] px-2.5 rounded-xl border flex items-center gap-1.5 font-bold text-[11px]"
                      style={{
                        backgroundColor: selected ? charcoal.accentMutedContainer : charcoal.surfaceSubtle,
                        borderColor: selected ? charcoal.accentAmber : charcoal.border,
                        color: selected ? charcoal.accentWarmYellow : charcoal.textPrimary,
                      }}
                    >
                      {sv.icon}
                      {sv.label}
                    </button>
                  );
                })}
              </div>
              <div className="flex flex-wrap gap-1.5">
                {PDF_STUDIO_INK_COLOR_PRESETS.map((preset) => {
                  const selected = activeColorHex.toLowerCase() === preset.hex.toLowerCase();
                  return (
                    <button
                      key={preset.hex}
                      type="button"
                      onClick={() => onSelectColorHex(preset.hex)}
                      aria-label={`Shape color ${preset.label}`}
                      className="w-7 h-7 rounded-full border-2 flex items-center justify-center"
                      style={{
                        backgroundColor: preset.hex,
                        borderColor: selected ? charcoal.accentWarmYellow : charcoal.border,
                      }}
                    >
                      {selected && <Check className="w-3.5 h-3.5 text-white drop-shadow" />}
                    </button>
                  );
                })}
              </div>
              <div className="flex gap-1.5">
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
                      className="flex-1 min-h-[34px] rounded-lg border text-[11px] font-bold"
                      style={{
                        backgroundColor: selected ? charcoal.accentAmber : charcoal.surfaceSubtle,
                        borderColor: selected ? charcoal.accentAmber : charcoal.border,
                        color: selected ? charcoal.onAccent : charcoal.textPrimary,
                      }}
                    >
                      {sz.label}
                    </button>
                  );
                })}
              </div>
            </>
          )}

          {showA11yMenu && (
            <>
              <div className="flex items-center justify-between gap-2">
                <span className="font-bold" style={{ color: charcoal.accentWarmYellow }}>
                  Capsule Position
                </span>
                <button
                  type="button"
                  onClick={() => setShowA11yMenu(false)}
                  aria-label="Close position controls"
                  className="p-1.5 rounded-lg hover:bg-white/10"
                >
                  <X className="w-3.5 h-3.5" />
                </button>
              </div>
              <div className="grid grid-cols-3 gap-1.5 max-w-[160px] mx-auto">
                <span />
                <button
                  type="button"
                  data-testid="pdf-capsule-nudge-up"
                  aria-label="Move capsule up"
                  onClick={() => {
                    const ny = Math.max(0, yNorm - 0.06);
                    setYNorm(ny);
                    emitConfig(updateFloatingCapsuleLayoutMemory(localConfig, { xNorm, yNorm: ny, orientation, isLandscape }));
                  }}
                  className="min-h-[40px] rounded-xl border flex items-center justify-center"
                  style={{ borderColor: charcoal.border }}
                >
                  <ArrowUp className="w-4 h-4" />
                </button>
                <span />
                <button
                  type="button"
                  data-testid="pdf-capsule-nudge-left"
                  aria-label="Move capsule left"
                  onClick={() => {
                    const nx = Math.max(0, xNorm - 0.06);
                    setXNorm(nx);
                    emitConfig(updateFloatingCapsuleLayoutMemory(localConfig, { xNorm: nx, yNorm, orientation, isLandscape }));
                  }}
                  className="min-h-[40px] rounded-xl border flex items-center justify-center"
                  style={{ borderColor: charcoal.border }}
                >
                  <ArrowLeft className="w-4 h-4" />
                </button>
                <span />
                <button
                  type="button"
                  data-testid="pdf-capsule-nudge-right"
                  aria-label="Move capsule right"
                  onClick={() => {
                    const nx = Math.min(1, xNorm + 0.06);
                    setXNorm(nx);
                    emitConfig(updateFloatingCapsuleLayoutMemory(localConfig, { xNorm: nx, yNorm, orientation, isLandscape }));
                  }}
                  className="min-h-[40px] rounded-xl border flex items-center justify-center"
                  style={{ borderColor: charcoal.border }}
                >
                  <ArrowRight className="w-4 h-4" />
                </button>
                <span />
                <button
                  type="button"
                  data-testid="pdf-capsule-nudge-down"
                  aria-label="Move capsule down"
                  onClick={() => {
                    const ny = Math.min(1, yNorm + 0.06);
                    setYNorm(ny);
                    emitConfig(updateFloatingCapsuleLayoutMemory(localConfig, { xNorm, yNorm: ny, orientation, isLandscape }));
                  }}
                  className="min-h-[40px] rounded-xl border flex items-center justify-center"
                  style={{ borderColor: charcoal.border }}
                >
                  <ArrowDown className="w-4 h-4" />
                </button>
                <span />
              </div>

              <button
                type="button"
                data-testid="pdf-capsule-a11y-flip-btn"
                onClick={() => {
                  const toggled = orientation === 'VERTICAL' ? 'HORIZONTAL' : 'VERTICAL';
                  emitConfig(
                    updateFloatingCapsuleLayoutMemory(localConfig, {
                      xNorm,
                      yNorm,
                      orientation: toggled,
                      isLandscape,
                    })
                  );
                }}
                className="w-full min-h-[40px] rounded-xl border font-bold text-[11px]"
                style={{ borderColor: charcoal.accentAmber, color: charcoal.accentWarmYellow }}
              >
                {isVertical ? 'Switch to Horizontal' : 'Switch to Vertical'}
              </button>

              <button
                type="button"
                data-testid="pdf-capsule-reset-pos-btn"
                onClick={() => {
                  setXNorm(0.94);
                  setYNorm(0.45);
                  emitConfig(
                    updateFloatingCapsuleLayoutMemory(localConfig, {
                      xNorm: 0.94,
                      yNorm: 0.45,
                      orientation: 'VERTICAL',
                      isLandscape,
                    })
                  );
                  setShowA11yMenu(false);
                }}
                className="w-full min-h-[40px] rounded-xl border font-semibold text-[11px]"
                style={{ borderColor: charcoal.border, color: charcoal.textPrimary }}
              >
                Reset Capsule Position
              </button>
            </>
          )}
        </div>
      )}
    </div>
  );
};

// [DEPRECATED 2026-12-11] Legacy vertical-only left/right edge-locked dock button and inline subPanel retired in Chunk 4C in favor of free 2D XY Vertical<->Horizontal Charcoal capsule + edge-smart popovers.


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
