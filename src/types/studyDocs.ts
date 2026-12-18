export type StudyDocMimeType = 'application/pdf' | 'image/png' | 'image/jpeg' | 'image/webp';

export type AnnotationLayerId = 'HIGHLIGHTS' | 'INK_NOTES' | 'STUDY_MASKS';

export type StudioTool =
  | 'PAN_ZOOM'
  | 'HIGHLIGHT'
  | 'INK'
  | 'TEXT_NOTE'
  | 'SHAPE_BOX'
  | 'MASK_TAPE'
  | 'ERASER'
  | 'OCR_CROP'
  | 'LASSO'
  | 'STICKER'
  | 'TEXT_BOX'
  | 'GLOW_PEN'
  | 'IMAGE';

export type ShapeKind =
  | 'AUTO'
  | 'CIRCLE'
  | 'TRIANGLE'
  | 'RECT'
  | 'PENTAGON'
  | 'STRAIGHT_LINE'
  | 'ARROW'
  | 'CURVE_LINE'
  | 'UNDERLINE';

export interface NormalizedPoint {
  x: number; // [0..1]
  y: number; // [0..1]
}

export interface NormalizedRect {
  x: number; // [0..1]
  y: number; // [0..1]
  width: number; // [0..1]
  height: number; // [0..1]
}

export interface HighlightAnnotation {
  id: string;
  kind: 'BOX' | 'FREEHAND';
  colorHex: string;
  opacity: number;
  rect?: NormalizedRect;
  points?: NormalizedPoint[];
  strokeWidthNorm?: number;
  createdAt: number;
}

export const ANNOTATION_SCHEMA_VERSION = 2;

export type TextMarkupKind = 'HIGHLIGHT' | 'UNDERLINE' | 'STRIKETHROUGH' | 'SQUIGGLY';

export interface NormalizedQuad {
  p1: NormalizedPoint;
  p2: NormalizedPoint;
  p3: NormalizedPoint;
  p4: NormalizedPoint;
}

export interface TextMarkupAnnotation {
  id: string;
  kind: TextMarkupKind;
  colorHex: string;
  opacity: number;
  quads: NormalizedQuad[];
  rect?: NormalizedRect;
  strokeWidthNorm: number;
  createdAt: number;
}

export type InkPenFamily =
  | 'BALLPOINT'
  | 'FOUNTAIN'
  | 'HIGHLIGHTER'
  | 'ROUND_MARKER'
  | 'PENCIL'
  | 'MASK_TAPE';

export type AnnotationLineStyle = 'SOLID' | 'DASHED' | 'DOTTED';
export type AnnotationBlendMode = 'NORMAL' | 'MULTIPLY' | 'SCREEN';
export type StrokeInputSource = 'STYLUS' | 'TOUCH' | 'MOUSE' | 'UNKNOWN';
export type NoteAnchorType = 'POINT' | 'RECT' | 'TEXT_SELECTION';
export type CanvasObjectKind =
  | 'SHAPE'
  | 'STICKER'
  | 'IMAGE_SNIPPET'
  | 'TEXT_BOX'
  | 'CALLOUT'
  | 'LASER_TRACE';

export interface InkStrokeAnnotation {
  id: string;
  colorHex: string;
  strokeWidthNorm: number;
  points: NormalizedPoint[];
  createdAt: number;
  penFamily?: InkPenFamily;
  opacity?: number;
  lineStyle?: AnnotationLineStyle;
  blendMode?: AnnotationBlendMode;
  inputSource?: StrokeInputSource;
  pressureSensitivityEnabled?: boolean;
  straightLineEnabled?: boolean;
  pressures?: number[];
  timestampsMs?: number[];
}

export interface TextNoteAnnotation {
  id: string;
  position: NormalizedPoint;
  text: string;
  colorHex: string;
  createdAt: number;
  anchorType?: NoteAnchorType;
  anchorRect?: NormalizedRect;
  topicTags?: string[];
  backlinks?: string[];
  audioCueIds?: string[];
  isMinimized?: boolean;
  zIndex?: number;
}

export interface ShapeBoxAnnotation {
  id: string;
  shape: ShapeKind;
  rect: NormalizedRect;
  start?: NormalizedPoint;
  end?: NormalizedPoint;
  colorHex: string;
  strokeWidthNorm: number;
  createdAt: number;
  fillColorHex?: string;
  opacity?: number;
  lineStyle?: AnnotationLineStyle;
  points?: NormalizedPoint[];
}

export interface CanvasObjectAnnotation {
  id: string;
  kind: CanvasObjectKind;
  rect: NormalizedRect;
  points?: NormalizedPoint[];
  colorHex: string;
  fillColorHex?: string;
  strokeWidthNorm: number;
  opacity: number;
  lineStyle: AnnotationLineStyle;
  text?: string;
  label?: string;
  assetRef?: string;
  rotationDeg?: number;
  zIndex?: number;
  metadata?: Record<string, string>;
  createdAt: number;
}

export interface MaskTapeBox {
  id: string;
  rect: NormalizedRect;
  label: string;
  colorHex: string;
  isRevealed: boolean;
  createdAt: number;
}

export interface LayerVisibilityPrefs {
  highlights: boolean;
  ink: boolean;
  textNotes: boolean;
  shapes: boolean;
  masks: boolean;
  /** Legacy Phase 1 combined flag preserved only for Vault deserialization migration */
  inkAndNotes?: boolean;
}

export interface CoverSheetState {
  enabled: boolean;
  orientation: 'HORIZONTAL' | 'VERTICAL';
  fraction: number; // [0.1..0.9]
  opacity: number; // [0.75..1.0]
}

export interface StudyDocBookmarkEntry {
  page: number;
  label: string;
  createdAt?: number;
}

export type PageIndexStatus =
  | 'NOT_INDEXED'
  | 'INDEXED_NATIVE'
  | 'INDEXED_OCR'
  | 'NO_SELECTABLE_TEXT'
  | 'FAILED';

export type StudyDocSearchScope =
  | 'CURRENT_PAGE'
  | 'CURRENT_DOCUMENT'
  | 'PAGE_RANGE'
  | 'ALL_OPEN_TABS'
  | 'ENTIRE_LIBRARY';

export type StudyDocSearchSource = 'NATIVE' | 'OCR' | 'NOTE' | 'BOOKMARK';

export interface SearchSnippetHighlight {
  start: number;
  endExclusive: number;
}

export interface StudyDocSearchFilters {
  scope: StudyDocSearchScope;
  pageRangeStart: number;
  pageRangeEnd: number;
  exactPhrase: boolean;
  wholeWord: boolean;
  caseSensitive: boolean;
  sources: StudyDocSearchSource[];
}

export interface PageSearchIndexRecord {
  id: string; // `${documentId}:${pageNumber}`
  documentId: string;
  pageNumber: number; // 0-indexed
  textContent: string;
  sourceType: 'NATIVE' | 'OCR' | 'NONE';
  status: PageIndexStatus;
  updatedAt: number;
}

export interface StudyDocIndexSummary {
  documentId: string;
  totalPages: number;
  indexedNativePages: number;
  indexedOcrPages: number;
  noSelectableTextPages: number;
  failedPages: number;
  notIndexedPages: number;
  isIndexing: boolean;
  isPaused: boolean;
}

export type BookmarkImportance = 'LOW' | 'NORMAL' | 'HIGH' | 'CRITICAL';

export interface HierarchicalBookmark {
  id: string;
  documentId: string;
  parentId: string | null;
  isFolder: boolean;
  pageNumber: number; // 0-indexed
  title: string;
  description: string;
  category: string;
  colorHex: string;
  importance: BookmarkImportance;
  anchorSnippet: string;
  anchorRect?: NormalizedRect | null;
  sortOrder: number;
  createdAt: number;
  updatedAt: number;
}

export interface StudyDocSearchMatch {
  pageNumber: number;
  source: 'PDF' | 'Note' | 'Native' | 'OCR' | 'Bookmark';
  snippet: string;
  documentId?: string;
  documentTitle?: string;
  sourceKind?: StudyDocSearchSource;
  matchCount?: number;
  highlightRanges?: SearchSnippetHighlight[];
}

export function createDefaultSearchFilters(totalPages = 1): StudyDocSearchFilters {
  return {
    scope: 'CURRENT_DOCUMENT',
    pageRangeStart: 1,
    pageRangeEnd: Math.max(1, totalPages),
    exactPhrase: false,
    wholeWord: false,
    caseSensitive: false,
    sources: ['NATIVE', 'OCR', 'NOTE', 'BOOKMARK'],
  };
}

export type ReadingMode = 'CONTINUOUS' | 'SINGLE_PAGE' | 'TWO_PAGE';
export type ZoomMode = 'FIT_WIDTH' | 'FIT_PAGE' | 'ACTUAL_100' | 'CUSTOM';
export type ReadingAppearance = 'LIGHT' | 'DARK' | 'SEPIA' | 'PAPER';
export type ImportPolicyPreset = 'STANDARD' | 'LARGE' | 'ADVANCED' | 'CUSTOM';

// [DEPRECATED 2026-12-13] Reason: Monthly Budget removed from schema/UI/logic; retain per-file ImportPolicyPreset and customPerFileLimitBytes only. Restore if: monthly quota tracking returns.
export interface ImportQuotaState {
  policyPreset: ImportPolicyPreset;
  customPerFileLimitBytes: number;
}

export type LimitExceededReason =
  | 'PER_FILE_CAP'
  | 'INSUFFICIENT_STORAGE';

export interface LimitExceededDetails {
  fileName: string;
  fileSizeBytes: number;
  configuredCapBytes: number;
  availableStorageBytes: number | null;
  reason: LimitExceededReason;
  explanation: string;
  canOneTimeOverride: boolean;
}

