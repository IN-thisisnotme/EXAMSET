import { loadPdfWorkerConfig, type PdfWorkerConfig } from './pdfWorkerLoader';

type PdfJsModule = typeof import('pdfjs-dist');
type PdfDocumentProxy = import('pdfjs-dist').PDFDocumentProxy;
type PdfRenderTask = import('pdfjs-dist').RenderTask;
type PdfWorkerPort = NonNullable<
  NonNullable<ConstructorParameters<PdfJsModule['PDFWorker']>[0]>['port']
>;
import {
  type DocumentAnnotationRecord,
  type NormalizedRect,
  type StudyDocMimeType,
  type StudyDocSearchMatch,
} from '../types/studyDocs';
import {
  DEFAULT_RENDER_CACHE_BUDGET_BYTES,
  makePageRenderCacheKey,
  PageRenderLruCache,
  releaseHtmlCanvasElement,
  StudyDocRenderError,
  validateRenderedCanvasSurface,
  type StudyDocDiagnosticKind,
  type StudyDocRenderDiagnostic,
  type StudyDocRenderErrorCode,
} from './pageRenderCache';

export {
  DEFAULT_RENDER_CACHE_BUDGET_BYTES,
  makePageRenderCacheKey,
  PageRenderLruCache,
  releaseHtmlCanvasElement,
  StudyDocRenderError,
  validateRenderedCanvasSurface,
  type StudyDocDiagnosticKind,
  type StudyDocRenderDiagnostic,
  type StudyDocRenderErrorCode,
};

let pdfJsPromise: Promise<PdfJsModule> | null = null;
let workerInitialized = false;
let resolvedWorkerConfig: PdfWorkerConfig | null = null;

async function loadPdfJsWithWorker(): Promise<PdfJsModule> {
  if (!pdfJsPromise) {
    pdfJsPromise = (async () => {
      try {
        const pdfjsLib = await import('pdfjs-dist');
        if (!workerInitialized && typeof window !== 'undefined') {
          workerInitialized = true;
          try {
            resolvedWorkerConfig = await loadPdfWorkerConfig();
            if (!pdfjsLib.GlobalWorkerOptions.workerSrc && resolvedWorkerConfig.workerSrc) {
              pdfjsLib.GlobalWorkerOptions.workerSrc = resolvedWorkerConfig.workerSrc;
            }
          } catch {
            resolvedWorkerConfig = null;
          }
        }
        return pdfjsLib;
      } catch (err) {
        pdfJsPromise = null;
        throw err;
      }
    })();
  }
  return pdfJsPromise;
}

function createPerDocumentPdfWorker(pdfjsLib: PdfJsModule): {
  worker?: InstanceType<PdfJsModule['PDFWorker']>;
  cleanup: () => Promise<void>;
} {
  const createWorker = resolvedWorkerConfig?.createWorkerInstance;
  if (!createWorker) {
    return { cleanup: async () => undefined };
  }
  let rawWorker: Worker | null = null;
  let pdfWorker: InstanceType<PdfJsModule['PDFWorker']> | undefined;
  try {
    rawWorker = createWorker();
    if (rawWorker) {
      pdfWorker = new pdfjsLib.PDFWorker({
        port: rawWorker as unknown as PdfWorkerPort,
      });
    }
  } catch {
    try {
      rawWorker?.terminate();
    } catch {
      // Ignore cleanup error
    }
    rawWorker = null;
    pdfWorker = undefined;
  }
  return {
    worker: pdfWorker,
    cleanup: async () => {
      if (pdfWorker) {
        try {
          pdfWorker.destroy();
        } catch {
          // Ignore PDFWorker destroy error
        }
      }
      if (rawWorker) {
        try {
          rawWorker.terminate();
        } catch {
          // Ignore worker terminate error
        }
      }
    },
  };
}

export function createDocumentRenderCache(
  maxBudgetBytes: number = DEFAULT_RENDER_CACHE_BUDGET_BYTES
): PageRenderLruCache<HTMLCanvasElement> {
  return new PageRenderLruCache<HTMLCanvasElement>(maxBudgetBytes, (canvas) => {
    releaseHtmlCanvasElement(canvas);
  });
}

export function sanitizeWebErrorNoSecrets(
  raw: string | null | undefined,
  secretCandidates?: Array<string | undefined | null>
): string {
  let cleaned = (raw || '').replace(/[\r\n\t]+/g, ' ').trim();
  if (Array.isArray(secretCandidates)) {
    for (const secret of secretCandidates) {
      if (secret && secret.length > 0 && cleaned.includes(secret)) {
        cleaned = cleaned.split(secret).join('[redacted]');
      }
    }
  }
  cleaned = cleaned.replace(/(password\s*[:=]\s*)(\S+)/gi, '$1[redacted]');
  if (cleaned.length > 260) {
    cleaned = `${cleaned.slice(0, 257)}…`;
  }
  return cleaned;
}

export interface WebSessionPasswordVault {
  set: (docId: string, password: string) => void;
  get: (docId: string) => string | undefined;
  has: (docId: string) => boolean;
  clearDocument: (docId: string) => void;
  clearAll: () => void;
  size: () => number;
}

export function createWebSessionPasswordVault(): WebSessionPasswordVault {
  const map = new Map<string, string>();
  return {
    set(docId: string, password: string) {
      if (!docId || !password) return;
      map.set(docId, password);
    },
    get(docId: string) {
      return map.get(docId);
    },
    has(docId: string) {
      return map.has(docId);
    },
    clearDocument(docId: string) {
      map.delete(docId);
    },
    clearAll() {
      map.clear();
    },
    size() {
      return map.size;
    },
  };
}

export interface ClassifyWebPdfErrorOptions {
  passwordSupplied?: boolean;
  pageNumber?: number;
  secretCandidates?: Array<string | undefined | null>;
}

