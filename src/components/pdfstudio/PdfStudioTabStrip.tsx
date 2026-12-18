import React, { useEffect, useRef, useState } from 'react';
import {
  ArrowLeft,
  BookOpen,
  ChevronDown,
  Columns2,
  Copy,
  EyeOff,
  FileUp,
  FolderOpen,
  FolderPlus,
  Grip,
  History,
  Info,
  Layers,
  LayoutGrid,
  Lock,
  LockOpen,
  Mic,
  PanelRight,
  Pencil,
  Pin,
  PinOff,
  Plus,
  Redo2,
  RotateCcw,
  SlidersHorizontal,
  Tag,
  Type,
  Undo2,
  Upload,
  X,
} from 'lucide-react';
import {
  toggleHideDrawnAnnotations,
  nextReaderModeCycleStep,
  type DocumentSession,
  type PdfAnnotationInteractionMode,
  type PdfResponsiveWorkspaceMetrics,
  type StudyDocumentRecord,
  type TabGroup,
  type WorkspaceVisibility,
} from '../../types/studyDocs';
import { resolveTabDisplayTitle } from '../../utils/pdfWorkspaceSessions';
import { useTheme } from '../../theme/ThemeProvider';

function hexToRgba(hex: string, alpha: number): string {
  const clean = hex.replace('#', '').trim();
  const full =
    clean.length === 3
      ? clean
          .split('')
          .map((ch) => ch + ch)
          .join('')
      : clean;
  if (full.length !== 6) return `rgba(245, 183, 49, ${alpha})`;
  const r = parseInt(full.slice(0, 2), 16);
  const g = parseInt(full.slice(2, 4), 16);
  const b = parseInt(full.slice(4, 6), 16);
  if (![r, g, b].every(Number.isFinite)) return `rgba(245, 183, 49, ${alpha})`;
  return `rgba(${r}, ${g}, ${b}, ${alpha})`;
}

export const PDF_TAB_COLOR_PRESETS: Array<{ hex: string; label: string }> = [
  { hex: '', label: 'Default' },
  { hex: '#0F766E', label: 'Teal' },
  { hex: '#2563EB', label: 'Blue' },
  { hex: '#7C3AED', label: 'Violet' },
  { hex: '#D97706', label: 'Amber' },
  { hex: '#DC2626', label: 'Crimson' },
  { hex: '#059669', label: 'Emerald' },
];

export interface PdfTabContextActions {
  onActivateTab: (sessionId: string) => void;
  onCloseTab: (sessionId: string) => void;
  onCloseOthers: (sessionId: string) => void;
  onCloseToRight: (sessionId: string) => void;
  onCloseUnpinned: () => void;
  onCloseAll: () => void;
  onReopenLastClosed: () => void;
  onTogglePin: (sessionId: string) => void;
  onToggleLock: (sessionId: string) => void;
  onDuplicateTab: (sessionId: string) => void;
  onRequestRenameLabel: (session: DocumentSession) => void;
  onRequestColorTag: (session: DocumentSession) => void;
  onRequestMoveToGroup: (session: DocumentSession) => void;
  onOpenInSplitScreen: (session: DocumentSession) => void;
  onShowDocumentInfo: (doc: StudyDocumentRecord) => void;
}

