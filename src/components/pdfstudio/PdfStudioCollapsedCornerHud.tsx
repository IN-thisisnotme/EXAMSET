import React, { useRef } from 'react';
import {
  ArrowLeft,
  BookOpen,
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
  nextReaderModeCycleStep,
  toggleHideDrawnAnnotations,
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
  isPenLauncherActive?: boolean;
  isBrowserFullscreen: boolean;
  canToggleBrowserFullscreen: boolean;
  onBack: () => void;
  onLaunchPenCapsule: () => void;
  onSelectInteractionMode: (mode: PdfAnnotationInteractionMode) => void;
  onCycleReadingMode?: () => void;
  onToggleHideDrawnAnnotations?: () => void;
  onOpenTabSwitcher: () => void;
  onOpenAudioSheet: () => void;
  onToggleBrowserFullscreen: () => void;
  onExpandChrome: () => void;
}

/**
 * Chunk 4B-2b Flexcil-style icon-only translucent corner circles when reader chrome is collapsed (`v`).
 * Zero visible text ("Edit", "Read", "Clean", "Show Notes", timer, or clip/tab count labels).
 */
export const PdfStudioCollapsedCornerHud: React.FC<PdfStudioCollapsedCornerHudProps> = ({
  interactionMode,
  isRecordingAudio,
  isTabBarHidden,
  openTabsCount,
  isPenLauncherActive = false,
  isBrowserFullscreen,
  canToggleBrowserFullscreen,
  onBack,
  onLaunchPenCapsule,
  onSelectInteractionMode,
  onCycleReadingMode,
  onToggleHideDrawnAnnotations,
  onOpenTabSwitcher,
  onOpenAudioSheet,
  onToggleBrowserFullscreen,
  onExpandChrome,
}) => {
  const tokens = PDF_READER_CHARCOAL_TOKENS;
  const longPressTimerRef = useRef<number | null>(null);
  const longPressFiredRef = useRef(false);

  const handleCycleMode = () => {
    if (onCycleReadingMode) {
      onCycleReadingMode();
    } else {
      const next = nextReaderModeCycleStep(isTabBarHidden, interactionMode);
      onSelectInteractionMode(next.interactionMode);
    }
  };

  const handleToggleHideNotes = () => {
    if (onToggleHideDrawnAnnotations) {
      onToggleHideDrawnAnnotations();
    } else {
      onSelectInteractionMode(
        toggleHideDrawnAnnotations(interactionMode, 'READING_ANNOTATION')
      );
    }
  };

  const clearLongPress = () => {
    if (longPressTimerRef.current !== null) {
      window.clearTimeout(longPressTimerRef.current);
      longPressTimerRef.current = null;
    }
  };

  const renderModeIcon = () => {
    const color =
      interactionMode === 'READING_ANNOTATION'
        ? tokens.accentAmber
        : interactionMode === 'READING_ONLY_LOCKED'
        ? tokens.accentWarmYellow
        : tokens.textSecondary;
    if (interactionMode === 'READING_ONLY_LOCKED') {
      return <Lock className="w-[18px] h-[18px]" style={{ color }} />;
    }
    if (interactionMode === 'READING_HIDE_ANNOTATIONS') {
      return <EyeOff className="w-[18px] h-[18px]" style={{ color }} />;
    }
    return <BookOpen className="w-[18px] h-[18px]" style={{ color }} />;
  };

  const circleStyle = {
    backgroundColor: 'rgba(27, 31, 38, 0.88)',
    borderColor: tokens.border,
  };

  return (
    <>
      {/* Top-Left Icon-Only Corner Circles */}
      <div
        data-testid="pdf-collapsed-top-left-hud"
        className="pointer-events-none absolute top-[calc(env(safe-area-inset-top,0px)+0.5rem)] left-2.5 z-40 flex items-center gap-2"
      >
        <button
          type="button"
          data-testid="pdf-collapsed-back-btn"
          onClick={onBack}
          aria-label="Back to Study Library"
          title="Back to Study Library"
          className="pointer-events-auto w-11 h-11 rounded-full border flex items-center justify-center shadow-2xl backdrop-blur-md hover:bg-white/10 transition"
          style={{ ...circleStyle, color: tokens.textPrimary }}
        >
          <ArrowLeft className="w-[18px] h-[18px]" />
        </button>

        <button
          type="button"
          data-testid="pdf-collapsed-pen-launcher-btn"
          onClick={onLaunchPenCapsule}
          aria-label="Toggle floating annotation capsule"
          title="Toggle floating annotation capsule"
          className="pointer-events-auto w-11 h-11 rounded-full border flex items-center justify-center shadow-2xl backdrop-blur-md hover:bg-white/10 transition"
          style={{
            ...circleStyle,
            borderColor: isPenLauncherActive ? tokens.accentAmber : tokens.border,
            color:
              isPenLauncherActive
                ? tokens.accentWarmYellow
                : interactionMode === 'READING_ANNOTATION'
                ? tokens.accentAmber
                : tokens.textSecondary,
          }}
        >
          <Edit3 className="w-[18px] h-[18px]" />
        </button>

        <button
          type="button"
          data-testid="pdf-collapsed-mode-btn"
          onClick={() => {
            if (longPressFiredRef.current) {
              longPressFiredRef.current = false;
              return;
            }
            handleCycleMode();
          }}
          onContextMenu={(e) => {
            e.preventDefault();
            handleToggleHideNotes();
          }}
          onPointerDown={() => {
            longPressFiredRef.current = false;
            clearLongPress();
            longPressTimerRef.current = window.setTimeout(() => {
              longPressFiredRef.current = true;
              handleToggleHideNotes();
            }, 520);
          }}
          onPointerUp={clearLongPress}
          onPointerLeave={clearLongPress}
          onPointerCancel={clearLongPress}
          aria-label="Cycle reading mode; right-click or hold to hide drawn notes"
          title="Tap: Cycle Reading Mode • Right-click/Hold: Hide Drawn Notes"
          className="pointer-events-auto w-11 h-11 rounded-full border flex items-center justify-center shadow-2xl backdrop-blur-md hover:bg-white/10 transition"
          style={{
            ...circleStyle,
            borderColor:
              interactionMode !== 'READING_ANNOTATION' ? tokens.accentAmber : tokens.border,
          }}
        >
          {renderModeIcon()}
        </button>

        {interactionMode === 'READING_HIDE_ANNOTATIONS' && (
          <button
            type="button"
            data-testid="pdf-collapsed-show-annotations-pill"
            onClick={handleToggleHideNotes}
            aria-label="Restore hidden annotations"
            title="Restore hidden annotations"
            className="pointer-events-auto w-11 h-11 rounded-full border flex items-center justify-center shadow-xl backdrop-blur-md transition"
            style={{
              backgroundColor: 'rgba(43, 34, 18, 0.94)',
              borderColor: tokens.accentAmber,
              color: tokens.accentWarmYellow,
            }}
          >
            <Eye className="w-[18px] h-[18px]" />
          </button>
        )}

        {isTabBarHidden && openTabsCount > 0 && (
          <button
            type="button"
            data-testid="pdf-collapsed-tabs-btn"
            onClick={onOpenTabSwitcher}
            aria-label={`Open tab switcher (${openTabsCount} tabs)`}
            title={`Open tab switcher (${openTabsCount} open)`}
            className="pointer-events-auto w-11 h-11 rounded-full border flex items-center justify-center shadow-xl backdrop-blur-md hover:bg-white/10 transition"
            style={{ ...circleStyle, color: tokens.textPrimary }}
          >
            <Layers className="w-[18px] h-[18px]" />
          </button>
        )}
      </div>

      {/* Top-Right Icon-Only Corner Circles */}
      <div
        data-testid="pdf-collapsed-top-right-hud"
        className="pointer-events-none absolute top-[calc(env(safe-area-inset-top,0px)+0.5rem)] right-2.5 z-40 flex items-center gap-2"
      >
        <button
          type="button"
          data-testid="pdf-collapsed-mic-btn"
          onClick={onOpenAudioSheet}
          aria-label={isRecordingAudio ? 'Audio recording in progress' : 'Open audio voice notes'}
          title="Document voice notes"
          className="pointer-events-auto relative w-11 h-11 rounded-full border flex items-center justify-center shadow-2xl backdrop-blur-md hover:bg-white/10 transition"
          style={{
            backgroundColor: isRecordingAudio
              ? 'rgba(54, 23, 26, 0.94)'
              : 'rgba(27, 31, 38, 0.88)',
            borderColor: isRecordingAudio ? tokens.danger : tokens.border,
            color: isRecordingAudio ? tokens.danger : tokens.textPrimary,
          }}
        >
          <Mic className="w-[18px] h-[18px]" />
          {isRecordingAudio && (
            <span
              data-testid="pdf-collapsed-mic-recording-dot"
              className="absolute top-2 right-2 w-2 h-2 rounded-full"
              style={{ backgroundColor: tokens.danger }}
            />
          )}
        </button>

        {canToggleBrowserFullscreen && (
          <button
            type="button"
            data-testid="pdf-collapsed-fullscreen-btn"
            onClick={onToggleBrowserFullscreen}
            aria-label={isBrowserFullscreen ? 'Exit fullscreen' : 'Enter browser fullscreen'}
            title={isBrowserFullscreen ? 'Exit fullscreen' : 'Fullscreen'}
            className="pointer-events-auto w-11 h-11 rounded-full border flex items-center justify-center shadow-2xl backdrop-blur-md hover:bg-white/10 transition"
            style={{
              ...circleStyle,
              color: isBrowserFullscreen ? tokens.accentAmber : tokens.textPrimary,
            }}
          >
            {isBrowserFullscreen ? (
              <Minimize2 className="w-[18px] h-[18px]" />
            ) : (
              <Maximize2 className="w-[18px] h-[18px]" />
            )}
          </button>
        )}

        <button
          type="button"
          data-testid="pdf-collapsed-expand-btn"
          onClick={onExpandChrome}
          aria-label="Expand reading toolbar and tabs"
          title="Expand toolbar and tabs"
          className="pointer-events-auto w-11 h-11 rounded-full border flex items-center justify-center shadow-2xl backdrop-blur-md hover:bg-white/10 transition"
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