export function classifyPdfJsError(
  err: unknown,
  options?: ClassifyWebPdfErrorOptions
): StudyDocRenderError {
  if (err instanceof StudyDocRenderError) {
    const safeMsg = sanitizeWebErrorNoSecrets(err.message, options?.secretCandidates);
    if (safeMsg === err.message) return err;
    return new StudyDocRenderError(err.code, safeMsg);
  }
  const name = (err as { name?: string })?.name || '';
  const code = (err as { code?: number })?.code;
  const rawMsg = ((err as { message?: string })?.message || String(err || '')).trim();
  const msg = sanitizeWebErrorNoSecrets(rawMsg, options?.secretCandidates);
  const lower = `${name} ${msg}`.toLowerCase();

  if (
    name === 'RenderingCancelledException' ||
    name === 'AbortException' ||
    lower.includes('cancel') ||
    lower.includes('abort')
  ) {
    return new StudyDocRenderError('CANCELLED', 'Render task cancelled.');
  }

  if (
    lower.includes('unsupported security') ||
    lower.includes('unsupported encrypt') ||
    lower.includes('encryption algorithm') ||
    lower.includes('unknown security handler') ||
    (lower.includes('crypt') && lower.includes('unsupported'))
  ) {
    return new StudyDocRenderError(
      'UNSUPPORTED_ENCRYPTION',
      'This PDF uses an unsupported encryption algorithm or security handler that pdfjs-dist cannot decrypt.'
    );
  }

  if (name === 'PasswordException' || lower.includes('password') || code === 1 || code === 2) {
    const incorrect =
      code === 2 ||
      lower.includes('incorrect') ||
      lower.includes('wrong password') ||
      Boolean(options?.passwordSupplied);
    if (incorrect) {
      return new StudyDocRenderError(
        'BAD_PASSWORD',
        'Incorrect PDF password. Please verify the password and try again.'
      );
    }
    return new StudyDocRenderError(
      'PASSWORD_PROTECTED',
      'This PDF is password-protected or encrypted. Enter the password to unlock it in memory for this session.'
    );
  }

  if (
    name === 'UnexpectedResponseException' ||
    lower.includes('worker') ||
    lower.includes('cors') ||
    lower.includes('cross-origin') ||
    lower.includes('failed to fetch') ||
    lower.includes('networkerror') ||
    lower.includes('importscripts')
  ) {
    return new StudyDocRenderError(
      'WORKER_OR_CORS_ERROR',
      'PDF.js worker or resource loading failed due to a worker/CORS/network error. Retry rendering or reload the app.'
    );
  }

  if (
    lower.includes('missing file') ||
    lower.includes('not found in indexeddb') ||
    lower.includes('empty (0 bytes)') ||
    lower.includes('enoent')
  ) {
    return new StudyDocRenderError(
      'MISSING_FILE',
      'The underlying document binary could not be located in local offline storage.'
    );
  }

  if (
    name === 'InvalidPDFException' ||
    name === 'FormatError' ||
    lower.includes('invalid pdf') ||
    lower.includes('bad xref') ||
    lower.includes('malformed') ||
    lower.includes('unexpected end') ||
    lower.includes('unexpected token') ||
    lower.includes('unexpected eof') ||
    lower.includes('unexpected character') ||
    lower.includes('corrupt') ||
    lower.includes('truncated')
  ) {
    return new StudyDocRenderError(
      'CORRUPTED',
      'The selected PDF or image appears malformed or corrupted and cannot be parsed safely.'
    );
  }

  return new StudyDocRenderError(
    'RENDER_FAILED',
    msg || 'Failed to decode or render the document page.'
  );
}

const WEB_PDFJS_PLATFORM_HINT =
  'Web renderer uses pdfjs-dist worker & HTML5 canvas; worker/CORS issues or damaged page streams never discard your annotations.';

export function buildWebRenderDiagnostic(
  err: unknown,
  options?: ClassifyWebPdfErrorOptions
): StudyDocRenderDiagnostic {
  const classified = classifyPdfJsError(err, options);
  const pageNumber = options?.pageNumber;
  switch (classified.code) {
    case 'PASSWORD_PROTECTED':
      return {
        kind: 'PASSWORD_REQUIRED',
        badgeLabel: 'PASSWORD REQUIRED',
        title: 'Encrypted PDF Locked',
        message: classified.message,
        platformHint:
          'Unlock decrypts via pdfjs-dist in process memory for this active session only (no password persistence).',
        pageNumber,
        isUnlockable: true,
        isBadPassword: false,
        canRetry: true,
      };
    case 'BAD_PASSWORD':
      return {
        kind: 'BAD_PASSWORD',
        badgeLabel: 'INCORRECT PASSWORD',
        title: 'Password Rejected',
        message: classified.message,
        platformHint:
          'Previous password input was cleared automatically. Tap Unlock PDF to retry with the correct password.',
        pageNumber,
        isUnlockable: true,
        isBadPassword: true,
        canRetry: true,
      };
    case 'UNSUPPORTED_ENCRYPTION':
      return {
        kind: 'UNSUPPORTED_ENCRYPTION',
        badgeLabel: 'UNSUPPORTED ENCRYPTION',
        title: 'Unsupported PDF Security Handler',
        message: classified.message,
        platformHint: WEB_PDFJS_PLATFORM_HINT,
        pageNumber,
        isUnlockable: false,
        isBadPassword: false,
        canRetry: false,
      };
    case 'WORKER_OR_CORS_ERROR':
      return {
        kind: 'WORKER_OR_CORS_ERROR',
        badgeLabel: 'WORKER / CORS ERROR',
        title: 'PDF.js Worker or Resource Blocked',
        message: classified.message,
        platformHint: WEB_PDFJS_PLATFORM_HINT,
        pageNumber,
        isUnlockable: false,
        isBadPassword: false,
        canRetry: true,
      };
    case 'MISSING_FILE':
      return {
        kind: 'MISSING_FILE',
        badgeLabel: 'MISSING FILE',
        title: 'Document Binary Unavailable',
        message: classified.message,
        platformHint: WEB_PDFJS_PLATFORM_HINT,
        pageNumber,
        isUnlockable: false,
        isBadPassword: false,
        canRetry: true,
      };
    case 'CORRUPTED':
      return {
        kind: 'MALFORMED_PDF',
        badgeLabel: 'MALFORMED PDF',
        title: 'Malformed or Damaged Document',
        message: classified.message,
        platformHint: WEB_PDFJS_PLATFORM_HINT,
        pageNumber,
        isUnlockable: false,
        isBadPassword: false,
        canRetry: true,
      };
    case 'ZERO_PAGES':
      return {
        kind: 'ZERO_PAGES',
        badgeLabel: 'ZERO PAGES',
        title: 'No Readable Pages Found',
        message: classified.message,
        platformHint: WEB_PDFJS_PLATFORM_HINT,
        pageNumber,
        isUnlockable: false,
        isBadPassword: false,
        canRetry: false,
      };
    case 'UNSUPPORTED':
      return {
        kind: 'UNSUPPORTED_FORMAT',
        badgeLabel: 'UNSUPPORTED FORMAT',
        title: 'Unsupported Document Format',
        message: classified.message,
        platformHint: WEB_PDFJS_PLATFORM_HINT,
        pageNumber,
        isUnlockable: false,
        isBadPassword: false,
        canRetry: false,
      };
    case 'CANCELLED':
    case 'RENDER_FAILED':
    default:
      return {
        kind: 'RENDERER_CRASH',
        badgeLabel: 'RENDERER FAILURE',
        title: pageNumber !== undefined ? `Page ${pageNumber + 1} Render Failed` : 'Document Render Failed',
        message: classified.message,
        platformHint: WEB_PDFJS_PLATFORM_HINT,
        pageNumber,
        isUnlockable: false,
        isBadPassword: false,
        canRetry: true,
      };
  }
}

