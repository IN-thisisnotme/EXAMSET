import React, { useEffect, useLayoutEffect, useRef, useState } from 'react';
import {
  ArrowDown,
  ArrowLeft,
  ArrowRight,
  ArrowUp,
  Moon,
  Plus,
  RotateCcw,
  Sun,
  X,
} from 'lucide-react';
import {
  type BottomQuickActionConfig,
  clampFloatingCapsulePx,
  createDefaultBottomQuickActionConfig,
  createDefaultEraserSettingsConfig,
  createDefaultGlowPenSettingsConfig,
  createDefaultShapeSettingsConfig,
  DEFAULT_PEN_PRESETS,
  type EraserSettingsConfig,
  // [DEPRECATED 2026-12-15] Reason: Replaced fixed 42/11/30px capsule metrics with resolveResponsiveFloatingToolbarMetrics so toolbar scales cleanly with display resolution and viewport width. Restore if: fixed pixel metrics are needed.
  // FLOATING_TOOLBAR_CORNER_RADIUS_DP,
  // FLOATING_TOOLBAR_CROSS_AXIS_DP,
  // FLOATING_TOOLBAR_FIXED_CELL_DP,
  type FloatingToolbarSizePreset,
  type GlowPenSettingsConfig,
  mapPenFamilyToHighlightKind,
  mapPenFamilyToStudioTool,
  type PenPresetItem,
  resolveDockableEdgeFlags,
  resolveEdgeSmartPopoverPlacement,
  resolveFloatingCapsuleLayout,
  resolveResponsiveFloatingToolbarMetrics,
  type ShapeKind,
  type ShapeSettingsConfig,
  // [DEPRECATED 2026-12-14] Reason: Removed automatic edge snapping on drag release so the toolbar moves freely around the stage. Restore if: edge snapping returns.
  // snapFloatingCapsuleNearestEdge,
  type StudioTool,
  updateFloatingCapsuleLayoutMemory,
} from '../../types/studyDocs';
import { resolvePdfAnnotationUiTokens } from '../../theme/pdfReaderTheme';
import type { HighlightVariant } from './PdfStudioAnnotationCanvas';
import {
  EraserToolSvg,
  formatPenThicknessBadge,
  GlowPenToolSvg,
  ImageInsertToolSvg,
  LassoToolSvg,
  ModeSwitchSvg,
  PenNibSvg,
  ShapeToolGroupSvg,
  StickerToolSvg,
  StickyNoteToolSvg,
  TextBoxTtSvg,
  XYFlipAxisSvg,
} from './PdfStudioToolIcons';

import { createRetryableLazy, LazySuspenseBoundary } from '../LazyChunkErrorBoundary';

const LazyPdfStudioAnnotationSheets = createRetryableLazy(async () => {
  try {
    const mod = await import('./PdfStudioAnnotationSheets');
    return { default: mod.PdfStudioAnnotationSheetsHost };
  } catch (err) {
    throw err;
  }
});

export type PdfAnnotationSheetKind =
  | 'PEN_SETTINGS'
  | 'ERASER_SETTINGS'
  | 'SHAPE_SETTINGS'
  | 'GLOW_PEN_SETTINGS'
  | 'STICKER_PICKER';

export interface PdfStudioFloatingToolbarV2Props {
  activeTool: StudioTool;
  shapeVariant: ShapeKind;
  highlightVariant: HighlightVariant;
  activeColorHex: string;
  strokeWidthNorm: number;
  isCollapsed: boolean;
  onToggleCollapsed: () => void;
  onSelectTool: (tool: StudioTool) => void;
  onSelectShapeVariant: (shape: ShapeKind) => void;
  onSelectHighlightVariant: (variant: HighlightVariant) => void;
  onSelectColorHex: (hex: string) => void;
  onSelectStrokeWidth: (widthNorm: number) => void;
  quickActionConfig?: BottomQuickActionConfig;
  isLandscape?: boolean;
  onUpdateQuickActionConfig?: (next: BottomQuickActionConfig) => void;
  onActivePenPresetChanged?: (preset: PenPresetItem) => void;
  hasLassoSelection?: boolean;
  onClearPageRequested?: () => void;
  onRequestInsertImage?: () => void;
}

