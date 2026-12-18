import { StudyDocsIdbStore } from '../data/studyDocsIdbStore';
import {
  normalizeStudyDocBookmarks,
  type DocumentAnnotationRecord,
  type HierarchicalBookmark,
  type PageIndexStatus,
  type PageSearchIndexRecord,
  type SearchSnippetHighlight,
  type StudyDocIndexSummary,
  type StudyDocSearchFilters,
  type StudyDocSearchMatch,
  type StudyDocSearchSource,
  type StudyDocumentRecord,
} from '../types/studyDocs';

export interface WebSearchIndexingProgress {
  scannedPages: number;
  totalPages: number;
  indexedNativePages: number;
  indexedOcrPages: number;
  noSelectableTextPages: number;
  notIndexedPages: number;
  statusMessage: string;
  isPaused: boolean;
}

export function normalizeSearchFilters(
  filters: StudyDocSearchFilters,
  totalPages: number
): StudyDocSearchFilters {
  const safeTotal = Math.max(1, totalPages || 1);
  const s = Math.max(1, Math.min(safeTotal, Math.trunc(filters.pageRangeStart || 1)));
  const e = Math.max(1, Math.min(safeTotal, Math.trunc(filters.pageRangeEnd || safeTotal)));
  return {
    ...filters,
    pageRangeStart: Math.min(s, e),
    pageRangeEnd: Math.max(s, e),
    sources: filters.sources.length > 0 ? filters.sources : ['NATIVE', 'OCR', 'NOTE', 'BOOKMARK'],
  };
}

