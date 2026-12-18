export interface PdfWorkerConfig {
  workerSrc: string;
  createWorkerInstance?: () => Worker | null;
  wasmUrl?: string;
  cMapUrl?: string;
  standardFontDataUrl?: string;
}

function resolveOnlinePdfAssets(): Pick<
  PdfWorkerConfig,
  'wasmUrl' | 'cMapUrl' | 'standardFontDataUrl'
> {
  if (
    typeof window === 'undefined' ||
    !window.location?.origin ||
    window.location.origin === 'null'
  ) {
    return {};
  }
  try {
    return {
      wasmUrl: new URL('/pdfjs/wasm/', window.location.origin).href,
      cMapUrl: new URL('/pdfjs/cmaps/', window.location.origin).href,
      standardFontDataUrl: new URL('/pdfjs/standard_fonts/', window.location.origin).href,
    };
  } catch {
    return {};
  }
}

export async function loadPdfWorkerConfig(): Promise<PdfWorkerConfig> {
  const assets = resolveOnlinePdfAssets();
  try {
    const workerUrlMod = await import('pdfjs-dist/build/pdf.worker.min.mjs?url');
    return {
      workerSrc: workerUrlMod.default || '',
      ...assets,
    };
  } catch {
    return {
      workerSrc: '',
      ...assets,
    };
  }
}
