import type { PdfWorkerConfig } from './pdfWorkerLoader';

type PdfJsWorkerModule = {
  WorkerMessageHandler?: unknown;
};

type GlobalWithPdfJsWorker = typeof globalThis & {
  pdfjsWorker?: PdfJsWorkerModule;
};

let offlineWorkerInitPromise: Promise<void> | null = null;

// [DEPRECATED 2026-12-15] Reason: Creating a blob: URL and calling new Worker(url, { type: 'module' })
// in the offline single-file HTML triggers Chromium's "Refused to cross-origin redirects of the top-level
// worker script." error under restricted/opaque/redirected launch contexts. Registering pdfjs-dist's
// WorkerMessageHandler on globalThis.pdfjsWorker avoids spawning any Worker and also avoids bundling
// the worker payload twice. Restore if: offline standalone mode requires off-thread worker parsing
// with a verified same-origin worker script endpoint.
// let cachedBlobUrl: string | null = null;
// let unloadListenerAttached = false;

function resolveOfflinePdfAssets(): Pick<
  PdfWorkerConfig,
  'wasmUrl' | 'cMapUrl' | 'standardFontDataUrl'
> {
  if (typeof window === 'undefined' || !window.location?.href) {
    return {};
  }
  try {
    const baseHref = window.location.href;
    return {
      wasmUrl: new URL('./pdfjs/wasm/', baseHref).href,
      cMapUrl: new URL('./pdfjs/cmaps/', baseHref).href,
      standardFontDataUrl: new URL('./pdfjs/standard_fonts/', baseHref).href,
    };
  } catch {
    return {};
  }
}

async function ensureInProcessPdfJsWorker(): Promise<void> {
  const globalScope = globalThis as GlobalWithPdfJsWorker;
  if (globalScope.pdfjsWorker?.WorkerMessageHandler) {
    return;
  }
  if (!offlineWorkerInitPromise) {
    offlineWorkerInitPromise = (async () => {
      try {
        const workerMod = (await import(
          'pdfjs-dist/build/pdf.worker.min.mjs'
        )) as PdfJsWorkerModule;
        if (
          workerMod?.WorkerMessageHandler &&
          !globalScope.pdfjsWorker?.WorkerMessageHandler
        ) {
          globalScope.pdfjsWorker = {
            WorkerMessageHandler: workerMod.WorkerMessageHandler,
          };
        }
      } catch (err) {
        offlineWorkerInitPromise = null;
        throw err;
      }
    })();
  }
  return offlineWorkerInitPromise;
}

export async function loadPdfWorkerConfig(): Promise<PdfWorkerConfig> {
  const assets = resolveOfflinePdfAssets();

  try {
    await ensureInProcessPdfJsWorker();
    return {
      workerSrc: '',
      ...assets,
    };
  } catch {
    return {
      workerSrc: '',
      ...assets,
    };
  }

  // [DEPRECATED 2026-12-15] Reason: Replaced Blob module Worker creation with in-process
  // WorkerMessageHandler registration above. Restore if: dedicated Blob Worker instantiation
  // in offline standalone HTML is required again.
  // if (
  //   cachedBlobUrl &&
  //   typeof Worker !== 'undefined'
  // ) {
  //   const url = cachedBlobUrl;
  //   return {
  //     workerSrc: url,
  //     ...assets,
  //     createWorkerInstance: () => {
  //       try {
  //         return new Worker(url, { type: 'module' });
  //       } catch {
  //         return null;
  //       }
  //     },
  //   };
  // }
  //
  // try {
  //   const workerMod = await import('pdfjs-dist/build/pdf.worker.min.mjs?raw');
  //   if (
  //     !workerMod?.default ||
  //     typeof Blob === 'undefined' ||
  //     typeof URL === 'undefined'
  //   ) {
  //     return { workerSrc: '', ...assets };
  //   }
  //
  //   const workerBlob = new Blob([workerMod.default], { type: 'text/javascript' });
  //   cachedBlobUrl = URL.createObjectURL(workerBlob);
  //
  //   if (!unloadListenerAttached && typeof window !== 'undefined') {
  //     unloadListenerAttached = true;
  //     window.addEventListener(
  //       'beforeunload',
  //       () => {
  //         if (cachedBlobUrl) {
  //           try {
  //             URL.revokeObjectURL(cachedBlobUrl);
  //           } catch {
  //             // Ignore cleanup errors
  //           }
  //           cachedBlobUrl = null;
  //         }
  //       },
  //       { once: true }
  //     );
  //   }
  //
  //   const url = cachedBlobUrl;
  //   return {
  //     workerSrc: url,
  //     ...assets,
  //     createWorkerInstance:
  //       typeof Worker !== 'undefined'
  //         ? () => {
  //             try {
  //               return new Worker(url, { type: 'module' });
  //             } catch {
  //               return null;
  //             }
  //           }
  //         : undefined,
  //   };
  // } catch {
  //   cachedBlobUrl = null;
  //   return { workerSrc: '', ...assets };
  // }
}

