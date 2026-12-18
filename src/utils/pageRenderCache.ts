export type StudyDocRenderErrorCode =
  | 'CORRUPTED'
  | 'PASSWORD_PROTECTED'
  | 'BAD_PASSWORD'
  | 'UNSUPPORTED_ENCRYPTION'
  | 'MISSING_FILE'
  | 'WORKER_OR_CORS_ERROR'
  | 'ZERO_PAGES'
  | 'UNSUPPORTED'
  | 'CANCELLED'
  | 'RENDER_FAILED';

export type StudyDocDiagnosticKind =
  | 'PASSWORD_REQUIRED'
  | 'BAD_PASSWORD'
  | 'UNSUPPORTED_ENCRYPTION'
  | 'MALFORMED_PDF'
  | 'MISSING_FILE'
  | 'WORKER_OR_CORS_ERROR'
  | 'ZERO_PAGES'
  | 'UNSUPPORTED_FORMAT'
  | 'RENDERER_CRASH';

export interface StudyDocRenderDiagnostic {
  kind: StudyDocDiagnosticKind;
  badgeLabel: string;
  title: string;
  message: string;
  platformHint: string;
  pageNumber?: number;
  isUnlockable: boolean;
  isBadPassword: boolean;
  canRetry: boolean;
}

export class StudyDocRenderError extends Error {
  readonly code: StudyDocRenderErrorCode;

  constructor(code: StudyDocRenderErrorCode, message: string) {
    super(message);
    this.name = 'StudyDocRenderError';
    this.code = code;
  }
}

export interface RenderedSurfaceLike {
  width: number;
  height: number;
}

export function validateRenderedCanvasSurface(
  surface: RenderedSurfaceLike | null | undefined
): surface is RenderedSurfaceLike {
  return Boolean(
    surface &&
      Number.isFinite(surface.width) &&
      Number.isFinite(surface.height) &&
      surface.width > 0 &&
      surface.height > 0
  );
}

interface CacheNode<T extends RenderedSurfaceLike> {
  key: string;
  value: T;
  byteSize: number;
}

export const DEFAULT_RENDER_CACHE_BUDGET_BYTES = 64 * 1024 * 1024; // 64 MB

export function releaseHtmlCanvasElement(canvas: HTMLCanvasElement | null | undefined): void {
  if (!canvas) return;
  try {
    canvas.width = 0;
    canvas.height = 0;
  } catch {
    // Ignore release errors on detached/mocked canvases
  }
}

export function makePageRenderCacheKey(
  docId: string,
  pageNumber: number,
  bucketWidthPx: number
): string {
  return `${docId}:${pageNumber}:${Math.max(1, Math.round(bucketWidthPx))}`;
}

export class PageRenderLruCache<T extends RenderedSurfaceLike = RenderedSurfaceLike> {
  readonly maxBudgetBytes: number;
  private readonly onEvict?: (value: T, key: string) => void;
  private readonly entries = new Map<string, CacheNode<T>>();
  private readonly pinnedKeys = new Set<string>();
  private totalBytes = 0;

  constructor(
    maxBudgetBytes: number = DEFAULT_RENDER_CACHE_BUDGET_BYTES,
    onEvict?: (value: T, key: string) => void
  ) {
    this.maxBudgetBytes = Math.max(1024, Math.trunc(maxBudgetBytes));
    this.onEvict = onEvict;
  }

  get currentBytes(): number {
    return this.totalBytes;
  }

  get size(): number {
    return this.entries.size;
  }

  keys(): string[] {
    return Array.from(this.entries.keys());
  }

  pinWindow(keys: string[]): void {
    this.pinnedKeys.clear();
    for (const k of keys) this.pinnedKeys.add(k);
  }

  estimateSurfaceBytes(value: T): number {
    const w = Math.max(1, Math.trunc(value.width || 1));
    const h = Math.max(1, Math.trunc(value.height || 1));
    return w * h * 4;
  }

  get(key: string): T | undefined {
    const node = this.entries.get(key);
    if (!node) return undefined;
    this.entries.delete(key);
    this.entries.set(key, node);
    return node.value;
  }

