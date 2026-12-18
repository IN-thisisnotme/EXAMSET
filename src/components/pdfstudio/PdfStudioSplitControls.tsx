import React, { useRef, useState } from 'react';
import {
  ArrowLeftRight,
  Columns2,
  Copy,
  Edit3,
  Rows2,
  X,
} from 'lucide-react';
import {
  type DocumentSession,
  type SplitDirection,
  type StudyDocumentRecord,
} from '../../types/studyDocs';
import { resolveTabDisplayTitle } from '../../utils/pdfWorkspaceSessions';
import { useTheme } from '../../theme/ThemeProvider';

export const PdfStudioSplitControlBar: React.FC<{
  splitDirection: SplitDirection;
  canSplitSideBySide: boolean;
  openSessions: DocumentSession[];
  activeSessionId: string | null;
  secondarySession: DocumentSession | null;
  documentsById: Map<string, StudyDocumentRecord>;
  isNotesMode: boolean;
  onToggleDirection: () => void;
  onSwapPanes: () => void;
  onSelectSecondarySession: (sessionId: string) => void;
  onDuplicatePrimaryIntoSplit: () => void;
  onSelectNotesMode: () => void;
  onExitSplit: () => void;
}> = ({
  splitDirection,
  canSplitSideBySide,
  openSessions,
  activeSessionId,
  secondarySession,
  documentsById,
  isNotesMode,
  onToggleDirection,
  onSwapPanes,
  onSelectSecondarySession,
  onDuplicatePrimaryIntoSplit,
  onSelectNotesMode,
  onExitSplit,
}) => {
  const { colors, tokens } = useTheme();
  const [menuOpen, setMenuOpen] = useState(false);

  const secondaryDoc = secondarySession ? documentsById.get(secondarySession.documentId) : undefined;
  const targetTitle = isNotesMode
    ? 'Pane 2: Quick Notes'
    : secondarySession
    ? `Pane 2: ${resolveTabDisplayTitle(secondarySession, secondaryDoc)}`
    : 'Choose Pane 2';

  const otherSessions = openSessions.filter((s) => s.sessionId !== activeSessionId);

  return (
    <div
      data-testid="pdf-split-control-bar"
      className="border overflow-visible"
      style={{
        backgroundColor: colors.surfaceVariant,
        borderColor: colors.teal,
        borderRadius: `${tokens.controlRadiusPx}px`,
      }}
    >
      <div className="flex flex-wrap items-center gap-1.5 px-2.5 py-1.5">
        <span
          className="px-2 py-0.5 text-[10px] font-black tracking-wide"
          style={{
            backgroundColor: colors.tealLight,
            color: colors.tealDark,
            borderRadius: `${tokens.pillRadiusPx}px`,
          }}
        >
          SPLIT
        </span>

        <div className="relative">
          <button
            type="button"
            data-testid="pdf-split-target-btn"
            onClick={() => setMenuOpen((v) => !v)}
            className="min-h-[36px] px-2.5 py-1 text-xs font-bold border max-w-[230px] truncate"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            {targetTitle}
          </button>

          {menuOpen && (
            <div
              role="menu"
              className="absolute left-0 top-full mt-1 z-50 w-64 py-1 border shadow-2xl text-xs"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                borderRadius: `${tokens.cardRadiusPx}px`,
                color: colors.inkBold,
              }}
            >
              <button
                type="button"
                role="menuitem"
                data-testid="pdf-split-pick-notes"
                onClick={() => {
                  setMenuOpen(false);
                  onSelectNotesMode();
                }}
                className="w-full px-3 py-2 flex items-center gap-2 text-left font-bold hover:opacity-85"
              >
                <Edit3 className="w-3.5 h-3.5" style={{ color: colors.teal }} />
                <span>Quick Study Notes</span>
              </button>
              <button
                type="button"
                role="menuitem"
                data-testid="pdf-split-pick-duplicate"
                onClick={() => {
                  setMenuOpen(false);
                  onDuplicatePrimaryIntoSplit();
                }}
                className="w-full px-3 py-2 flex items-center gap-2 text-left font-bold hover:opacity-85"
              >
                <Copy className="w-3.5 h-3.5" style={{ color: colors.teal }} />
                <span>Duplicate Active PDF View</span>
              </button>
              {otherSessions.length > 0 && (
                <div className="my-1 border-t" style={{ borderColor: colors.borderLight }} />
              )}
              {otherSessions.map((sess) => {
                const doc = documentsById.get(sess.documentId);
                const lbl = resolveTabDisplayTitle(sess, doc);
                return (
                  <button
                    key={sess.sessionId}
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      setMenuOpen(false);
                      onSelectSecondarySession(sess.sessionId);
                    }}
                    className="w-full px-3 py-2 text-left font-semibold truncate hover:opacity-85"
                  >
                    {lbl} (p.{sess.currentPage + 1})
                  </button>
                );
              })}
            </div>
          )}
        </div>

        <button
          type="button"
          data-testid="pdf-split-direction-btn"
          onClick={onToggleDirection}
          aria-label={
            splitDirection === 'VERTICAL'
              ? 'Switch to top and bottom split'
              : 'Switch to side-by-side split'
          }
          title={splitDirection === 'VERTICAL' ? 'Top / Bottom Split' : 'Side-by-Side Split'}
          className="min-w-[36px] min-h-[36px] px-2 flex items-center gap-1 text-xs font-bold border"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.border,
            color: colors.inkBold,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          {splitDirection === 'VERTICAL' ? (
            <Rows2 className="w-3.5 h-3.5" />
          ) : (
            <Columns2 className="w-3.5 h-3.5" />
          )}
          <span className="hidden sm:inline">
            {splitDirection === 'VERTICAL' ? 'Stack' : 'Side'}
          </span>
        </button>

        <button
          type="button"
          data-testid="pdf-split-swap-btn"
          disabled={isNotesMode || !secondarySession}
          onClick={onSwapPanes}
          aria-label="Swap split panes"
          title="Swap panes"
          className="min-w-[36px] min-h-[36px] px-2 flex items-center gap-1 text-xs font-bold border disabled:opacity-40"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.border,
            color: colors.inkBold,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <ArrowLeftRight className="w-3.5 h-3.5" />
          <span className="hidden sm:inline">Swap</span>
        </button>

        <button
          type="button"
          data-testid="pdf-split-exit-btn"
          onClick={onExitSplit}
          className="ml-auto min-h-[36px] px-2.5 py-1 text-xs font-extrabold border flex items-center gap-1"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.red,
            color: colors.red,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <X className="w-3.5 h-3.5" />
          <span>Exit Split</span>
        </button>
      </div>

      {splitDirection === 'VERTICAL' && !canSplitSideBySide && (
        <div
          className="flex items-center justify-between gap-2 px-3 py-1.5 border-t text-[11px]"
          style={{ backgroundColor: colors.amberLight, borderColor: colors.amber }}
        >
          <span className="font-semibold" style={{ color: colors.amber }}>
            Narrow screen: stacked split is easier to read.
          </span>
          <button
            type="button"
            onClick={onToggleDirection}
            className="font-extrabold underline shrink-0"
            style={{ color: colors.tealDark }}
          >
            Stack Now
          </button>
        </div>
      )}
    </div>
  );
};

