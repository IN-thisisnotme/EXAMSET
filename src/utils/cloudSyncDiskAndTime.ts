import type {
  LinkedDiskFileStatus,
  TrustedTimeStatus,
} from '../types/phase5';
import { isZipBytes } from './zipArchiveHelper';
import {
  type BrowserFileHandle,
  clearDiskFileHandle,
  clearOpfsSyncFiles,
  loadDiskFileHandle,
  OPFS_DEFAULT_JSON_NAME,
  pickDiskFileViaInput,
  readLinkedDiskMeta,
  readOpfsSyncFile,
  safeLocalRemove,
  saveDiskFileHandle,
  STORAGE_KEYS,
  triggerDownloadArchive,
  writeLinkedDiskMeta,
  writeOpfsSyncFile,
} from './cloudSyncStorageAndCrypto';

export function isFileSystemAccessSupported(): boolean {
  if (typeof window === 'undefined') return false;
  const win = window as unknown as {
    showSaveFilePicker?: unknown;
    showOpenFilePicker?: unknown;
  };
  return typeof win.showSaveFilePicker === 'function' && typeof win.showOpenFilePicker === 'function';
}

export function isEmbeddedCrossOriginFrame(): boolean {
  if (typeof window === 'undefined') return false;
  try {
    return window.self !== window.top;
  } catch {
    return true;
  }
}

export async function getLinkedDiskStatus(): Promise<LinkedDiskFileStatus> {
  const meta = readLinkedDiskMeta();
  const fsaAvailable = isFileSystemAccessSupported();
  const handle = fsaAvailable ? await loadDiskFileHandle() : null;

  if (!handle) {
    const opfsMatch = meta.displayName ? await readOpfsSyncFile(meta.displayName) : null;
    if (meta.displayName && opfsMatch) {
      return {
        isLinked: true,
        displayName: opfsMatch.fileName || meta.displayName,
        syncMode: 'DOWNLOAD_FALLBACK',
        permissionState: 'granted',
        lastSyncedAt: meta.lastSyncedAt,
        lastError: meta.lastError,
      };
    }
    return {
      isLinked: false,
      displayName: '',
      syncMode: fsaAvailable ? 'CHROMIUM_FSA' : 'DOWNLOAD_FALLBACK',
      permissionState: fsaAvailable ? 'prompt' : 'unavailable',
      lastSyncedAt: meta.lastSyncedAt,
      lastError: meta.lastError,
    };
  }

  let perm: 'granted' | 'prompt' | 'unavailable' = 'prompt';
  try {
    if (handle.queryPermission) {
      const res = await handle.queryPermission({ mode: 'readwrite' });
      perm = res === 'granted' ? 'granted' : 'prompt';
    }
  } catch {
    perm = 'prompt';
  }

  return {
    isLinked: true,
    displayName: handle.name || meta.displayName || OPFS_DEFAULT_JSON_NAME,
    syncMode: 'CHROMIUM_FSA',
    permissionState: perm,
    lastSyncedAt: meta.lastSyncedAt,
    lastError: meta.lastError,
  };
}

