import React, { useEffect, useRef, useState } from 'react';
import {
  ArrowLeft,
  Bookmark,
  ChevronDown,
  Columns2,
  Copy,
  Download,
  FileImage,
  FolderOpen,
  FolderPlus,
  History,
  Info,
  Layers,
  Lock,
  LockOpen,
  Maximize2,
  Menu,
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
}

export const PdfStudioTopCommandBar: React.FC<PdfStudioTopCommandBarProps> = ({
  document: doc,
  activeSession,
  openTabCount,
  closedSessionsCount,
  currentPage,
  isCurrentBookmarked,
  showNavDrawer,
  showViewPanel,
  showSearchPanel,
  exportProgress,
  isSplitActive,
  metrics,
  onBackToLibrary,
  onToggleNavDrawer,
  onOpenDirectJump,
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
}) => {
  const { colors, tokens } = useTheme();
  const [showAddMenu, setShowAddMenu] = useState(false);
  const [showOverflowMenu, setShowOverflowMenu] = useState(false);
  const barRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!showAddMenu && !showOverflowMenu) return;
    const onDocClick = (e: MouseEvent) => {
      if (barRef.current && !barRef.current.contains(e.target as Node)) {
        setShowAddMenu(false);
        setShowOverflowMenu(false);
      }
    };
    window.document.addEventListener('mousedown', onDocClick);
    return () => window.document.removeEventListener('mousedown', onDocClick);
  }, [showAddMenu, showOverflowMenu]);

  const activeTitle = activeSession
    ? resolveTabDisplayTitle(activeSession, doc)
    : doc.title;

  return (
    <div
      ref={barRef}
      data-testid="pdf-top-command-bar"
      className="relative flex flex-wrap items-center justify-between gap-1.5 px-2 py-1.5 border"
      style={{
        backgroundColor: colors.surface,
        borderColor: colors.border,
        borderRadius: `${tokens.cardRadiusPx}px`,
      }}
    >
      <div className="flex items-center gap-1 min-w-0 flex-1">
        {/* Back to Library */}
        <button
          type="button"
          data-testid="pdf-reader-back-btn"
          onClick={onBackToLibrary}
          aria-label="Back to document library"
          title="Document Library"
          className="min-w-[44px] min-h-[44px] px-2 flex items-center justify-center gap-1 border text-xs font-bold"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
            color: colors.inkBold,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <ArrowLeft className="w-4 h-4" />
          <span className="hidden lg:inline">Library</span>
        </button>

        {/* Hamburger Navigation Drawer (strictly Pages, Outline, Saved, History) */}
        <button
          type="button"
          data-testid="pdf-reader-drawer-btn"
          onClick={onToggleNavDrawer}
          aria-pressed={showNavDrawer}
          aria-label="Open navigation drawer: Pages, Outline, Saved, History"
          title="Pages, Outline, Bookmarks & History"
          className="min-w-[44px] min-h-[44px] flex items-center justify-center border"
          style={{
            backgroundColor: showNavDrawer ? colors.tealLight : colors.surfaceVariant,
            borderColor: showNavDrawer ? colors.teal : colors.border,
            color: showNavDrawer ? colors.tealDark : colors.inkBold,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <Menu className="w-4 h-4" />
        </button>

        {/* Compact Active Tab Switcher Chip (phone portrait or when persistent strip is hidden) */}
        {(metrics.showCompactActiveTabChip || !metrics.showPersistentTabStrip) && (
          <button
            type="button"
            data-testid="pdf-compact-active-tab-chip"
            onClick={onOpenTabManager}
            className="min-h-[44px] max-w-[200px] px-2.5 py-1 border flex items-center gap-1.5 text-left min-w-0"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: activeSession?.colorTagHex || colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
            title="Switch open tab"
          >
            {activeSession?.colorTagHex && (
              <span
                className="w-2 h-2 rounded-full shrink-0"
                style={{ backgroundColor: activeSession.colorTagHex }}
              />
            )}
            {activeSession?.isPinned && (
              <Pin className="w-3 h-3 shrink-0" style={{ color: colors.tealDark }} />
            )}
            <span className="text-xs font-bold truncate">{activeTitle}</span>
            <ChevronDown className="w-3.5 h-3.5 shrink-0" style={{ color: colors.inkMuted }} />
          </button>
        )}

        {/* Direct Page Jump Pill */}
        <button
          type="button"
          data-testid="pdf-page-badge-btn"
          onClick={onOpenDirectJump}
          aria-label={`Page ${currentPage + 1} of ${doc.pageCount}, tap to jump`}
          title="Go to page"
          className="min-h-[44px] px-2.5 py-1 border text-xs font-black tabular-nums shrink-0"
          style={{
            backgroundColor: colors.tealLight,
            borderColor: colors.teal,
            color: colors.tealDark,
            borderRadius: `${tokens.pillRadiusPx}px`,
          }}
        >
          {currentPage + 1} / {doc.pageCount}
        </button>
      </div>

      {/* Right Icon-First Actions */}
      <div className="flex items-center gap-1 shrink-0">
        <button
          type="button"
          data-testid="pdf-top-search-btn"
          onClick={onToggleSearch}
          aria-pressed={showSearchPanel}
          aria-label="Search inside document"
          title="Search inside document"
          className="min-w-[44px] min-h-[44px] flex items-center justify-center border"
          style={{
            backgroundColor: showSearchPanel ? colors.tealLight : colors.surfaceVariant,
            borderColor: showSearchPanel ? colors.teal : colors.border,
            color: showSearchPanel ? colors.tealDark : colors.inkBold,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <Search className="w-4 h-4" />
        </button>

        <button
          type="button"
          data-testid="pdf-top-bookmark-btn"
          onClick={onToggleBookmarkDialog}
          aria-pressed={isCurrentBookmarked}
          aria-label="Bookmark current page"
          title="Bookmark current page"
          className="min-w-[44px] min-h-[44px] flex items-center justify-center border"
          style={{
            backgroundColor: isCurrentBookmarked ? colors.amberLight : colors.surfaceVariant,
            borderColor: isCurrentBookmarked ? colors.amber : colors.border,
            color: isCurrentBookmarked ? colors.amber : colors.inkBold,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <Bookmark className="w-4 h-4" />
        </button>

        {/* Tab Manager Count Button */}
        <button
          type="button"
          data-testid="pdf-tab-manager-btn"
          onClick={onOpenTabManager}
          aria-label={`Open Tab Manager (${openTabCount} tabs)`}
          title="Searchable Tab Manager"
          className="min-h-[44px] px-2.5 flex items-center justify-center gap-1 border text-xs font-extrabold tabular-nums"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
            color: colors.inkBold,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <Layers className="w-3.5 h-3.5" style={{ color: colors.tealDark }} />
          <span>{openTabCount}</span>
        </button>

        {/* Add Tab (+) Source Menu */}
        <div className="relative">
          <button
            type="button"
            data-testid="pdf-add-tab-btn"
            onClick={() => {
              setShowAddMenu((v) => !v);
              setShowOverflowMenu(false);
            }}
            aria-expanded={showAddMenu}
            aria-label="Add new document tab"
            title="Open another PDF in a new tab"
            className="min-w-[44px] min-h-[44px] flex items-center justify-center border"
            style={{
              backgroundColor: colors.tealLight,
              borderColor: colors.teal,
              color: colors.tealDark,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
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
              <MenuItem
                icon={<Upload className="w-3.5 h-3.5" />}
                label="Import from Device"
                onClick={() => {
                  setShowAddMenu(false);
                  onImportFromDevice();
                }}
              />
              <MenuItem
                icon={<History className="w-3.5 h-3.5" />}
                label="Recent History"
                onClick={() => {
                  setShowAddMenu(false);
                  onOpenRecentHistory();
                }}
              />
              <MenuItem
                icon={<Copy className="w-3.5 h-3.5" />}
                label="Duplicate Current View"
                onClick={() => {
                  setShowAddMenu(false);
                  onDuplicateCurrentView();
                }}
              />
              {closedSessionsCount > 0 && (
                <MenuItem
                  icon={<RotateCcw className="w-3.5 h-3.5" />}
                  label={`Reopen Last Closed (${closedSessionsCount})`}
                  onClick={() => {
                    setShowAddMenu(false);
                    onReopenLastClosedTab();
                  }}
                />
              )}
            </div>
          )}
        </div>

        {/* Three-Dot Overflow Menu (Workspace / View / Split / Info / Export / Settings) */}
        <div className="relative">
          <button
            type="button"
            data-testid="pdf-three-dot-menu-btn"
            onClick={() => {
              setShowOverflowMenu((v) => !v);
              setShowAddMenu(false);
            }}
            aria-expanded={showOverflowMenu}
            aria-label="More workspace and document options"
            title="View, Split Screen, Info, Export & Settings"
            className="min-w-[44px] min-h-[44px] flex items-center justify-center border"
            style={{
              backgroundColor: showViewPanel ? colors.tealLight : colors.surfaceVariant,
              borderColor: showViewPanel ? colors.teal : colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <MoreVertical className="w-4 h-4" />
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
                icon={<Maximize2 className="w-3.5 h-3.5" />}
                label="Presentation Mode (F)"
                onClick={() => {
                  setShowOverflowMenu(false);
                  onEnterPresentationMode();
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
              <MenuItem
                icon={<Columns2 className="w-3.5 h-3.5" />}
                label={isSplitActive ? 'Exit Split Screen' : 'Split Screen Comparison'}
                onClick={() => {
                  setShowOverflowMenu(false);
                  onToggleSplitScreen();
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
                  <div className="my-1 border-t" style={{ borderColor: colors.borderLight }} />
                </>
              )}
              <MenuItem
                icon={<Settings className="w-3.5 h-3.5" />}
                label="PDF Studio Settings"
                onClick={() => {
                  setShowOverflowMenu(false);
                  onOpenSettings();
                }}
              />
            </div>
          )}
        </div>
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
}

export const PdfStudioDocumentTabStrip: React.FC<PdfStudioDocumentTabStripProps> = ({
  sessions,
  documentsById,
  groupsById,
  activeSessionId,
  closedSessionsCount,
  metrics,
  actions,
  onAddFromLibrary,
}) => {
  const { colors, tokens } = useTheme();
  const [contextMenuSessionId, setContextMenuSessionId] = useState<string | null>(null);
  const stripRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!contextMenuSessionId) return;
    const onDocClick = (e: MouseEvent) => {
      if (stripRef.current && !stripRef.current.contains(e.target as Node)) {
        setContextMenuSessionId(null);
      }
    };
    window.document.addEventListener('mousedown', onDocClick);
    return () => window.document.removeEventListener('mousedown', onDocClick);
  }, [contextMenuSessionId]);

  return (
    <div
      ref={stripRef}
      data-testid="pdf-document-tab-strip"
      className="flex items-center gap-1.5 overflow-x-auto px-2 py-1.5 border"
      style={{
        backgroundColor: colors.surfaceVariant,
        borderColor: colors.border,
        borderRadius: `${tokens.controlRadiusPx}px`,
      }}
    >
      {sessions.map((sess) => {
        const doc = documentsById.get(sess.documentId);
        const grp = sess.groupId ? groupsById.get(sess.groupId) : undefined;
        const isActive = sess.sessionId === activeSessionId;
        const displayTitle = resolveTabDisplayTitle(sess, doc);
        const tagColor = sess.colorTagHex || undefined;

        return (
          <div
            key={sess.sessionId}
            data-testid={`pdf-tab-item-${sess.sessionId}`}
            className="relative flex items-center gap-1.5 px-2.5 py-1.5 border shrink-0 transition"
            style={{
              minWidth: `${metrics.effectiveMinReadableTabWidthPx}px`,
              maxWidth: '240px',
              backgroundColor: isActive ? colors.surface : colors.surfaceVariant,
              borderColor: isActive ? colors.teal : tagColor || colors.border,
              borderWidth: isActive ? '1.5px' : '1px',
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            {tagColor && (
              <span
                className="w-1 self-stretch rounded-full shrink-0"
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
              className="flex-1 min-w-0 flex items-center gap-1 text-left"
            >
              {sess.isPinned && (
                <Pin className="w-3 h-3 shrink-0" style={{ color: colors.tealDark }} />
              )}
              {sess.isLocked && (
                <Lock className="w-3 h-3 shrink-0" style={{ color: colors.amber }} />
              )}
              {sess.hasPendingEdits && (
                <span
                  className="w-2 h-2 rounded-full shrink-0"
                  title="Unsaved session state"
                  style={{ backgroundColor: colors.amber }}
                />
              )}
              <span
                className="text-xs truncate flex-1"
                style={{
                  color: isActive ? colors.tealDark : colors.inkBold,
                  fontWeight: isActive ? 800 : 600,
                }}
              >
                {displayTitle}
              </span>
              <span
                className="text-[10px] font-bold tabular-nums shrink-0"
                style={{ color: colors.inkMuted }}
              >
                p.{sess.currentPage + 1}
              </span>
            </button>

            {grp && (
              <span
                className="px-1 py-0.5 text-[9px] font-bold truncate max-w-[54px] shrink-0"
                style={{
                  backgroundColor: colors.tealLight,
                  color: colors.tealDark,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                {grp.name}
              </span>
            )}

            <button
              type="button"
              aria-label={`Tab options for ${displayTitle}`}
              onClick={(e) => {
                e.stopPropagation();
                setContextMenuSessionId((cur) =>
                  cur === sess.sessionId ? null : sess.sessionId
                );
              }}
              className="w-6 h-6 flex items-center justify-center rounded hover:opacity-75 shrink-0"
            >
              <MoreVertical className="w-3.5 h-3.5" style={{ color: colors.inkMuted }} />
            </button>

            <button
              type="button"
              aria-label={`Close tab ${displayTitle}`}
              onClick={(e) => {
                e.stopPropagation();
                actions.onCloseTab(sess.sessionId);
              }}
              className="w-6 h-6 flex items-center justify-center rounded hover:opacity-75 shrink-0"
            >
              <X className="w-3.5 h-3.5" style={{ color: colors.inkMuted }} />
            </button>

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

      <button
        type="button"
        onClick={onAddFromLibrary}
        aria-label="Open document from library in new tab"
        title="Add Tab from Library"
        className="min-w-[36px] min-h-[36px] flex items-center justify-center border shrink-0"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          color: colors.tealDark,
          borderRadius: `${tokens.controlRadiusPx}px`,
        }}
      >
        <Plus className="w-4 h-4" />
      </button>

      {closedSessionsCount > 0 && (
        <button
          type="button"
          onClick={actions.onReopenLastClosed}
          aria-label="Reopen last closed tab"
          title="Reopen last closed tab"
          className="min-h-[36px] px-2 flex items-center gap-1 border text-[11px] font-bold shrink-0"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.border,
            color: colors.tealDark,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <RotateCcw className="w-3.5 h-3.5" />
          <span>Reopen</span>
        </button>
      )}
    </div>
  );
};
