import {
  normalizeStudyDocBookmarks,
  type BookmarkImportance,
  type DocumentOutlineNode,
  type HierarchicalBookmark,
  type NormalizedRect,
} from '../types/studyDocs';

export interface BookmarkTreeNode {
  bookmark: HierarchicalBookmark;
  depth: number;
  children: BookmarkTreeNode[];
}

export interface BookmarkImportParseResult {
  imported: HierarchicalBookmark[];
  skippedCount: number;
  warnings: string[];
}

export const MAX_IMPORT_BOOKMARKS = 1000;
export const MAX_BOOKMARK_TREE_DEPTH = 10;

const SAFE_HEX_COLOR_REGEX = /^#[0-9A-Fa-f]{6}$/;

export function sanitizeBookmarkColor(raw: unknown, fallback = '#F59E0B'): string {
  const s = typeof raw === 'string' ? raw.trim() : '';
  return SAFE_HEX_COLOR_REGEX.test(s) ? s.toUpperCase() : fallback;
}

export function sanitizeBookmarkText(raw: unknown, maxLen = 160): string {
  if (typeof raw !== 'string') return '';
  return raw.replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, '').trim().slice(0, maxLen);
}

function sanitizeRect(raw: unknown): NormalizedRect | null {
  if (!raw || typeof raw !== 'object') return null;
  const obj = raw as Record<string, unknown>;
  const x = Number(obj.x);
  const y = Number(obj.y);
  const w = Number(obj.width);
  const h = Number(obj.height);
  if (![x, y, w, h].every((v) => Number.isFinite(v))) return null;
  return {
    x: Math.min(1, Math.max(0, x)),
    y: Math.min(1, Math.max(0, y)),
    width: Math.min(1, Math.max(0.001, w)),
    height: Math.min(1, Math.max(0.001, h)),
  };
}

function normalizeImportance(raw: unknown): BookmarkImportance {
  const s = typeof raw === 'string' ? raw.trim().toUpperCase() : '';
  if (s === 'LOW' || s === 'NORMAL' || s === 'HIGH' || s === 'CRITICAL') return s;
  return 'NORMAL';
}

export function wouldCreateBookmarkCycle(
  bookmarkId: string,
  candidateParentId: string | null | undefined,
  byId: Map<string, HierarchicalBookmark>
): boolean {
  if (!candidateParentId) return false;
  if (candidateParentId === bookmarkId) return true;
  let cursor: string | null | undefined = candidateParentId;
  const visited = new Set<string>([bookmarkId]);
  let depth = 0;
  while (cursor) {
    if (visited.has(cursor)) return true;
    visited.add(cursor);
    depth++;
    if (depth >= MAX_BOOKMARK_TREE_DEPTH) return true;
    const parent = byId.get(cursor);
    if (!parent) break;
    if (!parent.isFolder) return true;
    cursor = parent.parentId;
  }
  return false;
}

export function buildBookmarkTree(items: HierarchicalBookmark[]): BookmarkTreeNode[] {
  const sorted = [...items].sort(
    (a, b) =>
      Number(b.isFolder) - Number(a.isFolder) ||
      a.sortOrder - b.sortOrder ||
      a.pageNumber - b.pageNumber ||
      a.createdAt - b.createdAt
  );
  const byId = new Map<string, HierarchicalBookmark>();
  for (const item of sorted) byId.set(item.id, item);

  const childrenMap = new Map<string | null, HierarchicalBookmark[]>();
  for (const item of sorted) {
    const validParent =
      item.parentId &&
      item.parentId !== item.id &&
      byId.get(item.parentId)?.isFolder === true &&
      !wouldCreateBookmarkCycle(item.id, item.parentId, byId)
        ? item.parentId
        : null;
    const list = childrenMap.get(validParent) || [];
    list.push(item);
    childrenMap.set(validParent, list);
  }

  const visited = new Set<string>();
  const walk = (parentId: string | null, depth: number): BookmarkTreeNode[] => {
    if (depth > MAX_BOOKMARK_TREE_DEPTH) return [];
    const out: BookmarkTreeNode[] = [];
    for (const item of childrenMap.get(parentId) || []) {
      if (visited.has(item.id)) continue;
      visited.add(item.id);
      out.push({
        bookmark: item,
        depth,
        children: item.isFolder ? walk(item.id, depth + 1) : [],
      });
    }
    return out;
  };
  return walk(null, 0);
}

