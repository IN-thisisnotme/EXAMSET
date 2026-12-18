import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Bookmark, ChevronLeft, BookOpen } from 'lucide-react';
import {
  stripDocumentExtension,
  type DocumentAnnotationRecord,
  type HierarchicalBookmark,
  type StudyDocBookmarkEntry,
  type StudyDocMimeType,
  type StudyDocumentRecord,
} from '../../types/studyDocs';
import { renderStudyDocumentPage, type OpenStudyPdfHandle } from '../../utils/pdfRendererAdapter';
import type { PageRenderLruCache } from '../../utils/pageRenderCache';

interface PdfStudioPageOverviewModalProps {
  isOpen: boolean;
  document: StudyDocumentRecord;
  docBytes: Uint8Array | null;
  pdfHandle: OpenStudyPdfHandle | null;
  thumbCache: PageRenderLruCache<HTMLCanvasElement>;
  currentPage: number;
  bookmarks: StudyDocBookmarkEntry[];
  hierarchicalBookmarks: HierarchicalBookmark[];
  annotationsByPage: Map<number, DocumentAnnotationRecord>;
  onJumpToPage: (pageIndex: number) => void;
  onClose: () => void;
}

const FLEXCIL_BG = '#000000';
const FLEXCIL_SURFACE = '#1C1C1E';
const FLEXCIL_BORDER = '#2C2C2E';
const FLEXCIL_AMBER = '#F5B731';
const FLEXCIL_PRIMARY = '#F5F5F7';
const FLEXCIL_MUTED = '#8E8E93';

function hasPageAnnotations(rec: DocumentAnnotationRecord | undefined): boolean {
  if (!rec) return false;
  const ann = rec.annotations;
  return (
    ann.inkStrokes.length > 0 ||
    ann.highlights.length > 0 ||
    ann.shapes.length > 0 ||
    (ann.textMarkups?.length || 0) > 0 ||
    ann.textNotes.length > 0 ||
    (ann.canvasObjects?.length || 0) > 0 ||
    rec.masks.length > 0
  );
}

const OverviewThumbnailTile: React.FC<{
  docId: string;
  bytes: Uint8Array | null;
  mimeType: StudyDocMimeType;
  pageNumber: number;
  isCurrent: boolean;
  isBookmarked: boolean;
  hasAnnotations: boolean;
  pdfHandle: OpenStudyPdfHandle | null;
  thumbCache: PageRenderLruCache<HTMLCanvasElement>;
  onSelect: () => void;
}> = ({
  docId,
  bytes,
  mimeType,
  pageNumber,
  isCurrent,
  isBookmarked,
  hasAnnotations,
  pdfHandle,
  thumbCache,
  onSelect,
}) => {
  const hostRef = useRef<HTMLButtonElement | null>(null);
  const canvasHostRef = useRef<HTMLDivElement | null>(null);
  const [visible, setVisible] = useState(false);

  useEffect(() => {
    const el = hostRef.current;
    if (!el || typeof IntersectionObserver === 'undefined') {
      setVisible(true);
      return;
    }
    const obs = new IntersectionObserver(
      (entries) => {
        if (entries.some((e) => e.isIntersecting)) setVisible(true);
      },
      { rootMargin: '140px' }
    );
    obs.observe(el);
    return () => obs.disconnect();
  }, []);

  useEffect(() => {
    if (!visible || !bytes) return;
    const ctrl = new AbortController();
    let cancelled = false;
    renderStudyDocumentPage({
      docId: `${docId}_thumb`,
      bytes,
      mimeType,
      pageNumber,
      targetWidthPx: 220,
      cache: thumbCache,
      pdfHandle,
      signal: ctrl.signal,
    })
      .then((res) => {
        if (cancelled || ctrl.signal.aborted) return;
        const container = canvasHostRef.current;
        if (!container) return;
        const preview = window.document.createElement('canvas');
        preview.width = res.canvas.width;
        preview.height = res.canvas.height;
        preview.className = 'h-full w-full object-contain bg-white';
        preview.getContext('2d')?.drawImage(res.canvas, 0, 0);
        container.replaceChildren(preview);
      })
      .catch(() => undefined);

    return () => {
      cancelled = true;
      ctrl.abort();
    };
  }, [visible, bytes, docId, mimeType, pageNumber, pdfHandle, thumbCache]);

  return (
    <button
      ref={hostRef}
      type="button"
      data-testid={`pdf-overview-thumb-${pageNumber}`}
      onClick={onSelect}
      className="relative flex aspect-[3/4] w-full items-center justify-center overflow-hidden rounded-[4px] bg-white transition hover:opacity-95"
      style={{
        border: isCurrent ? `2.5px solid ${FLEXCIL_AMBER}` : `1px solid ${FLEXCIL_BORDER}`,
      }}
    >
      <div
        ref={canvasHostRef}
        className="flex h-full w-full items-center justify-center overflow-hidden text-xs font-semibold"
        style={{ color: FLEXCIL_MUTED }}
      >
        <span>{pageNumber + 1}</span>
      </div>

      {(isBookmarked || hasAnnotations) && (
        <span className="absolute top-1.5 right-1.5 flex items-center gap-1 rounded px-1.5 py-0.5 bg-black/60">
          {hasAnnotations && (
            <span
              className="w-1.5 h-1.5 rounded-full"
              style={{ backgroundColor: FLEXCIL_AMBER }}
            />
          )}
          {isBookmarked && (
            <Bookmark className="h-2.5 w-2.5" style={{ color: FLEXCIL_AMBER }} />
          )}
        </span>
      )}

      <span
        className="absolute bottom-2.5 left-1/2 -translate-x-1/2 rounded-md px-4 py-0.5 text-xs font-semibold tabular-nums"
        style={{ backgroundColor: 'rgba(44, 44, 46, 0.86)', color: FLEXCIL_PRIMARY }}
      >
        {pageNumber + 1}
      </span>
    </button>
  );
};

