import type {
  CloudAccountStatus,
  CloudProviderType,
  RemoteCloudBackupFile,
  TokenStoragePreference,
} from '../types/phase5';
import {
  BACKUP_FOLDER_NAME,
  clearTokenBundle,
  computeS256Challenge,
  generateRandomToken,
  MAX_CLOUD_DOWNLOAD_BYTES,
  OAUTH_CHANNEL_NAME,
  PENDING_OAUTH_TTL_MS,
  type PendingOAuthTx,
  readMeta,
  readTokenBundle,
  refreshInFlight,
  safeLocalGet,
  safeLocalRemove,
  safeLocalSet,
  safeSessionGet,
  safeSessionRemove,
  safeSessionSet,
  STORAGE_KEYS,
  type StoredTokenBundle,
  writeMeta,
  writeTokenBundle,
} from './cloudSyncStorageAndCrypto';

export function getRedirectUri(): string {
  if (typeof window === 'undefined') return '';
  return `${window.location.origin}${window.location.pathname}`;
}

export function getClientId(provider: CloudProviderType): string {
  return safeLocalGet(
    provider === 'GOOGLE_DRIVE' ? STORAGE_KEYS.GOOGLE_CLIENT_ID : STORAGE_KEYS.ONEDRIVE_CLIENT_ID
  ).trim();
}

export function setClientId(provider: CloudProviderType, clientId: string): void {
  const clean = clientId.trim();
  const key =
    provider === 'GOOGLE_DRIVE' ? STORAGE_KEYS.GOOGLE_CLIENT_ID : STORAGE_KEYS.ONEDRIVE_CLIENT_ID;
  if (clean) safeLocalSet(key, clean);
  else safeLocalRemove(key);
  writeMeta(provider, { lastError: null });
}

export function setTokenStoragePreference(
  provider: CloudProviderType,
  pref: TokenStoragePreference
): CloudAccountStatus {
  const existing = readTokenBundle(provider);
  writeMeta(provider, { tokenStoragePreference: pref });
  if (existing) {
    writeTokenBundle(provider, existing, pref);
  }
  return getAccountStatus(provider);
}

export function getAccountStatus(provider: CloudProviderType): CloudAccountStatus {
  const clientId = getClientId(provider);
  const meta = readMeta(provider);
  const token = readTokenBundle(provider);
  const now = Date.now();
  const hasUsableToken = Boolean(
    token &&
      token.accessToken &&
      (token.expiresAt === 0 || token.expiresAt > now + 15000 || Boolean(token.refreshToken))
  );

  return {
    provider,
    displayName: provider === 'GOOGLE_DRIVE' ? 'Google Drive' : 'Microsoft OneDrive',
    hasClientIdConfigured: clientId.length > 0,
    clientId,
    isConnected: hasUsableToken,
    accountEmail: meta.accountEmail,
    expiresAt: token?.expiresAt || 0,
    lastSyncedAt: meta.lastSyncedAt,
    lastError: meta.lastError,
    tokenStoragePreference: meta.tokenStoragePreference,
  };
}

export function disconnectCloud(provider: CloudProviderType): CloudAccountStatus {
  refreshInFlight.delete(provider);
  clearTokenBundle(provider);
  writeMeta(provider, {
    accountEmail: '',
    lastError: null,
  });
  return getAccountStatus(provider);
}

export async function fetchGoogleUserEmail(accessToken: string): Promise<string> {
  try {
    const resp = await fetch('https://www.googleapis.com/oauth2/v3/userinfo', {
      headers: { Authorization: `Bearer ${accessToken}` },
    });
    if (!resp.ok) return '';
    const data = (await resp.json()) as { email?: string };
    return data.email || '';
  } catch {
    return '';
  }
}

export async function fetchOneDriveUserEmail(accessToken: string): Promise<string> {
  try {
    const resp = await fetch('https://graph.microsoft.com/v1.0/me', {
      headers: { Authorization: `Bearer ${accessToken}` },
    });
    if (!resp.ok) return '';
    const data = (await resp.json()) as { mail?: string; userPrincipalName?: string };
    return data.mail || data.userPrincipalName || '';
  } catch {
    return '';
  }
}