function buildSafePdfLoadParams(
  bytes: Uint8Array,
  password?: string,
  worker?: InstanceType<PdfJsModule['PDFWorker']>
) {
  const safeCopy = new Uint8Array(bytes.byteLength);
  safeCopy.set(bytes);
  const wasmUrl = resolvedWorkerConfig?.wasmUrl || undefined;
  const cMapUrl = resolvedWorkerConfig?.cMapUrl || undefined;
  const standardFontDataUrl = resolvedWorkerConfig?.standardFontDataUrl || undefined;
  return {
    data: safeCopy,
    password: password || undefined,
    worker: worker || undefined,
    wasmUrl,
    cMapUrl,
    cMapPacked: cMapUrl ? true : undefined,
    standardFontDataUrl,
    enableXfa: false,
    useWorkerFetch: false,
    useWasm: false,
    stopAtErrors: false,
    disableWorkerRendering: true,
    enableScripting: false,
    isEvalSupported: false,
  } as unknown as Parameters<PdfJsModule['getDocument']>[0];
}

export interface ProbedDocumentInfo {
  pageCount: number;
  widthPx: number;
  heightPx: number;
}

async function decodeImageDimensions(
  bytes: Uint8Array,
  mimeType: StudyDocMimeType
): Promise<{ width: number; height: number }> {
  const blob = new Blob([new Uint8Array(bytes)], { type: mimeType });
  if (typeof createImageBitmap === 'function') {
    const bmp = await createImageBitmap(blob);
    try {
      const dims = { width: bmp.width, height: bmp.height };
      if (dims.width <= 0 || dims.height <= 0) {
        throw new StudyDocRenderError('CORRUPTED', 'Decoded image has empty dimensions.');
      }
      return dims;
    } finally {
      bmp.close();
    }
  }
  const url = URL.createObjectURL(blob);
  try {
    return await new Promise<{ width: number; height: number }>((resolve, reject) => {
      const img = new Image();
      img.onload = () => {
        if (img.naturalWidth <= 0 || img.naturalHeight <= 0) {
          reject(new StudyDocRenderError('CORRUPTED', 'Decoded image has empty dimensions.'));
        } else {
          resolve({ width: img.naturalWidth, height: img.naturalHeight });
        }
      };
      img.onerror = () =>
        reject(new StudyDocRenderError('CORRUPTED', 'Image binary appears damaged or truncated.'));
      img.src = url;
    });
  } finally {
    URL.revokeObjectURL(url);
  }
}

export async function probeStudyDocument(
  bytes: Uint8Array,
  mimeType: StudyDocMimeType,
  password?: string
): Promise<ProbedDocumentInfo> {
  if (!bytes || bytes.byteLength === 0) {
    throw new StudyDocRenderError('MISSING_FILE', 'Document binary is missing or empty (0 bytes).');
  }
  if (mimeType === 'application/pdf') {
    const pdfjsLib = await loadPdfJsWithWorker();
    const workerHandle = createPerDocumentPdfWorker(pdfjsLib);
    const loadingTask = pdfjsLib.getDocument(
      buildSafePdfLoadParams(bytes, password, workerHandle.worker)
    );
    let pdfDoc: PdfDocumentProxy | null = null;
    try {
      pdfDoc = await loadingTask.promise;
      if (!pdfDoc || pdfDoc.numPages <= 0) {
        throw new StudyDocRenderError('ZERO_PAGES', 'PDF document contains zero pages.');
      }
      const firstPage = await pdfDoc.getPage(1);
      try {
        const vp = firstPage.getViewport({ scale: 1 });
        if (!Number.isFinite(vp.width) || !Number.isFinite(vp.height) || vp.width <= 0 || vp.height <= 0) {
          throw new StudyDocRenderError('CORRUPTED', 'First PDF page has invalid zero dimensions.');
        }
        return {
          pageCount: pdfDoc.numPages,
          widthPx: Math.max(1, Math.round(vp.width)),
          heightPx: Math.max(1, Math.round(vp.height)),
        };
      } finally {
        firstPage.cleanup();
      }
    } catch (err) {
      throw classifyPdfJsError(err, {
        passwordSupplied: Boolean(password),
        secretCandidates: [password],
      });
    } finally {
      await loadingTask.destroy().catch(() => undefined);
      await workerHandle.cleanup();
    }
  }

  if (mimeType === 'image/png' || mimeType === 'image/jpeg' || mimeType === 'image/webp') {
    try {
      const dims = await decodeImageDimensions(bytes, mimeType);
      return { pageCount: 1, widthPx: dims.width, heightPx: dims.height };
    } catch (err) {
      if (err instanceof StudyDocRenderError) throw err;
      throw new StudyDocRenderError(
        'CORRUPTED',
        'Image file could not be decoded. Please verify the file is intact.'
      );
    }
  }

  throw new StudyDocRenderError('UNSUPPORTED', `Unsupported document MIME type: ${mimeType}`);
}

export interface RenderedPageResult {
  canvas: HTMLCanvasElement;
  width: number;
  height: number;
  fromCache: boolean;
}

export interface PositionedPdfTextItem {
  str: string;
  normX: number;
  normY: number; // baseline Y in [0..1]
  normWidth: number;
  normHeight: number;
  normTop?: number;
  normBottom?: number;
  normRect?: NormalizedRect;
  hasEOL?: boolean;
}

export interface PageTextRunsResult {
  runs: PositionedPdfTextItem[];
  sourceType: 'NATIVE' | 'OCR' | 'NONE';
}

