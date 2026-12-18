import {
  createEmptyPageAnnotations,
  getEffectiveLayerVisibility,
  type DocumentAnnotationRecord,
  type DocumentViewerPrefs,
  type MaskTapeBox,
  type PageAnnotationsPayload,
  type StudyDocumentRecord,
} from '../types/studyDocs';

export interface RenderedPdfJpegPage {
  jpegBytes: Uint8Array;
  widthPx: number;
  heightPx: number;
}

function drawNormalizedArrow(
  ctx: CanvasRenderingContext2D,
  x1: number,
  y1: number,
  x2: number,
  y2: number,
  lineWidth: number
): void {
  const angle = Math.atan2(y2 - y1, x2 - x1);
  const headLen = Math.max(10, lineWidth * 4.2);

  ctx.beginPath();
  ctx.moveTo(x1, y1);
  ctx.lineTo(x2, y2);
  ctx.stroke();

  ctx.beginPath();
  ctx.moveTo(x2, y2);
  ctx.lineTo(x2 - headLen * Math.cos(angle - Math.PI / 6), y2 - headLen * Math.sin(angle - Math.PI / 6));
  ctx.lineTo(x2 - headLen * Math.cos(angle + Math.PI / 6), y2 - headLen * Math.sin(angle + Math.PI / 6));
  ctx.closePath();
  ctx.fill();
}

const EXPORT_STICKER_BADGES: Record<string, { label: string; glyph: string; bgHex: string }> = {
  STAR: { label: 'High Yield', glyph: '★', bgHex: '#FACC15' },
  REVISE: { label: 'Revise', glyph: '↻', bgHex: '#38BDF8' },
  FORMULA: { label: 'Formula', glyph: '∑', bgHex: '#C084FC' },
  CHECK: { label: 'Mastered', glyph: '✓', bgHex: '#34D399' },
  DOUBT: { label: 'Doubt', glyph: '?', bgHex: '#FB7185' },
  KEY_POINT: { label: 'Key Point', glyph: '!', bgHex: '#F59E0B' },
  PYQ: { label: 'PYQ', glyph: 'Q', bgHex: '#60A5FA' },
  TRAP: { label: 'Trap', glyph: '⚠', bgHex: '#EF4444' },
  MNEMONIC: { label: 'Mnemonic', glyph: 'M', bgHex: '#A78BFA' },
  PIN: { label: 'Pin', glyph: 'P', bgHex: '#2DD4BF' },
};

