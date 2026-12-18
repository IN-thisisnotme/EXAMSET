import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  ArrowRight,
  Bookmark,
  ChevronLeft,
  ChevronRight,
  // [DEPRECATED 2026-12-09] Reason: Permanently mounted bottom scrubber retired in Stage 4B in favor of PdfStudioFloatingPageHud. Restore if: always-visible scrubber is re-enabled.
  // ChevronsLeft,
  // ChevronsRight,
  Columns2,
  Crop,
  Download,
  ExternalLink,
  Eye,
  EyeOff,
  FileImage,
  FilePlus2,
  Minimize2,
  Printer,
  RotateCw,
  Ruler,
  ScrollText,
  Search,
  Sparkles,
  Square,
  Trash2,
  X,
  ZoomIn,
  ZoomOut,
} from 'lucide-react';
import { type QuestionPaper } from '../../types/exam';
import {
  cloneMaskTapeBoxes,
  clonePageAnnotationsPayload,
  computeFocalZoomScroll,
  createDefaultSearchFilters,
  createEmptyPageAnnotations,
  getAppearanceSurfacePalette,
  getStudyDocProgressPercent,
  detectAndValidateDocumentSignature,
  getTwoPageSpreadPairs,
  isStudyDocPageBookmarked,
  mapPenFamilyToHighlightKind,
  normalizeDocumentViewerPrefs,
  normalizeRotationDegrees,
  normalizeStudyDocBookmarks,
  parseDirectPageInput,
  removeStudyDocBookmark,
  resolveActiveOutlineChapterTitle,
  resolveWebPdfInteractionBehavior,
  resolveWebPdfWorkspaceMetrics,
  upsertStudyDocBookmark,
  type BookmarkImportance,
  type CanvasObjectAnnotation,
  type CoverSheetState,
  type DocumentAnnotationRecord,
  type DocumentOutlineNode,
  type DocumentSession,
  type DocumentViewerPrefs,
  type HierarchicalBookmark,
  type ImportQuotaState,
  type LayerVisibilityPrefs,
  type MaskTapeBox,
  type NormalizedRect,
  type PageAnnotationsPayload,
  type PageSearchIndexRecord,
  type PdfAnnotationInteractionMode,
  type PdfLinkHitbox,
  type PenPresetItem,
  type QuickActionId,
  type ReadingAppearance,
  type ReadingHistoryEntry,
  type ReadingMode,
  type SplitDirection,
  type StudioTool,
  type StudyDocBookmarkEntry,
  type StudyDocIndexSummary,
  type StudyDocSearchFilters,
  type StudyDocSearchMatch,
  type StudyDocumentRecord,
  type ZoomMode,
} from '../../types/studyDocs';
import { StudyDocsIdbStore } from '../../data/studyDocsIdbStore';
import { usePdfWorkspaceSessions } from '../../hooks/usePdfWorkspaceSessions';
import {
  MEANINGFUL_SCROLL_DELTA_PX,
  isMeaningfulScrollDelta,
  resolveDominantVisiblePage,
  resolveTabDisplayTitle,
  type VisiblePageIntersection,
} from '../../utils/pdfWorkspaceSessions';
import {
  buildWebRenderDiagnostic,
  createDocumentRenderCache,
  createWebSessionPasswordVault,
  extractStudyDocPageTextRuns,
  extractStudyDocPageTextWithFallback,
  openPdfDocumentHandle,
  probeStudyDocument,
  renderImageBytesToCanvas,
  renderStudyDocumentPage,
  sanitizeWebErrorNoSecrets,
  StudyDocRenderError,
  type OpenStudyPdfHandle,
  type PositionedPdfTextItem,
  type StudyDocRenderDiagnostic,
} from '../../utils/pdfRendererAdapter';
import {
  computeWebIndexSummary,
  indexStudyDocIncrementalWeb,
  searchIndexedDocumentsInMemory,
  type WebSearchIndexingProgress,
} from '../../utils/pdfSearchIndexEngine';
import {
  collectBookmarkDescendantIds,
  deleteCustomOutlineRecursive,
  exportBookmarksToJson,
  exportBookmarksToMarkdown,
  insertCustomOutlineChild,
  legacyBookmarksToHierarchical,
  parseImportedBookmarksJson,
  parseImportedBookmarksMarkdown,
  renameCustomOutlineRecursive,
  sanitizeBookmarkColor,
  sanitizeBookmarkText,
  wouldCreateBookmarkCycle,
} from '../../utils/studyDocBookmarks';
import {
  checkImportPreflight,
  estimateAvailableStorageBytes,
  getDefaultReadingAppearance,
  getDefaultReadingMode,
  getPdfImportQuotaState,
  getPresetLimitBytes,
  savePdfImportQuotaState,
  setDefaultReadingAppearance,
  setDefaultReadingMode,
} from '../../utils/pdfImportPolicy';
// [DEPRECATED 2026-12-14] Reason: Dynamically imported inside export handlers so studyDocPdfExporter does not inflate initial PdfStudioTab chunk. Restore if: synchronous exporter usage is required.
// import {
//   exportAnnotatedDocumentAsPdf,
//   exportAnnotatedSingleImageAsPng,
// } from '../../utils/studyDocPdfExporter';
import {
  collectReferencedImageAssetRefs,
  getCachedCanvasImageElementSync,
  loadCachedCanvasImageElement,
  preloadCanvasImageAssets,
  processAndImportCanvasImageFile,
} from '../../utils/studyDocImageAssets';
import { PdfReaderThemeScope, useTheme } from '../../theme/ThemeProvider';
import {
  PDF_READER_CHARCOAL_PALETTE,
  resolveWebPdfReaderBackAction,
} from '../../theme/pdfReaderTheme';
import { resolveCardSurfaceCss } from '../../theme/colors';
import { createRetryableLazy, LazySuspenseBoundary, prefetchChunk } from '../LazyChunkErrorBoundary';
import type { HighlightVariant, ShapeVariant } from '../pdfstudio/PdfStudioAnnotationCanvas';
import { PdfStudioFloatingPageHud } from '../pdfstudio/PdfStudioFloatingPageHud';
import type { NavDrawerTab } from '../pdfstudio/PdfStudioNavDrawer';
import {
  PdfStudioDocumentTabStrip,
  PdfStudioTopCommandBar,
  type PdfTabContextActions,
} from '../pdfstudio/PdfStudioTabStrip';
import {
  PdfStudioBottomQuickActionBar,
  PdfStudioFloatingAnnotationToolbar,
} from '../pdfstudio/PdfStudioToolbars';
import {
  PdfStudioSplitControlBar,
  PdfStudioSplitDividerHandle,
} from '../pdfstudio/PdfStudioSplitControls';
import { PdfStudioCollapsedCornerHud } from '../pdfstudio/PdfStudioCollapsedCornerHud';
import { usePdfAudioStudio } from '../../hooks/usePdfAudioStudio';
import {
  PdfStudioPageDiagnosticCard,
  PdfStudioPasswordModal,
} from '../pdfstudio/PdfStudioDiagnosticUi';

const LazyPdfStudioLibraryView = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioLibraryView');
    return { default: m.PdfStudioLibraryView };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioAnnotationCanvas = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioAnnotationCanvas');
    return { default: m.PdfStudioAnnotationCanvas };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioSearchPanel = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioSearchPanel');
    return { default: m.PdfStudioSearchPanel };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioBookmarkEditorModal = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioBookmarksComponents');
    return { default: m.PdfStudioBookmarkEditorModal };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioBookmarkImportModal = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioBookmarksComponents');
    return { default: m.PdfStudioBookmarkImportModal };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioNavDrawer = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioNavDrawer');
    return { default: m.PdfStudioNavDrawer };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioSettingsModal = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioSettingsModal');
    return { default: m.PdfStudioSettingsModal };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioViewSettingPanel = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioViewSettingPanel');
    return { default: m.PdfStudioViewSettingPanel };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioColorTagModal = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioTabManagerModal');
    return { default: m.PdfStudioColorTagModal };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioDocInfoModal = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioTabManagerModal');
    return { default: m.PdfStudioDocInfoModal };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioMoveGroupModal = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioTabManagerModal');
    return { default: m.PdfStudioMoveGroupModal };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioPendingCloseModal = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioTabManagerModal');
    return { default: m.PdfStudioPendingCloseModal };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioRenameTabModal = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioTabManagerModal');
    return { default: m.PdfStudioRenameTabModal };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioTabManagerModal = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioTabManagerModal');
    return { default: m.PdfStudioTabManagerModal };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioMissingPresetRelinkModal = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioWorkspacePresetsModal');
    return { default: m.PdfStudioMissingPresetRelinkModal };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioSplitNarrowWarningModal = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioWorkspacePresetsModal');
    return { default: m.PdfStudioSplitNarrowWarningModal };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioWorkspacePresetsModal = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioWorkspacePresetsModal');
    return { default: m.PdfStudioWorkspacePresetsModal };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioQuickNotesSplitPane = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioSecondarySplitPane');
    return { default: m.PdfStudioQuickNotesSplitPane };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioSecondarySplitPane = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioSecondarySplitPane');
    return { default: m.PdfStudioSecondarySplitPane };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioTabSwitcherSheet = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioTabSwitcherSheet');
    return { default: m.PdfStudioTabSwitcherSheet };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioAudioMiniSheet = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioAudioMiniSheet');
    return { default: m.PdfStudioAudioMiniSheet };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioAudioLivePill = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioAudioLivePill');
    return { default: m.PdfStudioAudioLivePill };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioMoreDrawer = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioMoreDrawer');
    return { default: m.PdfStudioMoreDrawer };
  } catch (err) {
    throw err;
  }
});
const LazyPdfStudioPageOverviewModal = createRetryableLazy(async () => {
  try {
    const m = await import('../pdfstudio/PdfStudioPageOverviewModal');
    return { default: m.PdfStudioPageOverviewModal };
  } catch (err) {
    throw err;
  }
});

const prefetchLibraryChunk = () => prefetchChunk(() => import('../pdfstudio/PdfStudioLibraryView'));
const prefetchCanvasChunk = () =>
  prefetchChunk(() => import('../pdfstudio/PdfStudioAnnotationCanvas'));
const prefetchFloatingToolbarChunk = () =>
  prefetchChunk(() => import('../pdfstudio/PdfStudioFloatingToolbar'));
const prefetchSearchChunk = () => prefetchChunk(() => import('../pdfstudio/PdfStudioSearchPanel'));
const prefetchStudioReaderChunks = () => {
  void prefetchCanvasChunk();
  void prefetchFloatingToolbarChunk();
};

interface PdfStudioTabProps {
  documents: StudyDocumentRecord[];
  requestedDocId: string | null;
  currentPaper?: QuestionPaper | null;
  onClearRequestedDocId: () => void;
  onRefreshDocuments: () => Promise<void>;
  onNotify?: (msg: string) => void;
  registerBackHandler?: (handler: (() => boolean) | null) => void;
  onActiveDocumentChange?: (docId: string | null) => void;
}

interface PageHistorySnapshot {
  payload: PageAnnotationsPayload;
  masks: MaskTapeBox[];
}

interface PageUndoRedoState {
  undo: PageHistorySnapshot[];
  redo: PageHistorySnapshot[];
}

type LayerKey = 'highlights' | 'ink' | 'textNotes' | 'shapes' | 'masks';

const INK_COLOR_PRESETS = ['#0F766E', '#DC2626', '#2563EB', '#FACC15', '#1E293B'];

function downloadBlobBytes(bytes: Uint8Array, fileName: string, mime: string): void {
  const safeCopy = new Uint8Array(bytes.byteLength);
  safeCopy.set(bytes);
  const blob = new Blob([safeCopy], { type: mime });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = fileName;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1500);
}

function emptyAnnotationRecord(docId: string, pageNumber: number): DocumentAnnotationRecord {
  return {
    id: docId ? `${docId}:${pageNumber}` : `temp:${pageNumber}`,
    documentId: docId,
    pageNumber,
    annotations: createEmptyPageAnnotations(),
    masks: [],
    updatedAt: Date.now(),
  };
}