export function buildTextSnippet(sourceText: string, query: string, maxChars = 110): string {
  const collapsed = (sourceText || '').replace(/\s+/g, ' ').trim();
  if (!collapsed) return '';
  const q = (query || '').trim();
  if (!q) return collapsed.slice(0, maxChars);
  const idx = collapsed.toLowerCase().indexOf(q.toLowerCase());
  if (idx < 0) return collapsed.slice(0, maxChars);
  const start = Math.max(0, idx - 28);
  const end = Math.min(collapsed.length, idx + q.length + 64);
  const prefix = start > 0 ? '…' : '';
  const suffix = end < collapsed.length ? '…' : '';
  return `${prefix}${collapsed.slice(start, end)}${suffix}`;
}

export function assemblePdfTextLines(items: PositionedPdfTextItem[]): string {
  if (!items || items.length === 0) return '';
  const sorted = [...items].sort((a, b) => {
    if (Math.abs(a.normY - b.normY) <= 0.012) {
      return a.normX - b.normX;
    }
    return a.normY - b.normY;
  });
  const lines: string[] = [];
  let currentLine: string[] = [];
  let prevY = sorted[0].normY;

  for (const item of sorted) {
    const clean = item.str;
    if (Math.abs(item.normY - prevY) > 0.012 && currentLine.length > 0) {
      lines.push(currentLine.join(' ').replace(/\s+/g, ' ').trim());
      currentLine = [];
    }
    if (clean.trim().length > 0) {
      currentLine.push(clean.trim());
    }
    prevY = item.normY;
    if (item.hasEOL && currentLine.length > 0) {
      lines.push(currentLine.join(' ').replace(/\s+/g, ' ').trim());
      currentLine = [];
    }
  }
  if (currentLine.length > 0) {
    lines.push(currentLine.join(' ').replace(/\s+/g, ' ').trim());
  }
  return lines.filter(Boolean).join('\n').trim();
}

export function selectPositionedTextInRect(
  items: PositionedPdfTextItem[],
  rect: NormalizedRect,
  pad = 0.012
): string {
  const left = rect.x - pad;
  const right = rect.x + rect.width + pad;
  const top = rect.y - pad;
  const bottom = rect.y + rect.height + pad;
  const selected = items.filter((item) => {
    if (!item.str || !item.str.trim()) return false;
    const ix1 = item.normX;
    const ix2 = item.normX + Math.max(0.005, item.normWidth);
    const iyBottom = item.normY;
    const iyTop = item.normY - Math.max(0.008, item.normHeight);
    const overlapsX = ix2 >= left && ix1 <= right;
    const overlapsY = iyBottom >= top && iyTop <= bottom;
    return overlapsX && overlapsY;
  });
  return assemblePdfTextLines(selected);
}

export interface OpenStudyPdfHandle {
  pageCount: number;
  getPageDimensions: (pageNumber: number) => Promise<{ width: number; height: number }>;
  getOutline: () => Promise<import('../types/studyDocs').DocumentOutlineNode[]>;
  getPageLinks: (pageNumber: number) => Promise<import('../types/studyDocs').PdfLinkHitbox[]>;
  renderPage: (
    pageNumber: number,
    targetWidthPx: number,
    signal?: AbortSignal
  ) => Promise<HTMLCanvasElement>;
  extractPageText: (pageNumber: number, signal?: AbortSignal) => Promise<string>;
  extractPageTextRuns: (
    pageNumber: number,
    signal?: AbortSignal
  ) => Promise<PositionedPdfTextItem[]>;
  extractRegionText: (
    pageNumber: number,
    rect: NormalizedRect,
    signal?: AbortSignal
  ) => Promise<string>;
  dispose: () => Promise<void>;
}

async function resolvePdfDestinationToPageIndex(
  pdfDoc: PdfDocumentProxy,
  dest: unknown
): Promise<number | null> {
  try {
    let resolvedDest: unknown = dest;
    if (typeof resolvedDest === 'string') {
      resolvedDest = await pdfDoc.getDestination(resolvedDest);
    }
    if (Array.isArray(resolvedDest) && resolvedDest.length > 0) {
      const ref = resolvedDest[0];
      if (typeof ref === 'number' && Number.isInteger(ref)) {
        return Math.max(0, Math.min(pdfDoc.numPages - 1, ref));
      }
      if (ref && typeof ref === 'object') {
        const idx = await pdfDoc.getPageIndex(ref as Parameters<PdfDocumentProxy['getPageIndex']>[0]);
        return Math.max(0, Math.min(pdfDoc.numPages - 1, idx));
      }
    }
  } catch {
    // ignore unresolvable destination
  }
  return null;
}