export function flattenBookmarkTree(nodes: BookmarkTreeNode[]): BookmarkTreeNode[] {
  const out: BookmarkTreeNode[] = [];
  const visit = (list: BookmarkTreeNode[]) => {
    for (const node of list) {
      out.push(node);
      if (node.children.length > 0) visit(node.children);
    }
  };
  visit(nodes);
  return out;
}

export function collectBookmarkDescendantIds(
  rootId: string,
  allItems: HierarchicalBookmark[]
): Set<string> {
  const result = new Set<string>([rootId]);
  let changed = true;
  while (changed) {
    changed = false;
    for (const item of allItems) {
      if (item.parentId && result.has(item.parentId) && !result.has(item.id)) {
        result.add(item.id);
        changed = true;
      }
    }
  }
  return result;
}

export function legacyBookmarksToHierarchical(
  documentId: string,
  legacyBookmarks: unknown,
  existing: HierarchicalBookmark[]
): HierarchicalBookmark[] {
  const existingPages = new Set(existing.filter((b) => !b.isFolder).map((b) => b.pageNumber));
  const legacyList = normalizeStudyDocBookmarks(legacyBookmarks);
  const now = Date.now();
  return legacyList
    .filter((bm) => !existingPages.has(bm.page))
    .map((bm, idx) => ({
      id: `legacy_${documentId}_${bm.page}`,
      documentId,
      parentId: null,
      isFolder: false,
      pageNumber: Math.max(0, bm.page),
      title: sanitizeBookmarkText(bm.label, 120) || `Page ${bm.page + 1}`,
      description: '',
      category: '',
      colorHex: '#F59E0B',
      importance: 'NORMAL',
      anchorSnippet: '',
      anchorRect: null,
      sortOrder: idx,
      createdAt: bm.createdAt && bm.createdAt > 0 ? bm.createdAt : now,
      updatedAt: bm.createdAt && bm.createdAt > 0 ? bm.createdAt : now,
    }));
}

export function exportBookmarksToJson(
  documentTitle: string,
  bookmarks: HierarchicalBookmark[]
): string {
  return JSON.stringify(
    {
      format: 'examset_hierarchical_bookmarks',
      schemaVersion: 1,
      documentTitle: sanitizeBookmarkText(documentTitle, 140),
      exportedAt: Date.now(),
      bookmarks: bookmarks.map((b) => ({
        ...b,
        colorHex: sanitizeBookmarkColor(b.colorHex),
      })),
    },
    null,
    2
  );
}

export function exportBookmarksToMarkdown(
  documentTitle: string,
  bookmarks: HierarchicalBookmark[]
): string {
  const title = sanitizeBookmarkText(documentTitle, 140) || 'Study Document';
  const lines: string[] = [`# Bookmarks — ${title}`, ''];
  const tree = buildBookmarkTree(bookmarks);
  const writeNodes = (nodes: BookmarkTreeNode[], indentLevel: number) => {
    const indent = '  '.repeat(Math.min(8, Math.max(0, indentLevel)));
    for (const node of nodes) {
      const bm = node.bookmark;
      if (bm.isFolder) {
        const cat = bm.category ? ` (\`${bm.category}\`)` : '';
        lines.push(`${indent}- **${bm.title}** [Folder]${cat}`);
      } else {
        const imp = bm.importance !== 'NORMAL' ? ` **[${bm.importance}]**` : '';
        const cat = bm.category ? ` #${bm.category.replace(/\s+/g, '_')}` : '';
        lines.push(`${indent}- [p.${bm.pageNumber + 1}] ${bm.title}${imp}${cat}`);
        if (bm.anchorSnippet) lines.push(`${indent}  > ${bm.anchorSnippet}`);
        if (bm.description) lines.push(`${indent}  - ${bm.description}`);
      }
      if (node.children.length > 0) writeNodes(node.children, indentLevel + 1);
    }
  };
  writeNodes(tree, 0);
  return lines.join('\n') + '\n';
}

