import {
  ANNOTATION_SCHEMA_VERSION,
  AnnotationBlendMode,
  AnnotationLineStyle,
  CanvasObjectAnnotation,
  CanvasObjectKind,
  HighlightAnnotation,
  InkPenFamily,
  InkStrokeAnnotation,
  MaskTapeBox,
  NormalizedPoint,
  NormalizedQuad,
  NormalizedRect,
  NoteAnchorType,
  PageAnnotationsPayload,
  ShapeBoxAnnotation,
  StrokeInputSource,
  TextMarkupAnnotation,
  TextMarkupKind,
  TextNoteAnnotation,
} from '../types/studyDocs';

export interface AnnotationMigrationResult {
  payload: PageAnnotationsPayload;
  warnings: string[];
  sourceVersion: number;
  didMigrate: boolean;
  quarantinedEntries: number;
}

const KNOWN_TOP_LEVEL_KEYS = new Set<string>([
  'schemaVersion',
  'highlights',
  'inkStrokes',
  'textNotes',
  'shapes',
  'textMarkups',
  'canvasObjects',
]);

function clamp(v: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, v));
}

function finiteNumberOrNull(raw: unknown): number | null {
  if (typeof raw !== 'number' || !Number.isFinite(raw)) return null;
  return raw;
}

function isRecord(raw: unknown): raw is Record<string, unknown> {
  return typeof raw === 'object' && raw !== null && !Array.isArray(raw);
}

function parsePointSafe(raw: unknown): NormalizedPoint | null {
  if (!isRecord(raw)) return null;
  const x = finiteNumberOrNull(raw.x);
  const y = finiteNumberOrNull(raw.y);
  if (x === null || y === null) return null;
  return { x: clamp(x, 0, 1), y: clamp(y, 0, 1) };
}

function parsePointsSafe(raw: unknown): NormalizedPoint[] {
  if (!Array.isArray(raw)) return [];
  const out: NormalizedPoint[] = [];
  for (const item of raw) {
    const pt = parsePointSafe(item);
    if (pt) out.push(pt);
  }
  return out;
}

function parseRectSafe(raw: unknown): NormalizedRect | null {
  if (!isRecord(raw)) return null;
  const x = finiteNumberOrNull(raw.x);
  const y = finiteNumberOrNull(raw.y);
  const width = finiteNumberOrNull(raw.width);
  const height = finiteNumberOrNull(raw.height);
  if (x === null || y === null || width === null || height === null) return null;
  return {
    x: clamp(x, 0, 1),
    y: clamp(y, 0, 1),
    width: clamp(width, 0.001, 1),
    height: clamp(height, 0.001, 1),
  };
}

function parseQuadSafe(raw: unknown): NormalizedQuad | null {
  if (!isRecord(raw)) return null;
  const p1 = parsePointSafe(raw.p1);
  const p2 = parsePointSafe(raw.p2);
  const p3 = parsePointSafe(raw.p3);
  const p4 = parsePointSafe(raw.p4);
  if (!p1 || !p2 || !p3 || !p4) return null;
  return { p1, p2, p3, p4 };
}

function parseStringList(raw: unknown): string[] {
  if (!Array.isArray(raw)) return [];
  const seen = new Set<string>();
  const out: string[] = [];
  for (const entry of raw) {
    if (typeof entry !== 'string') continue;
    const clean = entry.trim();
    if (clean && !seen.has(clean)) {
      seen.add(clean);
      out.push(clean);
    }
  }
  return out;
}

function parseInkPenFamily(raw: unknown): InkPenFamily {
  const s = typeof raw === 'string' ? raw.trim().toUpperCase() : '';
  switch (s) {
    case 'FOUNTAIN':
      return 'FOUNTAIN';
    case 'HIGHLIGHTER':
      return 'HIGHLIGHTER';
    case 'ROUND_MARKER':
      return 'ROUND_MARKER';
    case 'PENCIL':
      return 'PENCIL';
    case 'MASK_TAPE':
      return 'MASK_TAPE';
    case 'BALLPOINT':
    default:
      return 'BALLPOINT';
  }
}

