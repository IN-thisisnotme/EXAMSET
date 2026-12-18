import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ChevronLeft,
  ChevronRight,
  Edit3,
  Palette,
  RotateCw,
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
  type EraserSettingsConfig,
  type GlowPenSettingsConfig,
  type MaskTapeBox,
  type PageAnnotationsPayload,
  type PdfInteractionBehavior,
  type PdfLinkHitbox,
  type PenPresetItem,
  type ReadingAppearance,
  type ShapeSettingsConfig,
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
  extractStudyDocPageTextRuns,
  openPdfDocumentHandle,
  renderStudyDocumentPage,
  StudyDocRenderError,
  type OpenStudyPdfHandle,
  type PositionedPdfTextItem,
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

export {
  PdfStudioSplitControlBar,
  PdfStudioSplitDividerHandle,
} from './PdfStudioSplitControls';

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
  eraserConfig?: EraserSettingsConfig;
  shapeConfig?: ShapeSettingsConfig;
  glowPenConfig?: GlowPenSettingsConfig;
  useStylusPressure?: boolean;
  reducedMotion?: boolean;
  activeStickerRef?: string;
  onAutoDeselectEraser?: () => void;
  finerPenThickness?: boolean;
  straightAngleCorrection?: boolean;
  maskingPenAnswerPopup?: boolean;
  referenceLinkEnabled?: boolean;
  annotationMarkerEnabled?: boolean;
  oneFingerSwipeGesture?: boolean;
  oneFingerSwipePen?: boolean;
  eraserGestureInPenMode?: boolean;
  touchAndHoldInPenMode?: boolean;
  firstPageAlone?: boolean;
  onNotify?: (message: string) => void;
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
  eraserConfig,
  shapeConfig,
  glowPenConfig,
  useStylusPressure = true,
  reducedMotion = false,
  activeStickerRef,
  onAutoDeselectEraser,
  finerPenThickness = false,
  straightAngleCorrection = true,
  maskingPenAnswerPopup = true,
  referenceLinkEnabled = true,
  annotationMarkerEnabled = true,
  oneFingerSwipeGesture = true,
  oneFingerSwipePen = false,
  eraserGestureInPenMode = false,
  touchAndHoldInPenMode = true,
  firstPageAlone = true,
  onNotify,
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
  const [pageTextRunsByPage, setPageTextRunsByPage] = useState<
    Record<number, PositionedPdfTextItem[]>
  >({});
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
    setPageTextRunsByPage({});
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
      const pairs = getTwoPageSpreadPairs(doc.pageCount, firstPageAlone);
      const pair =
        pairs.find((p) => p.leftPage === safePage || p.rightPage === safePage) ?? pairs[0];
      return pair
        ? pair.rightPage !== null
          ? [pair.leftPage, pair.rightPage]
          : [pair.leftPage]
        : [safePage];
    }
    return [safePage];
  }, [session.readingMode, doc.pageCount, safePage, firstPageAlone]);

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
          if (!pageTextRunsByPage[p]) {
            void extractStudyDocPageTextRuns({
              bytes: docBytes,
              mimeType: doc.mimeType,
              pageNumber: p,
              pdfHandle: pdfHandleRef.current,
              renderedCanvas: res.canvas,
              password: sessionPassword,
              signal: controller.signal,
            })
              .then((textRes) => {
                if (!cancelled && !controller.signal.aborted) {
                  setPageTextRunsByPage((prev) => ({ ...prev, [p]: textRes.runs }));
                }
              })
              .catch(() => undefined);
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
                  eraserConfig={eraserConfig}
                  shapeConfig={shapeConfig}
                  glowPenConfig={glowPenConfig}
                  useStylusPressure={useStylusPressure}
                  reducedMotion={reducedMotion}
                  activeStickerRef={activeStickerRef}
                  onAutoDeselectEraser={onAutoDeselectEraser}
                  finerPenThickness={finerPenThickness}
                  straightAngleCorrection={straightAngleCorrection}
                  maskingPenAnswerPopup={maskingPenAnswerPopup}
                  referenceLinkEnabled={referenceLinkEnabled}
                  annotationMarkerEnabled={annotationMarkerEnabled}
                  oneFingerSwipeGesture={oneFingerSwipeGesture}
                  oneFingerSwipePen={oneFingerSwipePen}
                  eraserGestureInPenMode={eraserGestureInPenMode}
                  touchAndHoldInPenMode={touchAndHoldInPenMode}
                  pageTextRuns={pageTextRunsByPage[p] ?? []}
                  onNotify={onNotify}
                />
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};