export const PdfStudioSplitDividerHandle: React.FC<{
  direction: SplitDirection;
  currentRatio: number;
  containerRef: React.RefObject<HTMLDivElement | null>;
  onRatioChange: (nextRatio: number) => void;
}> = ({ direction, currentRatio, containerRef, onRatioChange }) => {
  const { colors } = useTheme();
  const draggingRef = useRef(false);

  const updateFromPointer = (clientX: number, clientY: number) => {
    const el = containerRef.current;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const raw =
      direction === 'VERTICAL'
        ? (clientX - rect.left) / Math.max(200, rect.width)
        : (clientY - rect.top) / Math.max(200, rect.height);
    onRatioChange(Math.min(0.75, Math.max(0.25, Number(raw.toFixed(3)))));
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLDivElement>) => {
    const step = 0.04;
    if (
      (direction === 'VERTICAL' && e.key === 'ArrowLeft') ||
      (direction === 'HORIZONTAL' && e.key === 'ArrowUp')
    ) {
      e.preventDefault();
      onRatioChange(Math.max(0.25, Number((currentRatio - step).toFixed(3))));
    } else if (
      (direction === 'VERTICAL' && e.key === 'ArrowRight') ||
      (direction === 'HORIZONTAL' && e.key === 'ArrowDown')
    ) {
      e.preventDefault();
      onRatioChange(Math.min(0.75, Number((currentRatio + step).toFixed(3))));
    }
  };

  return (
    <div
      role="separator"
      tabIndex={0}
      aria-orientation={direction === 'VERTICAL' ? 'vertical' : 'horizontal'}
      aria-label="Resize split panes"
      aria-valuemin={25}
      aria-valuemax={75}
      aria-valuenow={Math.round(currentRatio * 100)}
      data-testid="pdf-split-divider"
      onKeyDown={handleKeyDown}
      onPointerDown={(e) => {
        draggingRef.current = true;
        e.currentTarget.setPointerCapture(e.pointerId);
        updateFromPointer(e.clientX, e.clientY);
      }}
      onPointerMove={(e) => {
        if (!draggingRef.current) return;
        updateFromPointer(e.clientX, e.clientY);
      }}
      onPointerUp={() => {
        draggingRef.current = false;
      }}
      onPointerCancel={() => {
        draggingRef.current = false;
      }}
      className={
        direction === 'VERTICAL'
          ? 'w-3.5 shrink-0 cursor-col-resize flex items-center justify-center rounded select-none'
          : 'h-3.5 shrink-0 cursor-row-resize flex items-center justify-center rounded select-none'
      }
      style={{ backgroundColor: colors.surfaceVariant, touchAction: 'none' }}
      title="Drag to resize split panes"
    >
      <span
        className={direction === 'VERTICAL' ? 'w-1 h-10 rounded-full' : 'h-1 w-10 rounded-full'}
        style={{ backgroundColor: colors.teal }}
      />
    </div>
  );
};