export async function openPdfDocumentHandle(
  bytes: Uint8Array,
  password?: string
): Promise<OpenStudyPdfHandle> {
  if (!bytes || bytes.byteLength === 0) {
    throw new StudyDocRenderError('MISSING_FILE', 'Document binary is missing or empty.');
  }
  const pdfjsLib = await loadPdfJsWithWorker();
  const workerHandle = createPerDocumentPdfWorker(pdfjsLib);
  const loadingTask = pdfjsLib.getDocument(
    buildSafePdfLoadParams(bytes, password, workerHandle.worker)
  );
  let pdfDoc: PdfDocumentProxy;
  try {
    pdfDoc = await loadingTask.promise;
  } catch (err) {
    await loadingTask.destroy().catch(() => undefined);
    await workerHandle.cleanup();
    throw classifyPdfJsError(err, {
      passwordSupplied: Boolean(password),
      secretCandidates: [password],
    });
  }
  if (!pdfDoc || pdfDoc.numPages <= 0) {
    await loadingTask.destroy().catch(() => undefined);
    await workerHandle.cleanup();
    throw new StudyDocRenderError('ZERO_PAGES', 'PDF contains zero readable pages.');
  }

  let disposed = false;

  return {
    pageCount: pdfDoc.numPages,
    getPageDimensions: async (pageNumber: number): Promise<{ width: number; height: number }> => {
      if (disposed) return { width: 595, height: 842 };
      const idx = Math.max(0, Math.min(pdfDoc.numPages - 1, pageNumber));
      const page = await pdfDoc.getPage(idx + 1);
      try {
        const vp = page.getViewport({ scale: 1 });
        return {
          width: Math.max(1, Math.round(vp.width)),
          height: Math.max(1, Math.round(vp.height)),
        };
      } finally {
        page.cleanup();
      }
    },
    getOutline: async () => {
      if (disposed) return [];
      try {
        const rawOutline = await pdfDoc.getOutline();
        if (!Array.isArray(rawOutline) || rawOutline.length === 0) return [];
        let nodeCounter = 0;
        const convertNodes = async (
          items: Array<{ title?: string; dest?: unknown; items?: unknown[] }>,
          level: number
        ): Promise<import('../types/studyDocs').DocumentOutlineNode[]> => {
          const out: import('../types/studyDocs').DocumentOutlineNode[] = [];
          for (const item of items) {
            const pageNumber = (await resolvePdfDestinationToPageIndex(pdfDoc, item.dest)) ?? 0;
            const id = `pdf_toc_${++nodeCounter}`;
            const children = Array.isArray(item.items) && item.items.length > 0 && level < 5
              ? await convertNodes(
                  item.items as Array<{ title?: string; dest?: unknown; items?: unknown[] }>,
                  level + 1
                )
              : [];
            out.push({
              id,
              title: (item.title || '').trim() || `Section ${nodeCounter}`,
              pageNumber,
              level,
              isCustom: false,
              children,
            });
          }
          return out;
        };
        return await convertNodes(rawOutline, 0);
      } catch {
        return [];
      }
    },
    getPageLinks: async (pageNumber: number) => {
      if (disposed) return [];
      const zeroIdx = Math.max(0, Math.min(pdfDoc.numPages - 1, pageNumber));
      const page = await pdfDoc.getPage(zeroIdx + 1);
      try {
        const viewport = page.getViewport({ scale: 1 });
        const annots = await page.getAnnotations({ intent: 'display' });
        const links: import('../types/studyDocs').PdfLinkHitbox[] = [];
        for (const annot of annots) {
          if (annot?.subtype !== 'Link' || !Array.isArray(annot.rect) || annot.rect.length < 4) continue;
          const [vx1, vy1] = viewport.convertToViewportPoint(annot.rect[0], annot.rect[1]);
          const [vx2, vy2] = viewport.convertToViewportPoint(annot.rect[2], annot.rect[3]);
          const x1 = Math.max(0, Math.min(1, Math.min(vx1, vx2) / Math.max(1, viewport.width)));
          const x2 = Math.max(0, Math.min(1, Math.max(vx1, vx2) / Math.max(1, viewport.width)));
          const y1 = Math.max(0, Math.min(1, Math.min(vy1, vy2) / Math.max(1, viewport.height)));
          const y2 = Math.max(0, Math.min(1, Math.max(vy1, vy2) / Math.max(1, viewport.height)));
          const w = Math.max(0.01, x2 - x1);
          const h = Math.max(0.01, y2 - y1);
          const rect: NormalizedRect = { x: x1, y: y1, width: Math.min(1 - x1, w), height: Math.min(1 - y1, h) };
          if (typeof annot.url === 'string' && annot.url.trim()) {
            links.push({ rect, kind: 'URI', uri: annot.url.trim(), label: annot.url.trim() });
          } else if (annot.dest) {
            const targetPage = await resolvePdfDestinationToPageIndex(pdfDoc, annot.dest);
            if (targetPage !== null) {
              links.push({
                rect,
                kind: 'GOTO',
                pageNumber: targetPage,
                label: `Page ${targetPage + 1}`,
              });
            }
          }
        }
        return links;
      } catch {
        return [];
      } finally {
        page.cleanup();
      }
    },
    renderPage: async (
      pageNumber: number,
      targetWidthPx: number,
      signal?: AbortSignal
    ): Promise<HTMLCanvasElement> => {
      if (disposed || signal?.aborted) {
        throw new StudyDocRenderError('CANCELLED', 'Render cancelled.');
      }
      const zeroIdxClamped = Math.max(0, Math.min(pdfDoc.numPages - 1, pageNumber));
      const page = await pdfDoc.getPage(zeroIdxClamped + 1);
      let renderTask: PdfRenderTask | null = null;
      const abortListener = () => {
        try {
          renderTask?.cancel();
        } catch {
          // Ignore cancel error
        }
      };
      signal?.addEventListener('abort', abortListener, { once: true });

      try {
        const baseViewport = page.getViewport({ scale: 1 });
        if (
          !Number.isFinite(baseViewport.width) ||
          !Number.isFinite(baseViewport.height) ||
          baseViewport.width <= 0 ||
          baseViewport.height <= 0
        ) {
          throw new StudyDocRenderError('CORRUPTED', `Page ${zeroIdxClamped + 1} reports invalid zero dimensions.`);
        }
        const clampedTargetW = Math.max(180, Math.min(2600, Math.round(targetWidthPx)));
        const scale = Math.max(0.2, Math.min(4.0, clampedTargetW / Math.max(1, baseViewport.width)));
        const viewport = page.getViewport({ scale });

        const canvas = document.createElement('canvas');
        canvas.width = Math.max(0, Math.round(viewport.width));
        canvas.height = Math.max(0, Math.round(viewport.height));
        if (!validateRenderedCanvasSurface(canvas)) {
          releaseHtmlCanvasElement(canvas);
          throw new StudyDocRenderError('RENDER_FAILED', `Allocated surface for page ${zeroIdxClamped + 1} has zero dimensions.`);
        }
        const ctx = canvas.getContext('2d', { alpha: false });
        if (!ctx) {
          releaseHtmlCanvasElement(canvas);
          throw new StudyDocRenderError('RENDER_FAILED', 'Canvas 2D context is unavailable.');
        }
        ctx.fillStyle = '#FFFFFF';
        ctx.fillRect(0, 0, canvas.width, canvas.height);

        if (signal?.aborted || disposed) {
          releaseHtmlCanvasElement(canvas);
          throw new StudyDocRenderError('CANCELLED', 'Render cancelled.');
        }

        renderTask = page.render({
          canvasContext: ctx,
          canvas,
          viewport,
        });
        await renderTask.promise;

        if (signal?.aborted || disposed) {
          releaseHtmlCanvasElement(canvas);
          throw new StudyDocRenderError('CANCELLED', 'Render cancelled.');
        }

        if (!validateRenderedCanvasSurface(canvas)) {
          releaseHtmlCanvasElement(canvas);
          throw new StudyDocRenderError('RENDER_FAILED', `Rendered canvas for page ${zeroIdxClamped + 1} is empty.`);
        }

        return canvas;
      } catch (err) {
        throw classifyPdfJsError(err, { pageNumber: zeroIdxClamped, secretCandidates: [password] });
      } finally {
        signal?.removeEventListener('abort', abortListener);
        page.cleanup();
      }
    },
    extractPageText: async (pageNumber: number, signal?: AbortSignal): Promise<string> => {
      if (disposed || signal?.aborted) {
        throw new StudyDocRenderError('CANCELLED', 'Text extraction cancelled.');
      }
      const zeroIdxClamped = Math.max(0, Math.min(pdfDoc.numPages - 1, pageNumber));
      const page = await pdfDoc.getPage(zeroIdxClamped + 1);
      try {
        if (signal?.aborted || disposed) {
          throw new StudyDocRenderError('CANCELLED', 'Text extraction cancelled.');
        }
        const viewport = page.getViewport({ scale: 1 });
        const content = await page.getTextContent();
        const positioned = toPositionedTextItems(content.items, viewport);
        return assemblePdfTextLines(positioned);
      } catch (err) {
        throw classifyPdfJsError(err);
      } finally {
        page.cleanup();
      }
    },
    extractPageTextRuns: async (
      pageNumber: number,
      signal?: AbortSignal
    ): Promise<PositionedPdfTextItem[]> => {
      if (disposed || signal?.aborted) {
        throw new StudyDocRenderError('CANCELLED', 'Text extraction cancelled.');
      }
      const zeroIdxClamped = Math.max(0, Math.min(pdfDoc.numPages - 1, pageNumber));
      const page = await pdfDoc.getPage(zeroIdxClamped + 1);
      try {
        if (signal?.aborted || disposed) {
          throw new StudyDocRenderError('CANCELLED', 'Text extraction cancelled.');
        }
        const viewport = page.getViewport({ scale: 1 });
        const content = await page.getTextContent();
        return toPositionedTextItems(content.items, viewport);
      } catch (err) {
        throw classifyPdfJsError(err);
      } finally {
        page.cleanup();
      }
    },
    extractRegionText: async (
      pageNumber: number,
      rect: NormalizedRect,
      signal?: AbortSignal
    ): Promise<string> => {
      if (disposed || signal?.aborted) {
        throw new StudyDocRenderError('CANCELLED', 'Region extraction cancelled.');
      }
      const zeroIdxClamped = Math.max(0, Math.min(pdfDoc.numPages - 1, pageNumber));
      const page = await pdfDoc.getPage(zeroIdxClamped + 1);
      try {
        if (signal?.aborted || disposed) {
          throw new StudyDocRenderError('CANCELLED', 'Region extraction cancelled.');
        }
        const viewport = page.getViewport({ scale: 1 });
        const content = await page.getTextContent();
        const positioned = toPositionedTextItems(content.items, viewport);
        return selectPositionedTextInRect(positioned, rect);
      } catch (err) {
        throw classifyPdfJsError(err);
      } finally {
        page.cleanup();
      }
    },
    dispose: async () => {
      disposed = true;
      await loadingTask.destroy().catch(() => undefined);
      await workerHandle.cleanup();
    },
  };
}

