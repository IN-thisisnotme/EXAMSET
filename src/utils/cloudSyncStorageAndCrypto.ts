import type {
  CloudProviderType,
  TokenStoragePreference,
} from '../types/phase5';
import { downloadBytesSafely, downloadTextSafely } from './downloadHelper';

export const STORAGE_KEYS = {
  GOOGLE_CLIENT_ID: 'examset_sync_google_client_id_v1',
  ONEDRIVE_CLIENT_ID: 'examset_sync_onedrive_client_id_v1',
  PROVIDER_META_PREFIX: 'examset_sync_meta_v1_',
  TOKEN_PREFIX: 'examset_sync_token_v1_',
  LINKED_DISK_META: 'examset_linked_disk_file_meta_v1',
  OAUTH_PENDING: 'examset_oauth_pending_tx_v1',
  OAUTH_RELAY: 'examset_oauth_callback_relay_v1',
};

export const OAUTH_CHANNEL_NAME = 'examset_oauth_callback';
export const OPFS_SYNC_DIR = 'examset_sync';
export const OPFS_DEFAULT_JSON_NAME = 'ExamSet_Live_Sync.examset.json';
export const MAX_CLOUD_DOWNLOAD_BYTES = 80 * 1024 * 1024;
const IDB_NAME = 'examset_disk_sync_v1';
const IDB_STORE = 'file_handles';
const IDB_HANDLE_KEY = 'linked_sync_handle';
export const BACKUP_FOLDER_NAME = 'ExamSet Backups';
export const PENDING_OAUTH_TTL_MS = 15 * 60 * 1000;
export const refreshInFlight = new Map<CloudProviderType, Promise<string>>();

export interface StoredTokenBundle {
  accessToken: string;
  refreshToken: string;
  expiresAt: number;
}

export interface StoredProviderMeta {
  accountEmail: string;
  lastSyncedAt: number;
  lastError: string | null;
  tokenStoragePreference: TokenStoragePreference;
}

export interface PendingOAuthTx {
  provider: CloudProviderType;
  state: string;
  codeVerifier?: string;
  redirectUri: string;
  createdAt: number;
}

export interface BrowserFileHandle {
  name?: string;
  kind?: string;
  queryPermission?: (opts: { mode: 'read' | 'readwrite' }) => Promise<'granted' | 'denied' | 'prompt'>;
  requestPermission?: (opts: { mode: 'read' | 'readwrite' }) => Promise<'granted' | 'denied' | 'prompt'>;
  createWritable?: () => Promise<{ write: (data: string | Uint8Array | Blob) => Promise<void>; close: () => Promise<void> }>;
  getFile?: () => Promise<File>;
}

export function safeLocalGet(key: string): string {
  try {
    return typeof localStorage !== 'undefined' ? localStorage.getItem(key) || '' : '';
  } catch {
    return '';
  }
}

export function safeLocalSet(key: string, value: string): void {
  try {
    if (typeof localStorage !== 'undefined') localStorage.setItem(key, value);
  } catch {
    // ignore storage errors
  }
}

export function safeLocalRemove(key: string): void {
  try {
    if (typeof localStorage !== 'undefined') localStorage.removeItem(key);
  } catch {
    // ignore
  }
}

export function safeSessionGet(key: string): string {
  try {
    return typeof sessionStorage !== 'undefined' ? sessionStorage.getItem(key) || '' : '';
  } catch {
    return '';
  }
}

export function safeSessionSet(key: string, value: string): void {
  try {
    if (typeof sessionStorage !== 'undefined') sessionStorage.setItem(key, value);
  } catch {
    // ignore
  }
}

export function safeSessionRemove(key: string): void {
  try {
    if (typeof sessionStorage !== 'undefined') sessionStorage.removeItem(key);
  } catch {
    // ignore
  }
}

export function readMeta(provider: CloudProviderType): StoredProviderMeta {
  const raw = safeLocalGet(`${STORAGE_KEYS.PROVIDER_META_PREFIX}${provider}`);
  if (raw) {
    try {
      const parsed = JSON.parse(raw) as Partial<StoredProviderMeta>;
      return {
        accountEmail: parsed.accountEmail || '',
        lastSyncedAt: Number(parsed.lastSyncedAt || 0),
        lastError: parsed.lastError || null,
        tokenStoragePreference: parsed.tokenStoragePreference === 'LOCAL' ? 'LOCAL' : 'SESSION',
      };
    } catch {
      // fall through
    }
  }
  return {
    accountEmail: '',
    lastSyncedAt: 0,
    lastError: null,
    tokenStoragePreference: 'SESSION',
  };
}