export async function linkNewDiskSyncFile(
  rawJson: string,
  binaryZipBytes?: Uint8Array
): Promise<{ status: LinkedDiskFileStatus; message: string }> {
  const preferZip = Boolean(binaryZipBytes && binaryZipBytes.byteLength > 0);
  const defaultName = preferZip ? 'ExamSet_Live_Sync.examset.zip' : OPFS_DEFAULT_JSON_NAME;
  const payload: string | Uint8Array = preferZip ? binaryZipBytes! : rawJson;

  if (!isFileSystemAccessSupported()) {
    const opfsSaved = await writeOpfsSyncFile(defaultName, payload);
    triggerDownloadArchive(defaultName, payload);
    const now = Date.now();
    if (opfsSaved) {
      writeLinkedDiskMeta({ displayName: defaultName, lastSyncedAt: now, lastError: null });
    }
    const status = await getLinkedDiskStatus();
    return {
      status,
      message: opfsSaved
        ? `Saved browser-private checkpoint "${defaultName}" and downloaded a copy to your Downloads / synced cloud folder.`
        : `Downloaded "${defaultName}" safely to your Downloads folder.`,
    };
  }

  const win = window as unknown as {
    showSaveFilePicker: (opts: unknown) => Promise<BrowserFileHandle>;
  };

  try {
    const handle = await win.showSaveFilePicker({
      suggestedName: defaultName,
      types: preferZip
        ? [
            {
              description: 'ExamSet Cross-Platform Vault (.examset.zip)',
              accept: { 'application/zip': ['.examset.zip', '.zip'] },
            },
            {
              description: 'ExamSet Verified Vault JSON (.examset.json)',
              accept: { 'application/json': ['.examset.json', '.json'] },
            },
          ]
        : [
            {
              description: 'ExamSet Verified Vault Archive (.examset.json)',
              accept: { 'application/json': ['.examset.json', '.json'] },
            },
            {
              description: 'ExamSet Cross-Platform Vault (.examset.zip)',
              accept: { 'application/zip': ['.examset.zip', '.zip'] },
            },
          ],
    });

    const writable = await handle.createWritable?.();
    if (!writable) throw new Error('Unable to obtain writable stream for selected file.');
    const chosenName = (handle.name || defaultName).toLowerCase();
    if (chosenName.endsWith('.zip') && binaryZipBytes) {
      const copy = new Uint8Array(binaryZipBytes.byteLength);
      copy.set(binaryZipBytes);
      await writable.write(copy);
    } else {
      await writable.write(rawJson);
    }
    await writable.close();

    await saveDiskFileHandle(handle);
    const now = Date.now();
    const name = handle.name || defaultName;
    writeLinkedDiskMeta({ displayName: name, lastSyncedAt: now, lastError: null });
    return {
      status: await getLinkedDiskStatus(),
      message: `Linked & synced live disk file "${name}". You can select any local or synced Google Drive / OneDrive folder.`,
    };
  } catch (err) {
    const e = err as { name?: string; message?: string };
    if (e?.name === 'AbortError') {
      return {
        status: await getLinkedDiskStatus(),
        message: 'File link cancelled.',
      };
    }
    if (e?.name === 'SecurityError') {
      await writeOpfsSyncFile(defaultName, payload);
      triggerDownloadArchive(defaultName, payload);
      writeLinkedDiskMeta({ displayName: defaultName, lastSyncedAt: Date.now(), lastError: null });
      const msg =
        'This embedded preview frame restricts persistent disk handles. Saved browser checkpoint & downloaded vault archive cleanly instead.';
      return {
        status: await getLinkedDiskStatus(),
        message: msg,
      };
    }
    throw new Error(e?.message || 'Could not link computer disk file.');
  }
}