export interface ReadingRulerState {
  enabled: boolean;
  yNorm: number; // [0.02..0.90]
  heightNorm: number; // [0.03..0.25]
  opacity: number; // [0.10..0.55]
}

/** Share of page width/height dimmed as margin on each side by Crop Margin Preview (4D-1). */
export const CROP_MARGIN_FRACTION = 0.07;

export interface DocumentOutlineNode {
  id: string;
  title: string;
  pageNumber: number; // 0-indexed
  level: number;
  isCustom: boolean;
  children?: DocumentOutlineNode[];
}

export interface PdfLinkHitbox {
  rect: NormalizedRect;
  kind: 'GOTO' | 'URI';
  pageNumber?: number;
  uri?: string;
  label?: string;
}

export interface ReadingHistoryEntry {
  id: string;
  documentId: string;
  documentTitle: string;
  pageNumber: number; // 0-indexed
  visitedAt: number;
}

export interface TwoPageSpreadPair {
  leftPage: number;
  rightPage: number | null;
}

export interface DocumentViewerPrefs {
  showAllAnnotations: boolean;
  layerVisibility: LayerVisibilityPrefs;
  coverSheet: CoverSheetState;
  highestPageReached?: number;
  readingMode?: ReadingMode;
  zoomMode?: ZoomMode;
  zoomScale?: number;
  readingAppearance?: ReadingAppearance;
  brightness?: number;
  contrast?: number;
  pageRotations?: Record<number, number>;
  readingRuler?: ReadingRulerState;
  /** Visual-only margin guide (4D-1). Off by default; saved per document. */
  cropMarginPreview?: boolean;
  customOutline?: DocumentOutlineNode[];
}

export function createDefaultDocumentViewerPrefs(): DocumentViewerPrefs {
  return {
    showAllAnnotations: true,
    layerVisibility: {
      highlights: true,
      ink: true,
      textNotes: true,
      shapes: true,
      masks: true,
    },
    coverSheet: {
      enabled: false,
      orientation: 'HORIZONTAL',
      fraction: 0.45,
      opacity: 0.96,
    },
    highestPageReached: 0,
    readingMode: 'CONTINUOUS',
    zoomMode: 'FIT_WIDTH',
    zoomScale: 1.0,
    readingAppearance: 'LIGHT',
    brightness: 1.0,
    contrast: 1.0,
    pageRotations: {},
    readingRuler: {
      enabled: false,
      yNorm: 0.42,
      heightNorm: 0.08,
      opacity: 0.24,
    },
    cropMarginPreview: false,
    customOutline: [],
  };
}

export function normalizeRotationDegrees(deg: unknown): number {
  const num = Number(deg);
  if (!Number.isFinite(num)) return 0;
  const mod = ((Math.trunc(num) % 360) + 360) % 360;
  return mod === 90 || mod === 180 || mod === 270 ? mod : 0;
}

function normalizeOutlineNodes(raw: unknown): DocumentOutlineNode[] {
  if (!Array.isArray(raw)) return [];
  return raw
    .filter((n): n is Record<string, unknown> => Boolean(n && typeof n === 'object'))
    .map((n, idx) => ({
      id: typeof n.id === 'string' && n.id.trim() ? n.id.trim() : `outline_${idx}`,
      title:
        typeof n.title === 'string' && n.title.trim() ? n.title.trim() : `Section ${idx + 1}`,
      pageNumber: Math.max(0, Math.trunc(Number(n.pageNumber) || 0)),
      level: Math.min(6, Math.max(0, Math.trunc(Number(n.level) || 0))),
      isCustom: typeof n.isCustom === 'boolean' ? n.isCustom : true,
      children: normalizeOutlineNodes(n.children),
    }));
}

export function normalizeDocumentViewerPrefs(
  raw?: Partial<DocumentViewerPrefs> | null
): DocumentViewerPrefs {
  const def = createDefaultDocumentViewerPrefs();
  if (!raw || typeof raw !== 'object') return def;
  const rawLayer = (raw.layerVisibility || {}) as Partial<LayerVisibilityPrefs>;
  const legacyInkNotes =
    typeof rawLayer.inkAndNotes === 'boolean' ? rawLayer.inkAndNotes : undefined;
  const rawCover = (raw.coverSheet || {}) as Partial<CoverSheetState>;
  const fracNum = Number(rawCover.fraction);
  const opNum = Number(rawCover.opacity);
  const highestRaw = Number(raw.highestPageReached);

  const readingMode: ReadingMode =
    raw.readingMode === 'SINGLE_PAGE' || raw.readingMode === 'TWO_PAGE'
      ? raw.readingMode
      : 'CONTINUOUS';
  const zoomMode: ZoomMode =
    raw.zoomMode === 'FIT_PAGE' || raw.zoomMode === 'ACTUAL_100' || raw.zoomMode === 'CUSTOM'
      ? raw.zoomMode
      : 'FIT_WIDTH';
  const zoomNum = Number(raw.zoomScale);
  const readingAppearance: ReadingAppearance =
    raw.readingAppearance === 'DARK' ||
    raw.readingAppearance === 'SEPIA' ||
    raw.readingAppearance === 'PAPER'
      ? raw.readingAppearance
      : 'LIGHT';
  const brightNum = Number(raw.brightness);
  const contrastNum = Number(raw.contrast);

  const pageRotations: Record<number, number> = {};
  if (raw.pageRotations && typeof raw.pageRotations === 'object') {
    for (const [k, v] of Object.entries(raw.pageRotations)) {
      const idx = Number(k);
      const deg = normalizeRotationDegrees(v);
      if (Number.isInteger(idx) && idx >= 0 && deg !== 0) {
        pageRotations[idx] = deg;
      }
    }
  }

  const rawRuler = (raw.readingRuler || {}) as Partial<ReadingRulerState>;
  const rY = Number(rawRuler.yNorm);
  const rH = Number(rawRuler.heightNorm);
  const rO = Number(rawRuler.opacity);

  return {
    showAllAnnotations:
      typeof raw.showAllAnnotations === 'boolean' ? raw.showAllAnnotations : def.showAllAnnotations,
    layerVisibility: {
      highlights:
        typeof rawLayer.highlights === 'boolean'
          ? rawLayer.highlights
          : def.layerVisibility.highlights,
      ink:
        typeof rawLayer.ink === 'boolean'
          ? rawLayer.ink
          : legacyInkNotes ?? def.layerVisibility.ink,
      textNotes:
        typeof rawLayer.textNotes === 'boolean'
          ? rawLayer.textNotes
          : legacyInkNotes ?? def.layerVisibility.textNotes,
      shapes:
        typeof rawLayer.shapes === 'boolean'
          ? rawLayer.shapes
          : legacyInkNotes ?? def.layerVisibility.shapes,
      masks: typeof rawLayer.masks === 'boolean' ? rawLayer.masks : def.layerVisibility.masks,
    },
    coverSheet: {
      enabled: typeof rawCover.enabled === 'boolean' ? rawCover.enabled : def.coverSheet.enabled,
      orientation: rawCover.orientation === 'VERTICAL' ? 'VERTICAL' : 'HORIZONTAL',
      fraction: Number.isFinite(fracNum) ? Math.min(0.9, Math.max(0.1, fracNum)) : def.coverSheet.fraction,
      opacity: Number.isFinite(opNum) ? Math.min(1.0, Math.max(0.75, opNum)) : def.coverSheet.opacity,
    },
    highestPageReached: Number.isFinite(highestRaw) ? Math.max(0, Math.trunc(highestRaw)) : 0,
    readingMode,
    zoomMode,
    zoomScale: Number.isFinite(zoomNum) ? Math.min(4.0, Math.max(0.5, zoomNum)) : 1.0,
    readingAppearance,
    brightness: Number.isFinite(brightNum) ? Math.min(1.4, Math.max(0.65, brightNum)) : 1.0,
    contrast: Number.isFinite(contrastNum) ? Math.min(1.4, Math.max(0.65, contrastNum)) : 1.0,
    pageRotations,
    readingRuler: {
      enabled: typeof rawRuler.enabled === 'boolean' ? rawRuler.enabled : false,
      yNorm: Number.isFinite(rY) ? Math.min(0.9, Math.max(0.02, rY)) : 0.42,
      heightNorm: Number.isFinite(rH) ? Math.min(0.25, Math.max(0.03, rH)) : 0.08,
      opacity: Number.isFinite(rO) ? Math.min(0.55, Math.max(0.1, rO)) : 0.24,
    },
    cropMarginPreview: raw.cropMarginPreview === true,
    customOutline: normalizeOutlineNodes(raw.customOutline),
  };
}

export function rotateNormPoint(pt: NormalizedPoint, rotationDeg: number): NormalizedPoint {
  const x = Math.min(1, Math.max(0, pt.x));
  const y = Math.min(1, Math.max(0, pt.y));
  switch (normalizeRotationDegrees(rotationDeg)) {
    case 90:
      return { x: 1 - y, y: x };
    case 180:
      return { x: 1 - x, y: 1 - y };
    case 270:
      return { x: y, y: 1 - x };
    default:
      return { x, y };
  }
}

export function unrotateNormPoint(pt: NormalizedPoint, rotationDeg: number): NormalizedPoint {
  const x = Math.min(1, Math.max(0, pt.x));
  const y = Math.min(1, Math.max(0, pt.y));
  switch (normalizeRotationDegrees(rotationDeg)) {
    case 90:
      return { x: y, y: 1 - x };
    case 180:
      return { x: 1 - x, y: 1 - y };
    case 270:
      return { x: 1 - y, y: x };
    default:
      return { x, y };
  }
}

