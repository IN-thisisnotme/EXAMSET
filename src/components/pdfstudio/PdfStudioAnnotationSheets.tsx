import React, { useState } from 'react';
import { FileText, Minus, Plus } from 'lucide-react';
import type { PdfAnnotationUiTokens } from '../../theme/pdfReaderTheme';
import {
  type AnnotationLineStyle,
  createDefaultGlowPenSettingsConfig,
  DEFAULT_SHAPE_COLOR_PRESETS,
  type EraserSettingsConfig,
  GLOW_PEN_DURATION_MS,
  type GlowPenDurationPreset,
  type GlowPenSettingsConfig,
  type HighlightSnapMode,
  type PenFamily,
  type PenPresetItem,
  type ShapeKind,
  type ShapeSettingsConfig,
  type TextMarkupKind,
} from '../../types/studyDocs';
import type { PdfAnnotationSheetKind } from './PdfStudioFloatingToolbar';
import {
  LiddedTrashSvg,
  LineTypePenSvg,
  LineTypeWaveSvg,
  PenNibSvg,
  ShapeKindSvg,
  StraightLineRulerSvg,
} from './PdfStudioToolIcons';
import { PdfBasicAndRecentColorSection, PdfShapeColorRow } from './PdfStudioColorPalette';

const PEN_FAMILIES: Array<{ family: PenFamily; label: string }> = [
  { family: 'BALLPOINT', label: 'Ballpoint Pen' },
  { family: 'FOUNTAIN', label: 'Fountain Pen' },
  { family: 'HIGHLIGHTER_STRAIGHT', label: 'Slant Highlighter' },
  { family: 'HIGHLIGHTER_ROUND', label: 'Round Highlighter' },
  { family: 'MASK_TAPE', label: 'Mask Tape' },
];

const SHAPE_PANEL_GRID: ShapeKind[] = [
  'AUTO',
  'CIRCLE',
  'TRIANGLE',
  'RECT',
  'PENTAGON',
  'STRAIGHT_LINE',
  'UNDERLINE',
  'ARROW',
  'CURVE_LINE',
];

const IOS_SWITCH_GREEN = '#34C759';

import {
  PDF_STICKER_CATALOG,
  type PdfStickerCatalogOption,
} from './pdfStickerCatalog';

// [DEPRECATED 2026-12-14] Reason: Moved PDF_STICKER_CATALOG to pdfStickerCatalog.ts so PdfStudioCanvasObjects does not statically pull in lazy PdfStudioAnnotationSheets. Restore if: sticker catalog is merged back.
export { PDF_STICKER_CATALOG, type PdfStickerCatalogOption };

function getPenPxRange(family: PenFamily): [number, number] {
  return family === 'BALLPOINT' || family === 'FOUNTAIN' ? [0.1, 10] : [1, 40];
}

function normToPenPx(family: PenFamily, norm: number): number {
  if (family === 'BALLPOINT' || family === 'FOUNTAIN') return Math.min(10, Math.max(0.1, norm * 400));
  if (family === 'MASK_TAPE') return Math.min(40, Math.max(1, norm * 1200));
  return Math.min(40, Math.max(1, norm * 1000));
}

function penPxToNorm(family: PenFamily, px: number): number {
  if (family === 'BALLPOINT' || family === 'FOUNTAIN') return Math.min(0.025, Math.max(0.00025, px / 400));
  if (family === 'MASK_TAPE') return Math.min(0.033, Math.max(0.00083, px / 1200));
  return Math.min(0.04, Math.max(0.001, px / 1000));
}

/** Native iOS sheet header: 36x5 grabber, centered semibold title, trailing "Done". */
const IosSheetHeader: React.FC<{
  title: string;
  uiTokens: PdfAnnotationUiTokens;
  onDone: () => void;
}> = ({ title, uiTokens, onDone }) => (
  <div className="w-full flex flex-col items-center shrink-0">
    <div
      className="mt-2 w-9 h-[5px] rounded-full"
      style={{
        backgroundColor: uiTokens.isDark ? 'rgba(255,255,255,0.28)' : 'rgba(15,23,42,0.22)',
      }}
    />
    <div className="relative w-full flex items-center justify-center px-4 py-2">
      <span className="text-[16px] font-semibold tracking-tight" style={{ color: uiTokens.textPrimary }}>
        {title}
      </span>
      <button
        type="button"
        data-testid="pdf-sheet-done-btn"
        onClick={onDone}
        aria-label="Done"
        className="absolute right-3 px-2.5 py-1.5 min-h-[44px] rounded-lg text-[16px] font-semibold flex items-center justify-center transition hover:opacity-80"
        style={{ color: uiTokens.amberAccent }}
      >
        Done
      </button>
    </div>
  </div>
);

/** Native iOS inset grouped card: 14px radius secondary-grouped surface. */
const IosGroupCard: React.FC<{
  uiTokens: PdfAnnotationUiTokens;
  children: React.ReactNode;
}> = ({ uiTokens, children }) => (
  <div
    className="w-full rounded-[14px] px-3.5 py-3 space-y-3"
    style={{
      backgroundColor: uiTokens.tileSurface,
      border: uiTokens.isDark
        ? '0.5px solid rgba(255,255,255,0.06)'
        : '0.5px solid rgba(15,23,42,0.06)',
    }}
  >
    {children}
  </div>
);

const IosHairline: React.FC<{ uiTokens: PdfAnnotationUiTokens }> = ({ uiTokens }) => (
  <div className="w-full h-[0.6px]" style={{ backgroundColor: uiTokens.divider }} />
);

const IosSwitch: React.FC<{
  checked: boolean;
  onToggle: () => void;
  testId: string;
  label: string;
  uiTokens: PdfAnnotationUiTokens;
}> = ({ checked, onToggle, testId, label, uiTokens }) => (
  <button
    type="button"
    role="switch"
    aria-label={label}
    aria-checked={checked}
    data-testid={testId}
    onClick={onToggle}
    className="w-[46px] h-[28px] rounded-full p-[2px] transition-colors duration-200 flex items-center shrink-0"
    style={{
      backgroundColor: checked ? IOS_SWITCH_GREEN : uiTokens.trackInactive,
      justifyContent: checked ? 'flex-end' : 'flex-start',
    }}
  >
    <span className="w-6 h-6 rounded-full bg-white shadow-sm" />
  </button>
);