export const PdfStudioFloatingToolbarV2: React.FC<PdfStudioFloatingToolbarV2Props> = ({
  activeTool,
  shapeVariant,
  highlightVariant,
  activeColorHex,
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
}) => {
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

  const isLightTheme = Boolean(localConfig.floatingToolbarLightTheme);
  const uiTokens = resolvePdfAnnotationUiTokens(isLightTheme);
  const mem = resolveFloatingCapsuleLayout(localConfig, isLandscape);
  const [xNorm, setXNorm] = useState(mem.xNorm);
  const [yNorm, setYNorm] = useState(mem.yNorm);
  useEffect(() => {
    setXNorm(mem.xNorm);
    setYNorm(mem.yNorm);
  }, [mem.xNorm, mem.yNorm]);

  const [stageSize, setStageSize] = useState({ width: 900, height: 640 });
  const metrics = resolveResponsiveFloatingToolbarMetrics({
    stageWidthPx: stageSize.width,
    stageHeightPx: stageSize.height,
    sizePreset: localConfig.floatingToolbarSizePreset,
  });
  const [capsuleSize, setCapsuleSize] = useState({ width: metrics.crossAxisPx, height: 400 });
  const [activeSheet, setActiveSheet] = useState<PdfAnnotationSheetKind | null>(null);
  const [editingPresetId, setEditingPresetId] = useState<string | null>(null);
  const [isCreatingNewPen, setIsCreatingNewPen] = useState(false);
  const [showA11yMenu, setShowA11yMenu] = useState(false);
  const [isDragging, setIsDragging] = useState(false);
  const [modeToastText, setModeToastText] = useState<string | null>(null);
  const modeToastTimerRef = useRef<number | null>(null);
  const longPressTimerRef = useRef<number | null>(null);
  const lastDrawingToolRef = useRef<StudioTool>('INK');
  const penGroupRef = useRef<HTMLDivElement | null>(null);
  const eraserButtonRef = useRef<HTMLButtonElement | null>(null);

  const showModeToast = (label: string) => {
    setModeToastText(label);
    if (modeToastTimerRef.current !== null) {
      window.clearTimeout(modeToastTimerRef.current);
    }
    modeToastTimerRef.current = window.setTimeout(() => {
      modeToastTimerRef.current = null;
      setModeToastText(null);
    }, 1400);
  };

  useEffect(() => {
    return () => {
      if (modeToastTimerRef.current !== null) window.clearTimeout(modeToastTimerRef.current);
      if (longPressTimerRef.current !== null) window.clearTimeout(longPressTimerRef.current);
    };
  }, []);

  useEffect(() => {
    if (!localConfig.penGestureMode && activeTool !== 'PAN_ZOOM' && activeTool !== 'ERASER') {
      lastDrawingToolRef.current = activeTool;
    }
  }, [activeTool, localConfig.penGestureMode]);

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
  }, [
    isCollapsed,
    mem.orientation,
    localConfig.floatingCapsulePenPresets?.length,
    localConfig.penGestureMode,
    localConfig.floatingToolbarSizePreset,
    stageSize.width,
    stageSize.height,
  ]);

  const orientation = mem.orientation;
  const isVertical = orientation === 'VERTICAL';
  const presets =
    localConfig.floatingCapsulePenPresets && localConfig.floatingCapsulePenPresets.length > 0
      ? localConfig.floatingCapsulePenPresets
      : DEFAULT_PEN_PRESETS;
  const activePreset =
    presets.find((p) => p.id === localConfig.floatingCapsuleActivePresetId) ?? presets[0];
  const editingPreset = presets.find((p) => p.id === editingPresetId) ?? activePreset;

  const toggleVisibleHeightPx = metrics.cellMainPx + 4;
  const maxBottomVisibleHeightPx = isVertical ? toggleVisibleHeightPx : undefined;

  const clamped = clampFloatingCapsulePx({
    xNorm,
    yNorm,
    stageWidthPx: stageSize.width,
    stageHeightPx: stageSize.height,
    capsuleWidthPx: capsuleSize.width || (isVertical ? metrics.crossAxisPx : 360),
    capsuleHeightPx: capsuleSize.height || (isVertical ? 400 : metrics.crossAxisPx),
    marginPx: 0,
    maxBottomVisibleHeightPx,
  });

  const dragOriginRef = useRef<{
    startX: number;
    startY: number;
    startLeft: number;
    startTop: number;
    moved: boolean;
    longPressed: boolean;
  } | null>(null);

  const handleDragStart = (e: React.PointerEvent<HTMLElement>) => {
    e.stopPropagation();
    try {
      e.currentTarget.setPointerCapture(e.pointerId);
    } catch {
      // Ignore synthetic pointer events
    }
    if (longPressTimerRef.current !== null) {
      window.clearTimeout(longPressTimerRef.current);
    }
    const origin = {
      startX: e.clientX,
      startY: e.clientY,
      startLeft: clamped.leftPx,
      startTop: clamped.topPx,
      moved: false,
      longPressed: false,
    };
    dragOriginRef.current = origin;
    longPressTimerRef.current = window.setTimeout(() => {
      longPressTimerRef.current = null;
      if (dragOriginRef.current === origin && !origin.moved) {
        origin.longPressed = true;
        setShowA11yMenu((v) => !v);
        setActiveSheet(null);
      }
    }, 480);
  };

  const handleDragMove = (e: React.PointerEvent<HTMLElement>) => {
    const origin = dragOriginRef.current;
    if (!origin) return;
    e.stopPropagation();
    const dx = e.clientX - origin.startX;
    const dy = e.clientY - origin.startY;
    if (Math.hypot(dx, dy) > 4) {
      origin.moved = true;
      setIsDragging(true);
      setShowA11yMenu(false);
      if (longPressTimerRef.current !== null) {
        window.clearTimeout(longPressTimerRef.current);
        longPressTimerRef.current = null;
      }
    }
    const capW = capsuleSize.width || metrics.crossAxisPx;
    const capH = capsuleSize.height || 400;
    const verticalClampH = isVertical ? Math.min(capH, toggleVisibleHeightPx) : capH;
    const maxX = Math.max(0, stageSize.width - capW);
    const maxY = Math.max(0, stageSize.height - verticalClampH);
    const nextLeft = Math.min(maxX, Math.max(0, origin.startLeft + dx));
    const nextTop = Math.min(maxY, Math.max(0, origin.startTop + dy));
    setXNorm(maxX > 0 ? nextLeft / maxX : 0);
    setYNorm(maxY > 0 ? nextTop / maxY : 0);
  };

  const handleDragEnd = (e: React.PointerEvent<HTMLElement>) => {
    const origin = dragOriginRef.current;
    if (longPressTimerRef.current !== null) {
      window.clearTimeout(longPressTimerRef.current);
      longPressTimerRef.current = null;
    }
    setIsDragging(false);
    if (!origin) return;
    e.stopPropagation();
    dragOriginRef.current = null;
    if (origin.moved) {
      const capW = capsuleSize.width || metrics.crossAxisPx;
      const capH = capsuleSize.height || 400;
      const verticalClampH = isVertical ? Math.min(capH, toggleVisibleHeightPx) : capH;
      const maxX = Math.max(0, stageSize.width - capW);
      const maxY = Math.max(0, stageSize.height - verticalClampH);
      const curLeft = Math.min(maxX, Math.max(0, xNorm * maxX));
      const curTop = Math.min(maxY, Math.max(0, yNorm * maxY));
      const cleanXNorm = maxX > 0 ? Math.min(1, Math.max(0, curLeft / maxX)) : 0;
      const cleanYNorm = maxY > 0 ? Math.min(1, Math.max(0, curTop / maxY)) : 0;
      // [DEPRECATED 2026-12-14] Reason: Removed snapFloatingCapsuleNearestEdge and automatic VERTICAL<->HORIZONTAL orientation flip on drag release; toolbar now stays freely positioned wherever released. Restore if: edge snapping on release is desired again.
      // const snapped = snapFloatingCapsuleNearestEdge({ ... });
      setXNorm(cleanXNorm);
      setYNorm(cleanYNorm);
      emitConfig(
        updateFloatingCapsuleLayoutMemory(localConfig, {
          xNorm: cleanXNorm,
          yNorm: cleanYNorm,
          orientation,
          isLandscape,
        })
      );
    } else if (!origin.longPressed && e.type === 'pointerup') {
      togglePenGestureMode();
    }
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
      penGestureMode: false,
    });
  };

  const eraserConfig: EraserSettingsConfig =
    localConfig.eraserConfig ?? createDefaultEraserSettingsConfig();
  const glowPenConfig: GlowPenSettingsConfig =
    localConfig.glowPenConfig ?? createDefaultGlowPenSettingsConfig();
  const shapeConfig: ShapeSettingsConfig = {
    ...(localConfig.shapeConfig ?? createDefaultShapeSettingsConfig()),
    shapeKind: shapeVariant,
  };

  const placement = resolveEdgeSmartPopoverPlacement({
    capsuleLeftPx: clamped.leftPx,
    capsuleTopPx: clamped.topPx,
    capsuleWidthPx: capsuleSize.width || metrics.crossAxisPx,
    capsuleHeightPx: capsuleSize.height || 420,
    stageWidthPx: stageSize.width,
    stageHeightPx: stageSize.height,
    orientation,
  });
  const popW = 248;
  const popH = 368;
  const gap = 8;
  const capW = capsuleSize.width || metrics.crossAxisPx;
  const capH = capsuleSize.height || 420;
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

  const isGestureMode = Boolean(localConfig.penGestureMode);
  const isPenMode = !isGestureMode;

  useLayoutEffect(() => {
    const penEl = penGroupRef.current;
    if (penEl) {
      if (!isPenMode && typeof document !== 'undefined') {
        const activeEl = document.activeElement;
        if (activeEl instanceof HTMLElement && penEl.contains(activeEl)) {
          activeEl.blur();
        }
      }
      penEl.inert = !isPenMode;
      penEl.setAttribute('aria-hidden', String(!isPenMode));
    }
    const eraserEl = eraserButtonRef.current;
    if (eraserEl) {
      if (!isPenMode && typeof document !== 'undefined' && document.activeElement === eraserEl) {
        eraserEl.blur();
      }
      eraserEl.inert = !isPenMode;
      eraserEl.setAttribute('aria-hidden', String(!isPenMode));
    }
  }, [isPenMode]);

  const togglePenGestureMode = () => {
    setShowA11yMenu(false);
    if (isGestureMode) {
      if (activeTool !== 'PAN_ZOOM') {
        setActiveSheet(null);
        onSelectTool('PAN_ZOOM');
        emitConfig({
          ...localConfig,
          floatingCapsuleActiveTool: 'PAN_ZOOM',
          penGestureMode: true,
        });
      } else {
        const restore =
          lastDrawingToolRef.current !== 'PAN_ZOOM' && lastDrawingToolRef.current !== 'LASSO'
            ? lastDrawingToolRef.current
            : mapPenFamilyToStudioTool(activePreset.family);
        onSelectTool(restore);
        emitConfig({
          ...localConfig,
          floatingCapsuleActiveTool: restore,
          penGestureMode: false,
        });
        showModeToast('Pen Mode');
      }
    } else {
      if (activeTool !== 'PAN_ZOOM' && activeTool !== 'LASSO') {
        lastDrawingToolRef.current = activeTool;
      }
      setActiveSheet(null);
      onSelectTool('PAN_ZOOM');
      emitConfig({
        ...localConfig,
        floatingCapsuleActiveTool: 'PAN_ZOOM',
        penGestureMode: true,
      });
      showModeToast('Gesture Mode');
    }
  };

  const dockFlags = isDragging
    ? resolveDockableEdgeFlags({
        leftPx: clamped.leftPx,
        topPx: clamped.topPx,
        capsuleWidthPx: capsuleSize.width || metrics.crossAxisPx,
        capsuleHeightPx: capsuleSize.height || 400,
        stageWidthPx: stageSize.width,
        stageHeightPx: stageSize.height,
        edgeThresholdPx: 10,
      })
    : null;

  const iconSizeClass =
    metrics.iconSizePx >= 26
      ? 'w-[26px] h-[26px]'
      : metrics.iconSizePx >= 25
        ? 'w-[25px] h-[25px]'
        : metrics.iconSizePx >= 23
          ? 'w-[23px] h-[23px]'
          : 'w-[20px] h-[20px]';
  const cellStyle: React.CSSProperties = isVertical
    ? { width: `${metrics.crossAxisPx}px`, height: `${metrics.cellMainPx}px` }
    : { width: `${metrics.cellMainPx}px`, height: `${metrics.crossAxisPx}px` };
  const highlightBoxPx = Math.min(metrics.cellMainPx - 4, metrics.iconSizePx + 8);
  const penTrayMax = Math.min(
    metrics.penTrayMaxPx,
    Math.round((isVertical ? stageSize.height : stageSize.width) * 0.86)
  );
  const dividerExtentPx = Math.max(20, Math.round(metrics.crossAxisPx * 0.52));

  return (
    <div ref={stageBoundsRef} className="pointer-events-none absolute inset-0 z-30 overflow-hidden">
      {/* Slide-up settings sheet stays below floating toolbar in z-order */}
      {activeSheet && (
        <LazySuspenseBoundary compact label="tool settings" fallback={null}>
          <LazyPdfStudioAnnotationSheets
            sheetKind={activeSheet}
            uiTokens={uiTokens}
            isLightTheme={isLightTheme}
            editingPreset={editingPreset}
            canDeletePreset={presets.length > 1}
            isNewPenCreation={isCreatingNewPen}
            recentColors={localConfig.recentColors ?? []}
            eraserConfig={eraserConfig}
            shapeConfig={shapeConfig}
            glowPenConfig={glowPenConfig}
            activeStickerRef={localConfig.activeStickerRef}
            onDismiss={() => {
              setActiveSheet(null);
              setIsCreatingNewPen(false);
            }}
            onUpdatePreset={(updatedPreset) => {
              const nextList = presets.map((p) => (p.id === updatedPreset.id ? updatedPreset : p));
              const updatedRecent =
                updatedPreset.colorHex !== editingPreset.colorHex
                  ? [
                      updatedPreset.colorHex,
                      ...(localConfig.recentColors ?? []).filter(
                        (c) => c.toLowerCase() !== updatedPreset.colorHex.toLowerCase()
                      ),
                    ].slice(0, 14)
                  : localConfig.recentColors;
              const mappedTool = mapPenFamilyToStudioTool(updatedPreset.family);
              onSelectTool(mappedTool);
              onSelectHighlightVariant(mapPenFamilyToHighlightKind(updatedPreset.family));
              onSelectColorHex(updatedPreset.colorHex);
              onSelectStrokeWidth(updatedPreset.strokeWidthNorm);
              onActivePenPresetChanged?.(updatedPreset);
              emitConfig({
                ...localConfig,
                floatingCapsulePenPresets: nextList,
                floatingCapsuleActivePresetId: updatedPreset.id,
                floatingCapsuleActiveTool: mappedTool,
                floatingCapsuleColorHex: updatedPreset.colorHex,
                floatingCapsuleStrokeWidthNorm: updatedPreset.strokeWidthNorm,
                recentColors: updatedRecent,
              });
            }}
            onConfirmAddNewPreset={() => {
              setIsCreatingNewPen(false);
              setActiveSheet(null);
            }}
            onDeletePreset={(targetId) => {
              if (presets.length > 1) {
                const filtered = presets.filter((p) => p.id !== targetId);
                const fallback = filtered[0];
                emitConfig({ ...localConfig, floatingCapsulePenPresets: filtered });
                applyPresetSelection(fallback);
              }
              setActiveSheet(null);
              setIsCreatingNewPen(false);
            }}
            onUpdateEraserConfig={(nextEraser) =>
              emitConfig({ ...localConfig, eraserConfig: nextEraser })
            }
            onClearPage={() => {
              onClearPageRequested?.();
              setActiveSheet(null);
            }}
            onUpdateShapeConfig={(nextShape) => {
              onSelectShapeVariant(nextShape.shapeKind);
              onSelectColorHex(nextShape.strokeColorHex);
              onSelectStrokeWidth(nextShape.strokeWidthNorm);
              emitConfig({
                ...localConfig,
                shapeConfig: nextShape,
                floatingCapsuleColorHex: nextShape.strokeColorHex,
                floatingCapsuleStrokeWidthNorm: nextShape.strokeWidthNorm,
              });
            }}
            onUpdateGlowPenConfig={(nextGlow) => {
              const updatedRecent =
                nextGlow.colorHex !== glowPenConfig.colorHex
                  ? [
                      nextGlow.colorHex,
                      ...(localConfig.recentColors ?? []).filter(
                        (c) => c.toLowerCase() !== nextGlow.colorHex.toLowerCase()
                      ),
                    ].slice(0, 14)
                  : localConfig.recentColors;
              onSelectColorHex(nextGlow.colorHex);
              onSelectStrokeWidth(nextGlow.strokeWidthNorm);
              emitConfig({
                ...localConfig,
                glowPenConfig: nextGlow,
                floatingCapsuleColorHex: nextGlow.colorHex,
                floatingCapsuleStrokeWidthNorm: nextGlow.strokeWidthNorm,
                recentColors: updatedRecent,
              });
            }}
            onSelectSticker={(stickerId) => {
              onSelectTool('STICKER');
              emitConfig({
                ...localConfig,
                activeStickerRef: stickerId,
                floatingCapsuleActiveTool: 'STICKER',
              });
              setActiveSheet(null);
            }}
          />
        </LazySuspenseBoundary>
      )}

      {/* [DEPRECATED 2026-12-13] Reason: Extra floating toolbar collapse-to-circle toggle (pdf-floating-toolbar-toggle-btn) & 6-dot drag handle (pdf-floating-toolbar-drag-handle) retired to match Flexcil / Android Chunk 4C-2 single-surface Pen/Gesture + drag handle. Restore if: standalone circle collapse or separate drag grip is needed. */}
        <div
          ref={capsuleRef}
          data-testid="pdf-floating-annotation-toolbar"
          data-orientation={orientation}
          data-size-tier={metrics.tier}
          className={`pointer-events-auto absolute border shadow-2xl flex z-40 transition-[width,height] duration-200 ease-out backdrop-blur-md ${
            isVertical
              ? 'max-h-[86%] flex-col items-center py-[2px] overflow-y-auto overflow-x-hidden gap-0'
              : 'max-w-[90%] flex-row items-center px-[2px] overflow-x-auto overflow-y-hidden gap-0'
          }`}
          style={{
            left: `${clamped.leftPx}px`,
            top: `${clamped.topPx}px`,
            ...(isVertical
              ? { width: `${metrics.crossAxisPx}px` }
              : { height: `${metrics.crossAxisPx}px` }),
            borderRadius: `${metrics.cornerRadiusPx}px`,
            backgroundColor: isLightTheme ? 'rgba(255, 255, 255, 0.94)' : 'rgba(23, 23, 23, 0.94)',
            borderColor: isLightTheme ? 'rgba(15, 23, 42, 0.12)' : 'rgba(255, 255, 255, 0.14)',
            color: uiTokens.textPrimary,
          }}
          onPointerDown={(e) => e.stopPropagation()}
          onClick={(e) => e.stopPropagation()}
        >
          {/* 1) Dual-purpose Pen / Gesture Mode Toggle & 2D Drag Handle */}
          <button
            type="button"
            data-testid="pdf-floating-toolbar-pencil-btn"
            onPointerDown={handleDragStart}
            onPointerMove={handleDragMove}
            onPointerUp={handleDragEnd}
            onPointerCancel={handleDragEnd}
            onContextMenu={(e) => {
              e.preventDefault();
              setShowA11yMenu((v) => !v);
              setActiveSheet(null);
            }}
            onFocus={(e) => e.currentTarget.scrollIntoView({ block: 'nearest', inline: 'nearest' })}
            onKeyDown={(e) => {
              if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                togglePenGestureMode();
              }
            }}
            aria-pressed={isPenMode}
            aria-label={
              isPenMode
                ? 'Pen mode active; tap for gesture mode, drag to move toolbar'
                : activeTool !== 'PAN_ZOOM'
                  ? 'Gesture mode tool active; tap to deselect tool, drag to move toolbar'
                  : 'Gesture mode active; tap for pen mode, drag to move toolbar'
            }
            className="shrink-0 flex items-center justify-center cursor-grab active:cursor-grabbing"
            style={{ ...cellStyle, touchAction: 'none' }}
          >
            <span
              className="rounded-[9px] flex items-center justify-center transition"
              style={{
                width: `${highlightBoxPx}px`,
                height: `${highlightBoxPx}px`,
                backgroundColor: uiTokens.iconHighlightSquare,
                color: isPenMode ? '#FACC15' : uiTokens.amberAccent,
              }}
            >
              <ModeSwitchSvg isPenMode={isPenMode} className={iconSizeClass} />
            </span>
          </button>

          <div
            className={isVertical ? 'my-[2px] shrink-0 border-t border-dotted' : 'mx-[2px] shrink-0 border-l border-dotted'}
            style={{
              ...(isVertical ? { width: `${dividerExtentPx}px` } : { height: `${dividerExtentPx}px` }),
              borderColor: isLightTheme ? 'rgba(15, 23, 42, 0.24)' : 'rgba(255, 255, 255, 0.28)',
            }}
          />

          {/* 3) Saved Pen Tools + Add Pen (smoothly collapses in Gesture mode) */}
          <div
            ref={penGroupRef}
            className={`flex shrink-0 overflow-hidden transition-all duration-200 ease-out ${
              isVertical ? 'flex-col items-center' : 'flex-row items-center'
            } ${
              isPenMode
                ? 'opacity-100 scale-100'
                : isVertical
                  ? 'max-h-0 opacity-0 scale-95 pointer-events-none'
                  : 'max-w-0 opacity-0 scale-95 pointer-events-none'
            }`}
            style={
              isPenMode
                ? isVertical
                  ? { maxHeight: `${penTrayMax}px` }
                  : { maxWidth: `${penTrayMax}px` }
                : undefined
            }
          >
            {presets.map((preset) => {
              const mappedTool = mapPenFamilyToStudioTool(preset.family);
              const isSelected =
                isPenMode &&
                activePreset.id === preset.id &&
                activeTool === mappedTool;

              return (
                <button
                  key={preset.id}
                  type="button"
                  data-testid={`pdf-pen-preset-${preset.id}`}
                  onClick={() => {
                    setShowA11yMenu(false);
                    if (isSelected) {
                      setEditingPresetId(preset.id);
                      setIsCreatingNewPen(false);
                      setActiveSheet((cur) => (cur === 'PEN_SETTINGS' ? null : 'PEN_SETTINGS'));
                    } else {
                      setActiveSheet(null);
                      setIsCreatingNewPen(false);
                      applyPresetSelection(preset);
                    }
                  }}
                  onFocus={(e) => e.currentTarget.scrollIntoView({ block: 'nearest', inline: 'nearest' })}
                  aria-pressed={isSelected}
                  aria-label={`${preset.family} ${formatPenThicknessBadge(preset.family, preset.strokeWidthNorm)}`}
                  className="shrink-0 rounded-[10px] border flex items-center justify-center transition"
                  style={{
                    ...cellStyle,
                    backgroundColor: isSelected ? uiTokens.amberMutedContainer : 'transparent',
                    borderColor: isSelected ? uiTokens.amberAccent : 'transparent',
                  }}
                >
                  <PenNibSvg
                    family={preset.family}
                    colorHex={preset.colorHex}
                    thicknessText={formatPenThicknessBadge(preset.family, preset.strokeWidthNorm)}
                    strokeWidthNorm={preset.strokeWidthNorm}
                    verticalCapsule={isVertical}
                    selected={isSelected}
                    straightLineEnabled={preset.straightLineEnabled}
                    isLightSurface={isLightTheme}
                    surfaceColor={uiTokens.toolbarSurface}
                    badgeFontPx={metrics.badgeFontPx}
                    svgClassName={
                      metrics.tier === 'DESKTOP'
                        ? 'w-[30px] h-[30px] max-w-full max-h-full'
                        : 'w-[28px] h-[28px] max-w-full max-h-full'
                    }
                    className="w-full h-full min-w-[44px] min-h-[44px]"
                  />
                </button>
              );
            })}

            {/* + Add New Pen */}
            <button
              type="button"
              data-testid="pdf-add-pen-preset-btn"
              onClick={() => {
                setShowA11yMenu(false);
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
                  penGestureMode: false,
                });
                setEditingPresetId(newId);
                setIsCreatingNewPen(true);
                setActiveSheet('PEN_SETTINGS');
              }}
              onFocus={(e) => e.currentTarget.scrollIntoView({ block: 'nearest', inline: 'nearest' })}
              aria-label="Add new pen"
              className="shrink-0 rounded-[10px] flex items-center justify-center"
              style={{ ...cellStyle, color: uiTokens.textPrimary }}
            >
              <span
                className="rounded-[9px] flex items-center justify-center transition hover:opacity-85"
                style={{
                  width: `${highlightBoxPx}px`,
                  height: `${highlightBoxPx}px`,
                  backgroundColor: uiTokens.iconHighlightSquare,
                }}
              >
                <Plus className="w-[18px] h-[18px]" />
              </span>
            </button>

            <div
              className={isVertical ? 'my-[2px] shrink-0 border-t border-dotted' : 'mx-[2px] shrink-0 border-l border-dotted'}
              style={{
                ...(isVertical ? { width: `${dividerExtentPx}px` } : { height: `${dividerExtentPx}px` }),
                borderColor: isLightTheme ? 'rgba(15, 23, 42, 0.24)' : 'rgba(255, 255, 255, 0.28)',
              }}
            />
          </div>

          {/* 4) Approved Fixed Auxiliary Tools */}
          {(
            [
              { id: 'ERASER' as StudioTool, label: 'Eraser' },
              { id: 'SHAPE_BOX' as StudioTool, label: 'Shapes' },
              { id: 'LASSO' as StudioTool, label: 'Lasso' },
              { id: 'STICKER' as StudioTool, label: 'Sticker' },
              { id: 'TEXT_NOTE' as StudioTool, label: 'Sticky Note' },
              { id: 'GLOW_PEN' as StudioTool, label: 'Glow Pen' },
              { id: 'TEXT_BOX' as StudioTool, label: 'Text Box' },
              { id: 'IMAGE' as StudioTool, label: 'Insert Image' },
            ] as const
          ).map((tool) => {
            const selected = activeTool === tool.id;
            const hiddenInGestureMode = tool.id === 'ERASER' && !isPenMode;
            return (
              <button
                ref={tool.id === 'ERASER' ? eraserButtonRef : undefined}
                key={tool.id}
                type="button"
                tabIndex={hiddenInGestureMode ? -1 : 0}
                data-testid={`pdf-tool-${tool.id.toLowerCase()}`}
                onClick={() => {
                  setShowA11yMenu(false);
                    if (tool.id === 'ERASER') {
                      if (selected) {
                        setActiveSheet((cur) => (cur === 'ERASER_SETTINGS' ? null : 'ERASER_SETTINGS'));
                      } else {
                        setActiveSheet(null);
                        onSelectTool('ERASER');
                        emitConfig({
                          ...localConfig,
                          floatingCapsuleActiveTool: 'ERASER',
                          penGestureMode: false,
                        });
                      }
                    } else if (tool.id === 'SHAPE_BOX') {
                      if (selected) {
                        setActiveSheet((cur) => (cur === 'SHAPE_SETTINGS' ? null : 'SHAPE_SETTINGS'));
                      } else {
                        onSelectTool('SHAPE_BOX');
                        // Entering Shapes always starts in Auto (not Rectangle).
                        onSelectShapeVariant('AUTO');
                        emitConfig({
                          ...localConfig,
                          floatingCapsuleActiveTool: 'SHAPE_BOX',
                          penGestureMode: isGestureMode,
                          ...(localConfig.shapeConfig
                            ? { shapeConfig: { ...localConfig.shapeConfig, shapeKind: 'AUTO' as const } }
                            : {}),
                        });
                        setActiveSheet('SHAPE_SETTINGS');
                      }
                    } else if (tool.id === 'GLOW_PEN') {
                      if (selected) {
                        setActiveSheet((cur) =>
                          cur === 'GLOW_PEN_SETTINGS' ? null : 'GLOW_PEN_SETTINGS'
                        );
                      } else {
                        setActiveSheet(null);
                        onSelectTool('GLOW_PEN');
                        onSelectColorHex(glowPenConfig.colorHex);
                        onSelectStrokeWidth(glowPenConfig.strokeWidthNorm);
                        emitConfig({
                          ...localConfig,
                          floatingCapsuleActiveTool: 'GLOW_PEN',
                          penGestureMode: isGestureMode,
                          floatingCapsuleColorHex: glowPenConfig.colorHex,
                          floatingCapsuleStrokeWidthNorm: glowPenConfig.strokeWidthNorm,
                        });
                      }
                    } else if (tool.id === 'IMAGE') {
                      setActiveSheet(null);
                      onSelectTool('IMAGE');
                      emitConfig({
                        ...localConfig,
                        floatingCapsuleActiveTool: 'IMAGE',
                        penGestureMode: isGestureMode,
                      });
                      onRequestInsertImage?.();
                    } else if (tool.id === 'STICKER') {
                      onSelectTool('STICKER');
                      emitConfig({
                        ...localConfig,
                        floatingCapsuleActiveTool: 'STICKER',
                        penGestureMode: isGestureMode,
                      });
                      setActiveSheet((cur) =>
                        selected && cur === 'STICKER_PICKER' ? null : 'STICKER_PICKER'
                      );
                    } else {
                      setActiveSheet(null);
                      onSelectTool(tool.id);
                      emitConfig({
                        ...localConfig,
                        floatingCapsuleActiveTool: tool.id,
                        penGestureMode: isGestureMode,
                      });
                    }
                  }}
                  onFocus={(e) => e.currentTarget.scrollIntoView({ block: 'nearest', inline: 'nearest' })}
                  aria-pressed={selected}
                  aria-label={tool.label}
                  className={`shrink-0 rounded-[10px] border flex items-center justify-center overflow-hidden transition-all duration-200 ease-out ${
                    hiddenInGestureMode ? 'opacity-0 pointer-events-none border-transparent' : ''
                  }`}
                  style={{
                    ...(hiddenInGestureMode
                      ? isVertical
                        ? { width: `${metrics.crossAxisPx}px`, height: 0 }
                        : { width: 0, height: `${metrics.crossAxisPx}px` }
                      : cellStyle),
                    backgroundColor: selected ? uiTokens.amberMutedContainer : 'transparent',
                    borderColor: selected ? uiTokens.amberAccent : 'transparent',
                    color: selected ? uiTokens.amberAccent : uiTokens.textPrimary,
                  }}
                >
                  {tool.id === 'ERASER' && <EraserToolSvg className={iconSizeClass} />}
                  {tool.id === 'SHAPE_BOX' && <ShapeToolGroupSvg className={iconSizeClass} />}
                  {tool.id === 'LASSO' && <LassoToolSvg showBadgeDot={hasLassoSelection} className={iconSizeClass} />}
                  {tool.id === 'STICKER' && <StickerToolSvg className={iconSizeClass} />}
                  {tool.id === 'TEXT_NOTE' && <StickyNoteToolSvg className={iconSizeClass} />}
                  {tool.id === 'GLOW_PEN' && <GlowPenToolSvg className={iconSizeClass} />}
                  {tool.id === 'TEXT_BOX' && <TextBoxTtSvg className={iconSizeClass} />}
                  {tool.id === 'IMAGE' && (
                    <span
                      className="rounded-[9px] flex items-center justify-center"
                      style={{
                        width: `${highlightBoxPx}px`,
                        height: `${highlightBoxPx}px`,
                        backgroundColor: selected ? 'transparent' : uiTokens.iconHighlightSquare,
                      }}
                    >
                      <ImageInsertToolSvg className={iconSizeClass} />
                    </span>
                  )}
                </button>
              );
            })}

            <div
              className={isVertical ? 'my-[2px] shrink-0 border-t border-dotted' : 'mx-[2px] shrink-0 border-l border-dotted'}
              style={{
                ...(isVertical ? { width: `${dividerExtentPx}px` } : { height: `${dividerExtentPx}px` }),
                borderColor: isLightTheme ? 'rgba(15, 23, 42, 0.24)' : 'rgba(255, 255, 255, 0.28)',
              }}
            />

            {/* 5) X-Y Orientation Switch */}
            <button
              type="button"
              data-testid="pdf-floating-toolbar-orientation-btn"
              onClick={() => {
                setShowA11yMenu(false);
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
              onFocus={(e) => e.currentTarget.scrollIntoView({ block: 'nearest', inline: 'nearest' })}
              aria-label={isVertical ? 'Switch floating toolbar to horizontal' : 'Switch floating toolbar to vertical'}
              className="shrink-0 rounded-full flex items-center justify-center hover:bg-white/10"
              style={{ ...cellStyle, color: uiTokens.textPrimary }}
            >
              <XYFlipAxisSvg className={iconSizeClass} />
            </button>
          </div>

      {/* Outward yellow triangular drag flags */}
      {isDragging && dockFlags && (
        <svg
          data-testid="pdf-floating-toolbar-drag-flags"
          className="pointer-events-none absolute inset-0 w-full h-full z-50 overflow-visible"
        >
          {(() => {
            const capW = capsuleSize.width || metrics.crossAxisPx;
            const capH = capsuleSize.height || 400;
            const triHalf = 5.5;
            const triH = 6;
            const gapPx = 4;
            const toggleW = isVertical ? capW : metrics.cellMainPx;
            const toggleH = isVertical ? metrics.cellMainPx : capH;
            const txCenter = clamped.leftPx + toggleW * 0.5;
            const tyCenter = clamped.topPx + toggleH * 0.5;
            const safeTxCenter = Math.min(Math.max(triHalf + 2, stageSize.width - triHalf - 2), Math.max(triHalf + 2, txCenter));
            const safeTyCenter = Math.min(Math.max(triHalf + 2, stageSize.height - triHalf - 2), Math.max(triHalf + 2, tyCenter));
            return (
              <>
                {dockFlags.top && (
                  <polygon
                    fill="#FACC15"
                    points={`${safeTxCenter},${Math.max(2, clamped.topPx - gapPx - triH)} ${safeTxCenter - triHalf},${Math.max(2 + triH, clamped.topPx - gapPx)} ${safeTxCenter + triHalf},${Math.max(2 + triH, clamped.topPx - gapPx)}`}
                  />
                )}
                {dockFlags.bottom && (
                  <polygon
                    fill="#FACC15"
                    points={`${isVertical ? clamped.leftPx + capW * 0.5 : safeTxCenter},${Math.min(stageSize.height - 2, clamped.topPx + capH + gapPx + triH)} ${(isVertical ? clamped.leftPx + capW * 0.5 : safeTxCenter) - triHalf},${Math.min(stageSize.height - 2 - triH, clamped.topPx + capH + gapPx)} ${(isVertical ? clamped.leftPx + capW * 0.5 : safeTxCenter) + triHalf},${Math.min(stageSize.height - 2 - triH, clamped.topPx + capH + gapPx)}`}
                  />
                )}
                {dockFlags.left && (
                  <polygon
                    fill="#FACC15"
                    points={`${Math.max(2, clamped.leftPx - gapPx - triH)},${safeTyCenter} ${Math.max(2 + triH, clamped.leftPx - gapPx)},${safeTyCenter - triHalf} ${Math.max(2 + triH, clamped.leftPx - gapPx)},${safeTyCenter + triHalf}`}
                  />
                )}
                {dockFlags.right && (
                  <polygon
                    fill="#FACC15"
                    points={`${Math.min(stageSize.width - 2, clamped.leftPx + capW + gapPx + triH)},${!isVertical ? clamped.topPx + capH * 0.5 : safeTyCenter} ${Math.min(stageSize.width - 2 - triH, clamped.leftPx + capW + gapPx)},${(!isVertical ? clamped.topPx + capH * 0.5 : safeTyCenter) - triHalf} ${Math.min(stageSize.width - 2 - triH, clamped.leftPx + capW + gapPx)},${(!isVertical ? clamped.topPx + capH * 0.5 : safeTyCenter) + triHalf}`}
                  />
                )}
              </>
            );
          })()}
        </svg>
      )}

      {/* Flexcil Mode Toast Pill ("Pen Mode" / "Gesture Mode") */}
      {modeToastText && (
        <div
          data-testid="pdf-mode-toast-pill"
          className="pointer-events-none absolute left-1/2 -translate-x-1/2 bottom-5 z-50 rounded-full px-5 py-2 text-[13px] font-medium text-white shadow-sm"
          style={{ backgroundColor: 'rgba(0, 0, 0, 0.45)' }}
        >
          {modeToastText}
        </div>
      )}

      {/* Accessibility Position & Theme Popover */}
      {showA11yMenu && (
        <div
          data-testid="pdf-floating-capsule-a11y-menu"
          className="pointer-events-auto absolute z-50 w-[248px] rounded-2xl border p-3 shadow-2xl space-y-2.5 text-xs"
          style={{
            left: `${popX}px`,
            top: `${popY}px`,
            backgroundColor: uiTokens.sheetSurface,
            borderColor: uiTokens.border,
            color: uiTokens.textPrimary,
          }}
          onPointerDown={(e) => e.stopPropagation()}
          onClick={(e) => e.stopPropagation()}
        >
          <div className="flex items-center justify-between">
            <span className="font-bold" style={{ color: uiTokens.amberAccent }}>
              Toolbar Position &amp; Theme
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
          <div className="flex flex-col items-center gap-1">
            <button
              type="button"
              data-testid="pdf-capsule-nudge-up"
              onClick={() => {
                const nextCfg = updateFloatingCapsuleLayoutMemory(localConfig, {
                  xNorm,
                  yNorm: Math.max(0, yNorm - 0.06),
                  orientation,
                  isLandscape,
                });
                setYNorm(nextCfg.floatingToolbarYNorm ?? yNorm);
                emitConfig(nextCfg);
              }}
              aria-label="Move toolbar up"
              className="min-w-[44px] min-h-[44px] rounded-xl border flex items-center justify-center"
              style={{ borderColor: uiTokens.border }}
            >
              <ArrowUp className="w-4 h-4" />
            </button>
            <div className="flex gap-2 w-full">
              <button
                type="button"
                data-testid="pdf-capsule-nudge-left"
                onClick={() => {
                  const nextCfg = updateFloatingCapsuleLayoutMemory(localConfig, {
                    xNorm: Math.max(0, xNorm - 0.06),
                    yNorm,
                    orientation,
                    isLandscape,
                  });
                  setXNorm(nextCfg.floatingToolbarXNorm ?? xNorm);
                  emitConfig(nextCfg);
                }}
                aria-label="Move toolbar left"
                className="flex-1 min-h-[44px] rounded-xl border flex items-center justify-center"
                style={{ borderColor: uiTokens.border }}
              >
                <ArrowLeft className="w-4 h-4" />
              </button>
              <button
                type="button"
                data-testid="pdf-capsule-nudge-right"
                onClick={() => {
                  const nextCfg = updateFloatingCapsuleLayoutMemory(localConfig, {
                    xNorm: Math.min(1, xNorm + 0.06),
                    yNorm,
                    orientation,
                    isLandscape,
                  });
                  setXNorm(nextCfg.floatingToolbarXNorm ?? xNorm);
                  emitConfig(nextCfg);
                }}
                aria-label="Move toolbar right"
                className="flex-1 min-h-[44px] rounded-xl border flex items-center justify-center"
                style={{ borderColor: uiTokens.border }}
              >
                <ArrowRight className="w-4 h-4" />
              </button>
            </div>
            <button
              type="button"
              data-testid="pdf-capsule-nudge-down"
              onClick={() => {
                const nextCfg = updateFloatingCapsuleLayoutMemory(localConfig, {
                  xNorm,
                  yNorm: Math.min(1, yNorm + 0.06),
                  orientation,
                  isLandscape,
                });
                setYNorm(nextCfg.floatingToolbarYNorm ?? yNorm);
                emitConfig(nextCfg);
              }}
              aria-label="Move toolbar down"
              className="min-w-[44px] min-h-[44px] rounded-xl border flex items-center justify-center"
              style={{ borderColor: uiTokens.border }}
            >
              <ArrowDown className="w-4 h-4" />
            </button>
          </div>
          <div className="space-y-1">
            <div className="text-[11px] font-semibold opacity-80">Toolbar Size</div>
            <div
              className="grid grid-cols-3 gap-1 p-0.5 rounded-xl border"
              style={{ borderColor: uiTokens.border, backgroundColor: uiTokens.tileSurface }}
            >
              {(
                [
                  { preset: 'COMPACT' as FloatingToolbarSizePreset, label: 'Compact' },
                  { preset: 'AUTO' as FloatingToolbarSizePreset, label: 'Auto' },
                  { preset: 'LARGE' as FloatingToolbarSizePreset, label: 'Large' },
                ] as const
              ).map((opt) => {
                const currentSizePreset = localConfig.floatingToolbarSizePreset ?? 'AUTO';
                const active = currentSizePreset === opt.preset;
                return (
                  <button
                    key={opt.preset}
                    type="button"
                    data-testid={`pdf-capsule-size-${opt.preset.toLowerCase()}`}
                    onClick={() =>
                      emitConfig({ ...localConfig, floatingToolbarSizePreset: opt.preset })
                    }
                    className="min-h-[34px] rounded-lg text-[11px] font-bold transition"
                    style={{
                      backgroundColor: active ? uiTokens.amberMutedContainer : 'transparent',
                      color: active ? uiTokens.amberAccent : uiTokens.textPrimary,
                    }}
                  >
                    {opt.label}
                  </button>
                );
              })}
            </div>
          </div>
          <button
            type="button"
            data-testid="pdf-capsule-theme-toggle-btn"
            onClick={() =>
              emitConfig({ ...localConfig, floatingToolbarLightTheme: !isLightTheme })
            }
            className="w-full min-h-[44px] rounded-xl border flex items-center justify-center gap-1.5 font-bold"
            style={{ borderColor: uiTokens.border }}
          >
            {isLightTheme ? <Moon className="w-4 h-4" style={{ color: uiTokens.amberAccent }} /> : <Sun className="w-4 h-4" style={{ color: uiTokens.amberAccent }} />}
            {isLightTheme ? 'Use Dark Toolbar' : 'Use Light Toolbar'}
          </button>
          <button
            type="button"
            data-testid="pdf-capsule-a11y-flip-btn"
            onClick={() =>
              emitConfig(
                updateFloatingCapsuleLayoutMemory(localConfig, {
                  xNorm,
                  yNorm,
                  orientation: orientation === 'VERTICAL' ? 'HORIZONTAL' : 'VERTICAL',
                  isLandscape,
                })
              )
            }
            className="w-full min-h-[44px] rounded-xl border flex items-center justify-center gap-1.5 font-bold"
            style={{ borderColor: uiTokens.amberAccent, color: uiTokens.amberAccent }}
          >
            <RotateCcw className="w-3.5 h-3.5" />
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
            className="w-full min-h-[44px] rounded-xl border flex items-center justify-center gap-1.5 font-semibold"
            style={{ borderColor: uiTokens.border }}
          >
            Reset Capsule Position
          </button>
        </div>
      )}
    </div>
  );
};