export const PdfTabContextMenu: React.FC<{
  session: DocumentSession;
  doc?: StudyDocumentRecord;
  closedSessionsCount: number;
  actions: PdfTabContextActions;
  onCloseMenu: () => void;
}> = ({ session, doc, closedSessionsCount, actions, onCloseMenu }) => {
  const { colors, tokens } = useTheme();
  const displayTitle = resolveTabDisplayTitle(session, doc);

  const run = (fn: () => void) => {
    onCloseMenu();
    fn();
  };

  return (
    <div
      role="menu"
      aria-label={`Tab actions for ${displayTitle}`}
      className="absolute right-0 top-full mt-1 z-50 w-60 py-1.5 border shadow-2xl text-xs"
      style={{
        backgroundColor: colors.surface,
        borderColor: colors.border,
        borderRadius: `${tokens.cardRadiusPx}px`,
        color: colors.inkBold,
      }}
      onClick={(e) => e.stopPropagation()}
    >
      <div
        className="px-3 py-1.5 border-b text-[11px] font-black truncate"
        style={{ borderColor: colors.borderLight, color: colors.tealDark }}
      >
        {displayTitle}
      </div>

      <MenuItem
        icon={<Layers className="w-3.5 h-3.5" />}
        label="Activate Tab"
        onClick={() => run(() => actions.onActivateTab(session.sessionId))}
      />
      <MenuItem
        icon={session.isPinned ? <PinOff className="w-3.5 h-3.5" /> : <Pin className="w-3.5 h-3.5" />}
        label={session.isPinned ? 'Unpin Tab' : 'Pin Tab'}
        onClick={() => run(() => actions.onTogglePin(session.sessionId))}
      />
      <MenuItem
        icon={session.isLocked ? <LockOpen className="w-3.5 h-3.5" /> : <Lock className="w-3.5 h-3.5" />}
        label={session.isLocked ? 'Unlock Tab' : 'Lock Tab'}
        onClick={() => run(() => actions.onToggleLock(session.sessionId))}
      />
      <MenuItem
        icon={<Type className="w-3.5 h-3.5" />}
        label="Rename Tab Label"
        onClick={() => run(() => actions.onRequestRenameLabel(session))}
      />
      <MenuItem
        icon={<Tag className="w-3.5 h-3.5" />}
        label="Color Tag"
        onClick={() => run(() => actions.onRequestColorTag(session))}
      />
      <MenuItem
        icon={<Copy className="w-3.5 h-3.5" />}
        label="Duplicate View"
        onClick={() => run(() => actions.onDuplicateTab(session.sessionId))}
      />
      <MenuItem
        icon={<FolderPlus className="w-3.5 h-3.5" />}
        label="Move to Group"
        onClick={() => run(() => actions.onRequestMoveToGroup(session))}
      />
      <MenuItem
        icon={<Columns2 className="w-3.5 h-3.5" />}
        label="Open in Split Screen"
        onClick={() => run(() => actions.onOpenInSplitScreen(session))}
      />
      {doc && (
        <MenuItem
          icon={<Info className="w-3.5 h-3.5" />}
          label="Document Info"
          onClick={() => run(() => actions.onShowDocumentInfo(doc))}
        />
      )}
      {closedSessionsCount > 0 && (
        <MenuItem
          icon={<RotateCcw className="w-3.5 h-3.5" />}
          label="Reopen Last Closed"
          onClick={() => run(() => actions.onReopenLastClosed())}
        />
      )}

      <div className="my-1 border-t" style={{ borderColor: colors.borderLight }} />

      <MenuItem
        icon={<X className="w-3.5 h-3.5" style={{ color: colors.red }} />}
        label="Close Current"
        danger
        onClick={() => run(() => actions.onCloseTab(session.sessionId))}
      />
      <MenuItem
        icon={<X className="w-3.5 h-3.5" />}
        label="Close Others"
        onClick={() => run(() => actions.onCloseOthers(session.sessionId))}
      />
      <MenuItem
        icon={<X className="w-3.5 h-3.5" />}
        label="Close to Right"
        onClick={() => run(() => actions.onCloseToRight(session.sessionId))}
      />
      <MenuItem
        icon={<X className="w-3.5 h-3.5" />}
        label="Close Unpinned"
        onClick={() => run(() => actions.onCloseUnpinned())}
      />
      <MenuItem
        icon={<X className="w-3.5 h-3.5" style={{ color: colors.red }} />}
        label="Close All"
        danger
        onClick={() => run(() => actions.onCloseAll())}
      />
    </div>
  );
};

const MenuItem: React.FC<{
  icon: React.ReactNode;
  label: string;
  danger?: boolean;
  onClick: () => void;
}> = ({ icon, label, danger = false, onClick }) => {
  const { colors } = useTheme();
  return (
    <button
      type="button"
      role="menuitem"
      onClick={onClick}
      className="w-full px-3 py-2 flex items-center gap-2 text-left text-xs font-semibold hover:opacity-85 transition"
      style={{ color: danger ? colors.red : colors.inkBold }}
    >
      <span className="shrink-0">{icon}</span>
      <span className="truncate">{label}</span>
    </button>
  );
};