export function writeMeta(provider: CloudProviderType, patch: Partial<StoredProviderMeta>): StoredProviderMeta {
  const next = { ...readMeta(provider), ...patch };
  safeLocalSet(`${STORAGE_KEYS.PROVIDER_META_PREFIX}${provider}`, JSON.stringify(next));
  return next;
}

export function readTokenBundle(provider: CloudProviderType): StoredTokenBundle | null {
  const key = `${STORAGE_KEYS.TOKEN_PREFIX}${provider}`;
  const raw = safeSessionGet(key) || safeLocalGet(key);
  if (!raw) return null;
  try {
    const parsed = JSON.parse(raw) as Partial<StoredTokenBundle>;
    if (!parsed.accessToken) return null;
    return {
      accessToken: parsed.accessToken,
      refreshToken: parsed.refreshToken || '',
      expiresAt: Number(parsed.expiresAt || 0),
    };
  } catch {
    return null;
  }
}

export function writeTokenBundle(
  provider: CloudProviderType,
  bundle: StoredTokenBundle,
  preference: TokenStoragePreference
): void {
  const key = `${STORAGE_KEYS.TOKEN_PREFIX}${provider}`;
  const payload = JSON.stringify(bundle);
  if (preference === 'LOCAL') {
    safeLocalSet(key, payload);
    safeSessionSet(key, payload);
  } else {
    safeSessionSet(key, payload);
    safeLocalRemove(key);
  }
}

export function clearTokenBundle(provider: CloudProviderType): void {
  const key = `${STORAGE_KEYS.TOKEN_PREFIX}${provider}`;
  safeSessionRemove(key);
  safeLocalRemove(key);
}

// --- Crypto & PKCE Utilities ---

function base64UrlEncode(bytes: Uint8Array): string {
  let binary = '';
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

export function generateRandomToken(byteLen = 24): string {
  if (typeof crypto !== 'undefined' && typeof crypto.getRandomValues === 'function') {
    const arr = new Uint8Array(byteLen);
    crypto.getRandomValues(arr);
    return base64UrlEncode(arr);
  }
  // [DEPRECATED 2026-11-24] Reason: Math.random() fallback is not cryptographically secure for OAuth state, PKCE verifiers, or multipart boundaries. Restore if: Non-WebCrypto legacy environment explicitly provides an injected CSPRNG shim.
  // return `${Math.random().toString(36).slice(2)}${Date.now().toString(36)}`;
  throw new Error('Secure Web Crypto random generator is required for OAuth.');
}

export async function computeS256Challenge(verifier: string): Promise<string> {
  if (typeof crypto !== 'undefined' && crypto.subtle) {
    const encoded = new TextEncoder().encode(verifier);
    const digest = await crypto.subtle.digest('SHA-256', encoded);
    return base64UrlEncode(new Uint8Array(digest));
  }
  throw new Error('Web Crypto SHA-256 is required for OneDrive PKCE authorization.');
}

// --- IndexedDB Handle Storage for Computer Disk / Synced Folder Sync ---

function openSyncDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    if (typeof indexedDB === 'undefined') {
      reject(new Error('IndexedDB is unavailable in this browser context.'));
      return;
    }
    const req = indexedDB.open(IDB_NAME, 1);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(IDB_STORE)) {
        db.createObjectStore(IDB_STORE);
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error || new Error('Failed to open IndexedDB handle store.'));
  });
}

export async function saveDiskFileHandle(handle: BrowserFileHandle): Promise<void> {
  const db = await openSyncDb();
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(IDB_STORE, 'readwrite');
    tx.objectStore(IDB_STORE).put(handle, IDB_HANDLE_KEY);
    tx.oncomplete = () => {
      db.close();
      resolve();
    };
    tx.onerror = () => {
      db.close();
      reject(tx.error || new Error('Failed to save file handle.'));
    };
  });
}

export async function loadDiskFileHandle(): Promise<BrowserFileHandle | null> {
  try {
    const db = await openSyncDb();
    return await new Promise<BrowserFileHandle | null>((resolve, reject) => {
      const tx = db.transaction(IDB_STORE, 'readonly');
      const req = tx.objectStore(IDB_STORE).get(IDB_HANDLE_KEY);
      req.onsuccess = () => {
        db.close();
        resolve((req.result as BrowserFileHandle | undefined) || null);
      };
      req.onerror = () => {
        db.close();
        reject(req.error);
      };
    });
  } catch {
    return null;
  }
}

export async function clearDiskFileHandle(): Promise<void> {
  try {
    const db = await openSyncDb();
    await new Promise<void>((resolve) => {
      const tx = db.transaction(IDB_STORE, 'readwrite');
      tx.objectStore(IDB_STORE).delete(IDB_HANDLE_KEY);
      tx.oncomplete = () => {
        db.close();
        resolve();
      };
      tx.onerror = () => {
        db.close();
        resolve();
      };
    });
  } catch {
    // ignore
  }
}