export function rotateNormRect(rect: NormalizedRect, rotationDeg: number): NormalizedRect {
  if (normalizeRotationDegrees(rotationDeg) === 0) return rect;
  const p1 = rotateNormPoint({ x: rect.x, y: rect.y }, rotationDeg);
  const p2 = rotateNormPoint({ x: rect.x + rect.width, y: rect.y + rect.height }, rotationDeg);
  const x1 = Math.min(p1.x, p2.x);
  const y1 = Math.min(p1.y, p2.y);
  const x2 = Math.max(p1.x, p2.x);
  const y2 = Math.max(p1.y, p2.y);
  return {
    x: x1,
    y: y1,
    width: Math.max(0.002, x2 - x1),
    height: Math.max(0.002, y2 - y1),
  };
}

export function getTwoPageSpreadPairs(
  pageCount: number,
  firstPageAlone = true
): TwoPageSpreadPair[] {
  const count = Math.max(0, Math.trunc(pageCount));
  if (count <= 0) return [];
  if (!firstPageAlone) {
    const pairs: TwoPageSpreadPair[] = [];
    for (let i = 0; i < count; i += 2) {
      pairs.push({
        leftPage: i,
        rightPage: i + 1 < count ? i + 1 : null,
      });
    }
    return pairs;
  }
  const pairs: TwoPageSpreadPair[] = [{ leftPage: 0, rightPage: null }];
  for (let i = 1; i < count; i += 2) {
    pairs.push({
      leftPage: i,
      rightPage: i + 1 < count ? i + 1 : null,
    });
  }
  return pairs;
}

export function parseDirectPageInput(
  rawInput: string,
  totalPages: number
): { valid: true; pageIndex: number } | { valid: false; reason: string } {
  if (totalPages <= 0) {
    return { valid: false, reason: 'Document has no readable pages.' };
  }
  const trimmed = String(rawInput || '').trim();
  if (!trimmed) {
    return { valid: false, reason: `Enter a page number (1-${totalPages}).` };
  }
  if (!/^\d+$/.test(trimmed)) {
    return { valid: false, reason: `Enter numbers only (1-${totalPages}).` };
  }
  const num = Number.parseInt(trimmed, 10);
  if (!Number.isInteger(num) || num < 1 || num > totalPages) {
    return { valid: false, reason: `Page must be between 1 and ${totalPages}.` };
  }
  return { valid: true, pageIndex: num - 1 };
}

export function computeFocalZoomScroll(
  currentScroll: number,
  focalPointInViewport: number,
  oldScale: number,
  newScale: number
): number {
  if (oldScale <= 0.001 || newScale <= 0.001) return Math.max(0, currentScroll);
  const ratio = newScale / oldScale;
  return Math.max(0, (currentScroll + focalPointInViewport) * ratio - focalPointInViewport);
}

export function getAppearanceFilterCss(
  appearance: ReadingAppearance,
  brightness = 1.0,
  contrast = 1.0
): string {
  const b = Math.min(1.4, Math.max(0.65, brightness));
  const c = Math.min(1.4, Math.max(0.65, contrast));
  switch (appearance) {
    case 'DARK':
      // Diagram/scan-safe night transform: preserves hue separation for color charts while darkening bright page backgrounds
      return `invert(0.91) hue-rotate(180deg) brightness(${b.toFixed(2)}) contrast(${(c * 1.06).toFixed(2)})`;
    case 'SEPIA':
      return `sepia(0.38) brightness(${(b * 0.96).toFixed(2)}) contrast(${c.toFixed(2)})`;
    case 'PAPER':
      return `sepia(0.14) saturate(0.92) brightness(${(b * 0.98).toFixed(2)}) contrast(${(c * 1.03).toFixed(2)})`;
    case 'LIGHT':
    default:
      return b === 1 && c === 1 ? 'none' : `brightness(${b.toFixed(2)}) contrast(${c.toFixed(2)})`;
  }
}

export function getAppearanceSurfacePalette(appearance: ReadingAppearance): {
  stageBgClass: string;
  paperBgHex: string;
  chromeTone: string;
} {
  switch (appearance) {
    case 'DARK':
      return {
        stageBgClass: 'bg-slate-950',
        paperBgHex: '#111827',
        chromeTone: 'text-slate-100',
      };
    case 'SEPIA':
      return {
        stageBgClass: 'bg-amber-950/15',
        paperBgHex: '#F4ECD8',
        chromeTone: 'text-amber-950',
      };
    case 'PAPER':
      return {
        stageBgClass: 'bg-stone-200/80',
        paperBgHex: '#FAF7F0',
        chromeTone: 'text-stone-900',
      };
    case 'LIGHT':
    default:
      return {
        stageBgClass: 'bg-slate-200/70 dark:bg-slate-950',
        paperBgHex: '#FFFFFF',
        chromeTone: 'text-slate-900',
      };
  }
}

export function formatBytesHuman(bytes: number): string {
  const safe = Math.max(0, bytes || 0);
  if (safe >= 1024 * 1024 * 1024) return `${(safe / (1024 * 1024 * 1024)).toFixed(2)} GB`;
  if (safe >= 1024 * 1024) return `${(safe / (1024 * 1024)).toFixed(1)} MB`;
  if (safe >= 1024) return `${(safe / 1024).toFixed(1)} KB`;
  return `${safe} B`;
}

export function normalizeStudyDocBookmarks(raw: unknown): StudyDocBookmarkEntry[] {
  let arr: unknown[] = [];
  if (Array.isArray(raw)) {
    arr = raw;
  } else if (typeof raw === 'string' && raw.trim()) {
    try {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed)) arr = parsed;
    } catch {
      arr = [];
    }
  }
  const byPage = new Map<number, StudyDocBookmarkEntry>();
  for (const item of arr) {
    let entry: StudyDocBookmarkEntry | null = null;
    if (typeof item === 'number' && Number.isInteger(item) && item >= 0) {
      entry = { page: item, label: `Page ${item + 1}`, createdAt: 0 };
    } else if (item && typeof item === 'object') {
      const obj = item as Record<string, unknown>;
      const pageNum = Number(obj.page);
      if (Number.isInteger(pageNum) && pageNum >= 0) {
        const cleanLabel = typeof obj.label === 'string' ? obj.label.trim() : '';
        entry = {
          page: pageNum,
          label: cleanLabel || `Page ${pageNum + 1}`,
          createdAt: typeof obj.createdAt === 'number' && Number.isFinite(obj.createdAt) ? obj.createdAt : 0,
        };
      }
    }
    if (entry) {
      const existing = byPage.get(entry.page);
      if (!existing || (existing.label === `Page ${existing.page + 1}` && entry.label !== `Page ${entry.page + 1}`)) {
        byPage.set(entry.page, entry);
      }
    }
  }
  return Array.from(byPage.values()).sort((a, b) => a.page - b.page);
}

export function isStudyDocPageBookmarked(bookmarks: unknown, page: number): boolean {
  return normalizeStudyDocBookmarks(bookmarks).some((b) => b.page === page);
}

export function upsertStudyDocBookmark(
  bookmarks: unknown,
  page: number,
  label: string
): StudyDocBookmarkEntry[] {
  const safePage = Math.max(0, Math.trunc(page));
  const cleanLabel = label.trim() || `Page ${safePage + 1}`;
  const list = normalizeStudyDocBookmarks(bookmarks).filter((b) => b.page !== safePage);
  list.push({ page: safePage, label: cleanLabel, createdAt: Date.now() });
  return list.sort((a, b) => a.page - b.page);
}

export function removeStudyDocBookmark(bookmarks: unknown, page: number): StudyDocBookmarkEntry[] {
  return normalizeStudyDocBookmarks(bookmarks).filter((b) => b.page !== page);
}

export function getStudyDocProgressPercent(doc: {
  pageCount: number;
  lastOpenedPage?: number;
  viewerPrefs?: Partial<DocumentViewerPrefs> | null;
}): number {
  const count = Math.max(0, Math.trunc(doc.pageCount || 0));
  if (count <= 0) return 0;
  const highest = Math.max(0, Math.trunc(doc.viewerPrefs?.highestPageReached || 0));
  const lastOpened = Math.max(0, Math.trunc(doc.lastOpenedPage || 0));
  const maxPageIdx = Math.min(count - 1, Math.max(highest, lastOpened));
  return Math.min(100, Math.max(0, Math.round(((maxPageIdx + 1) / count) * 100)));
}

export interface EffectiveLayerVisibility {
  highlights: boolean;
  ink: boolean;
  textNotes: boolean;
  shapes: boolean;
  masks: boolean;
}

export function getEffectiveLayerVisibility(prefs: DocumentViewerPrefs): EffectiveLayerVisibility {
  const norm = normalizeDocumentViewerPrefs(prefs);
  if (!norm.showAllAnnotations) {
    return {
      highlights: false,
      ink: false,
      textNotes: false,
      shapes: false,
      masks: false,
    };
  }
  return {
    highlights: norm.layerVisibility.highlights,
    ink: norm.layerVisibility.ink,
    textNotes: norm.layerVisibility.textNotes,
    shapes: norm.layerVisibility.shapes,
    masks: norm.layerVisibility.masks,
  };
}

export interface PageAnnotationsPayload {
  schemaVersion?: number;
  highlights: HighlightAnnotation[];
  inkStrokes: InkStrokeAnnotation[];
  textNotes: TextNoteAnnotation[];
  shapes: ShapeBoxAnnotation[];
  textMarkups?: TextMarkupAnnotation[];
  canvasObjects?: CanvasObjectAnnotation[];
  unknownExtensions?: Record<string, unknown>;
}

export function createEmptyPageAnnotations(): PageAnnotationsPayload {
  return {
    schemaVersion: ANNOTATION_SCHEMA_VERSION,
    highlights: [],
    inkStrokes: [],
    textNotes: [],
    shapes: [],
    textMarkups: [],
    canvasObjects: [],
  };
}

