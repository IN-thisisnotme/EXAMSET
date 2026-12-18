import type {
  FlashcardSrsState,
  VocabularyCategorizationExclusion,
  VocabularyDeck,
  VocabularyEntry,
  VocabularyEntryFolderLink,
  VocabularyFolder,
} from '../types/phase4';
import {
  normalizeCategorizationExclusion,
  normalizeGlossaryDetails,
  normalizeVocabularyFolder,
} from '../utils/vocabularyFolderUtils';

const VOCAB_IDB_NAME = 'examset_vocab_db_v1';
const VOCAB_IDB_VERSION = 1;

const STORE_DECKS = 'vocab_decks';
const STORE_ENTRIES = 'vocab_entries';
const STORE_FOLDERS = 'vocab_folders';
const STORE_LINKS = 'vocab_entry_folders';
const STORE_SRS = 'vocab_srs';
const STORE_META = 'vocab_meta';

const META_MIGRATED_KEY = 'migrated_from_localstorage_v1';
const META_EXCLUSIONS_KEY = 'vocab_categorization_exclusions_v1';

interface StoredDeckRecord {
  id: string;
  title: string;
  language: string;
  languageVariant: string;
  translationLanguage: string;
  levelCode: VocabularyDeck['levelCode'];
  customLevelLabel: string;
  domain: string;
  createdAt: number;
  updatedAt: number;
}

interface StoredEntryRecord extends VocabularyEntry {
  deckId: string;
  normalizedWordKey: string;
}

interface StoredLinkRecord extends VocabularyEntryFolderLink {
  linkKey: string;
}

interface StoredSrsRecord extends FlashcardSrsState {
  srsKey: string;
  deckId: string;
  entryId: string;
}

export interface VocabHydratedState {
  decks: VocabularyDeck[];
  folders: VocabularyFolder[];
  links: VocabularyEntryFolderLink[];
  srsByDeck: Record<string, Record<string, FlashcardSrsState>>;
  categorizationExclusions: VocabularyCategorizationExclusion[];
  fromIdb: boolean;
}

export interface VocabMemoryIndex {
  decks: VocabularyDeck[];
  folders: VocabularyFolder[];
  links: VocabularyEntryFolderLink[];
  srsByDeck: Record<string, Record<string, FlashcardSrsState>>;
  categorizationExclusions: VocabularyCategorizationExclusion[];
  foldersById: Map<string, VocabularyFolder>;
  foldersByCanonicalPath: Map<string, VocabularyFolder>;
  folderIdsByEntryId: Map<string, string[]>;
  entryIdsByFolderId: Map<string, Set<string>>;
  entryIdsByWordKey: Map<string, Set<string>>;
}

let cachedIndex: VocabMemoryIndex | null = null;
let cachedHydrated = false;