export function drawAnnotationsOnCanvasContext(
  ctx: CanvasRenderingContext2D,
  width: number,
  height: number,
  payload: PageAnnotationsPayload,
  masks: MaskTapeBox[],
  viewerPrefs: DocumentViewerPrefs,
  resolveImageAsset?: (assetRef: string) => CanvasImageSource | null
): void {
  const vis = getEffectiveLayerVisibility(viewerPrefs);

  // 1. Highlights
  if (vis.highlights) {
    for (const hl of payload.highlights) {
      ctx.save();
      ctx.globalAlpha = Math.max(0.12, Math.min(0.65, hl.opacity || 0.34));
      if (hl.kind === 'BOX' && hl.rect) {
        ctx.fillStyle = hl.colorHex || '#FACC15';
        ctx.fillRect(
          hl.rect.x * width,
          hl.rect.y * height,
          hl.rect.width * width,
          hl.rect.height * height
        );
      } else if (hl.points && hl.points.length > 0) {
        ctx.strokeStyle = hl.colorHex || '#FACC15';
        ctx.lineCap = 'round';
        ctx.lineJoin = 'round';
        ctx.lineWidth = Math.max(6, (hl.strokeWidthNorm || 0.025) * width);
        ctx.beginPath();
        hl.points.forEach((pt, idx) => {
          const px = pt.x * width;
          const py = pt.y * height;
          if (idx === 0) ctx.moveTo(px, py);
          else ctx.lineTo(px, py);
        });
        ctx.stroke();
      }
      ctx.restore();
    }
    for (const tm of payload.textMarkups ?? []) {
      const color = tm.colorHex || '#FACC15';
      const op = Math.min(1, Math.max(0.1, tm.opacity ?? 0.34));
      const lw = Math.max(2, (tm.strokeWidthNorm || 0.004) * width);
      const rects =
        tm.quads && tm.quads.length > 0
          ? tm.quads.map((q) => {
              const x1 = Math.min(q.p1.x, q.p2.x, q.p3.x, q.p4.x) * width;
              const y1 = Math.min(q.p1.y, q.p2.y, q.p3.y, q.p4.y) * height;
              const x2 = Math.max(q.p1.x, q.p2.x, q.p3.x, q.p4.x) * width;
              const y2 = Math.max(q.p1.y, q.p2.y, q.p3.y, q.p4.y) * height;
              return { x1, y1, x2, y2 };
            })
          : tm.rect
          ? [
              {
                x1: tm.rect.x * width,
                y1: tm.rect.y * height,
                x2: (tm.rect.x + tm.rect.width) * width,
                y2: (tm.rect.y + tm.rect.height) * height,
              },
            ]
          : [];
      for (const rf of rects) {
        ctx.save();
        ctx.globalAlpha = op;
        ctx.fillStyle = color;
        ctx.strokeStyle = color;
        ctx.lineCap = 'round';
        ctx.lineJoin = 'round';
        if (tm.kind === 'HIGHLIGHT') {
          ctx.fillRect(rf.x1, rf.y1, rf.x2 - rf.x1, rf.y2 - rf.y1);
        } else if (tm.kind === 'UNDERLINE') {
          ctx.lineWidth = lw;
          ctx.beginPath();
          ctx.moveTo(rf.x1, rf.y2);
          ctx.lineTo(rf.x2, rf.y2);
          ctx.stroke();
        } else if (tm.kind === 'STRIKETHROUGH') {
          ctx.lineWidth = lw;
          const midY = (rf.y1 + rf.y2) * 0.5;
          ctx.beginPath();
          ctx.moveTo(rf.x1, midY);
          ctx.lineTo(rf.x2, midY);
          ctx.stroke();
        } else {
          // SQUIGGLY
          ctx.lineWidth = Math.max(1.6, lw * 0.85);
          const step = Math.max(6, lw * 2.2);
          const amp = Math.max(2, lw * 0.7);
          let curX = rf.x1;
          let up = true;
          ctx.beginPath();
          ctx.moveTo(curX, rf.y2);
          while (curX < rf.x2) {
            const nextX = Math.min(rf.x2, curX + step);
            const midX = (curX + nextX) * 0.5;
            ctx.lineTo(midX, up ? rf.y2 - amp : rf.y2 + amp);
            ctx.lineTo(nextX, rf.y2);
            curX = nextX;
            up = !up;
          }
          ctx.stroke();
        }
        ctx.restore();
      }
    }
  }

  // 2. Ink strokes
  if (vis.ink) {
    for (const stroke of payload.inkStrokes) {
      if (stroke.points.length === 0) continue;
      ctx.save();
      const baseLw = Math.max(1.5, (stroke.strokeWidthNorm || 0.004) * width);
      ctx.globalAlpha = Math.min(1, Math.max(0.05, stroke.opacity ?? 1.0));
      ctx.strokeStyle = stroke.colorHex || '#0F766E';
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      ctx.lineWidth = baseLw;
      if (stroke.lineStyle === 'DASHED') {
        ctx.setLineDash([baseLw * 3.5, baseLw * 2.2]);
      } else if (stroke.lineStyle === 'DOTTED') {
        ctx.setLineDash([baseLw, baseLw * 2]);
      }
      if (
        stroke.pressureSensitivityEnabled &&
        stroke.pressures &&
        stroke.pressures.length === stroke.points.length &&
        stroke.lineStyle !== 'DASHED' &&
        stroke.lineStyle !== 'DOTTED' &&
        stroke.points.length > 1
      ) {
        for (let i = 1; i < stroke.points.length; i++) {
          const a = stroke.points[i - 1];
          const b = stroke.points[i];
          const avgP = Math.min(1, Math.max(0, (stroke.pressures[i - 1] + stroke.pressures[i]) * 0.5));
          ctx.lineWidth = Math.max(1.5, baseLw * (0.55 + avgP * 0.9));
          ctx.beginPath();
          ctx.moveTo(a.x * width, a.y * height);
          ctx.lineTo(b.x * width, b.y * height);
          ctx.stroke();
        }
      } else {
        ctx.beginPath();
        stroke.points.forEach((pt, idx) => {
          const px = pt.x * width;
          const py = pt.y * height;
          if (idx === 0) ctx.moveTo(px, py);
          else ctx.lineTo(px, py);
        });
        if (stroke.points.length === 1) {
          const pt = stroke.points[0];
          ctx.lineTo(pt.x * width + 0.5, pt.y * height + 0.5);
        }
        ctx.stroke();
      }
      ctx.restore();
    }
  }

  // 3. Geometric shapes (RECT, CIRCLE, TRIANGLE, PENTAGON, STRAIGHT_LINE, ARROW, CURVE_LINE, UNDERLINE)
  if (vis.shapes) {
    for (const sh of payload.shapes) {
      ctx.save();
      const strokeColor = sh.colorHex || '#0284C7';
      const lw = Math.max(2, (sh.strokeWidthNorm || 0.004) * width);
      ctx.strokeStyle = strokeColor;
      ctx.fillStyle = strokeColor;
      ctx.globalAlpha = typeof sh.opacity === 'number' ? Math.min(1, Math.max(0.05, sh.opacity)) : 1;
      ctx.lineWidth = lw;
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      if (sh.lineStyle === 'DASHED') ctx.setLineDash([lw * 3.5, lw * 2.2]);
      else if (sh.lineStyle === 'DOTTED') ctx.setLineDash([lw, lw * 2]);

      const rx = sh.rect.x * width;
      const ry = sh.rect.y * height;
      const rw = sh.rect.width * width;
      const rh = sh.rect.height * height;

      if (sh.shape === 'RECT' || sh.shape === 'AUTO') {
        if (sh.fillColorHex) {
          ctx.fillStyle = sh.fillColorHex;
          ctx.fillRect(rx, ry, rw, rh);
        }
        ctx.strokeRect(rx, ry, rw, rh);
      } else if (sh.shape === 'CIRCLE') {
        ctx.beginPath();
        ctx.ellipse(rx + rw / 2, ry + rh / 2, Math.max(2, rw / 2), Math.max(2, rh / 2), 0, 0, Math.PI * 2);
        if (sh.fillColorHex) {
          ctx.fillStyle = sh.fillColorHex;
          ctx.fill();
        }
        ctx.stroke();
      } else if (sh.shape === 'TRIANGLE') {
        ctx.beginPath();
        ctx.moveTo(rx + rw / 2, ry);
        ctx.lineTo(rx + rw, ry + rh);
        ctx.lineTo(rx, ry + rh);
        ctx.closePath();
        if (sh.fillColorHex) {
          ctx.fillStyle = sh.fillColorHex;
          ctx.fill();
        }
        ctx.stroke();
      } else if (sh.shape === 'PENTAGON') {
        const cx = rx + rw / 2;
        const cy = ry + rh / 2;
        ctx.beginPath();
        for (let i = 0; i < 5; i++) {
          const a = -Math.PI / 2 + (i * Math.PI * 2) / 5;
          const px = cx + (rw / 2) * Math.cos(a);
          const py = cy + (rh / 2) * Math.sin(a);
          if (i === 0) ctx.moveTo(px, py);
          else ctx.lineTo(px, py);
        }
        ctx.closePath();
        if (sh.fillColorHex) {
          ctx.fillStyle = sh.fillColorHex;
          ctx.fill();
        }
        ctx.stroke();
      } else if (sh.shape === 'STRAIGHT_LINE') {
        const sx = (sh.start?.x ?? sh.rect.x) * width;
        const sy = (sh.start?.y ?? sh.rect.y) * height;
        const ex = (sh.end?.x ?? sh.rect.x + sh.rect.width) * width;
        const ey = (sh.end?.y ?? sh.rect.y + sh.rect.height) * height;
        ctx.beginPath();
        ctx.moveTo(sx, sy);
        ctx.lineTo(ex, ey);
        ctx.stroke();
      } else if (sh.shape === 'CURVE_LINE') {
        const sx = (sh.start?.x ?? sh.rect.x) * width;
        const sy = (sh.start?.y ?? sh.rect.y) * height;
        const ex = (sh.end?.x ?? sh.rect.x + sh.rect.width) * width;
        const ey = (sh.end?.y ?? sh.rect.y + sh.rect.height) * height;
        const ctrl = sh.points?.[0];
        const cx = ctrl ? ctrl.x * width : (sx + ex) * 0.5;
        const cy = ctrl ? ctrl.y * height : Math.min(sy, ey) - Math.abs(ex - sx) * 0.25;
        ctx.beginPath();
        ctx.moveTo(sx, sy);
        ctx.quadraticCurveTo(cx, cy, ex, ey);
        ctx.stroke();
      } else if (sh.shape === 'ARROW') {
        const sx = (sh.start?.x ?? sh.rect.x) * width;
        const sy = (sh.start?.y ?? sh.rect.y) * height;
        const ex = (sh.end?.x ?? sh.rect.x + sh.rect.width) * width;
        const ey = (sh.end?.y ?? sh.rect.y + sh.rect.height) * height;
        drawNormalizedArrow(ctx, sx, sy, ex, ey, lw);
      } else if (sh.shape === 'UNDERLINE') {
        const sx = (sh.start?.x ?? sh.rect.x) * width;
        const ex = (sh.end?.x ?? sh.rect.x + sh.rect.width) * width;
        const uy = (sh.end?.y ?? sh.rect.y + sh.rect.height) * height;
        ctx.beginPath();
        ctx.moveTo(sx, uy);
        ctx.lineTo(ex, uy);
        ctx.stroke();
      }
      ctx.restore();
    }
  }

  // 3b. Canvas Objects (Inserted Images, Text Boxes, Stickers)
  if (vis.shapes && (payload.canvasObjects?.length ?? 0) > 0) {
    for (const obj of payload.canvasObjects ?? []) {
      const ox = obj.rect.x * width;
      const oy = obj.rect.y * height;
      const ow = Math.max(8, obj.rect.width * width);
      const oh = Math.max(8, obj.rect.height * height);
      ctx.save();
      ctx.globalAlpha = typeof obj.opacity === 'number' ? Math.min(1, Math.max(0.05, obj.opacity)) : 1;
      if (obj.rotationDeg) {
        const cx = ox + ow * 0.5;
        const cy = oy + oh * 0.5;
        ctx.translate(cx, cy);
        ctx.rotate((obj.rotationDeg * Math.PI) / 180);
        ctx.translate(-cx, -cy);
      }
      if (obj.kind === 'IMAGE_SNIPPET') {
        const img = obj.assetRef && resolveImageAsset ? resolveImageAsset(obj.assetRef) : null;
        if (img) {
          ctx.drawImage(img, ox, oy, ow, oh);
        } else {
          ctx.fillStyle = 'rgba(226, 232, 240, 0.85)';
          ctx.fillRect(ox, oy, ow, oh);
          ctx.strokeStyle = obj.colorHex || '#64748B';
          ctx.lineWidth = Math.max(1.5, width * 0.002);
          ctx.strokeRect(ox, oy, ow, oh);
        }
      } else if (obj.kind === 'STICKER') {
        const badge =
          EXPORT_STICKER_BADGES[(obj.assetRef || '').toUpperCase()] ?? EXPORT_STICKER_BADGES.STAR;
        const fs = Math.max(11, Math.round(width * 0.015));
        ctx.font = `700 ${fs}px system-ui, -apple-system, sans-serif`;
        const text = `${badge.glyph} ${badge.label}`;
        const padX = Math.max(8, Math.round(fs * 0.7));
        const padY = Math.max(5, Math.round(fs * 0.45));
        const bw = Math.max(ow, ctx.measureText(text).width + padX * 2);
        const bh = Math.max(24, fs + padY * 2);
        ctx.fillStyle = badge.bgHex;
        ctx.strokeStyle = '#0F172A';
        ctx.lineWidth = 1.5;
        ctx.fillRect(ox, oy, bw, bh);
        ctx.strokeRect(ox, oy, bw, bh);
        ctx.fillStyle = '#0F172A';
        ctx.textBaseline = 'middle';
        ctx.fillText(text, ox + padX, oy + bh * 0.5, bw - padX * 2);
      } else if (obj.kind === 'TEXT_BOX') {
        const fs = Math.max(11, Math.round(width * 0.016));
        ctx.font = `600 ${fs}px system-ui, -apple-system, sans-serif`;
        const text = (obj.text || '').trim() || 'Text';
        const lines = text.split(/\r?\n/).slice(0, 6);
        const padX = Math.max(8, Math.round(fs * 0.6));
        const padY = Math.max(6, Math.round(fs * 0.45));
        const lineH = Math.round(fs * 1.25);
        const bw = Math.max(90, ow);
        const bh = Math.max(oh, lines.length * lineH + padY * 2);
        ctx.fillStyle = obj.fillColorHex || 'rgba(255,255,255,0.92)';
        ctx.fillRect(ox, oy, bw, bh);
        ctx.strokeStyle = obj.colorHex || '#0F172A';
        ctx.lineWidth = Math.max(1.5, (obj.strokeWidthNorm || 0.003) * width);
        ctx.strokeRect(ox, oy, bw, bh);
        ctx.fillStyle = obj.colorHex || '#0F172A';
        lines.forEach((line, i) => {
          ctx.fillText(line.slice(0, 120), ox + padX, oy + padY + fs + i * lineH, bw - padX * 2);
        });
      }
      ctx.restore();
    }
  }

  // 4. Text Notes
  if (vis.textNotes) {
    const fontSize = Math.max(11, Math.round(width * 0.017));
    ctx.save();
    ctx.font = `600 ${fontSize}px system-ui, -apple-system, sans-serif`;
    for (const note of payload.textNotes) {
      const nx = note.position.x * width;
      const ny = note.position.y * height;
      const label = note.text.trim() || 'Note';
      const padX = Math.max(8, Math.round(fontSize * 0.65));
      const padY = Math.max(5, Math.round(fontSize * 0.45));
      const maxTextW = Math.min(width * 0.48, Math.max(96, ctx.measureText(label).width));
      const lines = label.split(/\r?\n/).slice(0, 4);
      const boxW = Math.min(width - 16, maxTextW + padX * 2);
      const lineH = Math.round(fontSize * 1.28);
      const boxH = lines.length * lineH + padY * 2;
      const clampedX = Math.max(6, Math.min(width - boxW - 6, nx));
      const clampedY = Math.max(6, Math.min(height - boxH - 6, ny));

      ctx.fillStyle = note.colorHex || '#FEF08A';
      ctx.strokeStyle = '#92400E';
      ctx.lineWidth = 1.5;
      ctx.fillRect(clampedX, clampedY, boxW, boxH);
      ctx.strokeRect(clampedX, clampedY, boxW, boxH);

      ctx.fillStyle = '#1E293B';
      lines.forEach((line, i) => {
        ctx.fillText(line.slice(0, 80), clampedX + padX, clampedY + padY + fontSize + i * lineH, boxW - padX * 2);
      });
    }
    ctx.restore();
  }

  // 5. Unrevealed Study Mask Tape boxes
  if (vis.masks) {
    for (const mask of masks) {
      if (mask.isRevealed) continue;
      ctx.save();
      const mx = mask.rect.x * width;
      const my = mask.rect.y * height;
      const mw = mask.rect.width * width;
      const mh = mask.rect.height * height;
      ctx.fillStyle = mask.colorHex || '#0F172A';
      ctx.fillRect(mx, my, mw, mh);
      ctx.strokeStyle = '#38BDF8';
      ctx.lineWidth = Math.max(1.5, width * 0.0022);
      ctx.strokeRect(mx, my, mw, mh);
      if (mw > 44 && mh > 18) {
        const fs = Math.max(10, Math.min(16, Math.round(mh * 0.42)));
        ctx.font = `700 ${fs}px system-ui, -apple-system, sans-serif`;
        ctx.fillStyle = '#F8FAFC';
        ctx.textAlign = 'center';
        ctx.textBaseline = 'middle';
        ctx.fillText(mask.label || 'MASKED', mx + mw / 2, my + mh / 2, mw - 10);
      }
      ctx.restore();
    }
  }
}