function parseLineStyle(raw: unknown): AnnotationLineStyle {
  const s = typeof raw === 'string' ? raw.trim().toUpperCase() : '';
  if (s === 'DASHED') return 'DASHED';
  if (s === 'DOTTED') return 'DOTTED';
  return 'SOLID';
}

function parseBlendMode(raw: unknown): AnnotationBlendMode {
  const s = typeof raw === 'string' ? raw.trim().toUpperCase() : '';
  if (s === 'MULTIPLY') return 'MULTIPLY';
  if (s === 'SCREEN') return 'SCREEN';
  return 'NORMAL';
}

function parseInputSource(raw: unknown): StrokeInputSource {
  const s = typeof raw === 'string' ? raw.trim().toUpperCase() : '';
  if (s === 'STYLUS') return 'STYLUS';
  if (s === 'TOUCH') return 'TOUCH';
  if (s === 'MOUSE') return 'MOUSE';
  return 'UNKNOWN';
}

function parseNoteAnchorType(raw: unknown): NoteAnchorType {
  const s = typeof raw === 'string' ? raw.trim().toUpperCase() : '';
  if (s === 'RECT') return 'RECT';
  if (s === 'TEXT_SELECTION') return 'TEXT_SELECTION';
  return 'POINT';
}

function parseShapeKind(raw: unknown): ShapeBoxAnnotation['shape'] {
  const s = typeof raw === 'string' ? raw.trim().toUpperCase() : '';
  switch (s) {
    case 'AUTO':
      return 'AUTO';
    case 'CIRCLE':
      return 'CIRCLE';
    case 'TRIANGLE':
      return 'TRIANGLE';
    case 'PENTAGON':
      return 'PENTAGON';
    case 'STRAIGHT_LINE':
    case 'LINE':
      return 'STRAIGHT_LINE';
    case 'ARROW':
    case 'ARROW_LINE':
      return 'ARROW';
    case 'CURVE_LINE':
      return 'CURVE_LINE';
    case 'UNDERLINE':
      return 'UNDERLINE';
    case 'RECT':
    default:
      return 'RECT';
  }
}

function parseTextMarkupKind(raw: unknown): TextMarkupKind {
  const s = typeof raw === 'string' ? raw.trim().toUpperCase() : '';
  if (s === 'UNDERLINE') return 'UNDERLINE';
  if (s === 'STRIKETHROUGH') return 'STRIKETHROUGH';
  if (s === 'SQUIGGLY') return 'SQUIGGLY';
  return 'HIGHLIGHT';
}

function parseCanvasObjectKind(raw: unknown): CanvasObjectKind {
  const s = typeof raw === 'string' ? raw.trim().toUpperCase() : '';
  switch (s) {
    case 'STICKER':
      return 'STICKER';
    case 'IMAGE_SNIPPET':
    case 'IMAGE_OBJECT':
      return 'IMAGE_SNIPPET';
    case 'TEXT_BOX':
      return 'TEXT_BOX';
    case 'CALLOUT':
      return 'CALLOUT';
    case 'LASER_TRACE':
      return 'LASER_TRACE';
    case 'SHAPE':
    default:
      return 'SHAPE';
  }
}

function sanitizeCanvasAssetRef(raw: unknown): string {
  if (typeof raw !== 'string') return '';
  const clean = raw
    .trim()
    .replace(/[\x00-\x1f\x7f]/g, '')
    .split(/[\\/]/)
    .pop() ?? '';
  if (!clean || clean === '.' || clean === '..') return '';
  return clean.slice(0, 128);
}

