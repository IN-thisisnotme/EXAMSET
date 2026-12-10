import React, { useEffect, useRef, useState } from 'react';
import {
  Bookmark,
  Clock,
  Edit3,
  FileText,
  FolderTree,
  Grid,
  History,
  List,
  Plus,
  Search,
  Star,
  Trash2,
  X,
} from 'lucide-react';
import type {
  DocumentAnnotationRecord,
  DocumentOutlineNode,
  ReadingHistoryEntry,
  StudyDocBookmarkEntry,
  StudyDocMimeType,
  StudyDocumentRecord,
} from '../../types/studyDocs';
import { renderStudyDocumentPage, type OpenStudyPdfHandle } from '../../utils/pdfRendererAdapter';
import type { PageRenderLruCache } from '../../utils/pageRenderCache';

export type NavDrawerTab = 'PAGES' | 'OUTLINE' | 'BOOKMARKS' | 'HISTORY';

interface PdfStudioNavDrawerProps {
  isOpen: boolean;
  onClose: () => void;
  document: StudyDocumentRecord;
  docBytes: Uint8Array | null;
  pdfHandle: OpenStudyPdfHandle | null;
  thumbCache: PageRenderLruCache<HTMLCanvasElement>;
  currentPage: number;
  bookmarks: StudyDocBookmarkEntry[];
  embeddedOutline: DocumentOutlineNode[];
  customOutline: DocumentOutlineNode[];
  annotationsByPage: Map<number, DocumentAnnotationRecord>;
  readingHistory: ReadingHistoryEntry[];
  onJumpToPage: (pageIndex: number) => void;
  onOpenDocumentHistoryItem: (entry: ReadingHistoryEntry) => void;
  onClearReadingHistory: () => void;
  onAddCustomOutline: (title: string, pageNumber: number) => void;
  onRenameCustomOutline: (nodeId: string, title: string) => void;
  onDeleteCustomOutline: (nodeId: string) => void;
  onOpenAnnotationsFilter: () => void;
  onOpenSearchPanel: () => void;
  requestedTab?: NavDrawerTab | null;
  onClearRequestedTab?: () => void;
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
        className={`flex w-full items-center gap-2.5 rounded-xl border p-2 text-left transition ${
          isActive
            ? 'border-teal-600 bg-teal-50/80 dark:bg-teal-900/30'
            : 'border-slate-200 hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-800/60'
        }`}
      >
        <div
          ref={canvasHostRef}
          className="flex h-12 w-9 shrink-0 items-center justify-center overflow-hidden rounded border border-slate-200 bg-slate-100 text-[10px] text-slate-400"
        >
          {pageNumber + 1}
        </div>
        <div className="min-w-0 flex-1">
          <div className="flex items-center gap-1.5 text-xs font-bold text-slate-900 dark:text-slate-100">
            <span>Page {pageNumber + 1}</span>
            {isBookmarked && <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-500" />}
          </div>
          {annCount > 0 && (
            <div className="text-[10px] text-teal-700 dark:text-teal-300">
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
      className={`group flex flex-col items-center rounded-xl border p-1.5 transition ${
        isActive
          ? 'border-teal-600 bg-teal-50/80 ring-2 ring-teal-500/30 dark:bg-teal-900/30'
          : 'border-slate-200 hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-800/60'
      }`}
    >
      <div
        ref={canvasHostRef}
        className="relative flex aspect-[3/4] w-full items-center justify-center overflow-hidden rounded border border-slate-200 bg-slate-100 text-xs font-bold text-slate-400"
      >
        <span>{pageNumber + 1}</span>
      </div>
      <div className="mt-1 flex w-full items-center justify-between px-0.5 text-[10px] font-semibold">
        <span className={isActive ? 'text-teal-700 dark:text-teal-300' : 'text-slate-600 dark:text-slate-300'}>
          {pageNumber + 1}
        </span>
        <span className="flex items-center gap-0.5">
          {isBookmarked && <Star className="h-3 w-3 fill-amber-400 text-amber-500" />}
          {annCount > 0 && (
            <span className="rounded bg-teal-100 px-1 text-[9px] text-teal-800 dark:bg-teal-900 dark:text-teal-200">
              {annCount}
            </span>
          )}
        </span>
      </div>
    </button>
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
  embeddedOutline,
  customOutline,
  annotationsByPage,
  readingHistory,
  onJumpToPage,
  onOpenDocumentHistoryItem,
  onClearReadingHistory,
  onAddCustomOutline,
  onRenameCustomOutline,
  onDeleteCustomOutline,
  onOpenAnnotationsFilter,
  onOpenSearchPanel,
  requestedTab,
  onClearRequestedTab,
}) => {
  const [tab, setTab] = useState<NavDrawerTab>('PAGES');
  const [pagesLayout, setPagesLayout] = useState<'GRID' | 'LIST'>('GRID');
  const [newChapterTitle, setNewChapterTitle] = useState('');
  const [editingNodeId, setEditingNodeId] = useState<string | null>(null);
  const [editingTitle, setEditingTitle] = useState('');

  useEffect(() => {
    if (requestedTab) {
      setTab(requestedTab);
      onClearRequestedTab?.();
    }
  }, [requestedTab, onClearRequestedTab]);

  if (!isOpen) return null;

  const bookmarkedSet = new Set(bookmarks.map((b) => b.page));

  const countAnnotations = (pageIdx: number): number => {
    const rec = annotationsByPage.get(pageIdx);
    if (!rec) return 0;
    return (
      rec.annotations.highlights.length +
      rec.annotations.inkStrokes.length +
      rec.annotations.textNotes.length +
      rec.annotations.shapes.length +
      rec.masks.length
    );
  };

  const renderOutlineItems = (nodes: DocumentOutlineNode[]) =>
    nodes.map((node) => (
      <div key={node.id} style={{ paddingLeft: `${node.level * 12}px` }} className="space-y-1">
        <div className="flex items-center justify-between gap-1 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-800">
          {editingNodeId === node.id ? (
            <div className="flex flex-1 items-center gap-1">
              <input
                type="text"
                value={editingTitle}
                onChange={(e) => setEditingTitle(e.target.value)}
                className="flex-1 rounded border border-teal-500 px-1.5 py-0.5 text-xs"
              />
              <button
                type="button"
                onClick={() => {
                  onRenameCustomOutline(node.id, editingTitle);
                  setEditingNodeId(null);
                }}
                className="rounded bg-teal-600 px-2 py-0.5 text-[10px] font-bold text-white"
              >
                Save
              </button>
            </div>
          ) : (
            <button
              type="button"
              onClick={() => onJumpToPage(node.pageNumber)}
              className="flex min-w-0 flex-1 items-center justify-between gap-2 text-left"
            >
              <span className="truncate font-semibold text-slate-800 dark:text-slate-200">
                {node.title}
              </span>
              <span className="shrink-0 rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-bold text-slate-600 dark:bg-slate-800 dark:text-slate-300">
                p.{node.pageNumber + 1}
              </span>
            </button>
          )}
          {node.isCustom && editingNodeId !== node.id && (
            <div className="flex shrink-0 items-center gap-0.5">
              <button
                type="button"
                aria-label="Rename outline"
                onClick={() => {
                  setEditingNodeId(node.id);
                  setEditingTitle(node.title);
                }}
                className="rounded p-1 text-slate-400 hover:text-slate-700"
              >
                <Edit3 className="h-3 w-3" />
              </button>
              <button
                type="button"
                aria-label="Delete outline"
                onClick={() => onDeleteCustomOutline(node.id)}
                className="rounded p-1 text-slate-400 hover:text-rose-600"
              >
                <Trash2 className="h-3 w-3" />
              </button>
            </div>
          )}
        </div>
        {node.children && node.children.length > 0 && (
          <div className="space-y-1">{renderOutlineItems(node.children)}</div>
        )}
      </div>
    ));

  return (
    <aside
      aria-label="Document Navigation Drawer"
      className="fixed inset-y-0 left-0 z-40 flex w-72 max-w-[85vw] flex-col border-r border-slate-200 bg-white shadow-2xl md:static md:inset-auto md:z-auto md:h-full md:shadow-none dark:border-slate-700 dark:bg-slate-900"
    >
      <div className="flex items-center justify-between border-b border-slate-200 px-3 py-2.5 dark:border-slate-700">
        <div className="min-w-0">
          <div className="text-xs font-extrabold text-slate-900 dark:text-slate-100 truncate">
            {doc.title}
          </div>
          <div className="text-[10px] text-slate-500">
            {doc.pageCount} page{doc.pageCount === 1 ? '' : 's'} • Navigator
          </div>
        </div>
        <button
          type="button"
          onClick={onClose}
          aria-label="Close navigator"
          className="flex h-9 w-9 items-center justify-center rounded-lg text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800"
        >
          <X className="h-4 w-4" />
        </button>
      </div>

      {/* Section tabs + quick shortcuts */}
      <div className="grid grid-cols-4 gap-1 border-b border-slate-200 p-1.5 dark:border-slate-700">
        {(
          [
            { id: 'PAGES', label: 'Pages', Icon: Grid },
            { id: 'OUTLINE', label: 'Outline', Icon: FolderTree },
            { id: 'BOOKMARKS', label: 'Saved', Icon: Bookmark },
            { id: 'HISTORY', label: 'History', Icon: History },
          ] as const
        ).map(({ id, label, Icon }) => (
          <button
            key={id}
            type="button"
            onClick={() => setTab(id)}
            className={`flex flex-col items-center justify-center rounded-lg py-1.5 text-[10px] font-bold transition ${
              tab === id
                ? 'bg-teal-600 text-white'
                : 'text-slate-600 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800'
            }`}
          >
            <Icon className="mb-0.5 h-3.5 w-3.5" />
            {label}
          </button>
        ))}
      </div>

      <div className="flex items-center gap-1.5 border-b border-slate-200 px-2.5 py-1.5 dark:border-slate-700">
        <button
          type="button"
          onClick={onOpenAnnotationsFilter}
          className="flex flex-1 items-center justify-center gap-1 rounded-lg border border-slate-200 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
        >
          <FileText className="h-3 w-3 text-teal-600" />
          Annotations
        </button>
        <button
          type="button"
          onClick={onOpenSearchPanel}
          className="flex flex-1 items-center justify-center gap-1 rounded-lg border border-slate-200 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
        >
          <Search className="h-3 w-3 text-teal-600" />
          Search
        </button>
      </div>

      {/* Body */}
      <div className="flex-1 overflow-y-auto p-2.5">
        {tab === 'PAGES' && (
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <span className="text-[11px] font-bold text-slate-500">
                Thumbnails ({doc.pageCount})
              </span>
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  aria-label="Grid layout"
                  onClick={() => setPagesLayout('GRID')}
                  className={`rounded p-1 ${
                    pagesLayout === 'GRID' ? 'bg-teal-100 text-teal-800' : 'text-slate-400'
                  }`}
                >
                  <Grid className="h-3.5 w-3.5" />
                </button>
                <button
                  type="button"
                  aria-label="List layout"
                  onClick={() => setPagesLayout('LIST')}
                  className={`rounded p-1 ${
                    pagesLayout === 'LIST' ? 'bg-teal-100 text-teal-800' : 'text-slate-400'
                  }`}
                >
                  <List className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>

            <div className={pagesLayout === 'GRID' ? 'grid grid-cols-2 gap-2' : 'space-y-1.5'}>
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
                  onSelect={() => onJumpToPage(idx)}
                />
              ))}
            </div>
          </div>
        )}