interface PdfStudioTopCommandBarProps {
  document: StudyDocumentRecord;
  activeSession: DocumentSession | null;
  openTabCount: number;
  closedSessionsCount: number;
  currentPage: number;
  isCurrentBookmarked: boolean;
  showNavDrawer: boolean;
  showViewPanel: boolean;
  showSearchPanel: boolean;
  exportProgress: string | null;
  isSplitActive: boolean;
  metrics: PdfResponsiveWorkspaceMetrics;
  onBackToLibrary: () => void;
  onToggleNavDrawer: () => void;
  onOpenDirectJump: () => void;
  onToggleSearch: () => void;
  onToggleBookmarkDialog: () => void;
  onOpenTabManager: () => void;
  onAddFromLibrary: () => void;
  onImportFromDevice: () => void;
  onOpenRecentHistory: () => void;
  onDuplicateCurrentView: () => void;
  onReopenLastClosedTab: () => void;
  onToggleViewPanel: () => void;
  onEnterPresentationMode: () => void;
  onToggleSplitScreen: () => void;
  onOpenGroupsAndPresets: () => void;
  onShowDocumentInfo: () => void;
  onExportAnnotatedPdf: () => void;
  onExportAnnotatedPng?: () => void;
  workspaceVisibility?: WorkspaceVisibility;
  onSetWorkspaceVisibility?: (visibility: WorkspaceVisibility) => void;
  onOpenSettings: () => void;
  isAnnotationActive?: boolean;
  onOpenPageOverview?: () => void;
  onToggleQuickAnnotation?: () => void;
  drawerButtonRef?: React.RefObject<HTMLButtonElement>;
  interactionMode?: PdfAnnotationInteractionMode;
  onSetInteractionMode?: (mode: PdfAnnotationInteractionMode) => void;
  onCycleReadingMode?: () => void;
  onToggleHideDrawnAnnotations?: () => void;
  tabBarHidden?: boolean;
  onToggleTabBarHidden?: () => void;
  onOpenTabSwitcher?: () => void;
  onOpenAudioRecorder?: () => void;
  isRecordingAudio?: boolean;
  recordingElapsedSec?: number;
  audioClipsCount?: number;
  isBrowserFullscreen?: boolean;
  canToggleBrowserFullscreen?: boolean;
  onToggleBrowserFullscreen?: () => void;
  onToggleChromeCollapsed?: () => void;
  canUndo?: boolean;
  canRedo?: boolean;
  onUndo?: () => void;
  onRedo?: () => void;
  onToggleMoreDrawer?: () => void;
}