function sanitizePressures(
  raw: unknown,
  pointCount: number,
  warnings: string[],
  strokeId: string
): number[] {
  if (!Array.isArray(raw) || raw.length === 0 || pointCount <= 0) return [];
  const out: number[] = [];
  let hadInvalid = false;
  const limit = Math.min(raw.length, pointCount);
  for (let i = 0; i < limit; i++) {
    const f = finiteNumberOrNull(raw[i]);
    if (f === null) {
      hadInvalid = true;
      out.push(0.5);
    } else {
      out.push(clamp(f, 0, 1));
    }
  }
  if (raw.length > pointCount || hadInvalid) {
    warnings.push(`Sanitized pressure samples for stroke '${strokeId}'.`);
  }
  return out;
}

function sanitizeTimestamps(raw: unknown, pointCount: number): number[] {
  if (!Array.isArray(raw) || raw.length === 0 || pointCount <= 0) return [];
  const out: number[] = [];
  const limit = Math.min(raw.length, pointCount);
  let last = 0;
  for (let i = 0; i < limit; i++) {
    const val = finiteNumberOrNull(raw[i]);
    const clean = val === null ? last : Math.max(0, Math.trunc(val));
    const mono = Math.max(last, clean);
    out.push(mono);
    last = mono;
  }
  return out;
}

function safeTimestamp(raw: unknown): number {
  const num = finiteNumberOrNull(raw);
  return num === null ? 0 : Math.max(0, Math.trunc(num));
}