/**
 * Fullscreen Flexcil-style Page Overview Grid (`ALL` | `ANNOTATED`)
 * opened from the top command bar's grid icon.
 * Unbacked `+` blank-page insertion and batch multi-select controls are omitted per
 * the zero-dead-control rule until page-mutation APIs exist.
 */
export const PdfStudioPageOverviewModal: React.FC<PdfStudioPageOverviewModalProps> = ({
  isOpen,
  document: doc,
  docBytes,
  pdfHandle,
  thumbCache,
  currentPage,
  bookmarks,
  hierarchicalBookmarks,
  annotationsByPage,
  onJumpToPage,
  onClose,
}) => {
  const [filter, setFilter] = useState<'ALL' | 'ANNOTATED'>('ALL');

  useEffect(() => {
    setFilter('ALL');
  }, [doc.id]);

  useEffect(() => {
    if (!isOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        e.stopPropagation();
        onClose();
      }
    };
    window.addEventListener('keydown', onKeyDown, true);
    return () => window.removeEventListener('keydown', onKeyDown, true);
  }, [isOpen, onClose]);

  const bookmarkPages = useMemo(() => {
    const s = new Set<number>();
    bookmarks.forEach((b) => s.add(b.page));
    hierarchicalBookmarks.forEach((hb) => {
      if (!hb.isFolder) s.add(hb.pageNumber);
    });
    return s;
  }, [bookmarks, hierarchicalBookmarks]);

  const displayedPages = useMemo(() => {
    const total = Math.max(1, doc.pageCount);
    const list: number[] = [];
    for (let i = 0; i < total; i++) {
      if (filter === 'ALL' || hasPageAnnotations(annotationsByPage.get(i))) {
        list.push(i);
      }
    }
    return list;
  }, [doc.pageCount, annotationsByPage, filter]);

  if (!isOpen) return null;

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label={`Page overview for ${stripDocumentExtension(doc.title)}`}
      data-testid="pdf-page-overview-modal"
      className="fixed inset-0 z-[80] flex flex-col overflow-hidden"
      style={{
        backgroundColor: FLEXCIL_BG,
        color: FLEXCIL_PRIMARY,
        paddingTop: 'env(safe-area-inset-top, 0px)',
        paddingBottom: 'env(safe-area-inset-bottom, 0px)',
      }}
    >
      {/* Top Bar */}
      <div className="relative flex min-h-[52px] items-center justify-between px-3 py-1.5">
        <button
          type="button"
          data-testid="pdf-page-overview-back-btn"
          onClick={onClose}
          aria-label="Back to document"
          className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-full hover:bg-white/10 transition"
          style={{ color: FLEXCIL_PRIMARY }}
        >
          <ChevronLeft className="w-6 h-6" />
        </button>

        <h2
          className="absolute left-1/2 -translate-x-1/2 max-w-[calc(100%-190px)] truncate text-[16px] font-semibold text-center"
          style={{ color: FLEXCIL_PRIMARY }}
        >
          {stripDocumentExtension(doc.title)}
        </h2>

        <button
          type="button"
          data-testid="pdf-page-overview-close-btn"
          onClick={onClose}
          className="min-h-[44px] px-4 rounded-full border-[1.5px] text-[14px] font-semibold hover:bg-white/10 transition"
          style={{ borderColor: FLEXCIL_PRIMARY, color: FLEXCIL_PRIMARY }}
        >
          Close
        </button>
      </div>

      {/* Centered ALL / ANNOTATED Filter Tabs */}
      <div
        className="flex items-center justify-center gap-6 border-b px-4"
        style={{ borderColor: FLEXCIL_BORDER }}
      >
        {(['ALL', 'ANNOTATED'] as const).map((tab) => {
          const active = filter === tab;
          return (
            <button
              key={tab}
              type="button"
              data-testid={
                tab === 'ALL'
                  ? 'pdf-page-overview-tab-all'
                  : 'pdf-page-overview-tab-annotated'
              }
              onClick={() => setFilter(tab)}
              className="min-h-[44px] px-4 flex flex-col items-center justify-between pt-2.5 transition"
              style={{ color: active ? FLEXCIL_AMBER : FLEXCIL_MUTED }}
            >
              <span className="text-[13px] font-bold tracking-wide">{tab}</span>
              <span
                className="mt-2 h-[2.5px] rounded-full transition-colors"
                style={{
                  width: tab === 'ALL' ? 34 : 88,
                  backgroundColor: active ? FLEXCIL_AMBER : 'transparent',
                }}
              />
            </button>
          );
        })}
      </div>

      {/* Page Grid */}
      {displayedPages.length === 0 ? (
        <div className="flex-1 flex flex-col items-center justify-center gap-2.5 p-6 text-center">
          <div
            className="w-14 h-14 rounded-2xl flex items-center justify-center"
            style={{ backgroundColor: FLEXCIL_SURFACE }}
          >
            <BookOpen className="w-7 h-7" style={{ color: FLEXCIL_AMBER, opacity: 0.7 }} />
          </div>
          <div className="text-[15px] font-semibold" style={{ color: FLEXCIL_PRIMARY }}>
            No Annotated Pages Yet
          </div>
          <p className="text-[13px] max-w-xs" style={{ color: FLEXCIL_MUTED }}>
            Pages with highlights, pen notes, shapes, or study masks will appear here.
          </p>
        </div>
      ) : (
        <div className="flex-1 overflow-y-auto p-4 sm:p-5">
          <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 gap-4 sm:gap-5 max-w-6xl mx-auto">
            {displayedPages.map((pageIdx) => (
              <OverviewThumbnailTile
                key={pageIdx}
                docId={doc.id}
                bytes={docBytes}
                mimeType={doc.mimeType}
                pageNumber={pageIdx}
                isCurrent={pageIdx === currentPage}
                isBookmarked={bookmarkPages.has(pageIdx)}
                hasAnnotations={hasPageAnnotations(annotationsByPage.get(pageIdx))}
                pdfHandle={pdfHandle}
                thumbCache={thumbCache}
                onSelect={() => {
                  onJumpToPage(pageIdx);
                  onClose();
                }}
              />
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
