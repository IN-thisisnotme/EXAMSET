import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Bookmark,
  ChevronDown,
  Clock,
  Edit3,
  History,
  Image as ImageIcon,
  LayoutGrid,
  Link2,
  List,
  Plus,
  Search,
  Spline,
  Trash2,
  Type,
  X,
} from 'lucide-react';
import type {
  DocumentAnnotationRecord,
  DocumentOutlineNode,
  HierarchicalBookmark,
  PdfLinkHitbox,
  ReadingHistoryEntry,
  StudyDocBookmarkEntry,
  StudyDocMimeType,
  StudyDocSearchMatch,
  StudyDocumentRecord,
} from '../../types/studyDocs';
import { renderStudyDocumentPage, type OpenStudyPdfHandle } from '../../utils/pdfRendererAdapter';
import type { PageRenderLruCache } from '../../utils/pageRenderCache';
import { loadCachedCanvasImageElement } from '../../utils/studyDocImageAssets';
import { PdfStudioHierarchicalBookmarksPane } from './PdfStudioBookmarksComponents';
import {
  INSPECTOR_PHONE_MEDIA_QUERY,
  INSPECTOR_SHEET_MAX_WIDTH_PX,
  clampSheetDrag,
  isPhoneInspectorWidth,
  keyboardInsetPx,
  shouldCloseOnSwipe,
} from '../../utils/pdfStudioInspectorSheet';

export type NavDrawerTab = 'SEARCH' | 'PAGES' | 'OUTLINE' | 'BOOKMARKS' | 'NOTES' | 'HISTORY';

type AnnotationsSubTab = 'ALL' | 'ANNOTATIONS' | 'MASKINGS' | 'LINKS';

type SidebarAnnotationItem =
  | { kind: 'DRAWING'; pageIndex: number; key: string; strokeCount: number }
  | { kind: 'TEXT'; pageIndex: number; key: string; snippet: string }
  | { kind: 'IMAGE'; pageIndex: number; key: string; title: string; assetRef: string }
  | { kind: 'MASKING'; pageIndex: number; key: string; label: string }
  | {
      kind: 'LINK';
      pageIndex: number;
      key: string;
      label: string;
      targetPage?: number;
      externalUri?: string;
    };

const FLEXCIL_BG = '#141416';
const FLEXCIL_SURFACE = '#1C1C1E';
const FLEXCIL_INPUT_BG = '#0A0A0C';
const FLEXCIL_BORDER = '#2C2C2E';
const FLEXCIL_AMBER = '#F5B731';
const FLEXCIL_PRIMARY = '#F5F5F7';
const FLEXCIL_MUTED = '#8E8E93';
const FLEXCIL_DANGER = '#FF453A';

interface PdfStudioNavDrawerProps {
  isOpen: boolean;
  onClose: () => void;
  document: StudyDocumentRecord;
  docBytes: Uint8Array | null;
  pdfHandle: OpenStudyPdfHandle | null;
  thumbCache: PageRenderLruCache<HTMLCanvasElement>;
  currentPage: number;
  bookmarks: StudyDocBookmarkEntry[];
  hierarchicalBookmarks: HierarchicalBookmark[];
  embeddedOutline: DocumentOutlineNode[];
  customOutline: DocumentOutlineNode[];
  annotationsByPage: Map<number, DocumentAnnotationRecord>;
  linksByPage?: Record<number, PdfLinkHitbox[]>;
  readingHistory: ReadingHistoryEntry[];
  onJumpToPage: (pageIndex: number) => void;
  onOpenDocumentHistoryItem: (entry: ReadingHistoryEntry) => void;
  onClearReadingHistory: () => void;
  onAddCustomOutline: (
    title: string,
    pageNumber: number,
    level?: number,
    parentId?: string | null
  ) => void;
  onRenameCustomOutline: (nodeId: string, title: string) => void;
  onDeleteCustomOutline: (nodeId: string) => void;
  onCreateHierarchicalBookmark: (isFolder: boolean, parentId: string | null) => void;
  onEditHierarchicalBookmark: (item: HierarchicalBookmark) => void;
  onDeleteHierarchicalBookmark: (bookmarkId: string, deleteChildren: boolean) => void;
  onExportBookmarksJson: () => void;
  onExportBookmarksMarkdown: () => void;
  onOpenBookmarkImport: () => void;
  onOpenAnnotationsFilter: () => void;
  onOpenSearchPanel: () => void;
  onClearAllAnnotations?: () => void;
  onOpenExternalUri?: (uri: string) => void;
  searchQuery?: string;
  onSearchQueryChange?: (q: string) => void;
  searchResults?: StudyDocSearchMatch[];
  searching?: boolean;
  onRunSearch?: (query?: string) => void;
  onSelectSearchMatch?: (index: number) => void;
  requestedTab?: NavDrawerTab | null;
  onClearRequestedTab?: () => void;
  sessionKey?: string;
  returnFocusRef?: React.RefObject<HTMLElement>;
}