export async function linkExistingDiskSyncFile(): Promise<{
  status: LinkedDiskFileStatus;
  rawJson: string;
  rawBytes?: Uint8Array;
  fileName: string;
} | null> {
  if (!isFileSystemAccessSupported()) {
    const picked = await pickDiskFileViaInput('.json,.examset.json,.zip,.examset.zip');
    if (!picked) return null;
    const bytes = new Uint8Array(await picked.arrayBuffer());
    const fileName = picked.name || OPFS_DEFAULT_JSON_NAME;
    await writeOpfsSyncFile(fileName, bytes);
    writeLinkedDiskMeta({ displayName: fileName, lastSyncedAt: Date.now(), lastError: null });
    const rawJson = isZipBytes(bytes) ? '' : new TextDecoder('utf-8').decode(bytes);
    return {
      status: await getLinkedDiskStatus(),
      rawJson,
      rawBytes: bytes,
      fileName,
    };
  }

  const win = window as unknown as {
    showOpenFilePicker: (opts: unknown) => Promise<BrowserFileHandle[]>;
  };
  try {
    const [handle] = await win.showOpenFilePicker({
      multiple: false,
      types: [
        {
          description: 'ExamSet Verified Vault Archive (.examset.json / .examset.zip)',
          accept: {
            'application/json': ['.examset.json', '.json'],
            'application/zip': ['.examset.zip', '.zip'],
          },
        },
      ],
    });
    if (!handle) return null;
    const file = await handle.getFile?.();
    if (!file) throw new Error('Could not read selected file.');
    const bytes = new Uint8Array(await file.arrayBuffer());
    const rawJson = isZipBytes(bytes) ? '' : new TextDecoder('utf-8').decode(bytes);
    await saveDiskFileHandle(handle);
    const fileName = handle.name || file.name || OPFS_DEFAULT_JSON_NAME;
    writeLinkedDiskMeta({ displayName: fileName, lastSyncedAt: Date.now(), lastError: null });
    return {
      status: await getLinkedDiskStatus(),
      rawJson,
      rawBytes: bytes,
      fileName,
    };
  } catch (err) {
    const e = err as { name?: string; message?: string };
    if (e?.name === 'AbortError') return null;
    if (e?.name === 'SecurityError') {
      const picked = await pickDiskFileViaInput('.json,.examset.json,.zip,.examset.zip');
      if (!picked) return null;
      const bytes = new Uint8Array(await picked.arrayBuffer());
      const fileName = picked.name || OPFS_DEFAULT_JSON_NAME;
      await writeOpfsSyncFile(fileName, bytes);
      writeLinkedDiskMeta({ displayName: fileName, lastSyncedAt: Date.now(), lastError: null });
      const rawJson = isZipBytes(bytes) ? '' : new TextDecoder('utf-8').decode(bytes);
      return {
        status: await getLinkedDiskStatus(),
        rawJson,
        rawBytes: bytes,
        fileName,
      };
    }
    throw new Error(e?.message || 'Unable to open disk sync file.');
  }
}

export async function syncToLinkedDiskFile(
  rawJson: string,
  binaryZipBytes?: Uint8Array,
  silentOpfsOnly: boolean = false
): Promise<LinkedDiskFileStatus> {
  const handle = await loadDiskFileHandle();
  const meta = readLinkedDiskMeta();
  if (!handle) {
    if (meta.displayName) {
      const preferZip = meta.displayName.toLowerCase().endsWith('.zip') && binaryZipBytes;
      const targetName = preferZip ? meta.displayName : OPFS_DEFAULT_JSON_NAME;
      const payload: string | Uint8Array = preferZip ? binaryZipBytes! : rawJson;
      await writeOpfsSyncFile(targetName, payload);
      if (!silentOpfsOnly) {
        triggerDownloadArchive(targetName, payload);
      }
      writeLinkedDiskMeta({ displayName: targetName, lastSyncedAt: Date.now(), lastError: null });
      return await getLinkedDiskStatus();
    }
    throw new Error('No linked disk/cloud-folder file found. Click "Link Disk / Sync Folder" first.');
  }
  try {
    let granted = false;
    if (handle.queryPermission) {
      const q = await handle.queryPermission({ mode: 'readwrite' });
      granted = q === 'granted';
    }
    if (!granted && handle.requestPermission) {
      const r = await handle.requestPermission({ mode: 'readwrite' });
      granted = r === 'granted';
    }
    if (!granted) {
      throw new Error('Write permission not granted for linked file. Click "Sync Now" to approve browser prompt.');
    }
    const writable = await handle.createWritable?.();
    if (!writable) throw new Error('Writable handle stream unavailable.');
    const name = handle.name || meta.displayName || OPFS_DEFAULT_JSON_NAME;
    if (name.toLowerCase().endsWith('.zip') && binaryZipBytes) {
      const copy = new Uint8Array(binaryZipBytes.byteLength);
      copy.set(binaryZipBytes);
      await writable.write(copy);
    } else {
      await writable.write(rawJson);
    }
    await writable.close();

    const now = Date.now();
    writeLinkedDiskMeta({ displayName: name, lastSyncedAt: now, lastError: null });
    return await getLinkedDiskStatus();
  } catch (err) {
    const msg = err instanceof Error ? err.message : 'Disk file sync failed.';
    writeLinkedDiskMeta({ ...meta, lastError: msg });
    throw new Error(msg);
  }
}