export async function completeOAuthFromCallbackUrl(tx: PendingOAuthTx, callbackHref: string): Promise<void> {
  const parsed = new URL(callbackHref);
  const hashParams = new URLSearchParams(parsed.hash.replace(/^#/, ''));
  const queryParams = new URLSearchParams(parsed.search);

  const err = hashParams.get('error') || queryParams.get('error');
  const errDesc = hashParams.get('error_description') || queryParams.get('error_description');
  if (err) {
    throw new Error(errDesc || `OAuth declined (${err}).`);
  }

  const returnedState = hashParams.get('state') || queryParams.get('state') || '';
  if (returnedState !== tx.state) {
    throw new Error('OAuth state verification failed. Please retry connection.');
  }

  const meta = readMeta(tx.provider);

  if (tx.provider === 'GOOGLE_DRIVE') {
    const accessToken = hashParams.get('access_token') || '';
    const expiresIn = Number(hashParams.get('expires_in') || 3600);
    if (!accessToken) throw new Error('Google Drive returned no access token.');

    const bundle: StoredTokenBundle = {
      accessToken,
      refreshToken: '',
      expiresAt: Date.now() + expiresIn * 1000,
    };
    writeTokenBundle('GOOGLE_DRIVE', bundle, meta.tokenStoragePreference);

    const email = await fetchGoogleUserEmail(accessToken);
    writeMeta('GOOGLE_DRIVE', { accountEmail: email, lastError: null });
  } else {
    const code = queryParams.get('code') || '';
    if (!code || !tx.codeVerifier) {
      throw new Error('OneDrive returned no PKCE authorization code.');
    }
    const clientId = getClientId('ONEDRIVE');
    const tokenBody = new URLSearchParams({
      client_id: clientId,
      grant_type: 'authorization_code',
      code,
      redirect_uri: tx.redirectUri,
      code_verifier: tx.codeVerifier,
    });

    const resp = await fetch('https://login.microsoftonline.com/common/oauth2/v2.0/token', {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: tokenBody.toString(),
    });
    const json = (await resp.json()) as {
      access_token?: string;
      refresh_token?: string;
      expires_in?: number;
      error_description?: string;
    };
    if (!resp.ok || !json.access_token) {
      throw new Error(json.error_description || 'OneDrive token exchange failed.');
    }

    const bundle: StoredTokenBundle = {
      accessToken: json.access_token,
      refreshToken: json.refresh_token || '',
      expiresAt: Date.now() + Number(json.expires_in || 3600) * 1000,
    };
    writeTokenBundle('ONEDRIVE', bundle, meta.tokenStoragePreference);

    const email = await fetchOneDriveUserEmail(json.access_token);
    writeMeta('ONEDRIVE', { accountEmail: email, lastError: null });
  }
}

export async function handleOAuthCallbackIfPresent(): Promise<{
  provider: CloudProviderType;
  ok: boolean;
  message: string;
} | null> {
  if (typeof window === 'undefined') return null;

  const hashParams = new URLSearchParams(window.location.hash.replace(/^#/, ''));
  const searchParams = new URLSearchParams(window.location.search);

  const hasAccessToken = hashParams.has('access_token');
  const hasAuthCode = searchParams.has('code');
  const oauthErr = hashParams.get('error') || searchParams.get('error');

  if (!hasAccessToken && !hasAuthCode && !oauthErr) {
    return null;
  }

  // Hand callback URL back to opener across same-origin popup, BroadcastChannel, and storage relay (Firefox COOP / ETP)
  const relayPayload = { type: 'EXAMSET_OAUTH_CALLBACK', href: window.location.href, at: Date.now() };
  let handedOffToOpener = false;
  try {
    if (typeof BroadcastChannel !== 'undefined') {
      const ch = new BroadcastChannel(OAUTH_CHANNEL_NAME);
      ch.postMessage(relayPayload);
      ch.close();
    }
  } catch {
    // ignore BroadcastChannel failures
  }
  if (window.opener && window.opener !== window) {
    try {
      window.opener.postMessage(relayPayload, window.location.origin);
      handedOffToOpener = true;
    } catch {
      // Fallback below
    }
  }
  if (handedOffToOpener) {
    window.close();
    return null;
  }
  // If window.name matches our popup name and opener was stripped by Firefox COOP/ETP, publish via localStorage relay and close
  if (window.name?.startsWith('examset_oauth_') && safeSessionGet(STORAGE_KEYS.OAUTH_PENDING) === '') {
    safeLocalSet(STORAGE_KEYS.OAUTH_RELAY, JSON.stringify(relayPayload));
    window.close();
    return null;
  }

  // Redirect fallback path in same window: consume pending transaction and clean URL
  const rawPending = safeSessionGet(STORAGE_KEYS.OAUTH_PENDING) || safeLocalGet(STORAGE_KEYS.OAUTH_PENDING);
  safeSessionRemove(STORAGE_KEYS.OAUTH_PENDING);
  safeLocalRemove(STORAGE_KEYS.OAUTH_PENDING);
  if (!rawPending) return null;

  let pending: PendingOAuthTx;
  try {
    pending = JSON.parse(rawPending) as PendingOAuthTx;
  } catch {
    return null;
  }

  const now = Date.now();
  if (
    !pending ||
    typeof pending.createdAt !== 'number' ||
    !Number.isFinite(pending.createdAt) ||
    now - pending.createdAt > PENDING_OAUTH_TTL_MS ||
    pending.createdAt - now > PENDING_OAUTH_TTL_MS
  ) {
    window.history.replaceState({}, document.title, window.location.pathname);
    const expiredMsg = 'Authorization session expired. Please reconnect and try again.';
    if (pending?.provider) {
      writeMeta(pending.provider, { lastError: expiredMsg });
    }
    return {
      provider: pending?.provider || 'GOOGLE_DRIVE',
      ok: false,
      message: expiredMsg,
    };
  }

  try {
    await completeOAuthFromCallbackUrl(pending, window.location.href);
    window.history.replaceState({}, document.title, window.location.pathname);
    return {
      provider: pending.provider,
      ok: true,
      message: `${pending.provider === 'GOOGLE_DRIVE' ? 'Google Drive' : 'OneDrive'} connected successfully.`,
    };
  } catch (err) {
    window.history.replaceState({}, document.title, window.location.pathname);
    const msg = err instanceof Error ? err.message : 'OAuth sign-in failed.';
    writeMeta(pending.provider, { lastError: msg });
    return {
      provider: pending.provider,
      ok: false,
      message: msg,
    };
  }
}

export async function startCloudOAuth(provider: CloudProviderType): Promise<CloudAccountStatus> {
  if (typeof window === 'undefined') {
    throw new Error('OAuth requires a browser window.');
  }
  if (window.location.protocol === 'file:') {
    throw new Error(
      'Cloud OAuth2 requires http:// or https:// hosting. When running directly from a file:// offline bundle, use "Export .examset.json / .examset.zip" or Quick Disk Sync.'
    );
  }
  const clientId = getClientId(provider);
  if (!clientId) {
    throw new Error(`Enter your ${provider === 'GOOGLE_DRIVE' ? 'Google Drive' : 'OneDrive'} Client ID first.`);
  }

  const state = generateRandomToken(20);
  const redirectUri = getRedirectUri();
  let codeVerifier: string | undefined;
  let authUrl = '';

  if (provider === 'GOOGLE_DRIVE') {
    const params = new URLSearchParams({
      client_id: clientId,
      redirect_uri: redirectUri,
      response_type: 'token',
      scope: 'https://www.googleapis.com/auth/drive.file https://www.googleapis.com/auth/userinfo.email',
      include_granted_scopes: 'true',
      prompt: 'consent',
      state,
    });
    authUrl = `https://accounts.google.com/o/oauth2/v2/auth?${params.toString()}`;
  } else {
    codeVerifier = generateRandomToken(32);
    const challenge = await computeS256Challenge(codeVerifier);
    const params = new URLSearchParams({
      client_id: clientId,
      redirect_uri: redirectUri,
      response_type: 'code',
      response_mode: 'query',
      scope: 'Files.ReadWrite.AppFolder offline_access User.Read',
      code_challenge: challenge,
      code_challenge_method: 'S256',
      state,
    });
    authUrl = `https://login.microsoftonline.com/common/oauth2/v2/authorize?${params.toString()}`;
  }

  const tx: PendingOAuthTx = {
    provider,
    state,
    codeVerifier,
    redirectUri,
    createdAt: Date.now(),
  };
  const serializedTx = JSON.stringify(tx);
  safeSessionSet(STORAGE_KEYS.OAUTH_PENDING, serializedTx);
  if (!safeSessionGet(STORAGE_KEYS.OAUTH_PENDING)) {
    safeLocalSet(STORAGE_KEYS.OAUTH_PENDING, serializedTx);
  } else {
    safeLocalRemove(STORAGE_KEYS.OAUTH_PENDING);
  }
  safeLocalRemove(STORAGE_KEYS.OAUTH_RELAY);

  const popup = window.open(
    authUrl,
    `examset_oauth_${provider}`,
    'width=520,height=680,menubar=no,toolbar=no,location=yes,resizable=yes,scrollbars=yes'
  );

  if (!popup) {
    // Popup blocked: navigate cleanly via same-tab redirect
    window.location.assign(authUrl);
    return getAccountStatus(provider);
  }

  const callbackHref = await new Promise<string>((resolve, reject) => {
    let finished = false;
    let bc: BroadcastChannel | null = null;
    const cleanup = () => {
      window.removeEventListener('message', onMsg);
      window.removeEventListener('storage', onStorage);
      try {
        bc?.close();
      } catch {
        // ignore
      }
      safeLocalRemove(STORAGE_KEYS.OAUTH_RELAY);
      clearInterval(closedPoll);
      clearTimeout(timeoutId);
    };

    const acceptPayload = (data: { type?: string; href?: string } | null) => {
      if (finished) return;
      if (data?.type === 'EXAMSET_OAUTH_CALLBACK' && typeof data.href === 'string') {
        finished = true;
        cleanup();
        resolve(data.href);
      }
    };

    const onMsg = (ev: MessageEvent) => {
      if (ev.origin !== window.location.origin) return;
      acceptPayload(ev.data as { type?: string; href?: string } | null);
    };

    const onStorage = (ev: StorageEvent) => {
      if (ev.key !== STORAGE_KEYS.OAUTH_RELAY || !ev.newValue) return;
      try {
        acceptPayload(JSON.parse(ev.newValue) as { type?: string; href?: string });
      } catch {
        // ignore
      }
    };

    try {
      if (typeof BroadcastChannel !== 'undefined') {
        bc = new BroadcastChannel(OAUTH_CHANNEL_NAME);
        bc.onmessage = (ev) => acceptPayload(ev.data as { type?: string; href?: string } | null);
      }
    } catch {
      bc = null;
    }

    const closedPoll = setInterval(() => {
      try {
        const relayRaw = safeLocalGet(STORAGE_KEYS.OAUTH_RELAY);
        if (relayRaw) {
          acceptPayload(JSON.parse(relayRaw) as { type?: string; href?: string });
          return;
        }
        if (popup.closed && !finished) {
          finished = true;
          cleanup();
          reject(new Error('Authorization window was closed before completion.'));
        }
      } catch {
        // ignore COOP errors while cross-origin
      }
    }, 450);

    const timeoutId = setTimeout(() => {
      if (!finished) {
        finished = true;
        cleanup();
        try {
          popup.close();
        } catch {
          // ignore
        }
        reject(new Error('OAuth authorization timed out after 3 minutes.'));
      }
    }, 180000);

    window.addEventListener('message', onMsg);
    window.addEventListener('storage', onStorage);
  });

  safeSessionRemove(STORAGE_KEYS.OAUTH_PENDING);
  safeLocalRemove(STORAGE_KEYS.OAUTH_PENDING);

  await completeOAuthFromCallbackUrl(tx, callbackHref);
  return getAccountStatus(provider);
}

export async function ensureValidAccessToken(provider: CloudProviderType): Promise<string> {
  const bundle = readTokenBundle(provider);
  if (!bundle) {
    throw new Error(`${provider === 'GOOGLE_DRIVE' ? 'Google Drive' : 'OneDrive'} is not connected.`);
  }
  const now = Date.now();
  if (bundle.expiresAt === 0 || now < bundle.expiresAt - 60000) {
    return bundle.accessToken;
  }

  // Attempt OneDrive refresh if refreshToken present, deduplicating concurrent callers
  if (provider === 'ONEDRIVE' && bundle.refreshToken) {
    const existing = refreshInFlight.get(provider);
    if (existing) {
      return existing;
    }

    const refreshPromise = (async (): Promise<string> => {
      try {
        const latestBundle = readTokenBundle('ONEDRIVE');
        if (latestBundle && (latestBundle.expiresAt === 0 || Date.now() < latestBundle.expiresAt - 60000)) {
          return latestBundle.accessToken;
        }
        const activeBundle = latestBundle || bundle;
        const clientId = getClientId('ONEDRIVE');
        const meta = readMeta('ONEDRIVE');
        const body = new URLSearchParams({
          client_id: clientId,
          grant_type: 'refresh_token',
          refresh_token: activeBundle.refreshToken,
          scope: 'Files.ReadWrite.AppFolder offline_access User.Read',
        });
        const resp = await fetch('https://login.microsoftonline.com/common/oauth2/v2.0/token', {
          method: 'POST',
          headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
          body: body.toString(),
        });
        const json = (await resp.json()) as {
          access_token?: string;
          refresh_token?: string;
          expires_in?: number;
          error_description?: string;
        };
        if (resp.ok && json.access_token) {
          const updated: StoredTokenBundle = {
            accessToken: json.access_token,
            refreshToken: json.refresh_token || activeBundle.refreshToken,
            expiresAt: Date.now() + Number(json.expires_in || 3600) * 1000,
          };
          writeTokenBundle('ONEDRIVE', updated, meta.tokenStoragePreference);
          return updated.accessToken;
        }

        clearTokenBundle(provider);
        const errMsg = 'Session expired. Click Reconnect to authorize access again.';
        writeMeta(provider, { lastError: errMsg });
        throw new Error(errMsg);
      } finally {
        refreshInFlight.delete(provider);
      }
    })();

    refreshInFlight.set(provider, refreshPromise);
    return refreshPromise;
  }

  clearTokenBundle(provider);
  const errMsg = 'Session expired. Click Reconnect to authorize access again.';
  writeMeta(provider, { lastError: errMsg });
  throw new Error(errMsg);
}

export async function ensureGoogleDriveFolder(token: string): Promise<string> {
  const q = encodeURIComponent(
    `name='${BACKUP_FOLDER_NAME}' and mimeType='application/vnd.google-apps.folder' and trashed=false`
  );
  const searchResp = await fetch(
    `https://www.googleapis.com/drive/v3/files?q=${q}&spaces=drive&fields=files(id,name)`,
    { headers: { Authorization: `Bearer ${token}` } }
  );
  if (searchResp.status === 401) {
    clearTokenBundle('GOOGLE_DRIVE');
    throw new Error('Session expired. Click Reconnect to authorize access again.');
  }
  const searchJson = (await searchResp.json()) as { files?: { id: string }[] };
  if (searchResp.ok && searchJson.files && searchJson.files.length > 0) {
    return searchJson.files[0].id;
  }

  const createResp = await fetch('https://www.googleapis.com/drive/v3/files?fields=id', {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      name: BACKUP_FOLDER_NAME,
      mimeType: 'application/vnd.google-apps.folder',
    }),
  });
  const created = (await createResp.json()) as { id?: string; error?: { message?: string } };
  if (!createResp.ok || !created.id) {
    throw new Error(created.error?.message || 'Unable to create ExamSet Backups folder in Google Drive.');
  }
  return created.id;
}

export async function uploadVaultToCloud(
  provider: CloudProviderType,
  fileName: string,
  payload: string | Uint8Array
): Promise<RemoteCloudBackupFile> {
  try {
    const token = await ensureValidAccessToken(provider);
    let remote: RemoteCloudBackupFile;
    const isBinaryZip = typeof payload !== 'string';
    const contentType = isBinaryZip ? 'application/zip' : 'application/json';
    const payloadSize = typeof payload === 'string' ? payload.length : payload.byteLength;

    if (provider === 'GOOGLE_DRIVE') {
      const folderId = await ensureGoogleDriveFolder(token);
      const boundary = `examset_${generateRandomToken(12)}`;
      const metadataJson = JSON.stringify({
        name: fileName,
        parents: [folderId],
        mimeType: contentType,
      });
      const bodyBlob = isBinaryZip
        ? new Blob([
            `--${boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${metadataJson}\r\n`,
            `--${boundary}\r\nContent-Type: application/zip\r\n\r\n`,
            (() => {
              const copy = new Uint8Array(payload.byteLength);
              copy.set(payload);
              return copy.buffer;
            })(),
            `\r\n--${boundary}--`,
          ])
        : `--${boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${metadataJson}\r\n--${boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${payload}\r\n--${boundary}--`;

      const resp = await fetch(
        'https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,size,modifiedTime',
        {
          method: 'POST',
          headers: {
            Authorization: `Bearer ${token}`,
            'Content-Type': `multipart/related; boundary=${boundary}`,
          },
          body: bodyBlob,
        }
      );
      const data = (await resp.json()) as {
        id?: string;
        name?: string;
        size?: string;
        modifiedTime?: string;
        error?: { message?: string };
      };
      if (resp.status === 401) {
        clearTokenBundle(provider);
        throw new Error('Session expired. Click Reconnect to authorize access again.');
      }
      if (!resp.ok || !data.id) {
        throw new Error(data.error?.message || `Google Drive upload failed (HTTP ${resp.status}).`);
      }
      remote = {
        provider: 'GOOGLE_DRIVE',
        remoteId: data.id,
        name: data.name || fileName,
        sizeBytes: Number(data.size || payloadSize),
        modifiedAt: data.modifiedTime ? Date.parse(data.modifiedTime) : Date.now(),
      };
    } else {
      const encodedFolder = encodeURIComponent(BACKUP_FOLDER_NAME);
      const encodedFile = encodeURIComponent(fileName);
      const url = `https://graph.microsoft.com/v1.0/me/drive/special/approot:/${encodedFolder}/${encodedFile}:/content`;
      let body: string | ArrayBuffer;
      if (isBinaryZip) {
        const copy = new Uint8Array(payload.byteLength);
        copy.set(payload);
        body = copy.buffer;
      } else {
        body = payload;
      }
      const resp = await fetch(url, {
        method: 'PUT',
        headers: {
          Authorization: `Bearer ${token}`,
          'Content-Type': contentType,
        },
        body,
      });
      const data = (await resp.json()) as {
        id?: string;
        name?: string;
        size?: number;
        lastModifiedDateTime?: string;
        error?: { message?: string };
      };
      if (resp.status === 401) {
        clearTokenBundle(provider);
        throw new Error('Session expired. Click Reconnect to authorize access again.');
      }
      if (!resp.ok || !data.id) {
        throw new Error(data.error?.message || `OneDrive upload failed (HTTP ${resp.status}).`);
      }
      remote = {
        provider: 'ONEDRIVE',
        remoteId: data.id,
        name: data.name || fileName,
        sizeBytes: Number(data.size || payloadSize),
        modifiedAt: data.lastModifiedDateTime ? Date.parse(data.lastModifiedDateTime) : Date.now(),
      };
    }

    writeMeta(provider, { lastSyncedAt: Date.now(), lastError: null });
    return remote;
  } catch (err) {
    const msg = err instanceof Error ? err.message : 'Cloud sync upload failed.';
    writeMeta(provider, { lastError: msg });
    throw new Error(msg);
  }
}

export async function listCloudBackups(provider: CloudProviderType): Promise<RemoteCloudBackupFile[]> {
  try {
    const token = await ensureValidAccessToken(provider);

    if (provider === 'GOOGLE_DRIVE') {
      const folderId = await ensureGoogleDriveFolder(token);
      const q = encodeURIComponent(
        `'${folderId}' in parents and mimeType!='application/vnd.google-apps.folder' and trashed=false`
      );
      const url = `https://www.googleapis.com/drive/v3/files?q=${q}&orderBy=modifiedTime desc&pageSize=15&fields=files(id,name,size,modifiedTime)`;
      const resp = await fetch(url, { headers: { Authorization: `Bearer ${token}` } });
      if (resp.status === 401) {
        clearTokenBundle(provider);
        throw new Error('Session expired. Click Reconnect to authorize access again.');
      }
      const json = (await resp.json()) as {
        files?: { id: string; name?: string; size?: string; modifiedTime?: string }[];
        error?: { message?: string };
      };
      if (!resp.ok) {
        throw new Error(json.error?.message || `Failed to list Google Drive backups (HTTP ${resp.status}).`);
      }
      writeMeta(provider, { lastError: null });
      return (json.files || []).map((f) => ({
        provider: 'GOOGLE_DRIVE',
        remoteId: f.id,
        name: f.name || 'Backup Archive',
        sizeBytes: Number(f.size || 0),
        modifiedAt: f.modifiedTime ? Date.parse(f.modifiedTime) : 0,
      }));
    } else {
      const encodedFolder = encodeURIComponent(BACKUP_FOLDER_NAME);
      const url = `https://graph.microsoft.com/v1.0/me/drive/special/approot:/${encodedFolder}:/children?$orderby=lastModifiedDateTime desc&$top=15`;
      const resp = await fetch(url, { headers: { Authorization: `Bearer ${token}` } });
      if (resp.status === 401) {
        clearTokenBundle(provider);
        throw new Error('Session expired. Click Reconnect to authorize access again.');
      }
      if (resp.status === 404) {
        return [];
      }
      const json = (await resp.json()) as {
        value?: { id: string; name?: string; size?: number; lastModifiedDateTime?: string; file?: unknown }[];
        error?: { message?: string };
      };
      if (!resp.ok) {
        throw new Error(json.error?.message || `Failed to list OneDrive backups (HTTP ${resp.status}).`);
      }
      writeMeta(provider, { lastError: null });
      return (json.value || [])
        .filter((item) => Boolean(item.file))
        .map((item) => ({
          provider: 'ONEDRIVE',
          remoteId: item.id,
          name: item.name || 'Backup Archive',
          sizeBytes: Number(item.size || 0),
          modifiedAt: item.lastModifiedDateTime ? Date.parse(item.lastModifiedDateTime) : 0,
        }));
    }
  } catch (err) {
    const msg = err instanceof Error ? err.message : 'Unable to fetch remote cloud backups.';
    writeMeta(provider, { lastError: msg });
    throw new Error(msg);
  }
}

export async function downloadCloudBackupBytes(remote: RemoteCloudBackupFile): Promise<Uint8Array> {
  if (remote.sizeBytes > MAX_CLOUD_DOWNLOAD_BYTES) {
    throw new Error(`Remote archive (${Math.round(remote.sizeBytes / (1024 * 1024))} MB) exceeds safe 80 MB download limit.`);
  }
  const token = await ensureValidAccessToken(remote.provider);
  const url =
    remote.provider === 'GOOGLE_DRIVE'
      ? `https://www.googleapis.com/drive/v3/files/${encodeURIComponent(remote.remoteId)}?alt=media`
      : `https://graph.microsoft.com/v1.0/me/drive/items/${encodeURIComponent(remote.remoteId)}/content`;

  const resp = await fetch(url, {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (resp.status === 401) {
    clearTokenBundle(remote.provider);
    const errMsg = 'Session expired. Click Reconnect to authorize access again.';
    writeMeta(remote.provider, { lastError: errMsg });
    throw new Error(errMsg);
  }
  if (!resp.ok) {
    throw new Error(`Failed to download remote archive (${resp.status}).`);
  }
  const contentLen = Number(resp.headers.get('content-length') || 0);
  if (contentLen > MAX_CLOUD_DOWNLOAD_BYTES) {
    throw new Error('Remote archive exceeds safe 80 MB download limit.');
  }
  const buf = await resp.arrayBuffer();
  if (buf.byteLength > MAX_CLOUD_DOWNLOAD_BYTES) {
    throw new Error('Downloaded remote archive exceeds safe 80 MB limit.');
  }
  return new Uint8Array(buf);
}

export async function downloadCloudBackupText(remote: RemoteCloudBackupFile): Promise<string> {
  const bytes = await downloadCloudBackupBytes(remote);
  return new TextDecoder('utf-8').decode(bytes);
}
