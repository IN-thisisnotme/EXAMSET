import React, { useEffect, useRef, useState } from 'react';
import {
  ArrowLeft,
  BookOpen,
  ChevronDown,
  Columns2,
  Copy,
  EyeOff,
  FolderOpen,
  FolderPlus,
  History,
  Info,
  Layers,
  Lock,
  LockOpen,
  Mic,
  Pin,
  PinOff,
  Plus,
  RotateCcw,
  Tag,
  Type,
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
}

/**
 * Chunk 4B-2b Flexcil-style slim `42px` Top Utility Toolbar with strictly 4 icon-only controls
 * and zero visible text:
 * - Left (2): Back (`<-`), Mode (tap cycles Standard -> Full-Screen -> Clean View; right-click/long-press hides drawn notes)
 * - Right (2): Mic (with crimson recording dot when active), Collapse Chrome (`v`)
 */
export const PdfStudioTopCommandBar: React.FC<PdfStudioTopCommandBarProps> = ({
  onBackToLibrary,
  interactionMode = 'READING_ANNOTATION',
  onSetInteractionMode,
  onCycleReadingMode,
  onToggleHideDrawnAnnotations,
  tabBarHidden = false,
  onOpenAudioRecorder,
  isRecordingAudio = false,
  recordingElapsedSec = 0,
  onToggleChromeCollapsed,
}) => {
  const { colors } = useTheme();
  const longPressTimerRef = useRef<number | null>(null);
  const longPressFiredRef = useRef(false);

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

  return (
    <div
      data-testid="pdf-top-command-bar"
      className="relative flex items-center justify-between px-1.5 h-[42px] min-h-[42px]"
      style={{ backgroundColor: colors.surface }}
    >
      {/* Left 2 Icon-Only Controls: Back & Mode Cycle */}
      <div className="flex items-center gap-0.5 shrink-0">
        <button
          type="button"
          data-testid="pdf-reader-back-btn"
          onClick={onBackToLibrary}
          aria-label="Back to Study Library"
          title="Back to Study Library"
          className="min-w-[44px] h-[42px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
          style={{ color: colors.inkBold }}
        >
          <ArrowLeft className="w-[18px] h-[18px]" />
        </button>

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
            className="min-w-[44px] h-[42px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
            style={{
              color:
                interactionMode !== 'READING_ANNOTATION' ? colors.teal : colors.inkBold,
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
      </div>

      {/* Right 2 Icon-Only Controls: Mic & Collapse Chrome */}
      <div className="flex items-center gap-0.5 shrink-0">
        {onOpenAudioRecorder && (
          <button
            type="button"
            data-testid="pdf-audio-entry-btn"
            onClick={onOpenAudioRecorder}
            aria-label={
              isRecordingAudio
                ? `Audio recording in progress (${recordingElapsedSec}s)`
                : 'Document voice notes'
            }
            title="Document voice notes"
            className="relative min-w-[44px] h-[42px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
            style={{
              color: isRecordingAudio ? colors.red : colors.inkBold,
            }}
          >
            <Mic className="w-[18px] h-[18px]" />
            {isRecordingAudio && (
              <span
                data-testid="pdf-audio-recording-dot"
                className="absolute top-2 right-2 w-2 h-2 rounded-full"
                style={{ backgroundColor: colors.red }}
              />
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
            className="min-w-[44px] h-[42px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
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
  actions,
  onAddFromLibrary,
  onOpenTabManager,
  onImportFromDevice,
  onOpenRecentHistory,
  onDuplicateCurrentView,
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
      className="relative flex items-center h-[34px] min-h-[34px]"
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
                className="relative flex items-center h-full min-w-[118px] max-w-[190px] shrink-0 transition"
                style={{
                  backgroundColor: isActive ? colors.surface : colors.bg,
                }}
              >
                <div className="flex items-center gap-1.5 px-2.5 w-full h-full">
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
                    className="flex-1 min-w-0 h-full flex items-center gap-1 text-left"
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
                  </button>

                  <button
                    type="button"
                    data-testid={`pdf-tab-close-${sess.sessionId}`}
                    aria-label={`Close tab ${displayTitle}`}
                    onClick={(e) => {
                      e.stopPropagation();
                      actions.onCloseTab(sess.sessionId);
                    }}
                    className="w-4 h-4 rounded-full flex items-center justify-center shrink-0 hover:opacity-80 transition"
                    style={{
                      backgroundColor: isActive ? colors.border : 'transparent',
                    }}
                  >
                    <X
                      className="w-2.5 h-2.5"
                      style={{ color: isActive ? colors.inkBold : colors.inkMuted }}
                    />
                  </button>
                </div>

                {/* Crisp 2px amber active underline */}
                <span
                  data-testid={isActive ? `pdf-tab-active-indicator-${sess.sessionId}` : undefined}
                  className="pointer-events-none absolute inset-x-0 bottom-0 h-[2px]"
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

      {/* Trailing + Add Tab Menu & Tab Manager Button */}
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
            className="min-w-[36px] h-full flex items-center justify-center hover:bg-white/5 transition"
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
          className="min-w-[36px] h-full flex items-center justify-center hover:bg-white/5 transition"
          style={{ color: colors.inkMuted }}
        >
          <Layers className="w-4 h-4" />
        </button>
      </div>
    </div>
  );
};