export function isPageAnnotationsEmpty(payload: PageAnnotationsPayload | null | undefined): boolean {
  if (!payload) return true;
  return (
    (payload.highlights?.length ?? 0) === 0 &&
    (payload.inkStrokes?.length ?? 0) === 0 &&
    (payload.textNotes?.length ?? 0) === 0 &&
    (payload.shapes?.length ?? 0) === 0 &&
    (payload.textMarkups?.length ?? 0) === 0 &&
    (payload.canvasObjects?.length ?? 0) === 0 &&
    Object.keys(payload.unknownExtensions ?? {}).length === 0
  );
}

export function clonePageAnnotationsPayload(payload: PageAnnotationsPayload): PageAnnotationsPayload {
  return {
    schemaVersion: payload.schemaVersion ?? ANNOTATION_SCHEMA_VERSION,
    highlights: payload.highlights.map((h) => ({
      ...h,
      rect: h.rect ? { ...h.rect } : undefined,
      points: h.points ? h.points.map((p) => ({ ...p })) : undefined,
    })),
    inkStrokes: payload.inkStrokes.map((s) => ({
      ...s,
      points: s.points.map((p) => ({ ...p })),
      pressures: s.pressures ? [...s.pressures] : undefined,
      timestampsMs: s.timestampsMs ? [...s.timestampsMs] : undefined,
    })),
    textNotes: payload.textNotes.map((t) => ({
      ...t,
      position: { ...t.position },
      anchorRect: t.anchorRect ? { ...t.anchorRect } : undefined,
      topicTags: t.topicTags ? [...t.topicTags] : undefined,
      backlinks: t.backlinks ? [...t.backlinks] : undefined,
      audioCueIds: t.audioCueIds ? [...t.audioCueIds] : undefined,
    })),
    shapes: payload.shapes.map((sh) => ({
      ...sh,
      rect: { ...sh.rect },
      start: sh.start ? { ...sh.start } : undefined,
      end: sh.end ? { ...sh.end } : undefined,
      points: sh.points ? sh.points.map((p) => ({ ...p })) : undefined,
    })),
    textMarkups: (payload.textMarkups ?? []).map((tm) => ({
      ...tm,
      quads: tm.quads.map((q) => ({
        p1: { ...q.p1 },
        p2: { ...q.p2 },
        p3: { ...q.p3 },
        p4: { ...q.p4 },
      })),
      rect: tm.rect ? { ...tm.rect } : undefined,
    })),
    canvasObjects: (payload.canvasObjects ?? []).map((co) => ({
      ...co,
      rect: { ...co.rect },
      points: co.points ? co.points.map((p) => ({ ...p })) : undefined,
      metadata: co.metadata ? { ...co.metadata } : undefined,
    })),
    ...(payload.unknownExtensions && Object.keys(payload.unknownExtensions).length > 0
      ? { unknownExtensions: JSON.parse(JSON.stringify(payload.unknownExtensions)) }
      : {}),
  };
}

export function cloneMaskTapeBoxes(masks: MaskTapeBox[]): MaskTapeBox[] {
  return masks.map((m) => ({
    ...m,
    rect: { ...m.rect },
  }));
}

export interface DocumentAnnotationRecord {
  id: string; // `${documentId}:${pageNumber}`
  documentId: string;
  pageNumber: number; // 0-indexed
  annotations: PageAnnotationsPayload;
  masks: MaskTapeBox[];
  updatedAt: number;
}

export interface StudyDocumentRecord {
  id: string;
  title: string;
  mimeType: StudyDocMimeType;
  sha256Hash: string;
  byteSize: number;
  pageCount: number;
  storageRef: string; // `<uuid>.<ext>`
  linkedSubject: string;
  lastOpenedPage: number;
  bookmarks: (number | StudyDocBookmarkEntry)[];
  readingScrollOffset: number;
  viewerPrefs: DocumentViewerPrefs;
  createdAt: number;
  updatedAt: number;
}

export const DEFAULT_STANDARD_IMPORT_LIMIT_BYTES = 100 * 1024 * 1024; // 100 MB default preset
export const LARGE_IMPORT_LIMIT_BYTES = 500 * 1024 * 1024; // 500 MB large preset
export const ADVANCED_IMPORT_LIMIT_BYTES = 1536 * 1024 * 1024; // 1.5 GB advanced preset
export const CUSTOM_MIN_IMPORT_LIMIT_BYTES = 10 * 1024 * 1024;
export const CUSTOM_MAX_IMPORT_LIMIT_BYTES = 2048 * 1024 * 1024;

export interface SignatureValidationResult {
  valid: boolean;
  mimeType?: StudyDocMimeType;
  extension?: 'pdf' | 'png' | 'jpg' | 'webp';
  reason?: string;
}

export function detectAndValidateDocumentSignature(
  bytes: Uint8Array,
  declaredMimeType?: string,
  options?: { maxBytes?: number }
): SignatureValidationResult {
  if (!bytes || bytes.byteLength < 4) {
    return { valid: false, reason: 'File is empty or truncated.' };
  }
  const cap = options?.maxBytes;
  if (typeof cap === 'number' && cap > 0 && bytes.byteLength > cap) {
    return {
      valid: false,
      reason: `File size (${formatBytesHuman(bytes.byteLength)}) exceeds configured limit (${formatBytesHuman(cap)}).`,
    };
  }

  let mimeType: StudyDocMimeType | undefined;
  let extension: 'pdf' | 'png' | 'jpg' | 'webp' | undefined;

  if (
    bytes.byteLength >= 5 &&
    bytes[0] === 0x25 &&
    bytes[1] === 0x50 &&
    bytes[2] === 0x44 &&
    bytes[3] === 0x46 &&
    bytes[4] === 0x2d
  ) {
    mimeType = 'application/pdf';
    extension = 'pdf';
  } else if (
    bytes.byteLength >= 8 &&
    bytes[0] === 0x89 &&
    bytes[1] === 0x50 &&
    bytes[2] === 0x4e &&
    bytes[3] === 0x47 &&
    bytes[4] === 0x0d &&
    bytes[5] === 0x0a &&
    bytes[6] === 0x1a &&
    bytes[7] === 0x0a
  ) {
    mimeType = 'image/png';
    extension = 'png';
  } else if (
    bytes.byteLength >= 3 &&
    bytes[0] === 0xff &&
    bytes[1] === 0xd8 &&
    bytes[2] === 0xff
  ) {
    mimeType = 'image/jpeg';
    extension = 'jpg';
  } else if (
    bytes.byteLength >= 12 &&
    bytes[0] === 0x52 &&
    bytes[1] === 0x49 &&
    bytes[2] === 0x46 &&
    bytes[3] === 0x46 &&
    bytes[8] === 0x57 &&
    bytes[9] === 0x45 &&
    bytes[10] === 0x42 &&
    bytes[11] === 0x50
  ) {
    mimeType = 'image/webp';
    extension = 'webp';
  }

  if (!mimeType || !extension) {
    return {
      valid: false,
      reason: 'Unsupported file signature. Only valid PDF, PNG, JPEG, and WebP files are allowed.',
    };
  }

  if (declaredMimeType && declaredMimeType.trim()) {
    const norm = declaredMimeType.trim().toLowerCase();
    const matches =
      (mimeType === 'application/pdf' && norm === 'application/pdf') ||
      (mimeType === 'image/png' && norm === 'image/png') ||
      (mimeType === 'image/jpeg' && (norm === 'image/jpeg' || norm === 'image/jpg')) ||
      (mimeType === 'image/webp' && norm === 'image/webp');
    if (!matches && norm !== 'application/octet-stream') {
      return {
        valid: false,
        reason: `MIME type (${norm}) does not match actual ${extension.toUpperCase()} content.`,
      };
    }
  }

  return { valid: true, mimeType, extension };
}

export function sanitizeDocumentTitle(rawName: string | undefined, fallback = 'Study Document'): string {
  const base = (rawName || '')
    .split(/[\\/]/)
    .pop()
    ?.replace(/[\x00-\x1f\x7f]/g, '')
    .trim();
  return (base && base.length > 0 ? base : fallback).slice(0, 120);
}

export function sanitizeZipEntryPath(rawPath: string): string | null {
  if (!rawPath || typeof rawPath !== 'string') return null;
  const trimmed = rawPath.trim();
  if (!trimmed || trimmed.startsWith('/') || trimmed.startsWith('\\')) return null;
  if (trimmed.includes('\\')) return null;
  if (/^[A-Za-z]:/.test(trimmed)) return null;
  for (let i = 0; i < trimmed.length; i++) {
    const code = trimmed.charCodeAt(i);
    if (code < 0x20 || code === 0x7f) return null;
  }
  const parts = trimmed.split('/');
  if (parts.some((p) => !p || p === '.' || p === '..')) return null;
  return parts.join('/');
}

// =====================================================================
// Stage 2: Responsive Tabs, Multi-Document Sessions & Split Workspace
// =====================================================================

export type TabLayoutMode = 'ADAPTIVE' | 'ALWAYS_COMPACT_TABS' | 'USE_TAB_MANAGER';
export type WorkspaceVisibility = 'STANDARD' | 'IMMERSIVE' | 'DISTRACTION_FREE';
export type SplitDirection = 'NONE' | 'VERTICAL' | 'HORIZONTAL';

export type QuickActionId =
  | 'LIBRARY'
  | 'SEARCH'
  | 'ANNOTATE'
  | 'NOTES_INSPECTOR'
  | 'BOOKMARKS_OUTLINE'
  | 'PAGE_NAV'
  | 'EXPORT_PRINT'
  | 'RECALL_COVER'
  | 'SPLIT_SCREEN'
  | 'TAB_MANAGER'
  | 'MORE';

// [DEPRECATED 2026-12-11] Reason: Chunk 4B-2b Flexcil slim bottom bar uses strictly 4 icon-only actions (Pages, Inspector, Export/Share, More). Restore if: 5-item bottom bar defaults are needed.
export const LEGACY_FIVE_DEFAULT_QUICK_ACTIONS: QuickActionId[] = [
  'PAGE_NAV',
  'NOTES_INSPECTOR',
  'EXPORT_PRINT',
  'BOOKMARKS_OUTLINE',
  'RECALL_COVER',
];

