import React from 'react';
import { Mic, Pause, Play, Square, Trash2, X } from 'lucide-react';
import {
  formatElapsedMmSs,
  stripDocumentExtension,
} from '../../types/studyDocs';
import { PDF_READER_CHARCOAL_TOKENS } from '../../theme/pdfReaderTheme';

export interface WebPdfAudioClip {
  id: string;
  documentId: string;
  displayName: string;
  durationSeconds: number;
  createdAtMs: number;
  objectUrl: string;
  mimeType: string;
}

interface PdfStudioAudioMiniSheetProps {
  isOpen: boolean;
  documentTitle: string;
  isRecording: boolean;
  elapsedSeconds: number;
  clips: WebPdfAudioClip[];
  playingClipId: string | null;
  statusError: string | null;
  permissionDenied: boolean;
  onStartRecording: () => void;
  onStopRecording: () => void;
  onTogglePlayClip: (clip: WebPdfAudioClip) => void;
  onDeleteClip: (clipId: string) => void;
  onClose: () => void;
}

export const PdfStudioAudioMiniSheet: React.FC<PdfStudioAudioMiniSheetProps> = ({
  isOpen,
  documentTitle,
  isRecording,
  elapsedSeconds,
  clips,
  playingClipId,
  statusError,
  permissionDenied,
  onStartRecording,
  onStopRecording,
  onTogglePlayClip,
  onDeleteClip,
  onClose,
}) => {
  const tokens = PDF_READER_CHARCOAL_TOKENS;
  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-3 sm:p-4"
      style={{ backgroundColor: 'rgba(10, 12, 16, 0.68)' }}
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Document voice notes"
        data-testid="pdf-audio-recorder-sheet"
        className="w-full max-w-md rounded-2xl border p-4 shadow-2xl space-y-3"
        style={{
          backgroundColor: tokens.surfaceElevated,
          borderColor: tokens.border,
          color: tokens.textPrimary,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div
              className="w-9 h-9 rounded-full flex items-center justify-center shrink-0"
              style={{
                backgroundColor: isRecording
                  ? tokens.dangerContainer
                  : tokens.accentMutedContainer,
              }}
            >
              <Mic
                className="w-4 h-4"
                style={{ color: isRecording ? tokens.danger : tokens.accentAmber }}
              />
            </div>
            <div className="min-w-0">
              <h3 className="text-sm font-extrabold" style={{ color: tokens.textPrimary }}>
                Document Voice Notes
              </h3>
              <div className="text-[11px] truncate" style={{ color: tokens.textSecondary }}>
                {stripDocumentExtension(documentTitle)}
              </div>
            </div>
          </div>

          <button
            type="button"
            data-testid="pdf-audio-sheet-close-btn"
            onClick={onClose}
            aria-label="Close voice notes sheet"
            className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl hover:bg-white/5"
            style={{ color: tokens.textPrimary }}
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Active Recorder Strip */}
        <div
          className="flex items-center justify-between gap-3 rounded-xl border px-3.5 py-2.5"
          style={{
            backgroundColor: isRecording ? tokens.dangerContainer : tokens.surfaceSubtle,
            borderColor: isRecording ? tokens.danger : tokens.border,
          }}
        >
          <div>
            <div className="text-xs font-bold" style={{ color: tokens.textPrimary }}>
              {isRecording ? 'Recording in progress' : 'Ready to record'}
            </div>
            <div
              data-testid="pdf-audio-sheet-timer-text"
              className="text-xl font-black tabular-nums"
              style={{ color: isRecording ? tokens.danger : tokens.accentWarmYellow }}
            >
              {formatElapsedMmSs(elapsedSeconds)}
            </div>
          </div>

          {isRecording ? (
            <button
              type="button"
              data-testid="pdf-audio-stop-record-btn"
              onClick={onStopRecording}
              className="min-h-[44px] px-4 rounded-xl flex items-center gap-1.5 text-xs font-extrabold"
              style={{
                backgroundColor: tokens.danger,
                color: tokens.onAccent,
              }}
            >
              <Square className="w-3.5 h-3.5 fill-current" />
              <span>Stop &amp; Save</span>
            </button>
          ) : (
            <button
              type="button"
              data-testid="pdf-audio-start-record-btn"
              onClick={onStartRecording}
              className="min-h-[44px] px-4 rounded-xl flex items-center gap-1.5 text-xs font-extrabold"
              style={{
                backgroundColor: tokens.accentAmber,
                color: tokens.onAccent,
              }}
            >
              <span
                className="w-2.5 h-2.5 rounded-full"
                style={{ backgroundColor: tokens.onAccent }}
              />
              <span>Record Clip</span>
            </button>
          )}
        </div>

        {(permissionDenied || statusError) && (
          <div
            className="rounded-xl border p-2.5 text-xs"
            style={{
              backgroundColor: tokens.dangerContainer,
              borderColor: tokens.danger,
              color: tokens.danger,
            }}
          >
            {permissionDenied
              ? 'Microphone permission denied. Allow browser microphone access to record voice notes while reading.'
              : statusError}
          </div>
        )}

        <div className="border-t pt-2" style={{ borderColor: tokens.borderSubtle }}>
          {clips.length === 0 ? (
            <div className="py-2 text-xs" style={{ color: tokens.textSecondary }}>
              No voice clips for this document yet. Tap Record Clip to capture a spoken revision memo.
            </div>
          ) : (
            <div className="max-h-56 overflow-y-auto space-y-2 pr-0.5">
              {clips.map((clip) => {
                const isPlaying = playingClipId === clip.id;
                return (
                  <div
                    key={clip.id}
                    className="flex items-center gap-2 rounded-xl border px-2.5 py-1.5"
                    style={{
                      backgroundColor: tokens.surfaceSubtle,
                      borderColor: isPlaying ? tokens.accentAmber : tokens.border,
                    }}
                  >
                    <button
                      type="button"
                      data-testid={`pdf-audio-play-${clip.id}`}
                      onClick={() => onTogglePlayClip(clip)}
                      aria-label={isPlaying ? `Pause ${clip.displayName}` : `Play ${clip.displayName}`}
                      className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5"
                      style={{ color: tokens.accentAmber }}
                    >
                      {isPlaying ? <Pause className="w-4 h-4" /> : <Play className="w-4 h-4" />}
                    </button>

                    <div className="min-w-0 flex-1">
                      <div className="text-xs font-bold truncate" style={{ color: tokens.textPrimary }}>
                        {clip.displayName}
                      </div>
                      <div className="text-[11px] tabular-nums" style={{ color: tokens.textSecondary }}>
                        Duration {formatElapsedMmSs(clip.durationSeconds)}
                      </div>
                    </div>

                    <button
                      type="button"
                      data-testid={`pdf-audio-delete-${clip.id}`}
                      onClick={() => onDeleteClip(clip.id)}
                      aria-label={`Delete ${clip.displayName}`}
                      className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5"
                      style={{ color: tokens.danger }}
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
