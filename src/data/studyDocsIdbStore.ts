import {
  createDefaultDocumentViewerPrefs,
  detectAndValidateDocumentSignature,
  normalizeDocumentViewerPrefs,
  normalizeStudyDocBookmarks,
  sanitizeDocumentTitle,
  type DocumentAnnotationRecord,
  type DocumentSession,
  type DocumentViewerPrefs,
  type HierarchicalBookmark,
  type PageSearchIndexRecord,
  type ReadingHistoryEntry,
  type StudyDocMimeType,
  type StudyDocumentRecord,
  type TabGroup,
  type WorkspacePreset,
} from '../types/studyDocs';
import { migrateMasksArray, normalizePageAnnotations } from '../utils/annotationSchemaMigrator';

const STUDY_DOCS_IDB_NAME = 'examset_study_docs_db_v1';
// [DEPRECATED 2026-12-12] Reason: IDB upgraded to v5 for Stage 5C doc_assets store. Restore if: reverting Stage 5C canvas image assets.
// const STUDY_DOCS_IDB_VERSION = 4;
const STUDY_DOCS_IDB_VERSION = 5;
const STORE_BLOBS = 'doc_blobs';
const STORE_BLOB_CHUNKS = 'doc_blob_chunks';
const STORE_RECORDS = 'doc_records';
const STORE_ANNOTATIONS = 'doc_annotations';
const STORE_READING_HISTORY = 'reading_history';
const STORE_SESSIONS = 'doc_sessions';
const STORE_TAB_GROUPS = 'tab_groups';
const STORE_WORKSPACE_PRESETS = 'workspace_presets';
const STORE_PAGE_SEARCH_INDEX = 'page_search_index';
const STORE_HIERARCHICAL_BOOKMARKS = 'hierarchical_bookmarks';
const STORE_DOC_ASSETS = 'doc_assets';

export const IDB_BLOB_CHUNK_BYTES = 2 * 1024 * 1024; // 2 MB slices for huge PDFs

export interface StoredDocumentBlob {
  storageRef: string;
  mimeType: StudyDocMimeType;
  sha256Hash: string;
  bytes: Uint8Array;
}

export interface StoredDocumentBlobChunk {
  storageRef: string;
  chunkIndex: number;
  bytes: Uint8Array;
}

export interface StoredAnnotationAsset {
  assetRef: string;
  mimeType: StudyDocMimeType;
  bytes: Uint8Array;
  widthPx: number;
  heightPx: number;
  createdAt: number;
}

// In-memory fallback map solely for headless/Node unit tests where indexedDB may not exist.
const headlessBlobMap = new Map<string, StoredDocumentBlob>();
const headlessChunkMap = new Map<string, StoredDocumentBlobChunk[]>();
const headlessRecordMap = new Map<string, StudyDocumentRecord>();
const headlessAnnotationMap = new Map<string, DocumentAnnotationRecord>();
const headlessHistoryList: ReadingHistoryEntry[] = [];
const headlessSessionMap = new Map<string, DocumentSession>();
const headlessTabGroupMap = new Map<string, TabGroup>();
const headlessPresetMap = new Map<string, WorkspacePreset>();
const headlessPageIndexMap = new Map<string, PageSearchIndexRecord>();
const headlessHierarchicalBookmarkMap = new Map<string, HierarchicalBookmark>();
const headlessAssetMap = new Map<string, StoredAnnotationAsset>();

function hasIdb(): boolean {
  return typeof indexedDB !== 'undefined';
}

function normalizeStudyDocRecord(record: StudyDocumentRecord): StudyDocumentRecord {
  return {
    ...record,
    viewerPrefs: normalizeDocumentViewerPrefs(record.viewerPrefs),
    bookmarks: normalizeStudyDocBookmarks(record.bookmarks),
    readingScrollOffset:
      typeof record.readingScrollOffset === 'number' && Number.isFinite(record.readingScrollOffset)
        ? Math.max(0, record.readingScrollOffset)
        : 0,
  };
}

function openStudyDocsIdb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    if (!hasIdb()) {
      reject(new Error('IndexedDB is unavailable'));
      return;
    }
    const req = indexedDB.open(STUDY_DOCS_IDB_NAME, STUDY_DOCS_IDB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_BLOBS)) {
        db.createObjectStore(STORE_BLOBS, { keyPath: 'storageRef' });
      }
      if (!db.objectStoreNames.contains(STORE_BLOB_CHUNKS)) {
        const chunkStore = db.createObjectStore(STORE_BLOB_CHUNKS, {
          keyPath: ['storageRef', 'chunkIndex'],
        });
        chunkStore.createIndex('by_storageRef', 'storageRef', { unique: false });
      }
      if (!db.objectStoreNames.contains(STORE_RECORDS)) {
        const recStore = db.createObjectStore(STORE_RECORDS, { keyPath: 'id' });
        recStore.createIndex('by_sha256', 'sha256Hash', { unique: false });
      }
      if (!db.objectStoreNames.contains(STORE_ANNOTATIONS)) {
        const annStore = db.createObjectStore(STORE_ANNOTATIONS, { keyPath: 'id' });
        annStore.createIndex('by_documentId', 'documentId', { unique: false });
      }
      if (!db.objectStoreNames.contains(STORE_READING_HISTORY)) {
        const histStore = db.createObjectStore(STORE_READING_HISTORY, { keyPath: 'id' });
        histStore.createIndex('by_visitedAt', 'visitedAt', { unique: false });
        histStore.createIndex('by_documentId', 'documentId', { unique: false });
      }
      if (!db.objectStoreNames.contains(STORE_SESSIONS)) {
        const sessStore = db.createObjectStore(STORE_SESSIONS, { keyPath: 'sessionId' });
        sessStore.createIndex('by_documentId', 'documentId', { unique: false });
        sessStore.createIndex('by_tabOrder', 'tabOrder', { unique: false });
      }
      if (!db.objectStoreNames.contains(STORE_TAB_GROUPS)) {
        db.createObjectStore(STORE_TAB_GROUPS, { keyPath: 'id' });
      }
      if (!db.objectStoreNames.contains(STORE_WORKSPACE_PRESETS)) {
        db.createObjectStore(STORE_WORKSPACE_PRESETS, { keyPath: 'id' });
      }
      if (!db.objectStoreNames.contains(STORE_PAGE_SEARCH_INDEX)) {
        const idxStore = db.createObjectStore(STORE_PAGE_SEARCH_INDEX, { keyPath: 'id' });
        idxStore.createIndex('by_documentId', 'documentId', { unique: false });
        idxStore.createIndex('by_status', 'status', { unique: false });
      }
      if (!db.objectStoreNames.contains(STORE_HIERARCHICAL_BOOKMARKS)) {
        const bmStore = db.createObjectStore(STORE_HIERARCHICAL_BOOKMARKS, { keyPath: 'id' });
        bmStore.createIndex('by_documentId', 'documentId', { unique: false });
        bmStore.createIndex('by_parentId', 'parentId', { unique: false });
      }
      if (!db.objectStoreNames.contains(STORE_DOC_ASSETS)) {
        db.createObjectStore(STORE_DOC_ASSETS, { keyPath: 'assetRef' });
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error || new Error('Failed to open study docs IndexedDB'));
  });
}