export interface PdfStudioAnnotationSheetsHostProps {
  sheetKind: PdfAnnotationSheetKind;
  uiTokens: PdfAnnotationUiTokens;
  isLightTheme: boolean;
  editingPreset: PenPresetItem;
  canDeletePreset: boolean;
  isNewPenCreation: boolean;
  recentColors: string[];
  eraserConfig: EraserSettingsConfig;
  shapeConfig: ShapeSettingsConfig;
  glowPenConfig?: GlowPenSettingsConfig;
  activeStickerRef?: string;
  onDismiss: () => void;
  onUpdatePreset: (next: PenPresetItem) => void;
  onConfirmAddNewPreset: () => void;
  onDeletePreset: (id: string) => void;
  onUpdateEraserConfig: (next: EraserSettingsConfig) => void;
  onClearPage: () => void;
  onUpdateShapeConfig: (next: ShapeSettingsConfig) => void;
  onUpdateGlowPenConfig?: (next: GlowPenSettingsConfig) => void;
  onSelectSticker: (stickerId: string) => void;
}

export const PdfStudioAnnotationSheetsHost: React.FC<PdfStudioAnnotationSheetsHostProps> = ({
  sheetKind,
  uiTokens,
  isLightTheme,
  editingPreset,
  canDeletePreset,
  isNewPenCreation,
  recentColors,
  eraserConfig,
  shapeConfig,
  glowPenConfig = createDefaultGlowPenSettingsConfig(),
  activeStickerRef = 'STAR',
  onDismiss,
  onUpdatePreset,
  onConfirmAddNewPreset,
  onDeletePreset,
  onUpdateEraserConfig,
  onClearPage,
  onUpdateShapeConfig,
  onUpdateGlowPenConfig,
  onSelectSticker,
}) => {
  const [showClearConfirm, setShowClearConfirm] = useState(false);

  const sheetTestId =
    sheetKind === 'PEN_SETTINGS'
      ? 'pdf-pen-config-sheet'
      : sheetKind === 'ERASER_SETTINGS'
        ? 'pdf-eraser-settings-sheet'
        : sheetKind === 'SHAPE_SETTINGS'
          ? 'pdf-shape-settings-sheet'
          : sheetKind === 'GLOW_PEN_SETTINGS'
            ? 'pdf-glow-pen-settings-sheet'
            : 'pdf-sticker-picker-sheet';

  const sheetTitle =
    sheetKind === 'PEN_SETTINGS'
      ? PEN_FAMILIES.find((f) => f.family === editingPreset.family)?.label ?? 'Pen'
      : sheetKind === 'ERASER_SETTINGS'
        ? 'Eraser'
        : sheetKind === 'SHAPE_SETTINGS'
          ? 'Shapes'
          : sheetKind === 'GLOW_PEN_SETTINGS'
            ? 'Laser Pointer'
            : 'Stickers';

  return (
    <>
      <div
        className="pointer-events-auto absolute inset-0 z-30 flex items-end justify-center bg-black/30 backdrop-blur-[2px]"
        onClick={onDismiss}
        onPointerDown={(e) => e.stopPropagation()}
      >
        <div
          data-testid={sheetTestId}
          onClick={(e) => e.stopPropagation()}
          className="w-full max-w-[560px] max-h-[68%] rounded-t-[28px] border shadow-2xl flex flex-col overflow-hidden"
          style={{
            backgroundColor: uiTokens.sheetSurface,
            borderColor: uiTokens.border,
            color: uiTokens.textPrimary,
          }}
        >
          <IosSheetHeader title={sheetTitle} uiTokens={uiTokens} onDone={onDismiss} />

          <div className="flex-1 overflow-y-auto px-4 py-2.5 space-y-3">
            {sheetKind === 'PEN_SETTINGS' && (
              <PenSettingsBody
                preset={editingPreset}
                recentColors={recentColors}
                uiTokens={uiTokens}
                isLightTheme={isLightTheme}
                onUpdate={onUpdatePreset}
              />
            )}
            {sheetKind === 'ERASER_SETTINGS' && (
              <EraserSettingsBody
                config={eraserConfig}
                uiTokens={uiTokens}
                onUpdate={onUpdateEraserConfig}
                onRequestClearPage={() => setShowClearConfirm(true)}
              />
            )}
            {sheetKind === 'SHAPE_SETTINGS' && (
              <ShapeSettingsBody
                config={shapeConfig}
                uiTokens={uiTokens}
                onUpdate={onUpdateShapeConfig}
              />
            )}
            {sheetKind === 'GLOW_PEN_SETTINGS' && (
              <GlowPenSettingsBody
                config={glowPenConfig}
                recentColors={recentColors}
                uiTokens={uiTokens}
                onUpdate={(next) => onUpdateGlowPenConfig?.(next)}
              />
            )}
            {sheetKind === 'STICKER_PICKER' && (
              <StickerPickerBody
                activeStickerRef={activeStickerRef}
                uiTokens={uiTokens}
                onSelectSticker={onSelectSticker}
              />
            )}
          </div>

          <div className="px-4 pb-2.5 pt-1 space-y-2 shrink-0">
            {sheetKind === 'PEN_SETTINGS' && (
              <div className="flex items-center gap-2">
                {isNewPenCreation && (
                  <button
                    type="button"
                    data-testid="pdf-pen-config-confirm-add-btn"
                    onClick={onConfirmAddNewPreset}
                    className="flex-1 min-h-[46px] rounded-[12px] font-semibold text-[14px] flex items-center justify-center gap-1.5 transition hover:opacity-90"
                    style={{
                      backgroundColor: uiTokens.isDark ? 'rgba(255,194,68,0.16)' : 'rgba(245,158,11,0.14)',
                      color: uiTokens.amberAccent,
                    }}
                  >
                    <Plus className="w-4 h-4" />
                    Add
                  </button>
                )}
                {canDeletePreset && (
                  <button
                    type="button"
                    data-testid="pdf-pen-config-delete-btn"
                    onClick={() => onDeletePreset(editingPreset.id)}
                    className={`${isNewPenCreation ? 'px-4' : 'w-full'} min-h-[46px] rounded-[12px] font-semibold text-[14px] flex items-center justify-center gap-1.5 transition hover:opacity-90`}
                    style={{
                      backgroundColor: uiTokens.isDark ? 'rgba(255,69,58,0.14)' : 'rgba(255,59,48,0.12)',
                      color: uiTokens.danger,
                    }}
                  >
                    <LiddedTrashSvg className="w-4 h-4" />
                    {isNewPenCreation ? 'Delete' : 'Delete Pen'}
                  </button>
                )}
              </div>
            )}
            <div className="border-t pt-1" style={{ borderColor: uiTokens.divider }}>
              <button
                type="button"
                data-testid="pdf-sheet-close-btn"
                onClick={() => {
                  setShowClearConfirm(false);
                  onDismiss();
                }}
                className="w-full min-h-[46px] rounded-[12px] font-semibold text-[15px] flex items-center justify-center transition hover:opacity-80"
                style={{ color: uiTokens.amberAccent }}
              >
                Close
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* Native iOS Bottom Action Sheet for Clear Page confirmation */}
      {showClearConfirm && (
        <div
          className="pointer-events-auto fixed inset-0 z-50 flex items-end justify-center bg-black/45 p-3 pb-4"
          onClick={() => setShowClearConfirm(false)}
          onPointerDown={(e) => e.stopPropagation()}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-[500px] space-y-2"
          >
            <div
              className="w-full rounded-[14px] border overflow-hidden shadow-2xl"
              style={{
                backgroundColor: uiTokens.sheetSurface,
                borderColor: uiTokens.border,
                color: uiTokens.textPrimary,
              }}
            >
              <div className="px-4 py-3 text-center space-y-1">
                <div className="text-[13px] font-semibold">Clear this document page?</div>
                <p className="text-[12px] leading-snug" style={{ color: uiTokens.textSecondary }}>
                  All ink strokes, highlights, shapes, stickers, and notes on the active page will be cleared (you can still undo).
                </p>
              </div>
              <IosHairline uiTokens={uiTokens} />
              <button
                type="button"
                data-testid="pdf-eraser-clear-page-confirm-btn"
                onClick={() => {
                  setShowClearConfirm(false);
                  onClearPage();
                }}
                className="w-full min-h-[52px] text-[17px] font-normal flex items-center justify-center transition hover:opacity-80"
                style={{ color: uiTokens.danger }}
              >
                Clear Page
              </button>
            </div>

            <button
              type="button"
              onClick={() => setShowClearConfirm(false)}
              className="w-full min-h-[52px] rounded-[14px] border text-[17px] font-semibold shadow-2xl flex items-center justify-center transition hover:opacity-90"
              style={{
                backgroundColor: uiTokens.sheetSurface,
                borderColor: uiTokens.border,
                color: uiTokens.amberAccent,
              }}
            >
              Cancel
            </button>
          </div>
        </div>
      )}
    </>
  );
};