export function normalizeWordKeyForWebIndex(raw: string): string {
  return String(raw || '')
    .trim()
    .normalize('NFKD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/\s+/g, ' ');
}

export function buildVocabMemoryIndex(
  decks: VocabularyDeck[],
  folders: VocabularyFolder[],
  links: VocabularyEntryFolderLink[],
  srsByDeck: Record<string, Record<string, FlashcardSrsState>>,
  categorizationExclusions: VocabularyCategorizationExclusion[] = cachedIndex?.categorizationExclusions || []
): VocabMemoryIndex {
  const foldersById = new Map<string, VocabularyFolder>();
  const foldersByCanonicalPath = new Map<string, VocabularyFolder>();
  for (const f of folders) {
    const clean = normalizeVocabularyFolder(f);
    if (!clean) continue;
    foldersById.set(clean.id, clean);
    const ck = `${clean.language.trim().toLowerCase()}|${clean.canonicalPathKey.trim().toLowerCase()}`;
    if (!foldersByCanonicalPath.has(ck)) {
      foldersByCanonicalPath.set(ck, clean);
    }
  }

  const folderIdsByEntryId = new Map<string, string[]>();
  const entryIdsByFolderId = new Map<string, Set<string>>();

  const attachLink = (entryId: string, folderId: string) => {
    if (!entryId || !folderId) return;
    const list = folderIdsByEntryId.get(entryId) || [];
    if (!list.includes(folderId)) {
      list.push(folderId);
      folderIdsByEntryId.set(entryId, list);
    }
    let set = entryIdsByFolderId.get(folderId);
    if (!set) {
      set = new Set<string>();
      entryIdsByFolderId.set(folderId, set);
    }
    set.add(entryId);
  };

  for (const l of links) {
    attachLink(l.entryId, l.folderId);
  }

  const entryIdsByWordKey = new Map<string, Set<string>>();
  const hydratedDecks = decks.map((deck) => ({
    ...deck,
    entries: (deck.entries || []).map((entry) => {
      for (const fId of entry.folderIds || []) {
        attachLink(entry.id, fId);
      }
      const resolvedFolderIds = folderIdsByEntryId.get(entry.id) || entry.folderIds || [];
      const wk = normalizeWordKeyForWebIndex(entry.word);
      if (wk) {
        let wSet = entryIdsByWordKey.get(wk);
        if (!wSet) {
          wSet = new Set<string>();
          entryIdsByWordKey.set(wk, wSet);
        }
        wSet.add(entry.id);
      }
      const normGlossary = normalizeGlossaryDetails(entry.glossaryDetails);
      return {
        ...entry,
        ...(resolvedFolderIds.length > 0 ? { folderIds: resolvedFolderIds } : {}),
        ...(normGlossary ? { glossaryDetails: normGlossary } : {}),
      };
    }),
  }));

  const normalizedLinks: VocabularyEntryFolderLink[] = [];
  const seenLinkKeys = new Set<string>();
  for (const l of links) {
    const key = `${l.entryId}|${l.folderId}`;
    if (!seenLinkKeys.has(key) && l.entryId && l.folderId) {
      seenLinkKeys.add(key);
      normalizedLinks.push(l);
    }
  }
  for (const deck of hydratedDecks) {
    for (const entry of deck.entries) {
      for (const fId of entry.folderIds || []) {
        const key = `${entry.id}|${fId}`;
        if (!seenLinkKeys.has(key)) {
          seenLinkKeys.add(key);
          normalizedLinks.push({
            entryId: entry.id,
            folderId: fId,
            isPrimary: true,
            assignedAt: entry.updatedAt || entry.createdAt || Date.now(),
          });
        }
      }
    }
  }

  const idx: VocabMemoryIndex = {
    decks: hydratedDecks,
    folders: Array.from(foldersById.values()),
    links: normalizedLinks,
    srsByDeck,
    categorizationExclusions: categorizationExclusions
      .map((e) => normalizeCategorizationExclusion(e))
      .filter((e): e is VocabularyCategorizationExclusion => e !== null),
    foldersById,
    foldersByCanonicalPath,
    folderIdsByEntryId,
    entryIdsByFolderId,
    entryIdsByWordKey,
  };
  cachedIndex = idx;
  return idx;
}

export function getCachedVocabIndex(): VocabMemoryIndex | null {
  return cachedIndex;
}

export function isVocabIdbHydrated(): boolean {
  return cachedHydrated;
}

function openVocabIdb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    if (typeof indexedDB === 'undefined') {
      reject(new Error('IndexedDB unavailable'));
      return;
    }
    const req = indexedDB.open(VOCAB_IDB_NAME, VOCAB_IDB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_DECKS)) {
        db.createObjectStore(STORE_DECKS, { keyPath: 'id' });
      }
      if (!db.objectStoreNames.contains(STORE_ENTRIES)) {
        const entryStore = db.createObjectStore(STORE_ENTRIES, { keyPath: 'id' });
        entryStore.createIndex('by_deckId', 'deckId', { unique: false });
        entryStore.createIndex('by_wordKey', 'normalizedWordKey', { unique: false });
      }
      if (!db.objectStoreNames.contains(STORE_FOLDERS)) {
        const folderStore = db.createObjectStore(STORE_FOLDERS, { keyPath: 'id' });
        folderStore.createIndex('by_language', 'language', { unique: false });
        folderStore.createIndex('by_canonicalPathKey', 'canonicalPathKey', { unique: false });
      }
      if (!db.objectStoreNames.contains(STORE_LINKS)) {
        const linkStore = db.createObjectStore(STORE_LINKS, { keyPath: 'linkKey' });
        linkStore.createIndex('by_entryId', 'entryId', { unique: false });
        linkStore.createIndex('by_folderId', 'folderId', { unique: false });
      }
      if (!db.objectStoreNames.contains(STORE_SRS)) {
        const srsStore = db.createObjectStore(STORE_SRS, { keyPath: 'srsKey' });
        srsStore.createIndex('by_dueAtMillis', 'dueAtMillis', { unique: false });
      }
      if (!db.objectStoreNames.contains(STORE_META)) {
        db.createObjectStore(STORE_META, { keyPath: 'key' });
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error || new Error('Failed to open vocabulary IndexedDB'));
  });
}