// [DEPRECATED 2026-12-14] Reason: Replaced 4-icon bar with Flexcil dark 9-icon command bar matching Screenshot_20261214_012834_936a5dfc.jpg. Restore if: 4-icon bar is requested.
export const PdfStudioTopCommandBar: React.FC<PdfStudioTopCommandBarProps> = ({
  showNavDrawer,
  showViewPanel,
  exportProgress,
  isSplitActive,
  drawerButtonRef,
  onBackToLibrary,
  onToggleNavDrawer,
  onOpenPageOverview,
  onToggleViewPanel,
  onExportAnnotatedPdf,
  onToggleMoreDrawer,
  interactionMode = 'READING_ANNOTATION',
  onSetInteractionMode,
  onCycleReadingMode,
  onToggleHideDrawnAnnotations,
  tabBarHidden = false,
  onOpenAudioRecorder,
  isRecordingAudio = false,
  recordingElapsedSec = 0,
  onToggleChromeCollapsed,
  canUndo = false,
  canRedo = false,
  onUndo,
  onRedo,
}) => {
  const longPressTimerRef = useRef<number | null>(null);
  const longPressFiredRef = useRef(false);

  const flexcilBarBg = '#1C1C1E';
  const flexcilBorder = '#2C2C2E';
  const flexcilAmber = '#F5B731';
  const flexcilPrimary = '#F5F5F7';
  const flexcilMuted = '#8E8E93';

  const clearLongPress = () => {
    if (longPressTimerRef.current !== null) {
      window.clearTimeout(longPressTimerRef.current);
      longPressTimerRef.current = null;
    }
  };

  const handleCycleMode = () => {
    if (onCycleReadingMode) {
      onCycleReadingMode();
    } else if (onSetInteractionMode) {
      const next = nextReaderModeCycleStep(tabBarHidden, interactionMode);
      onSetInteractionMode(next.interactionMode);
    }
  };

  const handleToggleHideNotes = () => {
    if (onToggleHideDrawnAnnotations) {
      onToggleHideDrawnAnnotations();
    } else if (onSetInteractionMode) {
      onSetInteractionMode(
        toggleHideDrawnAnnotations(interactionMode, 'READING_ANNOTATION')
      );
    }
  };

  const mm = String(Math.floor(recordingElapsedSec / 60)).padStart(2, '0');
  const ss = String(recordingElapsedSec % 60).padStart(2, '0');

  return (
    <div
      data-testid="pdf-top-command-bar"
      className="relative flex items-center justify-between px-1 h-[36px] min-h-[36px] border-b"
      style={{ backgroundColor: flexcilBarBg, borderColor: flexcilBorder }}
    >
      {/* Left Flexcil Cluster: Back, Overview Grid, Export, 9-dot Workspace Tools, Reading Mode, Undo/Redo */}
      <div className="flex items-center gap-0.5 min-w-0 overflow-x-auto no-scrollbar">
        <button
          type="button"
          data-testid="pdf-reader-back-btn"
          onClick={onBackToLibrary}
          aria-label="Back to Study Library"
          title="Back to Study Library"
          className="min-w-[40px] h-[36px] shrink-0 flex items-center justify-center rounded-lg hover:bg-white/5 transition"
          style={{ color: flexcilPrimary }}
        >
          <ArrowLeft className="w-[18px] h-[18px]" />
        </button>

        <button
          type="button"
          data-testid="pdf-page-overview-btn"
          onClick={onOpenPageOverview ?? onToggleNavDrawer}
          aria-label="Page overview"
          title="Page overview"
          className="min-w-[40px] h-[36px] shrink-0 flex items-center justify-center rounded-lg hover:bg-white/5 transition"
          style={{ color: flexcilPrimary }}
        >
          <LayoutGrid className="w-[18px] h-[18px]" />
        </button>

        <button
          type="button"
          data-testid="pdf-top-export-btn"
          onClick={onExportAnnotatedPdf}
          disabled={Boolean(exportProgress)}
          aria-label="Export annotated PDF"
          title="Export annotated PDF"
          className="min-w-[40px] h-[36px] shrink-0 flex items-center justify-center rounded-lg hover:bg-white/5 disabled:opacity-50 transition"
          style={{ color: exportProgress ? flexcilAmber : flexcilPrimary }}
        >
          <FileUp className="w-[18px] h-[18px]" />
        </button>

        {onToggleMoreDrawer && (
          <button
            type="button"
            data-testid="pdf-top-apps-btn"
            onClick={onToggleMoreDrawer}
            aria-label="Workspace tools and split screen"
            title="Workspace tools & split screen"
            className="min-w-[40px] h-[36px] shrink-0 flex items-center justify-center rounded-lg hover:bg-white/5 transition"
            style={{ color: isSplitActive ? flexcilAmber : flexcilPrimary }}
          >
            <Grip className="w-[18px] h-[18px]" />
          </button>
        )}

        {(onCycleReadingMode || onSetInteractionMode) && (
          <button
            type="button"
            data-testid="pdf-reading-mode-btn"
            onClick={() => {
              if (longPressFiredRef.current) {
                longPressFiredRef.current = false;
                return;
              }
              handleCycleMode();
            }}
            onContextMenu={(e) => {
              e.preventDefault();
              handleToggleHideNotes();
            }}
            onPointerDown={() => {
              longPressFiredRef.current = false;
              clearLongPress();
              longPressTimerRef.current = window.setTimeout(() => {
                longPressFiredRef.current = true;
                handleToggleHideNotes();
              }, 520);
            }}
            onPointerUp={clearLongPress}
            onPointerLeave={clearLongPress}
            onPointerCancel={clearLongPress}
            aria-label="Cycle reading mode; right-click or hold to hide drawn notes"
            title="Tap: Cycle Reading Mode • Right-click/Hold: Hide Drawn Notes"
            className="min-w-[40px] h-[36px] shrink-0 flex items-center justify-center rounded-lg hover:bg-white/5 transition"
            style={{
              color:
                interactionMode !== 'READING_ANNOTATION' ? flexcilAmber : flexcilPrimary,
            }}
          >
            {interactionMode === 'READING_ONLY_LOCKED' ? (
              <Lock className="w-[18px] h-[18px]" />
            ) : interactionMode === 'READING_HIDE_ANNOTATIONS' ? (
              <EyeOff className="w-[18px] h-[18px]" />
            ) : (
              <BookOpen className="w-[18px] h-[18px]" />
            )}
          </button>
        )}

        {onUndo && (
          <button
            type="button"
            data-testid="pdf-undo-btn"
            onClick={onUndo}
            disabled={!canUndo}
            aria-label="Undo last annotation"
            title="Undo last annotation"
            className="min-w-[40px] h-[36px] shrink-0 flex items-center justify-center rounded-lg hover:bg-white/5 disabled:opacity-35 disabled:cursor-not-allowed transition"
            style={{ color: flexcilPrimary }}
          >
            <Undo2 className="w-[18px] h-[18px]" />
          </button>
        )}

        {onRedo && canRedo && (
          <button
            type="button"
            data-testid="pdf-redo-btn"
            onClick={onRedo}
            aria-label="Redo annotation"
            title="Redo annotation"
            className="min-w-[40px] h-[36px] shrink-0 flex items-center justify-center rounded-lg hover:bg-white/5 transition"
            style={{ color: flexcilPrimary }}
          >
            <Redo2 className="w-[18px] h-[18px]" />
          </button>
        )}
      </div>

      {/* Right Flexcil Cluster: Mic (+ elapsed timer), Collapse, View Setting, Right Sidebar */}
      <div className="flex items-center gap-0.5 shrink-0">
        {onOpenAudioRecorder && (
          <button
            type="button"
            data-testid="pdf-audio-entry-btn"
            onClick={onOpenAudioRecorder}
            aria-label={
              isRecordingAudio
                ? `Audio recording in progress (${mm}:${ss})`
                : 'Document voice notes'
            }
            title="Document voice notes"
            className="relative min-w-[40px] h-[36px] flex flex-col items-center justify-center rounded-lg hover:bg-white/5 transition"
            style={{
              color: isRecordingAudio ? flexcilAmber : flexcilPrimary,
            }}
          >
            <Mic className="w-[17px] h-[17px]" />
            {isRecordingAudio && (
              <>
                <span
                  data-testid="pdf-audio-recording-dot"
                  className="absolute top-1.5 right-2 w-1.5 h-1.5 rounded-full bg-[#FF453A]"
                />
                <span className="text-[9px] font-bold leading-none mt-0.5 tabular-nums text-[#F5F5F7]">
                  {mm}:{ss}
                </span>
              </>
            )}
          </button>
        )}

        {onToggleChromeCollapsed && (
          <button
            type="button"
            data-testid="pdf-collapse-chrome-btn"
            onClick={onToggleChromeCollapsed}
            aria-label="Collapse reading toolbars"
            title="Collapse reading toolbars"
            className="min-w-[40px] h-[36px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
            style={{ color: flexcilMuted }}
          >
            <ChevronDown className="w-[19px] h-[19px]" />
          </button>
        )}

        <button
          type="button"
          data-testid="pdf-view-setting-btn"
          onClick={onToggleViewPanel}
          aria-label="View setting"
          title="View Setting"
          className="min-w-[40px] h-[36px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
          style={{ color: showViewPanel ? flexcilAmber : flexcilPrimary }}
        >
          <SlidersHorizontal className="w-[18px] h-[18px]" />
        </button>

        <button
          ref={drawerButtonRef}
          type="button"
          data-testid="pdf-nav-drawer-btn"
          onClick={onToggleNavDrawer}
          aria-label="Toggle document inspector sidebar"
          title="Document Inspector Sidebar"
          className="min-w-[40px] h-[36px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
          style={{ color: showNavDrawer ? flexcilAmber : flexcilPrimary }}
        >
          <PanelRight className="w-[18px] h-[18px]" />
        </button>
      </div>
    </div>
  );
};