export const DEFAULT_QUICK_ACTIONS: QuickActionId[] = [
  'PAGE_NAV',
  'NOTES_INSPECTOR',
  'EXPORT_PRINT',
  'MORE',
];

export function migrateLegacyQuickActions(parsedActions: QuickActionId[]): QuickActionId[] {
  if (parsedActions.length === 0) return [...DEFAULT_QUICK_ACTIONS];
  if (
    parsedActions.length === LEGACY_FIVE_DEFAULT_QUICK_ACTIONS.length &&
    parsedActions.every((a, i) => a === LEGACY_FIVE_DEFAULT_QUICK_ACTIONS[i])
  ) {
    return [...DEFAULT_QUICK_ACTIONS];
  }
  return parsedActions;
}

export type FloatingToolbarOrientation = 'VERTICAL' | 'HORIZONTAL';

export type PenFamily =
  | 'BALLPOINT'
  | 'FOUNTAIN'
  | 'HIGHLIGHTER_STRAIGHT'
  | 'HIGHLIGHTER_ROUND'
  | 'MASK_TAPE';

export function mapPenFamilyToStudioTool(family: PenFamily): StudioTool {
  switch (family) {
    case 'BALLPOINT':
    case 'FOUNTAIN':
      return 'INK';
    case 'HIGHLIGHTER_STRAIGHT':
    case 'HIGHLIGHTER_ROUND':
      return 'HIGHLIGHT';
    case 'MASK_TAPE':
      return 'MASK_TAPE';
  }
}

export function mapPenFamilyToHighlightKind(_family: PenFamily): 'BOX' | 'FREEHAND' {
  // [DEPRECATED 2026-12-13] Reason: HIGHLIGHTER_STRAIGHT mapped to 'BOX' (rectangle) and ignored thickness. Restore if: rectangle highlight returns. Legacy BOX highlights still render/export.
  return 'FREEHAND';
}

export function mapPenFamilyToInkPenFamily(family: PenFamily): InkPenFamily {
  switch (family) {
    case 'FOUNTAIN':
      return 'FOUNTAIN';
    case 'HIGHLIGHTER_STRAIGHT':
      return 'HIGHLIGHTER';
    case 'HIGHLIGHTER_ROUND':
      return 'ROUND_MARKER';
    case 'MASK_TAPE':
      return 'MASK_TAPE';
    case 'BALLPOINT':
    default:
      return 'BALLPOINT';
  }
}

export type HighlightSnapMode = 'SMART_TEXT' | 'FREEHAND' | 'BOX';

export interface PenPresetItem {
  id: string;
  family: PenFamily;
  label: string;
  colorHex: string;
  strokeWidthNorm: number;
  opacity: number;
  straightLineEnabled: boolean;
  lineStyle?: AnnotationLineStyle;
  highlightMode?: HighlightSnapMode;
  textMarkupKind?: TextMarkupKind;
}

export type EraserMode = 'STROKE' | 'PARTIAL';

export interface EraserSettingsConfig {
  strokeWidthNorm: number;
  mode: EraserMode;
  erasePen: boolean;
  eraseHighlighter: boolean;
  eraseMaskingPen: boolean;
  eraseShape: boolean;
  autoDeselect: boolean;
}

export interface ShapeColorPresetPair {
  strokeColorHex: string;
  fillColorHex?: string | null;
}

export const DEFAULT_SHAPE_COLOR_PRESETS: ShapeColorPresetPair[] = [
  { strokeColorHex: '#000000', fillColorHex: null },
  { strokeColorHex: '#0000FF', fillColorHex: null },
  { strokeColorHex: '#FF0000', fillColorHex: null },
  { strokeColorHex: '#FFFF00', fillColorHex: null },
];

export interface ShapeSettingsConfig {
  shapeKind: ShapeKind;
  strokeWidthNorm: number;
  opacity: number;
  lineStyle: AnnotationLineStyle;
  strokeColorHex: string;
  fillColorHex?: string | null;
  colorPresets: ShapeColorPresetPair[];
  angleSnapEnabled?: boolean;
}

export const DEFAULT_BASIC_COLOR_PAGES: string[][] = [
  [
    '#FF0000', '#FF6B00', '#FFB800', '#38E51A',
    '#00E58B', '#00D8FF', '#0088FF', '#6C3BFF',
    '#C800FF', '#7B7F87', '#FFFFFF', '#000000',
  ],
  [
    '#DC2626', '#EA580C', '#D97706', '#16A34A',
    '#0F766E', '#0284C7', '#2563EB', '#7C3AED',
    '#DB2777', '#64748B', '#FEF08A', '#1E293B',
  ],
];

export const DEFAULT_RECENT_COLORS: string[] = [
  '#000000', '#00C8FF', '#FFE600', '#FF0000',
  '#FFFFFF', '#10E5A5', '#A88BFA', '#FF3D9A',
  '#14D8FF', '#00E1FF', '#FFE100', '#0084FF',
  '#E5C400',
];

export function createDefaultEraserSettingsConfig(): EraserSettingsConfig {
  return {
    strokeWidthNorm: 0.022,
    mode: 'STROKE',
    erasePen: true,
    eraseHighlighter: true,
    eraseMaskingPen: true,
    eraseShape: true,
    autoDeselect: false,
  };
}

export const GLOW_PEN_FADE_MS = 2500;
export const GLOW_PEN_HOLD_FRACTION = 0.34;

export type GlowPenDurationPreset = 'SHORT' | 'STANDARD' | 'LONG';

export const GLOW_PEN_DURATION_MS: Record<GlowPenDurationPreset, number> = {
  SHORT: 1500,
  STANDARD: GLOW_PEN_FADE_MS,
  LONG: 4000,
};

export interface GlowPenSettingsConfig {
  durationPreset: GlowPenDurationPreset;
  fadeMs: number;
  colorHex: string;
  strokeWidthNorm: number;
}

export function resolveGlowPenFadeMs(cfg?: Partial<GlowPenSettingsConfig> | null): number {
  if (!cfg) return GLOW_PEN_FADE_MS;
  if (typeof cfg.fadeMs === 'number' && Number.isFinite(cfg.fadeMs)) {
    return Math.min(6000, Math.max(800, Math.round(cfg.fadeMs)));
  }
  if (cfg.durationPreset && cfg.durationPreset in GLOW_PEN_DURATION_MS) {
    return GLOW_PEN_DURATION_MS[cfg.durationPreset];
  }
  return GLOW_PEN_FADE_MS;
}

export function createDefaultGlowPenSettingsConfig(): GlowPenSettingsConfig {
  return {
    durationPreset: 'STANDARD',
    fadeMs: GLOW_PEN_FADE_MS,
    colorHex: '#FF2D55',
    strokeWidthNorm: 0.0065,
  };
}

export function createDefaultShapeSettingsConfig(): ShapeSettingsConfig {
  return {
    shapeKind: 'AUTO',
    strokeWidthNorm: 0.0032,
    opacity: 1.0,
    lineStyle: 'SOLID',
    strokeColorHex: '#000000',
    fillColorHex: null,
    colorPresets: DEFAULT_SHAPE_COLOR_PRESETS.map((p) => ({ ...p })),
  };
}

export const DEFAULT_PEN_PRESETS: PenPresetItem[] = [
  {
    id: 'pen_ballpoint',
    family: 'BALLPOINT',
    label: '0.5',
    colorHex: '#1E293B',
    strokeWidthNorm: 0.00125,
    opacity: 1.0,
    straightLineEnabled: false,
    lineStyle: 'SOLID',
  },
  {
    id: 'pen_fountain',
    family: 'FOUNTAIN',
    label: '2.5',
    colorHex: '#0F766E',
    strokeWidthNorm: 0.00625,
    opacity: 1.0,
    straightLineEnabled: false,
    lineStyle: 'SOLID',
  },
  {
    id: 'pen_highlighter_straight',
    family: 'HIGHLIGHTER_STRAIGHT',
    label: '4.2',
    colorHex: '#FACC15',
    strokeWidthNorm: 0.0042,
    opacity: 0.36,
    straightLineEnabled: true,
    lineStyle: 'SOLID',
  },
  {
    id: 'pen_highlighter_round',
    family: 'HIGHLIGHTER_ROUND',
    label: '16',
    colorHex: '#2563EB',
    strokeWidthNorm: 0.016,
    opacity: 0.34,
    straightLineEnabled: false,
    lineStyle: 'SOLID',
  },
  {
    id: 'pen_mask_tape',
    family: 'MASK_TAPE',
    label: '15',
    colorHex: '#0F172A',
    strokeWidthNorm: 0.0125,
    opacity: 0.96,
    straightLineEnabled: false,
    lineStyle: 'SOLID',
  },
];

export interface FloatingCapsuleOrientationMemory {
  xNorm: number;
  yNorm: number;
  orientation: FloatingToolbarOrientation;
}

export interface ClampedFloatingCapsulePx {
  leftPx: number;
  topPx: number;
  xNorm: number;
  yNorm: number;
}

export interface EdgeSmartPopoverPlacement {
  openOnLeadingSide: boolean;
  alignCrossEnd: boolean;
}

export type FloatingToolbarEdge = 'TOP' | 'BOTTOM' | 'LEFT' | 'RIGHT';

export interface DockableEdgeFlags {
  top: boolean;
  bottom: boolean;
  left: boolean;
  right: boolean;
}

export interface SnappedFloatingCapsuleResult {
  leftPx: number;
  topPx: number;
  xNorm: number;
  yNorm: number;
  orientation: FloatingToolbarOrientation;
  snappedEdge: FloatingToolbarEdge;
}