const PenSettingsBody: React.FC<{
  preset: PenPresetItem;
  recentColors: string[];
  uiTokens: PdfAnnotationUiTokens;
  isLightTheme: boolean;
  onUpdate: (next: PenPresetItem) => void;
}> = ({ preset, recentColors, uiTokens, isLightTheme, onUpdate }) => {
  const [minPx, maxPx] = getPenPxRange(preset.family);
  const currentPx = Math.min(maxPx, Math.max(minPx, Math.round(normToPenPx(preset.family, preset.strokeWidthNorm) * 10) / 10));

  return (
    <div className="space-y-3">
      {/* Compact centered iOS segmented pen-family pill */}
      <div className="w-full flex justify-center">
        <div
          className="inline-flex items-center gap-0.5 p-[3px] rounded-[12px] border"
          style={{
            backgroundColor: uiTokens.tileSurface,
            borderColor: uiTokens.border,
          }}
        >
          {PEN_FAMILIES.map(({ family, label }) => {
            const sel = preset.family === family;
            return (
              <button
                key={family}
                type="button"
                data-testid={`pdf-pen-family-${family.toLowerCase()}`}
                onClick={() => {
                  const clampedNorm =
                    family === 'BALLPOINT' || family === 'FOUNTAIN'
                      ? Math.min(0.025, Math.max(0.0005, preset.strokeWidthNorm))
                      : Math.min(0.04, Math.max(0.003, preset.strokeWidthNorm));
                  onUpdate({ ...preset, family, strokeWidthNorm: clampedNorm });
                }}
                aria-label={label}
                aria-pressed={sel}
                className="w-[36px] h-[32px] rounded-[9px] flex items-center justify-center transition"
                style={{
                  backgroundColor: sel
                    ? uiTokens.isDark
                      ? uiTokens.sheetSurface
                      : '#E2E8F0'
                    : 'transparent',
                  border: sel ? `0.6px solid ${uiTokens.border}` : '0.6px solid transparent',
                }}
              >
                <PenNibSvg
                  family={family}
                  colorHex={sel ? preset.colorHex : '#9CA3AF'}
                  strokeWidthNorm={preset.strokeWidthNorm}
                  verticalCapsule={false}
                  selected={sel}
                  isLightSurface={isLightTheme}
                  className="w-[24px] h-[24px]"
                />
              </button>
            );
          })}
        </div>
      </div>

      <IosGroupCard uiTokens={uiTokens}>
        <div className="flex items-center gap-3">
          <div className="flex-1 space-y-2">
            <div className="space-y-1.5">
              <div className="flex items-center justify-between text-xs">
                <span className="font-medium">Pen thickness</span>
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    aria-label="Decrease thickness"
                    onClick={() =>
                      onUpdate({
                        ...preset,
                        strokeWidthNorm: penPxToNorm(preset.family, Math.max(minPx, Math.round((currentPx - 0.1) * 10) / 10)),
                      })
                    }
                    className="w-7 h-7 rounded-lg border flex items-center justify-center"
                    style={{ backgroundColor: uiTokens.sheetSurface, borderColor: uiTokens.border }}
                  >
                    <Minus className="w-3.5 h-3.5" />
                  </button>
                  <span className="font-bold tabular-nums w-11 text-center">{currentPx.toFixed(1)}px</span>
                  <button
                    type="button"
                    aria-label="Increase thickness"
                    onClick={() =>
                      onUpdate({
                        ...preset,
                        strokeWidthNorm: penPxToNorm(preset.family, Math.min(maxPx, Math.round((currentPx + 0.1) * 10) / 10)),
                      })
                    }
                    className="w-7 h-7 rounded-lg border flex items-center justify-center"
                    style={{ backgroundColor: uiTokens.sheetSurface, borderColor: uiTokens.border }}
                  >
                    <Plus className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
              <input
                type="range"
                data-testid="pdf-pen-config-width-slider"
                min={minPx}
                max={maxPx}
                step={0.1}
                value={currentPx}
                onChange={(e) =>
                  onUpdate({
                    ...preset,
                    strokeWidthNorm: penPxToNorm(preset.family, parseFloat(e.target.value) || minPx),
                  })
                }
                className="w-full h-1.5"
                style={{ accentColor: uiTokens.amberAccent }}
              />
            </div>

            <div className="space-y-1">
              <div className="flex items-center justify-between text-xs">
                <span className="font-medium">Ink opacity</span>
                <span className="font-bold tabular-nums">{Math.round((preset.opacity ?? 1) * 100)}%</span>
              </div>
              <input
                type="range"
                data-testid="pdf-pen-config-opacity-slider"
                min={10}
                max={100}
                step={5}
                value={Math.round((preset.opacity ?? 1) * 100)}
                onChange={(e) =>
                  onUpdate({
                    ...preset,
                    opacity: Math.min(1, Math.max(0.1, (Number(e.target.value) || 100) / 100)),
                  })
                }
                className="w-full h-1.5"
                style={{ accentColor: uiTokens.amberAccent }}
              />
            </div>
          </div>
          <div className="w-8 h-8 flex items-center justify-center shrink-0">
            <span
              className="rounded-full"
              style={{
                width: `${Math.round((currentPx / maxPx) * 20 + 3)}px`,
                height: `${Math.round((currentPx / maxPx) * 20 + 3)}px`,
                backgroundColor: preset.colorHex,
                opacity: Math.min(1, Math.max(0.15, preset.opacity ?? 1)),
              }}
            />
          </div>
        </div>
      </IosGroupCard>

      {(preset.family === 'HIGHLIGHTER_STRAIGHT' || preset.family === 'HIGHLIGHTER_ROUND') && (
        <IosGroupCard uiTokens={uiTokens}>
          <div className="space-y-2">
            <div className="flex items-center justify-between text-xs">
              <span className="font-medium">Highlight Mode</span>
              <span className="text-[11px]" style={{ color: uiTokens.textSecondary }}>
                Snaps to OCR &amp; PDF text
              </span>
            </div>
            <div
              className="grid grid-cols-3 gap-0.5 p-[2px] rounded-[10px]"
              style={{
                backgroundColor: uiTokens.isDark ? 'rgba(118,118,128,0.28)' : 'rgba(118,118,128,0.16)',
              }}
            >
              {(
                [
                  { mode: 'SMART_TEXT' as HighlightSnapMode, label: 'Smart Text' },
                  { mode: 'FREEHAND' as HighlightSnapMode, label: 'Freehand' },
                  { mode: 'BOX' as HighlightSnapMode, label: 'Box' },
                ] as const
              ).map(({ mode, label }) => {
                const currentMode: HighlightSnapMode = preset.highlightMode ?? 'SMART_TEXT';
                const sel = currentMode === mode;
                return (
                  <button
                    key={mode}
                    type="button"
                    data-testid={`pdf-hl-mode-${mode.toLowerCase()}`}
                    onClick={() => onUpdate({ ...preset, highlightMode: mode })}
                    className="min-h-[34px] rounded-[8px] text-[11px] transition"
                    style={{
                      backgroundColor: sel
                        ? uiTokens.isDark
                          ? uiTokens.sheetSurface
                          : '#FFFFFF'
                        : 'transparent',
                      fontWeight: sel ? 600 : 500,
                      color: sel ? uiTokens.textPrimary : uiTokens.textSecondary,
                    }}
                  >
                    {label}
                  </button>
                );
              })}
            </div>
          </div>

          {(preset.highlightMode ?? 'SMART_TEXT') === 'SMART_TEXT' && (
            <>
              <IosHairline uiTokens={uiTokens} />
              <div className="space-y-2">
                <div className="text-xs font-medium">Text Markup Style</div>
                <div
                  className="grid grid-cols-4 gap-0.5 p-[2px] rounded-[10px]"
                  style={{
                    backgroundColor: uiTokens.isDark ? 'rgba(118,118,128,0.28)' : 'rgba(118,118,128,0.16)',
                  }}
                >
                  {(
                    [
                      { kind: 'HIGHLIGHT' as TextMarkupKind, label: 'Highlight' },
                      { kind: 'UNDERLINE' as TextMarkupKind, label: 'Underline' },
                      { kind: 'STRIKETHROUGH' as TextMarkupKind, label: 'Strike' },
                      { kind: 'SQUIGGLY' as TextMarkupKind, label: 'Squiggly' },
                    ] as const
                  ).map(({ kind, label }) => {
                    const currentKind: TextMarkupKind = preset.textMarkupKind ?? 'HIGHLIGHT';
                    const sel = currentKind === kind;
                    return (
                      <button
                        key={kind}
                        type="button"
                        data-testid={`pdf-hl-markup-${kind.toLowerCase()}`}
                        onClick={() => onUpdate({ ...preset, textMarkupKind: kind })}
                        className="min-h-[34px] rounded-[8px] text-[10.5px] transition"
                        style={{
                          backgroundColor: sel
                            ? uiTokens.isDark
                              ? uiTokens.sheetSurface
                              : '#FFFFFF'
                            : 'transparent',
                          fontWeight: sel ? 600 : 500,
                          color: sel ? uiTokens.amberAccent : uiTokens.textSecondary,
                        }}
                      >
                        {label}
                      </button>
                    );
                  })}
                </div>
              </div>
            </>
          )}
        </IosGroupCard>
      )}

      <IosGroupCard uiTokens={uiTokens}>
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2 text-xs font-medium">
            <StraightLineRulerSvg />
            <span>Straight line</span>
          </div>
          <IosSwitch
            checked={preset.straightLineEnabled}
            onToggle={() => onUpdate({ ...preset, straightLineEnabled: !preset.straightLineEnabled })}
            testId="pdf-pen-straight-line-switch"
            label="Straight line"
            uiTokens={uiTokens}
          />
        </div>

        <IosHairline uiTokens={uiTokens} />

        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2 text-xs font-medium">
            <LineTypePenSvg />
            <span>Line Type</span>
          </div>
          <div
            className="inline-flex items-center gap-0.5 p-[2px] rounded-[9px]"
            style={{
              backgroundColor: uiTokens.isDark ? 'rgba(118,118,128,0.28)' : 'rgba(118,118,128,0.16)',
            }}
          >
            {(['SOLID', 'DASHED', 'DOTTED'] as AnnotationLineStyle[]).map((style) => {
              const sel = preset.lineStyle === style;
              return (
                <button
                  key={style}
                  type="button"
                  data-testid={`pdf-pen-line-${style.toLowerCase()}`}
                  onClick={() => onUpdate({ ...preset, lineStyle: style })}
                  aria-label={`${style} line style`}
                  className="w-[48px] h-[30px] rounded-[7px] flex items-center justify-center transition"
                  style={{
                    backgroundColor: sel
                      ? uiTokens.isDark
                        ? uiTokens.sheetSurface
                        : '#FFFFFF'
                      : 'transparent',
                    color: sel ? uiTokens.amberAccent : uiTokens.textSecondary,
                  }}
                >
                  <LineTypeWaveSvg lineStyle={style} />
                </button>
              );
            })}
          </div>
        </div>
      </IosGroupCard>

      <IosGroupCard uiTokens={uiTokens}>
        <PdfBasicAndRecentColorSection
          selectedHex={preset.colorHex}
          recentColors={recentColors}
          uiTokens={uiTokens}
          onSelectHex={(hex) => onUpdate({ ...preset, colorHex: hex })}
        />
      </IosGroupCard>
    </div>
  );
};

