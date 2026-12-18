import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Mic, Square } from 'lucide-react';
import { formatElapsedMmSs } from '../../types/studyDocs';
import { PDF_READER_CHARCOAL_TOKENS } from '../../theme/pdfReaderTheme';

interface PdfStudioAudioLivePillProps {
  elapsedSeconds: number;
  onOpen: () => void;
  onStop: () => void;
}

const DRAG_THRESHOLD_PX = 5;
const EDGE_MARGIN_PX = 8;

/**
 * Chunk 4H: draggable recording pill shown over the reader while the voice sheet is closed.
 * Pulsing mic + elapsed time (opens the sheet) and a Stop button. Position is clamped so the
 * pill can never leave the viewport; a drag never counts as a tap.
 */
export const PdfStudioAudioLivePill: React.FC<PdfStudioAudioLivePillProps> = ({
  elapsedSeconds,
  onOpen,
  onStop,
}) => {
  const tokens = PDF_READER_CHARCOAL_TOKENS;
  const pillRef = useRef<HTMLDivElement | null>(null);
  const [pos, setPos] = useState<{ x: number; y: number } | null>(null);
  const dragRef = useRef<{
    startX: number;
    startY: number;
    originX: number;
    originY: number;
    moved: boolean;
  } | null>(null);

  const clamp = useCallback((x: number, y: number) => {
    const el = pillRef.current;
    const w = el?.offsetWidth ?? 0;
    const h = el?.offsetHeight ?? 0;
    return {
      x: Math.min(Math.max(x, EDGE_MARGIN_PX), Math.max(EDGE_MARGIN_PX, window.innerWidth - w - EDGE_MARGIN_PX)),
      y: Math.min(Math.max(y, EDGE_MARGIN_PX), Math.max(EDGE_MARGIN_PX, window.innerHeight - h - EDGE_MARGIN_PX)),
    };
  }, []);

  // Start centred below the reader chrome.
  useEffect(() => {
    const el = pillRef.current;
    const w = el?.offsetWidth ?? 160;
    setPos(clamp((window.innerWidth - w) / 2, 96));
  }, [clamp]);

  // Keep it on screen when the window or device orientation changes.
  useEffect(() => {
    const onResize = () => setPos((p) => (p ? clamp(p.x, p.y) : p));
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, [clamp]);

  const onPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    if ((e.target as HTMLElement).closest('[data-pill-stop]')) return;
    const p = pos ?? { x: 0, y: 0 };
    dragRef.current = { startX: e.clientX, startY: e.clientY, originX: p.x, originY: p.y, moved: false };
    e.currentTarget.setPointerCapture?.(e.pointerId);
  };
  const onPointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    const d = dragRef.current;
    if (!d) return;
    const dx = e.clientX - d.startX;
    const dy = e.clientY - d.startY;
    if (!d.moved && Math.hypot(dx, dy) < DRAG_THRESHOLD_PX) return;
    d.moved = true;
    setPos(clamp(d.originX + dx, d.originY + dy));
  };
  const onPointerUp = (e: React.PointerEvent<HTMLDivElement>) => {
    const d = dragRef.current;
    dragRef.current = null;
    e.currentTarget.releasePointerCapture?.(e.pointerId);
    if (d && !d.moved) onOpen();
  };

  return (
    <div
      ref={pillRef}
      role="group"
      aria-label="Recording in progress"
      data-testid="pdf-audio-live-pill"
      onPointerDown={onPointerDown}
      onPointerMove={onPointerMove}
      onPointerUp={onPointerUp}
      onPointerCancel={() => {
        dragRef.current = null;
      }}
      className="fixed z-40 flex items-center gap-1 rounded-full pl-3 pr-1 shadow-xl select-none touch-none cursor-grab active:cursor-grabbing"
      style={{
        left: pos?.x ?? 0,
        top: pos?.y ?? 0,
        visibility: pos ? 'visible' : 'hidden',
        backgroundColor: tokens.dangerContainer,
        border: '1px solid rgba(255,255,255,0.08)',
      }}
    >
      <Mic className="w-4 h-4 animate-pulse" style={{ color: tokens.danger }} aria-hidden="true" />
      <span
        data-testid="pdf-audio-live-pill-time"
        className="text-[13px] font-bold tabular-nums px-1"
        style={{ color: tokens.danger }}
      >
        {formatElapsedMmSs(elapsedSeconds)}
      </span>
      <button
        type="button"
        data-pill-stop
        data-testid="pdf-audio-live-pill-stop"
        aria-label="Stop recording"
        onClick={onStop}
        className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-full"
        style={{ color: tokens.danger }}
      >
        <Square className="w-4 h-4 fill-current" />
      </button>
    </div>
  );
};