export type FloatingToolbarSizePreset = 'AUTO' | 'COMPACT' | 'LARGE';

export interface ResponsiveFloatingToolbarMetrics {
  crossAxisPx: number;
  cellMainPx: number;
  cornerRadiusPx: number;
  iconSizePx: number;
  badgeFontPx: number;
  penTrayMaxPx: number;
  tier: 'COMPACT' | 'MEDIUM' | 'DESKTOP';
}

// [DEPRECATED 2026-12-15] Reason: Expanded cell size to >=44px so 28px vector pen icons + 6px slide fit cleanly inside >=44px hit targets (Chunk 4C-5 Part A). Restore if: 42x30px cells are required.
// export const LEGACY_FLOATING_TOOLBAR_CROSS_AXIS_DP = 42;
// export const LEGACY_FLOATING_TOOLBAR_FIXED_CELL_DP = 30;
// [DEPRECATED 2026-12-18] Reason: Chunk 4C-4 compact chrome retune (Web parity with Android 2026-12-17) shrinks the compact/medium toolbar to 40px cross axis x 30px cell per the Flexcil reference; hit areas are below 44px by design but above the 24px WCAG 2.2 AA minimum. Restore if: the 44px (4C-5 Part A) sizing is required again.
// export const FLOATING_TOOLBAR_CROSS_AXIS_DP = 44;
// export const FLOATING_TOOLBAR_FIXED_CELL_DP = 44;
export const FLOATING_TOOLBAR_CROSS_AXIS_DP = 40;
export const FLOATING_TOOLBAR_CORNER_RADIUS_DP = 11;
export const FLOATING_TOOLBAR_FIXED_CELL_DP = 30;

export function resolveResponsiveFloatingToolbarMetrics(params: {
  stageWidthPx: number;
  stageHeightPx: number;
  sizePreset?: FloatingToolbarSizePreset;
}): ResponsiveFloatingToolbarMetrics {
  const safeW = Number.isFinite(params.stageWidthPx) ? params.stageWidthPx : 900;
  const safeH = Number.isFinite(params.stageHeightPx) ? params.stageHeightPx : 640;
  const preset = params.sizePreset ?? 'AUTO';

  if (preset === 'COMPACT') {
    return {
      crossAxisPx: FLOATING_TOOLBAR_CROSS_AXIS_DP,
      cellMainPx: FLOATING_TOOLBAR_FIXED_CELL_DP,
      cornerRadiusPx: FLOATING_TOOLBAR_CORNER_RADIUS_DP,
      iconSizePx: 20,
      badgeFontPx: 9.5,
      penTrayMaxPx: Math.max(320, Math.min(440, Math.round(Math.max(safeW, safeH) * 0.6))),
      tier: 'COMPACT',
    };
  }

  if (preset === 'LARGE') {
    return {
      crossAxisPx: 60,
      cellMainPx: 50,
      cornerRadiusPx: 17,
      iconSizePx: 26,
      badgeFontPx: 11,
      penTrayMaxPx: Math.max(460, Math.min(760, Math.round(Math.max(safeW, safeH) * 0.72))),
      tier: 'DESKTOP',
    };
  }

  if (safeW < 640) {
    return {
      crossAxisPx: FLOATING_TOOLBAR_CROSS_AXIS_DP,
      cellMainPx: FLOATING_TOOLBAR_FIXED_CELL_DP,
      cornerRadiusPx: FLOATING_TOOLBAR_CORNER_RADIUS_DP,
      iconSizePx: 20,
      badgeFontPx: 9.5,
      penTrayMaxPx: Math.max(320, Math.min(420, Math.round(Math.max(safeW, safeH) * 0.62))),
      tier: 'COMPACT',
    };
  }

  if (safeW < 1100) {
    return {
      crossAxisPx: FLOATING_TOOLBAR_CROSS_AXIS_DP,
      cellMainPx: FLOATING_TOOLBAR_FIXED_CELL_DP,
      cornerRadiusPx: FLOATING_TOOLBAR_CORNER_RADIUS_DP,
      iconSizePx: 20,
      badgeFontPx: 10,
      penTrayMaxPx: Math.max(420, Math.min(560, Math.round(Math.max(safeW, safeH) * 0.66))),
      tier: 'MEDIUM',
    };
  }

  return {
    crossAxisPx: 58,
    cellMainPx: 48,
    cornerRadiusPx: 16,
    iconSizePx: 25,
    badgeFontPx: 10.5,
    penTrayMaxPx: Math.max(500, Math.min(720, Math.round(Math.max(safeW, safeH) * 0.7))),
    tier: 'DESKTOP',
  };
}

export function clampFloatingCapsulePx(params: {
  xNorm: number;
  yNorm: number;
  stageWidthPx: number;
  stageHeightPx: number;
  capsuleWidthPx: number;
  capsuleHeightPx: number;
  marginPx?: number;
  maxBottomVisibleHeightPx?: number;
}): ClampedFloatingCapsulePx {
  const safeStageW = Number.isFinite(params.stageWidthPx) ? Math.max(120, params.stageWidthPx) : 360;
  const safeStageH = Number.isFinite(params.stageHeightPx) ? Math.max(120, params.stageHeightPx) : 640;
  const safeMargin = Math.max(0, params.marginPx ?? 0);
  const safeCapW = Math.min(Math.max(24, safeStageW - safeMargin * 2), Math.max(24, params.capsuleWidthPx));
  const safeCapH = Math.min(Math.max(24, safeStageH - safeMargin * 2), Math.max(24, params.capsuleHeightPx));
  const verticalClampExtentPx =
    typeof params.maxBottomVisibleHeightPx === 'number' && Number.isFinite(params.maxBottomVisibleHeightPx)
      ? Math.min(safeCapH, Math.max(24, params.maxBottomVisibleHeightPx))
      : safeCapH;
  const minX = safeMargin;
  const maxX = Math.max(minX, safeStageW - safeCapW - safeMargin);
  const minY = safeMargin;
  const maxY = Math.max(minY, safeStageH - verticalClampExtentPx - safeMargin);
  const cleanX = Math.min(1, Math.max(0, Number.isFinite(params.xNorm) ? params.xNorm : 0.94));
  const cleanY = Math.min(1, Math.max(0, Number.isFinite(params.yNorm) ? params.yNorm : 0.45));
  const leftPx = Math.min(maxX, Math.max(minX, minX + cleanX * (maxX - minX)));
  const topPx = Math.min(maxY, Math.max(minY, minY + cleanY * (maxY - minY)));
  return {
    leftPx,
    topPx,
    xNorm: maxX > minX ? Math.min(1, Math.max(0, (leftPx - minX) / (maxX - minX))) : 0,
    yNorm: maxY > minY ? Math.min(1, Math.max(0, (topPx - minY) / (maxY - minY))) : 0,
  };
}

export function snapFloatingCapsuleNearestEdge(params: {
  leftPx: number;
  topPx: number;
  stageWidthPx: number;
  stageHeightPx: number;
  capsuleWidthPx: number;
  capsuleHeightPx: number;
  verticalSizePx: { width: number; height: number };
  horizontalSizePx: { width: number; height: number };
  currentOrientation: FloatingToolbarOrientation;
}): SnappedFloatingCapsuleResult {
  const safeW = Number.isFinite(params.stageWidthPx) ? Math.max(120, params.stageWidthPx) : 360;
  const safeH = Number.isFinite(params.stageHeightPx) ? Math.max(120, params.stageHeightPx) : 640;
  const curW = Math.min(safeW, Math.max(24, params.capsuleWidthPx));
  const curH = Math.min(safeH, Math.max(24, params.capsuleHeightPx));
  const candidates: Array<{ edge: FloatingToolbarEdge; dist: number }> = [
    { edge: 'LEFT', dist: Math.max(0, params.leftPx) },
    { edge: 'RIGHT', dist: Math.max(0, safeW - (params.leftPx + curW)) },
    { edge: 'TOP', dist: Math.max(0, params.topPx) },
    { edge: 'BOTTOM', dist: Math.max(0, safeH - (params.topPx + curH)) },
  ];
  candidates.sort((a, b) => a.dist - b.dist);
  const nearestEdge = candidates[0].edge;
  const nextOrientation: FloatingToolbarOrientation =
    nearestEdge === 'LEFT' || nearestEdge === 'RIGHT' ? 'VERTICAL' : 'HORIZONTAL';
  const targetW = Math.min(
    safeW,
    Math.max(24, nextOrientation === 'VERTICAL' ? params.verticalSizePx.width : params.horizontalSizePx.width)
  );
  const targetH = Math.min(
    safeH,
    Math.max(24, nextOrientation === 'VERTICAL' ? params.verticalSizePx.height : params.horizontalSizePx.height)
  );
  const maxX = Math.max(0, safeW - targetW);
  const maxY = Math.max(0, safeH - targetH);
  const targetLeft =
    nearestEdge === 'LEFT'
      ? 0
      : nearestEdge === 'RIGHT'
      ? maxX
      : params.currentOrientation === nextOrientation
      ? Math.min(maxX, Math.max(0, params.leftPx))
      : Math.min(maxX, Math.max(0, params.leftPx + curW * 0.5 - targetW * 0.5));
  const targetTop =
    nearestEdge === 'TOP'
      ? 0
      : nearestEdge === 'BOTTOM'
      ? maxY
      : params.currentOrientation === nextOrientation
      ? Math.min(maxY, Math.max(0, params.topPx))
      : Math.min(maxY, Math.max(0, params.topPx + curH * 0.5 - targetH * 0.5));
  return {
    leftPx: targetLeft,
    topPx: targetTop,
    xNorm: maxX > 0 ? Math.min(1, Math.max(0, targetLeft / maxX)) : 0,
    yNorm: maxY > 0 ? Math.min(1, Math.max(0, targetTop / maxY)) : 0,
    orientation: nextOrientation,
    snappedEdge: nearestEdge,
  };
}