export function buildPdfFromRenderedJpegPages(pages: RenderedPdfJpegPage[]): Uint8Array {
  if (pages.length === 0) {
    throw new Error('Cannot export a PDF with zero rendered pages.');
  }

  const enc = new TextEncoder();
  const parts: Uint8Array[] = [];
  const offsets: number[] = [0]; // index 0 unused (free head)
  let cursor = 0;

  const pushBytes = (chunk: Uint8Array) => {
    parts.push(chunk);
    cursor += chunk.byteLength;
  };
  const pushText = (text: string) => {
    pushBytes(enc.encode(text));
  };

  pushText('%PDF-1.4\n%\xFF\xFF\xFF\xFF\n');

  // Object allocation:
  // 1 = Catalog, 2 = Pages root
  // For each page i in 0..N-1:
  //   pageObj = 3 + i * 3
  //   imgObj  = 4 + i * 3
  //   contObj = 5 + i * 3
  const pageObjectIds = pages.map((_, i) => 3 + i * 3);

  const startObj = (id: number) => {
    offsets[id] = cursor;
    pushText(`${id} 0 obj\n`);
  };
  const endObj = () => pushText('\nendobj\n');

  // 1: Catalog
  startObj(1);
  pushText('<< /Type /Catalog /Pages 2 0 R >>');
  endObj();

  // 2: Pages
  startObj(2);
  pushText(`<< /Type /Pages /Count ${pages.length} /Kids [${pageObjectIds.map((id) => `${id} 0 R`).join(' ')}] >>`);
  endObj();

  pages.forEach((p, idx) => {
    const pageId = 3 + idx * 3;
    const imgId = 4 + idx * 3;
    const contentId = 5 + idx * 3;

    // Fit onto standard PDF point scale (max width 595pt) while preserving aspect ratio
    const ptW = Math.min(842, Math.max(200, Math.round((p.widthPx * 72) / 96)));
    const ptH = Math.max(120, Math.round((ptW * p.heightPx) / Math.max(1, p.widthPx)));

    // Page object
    startObj(pageId);
    pushText(
      `<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${ptW} ${ptH}] /Resources << /XObject << /Im0 ${imgId} 0 R >> >> /Contents ${contentId} 0 R >>`
    );
    endObj();

    // Image XObject
    startObj(imgId);
    pushText(
      `<< /Type /XObject /Subtype /Image /Width ${p.widthPx} /Height ${p.heightPx} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${p.jpegBytes.byteLength} >>\nstream\n`
    );
    pushBytes(p.jpegBytes);
    pushText('\nendstream');
    endObj();

    // Content stream
    const streamBody = `q\n${ptW} 0 0 ${ptH} 0 0 cm\n/Im0 Do\nQ\n`;
    const streamBytes = enc.encode(streamBody);
    startObj(contentId);
    pushText(`<< /Length ${streamBytes.byteLength} >>\nstream\n`);
    pushBytes(streamBytes);
    pushText('endstream');
    endObj();
  });

  const xrefStart = cursor;
  const totalObjects = 2 + pages.length * 3 + 1;
  pushText(`xref\n0 ${totalObjects}\n`);
  pushText('0000000000 65535 f \n');
  for (let id = 1; id < totalObjects; id++) {
    const off = offsets[id] ?? 0;
    pushText(`${String(off).padStart(10, '0')} 00000 n \n`);
  }
  pushText(`trailer\n<< /Size ${totalObjects} /Root 1 0 R >>\nstartxref\n${xrefStart}\n%%EOF`);

  const totalLen = parts.reduce((acc, c) => acc + c.byteLength, 0);
  const out = new Uint8Array(totalLen);
  let writePos = 0;
  for (const chunk of parts) {
    out.set(chunk, writePos);
    writePos += chunk.byteLength;
  }
  return out;
}