const EraserSettingsBody: React.FC<{
  config: EraserSettingsConfig;
  uiTokens: PdfAnnotationUiTokens;
  onUpdate: (next: EraserSettingsConfig) => void;
  onRequestClearPage: () => void;
}> = ({ config, uiTokens, onUpdate, onRequestClearPage }) => {
  const eraserPx = Math.min(50, Math.max(5, Math.round(config.strokeWidthNorm * 625)));

  return (
    <div className="space-y-3">
      <IosGroupCard uiTokens={uiTokens}>
        <div className="flex items-center gap-3">
          <div className="flex-1 space-y-1.5">
            <div className="flex items-center justify-between text-xs font-medium">
              <span>Eraser size</span>
              <span className="font-bold tabular-nums">{eraserPx}px</span>
            </div>
            <input
              type="range"
              data-testid="pdf-eraser-size-slider"
              min={5}
              max={50}
              value={eraserPx}
              onChange={(e) =>
                onUpdate({ ...config, strokeWidthNorm: Math.min(0.08, Math.max(0.008, Number(e.target.value) / 625)) })
              }
              className="w-full h-1.5"
              style={{ accentColor: uiTokens.amberAccent }}
            />
          </div>
          <div
            className="rounded-full border-2 shrink-0"
            style={{
              width: `${Math.min(36, Math.max(14, Math.round(eraserPx * 0.65 + 6)))}px`,
              height: `${Math.min(36, Math.max(14, Math.round(eraserPx * 0.65 + 6)))}px`,
              borderColor: uiTokens.amberAccent,
            }}
          />
        </div>

        <IosHairline uiTokens={uiTokens} />

        {/* Native iOS segmented mode selector */}
        <div
          className="grid grid-cols-2 gap-0.5 p-[2px] rounded-[10px]"
          style={{
            backgroundColor: uiTokens.isDark ? 'rgba(118,118,128,0.28)' : 'rgba(118,118,128,0.16)',
          }}
        >
          {(
            [
              { mode: 'STROKE' as const, label: 'Stroke eraser' },
              { mode: 'PARTIAL' as const, label: 'Partial eraser' },
            ] as const
          ).map(({ mode, label }) => {
            const sel = config.mode === mode;
            return (
              <button
                key={mode}
                type="button"
                data-testid={`pdf-eraser-mode-${mode.toLowerCase()}`}
                onClick={() => onUpdate({ ...config, mode })}
                className="min-h-[40px] rounded-[8px] text-xs transition"
                style={{
                  backgroundColor: sel
                    ? uiTokens.isDark
                      ? uiTokens.sheetSurface
                      : '#FFFFFF'
                    : 'transparent',
                  fontWeight: sel ? 600 : 500,
                  color: sel ? uiTokens.textPrimary : uiTokens.textSecondary,
                }}
              >
                {label}
              </button>
            );
          })}
        </div>
      </IosGroupCard>

      <IosGroupCard uiTokens={uiTokens}>
        {(
          [
            { key: 'erasePen' as const, label: 'Pen', tag: 'pdf-eraser-filter-pen' },
            { key: 'eraseHighlighter' as const, label: 'Highlighter', tag: 'pdf-eraser-filter-highlighter' },
            { key: 'eraseMaskingPen' as const, label: 'Masking Pen', tag: 'pdf-eraser-filter-mask' },
            { key: 'eraseShape' as const, label: 'Shape', tag: 'pdf-eraser-filter-shape' },
          ] as const
        ).map((item, idx) => (
          <React.Fragment key={item.key}>
            {idx > 0 && <IosHairline uiTokens={uiTokens} />}
            <div className="flex items-center justify-between text-xs font-medium">
              <span>{item.label}</span>
              <IosSwitch
                checked={config[item.key]}
                onToggle={() => onUpdate({ ...config, [item.key]: !config[item.key] })}
                testId={item.tag}
                label={item.label}
                uiTokens={uiTokens}
              />
            </div>
          </React.Fragment>
        ))}
      </IosGroupCard>

      <IosGroupCard uiTokens={uiTokens}>
        <div className="flex items-center justify-between text-xs font-medium">
          <span>Auto-Deselect</span>
          <IosSwitch
            checked={config.autoDeselect}
            onToggle={() => onUpdate({ ...config, autoDeselect: !config.autoDeselect })}
            testId="pdf-eraser-auto-deselect"
            label="Auto-Deselect"
            uiTokens={uiTokens}
          />
        </div>

        <IosHairline uiTokens={uiTokens} />

        <button
          type="button"
          data-testid="pdf-eraser-clear-page-btn"
          onClick={onRequestClearPage}
          className="w-full min-h-[44px] rounded-[10px] font-semibold text-[13px] flex items-center justify-center gap-2 transition hover:opacity-80"
          style={{ color: uiTokens.danger }}
        >
          <FileText className="w-4 h-4" />
          Clear Document Page
        </button>
      </IosGroupCard>
    </div>
  );
};