function toPositionedTextItems(
  rawItems: Array<unknown>,
  viewport: { width: number; height: number; convertToViewportPoint: (x: number, y: number) => [number, number] | number[] }
): PositionedPdfTextItem[] {
  const vw = Math.max(1, viewport.width);
  const vh = Math.max(1, viewport.height);
  const out: PositionedPdfTextItem[] = [];
  for (const raw of rawItems) {
    const item = raw as {
      str?: string;
      transform?: number[];
      width?: number;
      height?: number;
      hasEOL?: boolean;
    };
    if (!item || typeof item.str !== 'string') continue;
    const t = Array.isArray(item.transform) && item.transform.length >= 6 ? item.transform : [1, 0, 0, 1, 0, 0];
    const vpPt = viewport.convertToViewportPoint(t[4], t[5]);
    const normX = Math.max(0, Math.min(0.995, Number(vpPt[0] || 0) / vw));
    const normY = Math.max(0, Math.min(1, Number(vpPt[1] || 0) / vh));
    const rawH = Math.abs(Number(item.height || Math.hypot(t[2], t[3]) || 12));
    const rawW = Math.abs(Number(item.width || 0));
    const normWidth = Math.min(1 - normX, Math.max(0.004, rawW / vw));
    const normHeight = Math.max(0.008, Math.min(0.25, rawH / vh));
    const normTop = Math.max(0, Math.min(0.992, normY - normHeight * 0.85));
    const boxHeight = Math.max(0.008, Math.min(1 - normTop, normHeight * 1.12));
    const normBottom = Math.min(1, normTop + boxHeight);
    out.push({
      str: item.str,
      normX,
      normY,
      normWidth,
      normHeight,
      normTop,
      normBottom,
      normRect: {
        x: normX,
        y: normTop,
        width: normWidth,
        height: boxHeight,
      },
      hasEOL: Boolean(item.hasEOL),
    });
  }
  return out;
}

export async function detectCanvasTextRuns(
  canvas: HTMLCanvasElement
): Promise<PositionedPdfTextItem[]> {
  const Ctor = (
    globalThis as {
      TextDetector?: new () => {
        detect: (img: HTMLCanvasElement) => Promise<
          Array<{
            rawValue?: string;
            boundingBox?: { x: number; y: number; width: number; height: number };
          }>
        >;
      };
    }
  ).TextDetector;
  if (!Ctor || !canvas || canvas.width <= 0 || canvas.height <= 0) {
    return [];
  }
  try {
    const detector = new Ctor();
    const blocks = await detector.detect(canvas);
    const cw = Math.max(1, canvas.width);
    const ch = Math.max(1, canvas.height);
    const runs: PositionedPdfTextItem[] = [];
    for (const block of blocks) {
      const text = (block.rawValue || '').trim();
      const box = block.boundingBox;
      if (!text || !box) continue;
      const normX = Math.max(0, Math.min(0.995, box.x / cw));
      const normTop = Math.max(0, Math.min(0.992, box.y / ch));
      const normWidth = Math.max(0.004, Math.min(1 - normX, box.width / cw));
      const normHeight = Math.max(0.008, Math.min(1 - normTop, box.height / ch));
      const normBottom = Math.min(1, normTop + normHeight);
      runs.push({
        str: text,
        normX,
        normY: Math.min(1, normTop + normHeight * 0.85),
        normWidth,
        normHeight,
        normTop,
        normBottom,
        normRect: { x: normX, y: normTop, width: normWidth, height: normHeight },
        hasEOL: true,
      });
    }
    return runs;
  } catch {
    return [];
  }
}

