import React, { useEffect, useRef, useState } from 'react';
import {
  ArrowLeft,
  Bookmark,
  BookOpen,
  Check,
  ChevronDown,
  ChevronUp,
  Columns2,
  Copy,
  Download,
  Edit3,
  EyeOff,
  FileImage,
  FolderOpen,
  FolderPlus,
  Grid,
  History,
  Info,
  Layers,
  Lock,
  LockOpen,
  Maximize2,
  Mic,
  Minimize2,
  MoreVertical,
  Palette,
  Pin,
  PinOff,
  Plus,
  RotateCcw,
  Search,
  Settings,
  Tag,
  Type,
  Upload,
  X,
} from 'lucide-react';
import {
  formatElapsedMmSs,
  type DocumentSession,
  type PdfAnnotationInteractionMode,
  type PdfResponsiveWorkspaceMetrics,
  type StudyDocumentRecord,
  type TabGroup,
  type WorkspaceVisibility,
} from '../../types/studyDocs';
import { resolveTabDisplayTitle } from '../../utils/pdfWorkspaceSessions';
import { useTheme } from '../../theme/ThemeProvider';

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
}

const READING_MODE_OPTIONS: Array<{
  mode: PdfAnnotationInteractionMode;
  label: string;
  subtitle: string;
}> = [
  {
    mode: 'READING_ANNOTATION',
    label: 'Reading + Annotation',
    subtitle: 'Edit ink, highlights, notes, masks',
  },
  {
    mode: 'READING_ONLY_LOCKED',
    label: 'Reading Only',
    subtitle: 'View notes without accidental edits',
  },
  {
    mode: 'READING_HIDE_ANNOTATIONS',
    label: 'Hide Notes',
    subtitle: 'Clean page without deleting annotations',
  },
];