const ShapeSettingsBody: React.FC<{
  config: ShapeSettingsConfig;
  uiTokens: PdfAnnotationUiTokens;
  onUpdate: (next: ShapeSettingsConfig) => void;
}> = ({ config, uiTokens, onUpdate }) => {
  const currentPx = Math.min(12, Math.max(0.5, Math.round(config.strokeWidthNorm * 400 * 10) / 10));
  const opacityPct = Math.round(config.opacity * 100);
  const presets = config.colorPresets.length > 0 ? config.colorPresets : DEFAULT_SHAPE_COLOR_PRESETS;
  const dash = config.lineStyle === 'DASHED' ? '6 4' : config.lineStyle === 'DOTTED' ? '1.8 4' : undefined;

  return (
    <div className="space-y-3">
      <IosGroupCard uiTokens={uiTokens}>
        <div className="text-xs font-medium">Shape</div>
        <div data-testid="pdf-shapes-config-popover" className="grid grid-cols-3 gap-2.5 max-w-[244px] mx-auto">
          {SHAPE_PANEL_GRID.map((sk) => {
            const sel = config.shapeKind === sk;
            return (
              <button
                key={sk}
                type="button"
                data-testid={`pdf-shape-${sk.toLowerCase()}`}
                onClick={() => onUpdate({ ...config, shapeKind: sk })}
                aria-label={sk}
                className="h-12 rounded-[11px] border flex items-center justify-center transition"
                style={{
                  backgroundColor: sel ? uiTokens.amberMutedContainer : uiTokens.sheetSurface,
                  borderColor: sel ? uiTokens.amberAccent : uiTokens.border,
                  color: sel ? uiTokens.amberAccent : uiTokens.textSecondary,
                }}
              >
                <ShapeKindSvg kind={sk} />
              </button>
            );
          })}
        </div>
      </IosGroupCard>

      <IosGroupCard uiTokens={uiTokens}>
        <div className="flex items-center gap-3">
          <div className="flex-1 space-y-2">
            <div>
              <div className="flex items-center justify-between text-xs mb-1">
                <span className="font-medium">Pen thickness</span>
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    aria-label="Decrease shape thickness"
                    onClick={() =>
                      onUpdate({
                        ...config,
                        strokeWidthNorm: Math.max(0.00125, (currentPx - 0.2) / 400),
                      })
                    }
                    className="w-7 h-7 rounded-lg border flex items-center justify-center"
                    style={{ backgroundColor: uiTokens.sheetSurface, borderColor: uiTokens.border }}
                  >
                    <Minus className="w-3 h-3" />
                  </button>
                  <span className="font-bold tabular-nums">{currentPx.toFixed(1)}px</span>
                  <button
                    type="button"
                    aria-label="Increase shape thickness"
                    onClick={() =>
                      onUpdate({
                        ...config,
                        strokeWidthNorm: Math.min(0.03, (currentPx + 0.2) / 400),
                      })
                    }
                    className="w-7 h-7 rounded-lg border flex items-center justify-center"
                    style={{ backgroundColor: uiTokens.sheetSurface, borderColor: uiTokens.border }}
                  >
                    <Plus className="w-3 h-3" />
                  </button>
                </div>
              </div>
              <input
                type="range"
                min={0.5}
                max={12}
                step={0.1}
                value={currentPx}
                onChange={(e) => onUpdate({ ...config, strokeWidthNorm: Math.min(0.03, Math.max(0.001, Number(e.target.value) / 400)) })}
                className="w-full h-1.5"
                style={{ accentColor: uiTokens.amberAccent }}
              />
            </div>

            <div>
              <div className="flex items-center justify-between text-xs mb-1">
                <span className="font-medium">Ink opacity</span>
                <span className="font-bold tabular-nums">{opacityPct}%</span>
              </div>
              <input
                type="range"
                min={5}
                max={100}
                value={opacityPct}
                onChange={(e) => onUpdate({ ...config, opacity: Math.min(1, Math.max(0.05, Number(e.target.value) / 100)) })}
                className="w-full h-1.5"
                style={{ accentColor: uiTokens.amberAccent }}
              />
            </div>
          </div>

          <svg viewBox="0 0 44 44" className="w-11 h-11 shrink-0">
            <circle
              cx="22"
              cy="22"
              r="17"
              fill={config.fillColorHex || 'none'}
              fillOpacity={config.fillColorHex ? config.opacity * 0.7 : 0}
              stroke={config.strokeColorHex}
              strokeOpacity={config.opacity}
              strokeWidth={Math.min(5, Math.max(1.5, currentPx * 0.8))}
              strokeDasharray={dash}
            />
          </svg>
        </div>

        <IosHairline uiTokens={uiTokens} />

        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2 text-xs font-medium">
            <LineTypePenSvg />
            <span>Line Type</span>
          </div>
          <div
            className="inline-flex items-center gap-0.5 p-[2px] rounded-[9px]"
            style={{
              backgroundColor: uiTokens.isDark ? 'rgba(118,118,128,0.28)' : 'rgba(118,118,128,0.16)',
            }}
          >
            {(['SOLID', 'DASHED', 'DOTTED'] as AnnotationLineStyle[]).map((style) => {
              const sel = config.lineStyle === style;
              return (
                <button
                  key={style}
                  type="button"
                  aria-label={`${style} line type`}
                  onClick={() => onUpdate({ ...config, lineStyle: style })}
                  className="w-[48px] h-[30px] rounded-[7px] flex items-center justify-center transition"
                  style={{
                    backgroundColor: sel
                      ? uiTokens.isDark
                        ? uiTokens.sheetSurface
                        : '#FFFFFF'
                      : 'transparent',
                    color: sel ? uiTokens.amberAccent : uiTokens.textSecondary,
                  }}
                >
                  <LineTypeWaveSvg lineStyle={style} />
                </button>
              );
            })}
          </div>
        </div>

        <IosHairline uiTokens={uiTokens} />

        <div className="flex items-center justify-between text-xs font-medium">
          <span>Angle Snap (45°)</span>
          <IosSwitch
            checked={config.angleSnapEnabled ?? true}
            onToggle={() =>
              onUpdate({ ...config, angleSnapEnabled: !(config.angleSnapEnabled ?? true) })
            }
            testId="pdf-shape-angle-snap-switch"
            label="Angle Snap 45 degrees"
            uiTokens={uiTokens}
          />
        </div>
      </IosGroupCard>

      <IosGroupCard uiTokens={uiTokens}>
        <PdfShapeColorRow
          title="Stroke Color"
          selectedHex={config.strokeColorHex}
          allowNoFill={false}
          uiTokens={uiTokens}
          onSelectHex={(hex) => onUpdate({ ...config, strokeColorHex: hex })}
        />

        <IosHairline uiTokens={uiTokens} />

        <PdfShapeColorRow
          title="Background Color"
          selectedHex={config.fillColorHex ?? ''}
          allowNoFill={true}
          uiTokens={uiTokens}
          onSelectHex={(hex) => onUpdate({ ...config, fillColorHex: hex || null })}
        />

        <IosHairline uiTokens={uiTokens} />

        <div className="space-y-2">
          <div className="text-xs font-medium">Color Preset</div>
          <div className="flex items-center justify-evenly">
            {presets.slice(0, 4).map((pair, idx) => {
              const sel =
                config.strokeColorHex.toLowerCase() === pair.strokeColorHex.toLowerCase() &&
                (config.fillColorHex ?? '').toLowerCase() === (pair.fillColorHex ?? '').toLowerCase();
              return (
                <button
                  key={idx}
                  type="button"
                  data-testid={`pdf-shape-color-preset-${idx}`}
                  onClick={() =>
                    onUpdate({
                      ...config,
                      strokeColorHex: pair.strokeColorHex,
                      fillColorHex: pair.fillColorHex ?? null,
                    })
                  }
                  className="flex items-center gap-0.5 rounded-full p-1 border transition"
                  style={{
                    backgroundColor: sel ? uiTokens.sheetSurface : 'transparent',
                    borderColor: sel ? uiTokens.amberAccent : 'transparent',
                  }}
                >
                  <span className="w-5 h-5 rounded-full" style={{ backgroundColor: pair.strokeColorHex }} />
                  <span
                    className="w-5 h-5 rounded-full border relative overflow-hidden"
                    style={{
                      backgroundColor: pair.fillColorHex || '#FFFFFF',
                      borderColor: uiTokens.border,
                    }}
                  >
                    {!pair.fillColorHex && (
                      <svg viewBox="0 0 20 20" className="w-full h-full">
                        <line x1="3" y1="17" x2="17" y2="3" stroke="#EF4444" strokeWidth="2.2" />
                      </svg>
                    )}
                  </span>
                </button>
              );
            })}
          </div>
        </div>
      </IosGroupCard>
    </div>
  );
};