export function parseImportedBookmarksJson(
  rawJson: string,
  targetDocumentId: string,
  maxPages: number
): BookmarkImportParseResult {
  if (rawJson.length > 2 * 1024 * 1024) {
    throw new Error('Bookmark import file exceeds 2 MB safety limit.');
  }
  const parsed = JSON.parse(rawJson.trim()) as unknown;
  const arr = Array.isArray(parsed)
    ? parsed
    : parsed && typeof parsed === 'object' && Array.isArray((parsed as { bookmarks?: unknown }).bookmarks)
    ? ((parsed as { bookmarks: unknown[] }).bookmarks)
    : null;
  if (!arr) {
    throw new Error("Missing 'bookmarks' array in JSON payload.");
  }

  const warnings: string[] = [];
  if (arr.length > MAX_IMPORT_BOOKMARKS) {
    warnings.push(`Truncated import to first ${MAX_IMPORT_BOOKMARKS} bookmarks.`);
  }
  const count = Math.min(arr.length, MAX_IMPORT_BOOKMARKS);
  const safeMaxPage = Math.max(0, (maxPages || 1) - 1);
  const now = Date.now();
  const seenIds = new Set<string>();
  const rawItems: HierarchicalBookmark[] = [];
  let skippedCount = 0;

  for (let i = 0; i < count; i++) {
    const raw = arr[i];
    if (!raw || typeof raw !== 'object') {
      skippedCount++;
      continue;
    }
    const obj = raw as Record<string, unknown>;
    const title = sanitizeBookmarkText(obj.title ?? obj.label, 140);
    if (!title) {
      skippedCount++;
      continue;
    }
    const baseId =
      sanitizeBookmarkText(obj.id, 80).replace(/[^a-zA-Z0-9_.-]/g, '_') ||
      `imp_${targetDocumentId}_${i}`;
    const id = seenIds.has(baseId) ? `${baseId}_${i}` : baseId;
    seenIds.add(id);

    const parentCandidate = sanitizeBookmarkText(obj.parentId, 80);
    const parentId =
      parentCandidate && parentCandidate !== 'null' && parentCandidate !== id
        ? parentCandidate
        : null;
    const rawPage = Number(obj.pageNumber ?? obj.page ?? 0);
    const pageNumber = Number.isFinite(rawPage)
      ? Math.min(safeMaxPage, Math.max(0, Math.trunc(rawPage)))
      : 0;

    rawItems.push({
      id,
      documentId: targetDocumentId,
      parentId,
      isFolder: Boolean(obj.isFolder),
      pageNumber,
      title,
      description: sanitizeBookmarkText(obj.description, 400),
      category: sanitizeBookmarkText(obj.category, 60),
      colorHex: sanitizeBookmarkColor(obj.colorHex),
      importance: normalizeImportance(obj.importance),
      anchorSnippet: sanitizeBookmarkText(obj.anchorSnippet, 240),
      anchorRect: sanitizeRect(obj.anchorRect),
      sortOrder: Number.isFinite(Number(obj.sortOrder)) ? Math.trunc(Number(obj.sortOrder)) : i,
      createdAt: Number(obj.createdAt) > 0 ? Number(obj.createdAt) : now,
      updatedAt: now,
    });
  }

  const byId = new Map<string, HierarchicalBookmark>();
  for (const item of rawItems) byId.set(item.id, item);

  const imported = rawItems.map((item) => {
    if (
      item.parentId &&
      byId.get(item.parentId)?.isFolder === true &&
      !wouldCreateBookmarkCycle(item.id, item.parentId, byId)
    ) {
      return item;
    }
    if (item.parentId) {
      warnings.push(`Detached invalid or cyclic parent on "${item.title}".`);
    }
    return { ...item, parentId: null };
  });

  return { imported, skippedCount, warnings };
}