export function resolveDockableEdgeFlags(params: {
  leftPx: number;
  topPx: number;
  capsuleWidthPx: number;
  capsuleHeightPx: number;
  stageWidthPx: number;
  stageHeightPx: number;
  edgeThresholdPx?: number;
}): DockableEdgeFlags {
  const th = params.edgeThresholdPx ?? 20;
  const safeW = Math.max(120, params.stageWidthPx);
  const safeH = Math.max(120, params.stageHeightPx);
  return {
    top: params.topPx > th,
    bottom: safeH - (params.topPx + params.capsuleHeightPx) > th,
    left: params.leftPx > th,
    right: safeW - (params.leftPx + params.capsuleWidthPx) > th,
  };
}

export function resolveEdgeSmartPopoverPlacement(params: {
  capsuleLeftPx: number;
  capsuleTopPx: number;
  capsuleWidthPx: number;
  capsuleHeightPx: number;
  stageWidthPx: number;
  stageHeightPx: number;
  orientation: FloatingToolbarOrientation;
}): EdgeSmartPopoverPlacement {
  const centerX = params.capsuleLeftPx + params.capsuleWidthPx * 0.5;
  const centerY = params.capsuleTopPx + params.capsuleHeightPx * 0.5;
  if (params.orientation === 'VERTICAL') {
    const spaceLeft = params.capsuleLeftPx;
    const spaceRight = Math.max(0, params.stageWidthPx - (params.capsuleLeftPx + params.capsuleWidthPx));
    return {
      openOnLeadingSide: spaceLeft >= spaceRight,
      alignCrossEnd: centerY > params.stageHeightPx * 0.55,
    };
  }
  const spaceTop = params.capsuleTopPx;
  const spaceBottom = Math.max(0, params.stageHeightPx - (params.capsuleTopPx + params.capsuleHeightPx));
  return {
    openOnLeadingSide: spaceTop >= spaceBottom,
    alignCrossEnd: centerX > params.stageWidthPx * 0.55,
  };
}

export interface BottomQuickActionConfig {
  visible: boolean;
  compactOnPhone: boolean;
  actions: QuickActionId[];
  /** @deprecated Replaced by free 2D XY floatingToolbarXNorm/YNorm in Chunk 4C; retained for migration. */
  floatingToolbarLeft: boolean;
  floatingToolbarCollapsed: boolean;
  autoHideImmersiveMs: number;
  floatingToolbarOrientation?: FloatingToolbarOrientation;
  floatingToolbarXNorm?: number;
  floatingToolbarYNorm?: number;
  portraitLayout?: FloatingCapsuleOrientationMemory | null;
  landscapeLayout?: FloatingCapsuleOrientationMemory | null;
  floatingCapsuleActiveTool?: StudioTool;
  floatingCapsuleActivePresetId?: string;
  floatingCapsuleColorHex?: string;
  floatingCapsuleStrokeWidthNorm?: number;
  floatingCapsulePenPresets?: PenPresetItem[];
  eraserConfig?: EraserSettingsConfig;
  shapeConfig?: ShapeSettingsConfig;
  glowPenConfig?: GlowPenSettingsConfig;
  recentColors?: string[];
  activeStickerRef?: string;
  activeImageRef?: string;
  floatingToolbarLightTheme?: boolean;
  floatingToolbarSizePreset?: FloatingToolbarSizePreset;
  penGestureMode?: boolean;
  scrollingDirectionVertical?: boolean;
  firstPageAlone?: boolean;
  onePageFlipping?: boolean;
  referenceLinkEnabled?: boolean;
  annotationMarkerEnabled?: boolean;
  finerPenThickness?: boolean;
  straightAngleCorrection?: boolean;
  maskingPenAnswerPopup?: boolean;
  captureWithAnnotations?: boolean;
  oneFingerSwipeGesture?: boolean;
  oneFingerSwipePen?: boolean;
  eraserGestureInPenMode?: boolean;
  touchAndHoldInPenMode?: boolean;
  keepScreenAwake?: boolean;
  useStylusPressure?: boolean;
}

export function createDefaultBottomQuickActionConfig(): BottomQuickActionConfig {
  return {
    visible: true,
    compactOnPhone: true,
    actions: [...DEFAULT_QUICK_ACTIONS],
    floatingToolbarLeft: false,
    floatingToolbarCollapsed: false,
    autoHideImmersiveMs: 3500,
    floatingToolbarOrientation: 'VERTICAL',
    floatingToolbarXNorm: 0.94,
    floatingToolbarYNorm: 0.45,
    portraitLayout: null,
    landscapeLayout: null,
    floatingCapsuleActiveTool: 'PAN_ZOOM',
    floatingCapsuleActivePresetId: DEFAULT_PEN_PRESETS[0].id,
    floatingCapsuleColorHex: '#FACC15',
    floatingCapsuleStrokeWidthNorm: 0.004,
    floatingCapsulePenPresets: DEFAULT_PEN_PRESETS.map((p) => ({ ...p })),
    eraserConfig: createDefaultEraserSettingsConfig(),
    shapeConfig: createDefaultShapeSettingsConfig(),
    glowPenConfig: createDefaultGlowPenSettingsConfig(),
    recentColors: [...DEFAULT_RECENT_COLORS],
    activeStickerRef: 'STAR',
    floatingToolbarLightTheme: false,
    floatingToolbarSizePreset: 'AUTO',
    penGestureMode: false,
    scrollingDirectionVertical: true,
    firstPageAlone: true,
    onePageFlipping: false,
    referenceLinkEnabled: true,
    annotationMarkerEnabled: true,
    finerPenThickness: false,
    straightAngleCorrection: true,
    maskingPenAnswerPopup: true,
    captureWithAnnotations: true,
    oneFingerSwipeGesture: true,
    oneFingerSwipePen: false,
    eraserGestureInPenMode: false,
    touchAndHoldInPenMode: true,
    keepScreenAwake: true,
    useStylusPressure: true,
  };
}

export function resolveFloatingCapsuleLayout(
  config: BottomQuickActionConfig,
  isLandscape: boolean
): FloatingCapsuleOrientationMemory {
  const oriented = isLandscape ? config.landscapeLayout : config.portraitLayout;
  if (oriented) {
    return {
      xNorm: Math.min(1, Math.max(0, oriented.xNorm)),
      yNorm: Math.min(1, Math.max(0, oriented.yNorm)),
      orientation: oriented.orientation === 'HORIZONTAL' ? 'HORIZONTAL' : 'VERTICAL',
    };
  }
  const fallbackX =
    typeof config.floatingToolbarXNorm === 'number' && Number.isFinite(config.floatingToolbarXNorm)
      ? config.floatingToolbarXNorm
      : config.floatingToolbarLeft
      ? 0.04
      : 0.94;
  const fallbackY =
    typeof config.floatingToolbarYNorm === 'number' && Number.isFinite(config.floatingToolbarYNorm)
      ? config.floatingToolbarYNorm
      : 0.45;
  return {
    xNorm: Math.min(1, Math.max(0, fallbackX)),
    yNorm: Math.min(1, Math.max(0, fallbackY)),
    orientation: config.floatingToolbarOrientation === 'HORIZONTAL' ? 'HORIZONTAL' : 'VERTICAL',
  };
}

export function updateFloatingCapsuleLayoutMemory(
  config: BottomQuickActionConfig,
  next: { xNorm: number; yNorm: number; orientation: FloatingToolbarOrientation; isLandscape: boolean }
): BottomQuickActionConfig {
  const cleanMem: FloatingCapsuleOrientationMemory = {
    xNorm: Math.min(1, Math.max(0, Number.isFinite(next.xNorm) ? next.xNorm : 0.94)),
    yNorm: Math.min(1, Math.max(0, Number.isFinite(next.yNorm) ? next.yNorm : 0.45)),
    orientation: next.orientation === 'HORIZONTAL' ? 'HORIZONTAL' : 'VERTICAL',
  };
  return {
    ...config,
    floatingToolbarOrientation: cleanMem.orientation,
    floatingToolbarXNorm: cleanMem.xNorm,
    floatingToolbarYNorm: cleanMem.yNorm,
    portraitLayout: next.isLandscape ? config.portraitLayout ?? null : cleanMem,
    landscapeLayout: next.isLandscape ? cleanMem : config.landscapeLayout ?? null,
  };
}

export function resolveActiveOutlineChapterTitle(
  embeddedOutlines: DocumentOutlineNode[],
  customOutlines: DocumentOutlineNode[],
  pageIndex: number
): string | null {
  const flattened: DocumentOutlineNode[] = [];
  const walk = (nodes: DocumentOutlineNode[]) => {
    for (const n of nodes) {
      if (n.title && n.title.trim() && Number.isFinite(n.pageNumber) && n.pageNumber >= 0) {
        flattened.push(n);
      }
      if (n.children && n.children.length > 0) {
        walk(n.children);
      }
    }
  };
  walk(customOutlines);
  walk(embeddedOutlines);
  if (flattened.length === 0) return null;
  let best: DocumentOutlineNode | null = null;
  for (const n of flattened) {
    if (n.pageNumber <= pageIndex) {
      if (
        !best ||
        n.pageNumber > best.pageNumber ||
        (n.pageNumber === best.pageNumber && n.level >= best.level)
      ) {
        best = n;
      }
    }
  }
  return best ? best.title.trim() || null : null;
}

export interface DocumentSession {
  sessionId: string;
  documentId: string;
  tabOrder: number;
  tabLabel: string;
  colorTagHex: string;
  isPinned: boolean;
  isLocked: boolean;
  groupId: string | null;
  currentPage: number;
  scrollOffset: number;
  zoomMode: ZoomMode;
  zoomScale: number;
  readingMode: ReadingMode;
  readingAppearance: ReadingAppearance;
  brightness: number;
  contrast: number;
  viewRotationByPage: Record<number, number>;
  sidebarOpen: boolean;
  searchQuery: string;
  hasPendingEdits: boolean;
  lastActiveAt: number;
  isClosed?: boolean;
}