const GLOW_DURATION_PRESETS: Array<{
  preset: GlowPenDurationPreset;
  label: string;
}> = [
  { preset: 'SHORT', label: 'Short (1.5s)' },
  { preset: 'STANDARD', label: 'Standard (2.5s)' },
  { preset: 'LONG', label: 'Long (4.0s)' },
];

const GlowPenSettingsBody: React.FC<{
  config: GlowPenSettingsConfig;
  recentColors: string[];
  uiTokens: PdfAnnotationUiTokens;
  onUpdate: (next: GlowPenSettingsConfig) => void;
}> = ({ config, recentColors, uiTokens, onUpdate }) => {
  const minPx = 2;
  const maxPx = 24;
  const currentPx = Math.min(maxPx, Math.max(minPx, Math.round(config.strokeWidthNorm * 1000 * 10) / 10));

  return (
    <div className="space-y-3">
      <IosGroupCard uiTokens={uiTokens}>
        <div>
          <div className="text-[13px] font-semibold">Glow Pen (Laser Pointer)</div>
          <div className="text-[11px] leading-snug mt-0.5" style={{ color: uiTokens.textSecondary }}>
            Temporary pointer trail — fades automatically and is never saved or exported.
          </div>
        </div>

        <IosHairline uiTokens={uiTokens} />

        <div className="space-y-2">
          <div className="text-xs font-medium">Trail Fade Duration</div>
          <div
            className="grid grid-cols-3 gap-0.5 p-[2px] rounded-[10px]"
            style={{
              backgroundColor: uiTokens.isDark ? 'rgba(118,118,128,0.28)' : 'rgba(118,118,128,0.16)',
            }}
          >
            {GLOW_DURATION_PRESETS.map(({ preset, label }) => {
              const sel = config.durationPreset === preset;
              return (
                <button
                  key={preset}
                  type="button"
                  data-testid={`pdf-glow-duration-${preset.toLowerCase()}`}
                  aria-pressed={sel}
                  onClick={() =>
                    onUpdate({
                      ...config,
                      durationPreset: preset,
                      fadeMs: GLOW_PEN_DURATION_MS[preset],
                    })
                  }
                  className="min-h-[40px] rounded-[8px] text-[11px] px-1.5 transition"
                  style={{
                    backgroundColor: sel
                      ? uiTokens.isDark
                        ? uiTokens.sheetSurface
                        : '#FFFFFF'
                      : 'transparent',
                    fontWeight: sel ? 600 : 500,
                    color: sel ? uiTokens.textPrimary : uiTokens.textSecondary,
                  }}
                >
                  {label}
                </button>
              );
            })}
          </div>
        </div>
      </IosGroupCard>

      <IosGroupCard uiTokens={uiTokens}>
        <div className="flex items-center gap-3">
          <div className="flex-1 space-y-1.5">
            <div className="flex items-center justify-between text-xs">
              <span className="font-medium">Glow beam width</span>
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  aria-label="Decrease glow width"
                  onClick={() =>
                    onUpdate({
                      ...config,
                      strokeWidthNorm: Math.min(0.024, Math.max(0.002, (currentPx - 0.5) / 1000)),
                    })
                  }
                  className="w-7 h-7 rounded-lg border flex items-center justify-center"
                  style={{ backgroundColor: uiTokens.sheetSurface, borderColor: uiTokens.border }}
                >
                  <Minus className="w-3.5 h-3.5" />
                </button>
                <span className="font-bold tabular-nums w-12 text-center">{currentPx.toFixed(1)}px</span>
                <button
                  type="button"
                  aria-label="Increase glow width"
                  onClick={() =>
                    onUpdate({
                      ...config,
                      strokeWidthNorm: Math.min(0.024, Math.max(0.002, (currentPx + 0.5) / 1000)),
                    })
                  }
                  className="w-7 h-7 rounded-lg border flex items-center justify-center"
                  style={{ backgroundColor: uiTokens.sheetSurface, borderColor: uiTokens.border }}
                >
                  <Plus className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>
            <input
              type="range"
              data-testid="pdf-glow-width-slider"
              min={minPx}
              max={maxPx}
              step={0.5}
              value={currentPx}
              onChange={(e) =>
                onUpdate({
                  ...config,
                  strokeWidthNorm: Math.min(0.024, Math.max(0.002, (parseFloat(e.target.value) || minPx) / 1000)),
                })
              }
              className="w-full h-1.5"
              style={{ accentColor: uiTokens.amberAccent }}
            />
          </div>
          <div className="w-9 h-9 flex items-center justify-center shrink-0">
            <span
              className="rounded-full"
              style={{
                width: `${Math.round((currentPx / maxPx) * 18 + 5)}px`,
                height: `${Math.round((currentPx / maxPx) * 18 + 5)}px`,
                backgroundColor: '#FFFFFF',
                border: `2.5px solid ${config.colorHex}`,
                boxShadow: `0 0 10px 3px ${config.colorHex}`,
              }}
            />
          </div>
        </div>
      </IosGroupCard>

      <IosGroupCard uiTokens={uiTokens}>
        <PdfBasicAndRecentColorSection
          selectedHex={config.colorHex}
          recentColors={recentColors}
          uiTokens={uiTokens}
          onSelectHex={(hex) => onUpdate({ ...config, colorHex: hex })}
        />
      </IosGroupCard>
    </div>
  );
};