const PageThumbnailCard: React.FC<{
  docId: string;
  bytes: Uint8Array | null;
  mimeType: StudyDocMimeType;
  pageNumber: number;
  isActive: boolean;
  isBookmarked: boolean;
  annCount: number;
  viewMode: 'GRID' | 'LIST';
  pdfHandle: OpenStudyPdfHandle | null;
  thumbCache: PageRenderLruCache<HTMLCanvasElement>;
  onSelect: () => void;
}> = ({
  docId,
  bytes,
  mimeType,
  pageNumber,
  isActive,
  isBookmarked,
  annCount,
  viewMode,
  pdfHandle,
  thumbCache,
  onSelect,
}) => {
  const hostRef = useRef<HTMLDivElement | null>(null);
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
      { rootMargin: '120px' }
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
      targetWidthPx: viewMode === 'GRID' ? 200 : 120,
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
        preview.className = 'h-full w-full object-contain rounded bg-white';
        preview.getContext('2d')?.drawImage(res.canvas, 0, 0);
        container.replaceChildren(preview);
      })
      .catch(() => undefined);

    return () => {
      cancelled = true;
      ctrl.abort();
    };
  }, [visible, bytes, docId, mimeType, pageNumber, viewMode, pdfHandle, thumbCache]);

  if (viewMode === 'LIST') {
    return (
      <button
        ref={hostRef as unknown as React.RefObject<HTMLButtonElement>}
        type="button"
        onClick={onSelect}
        className="flex w-full items-center gap-2.5 rounded-lg border p-2 text-left transition min-h-[48px]"
        style={{
          backgroundColor: isActive ? 'rgba(245, 183, 49, 0.14)' : FLEXCIL_SURFACE,
          borderColor: isActive ? FLEXCIL_AMBER : FLEXCIL_BORDER,
        }}
      >
        <div
          ref={canvasHostRef}
          className="flex h-12 w-9 shrink-0 items-center justify-center overflow-hidden rounded border text-[10px] font-bold"
          style={{
            backgroundColor: '#FFFFFF',
            borderColor: FLEXCIL_BORDER,
            color: FLEXCIL_MUTED,
          }}
        >
          {pageNumber + 1}
        </div>
        <div className="min-w-0 flex-1">
          <div
            className="flex items-center gap-1.5 text-xs font-semibold"
            style={{ color: isActive ? FLEXCIL_AMBER : FLEXCIL_PRIMARY }}
          >
            <span>Page {pageNumber + 1}</span>
            {isBookmarked && (
              <Bookmark className="h-3.5 w-3.5" style={{ color: FLEXCIL_AMBER }} />
            )}
          </div>
          {annCount > 0 && (
            <div className="text-[10px] font-medium" style={{ color: FLEXCIL_MUTED }}>
              {annCount} annotation{annCount === 1 ? '' : 's'}
            </div>
          )}
        </div>
      </button>
    );
  }

  return (
    <button
      ref={hostRef as unknown as React.RefObject<HTMLButtonElement>}
      type="button"
      onClick={onSelect}
      className="group relative flex aspect-[3/4] w-full items-center justify-center overflow-hidden rounded-md transition"
      style={{
        backgroundColor: '#FFFFFF',
        border: isActive ? `2.5px solid ${FLEXCIL_AMBER}` : `1px solid ${FLEXCIL_BORDER}`,
      }}
    >
      <div
        ref={canvasHostRef}
        className="flex h-full w-full items-center justify-center overflow-hidden text-xs font-bold"
        style={{ color: FLEXCIL_MUTED }}
      >
        <span>{pageNumber + 1}</span>
      </div>

      {(isBookmarked || annCount > 0) && (
        <span className="absolute top-1.5 right-1.5 flex items-center gap-1 rounded px-1.5 py-0.5 bg-black/60">
          {annCount > 0 && (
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

      {/* Flexcil dark translucent bottom page badge */}
      <span
        className="absolute bottom-2 left-1/2 -translate-x-1/2 flex items-center gap-1 rounded-md px-2.5 py-0.5 text-[11px] font-semibold"
        style={{ backgroundColor: 'rgba(44, 44, 46, 0.85)', color: FLEXCIL_PRIMARY }}
      >
        <span>{pageNumber + 1}</span>
        <ChevronDown className="h-3 w-3" />
      </span>
    </button>
  );
};

const SidebarImagePreview: React.FC<{ assetRef: string; alt: string }> = ({ assetRef, alt }) => {
  const [src, setSrc] = useState<string | null>(null);
  useEffect(() => {
    let active = true;
    if (!assetRef) return;
    void loadCachedCanvasImageElement(assetRef).then((img) => {
      if (active && img?.src) setSrc(img.src);
    });
    return () => {
      active = false;
    };
  }, [assetRef]);
  if (!src) return null;
  return (
    <img
      src={src}
      alt={alt}
      className="mt-1 h-12 w-16 rounded object-cover border"
      style={{ borderColor: FLEXCIL_BORDER }}
    />
  );
};

export const PdfStudioNavDrawer: React.FC<PdfStudioNavDrawerProps> = ({
  isOpen,
  onClose,
  document: doc,
  docBytes,
  pdfHandle,
  thumbCache,
  currentPage,
  bookmarks,
  hierarchicalBookmarks,
  embeddedOutline,
  customOutline,
  annotationsByPage,
  linksByPage = {},
  readingHistory,
  onJumpToPage,
  onOpenDocumentHistoryItem,
  onClearReadingHistory,
  onAddCustomOutline,
  onRenameCustomOutline,
  onDeleteCustomOutline,
  onCreateHierarchicalBookmark,
  onEditHierarchicalBookmark,
  onDeleteHierarchicalBookmark,
  onExportBookmarksJson,
  onExportBookmarksMarkdown,
  onOpenBookmarkImport,
  onOpenSearchPanel,
  onClearAllAnnotations,
  onOpenExternalUri,
  searchQuery = '',
  onSearchQueryChange,
  searchResults = [],
  searching = false,
  onRunSearch,
  onSelectSearchMatch,
  requestedTab,
  onClearRequestedTab,
  sessionKey,
  returnFocusRef,
}) => {
  const effectiveSessionKey = sessionKey || doc.id;
  const [tab, setTab] = useState<Exclude<NavDrawerTab, 'HISTORY'>>('PAGES');
  const [showHistoryInPages, setShowHistoryInPages] = useState(false);
  const [pagesLayout, setPagesLayout] = useState<'GRID' | 'LIST'>('GRID');
  const [pageJumpDraft, setPageJumpDraft] = useState<string>(() => String(currentPage + 1));
  const [annotationsFilter, setAnnotationsFilter] = useState<AnnotationsSubTab>('ALL');
  const [showOutlineComposer, setShowOutlineComposer] = useState(false);
  const [newChapterTitle, setNewChapterTitle] = useState('');
  const [editingNodeId, setEditingNodeId] = useState<string | null>(null);
  const [editingTitle, setEditingTitle] = useState('');
  const [addingSubParentId, setAddingSubParentId] = useState<string | null>(null);
  const [subChapterTitle, setSubChapterTitle] = useState('');
  const [confirmClearAll, setConfirmClearAll] = useState(false);

  // 4B-2c (Web): below 720 css px the inspector is a bottom sheet; wider viewports keep the sidebar.
  const [isPhoneSheet, setIsPhoneSheet] = useState<boolean>(() =>
    typeof window !== 'undefined' ? isPhoneInspectorWidth(window.innerWidth) : false
  );
  const [sheetDragY, setSheetDragY] = useState(0);
  const [sheetDragging, setSheetDragging] = useState(false);
  const [keyboardInset, setKeyboardInset] = useState(0);
  const dragStartRef = useRef<{ y: number; t: number; pointerId: number } | null>(null);

  const asideRef = useRef<HTMLElement | null>(null);
  const closeBtnRef = useRef<HTMLButtonElement | null>(null);
  const previousFocusRef = useRef<HTMLElement | null>(null);
  const wasOpenRef = useRef<boolean>(false);
  const onCloseRef = useRef(onClose);
  onCloseRef.current = onClose;

  useEffect(() => {
    setPageJumpDraft(String(currentPage + 1));
  }, [currentPage, effectiveSessionKey]);

  useEffect(() => {
    setEditingNodeId(null);
    setEditingTitle('');
    setAddingSubParentId(null);
    setSubChapterTitle('');
    setNewChapterTitle('');
    setShowOutlineComposer(false);
    setShowHistoryInPages(false);
    setConfirmClearAll(false);
    if (!requestedTab) {
      setTab('PAGES');
    }
  }, [effectiveSessionKey]);

  useEffect(() => {
    if (requestedTab) {
      if (requestedTab === 'HISTORY') {
        setTab('PAGES');
        setShowHistoryInPages(true);
      } else {
        setTab(requestedTab);
        setShowHistoryInPages(false);
      }
      onClearRequestedTab?.();
    }
  }, [requestedTab, onClearRequestedTab]);

  useEffect(() => {
    if (isOpen && !wasOpenRef.current) {
      const active = window.document.activeElement;
      if (active instanceof HTMLElement && (!asideRef.current || !asideRef.current.contains(active))) {
        previousFocusRef.current = active;
      }
      requestAnimationFrame(() => {
        if (asideRef.current) {
          closeBtnRef.current?.focus();
        }
      });
    } else if (!isOpen && wasOpenRef.current) {
      const candidate =
        returnFocusRef?.current && window.document.contains(returnFocusRef.current)
          ? returnFocusRef.current
          : previousFocusRef.current && window.document.contains(previousFocusRef.current)
          ? previousFocusRef.current
          : null;
      previousFocusRef.current = null;
      if (candidate) {
        requestAnimationFrame(() => candidate.focus());
      }
    }
    wasOpenRef.current = isOpen;
  }, [isOpen, returnFocusRef]);

  useEffect(() => {
    if (!isOpen) return;
    const handleKeyDown = (e: KeyboardEvent) => {
      const aside = asideRef.current;
      if (!aside) return;
      if (e.key === 'Escape') {
        e.preventDefault();
        e.stopPropagation();
        if (confirmClearAll) {
          setConfirmClearAll(false);
        } else {
          onCloseRef.current();
        }
        return;
      }
      if (e.key !== 'Tab') return;
      const focusable = Array.from(
        aside.querySelectorAll<HTMLElement>(
          'button:not([disabled]), [href], input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])'
        )
      ).filter((el) => el.offsetParent !== null || el === window.document.activeElement);
      if (focusable.length === 0) return;
      const first = focusable[0];
      const last = focusable[focusable.length - 1];
      const active = window.document.activeElement as HTMLElement | null;
      if (e.shiftKey) {
        if (!active || !aside.contains(active) || active === first) {
          e.preventDefault();
          last.focus();
        }
      } else if (!active || !aside.contains(active) || active === last) {
        e.preventDefault();
        first.focus();
      }
    };
    window.addEventListener('keydown', handleKeyDown, true);
    return () => window.removeEventListener('keydown', handleKeyDown, true);
  }, [isOpen, confirmClearAll]);

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const sync = () => setIsPhoneSheet(isPhoneInspectorWidth(window.innerWidth));
    sync();
    const mql =
      typeof window.matchMedia === 'function' ? window.matchMedia(INSPECTOR_PHONE_MEDIA_QUERY) : null;
    if (mql) {
      if (typeof mql.addEventListener === 'function') mql.addEventListener('change', sync);
      else mql.addListener?.(sync);
    }
    window.addEventListener('resize', sync);
    return () => {
      if (mql) {
        if (typeof mql.removeEventListener === 'function') mql.removeEventListener('change', sync);
        else mql.removeListener?.(sync);
      }
      window.removeEventListener('resize', sync);
    };
  }, []);

  // Keep the sheet above the on-screen keyboard (search / outline title inputs).
  useEffect(() => {
    if (!isOpen || !isPhoneSheet) {
      setKeyboardInset(0);
      return;
    }
    const vv = typeof window !== 'undefined' ? window.visualViewport : null;
    if (!vv) return;
    const update = () =>
      setKeyboardInset(keyboardInsetPx(window.innerHeight, vv.height, vv.offsetTop));
    update();
    vv.addEventListener('resize', update);
    vv.addEventListener('scroll', update);
    return () => {
      vv.removeEventListener('resize', update);
      vv.removeEventListener('scroll', update);
      setKeyboardInset(0);
    };
  }, [isOpen, isPhoneSheet]);

  // A reopened sheet always starts un-dragged.
  useEffect(() => {
    if (!isOpen) {
      dragStartRef.current = null;
      setSheetDragY(0);
      setSheetDragging(false);
    }
  }, [isOpen]);

  const handleSheetPointerDown = (e: React.PointerEvent<HTMLElement>) => {
    if (!isPhoneSheet || (e.pointerType === 'mouse' && e.button !== 0)) return;
    // Taps on the close button must stay taps.
    if ((e.target as HTMLElement).closest('button')) return;
    dragStartRef.current = { y: e.clientY, t: e.timeStamp, pointerId: e.pointerId };
    setSheetDragging(true);
    try {
      e.currentTarget.setPointerCapture(e.pointerId);
    } catch {
      /* pointer capture is optional */
    }
  };

  const handleSheetPointerMove = (e: React.PointerEvent<HTMLElement>) => {
    const start = dragStartRef.current;
    if (!start || start.pointerId !== e.pointerId) return;
    setSheetDragY(clampSheetDrag(e.clientY - start.y));
  };

  const endSheetDrag = (e: React.PointerEvent<HTMLElement>, cancelled: boolean) => {
    const start = dragStartRef.current;
    if (!start || start.pointerId !== e.pointerId) return;
    dragStartRef.current = null;
    const dy = clampSheetDrag(e.clientY - start.y);
    setSheetDragging(false);
    setSheetDragY(0);
    if (!cancelled && shouldCloseOnSwipe(dy, e.timeStamp - start.t)) {
      onCloseRef.current();
    }
  };

  const groupedAnnotations = useMemo(() => {
    const pageKeys = new Set<number>();
    annotationsByPage.forEach((_, p) => pageKeys.add(p));
    Object.keys(linksByPage).forEach((k) => {
      const n = Number(k);
      if (Number.isFinite(n) && (linksByPage[n]?.length ?? 0) > 0) pageKeys.add(n);
    });
    const sortedPages = Array.from(pageKeys).sort((a, b) => a - b);
    const out: Array<{ pageIndex: number; items: SidebarAnnotationItem[] }> = [];

    for (const p of sortedPages) {
      const rec = annotationsByPage.get(p);
      const links = linksByPage[p] || [];
      const items: SidebarAnnotationItem[] = [];

      if (rec) {
        const ann = rec.annotations;
        const objects = ann.canvasObjects || [];
        const drawCount =
          ann.inkStrokes.length +
          ann.highlights.length +
          ann.shapes.length +
          (ann.textMarkups?.length || 0) +
          objects.filter(
            (o) => o.kind !== 'TEXT_BOX' && o.kind !== 'IMAGE_SNIPPET' && o.kind !== 'STICKER'
          ).length;

        if (annotationsFilter === 'ALL' || annotationsFilter === 'ANNOTATIONS') {
          if (drawCount > 0) {
            items.push({ kind: 'DRAWING', pageIndex: p, key: `draw_${p}`, strokeCount: drawCount });
          }
          ann.textNotes.forEach((n) => {
            items.push({ kind: 'TEXT', pageIndex: p, key: `note_${n.id}`, snippet: n.text.trim() });
          });
          objects.forEach((o) => {
            if (o.kind === 'TEXT_BOX') {
              items.push({
                kind: 'TEXT',
                pageIndex: p,
                key: `tb_${o.id}`,
                snippet: (o.text || '').trim(),
              });
            } else if (o.kind === 'IMAGE_SNIPPET' || o.kind === 'STICKER') {
              items.push({
                kind: 'IMAGE',
                pageIndex: p,
                key: `img_${o.id}`,
                title: o.kind === 'STICKER' ? 'Sticker' : 'Image',
                assetRef: o.assetRef || '',
              });
            }
          });
        }

        if (annotationsFilter === 'ALL' || annotationsFilter === 'MASKINGS') {
          rec.masks.forEach((m) => {
            items.push({
              kind: 'MASKING',
              pageIndex: p,
              key: `mask_${m.id}`,
              label: m.label?.trim() || 'Drawing masking',
            });
          });
        }
      }

      if (annotationsFilter === 'ALL' || annotationsFilter === 'LINKS') {
        links.forEach((lnk, idx) => {
          const targetPage =
            lnk.kind === 'GOTO' && typeof lnk.pageNumber === 'number'
              ? lnk.pageNumber
              : undefined;
          const externalUri = lnk.kind === 'URI' ? lnk.uri?.trim() || undefined : undefined;
          const label =
            lnk.label?.trim() ||
            (typeof targetPage === 'number'
              ? `Link to Page ${targetPage + 1}`
              : externalUri || 'Document Link');
          items.push({
            kind: 'LINK',
            pageIndex: p,
            key: `link_${p}_${idx}`,
            label,
            targetPage,
            externalUri,
          });
        });
      }

      if (items.length > 0) out.push({ pageIndex: p, items });
    }
    return out;
  }, [annotationsByPage, linksByPage, annotationsFilter]);

  const totalClearableCount = useMemo(() => {
    let total = 0;
    annotationsByPage.forEach((rec) => {
      total +=
        rec.annotations.highlights.length +
        rec.annotations.inkStrokes.length +
        rec.annotations.textNotes.length +
        rec.annotations.shapes.length +
        (rec.annotations.textMarkups?.length || 0) +
        (rec.annotations.canvasObjects?.length || 0) +
        rec.masks.length;
    });
    return total;
  }, [annotationsByPage]);

  if (!isOpen) return null;

  const bookmarkedSet = new Set([
    ...bookmarks.map((b) => b.page),
    ...hierarchicalBookmarks.filter((b) => !b.isFolder).map((b) => b.pageNumber),
  ]);

  const countAnnotations = (pageIdx: number): number => {
    const rec = annotationsByPage.get(pageIdx);
    if (!rec) return 0;
    return (
      rec.annotations.highlights.length +
      rec.annotations.inkStrokes.length +
      rec.annotations.textNotes.length +
      rec.annotations.shapes.length +
      (rec.annotations.canvasObjects?.length || 0) +
      rec.masks.length
    );
  };

  const tabTitles: Record<Exclude<NavDrawerTab, 'HISTORY'>, string> = {
    SEARCH: 'Search',
    PAGES: 'Page Navigation',
    OUTLINE: 'Outlines',
    BOOKMARKS: 'Bookmarks',
    NOTES: 'Annotations',
  };

  const renderOutlineItems = (nodes: DocumentOutlineNode[]) =>
    nodes.map((node) => (
      <div key={node.id} style={{ paddingLeft: `${node.level * 10}px` }} className="space-y-1">
        <div
          className="flex items-center justify-between gap-1 rounded-lg border px-2.5 py-2 text-xs min-h-[44px]"
          style={{
            backgroundColor: node.pageNumber === currentPage ? 'rgba(245, 183, 49, 0.14)' : FLEXCIL_SURFACE,
            borderColor: node.pageNumber === currentPage ? FLEXCIL_AMBER : FLEXCIL_BORDER,
          }}
        >
          {editingNodeId === node.id ? (
            <div className="flex flex-1 items-center gap-1">
              <input
                type="text"
                value={editingTitle}
                onChange={(e) => setEditingTitle(e.target.value)}
                className="flex-1 rounded border px-2 py-1 text-xs"
                style={{
                  backgroundColor: FLEXCIL_INPUT_BG,
                  borderColor: FLEXCIL_AMBER,
                  color: FLEXCIL_PRIMARY,
                }}
              />
              <button
                type="button"
                onClick={() => {
                  onRenameCustomOutline(node.id, editingTitle);
                  setEditingNodeId(null);
                }}
                className="rounded px-2.5 py-1 text-[11px] font-bold"
                style={{ backgroundColor: FLEXCIL_AMBER, color: '#111111' }}
              >
                Save
              </button>
            </div>
          ) : (
            <button
              type="button"
              onClick={() => {
                onJumpToPage(node.pageNumber);
                onClose();
              }}
              className="flex min-w-0 flex-1 items-center justify-between gap-2 text-left"
            >
              <span className="truncate font-medium" style={{ color: FLEXCIL_PRIMARY }}>
                {node.title}
              </span>
              <span
                className="shrink-0 rounded px-1.5 py-0.5 text-[10px] font-semibold tabular-nums"
                style={{ backgroundColor: FLEXCIL_INPUT_BG, color: FLEXCIL_AMBER }}
              >
                p.{node.pageNumber + 1}
              </span>
            </button>
          )}
          {node.isCustom && editingNodeId !== node.id && (
            <div className="flex shrink-0 items-center gap-0.5">
              <button
                type="button"
                aria-label={`Add sub-chapter under ${node.title}`}
                onClick={() => {
                  setAddingSubParentId((cur) => (cur === node.id ? null : node.id));
                  setSubChapterTitle('');
                }}
                className="min-h-[36px] px-1.5 text-[10px] font-bold"
                style={{ color: FLEXCIL_AMBER }}
              >
                +Sub
              </button>
              <button
                type="button"
                aria-label="Rename outline"
                onClick={() => {
                  setEditingNodeId(node.id);
                  setEditingTitle(node.title);
                }}
                className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded"
                style={{ color: FLEXCIL_MUTED }}
              >
                <Edit3 className="h-3.5 w-3.5" />
              </button>
              <button
                type="button"
                aria-label="Delete outline"
                onClick={() => onDeleteCustomOutline(node.id)}
                className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded"
                style={{ color: FLEXCIL_DANGER }}
              >
                <Trash2 className="h-3.5 w-3.5" />
              </button>
            </div>
          )}
        </div>
        {node.isCustom && addingSubParentId === node.id && (
          <div
            className="ml-3 flex items-center gap-1 rounded-lg border p-1.5"
            style={{ backgroundColor: FLEXCIL_SURFACE, borderColor: FLEXCIL_AMBER }}
          >
            <input
              type="text"
              value={subChapterTitle}
              onChange={(e) => setSubChapterTitle(e.target.value)}
              placeholder={`Sub-chapter (p.${currentPage + 1})…`}
              className="min-w-0 flex-1 rounded border px-2 py-1 text-[11px]"
              style={{
                backgroundColor: FLEXCIL_INPUT_BG,
                borderColor: FLEXCIL_BORDER,
                color: FLEXCIL_PRIMARY,
              }}
            />
            <button
              type="button"
              onClick={() => {
                if (!subChapterTitle.trim()) return;
                onAddCustomOutline(
                  subChapterTitle.trim(),
                  currentPage,
                  Math.min(5, node.level + 1),
                  node.id
                );
                setSubChapterTitle('');
                setAddingSubParentId(null);
              }}
              className="rounded px-2.5 py-1 text-[10px] font-bold"
              style={{ backgroundColor: FLEXCIL_AMBER, color: '#111111' }}
            >
              Add
            </button>
          </div>
        )}
        {node.children && node.children.length > 0 && (
          <div className="space-y-1">{renderOutlineItems(node.children)}</div>
        )}
      </div>
    ));

  const submitPageJump = () => {
    const n = Number.parseInt(pageJumpDraft, 10);
    if (Number.isFinite(n) && doc.pageCount > 0) {
      onJumpToPage(Math.max(0, Math.min(doc.pageCount - 1, n - 1)));
      onClose();
    }
  };

  const sheetStyle: React.CSSProperties = isPhoneSheet
    ? {
        backgroundColor: FLEXCIL_BG,
        borderColor: FLEXCIL_BORDER,
        color: FLEXCIL_PRIMARY,
        width: `min(100vw, ${INSPECTOR_SHEET_MAX_WIDTH_PX}px)`,
        height: 'min(86dvh, 720px)',
        maxHeight: `calc(100dvh - ${keyboardInset}px - env(safe-area-inset-top, 0px) - 12px)`,
        paddingBottom: `max(${keyboardInset}px, env(safe-area-inset-bottom, 0px))`,
        paddingLeft: 'env(safe-area-inset-left, 0px)',
        paddingRight: 'env(safe-area-inset-right, 0px)',
        transition: sheetDragging ? 'none' : 'transform 180ms ease-out',
      }
    : {
        backgroundColor: FLEXCIL_BG,
        borderColor: FLEXCIL_BORDER,
        color: FLEXCIL_PRIMARY,
        paddingTop: 'env(safe-area-inset-top, 0px)',
        paddingBottom: 'env(safe-area-inset-bottom, 0px)',
        paddingRight: 'env(safe-area-inset-right, 0px)',
      };

  return (
    <>
      <div
        className={
          isPhoneSheet ? 'fixed inset-0 z-30 bg-black/50' : 'fixed inset-0 z-30 bg-black/35 md:hidden'
        }
        data-testid="pdf-nav-drawer-scrim"
        onClick={onClose}
        aria-hidden="true"
      />
      <aside
        ref={asideRef}
        role="dialog"
        aria-modal="true"
        aria-label={`${doc.title} (${doc.pageCount} pages) — ${tabTitles[tab]}`}
        data-testid="pdf-nav-drawer"
        data-presentation={isPhoneSheet ? 'bottom-sheet' : 'sidebar'}
        className={
          isPhoneSheet
            ? 'fixed inset-x-0 bottom-0 z-40 mx-auto flex flex-col overflow-hidden rounded-t-[28px] border-t shadow-2xl'
            : 'fixed inset-y-0 right-0 z-40 flex w-80 max-w-[86vw] flex-col border-l shadow-2xl md:static md:inset-auto md:z-auto md:h-full md:shadow-none'
        }
        style={
          isPhoneSheet
            ? // No transform at rest: a transformed ancestor would become the containing block of the
              // fixed "Delete all" confirm overlay and clip it. Only translate while dragging.
              {
                ...sheetStyle,
                transform: sheetDragY > 0 ? `translateY(${sheetDragY}px)` : undefined,
              }
            : sheetStyle
        }
      >
        {/* Grabber + swipe-down handle (phone sheet only) */}
        {isPhoneSheet && (
          <div
            data-testid="pdf-nav-sheet-grabber"
            className="flex h-5 shrink-0 cursor-grab touch-none items-center justify-center active:cursor-grabbing"
            onPointerDown={handleSheetPointerDown}
            onPointerMove={handleSheetPointerMove}
            onPointerUp={(e) => endSheetDrag(e, false)}
            onPointerCancel={(e) => endSheetDrag(e, true)}
          >
            <span
              className="h-[5px] w-9 rounded-full"
              style={{ backgroundColor: 'rgba(235,235,245,0.3)' }}
            />
          </div>
        )}

        {/* Centered Header + Right Close X (header doubles as the swipe-down handle on phones) */}
        <div
          className={`relative flex items-center justify-center h-[48px] px-12 shrink-0${
            isPhoneSheet ? ' touch-none' : ''
          }`}
          data-testid="pdf-nav-sheet-header"
          onPointerDown={handleSheetPointerDown}
          onPointerMove={handleSheetPointerMove}
          onPointerUp={(e) => endSheetDrag(e, false)}
          onPointerCancel={(e) => endSheetDrag(e, true)}
        >
          <div className="text-[15px] font-semibold truncate" style={{ color: FLEXCIL_PRIMARY }}>
            {tabTitles[tab]}
          </div>
          <button
            ref={closeBtnRef}
            type="button"
            data-testid="pdf-drawer-close-btn"
            onClick={onClose}
            aria-label={isPhoneSheet ? 'Close inspector' : 'Close inspector sidebar'}
            className={
              isPhoneSheet
                ? 'absolute right-2 flex h-[44px] w-[44px] items-center justify-center rounded-full bg-white/10 hover:bg-white/15'
                : 'absolute right-0.5 flex min-h-[44px] min-w-[44px] items-center justify-center rounded-lg hover:bg-white/5'
            }
            style={{ color: FLEXCIL_PRIMARY }}
          >
            <X className="h-[18px] w-[18px]" />
          </button>
        </div>

        {/* 5-Icon Equal-Width Tab Strip */}
        <div
          className="grid grid-cols-5 border-b shrink-0"
          style={{ borderColor: FLEXCIL_BORDER }}
        >
          {(
            [
              { id: 'SEARCH', label: 'Search', Icon: Search },
              { id: 'PAGES', label: 'Page Navigation', Icon: LayoutGrid },
              { id: 'OUTLINE', label: 'Outlines', Icon: List },
              { id: 'BOOKMARKS', label: 'Bookmarks', Icon: Bookmark },
              { id: 'NOTES', label: 'Annotations', Icon: Spline },
            ] as const
          ).map(({ id, label, Icon }) => {
            const active = tab === id;
            return (
              <button
                key={id}
                type="button"
                data-testid={`pdf-nav-tab-${id.toLowerCase()}`}
                onClick={() => {
                  setTab(id);
                  if (id !== 'PAGES') setShowHistoryInPages(false);
                }}
                aria-label={label}
                title={label}
                className="relative flex min-h-[46px] items-center justify-center hover:bg-white/5 transition"
                style={{ color: active ? FLEXCIL_AMBER : FLEXCIL_PRIMARY }}
              >
                <Icon className="h-[19px] w-[19px]" />
                {active && (
                  <span
                    className="absolute inset-x-0 bottom-0 h-[2px]"
                    style={{ backgroundColor: FLEXCIL_AMBER }}
                  />
                )}
              </button>
            );
          })}
        </div>

        {/* Tab Bodies */}
        {tab === 'SEARCH' && (
          <div className="flex-1 flex flex-col min-h-0 p-3 space-y-2.5">
            <div className="flex items-center gap-2">
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => onSearchQueryChange?.(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' && searchQuery.trim()) {
                    onRunSearch?.(searchQuery);
                  }
                }}
                placeholder="Search in document..."
                className="min-w-0 flex-1 min-h-[44px] rounded-lg border px-3 text-[13.5px]"
                style={{
                  backgroundColor: FLEXCIL_INPUT_BG,
                  borderColor: FLEXCIL_BORDER,
                  color: FLEXCIL_PRIMARY,
                }}
              />
              <button
                type="button"
                onClick={() => {
                  if (searchQuery.trim() && onRunSearch) {
                    onRunSearch(searchQuery);
                  } else {
                    onOpenSearchPanel();
                  }
                }}
                className="min-h-[44px] px-4 rounded-lg text-[13.5px] font-semibold shrink-0"
                style={{ backgroundColor: FLEXCIL_AMBER, color: '#111111' }}
              >
                {searching ? '…' : 'Go'}
              </button>
            </div>

            <div className="flex items-center justify-between text-xs">
              <span style={{ color: FLEXCIL_MUTED }}>
                {searchResults.length > 0 ? `${searchResults.length} matches` : 'Results'}
              </span>
              <button
                type="button"
                onClick={onOpenSearchPanel}
                className="min-h-[36px] px-1 font-medium hover:underline"
                style={{ color: FLEXCIL_AMBER }}
              >
                Advanced & OCR Filters
              </button>
            </div>

            {searchResults.length === 0 ? (
              <div className="flex-1 flex flex-col items-center justify-center gap-3 text-center">
                <div
                  className="w-14 h-14 rounded-xl flex items-center justify-center"
                  style={{ backgroundColor: FLEXCIL_SURFACE }}
                >
                  <Search className="w-7 h-7" style={{ color: 'rgba(245, 183, 49, 0.6)' }} />
                </div>
                <span className="text-sm font-medium" style={{ color: FLEXCIL_AMBER }}>
                  {searching ? 'Searching document…' : 'Search PDF & Notes'}
                </span>
              </div>
            ) : (
              <div className="flex-1 overflow-y-auto space-y-1.5">
                {searchResults.slice(0, 60).map((hit, idx) => (
                  <button
                    key={`${hit.documentId}_${hit.pageNumber}_${idx}`}
                    type="button"
                    onClick={() => {
                      onSelectSearchMatch?.(idx);
                      onClose();
                    }}
                    className="w-full text-left rounded-lg border p-2.5 space-y-1 hover:opacity-90"
                    style={{ backgroundColor: FLEXCIL_SURFACE, borderColor: FLEXCIL_BORDER }}
                  >
                    <div className="text-[11px] font-semibold" style={{ color: FLEXCIL_AMBER }}>
                      Page {hit.pageNumber + 1} • {hit.source}
                    </div>
                    <div className="text-xs line-clamp-2" style={{ color: FLEXCIL_PRIMARY }}>
                      {hit.snippet}
                    </div>
                  </button>
                ))}
              </div>
            )}
          </div>
        )}

        {tab === 'PAGES' && (
          <div className="flex-1 flex flex-col min-h-0">
            <div className="flex items-center gap-2 px-3 py-2.5 shrink-0">
              <input
                type="number"
                min={1}
                max={doc.pageCount}
                value={pageJumpDraft}
                onChange={(e) => setPageJumpDraft(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') submitPageJump();
                }}
                aria-label="Page number"
                className="min-w-0 flex-1 min-h-[44px] rounded-lg border px-3 text-sm tabular-nums"
                style={{
                  backgroundColor: FLEXCIL_INPUT_BG,
                  borderColor: FLEXCIL_BORDER,
                  color: FLEXCIL_PRIMARY,
                }}
              />
              <button
                type="button"
                onClick={submitPageJump}
                className="min-h-[44px] px-4 rounded-lg text-sm font-semibold shrink-0"
                style={{ backgroundColor: FLEXCIL_AMBER, color: '#111111' }}
              >
                Go
              </button>
              <button
                type="button"
                aria-label={pagesLayout === 'GRID' ? 'Switch to list layout' : 'Switch to grid layout'}
                onClick={() => {
                  setShowHistoryInPages(false);
                  setPagesLayout((v) => (v === 'GRID' ? 'LIST' : 'GRID'));
                }}
                className="min-w-[40px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5"
                style={{ color: FLEXCIL_MUTED }}
              >
                {pagesLayout === 'GRID' ? <List className="h-4 w-4" /> : <LayoutGrid className="h-4 w-4" />}
              </button>
              {readingHistory.length > 0 && (
                <button
                  type="button"
                  aria-label="Recent reading history"
                  onClick={() => setShowHistoryInPages((v) => !v)}
                  className="min-w-[40px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5"
                  style={{ color: showHistoryInPages ? FLEXCIL_AMBER : FLEXCIL_MUTED }}
                >
                  <History className="h-4 w-4" />
                </button>
              )}
            </div>

            {showHistoryInPages ? (
              <div className="flex-1 overflow-y-auto px-3 pb-3 space-y-2">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold" style={{ color: FLEXCIL_MUTED }}>
                    Recent Visits
                  </span>
                  {readingHistory.length > 0 && (
                    <button
                      type="button"
                      onClick={onClearReadingHistory}
                      className="text-xs font-semibold hover:underline"
                      style={{ color: FLEXCIL_DANGER }}
                    >
                      Clear History
                    </button>
                  )}
                </div>
                {readingHistory.length === 0 ? (
                  <div className="py-10 text-center text-xs" style={{ color: FLEXCIL_MUTED }}>
                    Reading history is empty.
                  </div>
                ) : (
                  readingHistory.map((h) => (
                    <button
                      key={h.id}
                      type="button"
                      onClick={() => {
                        onOpenDocumentHistoryItem(h);
                        onClose();
                      }}
                      className="flex w-full items-center justify-between gap-2 rounded-lg border p-2.5 text-left text-xs min-h-[48px]"
                      style={{ backgroundColor: FLEXCIL_SURFACE, borderColor: FLEXCIL_BORDER }}
                    >
                      <div className="min-w-0">
                        <div className="truncate font-semibold" style={{ color: FLEXCIL_PRIMARY }}>
                          {h.documentTitle}
                        </div>
                        <div className="flex items-center gap-1 text-[10px]" style={{ color: FLEXCIL_MUTED }}>
                          <Clock className="h-2.5 w-2.5" />
                          Page {h.pageNumber + 1}
                        </div>
                      </div>
                      <span
                        className="shrink-0 rounded px-2 py-0.5 text-[10px] font-bold"
                        style={{ backgroundColor: FLEXCIL_INPUT_BG, color: FLEXCIL_AMBER }}
                      >
                        Open
                      </span>
                    </button>
                  ))
                )}
              </div>
            ) : (
              <div className="flex-1 overflow-y-auto px-3 pb-3">
                <div className={pagesLayout === 'GRID' ? 'grid grid-cols-2 gap-2.5' : 'space-y-1.5'}>
                  {Array.from({ length: doc.pageCount }, (_, idx) => (
                    <PageThumbnailCard
                      key={idx}
                      docId={doc.id}
                      bytes={docBytes}
                      mimeType={doc.mimeType}
                      pageNumber={idx}
                      isActive={idx === currentPage}
                      isBookmarked={bookmarkedSet.has(idx)}
                      annCount={countAnnotations(idx)}
                      viewMode={pagesLayout}
                      pdfHandle={pdfHandle}
                      thumbCache={thumbCache}
                      onSelect={() => {
                        onJumpToPage(idx);
                        onClose();
                      }}
                    />
                  ))}
                </div>
              </div>
            )}
          </div>
        )}

        {tab === 'OUTLINE' && (
          <div className="flex-1 flex flex-col min-h-0">
            {showOutlineComposer && (
              <div className="px-3 pt-3 pb-2 flex items-center gap-2 shrink-0">
                <input
                  type="text"
                  value={newChapterTitle}
                  onChange={(e) => setNewChapterTitle(e.target.value)}
                  placeholder={`Chapter for p.${currentPage + 1}…`}
                  className="min-w-0 flex-1 min-h-[42px] rounded-lg border px-2.5 text-xs"
                  style={{
                    backgroundColor: FLEXCIL_INPUT_BG,
                    borderColor: FLEXCIL_BORDER,
                    color: FLEXCIL_PRIMARY,
                  }}
                />
                <button
                  type="button"
                  onClick={() => {
                    if (!newChapterTitle.trim()) return;
                    onAddCustomOutline(newChapterTitle.trim(), currentPage);
                    setNewChapterTitle('');
                    setShowOutlineComposer(false);
                  }}
                  className="min-h-[42px] px-3 rounded-lg text-xs font-bold"
                  style={{ backgroundColor: FLEXCIL_AMBER, color: '#111111' }}
                >
                  Add
                </button>
              </div>
            )}

            {embeddedOutline.length === 0 && customOutline.length === 0 ? (
              <div className="flex-1 flex flex-col items-center justify-center gap-3 text-center px-4">
                <div
                  className="w-14 h-14 rounded-xl flex items-center justify-center"
                  style={{ backgroundColor: FLEXCIL_SURFACE }}
                >
                  <List className="w-7 h-7" style={{ color: 'rgba(245, 183, 49, 0.6)' }} />
                </div>
                <span className="text-sm font-medium" style={{ color: FLEXCIL_AMBER }}>
                  No Outlines
                </span>
              </div>
            ) : (
              <div className="flex-1 overflow-y-auto p-3 space-y-3">
                {customOutline.length > 0 && (
                  <div className="space-y-1.5">
                    <div className="text-[11px] font-semibold" style={{ color: FLEXCIL_AMBER }}>
                      Custom Outlines ({customOutline.length})
                    </div>
                    {renderOutlineItems(customOutline)}
                  </div>
                )}
                {embeddedOutline.length > 0 && (
                  <div className="space-y-1.5">
                    <div className="text-[11px] font-semibold" style={{ color: FLEXCIL_MUTED }}>
                      PDF Contents ({embeddedOutline.length})
                    </div>
                    {renderOutlineItems(embeddedOutline)}
                  </div>
                )}
              </div>
            )}

            <button
              type="button"
              onClick={() => setShowOutlineComposer((v) => !v)}
              className="shrink-0 flex items-center w-full min-h-[52px] px-4 border-t hover:bg-white/5 transition"
              style={{ borderColor: FLEXCIL_BORDER, color: FLEXCIL_AMBER }}
            >
              <Plus className="h-[18px] w-[18px] shrink-0" />
              <span className="flex-1 text-center text-[13px] font-semibold tracking-wide">
                ADD OUTLINE
              </span>
            </button>
          </div>
        )}

        {tab === 'BOOKMARKS' && (
          <div className="flex-1 flex flex-col min-h-0">
            {hierarchicalBookmarks.length === 0 ? (
              <div className="flex-1 flex flex-col items-center justify-center gap-3 text-center px-4">
                <div
                  className="w-14 h-14 rounded-xl flex items-center justify-center"
                  style={{ backgroundColor: FLEXCIL_SURFACE }}
                >
                  <Bookmark className="w-7 h-7" style={{ color: 'rgba(245, 183, 49, 0.6)' }} />
                </div>
                <span className="text-sm font-medium" style={{ color: FLEXCIL_AMBER }}>
                  No Bookmarks
                </span>
                <button
                  type="button"
                  onClick={onOpenBookmarkImport}
                  className="min-h-[36px] px-2 text-xs hover:underline"
                  style={{ color: FLEXCIL_MUTED }}
                >
                  Import JSON / Markdown
                </button>
              </div>
            ) : (
              <div className="flex-1 overflow-y-auto p-3">
                {/* [DEPRECATED 2026-12-08] Reason: Replaced flat bookmarks list with PdfStudioHierarchicalBookmarksPane supporting nested folders, categories, importance filters, and JSON/Markdown import/export. Restore if: reverting Stage 3 bookmarks. */}
                <PdfStudioHierarchicalBookmarksPane
                  bookmarks={hierarchicalBookmarks}
                  currentPage={currentPage}
                  onJumpToPage={(pageIdx) => {
                    onJumpToPage(pageIdx);
                    onClose();
                  }}
                  onCreateBookmark={onCreateHierarchicalBookmark}
                  onEditBookmark={onEditHierarchicalBookmark}
                  onDeleteBookmark={onDeleteHierarchicalBookmark}
                  onExportJson={onExportBookmarksJson}
                  onExportMarkdown={onExportBookmarksMarkdown}
                  onOpenImportModal={onOpenBookmarkImport}
                  darkFlexcilSurface
                />
              </div>
            )}

            <button
              type="button"
              onClick={() => onCreateHierarchicalBookmark(false, null)}
              className="shrink-0 flex items-center w-full min-h-[52px] px-4 border-t hover:bg-white/5 transition"
              style={{ borderColor: FLEXCIL_BORDER, color: FLEXCIL_AMBER }}
            >
              <Plus className="h-[18px] w-[18px] shrink-0" />
              <span className="flex-1 text-center text-[13px] font-semibold tracking-wide">
                ADD BOOKMARK
              </span>
            </button>
          </div>
        )}

        {tab === 'NOTES' && (
          <div className="flex-1 flex flex-col min-h-0">
            {/* Sub-filters: All | Annotations | Maskings | Links */}
            <div className="grid grid-cols-4 px-2 h-[42px] shrink-0">
              {(
                [
                  { id: 'ALL', label: 'All' },
                  { id: 'ANNOTATIONS', label: 'Annotations' },
                  { id: 'MASKINGS', label: 'Maskings' },
                  { id: 'LINKS', label: 'Links' },
                ] as const
              ).map(({ id, label }) => {
                const active = annotationsFilter === id;
                return (
                  <button
                    key={id}
                    type="button"
                    onClick={() => setAnnotationsFilter(id)}
                    className="flex items-center justify-center text-[12px] truncate px-1 transition"
                    style={{
                      color: active ? FLEXCIL_AMBER : FLEXCIL_MUTED,
                      fontWeight: active ? 600 : 400,
                    }}
                  >
                    {label}
                  </button>
                );
              })}
            </div>

            {groupedAnnotationEntriesEmpty(groupedAnnotations) ? (
              <div className="flex-1 flex flex-col items-center justify-center gap-3 text-center px-4">
                <div
                  className="w-14 h-14 rounded-xl flex items-center justify-center"
                  style={{ backgroundColor: FLEXCIL_SURFACE }}
                >
                  <Spline className="w-7 h-7" style={{ color: 'rgba(245, 183, 49, 0.6)' }} />
                </div>
                <span className="text-sm font-medium" style={{ color: FLEXCIL_AMBER }}>
                  No {annotationsFilter === 'ALL' ? 'Annotations' : annotationsFilter[0] + annotationsFilter.slice(1).toLowerCase()}
                </span>
              </div>
            ) : (
              <div className="flex-1 overflow-y-auto px-3 pb-3 space-y-3">
                {groupedAnnotations.map(({ pageIndex, items }) => (
                  <div key={pageIndex} className="space-y-2">
                    <div className="text-xs font-medium pt-1" style={{ color: FLEXCIL_MUTED }}>
                      Page {pageIndex + 1}
                    </div>
                    {items.map((item) => (
                      <button
                        key={item.key}
                        type="button"
                        onClick={() => {
                          if (item.kind === 'LINK') {
                            if (typeof item.targetPage === 'number') {
                              onJumpToPage(item.targetPage);
                              onClose();
                            } else if (item.externalUri) {
                              onOpenExternalUri?.(item.externalUri);
                            } else {
                              onJumpToPage(item.pageIndex);
                              onClose();
                            }
                          } else {
                            onJumpToPage(item.pageIndex);
                            onClose();
                          }
                        }}
                        className="flex w-full items-start gap-3 text-left py-0.5 hover:opacity-85 transition"
                      >
                        <div
                          className="w-14 h-16 shrink-0 rounded-[2px] border border-dashed flex items-center justify-center"
                          style={{
                            borderColor: '#6E6E73',
                            backgroundColor: 'rgba(10, 10, 12, 0.55)',
                          }}
                        >
                          {item.kind === 'DRAWING' && (
                            <Spline className="w-5 h-5" style={{ color: FLEXCIL_MUTED }} />
                          )}
                          {item.kind === 'TEXT' && (
                            <Type className="w-5 h-5" style={{ color: FLEXCIL_MUTED }} />
                          )}
                          {item.kind === 'IMAGE' && (
                            <ImageIcon className="w-5 h-5" style={{ color: FLEXCIL_MUTED }} />
                          )}
                          {item.kind === 'MASKING' && (
                            <span className="relative flex items-center justify-center">
                              <Spline className="w-6 h-6" style={{ color: 'rgba(255, 69, 58, 0.65)' }} />
                              <span
                                className="absolute text-sm font-bold"
                                style={{ color: FLEXCIL_PRIMARY }}
                              >
                                T
                              </span>
                            </span>
                          )}
                          {item.kind === 'LINK' && (
                            <Link2 className="w-5 h-5" style={{ color: FLEXCIL_AMBER }} />
                          )}
                        </div>

                        <div className="min-w-0 flex-1 space-y-0.5">
                          {item.kind === 'DRAWING' && (
                            <>
                              <div className="text-[14px]" style={{ color: FLEXCIL_PRIMARY }}>
                                Drawing
                              </div>
                              {item.strokeCount > 1 && (
                                <div className="text-xs" style={{ color: FLEXCIL_MUTED }}>
                                  {item.strokeCount} strokes
                                </div>
                              )}
                            </>
                          )}
                          {item.kind === 'TEXT' && (
                            <>
                              <div className="text-[14px]" style={{ color: FLEXCIL_PRIMARY }}>
                                Text
                              </div>
                              {item.snippet && (
                                <div className="text-[13px] line-clamp-2" style={{ color: FLEXCIL_MUTED }}>
                                  {item.snippet}
                                </div>
                              )}
                            </>
                          )}
                          {item.kind === 'IMAGE' && (
                            <>
                              <div className="text-[14px]" style={{ color: FLEXCIL_PRIMARY }}>
                                {item.title}
                              </div>
                              {item.assetRef && (
                                <SidebarImagePreview assetRef={item.assetRef} alt={item.title} />
                              )}
                            </>
                          )}
                          {item.kind === 'MASKING' && (
                            <>
                              <div className="text-[14px] truncate" style={{ color: FLEXCIL_PRIMARY }}>
                                {item.label}
                              </div>
                              <div className="text-xs" style={{ color: FLEXCIL_MUTED }}>
                                No correct answer rate
                              </div>
                              <div className="text-[13px] font-medium" style={{ color: FLEXCIL_PRIMARY }}>
                                0 Try / 0 Correct
                              </div>
                            </>
                          )}
                          {item.kind === 'LINK' && (
                            <>
                              <div className="text-[14px]" style={{ color: FLEXCIL_PRIMARY }}>
                                Link
                              </div>
                              <div className="text-xs truncate" style={{ color: FLEXCIL_AMBER }}>
                                {item.label}
                              </div>
                            </>
                          )}
                        </div>
                      </button>
                    ))}
                  </div>
                ))}
              </div>
            )}

            <button
              type="button"
              disabled={totalClearableCount === 0}
              onClick={() => setConfirmClearAll(true)}
              data-testid="pdf-annotations-delete-all-btn"
              className="shrink-0 flex items-center w-full min-h-[52px] px-4 border-t disabled:opacity-40 hover:bg-white/5 transition"
              style={{ borderColor: FLEXCIL_BORDER, color: FLEXCIL_DANGER }}
            >
              <Trash2 className="h-[18px] w-[18px] shrink-0" />
              <span className="flex-1 text-center text-[13px] font-medium">
                Delete all annotations and notes
              </span>
            </button>
          </div>
        )}

        {confirmClearAll && (
          <div
            className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60"
            onClick={() => setConfirmClearAll(false)}
          >
            <div
              role="dialog"
              aria-modal="true"
              className="w-full max-w-sm rounded-2xl border p-4 space-y-3 shadow-2xl"
              style={{ backgroundColor: FLEXCIL_SURFACE, borderColor: FLEXCIL_BORDER }}
              onClick={(e) => e.stopPropagation()}
            >
              <div className="text-base font-bold" style={{ color: FLEXCIL_PRIMARY }}>
                Delete all annotations and notes?
              </div>
              <div className="text-xs leading-relaxed" style={{ color: FLEXCIL_MUTED }}>
                This permanently clears all drawings, highlights, notes, images, and maskings across every page in &ldquo;{doc.title}&rdquo;.
              </div>
              <div className="flex items-center justify-end gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => setConfirmClearAll(false)}
                  className="min-h-[44px] px-4 rounded-lg text-xs font-semibold"
                  style={{ color: FLEXCIL_PRIMARY }}
                >
                  Cancel
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setConfirmClearAll(false);
                    onClearAllAnnotations?.();
                  }}
                  className="min-h-[44px] px-4 rounded-lg text-xs font-bold"
                  style={{ backgroundColor: FLEXCIL_DANGER, color: '#FFFFFF' }}
                >
                  Delete All
                </button>
              </div>
            </div>
          </div>
        )}
        {/* Sticky amber Close footer (phone sheet only; the sidebar keeps its header ×) */}
        {isPhoneSheet && (
          <div
            className="shrink-0 border-t px-4 pb-3 pt-2.5"
            style={{ borderColor: FLEXCIL_BORDER, backgroundColor: FLEXCIL_BG }}
          >
            <button
              type="button"
              data-testid="pdf-nav-sheet-close-footer"
              onClick={onClose}
              className="flex min-h-[48px] w-full items-center justify-center rounded-2xl text-[15px] font-bold"
              style={{ backgroundColor: FLEXCIL_AMBER, color: '#111111' }}
            >
              Close
            </button>
          </div>
        )}
      </aside>
    </>
  );
};

function groupedAnnotationEntriesEmpty(
  groups: Array<{ pageIndex: number; items: SidebarAnnotationItem[] }>
): boolean {
  return groups.length === 0 || groups.every((g) => g.items.length === 0);
}
