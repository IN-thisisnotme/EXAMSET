import React, { useMemo, useRef, useState } from 'react';
import {
  Bookmark,
  ChevronRight,
  ChevronDown,
  Download,
  Edit3,
  Folder,
  FolderOpen,
  FolderPlus,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import type { BookmarkImportance, HierarchicalBookmark } from '../../types/studyDocs';
import {
  buildBookmarkTree,
  collectBookmarkDescendantIds,
  sanitizeBookmarkColor,
  type BookmarkTreeNode,
} from '../../utils/studyDocBookmarks';
import { useTheme } from '../../theme/ThemeProvider';

const BOOKMARK_COLOR_SWATCHES = ['#F59E0B', '#0F766E', '#2563EB', '#DC2626', '#7C3AED', '#059669'];
const IMPORTANCE_OPTIONS: BookmarkImportance[] = ['LOW', 'NORMAL', 'HIGH', 'CRITICAL'];

function filterBookmarkTree(
  nodes: BookmarkTreeNode[],
  importanceFilter: BookmarkImportance | null,
  categoryFilter: string
): BookmarkTreeNode[] {
  if (!importanceFilter && !categoryFilter.trim()) return nodes;
  const catLower = categoryFilter.trim().toLowerCase();
  const out: BookmarkTreeNode[] = [];
  for (const node of nodes) {
    const filteredChildren = filterBookmarkTree(node.children, importanceFilter, categoryFilter);
    const bm = node.bookmark;
    const impOk = !importanceFilter || (!bm.isFolder && bm.importance === importanceFilter);
    const catOk = !catLower || bm.category.trim().toLowerCase() === catLower;
    const selfMatch = bm.isFolder ? Boolean(catLower) && catOk && !importanceFilter : impOk && catOk;
    if (selfMatch || filteredChildren.length > 0) {
      out.push({ ...node, children: filteredChildren });
    }
  }
  return out;
}

function flattenVisibleTree(
  nodes: BookmarkTreeNode[],
  collapsedIds: Set<string>,
  forceExpandAll: boolean
): Array<{ node: BookmarkTreeNode; isExpanded: boolean }> {
  const out: Array<{ node: BookmarkTreeNode; isExpanded: boolean }> = [];
  const visit = (list: BookmarkTreeNode[]) => {
    for (const node of list) {
      const isExpanded = forceExpandAll || !collapsedIds.has(node.bookmark.id);
      out.push({ node, isExpanded });
      if (node.bookmark.isFolder && isExpanded && node.children.length > 0) {
        visit(node.children);
      }
    }
  };
  visit(nodes);
  return out;
}

interface PdfStudioHierarchicalBookmarksPaneProps {
  bookmarks: HierarchicalBookmark[];
  currentPage: number;
  onJumpToPage: (pageIndex: number) => void;
  onCreateBookmark: (isFolder: boolean, parentId: string | null) => void;
  onEditBookmark: (item: HierarchicalBookmark) => void;
  onDeleteBookmark: (bookmarkId: string, deleteChildren: boolean) => void;
  onExportJson: () => void;
  onExportMarkdown: () => void;
  onOpenImportModal: () => void;
  darkFlexcilSurface?: boolean;
}

export const PdfStudioHierarchicalBookmarksPane: React.FC<
  PdfStudioHierarchicalBookmarksPaneProps
> = ({
  bookmarks,
  currentPage,
  onJumpToPage,
  onCreateBookmark,
  onEditBookmark,
  onDeleteBookmark,
  onExportJson,
  onExportMarkdown,
  onOpenImportModal,
  darkFlexcilSurface = false,
}) => {
  const { colors, tokens } = useTheme();
  const paneInk = darkFlexcilSurface ? '#F5F5F7' : colors.inkBold;
  const paneMuted = darkFlexcilSurface ? '#8E8E93' : colors.inkMuted;
  const paneSurface = darkFlexcilSurface ? '#1C1C1E' : colors.surfaceVariant;
  const paneElevated = darkFlexcilSurface ? '#242428' : colors.surfaceElevated;
  const paneIdleSurface = darkFlexcilSurface ? '#1C1C1E' : colors.surface;
  const paneBorder = darkFlexcilSurface ? '#2C2C2E' : colors.border;
  const paneAccent = darkFlexcilSurface ? '#F5B731' : colors.teal;
  const paneAccentText = darkFlexcilSurface ? '#F5B731' : colors.tealDark;
  const paneAccentBtnText = darkFlexcilSurface ? '#111111' : colors.onAccentText;
  const paneAmberBg = darkFlexcilSurface ? 'rgba(245, 183, 49, 0.16)' : colors.amberLight;
  const paneTealBg = darkFlexcilSurface ? 'rgba(245, 183, 49, 0.18)' : colors.tealLight;
  const [collapsedIds, setCollapsedIds] = useState<Set<string>>(() => new Set());
  const [importanceFilter, setImportanceFilter] = useState<BookmarkImportance | null>(null);
  const [categoryFilter, setCategoryFilter] = useState<string>('');
  const [confirmDeleteFolder, setConfirmDeleteFolder] = useState<HierarchicalBookmark | null>(null);

  const availableCategories = useMemo(() => {
    const map = new Map<string, string>();
    for (const b of bookmarks) {
      const clean = b.category.trim();
      if (clean && !map.has(clean.toLowerCase())) {
        map.set(clean.toLowerCase(), clean);
      }
    }
    return Array.from(map.values()).sort((a, b) => a.localeCompare(b));
  }, [bookmarks]);

  const fullTree = useMemo(() => buildBookmarkTree(bookmarks), [bookmarks]);
  const filteredTree = useMemo(
    () => filterBookmarkTree(fullTree, importanceFilter, categoryFilter),
    [fullTree, importanceFilter, categoryFilter]
  );
  const hasFilter = Boolean(importanceFilter) || Boolean(categoryFilter.trim());
  const visibleRows = useMemo(
    () => flattenVisibleTree(filteredTree, collapsedIds, hasFilter),
    [filteredTree, collapsedIds, hasFilter]
  );

  return (
    <div className="space-y-2.5">
      <div className="flex flex-wrap gap-1.5">
        <button
          type="button"
          onClick={() => onCreateBookmark(false, null)}
          className="flex flex-1 items-center justify-center gap-1 rounded-lg px-2 py-1.5 text-[11px] font-bold"
          style={{ backgroundColor: paneAccent, color: paneAccentBtnText }}
        >
          <Bookmark className="h-3.5 w-3.5" />
          + Page {currentPage + 1}
        </button>
        <button
          type="button"
          onClick={() => onCreateBookmark(true, null)}
          className="flex items-center justify-center gap-1 rounded-lg border px-2 py-1.5 text-[11px] font-bold"
          style={{
            backgroundColor: paneSurface,
            borderColor: paneBorder,
            color: paneAccentText,
          }}
        >
          <FolderPlus className="h-3.5 w-3.5" />
          Folder
        </button>
      </div>

      <div className="flex flex-wrap gap-1">
        <button
          type="button"
          disabled={bookmarks.length === 0}
          onClick={onExportJson}
          className="flex items-center gap-1 rounded-lg border px-2 py-1 text-[10px] font-bold disabled:opacity-40"
          style={{ borderColor: paneBorder, color: paneInk }}
        >
          <Download className="h-3 w-3" /> JSON
        </button>
        <button
          type="button"
          disabled={bookmarks.length === 0}
          onClick={onExportMarkdown}
          className="flex items-center gap-1 rounded-lg border px-2 py-1 text-[10px] font-bold disabled:opacity-40"
          style={{ borderColor: paneBorder, color: paneInk }}
        >
          <Download className="h-3 w-3" /> Markdown
        </button>
        <button
          type="button"
          onClick={onOpenImportModal}
          className="flex items-center gap-1 rounded-lg border px-2 py-1 text-[10px] font-bold"
          style={{ borderColor: paneBorder, color: paneAccentText }}
        >
          <Upload className="h-3 w-3" /> Import
        </button>
      </div>

      {bookmarks.length > 0 && (
        <div className="flex flex-wrap gap-1">
          <button
            type="button"
            onClick={() => setImportanceFilter(null)}
            className="rounded-full border px-2 py-0.5 text-[10px] font-bold"
            style={{
              backgroundColor: importanceFilter === null ? paneTealBg : paneIdleSurface,
              borderColor: importanceFilter === null ? paneAccent : paneBorder,
              color: importanceFilter === null ? paneAccentText : paneMuted,
            }}
          >
            All ({bookmarks.length})
          </button>
          {IMPORTANCE_OPTIONS.map((imp) => (
            <button
              key={imp}
              type="button"
              onClick={() => setImportanceFilter((prev) => (prev === imp ? null : imp))}
              className="rounded-full border px-2 py-0.5 text-[10px] font-bold"
              style={{
                backgroundColor: importanceFilter === imp ? paneAmberBg : paneIdleSurface,
                borderColor: importanceFilter === imp ? paneAccent : paneBorder,
                color: importanceFilter === imp ? paneInk : paneMuted,
              }}
            >
              {imp[0] + imp.slice(1).toLowerCase()}
            </button>
          ))}
        </div>
      )}

      {availableCategories.length > 0 && (
        <div className="flex flex-wrap gap-1">
          {availableCategories.map((cat) => {
            const active = categoryFilter.toLowerCase() === cat.toLowerCase();
            return (
              <button
                key={cat}
                type="button"
                onClick={() => setCategoryFilter(active ? '' : cat)}
                className="rounded-full border px-2 py-0.5 text-[10px] font-semibold"
                style={{
                  backgroundColor: active ? paneTealBg : paneIdleSurface,
                  borderColor: active ? paneAccent : paneBorder,
                  color: active ? paneAccentText : paneMuted,
                }}
              >
                #{cat}
              </button>
            );
          })}
        </div>
      )}

      {visibleRows.length === 0 ? (
        <div
          className="rounded-xl border border-dashed p-4 text-center text-xs"
          style={{ borderColor: paneBorder, color: paneMuted }}
        >
          {bookmarks.length === 0
            ? 'No bookmarks or folders yet. Create one above while reading.'
            : 'No bookmarks match the selected filter.'}
        </div>
      ) : (
        <div className="space-y-1.5">
          {visibleRows.map(({ node, isExpanded }) => {
            const bm = node.bookmark;
            const colorHex = sanitizeBookmarkColor(bm.colorHex);
            const isCurrent = !bm.isFolder && bm.pageNumber === currentPage;
            return (
              <div
                key={bm.id}
                style={{
                  marginLeft: `${Math.min(6, node.depth) * 10}px`,
                  backgroundColor: isCurrent
                    ? paneAmberBg
                    : bm.isFolder
                    ? paneElevated
                    : paneSurface,
                  borderColor: isCurrent ? paneAccent : paneBorder,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
                className="flex items-start gap-1.5 border p-2 text-xs"
              >
                <span
                  className="mt-1 h-2.5 w-2.5 shrink-0 rounded-full"
                  style={{ backgroundColor: colorHex }}
                />
                {bm.isFolder && (
                  <button
                    type="button"
                    aria-label={isExpanded ? 'Collapse folder' : 'Expand folder'}
                    onClick={() =>
                      setCollapsedIds((prev) => {
                        const next = new Set(prev);
                        if (next.has(bm.id)) next.delete(bm.id);
                        else next.add(bm.id);
                        return next;
                      })
                    }
                    className="mt-0.5 flex items-center gap-0.5"
                    style={{ color: paneMuted }}
                  >
                    {isExpanded ? (
                      <ChevronDown className="h-3.5 w-3.5" />
                    ) : (
                      <ChevronRight className="h-3.5 w-3.5" />
                    )}
                    {isExpanded ? (
                      <FolderOpen className="h-3.5 w-3.5" style={{ color: colorHex }} />
                    ) : (
                      <Folder className="h-3.5 w-3.5" style={{ color: colorHex }} />
                    )}
                  </button>
                )}

                <button
                  type="button"
                  onClick={() => {
                    if (bm.isFolder) {
                      setCollapsedIds((prev) => {
                        const next = new Set(prev);
                        if (next.has(bm.id)) next.delete(bm.id);
                        else next.add(bm.id);
                        return next;
                      });
                    } else {
                      onJumpToPage(bm.pageNumber);
                    }
                  }}
                  className="min-w-0 flex-1 text-left"
                >
                  <div
                    className={`truncate ${bm.isFolder ? 'font-extrabold' : 'font-bold'}`}
                    style={{ color: paneInk }}
                  >
                    {bm.title}
                  </div>
                  <div className="mt-0.5 flex flex-wrap items-center gap-1.5 text-[10px]">
                    <span className="font-bold" style={{ color: paneAccentText }}>
                      {bm.isFolder ? `${node.children.length} item(s)` : `p.${bm.pageNumber + 1}`}
                    </span>
                    {!bm.isFolder && bm.importance !== 'NORMAL' && (
                      <span
                        className="font-extrabold"
                        style={{ color: bm.importance === 'CRITICAL' ? colors.red : paneAccent }}
                      >
                        {bm.importance}
                      </span>
                    )}
                    {bm.category && (
                      <span style={{ color: paneMuted }}>#{bm.category}</span>
                    )}
                  </div>
                  {!bm.isFolder && bm.anchorSnippet && (
                    <div
                      className="mt-0.5 line-clamp-2 text-[10px] italic"
                      style={{ color: paneMuted }}
                    >
                      "{bm.anchorSnippet}"
                    </div>
                  )}
                </button>

                <div className="flex shrink-0 items-center gap-0.5">
                  {bm.isFolder && (
                    <button
                      type="button"
                      aria-label={`Add bookmark inside ${bm.title}`}
                      onClick={() => onCreateBookmark(false, bm.id)}
                      className="rounded p-1"
                      style={{ color: paneAccentText }}
                    >
                      <Bookmark className="h-3 w-3" />
                    </button>
                  )}
                  <button
                    type="button"
                    aria-label={`Edit ${bm.title}`}
                    onClick={() => onEditBookmark(bm)}
                    className="rounded p-1"
                    style={{ color: paneMuted }}
                  >
                    <Edit3 className="h-3 w-3" />
                  </button>
                  <button
                    type="button"
                    aria-label={`Delete ${bm.title}`}
                    onClick={() => {
                      const hasChildren = bm.isFolder && bookmarks.some((x) => x.parentId === bm.id);
                      if (hasChildren) {
                        setConfirmDeleteFolder(bm);
                      } else {
                        onDeleteBookmark(bm.id, true);
                      }
                    }}
                    className="rounded p-1"
                    style={{ color: colors.red }}
                  >
                    <Trash2 className="h-3 w-3" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {confirmDeleteFolder && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.55)' }}
          onClick={() => setConfirmDeleteFolder(null)}
        >
          <div
            role="dialog"
            aria-modal="true"
            className="w-full max-w-sm space-y-3 border p-4 shadow-2xl"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <h4 className="text-sm font-black" style={{ color: colors.inkBold }}>
              Delete Folder "{confirmDeleteFolder.title}"?
            </h4>
            <p className="text-xs" style={{ color: colors.inkMuted }}>
              Delete nested bookmarks inside this folder too, or keep them at top level?
            </p>
            <div className="flex flex-wrap justify-end gap-2">
              <button
                type="button"
                onClick={() => setConfirmDeleteFolder(null)}
                className="rounded-lg border px-3 py-1.5 text-xs font-bold"
                style={{ borderColor: colors.border, color: colors.inkMuted }}
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  onDeleteBookmark(confirmDeleteFolder.id, false);
                  setConfirmDeleteFolder(null);
                }}
                className="rounded-lg border px-3 py-1.5 text-xs font-bold"
                style={{ borderColor: colors.teal, color: colors.tealDark }}
              >
                Keep Items
              </button>
              <button
                type="button"
                onClick={() => {
                  onDeleteBookmark(confirmDeleteFolder.id, true);
                  setConfirmDeleteFolder(null);
                }}
                className="rounded-lg px-3 py-1.5 text-xs font-bold"
                style={{ backgroundColor: colors.red, color: '#FFFFFF' }}
              >
                Delete All
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

interface PdfStudioBookmarkEditorModalProps {
  isOpen: boolean;
  initialItem: HierarchicalBookmark | null;
  initialIsFolder: boolean;
  initialParentId: string | null;
  currentPage: number;
  totalPages: number;
  allBookmarks: HierarchicalBookmark[];
  onClose: () => void;
  onSave: (payload: {
    bookmarkId?: string;
    title: string;
    isFolder: boolean;
    parentId: string | null;
    pageNumber: number;
    description: string;
    category: string;
    colorHex: string;
    importance: BookmarkImportance;
    anchorSnippet: string;
  }) => void;
  onDeleteExisting?: (bookmarkId: string) => void;
}

export const PdfStudioBookmarkEditorModal: React.FC<PdfStudioBookmarkEditorModalProps> = ({
  isOpen,
  initialItem,
  initialIsFolder,
  initialParentId,
  currentPage,
  totalPages,
  allBookmarks,
  onClose,
  onSave,
  onDeleteExisting,
}) => {
  const { colors, tokens } = useTheme();
  const safeMaxPage = Math.max(1, totalPages || 1);

  const [isFolder, setIsFolder] = useState<boolean>(initialItem?.isFolder ?? initialIsFolder);
  const [titleDraft, setTitleDraft] = useState<string>(
    initialItem?.title ?? (initialIsFolder ? '' : `Page ${currentPage + 1}`)
  );
  const [pageInput, setPageInput] = useState<string>(
    String((initialItem?.pageNumber ?? currentPage) + 1)
  );
  const [parentId, setParentId] = useState<string | null>(
    initialItem?.parentId ?? initialParentId ?? null
  );
  const [importance, setImportance] = useState<BookmarkImportance>(
    initialItem?.importance ?? 'NORMAL'
  );
  const [categoryDraft, setCategoryDraft] = useState<string>(initialItem?.category ?? '');
  const [colorHex, setColorHex] = useState<string>(
    sanitizeBookmarkColor(initialItem?.colorHex, '#F59E0B')
  );
  const [anchorDraft, setAnchorDraft] = useState<string>(initialItem?.anchorSnippet ?? '');
  const [descriptionDraft, setDescriptionDraft] = useState<string>(
    initialItem?.description ?? ''
  );

  React.useEffect(() => {
    if (!isOpen) return;
    const f = initialItem?.isFolder ?? initialIsFolder;
    setIsFolder(f);
    setTitleDraft(initialItem?.title ?? (f ? '' : `Page ${currentPage + 1}`));
    setPageInput(String((initialItem?.pageNumber ?? currentPage) + 1));
    setParentId(initialItem?.parentId ?? initialParentId ?? null);
    setImportance(initialItem?.importance ?? 'NORMAL');
    setCategoryDraft(initialItem?.category ?? '');
    setColorHex(sanitizeBookmarkColor(initialItem?.colorHex, '#F59E0B'));
    setAnchorDraft(initialItem?.anchorSnippet ?? '');
    setDescriptionDraft(initialItem?.description ?? '');
  }, [isOpen, initialItem, initialIsFolder, initialParentId, currentPage]);

  const selectableFolders = useMemo(() => {
    const blocked = initialItem
      ? collectBookmarkDescendantIds(initialItem.id, allBookmarks)
      : new Set<string>();
    return allBookmarks
      .filter((b) => b.isFolder && !blocked.has(b.id))
      .sort((a, b) => a.title.localeCompare(b.title));
  }, [initialItem, allBookmarks]);

  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        className="w-full max-w-md max-h-[90dvh] overflow-y-auto space-y-3 border p-4 shadow-2xl"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between">
          <h3 className="flex items-center gap-1.5 text-sm font-black" style={{ color: colors.inkBold }}>
            {isFolder ? (
              <Folder className="h-4 w-4" style={{ color: colors.teal }} />
            ) : (
              <Bookmark className="h-4 w-4" style={{ color: colors.amber }} />
            )}
            <span>
              {initialItem
                ? isFolder
                  ? 'Edit Bookmark Folder'
                  : 'Edit Bookmark'
                : isFolder
                ? 'New Bookmark Folder'
                : 'Save Bookmark'}
            </span>
          </h3>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close bookmark editor"
            className="flex h-8 w-8 items-center justify-center"
          >
            <X className="h-4 w-4" style={{ color: colors.muted }} />
          </button>
        </div>

        {!initialItem && (
          <div className="flex gap-1.5">
            <button
              type="button"
              onClick={() => setIsFolder(false)}
              className="rounded-lg border px-3 py-1 text-xs font-bold"
              style={{
                backgroundColor: !isFolder ? colors.tealLight : colors.surfaceVariant,
                borderColor: !isFolder ? colors.teal : colors.border,
                color: !isFolder ? colors.tealDark : colors.inkBold,
              }}
            >
              Page Bookmark
            </button>
            <button
              type="button"
              onClick={() => setIsFolder(true)}
              className="rounded-lg border px-3 py-1 text-xs font-bold"
              style={{
                backgroundColor: isFolder ? colors.tealLight : colors.surfaceVariant,
                borderColor: isFolder ? colors.teal : colors.border,
                color: isFolder ? colors.tealDark : colors.inkBold,
              }}
            >
              Folder
            </button>
          </div>
        )}

        <div className="space-y-1">
          <label className="block text-xs font-bold" style={{ color: colors.inkMuted }}>
            {isFolder ? 'Folder Name' : 'Bookmark Title'}
          </label>
          <input
            type="text"
            value={titleDraft}
            onChange={(e) => setTitleDraft(e.target.value)}
            placeholder={isFolder ? 'e.g., Constitutional Amendments' : `Page ${currentPage + 1}`}
            className="w-full min-h-[40px] border px-3 py-1.5 text-xs"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          />
        </div>

        {!isFolder && (
          <div className="space-y-1">
            <label className="block text-xs font-bold" style={{ color: colors.inkMuted }}>
              Page (1–{safeMaxPage})
            </label>
            <input
              type="number"
              min={1}
              max={safeMaxPage}
              value={pageInput}
              onChange={(e) => setPageInput(e.target.value)}
              className="w-28 min-h-[38px] border px-2.5 py-1 text-xs"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            />
          </div>
        )}

        {(selectableFolders.length > 0 || parentId) && (
          <div className="space-y-1">
            <label className="block text-xs font-bold" style={{ color: colors.inkMuted }}>
              Parent Folder
            </label>
            <select
              value={parentId || ''}
              onChange={(e) => setParentId(e.target.value || null)}
              className="w-full min-h-[38px] border px-2.5 py-1 text-xs"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <option value="">Root (Top Level)</option>
              {selectableFolders.map((fld) => (
                <option key={fld.id} value={fld.id}>
                  {fld.title}
                </option>
              ))}
            </select>
          </div>
        )}

        {!isFolder && (
          <div className="space-y-1">
            <label className="block text-xs font-bold" style={{ color: colors.inkMuted }}>
              Revision Importance
            </label>
            <div className="flex flex-wrap gap-1.5">
              {IMPORTANCE_OPTIONS.map((imp) => (
                <button
                  key={imp}
                  type="button"
                  onClick={() => setImportance(imp)}
                  className="rounded-lg border px-2.5 py-1 text-xs font-bold"
                  style={{
                    backgroundColor: importance === imp ? colors.amberLight : colors.surfaceVariant,
                    borderColor: importance === imp ? colors.amber : colors.border,
                    color: colors.inkBold,
                  }}
                >
                  {imp[0] + imp.slice(1).toLowerCase()}
                </button>
              ))}
            </div>
          </div>
        )}

        <div className="space-y-1">
          <label className="block text-xs font-bold" style={{ color: colors.inkMuted }}>
            Category / Topic (optional)
          </label>
          <input
            type="text"
            value={categoryDraft}
            onChange={(e) => setCategoryDraft(e.target.value)}
            placeholder="e.g., Polity, Economy, Current Affairs"
            className="w-full min-h-[38px] border px-2.5 py-1 text-xs"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          />
        </div>

        <div className="space-y-1">
          <label className="block text-xs font-bold" style={{ color: colors.inkMuted }}>
            Color Tag
          </label>
          <div className="flex items-center gap-2">
            {BOOKMARK_COLOR_SWATCHES.map((hex) => (
              <button
                key={hex}
                type="button"
                aria-label={`Select color ${hex}`}
                onClick={() => setColorHex(hex)}
                className="h-7 w-7 rounded-full border-2"
                style={{
                  backgroundColor: hex,
                  borderColor: colorHex.toUpperCase() === hex ? colors.inkBold : 'transparent',
                }}
              />
            ))}
          </div>
        </div>

        {!isFolder && (
          <div className="space-y-1">
            <label className="block text-xs font-bold" style={{ color: colors.inkMuted }}>
              Passage Anchor / Quote (optional)
            </label>
            <textarea
              rows={2}
              value={anchorDraft}
              onChange={(e) => setAnchorDraft(e.target.value)}
              placeholder="Paste or type a key passage phrase…"
              className="w-full border px-2.5 py-1.5 text-xs"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            />
          </div>
        )}

        <div className="space-y-1">
          <label className="block text-xs font-bold" style={{ color: colors.inkMuted }}>
            Revision Notes (optional)
          </label>
          <textarea
            rows={2}
            value={descriptionDraft}
            onChange={(e) => setDescriptionDraft(e.target.value)}
            className="w-full border px-2.5 py-1.5 text-xs"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          />
        </div>

        <div className="flex items-center justify-between pt-2">
          {initialItem && onDeleteExisting ? (
            <button
              type="button"
              onClick={() => {
                onDeleteExisting(initialItem.id);
                onClose();
              }}
              className="min-h-[38px] border px-3 py-1.5 text-xs font-bold"
              style={{
                borderColor: colors.red,
                color: colors.red,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Delete
            </button>
          ) : (
            <span />
          )}
          <div className="flex gap-2">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[38px] border px-3 py-1.5 text-xs font-bold"
              style={{
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Cancel
            </button>
            <button
              type="button"
              onClick={() => {
                const oneBased = Number.parseInt(pageInput, 10);
                const zeroBased = Number.isFinite(oneBased)
                  ? Math.min(safeMaxPage - 1, Math.max(0, oneBased - 1))
                  : currentPage;
                onSave({
                  bookmarkId: initialItem?.id,
                  title: titleDraft,
                  isFolder,
                  parentId,
                  pageNumber: zeroBased,
                  description: descriptionDraft,
                  category: categoryDraft,
                  colorHex,
                  importance,
                  anchorSnippet: anchorDraft,
                });
                onClose();
              }}
              className="min-h-[38px] px-4 py-1.5 text-xs font-extrabold"
              style={{
                backgroundColor: colors.teal,
                color: colors.onAccentText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              {initialItem ? 'Update' : 'Save'}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};

interface PdfStudioBookmarkImportModalProps {
  isOpen: boolean;
  onClose: () => void;
  onImportRaw: (rawContent: string, isMarkdown: boolean, replaceExisting: boolean) => void;
}

export const PdfStudioBookmarkImportModal: React.FC<PdfStudioBookmarkImportModalProps> = ({
  isOpen,
  onClose,
  onImportRaw,
}) => {
  const { colors, tokens } = useTheme();
  const fileRef = useRef<HTMLInputElement | null>(null);
  const [rawDraft, setRawDraft] = useState<string>('');
  const [isMarkdown, setIsMarkdown] = useState<boolean>(false);
  const [replaceExisting, setReplaceExisting] = useState<boolean>(false);

  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        className="w-full max-w-md space-y-3 border p-4 shadow-2xl"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between">
          <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
            Import Bookmarks (JSON / Markdown)
          </h3>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close import modal"
            className="flex h-8 w-8 items-center justify-center"
          >
            <X className="h-4 w-4" style={{ color: colors.muted }} />
          </button>
        </div>

        <input
          ref={fileRef}
          type="file"
          accept=".json,.md,.markdown,.txt,application/json,text/markdown,text/plain"
          className="hidden"
          onChange={async (e) => {
            const file = e.target.files?.[0];
            if (!file) return;
            const text = await file.text();
            const md = /\.(md|markdown|txt)$/i.test(file.name) && !text.trim().startsWith('{');
            onImportRaw(text, md, replaceExisting);
            if (fileRef.current) fileRef.current.value = '';
            onClose();
          }}
        />

        <button
          type="button"
          onClick={() => fileRef.current?.click()}
          className="flex min-h-[40px] w-full items-center justify-center gap-1.5 border text-xs font-bold"
          style={{
            borderColor: colors.teal,
            color: colors.tealDark,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <Upload className="h-3.5 w-3.5" />
          Choose .json or .md File
        </button>

        <div className="flex gap-2">
          <button
            type="button"
            onClick={() => setIsMarkdown(false)}
            className="rounded-lg border px-2.5 py-1 text-xs font-bold"
            style={{
              backgroundColor: !isMarkdown ? colors.tealLight : colors.surfaceVariant,
              borderColor: !isMarkdown ? colors.teal : colors.border,
              color: !isMarkdown ? colors.tealDark : colors.inkBold,
            }}
          >
            JSON Paste
          </button>
          <button
            type="button"
            onClick={() => setIsMarkdown(true)}
            className="rounded-lg border px-2.5 py-1 text-xs font-bold"
            style={{
              backgroundColor: isMarkdown ? colors.tealLight : colors.surfaceVariant,
              borderColor: isMarkdown ? colors.teal : colors.border,
              color: isMarkdown ? colors.tealDark : colors.inkBold,
            }}
          >
            Markdown Paste
          </button>
        </div>

        <label className="flex items-center gap-2 text-xs font-semibold" style={{ color: colors.inkBold }}>
          <input
            type="checkbox"
            checked={replaceExisting}
            onChange={(e) => setReplaceExisting(e.target.checked)}
          />
          Replace existing bookmarks on this document
        </label>

        <textarea
          rows={5}
          value={rawDraft}
          onChange={(e) => setRawDraft(e.target.value)}
          placeholder={isMarkdown ? '- **Folder** [Folder]\n  - [p.3] Article 21' : '{"bookmarks": [...]}'}
          className="w-full border px-2.5 py-1.5 text-xs"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
            color: colors.inkBold,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        />

        <div className="flex justify-end gap-2">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[38px] border px-3 py-1.5 text-xs font-bold"
            style={{ borderColor: colors.border, color: colors.inkMuted }}
          >
            Cancel
          </button>
          <button
            type="button"
            disabled={!rawDraft.trim()}
            onClick={() => {
              onImportRaw(rawDraft, isMarkdown, replaceExisting);
              setRawDraft('');
              onClose();
            }}
            className="min-h-[38px] px-4 py-1.5 text-xs font-extrabold disabled:opacity-40"
            style={{
              backgroundColor: colors.teal,
              color: colors.onAccentText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Import Text
          </button>
        </div>
      </div>
    </div>
  );
};