export function migratePageAnnotations(raw: unknown): AnnotationMigrationResult {
  if (raw === null || raw === undefined) {
    return {
      payload: {
        schemaVersion: ANNOTATION_SCHEMA_VERSION,
        highlights: [],
        inkStrokes: [],
        textNotes: [],
        shapes: [],
        textMarkups: [],
        canvasObjects: [],
      },
      warnings: [],
      sourceVersion: ANNOTATION_SCHEMA_VERSION,
      didMigrate: false,
      quarantinedEntries: 0,
    };
  }

  if (typeof raw === 'string') {
    return migratePageAnnotationsJson(raw);
  }

  if (!isRecord(raw)) {
    return {
      payload: {
        schemaVersion: ANNOTATION_SCHEMA_VERSION,
        highlights: [],
        inkStrokes: [],
        textNotes: [],
        shapes: [],
        textMarkups: [],
        canvasObjects: [],
      },
      warnings: ['Malformed annotation payload structure quarantined safely.'],
      sourceVersion: 0,
      didMigrate: true,
      quarantinedEntries: 1,
    };
  }

  const warnings: string[] = [];
  let quarantined = 0;

  const hasExplicitVersion = 'schemaVersion' in raw && typeof raw.schemaVersion === 'number' && Number.isFinite(raw.schemaVersion);
  const sourceVersion = hasExplicitVersion ? Math.max(0, Math.trunc(raw.schemaVersion as number)) : 0;
  const upgradedFromLegacy = sourceVersion < ANNOTATION_SCHEMA_VERSION;

  // 1. Highlights
  const highlights: HighlightAnnotation[] = [];
  if (Array.isArray(raw.highlights)) {
    raw.highlights.forEach((item, i) => {
      if (!isRecord(item)) {
        quarantined++;
        warnings.push(`Quarantined malformed highlight at index ${i}.`);
        return;
      }
      const id = typeof item.id === 'string' && item.id.trim() ? item.id.trim() : `hl_${i}`;
      const kind: HighlightAnnotation['kind'] =
        typeof item.kind === 'string' && item.kind.trim().toUpperCase() === 'FREEHAND' ? 'FREEHAND' : 'BOX';
      const colorHex = typeof item.colorHex === 'string' && item.colorHex.trim() ? item.colorHex.trim() : '#FACC15';
      const opacity = clamp(finiteNumberOrNull(item.opacity) ?? 0.34, 0.1, 0.7);
      const rect = parseRectSafe(item.rect) ?? undefined;
      const points = parsePointsSafe(item.points);
      const strokeWidthNorm = clamp(finiteNumberOrNull(item.strokeWidthNorm) ?? 0.025, 0.005, 0.1);
      const createdAt = safeTimestamp(item.createdAt);
      if (rect || points.length > 0) {
        highlights.push({
          id,
          kind,
          colorHex,
          opacity,
          rect,
          points: points.length > 0 ? points : undefined,
          strokeWidthNorm,
          createdAt,
        });
      } else {
        quarantined++;
        warnings.push(`Quarantined highlight '${id}' missing valid geometry.`);
      }
    });
  }

  // 2. Ink strokes
  const inkStrokes: InkStrokeAnnotation[] = [];
  if (Array.isArray(raw.inkStrokes)) {
    raw.inkStrokes.forEach((item, i) => {
      if (!isRecord(item)) {
        quarantined++;
        warnings.push(`Quarantined malformed ink stroke at index ${i}.`);
        return;
      }
      const id = typeof item.id === 'string' && item.id.trim() ? item.id.trim() : `ink_${i}`;
      const points = parsePointsSafe(item.points);
      if (points.length === 0) {
        quarantined++;
        warnings.push(`Quarantined ink stroke '${id}' with no valid points.`);
        return;
      }
      const strokeWidthNorm = clamp(finiteNumberOrNull(item.strokeWidthNorm) ?? 0.004, 0.001, 0.06);
      const opacity = clamp(finiteNumberOrNull(item.opacity) ?? 1.0, 0.05, 1.0);
      const pressures = sanitizePressures(item.pressures, points.length, warnings, id);
      const timestampsMs = sanitizeTimestamps(item.timestampsMs, points.length);
      inkStrokes.push({
        id,
        colorHex: typeof item.colorHex === 'string' && item.colorHex.trim() ? item.colorHex.trim() : '#0F766E',
        strokeWidthNorm,
        points,
        createdAt: safeTimestamp(item.createdAt),
        penFamily: parseInkPenFamily(item.penFamily),
        opacity,
        lineStyle: parseLineStyle(item.lineStyle),
        blendMode: parseBlendMode(item.blendMode),
        inputSource: parseInputSource(item.inputSource),
        pressureSensitivityEnabled:
          typeof item.pressureSensitivityEnabled === 'boolean' ? item.pressureSensitivityEnabled : pressures.length > 0,
        straightLineEnabled: typeof item.straightLineEnabled === 'boolean' ? item.straightLineEnabled : false,
        ...(pressures.length > 0 ? { pressures } : {}),
        ...(timestampsMs.length > 0 ? { timestampsMs } : {}),
      });
    });
  }

  // 3. Text notes
  const textNotes: TextNoteAnnotation[] = [];
  if (Array.isArray(raw.textNotes)) {
    raw.textNotes.forEach((item, i) => {
      if (!isRecord(item)) {
        quarantined++;
        warnings.push(`Quarantined malformed text note at index ${i}.`);
        return;
      }
      const id = typeof item.id === 'string' && item.id.trim() ? item.id.trim() : `note_${i}`;
      const position = parsePointSafe(item.position);
      if (!position) {
        quarantined++;
        warnings.push(`Quarantined text note '${id}' missing valid coordinates.`);
        return;
      }
      const anchorRect = parseRectSafe(item.anchorRect) ?? undefined;
      const topicTags = parseStringList(item.topicTags);
      const backlinks = parseStringList(item.backlinks);
      const audioCueIds = parseStringList(item.audioCueIds);
      const zIdx = finiteNumberOrNull(item.zIndex);
      textNotes.push({
        id,
        position,
        text: typeof item.text === 'string' ? item.text : '',
        colorHex: typeof item.colorHex === 'string' && item.colorHex.trim() ? item.colorHex.trim() : '#FEF08A',
        createdAt: safeTimestamp(item.createdAt),
        anchorType: parseNoteAnchorType(item.anchorType),
        ...(anchorRect ? { anchorRect } : {}),
        ...(topicTags.length > 0 ? { topicTags } : {}),
        ...(backlinks.length > 0 ? { backlinks } : {}),
        ...(audioCueIds.length > 0 ? { audioCueIds } : {}),
        ...(item.isMinimized === true ? { isMinimized: true } : {}),
        ...(zIdx !== null && zIdx !== 0 ? { zIndex: Math.trunc(zIdx) } : {}),
      });
    });
  }

  // 4. Shapes
  const shapes: ShapeBoxAnnotation[] = [];
  if (Array.isArray(raw.shapes)) {
    raw.shapes.forEach((item, i) => {
      if (!isRecord(item)) {
        quarantined++;
        warnings.push(`Quarantined malformed shape at index ${i}.`);
        return;
      }
      const id = typeof item.id === 'string' && item.id.trim() ? item.id.trim() : `sh_${i}`;
      const rect = parseRectSafe(item.rect);
      if (!rect) {
        quarantined++;
        warnings.push(`Quarantined shape '${id}' with invalid rect.`);
        return;
      }
      const start = parsePointSafe(item.start) ?? undefined;
      const end = parsePointSafe(item.end) ?? undefined;
      const fillColorHex =
        typeof item.fillColorHex === 'string' && item.fillColorHex.trim()
          ? item.fillColorHex.trim()
          : undefined;
      const rawOpacity = finiteNumberOrNull(item.opacity);
      const rawLineStyle = typeof item.lineStyle === 'string' ? parseLineStyle(item.lineStyle) : undefined;
      const points = parsePointsSafe(item.points);
      shapes.push({
        id,
        shape: parseShapeKind(item.shape),
        rect,
        ...(start ? { start } : {}),
        ...(end ? { end } : {}),
        colorHex: typeof item.colorHex === 'string' && item.colorHex.trim() ? item.colorHex.trim() : '#0284C7',
        strokeWidthNorm: clamp(finiteNumberOrNull(item.strokeWidthNorm) ?? 0.004, 0.001, 0.06),
        createdAt: safeTimestamp(item.createdAt),
        ...(fillColorHex ? { fillColorHex } : {}),
        ...(rawOpacity !== null ? { opacity: clamp(rawOpacity, 0.05, 1.0) } : {}),
        ...(rawLineStyle && rawLineStyle !== 'SOLID' ? { lineStyle: rawLineStyle } : {}),
        ...(points.length > 0 ? { points } : {}),
      });
    });
  }

  // 5. Text markups
  const textMarkups: TextMarkupAnnotation[] = [];
  if (Array.isArray(raw.textMarkups)) {
    raw.textMarkups.forEach((item, i) => {
      if (!isRecord(item)) {
        quarantined++;
        warnings.push(`Quarantined malformed text markup at index ${i}.`);
        return;
      }
      const id = typeof item.id === 'string' && item.id.trim() ? item.id.trim() : `tm_${i}`;
      const quads: NormalizedQuad[] = [];
      if (Array.isArray(item.quads)) {
        for (const q of item.quads) {
          const parsed = parseQuadSafe(q);
          if (parsed) quads.push(parsed);
        }
      }
      const rect = parseRectSafe(item.rect) ?? undefined;
      if (quads.length === 0 && !rect) {
        quarantined++;
        warnings.push(`Quarantined text markup '${id}' missing quads and rect.`);
        return;
      }
      textMarkups.push({
        id,
        kind: parseTextMarkupKind(item.kind),
        colorHex: typeof item.colorHex === 'string' && item.colorHex.trim() ? item.colorHex.trim() : '#FACC15',
        opacity: clamp(finiteNumberOrNull(item.opacity) ?? 0.34, 0.1, 1.0),
        quads,
        ...(rect ? { rect } : {}),
        strokeWidthNorm: clamp(finiteNumberOrNull(item.strokeWidthNorm) ?? 0.004, 0.001, 0.06),
        createdAt: safeTimestamp(item.createdAt),
      });
    });
  }

  // 6. Extensible canvas objects
  const canvasObjects: CanvasObjectAnnotation[] = [];
  if (Array.isArray(raw.canvasObjects)) {
    raw.canvasObjects.forEach((item, i) => {
      if (!isRecord(item)) {
        quarantined++;
        warnings.push(`Quarantined malformed canvas object at index ${i}.`);
        return;
      }
      const id = typeof item.id === 'string' && item.id.trim() ? item.id.trim() : `obj_${i}`;
      const rect = parseRectSafe(item.rect);
      if (!rect) {
        quarantined++;
        warnings.push(`Quarantined canvas object '${id}' with invalid rect.`);
        return;
      }
      const points = parsePointsSafe(item.points);
      const metadata: Record<string, string> = {};
      if (isRecord(item.metadata)) {
        for (const [k, v] of Object.entries(item.metadata)) {
          if (typeof v === 'string') metadata[k] = v;
          else if (v !== undefined && v !== null) metadata[k] = String(v);
        }
      }
      const fillColorHex =
        typeof item.fillColorHex === 'string' && item.fillColorHex.trim()
          ? item.fillColorHex.trim()
          : undefined;
      const rot = finiteNumberOrNull(item.rotationDeg) ?? 0;
      const zIdx = finiteNumberOrNull(item.zIndex);
      const cleanAssetRef = sanitizeCanvasAssetRef(item.assetRef);
      canvasObjects.push({
        id,
        kind: parseCanvasObjectKind(item.kind),
        rect,
        ...(points.length > 0 ? { points } : {}),
        colorHex: typeof item.colorHex === 'string' && item.colorHex.trim() ? item.colorHex.trim() : '#0284C7',
        ...(fillColorHex ? { fillColorHex } : {}),
        strokeWidthNorm: clamp(finiteNumberOrNull(item.strokeWidthNorm) ?? 0.004, 0.001, 0.06),
        opacity: clamp(finiteNumberOrNull(item.opacity) ?? 1.0, 0.05, 1.0),
        lineStyle: parseLineStyle(item.lineStyle),
        ...(typeof item.text === 'string' && item.text ? { text: item.text } : {}),
        ...(typeof item.label === 'string' && item.label ? { label: item.label } : {}),
        ...(cleanAssetRef ? { assetRef: cleanAssetRef } : {}),
        ...(rot !== 0 ? { rotationDeg: clamp(rot, -360, 360) } : {}),
        ...(zIdx !== null && zIdx !== 0 ? { zIndex: Math.trunc(zIdx) } : {}),
        ...(Object.keys(metadata).length > 0 ? { metadata } : {}),
        createdAt: safeTimestamp(item.createdAt),
      });
    });
  }

  // 7. Unknown top-level future extension fields (preserved verbatim + merged with unknownExtensions container)
  const unknownExtensions: Record<string, unknown> = {};
  if (isRecord(raw.unknownExtensions)) {
    for (const [k, v] of Object.entries(raw.unknownExtensions)) {
      if (!KNOWN_TOP_LEVEL_KEYS.has(k) && k !== 'unknownExtensions' && v !== undefined) {
        unknownExtensions[k] = JSON.parse(JSON.stringify(v));
      }
    }
  }
  for (const [k, v] of Object.entries(raw)) {
    if (!KNOWN_TOP_LEVEL_KEYS.has(k) && k !== 'unknownExtensions' && v !== undefined) {
      unknownExtensions[k] = JSON.parse(JSON.stringify(v));
    }
  }

  return {
    payload: {
      schemaVersion: ANNOTATION_SCHEMA_VERSION,
      highlights,
      inkStrokes,
      textNotes,
      shapes,
      textMarkups,
      canvasObjects,
      ...(Object.keys(unknownExtensions).length > 0 ? { unknownExtensions } : {}),
    },
    warnings,
    sourceVersion,
    didMigrate: upgradedFromLegacy || quarantined > 0,
    quarantinedEntries: quarantined,
  };
}

