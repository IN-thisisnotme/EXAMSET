import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  ArrowRight,
  Bookmark,
  ChevronLeft,
  ChevronRight,
  ChevronsLeft,
  ChevronsRight,
  Columns2,
  Crop,
  ExternalLink,
  Eye,
  EyeOff,
  FilePlus2,
  Minimize2,
  RotateCw,
  Ruler,
  ScrollText,
  Search,
  ShieldAlert,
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
  createEmptyPageAnnotations,
  getAppearanceSurfacePalette,
  getStudyDocProgressPercent,
  detectAndValidateDocumentSignature,
  getTwoPageSpreadPairs,
  isStudyDocPageBookmarked,
  normalizeDocumentViewerPrefs,
  normalizeRotationDegrees,
  normalizeStudyDocBookmarks,
  parseDirectPageInput,
  removeStudyDocBookmark,
  resolveWebPdfWorkspaceMetrics,
  upsertStudyDocBookmark,
  type CoverSheetState,
  type DocumentAnnotationRecord,
  type DocumentOutlineNode,
  type DocumentSession,
  type DocumentViewerPrefs,
  type ImportQuotaState,
  type LayerVisibilityPrefs,
  type MaskTapeBox,
  type NormalizedRect,
  type PageAnnotationsPayload,
  type PdfLinkHitbox,
  type QuickActionId,
  type ReadingAppearance,
  type ReadingHistoryEntry,
  type ReadingMode,
  type SplitDirection,
  type StudioTool,
  type StudyDocSearchMatch,
  type StudyDocumentRecord,
  type ZoomMode,
} from '../../types/studyDocs';
import { StudyDocsIdbStore } from '../../data/studyDocsIdbStore';
import { usePdfWorkspaceSessions } from '../../hooks/usePdfWorkspaceSessions';
import { resolveTabDisplayTitle } from '../../utils/pdfWorkspaceSessions';
import {
  createDocumentRenderCache,
  openPdfDocumentHandle,
  probeStudyDocument,
  renderImageBytesToCanvas,
  renderStudyDocumentPage,
  searchStudyDocumentText,
  StudyDocRenderError,
  type OpenStudyPdfHandle,
} from '../../utils/pdfRendererAdapter';
import {
  checkImportPreflight,
  commitQuotaUsageBytes,
  estimateAvailableStorageBytes,
  getDefaultReadingAppearance,
  getDefaultReadingMode,
  getPdfImportQuotaState,
  getPresetLimitBytes,
  resetMonthlyQuotaUsage,
  savePdfImportQuotaState,
  setDefaultReadingAppearance,
  setDefaultReadingMode,
} from '../../utils/pdfImportPolicy';
import {
  exportAnnotatedDocumentAsPdf,
  exportAnnotatedSingleImageAsPng,
} from '../../utils/studyDocPdfExporter';
import { useTheme } from '../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../theme/colors';
import { PdfStudioLibraryView } from '../pdfstudio/PdfStudioLibraryView';
import {
  PdfStudioAnnotationCanvas,
  type HighlightVariant,
  type ShapeVariant,
} from '../pdfstudio/PdfStudioAnnotationCanvas';
import { PdfStudioNavDrawer, type NavDrawerTab } from '../pdfstudio/PdfStudioNavDrawer';
import { PdfStudioSettingsModal } from '../pdfstudio/PdfStudioSettingsModal';
import {
  PdfStudioDocumentTabStrip,
  PdfStudioTopCommandBar,
  type PdfTabContextActions,
} from '../pdfstudio/PdfStudioTabStrip';
import {
  PdfStudioColorTagModal,
  PdfStudioDocInfoModal,
  PdfStudioMoveGroupModal,
  PdfStudioPendingCloseModal,
  PdfStudioRenameTabModal,
  PdfStudioTabManagerModal,
} from '../pdfstudio/PdfStudioTabManagerModal';
import {
  PdfStudioBottomQuickActionBar,
  PdfStudioFloatingAnnotationToolbar,
} from '../pdfstudio/PdfStudioToolbars';
import {
  PdfStudioMissingPresetRelinkModal,
  PdfStudioSplitNarrowWarningModal,
  PdfStudioWorkspacePresetsModal,
} from '../pdfstudio/PdfStudioWorkspacePresetsModal';
import {
  PdfStudioQuickNotesSplitPane,
  PdfStudioSecondarySplitPane,
  PdfStudioSplitControlBar,
  PdfStudioSplitDividerHandle,
} from '../pdfstudio/PdfStudioSecondarySplitPane';