export const PdfStudioTab: React.FC<PdfStudioTabProps> = ({
  documents,
  requestedDocId,
  currentPaper,
  onClearRequestedDocId,
  onRefreshDocuments,
  onNotify,
  registerBackHandler,
  onActiveDocumentChange,
}) => {
  const { colors: outerColors, tokens } = useTheme();
  const renderCacheRef = useRef(createDocumentRenderCache(64 * 1024 * 1024));
  const thumbCacheRef = useRef(createDocumentRenderCache(24 * 1024 * 1024));
  const pdfHandleRef = useRef<OpenStudyPdfHandle | null>(null);
  const pageTextCacheRef = useRef<Map<number, string>>(new Map());
  const pageTextRunsCacheRef = useRef<Map<number, PositionedPdfTextItem[]>>(new Map());
  const searchAbortRef = useRef<AbortController | null>(null);
  const scrollContainerRef = useRef<HTMLDivElement | null>(null);
  const workspaceRootRef = useRef<HTMLDivElement | null>(null);
  const pageSlotRefs = useRef<Map<number, HTMLDivElement>>(new Map());
  const scrollSaveTimerRef = useRef<number | null>(null);
  const historySaveTimerRef = useRef<number | null>(null);
  const suppressScrollTrackingUntilRef = useRef<number>(0);
  const loadedSessionIdRef = useRef<string | null>(null);
  const bindGenerationRef = useRef<number>(0);
  const userClosedToLibraryRef = useRef<boolean>(false);
  const hasSyncedStartupSessionRef = useRef<boolean>(false);
  const currentPageRef = useRef<number>(0);
  const scrollOffsetRef = useRef<number>(0);
  const restoreTargetRef = useRef<{
    sessionId: string;
    page: number;
    scrollOffset: number;
    active: boolean;
  } | null>(null);
  const lastHudScrollAnchorRef = useRef<number>(0);
  const hudFadeTimerRef = useRef<number | null>(null);
  const navDrawerTriggerRef = useRef<HTMLButtonElement>(null);
  const historyCacheBySessionRef = useRef<Map<string, Record<number, PageUndoRedoState>>>(new Map());
  const backStackBySessionRef = useRef<Map<string, number[]>>(new Map());
  const forwardStackBySessionRef = useRef<Map<string, number[]>>(new Map());
  const searchQueryBySessionRef = useRef<Map<string, string>>(new Map());
  const searchResultsBySessionRef = useRef<Map<string, StudyDocSearchMatch[]>>(new Map());
  // Chunk 4B-1c: process-memory-only password vault (never persisted or logged)
  const sessionPasswordsRef = useRef<ReturnType<typeof createWebSessionPasswordVault>>(
    createWebSessionPasswordVault()
  );
  const unlockPromptSuppressedRef = useRef<Set<string>>(new Set());

  const [activeDoc, setActiveDoc] = useState<StudyDocumentRecord | null>(null);
  const colors = activeDoc ? PDF_READER_CHARCOAL_PALETTE : outerColors;
  const [docBytes, setDocBytes] = useState<Uint8Array | null>(null);
  const [currentPage, setCurrentPage] = useState<number>(0);
  currentPageRef.current = currentPage;

  const handleEvictInactiveDocs = useCallback((activeDocIds: Set<string>) => {
    renderCacheRef.current.evictInactiveDocuments(activeDocIds);
  }, []);

  const workspaceSessions = usePdfWorkspaceSessions({
    documents,
    onEvictInactiveDocs: handleEvictInactiveDocs,
    onNotify,
  });
  const workspacePolicyPrefs = workspaceSessions.policyPrefs;

  useEffect(() => {
    const runPrefetch = () => {
      void prefetchLibraryChunk();
      prefetchStudioReaderChunks();
      void prefetchSearchChunk();
    };
    const win =
      typeof window !== 'undefined'
        ? (window as Window & {
            requestIdleCallback?: (cb: () => void, opts?: { timeout: number }) => number;
            cancelIdleCallback?: (id: number) => void;
          })
        : null;
    if (win?.requestIdleCallback) {
      const idleId = win.requestIdleCallback(runPrefetch, { timeout: 1200 });
      return () => {
        win.cancelIdleCallback?.(idleId);
      };
    }
    const timer = setTimeout(runPrefetch, 600);
    return () => clearTimeout(timer);
  }, []);

  // Viewport sizing for Fit Width / Fit Page / Two-Page responsive spread & reflow
  const [stageViewportSize, setStageViewportSize] = useState<{ w: number; h: number }>({
    w: 780,
    h: 580,
  });
  const [workspaceViewportMetricsInput, setWorkspaceViewportMetricsInput] = useState<{
    w: number;
    h: number;
    fontScale: number;
  }>(() => ({
    w: typeof window !== 'undefined' ? window.innerWidth : 960,
    h: typeof window !== 'undefined' ? window.innerHeight : 720,
    fontScale: 1.0,
  }));

  // Rendered bitmap map + per-page aspect dimensions + links + outlines + history
  const [renderedPages, setRenderedPages] = useState<
    Record<number, { canvas: HTMLCanvasElement; width: number; height: number }>
  >({});
  const [pageDimsMap, setPageDimsMap] = useState<Record<number, { w: number; h: number }>>({});
  const [visibleContinuousPages, setVisibleContinuousPages] = useState<number[]>([0]);
  const [renderingPage, setRenderingPage] = useState<boolean>(false);
  const [renderError, setRenderError] = useState<string | null>(null);
  const [docDiagnostic, setDocDiagnostic] = useState<StudyDocRenderDiagnostic | null>(null);
  const [pageDiagnostics, setPageDiagnostics] = useState<Record<number, StudyDocRenderDiagnostic>>({});
  const [renderingPagesSet, setRenderingPagesSet] = useState<Record<number, boolean>>({});
  const [renderRetryNonce, setRenderRetryNonce] = useState<number>(0);
  const [pendingSessionUnlock, setPendingSessionUnlock] = useState<{
    doc: StudyDocumentRecord;
    pageNumber?: number;
    message: string;
    isBadPassword: boolean;
    attemptNonce: number;
    busy?: boolean;
  } | null>(null);
  const [pendingReaderImportPassword, setPendingReaderImportPassword] = useState<{
    bytes: Uint8Array;
    file: File;
    message: string;
    isBadPassword: boolean;
    attemptNonce: number;
    busy?: boolean;
  } | null>(null);

  const [embeddedOutline, setEmbeddedOutline] = useState<DocumentOutlineNode[]>([]);
  const [linksByPage, setLinksByPage] = useState<Record<number, PdfLinkHitbox[]>>({});
  const [pageTextRunsByPage, setPageTextRunsByPage] = useState<
    Record<number, PositionedPdfTextItem[]>
  >({});
  const [readingHistory, setReadingHistory] = useState<ReadingHistoryEntry[]>([]);
  const [pendingExternalUri, setPendingExternalUri] = useState<string | null>(null);

  // Navigation Drawer, Back/Forward stacks, Direct Page Jump Modal, Presentation & Settings
  const [showNavDrawer, setShowNavDrawer] = useState<boolean>(false);
  const [hasOpenedNavDrawer, setHasOpenedNavDrawer] = useState<boolean>(false);
  useEffect(() => {
    if (showNavDrawer) setHasOpenedNavDrawer(true);
  }, [showNavDrawer]);
  const [jumpBackStack, setJumpBackStack] = useState<number[]>([]);
  const [jumpForwardStack, setJumpForwardStack] = useState<number[]>([]);
  const [showJumpModal, setShowJumpModal] = useState<boolean>(false);
  const [jumpInputDraft, setJumpInputDraft] = useState<string>('1');
  const [jumpError, setJumpError] = useState<string | null>(null);
  const [isPresentationMode, setIsPresentationMode] = useState<boolean>(false);

  // Reader View/Appearance/Ruler Popover & Custom Zoom
  const [showViewPanel, setShowViewPanel] = useState<boolean>(false);
  const [showSettingsModal, setShowSettingsModal] = useState<boolean>(false);
  const [quotaState, setQuotaState] = useState<ImportQuotaState>(() => getPdfImportQuotaState());
  const [defaultAppearance, setDefaultAppearance] = useState<ReadingAppearance>(() =>
    getDefaultReadingAppearance()
  );
  const [defaultReadingMode, setDefaultReadingMode] = useState<ReadingMode>(() =>
    getDefaultReadingMode()
  );
  const [draggingRuler, setDraggingRuler] = useState<boolean>(false);

  // Annotations & Toolkit
  const [annotationsByPage, setAnnotationsByPage] = useState<
    Map<number, DocumentAnnotationRecord>
  >(() => new Map());
  const [historyByPage, setHistoryByPage] = useState<Record<number, PageUndoRedoState>>({});

  const [activeTool, setActiveTool] = useState<StudioTool>(
    () => workspacePolicyPrefs.quickActionConfig.floatingCapsuleActiveTool ?? 'PAN_ZOOM'
  );
  const [activePenPreset, setActivePenPreset] = useState<PenPresetItem | undefined>(() => {
    const cfg = workspacePolicyPrefs.quickActionConfig;
    const list = cfg.floatingCapsulePenPresets;
    return list?.find((p) => p.id === cfg.floatingCapsuleActivePresetId) ?? list?.[0];
  });
  useEffect(() => {
    const cfg = workspacePolicyPrefs.quickActionConfig;
    const list = cfg.floatingCapsulePenPresets;
    if (!list || list.length === 0) return;
    const matched = list.find((p) => p.id === cfg.floatingCapsuleActivePresetId) ?? list[0];
    setActivePenPreset(matched);
  }, [
    workspacePolicyPrefs.quickActionConfig.floatingCapsuleActivePresetId,
    workspacePolicyPrefs.quickActionConfig.floatingCapsulePenPresets,
  ]);
  const [shapeVariant, setShapeVariant] = useState<ShapeVariant>('AUTO');
  const [highlightVariant, setHighlightVariant] = useState<HighlightVariant>(() =>
    activePenPreset ? mapPenFamilyToHighlightKind(activePenPreset.family) : 'FREEHAND'
  );
  const [activeColorHex, setActiveColorHex] = useState<string>(
    () => workspacePolicyPrefs.quickActionConfig.floatingCapsuleColorHex ?? '#FACC15'
  );
  const [strokeWidthNorm, setStrokeWidthNorm] = useState<number>(
    () => workspacePolicyPrefs.quickActionConfig.floatingCapsuleStrokeWidthNorm ?? 0.004
  );
  const [hasLassoSelection, setHasLassoSelection] = useState<boolean>(false);
  const lastDrawingToolRef = useRef<StudioTool>('INK');
  useEffect(() => {
    if (activeTool !== 'ERASER' && activeTool !== 'PAN_ZOOM') {
      lastDrawingToolRef.current = activeTool;
    }
  }, [activeTool]);

  const [showLayerPanel, setShowLayerPanel] = useState<boolean>(false);
  const [showCoverPanel, setShowCoverPanel] = useState<boolean>(false);
  const [showFloatingPageHud, setShowFloatingPageHud] = useState<boolean>(false);
  const [showFloatingPageHudPill, setShowFloatingPageHudPill] = useState<boolean>(false);
  const [showExportPrintModal, setShowExportPrintModal] = useState<boolean>(false);
  const [clearLayerTarget, setClearLayerTarget] = useState<LayerKey>('highlights');
  const [exportProgress, setExportProgress] = useState<string | null>(null);

  // Search, Hierarchical Bookmarks & OCR Bridge State
  const indexAbortRef = useRef<AbortController | null>(null);
  const [showSearchPanel, setShowSearchPanel] = useState<boolean>(false);
  const [searchQuery, setSearchQuery] = useState<string>('');
  const [searchFilters, setSearchFilters] = useState<StudyDocSearchFilters>(() =>
    createDefaultSearchFilters(1)
  );
  const [searching, setSearching] = useState<boolean>(false);
  const [isIndexingPaused, setIsIndexingPaused] = useState<boolean>(false);
  const [searchProgress, setSearchProgress] = useState<WebSearchIndexingProgress | null>(null);
  const [searchResults, setSearchResults] = useState<StudyDocSearchMatch[]>([]);
  const [activeSearchMatchIndex, setActiveSearchMatchIndex] = useState<number>(-1);
  const [searchResultsStale, setSearchResultsStale] = useState<boolean>(false);
  const [allPageIndexesByDoc, setAllPageIndexesByDoc] = useState<
    Map<string, PageSearchIndexRecord[]>
  >(() => new Map());
  const [allAnnotationsMapByDoc, setAllAnnotationsMapByDoc] = useState<
    Map<string, Map<number, DocumentAnnotationRecord>>
  >(() => new Map());
  const [hierarchicalBookmarksByDoc, setHierarchicalBookmarksByDoc] = useState<
    Map<string, HierarchicalBookmark[]>
  >(() => new Map());

  // [DEPRECATED 2026-12-08] Reason: Replaced flat bookmark modal state with hierarchical bookmark editor and import modal. Restore if: reverting Stage 3 bookmarks.
  // const [showBookmarkModal, setShowBookmarkModal] = useState<boolean>(false);
  // const [bookmarkLabelDraft, setBookmarkLabelDraft] = useState<string>('');
  const [showHierarchicalBookmarkEditor, setShowHierarchicalBookmarkEditor] =
    useState<boolean>(false);
  const [editingBookmarkItem, setEditingBookmarkItem] =
    useState<HierarchicalBookmark | null>(null);
  const [bookmarkEditorIsFolder, setBookmarkEditorIsFolder] = useState<boolean>(false);
  const [bookmarkEditorParentId, setBookmarkEditorParentId] = useState<string | null>(null);
  const [showBookmarkImportModal, setShowBookmarkImportModal] = useState<boolean>(false);

  // Chunk 2C & 2E: Tab Manager, Workspace Presets, Split-Screen & Context Action Modals
  const importDeviceFileInputRef = useRef<HTMLInputElement | null>(null);
  const relinkFileInputRef = useRef<HTMLInputElement | null>(null);
  const canvasImageFileInputRef = useRef<HTMLInputElement | null>(null);
  const splitContainerRef = useRef<HTMLDivElement | null>(null);
  const [showTabManagerModal, setShowTabManagerModal] = useState<boolean>(false);
  const [showPresetsModal, setShowPresetsModal] = useState<boolean>(false);
  const [pendingRelinkOldDocId, setPendingRelinkOldDocId] = useState<string | null>(null);
  const [pendingNarrowSplitTarget, setPendingNarrowSplitTarget] = useState<{
    secondarySessionId?: string | null;
  } | null>(null);
  const [splitScratchNotes, setSplitScratchNotes] = useState<string>(() => {
    try {
      return typeof localStorage !== 'undefined'
        ? localStorage.getItem('examset_pdf_split_scratch_notes_v1') || ''
        : '';
    } catch {
      return '';
    }
  });
  const [secondaryAnnotationSyncVersion, setSecondaryAnnotationSyncVersion] = useState<number>(0);
  const [renameTargetSession, setRenameTargetSession] = useState<DocumentSession | null>(null);
  const [colorTagTargetSession, setColorTagTargetSession] = useState<DocumentSession | null>(null);
  const [moveGroupTargetSession, setMoveGroupTargetSession] = useState<DocumentSession | null>(null);
  const [infoTargetDoc, setInfoTargetDoc] = useState<StudyDocumentRecord | null>(null);
  const [requestedDrawerTab, setRequestedDrawerTab] = useState<NavDrawerTab | null>(null);
  const [isImmersiveChromeRevealed, setIsImmersiveChromeRevealed] = useState<boolean>(false);
  const [immersiveInteractionNonce, setImmersiveInteractionNonce] = useState<number>(0);

  // Chunk 4B-1b: Full-screen chrome collapse, Tab Switcher sheet, Audio notes recorder, and Browser Fullscreen
  const [isChromeCollapsed, setIsChromeCollapsed] = useState<boolean>(false);
  const [showCollapsedPenCapsule, setShowCollapsedPenCapsule] = useState<boolean>(false);
  const [showTabSwitcherSheet, setShowTabSwitcherSheet] = useState<boolean>(false);
  const [showAudioSheet, setShowAudioSheet] = useState<boolean>(false);
  const [showMoreDrawer, setShowMoreDrawer] = useState<boolean>(false);
  const [showPageOverview, setShowPageOverview] = useState<boolean>(false);
  const canToggleBrowserFullscreen =
    typeof document !== 'undefined' && Boolean(document.fullscreenEnabled);
  const [isBrowserFullscreen, setIsBrowserFullscreen] = useState<boolean>(false);


  const documentsById = useMemo(
    () => new Map(documents.map((d) => [d.id, d])),
    [documents]
  );
  const groupsById = useMemo(
    () => new Map(workspaceSessions.tabGroups.map((g) => [g.id, g])),
    [workspaceSessions.tabGroups]
  );

  const hasDuplicateDocViews = useMemo(() => {
    if (!activeDoc) return false;
    return workspaceSessions.openSessions.filter((s) => s.documentId === activeDoc.id).length > 1;
  }, [activeDoc, workspaceSessions.openSessions]);

  const viewerPrefs = useMemo(() => {
    const base = normalizeDocumentViewerPrefs(activeDoc?.viewerPrefs);
    const sess = workspaceSessions.activeSession;
    if (!sess || !activeDoc || sess.documentId !== activeDoc.id) {
      return base;
    }
    return normalizeDocumentViewerPrefs({
      ...base,
      readingMode: sess.readingMode,
      zoomMode: sess.zoomMode,
      zoomScale: sess.zoomScale,
      readingAppearance: sess.readingAppearance,
      brightness: sess.brightness,
      contrast: sess.contrast,
      pageRotations: { ...sess.viewRotationByPage },
    });
  }, [activeDoc, workspaceSessions.activeSession]);

  const readingMode: ReadingMode = viewerPrefs.readingMode || 'CONTINUOUS';
  const zoomMode: ZoomMode = viewerPrefs.zoomMode || 'FIT_WIDTH';
  const zoomScale: number = viewerPrefs.zoomScale || 1.0;
  const readingAppearance: ReadingAppearance = viewerPrefs.readingAppearance || 'LIGHT';
  const brightness: number = viewerPrefs.brightness ?? 1.0;
  const contrast: number = viewerPrefs.contrast ?? 1.0;
  const readingRuler = viewerPrefs.readingRuler || {
    enabled: false,
    yNorm: 0.42,
    heightNorm: 0.08,
    opacity: 0.24,
  };

  const workspaceVisibility = workspacePolicyPrefs.visibility;
  const tabBarHidden = Boolean(workspacePolicyPrefs.tabBarHidden);
  const interactionMode: PdfAnnotationInteractionMode =
    workspacePolicyPrefs.interactionMode ?? 'READING_ANNOTATION';
  const interactionBehavior = useMemo(
    () => resolveWebPdfInteractionBehavior(interactionMode, viewerPrefs, activeTool),
    [interactionMode, viewerPrefs, activeTool]
  );

  const effectiveChromeVisible =
    !isPresentationMode &&
    !isChromeCollapsed &&
    (workspaceVisibility === 'STANDARD' ||
      (workspaceVisibility === 'IMMERSIVE' && isImmersiveChromeRevealed));

  useEffect(() => {
    if (interactionMode !== 'READING_ANNOTATION') {
      setShowCollapsedPenCapsule(false);
    }
  }, [interactionMode]);

  useEffect(() => {
    if (typeof document === 'undefined') return;
    const syncFs = () => setIsBrowserFullscreen(Boolean(document.fullscreenElement));
    document.addEventListener('fullscreenchange', syncFs);
    return () => document.removeEventListener('fullscreenchange', syncFs);
  }, []);

  const toggleBrowserFullscreen = useCallback(async () => {
    if (typeof document === 'undefined') return;
    try {
      if (document.fullscreenElement) {
        await document.exitFullscreen?.();
      } else {
        await workspaceRootRef.current?.requestFullscreen?.();
      }
    } catch {
      // Browser may block fullscreen if outside user gesture
    }
  }, []);


  useEffect(() => {
    setIsImmersiveChromeRevealed(workspaceVisibility === 'STANDARD');
  }, [workspaceVisibility]);

  useEffect(() => {
    if (
      !activeDoc ||
      isPresentationMode ||
      workspaceVisibility !== 'IMMERSIVE' ||
      !isImmersiveChromeRevealed ||
      showViewPanel ||
      showSearchPanel ||
      showLayerPanel ||
      showCoverPanel ||
      showNavDrawer ||
      showTabManagerModal ||
      showPresetsModal ||
      pendingNarrowSplitTarget !== null ||
      workspaceSessions.missingPresetRecovery !== null ||
      showSettingsModal ||
      showHierarchicalBookmarkEditor ||
      showBookmarkImportModal ||
      showJumpModal ||
      showFloatingPageHud ||
      showExportPrintModal
    ) {
      return;
    }
    const timer = window.setTimeout(() => {
      setIsImmersiveChromeRevealed(false);
    }, workspacePolicyPrefs.quickActionConfig.autoHideImmersiveMs);
    return () => window.clearTimeout(timer);
  }, [
    activeDoc,
    isPresentationMode,
    workspaceVisibility,
    isImmersiveChromeRevealed,
    immersiveInteractionNonce,
    workspacePolicyPrefs.quickActionConfig.autoHideImmersiveMs,
    showViewPanel,
    showSearchPanel,
    showLayerPanel,
    showCoverPanel,
    showNavDrawer,
    showTabManagerModal,
    showPresetsModal,
    pendingNarrowSplitTarget,
    workspaceSessions.missingPresetRecovery,
    showSettingsModal,
    showHierarchicalBookmarkEditor,
    showBookmarkImportModal,
    showJumpModal,
    showFloatingPageHud,
    showExportPrintModal,
  ]);

  const revealFloatingPageHudPill = useCallback(() => {
    setShowFloatingPageHudPill(true);
    if (hudFadeTimerRef.current !== null) {
      window.clearTimeout(hudFadeTimerRef.current);
      hudFadeTimerRef.current = null;
    }
  }, []);

  useEffect(() => {
    if (!activeDoc || isPresentationMode || showFloatingPageHud || !showFloatingPageHudPill) {
      return;
    }
    if (hudFadeTimerRef.current !== null) {
      window.clearTimeout(hudFadeTimerRef.current);
    }
    hudFadeTimerRef.current = window.setTimeout(() => {
      setShowFloatingPageHudPill(false);
      hudFadeTimerRef.current = null;
    }, 2400);
    return () => {
      if (hudFadeTimerRef.current !== null) {
        window.clearTimeout(hudFadeTimerRef.current);
        hudFadeTimerRef.current = null;
      }
    };
  }, [activeDoc, isPresentationMode, showFloatingPageHud, showFloatingPageHudPill, currentPage]);

  const touchImmersiveChrome = useCallback(() => {
    if (workspaceVisibility === 'IMMERSIVE') {
      setImmersiveInteractionNonce((n) => n + 1);
    }
  }, [workspaceVisibility]);

  const handleStageSingleTap = useCallback(() => {
    setShowFloatingPageHud(false);
    if (workspaceVisibility === 'IMMERSIVE') {
      setIsImmersiveChromeRevealed((v) => !v);
      setImmersiveInteractionNonce((n) => n + 1);
    }
  }, [workspaceVisibility]);

  const workspaceMetrics = useMemo(
    () =>
      resolveWebPdfWorkspaceMetrics({
        logicalWidthPx: workspaceViewportMetricsInput.w,
        logicalHeightPx: workspaceViewportMetricsInput.h,
        rootFontScale: workspaceViewportMetricsInput.fontScale,
        layoutMode: workspacePolicyPrefs.tabLayoutMode,
        visibility: effectiveChromeVisible ? 'STANDARD' : 'DISTRACTION_FREE',
        openTabCount: workspaceSessions.openSessions.length,
        quickActionVisible:
          effectiveChromeVisible && workspacePolicyPrefs.quickActionConfig.visible,
        tabBarHidden,
      }),
    [
      workspaceViewportMetricsInput,
      workspacePolicyPrefs,
      effectiveChromeVisible,
      workspaceSessions.openSessions.length,
      tabBarHidden,
    ]
  );

  // Compute responsive base width and effective scale based on ZoomMode & ReadingMode
  const isWideSpreadViewport = stageViewportSize.w >= 768;
  const baseStageWidthPx = useMemo(() => {
    const availW = Math.max(260, stageViewportSize.w - 40);
    if (readingMode === 'TWO_PAGE' && isWideSpreadViewport) {
      return Math.max(240, Math.floor((availW - 24) / 2));
    }
    return Math.min(920, availW);
  }, [stageViewportSize.w, readingMode, isWideSpreadViewport]);

  const effectiveZoomScale = useMemo(() => {
    const dims = pageDimsMap[currentPage] || { w: 760, h: 1075 };
    const rot = normalizeRotationDegrees(viewerPrefs.pageRotations?.[currentPage] ?? 0);
    const aspect = rot === 90 || rot === 270 ? dims.w / Math.max(1, dims.h) : dims.h / Math.max(1, dims.w);
    if (zoomMode === 'FIT_WIDTH') {
      return 1.0;
    }
    if (zoomMode === 'FIT_PAGE') {
      const availH = Math.max(300, stageViewportSize.h - 48);
      const naturalH = baseStageWidthPx * aspect;
      if (naturalH <= 1) return 1.0;
      return Math.max(0.45, Math.min(2.2, Number((availH / naturalH).toFixed(2))));
    }
    if (zoomMode === 'ACTUAL_100') {
      return Number(Math.max(0.55, Math.min(2.5, dims.w / Math.max(240, baseStageWidthPx))).toFixed(2));
    }
    return Math.max(0.5, Math.min(3.5, zoomScale));
  }, [zoomMode, zoomScale, pageDimsMap, currentPage, viewerPrefs.pageRotations, stageViewportSize.h, baseStageWidthPx]);

  // Measure workspace + scroll stage viewport size safely across orientation & display zoom changes
  useEffect(() => {
    const readRootFontScale = (): number => {
      if (typeof window === 'undefined' || typeof document === 'undefined') return 1.0;
      const rootPx = parseFloat(window.getComputedStyle(document.documentElement).fontSize || '16');
      return Number.isFinite(rootPx) && rootPx > 0 ? Math.min(2.2, Math.max(0.85, rootPx / 16)) : 1.0;
    };

    const update = () => {
      const stageEl = scrollContainerRef.current;
      const rootEl = workspaceRootRef.current;
      const vv = typeof window !== 'undefined' ? window.visualViewport : null;
      const winW = vv?.width || (typeof window !== 'undefined' ? window.innerWidth : 960);
      const winH = vv?.height || (typeof window !== 'undefined' ? window.innerHeight : 720);
      const rootW = rootEl?.clientWidth ? Math.max(240, rootEl.clientWidth) : Math.max(240, Math.round(winW));
      const rootH = Math.max(280, Math.round(winH));
      const fontScale = readRootFontScale();

      setWorkspaceViewportMetricsInput((prev) =>
        prev.w === rootW && prev.h === rootH && Math.abs(prev.fontScale - fontScale) < 0.01
          ? prev
          : { w: rootW, h: rootH, fontScale }
      );

      if (stageEl) {
        const nextW = Math.max(280, stageEl.clientWidth);
        const nextH = Math.max(320, stageEl.clientHeight);
        setStageViewportSize((prev) => (prev.w === nextW && prev.h === nextH ? prev : { w: nextW, h: nextH }));
      }
    };

    update();
    const ro = typeof ResizeObserver !== 'undefined' ? new ResizeObserver(update) : null;
    if (ro) {
      if (workspaceRootRef.current) ro.observe(workspaceRootRef.current);
      if (scrollContainerRef.current) ro.observe(scrollContainerRef.current);
    }
    window.addEventListener('resize', update);
    window.addEventListener('orientationchange', update);
    window.visualViewport?.addEventListener('resize', update);
    return () => {
      ro?.disconnect();
      window.removeEventListener('resize', update);
      window.removeEventListener('orientationchange', update);
      window.visualViewport?.removeEventListener('resize', update);
    };
  }, [activeDoc?.id, showNavDrawer, isPresentationMode]);

  const refreshStage3Stores = useCallback(async () => {
    const [allIndexes, allAnns, allHier] = await Promise.all([
      StudyDocsIdbStore.listAllPageIndexes(),
      StudyDocsIdbStore.getAllAnnotations(),
      StudyDocsIdbStore.listAllHierarchicalBookmarks(),
    ]);
    const idxMap = new Map<string, PageSearchIndexRecord[]>();
    for (const rec of allIndexes) {
      const arr = idxMap.get(rec.documentId) || [];
      arr.push(rec);
      idxMap.set(rec.documentId, arr);
    }
    const annMap = new Map<string, Map<number, DocumentAnnotationRecord>>();
    for (const a of allAnns) {
      let inner = annMap.get(a.documentId);
      if (!inner) {
        inner = new Map<number, DocumentAnnotationRecord>();
        annMap.set(a.documentId, inner);
      }
      inner.set(a.pageNumber, a);
    }
    const bmMap = new Map<string, HierarchicalBookmark[]>();
    for (const b of allHier) {
      const arr = bmMap.get(b.documentId) || [];
      arr.push(b);
      bmMap.set(b.documentId, arr);
    }
    setAllPageIndexesByDoc(idxMap);
    setAllAnnotationsMapByDoc(annMap);
    setHierarchicalBookmarksByDoc(bmMap);
    return { idxMap, annMap, bmMap };
  }, []);

  useEffect(() => {
    void refreshStage3Stores();
  }, [refreshStage3Stores]);

  const cancelActiveSearch = useCallback(() => {
    if (searchAbortRef.current) {
      searchAbortRef.current.abort();
      searchAbortRef.current = null;
    }
    if (indexAbortRef.current) {
      indexAbortRef.current.abort();
      indexAbortRef.current = null;
    }
    setSearching(false);
  }, []);

  const refreshReadingHistory = useCallback(async () => {
    const list = await StudyDocsIdbStore.listReadingHistory(40);
    setReadingHistory(list);
  }, []);

  const historyByPageRef = useRef(historyByPage);
  historyByPageRef.current = historyByPage;
  const jumpBackStackRef = useRef(jumpBackStack);
  jumpBackStackRef.current = jumpBackStack;
  const jumpForwardStackRef = useRef(jumpForwardStack);
  jumpForwardStackRef.current = jumpForwardStack;
  const searchQueryRef = useRef(searchQuery);
  searchQueryRef.current = searchQuery;
  const searchResultsRef = useRef(searchResults);
  searchResultsRef.current = searchResults;
  const activeDocRef = useRef(activeDoc);
  activeDocRef.current = activeDoc;
  const docBytesRef = useRef(docBytes);
  docBytesRef.current = docBytes;

  const saveCurrentSessionTransientState = useCallback(() => {
    const prevSessId = loadedSessionIdRef.current;
    if (!prevSessId) return;
    historyCacheBySessionRef.current.set(prevSessId, historyByPageRef.current);
    backStackBySessionRef.current.set(prevSessId, jumpBackStackRef.current);
    forwardStackBySessionRef.current.set(prevSessId, jumpForwardStackRef.current);
    searchQueryBySessionRef.current.set(prevSessId, searchQueryRef.current);
    searchResultsBySessionRef.current.set(prevSessId, searchResultsRef.current);
  }, []);

  const flushReadingCheckpoint = useCallback(
    (explicitPage?: number, explicitOffset?: number) => {
      if (scrollSaveTimerRef.current !== null) {
        window.clearTimeout(scrollSaveTimerRef.current);
        scrollSaveTimerRef.current = null;
      }
      const doc = activeDocRef.current;
      const sessId = loadedSessionIdRef.current;
      if (!doc || !sessId) return;
      const clampedPage = Math.max(
        0,
        Math.min(Math.max(0, doc.pageCount - 1), explicitPage ?? currentPageRef.current)
      );
      const safeOffset = Math.max(0, Math.round(explicitOffset ?? scrollOffsetRef.current ?? 0));
      void workspaceSessions.flushSessionProgress(sessId, clampedPage, safeOffset, doc.pageCount);
      void StudyDocsIdbStore.updateDocumentMetadata(doc.id, {
        lastOpenedPage: clampedPage,
        readingScrollOffset: safeOffset,
      });
    },
    [workspaceSessions]
  );

  const flushReadingCheckpointRef = useRef(flushReadingCheckpoint);
  flushReadingCheckpointRef.current = flushReadingCheckpoint;

  useEffect(() => {
    if (typeof window === 'undefined' || typeof document === 'undefined') return;
    const handleVisibility = () => {
      if (document.visibilityState === 'hidden') {
        flushReadingCheckpointRef.current();
      }
    };
    const handlePageHide = () => {
      flushReadingCheckpointRef.current();
    };
    document.addEventListener('visibilitychange', handleVisibility);
    window.addEventListener('pagehide', handlePageHide);
    window.addEventListener('beforeunload', handlePageHide);
    return () => {
      document.removeEventListener('visibilitychange', handleVisibility);
      window.removeEventListener('pagehide', handlePageHide);
      window.removeEventListener('beforeunload', handlePageHide);
    };
  }, []);

  const closeActiveDocument = useCallback(() => {
    flushReadingCheckpointRef.current();
    userClosedToLibraryRef.current = true;
    saveCurrentSessionTransientState();
    bindGenerationRef.current += 1;
    loadedSessionIdRef.current = null;
    restoreTargetRef.current = null;
    cancelActiveSearch();
    if (historySaveTimerRef.current !== null) window.clearTimeout(historySaveTimerRef.current);
    if (hudFadeTimerRef.current !== null) {
      window.clearTimeout(hudFadeTimerRef.current);
      hudFadeTimerRef.current = null;
    }
    pageTextCacheRef.current.clear();
    pageTextRunsCacheRef.current.clear();
    pageSlotRefs.current.clear();
    setShowSearchPanel(false);
    setSearchQuery('');
    setSearchProgress(null);
    setSearchResults([]);
    setActiveSearchMatchIndex(-1);
    setSearchResultsStale(false);
    setIsIndexingPaused(false);
    setShowHierarchicalBookmarkEditor(false);
    setShowBookmarkImportModal(false);
    setEditingBookmarkItem(null);
    setIsPresentationMode(false);
    setShowNavDrawer(false);
    setRequestedDrawerTab(null);
    setShowJumpModal(false);
    setShowFloatingPageHud(false);
    setShowFloatingPageHudPill(false);
    setShowExportPrintModal(false);
    setShowViewPanel(false);
    setShowPageOverview(false);
    setShowLayerPanel(false);
    setShowCoverPanel(false);
    setPendingExternalUri(null);
    setJumpBackStack([]);
    setJumpForwardStack([]);
    setEmbeddedOutline([]);
    setLinksByPage({});
    setPageTextRunsByPage({});
    setRenderedPages({});
    setPageDimsMap({});
    setActiveDoc(null);
    setDocBytes(null);
    setRenderError(null);
    setDocDiagnostic(null);
    setPageDiagnostics({});
    setRenderingPagesSet({});
    setPendingSessionUnlock(null);
    setPendingReaderImportPassword(null);
    setHistoryByPage({});
    setAnnotationsByPage(new Map());
    void pdfHandleRef.current?.dispose().catch(() => undefined);
    pdfHandleRef.current = null;
  }, [cancelActiveSearch, saveCurrentSessionTransientState]);

  // Wipe session passwords from memory when tabs close or document deletes or component unmounts
  useEffect(() => {
    const openDocIds = new Set(workspaceSessions.openSessions.map((s) => s.documentId));
    const existingIds = new Set(documents.map((d) => d.id));
    for (const d of documents) {
      if (!openDocIds.has(d.id)) {
        sessionPasswordsRef.current.clearDocument(d.id);
        unlockPromptSuppressedRef.current.delete(d.id);
      }
    }
    if (activeDoc && !existingIds.has(activeDoc.id)) {
      sessionPasswordsRef.current.clearDocument(activeDoc.id);
    }
  }, [workspaceSessions.openSessions, documents, activeDoc]);

  useEffect(() => {
    const clearPasswords = () => {
      sessionPasswordsRef.current.clearAll();
      unlockPromptSuppressedRef.current.clear();
    };
    window.addEventListener('beforeunload', clearPasswords);
    return () => {
      window.removeEventListener('beforeunload', clearPasswords);
      clearPasswords();
      flushReadingCheckpointRef.current();
      if (scrollSaveTimerRef.current !== null) window.clearTimeout(scrollSaveTimerRef.current);
      if (historySaveTimerRef.current !== null) window.clearTimeout(historySaveTimerRef.current);
      if (hudFadeTimerRef.current !== null) window.clearTimeout(hudFadeTimerRef.current);
      if (searchAbortRef.current) {
        searchAbortRef.current.abort();
        searchAbortRef.current = null;
      }
      if (indexAbortRef.current) {
        indexAbortRef.current.abort();
        indexAbortRef.current = null;
      }
      void pdfHandleRef.current?.dispose().catch(() => undefined);
      pdfHandleRef.current = null;
      renderCacheRef.current.clear();
      thumbCacheRef.current.clear();
    };
  }, []);

  useEffect(() => {
    onActiveDocumentChange?.(activeDoc?.id ?? null);
  }, [activeDoc?.id, onActiveDocumentChange]);

  useEffect(() => {
    return () => {
      onActiveDocumentChange?.(null);
    };
  }, [onActiveDocumentChange]);

  const executeReaderBackStep = useCallback((): boolean => {
    if (!activeDoc) return false;
    if (pendingSessionUnlock !== null) {
      unlockPromptSuppressedRef.current.add(pendingSessionUnlock.doc.id);
      setPendingSessionUnlock(null);
      return true;
    }
    if (pendingReaderImportPassword !== null) {
      setPendingReaderImportPassword(null);
      return true;
    }
    if (showPageOverview) {
      setShowPageOverview(false);
      return true;
    }
    const action = resolveWebPdfReaderBackAction({
      isPresentationMode,
      showMoreDrawer,
      showAudioSheet,
      showTabSwitcher: showTabSwitcherSheet,
      showJumpModal,
      showSettingsModal,
      showTabManagerModal,
      showPresetsModal,
      showHierarchicalBookmarkEditor,
      showBookmarkImportModal,
      hasOcrBridge: false, // OCR bridge removed in 4B-2d; field kept so the back-priority API stays stable
      hasPendingExternalUri: pendingExternalUri !== null,
      hasTabMetadataModal:
        renameTargetSession !== null ||
        colorTagTargetSession !== null ||
        moveGroupTargetSession !== null ||
        infoTargetDoc !== null ||
        workspaceSessions.pendingClosePrompt !== null,
      hasPendingNarrowSplitWarning: pendingNarrowSplitTarget !== null,
      hasMissingPresetRecovery: workspaceSessions.missingPresetRecovery !== null,
      showNavDrawer,
      showFloatingPageHud,
      showSearchPanel,
      showViewPanel,
      showLayerPanel,
      showCoverPanel,
      isChromeCollapsed,
      workspaceVisibility,
    });
    switch (action) {
      case 'EXIT_PRESENTATION':
        setIsPresentationMode(false);
        return true;
      case 'CLOSE_MORE_DRAWER':
        setShowMoreDrawer(false);
        return true;
      case 'CLOSE_AUDIO_SHEET':
        setShowAudioSheet(false);
        return true;
      case 'CLOSE_TAB_SWITCHER':
        setShowTabSwitcherSheet(false);
        return true;
      case 'CLOSE_JUMP_MODAL':
        setShowJumpModal(false);
        return true;
      case 'CLOSE_SETTINGS_MODAL':
        setShowSettingsModal(false);
        return true;
      case 'CLOSE_TAB_MANAGER':
        setShowTabManagerModal(false);
        return true;
      case 'CLOSE_PRESETS_MODAL':
        setShowPresetsModal(false);
        return true;
      case 'CLOSE_BOOKMARK_EDITOR':
        setShowHierarchicalBookmarkEditor(false);
        setEditingBookmarkItem(null);
        return true;
      case 'CLOSE_BOOKMARK_IMPORT':
        setShowBookmarkImportModal(false);
        return true;
      case 'CLOSE_OCR_BRIDGE':
        return true;
      case 'CLOSE_EXTERNAL_LINK':
        setPendingExternalUri(null);
        return true;
      case 'CLOSE_TAB_METADATA_MODAL':
        setRenameTargetSession(null);
        setColorTagTargetSession(null);
        setMoveGroupTargetSession(null);
        setInfoTargetDoc(null);
        workspaceSessions.dismissPendingClose();
        return true;
      case 'CLOSE_NARROW_SPLIT_WARNING':
        setPendingNarrowSplitTarget(null);
        return true;
      case 'CLOSE_MISSING_PRESET_RECOVERY':
        workspaceSessions.dismissMissingPresetRecovery();
        return true;
      case 'CLOSE_DRAWER':
        setShowNavDrawer(false);
        return true;
      case 'CLOSE_PAGE_HUD':
        setShowFloatingPageHud(false);
        return true;
      case 'CLOSE_SEARCH_PANEL':
        setShowSearchPanel(false);
        return true;
      case 'CLOSE_VIEW_PANEL':
        setShowViewPanel(false);
        return true;
      case 'CLOSE_LAYER_PANEL':
        setShowLayerPanel(false);
        return true;
      case 'CLOSE_COVER_PANEL':
        setShowCoverPanel(false);
        return true;
      case 'EXPAND_COLLAPSED_CHROME':
        setIsChromeCollapsed(false);
        setShowCollapsedPenCapsule(false);
        return true;
      case 'EXIT_VISIBILITY_MODE':
        workspaceSessions.setWorkspaceVisibility('STANDARD');
        return true;
      case 'CLOSE_DOCUMENT':
        closeActiveDocument();
        return true;
    }
  }, [
    activeDoc,
    showPageOverview,
    isPresentationMode,
    showMoreDrawer,
    showAudioSheet,
    showTabSwitcherSheet,
    showJumpModal,
    showSettingsModal,
    showTabManagerModal,
    showPresetsModal,
    showHierarchicalBookmarkEditor,
    showBookmarkImportModal,
    pendingExternalUri,
    renameTargetSession,
    colorTagTargetSession,
    moveGroupTargetSession,
    infoTargetDoc,
    pendingNarrowSplitTarget,
    showNavDrawer,
    showFloatingPageHud,
    showSearchPanel,
    showViewPanel,
    showLayerPanel,
    showCoverPanel,
    isChromeCollapsed,
    workspaceVisibility,
    workspaceSessions,
    closeActiveDocument,
  ]);

  useEffect(() => {
    if (!registerBackHandler) return;
    if (!activeDoc) {
      registerBackHandler(null);
      return;
    }
    registerBackHandler(executeReaderBackStep);
    return () => registerBackHandler(null);
  }, [registerBackHandler, activeDoc, executeReaderBackStep]);

  const scheduleHistoryRecord = useCallback(
    (docId: string, docTitle: string, pageNum: number) => {
      if (historySaveTimerRef.current !== null) window.clearTimeout(historySaveTimerRef.current);
      historySaveTimerRef.current = window.setTimeout(() => {
        void StudyDocsIdbStore.recordReadingHistory({
          documentId: docId,
          documentTitle: docTitle,
          pageNumber: pageNum,
        }).then(() => refreshReadingHistory());
      }, 650);
    },
    [refreshReadingHistory]
  );

  // Bind a specific tab session cleanly, isolating transient UI stacks while sharing immutable binary bytes
  const bindSessionToReader = useCallback(
    async (session: DocumentSession, doc: StudyDocumentRecord) => {
      if (loadedSessionIdRef.current && loadedSessionIdRef.current !== session.sessionId) {
        flushReadingCheckpointRef.current();
      }
      saveCurrentSessionTransientState();
      const bindGen = ++bindGenerationRef.current;
      const sameDocument =
        activeDocRef.current?.id === doc.id &&
        docBytesRef.current !== null &&
        loadedSessionIdRef.current !== null;
      loadedSessionIdRef.current = session.sessionId;
      userClosedToLibraryRef.current = false;

      cancelActiveSearch();
      if (hudFadeTimerRef.current !== null) {
        window.clearTimeout(hudFadeTimerRef.current);
        hudFadeTimerRef.current = null;
      }
      setIsPresentationMode(false);
      setShowFloatingPageHud(false);
      setShowFloatingPageHudPill(false);
      setShowExportPrintModal(false);
      setShowViewPanel(false);
      setShowPageOverview(false);
      setShowLayerPanel(false);
      setShowCoverPanel(false);
      setRequestedDrawerTab(null);
      setRenderError(null);
      setDocDiagnostic(null);
      setPageDiagnostics({});
      setRenderingPagesSet({});
      // [DEPRECATED 2026-12-10] Reason: Stage 4B-1a direct opening & session restoration must never auto-expand Search/NavDrawer/HUD overlays on open or restore. Restore if: per-tab auto-open overlay restoration is re-enabled.
      // setShowSearchPanel(Boolean(searchQueryBySessionRef.current.get(session.sessionId) || session.searchQuery));
      // setShowNavDrawer(Boolean(session.sidebarOpen));
      setShowSearchPanel(false);
      setShowNavDrawer(false);

      // Restore isolated transient per-tab state
      setHistoryByPage(historyCacheBySessionRef.current.get(session.sessionId) || {});
      setJumpBackStack(backStackBySessionRef.current.get(session.sessionId) || []);
      setJumpForwardStack(forwardStackBySessionRef.current.get(session.sessionId) || []);
      setSearchQuery(searchQueryBySessionRef.current.get(session.sessionId) ?? session.searchQuery ?? '');
      const restoredResults = searchResultsBySessionRef.current.get(session.sessionId) || [];
      setSearchResults(restoredResults);
      setActiveSearchMatchIndex(restoredResults.length > 0 ? 0 : -1);
      setSearchResultsStale(false);
      setSearchProgress(null);
      setSearchFilters((prev) => ({
        ...prev,
        pageRangeStart: 1,
        pageRangeEnd: Math.max(1, doc.pageCount),
      }));

      const safePage = Math.max(0, Math.min(Math.max(0, doc.pageCount - 1), session.currentPage));
      const safeOffset = Math.max(0, Math.round(session.scrollOffset || 0));
      currentPageRef.current = safePage;
      scrollOffsetRef.current = safeOffset;
      lastHudScrollAnchorRef.current = safeOffset;
      restoreTargetRef.current = {
        sessionId: session.sessionId,
        page: safePage,
        scrollOffset: safeOffset,
        active: true,
      };
      suppressScrollTrackingUntilRef.current = Date.now() + 900;

      const basePrefs = normalizeDocumentViewerPrefs(doc.viewerPrefs);
      const nextHighest = Math.max(basePrefs.highestPageReached ?? 0, safePage);
      const normalizedDoc: StudyDocumentRecord = {
        ...doc,
        bookmarks: normalizeStudyDocBookmarks(doc.bookmarks),
        viewerPrefs: { ...basePrefs, highestPageReached: nextHighest },
      };

      const existingHier = await StudyDocsIdbStore.listHierarchicalBookmarksForDocument(doc.id);
      if (bindGenerationRef.current !== bindGen) return;
      const legacyMigrated = legacyBookmarksToHierarchical(doc.id, normalizedDoc.bookmarks, existingHier);
      if (legacyMigrated.length > 0) {
        await StudyDocsIdbStore.upsertHierarchicalBookmarks(legacyMigrated);
        if (bindGenerationRef.current !== bindGen) return;
      }
      void refreshStage3Stores();

      if (sameDocument) {
        setActiveDoc(normalizedDoc);
        setCurrentPage(safePage);
        setVisibleContinuousPages([safePage]);
        const existingHandle = pdfHandleRef.current;
        if (existingHandle) {
          const probeIndices: number[] = [];
          for (
            let p = Math.max(0, safePage - 2);
            p <= Math.min(doc.pageCount - 1, safePage + 2);
            p++
          ) {
            probeIndices.push(p);
          }
          void Promise.allSettled(
            probeIndices.map((p) => existingHandle.getPageDimensions(p))
          ).then((results) => {
            if (bindGenerationRef.current !== bindGen) return;
            setPageDimsMap((prev) => {
              const next = { ...prev };
              let changed = false;
              results.forEach((res, idx) => {
                if (res.status === 'fulfilled') {
                  const p = probeIndices[idx];
                  next[p] = { w: res.value.width, h: res.value.height };
                  changed = true;
                }
              });
              return changed ? next : prev;
            });
          });
        }
        return;
      }

      pageTextCacheRef.current.clear();
      pageTextRunsCacheRef.current.clear();
      pageSlotRefs.current.clear();
      setRenderingPage(true);
      setRenderedPages({});
      setPageDimsMap({});
      setLinksByPage({});
      setPageTextRunsByPage({});
      setEmbeddedOutline([]);
      void pdfHandleRef.current?.dispose().catch(() => undefined);
      pdfHandleRef.current = null;

      try {
        const storedBlob = await StudyDocsIdbStore.getDocumentBlob(doc.storageRef);
        if (bindGenerationRef.current !== bindGen) return;
        if (!storedBlob || !storedBlob.bytes || storedBlob.bytes.byteLength === 0) {
          const missingErr = new StudyDocRenderError(
            'MISSING_FILE',
            'Stored binary file could not be loaded from IndexedDB.'
          );
          const diag = buildWebRenderDiagnostic(missingErr);
          setDocDiagnostic(diag);
          setRenderError(diag.message);
          setActiveDoc(normalizedDoc);
          setRenderingPage(false);
          restoreTargetRef.current = null;
          return;
        }
        const safeBytes = new Uint8Array(storedBlob.bytes);
        let handle: OpenStudyPdfHandle | null = null;
        const sessionPw = sessionPasswordsRef.current.get(doc.id);
        if (doc.mimeType === 'application/pdf') {
          handle = await openPdfDocumentHandle(safeBytes, sessionPw);
          if (bindGenerationRef.current !== bindGen) {
            void handle.dispose().catch(() => undefined);
            return;
          }
          pdfHandleRef.current = handle;
        }
        const annList = await StudyDocsIdbStore.getAnnotationsForDocument(doc.id);
        if (bindGenerationRef.current !== bindGen) return;
        const map = new Map<number, DocumentAnnotationRecord>();
        annList.forEach((a) => map.set(a.pageNumber, a));

        const initialDims: Record<number, { w: number; h: number }> = {};
        if (handle) {
          const probeIndices: number[] = [];
          for (
            let p = Math.max(0, safePage - 2);
            p <= Math.min(doc.pageCount - 1, safePage + 2);
            p++
          ) {
            probeIndices.push(p);
          }
          const probed = await Promise.allSettled(
            probeIndices.map((p) => handle!.getPageDimensions(p))
          );
          if (bindGenerationRef.current !== bindGen) return;
          probed.forEach((res, idx) => {
            if (res.status === 'fulfilled') {
              initialDims[probeIndices[idx]] = {
                w: res.value.width,
                h: res.value.height,
              };
            }
          });
        }

        if (nextHighest > (basePrefs.highestPageReached ?? 0)) {
          void StudyDocsIdbStore.updateViewerPrefs(doc.id, normalizedDoc.viewerPrefs);
        }

        setDocBytes(safeBytes);
        setAnnotationsByPage(map);
        setPageDimsMap(initialDims);
        setDocDiagnostic(null);
        setPageDiagnostics({});
        setActiveDoc(normalizedDoc);
        setCurrentPage(safePage);
        setVisibleContinuousPages([safePage]);

        if (handle) {
          void handle.getOutline().then((toc) => {
            if (bindGenerationRef.current !== bindGen) return;
            setEmbeddedOutline(toc);
          });
        }
        void StudyDocsIdbStore.recordReadingHistory({
          documentId: normalizedDoc.id,
          documentTitle: normalizedDoc.title,
          pageNumber: safePage,
        }).then(() => refreshReadingHistory());
      } catch (err) {
        if (bindGenerationRef.current !== bindGen) return;
        const sessionPw = sessionPasswordsRef.current.get(doc.id);
        const diag = buildWebRenderDiagnostic(err, {
          passwordSupplied: Boolean(sessionPw),
          pageNumber: safePage,
          secretCandidates: [sessionPw],
        });
        if (diag.kind === 'BAD_PASSWORD') {
          sessionPasswordsRef.current.clearDocument(doc.id);
        }
        setDocDiagnostic(diag);
        setRenderError(diag.message);
        setActiveDoc(normalizedDoc);
        setRenderingPage(false);
        restoreTargetRef.current = null;
        if (diag.isUnlockable && !unlockPromptSuppressedRef.current.has(doc.id)) {
          setPendingSessionUnlock({
            doc: normalizedDoc,
            pageNumber: safePage,
            message: diag.message,
            isBadPassword: diag.isBadPassword,
            attemptNonce: Date.now(),
          });
        }
      }
    },
    [cancelActiveSearch, refreshReadingHistory, refreshStage3Stores, saveCurrentSessionTransientState]
  );

  // Open document handler (activates existing tab unless duplicateView is requested)
  const openDocument = useCallback(
    async (
      doc: StudyDocumentRecord,
      overrideStartPage?: number,
      options?: { duplicateView?: boolean; sessionPassword?: string }
    ) => {
      userClosedToLibraryRef.current = false;
      if (options?.sessionPassword) {
        sessionPasswordsRef.current.set(doc.id, options.sessionPassword);
        unlockPromptSuppressedRef.current.delete(doc.id);
      }
      const targetSession = await workspaceSessions.openOrActivateDocument(doc, {
        duplicateView: options?.duplicateView,
        startPageOverride: overrideStartPage,
      });
      await bindSessionToReader(targetSession, doc);
    },
    [workspaceSessions, bindSessionToReader]
  );

  const activateTabSession = useCallback(
    async (sessionId: string) => {
      userClosedToLibraryRef.current = false;
      await workspaceSessions.activateSession(sessionId);
      const sess = workspaceSessions.openSessions.find((s) => s.sessionId === sessionId);
      if (!sess) return;
      const doc = documents.find((d) => d.id === sess.documentId);
      if (doc) {
        await bindSessionToReader(sess, doc);
      }
    },
    [workspaceSessions, documents, bindSessionToReader]
  );

  const duplicateTabSession = useCallback(
    async (sessionId: string) => {
      userClosedToLibraryRef.current = false;
      const dup = await workspaceSessions.duplicateSessionView(sessionId);
      if (!dup) return;
      const doc = documents.find((d) => d.id === dup.documentId);
      if (doc) {
        await bindSessionToReader(dup, doc);
        onNotify?.(`Opened duplicate view for "${doc.title}"`);
      }
    },
    [workspaceSessions, documents, bindSessionToReader, onNotify]
  );

  // Startup workspace session restoration (respects restorePreviousWorkspace policy)
  useEffect(() => {
    if (!workspaceSessions.initialized || hasSyncedStartupSessionRef.current) return;
    const sess = workspaceSessions.activeSession;
    if (!sess) {
      hasSyncedStartupSessionRef.current = true;
      return;
    }
    const doc = documents.find((d) => d.id === sess.documentId);
    if (!doc) {
      if (documents.length > 0) {
        hasSyncedStartupSessionRef.current = true;
      }
      return;
    }
    hasSyncedStartupSessionRef.current = true;
    if (!userClosedToLibraryRef.current && !requestedDocId && !activeDoc) {
      void bindSessionToReader(sess, doc);
    }
  }, [
    workspaceSessions.initialized,
    workspaceSessions.activeSession,
    documents,
    requestedDocId,
    activeDoc,
    bindSessionToReader,
  ]);

  // Keep visible reader synchronized when closing active tab or reopening closed tab
  useEffect(() => {
    if (!workspaceSessions.initialized || !hasSyncedStartupSessionRef.current) return;
    if (userClosedToLibraryRef.current) return;
    const sess = workspaceSessions.activeSession;
    if (!sess) {
      if (activeDoc && loadedSessionIdRef.current) {
        closeActiveDocument();
      }
      return;
    }
    if (sess.sessionId !== loadedSessionIdRef.current) {
      const doc = documents.find((d) => d.id === sess.documentId);
      if (doc) {
        void bindSessionToReader(sess, doc);
      }
    }
  }, [
    workspaceSessions.initialized,
    workspaceSessions.activeSession,
    documents,
    activeDoc,
    bindSessionToReader,
    closeActiveDocument,
  ]);

  // External open request (e.g. from UPSC Syllabus Modules)
  useEffect(() => {
    if (!requestedDocId) return;
    const found = documents.find((d) => d.id === requestedDocId);
    onClearRequestedDocId();
    if (found) {
      void openDocument(found);
    }
  }, [requestedDocId, documents, onClearRequestedDocId, openDocument]);

  // Keep activeDoc synced with updated library records or cascade delete
  useEffect(() => {
    if (!activeDoc) return;
    const updated = documents.find((d) => d.id === activeDoc.id);
    if (!updated) {
      renderCacheRef.current.invalidateDocument(activeDoc.id);
      thumbCacheRef.current.invalidateDocument(`${activeDoc.id}_thumb`);
      closeActiveDocument();
    }
  }, [documents, activeDoc, closeActiveDocument]);

  // [DEPRECATED 2026-12-11] Reason: Chunk 4C unified pen presets carry their own color & tool defaults directly. Restore if: per-tool auto-color override is wanted.
  // useEffect(() => { ... }, [activeTool]);

  const isVerticalContinuous =
    workspacePolicyPrefs.quickActionConfig.scrollingDirectionVertical ?? true;
  const keepScreenAwake = workspacePolicyPrefs.quickActionConfig.keepScreenAwake ?? true;

  // Real browser Wake Lock integration for "Keep Screen Awake"
  useEffect(() => {
    if (!activeDoc || !keepScreenAwake || typeof navigator === 'undefined') return;
    const wakeLockApi = (
      navigator as Navigator & {
        wakeLock?: { request: (type: 'screen') => Promise<{ release: () => Promise<void> }> };
      }
    ).wakeLock;
    if (!wakeLockApi) return;
    let cancelled = false;
    let sentinel: { release: () => Promise<void> } | null = null;

    const acquire = async () => {
      try {
        const lock = await wakeLockApi.request('screen');
        if (cancelled) {
          void lock.release().catch(() => undefined);
          return;
        }
        sentinel = lock;
      } catch {
        // Ignore browser permission/visibility denial silently
      }
    };

    void acquire();
    const handleVis = () => {
      if (document.visibilityState === 'visible' && !sentinel) {
        void acquire();
      }
    };
    document.addEventListener('visibilitychange', handleVis);
    return () => {
      cancelled = true;
      document.removeEventListener('visibilitychange', handleVis);
      if (sentinel) {
        void sentinel.release().catch(() => undefined);
        sentinel = null;
      }
    };
  }, [activeDoc?.id, keepScreenAwake]);

  // Determine exact pages that should be actively materialized in memory for the current reading mode
  const firstPageAlone = workspacePolicyPrefs.quickActionConfig.firstPageAlone ?? true;
  const twoPagePairs = useMemo(
    () => getTwoPageSpreadPairs(activeDoc?.pageCount ?? 0, firstPageAlone),
    [activeDoc?.pageCount, firstPageAlone]
  );

  const activeSpreadPair = useMemo(() => {
    if (twoPagePairs.length === 0) return { leftPage: 0, rightPage: null };
    return (
      twoPagePairs.find(
        (pair) => pair.leftPage === currentPage || pair.rightPage === currentPage
      ) ?? twoPagePairs[0]
    );
  }, [twoPagePairs, currentPage]);

  const activeMaterializedPages = useMemo(() => {
    if (!activeDoc) return [] as number[];
    const total = activeDoc.pageCount;
    const set = new Set<number>();
    if (readingMode === 'CONTINUOUS') {
      const centerList = visibleContinuousPages.length > 0 ? visibleContinuousPages : [currentPage];
      const minV = Math.max(0, Math.min(...centerList) - 2);
      const maxV = Math.min(total - 1, Math.max(...centerList) + 2);
      for (let p = minV; p <= maxV; p++) set.add(p);
      set.add(currentPage);
    } else if (readingMode === 'TWO_PAGE') {
      set.add(activeSpreadPair.leftPage);
      if (activeSpreadPair.rightPage !== null) set.add(activeSpreadPair.rightPage);
    } else {
      set.add(currentPage);
    }
    return Array.from(set).sort((a, b) => a - b);
  }, [activeDoc, readingMode, visibleContinuousPages, currentPage, activeSpreadPair]);

  // Virtualized Page Renderer + ±2 Prefetch + Rapid-Jump Cancellation
  useEffect(() => {
    if (!activeDoc || !docBytes || activeMaterializedPages.length === 0) return;
    const controller = new AbortController();
    let mounted = true;
    const targetWidthPx = Math.max(240, Math.round(baseStageWidthPx * effectiveZoomScale * 1.15));

    // Pin visible cache window cleanly so LRU drops distant pages first
    const pinBucket = Math.max(240, Math.round(targetWidthPx / 160) * 160);
    renderCacheRef.current.pinWindow(
      activeMaterializedPages.map((p) => `${activeDoc.id}:${p}:${pinBucket}`)
    );

    const run = async () => {
      if (!renderedPages[currentPage]) {
        setRenderingPage(true);
      }
      setRenderError(null);
      const handle = pdfHandleRef.current;

      // Render active pages first (currentPage prioritized)
      const ordered = [...activeMaterializedPages].sort(
        (a, b) => Math.abs(a - currentPage) - Math.abs(b - currentPage)
      );

      for (const p of ordered) {
        if (!mounted || controller.signal.aborted) return;
        setRenderingPagesSet((prev) => ({ ...prev, [p]: true }));
        setPageDiagnostics((prev) => {
          if (!prev[p]) return prev;
          const next = { ...prev };
          delete next[p];
          return next;
        });
        try {
          const sessionPw = sessionPasswordsRef.current.get(activeDoc.id);
          const res = await renderStudyDocumentPage({
            docId: activeDoc.id,
            bytes: docBytes,
            mimeType: activeDoc.mimeType,
            pageNumber: p,
            targetWidthPx,
            cache: renderCacheRef.current,
            pdfHandle: handle,
            password: sessionPw,
            signal: controller.signal,
          });
          if (!mounted || controller.signal.aborted) return;
          setRenderedPages((prev) => {
            const existing = prev[p];
            if (existing && existing.canvas === res.canvas && existing.width === res.width) {
              return prev;
            }
            return { ...prev, [p]: { canvas: res.canvas, width: res.width, height: res.height } };
          });
          setPageDimsMap((prev) => {
            const existing = prev[p];
            if (existing && existing.w === res.width && existing.h === res.height) return prev;
            return { ...prev, [p]: { w: res.width, h: res.height } };
          });
          if (p === currentPage) setRenderingPage(false);

          // Lazy fetch PDF hyperlinks for materialized pages
          if (handle && !linksByPage[p]) {
            void handle.getPageLinks(p).then((links) => {
              if (!mounted || controller.signal.aborted) return;
              setLinksByPage((prev) => ({ ...prev, [p]: links }));
            });
          }

          // Extract normalized text runs (native PDF text, embedded OCR layer, or browser TextDetector)
          if (!pageTextRunsCacheRef.current.has(p)) {
            void extractStudyDocPageTextRuns({
              bytes: docBytes,
              mimeType: activeDoc.mimeType,
              pageNumber: p,
              pdfHandle: handle,
              renderedCanvas: res.canvas,
              password: sessionPw,
              signal: controller.signal,
            })
              .then((textResult) => {
                if (!mounted || controller.signal.aborted) return;
                pageTextRunsCacheRef.current.set(p, textResult.runs);
                setPageTextRunsByPage((prev) =>
                  prev[p] === textResult.runs ? prev : { ...prev, [p]: textResult.runs }
                );
              })
              .catch(() => undefined);
          } else {
            const cachedRuns = pageTextRunsCacheRef.current.get(p);
            if (cachedRuns) {
              setPageTextRunsByPage((prev) =>
                prev[p] === cachedRuns ? prev : { ...prev, [p]: cachedRuns }
              );
            }
          }
        } catch (err) {
          if (!mounted || controller.signal.aborted) return;
          if (err instanceof StudyDocRenderError && err.code === 'CANCELLED') return;
          const sessionPw = sessionPasswordsRef.current.get(activeDoc.id);
          const diag = buildWebRenderDiagnostic(err, {
            passwordSupplied: Boolean(sessionPw),
            pageNumber: p,
            secretCandidates: [sessionPw],
          });
          setPageDiagnostics((prev) => ({ ...prev, [p]: diag }));
          if (p === currentPage) {
            setRenderError(diag.message);
            setRenderingPage(false);
          }
          if (diag.isUnlockable && !unlockPromptSuppressedRef.current.has(activeDoc.id)) {
            setPendingSessionUnlock({
              doc: activeDoc,
              pageNumber: p,
              message: diag.message,
              isBadPassword: diag.isBadPassword,
              attemptNonce: Date.now(),
            });
          }
        } finally {
          if (mounted && !controller.signal.aborted) {
            setRenderingPagesSet((prev) => ({ ...prev, [p]: false }));
          }
        }
      }

      if (!mounted || controller.signal.aborted) return;
      setRenderingPage(false);

      // Background prefetch ±2 neighbors around currentPage for Single / Two-page smoothness
      const prefetchTargets = [currentPage + 1, currentPage - 1, currentPage + 2, currentPage - 2].filter(
        (p) => p >= 0 && p < activeDoc.pageCount && !activeMaterializedPages.includes(p)
      );
      for (const p of prefetchTargets) {
        if (!mounted || controller.signal.aborted) return;
        try {
          const res = await renderStudyDocumentPage({
            docId: activeDoc.id,
            bytes: docBytes,
            mimeType: activeDoc.mimeType,
            pageNumber: p,
            targetWidthPx,
            cache: renderCacheRef.current,
            pdfHandle: handle,
            password: sessionPasswordsRef.current.get(activeDoc.id),
            signal: controller.signal,
          });
          if (!mounted || controller.signal.aborted) return;
          setPageDimsMap((prev) => (prev[p] ? prev : { ...prev, [p]: { w: res.width, h: res.height } }));
        } catch {
          // ignore background prefetch cancellation
        }
      }
    };

    void run();

    return () => {
      mounted = false;
      controller.abort();
    };
  }, [
    activeDoc?.id,
    activeDoc?.mimeType,
    activeDoc?.pageCount,
    docBytes,
    activeMaterializedPages,
    currentPage,
    baseStageWidthPx,
    effectiveZoomScale,
    renderRetryNonce,
  ]);

  // Deterministic post-bind / mode-switch scroll restoration guard
  useEffect(() => {
    const target = restoreTargetRef.current;
    if (!activeDoc || !target || !target.active) return;
    if (target.sessionId && loadedSessionIdRef.current !== target.sessionId) return;

    let cancelled = false;
    let settleTimer: number | null = null;
    const rafId = requestAnimationFrame(() => {
      if (cancelled) return;
      const container = scrollContainerRef.current;
      if (!container) return;
      if (readingMode === 'CONTINUOUS') {
        if (target.scrollOffset > 0) {
          if (isVerticalContinuous) {
            container.scrollTop = target.scrollOffset;
          } else {
            container.scrollLeft = target.scrollOffset;
          }
        } else {
          const slot = pageSlotRefs.current.get(target.page);
          if (slot) {
            slot.scrollIntoView({
              behavior: 'auto',
              block: isVerticalContinuous ? 'start' : 'nearest',
              inline: isVerticalContinuous ? 'nearest' : 'start',
            });
          } else if (isVerticalContinuous) {
            container.scrollTop = 0;
          } else {
            container.scrollLeft = 0;
          }
        }
      } else {
        container.scrollTop = target.scrollOffset > 0 ? target.scrollOffset : 0;
      }
      const actualOffset = Math.round(
        readingMode === 'CONTINUOUS' && !isVerticalContinuous
          ? container.scrollLeft
          : container.scrollTop
      );
      scrollOffsetRef.current = actualOffset;
      lastHudScrollAnchorRef.current = actualOffset;

      settleTimer = window.setTimeout(() => {
        if (!cancelled && restoreTargetRef.current?.sessionId === target.sessionId) {
          restoreTargetRef.current.active = false;
          suppressScrollTrackingUntilRef.current = 0;
        }
      }, 260);
    });

    return () => {
      cancelled = true;
      cancelAnimationFrame(rafId);
      if (settleTimer !== null) window.clearTimeout(settleTimer);
    };
  }, [
    activeDoc?.id,
    docBytes,
    readingMode,
    isVerticalContinuous,
    zoomMode,
    effectiveZoomScale,
    pageDimsMap,
  ]);

  // Continuous Scroll IntersectionObserver with center-weighted hysteresis
  useEffect(() => {
    if (!activeDoc || readingMode !== 'CONTINUOUS' || typeof IntersectionObserver === 'undefined') {
      return;
    }
    const root = scrollContainerRef.current;
    if (!root) return;
    const observed = new Map<number, VisiblePageIntersection>();
    const observer = new IntersectionObserver(
      (entries) => {
        const rootRect = root.getBoundingClientRect();
        const rootCenterY = rootRect.top + rootRect.height / 2;
        const rootCenterX = rootRect.left + rootRect.width / 2;
        for (const entry of entries) {
          const idx = Number((entry.target as HTMLElement).dataset.pageIdx);
          if (!Number.isInteger(idx)) continue;
          if (entry.isIntersecting && entry.intersectionRatio > 0) {
            const rect = entry.boundingClientRect;
            const centerDist = isVerticalContinuous
              ? Math.abs(rect.top + rect.height / 2 - rootCenterY)
              : Math.abs(rect.left + rect.width / 2 - rootCenterX);
            observed.set(idx, {
              pageIndex: idx,
              intersectionRatio: entry.intersectionRatio,
              centerDistancePx: centerDist,
            });
          } else {
            observed.delete(idx);
          }
        }
        const visibleSorted = Array.from(observed.keys()).sort((a, b) => a - b);
        if (visibleSorted.length > 0) {
          setVisibleContinuousPages(visibleSorted);
          if (
            !restoreTargetRef.current?.active &&
            Date.now() > suppressScrollTrackingUntilRef.current
          ) {
            const dominant = resolveDominantVisiblePage(
              Array.from(observed.values()),
              currentPageRef.current
            );
            if (dominant !== currentPageRef.current) {
              currentPageRef.current = dominant;
              setCurrentPage(dominant);
              revealFloatingPageHudPill();
              void workspaceSessions.updateActiveSession(
                (sess) => ({ ...sess, currentPage: dominant }),
                false
              );
            }
          }
        }
      },
      {
        root,
        rootMargin: isVerticalContinuous ? '140px 0px' : '0px 140px',
        threshold: [0.05, 0.25, 0.5, 0.75],
      }
    );

    pageSlotRefs.current.forEach((el) => observer.observe(el));
    return () => observer.disconnect();
  }, [
    activeDoc?.id,
    activeDoc?.pageCount,
    readingMode,
    isVerticalContinuous,
    zoomMode,
    effectiveZoomScale,
    revealFloatingPageHudPill,
  ]);

  const currentPageRecord = useMemo(() => {
    return (
      annotationsByPage.get(currentPage) ?? emptyAnnotationRecord(activeDoc?.id || '', currentPage)
    );
  }, [annotationsByPage, currentPage, activeDoc]);

  const persistPageRecord = useCallback(
    async (
      docId: string,
      pageNumber: number,
      payload: PageAnnotationsPayload,
      masks: MaskTapeBox[]
    ) => {
      const nextRec: DocumentAnnotationRecord = {
        id: `${docId}:${pageNumber}`,
        documentId: docId,
        pageNumber,
        annotations: clonePageAnnotationsPayload(payload),
        masks: cloneMaskTapeBoxes(masks),
        updatedAt: Date.now(),
      };
      setAnnotationsByPage((prev) => {
        const next = new Map(prev);
        next.set(pageNumber, nextRec);
        return next;
      });
      await StudyDocsIdbStore.upsertPageAnnotation(nextRec);
      setAllAnnotationsMapByDoc((prev) => {
        const next = new Map(prev);
        const docMap = new Map(next.get(docId) ?? []);
        docMap.set(pageNumber, nextRec);
        next.set(docId, docMap);
        return next;
      });
      if (searchResultsRef.current.length > 0) {
        setSearchResultsStale(true);
      }
      setSecondaryAnnotationSyncVersion((v) => v + 1);
    },
    []
  );

  const mutateSpecificPage = useCallback(
    (pageNumber: number, nextPayload: PageAnnotationsPayload, nextMasks: MaskTapeBox[]) => {
      if (!activeDoc) return;
      const existing =
        annotationsByPage.get(pageNumber) ?? emptyAnnotationRecord(activeDoc.id, pageNumber);
      const prevSnap: PageHistorySnapshot = {
        payload: clonePageAnnotationsPayload(existing.annotations),
        masks: cloneMaskTapeBoxes(existing.masks),
      };
      setHistoryByPage((prev) => {
        const cur = prev[pageNumber] || { undo: [], redo: [] };
        return {
          ...prev,
          [pageNumber]: {
            undo: [...cur.undo.slice(-29), prevSnap],
            redo: [],
          },
        };
      });
      void persistPageRecord(activeDoc.id, pageNumber, nextPayload, nextMasks);
    },
    [activeDoc, annotationsByPage, persistPageRecord]
  );

  const handleUndo = () => {
    if (!activeDoc) return;
    const hist = historyByPage[currentPage];
    if (!hist || hist.undo.length === 0) return;
    const prevSnap = hist.undo[hist.undo.length - 1];
    const currentSnap: PageHistorySnapshot = {
      payload: clonePageAnnotationsPayload(currentPageRecord.annotations),
      masks: cloneMaskTapeBoxes(currentPageRecord.masks),
    };
    setHistoryByPage((prev) => ({
      ...prev,
      [currentPage]: {
        undo: hist.undo.slice(0, -1),
        redo: [...hist.redo, currentSnap],
      },
    }));
    void persistPageRecord(activeDoc.id, currentPage, prevSnap.payload, prevSnap.masks);
  };

  const handleRedo = () => {
    if (!activeDoc) return;
    const hist = historyByPage[currentPage];
    if (!hist || hist.redo.length === 0) return;
    const nextSnap = hist.redo[hist.redo.length - 1];
    const currentSnap: PageHistorySnapshot = {
      payload: clonePageAnnotationsPayload(currentPageRecord.annotations),
      masks: cloneMaskTapeBoxes(currentPageRecord.masks),
    };
    setHistoryByPage((prev) => ({
      ...prev,
      [currentPage]: {
        undo: [...hist.undo, currentSnap],
        redo: hist.redo.slice(0, -1),
      },
    }));
    void persistPageRecord(activeDoc.id, currentPage, nextSnap.payload, nextSnap.masks);
  };

  const handleClearLayer = (layer: LayerKey) => {
    const p = currentPageRecord.annotations;
    const m = currentPageRecord.masks;
    if (layer === 'highlights' && (p.highlights.length > 0 || (p.textMarkups?.length ?? 0) > 0)) {
      mutateSpecificPage(currentPage, { ...p, highlights: [], textMarkups: [] }, m);
    } else if (layer === 'ink' && p.inkStrokes.length > 0) {
      mutateSpecificPage(currentPage, { ...p, inkStrokes: [] }, m);
    } else if (layer === 'textNotes' && p.textNotes.length > 0) {
      mutateSpecificPage(currentPage, { ...p, textNotes: [] }, m);
    } else if (layer === 'shapes' && (p.shapes.length > 0 || (p.canvasObjects?.length ?? 0) > 0)) {
      mutateSpecificPage(currentPage, { ...p, shapes: [], canvasObjects: [] }, m);
    } else if (layer === 'masks' && m.length > 0) {
      mutateSpecificPage(currentPage, p, []);
    }
  };

  const handleClearPage = () => {
    const p = currentPageRecord.annotations;
    const hasAnything =
      p.highlights.length > 0 ||
      p.inkStrokes.length > 0 ||
      p.textNotes.length > 0 ||
      p.shapes.length > 0 ||
      (p.textMarkups?.length ?? 0) > 0 ||
      (p.canvasObjects?.length ?? 0) > 0 ||
      currentPageRecord.masks.length > 0;
    if (!hasAnything) return;
    mutateSpecificPage(currentPage, createEmptyPageAnnotations(), []);
  };

  const handleClearAllDocumentAnnotations = useCallback(async () => {
    if (!activeDoc) return;
    await StudyDocsIdbStore.deleteAllAnnotationsForDocument(activeDoc.id);
    setAnnotationsByPage(new Map());
    setHistoryByPage({});
    setAllAnnotationsMapByDoc((prev) => {
      const next = new Map(prev);
      next.delete(activeDoc.id);
      return next;
    });
    if (searchResultsRef.current.length > 0) {
      setSearchResultsStale(true);
    }
    setSecondaryAnnotationSyncVersion((v) => v + 1);
    onNotify?.('Deleted all annotations and notes in this document.');
  }, [activeDoc, onNotify]);

  const handleToggleMaskRevealForPage = useCallback(
    (pageNumber: number, maskId: string) => {
      if (!activeDoc) return;
      const existing =
        annotationsByPage.get(pageNumber) ?? emptyAnnotationRecord(activeDoc.id, pageNumber);
      const nextMasks = existing.masks.map((m) =>
        m.id === maskId ? { ...m, isRevealed: !m.isRevealed } : m
      );
      void persistPageRecord(activeDoc.id, pageNumber, existing.annotations, nextMasks);
    },
    [activeDoc, annotationsByPage, persistPageRecord]
  );

  const updateViewerPrefs = useCallback(
    async (updater: (cur: DocumentViewerPrefs) => DocumentViewerPrefs) => {
      if (!activeDoc) return;
      const mergedCurrent = viewerPrefs;
      const nextPrefs = normalizeDocumentViewerPrefs(updater(mergedCurrent));
      const modeChanged = nextPrefs.readingMode !== mergedCurrent.readingMode;
      const preservedPage = Math.max(
        0,
        Math.min(Math.max(0, activeDoc.pageCount - 1), currentPageRef.current)
      );
      if (modeChanged) {
        scrollOffsetRef.current = 0;
        lastHudScrollAnchorRef.current = 0;
        restoreTargetRef.current = {
          sessionId: loadedSessionIdRef.current || '',
          page: preservedPage,
          scrollOffset: 0,
          active: true,
        };
        suppressScrollTrackingUntilRef.current = Date.now() + 700;
      }
      await workspaceSessions.updateActiveSession((sess) => ({
        ...sess,
        currentPage: preservedPage,
        scrollOffset: modeChanged ? 0 : scrollOffsetRef.current,
        readingMode: nextPrefs.readingMode ?? sess.readingMode,
        zoomMode: nextPrefs.zoomMode ?? sess.zoomMode,
        zoomScale: nextPrefs.zoomScale ?? sess.zoomScale,
        readingAppearance: nextPrefs.readingAppearance ?? sess.readingAppearance,
        brightness: nextPrefs.brightness ?? sess.brightness,
        contrast: nextPrefs.contrast ?? sess.contrast,
        viewRotationByPage: { ...(nextPrefs.pageRotations || {}) },
      }));
      const docBasePrefs = normalizeDocumentViewerPrefs(activeDoc.viewerPrefs);
      const docLevelPrefs = hasDuplicateDocViews
        ? normalizeDocumentViewerPrefs({
            ...docBasePrefs,
            layerVisibility: nextPrefs.layerVisibility,
            showAllAnnotations: nextPrefs.showAllAnnotations,
            coverSheet: nextPrefs.coverSheet,
            readingRuler: nextPrefs.readingRuler,
            cropMarginPreview: nextPrefs.cropMarginPreview,
            customOutline: nextPrefs.customOutline,
            highestPageReached: Math.max(
              docBasePrefs.highestPageReached ?? 0,
              nextPrefs.highestPageReached ?? 0
            ),
          })
        : nextPrefs;
      const updatedDoc: StudyDocumentRecord = {
        ...activeDoc,
        viewerPrefs: docLevelPrefs,
        updatedAt: Date.now(),
      };
      setActiveDoc(updatedDoc);
      await StudyDocsIdbStore.updateViewerPrefs(activeDoc.id, docLevelPrefs);
      await onRefreshDocuments();
    },
    [activeDoc, viewerPrefs, workspaceSessions, hasDuplicateDocViews, onRefreshDocuments]
  );

  const handleToggleLayerVisibility = (
    key: keyof Pick<LayerVisibilityPrefs, 'highlights' | 'ink' | 'textNotes' | 'shapes' | 'masks'>
  ) => {
    void updateViewerPrefs((cur) => ({
      ...cur,
      layerVisibility: {
        ...cur.layerVisibility,
        [key]: !cur.layerVisibility[key],
      },
    }));
  };

  const handleToggleShowAllAnnotations = () => {
    void updateViewerPrefs((cur) => ({
      ...cur,
      showAllAnnotations: !cur.showAllAnnotations,
    }));
  };

  const handleUpdateCoverSheet = (nextCover: CoverSheetState) => {
    void updateViewerPrefs((cur) => ({
      ...cur,
      coverSheet: nextCover,
    }));
  };

  const goToPage = useCallback(
    (targetPage: number, opts?: { recordJumpHistory?: boolean; fromHistoryButton?: boolean }) => {
      if (!activeDoc) return;
      const clamped = Math.max(0, Math.min(activeDoc.pageCount - 1, targetPage));
      const recordJump = opts?.recordJumpHistory ?? Math.abs(clamped - currentPage) > 1;
      if (recordJump && !opts?.fromHistoryButton && clamped !== currentPage) {
        setJumpBackStack((prev) => [...prev.slice(-24), currentPage]);
        setJumpForwardStack([]);
      }

      restoreTargetRef.current = null;
      suppressScrollTrackingUntilRef.current = Date.now() + 450;
      currentPageRef.current = clamped;
      scrollOffsetRef.current = 0;
      lastHudScrollAnchorRef.current = 0;
      setCurrentPage(clamped);
      revealFloatingPageHudPill();
      void workspaceSessions.flushSessionProgress(
        loadedSessionIdRef.current || '',
        clamped,
        0,
        activeDoc.pageCount
      );
      if (readingMode === 'CONTINUOUS') {
        const slot = pageSlotRefs.current.get(clamped);
        if (slot) {
          slot.scrollIntoView({ behavior: 'auto', block: 'start' });
        }
      } else if (scrollContainerRef.current) {
        scrollContainerRef.current.scrollTop = 0;
      }

      const nextHighest = Math.max(
        activeDoc.viewerPrefs.highestPageReached ?? 0,
        activeDoc.lastOpenedPage ?? 0,
        clamped
      );
      const nextViewerPrefs: DocumentViewerPrefs = {
        ...activeDoc.viewerPrefs,
        highestPageReached: nextHighest,
      };
      const updatedDoc: StudyDocumentRecord = {
        ...activeDoc,
        lastOpenedPage: clamped,
        readingScrollOffset: 0,
        viewerPrefs: nextViewerPrefs,
        updatedAt: Date.now(),
      };
      setActiveDoc(updatedDoc);
      scheduleHistoryRecord(activeDoc.id, activeDoc.title, clamped);
      void StudyDocsIdbStore.updateDocumentMetadata(activeDoc.id, {
        lastOpenedPage: clamped,
        readingScrollOffset: 0,
        viewerPrefs: nextViewerPrefs,
      }).then(() => onRefreshDocuments());
    },
    [
      activeDoc,
      currentPage,
      readingMode,
      workspaceSessions,
      onRefreshDocuments,
      scheduleHistoryRecord,
      revealFloatingPageHudPill,
    ]
  );

  // Chunks 4H + 4I: voice notes (record, player, waveform, rename) and audio <-> PDF sync.
  const audio = usePdfAudioStudio({
    activeDocId: activeDoc?.id ?? null,
    currentPage,
    goToPage,
  });

  const handleNavigateJumpBack = () => {
    if (jumpBackStack.length === 0) return;
    const target = jumpBackStack[jumpBackStack.length - 1];
    setJumpBackStack((prev) => prev.slice(0, -1));
    setJumpForwardStack((prev) => [...prev.slice(-24), currentPage]);
    goToPage(target, { fromHistoryButton: true });
  };

  const handleNavigateJumpForward = () => {
    if (jumpForwardStack.length === 0) return;
    const target = jumpForwardStack[jumpForwardStack.length - 1];
    setJumpForwardStack((prev) => prev.slice(0, -1));
    setJumpBackStack((prev) => [...prev.slice(-24), currentPage]);
    goToPage(target, { fromHistoryButton: true });
  };

  const onePageFlipping = workspacePolicyPrefs.quickActionConfig.onePageFlipping ?? false;

  const handleStepNextPage = useCallback(() => {
    if (!activeDoc) return;
    if (readingMode === 'TWO_PAGE' && !onePageFlipping) {
      const idx = twoPagePairs.findIndex(
        (p) => p.leftPage === currentPage || p.rightPage === currentPage
      );
      if (idx >= 0 && idx + 1 < twoPagePairs.length) {
        goToPage(twoPagePairs[idx + 1].leftPage, { recordJumpHistory: false });
      }
      return;
    }
    goToPage(currentPage + 1, { recordJumpHistory: false });
  }, [activeDoc, readingMode, onePageFlipping, twoPagePairs, currentPage, goToPage]);

  const handleStepPrevPage = useCallback(() => {
    if (!activeDoc) return;
    if (readingMode === 'TWO_PAGE' && !onePageFlipping) {
      const idx = twoPagePairs.findIndex(
        (p) => p.leftPage === currentPage || p.rightPage === currentPage
      );
      if (idx > 0) {
        goToPage(twoPagePairs[idx - 1].leftPage, { recordJumpHistory: false });
      }
      return;
    }
    goToPage(currentPage - 1, { recordJumpHistory: false });
  }, [activeDoc, readingMode, onePageFlipping, twoPagePairs, currentPage, goToPage]);

  // Focal Zoom helper preserving viewport anchor position
  const applyFocalZoom = useCallback(
    (nextScale: number, clientX?: number, clientY?: number) => {
      const clampedScale = Math.max(0.5, Math.min(3.5, Number(nextScale.toFixed(2))));
      const container = scrollContainerRef.current;
      if (container) {
        const rect = container.getBoundingClientRect();
        const fx = clientX !== undefined ? clientX - rect.left : rect.width / 2;
        const fy = clientY !== undefined ? clientY - rect.top : rect.height / 2;
        const nextLeft = computeFocalZoomScroll(
          container.scrollLeft,
          fx,
          effectiveZoomScale,
          clampedScale
        );
        const nextTop = computeFocalZoomScroll(
          container.scrollTop,
          fy,
          effectiveZoomScale,
          clampedScale
        );
        requestAnimationFrame(() => {
          if (scrollContainerRef.current) {
            scrollContainerRef.current.scrollLeft = nextLeft;
            scrollContainerRef.current.scrollTop = nextTop;
          }
        });
      }
      void updateViewerPrefs((cur) => ({
        ...cur,
        zoomMode: 'CUSTOM',
        zoomScale: clampedScale,
      }));
    },
    [effectiveZoomScale, updateViewerPrefs]
  );

  // Keyboard shortcuts for desktop/Web accessibility
  useEffect(() => {
    if (!activeDoc) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        executeReaderBackStep();
        return;
      }
      const tag = (document.activeElement?.tagName || '').toLowerCase();
      if (tag === 'input' || tag === 'textarea' || tag === 'select') return;
      if (e.key === 'ArrowRight' || e.key === 'PageDown') {
        e.preventDefault();
        handleStepNextPage();
      } else if (e.key === 'ArrowLeft' || e.key === 'PageUp') {
        e.preventDefault();
        handleStepPrevPage();
      } else if (e.key === 'g' || e.key === 'G') {
        e.preventDefault();
        setJumpInputDraft(String(currentPage + 1));
        setJumpError(null);
        setShowJumpModal(true);
      } else if (e.key === 'f' || e.key === 'F') {
        e.preventDefault();
        setIsPresentationMode((v) => !v);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [
    activeDoc,
    currentPage,
    executeReaderBackStep,
    handleStepNextPage,
    handleStepPrevPage,
  ]);

  const normalizedBookmarks = useMemo(
    () => normalizeStudyDocBookmarks(activeDoc?.bookmarks),
    [activeDoc?.bookmarks]
  );

  const activeHierarchicalBookmarks = useMemo<HierarchicalBookmark[]>(() => {
    if (!activeDoc) return [];
    return hierarchicalBookmarksByDoc.get(activeDoc.id) ?? [];
  }, [activeDoc, hierarchicalBookmarksByDoc]);

  const activeDocIndexSummary = useMemo<StudyDocIndexSummary>(() => {
    if (!activeDoc) {
      return {
        documentId: '',
        totalPages: 0,
        indexedNativePages: 0,
        indexedOcrPages: 0,
        noSelectableTextPages: 0,
        failedPages: 0,
        notIndexedPages: 0,
        isIndexing: false,
        isPaused: false,
      };
    }
    return computeWebIndexSummary(
      activeDoc.id,
      activeDoc.pageCount,
      allPageIndexesByDoc.get(activeDoc.id) ?? [],
      { isIndexing: searching, isPaused: isIndexingPaused }
    );
  }, [activeDoc, allPageIndexesByDoc, searching, isIndexingPaused]);

  const currentHierBookmarkOnPage = useMemo(
    () => activeHierarchicalBookmarks.find((b) => !b.isFolder && b.pageNumber === currentPage) ?? null,
    [activeHierarchicalBookmarks, currentPage]
  );

  const syncLegacyBookmarksStrip = useCallback(
    async (doc: StudyDocumentRecord, nextHierList: HierarchicalBookmark[]) => {
      const legacyByPage = new Map<number, StudyDocBookmarkEntry>();
      for (const bm of nextHierList) {
        if (!bm.isFolder && !legacyByPage.has(bm.pageNumber)) {
          legacyByPage.set(bm.pageNumber, {
            page: bm.pageNumber,
            label: bm.title,
            createdAt: bm.createdAt,
          });
        }
      }
      const nextLegacy = Array.from(legacyByPage.values()).sort((a, b) => a.page - b.page);
      setActiveDoc((cur) => (cur && cur.id === doc.id ? { ...cur, bookmarks: nextLegacy } : cur));
      await StudyDocsIdbStore.updateDocumentMetadata(doc.id, { bookmarks: nextLegacy });
      await onRefreshDocuments();
    },
    [onRefreshDocuments]
  );

  const openBookmarkManager = () => {
    if (!activeDoc) return;
    setEditingBookmarkItem(currentHierBookmarkOnPage);
    setBookmarkEditorIsFolder(false);
    setBookmarkEditorParentId(currentHierBookmarkOnPage?.parentId ?? null);
    setShowHierarchicalBookmarkEditor(true);
  };

  const handleSaveHierarchicalBookmark = async (payload: {
    bookmarkId?: string;
    title: string;
    isFolder: boolean;
    parentId: string | null;
    pageNumber: number;
    description: string;
    category: string;
    colorHex: string;
    importance: BookmarkImportance;
    anchorSnippet: string;
  }) => {
    if (!activeDoc) return;
    const currentList = hierarchicalBookmarksByDoc.get(activeDoc.id) ?? [];
    const byId = new Map(currentList.map((b) => [b.id, b]));
    const existing = payload.bookmarkId ? byId.get(payload.bookmarkId) : undefined;
    const id = existing?.id || `bm_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`;

    let safeParentId: string | null = payload.parentId;
    if (safeParentId && (!byId.get(safeParentId)?.isFolder || wouldCreateBookmarkCycle(id, safeParentId, byId))) {
      safeParentId = null;
      onNotify?.('Parent folder reset to root to prevent circular nesting.');
    }

    const cleanTitle =
      sanitizeBookmarkText(payload.title, 140) ||
      (payload.isFolder ? 'Bookmark Folder' : `Page ${payload.pageNumber + 1}`);
    const now = Date.now();
    const safePage = payload.isFolder
      ? 0
      : Math.max(0, Math.min(Math.max(0, activeDoc.pageCount - 1), payload.pageNumber));

    const nextItem: HierarchicalBookmark = {
      id,
      documentId: activeDoc.id,
      parentId: safeParentId,
      isFolder: existing ? existing.isFolder : payload.isFolder,
      pageNumber: safePage,
      title: cleanTitle,
      description: sanitizeBookmarkText(payload.description, 400),
      category: sanitizeBookmarkText(payload.category, 60),
      colorHex: sanitizeBookmarkColor(payload.colorHex),
      importance: payload.importance,
      anchorSnippet: sanitizeBookmarkText(payload.anchorSnippet, 240),
      anchorRect: existing?.anchorRect ?? null,
      sortOrder: existing?.sortOrder ?? currentList.length,
      createdAt: existing?.createdAt ?? now,
      updatedAt: now,
    };

    await StudyDocsIdbStore.upsertHierarchicalBookmark(nextItem);
    const updatedList = await StudyDocsIdbStore.listHierarchicalBookmarksForDocument(activeDoc.id);
    setHierarchicalBookmarksByDoc((prev) => new Map(prev).set(activeDoc.id, updatedList));
    await syncLegacyBookmarksStrip(activeDoc, updatedList);
    if (searchResultsRef.current.length > 0) setSearchResultsStale(true);
    onNotify?.(`Saved ${nextItem.isFolder ? 'folder' : 'bookmark'} "${nextItem.title}"`);
  };

  const handleDeleteHierarchicalBookmark = async (
    bookmarkId: string,
    deleteChildren: boolean
  ) => {
    if (!activeDoc) return;
    const currentList = hierarchicalBookmarksByDoc.get(activeDoc.id) ?? [];
    if (deleteChildren) {
      const toDelete = Array.from(collectBookmarkDescendantIds(bookmarkId, currentList));
      await StudyDocsIdbStore.deleteHierarchicalBookmarkIds(toDelete);
    } else {
      const orphanedChildren = currentList
        .filter((b) => b.parentId === bookmarkId)
        .map((b) => ({ ...b, parentId: null, updatedAt: Date.now() }));
      if (orphanedChildren.length > 0) {
        await StudyDocsIdbStore.upsertHierarchicalBookmarks(orphanedChildren);
      }
      await StudyDocsIdbStore.deleteHierarchicalBookmarkIds([bookmarkId]);
    }
    const updatedList = await StudyDocsIdbStore.listHierarchicalBookmarksForDocument(activeDoc.id);
    setHierarchicalBookmarksByDoc((prev) => new Map(prev).set(activeDoc.id, updatedList));
    await syncLegacyBookmarksStrip(activeDoc, updatedList);
    if (searchResultsRef.current.length > 0) setSearchResultsStale(true);
  };

  const handleExportBookmarksJson = () => {
    if (!activeDoc) return;
    const raw = exportBookmarksToJson(activeDoc.title, activeHierarchicalBookmarks);
    const safeBase = activeDoc.title.replace(/\.[^.]+$/, '') || 'study-document';
    downloadBlobBytes(new TextEncoder().encode(raw), `${safeBase}-bookmarks.json`, 'application/json');
    onNotify?.(`Exported ${activeHierarchicalBookmarks.length} bookmark(s) as JSON`);
  };

  const handleExportBookmarksMarkdown = () => {
    if (!activeDoc) return;
    const raw = exportBookmarksToMarkdown(activeDoc.title, activeHierarchicalBookmarks);
    const safeBase = activeDoc.title.replace(/\.[^.]+$/, '') || 'study-document';
    downloadBlobBytes(new TextEncoder().encode(raw), `${safeBase}-bookmarks.md`, 'text/markdown');
    onNotify?.(`Exported ${activeHierarchicalBookmarks.length} bookmark(s) as Markdown`);
  };

  const handleImportBookmarksRaw = async (
    rawContent: string,
    isMarkdown: boolean,
    replaceExisting: boolean
  ) => {
    if (!activeDoc) return;
    try {
      const parsed = isMarkdown
        ? parseImportedBookmarksMarkdown(rawContent, activeDoc.id, activeDoc.pageCount)
        : parseImportedBookmarksJson(rawContent, activeDoc.id, activeDoc.pageCount);
      if (replaceExisting) {
        await StudyDocsIdbStore.deleteHierarchicalBookmarksForDocument(activeDoc.id);
      }
      if (parsed.imported.length > 0) {
        await StudyDocsIdbStore.upsertHierarchicalBookmarks(parsed.imported);
      }
      const updatedList = await StudyDocsIdbStore.listHierarchicalBookmarksForDocument(activeDoc.id);
      setHierarchicalBookmarksByDoc((prev) => new Map(prev).set(activeDoc.id, updatedList));
      await syncLegacyBookmarksStrip(activeDoc, updatedList);
      if (searchResultsRef.current.length > 0) setSearchResultsStale(true);
      onNotify?.(`Imported ${parsed.imported.length} bookmark(s)`);
    } catch (err) {
      onNotify?.(err instanceof Error ? err.message : 'Failed to import bookmarks.');
    }
  };

  const handleStartOrResumeIndexing = async (forceReindex = false) => {
    if (!activeDoc || !docBytes) return;
    cancelActiveSearch();
    const controller = new AbortController();
    indexAbortRef.current = controller;
    setSearching(true);
    setIsIndexingPaused(false);
    try {
      await indexStudyDocIncrementalWeb({
        document: activeDoc,
        forceReindex,
        signal: controller.signal,
        extractPage: async (pageIdx, sig) =>
          extractStudyDocPageTextWithFallback({
            bytes: docBytes,
            mimeType: activeDoc.mimeType,
            pageNumber: pageIdx,
            pdfHandle: pdfHandleRef.current,
            signal: sig,
          }),
        onProgress: (prog) => {
          if (!controller.signal.aborted) {
            setSearchProgress(prog);
          }
        },
      });
      await refreshStage3Stores();
      if (searchQuery.trim()) {
        setSearchResultsStale(true);
      }
    } catch (err) {
      if ((err as { name?: string })?.name === 'AbortError' || controller.signal.aborted) {
        setIsIndexingPaused(true);
      } else {
        onNotify?.(err instanceof Error ? err.message : 'Indexing failed.');
      }
    } finally {
      if (indexAbortRef.current === controller) {
        indexAbortRef.current = null;
        setSearching(false);
      }
      await refreshStage3Stores();
    }
  };

  const handlePauseIndexing = () => {
    setIsIndexingPaused(true);
    cancelActiveSearch();
  };

  const handleInvalidateCurrentPageIndex = async () => {
    if (!activeDoc) return;
    await StudyDocsIdbStore.invalidatePageIndex(activeDoc.id, currentPage);
    await refreshStage3Stores();
    if (searchResultsRef.current.length > 0) {
      setSearchResultsStale(true);
    }
    onNotify?.(`Invalidated search index for page ${currentPage + 1}. Click Re-Index/Index to refresh.`);
  };

  const handleRunSearch = async (queryOverride?: string) => {
    if (!activeDoc) return;
    const q = (queryOverride ?? searchQuery).trim();
    cancelActiveSearch();
    if (!q) {
      setSearchResults([]);
      setActiveSearchMatchIndex(-1);
      setSearchProgress(null);
      setSearchResultsStale(false);
      return;
    }

    const controller = new AbortController();
    searchAbortRef.current = controller;
    setSearching(true);
    setIsIndexingPaused(false);
    setSearchResultsStale(false);

    const openTabDocIds = new Set(workspaceSessions.openSessions.map((s) => s.documentId));

    const runSnapshot = async () => {
      const stores = await refreshStage3Stores();
      const hits = searchIndexedDocumentsInMemory({
        documents,
        activeDocumentId: activeDoc.id,
        currentPage,
        openTabDocumentIds: openTabDocIds,
        query: q,
        filters: searchFilters,
        pageIndexesByDoc: stores.idxMap,
        annotationsByDoc: stores.annMap,
        hierarchicalBookmarksByDoc: stores.bmMap,
      });
      if (!controller.signal.aborted) {
        setSearchResults(hits);
        setActiveSearchMatchIndex((prev) =>
          hits.length === 0 ? -1 : prev >= 0 && prev < hits.length ? prev : 0
        );
      }
      return hits;
    };

    try {
      await runSnapshot();

      const needsTextIndex =
        searchFilters.sources.includes('NATIVE') || searchFilters.sources.includes('OCR');
      if (needsTextIndex) {
        let targetDocs: StudyDocumentRecord[];
        if (
          searchFilters.scope === 'CURRENT_PAGE' ||
          searchFilters.scope === 'CURRENT_DOCUMENT' ||
          searchFilters.scope === 'PAGE_RANGE'
        ) {
          targetDocs = [activeDoc];
        } else if (searchFilters.scope === 'ALL_OPEN_TABS') {
          const openList = documents.filter((d) => openTabDocIds.has(d.id));
          targetDocs = openList.length > 0 ? openList : [activeDoc];
        } else {
          targetDocs = documents;
        }

        for (const tDoc of targetDocs) {
          if (controller.signal.aborted) break;
          let targetBytes: Uint8Array | null = tDoc.id === activeDoc.id ? docBytes : null;
          let tempHandle: OpenStudyPdfHandle | null = null;
          let handle: OpenStudyPdfHandle | null = tDoc.id === activeDoc.id ? pdfHandleRef.current : null;
          try {
            if (!targetBytes) {
              const stored = await StudyDocsIdbStore.getDocumentBlob(tDoc.storageRef);
              if (stored?.bytes?.byteLength) {
                targetBytes = new Uint8Array(stored.bytes);
              }
            }
            if (!targetBytes) continue;
            if (tDoc.mimeType === 'application/pdf' && !handle) {
              tempHandle = await openPdfDocumentHandle(
                targetBytes,
                sessionPasswordsRef.current.get(tDoc.id)
              );
              handle = tempHandle;
            }
            const pageNumbers =
              searchFilters.scope === 'CURRENT_PAGE'
                ? [Math.max(0, Math.min(Math.max(0, tDoc.pageCount - 1), currentPage))]
                : searchFilters.scope === 'PAGE_RANGE'
                ? Array.from(
                    {
                      length: Math.max(
                        0,
                        Math.min(tDoc.pageCount, searchFilters.pageRangeEnd) -
                          Math.max(1, searchFilters.pageRangeStart) +
                          1
                      ),
                    },
                    (_, i) => Math.max(1, searchFilters.pageRangeStart) - 1 + i
                  )
                : undefined;

            const safeBytes = targetBytes;
            const safeHandle = handle;
            await indexStudyDocIncrementalWeb({
              document: tDoc,
              pageNumbers,
              signal: controller.signal,
              extractPage: async (pageIdx, sig) =>
                extractStudyDocPageTextWithFallback({
                  bytes: safeBytes,
                  mimeType: tDoc.mimeType,
                  pageNumber: pageIdx,
                  pdfHandle: safeHandle,
                  password: sessionPasswordsRef.current.get(tDoc.id),
                  signal: sig,
                }),
              onProgress: (prog) => {
                if (!controller.signal.aborted) {
                  setSearchProgress({
                    ...prog,
                    statusMessage: `${tDoc.title}: ${prog.statusMessage}`,
                  });
                }
              },
            });
            await runSnapshot();
          } finally {
            if (tempHandle) {
              await tempHandle.dispose().catch(() => undefined);
            }
          }
        }
      }
    } catch (err) {
      if ((err as { name?: string })?.name === 'AbortError' || controller.signal.aborted) {
        setIsIndexingPaused(true);
      } else {
        onNotify?.(
          err instanceof Error ? sanitizeWebErrorNoSecrets(err.message) : 'Search failed.'
        );
      }
    } finally {
      if (searchAbortRef.current === controller) {
        searchAbortRef.current = null;
        setSearching(false);
      }
    }
  };

  const handleSelectSearchMatch = (index: number) => {
    if (index < 0 || index >= searchResults.length) return;
    setActiveSearchMatchIndex(index);
    const hit = searchResults[index];
    if (hit.documentId && activeDoc && hit.documentId !== activeDoc.id) {
      const targetDoc = documents.find((d) => d.id === hit.documentId);
      if (targetDoc) {
        void openDocument(targetDoc, hit.pageNumber);
        return;
      }
    }
    goToPage(hit.pageNumber, { recordJumpHistory: true });
  };

  const handleStepSearchMatch = (delta: number) => {
    if (searchResults.length === 0) return;
    const base = activeSearchMatchIndex < 0 ? 0 : activeSearchMatchIndex;
    const next = (base + delta + searchResults.length) % searchResults.length;
    handleSelectSearchMatch(next);
  };

  const handleStageScroll = () => {
    if (!activeDoc || !scrollContainerRef.current) return;
    const offset = Math.max(0, Math.round(scrollContainerRef.current.scrollTop));
    scrollOffsetRef.current = offset;
    if (restoreTargetRef.current?.active) return;
    if (isMeaningfulScrollDelta(lastHudScrollAnchorRef.current, offset, MEANINGFUL_SCROLL_DELTA_PX)) {
      lastHudScrollAnchorRef.current = offset;
      revealFloatingPageHudPill();
    }
    if (scrollSaveTimerRef.current !== null) window.clearTimeout(scrollSaveTimerRef.current);
    scrollSaveTimerRef.current = window.setTimeout(() => {
      flushReadingCheckpointRef.current(currentPageRef.current, offset);
    }, 400);
  };

  const handleExportAnnotatedPdf = async () => {
    if (!activeDoc || !docBytes) return;
    setExportProgress(`Exporting page 1/${activeDoc.pageCount}...`);
    try {
      const refSet = collectReferencedImageAssetRefs(
        Array.from(annotationsByPage.values()).map((rec) => rec.annotations)
      );
      if (refSet.size > 0) {
        await preloadCanvasImageAssets(refSet);
      }
      const { exportAnnotatedDocumentAsPdf } = await import('../../utils/studyDocPdfExporter');
      const pdfBytes = await exportAnnotatedDocumentAsPdf({
        doc: activeDoc,
        annotationsByPage,
        exportWidthPx: 1280,
        includeAnnotations:
          workspacePolicyPrefs.quickActionConfig.captureWithAnnotations ?? true,
        resolveImageAsset: (assetRef) => getCachedCanvasImageElementSync(assetRef),
        renderBasePage: async (pageIdx, widthPx) => {
          if (activeDoc.mimeType === 'application/pdf') {
            if (!pdfHandleRef.current) {
              pdfHandleRef.current = await openPdfDocumentHandle(
                docBytes,
                sessionPasswordsRef.current.get(activeDoc.id)
              );
            }
            return pdfHandleRef.current.renderPage(pageIdx, widthPx);
          }
          return renderImageBytesToCanvas(docBytes, activeDoc.mimeType, widthPx);
        },
        onProgress: (done, total) => setExportProgress(`Exporting page ${done}/${total}...`),
      });
      const baseName = activeDoc.title.replace(/\.[^.]+$/, '') || 'study-document';
      downloadBlobBytes(pdfBytes, `${baseName}-annotated.pdf`, 'application/pdf');
      onNotify?.(`Exported "${baseName}-annotated.pdf" (original untouched)`);
    } catch (err) {
      onNotify?.(
        err instanceof Error ? err.message : 'Failed to export annotated PDF.'
      );
    } finally {
      setExportProgress(null);
    }
  };

  const handleExportAnnotatedPng = async () => {
    if (!activeDoc || !docBytes) return;
    setExportProgress('Rendering PNG...');
    try {
      const refSet = collectReferencedImageAssetRefs([currentPageRecord.annotations]);
      if (refSet.size > 0) {
        await preloadCanvasImageAssets(refSet);
      }
      const { exportAnnotatedSingleImageAsPng } = await import('../../utils/studyDocPdfExporter');
      const pngBytes = await exportAnnotatedSingleImageAsPng({
        doc: activeDoc,
        annotationRecord: currentPageRecord,
        includeAnnotations:
          workspacePolicyPrefs.quickActionConfig.captureWithAnnotations ?? true,
        resolveImageAsset: (assetRef) => getCachedCanvasImageElementSync(assetRef),
        renderBasePage: async () =>
          renderImageBytesToCanvas(docBytes, activeDoc.mimeType, 1600),
      });
      const baseName = activeDoc.title.replace(/\.[^.]+$/, '') || 'study-image';
      downloadBlobBytes(pngBytes, `${baseName}-annotated.png`, 'image/png');
      onNotify?.(`Exported "${baseName}-annotated.png"`);
    } catch (err) {
      onNotify?.(
        err instanceof Error ? err.message : 'Failed to export annotated PNG.'
      );
    } finally {
      setExportProgress(null);
    }
  };

  const handleInsertCanvasImageFile = async (file: File | null) => {
    try {
      if (!file || !activeDoc) return;
      const imported = await processAndImportCanvasImageFile(file);
      await loadCachedCanvasImageElement(imported.assetRef);
      const targetPage = currentPageRef.current;
      const renderedPage = renderedPages[targetPage];
      const dimEntry = pageDimsMap[targetPage];
      const rawPageAspect =
        renderedPage && renderedPage.height > 0
          ? renderedPage.width / renderedPage.height
          : dimEntry && dimEntry.h > 0
            ? dimEntry.w / dimEntry.h
            : 0.7727;
      const pageAspect = Math.max(0.25, Math.min(4, rawPageAspect));
      const imgAspect = Math.max(
        0.15,
        Math.min(6, imported.widthPx / Math.max(1, imported.heightPx))
      );
      const normRatio = Math.max(0.12, Math.min(8, imgAspect / pageAspect));
      const rawW = normRatio >= 1 ? 0.42 : Math.max(0.08, Math.min(0.72, 0.42 * normRatio));
      const rawH = normRatio >= 1 ? Math.max(0.08, Math.min(0.72, 0.42 / normRatio)) : 0.42;
      const boxW = Math.max(0.08, Math.min(0.86, rawW));
      const boxH = Math.max(0.08, Math.min(0.86, rawH));
      const boxX = Math.max(0.04, Math.min(0.96 - boxW, (1 - boxW) / 2));
      const boxY = Math.max(0.04, Math.min(0.96 - boxH, (1 - boxH) / 2));
      const newObj: CanvasObjectAnnotation = {
        id: `img_${Date.now()}_${Math.floor(100 + Math.random() * 900)}`,
        kind: 'IMAGE_SNIPPET',
        rect: { x: boxX, y: boxY, width: boxW, height: boxH },
        colorHex: '#0284C7',
        strokeWidthNorm: 0.004,
        opacity: 1,
        lineStyle: 'SOLID',
        label: 'Image',
        assetRef: imported.assetRef,
        metadata: {
          widthPx: String(imported.widthPx),
          heightPx: String(imported.heightPx),
          mimeType: imported.mimeType,
        },
        createdAt: Date.now(),
      };
      const curRec =
        annotationsByPage.get(targetPage) ?? emptyAnnotationRecord(activeDoc.id, targetPage);
      mutateSpecificPage(
        targetPage,
        {
          ...curRec.annotations,
          canvasObjects: [...(curRec.annotations.canvasObjects ?? []), newObj],
        },
        curRec.masks
      );
      onNotify?.(`Inserted image on page ${targetPage + 1}.`);
    } catch (err) {
      onNotify?.(
        err instanceof Error ? err.message : 'Failed to insert selected image.'
      );
    } finally {
      if (canvasImageFileInputRef.current) {
        canvasImageFileInputRef.current.value = '';
      }
    }
  };

  const handleRotatePage = (pageIdx: number, reset = false) => {
    const curRot = normalizeRotationDegrees(viewerPrefs.pageRotations?.[pageIdx] ?? 0);
    const nextRot = reset ? 0 : (curRot + 90) % 360;
    void updateViewerPrefs((cur) => {
      const nextMap = { ...(cur.pageRotations || {}) };
      if (nextRot === 0) delete nextMap[pageIdx];
      else nextMap[pageIdx] = nextRot;
      return { ...cur, pageRotations: nextMap };
    });
  };

  const handleTriggerLink = (lnk: PdfLinkHitbox) => {
    if (lnk.kind === 'GOTO' && typeof lnk.pageNumber === 'number') {
      goToPage(lnk.pageNumber, { recordJumpHistory: true });
      return;
    }
    if (lnk.kind === 'URI' && lnk.uri) {
      setPendingExternalUri(lnk.uri);
    }
  };

  const handleSubmitDirectJump = () => {
    if (!activeDoc) return;
    const parsed = parseDirectPageInput(jumpInputDraft, activeDoc.pageCount);
    if (!parsed.valid) {
      setJumpError(parsed.reason);
      return;
    }
    setJumpError(null);
    setShowJumpModal(false);
    goToPage(parsed.pageIndex, { recordJumpHistory: true });
  };

  const handleImportFromDeviceInReader = useCallback(
    async (file: File | null) => {
      if (!file) return;
      if (file.size <= 0) {
        onNotify?.(`"${file.name}" is empty (0 bytes) and cannot be imported.`);
        return;
      }
      try {
        const refreshedQuota = getPdfImportQuotaState();
        const availableStorage = await estimateAvailableStorageBytes();
        const preflight = checkImportPreflight({
          fileName: file.name,
          fileSizeBytes: file.size,
          quotaState: refreshedQuota,
          availableStorageBytes: availableStorage,
        });
        if (!preflight.ok) {
          onNotify?.(
            `${preflight.details.explanation} Open Library to adjust quota or apply one-time override.`
          );
          return;
        }
        const bytes = new Uint8Array(await file.arrayBuffer());
        const sig = detectAndValidateDocumentSignature(bytes, file.type);
        if (!sig.valid || !sig.mimeType) {
          onNotify?.(sig.reason || `Unsupported file signature for "${file.name}".`);
          return;
        }
        const probe = await probeStudyDocument(bytes, sig.mimeType);
        const cap = getPresetLimitBytes(
          refreshedQuota.policyPreset,
          refreshedQuota.customPerFileLimitBytes
        );
        const res = await StudyDocsIdbStore.importDocumentBytes({
          bytes,
          fileName: file.name,
          declaredMimeType: sig.mimeType,
          pageCount: probe.pageCount,
          allowDuplicate: false,
          maxBytes: Math.max(cap, bytes.byteLength),
        });
        if (res.status === 'DUPLICATE') {
          // Import never changes the current screen; opening requires an explicit user action.
          onNotify?.(`"${res.existing.title}" is already in Library.`);
          return;
        }
        await onRefreshDocuments();
        // [DEPRECATED 2026-12-13] Reason: Library-view imports auto-opened the PDF (openDocument(res.record)), changing the user's screen. Imports now always save to Library without navigation. Restore if: auto-open from Library is desired.
        onNotify?.(`Imported "${res.record.title}" (${res.record.pageCount}p) — saved to Library`);
      } catch (err) {
        if (
          err instanceof StudyDocRenderError &&
          (err.code === 'PASSWORD_PROTECTED' || err.code === 'BAD_PASSWORD')
        ) {
          const bytes = new Uint8Array(await file.arrayBuffer());
          setPendingReaderImportPassword({
            bytes,
            file,
            message: err.message,
            isBadPassword: err.code === 'BAD_PASSWORD',
            attemptNonce: Date.now(),
          });
        } else {
          onNotify?.(
            err instanceof Error
              ? sanitizeWebErrorNoSecrets(err.message)
              : `Failed to import "${file.name}".`
          );
        }
      } finally {
        if (importDeviceFileInputRef.current) {
          importDeviceFileInputRef.current.value = '';
        }
      }
    },
    [activeDoc, onNotify, onRefreshDocuments, openDocument]
  );

  const handleRequestUnlockDocument = useCallback(
    (docId: string, pageNumber?: number, message?: string) => {
      const targetDoc =
        (activeDoc && activeDoc.id === docId ? activeDoc : undefined) ??
        documents.find((d) => d.id === docId);
      if (!targetDoc) return;
      unlockPromptSuppressedRef.current.delete(docId);
      setPendingSessionUnlock({
        doc: targetDoc,
        pageNumber,
        message: message || 'Enter the PDF password to unlock this document for the current session.',
        isBadPassword: false,
        attemptNonce: Date.now(),
      });
    },
    [activeDoc, documents]
  );

  const handleRetryRenderOrReload = useCallback(
    (pageNumber?: number) => {
      if (!activeDoc) return;
      if (docDiagnostic || !docBytes) {
        const currentSess = workspaceSessions.activeSession;
        if (currentSess) {
          void bindSessionToReader(currentSess, activeDoc);
        }
        return;
      }
      if (typeof pageNumber === 'number') {
        setPageDiagnostics((prev) => {
          const next = { ...prev };
          delete next[pageNumber];
          return next;
        });
      } else {
        setPageDiagnostics({});
      }
      setRenderError(null);
      setRenderRetryNonce((n) => n + 1);
    },
    [activeDoc, bindSessionToReader, docBytes, docDiagnostic, workspaceSessions.activeSession]
  );

  const handleSubmitSessionUnlockPassword = useCallback(
    async (candidatePassword: string) => {
      const target = pendingSessionUnlock;
      if (!target || !candidatePassword) return;
      setPendingSessionUnlock((prev) => (prev ? { ...prev, busy: true } : null));
      try {
        const stored = await StudyDocsIdbStore.getDocumentBlob(target.doc.storageRef);
        if (!stored || !stored.bytes || stored.bytes.byteLength === 0) {
          throw new StudyDocRenderError('MISSING_FILE', 'Stored PDF binary could not be located.');
        }
        const verifyHandle = await openPdfDocumentHandle(
          new Uint8Array(stored.bytes),
          candidatePassword
        );
        await verifyHandle.dispose().catch(() => undefined);

        sessionPasswordsRef.current.set(target.doc.id, candidatePassword);
        unlockPromptSuppressedRef.current.delete(target.doc.id);
        setPendingSessionUnlock(null);

        if (activeDoc && target.doc.id === activeDoc.id) {
          const sess = workspaceSessions.activeSession;
          if (sess) {
            await bindSessionToReader(sess, target.doc);
          }
        } else {
          setRenderRetryNonce((n) => n + 1);
        }
        onNotify?.(`Unlocked "${target.doc.title}" for active session`);
      } catch (err) {
        const diag = buildWebRenderDiagnostic(err, {
          passwordSupplied: true,
          pageNumber: target.pageNumber,
          secretCandidates: [candidatePassword],
        });
        if (diag.kind === 'BAD_PASSWORD' || diag.kind === 'PASSWORD_REQUIRED') {
          setPendingSessionUnlock((prev) =>
            prev
              ? {
                  ...prev,
                  message: diag.message,
                  isBadPassword: true,
                  attemptNonce: prev.attemptNonce + 1,
                  busy: false,
                }
              : null
          );
        } else {
          setPendingSessionUnlock(null);
          if (activeDoc && target.doc.id === activeDoc.id) {
            setDocDiagnostic(diag);
            setRenderError(diag.message);
          } else {
            onNotify?.(diag.message);
          }
        }
      }
    },
    [activeDoc, bindSessionToReader, onNotify, pendingSessionUnlock, workspaceSessions.activeSession]
  );

  const handleSubmitReaderImportPassword = useCallback(
    async (candidatePassword: string) => {
      const target = pendingReaderImportPassword;
      if (!target || !candidatePassword) return;
      setPendingReaderImportPassword((prev) => (prev ? { ...prev, busy: true } : null));
      try {
        const refreshedQuota = getPdfImportQuotaState();
        const probe = await probeStudyDocument(
          target.bytes,
          'application/pdf',
          candidatePassword
        );
        const cap = getPresetLimitBytes(
          refreshedQuota.policyPreset,
          refreshedQuota.customPerFileLimitBytes
        );
        const res = await StudyDocsIdbStore.importDocumentBytes({
          bytes: target.bytes,
          fileName: target.file.name,
          declaredMimeType: 'application/pdf',
          pageCount: probe.pageCount,
          allowDuplicate: false,
          maxBytes: Math.max(cap, target.bytes.byteLength),
        });
        setPendingReaderImportPassword(null);
        if (res.status === 'DUPLICATE') {
          sessionPasswordsRef.current.set(res.existing.id, candidatePassword);
          // Import never changes the current screen; opening requires an explicit user action.
          onNotify?.(`"${res.existing.title}" is already in Library.`);
          return;
        }
        sessionPasswordsRef.current.set(res.record.id, candidatePassword);
        await onRefreshDocuments();
        // [DEPRECATED 2026-12-13] Reason: Library-view imports auto-opened the PDF (openDocument(res.record)), changing the user's screen. Imports now always save to Library without navigation. Restore if: auto-open from Library is desired.
        onNotify?.(`Imported "${res.record.title}" (${res.record.pageCount}p) — saved to Library`);
      } catch (err) {
        const diag = buildWebRenderDiagnostic(err, {
          passwordSupplied: true,
          secretCandidates: [candidatePassword],
        });
        if (diag.kind === 'BAD_PASSWORD' || diag.kind === 'PASSWORD_REQUIRED') {
          setPendingReaderImportPassword((prev) =>
            prev
              ? {
                  ...prev,
                  message: diag.message,
                  isBadPassword: true,
                  attemptNonce: prev.attemptNonce + 1,
                  busy: false,
                }
              : null
          );
        } else {
          setPendingReaderImportPassword(null);
          onNotify?.(diag.message);
        }
      }
    },
    [activeDoc, onNotify, onRefreshDocuments, openDocument, pendingReaderImportPassword]
  );

  const updateSplitScratchNotes = useCallback((nextText: string) => {
    setSplitScratchNotes(nextText);
    try {
      if (typeof localStorage !== 'undefined') {
        localStorage.setItem('examset_pdf_split_scratch_notes_v1', nextText);
      }
    } catch {
      // Ignore storage quota / private mode issues
    }
  }, []);

  const requestStartSplitScreen = useCallback(
    (direction: SplitDirection, secondarySessionId?: string | null) => {
      if (direction === 'NONE') {
        workspaceSessions.setSplitScreen('NONE');
        return;
      }
      if (direction === 'VERTICAL' && !workspaceMetrics.canSplitSideBySide) {
        setPendingNarrowSplitTarget({ secondarySessionId });
        return;
      }
      const fallbackSecondary =
        secondarySessionId !== undefined
          ? secondarySessionId
          : workspaceSessions.openSessions.find(
              (s) => s.sessionId !== workspaceSessions.activeSession?.sessionId
            )?.sessionId ?? null;
      workspaceSessions.setSplitScreen(direction, fallbackSecondary);
    },
    [workspaceMetrics.canSplitSideBySide, workspaceSessions]
  );

  const handleImportRelinkFile = useCallback(
    async (file: File | null) => {
      const targetOldId = pendingRelinkOldDocId;
      setPendingRelinkOldDocId(null);
      if (relinkFileInputRef.current) {
        relinkFileInputRef.current.value = '';
      }
      if (!file || !targetOldId) return;
      if (file.size <= 0) {
        onNotify?.(`"${file.name}" is empty (0 bytes) and cannot be imported.`);
        return;
      }
      try {
        const refreshedQuota = getPdfImportQuotaState();
        const availableStorage = await estimateAvailableStorageBytes();
        const preflight = checkImportPreflight({
          fileName: file.name,
          fileSizeBytes: file.size,
          quotaState: refreshedQuota,
          availableStorageBytes: availableStorage,
        });
        if (!preflight.ok) {
          onNotify?.(preflight.details.explanation);
          return;
        }
        const bytes = new Uint8Array(await file.arrayBuffer());
        const sig = detectAndValidateDocumentSignature(bytes, file.type);
        if (!sig.valid || !sig.mimeType) {
          onNotify?.(sig.reason || `Unsupported file signature for "${file.name}".`);
          return;
        }
        const probe = await probeStudyDocument(bytes, sig.mimeType);
        const cap = getPresetLimitBytes(
          refreshedQuota.policyPreset,
          refreshedQuota.customPerFileLimitBytes
        );
        const res = await StudyDocsIdbStore.importDocumentBytes({
          bytes,
          fileName: file.name,
          declaredMimeType: sig.mimeType,
          pageCount: probe.pageCount,
          allowDuplicate: false,
          maxBytes: Math.max(cap, bytes.byteLength),
        });
        const finalDoc = res.status === 'DUPLICATE' ? res.existing : res.record;
        if (res.status === 'IMPORTED') {
          await onRefreshDocuments();
        }
        userClosedToLibraryRef.current = false;
        await workspaceSessions.relinkMissingPresetDocument(targetOldId, finalDoc);
        onNotify?.(`Relinked preset tab to "${finalDoc.title}"`);
      } catch (err) {
        onNotify?.(err instanceof Error ? err.message : `Failed to relink "${file.name}".`);
      }
    },
    [onNotify, onRefreshDocuments, pendingRelinkOldDocId, workspaceSessions]
  );

  const tabContextActions: PdfTabContextActions = useMemo(
    () => ({
      onActivateTab: (sid) => void activateTabSession(sid),
      onCloseTab: (sid) => workspaceSessions.requestCloseSession(sid),
      onCloseOthers: (sid) => workspaceSessions.closeOtherSessions(sid),
      onCloseToRight: (sid) => workspaceSessions.closeSessionsToRight(sid),
      onCloseUnpinned: () => workspaceSessions.closeUnpinnedSessions(),
      onCloseAll: () => workspaceSessions.closeAllSessions(false),
      onReopenLastClosed: () => void workspaceSessions.reopenLastClosedSession(),
      onTogglePin: (sid) => void workspaceSessions.togglePinSession(sid),
      onToggleLock: (sid) => workspaceSessions.toggleLockSession(sid),
      onDuplicateTab: (sid) => void duplicateTabSession(sid),
      onRequestRenameLabel: (sess) => setRenameTargetSession(sess),
      onRequestColorTag: (sess) => setColorTagTargetSession(sess),
      onRequestMoveToGroup: (sess) => setMoveGroupTargetSession(sess),
      onOpenInSplitScreen: (sess) => requestStartSplitScreen('VERTICAL', sess.sessionId),
      onShowDocumentInfo: (doc) => setInfoTargetDoc(doc),
    }),
    [activateTabSession, duplicateTabSession, requestStartSplitScreen, workspaceSessions]
  );

  if (!activeDoc) {
    const resumeTarget = workspaceSessions.activeSession ?? workspaceSessions.openSessions[0] ?? null;
    const resumeDoc = resumeTarget ? documentsById.get(resumeTarget.documentId) : undefined;
    return (
      <div className="space-y-4">
        <input
          ref={relinkFileInputRef}
          type="file"
          accept="application/pdf,image/png,image/jpeg,image/webp"
          className="hidden"
          onChange={(e) => void handleImportRelinkFile(e.target.files?.[0] || null)}
        />
        <LazySuspenseBoundary
          label="PDF Library"
          fallback={
            <div
              className="p-8 border text-center text-xs font-semibold"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.muted,
                borderRadius: `${tokens.cardRadiusPx}px`,
              }}
            >
              Loading PDF Library…
            </div>
          }
        >
          <LazyPdfStudioLibraryView
            documents={documents}
            onOpenDocument={(d, opts) => void openDocument(d, undefined, opts)}
            onRefreshDocuments={onRefreshDocuments}
            onNotify={onNotify}
            openTabCount={workspaceSessions.openSessions.length}
            activeTabTitle={resumeTarget ? resolveTabDisplayTitle(resumeTarget, resumeDoc) : undefined}
            onResumeWorkspace={() => {
              if (!resumeTarget) return;
              userClosedToLibraryRef.current = false;
              void activateTabSession(resumeTarget.sessionId);
            }}
            workspacePresetsCount={workspaceSessions.workspacePresets.length}
            onOpenGroupsAndPresets={() => setShowPresetsModal(true)}
            onPrefetchStudioReader={prefetchStudioReaderChunks}
          />
        </LazySuspenseBoundary>
        {showPresetsModal && (
          <LazySuspenseBoundary label="workspace presets" fallback={null}>
            <LazyPdfStudioWorkspacePresetsModal
              isOpen={showPresetsModal}
              openSessions={workspaceSessions.openSessions}
              tabGroups={workspaceSessions.tabGroups}
              workspacePresets={workspaceSessions.workspacePresets}
              splitDirection={workspacePolicyPrefs.splitDirection}
              onSaveWorkspacePreset={(name, desc) =>
                void workspaceSessions.saveWorkspacePreset(name, desc)
              }
              onOpenWorkspacePreset={(presetId) => {
                userClosedToLibraryRef.current = false;
                void workspaceSessions.openWorkspacePreset(presetId);
              }}
              onDeleteWorkspacePreset={(presetId) =>
                void workspaceSessions.deleteWorkspacePreset(presetId)
              }
              onCreateTabGroup={(name, hex) => void workspaceSessions.createTabGroup(name, hex)}
              onRenameTabGroup={(gid, newName) =>
                void workspaceSessions.renameTabGroup(gid, newName)
              }
              onToggleTabGroupCollapsed={(gid) =>
                void workspaceSessions.toggleTabGroupCollapsed(gid)
              }
              onDeleteTabGroup={(gid) => void workspaceSessions.deleteTabGroup(gid)}
              onClose={() => setShowPresetsModal(false)}
            />
          </LazySuspenseBoundary>
        )}
        {workspaceSessions.missingPresetRecovery !== null && (
          <LazySuspenseBoundary label="preset relink dialog" fallback={null}>
            <LazyPdfStudioMissingPresetRelinkModal
              recovery={workspaceSessions.missingPresetRecovery}
              libraryDocuments={documents}
              onRelinkWithExistingDocument={(oldId, doc) => {
                userClosedToLibraryRef.current = false;
                void workspaceSessions.relinkMissingPresetDocument(oldId, doc);
              }}
              onImportReplacementDocument={(oldId) => {
                setPendingRelinkOldDocId(oldId);
                relinkFileInputRef.current?.click();
              }}
              onDismiss={workspaceSessions.dismissMissingPresetRecovery}
            />
          </LazySuspenseBoundary>
        )}
      </div>
    );
  }

  const pageHistory = historyByPage[currentPage] || { undo: [], redo: [] };
  const isCurrentBookmarked = isStudyDocPageBookmarked(activeDoc.bookmarks, currentPage);
  const progressPct = getStudyDocProgressPercent(activeDoc);
  const lv = viewerPrefs.layerVisibility;
  const currentRot = normalizeRotationDegrees(viewerPrefs.pageRotations?.[currentPage] ?? 0);
  const appearancePalette = getAppearanceSurfacePalette(readingAppearance);

  const renderSingleStagePage = (pageIdx: number, slotWidthPx: number) => {
    const rendered = renderedPages[pageIdx];
    const pageDiag = pageDiagnostics[pageIdx];
    const isPageLoading = Boolean(renderingPagesSet[pageIdx]) || (renderingPage && pageIdx === currentPage);
    const dims = pageDimsMap[pageIdx] || { w: rendered?.width || 760, h: rendered?.height || 1075 };
    const pageRec =
      annotationsByPage.get(pageIdx) ?? emptyAnnotationRecord(activeDoc.id, pageIdx);
    const rot = normalizeRotationDegrees(viewerPrefs.pageRotations?.[pageIdx] ?? 0);

    if (pageDiag) {
      return (
        <PdfStudioPageDiagnosticCard
          diagnostic={pageDiag}
          pageTagSuffix={String(pageIdx)}
          onRetryRender={() => handleRetryRenderOrReload(pageIdx)}
          onUnlockDocument={
            pageDiag.isUnlockable
              ? () => handleRequestUnlockDocument(activeDoc.id, pageIdx, pageDiag.message)
              : undefined
          }
        />
      );
    }

    if (!rendered) {
      if (!isPageLoading && activeMaterializedPages.includes(pageIdx)) {
        const emptyDiag = buildWebRenderDiagnostic(
          new StudyDocRenderError(
            'RENDER_FAILED',
            `Page ${pageIdx + 1} failed to produce a rendered canvas.`
          ),
          { pageNumber: pageIdx }
        );
        return (
          <PdfStudioPageDiagnosticCard
            diagnostic={emptyDiag}
            pageTagSuffix={String(pageIdx)}
            onRetryRender={() => handleRetryRenderOrReload(pageIdx)}
          />
        );
      }
      const swaps = rot === 90 || rot === 270;
      const ratio = swaps ? dims.w / Math.max(1, dims.h) : dims.h / Math.max(1, dims.w);
      const w = Math.max(220, Math.round(slotWidthPx * effectiveZoomScale));
      const h = Math.round(w * ratio);
      return (
        <div
          className="flex flex-col items-center justify-center border shadow-sm text-xs font-bold"
          style={{
            width: `${w}px`,
            height: `${h}px`,
            backgroundColor: appearancePalette.paperBgHex,
            borderColor: colors.border,
            color: colors.muted,
          }}
        >
          <span>{isPageLoading ? `Rendering page ${pageIdx + 1}…` : `Page ${pageIdx + 1}`}</span>
        </div>
      );
    }

    const swaps = rot === 90 || rot === 270;
    const ratio = swaps ? dims.w / Math.max(1, dims.h) : dims.h / Math.max(1, dims.w);
    const canvasW = Math.max(220, Math.round(slotWidthPx * effectiveZoomScale));
    const canvasH = Math.round(canvasW * ratio);

    return (
      <LazySuspenseBoundary
        compact
        label={`page ${pageIdx + 1}`}
        resetKey={`${activeDoc.id}:${pageIdx}`}
        fallback={
          <div
            className="flex flex-col items-center justify-center border shadow-sm text-xs font-bold"
            style={{
              width: `${canvasW}px`,
              height: `${canvasH}px`,
              backgroundColor: appearancePalette.paperBgHex,
              borderColor: colors.border,
              color: colors.muted,
            }}
          >
            <span>Loading canvas…</span>
          </div>
        }
      >
        <LazyPdfStudioAnnotationCanvas
          baseCanvas={rendered.canvas}
          pageWidthPx={rendered.width}
          pageHeightPx={rendered.height}
          baseWidthPx={slotWidthPx}
          zoomScale={effectiveZoomScale}
          rotationDeg={rot}
          readingAppearance={readingAppearance}
          brightness={brightness}
          contrast={contrast}
          linkHitboxes={linksByPage[pageIdx] || []}
          onTriggerLink={handleTriggerLink}
          onDoubleTapZoom={(cx, cy) => {
            const next = effectiveZoomScale > 1.35 ? 1.0 : 1.75;
            applyFocalZoom(next, cx, cy);
          }}
          onStageSingleTap={handleStageSingleTap}
          activeTool={activeTool}
          shapeVariant={shapeVariant}
          highlightVariant={highlightVariant}
          activeColorHex={activeColorHex}
          strokeWidthNorm={strokeWidthNorm}
          activePenPreset={activePenPreset}
          payload={pageRec.annotations}
          masks={pageRec.masks}
          viewerPrefs={viewerPrefs}
          interactionBehavior={interactionBehavior}
          onMutatePage={(nextPayload, nextMasks) =>
            mutateSpecificPage(pageIdx, nextPayload, nextMasks)
          }
          onToggleMaskReveal={(maskId) => handleToggleMaskRevealForPage(pageIdx, maskId)}
          onUpdateCoverSheet={handleUpdateCoverSheet}
          eraserConfig={workspacePolicyPrefs.quickActionConfig.eraserConfig}
          shapeConfig={
            workspacePolicyPrefs.quickActionConfig.shapeConfig
              ? { ...workspacePolicyPrefs.quickActionConfig.shapeConfig, shapeKind: shapeVariant }
              : undefined
          }
          glowPenConfig={workspacePolicyPrefs.quickActionConfig.glowPenConfig}
          useStylusPressure={workspacePolicyPrefs.quickActionConfig.useStylusPressure ?? true}
          finerPenThickness={workspacePolicyPrefs.quickActionConfig.finerPenThickness ?? false}
          straightAngleCorrection={workspacePolicyPrefs.quickActionConfig.straightAngleCorrection ?? true}
          maskingPenAnswerPopup={workspacePolicyPrefs.quickActionConfig.maskingPenAnswerPopup ?? true}
          referenceLinkEnabled={workspacePolicyPrefs.quickActionConfig.referenceLinkEnabled ?? true}
          annotationMarkerEnabled={workspacePolicyPrefs.quickActionConfig.annotationMarkerEnabled ?? true}
          oneFingerSwipeGesture={workspacePolicyPrefs.quickActionConfig.oneFingerSwipeGesture ?? true}
          oneFingerSwipePen={workspacePolicyPrefs.quickActionConfig.oneFingerSwipePen ?? false}
          eraserGestureInPenMode={workspacePolicyPrefs.quickActionConfig.eraserGestureInPenMode ?? false}
          touchAndHoldInPenMode={workspacePolicyPrefs.quickActionConfig.touchAndHoldInPenMode ?? true}
          onFlipPrevPage={handleStepPrevPage}
          onFlipNextPage={handleStepNextPage}
          reducedMotion={
            tokens.animationIntensity === 'REDUCED' ||
            (typeof window !== 'undefined' &&
              typeof window.matchMedia === 'function' &&
              window.matchMedia('(prefers-reduced-motion: reduce)').matches)
          }
          activeStickerRef={workspacePolicyPrefs.quickActionConfig.activeStickerRef}
          onAutoDeselectEraser={() => {
            const fallbackTool = lastDrawingToolRef.current || 'INK';
            setActiveTool(fallbackTool);
            workspaceSessions.updateQuickActionConfig({
              ...workspacePolicyPrefs.quickActionConfig,
              floatingCapsuleActiveTool: fallbackTool,
            });
          }}
          onLassoSelectionChanged={setHasLassoSelection}
          pageTextRuns={pageTextRunsByPage[pageIdx] ?? []}
          onNotify={onNotify}
        />
      </LazySuspenseBoundary>
    );
  };

  const handleQuickAction = (action: QuickActionId) => {
    touchImmersiveChrome();
    switch (action) {
      case 'LIBRARY':
        closeActiveDocument();
        break;
      case 'SEARCH':
        setShowSearchPanel((v) => !v);
        break;
      case 'ANNOTATE':
        workspaceSessions.updateQuickActionConfig({
          ...workspacePolicyPrefs.quickActionConfig,
          floatingToolbarCollapsed: !workspacePolicyPrefs.quickActionConfig.floatingToolbarCollapsed,
        });
        break;
      case 'NOTES_INSPECTOR':
        setShowLayerPanel((v) => !v);
        break;
      case 'BOOKMARKS_OUTLINE':
        setRequestedDrawerTab('OUTLINE');
        setShowNavDrawer(true);
        break;
      case 'PAGE_NAV':
        setRequestedDrawerTab('PAGES');
        setShowNavDrawer(true);
        break;
      case 'EXPORT_PRINT':
        setShowExportPrintModal(true);
        break;
      case 'RECALL_COVER':
        handleUpdateCoverSheet({
          ...viewerPrefs.coverSheet,
          enabled: !viewerPrefs.coverSheet.enabled,
        });
        break;
      case 'SPLIT_SCREEN':
        if (workspacePolicyPrefs.splitDirection !== 'NONE') {
          workspaceSessions.setSplitScreen('NONE');
        } else {
          requestStartSplitScreen('VERTICAL');
        }
        break;
      case 'TAB_MANAGER':
        setShowTabManagerModal(true);
        break;
      case 'MORE':
        setShowMoreDrawer((v) => !v);
        break;
    }
  };

  const hasExpandableReaderChrome =
    !isPresentationMode &&
    !isChromeCollapsed &&
    (showSearchPanel ||
      normalizedBookmarks.length > 0 ||
      showLayerPanel ||
      showCoverPanel ||
      workspacePolicyPrefs.splitDirection !== 'NONE');

  const showBottomDock =
    effectiveChromeVisible &&
    workspacePolicyPrefs.quickActionConfig.visible &&
    workspacePolicyPrefs.quickActionConfig.actions.length > 0;

  return (
    <PdfReaderThemeScope>
    <div
      ref={workspaceRootRef}
      data-testid="pdf-studio-workspace-root"
      data-reader-shell-root="true"
      data-is-landscape={String(workspaceMetrics.isLandscape)}
      data-show-tab-strip={String(workspaceMetrics.showPersistentTabStrip)}
      className="flex-1 h-full min-h-0 w-full flex flex-col overflow-hidden"
      style={{ backgroundColor: colors.bg, color: colors.ink }}
    >
      <input
        ref={importDeviceFileInputRef}
        type="file"
        accept="application/pdf,image/png,image/jpeg,image/webp"
        className="hidden"
        onChange={(e) => void handleImportFromDeviceInReader(e.target.files?.[0] || null)}
      />
      <input
        ref={relinkFileInputRef}
        type="file"
        accept="application/pdf,image/png,image/jpeg,image/webp"
        className="hidden"
        onChange={(e) => void handleImportRelinkFile(e.target.files?.[0] || null)}
      />
      <input
        ref={canvasImageFileInputRef}
        type="file"
        accept="image/png,image/jpeg,image/webp"
        className="hidden"
        onChange={(e) => void handleInsertCanvasImageFile(e.target.files?.[0] || null)}
      />

      {/* Slot 1: TopChromeSlot (Flexcil Slim 42px 4-Icon Command Bar) */}
      {effectiveChromeVisible && (
        <div
          data-testid="pdf-top-chrome-slot"
          className="shrink-0 es-pdf-slot-top border-b px-1"
          style={{ backgroundColor: colors.surface, borderColor: colors.border }}
        >
          <PdfStudioTopCommandBar
            document={activeDoc}
            activeSession={workspaceSessions.activeSession}
            openTabCount={workspaceSessions.openSessions.length}
            closedSessionsCount={workspaceSessions.closedSessions.length}
            currentPage={currentPage}
            isCurrentBookmarked={isCurrentBookmarked}
            showNavDrawer={showNavDrawer}
            showViewPanel={showViewPanel}
            showSearchPanel={showSearchPanel}
            exportProgress={exportProgress}
            isSplitActive={workspacePolicyPrefs.splitDirection !== 'NONE'}
            isAnnotationActive={
              !workspacePolicyPrefs.quickActionConfig.floatingToolbarCollapsed &&
              activeTool !== 'PAN_ZOOM'
            }
            metrics={workspaceMetrics}
            drawerButtonRef={navDrawerTriggerRef}
            onBackToLibrary={closeActiveDocument}
            onToggleNavDrawer={() => {
              touchImmersiveChrome();
              void refreshReadingHistory();
              setShowNavDrawer((v) => !v);
            }}
            onOpenPageOverview={() => {
              touchImmersiveChrome();
              setShowPageOverview(true);
            }}
            onToggleQuickAnnotation={() => {
              touchImmersiveChrome();
              workspaceSessions.updateQuickActionConfig({
                ...workspacePolicyPrefs.quickActionConfig,
                floatingToolbarCollapsed:
                  !workspacePolicyPrefs.quickActionConfig.floatingToolbarCollapsed,
              });
            }}
            onOpenDirectJump={() => {
              touchImmersiveChrome();
              revealFloatingPageHudPill();
              setShowFloatingPageHud(true);
            }}
            onToggleSearch={() => {
              touchImmersiveChrome();
              setShowSearchPanel((v) => !v);
            }}
            onToggleBookmarkDialog={() => {
              touchImmersiveChrome();
              openBookmarkManager();
            }}
            onOpenTabManager={() => {
              touchImmersiveChrome();
              setShowTabManagerModal(true);
            }}
            onAddFromLibrary={closeActiveDocument}
            onImportFromDevice={() => importDeviceFileInputRef.current?.click()}
            onOpenRecentHistory={() => {
              touchImmersiveChrome();
              void refreshReadingHistory();
              setRequestedDrawerTab('HISTORY');
              setShowNavDrawer(true);
            }}
            onDuplicateCurrentView={() => {
              touchImmersiveChrome();
              const sid = workspaceSessions.activeSession?.sessionId;
              if (sid) void duplicateTabSession(sid);
              else void openDocument(activeDoc, currentPage, { duplicateView: true });
            }}
            onReopenLastClosedTab={() => {
              touchImmersiveChrome();
              void workspaceSessions.reopenLastClosedSession();
            }}
            onToggleViewPanel={() => {
              touchImmersiveChrome();
              setShowViewPanel((v) => !v);
            }}
            onEnterPresentationMode={() => setIsPresentationMode(true)}
            onToggleSplitScreen={() => {
              touchImmersiveChrome();
              if (workspacePolicyPrefs.splitDirection !== 'NONE') {
                workspaceSessions.setSplitScreen('NONE');
              } else {
                requestStartSplitScreen('VERTICAL');
              }
            }}
            onOpenGroupsAndPresets={() => {
              touchImmersiveChrome();
              setShowPresetsModal(true);
            }}
            onShowDocumentInfo={() => {
              touchImmersiveChrome();
              setInfoTargetDoc(activeDoc);
            }}
            onExportAnnotatedPdf={() => void handleExportAnnotatedPdf()}
            onExportAnnotatedPng={
              activeDoc.mimeType !== 'application/pdf'
                ? () => void handleExportAnnotatedPng()
                : undefined
            }
            workspaceVisibility={workspaceVisibility}
            onSetWorkspaceVisibility={workspaceSessions.setWorkspaceVisibility}
            onOpenSettings={() => {
              touchImmersiveChrome();
              setShowSettingsModal(true);
            }}
            interactionMode={interactionMode}
            onSetInteractionMode={(mode) => {
              touchImmersiveChrome();
              workspaceSessions.setInteractionMode(mode);
            }}
            onCycleReadingMode={() => {
              touchImmersiveChrome();
              workspaceSessions.cycleReadingModeStage();
            }}
            onToggleHideDrawnAnnotations={() => {
              touchImmersiveChrome();
              workspaceSessions.toggleHideDrawnAnnotationsMode();
            }}
            tabBarHidden={tabBarHidden}
            onToggleTabBarHidden={() => {
              touchImmersiveChrome();
              workspaceSessions.toggleTabBarHidden();
            }}
            onOpenTabSwitcher={() => {
              touchImmersiveChrome();
              setShowTabSwitcherSheet(true);
            }}
            onOpenAudioRecorder={() => {
              touchImmersiveChrome();
              setShowAudioSheet(true);
            }}
            isRecordingAudio={audio.isRecording}
            recordingElapsedSec={audio.elapsedSec}
            audioClipsCount={audio.activeClips.length}
            isBrowserFullscreen={isBrowserFullscreen}
            canToggleBrowserFullscreen={canToggleBrowserFullscreen}
            onToggleBrowserFullscreen={() => void toggleBrowserFullscreen()}
            canUndo={pageHistory.undo.length > 0}
            canRedo={pageHistory.redo.length > 0}
            onUndo={handleUndo}
            onRedo={handleRedo}
            onToggleChromeCollapsed={() => {
              setIsChromeCollapsed(true);
              setShowCollapsedPenCapsule(false);
              setShowFloatingPageHud(false);
            }}
            onToggleMoreDrawer={() => {
              touchImmersiveChrome();
              setShowMoreDrawer((v) => !v);
            }}
          />
        </div>
      )}

      {/* Slot 2: DocumentTabsSlot */}
      {effectiveChromeVisible &&
        workspaceMetrics.showPersistentTabStrip &&
        workspaceSessions.openSessions.length > 0 && (
          <div
            data-testid="pdf-document-tabs-slot"
            className="shrink-0 es-pdf-slot-tabs border-b"
            style={{ backgroundColor: colors.bg, borderColor: colors.border }}
          >
            <PdfStudioDocumentTabStrip
              sessions={workspaceSessions.openSessions}
              documentsById={documentsById}
              groupsById={groupsById}
              activeSessionId={workspaceSessions.activeSession?.sessionId ?? null}
              closedSessionsCount={workspaceSessions.closedSessions.length}
              metrics={workspaceMetrics}
              actions={tabContextActions}
              onAddFromLibrary={closeActiveDocument}
              onOpenTabManager={() => {
                touchImmersiveChrome();
                setShowTabManagerModal(true);
              }}
              onImportFromDevice={() => importDeviceFileInputRef.current?.click()}
              onOpenRecentHistory={() => {
                touchImmersiveChrome();
                void refreshReadingHistory();
                setRequestedDrawerTab('HISTORY');
                setShowNavDrawer(true);
              }}
              onDuplicateCurrentView={() => {
                touchImmersiveChrome();
                const sid = workspaceSessions.activeSession?.sessionId;
                if (sid) void duplicateTabSession(sid);
                else void openDocument(activeDoc, currentPage, { duplicateView: true });
              }}
              onHideTabBar={() => {
                touchImmersiveChrome();
                workspaceSessions.setTabBarHidden(true);
              }}
              onOpenTabSwitcher={() => {
                touchImmersiveChrome();
                setShowTabSwitcherSheet(true);
              }}
            />
          </div>
        )}

      {/* Expandable Reader Panels Tray (View, Search, Bookmarks Strip, Layers, Cover, Split Bar) */}
      {hasExpandableReaderChrome && (
        <div
          className="shrink-0 es-pdf-slot-panels max-h-[42dvh] overflow-y-auto border-b px-2.5 sm:px-3.5 py-2 space-y-2"
          style={{ backgroundColor: colors.bg, borderColor: colors.border }}
        >
      {/* [DEPRECATED 2026-12-14] Reason: Replaced inline View controls card with full-height dark iOS PdfStudioViewSettingPanel overlay matching Flexcil reference. Restore if: inline controls card is requested. */}
      {/* {!isPresentationMode && showViewPanel && ( ... )} */}

      {/* Collapsible Multi-Scope Incremental Search & OCR Index Panel */}
      {!isPresentationMode && showSearchPanel && (
        <LazySuspenseBoundary
          compact
          label="search panel"
          fallback={
            <div
              className="px-3 py-2 border text-xs font-semibold"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.muted,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Loading search panel…
            </div>
          }
        >
          <LazyPdfStudioSearchPanel
            query={searchQuery}
            filters={searchFilters}
            results={searchResults}
            activeResultIndex={activeSearchMatchIndex}
            searching={searching}
            isStale={searchResultsStale}
            progress={searchProgress}
            indexSummary={activeDocIndexSummary}
            activeDocumentId={activeDoc.id}
            currentPage={currentPage}
            totalPages={activeDoc.pageCount}
            onQueryChange={(q) => setSearchQuery(q)}
            onUpdateFilters={(next) => {
              setSearchFilters(next);
              if (searchQuery.trim()) setSearchResultsStale(true);
            }}
            onRunSearch={() => void handleRunSearch()}
            onCancelSearch={handlePauseIndexing}
            onClearSearch={() => {
              cancelActiveSearch();
              setSearchQuery('');
              setSearchResults([]);
              setActiveSearchMatchIndex(-1);
              setSearchResultsStale(false);
              setSearchProgress(null);
            }}
            onSelectMatch={handleSelectSearchMatch}
            onStepMatch={handleStepSearchMatch}
            onStartOrResumeIndexing={() => void handleStartOrResumeIndexing(false)}
            onPauseIndexing={handlePauseIndexing}
            onInvalidateCurrentPage={() => void handleInvalidateCurrentPageIndex()}
            onClosePanel={() => setShowSearchPanel(false)}
          />
        </LazySuspenseBoundary>
      )}

      {/* Bookmarked Pages Quick Strip */}
      {!isPresentationMode && normalizedBookmarks.length > 0 && (
        <div className="es-scroll-row gap-1.5 px-1">
          <span className="text-[0.6875rem] font-bold flex items-center gap-1" style={{ color: colors.amber }}>
            <Bookmark className="w-3 h-3" />
            Bookmarks:
          </span>
          {normalizedBookmarks.map((bm) => {
            const defaultLbl = `Page ${bm.page + 1}`;
            const display = bm.label && bm.label !== defaultLbl ? `p.${bm.page + 1}: ${bm.label}` : `p.${bm.page + 1}`;
            return (
              <button
                key={bm.page}
                type="button"
                onClick={() => goToPage(bm.page, { recordJumpHistory: true })}
                className="min-h-[32px] px-2.5 py-0.5 text-xs font-bold border tabular-nums whitespace-nowrap max-w-[200px] truncate"
                style={{
                  backgroundColor: bm.page === currentPage ? colors.teal : colors.surfaceVariant,
                  color: bm.page === currentPage ? colors.onAccentText : colors.inkBold,
                  borderColor: bm.page === currentPage ? colors.teal : colors.border,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
                title={bm.label}
              >
                {display}
              </button>
            );
          })}
        </div>
      )}

      {/* [DEPRECATED 2026-12-08] Top-docked annotation toolkit card replaced by movable/dockable PdfStudioFloatingAnnotationToolbar and PdfStudioBottomQuickActionBar in Chunk 2D. */}
      {!isPresentationMode && (showLayerPanel || showCoverPanel) && (
        <div
          className="space-y-2.5"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          {/* Layer Visibility & Clear Controls Panel */}
          {showLayerPanel && (
            <div className="p-3 border space-y-2.5" style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, borderRadius: `${tokens.controlRadiusPx}px` }}>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="text-xs font-extrabold" style={{ color: colors.inkBold }}>
                  Non-Destructive Layer Toggles
                  {!viewerPrefs.showAllAnnotations && (
                    <span className="ml-2 text-[0.6875rem] font-semibold" style={{ color: colors.amber }}>
                      (Master Hide All active — individual layer states preserved)
                    </span>
                  )}
                </div>
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    data-testid="pdf-open-notes-inspector-btn"
                    onClick={() => {
                      setShowLayerPanel(false);
                      setRequestedDrawerTab('BOOKMARKS');
                      setShowNavDrawer(true);
                    }}
                    className="min-h-[32px] px-2.5 py-1 text-[11px] font-bold border"
                    style={{
                      backgroundColor: colors.surface,
                      borderColor: colors.border,
                      color: colors.tealDark,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    Bookmarks &amp; Notes
                  </button>
                  <button
                    type="button"
                    onClick={() => setShowLayerPanel(false)}
                    className="min-w-[32px] min-h-[32px] flex items-center justify-center"
                    aria-label="Close layers panel"
                  >
                    <X className="w-4 h-4" style={{ color: colors.muted }} />
                  </button>
                </div>
              </div>
              <div className="flex flex-wrap gap-1.5">
                {(
                  [
                    { key: 'highlights' as const, label: 'Highlights', count: currentPageRecord.annotations.highlights.length },
                    { key: 'ink' as const, label: 'Ink', count: currentPageRecord.annotations.inkStrokes.length },
                    { key: 'textNotes' as const, label: 'Text Notes', count: currentPageRecord.annotations.textNotes.length },
                    { key: 'shapes' as const, label: 'Shapes', count: currentPageRecord.annotations.shapes.length },
                    { key: 'masks' as const, label: 'Mask Tape', count: currentPageRecord.masks.length },
                  ]
                ).map((item) => {
                  const on = lv[item.key];
                  return (
                    <button
                      key={item.key}
                      type="button"
                      aria-pressed={on}
                      onClick={() => handleToggleLayerVisibility(item.key)}
                      className="min-h-[36px] px-3 py-1 text-xs font-bold border flex items-center gap-1.5"
                      style={{
                        backgroundColor: on ? colors.tealLight : colors.surface,
                        borderColor: on ? colors.teal : colors.border,
                        color: on ? colors.tealDark : colors.muted,
                        borderRadius: `${tokens.pillRadiusPx}px`,
                      }}
                    >
                      {on ? <Eye className="w-3.5 h-3.5" /> : <EyeOff className="w-3.5 h-3.5" />}
                      <span>
                        {item.label} ({item.count})
                      </span>
                    </button>
                  );
                })}
              </div>

              <div className="flex flex-wrap items-center gap-2 pt-2 border-t" style={{ borderColor: colors.borderLight }}>
                <select
                  aria-label="Select layer to clear on current page"
                  value={clearLayerTarget}
                  onChange={(e) => setClearLayerTarget(e.target.value as LayerKey)}
                  className="min-h-[36px] px-2.5 py-1 text-xs font-semibold border"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <option value="highlights">Highlights</option>
                  <option value="ink">Ink Strokes</option>
                  <option value="textNotes">Text Notes</option>
                  <option value="shapes">Shapes</option>
                  <option value="masks">Mask Tape</option>
                </select>
                <button
                  type="button"
                  onClick={() => handleClearLayer(clearLayerTarget)}
                  className="min-h-[36px] px-3 py-1 text-xs font-bold border flex items-center gap-1"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Trash2 className="w-3.5 h-3.5" style={{ color: colors.amber }} />
                  <span>Clear Selected Layer</span>
                </button>
                <button
                  type="button"
                  onClick={handleClearPage}
                  className="min-h-[36px] px-3 py-1 text-xs font-bold border flex items-center gap-1"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.red,
                    color: colors.red,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Trash2 className="w-3.5 h-3.5" />
                  <span>Clear Page</span>
                </button>
              </div>
            </div>
          )}

          {/* Independent Answer-Key Cover Sheet Controls */}
          {showCoverPanel && (
            <div className="p-3 border space-y-2.5" style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, borderRadius: `${tokens.controlRadiusPx}px` }}>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="text-xs font-extrabold" style={{ color: colors.inkBold }}>
                  Independent Answer-Key Cover Sheet
                </div>
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() =>
                      handleUpdateCoverSheet({
                        ...viewerPrefs.coverSheet,
                        enabled: !viewerPrefs.coverSheet.enabled,
                      })
                    }
                    className="min-h-[36px] px-3 py-1 text-xs font-extrabold"
                    style={{
                      backgroundColor: viewerPrefs.coverSheet.enabled
                        ? colors.teal
                        : colors.surface,
                      color: viewerPrefs.coverSheet.enabled
                        ? colors.onAccentText
                        : colors.inkBold,
                      border: `1px solid ${
                        viewerPrefs.coverSheet.enabled ? colors.teal : colors.border
                      }`,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    {viewerPrefs.coverSheet.enabled ? 'Disable Cover Sheet' : 'Enable Cover Sheet'}
                  </button>
                  <button
                    type="button"
                    onClick={() => setShowCoverPanel(false)}
                    className="min-w-[32px] min-h-[32px] flex items-center justify-center"
                    aria-label="Close cover sheet controls"
                  >
                    <X className="w-4 h-4" style={{ color: colors.muted }} />
                  </button>
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-3">
                <div className="flex items-center gap-1">
                  {(['HORIZONTAL', 'VERTICAL'] as const).map((orient) => (
                    <button
                      key={orient}
                      type="button"
                      onClick={() =>
                        handleUpdateCoverSheet({
                          ...viewerPrefs.coverSheet,
                          orientation: orient,
                        })
                      }
                      className="min-h-[34px] px-2.5 py-1 text-xs font-bold border"
                      style={{
                        backgroundColor:
                          viewerPrefs.coverSheet.orientation === orient
                            ? colors.tealLight
                            : colors.surface,
                        borderColor:
                          viewerPrefs.coverSheet.orientation === orient
                            ? colors.teal
                            : colors.border,
                        color: colors.inkBold,
                        borderRadius: `${tokens.pillRadiusPx}px`,
                      }}
                    >
                      {orient === 'HORIZONTAL' ? 'Horizontal Shade' : 'Vertical Column'}
                    </button>
                  ))}
                </div>
                <label className="flex items-center gap-2 text-xs font-semibold" style={{ color: colors.inkBold }}>
                  <span>Opacity:</span>
                  <input
                    type="range"
                    min={0.75}
                    max={1}
                    step={0.05}
                    value={viewerPrefs.coverSheet.opacity}
                    onChange={(e) =>
                      handleUpdateCoverSheet({
                        ...viewerPrefs.coverSheet,
                        opacity: Number(e.target.value),
                      })
                    }
                  />
                  <span className="tabular-nums">{Math.round(viewerPrefs.coverSheet.opacity * 100)}%</span>
                </label>
              </div>
            </div>
          )}
        </div>
      )}

      {/* Split-Screen Control Bar (Chunk 2E) */}
      {!isPresentationMode && workspacePolicyPrefs.splitDirection !== 'NONE' && (
        <PdfStudioSplitControlBar
          splitDirection={workspacePolicyPrefs.splitDirection}
          canSplitSideBySide={workspaceMetrics.canSplitSideBySide}
          openSessions={workspaceSessions.openSessions}
          activeSessionId={workspaceSessions.activeSession?.sessionId ?? null}
          secondarySession={workspaceSessions.secondarySplitSession}
          documentsById={documentsById}
          isNotesMode={workspaceSessions.secondarySplitSession === null}
          onToggleDirection={() => {
            const nextDir =
              workspacePolicyPrefs.splitDirection === 'VERTICAL' ? 'HORIZONTAL' : 'VERTICAL';
            requestStartSplitScreen(
              nextDir,
              workspaceSessions.secondarySplitSession?.sessionId ?? null
            );
          }}
          onSwapPanes={workspaceSessions.swapSplitPanes}
          onSelectSecondarySession={(sid) =>
            workspaceSessions.setSplitScreen(workspacePolicyPrefs.splitDirection, sid)
          }
          onDuplicatePrimaryIntoSplit={() => {
            const sid = workspaceSessions.activeSession?.sessionId;
            if (!sid) return;
            void workspaceSessions.duplicateSessionView(sid).then((dup) => {
              if (!dup) return;
              // Keep original active in Pane 1 and assign newly created Duplicate View to Pane 2
              workspaceSessions.setSplitScreen(workspacePolicyPrefs.splitDirection, sid);
              workspaceSessions.swapSplitPanes();
            });
          }}
          onSelectNotesMode={() =>
            workspaceSessions.setSplitScreen(workspacePolicyPrefs.splitDirection, null)
          }
          onExitSplit={() => workspaceSessions.setSplitScreen('NONE')}
        />
      )}
        </div>
      )}

      {/* Slot 3: StageOverlayContainer (Primary Stage + Overlays + Split Pane + Right Nav Drawer + FloatingPageHudSlot) */}
      <div
        data-testid="pdf-stage-overlay-container"
        className="relative flex-1 min-h-0 w-full flex items-stretch overflow-hidden es-pdf-slot-stage"
      >
        <div
          ref={splitContainerRef}
          className={`flex-1 min-w-0 flex gap-2 ${
            !isPresentationMode && workspacePolicyPrefs.splitDirection === 'VERTICAL'
              ? 'flex-row items-stretch'
              : !isPresentationMode && workspacePolicyPrefs.splitDirection === 'HORIZONTAL'
              ? 'flex-col items-stretch'
              : ''
          }`}
        >
        {/* Relative Wrapper for Primary Stage + Reading Ruler + Presentation HUD */}
        <div
          className="relative min-w-0 min-h-0"
          style={
            !isPresentationMode && workspacePolicyPrefs.splitDirection !== 'NONE'
              ? { flex: `${workspacePolicyPrefs.splitRatio} 1 0%` }
              : { flex: '1 1 0%' }
          }
        >
          {/* [DEPRECATED 2026-12-09] Reason: Stage 4A removes fixed min-h-[480px]/max-h-[76dvh] and 85dvh-90dvh clamps so the document stage expands naturally inside StageOverlayContainer. Restore if: embedded non-full-bleed height clamps are needed. */}
          <div
            ref={scrollContainerRef}
            onScroll={handleStageScroll}
            onPointerDown={() => {
              restoreTargetRef.current = null;
              suppressScrollTrackingUntilRef.current = 0;
            }}
            onTouchStart={() => {
              restoreTargetRef.current = null;
              suppressScrollTrackingUntilRef.current = 0;
            }}
            onWheel={(e) => {
              restoreTargetRef.current = null;
              suppressScrollTrackingUntilRef.current = 0;
              if (e.ctrlKey || e.metaKey) {
                e.preventDefault();
                const delta = e.deltaY < 0 ? 0.15 : -0.15;
                applyFocalZoom(effectiveZoomScale + delta, e.clientX, e.clientY);
              }
            }}
            className={`h-full w-full overflow-auto p-2.5 sm:p-5 flex justify-center items-start ${appearancePalette.stageBgClass}`}
          >
            {docDiagnostic ? (
              <PdfStudioPageDiagnosticCard
                diagnostic={docDiagnostic}
                pageTagSuffix="document"
                onRetryRender={() => handleRetryRenderOrReload()}
                onUnlockDocument={
                  docDiagnostic.isUnlockable
                    ? () =>
                        handleRequestUnlockDocument(
                          activeDoc.id,
                          currentPage,
                          docDiagnostic.message
                        )
                    : undefined
                }
                onBackToLibrary={closeActiveDocument}
              />
            ) : readingMode === 'SINGLE_PAGE' && pageDiagnostics[currentPage] ? (
              <PdfStudioPageDiagnosticCard
                diagnostic={pageDiagnostics[currentPage]}
                pageTagSuffix={String(currentPage)}
                onRetryRender={() => handleRetryRenderOrReload(currentPage)}
                onUnlockDocument={
                  pageDiagnostics[currentPage].isUnlockable
                    ? () =>
                        handleRequestUnlockDocument(
                          activeDoc.id,
                          currentPage,
                          pageDiagnostics[currentPage].message
                        )
                    : undefined
                }
              />
            ) : readingMode === 'SINGLE_PAGE' && renderError && !renderedPages[currentPage] ? (
              <PdfStudioPageDiagnosticCard
                diagnostic={buildWebRenderDiagnostic(new StudyDocRenderError('RENDER_FAILED', renderError), {
                  pageNumber: currentPage,
                })}
                pageTagSuffix={String(currentPage)}
                onRetryRender={() => handleRetryRenderOrReload(currentPage)}
                onBackToLibrary={closeActiveDocument}
              />
            ) : renderingPage && !renderedPages[currentPage] && readingMode === 'SINGLE_PAGE' ? (
              <div className="py-20 text-xs font-bold" style={{ color: colors.muted }}>
                Rendering page {currentPage + 1}...
              </div>
            ) : readingMode === 'CONTINUOUS' ? (
              <div
                className={
                  isVerticalContinuous
                    ? 'flex flex-col items-center gap-4'
                    : 'flex flex-row items-start w-max gap-4'
                }
              >
                {Array.from({ length: activeDoc.pageCount }, (_, pIdx) => (
                  <div
                    key={pIdx}
                    data-page-idx={pIdx}
                    ref={(el) => {
                      if (el) pageSlotRefs.current.set(pIdx, el);
                      else pageSlotRefs.current.delete(pIdx);
                    }}
                    className="flex flex-col items-center gap-1 shrink-0"
                  >
                    {renderSingleStagePage(pIdx, baseStageWidthPx)}
                    <span className="text-[10px] font-bold tabular-nums opacity-65" style={{ color: colors.inkMuted }}>
                      Page {pIdx + 1} / {activeDoc.pageCount}
                    </span>
                  </div>
                ))}
              </div>
            ) : readingMode === 'TWO_PAGE' ? (
              <div
                className={`flex items-start justify-center gap-4 ${
                  isWideSpreadViewport ? 'flex-row' : 'flex-col items-center'
                }`}
              >
                <div className="flex flex-col items-center gap-1">
                  {renderSingleStagePage(activeSpreadPair.leftPage, baseStageWidthPx)}
                  <span className="text-[10px] font-bold tabular-nums opacity-70" style={{ color: colors.inkMuted }}>
                    Page {activeSpreadPair.leftPage + 1}
                  </span>
                </div>
                {activeSpreadPair.rightPage !== null && (
                  <div className="flex flex-col items-center gap-1">
                    {renderSingleStagePage(activeSpreadPair.rightPage, baseStageWidthPx)}
                    <span className="text-[10px] font-bold tabular-nums opacity-70" style={{ color: colors.inkMuted }}>
                      Page {activeSpreadPair.rightPage + 1}
                    </span>
                  </div>
                )}
              </div>
            ) : (
              renderSingleStagePage(currentPage, baseStageWidthPx)
            )}
          </div>

          {/* Draggable Translucent Reading Ruler Bar */}
          {readingRuler.enabled && (
            <div
              onPointerDown={(e) => {
                e.currentTarget.setPointerCapture(e.pointerId);
                setDraggingRuler(true);
              }}
              onPointerMove={(e) => {
                if (!draggingRuler) return;
                const container = scrollContainerRef.current;
                if (!container) return;
                const rect = container.getBoundingClientRect();
                const normY = Math.max(
                  0.02,
                  Math.min(0.9, (e.clientY - rect.top) / Math.max(1, rect.height))
                );
                void updateViewerPrefs((cur) => ({
                  ...cur,
                  readingRuler: {
                    ...(cur.readingRuler || readingRuler),
                    yNorm: normY,
                  },
                }));
              }}
              onPointerUp={() => setDraggingRuler(false)}
              onPointerCancel={() => setDraggingRuler(false)}
              title="Drag vertically to guide line reading"
              className="absolute left-2 right-2 cursor-ns-resize border-y-2 shadow-sm flex items-center justify-end px-2"
              style={{
                top: `${readingRuler.yNorm * 100}%`,
                height: `${Math.max(4, readingRuler.heightNorm * 100)}%`,
                borderColor: colors.teal,
                backgroundColor: `rgba(245, 158, 11, ${readingRuler.opacity})`,
                touchAction: 'none',
              }}
            >
              <span
                className="rounded px-1.5 py-0.5 text-[9px] font-bold pointer-events-none"
                style={{ backgroundColor: colors.teal, color: colors.onAccentText }}
              >
                Reading Ruler ↕
              </span>
            </div>
          )}

          {/* Chunk 4C Free 2D XY Floating Annotation Capsule (Vertical <-> Horizontal, Full Memory) */}
          {interactionBehavior.showFloatingAnnotationCapsule &&
            (effectiveChromeVisible || (isChromeCollapsed && showCollapsedPenCapsule)) && (
            <PdfStudioFloatingAnnotationToolbar
              activeTool={activeTool}
              shapeVariant={shapeVariant}
              highlightVariant={highlightVariant}
              activeColorHex={activeColorHex}
              strokeWidthNorm={strokeWidthNorm}
              canUndo={pageHistory.undo.length > 0}
              canRedo={pageHistory.redo.length > 0}
              viewerPrefs={viewerPrefs}
              showLayerPanel={showLayerPanel}
              showCoverPanel={showCoverPanel}
              isCollapsed={workspacePolicyPrefs.quickActionConfig.floatingToolbarCollapsed}
              onToggleCollapsed={() => {
                touchImmersiveChrome();
                workspaceSessions.updateQuickActionConfig({
                  ...workspacePolicyPrefs.quickActionConfig,
                  floatingToolbarCollapsed: !workspacePolicyPrefs.quickActionConfig.floatingToolbarCollapsed,
                });
              }}
              onSelectTool={(t) => {
                touchImmersiveChrome();
                setActiveTool(t);
                workspaceSessions.updateQuickActionConfig({
                  ...workspacePolicyPrefs.quickActionConfig,
                  floatingCapsuleActiveTool: t,
                });
              }}
              onSelectShapeVariant={(sv) => {
                touchImmersiveChrome();
                setShapeVariant(sv);
              }}
              onSelectHighlightVariant={(hv) => {
                touchImmersiveChrome();
                setHighlightVariant(hv);
              }}
              onSelectColorHex={(hex) => {
                touchImmersiveChrome();
                setActiveColorHex(hex);
                workspaceSessions.updateQuickActionConfig({
                  ...workspacePolicyPrefs.quickActionConfig,
                  floatingCapsuleColorHex: hex,
                });
              }}
              onSelectStrokeWidth={(w) => {
                touchImmersiveChrome();
                setStrokeWidthNorm(w);
                workspaceSessions.updateQuickActionConfig({
                  ...workspacePolicyPrefs.quickActionConfig,
                  floatingCapsuleStrokeWidthNorm: w,
                });
              }}
              quickActionConfig={workspacePolicyPrefs.quickActionConfig}
              isLandscape={workspaceMetrics.isLandscape}
              onUpdateQuickActionConfig={(nextCfg) => {
                touchImmersiveChrome();
                workspaceSessions.updateQuickActionConfig(nextCfg);
              }}
              onActivePenPresetChanged={(preset) => setActivePenPreset(preset)}
              hasLassoSelection={hasLassoSelection}
              onUndo={() => {
                touchImmersiveChrome();
                handleUndo();
              }}
              onRedo={() => {
                touchImmersiveChrome();
                handleRedo();
              }}
              onToggleShowAll={() => {
                touchImmersiveChrome();
                handleToggleShowAllAnnotations();
              }}
              onToggleLayerPanel={() => {
                touchImmersiveChrome();
                setShowLayerPanel((v) => !v);
              }}
              onToggleCoverPanel={() => {
                touchImmersiveChrome();
                setShowCoverPanel((v) => !v);
              }}
              onClearPageRequested={() => {
                touchImmersiveChrome();
                handleClearPage();
              }}
              onRequestInsertImage={() => {
                touchImmersiveChrome();
                canvasImageFileInputRef.current?.click();
              }}
            />
          )}

          {/* Non-destructive Reading Mode visual pill indicator (when chrome visible) */}
          {!isPresentationMode &&
            !isChromeCollapsed &&
            interactionMode === 'READING_HIDE_ANNOTATIONS' && (
              <div
                data-testid="pdf-annotations-hidden-pill"
                className="absolute top-3 left-3 z-30 flex items-center gap-2 rounded-full border px-3 py-1.5 text-[11px] font-bold shadow-lg"
                style={{
                  backgroundColor: 'rgba(27, 31, 38, 0.92)',
                  borderColor: colors.teal,
                  color: colors.inkBold,
                }}
              >
                <EyeOff className="w-3.5 h-3.5" style={{ color: colors.teal }} />
                <span>Annotations Hidden</span>
                <button
                  type="button"
                  onClick={() => workspaceSessions.setInteractionMode('READING_ANNOTATION')}
                  className="underline font-extrabold"
                  style={{ color: colors.tealDark }}
                >
                  Show Notes
                </button>
              </div>
            )}

          {!isPresentationMode &&
            !isChromeCollapsed &&
            interactionMode === 'READING_ONLY_LOCKED' && (
              <div
                data-testid="pdf-read-only-lock-pill"
                className="absolute top-3 left-3 z-30 flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-[11px] font-bold shadow-lg"
                style={{
                  backgroundColor: 'rgba(27, 31, 38, 0.92)',
                  borderColor: colors.border,
                  color: colors.inkMuted,
                }}
              >
                <span>Read-Only Lock</span>
              </div>
            )}

          {/* Flexcil Collapsed Corner HUD (`v` collapse mode) */}
          {!isPresentationMode && isChromeCollapsed && (
            <PdfStudioCollapsedCornerHud
              interactionMode={interactionMode}
              isRecordingAudio={audio.isRecording}
              recordingElapsedSeconds={audio.elapsedSec}
              audioClipsCount={audio.activeClips.length}
              isTabBarHidden={tabBarHidden}
              openTabsCount={workspaceSessions.openSessions.length}
              isPenLauncherActive={showCollapsedPenCapsule}
              isBrowserFullscreen={isBrowserFullscreen}
              canToggleBrowserFullscreen={canToggleBrowserFullscreen}
              onBack={closeActiveDocument}
              onLaunchPenCapsule={() => {
                if (interactionMode !== 'READING_ANNOTATION') {
                  workspaceSessions.setInteractionMode('READING_ANNOTATION');
                  setShowCollapsedPenCapsule(true);
                } else {
                  setShowCollapsedPenCapsule((v) => !v);
                }
              }}
              onSelectInteractionMode={(mode) => workspaceSessions.setInteractionMode(mode)}
              onCycleReadingMode={() => workspaceSessions.cycleReadingModeStage()}
              onToggleHideDrawnAnnotations={() =>
                workspaceSessions.toggleHideDrawnAnnotationsMode()
              }
              onOpenTabSwitcher={() => setShowTabSwitcherSheet(true)}
              onOpenAudioSheet={() => setShowAudioSheet(true)}
              onToggleBrowserFullscreen={() => void toggleBrowserFullscreen()}
              onExpandChrome={() => {
                setIsChromeCollapsed(false);
                setShowCollapsedPenCapsule(false);
              }}
            />
          )}

          {/* Conflict-free Immersive Reveal / Exit Distraction-Free Floating Pill */}
          {!isPresentationMode && !isChromeCollapsed && !effectiveChromeVisible && (
            <button
              type="button"
              data-testid={
                workspaceVisibility === 'IMMERSIVE'
                  ? 'pdf-immersive-reveal-btn'
                  : 'pdf-exit-distraction-free-btn'
              }
              onClick={() => {
                if (workspaceVisibility === 'IMMERSIVE') {
                  setIsImmersiveChromeRevealed(true);
                  setImmersiveInteractionNonce((n) => n + 1);
                } else {
                  workspaceSessions.setWorkspaceVisibility('STANDARD');
                }
              }}
              className="absolute top-[calc(env(safe-area-inset-top,0px)+0.75rem)] right-3 z-30 min-h-[42px] px-3 py-1.5 flex items-center gap-1.5 border text-xs font-extrabold shadow-xl"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.teal,
                color: colors.inkBold,
                borderRadius: `${tokens.pillRadiusPx}px`,
              }}
            >
              <span>{workspaceVisibility === 'IMMERSIVE' ? 'Controls' : 'Exit Focus'}</span>
            </button>
          )}
        </div>

        {/* Secondary Split Pane & Draggable Divider (Chunk 2E) */}
        {!isPresentationMode && workspacePolicyPrefs.splitDirection !== 'NONE' && (
          <>
            <PdfStudioSplitDividerHandle
              direction={workspacePolicyPrefs.splitDirection}
              currentRatio={workspacePolicyPrefs.splitRatio}
              containerRef={splitContainerRef}
              onRatioChange={(nextRatio) =>
                workspaceSessions.setSplitScreen(
                  workspacePolicyPrefs.splitDirection,
                  workspaceSessions.secondarySplitSession?.sessionId ?? null,
                  nextRatio
                )
              }
            />
            <div
              className="min-w-0 min-h-0"
              style={{ flex: `${1 - workspacePolicyPrefs.splitRatio} 1 0%` }}
            >
              {(() => {
                const secSess = workspaceSessions.secondarySplitSession;
                const secDoc = secSess ? documentsById.get(secSess.documentId) : undefined;
                if (secSess && secDoc) {
                  return (
                    <LazySuspenseBoundary
                      label="split pane"
                      fallback={
                        <div
                          className="h-full min-h-[260px] flex items-center justify-center border text-xs font-semibold"
                          style={{
                            backgroundColor: colors.surface,
                            borderColor: colors.border,
                            color: colors.muted,
                            borderRadius: `${tokens.cardRadiusPx}px`,
                          }}
                        >
                          Loading split pane…
                        </div>
                      }
                    >
                      <LazyPdfStudioSecondarySplitPane
                        session={secSess}
                        document={secDoc}
                        renderCache={renderCacheRef.current}
                        activeTool={activeTool}
                        shapeVariant={shapeVariant}
                        highlightVariant={highlightVariant}
                        activeColorHex={activeColorHex}
                        strokeWidthNorm={strokeWidthNorm}
                        activePenPreset={activePenPreset}
                        annotationSyncVersion={secondaryAnnotationSyncVersion}
                        interactionBehavior={interactionBehavior}
                        onUpdateSession={(sid, updater, persist) =>
                          void workspaceSessions.updateSessionById(sid, updater, persist)
                        }
                        onDocumentAnnotationsChanged={(changedDocId) => {
                          if (changedDocId === activeDoc.id) {
                            void StudyDocsIdbStore.getAnnotationsForDocument(changedDocId).then(
                              (list) => {
                                const map = new Map<number, DocumentAnnotationRecord>();
                                list.forEach((a) => map.set(a.pageNumber, a));
                                setAnnotationsByPage(map);
                              }
                            );
                          }
                        }}
                        onOpenExternalUri={(uri) => setPendingExternalUri(uri)}
                        sessionPassword={sessionPasswordsRef.current.get(secDoc.id)}
                        onRequestUnlockDocument={handleRequestUnlockDocument}
                        eraserConfig={workspacePolicyPrefs.quickActionConfig.eraserConfig}
                        useStylusPressure={workspacePolicyPrefs.quickActionConfig.useStylusPressure ?? true}
                        finerPenThickness={workspacePolicyPrefs.quickActionConfig.finerPenThickness ?? false}
                        straightAngleCorrection={workspacePolicyPrefs.quickActionConfig.straightAngleCorrection ?? true}
                        maskingPenAnswerPopup={workspacePolicyPrefs.quickActionConfig.maskingPenAnswerPopup ?? true}
                        referenceLinkEnabled={workspacePolicyPrefs.quickActionConfig.referenceLinkEnabled ?? true}
                        annotationMarkerEnabled={workspacePolicyPrefs.quickActionConfig.annotationMarkerEnabled ?? true}
                        oneFingerSwipeGesture={workspacePolicyPrefs.quickActionConfig.oneFingerSwipeGesture ?? true}
                        oneFingerSwipePen={workspacePolicyPrefs.quickActionConfig.oneFingerSwipePen ?? false}
                        eraserGestureInPenMode={workspacePolicyPrefs.quickActionConfig.eraserGestureInPenMode ?? false}
                        touchAndHoldInPenMode={workspacePolicyPrefs.quickActionConfig.touchAndHoldInPenMode ?? true}
                        firstPageAlone={firstPageAlone}
                        onNotify={onNotify}
                        shapeConfig={
                          workspacePolicyPrefs.quickActionConfig.shapeConfig
                            ? {
                                ...workspacePolicyPrefs.quickActionConfig.shapeConfig,
                                shapeKind: shapeVariant,
                              }
                            : undefined
                        }
                        glowPenConfig={workspacePolicyPrefs.quickActionConfig.glowPenConfig}
                        reducedMotion={
                          tokens.animationIntensity === 'REDUCED' ||
                          (typeof window !== 'undefined' &&
                            typeof window.matchMedia === 'function' &&
                            window.matchMedia('(prefers-reduced-motion: reduce)').matches)
                        }
                        activeStickerRef={workspacePolicyPrefs.quickActionConfig.activeStickerRef}
                        onAutoDeselectEraser={() => {
                          const fallbackTool = lastDrawingToolRef.current || 'INK';
                          setActiveTool(fallbackTool);
                          workspaceSessions.updateQuickActionConfig({
                            ...workspacePolicyPrefs.quickActionConfig,
                            floatingCapsuleActiveTool: fallbackTool,
                          });
                        }}
                      />
                    </LazySuspenseBoundary>
                  );
                }
                return (
                  <LazySuspenseBoundary
                    label="quick notes pane"
                    fallback={
                      <div
                        className="h-full min-h-[260px] flex items-center justify-center border text-xs font-semibold"
                        style={{
                          backgroundColor: colors.surface,
                          borderColor: colors.border,
                          color: colors.muted,
                          borderRadius: `${tokens.cardRadiusPx}px`,
                        }}
                      >
                        Loading notes pane…
                      </div>
                    }
                  >
                    <LazyPdfStudioQuickNotesSplitPane
                      notesText={splitScratchNotes}
                      primaryTitle={activeDoc.title}
                      primaryCurrentPage={currentPage}
                      hasOtherPdfTabs={workspaceSessions.openSessions.length > 1}
                      onNotesChange={updateSplitScratchNotes}
                      onSwitchBackToPdf={() => {
                        const other = workspaceSessions.openSessions.find(
                          (s) => s.sessionId !== workspaceSessions.activeSession?.sessionId
                        );
                        if (other) {
                          workspaceSessions.setSplitScreen(
                            workspacePolicyPrefs.splitDirection,
                            other.sessionId
                          );
                        }
                      }}
                    />
                  </LazySuspenseBoundary>
                );
              })()}
            </div>
          </>
        )}
        </div>

        {/* Slot 4: FloatingPageHudSlot */}
        <div
          data-testid="pdf-floating-page-hud-slot"
          className={`pointer-events-none absolute inset-x-0 bottom-3 z-40 flex px-3 es-pdf-slot-hud ${
            !isPresentationMode && !showFloatingPageHud ? 'justify-end' : 'justify-center'
          }`}
        >
          {isPresentationMode ? (
            <div
              className="pointer-events-auto flex items-center gap-2 rounded-full border px-4 py-2 text-xs shadow-2xl"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.inkBold,
              }}
            >
              <button
                type="button"
                disabled={currentPage <= 0}
                onClick={handleStepPrevPage}
                className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-full disabled:opacity-35"
                style={{ color: currentPage <= 0 ? '#6E7785' : colors.inkBold }}
                aria-label="Previous slide"
              >
                <ChevronLeft className="h-4 w-4" />
              </button>
              <span className="font-extrabold tabular-nums px-1" style={{ color: colors.inkBold }}>
                {currentPage + 1} / {activeDoc.pageCount}
              </span>
              <button
                type="button"
                disabled={currentPage >= activeDoc.pageCount - 1}
                onClick={handleStepNextPage}
                className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-full disabled:opacity-35"
                style={{ color: currentPage >= activeDoc.pageCount - 1 ? '#6E7785' : colors.inkBold }}
                aria-label="Next slide"
              >
                <ChevronRight className="h-4 w-4" />
              </button>
              <div className="h-4 w-px mx-1" style={{ backgroundColor: colors.border }} />
              <button
                type="button"
                onClick={() => setIsPresentationMode(false)}
                className="min-h-[36px] flex items-center gap-1 rounded-full px-3 font-bold"
                style={{ backgroundColor: colors.teal, color: colors.onAccentText }}
              >
                <Minimize2 className="h-3.5 w-3.5" />
                <span>Exit</span>
              </button>
            </div>
          ) : (
            <PdfStudioFloatingPageHud
              currentPage={currentPage}
              pageCount={activeDoc.pageCount}
              chapterTitle={resolveActiveOutlineChapterTitle(
                embeddedOutline,
                viewerPrefs.customOutline || [],
                currentPage
              )}
              expanded={showFloatingPageHud}
              pillVisible={true}
              alignCornerEnd={!showFloatingPageHud}
              onExpandedChange={(next) => {
                setShowFloatingPageHud(next);
                if (next) {
                  revealFloatingPageHudPill();
                  touchImmersiveChrome();
                } else {
                  revealFloatingPageHudPill();
                }
              }}
              onJumpToPage={(page, record) => {
                touchImmersiveChrome();
                goToPage(page, { recordJumpHistory: record });
              }}
            />
          )}
        </div>

        {!isPresentationMode && (showNavDrawer || hasOpenedNavDrawer) && (
          <LazySuspenseBoundary label="navigation drawer" fallback={null}>
            <LazyPdfStudioNavDrawer
              isOpen={showNavDrawer}
              onClose={() => setShowNavDrawer(false)}
              sessionKey={workspaceSessions.activeSession?.sessionId ?? activeDoc.id}
              returnFocusRef={navDrawerTriggerRef}
              document={activeDoc}
              docBytes={docBytes}
              pdfHandle={pdfHandleRef.current}
              thumbCache={thumbCacheRef.current}
              currentPage={currentPage}
              bookmarks={normalizedBookmarks}
              hierarchicalBookmarks={activeHierarchicalBookmarks}
              embeddedOutline={embeddedOutline}
              customOutline={viewerPrefs.customOutline || []}
              annotationsByPage={annotationsByPage}
              linksByPage={linksByPage}
              readingHistory={readingHistory}
              onJumpToPage={(pageIdx) => goToPage(pageIdx, { recordJumpHistory: true })}
              onOpenDocumentHistoryItem={(entry) => {
                if (entry.documentId === activeDoc.id) {
                  goToPage(entry.pageNumber, { recordJumpHistory: true });
                  return;
                }
                const target = documents.find((d) => d.id === entry.documentId);
                if (target) {
                  void openDocument(target, entry.pageNumber);
                }
              }}
              onClearReadingHistory={() => {
                void StudyDocsIdbStore.clearReadingHistory().then(() => setReadingHistory([]));
              }}
              onAddCustomOutline={(title, pageNumber, level = 0, parentId = null) => {
                const newNode: DocumentOutlineNode = {
                  id: `custom_toc_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
                  title,
                  pageNumber,
                  level,
                  isCustom: true,
                  children: [],
                };
                void updateViewerPrefs((cur) => ({
                  ...cur,
                  customOutline: insertCustomOutlineChild(
                    cur.customOutline || [],
                    parentId,
                    newNode
                  ),
                }));
              }}
              onRenameCustomOutline={(nodeId, nextTitle) => {
                const clean = nextTitle.trim();
                if (!clean) return;
                void updateViewerPrefs((cur) => ({
                  ...cur,
                  customOutline: renameCustomOutlineRecursive(
                    cur.customOutline || [],
                    nodeId,
                    clean
                  ),
                }));
              }}
              onDeleteCustomOutline={(nodeId) => {
                void updateViewerPrefs((cur) => ({
                  ...cur,
                  customOutline: deleteCustomOutlineRecursive(cur.customOutline || [], nodeId),
                }));
              }}
              onCreateHierarchicalBookmark={(isFolder, parentId) => {
                setEditingBookmarkItem(null);
                setBookmarkEditorIsFolder(isFolder);
                setBookmarkEditorParentId(parentId);
                setShowHierarchicalBookmarkEditor(true);
              }}
              onEditHierarchicalBookmark={(item) => {
                setEditingBookmarkItem(item);
                setBookmarkEditorIsFolder(item.isFolder);
                setBookmarkEditorParentId(item.parentId);
                setShowHierarchicalBookmarkEditor(true);
              }}
              onDeleteHierarchicalBookmark={(bmId, deleteChildren) => {
                void handleDeleteHierarchicalBookmark(bmId, deleteChildren);
              }}
              onExportBookmarksJson={handleExportBookmarksJson}
              onExportBookmarksMarkdown={handleExportBookmarksMarkdown}
              onOpenBookmarkImport={() => setShowBookmarkImportModal(true)}
              onOpenAnnotationsFilter={() => setShowLayerPanel(true)}
              onOpenSearchPanel={() => setShowSearchPanel(true)}
              onClearAllAnnotations={() => void handleClearAllDocumentAnnotations()}
              onOpenExternalUri={(uri) => setPendingExternalUri(uri)}
              searchQuery={searchQuery}
              onSearchQueryChange={(q) => setSearchQuery(q)}
              searchResults={searchResults}
              searching={searching}
              onRunSearch={(q) => void handleRunSearch(q)}
              onSelectSearchMatch={handleSelectSearchMatch}
              requestedTab={requestedDrawerTab}
              onClearRequestedTab={() => setRequestedDrawerTab(null)}
            />
          </LazySuspenseBoundary>
        )}
      </div>

      {/* Slot 5: BottomDockSlot (Slim 44px 4-Icon Utility Dock) */}
      {showBottomDock && (
        <div
          data-testid="pdf-bottom-dock-slot"
          className="shrink-0 es-pdf-slot-bottom border-t px-1"
          style={{ backgroundColor: colors.surface, borderColor: colors.border }}
        >
      {/* [DEPRECATED 2026-12-09] Reason: Permanently mounted bottom scrubber replaced by compact PdfStudioFloatingPageHud (`14 / 128`) in Stage 4B. Restore if: always-visible scrubber bar is requested.
      {effectiveChromeVisible && activeDoc.pageCount > 1 && (
        <div
          className="flex items-center justify-between gap-1.5 px-2.5 py-1.5 border text-xs"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.border,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <button
            type="button"
            disabled={currentPage <= 0}
            onClick={() => {
              touchImmersiveChrome();
              goToPage(0, { recordJumpHistory: true });
            }}
            className="min-w-[34px] min-h-[36px] hidden sm:flex items-center justify-center border disabled:opacity-35"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
            aria-label="First page"
          >
            <ChevronsLeft className="w-3.5 h-3.5" />
          </button>
          <button
            type="button"
            disabled={currentPage <= 0}
            onClick={() => {
              touchImmersiveChrome();
              handleStepPrevPage();
            }}
            className="min-w-[38px] min-h-[36px] flex items-center justify-center border disabled:opacity-35"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
            aria-label="Previous page"
          >
            <ChevronLeft className="w-4 h-4" />
          </button>
          <input
            type="range"
            min={0}
            max={activeDoc.pageCount - 1}
            value={currentPage}
            onChange={(e) => {
              touchImmersiveChrome();
              goToPage(Number(e.target.value), { recordJumpHistory: false });
            }}
            className="flex-1 min-w-[100px]"
            aria-label="Jump to page"
          />
          <button
            type="button"
            disabled={currentPage >= activeDoc.pageCount - 1}
            onClick={() => {
              touchImmersiveChrome();
              handleStepNextPage();
            }}
            className="min-w-[38px] min-h-[36px] flex items-center justify-center border disabled:opacity-35"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
            aria-label="Next page"
          >
            <ChevronRight className="w-4 h-4" />
          </button>
          <button
            type="button"
            disabled={currentPage >= activeDoc.pageCount - 1}
            onClick={() => {
              touchImmersiveChrome();
              goToPage(activeDoc.pageCount - 1, { recordJumpHistory: true });
            }}
            className="min-w-[34px] min-h-[36px] hidden sm:flex items-center justify-center border disabled:opacity-35"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
            aria-label="Last page"
          >
            <ChevronsRight className="w-3.5 h-3.5" />
          </button>
          <button
            type="button"
            onClick={() => {
              touchImmersiveChrome();
              setJumpInputDraft(String(currentPage + 1));
              setJumpError(null);
              setShowJumpModal(true);
            }}
            className="font-extrabold tabular-nums hover:underline px-1 shrink-0"
            style={{ color: colors.inkBold }}
          >
            {currentPage + 1}/{activeDoc.pageCount}
          </button>
        </div>
      )}
      */}

      {/* Customizable Bottom Quick-Action Bar (zero space reserved when hidden or non-standard) */}
      {effectiveChromeVisible &&
        workspacePolicyPrefs.quickActionConfig.visible &&
        workspacePolicyPrefs.quickActionConfig.actions.length > 0 && (
          <PdfStudioBottomQuickActionBar
            config={workspacePolicyPrefs.quickActionConfig}
            metrics={workspaceMetrics}
            isAnnotationActive={
              !workspacePolicyPrefs.quickActionConfig.floatingToolbarCollapsed &&
              activeTool !== 'PAN_ZOOM'
            }
            isInspectorActive={showLayerPanel}
            isMoreActive={showMoreDrawer}
            isSplitActive={workspacePolicyPrefs.splitDirection !== 'NONE'}
            isCoverActive={viewerPrefs.coverSheet.enabled || showCoverPanel}
            openTabsCount={workspaceSessions.openSessions.length}
            onAction={handleQuickAction}
            onPrefetchAction={(action) => {
              if (action === 'SEARCH') void prefetchSearchChunk();
              else if (action === 'LIBRARY') void prefetchLibraryChunk();
              else if (action === 'ANNOTATE') prefetchStudioReaderChunks();
            }}
          />
        )}
        </div>
      )}

      {/* Direct Page Jump Modal */}
      {showJumpModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
          onClick={() => setShowJumpModal(false)}
        >
          <div
            role="dialog"
            aria-modal="true"
            className="w-full max-w-xs p-4 border space-y-3 shadow-2xl"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
                Go to Page (1 – {activeDoc.pageCount})
              </h3>
              <button
                type="button"
                onClick={() => setShowJumpModal(false)}
                className="min-w-[36px] min-h-[36px] flex items-center justify-center"
                aria-label="Close jump dialog"
              >
                <X className="w-4 h-4" style={{ color: colors.muted }} />
              </button>
            </div>
            <input
              type="text"
              inputMode="numeric"
              autoFocus
              value={jumpInputDraft}
              onChange={(e) => {
                setJumpInputDraft(e.target.value);
                setJumpError(null);
              }}
              onKeyDown={(e) => {
                if (e.key === 'Enter') {
                  e.preventDefault();
                  handleSubmitDirectJump();
                }
              }}
              className="w-full min-h-[42px] px-3 py-1.5 text-sm font-bold border"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: jumpError ? colors.red : colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            />
            {jumpError && (
              <div className="text-xs font-semibold" style={{ color: colors.red }}>
                {jumpError}
              </div>
            )}
            <div className="flex justify-between gap-2">
              <div className="flex gap-1">
                <button
                  type="button"
                  onClick={() => {
                    setShowJumpModal(false);
                    goToPage(0, { recordJumpHistory: true });
                  }}
                  className="min-h-[36px] px-2.5 text-xs font-bold border"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  First
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setShowJumpModal(false);
                    goToPage(activeDoc.pageCount - 1, { recordJumpHistory: true });
                  }}
                  className="min-h-[36px] px-2.5 text-xs font-bold border"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  Last
                </button>
              </div>
              <button
                type="button"
                onClick={handleSubmitDirectJump}
                className="min-h-[36px] px-4 text-xs font-extrabold"
                style={{
                  backgroundColor: colors.teal,
                  color: colors.onAccentText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Go
              </button>
            </div>
          </div>
        </div>
      )}

      {/* External Hyperlink Confirmation Modal */}
      {pendingExternalUri && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
          onClick={() => setPendingExternalUri(null)}
        >
          <div
            role="dialog"
            aria-modal="true"
            className="w-full max-w-md p-4 border space-y-3 shadow-2xl"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center gap-2">
              <ExternalLink className="w-4 h-4" style={{ color: colors.teal }} />
              <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
                Open External Link?
              </h3>
            </div>
            <p className="text-xs break-all" style={{ color: colors.ink }}>
              {pendingExternalUri}
            </p>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setPendingExternalUri(null)}
                className="min-h-[40px] px-3 py-1.5 text-xs font-bold border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  const url = pendingExternalUri;
                  setPendingExternalUri(null);
                  window.open(url, '_blank', 'noopener,noreferrer');
                }}
                className="min-h-[40px] px-4 py-1.5 text-xs font-extrabold"
                style={{
                  backgroundColor: colors.teal,
                  color: colors.onAccentText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Open in New Tab
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Studio Settings Modal accessible inside Reader */}
      {showSettingsModal && (
        <LazySuspenseBoundary label="studio settings" fallback={null}>
          <LazyPdfStudioSettingsModal
            isOpen={showSettingsModal}
            quotaState={quotaState}
            defaultAppearance={defaultAppearance}
            defaultReadingMode={defaultReadingMode}
            tabLayoutMode={workspacePolicyPrefs.tabLayoutMode}
            restorePreviousWorkspace={workspacePolicyPrefs.restorePreviousWorkspace}
            workspaceVisibility={workspaceVisibility}
            quickActionConfig={workspacePolicyPrefs.quickActionConfig}
            onSaveQuota={(next) => {
              savePdfImportQuotaState(next);
              setQuotaState(next);
              onNotify?.('Updated PDF Studio import policy');
            }}
            onChangeDefaultAppearance={(ap) => {
              setDefaultReadingAppearance(ap);
              setDefaultAppearance(ap);
              void updateViewerPrefs((cur) => ({ ...cur, readingAppearance: ap }));
            }}
            onChangeDefaultReadingMode={(m) => {
              setDefaultReadingMode(m);
              setDefaultReadingMode(m);
              void updateViewerPrefs((cur) => ({ ...cur, readingMode: m }));
            }}
            onChangeTabLayoutMode={workspaceSessions.setTabLayoutMode}
            onChangeRestorePreviousWorkspace={workspaceSessions.setRestorePreviousWorkspace}
            onChangeWorkspaceVisibility={workspaceSessions.setWorkspaceVisibility}
            onUpdateQuickActionConfig={workspaceSessions.updateQuickActionConfig}
            onResetToolbars={workspaceSessions.resetToolbarCustomisation}
            onClose={() => setShowSettingsModal(false)}
          />
        </LazySuspenseBoundary>
      )}

      {/* [DEPRECATED 2026-12-08] Reason: Replaced flat Named Bookmark Manager modal with Stage 3 PdfStudioBookmarkEditorModal & PdfStudioBookmarkImportModal supporting folders, categories, colour tags, importance levels, passage anchors, and JSON/Markdown import/export. Restore if: reverting Stage 3 bookmarks. */}
      {showHierarchicalBookmarkEditor && (
        <LazySuspenseBoundary label="bookmark editor" fallback={null}>
          <LazyPdfStudioBookmarkEditorModal
            isOpen={showHierarchicalBookmarkEditor}
            initialItem={editingBookmarkItem}
            initialIsFolder={bookmarkEditorIsFolder}
            initialParentId={bookmarkEditorParentId}
            currentPage={currentPage}
            totalPages={activeDoc.pageCount}
            allBookmarks={activeHierarchicalBookmarks}
            onClose={() => {
              setShowHierarchicalBookmarkEditor(false);
              setEditingBookmarkItem(null);
            }}
            onSave={(payload) => void handleSaveHierarchicalBookmark(payload)}
            onDeleteExisting={(bmId) => void handleDeleteHierarchicalBookmark(bmId, true)}
          />
        </LazySuspenseBoundary>
      )}

      {showBookmarkImportModal && (
        <LazySuspenseBoundary label="bookmark import" fallback={null}>
          <LazyPdfStudioBookmarkImportModal
            isOpen={showBookmarkImportModal}
            onClose={() => setShowBookmarkImportModal(false)}
            onImportRaw={(raw, isMd, replace) => void handleImportBookmarksRaw(raw, isMd, replace)}
          />
        </LazySuspenseBoundary>
      )}

      {/* Chunk 2C: Searchable Tab Manager & Context Action Modals */}
      {showTabManagerModal && (
        <LazySuspenseBoundary label="tab manager" fallback={null}>
          <LazyPdfStudioTabManagerModal
            isOpen={showTabManagerModal}
            openSessions={workspaceSessions.openSessions}
            closedSessions={workspaceSessions.closedSessions}
            activeSessionId={workspaceSessions.activeSession?.sessionId ?? null}
            documentsById={documentsById}
            tabGroups={workspaceSessions.tabGroups}
            isExpandedDesktop={workspaceMetrics.isExpandedDesktop}
            actions={tabContextActions}
            onBulkCloseTabs={(ids) => workspaceSessions.requestCloseBulkSessions(ids)}
            onBulkMoveToGroup={(ids, grpId) => void workspaceSessions.moveSessionsToGroup(ids, grpId)}
            onCreateTabGroup={(name) => void workspaceSessions.createTabGroup(name)}
            onAddFromLibrary={closeActiveDocument}
            onOpenGroupsAndPresets={() => setShowPresetsModal(true)}
            onClose={() => setShowTabManagerModal(false)}
          />
        </LazySuspenseBoundary>
      )}

      {showPresetsModal && (
        <LazySuspenseBoundary label="workspace presets" fallback={null}>
          <LazyPdfStudioWorkspacePresetsModal
            isOpen={showPresetsModal}
            openSessions={workspaceSessions.openSessions}
            tabGroups={workspaceSessions.tabGroups}
            workspacePresets={workspaceSessions.workspacePresets}
            splitDirection={workspacePolicyPrefs.splitDirection}
            onSaveWorkspacePreset={(name, desc) =>
              void workspaceSessions.saveWorkspacePreset(name, desc)
            }
            onOpenWorkspacePreset={(presetId) => {
              userClosedToLibraryRef.current = false;
              void workspaceSessions.openWorkspacePreset(presetId);
            }}
            onDeleteWorkspacePreset={(presetId) =>
              void workspaceSessions.deleteWorkspacePreset(presetId)
            }
            onCreateTabGroup={(name, hex) => void workspaceSessions.createTabGroup(name, hex)}
            onRenameTabGroup={(gid, newName) =>
              void workspaceSessions.renameTabGroup(gid, newName)
            }
            onToggleTabGroupCollapsed={(gid) =>
              void workspaceSessions.toggleTabGroupCollapsed(gid)
            }
            onDeleteTabGroup={(gid) => void workspaceSessions.deleteTabGroup(gid)}
            onClose={() => setShowPresetsModal(false)}
          />
        </LazySuspenseBoundary>
      )}

      {workspaceSessions.missingPresetRecovery !== null && (
        <LazySuspenseBoundary label="preset relink dialog" fallback={null}>
          <LazyPdfStudioMissingPresetRelinkModal
            recovery={workspaceSessions.missingPresetRecovery}
            libraryDocuments={documents}
            onRelinkWithExistingDocument={(oldId, doc) => {
              userClosedToLibraryRef.current = false;
              void workspaceSessions.relinkMissingPresetDocument(oldId, doc);
            }}
            onImportReplacementDocument={(oldId) => {
              setPendingRelinkOldDocId(oldId);
              relinkFileInputRef.current?.click();
            }}
            onDismiss={workspaceSessions.dismissMissingPresetRecovery}
          />
        </LazySuspenseBoundary>
      )}

      {pendingNarrowSplitTarget !== null && (
        <LazySuspenseBoundary label="split layout warning" fallback={null}>
          <LazyPdfStudioSplitNarrowWarningModal
            isOpen={pendingNarrowSplitTarget !== null}
            logicalWidthPx={workspaceMetrics.logicalWidthPx}
            onUseTopBottom={() => {
              const target = pendingNarrowSplitTarget;
              setPendingNarrowSplitTarget(null);
              if (target) {
                requestStartSplitScreen('HORIZONTAL', target.secondarySessionId);
              }
            }}
            onProceedSideBySideAnyway={() => {
              const target = pendingNarrowSplitTarget;
              setPendingNarrowSplitTarget(null);
              if (target) {
                const fallbackSecondary =
                  target.secondarySessionId !== undefined
                    ? target.secondarySessionId
                    : workspaceSessions.openSessions.find(
                        (s) => s.sessionId !== workspaceSessions.activeSession?.sessionId
                      )?.sessionId ?? null;
                workspaceSessions.setSplitScreen('VERTICAL', fallbackSecondary);
              }
            }}
            onDismiss={() => setPendingNarrowSplitTarget(null)}
          />
        </LazySuspenseBoundary>
      )}

      {renameTargetSession !== null && (
        <LazySuspenseBoundary label="rename tab" fallback={null}>
          <LazyPdfStudioRenameTabModal
            target={renameTargetSession}
            sourceDocTitle={
              renameTargetSession
                ? documentsById.get(renameTargetSession.documentId)?.title || 'Document'
                : ''
            }
            onSave={(sid, label) => {
              workspaceSessions.renameTabLabel(sid, label);
              setRenameTargetSession(null);
            }}
            onClose={() => setRenameTargetSession(null)}
          />
        </LazySuspenseBoundary>
      )}

      {colorTagTargetSession !== null && (
        <LazySuspenseBoundary label="color tag" fallback={null}>
          <LazyPdfStudioColorTagModal
            target={colorTagTargetSession}
            onSelectColor={(sid, hex) => {
              workspaceSessions.setTabColorTag(sid, hex);
              setColorTagTargetSession(null);
            }}
            onClose={() => setColorTagTargetSession(null)}
          />
        </LazySuspenseBoundary>
      )}

      {moveGroupTargetSession !== null && (
        <LazySuspenseBoundary label="move tab group" fallback={null}>
          <LazyPdfStudioMoveGroupModal
            target={moveGroupTargetSession}
            tabGroups={workspaceSessions.tabGroups}
            onMoveToGroup={(sid, grpId) => {
              void workspaceSessions.moveSessionsToGroup([sid], grpId);
              setMoveGroupTargetSession(null);
            }}
            onCreateGroup={(name) => void workspaceSessions.createTabGroup(name)}
            onClose={() => setMoveGroupTargetSession(null)}
          />
        </LazySuspenseBoundary>
      )}

      {infoTargetDoc !== null && (
        <LazySuspenseBoundary label="document info" fallback={null}>
          <LazyPdfStudioDocInfoModal
            doc={infoTargetDoc}
            onClose={() => setInfoTargetDoc(null)}
          />
        </LazySuspenseBoundary>
      )}

      {workspaceSessions.pendingClosePrompt !== null && (
        <LazySuspenseBoundary label="close tab confirmation" fallback={null}>
          <LazyPdfStudioPendingCloseModal
            prompt={workspaceSessions.pendingClosePrompt}
            onConfirmClose={workspaceSessions.confirmPendingClose}
            onDismiss={workspaceSessions.dismissPendingClose}
          />
        </LazySuspenseBoundary>
      )}

      {showTabSwitcherSheet && (
        <LazySuspenseBoundary label="tab switcher" fallback={null}>
          <LazyPdfStudioTabSwitcherSheet
            isOpen={showTabSwitcherSheet}
            openSessions={workspaceSessions.openSessions}
            activeSessionId={workspaceSessions.activeSession?.sessionId ?? null}
            documentsById={documentsById}
            closedSessionsCount={workspaceSessions.closedSessions.length}
            isTabBarHidden={tabBarHidden}
            thumbCache={thumbCacheRef.current}
            onToggleHideTabBar={() => workspaceSessions.toggleTabBarHidden()}
            onActivateTab={(sid) => void activateTabSession(sid)}
            onCloseTab={(sid) => workspaceSessions.requestCloseSession(sid)}
            onCloseOtherTabs={(sid) => workspaceSessions.closeOtherSessions(sid)}
            onCloseAllTabs={() => {
              setShowTabSwitcherSheet(false);
              workspaceSessions.closeAllSessions(false);
            }}
            onReopenLastClosed={() => void workspaceSessions.reopenLastClosedSession()}
            onAddFromLibrary={closeActiveDocument}
            onOpenFullTabManager={() => setShowTabManagerModal(true)}
            onDismiss={() => setShowTabSwitcherSheet(false)}
          />
        </LazySuspenseBoundary>
      )}

      {showAudioSheet && (
        <LazySuspenseBoundary label="audio recorder" fallback={null}>
          <LazyPdfStudioAudioMiniSheet
            isOpen={showAudioSheet}
            documentTitle={activeDoc.title}
            isRecording={audio.isRecording}
            elapsedSeconds={audio.elapsedSec}
            clips={audio.activeClips}
            playingClipId={audio.playback?.clipId ?? null}
            statusError={audio.statusError}
            permissionDenied={audio.permissionDenied}
            onStartRecording={() => void audio.startRecording()}
            onStopRecording={audio.stopRecording}
            onTogglePlayClip={audio.togglePlayClip}
            onDeleteClip={(clipId) => audio.deleteClip(activeDoc.id, clipId)}
            onClose={() => setShowAudioSheet(false)}
            playback={audio.playback}
            onTogglePause={audio.togglePause}
            onStopPlayback={audio.stopPlayback}
            onSeek={audio.seekTo}
            onSkip={audio.skipBy}
            onSetSpeed={audio.setSpeed}
            onRenameClip={(clipId, title) => audio.renameClip(activeDoc.id, clipId, title)}
            cues={audio.cues}
            currentPage={currentPage}
            followEnabled={audio.followEnabled}
            followSuspended={audio.followSuspended}
            onToggleFollow={audio.toggleFollow}
            onResumeFollow={audio.resumeFollow}
            onDropCue={audio.dropCue}
            onJumpToCue={audio.jumpToCue}
          />
        </LazySuspenseBoundary>
      )}

      {audio.isRecording && !showAudioSheet && (
        <LazySuspenseBoundary label="recording pill" fallback={null}>
          <LazyPdfStudioAudioLivePill
            elapsedSeconds={audio.elapsedSec}
            onOpen={() => setShowAudioSheet(true)}
            onStop={audio.stopRecording}
          />
        </LazySuspenseBoundary>
      )}

      {showMoreDrawer && (
        <LazySuspenseBoundary label="more tools menu" fallback={null}>
          <LazyPdfStudioMoreDrawer
            isOpen={showMoreDrawer}
            currentPage={currentPage}
            openTabsCount={workspaceSessions.openSessions.length}
            closedSessionsCount={workspaceSessions.closedSessions.length}
            isSplitActive={workspacePolicyPrefs.splitDirection !== 'NONE'}
            hideDrawnAnnotations={interactionMode === 'READING_HIDE_ANNOTATIONS'}
            isCoverActive={viewerPrefs.coverSheet.enabled || showCoverPanel}
            cropMarginPreview={Boolean(viewerPrefs.cropMarginPreview)}
            onToggleCropMarginPreview={() =>
              void updateViewerPrefs((cur) => ({ ...cur, cropMarginPreview: !cur.cropMarginPreview }))
            }
            isCurrentBookmarked={isCurrentBookmarked}
            tabBarHidden={tabBarHidden}
            workspaceVisibility={workspaceVisibility}
            canToggleBrowserFullscreen={canToggleBrowserFullscreen}
            isBrowserFullscreen={isBrowserFullscreen}
            onDismiss={() => setShowMoreDrawer(false)}
            onOpenSettings={() => setShowSettingsModal(true)}
            onToggleSplitScreen={() => {
              if (workspacePolicyPrefs.splitDirection !== 'NONE') {
                workspaceSessions.setSplitScreen('NONE');
              } else {
                requestStartSplitScreen('VERTICAL');
              }
            }}
            onToggleHideDrawnAnnotations={() => workspaceSessions.toggleHideDrawnAnnotationsMode()}
            onShowDocumentInfo={() => setInfoTargetDoc(activeDoc)}
            onToggleSearch={() => setShowSearchPanel((v) => !v)}
            onToggleViewPanel={() => setShowViewPanel((v) => !v)}
            onToggleCoverSheet={() =>
              handleUpdateCoverSheet({
                ...viewerPrefs.coverSheet,
                enabled: !viewerPrefs.coverSheet.enabled,
              })
            }
            onToggleBookmark={() => openBookmarkManager()}
            onToggleTabBarHidden={() => workspaceSessions.toggleTabBarHidden()}
            onOpenTabSwitcher={() => setShowTabSwitcherSheet(true)}
            onOpenTabManager={() => setShowTabManagerModal(true)}
            onDuplicateCurrentView={() => {
              const sid = workspaceSessions.activeSession?.sessionId;
              if (sid) void duplicateTabSession(sid);
              else void openDocument(activeDoc, currentPage, { duplicateView: true });
            }}
            onReopenLastClosedTab={() => void workspaceSessions.reopenLastClosedSession()}
            onOpenRecentHistory={() => {
              void refreshReadingHistory();
              setRequestedDrawerTab('HISTORY');
              setShowNavDrawer(true);
            }}
            onOpenGroupsAndPresets={() => setShowPresetsModal(true)}
            onEnterPresentationMode={() => setIsPresentationMode(true)}
            onToggleBrowserFullscreen={() => void toggleBrowserFullscreen()}
            onSetWorkspaceVisibility={(vis) => workspaceSessions.setWorkspaceVisibility(vis)}
          />
        </LazySuspenseBoundary>
      )}

      {showExportPrintModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
          onClick={() => setShowExportPrintModal(false)}
        >
          <div
            role="dialog"
            aria-modal="true"
            data-testid="pdf-export-print-modal"
            className="w-full max-w-sm p-4 border space-y-3 shadow-2xl"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
                Export &amp; Print Document
              </h3>
              <button
                type="button"
                onClick={() => setShowExportPrintModal(false)}
                className="min-w-[36px] min-h-[36px] flex items-center justify-center"
                aria-label="Close export and print dialog"
              >
                <X className="w-4 h-4" style={{ color: colors.muted }} />
              </button>
            </div>
            <p className="text-xs" style={{ color: colors.inkMuted }}>
              Export a flattened annotated copy or print the current view. Your original source file remains untouched.
            </p>
            <div className="space-y-2">
              <button
                type="button"
                data-testid="pdf-dialog-export-pdf-btn"
                disabled={Boolean(exportProgress)}
                onClick={() => {
                  setShowExportPrintModal(false);
                  void handleExportAnnotatedPdf();
                }}
                className="w-full min-h-[44px] px-3 py-2 flex items-center gap-2 border text-xs font-bold disabled:opacity-45"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.teal,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <Download className="w-4 h-4" style={{ color: colors.tealDark }} />
                <span>{exportProgress || 'Export Annotated PDF'}</span>
              </button>

              {activeDoc.mimeType !== 'application/pdf' && (
                <button
                  type="button"
                  data-testid="pdf-dialog-export-png-btn"
                  disabled={Boolean(exportProgress)}
                  onClick={() => {
                    setShowExportPrintModal(false);
                    void handleExportAnnotatedPng();
                  }}
                  className="w-full min-h-[44px] px-3 py-2 flex items-center gap-2 border text-xs font-bold disabled:opacity-45"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <FileImage className="w-4 h-4" style={{ color: colors.inkMuted }} />
                  <span>Export Annotated PNG</span>
                </button>
              )}

              {typeof window !== 'undefined' && typeof window.print === 'function' && (
                <button
                  type="button"
                  data-testid="pdf-dialog-print-btn"
                  onClick={() => {
                    setShowExportPrintModal(false);
                    window.print();
                  }}
                  className="w-full min-h-[44px] px-3 py-2 flex items-center gap-2 border text-xs font-bold"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Printer className="w-4 h-4" style={{ color: colors.inkMuted }} />
                  <span>Print Current Page</span>
                </button>
              )}
            </div>
          </div>
        </div>
      )}
      <PdfStudioPasswordModal
        isOpen={pendingSessionUnlock !== null}
        title="Unlock Encrypted PDF"
        documentName={pendingSessionUnlock?.doc.title || activeDoc.title}
        message={
          pendingSessionUnlock?.message ||
          'Enter the PDF password to unlock this document for your active reading session.'
        }
        isBadPassword={Boolean(pendingSessionUnlock?.isBadPassword)}
        attemptNonce={pendingSessionUnlock?.attemptNonce ?? 0}
        confirmLabel="Unlock Session"
        busy={Boolean(pendingSessionUnlock?.busy)}
        tagPrefix="pdf-reader-unlock"
        onSubmitPassword={(pw) => handleSubmitSessionUnlockPassword(pw)}
        onDismiss={() => {
          if (pendingSessionUnlock) {
            unlockPromptSuppressedRef.current.add(pendingSessionUnlock.doc.id);
          }
          setPendingSessionUnlock(null);
        }}
      />

      <PdfStudioPasswordModal
        isOpen={pendingReaderImportPassword !== null}
        title="Unlock Password-Protected PDF"
        documentName={pendingReaderImportPassword?.file.name || 'Encrypted PDF'}
        message={
          pendingReaderImportPassword?.message ||
          'Enter the password to validate and open this PDF inside the studio.'
        }
        isBadPassword={Boolean(pendingReaderImportPassword?.isBadPassword)}
        attemptNonce={pendingReaderImportPassword?.attemptNonce ?? 0}
        confirmLabel="Unlock & Import"
        busy={Boolean(pendingReaderImportPassword?.busy)}
        tagPrefix="pdf-reader-import-password"
        onSubmitPassword={(pw) => handleSubmitReaderImportPassword(pw)}
        onDismiss={() => setPendingReaderImportPassword(null)}
      />

      {!isPresentationMode && showViewPanel && (
        <LazySuspenseBoundary label="view settings" fallback={null}>
          <LazyPdfStudioViewSettingPanel
            isOpen={true}
            viewerPrefs={viewerPrefs}
            quickActionConfig={workspacePolicyPrefs.quickActionConfig}
            currentPage={currentPage}
            canJumpBack={jumpBackStack.length > 0}
            canJumpForward={jumpForwardStack.length > 0}
            effectiveZoomScale={effectiveZoomScale}
            onJumpBack={handleNavigateJumpBack}
            onJumpForward={handleNavigateJumpForward}
            onZoomScaleChange={(nextScale) => applyFocalZoom(nextScale)}
            onZoomModeChange={(mode, resetScale) =>
              void updateViewerPrefs((cur) => ({
                ...cur,
                zoomMode: mode,
                zoomScale: resetScale ?? cur.zoomScale,
              }))
            }
            onRotateCurrentPage={(reset) => handleRotatePage(currentPage, reset)}
            onSetReadingMode={(mode) =>
              void updateViewerPrefs((cur) => ({ ...cur, readingMode: mode }))
            }
            onSetAppearance={(appearance) =>
              void updateViewerPrefs((cur) => ({ ...cur, readingAppearance: appearance }))
            }
            onSetBrightnessAndContrast={(nextBrightness, nextContrast) =>
              void updateViewerPrefs((cur) => ({
                ...cur,
                brightness: nextBrightness,
                contrast: nextContrast,
              }))
            }
            onUpdateReadingRuler={(nextRuler) =>
              void updateViewerPrefs((cur) => ({ ...cur, readingRuler: nextRuler }))
            }
            onToggleShowAllAnnotations={handleToggleShowAllAnnotations}
            onUpdateQuickActionConfig={(nextConfig) =>
              workspaceSessions.updateQuickActionConfig(nextConfig)
            }
            onOpenAppSettings={() => {
              setShowViewPanel(false);
              setShowSettingsModal(true);
            }}
            onClose={() => setShowViewPanel(false)}
          />
        </LazySuspenseBoundary>
      )}

      {!isPresentationMode && showPageOverview && (
        <LazySuspenseBoundary label="page overview" fallback={null}>
          <LazyPdfStudioPageOverviewModal
            isOpen={true}
            document={activeDoc}
            docBytes={docBytes}
            pdfHandle={pdfHandleRef.current}
            thumbCache={thumbCacheRef.current}
            currentPage={currentPage}
            bookmarks={normalizedBookmarks}
            hierarchicalBookmarks={activeHierarchicalBookmarks}
            annotationsByPage={annotationsByPage}
            onJumpToPage={(pageIdx) => goToPage(pageIdx, { recordJumpHistory: true })}
            onClose={() => setShowPageOverview(false)}
          />
        </LazySuspenseBoundary>
      )}
    </div>
    </PdfReaderThemeScope>
  );
};

export default PdfStudioTab;
