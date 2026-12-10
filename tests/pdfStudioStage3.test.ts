import test from 'node:test';
import assert from 'node:assert/strict';

import { StudyDocsIdbStore } from '../src/data/studyDocsIdbStore';
import {
  computeWebIndexSummary,
  indexStudyDocIncrementalWeb,
  searchIndexedDocumentsInMemory,
} from '../src/utils/pdfSearchIndexEngine';
import {
  buildBookmarkTree,
  deleteCustomOutlineRecursive,
  exportBookmarksToJson,
  exportBookmarksToMarkdown,
  insertCustomOutlineChild,
  legacyBookmarksToHierarchical,
  parseImportedBookmarksJson,
  parseImportedBookmarksMarkdown,
  renameCustomOutlineRecursive,
  wouldCreateBookmarkCycle,
} from '../src/utils/studyDocBookmarks';
import type {
  DocumentAnnotationRecord,
  HierarchicalBookmark,
  PageSearchIndexRecord,
  StudyDocumentRecord,
} from '../src/types/studyDocs';

test('StudyDocsIdbStore v4 persists page_search_index and hierarchical_bookmarks and cascades deleteDocumentCascade', async () => {
  await StudyDocsIdbStore.clearHeadlessStateForTests();

  const importRes = await StudyDocsIdbStore.importDocumentBytes({
    bytes: new Uint8Array([0x25, 0x50, 0x44, 0x46, 0x2d, 0x31, 0x2e, 0x35]),
    fileName: 'Stage3Polity.pdf',
    declaredMimeType: 'application/pdf',
    pageCount: 4,
  });
  assert.equal(importRes.status, 'IMPORTED');
  if (importRes.status !== 'IMPORTED') throw new Error('Expected IMPORTED');
  const doc = importRes.record;

  await StudyDocsIdbStore.upsertPageIndexes([
    {
      id: `${doc.id}:0`,
      documentId: doc.id,
      pageNumber: 0,
      textContent: 'Article 14 Equality before law',
      sourceType: 'NATIVE',
      status: 'INDEXED_NATIVE',
      updatedAt: 1000,
    },
    {
      id: `${doc.id}:1`,
      documentId: doc.id,
      pageNumber: 1,
      textContent: 'Article 21 Protection of life',
      sourceType: 'OCR',
      status: 'INDEXED_OCR',
      updatedAt: 1000,
    },
  ]);

  await StudyDocsIdbStore.upsertHierarchicalBookmark({
    id: 'bm-root-folder',
    documentId: doc.id,
    parentId: null,
    isFolder: true,
    pageNumber: 0,
    title: 'Fundamental Rights',
    description: '',
    category: 'Polity',
    colorHex: '#0F766E',
    importance: 'HIGH',
    anchorSnippet: '',
    sortOrder: 0,
    createdAt: 1000,
    updatedAt: 1000,
  });

  assert.equal((await StudyDocsIdbStore.listPageIndexesForDocument(doc.id)).length, 2);
  assert.equal((await StudyDocsIdbStore.listHierarchicalBookmarksForDocument(doc.id)).length, 1);

  await StudyDocsIdbStore.invalidatePageIndex(doc.id, 1);
  assert.equal((await StudyDocsIdbStore.listPageIndexesForDocument(doc.id)).length, 1);

  await StudyDocsIdbStore.deleteDocumentCascade(doc.id);
  assert.equal((await StudyDocsIdbStore.listPageIndexesForDocument(doc.id)).length, 0);
  assert.equal((await StudyDocsIdbStore.listHierarchicalBookmarksForDocument(doc.id)).length, 0);
  assert.equal((await StudyDocsIdbStore.listAllPageIndexes()).length, 0);
  assert.equal((await StudyDocsIdbStore.listAllHierarchicalBookmarks()).length, 0);
});