        {tab === 'OUTLINE' && (
          <div className="space-y-3">
            <div className="space-y-1.5 rounded-xl border border-slate-200 bg-slate-50 p-2 dark:border-slate-700 dark:bg-slate-800/50">
              <div className="text-[11px] font-bold text-slate-700 dark:text-slate-200">
                Add Custom Chapter / Marker (Page {currentPage + 1})
              </div>
              <div className="flex gap-1.5">
                <input
                  type="text"
                  value={newChapterTitle}
                  onChange={(e) => setNewChapterTitle(e.target.value)}
                  placeholder="Chapter or topic title…"
                  className="min-w-0 flex-1 rounded-lg border border-slate-300 bg-white px-2 py-1 text-xs dark:border-slate-600 dark:bg-slate-900"
                />
                <button
                  type="button"
                  onClick={() => {
                    if (!newChapterTitle.trim()) return;
                    onAddCustomOutline(newChapterTitle.trim(), currentPage);
                    setNewChapterTitle('');
                  }}
                  className="flex items-center gap-1 rounded-lg bg-teal-600 px-2.5 py-1 text-xs font-bold text-white"
                >
                  <Plus className="h-3.5 w-3.5" /> Add
                </button>
              </div>
            </div>

            {customOutline.length > 0 && (
              <div className="space-y-1.5">
                <div className="text-[10px] font-bold uppercase tracking-wider text-slate-500">
                  Custom Sections
                </div>
                {renderOutlineItems(customOutline)}
              </div>
            )}

            <div className="space-y-1.5">
              <div className="text-[10px] font-bold uppercase tracking-wider text-slate-500">
                PDF Table of Contents
              </div>
              {embeddedOutline.length > 0 ? (
                renderOutlineItems(embeddedOutline)
              ) : (
                <div className="rounded-xl border border-dashed border-slate-200 p-3 text-center text-[11px] text-slate-500 dark:border-slate-700">
                  No embedded PDF TOC found. Add your own study chapters above.
                </div>
              )}
            </div>
          </div>
        )}