function readAllFromStore<T>(store: IDBObjectStore): Promise<T[]> {
  return new Promise((resolve, reject) => {
    const req = store.getAll();
    req.onsuccess = () => resolve((req.result || []) as T[]);
    req.onerror = () => reject(req.error || new Error('Failed to read IndexedDB store'));
  });
}

function getFromStore<T>(store: IDBObjectStore, key: IDBValidKey): Promise<T | undefined> {
  return new Promise((resolve, reject) => {
    const req = store.get(key);
    req.onsuccess = () => resolve(req.result as T | undefined);
    req.onerror = () => reject(req.error || new Error('Failed to read IndexedDB record'));
  });
}

export const VocabIdbStore = {
  async hydrateWithMigration(
    legacyDecks: VocabularyDeck[],
    legacyFolders: VocabularyFolder[],
    legacyLinks: VocabularyEntryFolderLink[],
    legacySrs: Record<string, Record<string, FlashcardSrsState>>,
    legacyExclusions: VocabularyCategorizationExclusion[] = []
  ): Promise<VocabHydratedState> {
    if (typeof indexedDB === 'undefined') {
      const indexed = buildVocabMemoryIndex(
        legacyDecks,
        legacyFolders,
        legacyLinks,
        legacySrs,
        legacyExclusions
      );
      cachedHydrated = true;
      return {
        decks: indexed.decks,
        folders: indexed.folders,
        links: indexed.links,
        srsByDeck: indexed.srsByDeck,
        categorizationExclusions: indexed.categorizationExclusions,
        fromIdb: false,
      };
    }

    try {
      const db = await openVocabIdb();
      try {
        const readTx = db.transaction(
          [STORE_DECKS, STORE_ENTRIES, STORE_FOLDERS, STORE_LINKS, STORE_SRS, STORE_META],
          'readonly'
        );
        const [deckRows, entryRows, folderRows, linkRows, srsRows, migratedFlag, exclusionMeta] =
          await Promise.all([
            readAllFromStore<StoredDeckRecord>(readTx.objectStore(STORE_DECKS)),
            readAllFromStore<StoredEntryRecord>(readTx.objectStore(STORE_ENTRIES)),
            readAllFromStore<VocabularyFolder>(readTx.objectStore(STORE_FOLDERS)),
            readAllFromStore<StoredLinkRecord>(readTx.objectStore(STORE_LINKS)),
            readAllFromStore<StoredSrsRecord>(readTx.objectStore(STORE_SRS)),
            getFromStore<{ key: string; value: boolean }>(
              readTx.objectStore(STORE_META),
              META_MIGRATED_KEY
            ),
            getFromStore<{ key: string; value: VocabularyCategorizationExclusion[] }>(
              readTx.objectStore(STORE_META),
              META_EXCLUSIONS_KEY
            ),
          ]);

        const idbEmpty = deckRows.length === 0 && entryRows.length === 0 && srsRows.length === 0;
        const legacyHasData =
          legacyDecks.length > 0 ||
          legacyFolders.length > 0 ||
          Object.keys(legacySrs).length > 0 ||
          legacyExclusions.length > 0;

        if (idbEmpty && legacyHasData && !migratedFlag?.value) {
          await this.replaceSnapshotInDb(
            db,
            legacyDecks,
            legacyFolders,
            legacyLinks,
            legacySrs,
            true,
            legacyExclusions
          );
          const indexed = buildVocabMemoryIndex(
            legacyDecks,
            legacyFolders,
            legacyLinks,
            legacySrs,
            legacyExclusions
          );
          cachedHydrated = true;
          return {
            decks: indexed.decks,
            folders: indexed.folders,
            links: indexed.links,
            srsByDeck: indexed.srsByDeck,
            categorizationExclusions: indexed.categorizationExclusions,
            fromIdb: true,
          };
        }

        const entriesByDeckId = new Map<string, VocabularyEntry[]>();
        for (const row of entryRows) {
          const { deckId, normalizedWordKey: _ignored, ...rest } = row;
          const list = entriesByDeckId.get(deckId) || [];
          list.push(rest);
          entriesByDeckId.set(deckId, list);
        }

        const decks: VocabularyDeck[] = deckRows.map((d) => ({
          ...d,
          entries: (entriesByDeckId.get(d.id) || []).sort((a, b) =>
            a.word.localeCompare(b.word)
          ),
        }));

        const folders = folderRows
          .map((f) => normalizeVocabularyFolder(f))
          .filter((f): f is VocabularyFolder => f !== null);

        const links: VocabularyEntryFolderLink[] = linkRows.map(({ linkKey: _lk, ...rest }) => rest);

        const srsByDeck: Record<string, Record<string, FlashcardSrsState>> = {};
        for (const s of srsRows) {
          const { srsKey: _sk, deckId, entryId, ...state } = s;
          if (!srsByDeck[deckId]) srsByDeck[deckId] = {};
          srsByDeck[deckId][entryId] = state;
        }

        const storedExclusions = Array.isArray(exclusionMeta?.value)
          ? exclusionMeta.value
              .map((e) => normalizeCategorizationExclusion(e))
              .filter((e): e is VocabularyCategorizationExclusion => e !== null)
          : legacyExclusions;

        if (decks.length === 0 && legacyDecks.length > 0) {
          await this.replaceSnapshotInDb(
            db,
            legacyDecks,
            legacyFolders,
            legacyLinks,
            legacySrs,
            true,
            storedExclusions
          );
          const indexed = buildVocabMemoryIndex(
            legacyDecks,
            legacyFolders,
            legacyLinks,
            legacySrs,
            storedExclusions
          );
          cachedHydrated = true;
          return {
            decks: indexed.decks,
            folders: indexed.folders,
            links: indexed.links,
            srsByDeck: indexed.srsByDeck,
            categorizationExclusions: indexed.categorizationExclusions,
            fromIdb: true,
          };
        }

        const indexed = buildVocabMemoryIndex(
          decks,
          folders,
          links,
          srsByDeck,
          storedExclusions
        );
        cachedHydrated = true;
        return {
          decks: indexed.decks,
          folders: indexed.folders,
          links: indexed.links,
          srsByDeck: indexed.srsByDeck,
          categorizationExclusions: indexed.categorizationExclusions,
          fromIdb: true,
        };
      } finally {
        db.close();
      }
    } catch (err) {
      console.warn('VocabIdbStore hydration fallback to localStorage:', err);
      const indexed = buildVocabMemoryIndex(
        legacyDecks,
        legacyFolders,
        legacyLinks,
        legacySrs,
        legacyExclusions
      );
      cachedHydrated = true;
      return {
        decks: indexed.decks,
        folders: indexed.folders,
        links: indexed.links,
        srsByDeck: indexed.srsByDeck,
        categorizationExclusions: indexed.categorizationExclusions,
        fromIdb: false,
      };
    }
  },

  async replaceSnapshotInDb(
    existingDb: IDBDatabase | null,
    decks: VocabularyDeck[],
    folders: VocabularyFolder[],
    links: VocabularyEntryFolderLink[],
    srsByDeck: Record<string, Record<string, FlashcardSrsState>>,
    markMigrated: boolean = false,
    categorizationExclusions?: VocabularyCategorizationExclusion[]
  ): Promise<void> {
    const db = existingDb || (await openVocabIdb());
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(
          [STORE_DECKS, STORE_ENTRIES, STORE_FOLDERS, STORE_LINKS, STORE_SRS, STORE_META],
          'readwrite'
        );
        const deckStore = tx.objectStore(STORE_DECKS);
        const entryStore = tx.objectStore(STORE_ENTRIES);
        const folderStore = tx.objectStore(STORE_FOLDERS);
        const linkStore = tx.objectStore(STORE_LINKS);
        const srsStore = tx.objectStore(STORE_SRS);
        const metaStore = tx.objectStore(STORE_META);

        deckStore.clear();
        entryStore.clear();
        folderStore.clear();
        linkStore.clear();
        srsStore.clear();

        const linkDedupe = new Map<string, StoredLinkRecord>();
        for (const l of links) {
          if (l.entryId && l.folderId) {
            const linkKey = `${l.entryId}|${l.folderId}`;
            linkDedupe.set(linkKey, { ...l, linkKey });
          }
        }

        for (const d of decks) {
          const { entries, ...deckMeta } = d;
          deckStore.put(deckMeta);
          for (const e of entries || []) {
            entryStore.put({
              ...e,
              deckId: d.id,
              normalizedWordKey: normalizeWordKeyForWebIndex(e.word),
            });
            for (const fId of e.folderIds || []) {
              const linkKey = `${e.id}|${fId}`;
              if (!linkDedupe.has(linkKey)) {
                linkDedupe.set(linkKey, {
                  linkKey,
                  entryId: e.id,
                  folderId: fId,
                  isPrimary: true,
                  assignedAt: e.updatedAt || e.createdAt || Date.now(),
                });
              }
            }
          }
        }

        for (const f of folders) {
          const clean = normalizeVocabularyFolder(f);
          if (clean) folderStore.put(clean);
        }

        for (const link of linkDedupe.values()) {
          linkStore.put(link);
        }

        for (const [deckId, entryMap] of Object.entries(srsByDeck || {})) {
          for (const [entryId, st] of Object.entries(entryMap || {})) {
            srsStore.put({
              ...st,
              srsKey: `${deckId}|${entryId}`,
              deckId,
              entryId,
            });
          }
        }

        if (markMigrated) {
          metaStore.put({ key: META_MIGRATED_KEY, value: true, migratedAt: Date.now() });
        }
        if (categorizationExclusions !== undefined) {
          metaStore.put({
            key: META_EXCLUSIONS_KEY,
            value: categorizationExclusions,
            updatedAt: Date.now(),
          });
        }

        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to write vocabulary snapshot to IndexedDB'));
      });
    } finally {
      if (!existingDb) db.close();
    }
  },

  async saveCategorizationExclusions(
    exclusions: VocabularyCategorizationExclusion[]
  ): Promise<void> {
    if (typeof indexedDB === 'undefined') return;
    const db = await openVocabIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_META, 'readwrite');
        tx.objectStore(STORE_META).put({
          key: META_EXCLUSIONS_KEY,
          value: exclusions,
          updatedAt: Date.now(),
        });
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to save categorization exclusions'));
      });
    } finally {
      db.close();
    }
  },

  async saveDecks(decks: VocabularyDeck[]): Promise<void> {
    if (typeof indexedDB === 'undefined') return;
    const db = await openVocabIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction([STORE_DECKS, STORE_ENTRIES, STORE_LINKS], 'readwrite');
        const deckStore = tx.objectStore(STORE_DECKS);
        const entryStore = tx.objectStore(STORE_ENTRIES);
        const linkStore = tx.objectStore(STORE_LINKS);
        deckStore.clear();
        entryStore.clear();
        for (const d of decks) {
          const { entries, ...deckMeta } = d;
          deckStore.put(deckMeta);
          for (const e of entries || []) {
            entryStore.put({
              ...e,
              deckId: d.id,
              normalizedWordKey: normalizeWordKeyForWebIndex(e.word),
            });
            for (const fId of e.folderIds || []) {
              linkStore.put({
                linkKey: `${e.id}|${fId}`,
                entryId: e.id,
                folderId: fId,
                isPrimary: true,
                assignedAt: e.updatedAt || e.createdAt || Date.now(),
              });
            }
          }
        }
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to save vocabulary decks'));
      });
    } finally {
      db.close();
    }
  },

  async saveFoldersAndLinks(
    folders: VocabularyFolder[],
    links: VocabularyEntryFolderLink[]
  ): Promise<void> {
    if (typeof indexedDB === 'undefined') return;
    const db = await openVocabIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction([STORE_FOLDERS, STORE_LINKS], 'readwrite');
        const folderStore = tx.objectStore(STORE_FOLDERS);
        const linkStore = tx.objectStore(STORE_LINKS);
        folderStore.clear();
        linkStore.clear();
        for (const f of folders) {
          const clean = normalizeVocabularyFolder(f);
          if (clean) folderStore.put(clean);
        }
        for (const l of links) {
          if (l.entryId && l.folderId) {
            linkStore.put({ ...l, linkKey: `${l.entryId}|${l.folderId}` });
          }
        }
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to save vocabulary folders and links'));
      });
    } finally {
      db.close();
    }
  },

  async putSingleSrs(
    deckId: string,
    entryId: string,
    state: FlashcardSrsState
  ): Promise<void> {
    if (typeof indexedDB === 'undefined' || !deckId || !entryId) return;
    const db = await openVocabIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_SRS, 'readwrite');
        tx.objectStore(STORE_SRS).put({
          ...state,
          srsKey: `${deckId}|${entryId}`,
          deckId,
          entryId,
        });
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to write SRS entry'));
      });
    } finally {
      db.close();
    }
  },

  async saveAllSrs(srsByDeck: Record<string, Record<string, FlashcardSrsState>>): Promise<void> {
    if (typeof indexedDB === 'undefined') return;
    const db = await openVocabIdb();
    try {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_SRS, 'readwrite');
        const store = tx.objectStore(STORE_SRS);
        store.clear();
        for (const [deckId, map] of Object.entries(srsByDeck || {})) {
          for (const [entryId, st] of Object.entries(map || {})) {
            store.put({
              ...st,
              srsKey: `${deckId}|${entryId}`,
              deckId,
              entryId,
            });
          }
        }
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error || new Error('Failed to save SRS map'));
      });
    } finally {
      db.close();
    }
  },
};
