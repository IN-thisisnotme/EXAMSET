import React, { useState } from 'react';
import {
  ArrowLeft,
  ArrowRight,
  ChevronRight,
  Moon,
  RotateCw,
  Sun,
  ZoomIn,
  ZoomOut,
} from 'lucide-react';
import type {
  BottomQuickActionConfig,
  DocumentViewerPrefs,
  ReadingAppearance,
  ReadingMode,
  ReadingRulerState,
  ZoomMode,
} from '../../types/studyDocs';

interface PdfStudioViewSettingPanelProps {
  isOpen: boolean;
  viewerPrefs: DocumentViewerPrefs;
  quickActionConfig: BottomQuickActionConfig;
  currentPage: number;
  canJumpBack: boolean;
  canJumpForward: boolean;
  effectiveZoomScale: number;
  onJumpBack: () => void;
  onJumpForward: () => void;
  onZoomScaleChange: (nextScale: number) => void;
  onZoomModeChange: (mode: ZoomMode, resetScale?: number) => void;
  onRotateCurrentPage: (reset?: boolean) => void;
  onSetReadingMode: (mode: ReadingMode) => void;
  onSetAppearance: (appearance: ReadingAppearance) => void;
  onSetBrightnessAndContrast: (brightness: number, contrast: number) => void;
  onUpdateReadingRuler: (next: ReadingRulerState) => void;
  onToggleShowAllAnnotations: () => void;
  onUpdateQuickActionConfig: (next: BottomQuickActionConfig) => void;
  onOpenAppSettings: () => void;
  onClose: () => void;
}

const IosAmberSwitch: React.FC<{
  checked: boolean;
  label: string;
  testId?: string;
  onToggle: (next: boolean) => void;
}> = ({ checked, label, testId, onToggle }) => (
  <button
    type="button"
    role="switch"
    aria-checked={checked}
    aria-label={label}
    data-testid={testId}
    onClick={() => onToggle(!checked)}
    className="min-w-[51px] min-h-[44px] flex items-center justify-center shrink-0 focus:outline-none focus-visible:ring-2 focus-visible:ring-[#F5B731] rounded-full"
  >
    <span
      className="relative inline-flex items-center rounded-full transition-colors duration-150"
      style={{
        width: '51px',
        height: '31px',
        backgroundColor: checked ? '#F5B731' : '#39393D',
      }}
    >
      <span
        className="inline-block rounded-full bg-white shadow transition-transform duration-150"
        style={{
          width: '27px',
          height: '27px',
          transform: checked ? 'translateX(22px)' : 'translateX(2px)',
        }}
      />
    </span>
  </button>
);

const IosSectionHeader: React.FC<{ title: string }> = ({ title }) => (
  <div
    className="px-4 pt-[18px] pb-[6px] text-[13px] font-normal tracking-normal"
    style={{ color: '#8E8E93' }}
  >
    {title}
  </div>
);

const IosInsetDivider: React.FC = () => (
  <div className="ml-4" style={{ height: '0.5px', backgroundColor: '#38383A' }} />
);