// [DEPRECATED 2026-11-28] Reason: Synchronous URL.revokeObjectURL cancelled downloads in Firefox & Safari; replaced with downloadTextSafely / downloadBytesSafely + OPFS helpers. Restore if: Synchronous revocation is ever needed.
// function triggerDownloadTextFile(filename: string, rawJson: string): void { ... }
export function triggerDownloadArchive(filename: string, payload: string | Uint8Array): void {
  if (typeof payload === 'string') {
    downloadTextSafely(payload, filename, 'application/json;charset=utf-8');
  } else {
    downloadBytesSafely(payload, filename, 'application/zip');
  }
}

async function getOpfsSyncDir(create: boolean): Promise<FileSystemDirectoryHandle | null> {
  try {
    if (typeof navigator === 'undefined' || !navigator.storage?.getDirectory) return null;
    const root = await navigator.storage.getDirectory();
    return await root.getDirectoryHandle(OPFS_SYNC_DIR, { create });
  } catch {
    return null;
  }
}

export async function writeOpfsSyncFile(fileName: string, payload: string | Uint8Array): Promise<boolean> {
  try {
    const dir = await getOpfsSyncDir(true);
    if (!dir) return false;
    const fh = await dir.getFileHandle(fileName, { create: true });
    const writable = await fh.createWritable();
    if (typeof payload === 'string') {
      await writable.write(payload);
    } else {
      const copy = new Uint8Array(payload.byteLength);
      copy.set(payload);
      await writable.write(copy.buffer);
    }
    await writable.close();
    return true;
  } catch {
    return false;
  }
}

export async function readOpfsSyncFile(
  preferredName?: string
): Promise<{ bytes: Uint8Array; fileName: string } | null> {
  try {
    const dir = await getOpfsSyncDir(false);
    if (!dir) return null;
    const candidates = Array.from(
      new Set([preferredName, 'ExamSet_Live_Sync.examset.zip', OPFS_DEFAULT_JSON_NAME].filter(Boolean))
    ) as string[];
    for (const name of candidates) {
      try {
        const fh = await dir.getFileHandle(name);
        const file = await fh.getFile();
        const buf = await file.arrayBuffer();
        return { bytes: new Uint8Array(buf), fileName: file.name || name };
      } catch {
        // try next
      }
    }
    return null;
  } catch {
    return null;
  }
}

export async function clearOpfsSyncFiles(): Promise<void> {
  try {
    if (typeof navigator === 'undefined' || !navigator.storage?.getDirectory) return;
    const root = await navigator.storage.getDirectory();
    await root.removeEntry(OPFS_SYNC_DIR, { recursive: true });
  } catch {
    // ignore
  }
}

export function pickDiskFileViaInput(accept: string): Promise<File | null> {
  return new Promise((resolve) => {
    if (typeof document === 'undefined') {
      resolve(null);
      return;
    }
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = accept;
    input.style.display = 'none';
    let settled = false;
    const finalize = (file: File | null) => {
      if (settled) return;
      settled = true;
      window.removeEventListener('focus', onWindowFocus);
      if (input.parentNode) input.parentNode.removeChild(input);
      resolve(file);
    };
    const onWindowFocus = () => {
      setTimeout(() => {
        if (!settled) {
          finalize(input.files?.[0] || null);
        }
      }, 650);
    };
    input.addEventListener('change', () => {
      finalize(input.files?.[0] || null);
    });
    input.addEventListener('cancel', () => {
      finalize(null);
    });
    document.body.appendChild(input);
    window.addEventListener('focus', onWindowFocus, { once: true });
    input.click();
  });
}

export function readLinkedDiskMeta(): {
  displayName: string;
  lastSyncedAt: number;
  lastError: string | null;
} {
  const raw = safeLocalGet(STORAGE_KEYS.LINKED_DISK_META);
  if (!raw) return { displayName: '', lastSyncedAt: 0, lastError: null };
  try {
    const parsed = JSON.parse(raw) as {
      displayName?: string;
      lastSyncedAt?: number;
      lastError?: string | null;
    };
    return {
      displayName: parsed.displayName || '',
      lastSyncedAt: Number(parsed.lastSyncedAt || 0),
      lastError: parsed.lastError || null,
    };
  } catch {
    return { displayName: '', lastSyncedAt: 0, lastError: null };
  }
}

export function writeLinkedDiskMeta(meta: {
  displayName: string;
  lastSyncedAt: number;
  lastError: string | null;
}): void {
  safeLocalSet(STORAGE_KEYS.LINKED_DISK_META, JSON.stringify(meta));
}