const StickerPickerBody: React.FC<{
  activeStickerRef: string;
  uiTokens: PdfAnnotationUiTokens;
  onSelectSticker: (id: string) => void;
}> = ({ activeStickerRef, uiTokens, onSelectSticker }) => (
  <IosGroupCard uiTokens={uiTokens}>
    <div>
      <div className="text-[12.5px] font-semibold">Study Stickers</div>
      <div className="text-[11px]" style={{ color: uiTokens.textSecondary }}>
        Tap page after selecting
      </div>
    </div>
    <IosHairline uiTokens={uiTokens} />
    <div className="grid grid-cols-5 gap-2">
      {PDF_STICKER_CATALOG.map((item) => {
        const sel = activeStickerRef.toUpperCase() === item.id;
        return (
          <button
            key={item.id}
            type="button"
            data-testid={`pdf-sticker-pick-${item.id.toLowerCase()}`}
            onClick={() => onSelectSticker(item.id)}
            className="min-h-[58px] rounded-[12px] border flex flex-col items-center justify-center gap-1 p-1 transition"
            style={{
              backgroundColor: sel ? uiTokens.amberMutedContainer : uiTokens.sheetSurface,
              borderColor: sel ? uiTokens.amberAccent : uiTokens.border,
            }}
          >
            <span
              className="w-6 h-6 rounded-full flex items-center justify-center text-xs font-extrabold text-slate-900"
              style={{ backgroundColor: item.bgHex }}
            >
              {item.glyph}
            </span>
            <span className="text-[9.5px] leading-tight truncate max-w-full">{item.label}</span>
          </button>
        );
      })}
    </div>
  </IosGroupCard>
);
