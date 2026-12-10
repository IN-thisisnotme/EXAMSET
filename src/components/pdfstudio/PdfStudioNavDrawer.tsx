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
  HierarchicalBookmark,
  ReadingHistoryEntry,
  StudyDocBookmarkEntry,
  StudyDocMimeType,
  StudyDocumentRecord,
} from '../../types/studyDocs';
import { renderStudyDocumentPage, type OpenStudyPdfHandle } from '../../utils/pdfRendererAdapter';
import type { PageRenderLruCache } from '../../utils/pageRenderCache';
import { PdfStudioHierarchicalBookmarksPane } from './PdfStudioBookmarksComponents';
import { useTheme } from '../../theme/ThemeProvider';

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
  hierarchicalBookmarks: HierarchicalBookmark[];
  embeddedOutline: DocumentOutlineNode[];
  customOutline: DocumentOutlineNode[];
  annotationsByPage: Map<number, DocumentAnnotationRecord>;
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
  const { colors, tokens } = useTheme();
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
        className="flex w-full items-center gap-2.5 rounded-xl border p-2 text-left transition"
        style={{
          backgroundColor: isActive ? colors.tealLight : colors.surfaceVariant,
          borderColor: isActive ? colors.teal : colors.border,
          borderRadius: `${tokens.controlRadiusPx}px`,
        }}
      >
        <div
          ref={canvasHostRef}
          className="flex h-12 w-9 shrink-0 items-center justify-center overflow-hidden rounded border text-[10px] font-bold"
          style={{
            backgroundColor: colors.bg,
            borderColor: colors.border,
            color: colors.inkMuted,
          }}
        >
          {pageNumber + 1}
        </div>
        <div className="min-w-0 flex-1">
          <div className="flex items-center gap-1.5 text-xs font-bold" style={{ color: colors.inkBold }}>
            <span>Page {pageNumber + 1}</span>
            {isBookmarked && <Star className="h-3.5 w-3.5" style={{ color: colors.amber, fill: colors.amber }} />}
          </div>
          {annCount > 0 && (
            <div className="text-[10px] font-semibold" style={{ color: colors.tealDark }}>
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
      className="group flex flex-col items-center rounded-xl border p-1.5 transition"
      style={{
        backgroundColor: isActive ? colors.tealLight : colors.surfaceVariant,
        borderColor: isActive ? colors.teal : colors.border,
        boxShadow: isActive ? `0 0 0 1px ${colors.teal}` : 'none',
        borderRadius: `${tokens.controlRadiusPx}px`,
      }}
    >
      <div
        ref={canvasHostRef}
        className="relative flex aspect-[3/4] w-full items-center justify-center overflow-hidden rounded border text-xs font-bold"
        style={{
          backgroundColor: colors.bg,
          borderColor: colors.border,
          color: colors.inkMuted,
        }}
      >
        <span>{pageNumber + 1}</span>
      </div>
      <div className="mt-1 flex w-full items-center justify-between px-0.5 text-[10px] font-semibold">
        <span style={{ color: isActive ? colors.tealDark : colors.inkMuted }}>
          {pageNumber + 1}
        </span>
        <span className="flex items-center gap-0.5">
          {isBookmarked && <Star className="h-3 w-3" style={{ color: colors.amber, fill: colors.amber }} />}
          {annCount > 0 && (
            <span
              className="rounded px-1 text-[9px] font-bold"
              style={{ backgroundColor: colors.tealLight, color: colors.tealDark }}
            >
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
  hierarchicalBookmarks,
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
  onCreateHierarchicalBookmark,
  onEditHierarchicalBookmark,
  onDeleteHierarchicalBookmark,
  onExportBookmarksJson,
  onExportBookmarksMarkdown,
  onOpenBookmarkImport,
  onOpenAnnotationsFilter,
  onOpenSearchPanel,
  requestedTab,
  onClearRequestedTab,
  sessionKey,
  returnFocusRef,
}) => {
  const { colors, tokens } = useTheme();
  const effectiveSessionKey = sessionKey || doc.id;
  const [tab, setTab] = useState<NavDrawerTab>('PAGES');
  const [pagesLayout, setPagesLayout] = useState<'GRID' | 'LIST'>('GRID');
  const [newChapterTitle, setNewChapterTitle] = useState('');
  const [editingNodeId, setEditingNodeId] = useState<string | null>(null);
  const [editingTitle, setEditingTitle] = useState('');
  const [addingSubParentId, setAddingSubParentId] = useState<string | null>(null);
  const [subChapterTitle, setSubChapterTitle] = useState('');

  const asideRef = useRef<HTMLElement | null>(null);
  const closeBtnRef = useRef<HTMLButtonElement | null>(null);
  const previousFocusRef = useRef<HTMLElement | null>(null);
  const wasOpenRef = useRef<boolean>(false);
  const onCloseRef = useRef(onClose);
  onCloseRef.current = onClose;

  useEffect(() => {
    setEditingNodeId(null);
    setEditingTitle('');
    setAddingSubParentId(null);
    setSubChapterTitle('');
    setNewChapterTitle('');
    if (!requestedTab) {
      setTab('PAGES');
    }
  }, [effectiveSessionKey]);

  useEffect(() => {
    if (requestedTab) {
      setTab(requestedTab);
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
        onCloseRef.current();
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
  }, [isOpen]);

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
      rec.masks.length
    );
  };

  const renderOutlineItems = (nodes: DocumentOutlineNode[]) =>
    nodes.map((node) => (
      <div key={node.id} style={{ paddingLeft: `${node.level * 12}px` }} className="space-y-1">
        <div
          className="flex items-center justify-between gap-1 rounded-lg border px-2.5 py-1.5 text-xs"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
          }}
        >
          {editingNodeId === node.id ? (
            <div className="flex flex-1 items-center gap-1">
              <input
                type="text"
                value={editingTitle}
                onChange={(e) => setEditingTitle(e.target.value)}
                className="flex-1 rounded border px-1.5 py-0.5 text-xs"
                style={{
                  backgroundColor: colors.bg,
                  borderColor: colors.teal,
                  color: colors.inkBold,
                }}
              />
              <button
                type="button"
                onClick={() => {
                  onRenameCustomOutline(node.id, editingTitle);
                  setEditingNodeId(null);
                }}
                className="rounded px-2 py-0.5 text-[10px] font-bold"
                style={{ backgroundColor: colors.teal, color: colors.onAccentText }}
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
              <span className="truncate font-semibold" style={{ color: colors.inkBold }}>
                {node.title}
              </span>
              <span
                className="shrink-0 rounded px-1.5 py-0.5 text-[10px] font-bold tabular-nums"
                style={{ backgroundColor: colors.bg, color: colors.inkMuted }}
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
                className="rounded px-1 py-0.5 text-[10px] font-bold"
                style={{ color: colors.tealDark }}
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
                className="rounded p-1"
                style={{ color: colors.inkMuted }}
              >
                <Edit3 className="h-3 w-3" />
              </button>
              <button
                type="button"
                aria-label="Delete outline"
                onClick={() => onDeleteCustomOutline(node.id)}
                className="rounded p-1"
                style={{ color: colors.red }}
              >
                <Trash2 className="h-3 w-3" />
              </button>
            </div>
          )}
        </div>
        {node.isCustom && addingSubParentId === node.id && (
          <div
            className="ml-3 flex items-center gap-1 rounded-lg border p-1.5"
            style={{ backgroundColor: colors.tealLight, borderColor: colors.teal }}
          >
            <input
              type="text"
              value={subChapterTitle}
              onChange={(e) => setSubChapterTitle(e.target.value)}
              placeholder={`Sub-chapter (p.${currentPage + 1})…`}
              className="min-w-0 flex-1 rounded border px-2 py-0.5 text-[11px]"
              style={{
                backgroundColor: colors.bg,
                borderColor: colors.border,
                color: colors.inkBold,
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
              className="rounded px-2 py-0.5 text-[10px] font-bold"
              style={{ backgroundColor: colors.teal, color: colors.onAccentText }}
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

  return (
    <aside
      ref={asideRef}
      role="dialog"
      aria-modal="true"
      aria-label="Document Navigation Drawer"
      data-testid="pdf-nav-drawer"
      className="fixed inset-y-0 left-0 z-40 flex w-72 max-w-[85vw] flex-col border-r shadow-2xl md:static md:inset-auto md:z-auto md:h-full md:shadow-none"
      style={{
        backgroundColor: colors.surface,
        borderColor: colors.border,
        color: colors.ink,
        paddingTop: 'env(safe-area-inset-top, 0px)',
        paddingBottom: 'env(safe-area-inset-bottom, 0px)',
        paddingLeft: 'env(safe-area-inset-left, 0px)',
      }}
    >
      <div
        className="flex items-center justify-between border-b px-3 py-2.5"
        style={{ borderColor: colors.border }}
      >
        <div className="min-w-0">
          <div className="text-xs font-extrabold truncate" style={{ color: colors.inkBold }}>
            {doc.title}
          </div>
          <div className="text-[10px]" style={{ color: colors.inkMuted }}>
            {doc.pageCount} page{doc.pageCount === 1 ? '' : 's'} • Navigator
          </div>
        </div>
        <button
          ref={closeBtnRef}
          type="button"
          onClick={onClose}
          aria-label="Close navigator"
          className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-lg"
          style={{ color: colors.inkMuted }}
        >
          <X className="h-4 w-4" />
        </button>
      </div>

      {/* Section tabs + quick shortcuts */}
      <div
        className="grid grid-cols-4 gap-1 border-b p-1.5"
        style={{ borderColor: colors.border }}
      >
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
            className="flex flex-col items-center justify-center rounded-lg py-1.5 text-[10px] font-bold transition"
            style={
              tab === id
                ? { backgroundColor: colors.teal, color: colors.onAccentText }
                : { backgroundColor: 'transparent', color: colors.inkMuted }
            }
          >
            <Icon className="mb-0.5 h-3.5 w-3.5" />
            {label}
          </button>
        ))}
      </div>

      <div
        className="flex items-center gap-1.5 border-b px-2.5 py-1.5"
        style={{ borderColor: colors.border }}
      >
        <button
          type="button"
          onClick={onOpenAnnotationsFilter}
          className="flex flex-1 items-center justify-center gap-1 rounded-lg border py-1 text-[11px] font-semibold"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
            color: colors.inkBold,
          }}
        >
          <FileText className="h-3 w-3" style={{ color: colors.teal }} />
          Annotations
        </button>
        <button
          type="button"
          onClick={onOpenSearchPanel}
          className="flex flex-1 items-center justify-center gap-1 rounded-lg border py-1 text-[11px] font-semibold"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
            color: colors.inkBold,
          }}
        >
          <Search className="h-3 w-3" style={{ color: colors.teal }} />
          Search
        </button>
      </div>

      {/* Body */}
      <div className="flex-1 overflow-y-auto p-2.5">
        {tab === 'PAGES' && (
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <span className="text-[11px] font-bold" style={{ color: colors.inkMuted }}>
                Thumbnails ({doc.pageCount})
              </span>
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  aria-label="Grid layout"
                  onClick={() => setPagesLayout('GRID')}
                  className="rounded p-1"
                  style={
                    pagesLayout === 'GRID'
                      ? { backgroundColor: colors.tealLight, color: colors.tealDark }
                      : { color: colors.inkMuted }
                  }
                >
                  <Grid className="h-3.5 w-3.5" />
                </button>
                <button
                  type="button"
                  aria-label="List layout"
                  onClick={() => setPagesLayout('LIST')}
                  className="rounded p-1"
                  style={
                    pagesLayout === 'LIST'
                      ? { backgroundColor: colors.tealLight, color: colors.tealDark }
                      : { color: colors.inkMuted }
                  }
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
            <div
              className="space-y-1.5 rounded-xl border p-2"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
              }}
            >
              <div className="text-[11px] font-bold" style={{ color: colors.inkBold }}>
                Add Custom Chapter / Marker (Page {currentPage + 1})
              </div>
              <div className="flex gap-1.5">
                <input
                  type="text"
                  value={newChapterTitle}
                  onChange={(e) => setNewChapterTitle(e.target.value)}
                  placeholder="Chapter or topic title…"
                  className="min-w-0 flex-1 rounded-lg border px-2 py-1 text-xs"
                  style={{
                    backgroundColor: colors.bg,
                    borderColor: colors.border,
                    color: colors.inkBold,
                  }}
                />
                <button
                  type="button"
                  onClick={() => {
                    if (!newChapterTitle.trim()) return;
                    onAddCustomOutline(newChapterTitle.trim(), currentPage);
                    setNewChapterTitle('');
                  }}
                  className="flex items-center gap-1 rounded-lg px-2.5 py-1 text-xs font-bold"
                  style={{ backgroundColor: colors.teal, color: colors.onAccentText }}
                >
                  <Plus className="h-3.5 w-3.5" /> Add
                </button>
              </div>
            </div>

            {customOutline.length > 0 && (
              <div className="space-y-1.5">
                <div className="text-[10px] font-bold uppercase tracking-wider" style={{ color: colors.inkMuted }}>
                  Custom Sections
                </div>
                {renderOutlineItems(customOutline)}
              </div>
            )}

            <div className="space-y-1.5">
              <div className="text-[10px] font-bold uppercase tracking-wider" style={{ color: colors.inkMuted }}>
                PDF Table of Contents
              </div>
              {embeddedOutline.length > 0 ? (
                renderOutlineItems(embeddedOutline)
              ) : (
                <div
                  className="rounded-xl border border-dashed p-3 text-center text-[11px]"
                  style={{ borderColor: colors.border, color: colors.inkMuted }}
                >
                  No embedded PDF TOC found. Add your own study chapters above.
                </div>
              )}
            </div>
          </div>
        )}

        {tab === 'BOOKMARKS' && (
          // [DEPRECATED 2026-12-08] Reason: Replaced flat bookmarks list with PdfStudioHierarchicalBookmarksPane supporting nested folders, categories, importance filters, and JSON/Markdown import/export. Restore if: reverting Stage 3 bookmarks.
          <PdfStudioHierarchicalBookmarksPane
            bookmarks={hierarchicalBookmarks}
            currentPage={currentPage}
            onJumpToPage={onJumpToPage}
            onCreateBookmark={onCreateHierarchicalBookmark}
            onEditBookmark={onEditHierarchicalBookmark}
            onDeleteBookmark={onDeleteHierarchicalBookmark}
            onExportJson={onExportBookmarksJson}
            onExportMarkdown={onExportBookmarksMarkdown}
            onOpenImportModal={onOpenBookmarkImport}
          />
        )}

        {tab === 'HISTORY' && (
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <span className="text-[11px] font-bold" style={{ color: colors.inkMuted }}>Recent Visits</span>
              {readingHistory.length > 0 && (
                <button
                  type="button"
                  onClick={onClearReadingHistory}
                  className="text-[11px] font-semibold hover:underline"
                  style={{ color: colors.red }}
                >
                  Clear History
                </button>
              )}
            </div>
            {readingHistory.length === 0 ? (
              <div
                className="rounded-xl border border-dashed p-4 text-center text-xs"
                style={{ borderColor: colors.border, color: colors.inkMuted }}
              >
                Reading history is empty. Pages you study appear here automatically.
              </div>
            ) : (
              readingHistory.map((h) => (
                <button
                  key={h.id}
                  type="button"
                  onClick={() => onOpenDocumentHistoryItem(h)}
                  className="flex w-full items-center justify-between gap-2 rounded-xl border p-2 text-left text-xs"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                  }}
                >
                  <div className="min-w-0">
                    <div className="truncate font-semibold" style={{ color: colors.inkBold }}>
                      {h.documentTitle}
                    </div>
                    <div className="flex items-center gap-1 text-[10px]" style={{ color: colors.inkMuted }}>
                      <Clock className="h-2.5 w-2.5" />
                      Page {h.pageNumber + 1}
                    </div>
                  </div>
                  <span
                    className="shrink-0 rounded px-1.5 py-0.5 text-[10px] font-bold"
                    style={{ backgroundColor: colors.bg, color: colors.inkMuted }}
                  >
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