async function canvasToBytes(canvas: HTMLCanvasElement, mime: 'image/jpeg' | 'image/png', quality = 0.92): Promise<Uint8Array> {
  const blob = await new Promise<Blob>((resolve, reject) => {
    canvas.toBlob(
      (b) => {
        if (b) resolve(b);
        else reject(new Error(`Failed to encode ${mime}`));
      },
      mime,
      quality
    );
  });
  const ab = await blob.arrayBuffer();
  return new Uint8Array(ab);
}

export async function exportAnnotatedDocumentAsPdf(params: {
  doc: StudyDocumentRecord;
  annotationsByPage: Map<number, DocumentAnnotationRecord>;
  renderBasePage: (pageNumber: number, widthPx: number) => Promise<HTMLCanvasElement>;
  resolveImageAsset?: (assetRef: string) => CanvasImageSource | null;
  exportWidthPx?: number;
  includeAnnotations?: boolean;
  onProgress?: (donePages: number, totalPages: number) => void;
}): Promise<Uint8Array> {
  const totalPages = Math.max(1, params.doc.pageCount);
  const targetWidth = params.exportWidthPx ?? 1320;
  const includeAnnotations = params.includeAnnotations ?? true;
  const renderedPages: RenderedPdfJpegPage[] = [];

  for (let p = 0; p < totalPages; p++) {
    const baseCanvas = await params.renderBasePage(p, targetWidth);
    const outCanvas = document.createElement('canvas');
    outCanvas.width = baseCanvas.width;
    outCanvas.height = baseCanvas.height;
    try {
      const ctx = outCanvas.getContext('2d', { alpha: false });
      if (!ctx) throw new Error('Canvas 2D context unavailable for PDF export');
      ctx.fillStyle = '#FFFFFF';
      ctx.fillRect(0, 0, outCanvas.width, outCanvas.height);
      ctx.drawImage(baseCanvas, 0, 0);

      if (includeAnnotations) {
        const rec = params.annotationsByPage.get(p);
        drawAnnotationsOnCanvasContext(
          ctx,
          outCanvas.width,
          outCanvas.height,
          rec?.annotations || createEmptyPageAnnotations(),
          rec?.masks || [],
          params.doc.viewerPrefs,
          params.resolveImageAsset
        );
      }
      const jpegBytes = await canvasToBytes(outCanvas, 'image/jpeg', 0.9);
      renderedPages.push({
        jpegBytes,
        widthPx: outCanvas.width,
        heightPx: outCanvas.height,
      });
    } finally {
      outCanvas.width = 0;
      outCanvas.height = 0;
    }
    params.onProgress?.(p + 1, totalPages);
  }

  return buildPdfFromRenderedJpegPages(renderedPages);
}

