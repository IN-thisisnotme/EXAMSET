import {
  detectAndValidateDocumentSignature,
  type PageAnnotationsPayload,
  type StudyDocMimeType,
} from '../types/studyDocs';
import { StudyDocsIdbStore, generateDocumentUuid } from '../data/studyDocsIdbStore';
import { sanitizeCanvasAssetFileName } from './canvasAssetUtils';

export { sanitizeCanvasAssetFileName };

export const MAX_CANVAS_IMAGE_DIM_PX = 1600;
export const MAX_CANVAS_IMAGE_INPUT_BYTES = 25 * 1024 * 1024; // 25 MB raw picker cap before downscale
export const MAX_CANVAS_IMAGE_STORED_BYTES = 4 * 1024 * 1024; // 4 MB safety cap after encode

export interface ProcessedCanvasImageResult {
  assetRef: string;
  mimeType: 'image/png' | 'image/jpeg' | 'image/webp';
  bytes: Uint8Array;
  widthPx: number;
  heightPx: number;
}



export function collectReferencedImageAssetRefs(
  payloads: Iterable<PageAnnotationsPayload>
): Set<string> {
  const refs = new Set<string>();
  for (const payload of payloads) {
    for (const obj of payload.canvasObjects ?? []) {
      if ((obj.kind === 'IMAGE_SNIPPET' || (obj.kind as string) === 'IMAGE_OBJECT') && obj.assetRef) {
        const clean = sanitizeCanvasAssetFileName(obj.assetRef);
        if (clean) refs.add(clean);
      }
    }
  }
  return refs;
}

function loadHtmlImageFromBlob(blob: Blob): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(blob);
    const img = new Image();
    img.onload = () => {
      URL.revokeObjectURL(url);
      resolve(img);
    };
    img.onerror = () => {
      URL.revokeObjectURL(url);
      reject(new Error('Failed to decode selected image.'));
    };
    img.src = url;
  });
}

export async function processAndImportCanvasImageFile(
  file: File | Blob,
  declaredMime?: string
): Promise<ProcessedCanvasImageResult> {
  if (file.size <= 0) {
    throw new Error('Selected image file is empty.');
  }
  if (file.size > MAX_CANVAS_IMAGE_INPUT_BYTES) {
    throw new Error('Selected image exceeds the 25 MB upload limit.');
  }
  const rawBytes = new Uint8Array(await file.arrayBuffer());
  const sig = detectAndValidateDocumentSignature(rawBytes, declaredMime || file.type, {
    maxBytes: MAX_CANVAS_IMAGE_INPUT_BYTES,
  });
  if (
    !sig.valid ||
    !sig.mimeType ||
    (sig.mimeType !== 'image/png' && sig.mimeType !== 'image/jpeg' && sig.mimeType !== 'image/webp')
  ) {
    throw new Error('Only valid PNG, JPEG, or WebP raster images are allowed.');
  }

  const cleanBlob = new Blob([rawBytes], { type: sig.mimeType });
  let srcWidth = 0;
  let srcHeight = 0;
  let bitmap: ImageBitmap | null = null;
  let imgEl: HTMLImageElement | null = null;

  try {
    if (typeof createImageBitmap === 'function') {
      bitmap = await createImageBitmap(cleanBlob);
      srcWidth = bitmap.width;
      srcHeight = bitmap.height;
    } else {
      imgEl = await loadHtmlImageFromBlob(cleanBlob);
      srcWidth = imgEl.naturalWidth || imgEl.width;
      srcHeight = imgEl.naturalHeight || imgEl.height;
    }

    if (srcWidth <= 0 || srcHeight <= 0) {
      throw new Error('Selected image has invalid dimensions.');
    }

    const longest = Math.max(srcWidth, srcHeight);
    const scale = longest > MAX_CANVAS_IMAGE_DIM_PX ? MAX_CANVAS_IMAGE_DIM_PX / longest : 1;
    const outW = Math.max(1, Math.round(srcWidth * scale));
    const outH = Math.max(1, Math.round(srcHeight * scale));

    let outMime: 'image/png' | 'image/jpeg' | 'image/webp' = sig.mimeType;
    let outBytes: Uint8Array = rawBytes;

    // Re-encode if downscaling needed or raw bytes exceed stored budget or to strip any trailing polyglot junk
    const canvas = document.createElement('canvas');
    canvas.width = outW;
    canvas.height = outH;
    try {
      const ctx = canvas.getContext('2d');
      if (!ctx) throw new Error('Canvas 2D context unavailable for image processing.');
      if (bitmap) ctx.drawImage(bitmap, 0, 0, outW, outH);
      else if (imgEl) ctx.drawImage(imgEl, 0, 0, outW, outH);

      const encodeMime = outMime === 'image/png' ? 'image/png' : outMime === 'image/webp' ? 'image/webp' : 'image/jpeg';
      let encodedBlob = await new Promise<Blob>((resolve, reject) => {
        canvas.toBlob(
          (b) => (b ? resolve(b) : reject(new Error('Failed to encode processed image.'))),
          encodeMime,
          encodeMime === 'image/png' ? undefined : 0.9
        );
      });
      if (encodedBlob.size > MAX_CANVAS_IMAGE_STORED_BYTES && encodeMime === 'image/png') {
        outMime = 'image/jpeg';
        encodedBlob = await new Promise<Blob>((resolve, reject) => {
          canvas.toBlob(
            (b) => (b ? resolve(b) : reject(new Error('Failed to encode compressed image.'))),
            'image/jpeg',
            0.88
          );
        });
      }
      outBytes = new Uint8Array(await encodedBlob.arrayBuffer());
    } finally {
      canvas.width = 0;
      canvas.height = 0;
    }

    const ext = outMime === 'image/png' ? 'png' : outMime === 'image/webp' ? 'webp' : 'jpg';
    const assetRef = `${generateDocumentUuid()}.${ext}`;
    await StudyDocsIdbStore.saveAnnotationAsset({
      assetRef,
      mimeType: outMime as StudyDocMimeType,
      bytes: outBytes,
      widthPx: outW,
      heightPx: outH,
      createdAt: Date.now(),
    });

    return {
      assetRef,
      mimeType: outMime,
      bytes: outBytes,
      widthPx: outW,
      heightPx: outH,
    };
  } finally {
    bitmap?.close?.();
  }
}