export function parseImportedBookmarksMarkdown(
  rawMarkdown: string,
  targetDocumentId: string,
  maxPages: number
): BookmarkImportParseResult {
  if (rawMarkdown.length > 1024 * 1024) {
    throw new Error('Markdown import exceeds 1 MB limit.');
  }
  const lines = rawMarkdown.split(/\r?\n/);
  const imported: HierarchicalBookmark[] = [];
  const folderStack: Array<{ indent: number; id: string }> = [];
  const safeMaxPage = Math.max(0, (maxPages || 1) - 1);
  const now = Date.now();
  const itemRegex = /^(\s*)[-*]\s+(.+)$/;
  const pagePrefixRegex = /^\[p\.(\d+)\]\s*(.+)$/i;

  lines.forEach((line, idx) => {
    if (imported.length >= MAX_IMPORT_BOOKMARKS) return;
    const match = itemRegex.exec(line);
    if (!match) return;
    const indent = Math.floor(match[1].length / 2);
    let body = match[2].trim();

    while (folderStack.length > 0 && folderStack[folderStack.length - 1].indent >= indent) {
      folderStack.pop();
    }
    const parentId = folderStack.length > 0 ? folderStack[folderStack.length - 1].id : null;

    if (/\[Folder\]/i.test(body)) {
      const cleanTitle = sanitizeBookmarkText(
        body.replace(/\[Folder\]/gi, '').replace(/\*\*/g, '').replace(/\(`[^`]*`\)/g, ''),
        120
      );
      if (cleanTitle) {
        const folderId = `md_fld_${targetDocumentId}_${idx}`;
        imported.push({
          id: folderId,
          documentId: targetDocumentId,
          parentId,
          isFolder: true,
          pageNumber: 0,
          title: cleanTitle,
          description: '',
          category: '',
          colorHex: '#0F766E',
          importance: 'NORMAL',
          anchorSnippet: '',
          anchorRect: null,
          sortOrder: idx,
          createdAt: now,
          updatedAt: now,
        });
        folderStack.push({ indent, id: folderId });
      }
      return;
    }

    let importance: BookmarkImportance = 'NORMAL';
    if (/\[CRITICAL\]/i.test(body)) importance = 'CRITICAL';
    else if (/\[HIGH\]/i.test(body)) importance = 'HIGH';
    else if (/\[LOW\]/i.test(body)) importance = 'LOW';
    body = body.replace(/\*\*\[(CRITICAL|HIGH|NORMAL|LOW)\]\*\*/gi, '').trim();

    let pageNumber = 0;
    const pMatch = pagePrefixRegex.exec(body);
    if (pMatch) {
      const oneBased = Number.parseInt(pMatch[1], 10);
      pageNumber = Number.isFinite(oneBased) ? Math.min(safeMaxPage, Math.max(0, oneBased - 1)) : 0;
      body = pMatch[2].trim();
    }
    const title = sanitizeBookmarkText(body, 140);
    if (title) {
      imported.push({
        id: `md_bm_${targetDocumentId}_${idx}`,
        documentId: targetDocumentId,
        parentId,
        isFolder: false,
        pageNumber,
        title,
        description: '',
        category: '',
        colorHex: '#F59E0B',
        importance,
        anchorSnippet: '',
        anchorRect: null,
        sortOrder: idx,
        createdAt: now,
        updatedAt: now,
      });
    }
  });

  return { imported, skippedCount: 0, warnings: [] };
}

export function insertCustomOutlineChild(
  nodes: DocumentOutlineNode[],
  parentId: string | null | undefined,
  newNode: DocumentOutlineNode
): DocumentOutlineNode[] {
  if (!parentId) {
    return [...nodes, { ...newNode, level: 0, isCustom: true }].sort((a, b) => a.pageNumber - b.pageNumber);
  }
  const walk = (list: DocumentOutlineNode[], depth: number): DocumentOutlineNode[] =>
    list.map((node) => {
      if (node.id === parentId) {
        const child: DocumentOutlineNode = {
          ...newNode,
          level: Math.min(5, Math.max(0, depth + 1)),
          isCustom: true,
        };
        const nextChildren = [...(node.children || []), child].sort(
          (a, b) => a.pageNumber - b.pageNumber
        );
        return { ...node, children: nextChildren };
      }
      if (node.children && node.children.length > 0) {
        return { ...node, children: walk(node.children, depth + 1) };
      }
      return node;
    });
  return walk(nodes, 0);
}

export function renameCustomOutlineRecursive(
  nodes: DocumentOutlineNode[],
  nodeId: string,
  newTitle: string
): DocumentOutlineNode[] {
  return nodes.map((node) => ({
    ...node,
    title: node.id === nodeId ? newTitle : node.title,
    children: node.children ? renameCustomOutlineRecursive(node.children, nodeId, newTitle) : [],
  }));
}

export function deleteCustomOutlineRecursive(
  nodes: DocumentOutlineNode[],
  nodeId: string
): DocumentOutlineNode[] {
  return nodes
    .filter((n) => n.id !== nodeId)
    .map((node) => ({
      ...node,
      children: node.children ? deleteCustomOutlineRecursive(node.children, nodeId) : [],
    }));
}