export function migratePageAnnotationsJson(rawJson: string | null | undefined): AnnotationMigrationResult {
  const trimmed = (rawJson ?? '').trim();
  if (!trimmed || trimmed === '{}') {
    return migratePageAnnotations(null);
  }
  try {
    const parsed = JSON.parse(trimmed);
    return migratePageAnnotations(parsed);
  } catch {
    return {
      payload: {
        schemaVersion: ANNOTATION_SCHEMA_VERSION,
        highlights: [],
        inkStrokes: [],
        textNotes: [],
        shapes: [],
        textMarkups: [],
        canvasObjects: [],
      },
      warnings: ['Malformed annotation payload JSON quarantined safely.'],
      sourceVersion: 0,
      didMigrate: true,
      quarantinedEntries: 1,
    };
  }
}

export function normalizePageAnnotations(raw: unknown): PageAnnotationsPayload {
  return migratePageAnnotations(raw).payload;
}

/**
 * Serializes a PageAnnotationsPayload into canonical wire JSON object format
 * matching AnnotationSchemaMigrator.kt (promoting unknownExtensions back to top-level keys).
 */
export function serializePageAnnotations(payload: PageAnnotationsPayload): Record<string, unknown> {
  const normalized = normalizePageAnnotations(payload);
  const out: Record<string, unknown> = {
    schemaVersion: ANNOTATION_SCHEMA_VERSION,
    highlights: normalized.highlights,
    inkStrokes: normalized.inkStrokes,
    textNotes: normalized.textNotes,
    shapes: normalized.shapes,
    textMarkups: normalized.textMarkups ?? [],
    canvasObjects: normalized.canvasObjects ?? [],
  };
  if (normalized.unknownExtensions) {
    for (const [k, v] of Object.entries(normalized.unknownExtensions)) {
      if (!KNOWN_TOP_LEVEL_KEYS.has(k) && k !== 'unknownExtensions') {
        out[k] = v;
      }
    }
  }
  return out;
}