test('indexStudyDocIncrementalWeb caches native/OCR/no-text, supports AbortSignal cancel/resume, and invalidates single pages', async () => {
  await StudyDocsIdbStore.clearHeadlessStateForTests();

  const importRes = await StudyDocsIdbStore.importDocumentBytes({
    bytes: new Uint8Array([0x25, 0x50, 0x44, 0x46, 0x2d, 0x31, 0x2e, 0x36]),
    fileName: 'IncrementTest.pdf',
    declaredMimeType: 'application/pdf',
    pageCount: 4,
  });
  assert.equal(importRes.status, 'IMPORTED');
  if (importRes.status !== 'IMPORTED') throw new Error('Expected IMPORTED');
  const doc = importRes.record;

  const controller = new AbortController();
  const callsBeforeAbort: number[] = [];

  await assert.rejects(
    () =>
      indexStudyDocIncrementalWeb({
        document: doc,
        signal: controller.signal,
        extractPage: async (page) => {
          callsBeforeAbort.push(page);
          if (page === 1) controller.abort();
          return page === 0
            ? { text: 'Native text p1', status: 'INDEXED_NATIVE', sourceType: 'NATIVE' }
            : { text: 'OCR text p2', status: 'INDEXED_OCR', sourceType: 'OCR' };
        },
      }),
    (err: unknown) => (err as { name?: string })?.name === 'AbortError'
  );

  // Page 0 completed and persisted before abort on page 1 -> page 0 skipped on resume
  const storedPartial = await StudyDocsIdbStore.listPageIndexesForDocument(doc.id);
  assert.equal(storedPartial.length, 1);
  assert.equal(storedPartial[0].pageNumber, 0);

  const resumedPages: number[] = [];
  const summary = await indexStudyDocIncrementalWeb({
    document: doc,
    extractPage: async (page) => {
      resumedPages.push(page);
      if (page === 1) return { text: 'OCR page 2', status: 'INDEXED_OCR', sourceType: 'OCR' };
      if (page === 2) return { text: '', status: 'NO_SELECTABLE_TEXT', sourceType: 'NONE' };
      return { text: 'Native page 4', status: 'INDEXED_NATIVE', sourceType: 'NATIVE' };
    },
  });

  assert.deepEqual(resumedPages, [1, 2, 3]);
  assert.equal(summary.indexedNativePages, 2);
  assert.equal(summary.indexedOcrPages, 1);
  assert.equal(summary.noSelectableTextPages, 1);
  assert.equal(summary.notIndexedPages, 0);

  // Single-page invalidation marks only page 2 as NOT_INDEXED
  await StudyDocsIdbStore.invalidatePageIndex(doc.id, 2);
  const afterInv = computeWebIndexSummary(
    doc.id,
    doc.pageCount,
    await StudyDocsIdbStore.listPageIndexesForDocument(doc.id)
  );
  assert.equal(afterInv.notIndexedPages, 1);
  assert.equal(afterInv.indexedNativePages, 2);
  assert.equal(afterInv.indexedOcrPages, 1);
});