export async function exportAnnotatedSingleImageAsPng(params: {
  doc: StudyDocumentRecord;
  annotationRecord?: DocumentAnnotationRecord;
  renderBasePage: (pageNumber: number, widthPx: number) => Promise<HTMLCanvasElement>;
  resolveImageAsset?: (assetRef: string) => CanvasImageSource | null;
  exportWidthPx?: number;
  includeAnnotations?: boolean;
}): Promise<Uint8Array> {
  const baseCanvas = await params.renderBasePage(0, params.exportWidthPx ?? 1600);
  const includeAnnotations = params.includeAnnotations ?? true;
  const outCanvas = document.createElement('canvas');
  outCanvas.width = baseCanvas.width;
  outCanvas.height = baseCanvas.height;
  try {
    const ctx = outCanvas.getContext('2d');
    if (!ctx) throw new Error('Canvas 2D context unavailable for PNG export');
    ctx.drawImage(baseCanvas, 0, 0);
    if (includeAnnotations) {
      drawAnnotationsOnCanvasContext(
        ctx,
        outCanvas.width,
        outCanvas.height,
        params.annotationRecord?.annotations || createEmptyPageAnnotations(),
        params.annotationRecord?.masks || [],
        params.doc.viewerPrefs,
        params.resolveImageAsset
      );
    }
    return await canvasToBytes(outCanvas, 'image/png', 1);
  } finally {
    outCanvas.width = 0;
    outCanvas.height = 0;
  }
}
