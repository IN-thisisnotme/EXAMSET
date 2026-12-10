import React, { useRef, useState } from 'react';
import { AlertTriangle, ChevronRight, Settings, ShieldAlert, X } from 'lucide-react';
import { formatBytesHuman, type LimitExceededDetails } from '../../types/studyDocs';

interface PdfStudioLimitModalProps {
  details: LimitExceededDetails | null;
  onDismiss: () => void;
  onOpenSettings: () => void;
  onConfirmOverride: () => void;
}

/**
 * Dismissible limit-exceeded sheet/dialog.
 * Supports Close/Cancel button AND safe right-swipe/slide-to-dismiss gesture.
 * Dismissing NEVER confirms override or mutates quota.
 */
export const PdfStudioLimitModal: React.FC<PdfStudioLimitModalProps> = ({
  details,
  onDismiss,
  onOpenSettings,
  onConfirmOverride,
}) => {
  const [dragOffsetX, setDragOffsetX] = useState(0);
  const startXRef = useRef<number | null>(null);

  if (!details) return null;

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    startXRef.current = e.clientX;
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (startXRef.current === null) return;
    const dx = Math.max(0, e.clientX - startXRef.current);
    setDragOffsetX(dx);
  };

  const handlePointerEnd = () => {
    if (dragOffsetX > 96) {
      setDragOffsetX(0);
      startXRef.current = null;
      onDismiss();
      return;
    }
    setDragOffsetX(0);
    startXRef.current = null;
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-slate-900/60 p-3 backdrop-blur-xs"
      role="dialog"
      aria-modal="true"
      aria-label="Import Limit Reached"
    >
      <div
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerEnd}
        onPointerCancel={handlePointerEnd}
        style={{
          transform: `translateX(${dragOffsetX}px)`,
          opacity: Math.max(0.35, 1 - dragOffsetX / 240),
        }}
        className="w-full max-w-md rounded-2xl border border-amber-300 bg-white p-5 shadow-2xl transition-transform dark:border-amber-700/60 dark:bg-slate-900"
      >
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-amber-100 text-amber-700 dark:bg-amber-900/40 dark:text-amber-300">
              <AlertTriangle className="h-5 w-5" />
            </div>
            <div>
              <h3 className="text-sm font-extrabold text-slate-900 dark:text-slate-100">
                Import Limit Exceeded
              </h3>
              <p className="text-[11px] text-slate-500">
                Slide right or tap Close to cancel safely
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onDismiss}
            aria-label="Close limit dialog"
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <p className="mt-3 text-xs leading-relaxed text-slate-700 dark:text-slate-300">
          {details.explanation}
        </p>

        <div className="mt-3 space-y-1.5 rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs dark:border-slate-700 dark:bg-slate-800/60">
          <div className="flex justify-between">
            <span className="text-slate-500">Selected File:</span>
            <span className="max-w-[200px] truncate font-bold text-slate-900 dark:text-slate-100">
              {details.fileName}
            </span>
          </div>
          <div className="flex justify-between">
            <span className="text-slate-500">File Size:</span>
            <span className="font-bold text-slate-900 dark:text-slate-100">
              {formatBytesHuman(details.fileSizeBytes)}
            </span>
          </div>
          <div className="flex justify-between">
            <span className="text-slate-500">Configured Per-File Cap:</span>
            <span className="font-semibold text-slate-800 dark:text-slate-200">
              {formatBytesHuman(details.configuredCapBytes)}
            </span>
          </div>
          {details.remainingMonthlyBytes !== null && (
            <div className="flex justify-between">
              <span className="text-slate-500">Monthly Allowance Remaining:</span>
              <span className="font-semibold text-amber-700 dark:text-amber-300">
                {formatBytesHuman(details.remainingMonthlyBytes)}
              </span>
            </div>
          )}
          {details.availableStorageBytes !== null && (
            <div className="flex justify-between">
              <span className="text-slate-500">Available Storage:</span>
              <span className="font-semibold text-slate-800 dark:text-slate-200">
                {formatBytesHuman(details.availableStorageBytes)}
              </span>
            </div>
          )}
        </div>

        <div className="mt-4 flex flex-col gap-2">
          <button
            type="button"
            onClick={() => {
              onDismiss();
              onOpenSettings();
            }}
            className="min-h-[44px] flex w-full items-center justify-center gap-2 rounded-xl border border-teal-600 bg-teal-50/70 px-4 text-xs font-bold text-teal-800 hover:bg-teal-100 dark:bg-teal-900/30 dark:text-teal-200"
          >
            <Settings className="h-4 w-4" />
            Adjust Policy Cap in Studio Settings
          </button>

          {details.canOneTimeOverride && (
            <button
              type="button"
              onClick={onConfirmOverride}
              className="min-h-[44px] flex w-full items-center justify-center gap-2 rounded-xl bg-amber-600 px-4 text-xs font-bold text-white hover:bg-amber-700"
            >
              <ShieldAlert className="h-4 w-4" />
              Import Anyway (One-Time Override)
            </button>
          )}

          <button
            type="button"
            onClick={onDismiss}
            className="min-h-[44px] flex w-full items-center justify-center gap-1 rounded-xl border border-slate-200 px-4 text-xs font-semibold text-slate-600 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
          >
            Close / Cancel <ChevronRight className="h-3.5 w-3.5 opacity-60" />
          </button>
        </div>
      </div>
    </div>
  );
};