test('searchIndexedDocumentsInMemory supports all 5 scopes, exact phrase, whole word, case sensitivity, source filters, and highlight ranges', () => {
  const docA: StudyDocumentRecord = {
    id: 'doc-a',
    title: 'Polity Notes',
    mimeType: 'application/pdf',
    sha256Hash: 'a1',
    byteSize: 128,
    pageCount: 5,
    storageRef: 'doc-a.pdf',
    linkedSubject: 'Polity',
    lastOpenedPage: 0,
    readingScrollOffset: 0,
    bookmarks: [],
    viewerPrefs: {} as StudyDocumentRecord['viewerPrefs'],
    createdAt: 1,
    updatedAt: 1,
  };
  const docB: StudyDocumentRecord = { ...docA, id: 'doc-b', title: 'Economy Notes', pageCount: 3 };
  const docC: StudyDocumentRecord = { ...docA, id: 'doc-c', title: 'Environment Notes', pageCount: 2 };

  const pageIndexesByDoc = new Map<string, PageSearchIndexRecord[]>([
    [
      'doc-a',
      [
        { id: 'doc-a:0', documentId: 'doc-a', pageNumber: 0, textContent: 'The Act defines Fiscal rules', sourceType: 'NATIVE', status: 'INDEXED_NATIVE', updatedAt: 1 },
        { id: 'doc-a:2', documentId: 'doc-a', pageNumber: 2, textContent: 'Reacting to Fiscal Deficit Act 2003', sourceType: 'OCR', status: 'INDEXED_OCR', updatedAt: 1 },
        { id: 'doc-a:4', documentId: 'doc-a', pageNumber: 4, textContent: 'Lowercase act power', sourceType: 'NATIVE', status: 'INDEXED_NATIVE', updatedAt: 1 },
      ],
    ],
    [
      'doc-b',
      [
        { id: 'doc-b:1', documentId: 'doc-b', pageNumber: 1, textContent: 'FRBM Fiscal Deficit Act targets', sourceType: 'NATIVE', status: 'INDEXED_NATIVE', updatedAt: 1 },
      ],
    ],
    [
      'doc-c',
      [
        { id: 'doc-c:0', documentId: 'doc-c', pageNumber: 0, textContent: 'Wildlife Act Fiscal overview', sourceType: 'OCR', status: 'INDEXED_OCR', updatedAt: 1 },
      ],
    ],
  ]);

  const annotationsByDoc = new Map<string, Map<number, DocumentAnnotationRecord>>([
    [
      'doc-a',
      new Map([
        [
          1,
          {
            id: 'doc-a:1',
            documentId: 'doc-a',
            pageNumber: 1,
            annotations: {
              highlights: [],
              inkStrokes: [],
              shapes: [],
              textNotes: [{ id: 'n1', position: { x: 0.1, y: 0.1 }, text: 'Revise Fiscal Act table', colorHex: '#FEF08A', createdAt: 1 }],
            },
            masks: [],
            updatedAt: 1,
          },
        ],
      ]),
    ],
  ]);

  const hierarchicalBookmarksByDoc = new Map<string, HierarchicalBookmark[]>([
    [
      'doc-a',
      [
        {
          id: 'bm-1',
          documentId: 'doc-a',
          parentId: null,
          isFolder: false,
          pageNumber: 3,
          title: 'Fiscal Council',
          description: '',
          category: 'Economy',
          colorHex: '#F59E0B',
          importance: 'HIGH',
          anchorSnippet: 'Article 280',
          sortOrder: 0,
          createdAt: 1,
          updatedAt: 1,
        },
      ],
    ],
  ]);

  const wholeWordCaseMatches = searchIndexedDocumentsInMemory({
    documents: [docA, docB, docC],
    activeDocumentId: 'doc-a',
    currentPage: 0,
    openTabDocumentIds: new Set(['doc-a', 'doc-b']),
    query: 'Act',
    filters: {
      scope: 'CURRENT_DOCUMENT',
      pageRangeStart: 1,
      pageRangeEnd: 5,
      exactPhrase: false,
      wholeWord: true,
      caseSensitive: true,
      sources: ['NATIVE', 'OCR'],
    },
    pageIndexesByDoc,
    annotationsByDoc,
    hierarchicalBookmarksByDoc,
  });
  assert.deepEqual(
    wholeWordCaseMatches.map((m) => m.pageNumber),
    [0, 2]
  );
  assert.ok(wholeWordCaseMatches.every((m) => (m.highlightRanges?.length ?? 0) > 0));

  const phraseOpenTabs = searchIndexedDocumentsInMemory({
    documents: [docA, docB, docC],
    activeDocumentId: 'doc-a',
    currentPage: 0,
    openTabDocumentIds: new Set(['doc-a', 'doc-b']),
    query: 'Fiscal Deficit',
    filters: {
      scope: 'ALL_OPEN_TABS',
      pageRangeStart: 1,
      pageRangeEnd: 5,
      exactPhrase: true,
      wholeWord: false,
      caseSensitive: false,
      sources: ['NATIVE', 'OCR', 'NOTE', 'BOOKMARK'],
    },
    pageIndexesByDoc,
    annotationsByDoc,
    hierarchicalBookmarksByDoc,
  });
  assert.deepEqual(
    Array.from(new Set(phraseOpenTabs.map((m) => m.documentId))),
    ['doc-a', 'doc-b']
  );

  const pageRangeNotes = searchIndexedDocumentsInMemory({
    documents: [docA, docB, docC],
    activeDocumentId: 'doc-a',
    currentPage: 0,
    openTabDocumentIds: new Set(['doc-a']),
    query: 'Fiscal',
    filters: {
      scope: 'PAGE_RANGE',
      pageRangeStart: 2,
      pageRangeEnd: 3,
      exactPhrase: false,
      wholeWord: false,
      caseSensitive: false,
      sources: ['NOTE'],
    },
    pageIndexesByDoc,
    annotationsByDoc,
    hierarchicalBookmarksByDoc,
  });
  assert.equal(pageRangeNotes.length, 1);
  assert.equal(pageRangeNotes[0].pageNumber, 1);
  assert.equal(pageRangeNotes[0].sourceKind, 'NOTE');

  const libraryBookmarksAndOcr = searchIndexedDocumentsInMemory({
    documents: [docA, docB, docC],
    activeDocumentId: 'doc-a',
    currentPage: 0,
    openTabDocumentIds: new Set(['doc-a']),
    query: 'Fiscal',
    filters: {
      scope: 'ENTIRE_LIBRARY',
      pageRangeStart: 1,
      pageRangeEnd: 5,
      exactPhrase: false,
      wholeWord: false,
      caseSensitive: false,
      sources: ['BOOKMARK', 'OCR'],
    },
    pageIndexesByDoc,
    annotationsByDoc,
    hierarchicalBookmarksByDoc,
  });
  assert.ok(libraryBookmarksAndOcr.some((m) => m.documentId === 'doc-c' && m.sourceKind === 'OCR'));
  assert.ok(libraryBookmarksAndOcr.some((m) => m.documentId === 'doc-a' && m.sourceKind === 'BOOKMARK'));

  const currentPageOnly = searchIndexedDocumentsInMemory({
    documents: [docA, docB, docC],
    activeDocumentId: 'doc-a',
    currentPage: 0,
    openTabDocumentIds: new Set(['doc-a']),
    query: 'Fiscal',
    filters: {
      scope: 'CURRENT_PAGE',
      pageRangeStart: 1,
      pageRangeEnd: 5,
      exactPhrase: false,
      wholeWord: false,
      caseSensitive: false,
      sources: ['NATIVE', 'OCR', 'NOTE', 'BOOKMARK'],
    },
    pageIndexesByDoc,
    annotationsByDoc,
    hierarchicalBookmarksByDoc,
  });
  assert.equal(currentPageOnly.length, 1);
  assert.equal(currentPageOnly[0].pageNumber, 0);
});