export const PdfStudioTopCommandBar: React.FC<PdfStudioTopCommandBarProps> = ({
  document: doc,
  openTabCount,
  closedSessionsCount,
  currentPage,
  isCurrentBookmarked,
  showNavDrawer,
  showViewPanel,
  showSearchPanel,
  exportProgress,
  isSplitActive,
  onBackToLibrary,
  onToggleNavDrawer,
  onToggleSearch,
  onToggleBookmarkDialog,
  onOpenTabManager,
  onAddFromLibrary,
  onImportFromDevice,
  onOpenRecentHistory,
  onDuplicateCurrentView,
  onReopenLastClosedTab,
  onToggleViewPanel,
  onEnterPresentationMode,
  onToggleSplitScreen,
  onOpenGroupsAndPresets,
  onShowDocumentInfo,
  onExportAnnotatedPdf,
  onExportAnnotatedPng,
  workspaceVisibility = 'STANDARD',
  onSetWorkspaceVisibility,
  onOpenSettings,
  isAnnotationActive = false,
  onOpenPageOverview,
  onToggleQuickAnnotation,
  drawerButtonRef,
  interactionMode = 'READING_ANNOTATION',
  onSetInteractionMode,
  tabBarHidden = false,
  onToggleTabBarHidden,
  onOpenTabSwitcher,
  onOpenAudioRecorder,
  isRecordingAudio = false,
  recordingElapsedSec = 0,
  audioClipsCount = 0,
  isBrowserFullscreen = false,
  canToggleBrowserFullscreen = false,
  onToggleBrowserFullscreen,
  onToggleChromeCollapsed,
}) => {
  const { colors, tokens } = useTheme();
  const [showOverflowMenu, setShowOverflowMenu] = useState(false);
  const [showModeMenu, setShowModeMenu] = useState(false);
  const barRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!showOverflowMenu && !showModeMenu) return;
    const onDocClick = (e: MouseEvent) => {
      if (barRef.current && !barRef.current.contains(e.target as Node)) {
        setShowOverflowMenu(false);
        setShowModeMenu(false);
      }
    };
    window.document.addEventListener('mousedown', onDocClick);
    return () => window.document.removeEventListener('mousedown', onDocClick);
  }, [showOverflowMenu, showModeMenu]);

  return (
    <div
      ref={barRef}
      data-testid="pdf-top-command-bar"
      className="relative flex items-center justify-between gap-1 px-1.5 min-h-[44px] overflow-x-auto"
      style={{
        backgroundColor: colors.surface,
      }}
    >
      {/* Left Icon-Only Controls: Back to Library, Page Overview Grid, Quick Annotation */}
      <div className="flex items-center gap-0.5 shrink-0">
        <button
          type="button"
          data-testid="pdf-reader-back-btn"
          onClick={onBackToLibrary}
          aria-label="Back to document library"
          title="Back to document library"
          className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
          style={{ color: colors.inkBold }}
        >
          <ArrowLeft className="w-[18px] h-[18px]" />
        </button>

        <button
          ref={drawerButtonRef}
          type="button"
          data-testid="pdf-reader-drawer-btn"
          onClick={onOpenPageOverview ?? onToggleNavDrawer}
          aria-pressed={showNavDrawer}
          aria-label="Page overview grid, outline, and bookmarks"
          title="Page Overview, Outline & Bookmarks"
          className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
          style={{
            color: showNavDrawer ? colors.teal : colors.inkBold,
          }}
        >
          <Grid className="w-[18px] h-[18px]" />
        </button>

        <button
          type="button"
          data-testid="pdf-top-quick-annotate-btn"
          disabled={interactionMode !== 'READING_ANNOTATION'}
          onClick={() => onToggleQuickAnnotation?.()}
          aria-pressed={isAnnotationActive}
          aria-label={isAnnotationActive ? 'Hide floating annotation toolbar' : 'Show floating annotation toolbar'}
          title="Quick Annotation Toolbar"
          className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5 transition disabled:opacity-40"
          style={{
            color:
              interactionMode !== 'READING_ANNOTATION'
                ? '#6E7785'
                : isAnnotationActive
                ? colors.teal
                : colors.inkBold,
          }}
        >
          <Edit3 className="w-[18px] h-[18px]" />
        </button>

        {(tabBarHidden || openTabCount > 1) && (
          <button
            type="button"
            data-testid="pdf-tab-switcher-handle-btn"
            onClick={() => (onOpenTabSwitcher ?? onOpenTabManager)()}
            aria-label={`Open tab switcher (${Math.max(1, openTabCount)} tabs)`}
            title="Open tabs"
            className="min-h-[40px] px-2.5 flex items-center gap-1 rounded-lg border text-xs font-extrabold transition"
            style={{
              backgroundColor: tabBarHidden ? colors.tealLight : 'transparent',
              borderColor: tabBarHidden ? colors.teal : 'transparent',
              color: tabBarHidden ? colors.tealDark : colors.inkMuted,
            }}
          >
            <Layers className="w-4 h-4" />
            <span className="tabular-nums">{Math.max(1, openTabCount)}</span>
          </button>
        )}
      </div>

      {/* Right Icon-Only Controls: Reading Mode, Mic, Search, Split View, More Overflow, Settings, Fullscreen, Collapse */}
      <div className="flex items-center gap-0.5 shrink-0">
        {onSetInteractionMode && (
          <div className="relative">
            <button
              type="button"
              data-testid="pdf-reading-mode-btn"
              onClick={() => {
                setShowModeMenu((v) => !v);
                setShowOverflowMenu(false);
              }}
              aria-expanded={showModeMenu}
              aria-label={`Reading mode: ${
                READING_MODE_OPTIONS.find((o) => o.mode === interactionMode)?.label ?? 'Reading + Annotation'
              }`}
              title="Reading mode"
              className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
              style={{
                color: interactionMode !== 'READING_ANNOTATION' ? colors.teal : colors.inkBold,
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

            {showModeMenu && (
              <div
                role="menu"
                className="fixed sm:absolute right-2 sm:right-0 top-12 sm:top-full mt-1 z-50 w-64 py-1.5 border shadow-2xl"
                style={{
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  borderRadius: `${tokens.cardRadiusPx}px`,
                }}
              >
                {READING_MODE_OPTIONS.map((opt) => {
                  const selected = interactionMode === opt.mode;
                  return (
                    <button
                      key={opt.mode}
                      type="button"
                      role="menuitemradio"
                      aria-checked={selected}
                      data-testid={`pdf-reading-mode-item-${opt.mode}`}
                      onClick={() => {
                        setShowModeMenu(false);
                        onSetInteractionMode(opt.mode);
                      }}
                      className="w-full px-3 py-2 flex items-start gap-2.5 text-left hover:bg-white/5 transition"
                    >
                      <span className="pt-0.5 shrink-0" style={{ color: selected ? colors.teal : colors.inkMuted }}>
                        {opt.mode === 'READING_ANNOTATION' ? (
                          <Edit3 className="w-4 h-4" />
                        ) : opt.mode === 'READING_ONLY_LOCKED' ? (
                          <Lock className="w-4 h-4" />
                        ) : (
                          <EyeOff className="w-4 h-4" />
                        )}
                      </span>
                      <span className="flex-1 min-w-0">
                        <span
                          className="block text-xs truncate"
                          style={{
                            color: selected ? colors.tealDark : colors.inkBold,
                            fontWeight: selected ? 800 : 600,
                          }}
                        >
                          {opt.label}
                        </span>
                        <span className="block text-[10.5px]" style={{ color: colors.inkMuted }}>
                          {opt.subtitle}
                        </span>
                      </span>
                      {selected && <Check className="w-4 h-4 shrink-0" style={{ color: colors.teal }} />}
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {onOpenAudioRecorder && (
          <button
            type="button"
            data-testid="pdf-audio-entry-btn"
            onClick={onOpenAudioRecorder}
            aria-label={
              isRecordingAudio
                ? `Recording audio ${formatElapsedMmSs(recordingElapsedSec)}`
                : 'Voice notes recorder'
            }
            title="Document voice notes"
            className="min-w-[44px] min-h-[44px] px-2 flex items-center justify-center gap-1 rounded-lg border transition"
            style={{
              backgroundColor: isRecordingAudio ? 'rgba(220, 38, 38, 0.2)' : 'transparent',
              borderColor: isRecordingAudio ? '#EF4444' : 'transparent',
              color: isRecordingAudio ? '#FCA5A5' : colors.inkBold,
            }}
          >
            <Mic className="w-[18px] h-[18px] shrink-0" />
            {isRecordingAudio ? (
              <span data-testid="pdf-audio-timer-pill" className="text-[11px] font-extrabold tabular-nums">
                {formatElapsedMmSs(recordingElapsedSec)}
              </span>
            ) : audioClipsCount > 0 ? (
              <span className="text-[10.5px] font-bold tabular-nums" style={{ color: colors.tealDark }}>
                {audioClipsCount}
              </span>
            ) : null}
          </button>
        )}

        <button
          type="button"
          data-testid="pdf-top-search-btn"
          onClick={onToggleSearch}
          aria-pressed={showSearchPanel}
          aria-label="Search inside document"
          title="Search inside document"
          className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
          style={{
            color: showSearchPanel ? colors.teal : colors.inkBold,
          }}
        >
          <Search className="w-[18px] h-[18px]" />
        </button>

        <button
          type="button"
          data-testid="pdf-top-split-btn"
          onClick={onToggleSplitScreen}
          aria-pressed={isSplitActive}
          aria-label={isSplitActive ? 'Exit split screen comparison' : 'Split screen comparison'}
          title="Split screen comparison"
          className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
          style={{
            color: isSplitActive ? colors.teal : colors.inkBold,
          }}
        >
          <Columns2 className="w-[18px] h-[18px]" />
        </button>

        {/* Three-Dot Overflow Menu */}
        <div className="relative">
          <button
            type="button"
            data-testid="pdf-three-dot-menu-btn"
            onClick={() => {
              setShowOverflowMenu((v) => !v);
              setShowModeMenu(false);
            }}
            aria-expanded={showOverflowMenu}
            aria-label="More workspace and document options"
            title="More options"
            className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
            style={{
              color: showViewPanel || showOverflowMenu ? colors.teal : colors.inkBold,
            }}
          >
            <MoreVertical className="w-[18px] h-[18px]" />
          </button>

          {showOverflowMenu && (
            <div
              role="menu"
              data-testid="pdf-three-dot-menu"
              className="fixed sm:absolute right-2 sm:right-0 top-12 sm:top-full mt-1 z-50 w-60 py-1.5 border shadow-2xl max-h-[75dvh] overflow-y-auto"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                borderRadius: `${tokens.cardRadiusPx}px`,
              }}
            >
              <MenuItem
                icon={<Palette className="w-3.5 h-3.5" />}
                label={showViewPanel ? 'Hide View & Appearance' : 'View Modes & Appearance'}
                onClick={() => {
                  setShowOverflowMenu(false);
                  onToggleViewPanel();
                }}
              />
              <MenuItem
                icon={<Bookmark className="w-3.5 h-3.5" />}
                label={isCurrentBookmarked ? 'Manage Page Bookmark' : `Bookmark Page ${currentPage + 1}`}
                onClick={() => {
                  setShowOverflowMenu(false);
                  onToggleBookmarkDialog();
                }}
              />
              {onOpenTabSwitcher && (
                <MenuItem
                  icon={<Layers className="w-3.5 h-3.5" />}
                  label={`Tab Switcher (${Math.max(1, openTabCount)} open)`}
                  onClick={() => {
                    setShowOverflowMenu(false);
                    onOpenTabSwitcher();
                  }}
                />
              )}
              {onToggleTabBarHidden && (
                <MenuItem
                  icon={tabBarHidden ? <ChevronDown className="w-3.5 h-3.5" /> : <ChevronUp className="w-3.5 h-3.5" />}
                  label={tabBarHidden ? 'Show Tab Bar' : 'Hide Tab Bar'}
                  onClick={() => {
                    setShowOverflowMenu(false);
                    onToggleTabBarHidden();
                  }}
                />
              )}
              {onOpenAudioRecorder && (
                <MenuItem
                  icon={<Mic className="w-3.5 h-3.5" />}
                  label="Voice Notes Recorder"
                  onClick={() => {
                    setShowOverflowMenu(false);
                    onOpenAudioRecorder();
                  }}
                />
              )}
              <MenuItem
                icon={<Layers className="w-3.5 h-3.5" />}
                label={`Full Tab Manager (${Math.max(1, openTabCount)})`}
                onClick={() => {
                  setShowOverflowMenu(false);
                  onOpenTabManager();
                }}
              />
              <MenuItem
                icon={<FolderOpen className="w-3.5 h-3.5" />}
                label="Open from Library"
                onClick={() => {
                  setShowOverflowMenu(false);
                  onAddFromLibrary();
                }}
              />
              <MenuItem
                icon={<Upload className="w-3.5 h-3.5" />}
                label="Import from Device"
                onClick={() => {
                  setShowOverflowMenu(false);
                  onImportFromDevice();
                }}
              />
              <MenuItem
                icon={<Copy className="w-3.5 h-3.5" />}
                label="Duplicate Current View"
                onClick={() => {
                  setShowOverflowMenu(false);
                  onDuplicateCurrentView();
                }}
              />
              {closedSessionsCount > 0 && (
                <MenuItem
                  icon={<RotateCcw className="w-3.5 h-3.5" />}
                  label={`Reopen Last Closed (${closedSessionsCount})`}
                  onClick={() => {
                    setShowOverflowMenu(false);
                    onReopenLastClosedTab();
                  }}
                />
              )}
              <MenuItem
                icon={<History className="w-3.5 h-3.5" />}
                label="Recent History"
                onClick={() => {
                  setShowOverflowMenu(false);
                  onOpenRecentHistory();
                }}
              />
              <MenuItem
                icon={<Maximize2 className="w-3.5 h-3.5" />}
                label="Presentation Mode (F)"
                onClick={() => {
                  setShowOverflowMenu(false);
                  onEnterPresentationMode();
                }}
              />
              <MenuItem
                icon={<Layers className="w-3.5 h-3.5" />}
                label="Tab Groups & Presets"
                onClick={() => {
                  setShowOverflowMenu(false);
                  onOpenGroupsAndPresets();
                }}
              />
              <MenuItem
                icon={<Info className="w-3.5 h-3.5" />}
                label="Document Info"
                onClick={() => {
                  setShowOverflowMenu(false);
                  onShowDocumentInfo();
                }}
              />
              <div className="my-1 border-t" style={{ borderColor: colors.borderLight }} />
              <MenuItem
                icon={<Download className="w-3.5 h-3.5" />}
                label={exportProgress || 'Export Annotated PDF'}
                onClick={() => {
                  if (exportProgress) return;
                  setShowOverflowMenu(false);
                  onExportAnnotatedPdf();
                }}
              />
              {doc.mimeType !== 'application/pdf' && onExportAnnotatedPng && (
                <MenuItem
                  icon={<FileImage className="w-3.5 h-3.5" />}
                  label="Export Annotated PNG"
                  onClick={() => {
                    if (exportProgress) return;
                    setShowOverflowMenu(false);
                    onExportAnnotatedPng();
                  }}
                />
              )}
              {onSetWorkspaceVisibility && (
                <>
                  <div className="my-1 border-t" style={{ borderColor: colors.borderLight }} />
                  <div
                    className="px-3 py-1 text-[10px] font-black uppercase tracking-wider"
                    style={{ color: colors.inkMuted }}
                  >
                    Screen Visibility
                  </div>
                  {(
                    [
                      { id: 'STANDARD' as const, label: 'Standard Mode' },
                      { id: 'IMMERSIVE' as const, label: 'Immersive (Auto-Hide)' },
                      { id: 'DISTRACTION_FREE' as const, label: 'Distraction-Free' },
                    ]
                  ).map((mode) => {
                    const selected = workspaceVisibility === mode.id;
                    return (
                      <MenuItem
                        key={mode.id}
                        icon={
                          <Maximize2
                            className="w-3.5 h-3.5"
                            style={{ color: selected ? colors.tealDark : colors.inkMuted }}
                          />
                        }
                        label={selected ? `✓ ${mode.label}` : mode.label}
                        onClick={() => {
                          setShowOverflowMenu(false);
                          onSetWorkspaceVisibility(mode.id);
                        }}
                      />
                    );
                  })}
                </>
              )}
            </div>
          )}
        </div>

        <button
          type="button"
          data-testid="pdf-top-settings-btn"
          onClick={onOpenSettings}
          aria-label="Reader settings"
          title="Reader settings"
          className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
          style={{ color: colors.inkBold }}
        >
          <Settings className="w-[18px] h-[18px]" />
        </button>

        {canToggleBrowserFullscreen && onToggleBrowserFullscreen && (
          <button
            type="button"
            data-testid="pdf-top-fullscreen-btn"
            onClick={onToggleBrowserFullscreen}
            aria-label={isBrowserFullscreen ? 'Exit fullscreen' : 'Enter browser fullscreen'}
            title={isBrowserFullscreen ? 'Exit fullscreen' : 'Browser fullscreen'}
            className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
            style={{ color: isBrowserFullscreen ? colors.teal : colors.inkBold }}
          >
            {isBrowserFullscreen ? (
              <Minimize2 className="w-[18px] h-[18px]" />
            ) : (
              <Maximize2 className="w-[18px] h-[18px]" />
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
            className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
            style={{ color: colors.inkMuted }}
          >
            <ChevronDown className="w-5 h-5" />
          </button>
        )}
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
  metrics,
  actions,
  onAddFromLibrary,
  onOpenTabManager,
  onImportFromDevice,
  onOpenRecentHistory,
  onDuplicateCurrentView,
  onHideTabBar,
}) => {
  const { colors, tokens } = useTheme();
  const [contextMenuSessionId, setContextMenuSessionId] = useState<string | null>(null);
  const [showAddMenu, setShowAddMenu] = useState(false);
  const stripRef = useRef<HTMLDivElement | null>(null);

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

  return (
    <div
      ref={stripRef}
      data-testid="pdf-document-tab-strip"
      className="relative flex items-center h-10"
      style={{
        backgroundColor: colors.bg,
      }}
    >
      <div className="flex-1 min-w-0 flex items-center overflow-x-auto h-full">
        {sessions.map((sess, idx) => {
          const doc = documentsById.get(sess.documentId);
          const isActive = sess.sessionId === activeSessionId;
          const displayTitle = resolveTabDisplayTitle(sess, doc);
          const tagColor = sess.colorTagHex || undefined;

          return (
            <React.Fragment key={sess.sessionId}>
              <div
                data-testid={`pdf-tab-item-${sess.sessionId}`}
                className="relative flex items-center h-full shrink-0 transition"
                style={{
                  minWidth: `${Math.min(156, metrics.effectiveMinReadableTabWidthPx)}px`,
                  maxWidth: '220px',
                  backgroundColor: isActive ? colors.surface : colors.bg,
                }}
              >
                <div className="flex items-center gap-1 px-2.5 w-full h-full">
                  {tagColor && (
                    <span
                      className="w-1.5 h-1.5 rounded-full shrink-0"
                      style={{ backgroundColor: tagColor }}
                    />
                  )}
                  <button
                    type="button"
                    onClick={() => actions.onActivateTab(sess.sessionId)}
                    onContextMenu={(e) => {
                      e.preventDefault();
                      setContextMenuSessionId((cur) =>
                        cur === sess.sessionId ? null : sess.sessionId
                      );
                    }}
                    className="flex-1 min-w-0 h-full flex items-center gap-1.5 text-left"
                  >
                    {sess.isPinned && (
                      <Pin className="w-3 h-3 shrink-0" style={{ color: colors.teal }} />
                    )}
                    {sess.isLocked && (
                      <Lock className="w-3 h-3 shrink-0" style={{ color: colors.amber }} />
                    )}
                    <span
                      className="text-xs truncate flex-1"
                      style={{
                        color: isActive ? colors.inkBold : colors.inkMuted,
                        fontWeight: isActive ? 700 : 500,
                      }}
                    >
                      {displayTitle}
                    </span>
                    {sess.hasPendingEdits && (
                      <span
                        className="w-1.5 h-1.5 rounded-full shrink-0"
                        title="Unsaved session state"
                        style={{ backgroundColor: colors.amber }}
                      />
                    )}
                    <span
                      className="text-[10px] tabular-nums shrink-0"
                      style={{ color: colors.inkMuted }}
                    >
                      {sess.currentPage + 1}
                    </span>
                  </button>

                  {isActive && (
                    <button
                      type="button"
                      aria-label={`Tab options for ${displayTitle}`}
                      onClick={(e) => {
                        e.stopPropagation();
                        setContextMenuSessionId((cur) =>
                          cur === sess.sessionId ? null : sess.sessionId
                        );
                      }}
                      className="w-6 h-7 flex items-center justify-center rounded hover:opacity-75 shrink-0"
                    >
                      <MoreVertical className="w-3.5 h-3.5" style={{ color: colors.inkMuted }} />
                    </button>
                  )}

                  <button
                    type="button"
                    data-testid={`pdf-tab-close-${sess.sessionId}`}
                    aria-label={`Close tab ${displayTitle}`}
                    onClick={(e) => {
                      e.stopPropagation();
                      actions.onCloseTab(sess.sessionId);
                    }}
                    className="w-6 h-7 flex items-center justify-center rounded hover:opacity-75 shrink-0"
                  >
                    <X
                      className="w-3.5 h-3.5"
                      style={{ color: isActive ? colors.inkBold : colors.inkMuted }}
                    />
                  </button>
                </div>

                {/* Bottom amber active bar */}
                <span
                  data-testid={isActive ? `pdf-tab-active-indicator-${sess.sessionId}` : undefined}
                  className="pointer-events-none absolute inset-x-0 bottom-0 h-[2.5px]"
                  style={{
                    backgroundColor: isActive ? tagColor || colors.teal : 'transparent',
                  }}
                />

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

              {idx < sessions.length - 1 && (
                <div
                  className="w-px h-4 shrink-0"
                  style={{ backgroundColor: colors.border }}
                />
              )}
            </React.Fragment>
          );
        })}
      </div>

      {/* Trailing + Add Tab Menu & Overflow Tab Manager Button */}
      <div
        className="flex items-center shrink-0 h-full border-l"
        style={{ borderColor: colors.border }}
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
            className="min-w-[40px] h-full flex items-center justify-center hover:bg-white/5 transition"
            style={{ color: colors.teal }}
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
          onClick={() => onOpenTabManager?.()}
          aria-label={`Open Tab Manager (${sessions.length} open)`}
          title="Tab Manager"
          className="min-w-[40px] h-full flex items-center justify-center hover:bg-white/5 transition"
          style={{ color: colors.inkMuted }}
        >
          <Layers className="w-4 h-4" />
        </button>

        {onHideTabBar && (
          <button
            type="button"
            data-testid="pdf-strip-hide-tab-bar-btn"
            onClick={onHideTabBar}
            aria-label="Hide tab bar"
            title="Hide tab bar"
            className="min-w-[40px] h-full flex items-center justify-center hover:bg-white/5 transition"
            style={{ color: colors.inkMuted }}
          >
            <ChevronUp className="w-4 h-4" />
          </button>
        )}
      </div>
    </div>
  );
};

