import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeftRight,
  ChevronLeft,
  ChevronRight,
  Columns2,
  Copy,
  Edit3,
  Palette,
  RotateCw,
  Rows2,
  X,
  ZoomIn,
  ZoomOut,
} from 'lucide-react';
import {
  getAppearanceSurfacePalette,
  normalizeDocumentViewerPrefs,
  normalizeRotationDegrees,
  type DocumentAnnotationRecord,
  type DocumentSession,
  type MaskTapeBox,
  type PageAnnotationsPayload,
  type PdfInteractionBehavior,
  type PdfLinkHitbox,
  type PenPresetItem,
  type ReadingAppearance,
  type SplitDirection,
  type StudioTool,
  type StudyDocumentRecord,
  cloneMaskTapeBoxes,
  clonePageAnnotationsPayload,
  createEmptyPageAnnotations,
  getTwoPageSpreadPairs,
} from '../../types/studyDocs';
import type { PageRenderLruCache, StudyDocRenderDiagnostic } from '../../utils/pageRenderCache';
import {
  buildWebRenderDiagnostic,
  openPdfDocumentHandle,
  renderStudyDocumentPage,
  StudyDocRenderError,
  type OpenStudyPdfHandle,
} from '../../utils/pdfRendererAdapter';
import { StudyDocsIdbStore } from '../../data/studyDocsIdbStore';
import { resolveTabDisplayTitle } from '../../utils/pdfWorkspaceSessions';
import { useTheme } from '../../theme/ThemeProvider';
import {
  PdfStudioAnnotationCanvas,
  type HighlightVariant,
  type ShapeVariant,
} from './PdfStudioAnnotationCanvas';
import { PdfStudioPageDiagnosticCard } from './PdfStudioDiagnosticUi';

const APPEARANCE_ORDER: ReadingAppearance[] = ['LIGHT', 'DARK', 'SEPIA', 'PAPER'];

function emptySecAnnotationRecord(docId: string, pageNumber: number): DocumentAnnotationRecord {
  return {
    id: `${docId}:${pageNumber}`,
    documentId: docId,
    pageNumber,
    annotations: createEmptyPageAnnotations(),
    masks: [],
    updatedAt: Date.now(),
  };
}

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