test('Hierarchical bookmark tree, cycle detection, legacy migration, JSON/Markdown round-trip, and nested outlines work safely', () => {
  const fldA: HierarchicalBookmark = {
    id: 'fld-a',
    documentId: 'doc-1',
    parentId: null,
    isFolder: true,
    pageNumber: 0,
    title: 'Parliament',
    description: '',
    category: 'Polity',
    colorHex: '#0F766E',
    importance: 'NORMAL',
    anchorSnippet: '',
    sortOrder: 0,
    createdAt: 1,
    updatedAt: 1,
  };
  const fldB: HierarchicalBookmark = { ...fldA, id: 'fld-b', parentId: 'fld-a', title: 'Lok Sabha' };
  const bm1: HierarchicalBookmark = {
    id: 'bm-1',
    documentId: 'doc-1',
    parentId: 'fld-b',
    isFolder: false,
    pageNumber: 12,
    title: 'Speaker Pro Tem',
    description: 'Article 93 notes',
    category: 'Prelims',
    colorHex: '#F59E0B',
    importance: 'CRITICAL',
    anchorSnippet: 'Oath and duties',
    anchorRect: { x: 0.1, y: 0.2, width: 0.5, height: 0.1 },
    sortOrder: 1,
    createdAt: 2,
    updatedAt: 2,
  };

  const byId = new Map([fldA, fldB, bm1].map((b) => [b.id, b]));
  assert.equal(wouldCreateBookmarkCycle('fld-a', 'fld-b', byId), true);
  assert.equal(wouldCreateBookmarkCycle('fld-a', 'fld-a', byId), true);
  assert.equal(wouldCreateBookmarkCycle('fld-a', 'bm-1', byId), true);
  assert.equal(wouldCreateBookmarkCycle('bm-new', 'fld-b', byId), false);

  const tree = buildBookmarkTree([bm1, fldB, fldA]);
  assert.equal(tree.length, 1);
  assert.equal(tree[0].children[0].children[0].bookmark.id, 'bm-1');

  const migrated = legacyBookmarksToHierarchical(
    'doc-1',
    [
      { page: 2, label: 'Legacy Cover', createdAt: 10 },
      { page: 12, label: 'Duplicate p13', createdAt: 11 },
    ],
    [fldA, fldB, bm1]
  );
  assert.equal(migrated.length, 1);
  assert.equal(migrated[0].pageNumber, 2);

  const jsonExport = exportBookmarksToJson('Laxmikanth', [fldA, fldB, bm1]);
  const jsonImport = parseImportedBookmarksJson(jsonExport, 'target-doc', 10);
  assert.equal(jsonImport.imported.length, 3);
  const importedBm = jsonImport.imported.find((i) => i.id === 'bm-1');
  assert.equal(importedBm?.pageNumber, 9);
  assert.equal(importedBm?.documentId, 'target-doc');

  const mdExport = exportBookmarksToMarkdown('Laxmikanth', [fldA, fldB, bm1]);
  const mdImport = parseImportedBookmarksMarkdown(mdExport, 'md-doc', 40);
  assert.ok(mdImport.imported.some((i) => i.isFolder && i.title.includes('Parliament')));
  assert.ok(mdImport.imported.some((i) => !i.isFolder && i.pageNumber === 12 && i.importance === 'CRITICAL'));

  // Nested custom outlines CRUD
  const initialOutlines = [{ id: 'o1', title: 'Part V', pageNumber: 0, level: 0, isCustom: true, children: [] }];
  const withSub = insertCustomOutlineChild(initialOutlines, 'o1', {
    id: 'o2',
    title: 'Executive',
    pageNumber: 3,
    level: 1,
    isCustom: true,
    children: [],
  });
  assert.equal(withSub[0].children.length, 1);
  assert.equal(withSub[0].children[0].level, 1);
  const renamed = renameCustomOutlineRecursive(withSub, 'o2', 'Union Executive');
  assert.equal(renamed[0].children[0].title, 'Union Executive');
  const deleted = deleteCustomOutlineRecursive(renamed, 'o2');
  assert.equal(deleted[0].children.length, 0);
});