function escapeRegExp(raw: string): string {
  return raw.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

function extractSearchTerms(query: string, filters: StudyDocSearchFilters): string[] {
  const trimmed = (query || '').trim();
  if (!trimmed) return [];
  if (filters.exactPhrase) return [trimmed];
  const seen = new Set<string>();
  const out: string[] = [];
  for (const part of trimmed.split(/\s+/)) {
    if (!part) continue;
    const key = filters.caseSensitive ? part : part.toLowerCase();
    if (!seen.has(key)) {
      seen.add(key);
      out.push(part);
    }
  }
  return out;
}

function buildTermRegex(term: string, filters: StudyDocSearchFilters): RegExp {
  const escaped = escapeRegExp(term);
  const pattern = filters.wholeWord
    ? `(?<![\\p{L}\\p{N}_])${escaped}(?![\\p{L}\\p{N}_])`
    : escaped;
  return new RegExp(pattern, filters.caseSensitive ? 'gu' : 'giu');
}

export function findSearchHighlightRanges(
  text: string,
  query: string,
  filters: StudyDocSearchFilters
): SearchSnippetHighlight[] {
  const terms = extractSearchTerms(query, filters);
  if (terms.length === 0 || !text) return [];
  const raw: SearchSnippetHighlight[] = [];
  for (const term of terms) {
    const regex = buildTermRegex(term, filters);
    const hits = Array.from(text.matchAll(regex));
    if (hits.length === 0) return [];
    for (const hit of hits) {
      if (typeof hit.index === 'number' && hit[0].length > 0) {
        raw.push({ start: hit.index, endExclusive: hit.index + hit[0].length });
      }
    }
  }
  raw.sort((a, b) => a.start - b.start || a.endExclusive - b.endExclusive);
  const merged: SearchSnippetHighlight[] = [];
  for (const r of raw) {
    const prev = merged[merged.length - 1];
    if (!prev || r.start > prev.endExclusive) {
      merged.push({ ...r });
    } else {
      prev.endExclusive = Math.max(prev.endExclusive, r.endExclusive);
    }
  }
  return merged;
}

export function buildHighlightedSearchSnippet(
  sourceText: string,
  query: string,
  filters: StudyDocSearchFilters,
  maxChars = 120
): { snippet: string; highlightRanges: SearchSnippetHighlight[] } {
  const collapsed = (sourceText || '').replace(/\s+/g, ' ').trim();
  if (!collapsed) return { snippet: '', highlightRanges: [] };
  const ranges = findSearchHighlightRanges(collapsed, query, filters);
  if (ranges.length === 0) {
    return { snippet: collapsed.slice(0, maxChars), highlightRanges: [] };
  }
  const first = ranges[0];
  const start = Math.max(0, first.start - 28);
  const end = Math.min(collapsed.length, Math.max(first.endExclusive + 56, start + maxChars));
  const prefix = start > 0 ? '…' : '';
  const suffix = end < collapsed.length ? '…' : '';
  const snippet = `${prefix}${collapsed.slice(start, end)}${suffix}`;
  return {
    snippet,
    highlightRanges: findSearchHighlightRanges(snippet, query, filters),
  };
}

export function computeWebIndexSummary(
  documentId: string,
  totalPages: number,
  records: PageSearchIndexRecord[],
  options?: { isIndexing?: boolean; isPaused?: boolean }
): StudyDocIndexSummary {
  const safeTotal = Math.max(0, totalPages || 0);
  const byPage = new Map<number, PageSearchIndexRecord>();
  for (const rec of records) byPage.set(rec.pageNumber, rec);
  let indexedNativePages = 0;
  let indexedOcrPages = 0;
  let noSelectableTextPages = 0;
  let failedPages = 0;
  let notIndexedPages = 0;
  for (let p = 0; p < safeTotal; p++) {
    const status: PageIndexStatus = byPage.get(p)?.status ?? 'NOT_INDEXED';
    if (status === 'INDEXED_NATIVE') indexedNativePages++;
    else if (status === 'INDEXED_OCR') indexedOcrPages++;
    else if (status === 'NO_SELECTABLE_TEXT') noSelectableTextPages++;
    else if (status === 'FAILED') failedPages++;
    else notIndexedPages++;
  }
  return {
    documentId,
    totalPages: safeTotal,
    indexedNativePages,
    indexedOcrPages,
    noSelectableTextPages,
    failedPages,
    notIndexedPages,
    isIndexing: Boolean(options?.isIndexing),
    isPaused: Boolean(options?.isPaused),
  };
}

export async function indexStudyDocIncrementalWeb(params: {
  document: StudyDocumentRecord;
  extractPage: (
    pageNumber: number,
    signal?: AbortSignal
  ) => Promise<{
    text: string;
    status: 'INDEXED_NATIVE' | 'INDEXED_OCR' | 'NO_SELECTABLE_TEXT';
    sourceType: 'NATIVE' | 'OCR' | 'NONE';
  }>;
  forceReindex?: boolean;
  pageNumbers?: number[];
  signal?: AbortSignal;
  onProgress?: (progress: WebSearchIndexingProgress) => void;
}): Promise<StudyDocIndexSummary> {
  const totalPages = Math.max(1, params.document.pageCount || 1);
  const targetPages = (
    params.pageNumbers && params.pageNumbers.length > 0
      ? params.pageNumbers
      : Array.from({ length: totalPages }, (_, i) => i)
  )
    .filter((p) => p >= 0 && p < totalPages)
    .sort((a, b) => a - b);

  const existing = await StudyDocsIdbStore.listPageIndexesForDocument(params.document.id);
  const map = new Map<number, PageSearchIndexRecord>();
  for (const rec of existing) map.set(rec.pageNumber, rec);

  const emitProgress = (statusMessage: string, isIndexing: boolean, isPaused = false) => {
    const summary = computeWebIndexSummary(params.document.id, totalPages, Array.from(map.values()), {
      isIndexing,
      isPaused,
    });
    const scanned = summary.indexedNativePages + summary.indexedOcrPages + summary.noSelectableTextPages;
    params.onProgress?.({
      scannedPages: scanned,
      totalPages,
      indexedNativePages: summary.indexedNativePages,
      indexedOcrPages: summary.indexedOcrPages,
      noSelectableTextPages: summary.noSelectableTextPages,
      notIndexedPages: summary.notIndexedPages,
      statusMessage,
      isPaused,
    });
    return summary;
  };

  emitProgress(`Indexing ${targetPages.length} page(s)…`, true);

  for (const pageIdx of targetPages) {
    if (params.signal?.aborted) {
      emitProgress('Indexing paused — already indexed pages saved.', false, true);
      throw new DOMException('Indexing cancelled', 'AbortError');
    }
    const prev = map.get(pageIdx);
    if (
      !params.forceReindex &&
      prev &&
      (prev.status === 'INDEXED_NATIVE' ||
        prev.status === 'INDEXED_OCR' ||
        prev.status === 'NO_SELECTABLE_TEXT')
    ) {
      continue;
    }

    let entry: PageSearchIndexRecord;
    try {
      const res = await params.extractPage(pageIdx, params.signal);
      if (params.signal?.aborted) {
        emitProgress('Indexing paused — already indexed pages saved.', false, true);
        throw new DOMException('Indexing cancelled', 'AbortError');
      }
      entry = {
        id: `${params.document.id}:${pageIdx}`,
        documentId: params.document.id,
        pageNumber: pageIdx,
        textContent: (res.text || '').trim(),
        sourceType: res.text.trim() ? res.sourceType : 'NONE',
        status: res.text.trim() ? res.status : 'NO_SELECTABLE_TEXT',
        updatedAt: Date.now(),
      };
    } catch (err) {
      if ((err as { name?: string })?.name === 'AbortError' || params.signal?.aborted) {
        emitProgress('Indexing paused — already indexed pages saved.', false, true);
        throw err;
      }
      entry = {
        id: `${params.document.id}:${pageIdx}`,
        documentId: params.document.id,
        pageNumber: pageIdx,
        textContent: '',
        sourceType: 'NONE',
        status: 'FAILED',
        updatedAt: Date.now(),
      };
    }

    await StudyDocsIdbStore.upsertPageIndex(entry);
    map.set(pageIdx, entry);
    emitProgress(`Indexed page ${pageIdx + 1}/${totalPages}`, true);
  }

  const finalSummary = emitProgress('Indexing complete', false, false);
  return finalSummary;
}

export function searchIndexedDocumentsInMemory(params: {
  documents: StudyDocumentRecord[];
  activeDocumentId: string | null;
  currentPage: number;
  openTabDocumentIds: Set<string>;
  query: string;
  filters: StudyDocSearchFilters;
  pageIndexesByDoc: Map<string, PageSearchIndexRecord[]>;
  annotationsByDoc: Map<string, Map<number, DocumentAnnotationRecord>>;
  hierarchicalBookmarksByDoc: Map<string, HierarchicalBookmark[]>;
}): StudyDocSearchMatch[] {
  const trimmed = (params.query || '').trim();
  if (!trimmed) return [];

  const activeDoc = params.documents.find((d) => d.id === params.activeDocumentId) ?? null;
  const filters = normalizeSearchFilters(params.filters, activeDoc?.pageCount || 1);
  const allowedSources = new Set<StudyDocSearchSource>(filters.sources);

  let targetDocs: StudyDocumentRecord[];
  if (
    filters.scope === 'CURRENT_PAGE' ||
    filters.scope === 'CURRENT_DOCUMENT' ||
    filters.scope === 'PAGE_RANGE'
  ) {
    targetDocs = activeDoc ? [activeDoc] : [];
  } else if (filters.scope === 'ALL_OPEN_TABS') {
    const openDocs = params.documents.filter((d) => params.openTabDocumentIds.has(d.id));
    targetDocs = openDocs.length > 0 ? openDocs : activeDoc ? [activeDoc] : [];
  } else {
    targetDocs = params.documents;
  }

  const matches: StudyDocSearchMatch[] = [];

  for (const doc of targetDocs) {
    const maxIdx = Math.max(0, (doc.pageCount || 1) - 1);
    let minPage = 0;
    let maxPage = maxIdx;
    if (filters.scope === 'CURRENT_PAGE') {
      const cp = Math.max(0, Math.min(maxIdx, params.currentPage));
      minPage = cp;
      maxPage = cp;
    } else if (filters.scope === 'PAGE_RANGE') {
      minPage = Math.max(0, Math.min(maxIdx, filters.pageRangeStart - 1));
      maxPage = Math.max(minPage, Math.min(maxIdx, filters.pageRangeEnd - 1));
    }

    // 1. Native PDF + OCR indexed pages
    const pageRecords = params.pageIndexesByDoc.get(doc.id) ?? [];
    for (const rec of pageRecords) {
      if (rec.pageNumber < minPage || rec.pageNumber > maxPage) continue;
      let sourceKind: StudyDocSearchSource | null = null;
      let label: 'Native' | 'OCR' | null = null;
      if (rec.status === 'INDEXED_NATIVE') {
        sourceKind = 'NATIVE';
        label = 'Native';
      } else if (rec.status === 'INDEXED_OCR') {
        sourceKind = 'OCR';
        label = 'OCR';
      }
      if (!sourceKind || !label || !allowedSources.has(sourceKind)) continue;
      const fullRanges = findSearchHighlightRanges(rec.textContent, trimmed, filters);
      if (fullRanges.length === 0) continue;
      const { snippet, highlightRanges } = buildHighlightedSearchSnippet(rec.textContent, trimmed, filters);
      matches.push({
        pageNumber: rec.pageNumber,
        source: label,
        snippet,
        documentId: doc.id,
        documentTitle: doc.title,
        sourceKind,
        matchCount: fullRanges.length,
        highlightRanges,
      });
    }

    // 2. Sticky notes
    if (allowedSources.has('NOTE')) {
      const annMap = params.annotationsByDoc.get(doc.id);
      if (annMap) {
        const sortedPages = Array.from(annMap.keys()).sort((a, b) => a - b);
        for (const pageNum of sortedPages) {
          if (pageNum < minPage || pageNum > maxPage) continue;
          const rec = annMap.get(pageNum);
          for (const note of rec?.annotations.textNotes || []) {
            const fullRanges = findSearchHighlightRanges(note.text || '', trimmed, filters);
            if (fullRanges.length === 0) continue;
            const { snippet, highlightRanges } = buildHighlightedSearchSnippet(note.text || '', trimmed, filters);
            matches.push({
              pageNumber: pageNum,
              source: 'Note',
              snippet,
              documentId: doc.id,
              documentTitle: doc.title,
              sourceKind: 'NOTE',
              matchCount: fullRanges.length,
              highlightRanges,
            });
          }
        }
      }
    }

    // 3. Hierarchical + Legacy Bookmarks
    if (allowedSources.has('BOOKMARK')) {
      const hier = params.hierarchicalBookmarksByDoc.get(doc.id) ?? [];
      const coveredPages = new Set<number>();
      for (const bm of hier) {
        if (!bm.isFolder && (bm.pageNumber < minPage || bm.pageNumber > maxPage)) continue;
        if (bm.isFolder && (filters.scope === 'CURRENT_PAGE' || filters.scope === 'PAGE_RANGE')) continue;
        const composite = [bm.title, bm.category, bm.description, bm.anchorSnippet]
          .filter((x) => x && x.trim().length > 0)
          .join(' • ');
        const fullRanges = findSearchHighlightRanges(composite, trimmed, filters);
        if (fullRanges.length === 0) continue;
        if (!bm.isFolder) coveredPages.add(bm.pageNumber);
        const { snippet, highlightRanges } = buildHighlightedSearchSnippet(composite, trimmed, filters);
        matches.push({
          pageNumber: Math.max(0, bm.pageNumber),
          source: 'Bookmark',
          snippet,
          documentId: doc.id,
          documentTitle: doc.title,
          sourceKind: 'BOOKMARK',
          matchCount: fullRanges.length,
          highlightRanges,
        });
      }

      for (const legacy of normalizeStudyDocBookmarks(doc.bookmarks)) {
        if (legacy.page < minPage || legacy.page > maxPage || coveredPages.has(legacy.page)) continue;
        const label = legacy.label || `Page ${legacy.page + 1}`;
        const fullRanges = findSearchHighlightRanges(label, trimmed, filters);
        if (fullRanges.length === 0) continue;
        const { snippet, highlightRanges } = buildHighlightedSearchSnippet(label, trimmed, filters);
        matches.push({
          pageNumber: legacy.page,
          source: 'Bookmark',
          snippet,
          documentId: doc.id,
          documentTitle: doc.title,
          sourceKind: 'BOOKMARK',
          matchCount: fullRanges.length,
          highlightRanges,
        });
      }
    }
  }

  matches.sort((a, b) => {
    const aIsActive = a.documentId === params.activeDocumentId ? 0 : 1;
    const bIsActive = b.documentId === params.activeDocumentId ? 0 : 1;
    if (aIsActive !== bIsActive) return aIsActive - bIsActive;
    const titleCmp = (a.documentTitle || '').localeCompare(b.documentTitle || '');
    if (titleCmp !== 0) return titleCmp;
    if (a.pageNumber !== b.pageNumber) return a.pageNumber - b.pageNumber;
    return a.source.localeCompare(b.source);
  });

  return matches;
}