export const PdfStudioQuickNotesSplitPane: React.FC<{
  notesText: string;
  primaryTitle: string;
  primaryCurrentPage: number;
  hasOtherPdfTabs: boolean;
  onNotesChange: (nextText: string) => void;
  onSwitchBackToPdf: () => void;
}> = ({
  notesText,
  primaryTitle,
  primaryCurrentPage,
  hasOtherPdfTabs,
  onNotesChange,
  onSwitchBackToPdf,
}) => {
  const { colors, tokens } = useTheme();
  return (
    <div
      data-testid="pdf-split-notes-pane"
      className="h-full flex flex-col border p-3 gap-2 min-h-[260px]"
      style={{
        backgroundColor: colors.surface,
        borderColor: colors.border,
        borderRadius: `${tokens.cardRadiusPx}px`,
      }}
    >
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-1.5 text-xs font-black" style={{ color: colors.inkBold }}>
          <Edit3 className="w-3.5 h-3.5" style={{ color: colors.tealDark }} />
          <span>Quick Study Notes</span>
        </div>
        <div className="flex items-center gap-1.5">
          <button
            type="button"
            data-testid="pdf-split-notes-insert-ref-btn"
            onClick={() => {
              const stamp = `[${primaryTitle.slice(0, 22)} p.${primaryCurrentPage + 1}] `;
              const next = notesText.trim().length === 0 ? stamp : `${notesText}\n${stamp}`;
              onNotesChange(next);
            }}
            className="min-h-[34px] px-2.5 py-1 text-[11px] font-bold border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            + Ref p.{primaryCurrentPage + 1}
          </button>
          {hasOtherPdfTabs && (
            <button
              type="button"
              onClick={onSwitchBackToPdf}
              className="min-h-[34px] px-2.5 py-1 text-[11px] font-extrabold border"
              style={{
                backgroundColor: colors.tealLight,
                borderColor: colors.teal,
                color: colors.tealDark,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Open PDF Tab
            </button>
          )}
        </div>
      </div>

      <textarea
        data-testid="pdf-split-notes-input"
        value={notesText}
        onChange={(e) => onNotesChange(e.target.value)}
        placeholder="Jot structured summary points, Constitutional Articles, PYQ takeaways, or comparison notes alongside the PDF…"
        className="flex-1 w-full min-h-[200px] p-3 text-xs border resize-none"
        style={{
          backgroundColor: colors.surfaceVariant,
          borderColor: colors.border,
          color: colors.inkBold,
          borderRadius: `${tokens.controlRadiusPx}px`,
        }}
      />
    </div>
  );
};

interface PdfStudioSecondarySplitPaneProps {
  session: DocumentSession;
  document: StudyDocumentRecord;
  renderCache: PageRenderLruCache<HTMLCanvasElement>;
  activeTool: StudioTool;
  shapeVariant: ShapeVariant;
  highlightVariant: HighlightVariant;
  activeColorHex: string;
  strokeWidthNorm: number;
  activePenPreset?: PenPresetItem;
  annotationSyncVersion: number;
  interactionBehavior?: PdfInteractionBehavior;
  onUpdateSession: (
    sessionId: string,
    updater: (cur: DocumentSession) => DocumentSession,
    persist?: boolean
  ) => void;
  onDocumentAnnotationsChanged: (docId: string) => void;
  onOpenExternalUri: (uri: string) => void;
  sessionPassword?: string;
  onRequestUnlockDocument?: (docId: string, pageNumber?: number, message?: string) => void;
}

export const PdfStudioSecondarySplitPane: React.FC<PdfStudioSecondarySplitPaneProps> = ({
  session,
  document: doc,
  renderCache,
  activeTool,
  shapeVariant,
  highlightVariant,
  activeColorHex,
  strokeWidthNorm,
  activePenPreset,
  annotationSyncVersion,
  interactionBehavior,
  onUpdateSession,
  onDocumentAnnotationsChanged,
  onOpenExternalUri,
  sessionPassword,
  onRequestUnlockDocument,
}) => {
  const { colors, tokens } = useTheme();
  const stageContainerRef = useRef<HTMLDivElement | null>(null);
  const pdfHandleRef = useRef<OpenStudyPdfHandle | null>(null);
  const [paneWidthPx, setPaneWidthPx] = useState<number>(380);
  const [docBytes, setDocBytes] = useState<Uint8Array | null>(null);
  const [renderedPages, setRenderedPages] = useState<
    Record<number, { canvas: HTMLCanvasElement; width: number; height: number }>
  >({});
  const [annotationsByPage, setAnnotationsByPage] = useState<
    Map<number, DocumentAnnotationRecord>
  >(() => new Map());
  const [linksByPage, setLinksByPage] = useState<Record<number, PdfLinkHitbox[]>>({});
  const [docDiagnostic, setDocDiagnostic] = useState<StudyDocRenderDiagnostic | null>(null);
  const [pageDiagnostics, setPageDiagnostics] = useState<Record<number, StudyDocRenderDiagnostic>>({});
  const [renderingPages, setRenderingPages] = useState<Record<number, boolean>>({});
  const [retryNonce, setRetryNonce] = useState<number>(0);
  const [loadingDoc, setLoadingDoc] = useState<boolean>(true);

  const safePage = Math.max(0, Math.min(Math.max(0, doc.pageCount - 1), session.currentPage));
  const zoomScale = Math.max(0.5, Math.min(3.5, session.zoomScale || 1.0));
  const appearance = session.readingAppearance || 'LIGHT';
  const palette = getAppearanceSurfacePalette(appearance);
  const basePrefs = useMemo(() => {
    const norm = normalizeDocumentViewerPrefs(doc.viewerPrefs);
    return {
      ...norm,
      pageRotations: { ...(session.viewRotationByPage || {}) },
    };
  }, [doc.viewerPrefs, session.viewRotationByPage]);

  useEffect(() => {
    const el = stageContainerRef.current;
    if (!el || typeof ResizeObserver === 'undefined') return;
    const update = () => {
      const next = Math.max(220, Math.floor(el.clientWidth - 24));
      setPaneWidthPx((prev) => (Math.abs(prev - next) >= 4 ? next : prev));
    };
    update();
    const ro = new ResizeObserver(update);
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  // Load secondary document bytes & handle
  useEffect(() => {
    let cancelled = false;
    setLoadingDoc(true);
    setDocDiagnostic(null);
    setPageDiagnostics({});
    setRenderedPages({});
    setLinksByPage({});
    void pdfHandleRef.current?.dispose().catch(() => undefined);
    pdfHandleRef.current = null;

    const load = async () => {
      try {
        const stored = await StudyDocsIdbStore.getDocumentBlob(doc.storageRef);
        if (cancelled) return;
        if (!stored || !stored.bytes || stored.bytes.byteLength === 0) {
          setDocDiagnostic(
            buildWebRenderDiagnostic(
              new StudyDocRenderError(
                'MISSING_FILE',
                'Could not locate secondary PDF bytes in local offline storage.'
              )
            )
          );
          setLoadingDoc(false);
          return;
        }
        const safeBytes = new Uint8Array(stored.bytes);
        if (doc.mimeType === 'application/pdf') {
          const handle = await openPdfDocumentHandle(safeBytes, sessionPassword);
          if (cancelled) {
            await handle.dispose().catch(() => undefined);
            return;
          }
          pdfHandleRef.current = handle;
        }
        const annList = await StudyDocsIdbStore.getAnnotationsForDocument(doc.id);
        if (cancelled) return;
        const map = new Map<number, DocumentAnnotationRecord>();
        annList.forEach((a) => map.set(a.pageNumber, a));
        setAnnotationsByPage(map);
        setDocBytes(safeBytes);
        setLoadingDoc(false);
      } catch (err) {
        if (!cancelled) {
          setDocDiagnostic(
            buildWebRenderDiagnostic(err, {
              passwordSupplied: Boolean(sessionPassword),
              secretCandidates: [sessionPassword],
            })
          );
          setLoadingDoc(false);
        }
      }
    };

    void load();
    return () => {
      cancelled = true;
      void pdfHandleRef.current?.dispose().catch(() => undefined);
      pdfHandleRef.current = null;
    };
  }, [doc.id, doc.storageRef, doc.mimeType, sessionPassword, retryNonce]);

  // Reload annotations cleanly when Pane 1 edits the same document (Duplicate View sync)
  useEffect(() => {
    let cancelled = false;
    void StudyDocsIdbStore.getAnnotationsForDocument(doc.id).then((list) => {
      if (cancelled) return;
      const map = new Map<number, DocumentAnnotationRecord>();
      list.forEach((a) => map.set(a.pageNumber, a));
      setAnnotationsByPage(map);
    });
    return () => {
      cancelled = true;
    };
  }, [doc.id, annotationSyncVersion]);

  const targetPages = useMemo(() => {
    if (session.readingMode === 'TWO_PAGE') {
      const pairs = getTwoPageSpreadPairs(doc.pageCount);
      const pair =
        pairs.find((p) => p.leftPage === safePage || p.rightPage === safePage) ?? pairs[0];
      return pair
        ? pair.rightPage !== null
          ? [pair.leftPage, pair.rightPage]
          : [pair.leftPage]
        : [safePage];
    }
    return [safePage];
  }, [session.readingMode, doc.pageCount, safePage]);

  // Render active page(s) in secondary pane
  useEffect(() => {
    if (!docBytes || targetPages.length === 0) return;
    const controller = new AbortController();
    let cancelled = false;
    const targetWidthPx = Math.max(220, Math.round(paneWidthPx * zoomScale * 1.1));

    const run = async () => {
      for (const p of targetPages) {
        if (cancelled || controller.signal.aborted) return;
        setRenderingPages((prev) => ({ ...prev, [p]: true }));
        setPageDiagnostics((prev) => {
          if (!prev[p]) return prev;
          const next = { ...prev };
          delete next[p];
          return next;
        });
        try {
          const res = await renderStudyDocumentPage({
            docId: doc.id,
            bytes: docBytes,
            mimeType: doc.mimeType,
            pageNumber: p,
            targetWidthPx,
            cache: renderCache,
            pdfHandle: pdfHandleRef.current,
            password: sessionPassword,
            signal: controller.signal,
          });
          if (cancelled || controller.signal.aborted) return;
          setRenderedPages((prev) => ({
            ...prev,
            [p]: { canvas: res.canvas, width: res.width, height: res.height },
          }));
          if (pdfHandleRef.current && !linksByPage[p]) {
            void pdfHandleRef.current.getPageLinks(p).then((links) => {
              if (!cancelled && !controller.signal.aborted) {
                setLinksByPage((prev) => ({ ...prev, [p]: links }));
              }
            });
          }
        } catch (err) {
          if (cancelled || controller.signal.aborted) return;
          if (err instanceof StudyDocRenderError && err.code === 'CANCELLED') return;
          const diag = buildWebRenderDiagnostic(err, {
            passwordSupplied: Boolean(sessionPassword),
            pageNumber: p,
            secretCandidates: [sessionPassword],
          });
          setPageDiagnostics((prev) => ({ ...prev, [p]: diag }));
        } finally {
          if (!cancelled && !controller.signal.aborted) {
            setRenderingPages((prev) => ({ ...prev, [p]: false }));
          }
        }
      }
    };

    void run();
    return () => {
      cancelled = true;
      controller.abort();
    };
  }, [doc.id, doc.mimeType, docBytes, targetPages, paneWidthPx, zoomScale, renderCache, sessionPassword, retryNonce]);

  const persistSecondaryPage = (
    pageNumber: number,
    payload: PageAnnotationsPayload,
    masks: MaskTapeBox[]
  ) => {
    const nextRec: DocumentAnnotationRecord = {
      id: `${doc.id}:${pageNumber}`,
      documentId: doc.id,
      pageNumber,
      annotations: clonePageAnnotationsPayload(payload),
      masks: cloneMaskTapeBoxes(masks),
      updatedAt: Date.now(),
    };
    setAnnotationsByPage((prev) => {
      const next = new Map(prev);
      next.set(pageNumber, nextRec);
      return next;
    });
    void StudyDocsIdbStore.upsertPageAnnotation(nextRec).then(() => {
      onDocumentAnnotationsChanged(doc.id);
    });
  };

  const title = resolveTabDisplayTitle(session, doc);
  const slotWidth =
    session.readingMode === 'TWO_PAGE' && targetPages.length > 1
      ? Math.max(180, Math.floor((paneWidthPx - 16) / 2))
      : Math.max(200, paneWidthPx);

  return (
    <div
      data-testid="pdf-secondary-split-pane"
      className="h-full flex flex-col border overflow-hidden min-h-[300px]"
      style={{
        backgroundColor: colors.surface,
        borderColor: colors.border,
        borderRadius: `${tokens.cardRadiusPx}px`,
      }}
    >
      {/* Secondary Pane Header */}
      <div
        className="flex flex-wrap items-center gap-1 px-2.5 py-1.5 border-b text-xs"
        style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
      >
        <span
          className="font-black truncate max-w-[150px] mr-1"
          style={{ color: colors.tealDark }}
          title={title}
        >
          {title}
        </span>

        <button
          type="button"
          data-testid="pdf-secondary-prev-page-btn"
          disabled={safePage <= 0}
          onClick={() =>
            onUpdateSession(session.sessionId, (cur) => ({
              ...cur,
              currentPage: Math.max(0, safePage - 1),
            }))
          }
          aria-label="Secondary pane previous page"
          className="min-w-[32px] min-h-[32px] flex items-center justify-center border disabled:opacity-35"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.border,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <ChevronLeft className="w-3.5 h-3.5" style={{ color: colors.inkBold }} />
        </button>
        <span className="font-bold tabular-nums px-1" style={{ color: colors.inkBold }}>
          {safePage + 1}/{doc.pageCount}
        </span>
        <button
          type="button"
          data-testid="pdf-secondary-next-page-btn"
          disabled={safePage + 1 >= doc.pageCount}
          onClick={() =>
            onUpdateSession(session.sessionId, (cur) => ({
              ...cur,
              currentPage: Math.min(Math.max(0, doc.pageCount - 1), safePage + 1),
            }))
          }
          aria-label="Secondary pane next page"
          className="min-w-[32px] min-h-[32px] flex items-center justify-center border disabled:opacity-35"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.border,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <ChevronRight className="w-3.5 h-3.5" style={{ color: colors.inkBold }} />
        </button>

        <button
          type="button"
          data-testid="pdf-secondary-zoom-out-btn"
          onClick={() =>
            onUpdateSession(session.sessionId, (cur) => ({
              ...cur,
              zoomMode: 'CUSTOM',
              zoomScale: Math.max(0.5, Number((zoomScale - 0.2).toFixed(2))),
            }))
          }
          aria-label="Secondary pane zoom out"
          className="min-w-[32px] min-h-[32px] flex items-center justify-center border ml-1"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.border,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <ZoomOut className="w-3.5 h-3.5" style={{ color: colors.inkBold }} />
        </button>
        <span className="text-[11px] font-bold tabular-nums" style={{ color: colors.inkMuted }}>
          {Math.round(zoomScale * 100)}%
        </span>
        <button
          type="button"
          data-testid="pdf-secondary-zoom-in-btn"
          onClick={() =>
            onUpdateSession(session.sessionId, (cur) => ({
              ...cur,
              zoomMode: 'CUSTOM',
              zoomScale: Math.min(3.5, Number((zoomScale + 0.2).toFixed(2))),
            }))
          }
          aria-label="Secondary pane zoom in"
          className="min-w-[32px] min-h-[32px] flex items-center justify-center border"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.border,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <ZoomIn className="w-3.5 h-3.5" style={{ color: colors.inkBold }} />
        </button>

        <button
          type="button"
          onClick={() =>
            onUpdateSession(session.sessionId, (cur) => {
              const curRot = normalizeRotationDegrees(cur.viewRotationByPage[safePage] ?? 0);
              const nextRot = (curRot + 90) % 360;
              const nextMap = { ...cur.viewRotationByPage };
              if (nextRot === 0) delete nextMap[safePage];
              else nextMap[safePage] = nextRot;
              return { ...cur, viewRotationByPage: nextMap };
            })
          }
          aria-label="Rotate secondary page"
          className="min-w-[32px] min-h-[32px] flex items-center justify-center border"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.border,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <RotateCw className="w-3.5 h-3.5" style={{ color: colors.inkBold }} />
        </button>

        <button
          type="button"
          onClick={() => {
            const idx = APPEARANCE_ORDER.indexOf(appearance);
            const nextAp = APPEARANCE_ORDER[(idx + 1) % APPEARANCE_ORDER.length];
            onUpdateSession(session.sessionId, (cur) => ({
              ...cur,
              readingAppearance: nextAp,
            }));
          }}
          aria-label="Cycle secondary reading appearance"
          title={`Appearance: ${appearance}`}
          className="min-w-[32px] min-h-[32px] flex items-center justify-center border"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.border,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <Palette className="w-3.5 h-3.5" style={{ color: colors.inkBold }} />
        </button>
      </div>

      {/* Secondary Viewport */}
      <div
        ref={stageContainerRef}
        className={`flex-1 overflow-auto p-3 flex justify-center items-start min-h-[260px] max-h-[72dvh] ${palette.stageBgClass}`}
      >
        {docDiagnostic ? (
          <PdfStudioPageDiagnosticCard
            diagnostic={docDiagnostic}
            pageTagSuffix={`secondary_doc`}
            compact={true}
            onRetryRender={() => setRetryNonce((n) => n + 1)}
            onUnlockDocument={
              docDiagnostic.isUnlockable && onRequestUnlockDocument
                ? () => onRequestUnlockDocument(doc.id, safePage, docDiagnostic.message)
                : undefined
            }
          />
        ) : loadingDoc ? (
          <div className="py-12 text-xs font-bold" style={{ color: colors.muted }}>
            Rendering page {safePage + 1}…
          </div>
        ) : (
          <div className="flex flex-wrap items-start justify-center gap-3">
            {targetPages.map((p) => {
              const diag = pageDiagnostics[p];
              const rendered = renderedPages[p];
              const isRenderingPage = Boolean(renderingPages[p]);
              if (diag) {
                return (
                  <PdfStudioPageDiagnosticCard
                    key={`sec_diag_${p}`}
                    diagnostic={diag}
                    pageTagSuffix={`secondary_${p}`}
                    compact={true}
                    onRetryRender={() => setRetryNonce((n) => n + 1)}
                    onUnlockDocument={
                      diag.isUnlockable && onRequestUnlockDocument
                        ? () => onRequestUnlockDocument(doc.id, p, diag.message)
                        : undefined
                    }
                  />
                );
              }
              if (!rendered) {
                if (isRenderingPage) {
                  return (
                    <div key={`sec_loading_${p}`} className="py-12 text-xs font-bold" style={{ color: colors.muted }}>
                      Rendering page {p + 1}…
                    </div>
                  );
                }
                return (
                  <PdfStudioPageDiagnosticCard
                    key={`sec_empty_${p}`}
                    diagnostic={buildWebRenderDiagnostic(
                      new StudyDocRenderError('RENDER_FAILED', `Page ${p + 1} rendered as an empty surface.`),
                      { pageNumber: p }
                    )}
                    pageTagSuffix={`secondary_${p}`}
                    compact={true}
                    onRetryRender={() => setRetryNonce((n) => n + 1)}
                  />
                );
              }
              const pageRec = annotationsByPage.get(p) ?? emptySecAnnotationRecord(doc.id, p);
              const rot = normalizeRotationDegrees(session.viewRotationByPage[p] ?? 0);
              return (
                <PdfStudioAnnotationCanvas
                  key={`${session.sessionId}_${doc.id}_${p}`}
                  baseCanvas={rendered.canvas}
                  pageWidthPx={rendered.width}
                  pageHeightPx={rendered.height}
                  baseWidthPx={slotWidth}
                  zoomScale={zoomScale}
                  rotationDeg={rot}
                  readingAppearance={appearance}
                  brightness={session.brightness ?? 1.0}
                  contrast={session.contrast ?? 1.0}
                  linkHitboxes={linksByPage[p] || []}
                  onTriggerLink={(lnk) => {
                    if (lnk.kind === 'GOTO' && typeof lnk.pageNumber === 'number') {
                      onUpdateSession(session.sessionId, (cur) => ({
                        ...cur,
                        currentPage: Math.max(0, Math.min(doc.pageCount - 1, lnk.pageNumber!)),
                      }));
                    } else if (lnk.kind === 'URI' && lnk.uri) {
                      onOpenExternalUri(lnk.uri);
                    }
                  }}
                  onDoubleTapZoom={() => {
                    const next = zoomScale > 1.35 ? 1.0 : 1.75;
                    onUpdateSession(session.sessionId, (cur) => ({
                      ...cur,
                      zoomMode: 'CUSTOM',
                      zoomScale: next,
                    }));
                  }}
                  activeTool={activeTool}
                  shapeVariant={shapeVariant}
                  highlightVariant={highlightVariant}
                  activeColorHex={activeColorHex}
                  strokeWidthNorm={strokeWidthNorm}
                  activePenPreset={activePenPreset}
                  payload={pageRec.annotations}
                  masks={pageRec.masks}
                  viewerPrefs={basePrefs}
                  interactionBehavior={interactionBehavior}
                  onMutatePage={(nextPayload, nextMasks) =>
                    persistSecondaryPage(p, nextPayload, nextMasks)
                  }
                  onToggleMaskReveal={(maskId) => {
                    const nextMasks = pageRec.masks.map((m) =>
                      m.id === maskId ? { ...m, isRevealed: !m.isRevealed } : m
                    );
                    persistSecondaryPage(p, pageRec.annotations, nextMasks);
                  }}
                  onUpdateCoverSheet={() => undefined}
                />
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};