export const PdfStudioViewSettingPanel: React.FC<PdfStudioViewSettingPanelProps> = ({
  isOpen,
  viewerPrefs,
  quickActionConfig,
  currentPage,
  canJumpBack,
  canJumpForward,
  effectiveZoomScale,
  onJumpBack,
  onJumpForward,
  onZoomScaleChange,
  onZoomModeChange,
  onRotateCurrentPage,
  onSetReadingMode,
  onSetAppearance,
  onSetBrightnessAndContrast,
  onUpdateReadingRuler,
  onToggleShowAllAnnotations,
  onUpdateQuickActionConfig,
  onOpenAppSettings,
  onClose,
}) => {
  const [zoomMenuOpen, setZoomMenuOpen] = useState(false);
  if (!isOpen) return null;

  const readingMode = viewerPrefs.readingMode;
  const appearance = viewerPrefs.readingAppearance;
  const zoomMode = viewerPrefs.zoomMode;
  const brightness = viewerPrefs.brightness ?? 1.0;
  const contrast = viewerPrefs.contrast ?? 1.0;
  const readingRuler = viewerPrefs.readingRuler ?? {
    enabled: false,
    yNorm: 0.42,
    heightNorm: 0.08,
    opacity: 0.24,
  };
  const showAllAnnotations = viewerPrefs.showAllAnnotations ?? true;
  const currentRot = viewerPrefs.pageRotations?.[currentPage] ?? 0;
  const hasRotations = Object.keys(viewerPrefs.pageRotations || {}).length > 0;
  const isVertical = quickActionConfig.scrollingDirectionVertical ?? true;
  const firstPageAlone = quickActionConfig.firstPageAlone ?? true;
  const onePageFlipping = quickActionConfig.onePageFlipping ?? false;
  const referenceLinkEnabled = quickActionConfig.referenceLinkEnabled ?? true;
  const annotationMarkerEnabled = quickActionConfig.annotationMarkerEnabled ?? true;
  const finerPenThickness = quickActionConfig.finerPenThickness ?? false;
  const straightAngleCorrection = quickActionConfig.straightAngleCorrection ?? true;
  const maskingPenAnswerPopup = quickActionConfig.maskingPenAnswerPopup ?? true;
  const captureWithAnnotations = quickActionConfig.captureWithAnnotations ?? true;
  const oneFingerSwipeGesture = quickActionConfig.oneFingerSwipeGesture ?? true;
  const oneFingerSwipePen = quickActionConfig.oneFingerSwipePen ?? false;
  const eraserGestureInPenMode = quickActionConfig.eraserGestureInPenMode ?? false;
  const touchAndHoldInPenMode = quickActionConfig.touchAndHoldInPenMode ?? true;
  const keepScreenAwake = quickActionConfig.keepScreenAwake ?? true;
  const useStylusPressure = quickActionConfig.useStylusPressure ?? true;

  const updateQc = (patch: Partial<BottomQuickActionConfig>) => {
    onUpdateQuickActionConfig({ ...quickActionConfig, ...patch });
  };

  return (
    <div
      data-testid="pdf-view-controls-panel"
      className="fixed inset-0 z-50 flex flex-col"
      style={{ backgroundColor: '#111113', color: '#F5F5F7' }}
      onPointerDown={(e) => e.stopPropagation()}
    >
      {/* Centered iOS Sheet Header */}
      <div
        className="shrink-0 min-h-[48px] flex items-center justify-center px-4"
        style={{ borderBottom: '0.5px solid #2C2C2E' }}
      >
        <h2 className="text-[17px] font-semibold tracking-tight" style={{ color: '#F5F5F7' }}>
          View Setting
        </h2>
      </div>

      {/* Scrollable Grouped Inset Lists */}
      <div className="flex-1 min-h-0 overflow-y-auto">
        <div className="mx-auto w-full max-w-[640px] px-4 py-3.5">
          {/* 1. Background Document */}
          <IosSectionHeader title="Background Document" />
          <div className="overflow-hidden" style={{ backgroundColor: '#222225', borderRadius: '10px' }}>
            {/* Scrolling Direction */}
            <div className="min-h-[44px] px-4 py-1.5 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Scrolling Direction</span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  data-testid="pdf-scroll-dir-vertical"
                  aria-label="Vertical scrolling direction"
                  onClick={() => updateQc({ scrollingDirectionVertical: true })}
                  className="min-w-[46px] min-h-[44px] flex items-center justify-center focus:outline-none"
                >
                  <span
                    className="w-[46px] h-[36px] rounded-[6px] flex items-center justify-center transition-colors"
                    style={{ backgroundColor: isVertical ? '#F5B731' : '#545458' }}
                  >
                    <svg width="26" height="22" viewBox="0 0 26 22" fill="none">
                      <rect
                        x="6"
                        y="2"
                        width="14"
                        height="18"
                        rx="2"
                        stroke={isVertical ? '#FFFFFF' : '#D1D1D6'}
                        strokeWidth="1.5"
                      />
                      <rect
                        x="8"
                        y="5"
                        width="10"
                        height="12"
                        fill={isVertical ? '#FFFFFF' : '#D1D1D6'}
                      />
                    </svg>
                  </span>
                </button>
                <button
                  type="button"
                  data-testid="pdf-scroll-dir-horizontal"
                  aria-label="Horizontal scrolling direction"
                  onClick={() => updateQc({ scrollingDirectionVertical: false })}
                  className="min-w-[46px] min-h-[44px] flex items-center justify-center focus:outline-none"
                >
                  <span
                    className="w-[46px] h-[36px] rounded-[6px] flex items-center justify-center transition-colors"
                    style={{ backgroundColor: !isVertical ? '#F5B731' : '#545458' }}
                  >
                    <svg width="26" height="22" viewBox="0 0 26 22" fill="none">
                      <rect
                        x="2"
                        y="4"
                        width="22"
                        height="14"
                        rx="2"
                        stroke={!isVertical ? '#FFFFFF' : '#D1D1D6'}
                        strokeWidth="1.5"
                      />
                      <rect
                        x="6"
                        y="6"
                        width="14"
                        height="10"
                        fill={!isVertical ? '#FFFFFF' : '#D1D1D6'}
                      />
                    </svg>
                  </span>
                </button>
              </div>
            </div>
            <IosInsetDivider />

            {/* Multi-page View */}
            <div className="min-h-[44px] px-4 py-1.5 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Multi-page View</span>
              <div className="flex items-center gap-2">
                {(
                  [
                    { mode: 'SINGLE_PAGE' as const, label: 'Single page view' },
                    { mode: 'TWO_PAGE' as const, label: 'Two page spread view' },
                    { mode: 'CONTINUOUS' as const, label: 'Continuous multi-page view' },
                  ]
                ).map((item) => {
                  const sel = readingMode === item.mode;
                  const fg = sel ? '#FFFFFF' : '#D1D1D6';
                  return (
                    <button
                      key={item.mode}
                      type="button"
                      aria-label={item.label}
                      data-testid={`pdf-reading-mode-${item.mode.toLowerCase()}`}
                      onClick={() => onSetReadingMode(item.mode)}
                      className="min-w-[44px] min-h-[44px] flex items-center justify-center focus:outline-none"
                    >
                      <span
                        className="w-[42px] h-[36px] rounded-[6px] flex items-center justify-center transition-colors"
                        style={{ backgroundColor: sel ? '#F5B731' : '#545458' }}
                      >
                        {item.mode === 'SINGLE_PAGE' && (
                          <svg width="24" height="20" viewBox="0 0 24 20" fill="none">
                            <rect x="6" y="2.5" width="12" height="15" rx="2" fill={fg} />
                          </svg>
                        )}
                        {item.mode === 'TWO_PAGE' && (
                          <svg width="24" height="20" viewBox="0 0 24 20" fill="none">
                            <rect x="2.5" y="3" width="8.5" height="14" rx="1.5" fill={fg} />
                            <rect x="13" y="3" width="8.5" height="14" rx="1.5" fill={fg} />
                          </svg>
                        )}
                        {item.mode === 'CONTINUOUS' && (
                          <svg width="24" height="20" viewBox="0 0 24 20" fill="none">
                            <rect x="3" y="2.5" width="8" height="6.5" rx="1.2" fill={fg} />
                            <rect x="13" y="2.5" width="8" height="6.5" rx="1.2" fill={fg} />
                            <rect x="3" y="11" width="8" height="6.5" rx="1.2" fill={fg} />
                            <rect x="13" y="11" width="8" height="6.5" rx="1.2" fill={fg} />
                          </svg>
                        )}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
            <IosInsetDivider />

            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">First Page Alone</span>
              <IosAmberSwitch
                checked={firstPageAlone}
                label="First Page Alone"
                testId="pdf-first-page-alone-switch"
                onToggle={(v) => updateQc({ firstPageAlone: v })}
              />
            </div>
            <IosInsetDivider />

            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">1-Page Flipping</span>
              <IosAmberSwitch
                checked={onePageFlipping}
                label="1-Page Flipping"
                testId="pdf-one-page-flipping-switch"
                onToggle={(v) => updateQc({ onePageFlipping: v })}
              />
            </div>
            <IosInsetDivider />

            {/* Document Color Swatches */}
            <div className="min-h-[44px] px-4 py-1.5 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Document Color</span>
              <div className="flex items-center gap-2.5">
                {(
                  [
                    { id: 'LIGHT' as const, label: 'Light' },
                    { id: 'DARK' as const, label: 'Dark' },
                    { id: 'PAPER' as const, label: 'Paper' },
                    { id: 'SEPIA' as const, label: 'Sepia' },
                  ]
                ).map((sw) => {
                  const sel = appearance === sw.id;
                  return (
                    <button
                      key={sw.id}
                      type="button"
                      aria-label={`Document color ${sw.label}`}
                      data-testid={`pdf-appearance-${sw.id.toLowerCase()}`}
                      onClick={() => onSetAppearance(sw.id)}
                      className="min-w-[44px] min-h-[44px] flex items-center justify-center focus:outline-none"
                    >
                      <span
                        className="w-[38px] h-[38px] rounded-full flex items-center justify-center relative overflow-hidden"
                        style={{
                          boxShadow: sel ? '0 0 0 2px #222225, 0 0 0 4px #F5B731' : undefined,
                          backgroundColor:
                            sw.id === 'LIGHT'
                              ? '#FFFFFF'
                              : sw.id === 'DARK'
                                ? '#0A0A0C'
                                : sw.id === 'PAPER'
                                  ? '#8E8E93'
                                  : '#F4ECD8',
                          color: sw.id === 'DARK' ? '#FFFFFF' : '#1C1C1E',
                        }}
                      >
                        {sw.id === 'LIGHT' && <Sun className="w-[18px] h-[18px]" />}
                        {sw.id === 'DARK' && <Moon className="w-[16px] h-[16px]" />}
                        {sw.id === 'PAPER' && (
                          <span className="absolute inset-0 flex">
                            <span className="w-1/2 h-full" style={{ backgroundColor: '#545458' }} />
                            <span className="w-1/2 h-full" style={{ backgroundColor: '#C7C7CC' }} />
                          </span>
                        )}
                        {sw.id === 'SEPIA' && (
                          <span className="text-[16px] font-medium">A</span>
                        )}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
            <IosInsetDivider />

            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Reading Ruler Line-Guide</span>
              <IosAmberSwitch
                checked={readingRuler.enabled}
                label="Reading Ruler Line-Guide"
                testId="pdf-reading-ruler-switch"
                onToggle={(v) => onUpdateReadingRuler({ ...readingRuler, enabled: v })}
              />
            </div>
            <IosInsetDivider />

            {/* Compact Zoom, Jump History, Rotate & Brightness/Contrast Utility Row */}
            <div className="px-4 py-2.5 space-y-2.5">
              <div className="flex flex-wrap items-center gap-1.5">
                <button
                  type="button"
                  disabled={!canJumpBack}
                  onClick={onJumpBack}
                  aria-label="Back to previous visited page"
                  className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg border disabled:opacity-35"
                  style={{ borderColor: '#38383A', backgroundColor: '#2C2C2E', color: '#F5F5F7' }}
                >
                  <ArrowLeft className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  disabled={!canJumpForward}
                  onClick={onJumpForward}
                  aria-label="Forward in jump history"
                  className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg border disabled:opacity-35"
                  style={{ borderColor: '#38383A', backgroundColor: '#2C2C2E', color: '#F5F5F7' }}
                >
                  <ArrowRight className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => onZoomScaleChange(effectiveZoomScale - 0.2)}
                  aria-label="Zoom out"
                  className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg border"
                  style={{ borderColor: '#38383A', backgroundColor: '#2C2C2E', color: '#F5F5F7' }}
                >
                  <ZoomOut className="w-4 h-4" />
                </button>
                <div className="relative">
                  <button
                    type="button"
                    onClick={() => setZoomMenuOpen((v) => !v)}
                    className="min-h-[44px] px-3 rounded-lg border text-[13px] font-semibold tabular-nums"
                    style={{ borderColor: '#38383A', backgroundColor: '#2C2C2E', color: '#F5F5F7' }}
                  >
                    {zoomMode === 'FIT_WIDTH'
                      ? 'Fit W'
                      : zoomMode === 'FIT_PAGE'
                        ? 'Fit P'
                        : zoomMode === 'ACTUAL_100'
                          ? '100%'
                          : `${Math.round(effectiveZoomScale * 100)}%`}
                  </button>
                  {zoomMenuOpen && (
                    <div
                      className="absolute left-0 bottom-12 z-20 min-w-[140px] rounded-xl border p-1 shadow-xl"
                      style={{ backgroundColor: '#2C2C2E', borderColor: '#38383A' }}
                    >
                      {(
                        [
                          { id: 'FIT_WIDTH' as const, label: 'Fit Width' },
                          { id: 'FIT_PAGE' as const, label: 'Fit Page' },
                          { id: 'ACTUAL_100' as const, label: '100% Actual' },
                        ]
                      ).map((zm) => (
                        <button
                          key={zm.id}
                          type="button"
                          onClick={() => {
                            onZoomModeChange(zm.id);
                            setZoomMenuOpen(false);
                          }}
                          className="w-full min-h-[40px] px-3 text-left text-[13px] rounded-lg hover:bg-white/10"
                          style={{ color: zoomMode === zm.id ? '#F5B731' : '#F5F5F7' }}
                        >
                          {zm.label}
                        </button>
                      ))}
                      <button
                        type="button"
                        onClick={() => {
                          onZoomModeChange('FIT_WIDTH', 1.0);
                          setZoomMenuOpen(false);
                        }}
                        className="w-full min-h-[40px] px-3 text-left text-[13px] rounded-lg hover:bg-white/10"
                        style={{ color: '#8E8E93' }}
                      >
                        Reset
                      </button>
                    </div>
                  )}
                </div>
                <button
                  type="button"
                  onClick={() => onZoomScaleChange(effectiveZoomScale + 0.2)}
                  aria-label="Zoom in"
                  className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg border"
                  style={{ borderColor: '#38383A', backgroundColor: '#2C2C2E', color: '#F5F5F7' }}
                >
                  <ZoomIn className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => onRotateCurrentPage(false)}
                  aria-label="Rotate current page 90 degrees"
                  className="min-h-[44px] px-3 rounded-lg border flex items-center gap-1.5 text-[13px] font-semibold"
                  style={{
                    borderColor: currentRot !== 0 ? '#F5B731' : '#38383A',
                    backgroundColor: '#2C2C2E',
                    color: currentRot !== 0 ? '#F5B731' : '#F5F5F7',
                  }}
                >
                  <RotateCw className="w-4 h-4" />
                  <span>{currentRot !== 0 ? `${currentRot}°` : 'Rotate'}</span>
                </button>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <label className="flex flex-col gap-1 text-[13px]" style={{ color: '#8E8E93' }}>
                  <span>Brightness {Math.round(brightness * 100)}%</span>
                  <input
                    type="range"
                    min={0.65}
                    max={1.4}
                    step={0.05}
                    value={brightness}
                    accent-color="#F5B731"
                    style={{ accentColor: '#F5B731' }}
                    onChange={(e) => onSetBrightnessAndContrast(Number(e.target.value), contrast)}
                  />
                </label>
                <label className="flex flex-col gap-1 text-[13px]" style={{ color: '#8E8E93' }}>
                  <span>Contrast {Math.round(contrast * 100)}%</span>
                  <input
                    type="range"
                    min={0.65}
                    max={1.4}
                    step={0.05}
                    value={contrast}
                    style={{ accentColor: '#F5B731' }}
                    onChange={(e) => onSetBrightnessAndContrast(brightness, Number(e.target.value))}
                  />
                </label>
              </div>

              {(hasRotations || brightness !== 1.0 || contrast !== 1.0) && (
                <div className="flex flex-wrap gap-2">
                  {hasRotations && (
                    <button
                      type="button"
                      onClick={() => onRotateCurrentPage(true)}
                      className="min-h-[44px] px-3 rounded-lg border text-[13px] font-medium"
                      style={{ borderColor: '#38383A', color: '#F5B731' }}
                    >
                      Reset Rotations
                    </button>
                  )}
                  {(brightness !== 1.0 || contrast !== 1.0) && (
                    <button
                      type="button"
                      onClick={() => onSetBrightnessAndContrast(1.0, 1.0)}
                      className="min-h-[44px] px-3 rounded-lg border text-[13px] font-medium"
                      style={{ borderColor: '#38383A', color: '#F5F5F7' }}
                    >
                      Reset Filters
                    </button>
                  )}
                </div>
              )}
            </div>
          </div>

          {/* 2. Reading Option (Status Bar omitted on Web for lack of OS status bar API) */}
          <IosSectionHeader title="Reading Option" />
          <div className="overflow-hidden" style={{ backgroundColor: '#222225', borderRadius: '10px' }}>
            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Reference Link</span>
              <IosAmberSwitch
                checked={referenceLinkEnabled}
                label="Reference Link"
                testId="pdf-reference-link-switch"
                onToggle={(v) => updateQc({ referenceLinkEnabled: v })}
              />
            </div>
            <IosInsetDivider />
            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Annotation Marker</span>
              <IosAmberSwitch
                checked={annotationMarkerEnabled}
                label="Annotation Marker"
                testId="pdf-annotation-marker-switch"
                onToggle={(v) => updateQc({ annotationMarkerEnabled: v })}
              />
            </div>
            <IosInsetDivider />
            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Show all annotations</span>
              <IosAmberSwitch
                checked={showAllAnnotations}
                label="Show all annotations"
                testId="pdf-show-all-annotations-switch"
                onToggle={(v) => {
                  if (v !== showAllAnnotations) onToggleShowAllAnnotations();
                }}
              />
            </div>
          </div>

          {/* 3. Pen Tool */}
          <IosSectionHeader title="Pen Tool" />
          <div className="overflow-hidden" style={{ backgroundColor: '#222225', borderRadius: '10px' }}>
            <button
              type="button"
              data-testid="pdf-customize-toolbar-row"
              onClick={onOpenAppSettings}
              className="w-full min-h-[44px] px-4 py-2 flex items-center justify-between text-left focus:outline-none hover:bg-white/5"
            >
              <span className="text-[17px] font-normal">Customize Toolbar</span>
              <ChevronRight className="w-5 h-5" style={{ color: '#F5B731' }} />
            </button>
            <IosInsetDivider />
            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Finer Pen Thickness</span>
              <IosAmberSwitch
                checked={finerPenThickness}
                label="Finer Pen Thickness"
                testId="pdf-finer-pen-thickness-switch"
                onToggle={(v) => updateQc({ finerPenThickness: v })}
              />
            </div>
            <IosInsetDivider />
            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Straight Angle Correction</span>
              <IosAmberSwitch
                checked={straightAngleCorrection}
                label="Straight Angle Correction"
                testId="pdf-straight-angle-correction-switch"
                onToggle={(v) => updateQc({ straightAngleCorrection: v })}
              />
            </div>
            <IosInsetDivider />
            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Masking pen answer pop-up</span>
              <IosAmberSwitch
                checked={maskingPenAnswerPopup}
                label="Masking pen answer pop-up"
                testId="pdf-masking-answer-popup-switch"
                onToggle={(v) => updateQc({ maskingPenAnswerPopup: v })}
              />
            </div>
          </div>

          {/* 4. Gesture */}
          <IosSectionHeader title="Gesture" />
          <div className="overflow-hidden" style={{ backgroundColor: '#222225', borderRadius: '10px' }}>
            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Capture with Annotations</span>
              <IosAmberSwitch
                checked={captureWithAnnotations}
                label="Capture with Annotations"
                testId="pdf-capture-with-annotations-switch"
                onToggle={(v) => updateQc({ captureWithAnnotations: v })}
              />
            </div>
            <IosInsetDivider />
            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">One Finger Swipe (Gesture)</span>
              <IosAmberSwitch
                checked={oneFingerSwipeGesture}
                label="One Finger Swipe (Gesture)"
                testId="pdf-one-finger-swipe-gesture-switch"
                onToggle={(v) => updateQc({ oneFingerSwipeGesture: v })}
              />
            </div>
            <IosInsetDivider />
            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">One Finger Swipe (Pen)</span>
              <IosAmberSwitch
                checked={oneFingerSwipePen}
                label="One Finger Swipe (Pen)"
                testId="pdf-one-finger-swipe-pen-switch"
                onToggle={(v) => updateQc({ oneFingerSwipePen: v })}
              />
            </div>
            <IosInsetDivider />
            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Eraser Gesture in Pen Mode</span>
              <IosAmberSwitch
                checked={eraserGestureInPenMode}
                label="Eraser Gesture in Pen Mode"
                testId="pdf-eraser-gesture-pen-switch"
                onToggle={(v) => updateQc({ eraserGestureInPenMode: v })}
              />
            </div>
            <IosInsetDivider />
            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Touch &amp; Hold in Pen Mode</span>
              <IosAmberSwitch
                checked={touchAndHoldInPenMode}
                label="Touch & Hold in Pen Mode"
                testId="pdf-touch-hold-pen-switch"
                onToggle={(v) => updateQc({ touchAndHoldInPenMode: v })}
              />
            </div>
          </div>

          {/* 5. App Settings (Navigation Bar & Disable Back Button omitted on Web for lack of OS support) */}
          <IosSectionHeader title="App Settings" />
          <div className="overflow-hidden" style={{ backgroundColor: '#222225', borderRadius: '10px' }}>
            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Keep screen awake</span>
              <IosAmberSwitch
                checked={keepScreenAwake}
                label="Keep screen awake"
                testId="pdf-keep-screen-awake-switch"
                onToggle={(v) => updateQc({ keepScreenAwake: v })}
              />
            </div>
            <IosInsetDivider />
            <div className="min-h-[44px] px-4 py-1 flex items-center justify-between gap-3">
              <span className="text-[17px] font-normal">Use Stylus Pressure</span>
              <IosAmberSwitch
                checked={useStylusPressure}
                label="Use Stylus Pressure"
                testId="pdf-use-stylus-pressure-switch"
                onToggle={(v) => updateQc({ useStylusPressure: v })}
              />
            </div>
            <IosInsetDivider />
            <button
              type="button"
              data-testid="pdf-import-policy-row"
              onClick={onOpenAppSettings}
              className="w-full min-h-[44px] px-4 py-2 flex items-center justify-between text-left focus:outline-none hover:bg-white/5"
            >
              <span className="text-[17px] font-normal">Import Policy</span>
              <ChevronRight className="w-5 h-5" style={{ color: '#F5B731' }} />
            </button>
          </div>

          <div className="h-4" />
        </div>
      </div>

      {/* Pinned Full-Width Footer */}
      <div
        className="shrink-0"
        style={{ backgroundColor: '#18181B', borderTop: '0.5px solid #38383A' }}
      >
        <button
          type="button"
          data-testid="pdf-view-setting-close-btn"
          onClick={onClose}
          className="w-full min-h-[50px] flex items-center justify-center text-[17px] font-medium focus:outline-none hover:bg-white/5"
          style={{ color: '#F5B731' }}
        >
          Close
        </button>
      </div>
    </div>
  );
};