export async function readFromLinkedDiskFile(): Promise<{
  rawJson: string;
  rawBytes?: Uint8Array;
  fileName: string;
  status: LinkedDiskFileStatus;
}> {
  const handle = await loadDiskFileHandle();
  const meta = readLinkedDiskMeta();
  if (!handle) {
    const opfsFile = await readOpfsSyncFile(meta.displayName);
    if (opfsFile) {
      const rawJson = isZipBytes(opfsFile.bytes) ? '' : new TextDecoder('utf-8').decode(opfsFile.bytes);
      return {
        rawJson,
        rawBytes: opfsFile.bytes,
        fileName: opfsFile.fileName,
        status: await getLinkedDiskStatus(),
      };
    }
    const picked = await linkExistingDiskSyncFile();
    if (!picked) {
      throw new Error('No linked disk file selected.');
    }
    return picked;
  }
  let granted = false;
  if (handle.queryPermission) {
    const q = await handle.queryPermission({ mode: 'read' });
    granted = q === 'granted';
  }
  if (!granted && handle.requestPermission) {
    const r = await handle.requestPermission({ mode: 'read' });
    granted = r === 'granted';
  }
  if (!granted) {
    throw new Error('Read permission required by browser to inspect linked disk file.');
  }
  const file = await handle.getFile?.();
  if (!file) throw new Error('Unable to read linked file.');
  const bytes = new Uint8Array(await file.arrayBuffer());
  const rawJson = isZipBytes(bytes) ? '' : new TextDecoder('utf-8').decode(bytes);
  const fileName = handle.name || file.name || 'Linked Disk Archive';
  return {
    rawJson,
    rawBytes: bytes,
    fileName,
    status: await getLinkedDiskStatus(),
  };
}

export async function unlinkDiskSyncFile(): Promise<LinkedDiskFileStatus> {
  await clearDiskFileHandle();
  await clearOpfsSyncFiles();
  safeLocalRemove(STORAGE_KEYS.LINKED_DISK_META);
  return await getLinkedDiskStatus();
}

export async function checkTrustedOnlineTime(): Promise<TrustedTimeStatus> {
  const checkedAt = Date.now();
  const isOnline = typeof navigator !== 'undefined' ? navigator.onLine !== false : true;
  if (!isOnline) {
    return {
      isSynced: false,
      isOnline: false,
      checkedAt,
      serverTimeMs: null,
      skewSeconds: 0,
      sourceLabel: 'Offline (local clock)',
    };
  }

  if (typeof fetch === 'undefined' || typeof window === 'undefined') {
    return {
      isSynced: false,
      isOnline: true,
      checkedAt,
      serverTimeMs: null,
      skewSeconds: 0,
      sourceLabel: 'Local device clock',
    };
  }

  try {
    const t0 = Date.now();
    const resp = await fetch(window.location.origin + '/', {
      method: 'HEAD',
      cache: 'no-store',
    });
    const t1 = Date.now();
    const dateHeader = resp.headers.get('date');
    if (dateHeader) {
      const serverMs = Date.parse(dateHeader);
      if (Number.isFinite(serverMs)) {
        const rttMidLocal = Math.round((t0 + t1) / 2);
        const skewSeconds = Math.round((serverMs - rttMidLocal) / 1000);
        return {
          isSynced: true,
          isOnline: true,
          checkedAt: t1,
          serverTimeMs: serverMs,
          skewSeconds,
          sourceLabel: 'Origin HTTPS Time Header',
        };
      }
    }
    return {
      isSynced: resp.ok,
      isOnline: true,
      checkedAt: t1,
      serverTimeMs: t1,
      skewSeconds: 0,
      sourceLabel: resp.ok ? 'Online (Origin reachable)' : 'Origin unverified',
    };
  } catch {
    return {
      isSynced: false,
      isOnline,
      checkedAt: Date.now(),
      serverTimeMs: null,
      skewSeconds: 0,
      sourceLabel: 'Time check unavailable',
    };
  }
}
