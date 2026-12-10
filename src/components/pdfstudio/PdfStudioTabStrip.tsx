import React, { useEffect, useRef, useState } from 'react';
import {
  ArrowLeft,
  Bookmark,
  Columns2,
  Copy,
  Download,
  Edit3,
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
import type {
  DocumentSession,
  PdfResponsiveWorkspaceMetrics,
  StudyDocumentRecord,
  TabGroup,
  WorkspaceVisibility,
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
}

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
}) => {
  const { colors, tokens } = useTheme();
  const [showOverflowMenu, setShowOverflowMenu] = useState(false);
  const barRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!showOverflowMenu) return;
    const onDocClick = (e: MouseEvent) => {
      if (barRef.current && !barRef.current.contains(e.target as Node)) {
        setShowOverflowMenu(false);
      }
    };
    window.document.addEventListener('mousedown', onDocClick);
    return () => window.document.removeEventListener('mousedown', onDocClick);
  }, [showOverflowMenu]);

  return (
    <div
      ref={barRef}
      data-testid="pdf-top-command-bar"
      className="relative flex items-center justify-between gap-1 px-1.5 min-h-[44px]"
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
          onClick={() => onToggleQuickAnnotation?.()}
          aria-pressed={isAnnotationActive}
          aria-label={isAnnotationActive ? 'Hide floating annotation toolbar' : 'Show floating annotation toolbar'}
          title="Quick Annotation Toolbar"
          className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
          style={{
            color: isAnnotationActive ? colors.teal : colors.inkBold,
          }}
        >
          <Edit3 className="w-[18px] h-[18px]" />
        </button>
      </div>

      {/* Right Icon-Only Controls: Search, Split View, More Overflow, Reader Settings */}
      <div className="flex items-center gap-0.5 shrink-0">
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
            onClick={() => setShowOverflowMenu((v) => !v)}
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
              className="absolute right-0 top-full mt-1 z-50 w-60 py-1.5 border shadow-2xl"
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
              <MenuItem
                icon={<Layers className="w-3.5 h-3.5" />}
                label={`Tab Manager (${Math.max(1, openTabCount)} open)`}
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
      </div>
    </div>
  );
};