export function migrateMasksArray(raw: unknown): {
  masks: MaskTapeBox[];
  quarantinedEntries: number;
  warnings: string[];
} {
  let list: unknown[] = [];
  if (typeof raw === 'string') {
    const trimmed = raw.trim();
    if (!trimmed) return { masks: [], quarantinedEntries: 0, warnings: [] };
    try {
      const parsed = JSON.parse(trimmed);
      if (Array.isArray(parsed)) list = parsed;
      else return { masks: [], quarantinedEntries: 1, warnings: ['Malformed masks JSON quarantined safely.'] };
    } catch {
      return { masks: [], quarantinedEntries: 1, warnings: ['Malformed masks JSON quarantined safely.'] };
    }
  } else if (Array.isArray(raw)) {
    list = raw;
  } else {
    return { masks: [], quarantinedEntries: 0, warnings: [] };
  }

  const masks: MaskTapeBox[] = [];
  const warnings: string[] = [];
  let quarantinedEntries = 0;

  list.forEach((item, i) => {
    if (!isRecord(item)) {
      quarantinedEntries++;
      warnings.push(`Quarantined malformed mask at index ${i}.`);
      return;
    }
    const id = typeof item.id === 'string' && item.id.trim() ? item.id.trim() : `mask_${i}`;
    const rect = parseRectSafe(item.rect);
    if (!rect) {
      quarantinedEntries++;
      warnings.push(`Quarantined mask '${id}' with invalid rect.`);
      return;
    }
    masks.push({
      id,
      rect,
      label: typeof item.label === 'string' ? item.label : '',
      colorHex: typeof item.colorHex === 'string' && item.colorHex.trim() ? item.colorHex.trim() : '#0F172A',
      isRevealed: Boolean(item.isRevealed),
      createdAt: safeTimestamp(item.createdAt),
    });
  });

  return { masks, quarantinedEntries, warnings };
}
