import React, { useEffect, useRef, useState } from 'react';
import {
  ArrowLeft,
  ChevronUp,
  Edit3,
  Eye,
  EyeOff,
  Layers,
  Lock,
  Maximize2,
  Mic,
  Minimize2,
} from 'lucide-react';
import {
  formatElapsedMmSs,
  type PdfAnnotationInteractionMode,
} from '../../types/studyDocs';
import { PDF_READER_CHARCOAL_TOKENS } from '../../theme/pdfReaderTheme';

interface PdfStudioCollapsedCornerHudProps {
  interactionMode: PdfAnnotationInteractionMode;
  isRecordingAudio: boolean;
  recordingElapsedSeconds: number;
  audioClipsCount: number;
  isTabBarHidden: boolean;
  openTabsCount: number;
  isBrowserFullscreen: boolean;
  canToggleBrowserFullscreen: boolean;
  onBack: () => void;
  onLaunchPenCapsule: () => void;
  onSelectInteractionMode: (mode: PdfAnnotationInteractionMode) => void;
  onOpenTabSwitcher: () => void;
  onOpenAudioSheet: () => void;
  onToggleBrowserFullscreen: () => void;
  onExpandChrome: () => void;
}

const MODE_OPTIONS: Array<{
  mode: PdfAnnotationInteractionMode;
  label: string;
  shortLabel: string;
}> = [
  { mode: 'READING_ANNOTATION', label: 'Reading + Annotation', shortLabel: 'Edit' },
  { mode: 'READING_ONLY_LOCKED', label: 'Reading Only', shortLabel: 'Read' },
  { mode: 'READING_HIDE_ANNOTATIONS', label: 'Hide Notes', shortLabel: 'Clean' },
];

