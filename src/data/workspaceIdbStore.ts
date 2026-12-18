export type WorkspaceStoreKey =
  | 'papers'
  | 'folders'
  | 'attempts'
  | 'sessions'
  | 'countdowns'
  | 'study_notes'
  | 'knowledge_courses'
  | 'headword_inbox'
  | 'headword_dismissed'
  | 'wotd_states'
  | 'recent_vocab_lookups'
  | 'prompt_presets'
  | 'study_todos'
  | 'daily_analytics'
  | 'vault_snapshots'
  | 'upsc_profile_state';

const WORKSPACE_IDB_NAME = 'examset_workspace_db_v1';
const WORKSPACE_IDB_VERSION = 1;
const STORE_RECORDS = 'workspace_records';
const STORE_META = 'workspace_meta';
const META_MIGRATED_KEY = 'migrated_from_localstorage_v1';

const memoryCache = new Map<WorkspaceStoreKey, unknown>();
const dirtyBeforeHydration = new Set<WorkspaceStoreKey>();
const pendingWrites = new Map<WorkspaceStoreKey, Promise<void>>();
let workspaceHydrated = false;

export function hasIndexedDbSupport(): boolean {
  return typeof indexedDB !== 'undefined';
}

export function isWorkspaceIdbHydrated(): boolean {
  return workspaceHydrated && hasIndexedDbSupport();
}

function openWorkspaceIdb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    if (typeof indexedDB === 'undefined') {
      reject(new Error('IndexedDB unavailable'));
      return;
    }
    const req = indexedDB.open(WORKSPACE_IDB_NAME, WORKSPACE_IDB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_RECORDS)) {
        db.createObjectStore(STORE_RECORDS);
      }
      if (!db.objectStoreNames.contains(STORE_META)) {
        db.createObjectStore(STORE_META);
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () =>
      reject(req.error || new Error('Failed to open workspace IndexedDB'));
  });
}

async function putRecordInIdb(key: WorkspaceStoreKey, value: unknown): Promise<void> {
  if (!hasIndexedDbSupport()) return;
  const db = await openWorkspaceIdb();
  try {
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction(STORE_RECORDS, 'readwrite');
      tx.objectStore(STORE_RECORDS).put(value, key);
      tx.oncomplete = () => resolve();
      tx.onerror = () =>
        reject(tx.error || new Error(`Failed to persist workspace key "${key}"`));
    });
  } finally {
    db.close();
  }
}

export const WorkspaceIdbStore = {
  getCached<T>(key: WorkspaceStoreKey): { hit: true; value: T } | { hit: false } {
    if (!hasIndexedDbSupport()) {
      return { hit: false };
    }
    if ((workspaceHydrated || dirtyBeforeHydration.has(key)) && memoryCache.has(key)) {
      return { hit: true, value: memoryCache.get(key) as T };
    }
    return { hit: false };
  },

  setAndPersist<T>(
    key: WorkspaceStoreKey,
    value: T,
    fallbackLocalWrite: () => void
  ): void {
    if (!hasIndexedDbSupport()) {
      fallbackLocalWrite();
      return;
    }

    memoryCache.set(key, value);
    if (!workspaceHydrated) {
      dirtyBeforeHydration.add(key);
    }

    const prev = pendingWrites.get(key) || Promise.resolve();
    const next = prev
      .catch(() => undefined)
      .then(() => putRecordInIdb(key, value))
      .catch((err) => {
        console.warn(`WorkspaceIdbStore persist failed for ${key}:`, err);
        // Best-effort fallback to localStorage if IndexedDB fails at runtime (e.g., restricted private mode)
        fallbackLocalWrite();
      });
    pendingWrites.set(key, next);
  },

  async hydrateWithMigration(
    readLegacyValues: () => Partial<Record<WorkspaceStoreKey, unknown>>,
    onAfterMigrationReclaimLocalStorage: () => void
  ): Promise<{
    fromIdb: boolean;
    values: Partial<Record<WorkspaceStoreKey, unknown>>;
  }> {
    if (!hasIndexedDbSupport()) {
      return { fromIdb: false, values: {} };
    }

    try {
      const db = await openWorkspaceIdb();
      try {
        const metaRow = await new Promise<{ migrated?: boolean } | undefined>((resolve, reject) => {
          const tx = db.transaction(STORE_META, 'readonly');
          const req = tx.objectStore(STORE_META).get(META_MIGRATED_KEY);
          req.onsuccess = () =>
            resolve(req.result as { migrated?: boolean } | undefined);
          req.onerror = () => reject(req.error || new Error('Failed to read workspace meta'));
        });

        const existingMap = await new Promise<Partial<Record<WorkspaceStoreKey, unknown>>>(
          (resolve, reject) => {
            const tx = db.transaction(STORE_RECORDS, 'readonly');
            const store = tx.objectStore(STORE_RECORDS);
            const out: Partial<Record<WorkspaceStoreKey, unknown>> = {};
            const req = store.openCursor();
            req.onsuccess = () => {
              const cursor = req.result;
              if (cursor) {
                out[cursor.key as WorkspaceStoreKey] = cursor.value;
                cursor.continue();
              } else {
                resolve(out);
              }
            };
            req.onerror = () =>
              reject(req.error || new Error('Failed to read workspace IndexedDB records'));
          }
        );

        const resolved: Partial<Record<WorkspaceStoreKey, unknown>> = { ...existingMap };

        if (!metaRow?.migrated) {
          const legacyValues = readLegacyValues();
          await new Promise<void>((resolve, reject) => {
            const tx = db.transaction([STORE_RECORDS, STORE_META], 'readwrite');
            const recordStore = tx.objectStore(STORE_RECORDS);
            const metaStore = tx.objectStore(STORE_META);

            for (const [k, v] of Object.entries(legacyValues) as [
              WorkspaceStoreKey,
              unknown,
            ][]) {
              if (v === undefined) continue;
              if (dirtyBeforeHydration.has(k) && memoryCache.has(k)) {
                const newerVal = memoryCache.get(k);
                recordStore.put(newerVal, k);
                resolved[k] = newerVal;
              } else if (!(k in existingMap)) {
                recordStore.put(v, k);
                resolved[k] = v;
              }
            }

            metaStore.put(
              { migrated: true, migratedAt: Date.now() },
              META_MIGRATED_KEY
            );

            tx.oncomplete = () => resolve();
            tx.onerror = () =>
              reject(tx.error || new Error('Failed to migrate workspace to IndexedDB'));
          });

          onAfterMigrationReclaimLocalStorage();
        }

        // Populate memory cache while preserving any newer in-memory mutations made pre-hydration
        for (const [k, v] of Object.entries(resolved) as [WorkspaceStoreKey, unknown][]) {
          if (dirtyBeforeHydration.has(k) && memoryCache.has(k)) {
            resolved[k] = memoryCache.get(k);
          } else {
            memoryCache.set(k, v);
          }
        }
        for (const k of dirtyBeforeHydration) {
          if (memoryCache.has(k)) {
            resolved[k] = memoryCache.get(k);
          }
        }

        workspaceHydrated = true;
        return { fromIdb: true, values: resolved };
      } finally {
        db.close();
      }
    } catch (err) {
      console.warn('WorkspaceIdbStore hydration failed, staying on localStorage fallback:', err);
      return { fromIdb: false, values: {} };
    }
  },
};