export interface TabGroup {
  id: string;
  name: string;
  colorHex: string;
  sortOrder: number;
  isCollapsed: boolean;
  createdAt: number;
  updatedAt: number;
}

export interface WorkspacePreset {
  id: string;
  name: string;
  description: string;
  tabs: DocumentSession[];
  activeSessionId: string | null;
  splitDirection: SplitDirection;
  splitRatio: number;
  createdAt: number;
  updatedAt: number;
}

export type PdfAnnotationInteractionMode =
  | 'READING_ANNOTATION'
  | 'READING_ONLY_LOCKED'
  | 'READING_HIDE_ANNOTATIONS';

export interface PdfInteractionBehavior {
  mode: PdfAnnotationInteractionMode;
  renderAnnotations: boolean;
  annotationsEditable: boolean;
  showFloatingAnnotationCapsule: boolean;
  effectiveCanvasTool: StudioTool;
  effectiveVisibility: EffectiveLayerVisibility;
}

export function cyclePdfInteractionMode(
  mode: PdfAnnotationInteractionMode
): PdfAnnotationInteractionMode {
  switch (mode) {
    case 'READING_ANNOTATION':
      return 'READING_ONLY_LOCKED';
    case 'READING_ONLY_LOCKED':
      return 'READING_HIDE_ANNOTATIONS';
    case 'READING_HIDE_ANNOTATIONS':
    default:
      return 'READING_ANNOTATION';
  }
}

export function resolveWebPdfInteractionBehavior(
  mode: PdfAnnotationInteractionMode,
  viewerPrefs: DocumentViewerPrefs,
  requestedTool: StudioTool
): PdfInteractionBehavior {
  if (mode === 'READING_HIDE_ANNOTATIONS') {
    return {
      mode,
      renderAnnotations: false,
      annotationsEditable: false,
      showFloatingAnnotationCapsule: false,
      effectiveCanvasTool: 'PAN_ZOOM',
      effectiveVisibility: {
        highlights: false,
        ink: false,
        textNotes: false,
        shapes: false,
        masks: false,
      },
    };
  }
  const baseVis = getEffectiveLayerVisibility(viewerPrefs);
  if (mode === 'READING_ONLY_LOCKED') {
    return {
      mode,
      renderAnnotations: true,
      annotationsEditable: false,
      showFloatingAnnotationCapsule: false,
      effectiveCanvasTool: 'PAN_ZOOM',
      effectiveVisibility: baseVis,
    };
  }
  return {
    mode: 'READING_ANNOTATION',
    renderAnnotations: true,
    annotationsEditable: true,
    showFloatingAnnotationCapsule: true,
    effectiveCanvasTool: requestedTool,
    effectiveVisibility: baseVis,
  };
}

export type ReaderModeCycleStage = 'STANDARD' | 'FULL_SCREEN' | 'CLEAN_VIEW';

export interface ReaderModeCycleStep {
  stage: ReaderModeCycleStage;
  tabBarHidden: boolean;
  interactionMode: PdfAnnotationInteractionMode;
}

export function resolveReaderModeCycleStage(
  tabBarHidden: boolean,
  interactionMode: PdfAnnotationInteractionMode
): ReaderModeCycleStage {
  if (interactionMode === 'READING_ONLY_LOCKED') return 'CLEAN_VIEW';
  if (interactionMode === 'READING_HIDE_ANNOTATIONS') {
    return tabBarHidden ? 'CLEAN_VIEW' : 'STANDARD';
  }
  return tabBarHidden ? 'FULL_SCREEN' : 'STANDARD';
}

export function nextReaderModeCycleStep(
  tabBarHidden: boolean,
  interactionMode: PdfAnnotationInteractionMode
): ReaderModeCycleStep {
  if (interactionMode === 'READING_HIDE_ANNOTATIONS') {
    return {
      stage: 'STANDARD',
      tabBarHidden: false,
      interactionMode: 'READING_ANNOTATION',
    };
  }
  const currentStage = resolveReaderModeCycleStage(tabBarHidden, interactionMode);
  if (currentStage === 'STANDARD') {
    return {
      stage: 'FULL_SCREEN',
      tabBarHidden: true,
      interactionMode: 'READING_ANNOTATION',
    };
  }
  if (currentStage === 'FULL_SCREEN') {
    return {
      stage: 'CLEAN_VIEW',
      tabBarHidden: true,
      interactionMode: 'READING_ONLY_LOCKED',
    };
  }
  return {
    stage: 'STANDARD',
    tabBarHidden: false,
    interactionMode: 'READING_ANNOTATION',
  };
}

export function toggleHideDrawnAnnotations(
  currentMode: PdfAnnotationInteractionMode,
  restoreMode: PdfAnnotationInteractionMode = 'READING_ANNOTATION'
): PdfAnnotationInteractionMode {
  if (currentMode === 'READING_HIDE_ANNOTATIONS') {
    return restoreMode === 'READING_HIDE_ANNOTATIONS' ? 'READING_ANNOTATION' : restoreMode;
  }
  return 'READING_HIDE_ANNOTATIONS';
}

export function stripDocumentExtension(rawTitle: string): string {
  const trimmed = (rawTitle || '').trim();
  if (!trimmed) return trimmed;
  const dotIdx = trimmed.lastIndexOf('.');
  if (dotIdx <= 0) return trimmed;
  const ext = trimmed.slice(dotIdx + 1).toLowerCase();
  if (['pdf', 'png', 'jpg', 'jpeg', 'webp', 'bmp', 'tif', 'tiff'].includes(ext)) {
    return trimmed.slice(0, dotIdx).trimEnd() || trimmed;
  }
  return trimmed;
}

export function formatElapsedMmSs(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(Number.isFinite(totalSeconds) ? totalSeconds : 0));
  const hrs = Math.floor(safe / 3600);
  const mins = Math.floor((safe % 3600) / 60);
  const secs = safe % 60;
  if (hrs > 0) {
    return `${hrs}:${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  }
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

export interface PdfWorkspacePolicyPrefs {
  tabLayoutMode: TabLayoutMode;
  visibility: WorkspaceVisibility;
  restorePreviousWorkspace: boolean;
  quickActionConfig: BottomQuickActionConfig;
  activeSessionId: string | null;
  secondarySplitSessionId: string | null;
  splitDirection: SplitDirection;
  splitRatio: number;
  tabBarHidden?: boolean;
  interactionMode?: PdfAnnotationInteractionMode;
}

export interface PdfResponsiveWorkspaceMetrics {
  logicalWidthPx: number;
  logicalHeightPx: number;
  isLandscape: boolean;
  isExpandedDesktop: boolean;
  isCompactPhonePortrait: boolean;
  effectiveMinReadableTabWidthPx: number;
  showPersistentTabStrip: boolean;
  showCompactActiveTabChip: boolean;
  showNavigationRailByDefault: boolean;
  showRightInspectorSlot: boolean;
  canSplitSideBySide: boolean;
  canSplitTopBottom: boolean;
  showQuickActionLabels: boolean;
  reserveBottomBarSpace: boolean;
}

export function resolveWebPdfWorkspaceMetrics(params: {
  logicalWidthPx: number;
  logicalHeightPx: number;
  rootFontScale?: number;
  layoutMode: TabLayoutMode;
  visibility: WorkspaceVisibility;
  openTabCount: number;
  quickActionVisible: boolean;
  tabBarHidden?: boolean;
}): PdfResponsiveWorkspaceMetrics {
  const safeW = Math.max(240, Math.round(params.logicalWidthPx || 360));
  const safeH = Math.max(280, Math.round(params.logicalHeightPx || 640));
  const safeFontScale = Math.min(2.2, Math.max(0.85, Number(params.rootFontScale) || 1.0));

  const isLandscape = safeW > safeH;
  const isExpandedDesktop = safeW >= 768;
  const isCompactPhonePortrait = safeW < 540 && !isLandscape;

  const minTabWidthPx = Math.min(
    180,
    Math.max(112, Math.round(112 * Math.min(1.45, Math.max(1.0, safeFontScale))))
  );
  const availableStripPx = Math.max(120, safeW - 108);
  const readableSlots = Math.max(1, Math.floor(availableStripPx / minTabWidthPx));

  const stripAllowed = params.visibility === 'STANDARD' && !params.tabBarHidden;
  const adaptiveWantsStrip =
    isExpandedDesktop ||
    (isLandscape && readableSlots >= 2) ||
    (readableSlots >= 3 && params.openTabCount <= readableSlots);

  const showPersistentTabStrip =
    stripAllowed &&
    (params.layoutMode === 'ALWAYS_COMPACT_TABS'
      ? true
      : params.layoutMode === 'USE_TAB_MANAGER'
      ? false
      : adaptiveWantsStrip);

  const showCompactActiveTabChip =
    params.visibility === 'STANDARD' && !params.tabBarHidden && !showPersistentTabStrip;

  return {
    logicalWidthPx: safeW,
    logicalHeightPx: safeH,
    isLandscape,
    isExpandedDesktop,
    isCompactPhonePortrait,
    effectiveMinReadableTabWidthPx: minTabWidthPx,
    showPersistentTabStrip,
    showCompactActiveTabChip,
    showNavigationRailByDefault: isExpandedDesktop,
    showRightInspectorSlot: safeW >= 960,
    canSplitSideBySide: safeW >= 620,
    canSplitTopBottom: safeH >= 520,
    showQuickActionLabels: isExpandedDesktop,
    reserveBottomBarSpace: params.visibility === 'STANDARD' && params.quickActionVisible,
  };
}