  set(key: string, value: T, customByteSize?: number): boolean {
    const byteSize =
      typeof customByteSize === 'number' && Number.isFinite(customByteSize) && customByteSize > 0
        ? Math.trunc(customByteSize)
        : this.estimateSurfaceBytes(value);

    const existing = this.entries.get(key);
    if (existing) {
      this.entries.delete(key);
      this.totalBytes = Math.max(0, this.totalBytes - existing.byteSize);
      if (existing.value !== value) {
        this.onEvict?.(existing.value, key);
      }
    }

    if (byteSize > this.maxBudgetBytes) {
      return false;
    }

    while (this.totalBytes + byteSize > this.maxBudgetBytes && this.entries.size > 0) {
      let evictKey: string | undefined;
      for (const k of this.entries.keys()) {
        if (!this.pinnedKeys.has(k)) {
          evictKey = k;
          break;
        }
      }
      if (evictKey === undefined) {
        evictKey = this.entries.keys().next().value;
      }
      if (evictKey === undefined) break;
      const oldest = this.entries.get(evictKey);
      this.entries.delete(evictKey);
      if (oldest) {
        this.totalBytes = Math.max(0, this.totalBytes - oldest.byteSize);
        this.onEvict?.(oldest.value, evictKey);
      }
    }

    this.entries.set(key, { key, value, byteSize });
    this.totalBytes += byteSize;
    return true;
  }

  trimToBytes(targetBytes: number): number {
    const safeTarget = Math.max(0, Math.trunc(targetBytes));
    let evictedCount = 0;
    while (this.totalBytes > safeTarget && this.entries.size > 0) {
      let evictKey: string | undefined;
      for (const k of this.entries.keys()) {
        if (!this.pinnedKeys.has(k)) {
          evictKey = k;
          break;
        }
      }
      if (evictKey === undefined) evictKey = this.entries.keys().next().value;
      if (evictKey === undefined) break;
      const node = this.entries.get(evictKey);
      this.entries.delete(evictKey);
      if (node) {
        this.totalBytes = Math.max(0, this.totalBytes - node.byteSize);
        this.onEvict?.(node.value, evictKey);
        evictedCount++;
      }
    }
    return evictedCount;
  }

  invalidateDocument(docId: string): number {
    const prefix = `${docId}:`;
    let removed = 0;
    for (const [key, node] of Array.from(this.entries.entries())) {
      if (key.startsWith(prefix)) {
        this.entries.delete(key);
        this.pinnedKeys.delete(key);
        this.totalBytes = Math.max(0, this.totalBytes - node.byteSize);
        this.onEvict?.(node.value, key);
        removed++;
      }
    }
    return removed;
  }

  evictInactiveDocuments(activeDocIds: Set<string>, retainInactiveBytes = 0): number {
    const safeRetain = Math.max(0, Math.trunc(retainInactiveBytes));
    let inactiveBytes = 0;
    const inactiveEntries: Array<[string, CacheNode<T>]> = [];
    for (const [key, node] of this.entries.entries()) {
      const colonIdx = key.indexOf(':');
      const docId = colonIdx >= 0 ? key.slice(0, colonIdx) : key;
      if (!activeDocIds.has(docId)) {
        inactiveBytes += node.byteSize;
        inactiveEntries.push([key, node]);
      }
    }
    let evictedCount = 0;
    for (const [key, node] of inactiveEntries) {
      if (inactiveBytes <= safeRetain) break;
      this.entries.delete(key);
      this.pinnedKeys.delete(key);
      this.totalBytes = Math.max(0, this.totalBytes - node.byteSize);
      inactiveBytes = Math.max(0, inactiveBytes - node.byteSize);
      this.onEvict?.(node.value, key);
      evictedCount++;
    }
    return evictedCount;
  }

  clear(): void {
    for (const [key, node] of Array.from(this.entries.entries())) {
      this.entries.delete(key);
      this.onEvict?.(node.value, key);
    }
    this.pinnedKeys.clear();
    this.totalBytes = 0;
  }
}