export async function extractStudyDocPageTextRuns(params: {
  bytes: Uint8Array;
  mimeType: StudyDocMimeType;
  pageNumber: number;
  pdfHandle?: OpenStudyPdfHandle | null;
  renderedCanvas?: HTMLCanvasElement | null;
  password?: string;
  signal?: AbortSignal;
}): Promise<PageTextRunsResult> {
  if (params.signal?.aborted) {
    throw new StudyDocRenderError('CANCELLED', 'Page text runs extraction cancelled.');
  }
  let tempHandle: OpenStudyPdfHandle | null = null;
  if (params.mimeType === 'application/pdf') {
    const handle =
      params.pdfHandle ?? (tempHandle = await openPdfDocumentHandle(params.bytes, params.password));
    try {
      const nativeRuns = await handle.extractPageTextRuns(params.pageNumber, params.signal);
      if (nativeRuns.some((r) => r.str.trim().length > 0)) {
        return { runs: nativeRuns, sourceType: 'NATIVE' };
      }
      if (params.renderedCanvas) {
        const ocrRuns = await detectCanvasTextRuns(params.renderedCanvas);
        if (ocrRuns.length > 0) {
          return { runs: ocrRuns, sourceType: 'OCR' };
        }
      }
    } finally {
      if (tempHandle) {
        await tempHandle.dispose().catch(() => undefined);
      }
    }
    return { runs: [], sourceType: 'NONE' };
  }

  if (params.renderedCanvas) {
    const ocrRuns = await detectCanvasTextRuns(params.renderedCanvas);
    if (ocrRuns.length > 0) {
      return { runs: ocrRuns, sourceType: 'OCR' };
    }
  }
  return { runs: [], sourceType: 'NONE' };
}

export interface PageTextExtractionResult {
  text: string;
  status: 'INDEXED_NATIVE' | 'INDEXED_OCR' | 'NO_SELECTABLE_TEXT';
  sourceType: 'NATIVE' | 'OCR' | 'NONE';
}

export async function extractStudyDocPageTextWithFallback(params: {
  bytes: Uint8Array;
  mimeType: StudyDocMimeType;
  pageNumber: number;
  pdfHandle?: OpenStudyPdfHandle | null;
  password?: string;
  signal?: AbortSignal;
  onCanvasOcrPage?: (canvas: HTMLCanvasElement, pageNumber: number) => Promise<string>;
}): Promise<PageTextExtractionResult> {
  if (params.signal?.aborted) {
    throw new StudyDocRenderError('CANCELLED', 'Page text extraction cancelled.');
  }

  let nativeText = '';
  let tempHandle: OpenStudyPdfHandle | null = null;
  if (params.mimeType === 'application/pdf') {
    const handle =
      params.pdfHandle ?? (tempHandle = await openPdfDocumentHandle(params.bytes, params.password));
    try {
      nativeText = (await handle.extractPageText(params.pageNumber, params.signal)).trim();
      if (nativeText.length > 0) {
        return {
          text: nativeText,
          status: 'INDEXED_NATIVE',
          sourceType: 'NATIVE',
        };
      }
      // Scanned or image-only PDF page: try optional canvas OCR hook / browser Shape Detection TextDetector
      if (params.onCanvasOcrPage || typeof (globalThis as { TextDetector?: unknown }).TextDetector === 'function') {
        const canvas = await handle.renderPage(params.pageNumber, 1080, params.signal);
        try {
          let ocrText = '';
          if (params.onCanvasOcrPage) {
            ocrText = (await params.onCanvasOcrPage(canvas, params.pageNumber)).trim();
          } else {
            const Ctor = (globalThis as { TextDetector?: new () => { detect: (img: HTMLCanvasElement) => Promise<Array<{ rawValue?: string }>> } }).TextDetector;
            if (Ctor) {
              const detector = new Ctor();
              const blocks = await detector.detect(canvas);
              ocrText = blocks.map((b) => (b.rawValue || '').trim()).filter(Boolean).join('\n').trim();
            }
          }
          if (ocrText.length > 0) {
            return {
              text: ocrText,
              status: 'INDEXED_OCR',
              sourceType: 'OCR',
            };
          }
        } finally {
          releaseHtmlCanvasElement(canvas);
        }
      }
    } finally {
      if (tempHandle) {
        await tempHandle.dispose().catch(() => undefined);
      }
    }
  } else if (params.onCanvasOcrPage || typeof (globalThis as { TextDetector?: unknown }).TextDetector === 'function') {
    const canvas = await renderImageBytesToCanvas(params.bytes, params.mimeType, 1080, params.signal);
    try {
      let ocrText = '';
      if (params.onCanvasOcrPage) {
        ocrText = (await params.onCanvasOcrPage(canvas, params.pageNumber)).trim();
      } else {
        const Ctor = (globalThis as { TextDetector?: new () => { detect: (img: HTMLCanvasElement) => Promise<Array<{ rawValue?: string }>> } }).TextDetector;
        if (Ctor) {
          const detector = new Ctor();
          const blocks = await detector.detect(canvas);
          ocrText = blocks.map((b) => (b.rawValue || '').trim()).filter(Boolean).join('\n').trim();
        }
      }
      if (ocrText.length > 0) {
        return {
          text: ocrText,
          status: 'INDEXED_OCR',
          sourceType: 'OCR',
        };
      }
    } finally {
      releaseHtmlCanvasElement(canvas);
    }
  }

  return {
    text: '',
    status: 'NO_SELECTABLE_TEXT',
    sourceType: 'NONE',
  };
}