interface PdfStudioDocumentTabStripProps {
  sessions: DocumentSession[];
  documentsById: Map<string, StudyDocumentRecord>;
  groupsById: Map<string, TabGroup>;
  activeSessionId: string | null;
  closedSessionsCount: number;
  metrics: PdfResponsiveWorkspaceMetrics;
  actions: PdfTabContextActions;
  onAddFromLibrary: () => void;
  onOpenTabManager?: () => void;
  onOpenTabSwitcher?: () => void;
  onImportFromDevice?: () => void;
  onOpenRecentHistory?: () => void;
  onDuplicateCurrentView?: () => void;
  onHideTabBar?: () => void;
}

export const PdfStudioDocumentTabStrip: React.FC<PdfStudioDocumentTabStripProps> = ({
  sessions,
  documentsById,
  activeSessionId,
  closedSessionsCount,
  actions,
  onAddFromLibrary,
  onOpenTabManager,
  onOpenTabSwitcher,
  onImportFromDevice,
  onOpenRecentHistory,
  onDuplicateCurrentView,
  onHideTabBar,
}) => {
  const { colors, tokens } = useTheme();
  const [contextMenuSessionId, setContextMenuSessionId] = useState<string | null>(null);
  const [showAddMenu, setShowAddMenu] = useState(false);
  const [canScrollLeft, setCanScrollLeft] = useState(false);
  const [canScrollRight, setCanScrollRight] = useState(false);
  const [swipeDrag, setSwipeDrag] = useState<{ sessionId: string; dy: number } | null>(null);

  const stripRef = useRef<HTMLDivElement | null>(null);
  const scrollRef = useRef<HTMLDivElement | null>(null);
  const activeTabRef = useRef<HTMLDivElement | null>(null);
  const tabLongPressRef = useRef<number | null>(null);
  const tabGestureRef = useRef<{
    sessionId: string;
    pointerId: number;
    startX: number;
    startY: number;
    verticalLocked: boolean;
    dy: number;
  } | null>(null);
  const suppressTabClickRef = useRef<string | null>(null);

  const stripBg = '#161618';
  const stripBorder = '#2C2C2E';
  const flexcilAmber = '#F5B731';
  const primaryText = '#F5F5F7';
  const mutedText = '#8E8E93';

  const clearTabLongPress = () => {
    if (tabLongPressRef.current !== null) {
      window.clearTimeout(tabLongPressRef.current);
      tabLongPressRef.current = null;
    }
  };

  const updateScrollFades = () => {
    const el = scrollRef.current;
    if (!el) {
      setCanScrollLeft(false);
      setCanScrollRight(false);
      return;
    }
    setCanScrollLeft(el.scrollLeft > 2);
    setCanScrollRight(el.scrollLeft + el.clientWidth < el.scrollWidth - 2);
  };

  useEffect(() => {
    if (activeTabRef.current && typeof activeTabRef.current.scrollIntoView === 'function') {
      activeTabRef.current.scrollIntoView({ behavior: 'smooth', inline: 'nearest', block: 'nearest' });
    }
    const raf = window.requestAnimationFrame(updateScrollFades);
    return () => window.cancelAnimationFrame(raf);
  }, [activeSessionId, sessions.length]);

  useEffect(() => {
    const el = scrollRef.current;
    if (!el) return;
    updateScrollFades();
    const ro = typeof ResizeObserver !== 'undefined' ? new ResizeObserver(updateScrollFades) : null;
    ro?.observe(el);
    window.addEventListener('resize', updateScrollFades);
    return () => {
      ro?.disconnect();
      window.removeEventListener('resize', updateScrollFades);
    };
  }, [sessions.length]);

  useEffect(() => {
    if (!contextMenuSessionId && !showAddMenu) return;
    const onDocClick = (e: MouseEvent) => {
      if (stripRef.current && !stripRef.current.contains(e.target as Node)) {
        setContextMenuSessionId(null);
        setShowAddMenu(false);
      }
    };
    window.document.addEventListener('mousedown', onDocClick);
    return () => window.document.removeEventListener('mousedown', onDocClick);
  }, [contextMenuSessionId, showAddMenu]);

  useEffect(() => () => clearTabLongPress(), []);

  const edgeMaskImage =
    canScrollLeft && canScrollRight
      ? 'linear-gradient(to right, transparent 0px, black 18px, black calc(100% - 18px), transparent 100%)'
      : canScrollLeft
        ? 'linear-gradient(to right, transparent 0px, black 18px, black 100%)'
        : canScrollRight
          ? 'linear-gradient(to right, black 0px, black calc(100% - 18px), transparent 100%)'
          : undefined;

  return (
    <div
      ref={stripRef}
      data-testid="pdf-document-tab-strip"
      className="relative flex items-center h-[34px] min-h-[34px] border-b"
      style={{
        backgroundColor: stripBg,
        borderColor: stripBorder,
      }}
    >
      {onHideTabBar && (
        <div
          className="flex items-center shrink-0 h-full border-r"
          style={{ borderColor: stripBorder }}
        >
          <button
            type="button"
            data-testid="pdf-tab-strip-hide-btn"
            onClick={onHideTabBar}
            aria-label="Hide document tab bar"
            title="Hide document tab bar"
            className="min-w-[36px] h-[34px] flex items-center justify-center hover:bg-white/5 transition"
            style={{ color: mutedText }}
          >
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      )}

      <div
        ref={scrollRef}
        onScroll={updateScrollFades}
        className="flex-1 min-w-0 flex items-center gap-1 px-1 overflow-x-auto h-full no-scrollbar"
        style={
          edgeMaskImage
            ? {
                maskImage: edgeMaskImage,
                WebkitMaskImage: edgeMaskImage,
              }
            : undefined
        }
      >
        {sessions.map((sess) => {
          const doc = documentsById.get(sess.documentId);
          const isActive = sess.sessionId === activeSessionId;
          const displayTitle = resolveTabDisplayTitle(sess, doc);
          const tagColor = sess.colorTagHex || undefined;
          const activeAccent = tagColor || flexcilAmber;
          const dragOffsetY = swipeDrag?.sessionId === sess.sessionId ? swipeDrag.dy : 0;

          return (
            <div
              key={sess.sessionId}
              ref={isActive ? activeTabRef : undefined}
              data-testid={`pdf-tab-item-${sess.sessionId}`}
              className="relative flex items-center h-[34px] min-w-[100px] max-w-[160px] shrink-0 transition-transform duration-150 ease-out"
              style={{
                transform: dragOffsetY !== 0 ? `translateY(${dragOffsetY}px)` : undefined,
              }}
              onPointerDown={(e) => {
                if (e.button !== 0 && e.pointerType === 'mouse') return;
                clearTabLongPress();
                tabGestureRef.current = {
                  sessionId: sess.sessionId,
                  pointerId: e.pointerId,
                  startX: e.clientX,
                  startY: e.clientY,
                  verticalLocked: false,
                  dy: 0,
                };
                if (e.pointerType === 'touch') {
                  tabLongPressRef.current = window.setTimeout(() => {
                    suppressTabClickRef.current = sess.sessionId;
                    setContextMenuSessionId(sess.sessionId);
                  }, 480);
                }
              }}
              onPointerMove={(e) => {
                const g = tabGestureRef.current;
                if (!g || g.sessionId !== sess.sessionId || g.pointerId !== e.pointerId) return;
                const dx = e.clientX - g.startX;
                const dy = e.clientY - g.startY;
                if (Math.abs(dx) > 6 || Math.abs(dy) > 6) {
                  clearTabLongPress();
                }
                if (!g.verticalLocked && (Math.abs(dx) > 8 || Math.abs(dy) > 8)) {
                  if (dy < 0 && Math.abs(dy) > Math.abs(dx) * 1.35) {
                    g.verticalLocked = true;
                  } else {
                    tabGestureRef.current = null;
                    setSwipeDrag(null);
                    return;
                  }
                }
                if (g.verticalLocked) {
                  const clamped = Math.max(-44, Math.min(0, dy));
                  g.dy = clamped;
                  setSwipeDrag({ sessionId: sess.sessionId, dy: clamped });
                }
              }}
              onPointerUp={(e) => {
                clearTabLongPress();
                const g = tabGestureRef.current;
                if (g && g.sessionId === sess.sessionId && g.pointerId === e.pointerId && g.verticalLocked) {
                  suppressTabClickRef.current = sess.sessionId;
                  if (g.dy <= -26) {
                    actions.onCloseTab(sess.sessionId);
                  }
                }
                tabGestureRef.current = null;
                setSwipeDrag(null);
              }}
              onPointerCancel={() => {
                clearTabLongPress();
                tabGestureRef.current = null;
                setSwipeDrag(null);
              }}
            >
              {/* Visual 28px iOS capsule inside the 34px strip (3px hit-slop above and below; Chunk 4C-4 compact retune) */}
              <div
                data-testid={isActive ? `pdf-tab-active-indicator-${sess.sessionId}` : undefined}
                className="relative flex items-center w-full h-[28px] rounded-[9px] transition-all duration-200 ease-out"
                style={{
                  backgroundColor: isActive ? hexToRgba(activeAccent, 0.18) : 'transparent',
                  border: isActive
                    ? `1px solid ${hexToRgba(activeAccent, 0.34)}`
                    : '1px solid transparent',
                }}
              >
                <button
                  type="button"
                  onClick={() => {
                    if (suppressTabClickRef.current === sess.sessionId) {
                      suppressTabClickRef.current = null;
                      return;
                    }
                    actions.onActivateTab(sess.sessionId);
                  }}
                  onContextMenu={(e) => {
                    e.preventDefault();
                    setContextMenuSessionId((cur) =>
                      cur === sess.sessionId ? null : sess.sessionId
                    );
                  }}
                  className={`flex-1 min-w-0 h-[34px] -my-[3px] flex items-center gap-[5px] pl-2.5 text-left ${
                    isActive ? 'pr-7' : 'pr-2.5'
                  }`}
                >
                  {tagColor && (
                    <Tag
                      className="w-[11px] h-[11px] shrink-0"
                      strokeWidth={1.7}
                      style={{ color: tagColor }}
                      aria-label="Color tagged tab"
                    />
                  )}
                  {sess.isPinned && (
                    <Pin
                      className="w-[11px] h-[11px] shrink-0"
                      strokeWidth={1.7}
                      style={{ color: isActive ? activeAccent : mutedText }}
                      aria-label="Pinned tab"
                    />
                  )}
                  {sess.isLocked && (
                    <Lock
                      className="w-[11px] h-[11px] shrink-0"
                      strokeWidth={1.7}
                      style={{ color: isActive ? activeAccent : mutedText }}
                      aria-label="Locked tab"
                    />
                  )}
                  <span
                    className="text-[12px] truncate flex-1 transition-colors duration-200"
                    style={{
                      color: isActive ? primaryText : mutedText,
                      fontWeight: isActive ? 600 : 500,
                    }}
                  >
                    {displayTitle}
                  </span>
                  {sess.hasPendingEdits && (
                    <span
                      title="Unsaved session state"
                      className="shrink-0 flex items-center"
                    >
                      <Pencil
                        className="w-[11px] h-[11px]"
                        strokeWidth={1.7}
                        aria-label="Unsaved session state"
                        style={{ color: isActive ? activeAccent : mutedText }}
                      />
                    </span>
                  )}
                </button>

                {/* Active tab only: crisp × without outlined circle, full-strip-height hit-slop corridor */}
                {isActive && (
                  <button
                    type="button"
                    data-testid={`pdf-tab-close-${sess.sessionId}`}
                    aria-label={`Close tab ${displayTitle}`}
                    onClick={(e) => {
                      e.stopPropagation();
                      actions.onCloseTab(sess.sessionId);
                    }}
                    className="absolute right-0 top-[-3px] bottom-[-3px] w-7 flex items-center justify-center rounded-r-[9px] hover:bg-white/10 transition before:content-[''] before:absolute before:-inset-x-1.5 before:inset-y-0"
                    style={{ color: 'rgba(245, 245, 247, 0.85)' }}
                  >
                    <X className="w-[11px] h-[11px]" strokeWidth={1.8} />
                  </button>
                )}
              </div>

              {contextMenuSessionId === sess.sessionId && (
                <PdfTabContextMenu
                  session={sess}
                  doc={doc}
                  closedSessionsCount={closedSessionsCount}
                  actions={actions}
                  onCloseMenu={() => setContextMenuSessionId(null)}
                />
              )}
            </div>
          );
        })}
        {/* [DEPRECATED 2026-12-18] Reason: Chunk 4C-4 compact chrome retune (Web parity with Android 2026-12-17) replaced the 44px top bar / 44px tab strip / 35px capsule with 36px / 34px / 28px per the Flexcil reference; hit areas are below 44px by design but above the 24px WCAG 2.2 AA minimum. Restore if: the 44px sizing is required again. */}
        {/* [DEPRECATED 2026-12-15] Reason: Replaced flat full-height tabs, 2px bottom underline, outlined circular active close button, per-tab 44px close buttons, and inter-tab dividers with iOS-style 35px capsule tabs inside 44px hit-slop wrappers. Restore if: divider-separated flat Flexcil tabs are requested. */}
      </div>

      {/* Fixed trailing + Add Tab Menu & Flexcil "N v" Tab Switcher */}
      <div
        className="flex items-center shrink-0 h-full border-l"
        style={{ borderColor: stripBorder, backgroundColor: stripBg }}
      >
        <div className="relative h-full flex items-center">
          <button
            type="button"
            data-testid="pdf-tab-strip-add-btn"
            onClick={() => {
              setShowAddMenu((v) => !v);
              setContextMenuSessionId(null);
            }}
            aria-expanded={showAddMenu}
            aria-label="Add new document tab"
            title="Open or add document tab"
            className="min-w-[36px] h-[34px] flex items-center justify-center hover:bg-white/5 transition"
            style={{ color: flexcilAmber }}
          >
            <Plus className="w-4 h-4" />
          </button>

          {showAddMenu && (
            <div
              role="menu"
              data-testid="pdf-add-tab-menu"
              className="absolute right-0 top-full mt-1 z-50 w-56 py-1.5 border shadow-2xl"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                borderRadius: `${tokens.cardRadiusPx}px`,
              }}
            >
              <MenuItem
                icon={<FolderOpen className="w-3.5 h-3.5" />}
                label="Open from Library"
                onClick={() => {
                  setShowAddMenu(false);
                  onAddFromLibrary();
                }}
              />
              {onImportFromDevice && (
                <MenuItem
                  icon={<Upload className="w-3.5 h-3.5" />}
                  label="Import from Device"
                  onClick={() => {
                    setShowAddMenu(false);
                    onImportFromDevice();
                  }}
                />
              )}
              {onOpenRecentHistory && (
                <MenuItem
                  icon={<History className="w-3.5 h-3.5" />}
                  label="Recent History"
                  onClick={() => {
                    setShowAddMenu(false);
                    onOpenRecentHistory();
                  }}
                />
              )}
              {onDuplicateCurrentView && (
                <MenuItem
                  icon={<Copy className="w-3.5 h-3.5" />}
                  label="Duplicate Current View"
                  onClick={() => {
                    setShowAddMenu(false);
                    onDuplicateCurrentView();
                  }}
                />
              )}
              {closedSessionsCount > 0 && (
                <MenuItem
                  icon={<RotateCcw className="w-3.5 h-3.5" />}
                  label={`Reopen Last Closed (${closedSessionsCount})`}
                  onClick={() => {
                    setShowAddMenu(false);
                    actions.onReopenLastClosed();
                  }}
                />
              )}
            </div>
          )}
        </div>

        <button
          type="button"
          data-testid="pdf-tab-manager-btn"
          onClick={() => (onOpenTabSwitcher ? onOpenTabSwitcher() : onOpenTabManager?.())}
          onContextMenu={(e) => {
            if (onOpenTabManager) {
              e.preventDefault();
              onOpenTabManager();
            }
          }}
          aria-label={`Open Tab Switcher (${sessions.length} open)`}
          title="Tab Switcher (Right-click for Tab Manager)"
          className="min-w-[48px] h-[34px] px-2 flex items-center justify-center gap-1 hover:bg-white/5 transition"
          style={{ color: '#F5F5F7' }}
        >
          <span className="text-[13px] font-bold tabular-nums">{Math.max(1, sessions.length)}</span>
          <ChevronDown className="w-3.5 h-3.5" style={{ color: mutedText }} />
        </button>
      </div>
    </div>
  );
};