export async function computeSha256Hex(bytes: Uint8Array): Promise<string> {
  if (typeof crypto !== 'undefined' && crypto.subtle) {
    const copy = new Uint8Array(bytes.byteLength);
    copy.set(bytes);
    const digest = await crypto.subtle.digest('SHA-256', copy.buffer);
    return Array.from(new Uint8Array(digest))
      .map((b) => b.toString(16).padStart(2, '0'))
      .join('');
  }
  let h1 = 0x811c9dc5;
  let h2 = 0x9e3779b9;
  for (let i = 0; i < bytes.length; i++) {
    h1 ^= bytes[i];
    h1 = Math.imul(h1, 0x01000193) >>> 0;
    h2 ^= bytes[i] ^ (i & 0xff);
    h2 = Math.imul(h2, 0x85ebca6b) >>> 0;
  }
  return `${h1.toString(16).padStart(8, '0')}${h2.toString(16).padStart(8, '0')}`;
}

export function generateDocumentUuid(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `doc_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`;
}

export type DocumentImportResult =
  | { status: 'IMPORTED'; record: StudyDocumentRecord }
  | { status: 'DUPLICATE'; existing: StudyDocumentRecord; sha256Hash: string; proposedTitle: string };

export const StudyDocsIdbStore = {
  async listDocuments(): Promise<StudyDocumentRecord[]> {
    if (!hasIdb()) {
      return Array.from(headlessRecordMap.values())
        .map(normalizeStudyDocRecord)
        .sort((a, b) => b.updatedAt - a.updatedAt);
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<StudyDocumentRecord[]>((resolve, reject) => {
        const tx = db.transaction(STORE_RECORDS, 'readonly');
        const req = tx.objectStore(STORE_RECORDS).getAll();
        req.onsuccess = () => {
          const list = ((req.result as StudyDocumentRecord[]) || []).map(normalizeStudyDocRecord);
          resolve(list.sort((a, b) => b.updatedAt - a.updatedAt));
        };
        req.onerror = () => reject(req.error || new Error('Failed to list study documents'));
      });
    } finally {
      db.close();
    }
  },

  async getDocumentById(id: string): Promise<StudyDocumentRecord | null> {
    if (!hasIdb()) {
      const rec = headlessRecordMap.get(id);
      return rec ? normalizeStudyDocRecord(rec) : null;
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<StudyDocumentRecord | null>((resolve, reject) => {
        const tx = db.transaction(STORE_RECORDS, 'readonly');
        const req = tx.objectStore(STORE_RECORDS).get(id);
        req.onsuccess = () => {
          const rec = req.result as StudyDocumentRecord | undefined;
          resolve(rec ? normalizeStudyDocRecord(rec) : null);
        };
        req.onerror = () => reject(req.error || new Error('Failed to read study document'));
      });
    } finally {
      db.close();
    }
  },

  async findBySha256(sha256Hash: string): Promise<StudyDocumentRecord | null> {
    const docs = await this.listDocuments();
    return docs.find((d) => d.sha256Hash === sha256Hash) ?? null;
  },

  async getDocumentBlob(storageRef: string): Promise<StoredDocumentBlob | null> {
    if (!hasIdb()) {
      const direct = headlessBlobMap.get(storageRef);
      if (direct) return direct;
      const chunks = headlessChunkMap.get(storageRef);
      if (!chunks || chunks.length === 0) return null;
      const ordered = [...chunks].sort((a, b) => a.chunkIndex - b.chunkIndex);
      const total = ordered.reduce((acc, c) => acc + c.bytes.byteLength, 0);
      const merged = new Uint8Array(total);
      let offset = 0;
      for (const ch of ordered) {
        merged.set(ch.bytes, offset);
        offset += ch.bytes.byteLength;
      }
      const docRec = Array.from(headlessRecordMap.values()).find((r) => r.storageRef === storageRef);
      return {
        storageRef,
        mimeType: docRec?.mimeType || 'application/pdf',
        sha256Hash: docRec?.sha256Hash || '',
        bytes: merged,
      };
    }
    const db = await openStudyDocsIdb();
    try {
      // First check legacy single-entry STORE_BLOBS
      const inlineBlob = await new Promise<StoredDocumentBlob | null>((resolve, reject) => {
        const tx = db.transaction(STORE_BLOBS, 'readonly');
        const req = tx.objectStore(STORE_BLOBS).get(storageRef);
        req.onsuccess = () => resolve((req.result as StoredDocumentBlob | undefined) ?? null);
        req.onerror = () => reject(req.error || new Error('Failed to load document binary'));
      });
      if (inlineBlob && inlineBlob.bytes && inlineBlob.bytes.byteLength > 0) {
        return inlineBlob;
      }
      // Fallback: assemble from chunked STORE_BLOB_CHUNKS
      const chunks = await new Promise<StoredDocumentBlobChunk[]>((resolve, reject) => {
        const tx = db.transaction(STORE_BLOB_CHUNKS, 'readonly');
        const idx = tx.objectStore(STORE_BLOB_CHUNKS).index('by_storageRef');
        const req = idx.getAll(storageRef);
        req.onsuccess = () => resolve((req.result as StoredDocumentBlobChunk[]) || []);
        req.onerror = () => reject(req.error || new Error('Failed to read chunked document binary'));
      });
      if (chunks.length === 0) return null;
      chunks.sort((a, b) => a.chunkIndex - b.chunkIndex);
      const totalLen = chunks.reduce((sum, c) => sum + c.bytes.byteLength, 0);
      const assembled = new Uint8Array(totalLen);
      let pos = 0;
      for (const ch of chunks) {
        assembled.set(ch.bytes, pos);
        pos += ch.bytes.byteLength;
      }
      const meta = await this.getDocumentByStorageRef(storageRef);
      return {
        storageRef,
        mimeType: meta?.mimeType || 'application/pdf',
        sha256Hash: meta?.sha256Hash || '',
        bytes: assembled,
      };
    } finally {
      db.close();
    }
  },

  async getDocumentByStorageRef(storageRef: string): Promise<StudyDocumentRecord | null> {
    const docs = await this.listDocuments();
    return docs.find((d) => d.storageRef === storageRef) ?? null;
  },

  async importDocumentBytes(params: {
    bytes: Uint8Array;
    fileName: string;
    declaredMimeType?: string;
    pageCount: number;
    linkedSubject?: string;
    allowDuplicate?: boolean;
    maxBytes?: number;
  }): Promise<DocumentImportResult> {
    const check = detectAndValidateDocumentSignature(params.bytes, params.declaredMimeType, {
      maxBytes: params.maxBytes,
    });
    if (!check.valid || !check.mimeType || !check.extension) {
      throw new Error(check.reason || 'Invalid document format');
    }
    if (!Number.isFinite(params.pageCount) || params.pageCount <= 0) {
      throw new Error('Document contains zero readable pages or appears corrupted.');
    }

    const sha256Hash = await computeSha256Hex(params.bytes);
    const title = sanitizeDocumentTitle(params.fileName);
    if (!params.allowDuplicate) {
      const existing = await this.findBySha256(sha256Hash);
      if (existing) {
        return { status: 'DUPLICATE', existing, sha256Hash, proposedTitle: title };
      }
    }

    const id = generateDocumentUuid();
    const storageRef = `${id}.${check.extension}`;
    const now = Date.now();
    const record: StudyDocumentRecord = {
      id,
      title,
      mimeType: check.mimeType,
      sha256Hash,
      byteSize: params.bytes.byteLength,
      pageCount: Math.trunc(params.pageCount),
      storageRef,
      linkedSubject: (params.linkedSubject || '').trim(),
      lastOpenedPage: 0,
      bookmarks: [],
      readingScrollOffset: 0,
      viewerPrefs: createDefaultDocumentViewerPrefs(),
      createdAt: now,
      updatedAt: now,
    };
    const blob: StoredDocumentBlob = {
      storageRef,
      mimeType: check.mimeType,
      sha256Hash,
      bytes: new Uint8Array(params.bytes),
    };

    await this.putDocumentWithBlob(record, blob);
    return { status: 'IMPORTED', record };
  },

  async putDocumentWithBlob(record: StudyDocumentRecord, blob?: StoredDocumentBlob): Promise<void> {
    if (!hasIdb()) {
      headlessRecordMap.set(record.id, record);
      if (blob) {
        if (blob.bytes.byteLength > IDB_BLOB_CHUNK_BYTES) {
          const chunks: StoredDocumentBlobChunk[] = [];
          for (let i = 0, c = 0; i < blob.bytes.byteLength; i += IDB_BLOB_CHUNK_BYTES, c++) {
            chunks.push({
              storageRef: blob.storageRef,
              chunkIndex: c,
              bytes: blob.bytes.slice(i, i + IDB_BLOB_CHUNK_BYTES),
            });
          }
          headlessChunkMap.set(blob.storageRef, chunks);
          headlessBlobMap.delete(blob.storageRef);
        } else {
          headlessBlobMap.set(blob.storageRef, blob);
          headlessChunkMap.delete(blob.storageRef);
        }
      }
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const useChunked = blob && blob.bytes.byteLength > IDB_BLOB_CHUNK_BYTES;
        const stores = blob
          ? [STORE_RECORDS, useChunked ? STORE_BLOB_CHUNKS : STORE_BLOBS]
          : [STORE_RECORDS];
        const tx = db.transaction(stores, 'readwrite');
        tx.objectStore(STORE_RECORDS).put(record);
        if (blob) {
          if (useChunked) {
            const chunkStore = tx.objectStore(STORE_BLOB_CHUNKS);
            for (let i = 0, c = 0; i < blob.bytes.byteLength; i += IDB_BLOB_CHUNK_BYTES, c++) {
              chunkStore.put({
                storageRef: blob.storageRef,
                chunkIndex: c,
                bytes: blob.bytes.slice(i, i + IDB_BLOB_CHUNK_BYTES),
              });
            }
          } else {
            tx.objectStore(STORE_BLOBS).put(blob);
          }
        }
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to store document record/blob'));
      });
    } finally {
      db.close();
    }
  },

  async updateDocumentMetadata(
    id: string,
    patch: Partial<
      Pick<
        StudyDocumentRecord,
        'title' | 'linkedSubject' | 'lastOpenedPage' | 'bookmarks' | 'readingScrollOffset' | 'viewerPrefs' | 'pageCount'
      >
    >
  ): Promise<StudyDocumentRecord | null> {
    const existing = await this.getDocumentById(id);
    if (!existing) return null;
    const updated: StudyDocumentRecord = {
      ...existing,
      ...patch,
      updatedAt: Date.now(),
    };
    await this.putDocumentWithBlob(updated);
    return updated;
  },

  async updateViewerPrefs(id: string, viewerPrefs: DocumentViewerPrefs): Promise<void> {
    await this.updateDocumentMetadata(id, { viewerPrefs });
  },

  async getAnnotationsForDocument(documentId: string): Promise<DocumentAnnotationRecord[]> {
    const sanitizeRec = (rec: DocumentAnnotationRecord): DocumentAnnotationRecord => ({
      ...rec,
      annotations: normalizePageAnnotations(rec.annotations),
      masks: migrateMasksArray(rec.masks).masks,
    });
    if (!hasIdb()) {
      return Array.from(headlessAnnotationMap.values())
        .filter((a) => a.documentId === documentId)
        .map(sanitizeRec)
        .sort((a, b) => a.pageNumber - b.pageNumber);
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<DocumentAnnotationRecord[]>((resolve, reject) => {
        const tx = db.transaction(STORE_ANNOTATIONS, 'readonly');
        const idx = tx.objectStore(STORE_ANNOTATIONS).index('by_documentId');
        const req = idx.getAll(documentId);
        req.onsuccess = () => {
          const list = ((req.result as DocumentAnnotationRecord[]) || []).map(sanitizeRec);
          resolve(list.sort((a, b) => a.pageNumber - b.pageNumber));
        };
        req.onerror = () => reject(req.error || new Error('Failed to load document annotations'));
      });
    } finally {
      db.close();
    }
  },

  async getAllAnnotations(): Promise<DocumentAnnotationRecord[]> {
    const sanitizeRec = (rec: DocumentAnnotationRecord): DocumentAnnotationRecord => ({
      ...rec,
      annotations: normalizePageAnnotations(rec.annotations),
      masks: migrateMasksArray(rec.masks).masks,
    });
    if (!hasIdb()) {
      return Array.from(headlessAnnotationMap.values()).map(sanitizeRec);
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<DocumentAnnotationRecord[]>((resolve, reject) => {
        const tx = db.transaction(STORE_ANNOTATIONS, 'readonly');
        const req = tx.objectStore(STORE_ANNOTATIONS).getAll();
        req.onsuccess = () => resolve(((req.result as DocumentAnnotationRecord[]) || []).map(sanitizeRec));
        req.onerror = () => reject(req.error || new Error('Failed to load annotations'));
      });
    } finally {
      db.close();
    }
  },

  async upsertPageAnnotation(record: DocumentAnnotationRecord): Promise<void> {
    const normalized: DocumentAnnotationRecord = {
      ...record,
      id: `${record.documentId}:${record.pageNumber}`,
      annotations: normalizePageAnnotations(record.annotations),
      masks: migrateMasksArray(record.masks).masks,
      updatedAt: Date.now(),
    };
    if (!hasIdb()) {
      headlessAnnotationMap.set(normalized.id, normalized);
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_ANNOTATIONS, 'readwrite');
        tx.objectStore(STORE_ANNOTATIONS).put(normalized);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to save page annotation'));
      });
    } finally {
      db.close();
    }
  },

  async deleteAllAnnotationsForDocument(documentId: string): Promise<void> {
    if (!hasIdb()) {
      for (const [key, ann] of headlessAnnotationMap.entries()) {
        if (ann.documentId === documentId) headlessAnnotationMap.delete(key);
      }
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_ANNOTATIONS, 'readwrite');
        const st = tx.objectStore(STORE_ANNOTATIONS);
        const idx = st.index('by_documentId');
        const req = idx.openKeyCursor(IDBKeyRange.only(documentId));
        req.onsuccess = () => {
          const cursor = req.result;
          if (cursor) {
            st.delete(cursor.primaryKey);
            cursor.continue();
          }
        };
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to delete annotations for document'));
      });
    } finally {
      db.close();
    }
  },

  async deleteDocumentCascade(documentId: string): Promise<void> {
    const doc = await this.getDocumentById(documentId);
    if (!hasIdb()) {
      headlessRecordMap.delete(documentId);
      if (doc) {
        headlessBlobMap.delete(doc.storageRef);
        headlessChunkMap.delete(doc.storageRef);
      }
      for (const [key, ann] of headlessAnnotationMap.entries()) {
        if (ann.documentId === documentId) headlessAnnotationMap.delete(key);
      }
      for (let i = headlessHistoryList.length - 1; i >= 0; i--) {
        if (headlessHistoryList[i].documentId === documentId) headlessHistoryList.splice(i, 1);
      }
      for (const [sessId, sess] of headlessSessionMap.entries()) {
        if (sess.documentId === documentId) headlessSessionMap.delete(sessId);
      }
      for (const [idxKey, idxRec] of headlessPageIndexMap.entries()) {
        if (idxRec.documentId === documentId) headlessPageIndexMap.delete(idxKey);
      }
      for (const [bmKey, bmRec] of headlessHierarchicalBookmarkMap.entries()) {
        if (bmRec.documentId === documentId) headlessHierarchicalBookmarkMap.delete(bmKey);
      }
      await this.sweepOrphanAnnotationAssets();
      return;
    }

    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(
          [
            STORE_RECORDS,
            STORE_BLOBS,
            STORE_BLOB_CHUNKS,
            STORE_ANNOTATIONS,
            STORE_READING_HISTORY,
            STORE_SESSIONS,
            STORE_PAGE_SEARCH_INDEX,
            STORE_HIERARCHICAL_BOOKMARKS,
          ],
          'readwrite'
        );
        tx.objectStore(STORE_RECORDS).delete(documentId);
        if (doc) {
          tx.objectStore(STORE_BLOBS).delete(doc.storageRef);
          const chunkStore = tx.objectStore(STORE_BLOB_CHUNKS);
          const chunkIdx = chunkStore.index('by_storageRef');
          const cReq = chunkIdx.openKeyCursor(IDBKeyRange.only(doc.storageRef));
          cReq.onsuccess = () => {
            const c = cReq.result;
            if (c) {
              chunkStore.delete(c.primaryKey);
              c.continue();
            }
          };
        }
        const deleteByDocIdIndex = (storeName: string) => {
          const st = tx.objectStore(storeName);
          const dIdx = st.index('by_documentId');
          const dReq = dIdx.openKeyCursor(IDBKeyRange.only(documentId));
          dReq.onsuccess = () => {
            const cursor = dReq.result;
            if (cursor) {
              st.delete(cursor.primaryKey);
              cursor.continue();
            }
          };
        };
        deleteByDocIdIndex(STORE_ANNOTATIONS);
        deleteByDocIdIndex(STORE_READING_HISTORY);
        deleteByDocIdIndex(STORE_SESSIONS);
        deleteByDocIdIndex(STORE_PAGE_SEARCH_INDEX);
        deleteByDocIdIndex(STORE_HIERARCHICAL_BOOKMARKS);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to cascade-delete study document'));
      });
    } finally {
      db.close();
    }
    await this.sweepOrphanAnnotationAssets().catch(() => 0);
  },

  async recordReadingHistory(entry: Omit<ReadingHistoryEntry, 'id' | 'visitedAt'>): Promise<void> {
    const clean: ReadingHistoryEntry = {
      id: `${entry.documentId}:${entry.pageNumber}:${Date.now()}`,
      documentId: entry.documentId,
      documentTitle: entry.documentTitle,
      pageNumber: Math.max(0, Math.trunc(entry.pageNumber)),
      visitedAt: Date.now(),
    };
    if (!hasIdb()) {
      headlessHistoryList.unshift(clean);
      if (headlessHistoryList.length > 80) headlessHistoryList.length = 80;
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_READING_HISTORY, 'readwrite');
        tx.objectStore(STORE_READING_HISTORY).put(clean);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to record reading history'));
      });
    } finally {
      db.close();
    }
  },

  async listReadingHistory(limit = 50): Promise<ReadingHistoryEntry[]> {
    if (!hasIdb()) {
      return [...headlessHistoryList]
        .sort((a, b) => b.visitedAt - a.visitedAt)
        .slice(0, limit);
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<ReadingHistoryEntry[]>((resolve, reject) => {
        const tx = db.transaction(STORE_READING_HISTORY, 'readonly');
        const req = tx.objectStore(STORE_READING_HISTORY).getAll();
        req.onsuccess = () => {
          const list = ((req.result as ReadingHistoryEntry[]) || [])
            .sort((a, b) => b.visitedAt - a.visitedAt)
            .slice(0, limit);
          resolve(list);
        };
        req.onerror = () => reject(req.error || new Error('Failed to list reading history'));
      });
    } finally {
      db.close();
    }
  },

  async clearReadingHistory(): Promise<void> {
    if (!hasIdb()) {
      headlessHistoryList.length = 0;
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_READING_HISTORY, 'readwrite');
        tx.objectStore(STORE_READING_HISTORY).clear();
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to clear reading history'));
      });
    } finally {
      db.close();
    }
  },

  async replaceAllDocumentsForVault(
    records: StudyDocumentRecord[],
    annotations: DocumentAnnotationRecord[],
    blobsByRef: Map<string, StoredDocumentBlob>
  ): Promise<void> {
    const normalizedAnns: DocumentAnnotationRecord[] = annotations.map((a) => ({
      ...a,
      id: `${a.documentId}:${a.pageNumber}`,
      annotations: normalizePageAnnotations(a.annotations),
      masks: migrateMasksArray(a.masks).masks,
    }));
    if (!hasIdb()) {
      headlessRecordMap.clear();
      headlessBlobMap.clear();
      headlessChunkMap.clear();
      headlessAnnotationMap.clear();
      for (const r of records) headlessRecordMap.set(r.id, r);
      for (const a of normalizedAnns) headlessAnnotationMap.set(a.id, a);
      for (const [ref, blob] of blobsByRef.entries()) headlessBlobMap.set(ref, blob);
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(
          [STORE_RECORDS, STORE_BLOBS, STORE_BLOB_CHUNKS, STORE_ANNOTATIONS],
          'readwrite'
        );
        const recStore = tx.objectStore(STORE_RECORDS);
        const blobStore = tx.objectStore(STORE_BLOBS);
        const chunkStore = tx.objectStore(STORE_BLOB_CHUNKS);
        const annStore = tx.objectStore(STORE_ANNOTATIONS);
        recStore.clear();
        blobStore.clear();
        chunkStore.clear();
        annStore.clear();
        for (const r of records) recStore.put(r);
        for (const blob of blobsByRef.values()) {
          if (blob.bytes.byteLength > IDB_BLOB_CHUNK_BYTES) {
            for (let i = 0, c = 0; i < blob.bytes.byteLength; i += IDB_BLOB_CHUNK_BYTES, c++) {
              chunkStore.put({
                storageRef: blob.storageRef,
                chunkIndex: c,
                bytes: blob.bytes.slice(i, i + IDB_BLOB_CHUNK_BYTES),
              });
            }
          } else {
            blobStore.put(blob);
          }
        }
        for (const a of normalizedAnns) {
          annStore.put(a);
        }
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to replace study documents in IndexedDB'));
      });
    } finally {
      db.close();
    }
  },

  async countOrphanAnnotations(): Promise<number> {
    const docs = new Set((await this.listDocuments()).map((d) => d.id));
    const anns = await this.getAllAnnotations();
    return anns.filter((a) => !docs.has(a.documentId)).length;
  },

  async countOrphanPageIndexes(): Promise<number> {
    const docs = new Set((await this.listDocuments()).map((d) => d.id));
    const all = await this.listAllPageIndexes();
    return all.filter((e) => !docs.has(e.documentId)).length;
  },

  async countOrphanHierarchicalBookmarks(): Promise<number> {
    const docs = new Set((await this.listDocuments()).map((d) => d.id));
    const all = await this.listAllHierarchicalBookmarks();
    return all.filter((b) => !docs.has(b.documentId)).length;
  },

  async listOpenSessions(): Promise<DocumentSession[]> {
    const sortSessions = (list: DocumentSession[]) =>
      list
        .filter((s) => !s.isClosed)
        .sort((a, b) => {
          if (a.isPinned !== b.isPinned) return a.isPinned ? -1 : 1;
          if (a.tabOrder !== b.tabOrder) return a.tabOrder - b.tabOrder;
          return b.lastActiveAt - a.lastActiveAt;
        });
    if (!hasIdb()) {
      return sortSessions(Array.from(headlessSessionMap.values()));
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<DocumentSession[]>((resolve, reject) => {
        const tx = db.transaction(STORE_SESSIONS, 'readonly');
        const req = tx.objectStore(STORE_SESSIONS).getAll();
        req.onsuccess = () => resolve(sortSessions((req.result as DocumentSession[]) || []));
        req.onerror = () => reject(req.error || new Error('Failed to list open document sessions'));
      });
    } finally {
      db.close();
    }
  },

  async listClosedSessions(limit = 20): Promise<DocumentSession[]> {
    const sortClosed = (list: DocumentSession[]) =>
      list
        .filter((s) => Boolean(s.isClosed))
        .sort((a, b) => b.lastActiveAt - a.lastActiveAt)
        .slice(0, limit);
    if (!hasIdb()) {
      return sortClosed(Array.from(headlessSessionMap.values()));
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<DocumentSession[]>((resolve, reject) => {
        const tx = db.transaction(STORE_SESSIONS, 'readonly');
        const req = tx.objectStore(STORE_SESSIONS).getAll();
        req.onsuccess = () => resolve(sortClosed((req.result as DocumentSession[]) || []));
        req.onerror = () => reject(req.error || new Error('Failed to list closed document sessions'));
      });
    } finally {
      db.close();
    }
  },

  async upsertSession(session: DocumentSession): Promise<void> {
    if (!hasIdb()) {
      headlessSessionMap.set(session.sessionId, { ...session });
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_SESSIONS, 'readwrite');
        tx.objectStore(STORE_SESSIONS).put(session);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to save document session'));
      });
    } finally {
      db.close();
    }
  },

  async upsertSessions(sessions: DocumentSession[]): Promise<void> {
    if (sessions.length === 0) return;
    if (!hasIdb()) {
      for (const s of sessions) headlessSessionMap.set(s.sessionId, { ...s });
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_SESSIONS, 'readwrite');
        const store = tx.objectStore(STORE_SESSIONS);
        for (const s of sessions) store.put(s);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to batch save document sessions'));
      });
    } finally {
      db.close();
    }
  },

  async deleteSession(sessionId: string): Promise<void> {
    if (!hasIdb()) {
      headlessSessionMap.delete(sessionId);
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_SESSIONS, 'readwrite');
        tx.objectStore(STORE_SESSIONS).delete(sessionId);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to delete document session'));
      });
    } finally {
      db.close();
    }
  },

  async listTabGroups(): Promise<TabGroup[]> {
    const sortGroups = (list: TabGroup[]) =>
      [...list].sort((a, b) => a.sortOrder - b.sortOrder || a.createdAt - b.createdAt);
    if (!hasIdb()) {
      return sortGroups(Array.from(headlessTabGroupMap.values()));
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<TabGroup[]>((resolve, reject) => {
        const tx = db.transaction(STORE_TAB_GROUPS, 'readonly');
        const req = tx.objectStore(STORE_TAB_GROUPS).getAll();
        req.onsuccess = () => resolve(sortGroups((req.result as TabGroup[]) || []));
        req.onerror = () => reject(req.error || new Error('Failed to list tab groups'));
      });
    } finally {
      db.close();
    }
  },

  async upsertTabGroup(group: TabGroup): Promise<void> {
    if (!hasIdb()) {
      headlessTabGroupMap.set(group.id, { ...group });
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_TAB_GROUPS, 'readwrite');
        tx.objectStore(STORE_TAB_GROUPS).put(group);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to save tab group'));
      });
    } finally {
      db.close();
    }
  },

  async deleteTabGroupAndDetachSessions(groupId: string): Promise<void> {
    if (!hasIdb()) {
      headlessTabGroupMap.delete(groupId);
      for (const [id, sess] of headlessSessionMap.entries()) {
        if (sess.groupId === groupId) {
          headlessSessionMap.set(id, { ...sess, groupId: null });
        }
      }
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction([STORE_TAB_GROUPS, STORE_SESSIONS], 'readwrite');
        tx.objectStore(STORE_TAB_GROUPS).delete(groupId);
        const sessStore = tx.objectStore(STORE_SESSIONS);
        const req = sessStore.openCursor();
        req.onsuccess = () => {
          const cursor = req.result;
          if (cursor) {
            const val = cursor.value as DocumentSession;
            if (val.groupId === groupId) {
              cursor.update({ ...val, groupId: null });
            }
            cursor.continue();
          }
        };
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to delete tab group'));
      });
    } finally {
      db.close();
    }
  },

  async listWorkspacePresets(): Promise<WorkspacePreset[]> {
    const sortPresets = (list: WorkspacePreset[]) =>
      [...list].sort((a, b) => b.updatedAt - a.updatedAt);
    if (!hasIdb()) {
      return sortPresets(Array.from(headlessPresetMap.values()));
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<WorkspacePreset[]>((resolve, reject) => {
        const tx = db.transaction(STORE_WORKSPACE_PRESETS, 'readonly');
        const req = tx.objectStore(STORE_WORKSPACE_PRESETS).getAll();
        req.onsuccess = () => resolve(sortPresets((req.result as WorkspacePreset[]) || []));
        req.onerror = () => reject(req.error || new Error('Failed to list workspace presets'));
      });
    } finally {
      db.close();
    }
  },

  async upsertWorkspacePreset(preset: WorkspacePreset): Promise<void> {
    if (!hasIdb()) {
      headlessPresetMap.set(preset.id, { ...preset });
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_WORKSPACE_PRESETS, 'readwrite');
        tx.objectStore(STORE_WORKSPACE_PRESETS).put(preset);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to save workspace preset'));
      });
    } finally {
      db.close();
    }
  },

  async deleteWorkspacePreset(presetId: string): Promise<void> {
    if (!hasIdb()) {
      headlessPresetMap.delete(presetId);
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_WORKSPACE_PRESETS, 'readwrite');
        tx.objectStore(STORE_WORKSPACE_PRESETS).delete(presetId);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to delete workspace preset'));
      });
    } finally {
      db.close();
    }
  },

  // =====================================================================
  // Stage 3: Incremental Search Index & Hierarchical Bookmarks Stores
  // =====================================================================

  async listPageIndexesForDocument(documentId: string): Promise<PageSearchIndexRecord[]> {
    const sortEntries = (list: PageSearchIndexRecord[]) =>
      [...list].sort((a, b) => a.pageNumber - b.pageNumber);
    if (!hasIdb()) {
      return sortEntries(
        Array.from(headlessPageIndexMap.values()).filter((e) => e.documentId === documentId)
      );
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<PageSearchIndexRecord[]>((resolve, reject) => {
        const tx = db.transaction(STORE_PAGE_SEARCH_INDEX, 'readonly');
        const idx = tx.objectStore(STORE_PAGE_SEARCH_INDEX).index('by_documentId');
        const req = idx.getAll(documentId);
        req.onsuccess = () => resolve(sortEntries((req.result as PageSearchIndexRecord[]) || []));
        req.onerror = () => reject(req.error || new Error('Failed to list document search index'));
      });
    } finally {
      db.close();
    }
  },

  async listAllPageIndexes(): Promise<PageSearchIndexRecord[]> {
    const sortAll = (list: PageSearchIndexRecord[]) =>
      [...list].sort((a, b) => a.documentId.localeCompare(b.documentId) || a.pageNumber - b.pageNumber);
    if (!hasIdb()) {
      return sortAll(Array.from(headlessPageIndexMap.values()));
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<PageSearchIndexRecord[]>((resolve, reject) => {
        const tx = db.transaction(STORE_PAGE_SEARCH_INDEX, 'readonly');
        const req = tx.objectStore(STORE_PAGE_SEARCH_INDEX).getAll();
        req.onsuccess = () => resolve(sortAll((req.result as PageSearchIndexRecord[]) || []));
        req.onerror = () => reject(req.error || new Error('Failed to list all page indexes'));
      });
    } finally {
      db.close();
    }
  },

  async upsertPageIndex(entry: PageSearchIndexRecord): Promise<void> {
    if (!hasIdb()) {
      headlessPageIndexMap.set(entry.id, { ...entry });
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_PAGE_SEARCH_INDEX, 'readwrite');
        tx.objectStore(STORE_PAGE_SEARCH_INDEX).put(entry);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to save page search index'));
      });
    } finally {
      db.close();
    }
  },

  async upsertPageIndexes(entries: PageSearchIndexRecord[]): Promise<void> {
    if (entries.length === 0) return;
    if (!hasIdb()) {
      for (const e of entries) headlessPageIndexMap.set(e.id, { ...e });
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_PAGE_SEARCH_INDEX, 'readwrite');
        const store = tx.objectStore(STORE_PAGE_SEARCH_INDEX);
        for (const e of entries) store.put(e);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to batch save page indexes'));
      });
    } finally {
      db.close();
    }
  },

  async invalidatePageIndex(documentId: string, pageNumber: number): Promise<void> {
    const key = `${documentId}:${pageNumber}`;
    if (!hasIdb()) {
      headlessPageIndexMap.delete(key);
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_PAGE_SEARCH_INDEX, 'readwrite');
        tx.objectStore(STORE_PAGE_SEARCH_INDEX).delete(key);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to invalidate page index'));
      });
    } finally {
      db.close();
    }
  },

  async invalidateDocumentIndex(documentId: string): Promise<void> {
    if (!hasIdb()) {
      for (const [k, v] of headlessPageIndexMap.entries()) {
        if (v.documentId === documentId) headlessPageIndexMap.delete(k);
      }
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_PAGE_SEARCH_INDEX, 'readwrite');
        const store = tx.objectStore(STORE_PAGE_SEARCH_INDEX);
        const idx = store.index('by_documentId');
        const req = idx.openCursor(documentId);
        req.onsuccess = () => {
          const cursor = req.result;
          if (cursor) {
            cursor.delete();
            cursor.continue();
          }
        };
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to invalidate document index'));
      });
    } finally {
      db.close();
    }
  },

  async listHierarchicalBookmarksForDocument(documentId: string): Promise<HierarchicalBookmark[]> {
    const sortItems = (list: HierarchicalBookmark[]) =>
      [...list].sort(
        (a, b) =>
          Number(b.isFolder) - Number(a.isFolder) ||
          a.sortOrder - b.sortOrder ||
          a.pageNumber - b.pageNumber ||
          a.createdAt - b.createdAt
      );
    if (!hasIdb()) {
      return sortItems(
        Array.from(headlessHierarchicalBookmarkMap.values()).filter((b) => b.documentId === documentId)
      );
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<HierarchicalBookmark[]>((resolve, reject) => {
        const tx = db.transaction(STORE_HIERARCHICAL_BOOKMARKS, 'readonly');
        const idx = tx.objectStore(STORE_HIERARCHICAL_BOOKMARKS).index('by_documentId');
        const req = idx.getAll(documentId);
        req.onsuccess = () => resolve(sortItems((req.result as HierarchicalBookmark[]) || []));
        req.onerror = () => reject(req.error || new Error('Failed to list hierarchical bookmarks'));
      });
    } finally {
      db.close();
    }
  },

  async listAllHierarchicalBookmarks(): Promise<HierarchicalBookmark[]> {
    const sortAll = (list: HierarchicalBookmark[]) =>
      [...list].sort(
        (a, b) =>
          a.documentId.localeCompare(b.documentId) ||
          a.sortOrder - b.sortOrder ||
          a.pageNumber - b.pageNumber
      );
    if (!hasIdb()) {
      return sortAll(Array.from(headlessHierarchicalBookmarkMap.values()));
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<HierarchicalBookmark[]>((resolve, reject) => {
        const tx = db.transaction(STORE_HIERARCHICAL_BOOKMARKS, 'readonly');
        const req = tx.objectStore(STORE_HIERARCHICAL_BOOKMARKS).getAll();
        req.onsuccess = () => resolve(sortAll((req.result as HierarchicalBookmark[]) || []));
        req.onerror = () => reject(req.error || new Error('Failed to list all bookmarks'));
      });
    } finally {
      db.close();
    }
  },

  async upsertHierarchicalBookmark(bookmark: HierarchicalBookmark): Promise<void> {
    if (!hasIdb()) {
      headlessHierarchicalBookmarkMap.set(bookmark.id, { ...bookmark });
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_HIERARCHICAL_BOOKMARKS, 'readwrite');
        tx.objectStore(STORE_HIERARCHICAL_BOOKMARKS).put(bookmark);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to save hierarchical bookmark'));
      });
    } finally {
      db.close();
    }
  },

  async upsertHierarchicalBookmarks(bookmarks: HierarchicalBookmark[]): Promise<void> {
    if (bookmarks.length === 0) return;
    if (!hasIdb()) {
      for (const b of bookmarks) headlessHierarchicalBookmarkMap.set(b.id, { ...b });
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_HIERARCHICAL_BOOKMARKS, 'readwrite');
        const store = tx.objectStore(STORE_HIERARCHICAL_BOOKMARKS);
        for (const b of bookmarks) store.put(b);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to batch save bookmarks'));
      });
    } finally {
      db.close();
    }
  },

  async deleteHierarchicalBookmarkIds(ids: string[]): Promise<void> {
    if (ids.length === 0) return;
    if (!hasIdb()) {
      for (const id of ids) headlessHierarchicalBookmarkMap.delete(id);
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_HIERARCHICAL_BOOKMARKS, 'readwrite');
        const store = tx.objectStore(STORE_HIERARCHICAL_BOOKMARKS);
        for (const id of ids) store.delete(id);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to delete hierarchical bookmarks'));
      });
    } finally {
      db.close();
    }
  },

  async deleteHierarchicalBookmarksForDocument(documentId: string): Promise<void> {
    if (!hasIdb()) {
      for (const [k, v] of headlessHierarchicalBookmarkMap.entries()) {
        if (v.documentId === documentId) headlessHierarchicalBookmarkMap.delete(k);
      }
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_HIERARCHICAL_BOOKMARKS, 'readwrite');
        const idx = tx.objectStore(STORE_HIERARCHICAL_BOOKMARKS).index('by_documentId');
        const req = idx.openCursor(documentId);
        req.onsuccess = () => {
          const cursor = req.result;
          if (cursor) {
            cursor.delete();
            cursor.continue();
          }
        };
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to clear hierarchical bookmarks for document'));
      });
    } finally {
      db.close();
    }
  },

  async saveAnnotationAsset(asset: StoredAnnotationAsset): Promise<void> {
    if (!hasIdb()) {
      headlessAssetMap.set(asset.assetRef, {
        ...asset,
        bytes: new Uint8Array(asset.bytes),
      });
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_DOC_ASSETS, 'readwrite');
        tx.objectStore(STORE_DOC_ASSETS).put({
          ...asset,
          bytes: new Uint8Array(asset.bytes),
        });
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to save annotation asset'));
      });
    } finally {
      db.close();
    }
  },

  async getAnnotationAsset(assetRef: string): Promise<StoredAnnotationAsset | null> {
    if (!assetRef) return null;
    if (!hasIdb()) {
      const hit = headlessAssetMap.get(assetRef);
      return hit ? { ...hit, bytes: new Uint8Array(hit.bytes) } : null;
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<StoredAnnotationAsset | null>((resolve, reject) => {
        const tx = db.transaction(STORE_DOC_ASSETS, 'readonly');
        const req = tx.objectStore(STORE_DOC_ASSETS).get(assetRef);
        req.onsuccess = () => {
          const hit = req.result as StoredAnnotationAsset | undefined;
          resolve(hit ? { ...hit, bytes: new Uint8Array(hit.bytes) } : null);
        };
        req.onerror = () => reject(req.error || new Error('Failed to read annotation asset'));
      });
    } finally {
      db.close();
    }
  },

  async getAllAnnotationAssets(): Promise<StoredAnnotationAsset[]> {
    if (!hasIdb()) {
      return Array.from(headlessAssetMap.values()).map((a) => ({
        ...a,
        bytes: new Uint8Array(a.bytes),
      }));
    }
    const db = await openStudyDocsIdb();
    try {
      return await new Promise<StoredAnnotationAsset[]>((resolve, reject) => {
        const tx = db.transaction(STORE_DOC_ASSETS, 'readonly');
        const req = tx.objectStore(STORE_DOC_ASSETS).getAll();
        req.onsuccess = () => {
          const list = (req.result as StoredAnnotationAsset[]) || [];
          resolve(list.map((a) => ({ ...a, bytes: new Uint8Array(a.bytes) })));
        };
        req.onerror = () => reject(req.error || new Error('Failed to list annotation assets'));
      });
    } finally {
      db.close();
    }
  },

  async putAnnotationAssets(assets: StoredAnnotationAsset[]): Promise<void> {
    if (assets.length === 0) return;
    if (!hasIdb()) {
      for (const asset of assets) {
        headlessAssetMap.set(asset.assetRef, { ...asset, bytes: new Uint8Array(asset.bytes) });
      }
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_DOC_ASSETS, 'readwrite');
        const store = tx.objectStore(STORE_DOC_ASSETS);
        for (const asset of assets) {
          store.put({ ...asset, bytes: new Uint8Array(asset.bytes) });
        }
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to store annotation assets'));
      });
    } finally {
      db.close();
    }
  },

  async replaceAnnotationAssetsForVault(assets: StoredAnnotationAsset[]): Promise<void> {
    if (!hasIdb()) {
      headlessAssetMap.clear();
      for (const asset of assets) {
        headlessAssetMap.set(asset.assetRef, { ...asset, bytes: new Uint8Array(asset.bytes) });
      }
      return;
    }
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_DOC_ASSETS, 'readwrite');
        const store = tx.objectStore(STORE_DOC_ASSETS);
        store.clear();
        for (const asset of assets) {
          store.put({ ...asset, bytes: new Uint8Array(asset.bytes) });
        }
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to replace annotation assets'));
      });
    } finally {
      db.close();
    }
  },

  async sweepOrphanAnnotationAssets(): Promise<number> {
    const anns = await this.getAllAnnotations();
    const referenced = new Set<string>();
    for (const rec of anns) {
      for (const obj of rec.annotations?.canvasObjects ?? []) {
        if ((obj.kind === 'IMAGE_SNIPPET' || (obj.kind as string) === 'IMAGE_OBJECT') && obj.assetRef) {
          referenced.add(obj.assetRef);
        }
      }
    }
    if (!hasIdb()) {
      let removed = 0;
      for (const key of Array.from(headlessAssetMap.keys())) {
        if (!referenced.has(key)) {
          headlessAssetMap.delete(key);
          removed++;
        }
      }
      return removed;
    }
    const existing = await this.getAllAnnotationAssets();
    const orphanKeys = existing.filter((a) => !referenced.has(a.assetRef)).map((a) => a.assetRef);
    if (orphanKeys.length === 0) return 0;
    const db = await openStudyDocsIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_DOC_ASSETS, 'readwrite');
        const store = tx.objectStore(STORE_DOC_ASSETS);
        for (const k of orphanKeys) store.delete(k);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to sweep orphan annotation assets'));
      });
      return orphanKeys.length;
    } finally {
      db.close();
    }
  },

  async clearHeadlessStateForTests(): Promise<void> {
    headlessBlobMap.clear();
    headlessChunkMap.clear();
    headlessRecordMap.clear();
    headlessAnnotationMap.clear();
    headlessHistoryList.length = 0;
    headlessSessionMap.clear();
    headlessTabGroupMap.clear();
    headlessPresetMap.clear();
    headlessPageIndexMap.clear();
    headlessHierarchicalBookmarkMap.clear();
    headlessAssetMap.clear();
  },
};