interface PdfStudioTabProps {
  documents: StudyDocumentRecord[];
  requestedDocId: string | null;
  currentPaper?: QuestionPaper | null;
  onClearRequestedDocId: () => void;
  onRefreshDocuments: () => Promise<void>;
  onSendOcrTextToCreator?: (rawText: string) => void;
  onAppendOcrTextToCurrentPaper?: (rawText: string) => void;
  onNotify?: (msg: string) => void;
  registerBackHandler?: (handler: (() => boolean) | null) => void;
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
  onSendOcrTextToCreator,
  onAppendOcrTextToCurrentPaper,
  onNotify,
  registerBackHandler,
}) => {
  const { colors, tokens } = useTheme();
  const renderCacheRef = useRef(createDocumentRenderCache(64 * 1024 * 1024));
  const thumbCacheRef = useRef(createDocumentRenderCache(24 * 1024 * 1024));
  const pdfHandleRef = useRef<OpenStudyPdfHandle | null>(null);
  const pageTextCacheRef = useRef<Map<number, string>>(new Map());
  const searchAbortRef = useRef<AbortController | null>(null);
  const scrollContainerRef = useRef<HTMLDivElement | null>(null);
  const workspaceRootRef = useRef<HTMLDivElement | null>(null);
  const pageSlotRefs = useRef<Map<number, HTMLDivElement>>(new Map());
  const scrollSaveTimerRef = useRef<number | null>(null);
  const historySaveTimerRef = useRef<number | null>(null);
  const suppressScrollTrackingUntilRef = useRef<number>(0);
  const loadedSessionIdRef = useRef<string | null>(null);
  const userClosedToLibraryRef = useRef<boolean>(false);
  const hasSyncedStartupSessionRef = useRef<boolean>(false);
  const historyCacheBySessionRef = useRef<Map<string, Record<number, PageUndoRedoState>>>(new Map());
  const backStackBySessionRef = useRef<Map<string, number[]>>(new Map());
  const forwardStackBySessionRef = useRef<Map<string, number[]>>(new Map());
  const searchQueryBySessionRef = useRef<Map<string, string>>(new Map());
  const searchResultsBySessionRef = useRef<Map<string, StudyDocSearchMatch[]>>(new Map());

  const [activeDoc, setActiveDoc] = useState<StudyDocumentRecord | null>(null);
  const [docBytes, setDocBytes] = useState<Uint8Array | null>(null);
  const [currentPage, setCurrentPage] = useState<number>(0);

  const handleEvictInactiveDocs = useCallback((activeDocIds: Set<string>) => {
    renderCacheRef.current.evictInactiveDocuments(activeDocIds);
  }, []);

  const workspaceSessions = usePdfWorkspaceSessions({
    documents,
    onEvictInactiveDocs: handleEvictInactiveDocs,
    onNotify,
  });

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

  const [embeddedOutline, setEmbeddedOutline] = useState<DocumentOutlineNode[]>([]);
  const [linksByPage, setLinksByPage] = useState<Record<number, PdfLinkHitbox[]>>({});
  const [readingHistory, setReadingHistory] = useState<ReadingHistoryEntry[]>([]);
  const [pendingExternalUri, setPendingExternalUri] = useState<string | null>(null);

  // Navigation Drawer, Back/Forward stacks, Direct Page Jump Modal, Presentation & Settings
  const [showNavDrawer, setShowNavDrawer] = useState<boolean>(false);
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

  const [activeTool, setActiveTool] = useState<StudioTool>('PAN_ZOOM');
  const [shapeVariant, setShapeVariant] = useState<ShapeVariant>('RECT');
  const [highlightVariant, setHighlightVariant] = useState<HighlightVariant>('BOX');
  const [activeColorHex, setActiveColorHex] = useState<string>('#FACC15');
  const [strokeWidthNorm, setStrokeWidthNorm] = useState<number>(0.004);

  const [showLayerPanel, setShowLayerPanel] = useState<boolean>(false);
  const [showCoverPanel, setShowCoverPanel] = useState<boolean>(false);
  const [clearLayerTarget, setClearLayerTarget] = useState<LayerKey>('highlights');
  const [exportProgress, setExportProgress] = useState<string | null>(null);

  // Search, Named Bookmarks & OCR Bridge State
  const [showSearchPanel, setShowSearchPanel] = useState<boolean>(false);
  const [searchQuery, setSearchQuery] = useState<string>('');
  const [searching, setSearching] = useState<boolean>(false);
  const [searchProgress, setSearchProgress] = useState<{ scanned: number; total: number } | null>(null);
  const [searchResults, setSearchResults] = useState<StudyDocSearchMatch[]>([]);

  const [showBookmarkModal, setShowBookmarkModal] = useState<boolean>(false);
  const [bookmarkLabelDraft, setBookmarkLabelDraft] = useState<string>('');

  const [ocrBridgeState, setOcrBridgeState] = useState<{
    extracting: boolean;
    text: string;
    previewDataUrl?: string;
    pageNumber: number;
    isPdf: boolean;
  } | null>(null);

  // Chunk 2C & 2E: Tab Manager, Workspace Presets, Split-Screen & Context Action Modals
  const importDeviceFileInputRef = useRef<HTMLInputElement | null>(null);
  const relinkFileInputRef = useRef<HTMLInputElement | null>(null);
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

  const workspacePolicyPrefs = workspaceSessions.policyPrefs;
  const workspaceVisibility = workspacePolicyPrefs.visibility;
  const effectiveChromeVisible =
    !isPresentationMode &&
    (workspaceVisibility === 'STANDARD' ||
      (workspaceVisibility === 'IMMERSIVE' && isImmersiveChromeRevealed));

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
      showBookmarkModal ||
      showJumpModal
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
    showBookmarkModal,
    showJumpModal,
  ]);

  const touchImmersiveChrome = useCallback(() => {
    if (workspaceVisibility === 'IMMERSIVE') {
      setImmersiveInteractionNonce((n) => n + 1);
    }
  }, [workspaceVisibility]);

  const handleStageSingleTap = useCallback(() => {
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
      }),
    [
      workspaceViewportMetricsInput,
      workspacePolicyPrefs,
      effectiveChromeVisible,
      workspaceSessions.openSessions.length,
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

  const cancelActiveSearch = useCallback(() => {
    if (searchAbortRef.current) {
      searchAbortRef.current.abort();
      searchAbortRef.current = null;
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

  const closeActiveDocument = useCallback(() => {
    userClosedToLibraryRef.current = true;
    saveCurrentSessionTransientState();
    loadedSessionIdRef.current = null;
    cancelActiveSearch();
    if (historySaveTimerRef.current !== null) window.clearTimeout(historySaveTimerRef.current);
    pageTextCacheRef.current.clear();
    pageSlotRefs.current.clear();
    setShowSearchPanel(false);
    setSearchQuery('');
    setSearchProgress(null);
    setSearchResults([]);
    setShowBookmarkModal(false);
    setOcrBridgeState(null);
    setIsPresentationMode(false);
    setShowNavDrawer(false);
    setShowJumpModal(false);
    setShowViewPanel(false);
    setPendingExternalUri(null);
    setJumpBackStack([]);
    setJumpForwardStack([]);
    setEmbeddedOutline([]);
    setLinksByPage({});
    setRenderedPages({});
    setPageDimsMap({});
    setActiveDoc(null);
    setDocBytes(null);
    setRenderError(null);
    setHistoryByPage({});
    setAnnotationsByPage(new Map());
    void pdfHandleRef.current?.dispose().catch(() => undefined);
    pdfHandleRef.current = null;
  }, [cancelActiveSearch, saveCurrentSessionTransientState]);

  useEffect(() => {
    return () => {
      if (scrollSaveTimerRef.current !== null) window.clearTimeout(scrollSaveTimerRef.current);
      if (historySaveTimerRef.current !== null) window.clearTimeout(historySaveTimerRef.current);
      if (searchAbortRef.current) {
        searchAbortRef.current.abort();
        searchAbortRef.current = null;
      }
      void pdfHandleRef.current?.dispose().catch(() => undefined);
      pdfHandleRef.current = null;
      renderCacheRef.current.clear();
      thumbCacheRef.current.clear();
    };
  }, []);

  useEffect(() => {
    if (!registerBackHandler) return;
    if (!activeDoc) {
      registerBackHandler(null);
      return;
    }
    registerBackHandler(() => {
      if (isPresentationMode) {
        setIsPresentationMode(false);
        return true;
      }
      if (workspaceVisibility !== 'STANDARD') {
        workspaceSessions.setWorkspaceVisibility('STANDARD');
        return true;
      }
      if (showJumpModal) {
        setShowJumpModal(false);
        return true;
      }
      if (showNavDrawer) {
        setShowNavDrawer(false);
        return true;
      }
      closeActiveDocument();
      return true;
    });
    return () => registerBackHandler(null);
  }, [
    registerBackHandler,
    activeDoc,
    isPresentationMode,
    workspaceVisibility,
    workspaceSessions,
    showJumpModal,
    showNavDrawer,
    closeActiveDocument,
  ]);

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
      saveCurrentSessionTransientState();
      const sameDocument =
        activeDocRef.current?.id === doc.id &&
        docBytesRef.current !== null &&
        loadedSessionIdRef.current !== null;
      loadedSessionIdRef.current = session.sessionId;
      userClosedToLibraryRef.current = false;

      cancelActiveSearch();
      setOcrBridgeState(null);
      setIsPresentationMode(false);
      setRenderError(null);
      setShowSearchPanel(Boolean(searchQueryBySessionRef.current.get(session.sessionId) || session.searchQuery));
      setShowNavDrawer(Boolean(session.sidebarOpen));

      // Restore isolated transient per-tab state
      setHistoryByPage(historyCacheBySessionRef.current.get(session.sessionId) || {});
      setJumpBackStack(backStackBySessionRef.current.get(session.sessionId) || []);
      setJumpForwardStack(forwardStackBySessionRef.current.get(session.sessionId) || []);
      setSearchQuery(searchQueryBySessionRef.current.get(session.sessionId) ?? session.searchQuery ?? '');
      setSearchResults(searchResultsBySessionRef.current.get(session.sessionId) || []);
      setSearchProgress(null);

      const safePage = Math.max(0, Math.min(Math.max(0, doc.pageCount - 1), session.currentPage));
      const basePrefs = normalizeDocumentViewerPrefs(doc.viewerPrefs);
      const nextHighest = Math.max(basePrefs.highestPageReached ?? 0, safePage);
      const normalizedDoc: StudyDocumentRecord = {
        ...doc,
        bookmarks: normalizeStudyDocBookmarks(doc.bookmarks),
        viewerPrefs: { ...basePrefs, highestPageReached: nextHighest },
      };

      if (sameDocument) {
        setActiveDoc(normalizedDoc);
        setCurrentPage(safePage);
        setVisibleContinuousPages([safePage]);
        requestAnimationFrame(() => {
          if (scrollContainerRef.current && session.readingMode === 'CONTINUOUS') {
            scrollContainerRef.current.scrollTop = Math.max(0, session.scrollOffset || 0);
          }
        });
        return;
      }

      pageTextCacheRef.current.clear();
      pageSlotRefs.current.clear();
      setRenderingPage(true);
      setRenderedPages({});
      setPageDimsMap({});
      setLinksByPage({});
      setEmbeddedOutline([]);
      void pdfHandleRef.current?.dispose().catch(() => undefined);
      pdfHandleRef.current = null;

      try {
        const storedBlob = await StudyDocsIdbStore.getDocumentBlob(doc.storageRef);
        if (!storedBlob || !storedBlob.bytes || storedBlob.bytes.byteLength === 0) {
          setRenderError('Stored binary file could not be loaded from IndexedDB.');
          setActiveDoc(normalizedDoc);
          setRenderingPage(false);
          return;
        }
        const safeBytes = new Uint8Array(storedBlob.bytes);
        let handle: OpenStudyPdfHandle | null = null;
        if (doc.mimeType === 'application/pdf') {
          handle = await openPdfDocumentHandle(safeBytes);
          pdfHandleRef.current = handle;
        }
        const annList = await StudyDocsIdbStore.getAnnotationsForDocument(doc.id);
        const map = new Map<number, DocumentAnnotationRecord>();
        annList.forEach((a) => map.set(a.pageNumber, a));

        if (nextHighest > (basePrefs.highestPageReached ?? 0)) {
          void StudyDocsIdbStore.updateViewerPrefs(doc.id, normalizedDoc.viewerPrefs);
        }

        setDocBytes(safeBytes);
        setAnnotationsByPage(map);
        setActiveDoc(normalizedDoc);
        setCurrentPage(safePage);
        setVisibleContinuousPages([safePage]);

        requestAnimationFrame(() => {
          if (scrollContainerRef.current && session.readingMode === 'CONTINUOUS' && session.scrollOffset > 0) {
            scrollContainerRef.current.scrollTop = Math.max(0, session.scrollOffset);
          }
        });

        if (handle) {
          void handle.getOutline().then((toc) => setEmbeddedOutline(toc));
          void handle.getPageDimensions(safePage).then((d) => {
            setPageDimsMap((prev) => ({
              ...prev,
              [safePage]: { w: d.width, h: d.height },
            }));
          });
        }
        void StudyDocsIdbStore.recordReadingHistory({
          documentId: normalizedDoc.id,
          documentTitle: normalizedDoc.title,
          pageNumber: safePage,
        }).then(() => refreshReadingHistory());
      } catch (err) {
        const msg =
          err instanceof StudyDocRenderError
            ? err.message
            : err instanceof Error
            ? err.message
            : 'Unable to open document in Studio.';
        setRenderError(msg);
        setActiveDoc(normalizedDoc);
        setRenderingPage(false);
      }
    },
    [cancelActiveSearch, refreshReadingHistory, saveCurrentSessionTransientState]
  );

  // Open document handler (activates existing tab unless duplicateView is requested)
  const openDocument = useCallback(
    async (
      doc: StudyDocumentRecord,
      overrideStartPage?: number,
      options?: { duplicateView?: boolean }
    ) => {
      userClosedToLibraryRef.current = false;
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

  // Adjust sensible default ink/highlight color when switching tools
  useEffect(() => {
    if (activeTool === 'HIGHLIGHT') {
      setActiveColorHex((prev) => (prev === '#1E293B' ? '#FACC15' : prev));
    } else if (activeTool === 'INK' || activeTool === 'SHAPE_BOX') {
      setActiveColorHex((prev) => (prev === '#FACC15' ? '#0F766E' : prev));
    }
  }, [activeTool]);

  // Determine exact pages that should be actively materialized in memory for the current reading mode
  const twoPagePairs = useMemo(
    () => getTwoPageSpreadPairs(activeDoc?.pageCount ?? 0),
    [activeDoc?.pageCount]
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
        try {
          const res = await renderStudyDocumentPage({
            docId: activeDoc.id,
            bytes: docBytes,
            mimeType: activeDoc.mimeType,
            pageNumber: p,
            targetWidthPx,
            cache: renderCacheRef.current,
            pdfHandle: handle,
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
        } catch (err) {
          if (!mounted || controller.signal.aborted) return;
          if (err instanceof StudyDocRenderError && err.code === 'CANCELLED') return;
          if (p === currentPage) {
            setRenderError(
              err instanceof Error ? err.message : 'Unable to render this page cleanly.'
            );
            setRenderingPage(false);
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
  ]);

  // Continuous Vertical Scroll IntersectionObserver to track visible pages without jitter
  useEffect(() => {
    if (!activeDoc || readingMode !== 'CONTINUOUS' || typeof IntersectionObserver === 'undefined') {
      return;
    }
    const root = scrollContainerRef.current;
    if (!root) return;
    const ratios = new Map<number, number>();
    const observer = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          const idx = Number((entry.target as HTMLElement).dataset.pageIdx);
          if (!Number.isInteger(idx)) continue;
          if (entry.isIntersecting && entry.intersectionRatio > 0) {
            ratios.set(idx, entry.intersectionRatio);
          } else {
            ratios.delete(idx);
          }
        }
        const visibleSorted = Array.from(ratios.keys()).sort((a, b) => a - b);
        if (visibleSorted.length > 0) {
          setVisibleContinuousPages(visibleSorted);
          if (Date.now() > suppressScrollTrackingUntilRef.current) {
            let bestPage = visibleSorted[0];
            let bestRatio = -1;
            for (const p of visibleSorted) {
              const r = ratios.get(p) ?? 0;
              if (r > bestRatio) {
                bestRatio = r;
                bestPage = p;
              }
            }
            setCurrentPage(bestPage);
            void workspaceSessions.updateActiveSession(
              (sess) => ({ ...sess, currentPage: bestPage }),
              false
            );
          }
        }
      },
      { root, rootMargin: '140px 0px', threshold: [0.05, 0.25, 0.6] }
    );

    pageSlotRefs.current.forEach((el) => observer.observe(el));
    return () => observer.disconnect();
  }, [activeDoc?.id, activeDoc?.pageCount, readingMode, zoomMode, effectiveZoomScale]);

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
    if (layer === 'highlights' && p.highlights.length > 0) {
      mutateSpecificPage(currentPage, { ...p, highlights: [] }, m);
    } else if (layer === 'ink' && p.inkStrokes.length > 0) {
      mutateSpecificPage(currentPage, { ...p, inkStrokes: [] }, m);
    } else if (layer === 'textNotes' && p.textNotes.length > 0) {
      mutateSpecificPage(currentPage, { ...p, textNotes: [] }, m);
    } else if (layer === 'shapes' && p.shapes.length > 0) {
      mutateSpecificPage(currentPage, { ...p, shapes: [] }, m);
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
      currentPageRecord.masks.length > 0;
    if (!hasAnything) return;
    mutateSpecificPage(currentPage, createEmptyPageAnnotations(), []);
  };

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
      await workspaceSessions.updateActiveSession((sess) => ({
        ...sess,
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

      suppressScrollTrackingUntilRef.current = Date.now() + 450;
      setCurrentPage(clamped);
      void workspaceSessions.updateActiveSession((sess) => ({
        ...sess,
        currentPage: clamped,
        scrollOffset: 0,
      }));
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
    ]
  );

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

  const handleStepNextPage = useCallback(() => {
    if (!activeDoc) return;
    if (readingMode === 'TWO_PAGE') {
      const idx = twoPagePairs.findIndex(
        (p) => p.leftPage === currentPage || p.rightPage === currentPage
      );
      if (idx >= 0 && idx + 1 < twoPagePairs.length) {
        goToPage(twoPagePairs[idx + 1].leftPage, { recordJumpHistory: false });
      }
      return;
    }
    goToPage(currentPage + 1, { recordJumpHistory: false });
  }, [activeDoc, readingMode, twoPagePairs, currentPage, goToPage]);

  const handleStepPrevPage = useCallback(() => {
    if (!activeDoc) return;
    if (readingMode === 'TWO_PAGE') {
      const idx = twoPagePairs.findIndex(
        (p) => p.leftPage === currentPage || p.rightPage === currentPage
      );
      if (idx > 0) {
        goToPage(twoPagePairs[idx - 1].leftPage, { recordJumpHistory: false });
      }
      return;
    }
    goToPage(currentPage - 1, { recordJumpHistory: false });
  }, [activeDoc, readingMode, twoPagePairs, currentPage, goToPage]);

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
      const tag = (document.activeElement?.tagName || '').toLowerCase();
      if (tag === 'input' || tag === 'textarea' || tag === 'select') return;
      if (e.key === 'Escape') {
        if (isPresentationMode) {
          setIsPresentationMode(false);
        } else if (workspaceVisibility !== 'STANDARD') {
          workspaceSessions.setWorkspaceVisibility('STANDARD');
        } else if (showJumpModal) {
          setShowJumpModal(false);
        }
      } else if (e.key === 'ArrowRight' || e.key === 'PageDown') {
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
    isPresentationMode,
    workspaceVisibility,
    workspaceSessions,
    showJumpModal,
    handleStepNextPage,
    handleStepPrevPage,
  ]);

  const normalizedBookmarks = useMemo(
    () => normalizeStudyDocBookmarks(activeDoc?.bookmarks),
    [activeDoc?.bookmarks]
  );

  const currentBookmarkEntry = useMemo(
    () => normalizedBookmarks.find((b) => b.page === currentPage) ?? null,
    [normalizedBookmarks, currentPage]
  );

  const openBookmarkManager = () => {
    if (!activeDoc) return;
    setBookmarkLabelDraft(currentBookmarkEntry?.label || `Page ${currentPage + 1}`);
    setShowBookmarkModal(true);
  };

  const handleSaveNamedBookmark = () => {
    if (!activeDoc) return;
    const nextBookmarks = upsertStudyDocBookmark(
      activeDoc.bookmarks,
      currentPage,
      bookmarkLabelDraft
    );
    setActiveDoc({ ...activeDoc, bookmarks: nextBookmarks });
    setShowBookmarkModal(false);
    void StudyDocsIdbStore.updateDocumentMetadata(activeDoc.id, {
      bookmarks: nextBookmarks,
    }).then(() => onRefreshDocuments());
    onNotify?.(`Saved bookmark on p.${currentPage + 1}`);
  };

  const handleRemoveBookmarkPage = (pageNum: number) => {
    if (!activeDoc) return;
    const nextBookmarks = removeStudyDocBookmark(activeDoc.bookmarks, pageNum);
    setActiveDoc({ ...activeDoc, bookmarks: nextBookmarks });
    if (pageNum === currentPage) {
      setShowBookmarkModal(false);
    }
    void StudyDocsIdbStore.updateDocumentMetadata(activeDoc.id, {
      bookmarks: nextBookmarks,
    }).then(() => onRefreshDocuments());
  };

  const handleRunSearch = async (queryOverride?: string) => {
    if (!activeDoc || !docBytes) return;
    const q = (queryOverride ?? searchQuery).trim();
    cancelActiveSearch();
    if (!q) {
      setSearchResults([]);
      setSearchProgress(null);
      return;
    }
    const controller = new AbortController();
    searchAbortRef.current = controller;
    setSearching(true);
    setSearchResults([]);
    setSearchProgress({ scanned: 0, total: activeDoc.pageCount });

    try {
      const results = await searchStudyDocumentText({
        bytes: docBytes,
        mimeType: activeDoc.mimeType,
        pageCount: activeDoc.pageCount,
        annotationsByPage,
        query: q,
        pdfHandle: pdfHandleRef.current,
        pageTextCache: pageTextCacheRef.current,
        signal: controller.signal,
        onProgress: (scanned, total) => {
          if (!controller.signal.aborted) {
            setSearchProgress({ scanned, total });
          }
        },
        onPartialResults: (partial) => {
          if (!controller.signal.aborted) {
            setSearchResults(partial);
          }
        },
      });
      if (!controller.signal.aborted) {
        setSearchResults(results);
      }
    } catch (err) {
      if (!(err instanceof StudyDocRenderError && err.code === 'CANCELLED')) {
        onNotify?.(err instanceof Error ? err.message : 'Search failed.');
      }
    } finally {
      if (searchAbortRef.current === controller) {
        searchAbortRef.current = null;
        setSearching(false);
      }
    }
  };

  const handleOcrRegionSelected = async (
    pageNumber: number,
    rect: NormalizedRect,
    previewDataUrl?: string
  ) => {
    if (!activeDoc) return;
    const isPdf = activeDoc.mimeType === 'application/pdf';
    setOcrBridgeState({
      extracting: isPdf,
      text: '',
      previewDataUrl,
      pageNumber,
      isPdf,
    });
    if (!isPdf || !docBytes) {
      return;
    }
    try {
      let handle = pdfHandleRef.current;
      let tempHandle: OpenStudyPdfHandle | null = null;
      if (!handle) {
        tempHandle = await openPdfDocumentHandle(docBytes);
        handle = tempHandle;
      }
      try {
        const extracted = await handle.extractRegionText(pageNumber, rect);
        setOcrBridgeState((prev) =>
          prev ? { ...prev, extracting: false, text: extracted } : null
        );
      } finally {
        if (tempHandle) {
          await tempHandle.dispose().catch(() => undefined);
        }
      }
    } catch (err) {
      setOcrBridgeState((prev) => (prev ? { ...prev, extracting: false } : null));
      onNotify?.(
        err instanceof Error ? err.message : 'Could not extract text from selected region.'
      );
    }
  };

  const handleStageScroll = () => {
    if (!activeDoc || !scrollContainerRef.current) return;
    const offset = Math.round(scrollContainerRef.current.scrollTop);
    void workspaceSessions.updateActiveSession(
      (sess) => ({ ...sess, currentPage, scrollOffset: offset }),
      false
    );
    if (scrollSaveTimerRef.current !== null) window.clearTimeout(scrollSaveTimerRef.current);
    scrollSaveTimerRef.current = window.setTimeout(() => {
      void workspaceSessions.updateActiveSession((sess) => ({
        ...sess,
        currentPage,
        scrollOffset: offset,
      }));
      void StudyDocsIdbStore.updateDocumentMetadata(activeDoc.id, {
        lastOpenedPage: currentPage,
        readingScrollOffset: offset,
      });
    }, 350);
  };

  const handleExportAnnotatedPdf = async () => {
    if (!activeDoc || !docBytes) return;
    setExportProgress(`Exporting page 1/${activeDoc.pageCount}...`);
    try {
      const pdfBytes = await exportAnnotatedDocumentAsPdf({
        doc: activeDoc,
        annotationsByPage,
        exportWidthPx: 1280,
        renderBasePage: async (pageIdx, widthPx) => {
          if (activeDoc.mimeType === 'application/pdf') {
            if (!pdfHandleRef.current) {
              pdfHandleRef.current = await openPdfDocumentHandle(docBytes);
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
      const pngBytes = await exportAnnotatedSingleImageAsPng({
        doc: activeDoc,
        annotationRecord: currentPageRecord,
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
          onNotify?.(`Opened existing document "${res.existing.title}" in tab.`);
          await openDocument(res.existing);
          return;
        }
        setQuotaState(commitQuotaUsageBytes(res.record.byteSize));
        await onRefreshDocuments();
        onNotify?.(`Imported "${res.record.title}" (${res.record.pageCount}p)`);
        await openDocument(res.record);
      } catch (err) {
        if (err instanceof StudyDocRenderError && err.code === 'PASSWORD_PROTECTED') {
          onNotify?.('Encrypted PDF — import from Library view to enter its unlock password.');
        } else {
          onNotify?.(err instanceof Error ? err.message : `Failed to import "${file.name}".`);
        }
      } finally {
        if (importDeviceFileInputRef.current) {
          importDeviceFileInputRef.current.value = '';
        }
      }
    },
    [onNotify, onRefreshDocuments, openDocument]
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
          setQuotaState(commitQuotaUsageBytes(res.record.byteSize));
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
        <PdfStudioLibraryView
          documents={documents}
          onOpenDocument={(d) => void openDocument(d)}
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
        />
        <PdfStudioWorkspacePresetsModal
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
        <PdfStudioMissingPresetRelinkModal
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
    const dims = pageDimsMap[pageIdx] || { w: rendered?.width || 760, h: rendered?.height || 1075 };
    const pageRec =
      annotationsByPage.get(pageIdx) ?? emptyAnnotationRecord(activeDoc.id, pageIdx);
    const rot = normalizeRotationDegrees(viewerPrefs.pageRotations?.[pageIdx] ?? 0);

    if (!rendered && activeMaterializedPages.includes(pageIdx) && renderError && pageIdx === currentPage) {
      return null;
    }

    if (!rendered) {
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
          <span>Page {pageIdx + 1}</span>
        </div>
      );
    }

    return (
      <PdfStudioAnnotationCanvas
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
        payload={pageRec.annotations}
        masks={pageRec.masks}
        viewerPrefs={viewerPrefs}
        onMutatePage={(nextPayload, nextMasks) =>
          mutateSpecificPage(pageIdx, nextPayload, nextMasks)
        }
        onToggleMaskReveal={(maskId) => handleToggleMaskRevealForPage(pageIdx, maskId)}
        onUpdateCoverSheet={handleUpdateCoverSheet}
        onOcrRegionSelected={(rect, url) => void handleOcrRegionSelected(pageIdx, rect, url)}
      />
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
        setRequestedDrawerTab('BOOKMARKS');
        setShowNavDrawer(true);
        break;
      case 'BOOKMARKS_OUTLINE':
        setRequestedDrawerTab('OUTLINE');
        setShowNavDrawer(true);
        break;
      case 'PAGE_NAV':
        setJumpInputDraft(String(currentPage + 1));
        setJumpError(null);
        setShowJumpModal(true);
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
        setShowSettingsModal(true);
        break;
    }
  };

  return (
    <div
      ref={workspaceRootRef}
      data-testid="pdf-studio-workspace-root"
      data-is-landscape={String(workspaceMetrics.isLandscape)}
      data-show-tab-strip={String(workspaceMetrics.showPersistentTabStrip)}
      className="space-y-3"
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

      {/* Compact Top Command Bar + Adaptive Document Tab Strip (hidden in Presentation & hidden-chrome modes) */}
      {effectiveChromeVisible && (
        <div className="space-y-2">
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
            metrics={workspaceMetrics}
            onBackToLibrary={closeActiveDocument}
            onToggleNavDrawer={() => {
              touchImmersiveChrome();
              void refreshReadingHistory();
              setShowNavDrawer((v) => !v);
            }}
            onOpenDirectJump={() => {
              touchImmersiveChrome();
              setJumpInputDraft(String(currentPage + 1));
              setJumpError(null);
              setShowJumpModal(true);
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
          />

          {workspaceMetrics.showPersistentTabStrip &&
            workspaceSessions.openSessions.length > 0 && (
              <PdfStudioDocumentTabStrip
                sessions={workspaceSessions.openSessions}
                documentsById={documentsById}
                groupsById={groupsById}
                activeSessionId={workspaceSessions.activeSession?.sessionId ?? null}
                closedSessionsCount={workspaceSessions.closedSessions.length}
                metrics={workspaceMetrics}
                actions={tabContextActions}
                onAddFromLibrary={closeActiveDocument}
              />
            )}

          {/* Monotonic Reading Progress Strip */}
          <div
            className="w-full h-1.5 rounded-full overflow-hidden"
            style={{ backgroundColor: colors.surfaceVariant }}
          >
            <div
              className="h-full transition-all"
              style={{ width: `${progressPct}%`, backgroundColor: colors.teal }}
            />
          </div>
        </div>
      )}

      {/* Reading Mode, Jump History, Zoom, Rotation, Appearance & Reading Ruler Panel */}
      {!isPresentationMode && showViewPanel && (
        <div
          data-testid="pdf-view-controls-panel"
          className="p-3 border space-y-2.5 text-xs"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
              {/* Jump History, Focal Zoom & Page Rotation */}
              <div className="flex flex-wrap items-center gap-1.5 pb-2 border-b" style={{ borderColor: colors.borderLight }}>
                <button
                  type="button"
                  disabled={jumpBackStack.length === 0}
                  onClick={handleNavigateJumpBack}
                  className="min-w-[36px] min-h-[36px] flex items-center justify-center border disabled:opacity-35"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                  aria-label="Back to previous visited page"
                  title="Jump back"
                >
                  <ArrowLeft className="w-3.5 h-3.5" />
                </button>
                <button
                  type="button"
                  disabled={jumpForwardStack.length === 0}
                  onClick={handleNavigateJumpForward}
                  className="min-w-[36px] min-h-[36px] flex items-center justify-center border disabled:opacity-35"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                  aria-label="Forward in jump history"
                  title="Jump forward"
                >
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
                <div className="h-5 w-px mx-1" style={{ backgroundColor: colors.border }} />
                <button
                  type="button"
                  onClick={() => applyFocalZoom(effectiveZoomScale - 0.2)}
                  className="min-w-[36px] min-h-[36px] flex items-center justify-center border"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                  aria-label="Zoom out"
                >
                  <ZoomOut className="w-4 h-4" />
                </button>
                <span className="text-xs font-extrabold tabular-nums px-1.5" style={{ color: colors.inkBold }}>
                  {Math.round(effectiveZoomScale * 100)}%
                </span>
                <button
                  type="button"
                  onClick={() => applyFocalZoom(effectiveZoomScale + 0.2)}
                  className="min-w-[36px] min-h-[36px] flex items-center justify-center border"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                  aria-label="Zoom in"
                >
                  <ZoomIn className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => handleRotatePage(currentPage)}
                  className="min-h-[36px] px-2.5 py-1 font-bold border flex items-center gap-1"
                  style={{
                    backgroundColor: currentRot !== 0 ? colors.tealLight : colors.surface,
                    borderColor: currentRot !== 0 ? colors.teal : colors.border,
                    color: currentRot !== 0 ? colors.tealDark : colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                  aria-label="Rotate current page 90 degrees"
                >
                  <RotateCw className="w-3.5 h-3.5" />
                  <span>Rotate{currentRot !== 0 ? ` (${currentRot}°)` : ''}</span>
                </button>
              </div>

              <div className="flex flex-wrap items-center gap-3">
                {/* Reading Modes */}
                <div className="flex items-center gap-1">
                  <span className="font-extrabold pr-1" style={{ color: colors.inkMuted }}>Mode:</span>
                  {(
                    [
                      { id: 'CONTINUOUS' as const, label: 'Continuous', icon: <ScrollText className="w-3.5 h-3.5" /> },
                      { id: 'SINGLE_PAGE' as const, label: 'Single', icon: <Square className="w-3.5 h-3.5" /> },
                      { id: 'TWO_PAGE' as const, label: '2-Page', icon: <Columns2 className="w-3.5 h-3.5" /> },
                    ]
                  ).map((m) => (
                    <button
                      key={m.id}
                      type="button"
                      onClick={() => void updateViewerPrefs((cur) => ({ ...cur, readingMode: m.id }))}
                      className="min-h-[34px] px-2.5 py-1 font-bold border flex items-center gap-1"
                      style={{
                        backgroundColor: readingMode === m.id ? colors.teal : colors.surface,
                        borderColor: readingMode === m.id ? colors.teal : colors.border,
                        color: readingMode === m.id ? colors.onAccentText : colors.inkBold,
                        borderRadius: `${tokens.pillRadiusPx}px`,
                      }}
                    >
                      {m.icon}
                      <span>{m.label}</span>
                    </button>
                  ))}
                </div>

                {/* Zoom Presets */}
                <div className="flex flex-wrap items-center gap-1">
                  <span className="font-extrabold pr-1" style={{ color: colors.inkMuted }}>Zoom:</span>
                  {(
                    [
                      { id: 'FIT_WIDTH' as const, label: 'Fit Width' },
                      { id: 'FIT_PAGE' as const, label: 'Fit Page' },
                      { id: 'ACTUAL_100' as const, label: '100%' },
                    ]
                  ).map((zm) => (
                    <button
                      key={zm.id}
                      type="button"
                      onClick={() => void updateViewerPrefs((cur) => ({ ...cur, zoomMode: zm.id }))}
                      className="min-h-[34px] px-2.5 py-1 font-bold border"
                      style={{
                        backgroundColor: zoomMode === zm.id ? colors.tealLight : colors.surface,
                        borderColor: zoomMode === zm.id ? colors.teal : colors.border,
                        color: zoomMode === zm.id ? colors.tealDark : colors.inkBold,
                        borderRadius: `${tokens.pillRadiusPx}px`,
                      }}
                    >
                      {zm.label}
                    </button>
                  ))}
                  <button
                    type="button"
                    onClick={() => void updateViewerPrefs((cur) => ({ ...cur, zoomMode: 'FIT_WIDTH', zoomScale: 1.0 }))}
                    className="min-h-[34px] px-2 py-1 font-bold border"
                    style={{
                      backgroundColor: colors.surface,
                      borderColor: colors.border,
                      color: colors.inkMuted,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    Reset
                  </button>
                </div>

                {currentRot !== 0 && (
                  <button
                    type="button"
                    onClick={() => handleRotatePage(currentPage, true)}
                    className="min-h-[34px] px-2.5 py-1 font-bold border"
                    style={{
                      backgroundColor: colors.surface,
                      borderColor: colors.amber,
                      color: colors.amber,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    Reset Rotation ({currentRot}°)
                  </button>
                )}
              </div>

              {/* Appearance & Brightness / Contrast / Ruler */}
              <div className="flex flex-wrap items-center justify-between gap-3 pt-2 border-t" style={{ borderColor: colors.borderLight }}>
                <div className="flex flex-wrap items-center gap-1">
                  <span className="font-extrabold pr-1" style={{ color: colors.inkMuted }}>Appearance:</span>
                  {(['LIGHT', 'DARK', 'SEPIA', 'PAPER'] as const).map((ap) => (
                    <button
                      key={ap}
                      type="button"
                      onClick={() => void updateViewerPrefs((cur) => ({ ...cur, readingAppearance: ap }))}
                      className="min-h-[34px] px-2.5 py-1 font-bold border"
                      style={{
                        backgroundColor: readingAppearance === ap ? colors.teal : colors.surface,
                        borderColor: readingAppearance === ap ? colors.teal : colors.border,
                        color: readingAppearance === ap ? colors.onAccentText : colors.inkBold,
                        borderRadius: `${tokens.pillRadiusPx}px`,
                      }}
                    >
                      {ap[0] + ap.slice(1).toLowerCase()}
                    </button>
                  ))}
                </div>

                <div className="flex flex-wrap items-center gap-3">
                  <label className="flex items-center gap-1.5 font-semibold" style={{ color: colors.inkBold }}>
                    <span>Bright</span>
                    <input
                      type="range"
                      min={0.65}
                      max={1.4}
                      step={0.05}
                      value={brightness}
                      onChange={(e) =>
                        void updateViewerPrefs((cur) => ({
                          ...cur,
                          brightness: Number(e.target.value),
                        }))
                      }
                    />
                  </label>
                  <label className="flex items-center gap-1.5 font-semibold" style={{ color: colors.inkBold }}>
                    <span>Contrast</span>
                    <input
                      type="range"
                      min={0.65}
                      max={1.4}
                      step={0.05}
                      value={contrast}
                      onChange={(e) =>
                        void updateViewerPrefs((cur) => ({
                          ...cur,
                          contrast: Number(e.target.value),
                        }))
                      }
                    />
                  </label>

                  <button
                    type="button"
                    onClick={() =>
                      void updateViewerPrefs((cur) => ({
                        ...cur,
                        readingRuler: {
                          ...(cur.readingRuler || { yNorm: 0.42, heightNorm: 0.08, opacity: 0.24, enabled: false }),
                          enabled: !(cur.readingRuler?.enabled ?? false),
                        },
                      }))
                    }
                    className="min-h-[34px] px-2.5 py-1 font-bold border flex items-center gap-1"
                    style={{
                      backgroundColor: readingRuler.enabled ? colors.tealLight : colors.surface,
                      borderColor: readingRuler.enabled ? colors.teal : colors.border,
                      color: readingRuler.enabled ? colors.tealDark : colors.inkBold,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    <Ruler className="w-3.5 h-3.5" />
                    <span>Reading Ruler</span>
                  </button>
                </div>
              </div>
            </div>
      )}

      {/* Collapsible Cancellable In-Doc Search Panel */}
      {!isPresentationMode && showSearchPanel && (
        <div
          className="space-y-2.5"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <div className="flex flex-wrap items-center gap-2">
            <div className="relative flex-1 min-w-[200px]">
              <Search className="w-3.5 h-3.5 absolute left-3 top-3" style={{ color: colors.muted }} />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') {
                    e.preventDefault();
                    void handleRunSearch();
                  }
                }}
                placeholder="Search PDF text and sticky notes..."
                className="w-full min-h-[40px] pl-8 pr-8 py-1.5 text-xs border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              />
              {searchQuery && (
                <button
                  type="button"
                  onClick={() => {
                    cancelActiveSearch();
                    setSearchQuery('');
                    setSearchResults([]);
                    setSearchProgress(null);
                  }}
                  className="absolute right-1 top-1 min-w-[32px] min-h-[32px] flex items-center justify-center"
                  aria-label="Clear search query"
                >
                  <X className="w-3.5 h-3.5" style={{ color: colors.muted }} />
                </button>
              )}
            </div>
            {searching ? (
              <button
                type="button"
                onClick={cancelActiveSearch}
                className="min-h-[40px] px-3.5 py-1.5 text-xs font-extrabold border"
                style={{
                  backgroundColor: colors.redLight,
                  borderColor: colors.red,
                  color: colors.red,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Stop Scan
              </button>
            ) : (
              <button
                type="button"
                onClick={() => void handleRunSearch()}
                disabled={!searchQuery.trim()}
                className="min-h-[40px] px-4 py-1.5 text-xs font-extrabold disabled:opacity-50"
                style={{
                  backgroundColor: colors.teal,
                  color: colors.onAccentText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Find
              </button>
            )}
          </div>

          {searchProgress && (
            <div className="space-y-1">
              <div className="flex items-center justify-between text-[0.6875rem] font-semibold" style={{ color: colors.muted }}>
                <span>
                  {searching
                    ? `Scanning page ${searchProgress.scanned} / ${searchProgress.total}...`
                    : `Scanned ${searchProgress.total} ${searchProgress.total === 1 ? 'page' : 'pages'} • ${searchResults.length} match(es)`}
                </span>
              </div>
              {searching && (
                <div className="w-full h-1.5 rounded-full overflow-hidden" style={{ backgroundColor: colors.surfaceVariant }}>
                  <div
                    className="h-full transition-all"
                    style={{
                      width: `${Math.round((searchProgress.scanned / Math.max(1, searchProgress.total)) * 100)}%`,
                      backgroundColor: colors.teal,
                    }}
                  />
                </div>
              )}
            </div>
          )}

          {searchResults.length > 0 && (
            <div className="max-h-48 overflow-y-auto space-y-1.5 pr-1">
              {searchResults.map((hit, idx) => (
                <button
                  key={`${hit.pageNumber}-${hit.source}-${idx}`}
                  type="button"
                  onClick={() => goToPage(hit.pageNumber, { recordJumpHistory: true })}
                  className="w-full text-left p-2.5 border flex items-start justify-between gap-2 transition"
                  style={{
                    backgroundColor: hit.pageNumber === currentPage ? colors.tealLight : colors.surfaceVariant,
                    borderColor: hit.pageNumber === currentPage ? colors.teal : colors.border,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <div className="min-w-0 space-y-0.5">
                    <div className="flex items-center gap-1.5 text-[0.6875rem] font-extrabold">
                      <span
                        className="px-1.5 py-0.5 rounded text-[0.625rem]"
                        style={{
                          backgroundColor: hit.source === 'Note' ? colors.amberLight : colors.surface,
                          color: hit.source === 'Note' ? colors.amber : colors.tealDark,
                        }}
                      >
                        {hit.source}
                      </span>
                      <span style={{ color: colors.inkBold }}>Page {hit.pageNumber + 1}</span>
                    </div>
                    <div className="text-xs line-clamp-2" style={{ color: colors.ink }}>
                      {hit.snippet}
                    </div>
                  </div>
                </button>
              ))}
            </div>
          )}
        </div>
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
                <button
                  type="button"
                  onClick={() => setShowLayerPanel(false)}
                  className="min-w-[32px] min-h-[32px] flex items-center justify-center"
                  aria-label="Close layers panel"
                >
                  <X className="w-4 h-4" style={{ color: colors.muted }} />
                </button>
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

      {/* Workspace Split: Collapsible Nav Drawer + Reader Stage (+ Optional Split Pane) */}
      <div className="relative flex gap-3 items-stretch">
        {!isPresentationMode && (
          <PdfStudioNavDrawer
            isOpen={showNavDrawer}
            onClose={() => setShowNavDrawer(false)}
            document={activeDoc}
            docBytes={docBytes}
            pdfHandle={pdfHandleRef.current}
            thumbCache={thumbCacheRef.current}
            currentPage={currentPage}
            bookmarks={normalizedBookmarks}
            embeddedOutline={embeddedOutline}
            customOutline={viewerPrefs.customOutline || []}
            annotationsByPage={annotationsByPage}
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
            onAddCustomOutline={(title, pageNumber) => {
              const newNode: DocumentOutlineNode = {
                id: `custom_toc_${Date.now()}`,
                title,
                pageNumber,
                level: 0,
                isCustom: true,
                children: [],
              };
              void updateViewerPrefs((cur) => ({
                ...cur,
                customOutline: [...(cur.customOutline || []), newNode],
              }));
            }}
            onRenameCustomOutline={(nodeId, nextTitle) => {
              const clean = nextTitle.trim();
              if (!clean) return;
              void updateViewerPrefs((cur) => ({
                ...cur,
                customOutline: (cur.customOutline || []).map((n) =>
                  n.id === nodeId ? { ...n, title: clean } : n
                ),
              }));
            }}
            onDeleteCustomOutline={(nodeId) => {
              void updateViewerPrefs((cur) => ({
                ...cur,
                customOutline: (cur.customOutline || []).filter((n) => n.id !== nodeId),
              }));
            }}
            onOpenAnnotationsFilter={() => setShowLayerPanel(true)}
            onOpenSearchPanel={() => setShowSearchPanel(true)}
            requestedTab={requestedDrawerTab}
            onClearRequestedTab={() => setRequestedDrawerTab(null)}
          />
        )}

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
          <div
            ref={scrollContainerRef}
            onScroll={handleStageScroll}
            onWheel={(e) => {
              if (e.ctrlKey || e.metaKey) {
                e.preventDefault();
                const delta = e.deltaY < 0 ? 0.15 : -0.15;
                applyFocalZoom(effectiveZoomScale + delta, e.clientX, e.clientY);
              }
            }}
            className={`border overflow-auto p-3 sm:p-5 flex justify-center items-start ${
              isPresentationMode ? 'min-h-[85dvh] max-h-[90dvh]' : 'min-h-[480px] max-h-[76dvh]'
            } ${appearancePalette.stageBgClass}`}
            style={{
              borderColor: colors.border,
              borderRadius: `${tokens.cardRadiusPx}px`,
            }}
          >
            {renderError ? (
              <div className="max-w-md my-10 p-5 border text-center space-y-2" style={resolveCardSurfaceCss(colors, tokens)}>
                <ShieldAlert className="w-7 h-7 mx-auto" style={{ color: colors.red }} />
                <div className="text-sm font-black" style={{ color: colors.inkBold }}>
                  Cannot Render Document
                </div>
                <p className="text-xs" style={{ color: colors.muted }}>
                  {renderError}
                </p>
                <button
                  type="button"
                  onClick={closeActiveDocument}
                  className="min-h-[40px] px-4 py-1.5 text-xs font-extrabold"
                  style={{
                    backgroundColor: colors.teal,
                    color: colors.onAccentText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  Back to Studio Library
                </button>
              </div>
            ) : renderingPage && !renderedPages[currentPage] ? (
              <div className="py-20 text-xs font-bold" style={{ color: colors.muted }}>
                Rendering page {currentPage + 1}...
              </div>
            ) : readingMode === 'CONTINUOUS' ? (
              <div className="flex flex-col items-center gap-4">
                {Array.from({ length: activeDoc.pageCount }, (_, pIdx) => (
                  <div
                    key={pIdx}
                    data-page-idx={pIdx}
                    ref={(el) => {
                      if (el) pageSlotRefs.current.set(pIdx, el);
                      else pageSlotRefs.current.delete(pIdx);
                    }}
                    className="flex flex-col items-center gap-1"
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
              className="absolute left-2 right-2 cursor-ns-resize border-y-2 border-teal-500/80 shadow-sm flex items-center justify-end px-2"
              style={{
                top: `${readingRuler.yNorm * 100}%`,
                height: `${Math.max(4, readingRuler.heightNorm * 100)}%`,
                backgroundColor: `rgba(20, 184, 166, ${readingRuler.opacity})`,
                touchAction: 'none',
              }}
            >
              <span className="rounded bg-teal-700/85 px-1.5 py-0.5 text-[9px] font-bold text-white pointer-events-none">
                Reading Ruler ↕
              </span>
            </div>
          )}

          {/* Movable, Left/Right-dockable, Collapsible Floating Annotation Toolbar */}
          {effectiveChromeVisible && (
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
              isDockedLeft={workspacePolicyPrefs.quickActionConfig.floatingToolbarLeft}
              isCollapsed={workspacePolicyPrefs.quickActionConfig.floatingToolbarCollapsed}
              onToggleDockedSide={() => {
                touchImmersiveChrome();
                workspaceSessions.updateQuickActionConfig({
                  ...workspacePolicyPrefs.quickActionConfig,
                  floatingToolbarLeft: !workspacePolicyPrefs.quickActionConfig.floatingToolbarLeft,
                });
              }}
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
              }}
              onSelectStrokeWidth={(w) => {
                touchImmersiveChrome();
                setStrokeWidthNorm(w);
              }}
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
            />
          )}

          {/* Conflict-free Immersive Reveal / Exit Distraction-Free Floating Pill */}
          {!isPresentationMode && !effectiveChromeVisible && (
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
              className="absolute top-3 right-3 z-30 min-h-[42px] px-3 py-1.5 flex items-center gap-1.5 border text-xs font-extrabold shadow-xl"
              style={{
                backgroundColor: colors.navyBanner,
                borderColor: colors.teal,
                color: colors.navyBannerText,
                borderRadius: `${tokens.pillRadiusPx}px`,
              }}
            >
              <span>{workspaceVisibility === 'IMMERSIVE' ? 'Controls' : 'Exit Focus'}</span>
            </button>
          )}

          {/* Floating Presentation Controls */}
          {isPresentationMode && (
            <div className="fixed bottom-5 left-1/2 -translate-x-1/2 z-50 flex items-center gap-2 rounded-full border border-slate-700 bg-slate-900/90 px-4 py-2 text-xs text-white shadow-2xl">
              <button
                type="button"
                disabled={currentPage <= 0}
                onClick={handleStepPrevPage}
                className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-full hover:bg-slate-800 disabled:opacity-35"
                aria-label="Previous slide"
              >
                <ChevronLeft className="h-4 w-4" />
              </button>
              <span className="font-extrabold tabular-nums px-1">
                {currentPage + 1} / {activeDoc.pageCount}
              </span>
              <button
                type="button"
                disabled={currentPage >= activeDoc.pageCount - 1}
                onClick={handleStepNextPage}
                className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-full hover:bg-slate-800 disabled:opacity-35"
                aria-label="Next slide"
              >
                <ChevronRight className="h-4 w-4" />
              </button>
              <div className="h-4 w-px bg-slate-700 mx-1" />
              <button
                type="button"
                onClick={() => setIsPresentationMode(false)}
                className="min-h-[36px] flex items-center gap-1 rounded-full bg-teal-600 px-3 font-bold text-white hover:bg-teal-500"
              >
                <Minimize2 className="h-3.5 w-3.5" />
                <span>Exit</span>
              </button>
            </div>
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
                    <PdfStudioSecondarySplitPane
                      session={secSess}
                      document={secDoc}
                      renderCache={renderCacheRef.current}
                      activeTool={activeTool}
                      shapeVariant={shapeVariant}
                      highlightVariant={highlightVariant}
                      activeColorHex={activeColorHex}
                      strokeWidthNorm={strokeWidthNorm}
                      annotationSyncVersion={secondaryAnnotationSyncVersion}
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
                    />
                  );
                }
                return (
                  <PdfStudioQuickNotesSplitPane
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
                );
              })()}
            </div>
          </>
        )}
        </div>
      </div>

      {/* Bottom Page Scrubber with First / Prev / Next / Last */}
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
            isSplitActive={workspacePolicyPrefs.splitDirection !== 'NONE'}
            isCoverActive={viewerPrefs.coverSheet.enabled || showCoverPanel}
            openTabsCount={workspaceSessions.openSessions.length}
            onAction={handleQuickAction}
          />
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
      <PdfStudioSettingsModal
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
        onResetMonthlyQuota={() => {
          const reset = resetMonthlyQuotaUsage();
          setQuotaState(reset);
          onNotify?.('Reset monthly import quota usage');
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

      {/* Named Bookmark Manager Modal */}
      {showBookmarkModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
          onClick={() => setShowBookmarkModal(false)}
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
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-black flex items-center gap-1.5" style={{ color: colors.inkBold }}>
                <Bookmark className="w-4 h-4" style={{ color: colors.amber }} />
                <span>Named Bookmark • Page {currentPage + 1}</span>
              </h3>
              <button
                type="button"
                onClick={() => setShowBookmarkModal(false)}
                className="min-w-[36px] min-h-[36px] flex items-center justify-center"
                aria-label="Close bookmark dialog"
              >
                <X className="w-4 h-4" style={{ color: colors.muted }} />
              </button>
            </div>
            <div className="space-y-2">
              <label className="block text-xs font-bold" style={{ color: colors.inkMuted }}>
                Bookmark Label
              </label>
              <input
                type="text"
                autoFocus
                value={bookmarkLabelDraft}
                onChange={(e) => setBookmarkLabelDraft(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') {
                    e.preventDefault();
                    handleSaveNamedBookmark();
                  }
                }}
                placeholder={`Page ${currentPage + 1}`}
                className="w-full min-h-[42px] px-3 py-1.5 text-xs border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              />
            </div>

            {normalizedBookmarks.length > 0 && (
              <div className="space-y-1.5 pt-1 border-t" style={{ borderColor: colors.borderLight }}>
                <div className="text-[0.6875rem] font-bold" style={{ color: colors.inkMuted }}>
                  All Saved Bookmarks ({normalizedBookmarks.length})
                </div>
                <div className="max-h-36 overflow-y-auto space-y-1">
                  {normalizedBookmarks.map((bm) => (
                    <div
                      key={bm.page}
                      className="flex items-center justify-between gap-2 px-2.5 py-1.5 border text-xs"
                      style={{
                        backgroundColor: bm.page === currentPage ? colors.tealLight : colors.surfaceVariant,
                        borderColor: colors.border,
                        borderRadius: `${tokens.controlRadiusPx}px`,
                      }}
                    >
                      <button
                        type="button"
                        onClick={() => {
                          goToPage(bm.page, { recordJumpHistory: true });
                          setShowBookmarkModal(false);
                        }}
                        className="flex-1 text-left font-bold truncate"
                        style={{ color: colors.inkBold }}
                      >
                        p.{bm.page + 1} — {bm.label}
                      </button>
                      <button
                        type="button"
                        onClick={() => handleRemoveBookmarkPage(bm.page)}
                        className="min-w-[28px] min-h-[28px] flex items-center justify-center"
                        aria-label={`Remove bookmark on page ${bm.page + 1}`}
                      >
                        <Trash2 className="w-3.5 h-3.5" style={{ color: colors.red }} />
                      </button>
                    </div>
                  ))}
                </div>
              </div>
            )}

            <div className="flex justify-between gap-2 pt-1">
              {currentBookmarkEntry ? (
                <button
                  type="button"
                  onClick={() => handleRemoveBookmarkPage(currentPage)}
                  className="min-h-[40px] px-3 py-1.5 text-xs font-bold border"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.red,
                    color: colors.red,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  Remove
                </button>
              ) : (
                <span />
              )}
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setShowBookmarkModal(false)}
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
                  onClick={handleSaveNamedBookmark}
                  className="min-h-[40px] px-4 py-1.5 text-xs font-extrabold"
                  style={{
                    backgroundColor: colors.teal,
                    color: colors.onAccentText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  {currentBookmarkEntry ? 'Update' : 'Save Bookmark'}
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Non-Blocking OCR-to-MCQ Crop Bridge Modal */}
      {ocrBridgeState && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.6)' }}
          onClick={() => setOcrBridgeState(null)}
        >
          <div
            role="dialog"
            aria-modal="true"
            className="w-full max-w-lg p-4 border space-y-3 shadow-2xl max-h-[90dvh] overflow-y-auto"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-black flex items-center gap-1.5" style={{ color: colors.inkBold }}>
                <Crop className="w-4 h-4" style={{ color: colors.teal }} />
                <span>OCR-to-MCQ Bridge • Page {ocrBridgeState.pageNumber + 1}</span>
              </h3>
              <button
                type="button"
                onClick={() => setOcrBridgeState(null)}
                className="min-w-[36px] min-h-[36px] flex items-center justify-center"
                aria-label="Close OCR bridge dialog"
              >
                <X className="w-4 h-4" style={{ color: colors.muted }} />
              </button>
            </div>

            {ocrBridgeState.previewDataUrl && (
              <div
                className="border p-2 flex justify-center max-h-40 overflow-hidden"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <img
                  src={ocrBridgeState.previewDataUrl}
                  alt="Cropped study region"
                  className="max-h-36 object-contain"
                />
              </div>
            )}

            <div className="space-y-1.5">
              <label className="block text-xs font-bold" style={{ color: colors.inkMuted }}>
                {ocrBridgeState.extracting
                  ? 'Extracting local PDF region text...'
                  : ocrBridgeState.isPdf
                  ? 'Extracted & Editable Question Text'
                  : 'Review or Type Question Text from Cropped Image'}
              </label>
              <textarea
                rows={7}
                value={ocrBridgeState.text}
                disabled={ocrBridgeState.extracting}
                onChange={(e) =>
                  setOcrBridgeState((prev) => (prev ? { ...prev, text: e.target.value } : null))
                }
                placeholder={
                  ocrBridgeState.isPdf
                    ? 'No selectable text detected in scanned PDF crop — paste or transcribe MCQ lines here.'
                    : 'Transcribe or paste MCQ stem and options (A/B/C/D) from the cropped image...'
                }
                className="w-full p-2.5 text-xs font-mono border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              />
            </div>

            <div className="flex flex-wrap justify-end gap-2 pt-1">
              <button
                type="button"
                onClick={() => setOcrBridgeState(null)}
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
              {currentPaper && onAppendOcrTextToCurrentPaper && (
                <button
                  type="button"
                  disabled={ocrBridgeState.extracting || !ocrBridgeState.text.trim()}
                  onClick={() => {
                    const txt = ocrBridgeState.text.trim();
                    setOcrBridgeState(null);
                    onAppendOcrTextToCurrentPaper(txt);
                  }}
                  className="min-h-[40px] px-3.5 py-1.5 text-xs font-extrabold border flex items-center gap-1.5 disabled:opacity-50"
                  style={{
                    backgroundColor: colors.tealLight,
                    borderColor: colors.teal,
                    color: colors.tealDark,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                  title={`Append directly to ${currentPaper.metadata.title}`}
                >
                  <FilePlus2 className="w-3.5 h-3.5" />
                  <span>Append to Current Paper</span>
                </button>
              )}
              {onSendOcrTextToCreator && (
                <button
                  type="button"
                  disabled={ocrBridgeState.extracting || !ocrBridgeState.text.trim()}
                  onClick={() => {
                    const txt = ocrBridgeState.text.trim();
                    setOcrBridgeState(null);
                    onSendOcrTextToCreator(txt);
                  }}
                  className="min-h-[40px] px-4 py-1.5 text-xs font-extrabold flex items-center gap-1.5 disabled:opacity-50"
                  style={{
                    backgroundColor: colors.teal,
                    color: colors.onAccentText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Sparkles className="w-3.5 h-3.5" />
                  <span>Send to MCQ Creator</span>
                </button>
              )}
            </div>
          </div>
        </div>
      )}

      {/* Chunk 2C: Searchable Tab Manager & Context Action Modals */}
      <PdfStudioTabManagerModal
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

      <PdfStudioWorkspacePresetsModal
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

      <PdfStudioMissingPresetRelinkModal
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

      <PdfStudioSplitNarrowWarningModal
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

      <PdfStudioRenameTabModal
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

      <PdfStudioColorTagModal
        target={colorTagTargetSession}
        onSelectColor={(sid, hex) => {
          workspaceSessions.setTabColorTag(sid, hex);
          setColorTagTargetSession(null);
        }}
        onClose={() => setColorTagTargetSession(null)}
      />

      <PdfStudioMoveGroupModal
        target={moveGroupTargetSession}
        tabGroups={workspaceSessions.tabGroups}
        onMoveToGroup={(sid, grpId) => {
          void workspaceSessions.moveSessionsToGroup([sid], grpId);
          setMoveGroupTargetSession(null);
        }}
        onCreateGroup={(name) => void workspaceSessions.createTabGroup(name)}
        onClose={() => setMoveGroupTargetSession(null)}
      />

      <PdfStudioDocInfoModal
        doc={infoTargetDoc}
        onClose={() => setInfoTargetDoc(null)}
      />

      <PdfStudioPendingCloseModal
        prompt={workspaceSessions.pendingClosePrompt}
        onConfirmClose={workspaceSessions.confirmPendingClose}
        onDismiss={workspaceSessions.dismissPendingClose}
      />
    </div>
  );
};

export default PdfStudioTab;