        {tab === 'BOOKMARKS' && (
          <div className="space-y-1.5">
            {bookmarks.length === 0 ? (
              <div className="rounded-xl border border-dashed border-slate-200 p-4 text-center text-xs text-slate-500 dark:border-slate-700">
                No bookmarks yet. Tap the star icon while reading to save pages.
              </div>
            ) : (
              bookmarks.map((bm) => (
                <button
                  key={bm.page}
                  type="button"
                  onClick={() => onJumpToPage(bm.page)}
                  className={`flex w-full items-center justify-between rounded-xl border p-2.5 text-left text-xs ${
                    bm.page === currentPage
                      ? 'border-amber-500 bg-amber-50/70 dark:bg-amber-900/20'
                      : 'border-slate-200 hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-800'
                  }`}
                >
                  <span className="truncate font-semibold text-slate-800 dark:text-slate-100">
                    {bm.label || `Page ${bm.page + 1}`}
                  </span>
                  <span className="ml-2 shrink-0 font-bold text-amber-600">p.{bm.page + 1}</span>
                </button>
              ))
            )}
          </div>
        )}

        {tab === 'HISTORY' && (
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <span className="text-[11px] font-bold text-slate-500">Recent Visits</span>
              {readingHistory.length > 0 && (
                <button
                  type="button"
                  onClick={onClearReadingHistory}
                  className="text-[11px] font-semibold text-rose-600 hover:underline"
                >
                  Clear History
                </button>
              )}
            </div>
            {readingHistory.length === 0 ? (
              <div className="rounded-xl border border-dashed border-slate-200 p-4 text-center text-xs text-slate-500 dark:border-slate-700">
                Reading history is empty. Pages you study appear here automatically.
              </div>
            ) : (
              readingHistory.map((h) => (
                <button
                  key={h.id}
                  type="button"
                  onClick={() => onOpenDocumentHistoryItem(h)}
                  className="flex w-full items-center justify-between gap-2 rounded-xl border border-slate-200 p-2 text-left text-xs hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-800"
                >
                  <div className="min-w-0">
                    <div className="truncate font-semibold text-slate-800 dark:text-slate-100">
                      {h.documentTitle}
                    </div>
                    <div className="flex items-center gap-1 text-[10px] text-slate-500">
                      <Clock className="h-2.5 w-2.5" />
                      Page {h.pageNumber + 1}
                    </div>
                  </div>
                  <span className="shrink-0 rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-bold text-slate-600 dark:bg-slate-800 dark:text-slate-300">
                    Open
                  </span>
                </button>
              ))
            )}
          </div>
        )}
      </div>
    </aside>
  );
};