const cachedObjectUrls = new Map<string, string>();
const cachedHtmlImages = new Map<string, HTMLImageElement>();
const inflightLoads = new Map<string, Promise<HTMLImageElement | null>>();

export function getCachedCanvasImageElementSync(assetRef: string): HTMLImageElement | null {
  const clean = sanitizeCanvasAssetFileName(assetRef);
  if (!clean) return null;
  const hit = cachedHtmlImages.get(clean);
  return hit && hit.complete && hit.naturalWidth > 0 ? hit : null;
}

export async function loadCachedCanvasImageElement(assetRef: string): Promise<HTMLImageElement | null> {
  const clean = sanitizeCanvasAssetFileName(assetRef);
  if (!clean) return null;
  const ready = getCachedCanvasImageElementSync(clean);
  if (ready) return ready;

  const existingPromise = inflightLoads.get(clean);
  if (existingPromise) return existingPromise;

  const task = (async () => {
    try {
      const rec = await StudyDocsIdbStore.getAnnotationAsset(clean);
      if (!rec || rec.bytes.byteLength === 0) return null;
      let url = cachedObjectUrls.get(clean);
      if (!url) {
        const safeCopy = new Uint8Array(rec.bytes.byteLength);
        safeCopy.set(rec.bytes);
        url = URL.createObjectURL(new Blob([safeCopy.buffer], { type: rec.mimeType || 'image/png' }));
        cachedObjectUrls.set(clean, url);
      }
      const img = await new Promise<HTMLImageElement>((resolve, reject) => {
        const el = new Image();
        el.onload = () => resolve(el);
        el.onerror = () => reject(new Error('Image decode failed'));
        el.src = url!;
      });
      cachedHtmlImages.set(clean, img);
      return img;
    } catch {
      return null;
    } finally {
      inflightLoads.delete(clean);
    }
  })();

  inflightLoads.set(clean, task);
  return task;
}

export async function preloadCanvasImageAssets(assetRefs: Iterable<string>): Promise<Map<string, HTMLImageElement>> {
  const result = new Map<string, HTMLImageElement>();
  const unique = new Set<string>();
  for (const r of assetRefs) {
    const clean = sanitizeCanvasAssetFileName(r);
    if (clean) unique.add(clean);
  }
  await Promise.all(
    Array.from(unique).map(async (ref) => {
      const img = await loadCachedCanvasImageElement(ref);
      if (img) result.set(ref, img);
    })
  );
  return result;
}