export async function searchStudyDocumentText(params: {
  bytes: Uint8Array;
  mimeType: StudyDocMimeType;
  pageCount: number;
  annotationsByPage: Map<number, DocumentAnnotationRecord>;
  query: string;
  pdfHandle?: OpenStudyPdfHandle | null;
  password?: string;
  pageTextCache?: Map<number, string>;
  signal?: AbortSignal;
  onProgress?: (scannedPages: number, totalPages: number) => void;
  onPartialResults?: (matches: StudyDocSearchMatch[]) => void;
}): Promise<StudyDocSearchMatch[]> {
  const q = (params.query || '').trim();
  const totalPages = Math.max(1, params.pageCount);
  if (!q) {
    params.onProgress?.(0, totalPages);
    params.onPartialResults?.([]);
    return [];
  }
  const lowerQ = q.toLowerCase();
  const matches: StudyDocSearchMatch[] = [];

  // 1. Sticky text notes across all annotated pages
  const sortedPages = Array.from(params.annotationsByPage.keys()).sort((a, b) => a - b);
  for (const pageNum of sortedPages) {
    const rec = params.annotationsByPage.get(pageNum);
    if (!rec) continue;
    for (const note of rec.annotations.textNotes || []) {
      if ((note.text || '').toLowerCase().includes(lowerQ)) {
        matches.push({
          pageNumber: pageNum,
          source: 'Note',
          snippet: buildTextSnippet(note.text, q),
        });
      }
    }
  }
  params.onPartialResults?.([...matches]);

  // 2. PDF text layer scan (100% offline via local bundled pdfjs-dist worker)
  if (params.mimeType === 'application/pdf') {
    let tempHandle: OpenStudyPdfHandle | null = null;
    const handle =
      params.pdfHandle ??
      (tempHandle = await openPdfDocumentHandle(params.bytes, params.password));
    try {
      for (let p = 0; p < totalPages; p++) {
        if (params.signal?.aborted) {
          throw new StudyDocRenderError('CANCELLED', 'Document search cancelled.');
        }
        let pageText = params.pageTextCache?.get(p);
        if (pageText === undefined) {
          pageText = await handle.extractPageText(p, params.signal);
          params.pageTextCache?.set(p, pageText);
        }
        if (pageText.toLowerCase().includes(lowerQ)) {
          matches.push({
            pageNumber: p,
            source: 'PDF',
            snippet: buildTextSnippet(pageText, q),
          });
          matches.sort((a, b) => a.pageNumber - b.pageNumber);
          params.onPartialResults?.([...matches]);
        }
        params.onProgress?.(p + 1, totalPages);
      }
    } finally {
      if (tempHandle) {
        await tempHandle.dispose().catch(() => undefined);
      }
    }
  } else {
    params.onProgress?.(totalPages, totalPages);
  }

  matches.sort((a, b) => a.pageNumber - b.pageNumber || a.source.localeCompare(b.source));
  params.onPartialResults?.([...matches]);
  return matches;
}

export async function renderImageBytesToCanvas(
  bytes: Uint8Array,
  mimeType: StudyDocMimeType,
  targetWidthPx: number,
  signal?: AbortSignal
): Promise<HTMLCanvasElement> {
  if (signal?.aborted) {
    throw new StudyDocRenderError('CANCELLED', 'Image render cancelled.');
  }
  const blob = new Blob([new Uint8Array(bytes)], { type: mimeType });
  const maxWidth = Math.max(240, Math.min(2600, Math.round(targetWidthPx)));

  if (typeof createImageBitmap === 'function') {
    const bmp = await createImageBitmap(blob);
    try {
      if (signal?.aborted) {
        throw new StudyDocRenderError('CANCELLED', 'Image render cancelled.');
      }
      const scale = bmp.width > maxWidth ? maxWidth / bmp.width : 1;
      const w = Math.max(1, Math.round(bmp.width * scale));
      const h = Math.max(1, Math.round(bmp.height * scale));
      const canvas = document.createElement('canvas');
      canvas.width = w;
      canvas.height = h;
      const ctx = canvas.getContext('2d');
      if (!ctx) {
        releaseHtmlCanvasElement(canvas);
        throw new StudyDocRenderError('RENDER_FAILED', 'Canvas 2D context is unavailable.');
      }
      ctx.drawImage(bmp, 0, 0, w, h);
      return canvas;
    } finally {
      bmp.close();
    }
  }

  const url = URL.createObjectURL(blob);
  try {
    return await new Promise<HTMLCanvasElement>((resolve, reject) => {
      const img = new Image();
      img.onload = () => {
        if (signal?.aborted) {
          reject(new StudyDocRenderError('CANCELLED', 'Image render cancelled.'));
          return;
        }
        const scale = img.naturalWidth > maxWidth ? maxWidth / img.naturalWidth : 1;
        const w = Math.max(1, Math.round(img.naturalWidth * scale));
        const h = Math.max(1, Math.round(img.naturalHeight * scale));
        const canvas = document.createElement('canvas');
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext('2d');
        if (!ctx) {
          releaseHtmlCanvasElement(canvas);
          reject(new StudyDocRenderError('RENDER_FAILED', 'Canvas 2D context is unavailable.'));
          return;
        }
        ctx.drawImage(img, 0, 0, w, h);
        resolve(canvas);
      };
      img.onerror = () =>
        reject(new StudyDocRenderError('CORRUPTED', 'Unable to decode image file.'));
      img.src = url;
    });
  } finally {
    URL.revokeObjectURL(url);
  }
}

export async function renderStudyDocumentPage(params: {
  docId: string;
  bytes: Uint8Array;
  mimeType: StudyDocMimeType;
  pageNumber: number;
  targetWidthPx: number;
  cache?: PageRenderLruCache<HTMLCanvasElement>;
  pdfHandle?: OpenStudyPdfHandle | null;
  password?: string;
  signal?: AbortSignal;
}): Promise<RenderedPageResult> {
  if (!params.bytes || params.bytes.byteLength === 0) {
    throw new StudyDocRenderError('MISSING_FILE', 'Document binary is missing or empty.');
  }
  const bucketW = Math.max(240, Math.round(params.targetWidthPx / 120) * 120);
  const key = makePageRenderCacheKey(params.docId, params.pageNumber, bucketW);
  const cached = params.cache?.get(key);
  if (cached && validateRenderedCanvasSurface(cached)) {
    return { canvas: cached, width: cached.width, height: cached.height, fromCache: true };
  }

  let canvas: HTMLCanvasElement;
  if (params.mimeType === 'application/pdf') {
    if (params.pdfHandle) {
      canvas = await params.pdfHandle.renderPage(params.pageNumber, bucketW, params.signal);
    } else {
      const tempHandle = await openPdfDocumentHandle(params.bytes, params.password);
      try {
        canvas = await tempHandle.renderPage(params.pageNumber, bucketW, params.signal);
      } finally {
        await tempHandle.dispose();
      }
    }
  } else {
    canvas = await renderImageBytesToCanvas(params.bytes, params.mimeType, bucketW, params.signal);
  }

  if (!validateRenderedCanvasSurface(canvas)) {
    releaseHtmlCanvasElement(canvas);
    throw new StudyDocRenderError('RENDER_FAILED', `Page ${params.pageNumber + 1} rendered as an empty surface.`);
  }

  params.cache?.set(key, canvas);
  return {
    canvas,
    width: canvas.width,
    height: canvas.height,
    fromCache: false,
  };
}