export const PdfStudioCollapsedCornerHud: React.FC<PdfStudioCollapsedCornerHudProps> = ({
  interactionMode,
  isRecordingAudio,
  recordingElapsedSeconds,
  audioClipsCount,
  isTabBarHidden,
  openTabsCount,
  isBrowserFullscreen,
  canToggleBrowserFullscreen,
  onBack,
  onLaunchPenCapsule,
  onSelectInteractionMode,
  onOpenTabSwitcher,
  onOpenAudioSheet,
  onToggleBrowserFullscreen,
  onExpandChrome,
}) => {
  const tokens = PDF_READER_CHARCOAL_TOKENS;
  const [showModeMenu, setShowModeMenu] = useState(false);
  const menuWrapRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!showModeMenu) return;
    const onOutside = (e: MouseEvent) => {
      if (menuWrapRef.current && !menuWrapRef.current.contains(e.target as Node)) {
        setShowModeMenu(false);
      }
    };
    window.document.addEventListener('mousedown', onOutside);
    return () => window.document.removeEventListener('mousedown', onOutside);
  }, [showModeMenu]);

  const activeModeMeta =
    MODE_OPTIONS.find((opt) => opt.mode === interactionMode) ?? MODE_OPTIONS[0];

  const renderModeIcon = (mode: PdfAnnotationInteractionMode, activeColor?: string) => {
    const color =
      activeColor ??
      (mode === 'READING_ANNOTATION'
        ? tokens.accentAmber
        : mode === 'READING_ONLY_LOCKED'
        ? tokens.accentWarmYellow
        : tokens.textSecondary);
    if (mode === 'READING_ONLY_LOCKED') {
      return <Lock className="w-4 h-4" style={{ color }} />;
    }
    if (mode === 'READING_HIDE_ANNOTATIONS') {
      return <EyeOff className="w-4 h-4" style={{ color }} />;
    }
    return <Eye className="w-4 h-4" style={{ color }} />;
  };

  return (
    <>
      {/* Top-Left Corner Pill Cluster */}
      <div
        data-testid="pdf-collapsed-top-left-hud"
        className="pointer-events-none absolute top-[calc(env(safe-area-inset-top,0px)+0.5rem)] left-2.5 z-40 flex flex-wrap items-center gap-1.5"
      >
        <div
          className="pointer-events-auto flex items-center gap-0.5 rounded-full border px-1 shadow-2xl backdrop-blur-md"
          style={{
            backgroundColor: 'rgba(27, 31, 38, 0.88)',
            borderColor: tokens.border,
          }}
        >
          <button
            type="button"
            data-testid="pdf-collapsed-back-btn"
            onClick={onBack}
            aria-label="Back to document library"
            title="Back to document library"
            className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-full hover:bg-white/5 transition"
            style={{ color: tokens.textPrimary }}
          >
            <ArrowLeft className="w-[18px] h-[18px]" />
          </button>

          <button
            type="button"
            data-testid="pdf-collapsed-pen-launcher-btn"
            onClick={onLaunchPenCapsule}
            aria-label="Open floating annotation capsule"
            title="Launch floating annotation capsule"
            className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-full hover:bg-white/5 transition"
            style={{
              color:
                interactionMode === 'READING_ANNOTATION'
                  ? tokens.accentAmber
                  : tokens.textSecondary,
            }}
          >
            <Edit3 className="w-[18px] h-[18px]" />
          </button>

          <div ref={menuWrapRef} className="relative">
            <button
              type="button"
              data-testid="pdf-collapsed-mode-btn"
              onClick={() => setShowModeMenu((v) => !v)}
              aria-expanded={showModeMenu}
              aria-label={`Reading mode: ${activeModeMeta.label}`}
              title={`Reading mode: ${activeModeMeta.label}`}
              className="min-h-[40px] px-2.5 flex items-center gap-1.5 rounded-full text-[11px] font-bold hover:bg-white/5 transition"
              style={{
                backgroundColor: 'rgba(33, 38, 47, 0.9)',
                color: tokens.textPrimary,
              }}
            >
              {renderModeIcon(interactionMode)}
              <span>{activeModeMeta.shortLabel}</span>
            </button>

            {showModeMenu && (
              <div
                role="menu"
                className="absolute left-0 top-full mt-1.5 z-50 w-52 py-1.5 rounded-xl border shadow-2xl"
                style={{
                  backgroundColor: tokens.surfaceElevated,
                  borderColor: tokens.border,
                }}
              >
                {MODE_OPTIONS.map((opt) => {
                  const selected = interactionMode === opt.mode;
                  return (
                    <button
                      key={opt.mode}
                      type="button"
                      role="menuitemradio"
                      aria-checked={selected}
                      data-testid={`pdf-collapsed-mode-opt-${opt.mode}`}
                      onClick={() => {
                        setShowModeMenu(false);
                        onSelectInteractionMode(opt.mode);
                      }}
                      className="w-full px-3 py-2 flex items-center gap-2 text-left text-xs hover:bg-white/5 transition"
                      style={{
                        color: selected ? tokens.accentAmber : tokens.textPrimary,
                        fontWeight: selected ? 800 : 500,
                      }}
                    >
                      {renderModeIcon(
                        opt.mode,
                        selected ? tokens.accentAmber : tokens.textSecondary
                      )}
                      <span className="truncate">{opt.label}</span>
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        </div>

        {interactionMode === 'READING_HIDE_ANNOTATIONS' && (
          <button
            type="button"
            data-testid="pdf-collapsed-show-annotations-pill"
            onClick={() => onSelectInteractionMode('READING_ANNOTATION')}
            className="pointer-events-auto min-h-[42px] px-3 rounded-full border text-[11px] font-extrabold shadow-xl"
            style={{
              backgroundColor: 'rgba(43, 34, 18, 0.94)',
              borderColor: tokens.accentAmber,
              color: tokens.accentWarmYellow,
            }}
          >
            Show Notes
          </button>
        )}

        {isTabBarHidden && openTabsCount > 0 && (
          <button
            type="button"
            data-testid="pdf-collapsed-tabs-btn"
            onClick={onOpenTabSwitcher}
            aria-label={`Open tab switcher (${openTabsCount} tabs)`}
            className="pointer-events-auto min-h-[42px] px-3 rounded-full border flex items-center gap-1.5 text-[11px] font-extrabold shadow-xl backdrop-blur-md"
            style={{
              backgroundColor: 'rgba(27, 31, 38, 0.88)',
              borderColor: tokens.border,
              color: tokens.textPrimary,
            }}
          >
            <Layers className="w-3.5 h-3.5" />
            <span className="tabular-nums">{openTabsCount}</span>
          </button>
        )}
      </div>

      {/* Top-Right Corner Pill Cluster */}
      <div
        data-testid="pdf-collapsed-top-right-hud"
        className="pointer-events-none absolute top-[calc(env(safe-area-inset-top,0px)+0.5rem)] right-2.5 z-40 flex items-center gap-1.5"
      >
        <button
          type="button"
          data-testid="pdf-collapsed-mic-btn"
          onClick={onOpenAudioSheet}
          aria-label={
            isRecordingAudio
              ? `Recording audio ${formatElapsedMmSs(recordingElapsedSeconds)}`
              : 'Open audio voice notes'
          }
          className="pointer-events-auto min-w-[44px] min-h-[44px] px-3 rounded-full border flex items-center justify-center gap-1.5 text-[11px] font-extrabold shadow-2xl backdrop-blur-md"
          style={{
            backgroundColor: isRecordingAudio
              ? 'rgba(54, 23, 26, 0.94)'
              : 'rgba(27, 31, 38, 0.88)',
            borderColor: isRecordingAudio ? tokens.danger : tokens.border,
            color: tokens.textPrimary,
          }}
        >
          {isRecordingAudio && (
            <span
              className="w-2 h-2 rounded-full shrink-0"
              style={{ backgroundColor: tokens.danger }}
            />
          )}
          <Mic
            className="w-4 h-4 shrink-0"
            style={{ color: isRecordingAudio ? tokens.danger : tokens.textPrimary }}
          />
          {isRecordingAudio ? (
            <span data-testid="pdf-collapsed-mic-timer" className="tabular-nums">
              {formatElapsedMmSs(recordingElapsedSeconds)}
            </span>
          ) : audioClipsCount > 0 ? (
            <span className="tabular-nums" style={{ color: tokens.accentWarmYellow }}>
              {audioClipsCount}
            </span>
          ) : null}
        </button>

        {canToggleBrowserFullscreen && (
          <button
            type="button"
            data-testid="pdf-collapsed-fullscreen-btn"
            onClick={onToggleBrowserFullscreen}
            aria-label={isBrowserFullscreen ? 'Exit fullscreen' : 'Enter browser fullscreen'}
            title={isBrowserFullscreen ? 'Exit fullscreen' : 'Fullscreen'}
            className="pointer-events-auto min-w-[44px] min-h-[44px] rounded-full border flex items-center justify-center shadow-2xl backdrop-blur-md"
            style={{
              backgroundColor: 'rgba(27, 31, 38, 0.88)',
              borderColor: tokens.border,
              color: isBrowserFullscreen ? tokens.accentAmber : tokens.textPrimary,
            }}
          >
            {isBrowserFullscreen ? (
              <Minimize2 className="w-4 h-4" />
            ) : (
              <Maximize2 className="w-4 h-4" />
            )}
          </button>
        )}

        <button
          type="button"
          data-testid="pdf-collapsed-expand-btn"
          onClick={onExpandChrome}
          aria-label="Expand reading toolbar and tabs"
          title="Expand toolbar and tabs"
          className="pointer-events-auto min-w-[44px] min-h-[44px] rounded-full border flex items-center justify-center shadow-2xl backdrop-blur-md"
          style={{
            backgroundColor: 'rgba(27, 31, 38, 0.9)',
            borderColor: tokens.accentAmber,
            color: tokens.accentAmber,
          }}
        >
          <ChevronUp className="w-5 h-5" />
        </button>
      </div>
    </>
  );
};
